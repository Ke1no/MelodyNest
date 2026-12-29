package com.keino.minispotify.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.keino.minispotify.data.timeLabel
import com.keino.minispotify.playback.PlaybackState

@Composable
internal fun PlayerBar(model: MusicViewModel) {
    val state by model.playback.collectAsStateWithLifecycle()
    AnimatedVisibility(
        visible = state.track != null,
        enter = expandVertically(expandFrom = Alignment.Bottom),
        exit = shrinkVertically(shrinkTowards = Alignment.Bottom)
    ) {
        val track = state.track ?: return@AnimatedVisibility
        BoxWithConstraints(
            Modifier.padding(horizontal = 10.dp, vertical = 6.dp).fillMaxWidth()
                .background(androidx.compose.ui.graphics.Color(0xFF203B35), RoundedCornerShape(18.dp))
        ) {
            val wide = maxWidth >= 620.dp
            Column(Modifier.padding(start = 12.dp, end = 4.dp, top = 10.dp,
                bottom = if (wide) 10.dp else 0.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    val angle = remember(track.id) { Animatable(0f) }
                    LaunchedEffect(state.playing, track.id) {
                        if (state.playing) {
                            while (true) {
                                angle.animateTo(360f, tween(((360f - angle.value) * 36).toInt(), easing = LinearEasing))
                                angle.snapTo(0f)
                            }
                        }
                    }
                    Artwork(state.album, Modifier.size(48.dp).graphicsLayer { rotationZ = angle.value }, 24.dp)
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(track.title, color = Paper, fontWeight = FontWeight.Bold, maxLines = 1,
                            overflow = TextOverflow.Ellipsis, fontSize = 15.sp)
                        Text(state.error ?: track.artist,
                            color = if (state.error != null) MaterialTheme.colorScheme.error else Muted,
                            fontSize = 13.sp, lineHeight = 16.sp,
                            maxLines = if (state.error != null) 2 else 1, overflow = TextOverflow.Ellipsis)
                    }
                    if (wide) key(track.id) {
                        SeekRow(state, model::seekTo, Modifier.weight(1.3f))
                    }
                    FilledIconButton(onClick = model::toggle, shape = CircleShape) {
                        when {
                            state.error != null -> Icon(Icons.Default.Refresh, "Retry playback")
                            state.buffering -> CircularProgressIndicator(
                                Modifier.size(22.dp).semantics { contentDescription = "Cancel buffering" },
                                color = Ink, strokeWidth = 2.dp
                            )
                            state.playing -> Canvas(Modifier.size(22.dp).semantics { contentDescription = "Pause" }) {
                                for (x in listOf(.34f, .66f)) {
                                    drawLine(Ink, Offset(size.width * x, size.height * .20f),
                                        Offset(size.width * x, size.height * .80f), size.width * .15f, StrokeCap.Round)
                                }
                            }
                            else -> Icon(Icons.Default.PlayArrow, if (state.ended) "Replay" else "Play")
                        }
                    }
                    IconButton(onClick = model::clear) { Icon(Icons.Default.Close, "Close player", tint = Paper) }
                }
                if (!wide) key(track.id) { SeekRow(state, model::seekTo, Modifier.fillMaxWidth()) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeekRow(state: PlaybackState, seek: (Long) -> Unit, modifier: Modifier) {
    var drag by remember { mutableStateOf<Float?>(null) }
    val duration = state.durationMs
    val position = drag?.toLong() ?: state.positionMs
    Row(modifier.padding(end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(timeLabel(position), fontSize = 12.sp, color = Paper)
        Slider(
            modifier = Modifier.weight(1f).padding(horizontal = 10.dp)
                .semantics { contentDescription = "Playback position" },
            enabled = state.seekTarget(0) != null,
            valueRange = 0f..duration.coerceAtLeast(1).toFloat(),
            value = position.coerceIn(0, duration).toFloat(),
            onValueChange = { drag = it },
            onValueChangeFinished = {
                drag?.let { seek(it.toLong()) }
                drag = null
            },
            thumb = {
                Box(Modifier.size(12.dp).background(if (state.seekable) Mint else Muted, CircleShape))
            },
            track = {
                val fraction = position.toFloat() / duration.coerceAtLeast(1)
                Box(Modifier.fillMaxWidth().height(4.dp).background(Muted.copy(alpha = .28f), CircleShape)) {
                    Box(Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).fillMaxHeight()
                        .background(Mint, CircleShape))
                }
            }
        )
        Text(if (duration > 0) timeLabel(duration) else "–:––", fontSize = 12.sp, color = Muted)
    }
}
