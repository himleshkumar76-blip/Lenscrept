package com.lenscraft.studio.ui.screens

import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.sin

/** Extracts a lightweight strip of real frame thumbnails from the selected video on IO thread. */
@Composable
fun VideoThumbnailStrip(
    videoUri: Uri,
    frameCount: Int = 6,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var frames by remember(videoUri) { mutableStateOf<List<Bitmap>>(emptyList()) }

    LaunchedEffect(videoUri) {
        frames = withContext(Dispatchers.IO) {
            val out = mutableListOf<Bitmap>()
            val mmr = MediaMetadataRetriever()
            runCatching {
                mmr.setDataSource(context, videoUri)
                val durMs = mmr.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 3000L
                val stepUs = ((durMs * 1000L) / frameCount.coerceAtLeast(1)).coerceAtLeast(100_000L)
                for (i in 0 until frameCount) {
                    val bmp = mmr.getFrameAtTime(i * stepUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    if (bmp != null) {
                        val scaled = Bitmap.createScaledBitmap(bmp, 96, 54, true)
                        out.add(scaled)
                    }
                }
            }
            runCatching { mmr.release() }
            out
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(StudioColors.BgCard)
            .border(0.75.dp, StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
    ) {
        if (frames.isEmpty()) {
            Box(Modifier.fillMaxSize().background(StudioColors.BgElevated))
        } else {
            frames.forEach { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.weight(1f).fillMaxHeight()
                )
            }
        }
    }
}

/** Draws a crisp studio-style audio waveform bar with cyan beat markers along the timeline. */
@Composable
fun AudioWaveformBar(
    beatCount: Int,
    muted: Boolean,
    modifier: Modifier = Modifier
) {
    val barColor = if (muted) Color(0xFF4B5563) else StudioColors.EmeraldSuccess.copy(alpha = 0.85f)
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(24.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(Color(0xFF111820))
            .border(0.5.dp, StudioColors.BorderSubtle, RoundedCornerShape(5.dp))
            .padding(horizontal = 4.dp, vertical = 3.dp)
    ) {
        val totalBars = 52
        val gap = 2f
        val barW = ((size.width - gap * (totalBars - 1)) / totalBars).coerceAtLeast(2f)
        for (i in 0 until totalBars) {
            val amp = (0.28f + 0.72f * abs(sin(i * 0.43 + 0.7))).toFloat()
            val h = size.height * amp
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = barColor,
                topLeft = Offset(i * (barW + gap), y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(2f, 2f)
            )
        }
        val shownBeats = beatCount.coerceIn(0, 12)
        if (shownBeats > 0) {
            val step = size.width / (shownBeats + 1)
            for (b in 1..shownBeats) {
                drawLine(
                    color = StudioColors.CyanAccent,
                    start = Offset(b * step, 0f),
                    end = Offset(b * step, size.height),
                    strokeWidth = 3f
                )
            }
        }
    }
}
