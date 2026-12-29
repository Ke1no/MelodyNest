package com.keino.minispotify.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "favorites")
data class Favorite(
    @PrimaryKey val id: String,
    val albumId: String,
    val title: String,
    val artist: String,
    val durationSeconds: Int,
    val audioUrl: String?
) {
    fun track() = Track(id, albumId, title, artist, durationSeconds, audioUrl)
    companion object {
        fun from(track: Track) = with(track) { Favorite(id, albumId, title, artist, durationSeconds, audioUrl) }
    }
}

@Dao
interface FavoriteDao {
    @Query("SELECT * FROM favorites ORDER BY title, id")
    fun observe(): Flow<List<Favorite>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun save(favorite: Favorite)

    @Query("DELETE FROM favorites WHERE id = :id")
    suspend fun delete(id: String)

    @Query("SELECT * FROM favorite_albums ORDER BY title, id")
    fun observeAlbums(): Flow<List<Album>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAlbum(album: Album)

    @Query("DELETE FROM favorite_albums WHERE id = :id")
    suspend fun deleteAlbum(id: String)
}

@Database(
    entities = [Favorite::class, Album::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2)],
    exportSchema = true
)
abstract class MusicDatabase : RoomDatabase() {
    abstract fun favorites(): FavoriteDao
}
