package com.keino.minispotify.data

import com.keino.minispotify.BuildConfig
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import okhttp3.HttpUrl.Companion.toHttpUrl
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

val COURSE_URL = "http://10.0.2.2:${BuildConfig.COURSE_PORT}/"

@Singleton
class MusicRepository @Inject constructor(
    private val api: MusicApi,
    private val course: CourseApi,
    private val dao: FavoriteDao
) {
    val favorites = dao.observe().map { rows -> rows.map { it.track() } }.distinctUntilChanged()
    val favoriteAlbums = dao.observeAlbums().distinctUntilChanged()

    var catalog = BundledCatalog.catalog
        private set
    private var hasLiveFeed = false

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
                val album = it.toAlbum()
                require(seen.getOrPut(it.id) { album } == album)
                album
            }
            require(albums.distinctBy { it.id }.size == albums.size)
            Section(section.title, albums)
        }.also {
            require(it.isNotEmpty())
            hasLiveFeed = true
        }
    }

    suspend fun songs(album: Album): List<Track> {
        val id = album.courseId
        if (id == null) {
            if (catalog.albums.any { it.id == album.id }) {
                return catalog.tracks.filter { it.albumId == album.id }
            }
            val samples = LegacySamples.tracks.filter { it.albumId == album.id }
            if (samples.isNotEmpty()) return samples
            return refreshMock().tracks.filter { it.albumId == album.id }
        }
        val local = BundledCatalog.songs(album)
        if (local != null && (!hasLiveFeed || !BuildConfig.DEBUG)) return local
        check(BuildConfig.DEBUG)
        return try {
            course.playlist(id).tracksFor(album)
        } catch (e: IOException) {
            local ?: throw e
        }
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
