package com.keino.minispotify

import android.util.Log
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import com.keino.minispotify.data.MusicDatabase
import com.keino.minispotify.data.MusicRepository
import com.keino.minispotify.di.AppModule
import com.keino.minispotify.playback.PlaybackManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test

/** Opt in with -e course true on an emulator connected to the local Ktor library. */
class CoursePlaybackTest {
    @Test fun everyLocalFileDecodesAndSeeks() = runBlocking {
        assumeTrue(InstrumentationRegistry.getArguments().getString("course") == "true")
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, MusicDatabase::class.java).build()
        val http = AppModule.httpClient()
        val repo = MusicRepository(AppModule.api(http), AppModule.course(http), db.favorites())
        val player = withContext(Dispatchers.Main) { PlaybackManager(context) }
        try {
            val albums = repo.sections().flatMap { it.albums }.distinctBy { it.id }
            assertEquals(7, albums.size)
            val tracks = albums.flatMap { album -> repo.songs(album).map { album to it } }
            assertEquals(15, tracks.size)
            for ((album, track) in tracks) {
                withTimeout(15_000L) {
                    withContext(Dispatchers.Main) { player.play(track, album) }
                    val ready = player.status.first { (it.playing && it.positionMs > 0) || it.error != null }
                    assertNull(track.id, ready.error)
                    assertTrue(track.id, ready.durationMs > 0)
                    Log.i("MelodyNestTest", "${track.id} durationMs=${ready.durationMs} seekable=${ready.seekable}")
                    assertTrue(track.id, ready.seekable)
                    assertEquals(track.id, track.durationSeconds.toLong(), ready.durationMs / 1000)
                    val middle = ready.durationMs / 2
                    withContext(Dispatchers.Main) { player.seekTo(middle) }
                    val moved = player.status.first { it.error != null || (it.playing && it.positionMs > middle + 100) }
                    assertNull(track.id, moved.error)
                    assertEquals(track.id, moved.track?.id)
                }
            }
        } finally {
            withContext(Dispatchers.Main) { player.release() }
            db.close()
        }
    }
}
