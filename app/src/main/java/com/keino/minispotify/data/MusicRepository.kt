package com.keino.minispotify.data

import com.keino.minispotify.BuildConfig
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl.Companion.toHttpUrl
import javax.inject.Inject
import javax.inject.Singleton

val COURSE_URL = "http://10.0.2.2:${BuildConfig.COURSE_PORT}/"
private const val COURSE_PREFIX = "course-"

@Singleton
class MusicRepository @Inject constructor(
    private val api: MusicApi,
    private val course: CourseApi,
    private val dao: FavoriteDao
) {
    val favorites = dao.observe().map { rows -> rows.map { it.track() } }.distinctUntilChanged()
    val favoriteAlbums = dao.observeAlbums().distinctUntilChanged()

    var catalog = DemoCatalog.catalog
        private set

    suspend fun refreshMock(): Catalog {
        val tracks = api.tracks()
        val albums = api.albums()
        require(validCatalog(tracks) && tracks.none { it.id.startsWith(COURSE_PREFIX) })
        require(albums.all {
            it.id.isNotBlank() && !it.id.startsWith(COURSE_PREFIX) && it.courseId == null &&
                it.title.isNotBlank() && it.artist.isNotBlank()
        })
        val ids = albums.map { it.id }.toSet()
        require(ids.size == albums.size && tracks.all { it.albumId in ids })
        return Catalog(tracks, albums).also { catalog = it }
    }

    suspend fun sections(): List<Section> {
        val seen = mutableMapOf<Int, Album>()
        return course.feed().map { section ->
            require(section.title.isNotBlank() && section.albums.isNotEmpty())
            val albums = section.albums.map {
                require(it.id > 0 && it.album.isNotBlank() && it.artists.isNotBlank())
                val album = Album("$COURSE_PREFIX${it.id}", it.album, it.artists, it.year,
                    it.cover?.takeIf { url -> url.startsWith("https://") }, it.description, it.id)
                require(seen.getOrPut(it.id) { album } == album)
                album
            }
            require(albums.distinctBy { it.id }.size == albums.size)
            Section(section.title, albums)
        }.also { require(it.isNotEmpty()) }
    }

    suspend fun songs(album: Album): List<Track> {
        val id = album.courseId
        if (id == null) {
            val source = when {
                catalog.albums.any { it.id == album.id } -> catalog
                DemoCatalog.albums.any { it.id == album.id } -> DemoCatalog.catalog
                else -> refreshMock()
            }
            return source.tracks.filter { it.albumId == album.id }
        }
        check(BuildConfig.DEBUG)
        val playlist = course.playlist(id)
        require(playlist.id == id)
        return playlist.songs.map { song ->
            val url = song.src.toHttpUrl()
            require(courseAudioUrl(url.toString()))
            val parts = song.length.split(':', '.')
            require(parts.size == 2)
            val minutes = parts[0].toInt()
            val seconds = parts[1].toInt()
            require(minutes in 0..9999 && seconds in 0..59 && song.name.isNotBlank())
            Track("${album.id}/${url.encodedPathSegments.last()}", album.id, song.name,
                song.lyric.ifBlank { album.artist }, minutes * 60 + seconds, url.toString())
        }.also { require(it.distinctBy(Track::id).size == it.size) }
    }

    suspend fun setFavorite(track: Track, enabled: Boolean) {
        if (enabled) dao.save(Favorite.from(track)) else dao.delete(track.id)
    }

    suspend fun setFavorite(album: Album, enabled: Boolean) {
        if (enabled) dao.saveAlbum(album) else dao.deleteAlbum(album.id)
    }
}

fun courseAudioUrl(value: String): Boolean {
    val url = value.toHttpUrl()
    return url.toString().startsWith("${COURSE_URL}songs/") &&
        url.pathSegments.size == 2 && url.pathSegments.last().endsWith(".mp3", ignoreCase = true) &&
        url.query == null && url.fragment == null
}
