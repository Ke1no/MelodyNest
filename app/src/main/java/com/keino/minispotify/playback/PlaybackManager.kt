package com.keino.minispotify.playback

import android.content.Context
import androidx.core.net.toUri
import android.os.Handler
import androidx.media3.common.*
import androidx.media3.exoplayer.ExoPlayer
import com.keino.minispotify.BuildConfig
import com.keino.minispotify.R
import com.keino.minispotify.data.Album
import com.keino.minispotify.data.Track
import com.keino.minispotify.data.courseAudioUrl
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.android.scopes.ViewModelScoped
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import javax.inject.Inject

data class PlaybackState(
    val track: Track? = null,
    val album: Album? = null,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val ended: Boolean = false,
    val seekable: Boolean = false,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val error: String? = null
) {
    fun seekTarget(requestedMs: Long): Long? =
        if (seekable && durationMs > 0 && error == null) requestedMs.coerceIn(0, durationMs) else null
}

internal fun allowedAudio(track: Track, debug: Boolean): Boolean {
    val value = track.audioUrl?.takeIf { it.isNotBlank() } ?: return true
    val url = value.toHttpUrlOrNull() ?: return false
    return url.isHttps || (debug && track.albumId.startsWith("course-") && courseAudioUrl(value))
}

@ViewModelScoped
class PlaybackManager @Inject constructor(@ApplicationContext context: Context) : Player.Listener {
    private val state = MutableStateFlow(PlaybackState())
    val status = state.asStateFlow()
    private val demoUri = "android.resource://${context.packageName}/${R.raw.demo_tone}".toUri()
    private val player = ExoPlayer.Builder(context).build().apply {
        setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA)
                .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC).build(), true
        )
        setHandleAudioBecomingNoisy(true)
        addListener(this@PlaybackManager)
    }
    private val handler = Handler(player.applicationLooper)
    private val progress = object : Runnable {
        override fun run() {
            sync()
            if (player.isPlaying) handler.postDelayed(this, 250)
        }
    }

    // Player callbacks cover discontinuities and buffering. Poll the clock only while playing.
    override fun onEvents(player: Player, events: Player.Events) {
        handler.removeCallbacks(progress)
        progress.run()
    }

    private fun sync() {
        val current = state.value
        if (current.track == null || player.currentMediaItem?.mediaId != current.track.id) return
        val duration = player.duration.coerceAtLeast(0)
        val ended = player.playbackState == Player.STATE_ENDED
        state.value = current.copy(
            playing = player.isPlaying,
            buffering = player.playbackState == Player.STATE_BUFFERING && player.playWhenReady,
            ended = ended,
            seekable = player.isCurrentMediaItemSeekable && duration > 0,
            positionMs = if (ended) duration else player.currentPosition.coerceIn(0, duration),
            durationMs = duration,
            error = player.playerError?.let {
                if (current.track.albumId.startsWith("course-")) "Check the local audio folder and server."
                else "Playback failed. Tap to retry."
            }
        )
    }

    fun play(track: Track, album: Album?) {
        clear()
        if (!allowedAudio(track, BuildConfig.DEBUG)) {
            state.value = PlaybackState(track, album, error = "Unsupported audio address")
            return
        }
        val uri = track.audioUrl?.takeIf { it.isNotBlank() }?.toUri() ?: demoUri
        state.value = PlaybackState(track, album, buffering = true)
        player.setMediaItem(MediaItem.Builder().setMediaId(track.id).setUri(uri).build())
        player.prepare()
        player.play()
    }

    fun toggle() {
        val current = state.value
        val track = current.track ?: return
        when {
            current.error != null -> play(track, current.album)
            player.playbackState == Player.STATE_ENDED -> {
                player.seekTo(0)
                player.play()
            }
            player.playWhenReady -> pause()
            else -> player.play()
        }
    }

    fun seekTo(ms: Long) {
        val target = state.value.seekTarget(ms) ?: return
        if (player.playbackState == Player.STATE_ENDED) player.pause()
        player.seekTo(target)
        sync()
    }

    fun pause() = player.pause()

    fun clear() {
        handler.removeCallbacks(progress)
        state.value = PlaybackState()
        player.pause()
        player.stop()
        player.clearMediaItems()
    }

    fun release() {
        handler.removeCallbacks(progress)
        player.removeListener(this)
        player.release()
    }
}
