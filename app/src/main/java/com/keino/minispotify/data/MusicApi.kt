package com.keino.minispotify.data

import com.google.gson.annotations.SerializedName
import retrofit2.http.GET
import retrofit2.http.Path

interface MusicApi {
    @GET("tracks") suspend fun tracks(): List<Track>
    @GET("albums") suspend fun albums(): List<Album>
}

interface CourseApi {
    @GET("feed") suspend fun feed(): List<FeedSection>
    @GET("playlist/{id}") suspend fun playlist(@Path("id") id: Int): CoursePlaylist
}

data class FeedSection(
    @SerializedName("section_title") val title: String,
    val albums: List<CourseAlbum>
)

data class CourseAlbum(
    val id: Int,
    val album: String,
    val artists: String,
    val year: String?,
    val cover: String?,
    val description: String?
)

data class CoursePlaylist(val id: Int, val songs: List<CourseSong>)
data class CourseSong(val name: String, val src: String, val length: String, val artist: String? = null)
