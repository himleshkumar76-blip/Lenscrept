package com.lenscraft.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.*

private val CcCyan = Color(0xFF00E5FF)
private val CcCard = Color(0xFF181B22)
private val CcCardActive = Color(0xFF0F2933)
private val CcMuted = Color(0xFF9CA3AF)

/** Compact icon + label tool button matching CapCut's bottom/sub toolbar aesthetic (no clipping). */
@Composable
fun CapCutToolButton(
    label: String,
    icon: ImageVector,
    selected: Boolean = false,
    onClick: () -> Unit
) {
    val fg = if (selected) CcCyan else Color(0xFFE5E7EB)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) CcCardActive else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 9.dp, vertical = 6.dp)
            .widthIn(min = 48.dp)
    ) {
        Icon(icon, contentDescription = label, tint = fg, modifier = Modifier.size(19.dp))
        Spacer(Modifier.height(3.dp))
        Text(
            label,
            fontSize = 10.sp,
            color = fg,
            maxLines = 1,
            softWrap = false,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

/** Complete Clip Edit Sub-Toolbar matching 00:01–00:20 of reference video (every single button present). */
@Composable
fun CapCutEditSubToolbar(
    activeAction: String,
    onAction: (String) -> Unit
) {
    val items = listOf(
        "Split" to Icons.Rounded.ContentCut,
        "Volume" to Icons.Rounded.VolumeUp,
        "Animations" to Icons.Rounded.Animation,
        "Effects" to Icons.Rounded.AutoAwesome,
        "Delete" to Icons.Rounded.DeleteOutline,
        "Speed" to Icons.Rounded.Speed,
        "Beats" to Icons.Rounded.Flag,
        "Crop" to Icons.Rounded.Crop,
        "Duplicate" to Icons.Rounded.ContentCopy,
        "Replace" to Icons.Rounded.SwapHoriz,
        "Overlay" to Icons.Rounded.Layers,
        "Adjust" to Icons.Rounded.Tune,
        "Filters" to Icons.Rounded.FilterVintage,
        "Retouch" to Icons.Rounded.FaceRetouchingNatural,
        "Video quality" to Icons.Rounded.HighQuality,
        "Remove BG" to Icons.Rounded.PersonRemove,
        "Eye contact" to Icons.Rounded.Visibility,
        "Relight" to Icons.Rounded.LightMode,
        "Opacity" to Icons.Rounded.Opacity,
        "Motion blur" to Icons.Rounded.BlurOn,
        "Transform" to Icons.Rounded.Transform,
        "Auto reframe" to Icons.Rounded.CenterFocusStrong,
        "Stabilize" to Icons.Rounded.PhonelinkSetup,
        "Camera tracking" to Icons.Rounded.TrackChanges,
        "Extract audio" to Icons.Rounded.Audiotrack,
        "Isolate voice" to Icons.Rounded.RecordVoiceOver,
        "Reduce noise" to Icons.Rounded.NoiseAware,
        "Audio effects" to Icons.Rounded.GraphicEq,
        "Enhance voice" to Icons.Rounded.Mic,
        "Freeze" to Icons.Rounded.AcUnit,
        "Reverse" to Icons.Rounded.FastRewind,
        "Mask" to Icons.Rounded.Circle,
        "Unlink" to Icons.Rounded.LinkOff
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0B0D12))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        items.forEach { (label, icon) ->
            CapCutToolButton(
                label = label,
                icon = icon,
                selected = activeAction == label,
                onClick = { onAction(label) }
            )
        }
    }
}

/** Main Bottom Toolbar matching 00:21–00:28 of reference video. */
@Composable
fun CapCutMainBottomBar(
    activeTab: String,
    onSelect: (String) -> Unit
) {
    val items = listOf(
        "Edit" to Icons.Rounded.ContentCut,
        "Audio" to Icons.Rounded.MusicNote,
        "Text" to Icons.Rounded.TextFields,
        "Effects" to Icons.Rounded.StarOutline,
        "Overlay" to Icons.Rounded.Layers,
        "Captions" to Icons.Rounded.ClosedCaption,
        "Filters" to Icons.Rounded.FilterVintage,
        "Adjust" to Icons.Rounded.Tune,
        "Stickers" to Icons.Rounded.EmojiEmotions,
        "Aspect ratio" to Icons.Rounded.AspectRatio,
        "Background" to Icons.Rounded.Wallpaper
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF0A0C10))
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 6.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        items.forEach { (label, icon) ->
            CapCutToolButton(
                label = label,
                icon = icon,
                selected = activeTab == label,
                onClick = { onSelect(label) }
            )
        }
    }
}

/** Animations Panel with In / Out / Combo tabs matching 00:34–00:47. */
@Composable
fun CapCutAnimationsPanel(
    selected: ClipAnimationType,
    onSelect: (ClipAnimationType) -> Unit
) {
    var cat by remember { mutableStateOf(AnimationCategory.IN) }
    val filtered = remember(cat) { ClipAnimationType.entries.filter { it.category == cat } }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            AnimationCategory.entries.forEach { c ->
                val isSel = cat == c
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSel) CcCyan else CcCard)
                        .clickable { cat = c }
                        .padding(horizontal = 14.dp, vertical = 5.dp)
                ) {
                    Text(c.label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = if (isSel) Color.Black else Color.White)
                }
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            filtered.forEach { anim ->
                val isSel = selected == anim
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) CcCardActive else CcCard)
                        .border(if (isSel) 1.5.dp else 0.dp, if (isSel) CcCyan else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onSelect(anim) }
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                ) {
                    Icon(
                        if (anim == ClipAnimationType.NONE) Icons.Rounded.Block else Icons.Rounded.Animation,
                        contentDescription = anim.label,
                        tint = if (isSel) CcCyan else Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(anim.label, fontSize = 10.sp, color = Color.White, maxLines = 1)
                }
            }
        }
    }
}

/** Video Quality Panel matching 01:24–01:32 (honest local GPU approximations). */
@Composable
fun CapCutVideoQualityPanel(
    activePreset: String,
    strength: Float,
    onStrengthChange: (Float) -> Unit,
    onApplyPreset: (String) -> Unit,
    onReset: () -> Unit
) {
    val items = listOf(
        "Auto enhance" to Icons.Rounded.AutoAwesome,
        "Enhance quality" to Icons.Rounded.Hd,
        "Reduce noise" to Icons.Rounded.Grain,
        "Auto adjust" to Icons.Rounded.ColorLens,
        "Stabilize" to Icons.Rounded.PhonelinkSetup,
        "Optical flow" to Icons.Rounded.SlowMotionVideo,
        "Super resolution" to Icons.Rounded.HighQuality,
        "Remove flickers" to Icons.Rounded.FlashOff
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
        ) {
            items.forEach { (label, icon) ->
                val isSel = activePreset == label
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(78.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) CcCardActive else CcCard)
                        .border(if (isSel) 1.dp else 0.dp, if (isSel) CcCyan else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onApplyPreset(label) }
                        .padding(vertical = 7.dp, horizontal = 4.dp)
                ) {
                    Icon(icon, contentDescription = label, tint = if (isSel) CcCyan else Color.White, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(label, fontSize = 9.5.sp, color = Color.White, maxLines = 1)
                }
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = onReset, contentPadding = PaddingValues(horizontal = 6.dp)) {
                Text("↺ Reset", fontSize = 11.sp, color = CcMuted)
            }
            Slider(
                value = strength,
                onValueChange = onStrengthChange,
                valueRange = 0f..1f,
                modifier = Modifier.weight(1f),
                colors = SliderDefaults.colors(thumbColor = CcCyan, activeTrackColor = CcCyan)
            )
            Text("${(strength * 100).toInt()}%", fontSize = 11.sp, color = Color.White)
        }
    }
}

/** Transform + Opacity + Motion Blur + Mask Panel matching 00:10–00:20. */
@Composable
fun CapCutTransformPanel(
    rotationDeg: Float,
    scaleFactor: Float,
    opacity: Float,
    flipH: Boolean,
    flipV: Boolean,
    maskShape: MaskShape,
    onRotate90: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onScale: (Float) -> Unit,
    onOpacity: (Float) -> Unit,
    onMask: (MaskShape) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            OutlinedButton(onClick = onRotate90, contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp)) {
                Text("↻ Rotate (${rotationDeg.toInt()}°)", fontSize = 11.sp, color = Color.White)
            }
            FilterChip(selected = flipH, onClick = onFlipH, label = { Text("Flip H", fontSize = 11.sp) })
            FilterChip(selected = flipV, onClick = onFlipV, label = { Text("Flip V", fontSize = 11.sp) })
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Scale ${String.format("%.2f", scaleFactor)}x", fontSize = 11.sp, color = CcMuted, modifier = Modifier.width(82.dp))
            Slider(value = scaleFactor, onValueChange = onScale, valueRange = 0.5f..2.2f, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = CcCyan, activeTrackColor = CcCyan))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Opacity ${(opacity * 100).toInt()}%", fontSize = 11.sp, color = CcMuted, modifier = Modifier.width(82.dp))
            Slider(value = opacity, onValueChange = onOpacity, valueRange = 0.2f..1f, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = CcCyan, activeTrackColor = CcCyan))
        }
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            MaskShape.entries.forEach { m ->
                FilterChip(selected = maskShape == m, onClick = { onMask(m) }, label = { Text("Mask: ${m.label}", fontSize = 10.5.sp) })
            }
        }
    }
}

/** Audio Pro Panel (Audio Effects, Isolate, Denoise, Enhance, Beat Markers). */
@Composable
fun CapCutAudioProPanel(
    selectedEffect: AudioEffectPreset,
    beatCount: Int,
    onSelectEffect: (AudioEffectPreset) -> Unit,
    onAddBeat: () -> Unit,
    onClearBeats: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            AudioEffectPreset.entries.forEach { fx ->
                FilterChip(
                    selected = selectedEffect == fx,
                    onClick = { onSelectEffect(fx) },
                    label = { Text(fx.label, fontSize = 11.sp, maxLines = 1) }
                )
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Button(
                onClick = onAddBeat,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 2.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CcCyan, contentColor = Color.Black)
            ) { Text("🚩 + Beat Mark ($beatCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            if (beatCount > 0) {
                TextButton(onClick = onClearBeats) { Text("Clear", fontSize = 11.sp, color = CcMuted) }
            }
        }
    }
}

/** Stickers & Canvas Background Panel matching Bottom Bar items. */
@Composable
fun CapCutStickersAndBgPanel(
    selectedSticker: String,
    selectedBg: CanvasBackground,
    onSticker: (String) -> Unit,
    onBg: (CanvasBackground) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            CapCutStickers.all.forEach { em ->
                val isSel = selectedSticker == em
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) CcCardActive else CcCard)
                        .border(if (isSel) 1.5.dp else 0.dp, if (isSel) CcCyan else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onSticker(em) }
                ) {
                    Text(if (em.isEmpty()) "✕" else em, fontSize = 18.sp, color = Color.White)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
            CanvasBackground.entries.forEach { bg ->
                val isSel = selectedBg == bg
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isSel) CcCardActive else CcCard)
                        .border(if (isSel) 1.dp else 0.dp, if (isSel) CcCyan else Color.Transparent, RoundedCornerShape(10.dp))
                        .clickable { onBg(bg) }
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(Modifier.size(14.dp).clip(CircleShape).background(bg.color).border(1.dp, Color.Gray, CircleShape))
                    Text(bg.label, fontSize = 11.sp, color = Color.White)
                }
            }
        }
    }
}
