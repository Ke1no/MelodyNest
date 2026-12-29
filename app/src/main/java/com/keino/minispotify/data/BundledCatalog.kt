package com.keino.minispotify.data

import com.google.gson.Gson
import okhttp3.HttpUrl.Companion.toHttpUrl

internal const val COURSE_PREFIX = "course-"

internal fun CourseAlbum.toAlbum(): Album {
    require(id > 0 && album.isNotBlank() && artists.isNotBlank())
    return Album("$COURSE_PREFIX$id", album, artists, year,
        cover?.takeIf { it.startsWith("https://") }, description, id)
}

// The packaged JSON has relative file paths. Only the live API can supply an absolute URL.
internal fun CoursePlaylist.tracksFor(album: Album, bundled: Boolean = false): List<Track> {
    require(id == album.courseId)
    return songs.map { song ->
        val url = if (bundled) {
            require(song.src.startsWith("/songs/"))
            (COURSE_URL + song.src.removePrefix("/")).toHttpUrl()
        } else song.src.toHttpUrl()
        require(courseAudioUrl(url.toString()))
        val parts = song.length.split(':', '.')
        require(parts.size == 2)
        val minutes = parts[0].toInt()
        val seconds = parts[1].toInt()
        require(minutes in 0..9999 && seconds in 0..59 && song.name.isNotBlank())
        // The course's "lyric" field credits the writer. Prefer a track performer when supplied.
        Track("${album.id}/${url.encodedPathSegments.last()}", album.id, song.name,
            song.artist.orEmpty().ifBlank { album.artist }, minutes * 60 + seconds, url.toString())
    }.also { require(it.distinctBy(Track::id).size == it.size) }
}

/** The first shelf in the same catalog Ktor serves. No HTTP or artwork cache needed. */
internal object BundledCatalog {
    private inline fun <reified T> read(name: String): T =
        checkNotNull(javaClass.getResourceAsStream("/$name")) { "Missing bundled $name" }.bufferedReader().use {
            Gson().fromJson(it, T::class.java)
        }

    val catalog: Catalog by lazy {
        val albums = read<Array<FeedSection>>("feed.json").first().albums.map { it.toAlbum() }
        val playlists = read<Array<CoursePlaylist>>("playlists.json").associateBy { it.id }
        val tracks = albums.flatMap { album ->
            playlists.getValue(requireNotNull(album.courseId)).tracksFor(album, bundled = true)
        }
        Catalog(tracks, albums)
    }

    fun songs(album: Album): List<Track>? =
        catalog.tracks.filter { it.albumId == album.id }.takeIf { it.isNotEmpty() }
}
