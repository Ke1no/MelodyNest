package com.keino.minispotify

import androidx.test.platform.app.InstrumentationRegistry
import com.keino.minispotify.data.DemoCatalog
import com.keino.minispotify.playback.PlaybackManager
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assert.*
import org.junit.Test

class PlayerDeviceTest {
    @Test fun playPauseSeekSwitchReplayAndClear() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val player = withContext(Dispatchers.Main) { PlaybackManager(context) }
        val album = DemoCatalog.albums.first()
        val tracks = DemoCatalog.tracks
        try {
            withTimeout(20_000) {
                withContext(Dispatchers.Main) { player.play(tracks[0], album) }
                val playing = player.status.first { it.playing && it.positionMs > 0 }
                assertTrue(playing.durationMs in 3900..4100)
                withContext(Dispatchers.Main) { player.pause() }
                player.status.first { !it.playing }
                withContext(Dispatchers.Main) { player.seekTo(2000L) }
                val paused = player.status.first { it.positionMs in 1900..2100 }
                assertFalse(paused.playing)
                withContext(Dispatchers.Main) { player.toggle() }
                player.status.first { it.playing && it.positionMs > 2100 }
                withContext(Dispatchers.Main) { player.play(tracks[1], album) }
                player.status.first { it.playing && it.track == tracks[1] }
                player.status.first { it.ended }
                withContext(Dispatchers.Main) { player.toggle() }
                player.status.first { it.playing && it.positionMs < 2000 }
                withContext(Dispatchers.Main) { player.clear() }
                assertNull(player.status.value.track)
                assertEquals(0L, player.status.value.positionMs)
            }
        } finally {
            withContext(Dispatchers.Main) { player.release() }
        }
    }
}
