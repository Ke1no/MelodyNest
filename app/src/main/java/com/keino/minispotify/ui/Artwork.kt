package com.keino.minispotify.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.keino.minispotify.R
import com.keino.minispotify.data.Album

@Composable
internal fun WaveMark(modifier: Modifier) {
    Canvas(modifier) {
        val w = size.width
        listOf(.28f, .70f, 1f, .53f, .80f, .32f).forEachIndexed { i, h ->
            val x = w * (i + .5f) / 6
            val delta = h * size.height * .43f
            drawLine(Mint, Offset(x, center.y - delta), Offset(x, center.y + delta), w * .105f, StrokeCap.Round)
        }
    }
}

@Composable
internal fun RecordIcon() {
    val color = LocalContentColor.current
    Canvas(Modifier.size(24.dp)) {
        drawCircle(color, size.width * .40f, style = Stroke(2.dp.toPx()))
        drawCircle(color, size.width * .11f)
        drawArc(color, 190f, 72f, false, Offset(size.width * .24f, size.height * .24f),
            size * .52f, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
internal fun Artwork(album: Album?, modifier: Modifier, radius: Dp = 12.dp) {
    Box(modifier.aspectRatio(1f).clip(RoundedCornerShape(radius))) {
        // Use the packaged cover on every surface, including a cold start in airplane mode.
        val cover = when (album?.courseId) {
            1 -> R.drawable.cover_hexagonal
            2 -> R.drawable.cover_still_fantasy
            3 -> R.drawable.cover_dangerous
            4 -> R.drawable.cover_kite
            else -> null
        }
        if (cover != null) {
            Image(painterResource(cover), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
            return@Box
        }
        Sleeve(album?.id.orEmpty(), Modifier.matchParentSize())
        val url = album?.cover
        if (!url.isNullOrBlank()) {
            val context = LocalContext.current
            val request = remember(context, url) {
                ImageRequest.Builder(context).data(url)
                    .addHeader("User-Agent", "MelodyNest/1.0 (Android course project)")
                    .crossfade(true).build()
            }
            AsyncImage(request, null, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        }
    }
}

private data class Palette(val sky: Color, val sun: Color, val hills: Color)
private val palettes = listOf(
    Palette(Color(0xFF71ACAA), Color(0xFFFFE7A8), Color(0xFF123543)),
    Palette(Color(0xFFF79473), Color(0xFFFFE7B0), Color(0xFF5F2043)),
    Palette(Color(0xFF857CB5), Color(0xFFFED2B6), Color(0xFF232948)),
    Palette(Color(0xFFB3D887), Color(0xFFF8F7BD), Color(0xFF16473C)),
    Palette(Color(0xFF528AD4), Color(0xFFC3E7F9), Color(0xFF142850))
)

@Composable
private fun Sleeve(id: String, modifier: Modifier) {
    val seed = id.hashCode().and(Int.MAX_VALUE)
    val index = when (id) {
        "focus" -> 0
        "break" -> 1
        else -> seed % palettes.size
    }
    val palette = palettes[index]
    Canvas(modifier) {
        val w = size.width
        val sunrise = index % 2 == 0
        drawRect(Brush.verticalGradient(listOf(palette.sky, palette.sun)))
        val sun = Offset(if (sunrise) w * .67f else w * .32f, w * .34f)
        drawCircle(palette.sun, .19f * w, sun)
        for (layer in 0..4) {
            val y = w * (.54f + layer * .09f)
            val sign = if ((layer + index) % 2 == 0) 1 else -1
            val hill = Path().apply {
                moveTo(0f, y - w * .11f * sign)
                cubicTo(.36f * w, y + w * .24f * sign, .65f * w, y - w * .31f * sign, w, y + .08f * w * sign)
                lineTo(w, w)
                lineTo(0f, w)
                close()
            }
            drawPath(hill, lerp(palette.sky, palette.hills, .18f + layer * .205f))
        }
        // Fine concentric grooves echo the vinyl behind the album on the detail page.
        clipRect {
            repeat(10) {
                drawCircle(Color.White.copy(alpha = .18f), (.43f + .035f * it) * w,
                    Offset(w * .92f, w * 1.04f), style = Stroke(.003f * w))
            }
        }
    }
}

@Composable
internal fun Vinyl(modifier: Modifier) {
    Canvas(modifier.aspectRatio(1f)) {
        val radius = size.width / 2
        drawCircle(Brush.sweepGradient(listOf(Color(0xFF090C11), Color(0xFF393F40), Color.Black,
            Color(0xFF272F35), Color(0xFF090C11))))
        repeat(16) {
            drawCircle(Color.White.copy(alpha = .11f), radius * (.46f + it * .033f),
                style = Stroke(radius * .004f))
        }
        drawCircle(Mint, radius * .36f)
        drawCircle(Ink, radius * .07f)
    }
}
