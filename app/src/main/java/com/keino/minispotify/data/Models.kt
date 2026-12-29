package com.keino.minispotify.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.util.Locale

data class Track(
    val id: String,
    val albumId: String,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val audioUrl: String? = null
)

// The typed navigation argument carries the header, never a playlist or audio bytes.
@Serializable
@Entity(tableName = "favorite_albums")
data class Album(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val year: String? = null,
    val cover: String? = null,
    val description: String? = null,
    val courseId: Int? = null
)

data class Section(val title: String, val albums: List<Album>)
data class Catalog(val tracks: List<Track>, val albums: List<Album>)

object DemoCatalog {
    val tracks = listOf(
        Track("demo-1", "focus", "Morning Notes", "Generated demo audio", 4),
        Track("demo-2", "focus", "Quiet Study", "Generated demo audio", 4),
        Track("demo-3", "break", "A Small Break", "Generated demo audio", 4)
    )
    val albums = listOf(
        Album("focus", "Focus Session", "Demo collection"),
        Album("break", "Take a Break", "Demo collection")
    )
    val catalog = Catalog(tracks, albums)
}

fun validCatalog(tracks: List<Track>): Boolean =
    tracks.isNotEmpty() && tracks.distinctBy { it.id }.size == tracks.size && tracks.all {
        it.id.isNotBlank() && it.title.isNotBlank() && it.albumId.isNotBlank() &&
            it.artist.isNotBlank() && it.durationSeconds >= 0
    }

fun timeLabel(ms: Long): String {
    val seconds = ms.coerceAtLeast(0) / 1000
    return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60)
}
