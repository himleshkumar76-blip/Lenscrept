package com.lenscraft.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import com.lenscraft.studio.media.AudioStudio
import com.lenscraft.studio.media.LensFilters
import com.lenscraft.studio.media.LocalAudioTrack
import com.lenscraft.studio.media.VideoEffectType
import com.lenscraft.studio.theme.StudioColors

@Composable
fun EffectsStudioScreen(
    onLaunchVideoWithFilter: (String) -> Unit,
    onLaunchVideoWithEffect: (VideoEffectType) -> Unit
) {
    val context = LocalContext.current

    var activeSection by remember { mutableStateOf("Video FX") }
    var selectedCategory by remember { mutableStateOf("All") }
    var playingTrackTitle by remember { mutableStateOf<String?>(null) }
    var deviceTracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }

    val previewPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(Unit) {
        onDispose { previewPlayer.release() }
    }

    LaunchedEffect(activeSection) {
        if (activeSection == "Music & SFX") {
            deviceTracks = AudioStudio.queryDeviceAudio(context)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.BgCanvas),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Effects & Audio Studio", color = StudioColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("105+ Color Filters • Video FX • Real Device & CDN Audio", color = StudioColors.TextSecondary, fontSize = 12.sp)
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Video FX", "105+ Filters", "Music & SFX").forEach { tab ->
                    val active = tab == activeSection
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                            .clickable { activeSection = tab }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            color = if (active) Color(0xFF04141A) else StudioColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (activeSection) {
            "Video FX" -> {
                items(VideoEffectType.entries.filter { it != VideoEffectType.NONE }) { fx ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(StudioColors.BgCard)
                            .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(16.dp))
                            .clickable { onLaunchVideoWithEffect(fx) }
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Brush.linearGradient(listOf(StudioColors.VioletAccent, StudioColors.CyanAccent))),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.MovieFilter, contentDescription = null, tint = Color.White)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(fx.label, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${fx.category} • Intensity", color = StudioColors.TextSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(StudioColors.CyanAccent.copy(alpha = 0.14f))
                                .border(1.dp, StudioColors.CyanAccent.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                        ) {
                            Text("Apply", color = StudioColors.CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }

            "105+ Filters" -> {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LensFilters.categories.forEach { cat ->
                            val active = cat == selectedCategory
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                    .clickable { selectedCategory = cat }
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(cat, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                val filtered = if (selectedCategory == "All") LensFilters.all
                else LensFilters.all.filter { it.category == selectedCategory }

                items(filtered, key = { it.id }) { filter ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioColors.BgCard)
                            .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(14.dp))
                            .clickable { onLaunchVideoWithFilter(filter.id) }
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(filter.badgeColor))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(filter.name, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${filter.category} • Contrast ${filter.contrast}x", color = StudioColors.TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, tint = StudioColors.CyanAccent, modifier = Modifier.size(18.dp))
                    }
                }
            }

            "Music & SFX" -> {
                if (deviceTracks.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioColors.BgCard)
                                .padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No local MP3s or downloaded CDN music packs found yet. Download licensed packs from Studio -> Assets or add MP3s to your phone.",
                                color = StudioColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(deviceTracks, key = { it.uri.toString() }) { track ->
                        val isPlaying = playingTrackTitle == track.title
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioColors.BgCard)
                                .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(16.dp))
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier.size(40.dp).clip(CircleShape).background(StudioColors.EmeraldSuccess.copy(alpha = 0.16f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = StudioColors.EmeraldSuccess)
                                }
                                Column {
                                    Text(track.title, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                    Text(track.sourceLabel, color = StudioColors.TextSecondary, fontSize = 11.sp)
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(if (isPlaying) StudioColors.CoralRecord else StudioColors.CyanAccent)
                                    .clickable {
                                        if (isPlaying) {
                                            previewPlayer.stop()
                                            playingTrackTitle = null
                                        } else {
                                            previewPlayer.setMediaItem(MediaItem.fromUri(track.uri))
                                            previewPlayer.prepare()
                                            previewPlayer.play()
                                            playingTrackTitle = track.title
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = "Preview",
                                    tint = if (isPlaying) Color.White else Color(0xFF04141A),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
