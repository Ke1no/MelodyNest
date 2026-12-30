package com.keino.minispotify

import com.keino.minispotify.data.*
import com.keino.minispotify.ui.MusicState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import retrofit2.HttpException
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.io.File
import java.io.IOException
import java.util.concurrent.TimeUnit

class RepositoryTest {
    private val host = MockWebServer().apply { start() }
    private val retrofit = Retrofit.Builder().baseUrl(host.url("/"))
        .addConverterFactory(GsonConverterFactory.create()).build()
    private val repo = MusicRepository(
        retrofit.create(MusicApi::class.java), retrofit.create(CourseApi::class.java), TestDao()
    )
    private val album = Album("course-2", "Still Fantasy", "Jay Chou", courseId = 2)
    private val feed = File("../server/src/main/resources/feed.json").readText()

    private fun nextPath() = checkNotNull(host.takeRequest(3, TimeUnit.SECONDS)) {
        "Timed out waiting for the expected catalog request"
    }.path

    @After fun close() = host.shutdown()

    @Test fun repeatedAlbumsOpenTheRightPlaylistAndShareOneFavorite() = runBlocking {
        host.enqueue(MockResponse().setBody(feed))
        val sections = repo.sections()
        assertEquals("/feed", nextPath())
        val all = sections.flatMap { it.albums }
        assertEquals(3, sections.size)
        assertEquals(7, all.distinctBy { it.id }.size)
        val repeats = all.filter { it.id == album.id }
        assertEquals(2, repeats.size)
        repeats.forEach { repo.setFavorite(it, true) }
        assertEquals(listOf(repeats.first()), repo.favoriteAlbums.first())

        val songs = """{"id":2,"songs":[{"name":"夜的第七章","lyric":"Along Huang",
            "src":"${COURSE_URL}songs/夜的第七章.mp3","length":"3:48"},
            {"name":"菊花台","lyric":"Vincent Fang","src":"${COURSE_URL}songs/菊花台.mp3","length":"4.53"}]}"""
        host.enqueue(MockResponse().setBody(songs))
        val tracks = repo.songs(repeats.last())
        if (BuildConfig.DEBUG) {
            assertEquals("/playlist/2", nextPath())
            assertEquals(listOf(228, 293), tracks.map { it.durationSeconds })
        } else {
            // Even if a feed was requested explicitly, release uses the packaged playlist.
            assertEquals(1, host.requestCount)
            assertEquals(listOf(223, 263, 294), tracks.map { it.durationSeconds })
        }
        assertEquals(tracks.size, tracks.map { it.id }.distinct().size)
        assertTrue(tracks.all { it.audioUrl!!.contains('%') && it.albumId == album.id })
        repo.setFavorite(tracks.first(), true)
        repo.setFavorite(repeats.last(), false)
        assertEquals(emptyList<Album>(), repo.favoriteAlbums.first())
        assertEquals(listOf(tracks.first()), repo.favorites.first())
    }

    @Test fun rejectsWrongAlbumInvalidLengthAndNonCourseAddresses() = runBlocking {
        val course = retrofit.create(CourseApi::class.java)
        if (BuildConfig.DEBUG) {
            host.enqueue(MockResponse().setBody(feed))
            repo.sections()
        }
        // Release never streams from the emulator host. Exercise its response parser directly.
        suspend fun loadPlaylist() = if (BuildConfig.DEBUG) repo.songs(album)
            else course.playlist(2).tracksFor(album)
        fun song(src: String, duration: String) =
            """{"id":2,"songs":[{"name":"A","lyric":"B","length":"$duration","src":"$src"}]}"""
        val bad = listOf(
            """{"id":3,"songs":[]}""", song("${COURSE_URL}songs/test.mp3", "1:63"),
            song("http://192.0.2.1/songs/a.mp3", "1:00"),
            song("${COURSE_URL}songs/../other.mp3", "3:21")
        )
        bad.forEach {
            host.enqueue(MockResponse().setBody(it))
            assertTrue(runCatching { loadPlaylist() }.isFailure)
        }
        host.enqueue(MockResponse().setResponseCode(404))
        val error = runCatching { loadPlaylist() }.exceptionOrNull()
        assertEquals(404, (error as HttpException).code())
        host.enqueue(MockResponse().setBody("""{"id":2,"songs":[]}"""))
        assertTrue(loadPlaylist().isEmpty())
    }

    @Test fun badRefreshPreservesThePreviousCatalog() = runBlocking {
        val track = """[{"id":"a","albumId":"b","title":"Song","artist":"Sam","durationSeconds":5}]"""
        val valid = """[{"id":"b","title":"Album","artist":"Sam"}]"""
        fun enqueue(albums: String) {
            host.enqueue(MockResponse().setBody(track))
            host.enqueue(MockResponse().setBody(albums))
        }
        enqueue(valid)
        val good = repo.refreshMock()
        assertEquals("Song", good.tracks.single().title)
        assertEquals("/tracks", nextPath())
        assertEquals("/albums", nextPath())
        enqueue("[]")
        assertTrue(runCatching { repo.refreshMock() }.isFailure)
        assertEquals(good, repo.catalog)
    }

    @Test fun bundledTracksAndFavoritesSurviveConnectingToKtor() = runBlocking {
        val offline = repo.catalog.albums.single { it.courseId == 2 }
        val tracks = repo.songs(offline)
        assertEquals(listOf("夜的第七章", "听妈妈的话", "菊花台"), tracks.map { it.title })
        assertEquals(listOf(223, 263, 294), tracks.map { it.durationSeconds })
        repo.setFavorite(offline, true)
        repo.setFavorite(tracks[1], true)
        assertEquals(tracks, repo.songs(repo.favoriteAlbums.first().single()))
        assertEquals(0, host.requestCount)

        host.enqueue(MockResponse().setBody(feed))
        val live = MusicState(sections = repo.sections())
        assertFalse(live.bundled)
        assertEquals(7, live.albums.size)
        assertEquals(repo.catalog.albums, live.albums.take(4))
        val loaded = live.albums.single { it.id == offline.id }
        host.enqueue(MockResponse().setBody("""{"id":2,"songs":[{"name":"听妈妈的话","lyric":"Jay Chou",
            "src":"${COURSE_URL}songs/听妈妈的话.mp3","length":"4:23"}]}"""))
        val afterConnection = repo.songs(loaded)
        assertEquals(if (BuildConfig.DEBUG) listOf(tracks[1]) else tracks, afterConnection)
        assertEquals(repo.favorites.first().single(), afterConnection.single { it.id == tracks[1].id })
        repo.setFavorite(loaded, false)
        assertTrue(repo.favoriteAlbums.first().isEmpty())
    }

    @Test fun olderSavedSampleAlbumsStillOpenWithoutTheMockApi() = runBlocking {
        val old = Album("focus", "Focus Session", "Demo collection")
        assertEquals(2, repo.songs(old).size)
        assertFalse(repo.catalog.albums.contains(old))
        assertEquals(0, host.requestCount)
    }

    @Test fun losingKtorKeepsOnlyTheBundledPlaylistsAvailable() = runBlocking {
        val disconnected = object : CourseApi by retrofit.create(CourseApi::class.java) {
            override suspend fun playlist(id: Int): CoursePlaylist = throw IOException("Disconnected")
        }
        val repository = MusicRepository(retrofit.create(MusicApi::class.java), disconnected, TestDao())
        host.enqueue(MockResponse().setBody(feed))
        val albums = MusicState(sections = repository.sections()).albums
        for (featured in albums.take(4)) {
            assertEquals(BundledCatalog.songs(featured), repository.songs(featured))
        }
        val failure = runCatching { repository.songs(albums.last()) }.exceptionOrNull()
        if (BuildConfig.DEBUG) assertTrue(failure is IOException)
        else assertTrue(failure is IllegalStateException)
    }
}

private class TestDao : FavoriteDao {
    private val tracks = MutableStateFlow(emptyList<Favorite>())
    private val albums = MutableStateFlow(emptyList<Album>())
    override fun observe() = tracks
    override fun observeAlbums() = albums
    override suspend fun save(favorite: Favorite) {
        tracks.value = tracks.value.filterNot { it.id == favorite.id } + favorite
    }
    override suspend fun saveAlbum(album: Album) {
        albums.value = albums.value.filterNot { it.id == album.id } + album
    }
    override suspend fun delete(id: String) { tracks.value = tracks.value.filterNot { it.id == id } }
    override suspend fun deleteAlbum(id: String) { albums.value = albums.value.filterNot { it.id == id } }
}
