package com.keino.minispotify.di

import android.content.Context
import androidx.room.Room
import com.keino.minispotify.BuildConfig
import com.keino.minispotify.data.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides @Singleton
    fun database(@ApplicationContext context: Context): MusicDatabase =
        Room.databaseBuilder(context, MusicDatabase::class.java, "music.db").build()

    @Provides fun favorites(db: MusicDatabase): FavoriteDao = db.favorites()

    @Provides @Singleton
    fun httpClient() = OkHttpClient.Builder()
        .connectTimeout(3, TimeUnit.SECONDS)
        .callTimeout(10, TimeUnit.SECONDS)
        .build()

    private fun retrofit(http: OkHttpClient, base: String) = Retrofit.Builder()
        .baseUrl(base)
        .client(http)
        .addConverterFactory(GsonConverterFactory.create())
        .build()

    @Provides @Singleton
    fun api(http: OkHttpClient): MusicApi =
        retrofit(http, BuildConfig.API_BASE_URL).create(MusicApi::class.java)

    @Provides @Singleton
    fun course(http: OkHttpClient): CourseApi =
        retrofit(http, COURSE_URL).create(CourseApi::class.java)
}
