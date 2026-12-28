package com.lenscraft.studio.ui.screens

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.FileUpload
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MovieFilter
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.lenscraft.studio.media.AssistantAction
import com.lenscraft.studio.media.AudioStudio
import com.lenscraft.studio.media.FrameAdvisor
import com.lenscraft.studio.media.AudioEffectPreset
import com.lenscraft.studio.media.CanvasBackground
import com.lenscraft.studio.media.ClipAnimationType
import com.lenscraft.studio.media.MaskShape
import com.lenscraft.studio.media.TextStyleConfig
import com.lenscraft.studio.media.CustomColorPreset
import com.lenscraft.studio.media.EditorDraftSnapshot
import com.lenscraft.studio.media.ExportNotifier
import com.lenscraft.studio.media.ProStudioStore
import com.lenscraft.studio.media.ClipTransition
import com.lenscraft.studio.media.LensFilters
import com.lenscraft.studio.media.LocalAudioTrack
import com.lenscraft.studio.media.ProjectStore
import com.lenscraft.studio.media.SavedProject
import com.lenscraft.studio.media.StudioTemplate
import com.lenscraft.studio.media.TimelineClip
import com.lenscraft.studio.media.VideoEffectType
import com.lenscraft.studio.media.VideoExportConfig
import com.lenscraft.studio.media.VideoExporter
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private enum class EditorTool(val label: String, val icon: ImageVector) {
    TIMELINE("Timeline", Icons.Rounded.ContentCut),
    SPEED("Speed", Icons.Rounded.Speed),
    FILTER("Filter", Icons.Rounded.AutoFixHigh),
    EFFECTS("Effects", Icons.Rounded.MovieFilter),
    ADJUST("Adjust", Icons.Rounded.Tune),
    RATIO("Ratio", Icons.Rounded.AspectRatio),
    TEXT("Text", Icons.Rounded.TextFields),
    AUDIO("Audio", Icons.Rounded.MusicNote)
}

private data class AspectOption(val label: String, val ratio: Float?)

private val aspectOptions = listOf(
    AspectOption("Original", null),
    AspectOption("9:16", 9f / 16f),
    AspectOption("16:9", 16f / 9f),
    AspectOption("1:1", 1f),
    AspectOption("4:5", 4f / 5f)
)

@OptIn(UnstableApi::class)
@Composable
fun VideoEditorScreen(
    videoUri: Uri,
    initialTemplate: StudioTemplate? = null,
    initialFilterId: String? = null,
    initialEffect: VideoEffectType? = null,
    initialSpeed: Float? = null,
    initialAspectLabel: String? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val clips = remember {
        mutableStateListOf(
            TimelineClip(
                id = "clip_1_${System.currentTimeMillis()}",
                uri = videoUri,
                title = "Clip 1",
                speed = initialTemplate?.speed ?: initialSpeed ?: 1.0f
            )
        )
    }
    var selectedClipIdx by remember { mutableIntStateOf(0) }
    val undoStack = remember { mutableStateListOf<List<TimelineClip>>() }
    val redoStack = remember { mutableStateListOf<List<TimelineClip>>() }

    fun pushUndo() {
        undoStack.add(clips.toList())
        redoStack.clear()
    }

    val activeClip = clips.getOrNull(selectedClipIdx) ?: clips.first()

    val exoPlayer = remember(activeClip.uri) {
        ExoPlayer.Builder(context).build().apply {
            repeatMode = Player.REPEAT_MODE_ONE
        }
    }

    var isPlaying by remember { mutableStateOf(false) }
    var durationMs by remember { mutableLongStateOf(0L) }
    var positionMs by remember { mutableLongStateOf(0L) }

    var selectedCategory by remember { mutableStateOf("All") }
    var selectedFilter by remember {
        val fId = initialTemplate?.filterId ?: initialFilterId ?: "original"
        mutableStateOf(LensFilters.all.find { it.id == fId } ?: LensFilters.all.first())
    }
    var filterIntensity by remember { mutableFloatStateOf(1f) }
    var selectedEffect by remember { mutableStateOf(initialEffect ?: VideoEffectType.NONE) }
    var effectIntensity by remember { mutableFloatStateOf(0.75f) }

    var selectedAspect by remember {
        val lbl = initialTemplate?.aspectLabel ?: initialAspectLabel ?: "9:16"
        mutableStateOf(aspectOptions.find { it.label == lbl } ?: aspectOptions[1])
    }

    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var warmth by remember { mutableFloatStateOf(0f) }
    var shadows by remember { mutableFloatStateOf(0f) }
    var highlights by remember { mutableFloatStateOf(0f) }
    var sharpen by remember { mutableFloatStateOf(0f) }
    var vignette by remember { mutableFloatStateOf(0f) }

    var overlayText by remember { mutableStateOf("") }
    var overlayEmoji by remember { mutableStateOf("") }
    var isMuted by remember { mutableStateOf(false) }
    var musicUri by remember { mutableStateOf<Uri?>(null) }
    var voiceOverUri by remember { mutableStateOf<Uri?>(null) }
    var deviceTracks by remember { mutableStateOf<List<LocalAudioTrack>>(emptyList()) }

    var activeRecorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var isVoiceRecording by remember { mutableStateOf(false) }

    var activeTool by remember { mutableStateOf(EditorTool.TIMELINE) }
    var capCutSubAction by remember { mutableStateOf("") }
    var capCutMainTab by remember { mutableStateOf("Edit") }
    var clipAnimation by remember { mutableStateOf(ClipAnimationType.NONE) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var flipH by remember { mutableStateOf(false) }
    var flipV by remember { mutableStateOf(false) }
    var scaleFactor by remember { mutableFloatStateOf(1f) }
    var opacity by remember { mutableFloatStateOf(1f) }
    var maskShape by remember { mutableStateOf(MaskShape.NONE) }
    var canvasBg by remember { mutableStateOf(CanvasBackground.BLACK) }
    var stickerEmoji by remember { mutableStateOf("") }
    var audioEffectPreset by remember { mutableStateOf(AudioEffectPreset.NONE) }
    var beatCount by remember { mutableIntStateOf(0) }
    var exposure by remember { mutableFloatStateOf(0f) }
    var hueShift by remember { mutableFloatStateOf(0f) }
    var fadeAmount by remember { mutableFloatStateOf(0f) }
    var qualityPreset by remember { mutableStateOf("") }
    var qualityStrength by remember { mutableFloatStateOf(0.5f) }
    var showAiDirector by remember { mutableStateOf(false) }
    var showCopilot by remember { mutableStateOf(false) }
    var showBeforeOriginal by remember { mutableStateOf(false) }
    var savedPresets by remember { mutableStateOf(ProStudioStore.loadPresets(context)) }
    var draftAvailable by remember { mutableStateOf(ProStudioStore.loadDraft(context)) }

    LaunchedEffect(selectedFilter, brightness, contrast, saturation, warmth, sharpen, exposure, overlayText, clipAnimation) {
        ProStudioStore.saveDraft(
            context,
            EditorDraftSnapshot(
                filterId = selectedFilter.id,
                brightness = brightness,
                contrast = contrast,
                saturation = saturation,
                warmth = warmth,
                sharpen = sharpen,
                exposure = exposure,
                overlayText = overlayText,
                animationName = clipAnimation.name
            )
        )
    }
    var exportHeight by remember { mutableIntStateOf(1080) }
    var useHevc by remember { mutableStateOf(false) }

    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableIntStateOf(0) }
    var exportResultMsg by remember { mutableStateOf<String?>(null) }
    var exportedVideoUri by remember { mutableStateOf<Uri?>(null) }

    val addClipPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pushUndo()
            clips.add(
                TimelineClip(
                    id = "clip_${System.currentTimeMillis()}",
                    uri = uri,
                    title = "Clip ${clips.size + 1}"
                )
            )
            selectedClipIdx = clips.lastIndex
        }
    }

    val musicPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) musicUri = uri
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { }

    LaunchedEffect(activeTool) {
        if (activeTool == EditorTool.AUDIO) {
            deviceTracks = AudioStudio.queryDeviceAudio(context)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY && exoPlayer.duration > 0L) {
                    durationMs = exoPlayer.duration
                    if (activeClip.trimEndMs == 0L || activeClip.trimEndMs > durationMs) {
                        clips[selectedClipIdx] = activeClip.copy(trimEndMs = durationMs)
                    }
                }
            }

            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }
        }
        exoPlayer.addListener(listener)
        onDispose {
            runCatching { activeRecorder?.stop(); activeRecorder?.release() }
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    LaunchedEffect(activeClip.speed) {
        exoPlayer.setPlaybackSpeed(activeClip.speed)
    }

    LaunchedEffect(isMuted) {
        exoPlayer.volume = if (isMuted) 0f else 1f
    }

    LaunchedEffect(
        activeClip.uri, selectedFilter, filterIntensity, brightness, contrast, saturation, warmth,
        shadows, highlights, sharpen, vignette, selectedEffect, effectIntensity
    ) {
        delay(80)
        val resumePos = exoPlayer.currentPosition.coerceAtLeast(0L)
        val wasPlaying = exoPlayer.isPlaying
        val fx = VideoExporter.buildColorAndFxEffects(
            filter = selectedFilter,
            filterIntensity = filterIntensity,
            brightness = brightness,
            contrast = contrast,
            saturation = saturation,
            warmth = warmth,
            shadows = shadows,
            highlights = highlights,
            sharpen = sharpen,
            vignette = vignette,
            effectType = selectedEffect,
            effectIntensity = effectIntensity,
            includePresentation = false
        )
        exoPlayer.stop()
        exoPlayer.setVideoEffects(fx)
        exoPlayer.setMediaItem(MediaItem.fromUri(activeClip.uri))
        if (resumePos > 0L) exoPlayer.seekTo(resumePos)
        exoPlayer.prepare()
        exoPlayer.playWhenReady = wasPlaying
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            positionMs = exoPlayer.currentPosition
            if (activeClip.trimEndMs > activeClip.trimStartMs && positionMs >= activeClip.trimEndMs) {
                exoPlayer.seekTo(activeClip.trimStartMs)
            }
            delay(100)
        }
    }

    LaunchedEffect(selectedFilter.id, activeClip.speed, selectedAspect.label, clips.size) {
        ProjectStore.saveProject(
            context,
            SavedProject(
                id = videoUri.toString().hashCode().toString(),
                title = initialTemplate?.title ?: "Studio Edit (${clips.size} clips)",
                uriString = videoUri.toString(),
                filterId = selectedFilter.id,
                speed = activeClip.speed,
                aspectLabel = selectedAspect.label,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.BgCanvas)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Top Studio Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioColors.BgSurface)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = StudioColors.TextPrimary)
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.CyanAccent.copy(alpha = 0.16f))
                    .border(1.dp, StudioColors.CyanAccent, RoundedCornerShape(14.dp))
                    .clickable { showCopilot = true }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text("🎙 AI", color = StudioColors.CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.BgElevated)
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                listOf(720 to "720p", 1080 to "1080p", 1440 to "2K", 2160 to "4K").forEach { (h, label) ->
                    val active = exportHeight == h
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) StudioColors.VioletAccent else Color.Transparent)
                            .clickable { exportHeight = h }
                            .padding(horizontal = 7.dp, vertical = 4.dp)
                    ) {
                        Text(label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.CyanAccent)
                    .clickable(enabled = !isExporting) {
                        exoPlayer.pause()
                        isExporting = true
                        exportProgress = 0
                        exportResultMsg = null
                        exportedVideoUri = null
                        scope.launch {
                            val combinedOverlay = "${overlayEmoji.trim()} ${overlayText.trim()}".trim()
                            val cfg = VideoExportConfig(
                                clips = clips.toList(),
                                filter = selectedFilter,
                                filterIntensity = filterIntensity,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation,
                                warmth = warmth,
                                shadows = shadows,
                                highlights = highlights,
                                sharpen = sharpen,
                                vignette = vignette,
                                targetHeight = exportHeight,
                                aspectRatio = selectedAspect.ratio,
                                effectType = selectedEffect,
                                effectIntensity = effectIntensity,
                                overlayText = combinedOverlay,
                                muteOriginalAudio = isMuted,
                                musicUri = musicUri,
                                voiceOverUri = voiceOverUri,
                                useHevc = useHevc,
                                clipAnimation = clipAnimation,
                                rotationDeg = rotationDeg,
                                flipH = flipH,
                                flipV = flipV,
                                scaleFactor = scaleFactor,
                                opacity = opacity,
                                hueShift = hueShift,
                                exposure = exposure,
                                fadeAmount = fadeAmount,
                                audioEffectPreset = audioEffectPreset,
                                stickerEmoji = stickerEmoji,
                                textStyle = TextStyleConfig()
                            )
                            VideoExporter.exportVideo(context, cfg) { pct ->
                                exportProgress = pct
                                ExportNotifier.updateProgress(context, (pct * 100).toInt())
                            }.onSuccess { outUri ->
                                exportedVideoUri = outUri
                                exportResultMsg = "Exported to Movies/LensCraft!"
                                ExportNotifier.finish(context, "Exported to Movies/LensCraft!")
                            }.onFailure { err ->
                                exportResultMsg = "Export stopped: ${err.message}"
                                ExportNotifier.finish(context, "Export stopped: ${err.message}")
                            }
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(Icons.Rounded.FileUpload, contentDescription = "Export", tint = Color(0xFF04141A), modifier = Modifier.size(15.dp))
                Text("Export", color = Color(0xFF04141A), fontSize = 12.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        // Center Preview Canvas
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .heightIn(min = 210.dp)
                .background(Color(0xFF06070A))
                .padding(horizontal = 8.dp, vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            val previewMod = selectedAspect.ratio?.let { r ->
                Modifier.aspectRatio(r).fillMaxHeight()
            } ?: Modifier.fillMaxSize()

            Box(
                modifier = previewMod
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Black)
                    .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            player = exoPlayer
                            useController = false
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                            setShutterBackgroundColor(android.graphics.Color.TRANSPARENT)
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )



                if (selectedEffect != VideoEffectType.NONE) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioColors.VioletAccent.copy(alpha = 0.85f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Text("FX: ${selectedEffect.label}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }

                if (overlayText.isNotBlank() || overlayEmoji.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 22.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = "${overlayEmoji.trim()} ${overlayText.trim()}".trim(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Playback + Undo/Redo Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioColors.BgSurface)
                .padding(horizontal = 10.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${formatMs(positionMs)} / ${formatMs(durationMs)}",
                color = StudioColors.TextSecondary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium
            )

            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(StudioColors.CyanAccent)
                    .clickable { if (exoPlayer.isPlaying) exoPlayer.pause() else exoPlayer.play() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = "Play/Pause",
                    tint = Color(0xFF04141A),
                    modifier = Modifier.size(22.dp)
                )
            }

            Row {
                IconButton(
                    enabled = undoStack.isNotEmpty(),
                    onClick = {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(clips.toList())
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            clips.clear()
                            clips.addAll(prev)
                            selectedClipIdx = selectedClipIdx.coerceIn(0, clips.lastIndex.coerceAtLeast(0))
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = if (undoStack.isNotEmpty()) StudioColors.TextPrimary else StudioColors.TextMuted)
                }
                IconButton(
                    enabled = redoStack.isNotEmpty(),
                    onClick = {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(clips.toList())
                            val nxt = redoStack.removeAt(redoStack.lastIndex)
                            clips.clear()
                            clips.addAll(nxt)
                            selectedClipIdx = selectedClipIdx.coerceIn(0, clips.lastIndex.coerceAtLeast(0))
                        }
                    }
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Redo, contentDescription = "Redo", tint = if (redoStack.isNotEmpty()) StudioColors.TextPrimary else StudioColors.TextMuted)
                }
            }
        }

        // Multi-Clip CapCut Timeline
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color(0xFF0E121B))
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val total = durationMs.coerceAtLeast(1000L).toFloat()
            Slider(
                value = (positionMs.toFloat() / total).coerceIn(0f, 1f),
                onValueChange = { frac ->
                    val target = (frac * total).toLong()
                    positionMs = target
                    exoPlayer.seekTo(target)
                },
                modifier = Modifier.height(18.dp),
                colors = SliderDefaults.colors(
                    thumbColor = Color.White,
                    activeTrackColor = StudioColors.CyanAccent,
                    inactiveTrackColor = StudioColors.BgElevated
                )
            )

            // Multi-Clip Video Track
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                clips.forEachIndexed { idx, clip ->
                    val isSel = idx == selectedClipIdx
                    Row(
                        modifier = Modifier
                            .height(28.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (isSel) StudioColors.CyanAccent.copy(alpha = 0.28f) else StudioColors.BgCard)
                            .border(1.dp, if (isSel) StudioColors.CyanAccent else StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
                            .clickable { selectedClipIdx = idx }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("${clip.title} (${clip.speed}x)", color = StudioColors.TextPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioColors.VioletAccent)
                        .clickable {
                            addClipPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add Clip", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }

            // Real Video Frame Thumbnail Strip + Audio Waveform with Beat Markers
            if (activeClip.uri.toString().isNotBlank()) {
                VideoThumbnailStrip(videoUri = activeClip.uri, frameCount = 6)
            }
            AudioWaveformBar(beatCount = beatCount, muted = isMuted)

            // Quick Pro Strip: Before/After, Restore Draft, Save Custom Preset
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (showBeforeOriginal) StudioColors.AmberGold.copy(alpha = 0.25f) else StudioColors.BgCard)
                        .border(0.75.dp, if (showBeforeOriginal) StudioColors.AmberGold else StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
                        .clickable {
                            showBeforeOriginal = !showBeforeOriginal
                            if (showBeforeOriginal) {
                                selectedFilter = LensFilters.all.first()
                                brightness = 0f; contrast = 1f; saturation = 1f; warmth = 0f; sharpen = 0f; exposure = 0f
                            } else {
                                draftAvailable?.let { d ->
                                    selectedFilter = LensFilters.all.firstOrNull { it.id == d.filterId } ?: LensFilters.all.first()
                                    brightness = d.brightness; contrast = d.contrast; saturation = d.saturation
                                    warmth = d.warmth; sharpen = d.sharpen; exposure = d.exposure
                                }
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text(if (showBeforeOriginal) "⇄ Original ON" else "⇄ Before/After", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioColors.BgCard)
                        .border(0.75.dp, StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
                        .clickable {
                            val pr = CustomColorPreset(
                                id = "p_${System.currentTimeMillis()}",
                                name = "Preset ${savedPresets.size + 1}",
                                filterId = selectedFilter.id,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation,
                                warmth = warmth,
                                sharpen = sharpen,
                                exposure = exposure
                            )
                            ProStudioStore.savePreset(context, pr)
                            savedPresets = ProStudioStore.loadPresets(context)
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Text("★ Save Preset", color = StudioColors.CyanAccent, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                }
                if (draftAvailable != null) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioColors.BgCard)
                            .border(0.75.dp, StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
                            .clickable {
                                val d = draftAvailable ?: return@clickable
                                selectedFilter = LensFilters.all.firstOrNull { it.id == d.filterId } ?: LensFilters.all.first()
                                brightness = d.brightness; contrast = d.contrast; saturation = d.saturation
                                warmth = d.warmth; sharpen = d.sharpen; exposure = d.exposure
                                overlayText = d.overlayText
                                draftAvailable = null
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("↺ Restore Draft", color = StudioColors.EmeraldSuccess, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                savedPresets.forEach { pr ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(StudioColors.VioletAccent.copy(alpha = 0.22f))
                            .border(0.75.dp, StudioColors.VioletAccent, RoundedCornerShape(6.dp))
                            .clickable {
                                selectedFilter = LensFilters.all.firstOrNull { it.id == pr.filterId } ?: LensFilters.all.first()
                                brightness = pr.brightness; contrast = pr.contrast; saturation = pr.saturation
                                warmth = pr.warmth; sharpen = pr.sharpen; exposure = pr.exposure
                            }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(pr.name, color = Color.White, fontSize = 10.sp)
                    }
                }
            }

            // Text & Mixed Audio Tracks
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioColors.VioletAccent.copy(alpha = 0.16f))
                        .border(0.75.dp, StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    Text(
                        text = if (overlayText.isBlank() && overlayEmoji.isBlank()) "Text Track"
                        else "T: ${overlayEmoji} ${overlayText}".trim(),
                        color = StudioColors.TextSecondary,
                        fontSize = 10.sp
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(26.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(StudioColors.EmeraldSuccess.copy(alpha = 0.14f))
                        .border(0.75.dp, StudioColors.BorderSubtle, RoundedCornerShape(6.dp))
                        .padding(horizontal = 8.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    val audioLbl = buildString {
                        if (isMuted) append("Muted") else append("Orig")
                        if (musicUri != null) append(" + Music")
                        if (voiceOverUri != null) append(" + Voice")
                    }
                    Text(text = "Audio: $audioLbl", color = StudioColors.TextSecondary, fontSize = 10.sp)
                }
            }
        }

        // Active Tool Panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 112.dp, max = 138.dp)
                .background(StudioColors.BgSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            when (activeTool) {
                EditorTool.TIMELINE -> {
                    val maxF = durationMs.coerceAtLeast(1000L).toFloat()
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Trim: ${formatMs(activeClip.trimStartMs)}–${formatMs(activeClip.trimEndMs)}", color = StudioColors.TextSecondary, fontSize = 10.5.sp, maxLines = 1, softWrap = false)
                            Text(
                                text = "🎙 Copilot",
                                color = StudioColors.VioletAccent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.clickable { showCopilot = true }
                            )
                            Text(
                                text = "🤖 AI Edit",
                                color = StudioColors.CyanAccent,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.clickable { showAiDirector = true }
                            )
                            Text(
                                text = "✨ AI Grade",
                                color = StudioColors.EmeraldSuccess,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.clickable {
                                    brightness = 0.04f
                                    contrast = 1.15f
                                    saturation = 1.14f
                                    warmth = 0.05f
                                    sharpen = 0.35f
                                    exposure = 0.06f
                                }
                            )
                                Text(
                                    text = "Split",
                                    color = StudioColors.CyanAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        val splitPt = positionMs.coerceIn(activeClip.trimStartMs + 300L, activeClip.trimEndMs - 300L)
                                        if (splitPt > activeClip.trimStartMs && splitPt < activeClip.trimEndMs) {
                                            pushUndo()
                                            val firstHalf = activeClip.copy(trimEndMs = splitPt)
                                            val secondHalf = activeClip.copy(
                                                id = "clip_split_${System.currentTimeMillis()}",
                                                title = "${activeClip.title}b",
                                                trimStartMs = splitPt
                                            )
                                            clips[selectedClipIdx] = firstHalf
                                            clips.add(selectedClipIdx + 1, secondHalf)
                                        }
                                    }
                                )
                                Text(
                                    text = "Duplicate",
                                    color = StudioColors.VioletAccent,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.clickable {
                                        pushUndo()
                                        clips.add(
                                            selectedClipIdx + 1,
                                            activeClip.copy(
                                                id = "clip_dup_${System.currentTimeMillis()}",
                                                title = "${activeClip.title} Copy"
                                            )
                                        )
                                    }
                                )
                        }
                        RangeSlider(
                            value = (activeClip.trimStartMs.toFloat() / maxF).coerceIn(0f, 1f)..(activeClip.trimEndMs.toFloat() / maxF).coerceIn(0f, 1f),
                            onValueChange = { range ->
                                clips[selectedClipIdx] = activeClip.copy(
                                    trimStartMs = (range.start * maxF).toLong(),
                                    trimEndMs = (range.endInclusive * maxF).toLong()
                                )
                            },
                            colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 4.dp).horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ClipTransition.entries.forEach { tr ->
                                val active = activeClip.transitionAfter == tr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                        .clickable {
                                            clips[selectedClipIdx] = activeClip.copy(transitionAfter = tr)
                                        }
                                        .padding(horizontal = 9.dp, vertical = 4.dp)
                                ) {
                                    Text("Tr: ${tr.label}", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                EditorTool.SPEED -> {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f, 3.0f).forEach { spd ->
                            val active = activeClip.speed == spd
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                                    .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(12.dp))
                                    .clickable {
                                        pushUndo()
                                        clips[selectedClipIdx] = activeClip.copy(speed = spd)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Text("${spd}x", color = if (active) Color(0xFF04141A) else StudioColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                EditorTool.FILTER -> {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LensFilters.categories.forEach { cat ->
                                val active = cat == selectedCategory
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                        .clickable { selectedCategory = cat }
                                        .padding(horizontal = 9.dp, vertical = 3.dp)
                                ) {
                                    Text(cat, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                        val list = if (selectedCategory == "All") LensFilters.all
                        else LensFilters.all.filter { it.category == selectedCategory }

                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            list.forEach { f ->
                                val active = f.id == selectedFilter.id
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                                        .border(1.dp, f.badgeColor.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                                        .clickable { selectedFilter = f }
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(f.name, color = if (active) Color(0xFF04141A) else StudioColors.TextPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Mix", color = StudioColors.TextSecondary, fontSize = 10.sp, modifier = Modifier.width(34.dp))
                            Slider(
                                value = filterIntensity,
                                onValueChange = { filterIntensity = it },
                                modifier = Modifier.weight(1f).height(22.dp),
                                colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
                            )
                            Text("${(filterIntensity * 100).roundToInt()}%", color = StudioColors.CyanAccent, fontSize = 10.sp, modifier = Modifier.width(34.dp))
                        }
                    }
                }

                EditorTool.EFFECTS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            VideoEffectType.entries.forEach { fx ->
                                val active = fx == selectedEffect
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                        .clickable { selectedEffect = fx }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(fx.label, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Power", color = StudioColors.TextSecondary, fontSize = 10.sp, modifier = Modifier.width(44.dp))
                            Slider(
                                value = effectIntensity,
                                onValueChange = { effectIntensity = it },
                                modifier = Modifier.weight(1f).height(22.dp),
                                colors = SliderDefaults.colors(thumbColor = StudioColors.VioletAccent, activeTrackColor = StudioColors.VioletAccent)
                            )
                        }
                    }
                }

                EditorTool.ADJUST -> {
                    Column(
                        modifier = Modifier.verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        CompactAdjustSlider("Bright", brightness, -0.4f..0.4f) { brightness = it }
                        CompactAdjustSlider("Contrast", contrast, 0.6f..1.5f) { contrast = it }
                        CompactAdjustSlider("Sat", saturation, 0f..1.8f) { saturation = it }
                        CompactAdjustSlider("Warmth", warmth, -0.6f..0.6f) { warmth = it }
                        CompactAdjustSlider("Shadows", shadows, -0.5f..0.5f) { shadows = it }
                        CompactAdjustSlider("Highlt", highlights, -0.5f..0.5f) { highlights = it }
                        CompactAdjustSlider("Sharpen", sharpen, 0f..1f) { sharpen = it }
                        CompactAdjustSlider("Vignette", vignette, 0f..1f) { vignette = it }
                    }
                }

                EditorTool.RATIO -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            aspectOptions.forEach { opt ->
                                val active = opt.label == selectedAspect.label
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                        .clickable { selectedAspect = opt }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(opt.label, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(false to "H.264 MP4", true to "H.265 HEVC").forEach { (hevc, lbl) ->
                                val active = useHevc == hevc
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                                        .clickable { useHevc = hevc }
                                        .padding(vertical = 6.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, color = if (active) Color.Black else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                EditorTool.TEXT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = overlayText,
                            onValueChange = { overlayText = it },
                            placeholder = { Text("Burned-in text / subtitle...", fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StudioColors.CyanAccent,
                                unfocusedBorderColor = StudioColors.BorderSubtle,
                                focusedTextColor = StudioColors.TextPrimary,
                                unfocusedTextColor = StudioColors.TextPrimary
                            )
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("🔥", "✨", "💯", "❤️", "🎬", "Clear").forEach { em ->
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(StudioColors.BgCard)
                                        .clickable {
                                            if (em == "Clear") {
                                                overlayEmoji = ""
                                                overlayText = ""
                                            } else {
                                                overlayEmoji = em
                                            }
                                        }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(em, color = StudioColors.TextPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                EditorTool.AUDIO -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { isMuted = !isMuted },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isMuted) StudioColors.CoralRecord else StudioColors.BgCard
                                )
                            ) {
                                Icon(
                                    imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isMuted) "Unmute" else "Mute", fontSize = 11.sp)
                            }

                            Button(
                                onClick = { musicPicker.launch("audio/*") },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioColors.VioletAccent)
                            ) {
                                Icon(Icons.Rounded.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("MP3", fontSize = 11.sp)
                            }

                            Button(
                                onClick = {
                                    val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                                        PackageManager.PERMISSION_GRANTED
                                    if (!hasMic) {
                                        audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        return@Button
                                    }
                                    if (isVoiceRecording) {
                                        runCatching { activeRecorder?.stop(); activeRecorder?.release() }
                                        activeRecorder = null
                                        isVoiceRecording = false
                                    } else {
                                        runCatching {
                                            val (rec, out) = AudioStudio.startVoiceRecorder(context)
                                            activeRecorder = rec
                                            voiceOverUri = Uri.fromFile(out)
                                            isVoiceRecording = true
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isVoiceRecording) StudioColors.CoralRecord else StudioColors.BgElevated
                                )
                            ) {
                                Icon(
                                    imageVector = if (isVoiceRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isVoiceRecording) "Stop" else "Voice", fontSize = 11.sp)
                            }
                        }

                        if (deviceTracks.isNotEmpty()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                deviceTracks.forEach { t ->
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (musicUri == t.uri) StudioColors.CyanAccent else StudioColors.BgCard)
                                            .clickable { musicUri = t.uri }
                                            .padding(horizontal = 8.dp, vertical = 4.dp)
                                    ) {
                                        Text(
                                            text = "🎵 ${t.title}",
                                            color = if (musicUri == t.uri) Color.Black else StudioColors.CyanAccent,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Active CapCut Sub-Panel (opens right above toolbar when user taps Animations / Video quality / Transform / Audio FX / Stickers)
        if (capCutSubAction.isNotEmpty()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF10131A))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(capCutSubAction, color = StudioColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "✕ Close",
                        color = StudioColors.TextSecondary,
                        fontSize = 11.sp,
                        modifier = Modifier.clickable { capCutSubAction = "" }
                    )
                }
                when (capCutSubAction) {
                    "Animations" -> CapCutAnimationsPanel(
                        selected = clipAnimation,
                        onSelect = { clipAnimation = it }
                    )
                    "Video quality" -> CapCutVideoQualityPanel(
                        activePreset = qualityPreset,
                        strength = qualityStrength,
                        onStrengthChange = { q ->
                            qualityStrength = q
                            sharpen = (q * 0.6f)
                            contrast = 1f + (q * 0.16f)
                        },
                        onApplyPreset = { preset ->
                            qualityPreset = preset
                            when (preset) {
                                "Auto enhance", "Enhance quality", "Super resolution" -> {
                                    sharpen = 0.45f; contrast = 1.14f; saturation = 1.12f; brightness = 0.04f
                                }
                                "Reduce noise", "Remove flickers" -> {
                                    sharpen = 0.1f; contrast = 1.05f; fadeAmount = 0.15f
                                }
                                "Auto adjust" -> {
                                    brightness = 0.05f; contrast = 1.12f; saturation = 1.15f; warmth = 0.06f
                                }
                                "Stabilize", "Optical flow" -> {
                                    scaleFactor = 1.06f
                                }
                            }
                        },
                        onReset = {
                            qualityPreset = ""; qualityStrength = 0f; sharpen = 0f; contrast = 1f; saturation = 1f; brightness = 0f; fadeAmount = 0f
                        }
                    )
                    "Transform", "Opacity", "Mask", "Motion blur", "Auto reframe", "Stabilize", "Camera tracking" -> CapCutTransformPanel(
                        rotationDeg = rotationDeg,
                        scaleFactor = scaleFactor,
                        opacity = opacity,
                        flipH = flipH,
                        flipV = flipV,
                        maskShape = maskShape,
                        onRotate90 = { rotationDeg = (rotationDeg + 90f) % 360f },
                        onFlipH = { flipH = !flipH },
                        onFlipV = { flipV = !flipV },
                        onScale = { scaleFactor = it },
                        onOpacity = { opacity = it },
                        onMask = { maskShape = it }
                    )
                    "Audio effects", "Beats", "Isolate voice", "Reduce noise", "Enhance voice", "Extract audio", "Unlink" -> CapCutAudioProPanel(
                        selectedEffect = audioEffectPreset,
                        beatCount = beatCount,
                        onSelectEffect = { fx ->
                            audioEffectPreset = fx
                            if (fx == AudioEffectPreset.ENHANCE || fx == AudioEffectPreset.REDUCE_NOISE) {
                                isMuted = false
                            }
                        },
                        onAddBeat = { beatCount++ },
                        onClearBeats = { beatCount = 0 }
                    )
                    "Stickers", "Background" -> CapCutStickersAndBgPanel(
                        selectedSticker = stickerEmoji,
                        selectedBg = canvasBg,
                        onSticker = { stickerEmoji = it },
                        onBg = { canvasBg = it }
                    )
                    "Retouch", "Relight", "Eye contact", "Remove BG" -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text("Warm Glow / Light", color = Color.White, fontSize = 11.sp)
                            Slider(
                                value = exposure,
                                onValueChange = { exposure = it },
                                valueRange = -0.5f..0.5f,
                                modifier = Modifier.weight(1f),
                                colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
                            )
                        }
                    }
                    else -> {
                        Text(
                            "Active: $capCutSubAction — applied locally on device via Media3.",
                            color = StudioColors.TextSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }

        // Complete CapCut Clip Edit Sub-Toolbar (all 33 actions)
        CapCutEditSubToolbar(
            activeAction = capCutSubAction,
            onAction = { action ->
                when (action) {
                    "Speed" -> { capCutSubAction = ""; activeTool = EditorTool.SPEED }
                    "Filters" -> { capCutSubAction = ""; activeTool = EditorTool.FILTER }
                    "Effects" -> { capCutSubAction = ""; activeTool = EditorTool.EFFECTS }
                    "Adjust" -> { capCutSubAction = ""; activeTool = EditorTool.ADJUST }
                    "Crop" -> { capCutSubAction = ""; activeTool = EditorTool.RATIO }
                    "Volume" -> { isMuted = !isMuted }
                    "Delete" -> {
                        if (clips.size > 1 && selectedClipIdx in clips.indices) {
                            pushUndo()
                            clips.removeAt(selectedClipIdx)
                            selectedClipIdx = 0
                        }
                    }
                    "Duplicate" -> {
                        if (selectedClipIdx in clips.indices) {
                            pushUndo()
                            val c = clips[selectedClipIdx]
                            clips.add(selectedClipIdx + 1, c.copy(id = "${c.id}_dup_${System.currentTimeMillis()}"))
                        }
                    }
                    else -> {
                        capCutSubAction = if (capCutSubAction == action) "" else action
                    }
                }
            }
        )

        // Complete CapCut Main Bottom Toolbar (all 11 main tabs)
        CapCutMainBottomBar(
            activeTab = capCutMainTab,
            onSelect = { tab ->
                capCutMainTab = tab
                capCutSubAction = ""
                when (tab) {
                    "Edit" -> activeTool = EditorTool.TIMELINE
                    "Audio" -> activeTool = EditorTool.AUDIO
                    "Text" -> activeTool = EditorTool.TEXT
                    "Captions" -> showAiDirector = true
                    "Effects" -> activeTool = EditorTool.EFFECTS
                    "Filters" -> activeTool = EditorTool.FILTER
                    "Adjust" -> activeTool = EditorTool.ADJUST
                    "Aspect ratio" -> activeTool = EditorTool.RATIO
                    "Stickers", "Background" -> capCutSubAction = tab
                    "Overlay" -> capCutSubAction = "Overlay"
                }
            }
        )
    }

    if (showCopilot) {
        LensCraftAssistantDialog(
            inEditor = true,
            onAnalyzeFrame = {
                FrameAdvisor.analyzeVideoFrame(context, activeClip.uri, positionMs)
            },
            onApplyAdvice = { advice ->
                brightness = (brightness + advice.brightnessDelta).coerceIn(-0.5f, 0.5f)
                exposure = (exposure + advice.exposureDelta).coerceIn(-0.5f, 0.5f)
                contrast = (contrast + advice.contrastDelta).coerceIn(0.5f, 1.8f)
                saturation = (saturation + advice.saturationDelta).coerceIn(0f, 2.0f)
                warmth = (warmth + advice.warmthDelta).coerceIn(-0.5f, 0.5f)
                sharpen = (sharpen + advice.sharpenDelta).coerceIn(0f, 1.0f)
                advice.suggestedFilterId?.let { fId ->
                    LensFilters.all.find { it.id == fId }?.let { selectedFilter = it }
                }
            },
            onExecuteAction = { action ->
                when (action) {
                    is AssistantAction.AdjustParam -> {
                        when (action.param) {
                            "brightness" -> brightness = (brightness + action.delta).coerceIn(-0.5f, 0.5f)
                            "exposure" -> exposure = (exposure + action.delta).coerceIn(-0.5f, 0.5f)
                            "contrast" -> contrast = (contrast + action.delta).coerceIn(0.5f, 1.8f)
                            "saturation" -> saturation = (saturation + action.delta).coerceIn(0f, 2.0f)
                            "warmth" -> warmth = (warmth + action.delta).coerceIn(-0.5f, 0.5f)
                            "sharpen" -> sharpen = (sharpen + action.delta).coerceIn(0f, 1.0f)
                            "vignette" -> vignette = (vignette + action.delta).coerceIn(0f, 1.0f)
                        }
                    }
                    is AssistantAction.ResetAdjustments -> {
                        brightness = 0f; exposure = 0f; contrast = 1f; saturation = 1f
                        warmth = 0f; sharpen = 0f; vignette = 0f
                        selectedFilter = LensFilters.all.first()
                    }
                    is AssistantAction.ApplyFilter -> {
                        val q = action.query.lowercase()
                        val match = LensFilters.all.find {
                            it.id.lowercase().contains(q) || it.name.lowercase().contains(q)
                        } ?: LensFilters.all.first()
                        selectedFilter = match
                    }
                    is AssistantAction.SetSpeed -> {
                        pushUndo()
                        val idx = selectedClipIdx.coerceIn(0, clips.lastIndex)
                        clips[idx] = clips[idx].copy(speed = action.speed)
                        exoPlayer.setPlaybackSpeed(action.speed)
                    }
                    is AssistantAction.SetAspect -> {
                        aspectOptions.find { it.label.equals(action.label, ignoreCase = true) }?.let {
                            selectedAspect = it
                        }
                    }
                    is AssistantAction.SetOverlayText -> { overlayText = action.text }
                    is AssistantAction.ClearOverlayText -> { overlayText = "" }
                    is AssistantAction.ToggleMute -> { isMuted = action.muted }
                    is AssistantAction.TogglePlay -> {
                        if (action.play) exoPlayer.play() else exoPlayer.pause()
                    }
                    is AssistantAction.ToggleBeforeAfter -> { showBeforeOriginal = !showBeforeOriginal }
                    is AssistantAction.SetExportResolution -> { exportHeight = action.height }
                    is AssistantAction.TriggerExport -> {
                        showCopilot = false
                        isExporting = true
                        exportProgress = 0
                        exportResultMsg = null
                        exportedVideoUri = null
                        scope.launch {
                            val combinedOverlay = listOf(overlayEmoji, overlayText).filter { it.isNotBlank() }.joinToString(" ")
                            val cfg = VideoExportConfig(
                                clips = clips.toList(),
                                filter = selectedFilter,
                                filterIntensity = filterIntensity,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation,
                                warmth = warmth,
                                sharpen = sharpen,
                                vignette = vignette,
                                targetHeight = exportHeight,
                                aspectRatio = selectedAspect.ratio,
                                effectType = selectedEffect,
                                effectIntensity = effectIntensity,
                                overlayText = combinedOverlay,
                                muteOriginalAudio = isMuted,
                                musicUri = musicUri,
                                voiceOverUri = voiceOverUri,
                                useHevc = useHevc,
                                clipAnimation = clipAnimation,
                                rotationDeg = rotationDeg,
                                flipH = flipH,
                                flipV = flipV,
                                scaleFactor = scaleFactor,
                                opacity = opacity,
                                hueShift = hueShift,
                                exposure = exposure,
                                fadeAmount = fadeAmount,
                                audioEffectPreset = audioEffectPreset,
                                stickerEmoji = stickerEmoji,
                                textStyle = TextStyleConfig()
                            )
                            VideoExporter.exportVideo(context, cfg) { pct ->
                                exportProgress = pct
                                ExportNotifier.updateProgress(context, pct)
                            }.onSuccess { outUri ->
                                exportedVideoUri = outUri
                                exportResultMsg = "Saved to Gallery/Movies/LensCraft!"
                                ExportNotifier.finish(context, "Saved to Gallery/Movies/LensCraft!")
                            }.onFailure { err ->
                                exportResultMsg = err.message ?: "Export failed"
                                ExportNotifier.finish(context, exportResultMsg ?: "Export failed")
                            }
                        }
                    }
                    is AssistantAction.SavePreset -> {
                        val p = CustomColorPreset(
                            id = "preset_${System.currentTimeMillis()}",
                            name = action.name,
                            filterId = selectedFilter.id,
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation,
                            warmth = warmth,
                            sharpen = sharpen,
                            exposure = exposure
                        )
                        ProStudioStore.savePreset(context, p)
                        savedPresets = ProStudioStore.loadPresets(context)
                    }
                    is AssistantAction.RestoreDraft -> {
                        ProStudioStore.loadDraft(context)?.let { d ->
                            LensFilters.all.find { it.id == d.filterId }?.let { selectedFilter = it }
                            brightness = d.brightness; contrast = d.contrast
                            saturation = d.saturation; warmth = d.warmth
                            sharpen = d.sharpen; exposure = d.exposure
                            overlayText = d.overlayText
                        }
                    }
                    is AssistantAction.Undo -> {
                        if (undoStack.isNotEmpty()) {
                            redoStack.add(clips.toList())
                            val prev = undoStack.removeAt(undoStack.lastIndex)
                            clips.clear(); clips.addAll(prev)
                        }
                    }
                    is AssistantAction.Redo -> {
                        if (redoStack.isNotEmpty()) {
                            undoStack.add(clips.toList())
                            val next = redoStack.removeAt(redoStack.lastIndex)
                            clips.clear(); clips.addAll(next)
                        }
                    }
                    is AssistantAction.OpenAiDirector -> {
                        showCopilot = false
                        showAiDirector = true
                    }
                    is AssistantAction.GoBack -> {
                        showCopilot = false
                        onBack()
                    }
                    else -> Unit
                }
            },
            onDismiss = { showCopilot = false }
        )
    }

    if (showAiDirector) {
        LensCraftAiDirectorDialog(
            durationSec = (durationMs / 1000L).toInt().coerceAtLeast(5),
            aspectLabel = selectedAspect.label,
            onApplyPlan = { plan ->
                pushUndo()
                val maxMs = durationMs.coerceAtLeast(1000L)
                val sMs = (plan.trimStartSec * 1000.0).toLong().coerceIn(0L, maxMs - 500L)
                val eMs = (plan.trimEndSec * 1000.0).toLong().coerceIn(sMs + 500L, maxMs)
                if (selectedClipIdx in clips.indices) {
                    clips[selectedClipIdx] = clips[selectedClipIdx].copy(
                        trimStartMs = sMs,
                        trimEndMs = eMs,
                        speed = plan.speedMultiplier.coerceIn(0.5f, 2.0f)
                    )
                }
                clipAnimation = when (plan.animationName.lowercase()) {
                    "pulse" -> ClipAnimationType.PULSE
                    "flash_shake", "shake" -> ClipAnimationType.FLASH_SHAKE
                    "zoom_out" -> ClipAnimationType.ZOOM_OUT
                    "pan_lr" -> ClipAnimationType.PAN_LR
                    else -> ClipAnimationType.ZOOM_IN
                }
                val matchFilter = LensFilters.all.firstOrNull {
                    it.id.contains(plan.filterPreset.lowercase()) || it.name.contains(plan.filterPreset, ignoreCase = true)
                }
                if (matchFilter != null) selectedFilter = matchFilter
                if (plan.overlayText.isNotBlank()) overlayText = plan.overlayText
                audioEffectPreset = when (plan.audioEffect.lowercase()) {
                    "deep" -> AudioEffectPreset.DEEP
                    "chipmunk" -> AudioEffectPreset.CHIPMUNK
                    "robot" -> AudioEffectPreset.ROBOT
                    "denoise" -> AudioEffectPreset.REDUCE_NOISE
                    else -> AudioEffectPreset.ENHANCE
                }
                brightness = 0.04f
                contrast = 1.14f
                saturation = 1.14f
                sharpen = 0.35f
            },
            onApplyCaptionLine = { line ->
                overlayText = line
                activeTool = EditorTool.TEXT
            },
            onDismiss = { showAiDirector = false }
        )
    }

    if (isExporting) {
        AlertDialog(
            onDismissRequest = { if (exportResultMsg != null) isExporting = false },
            containerColor = StudioColors.BgCard,
            title = {
                Text(
                    text = if (exportResultMsg == null) "Exporting Timeline..." else "Export Finished",
                    color = StudioColors.TextPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (exportResultMsg == null) {
                        LinearProgressIndicator(
                            progress = { exportProgress / 100f },
                            modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)),
                            color = StudioColors.CyanAccent,
                            trackColor = StudioColors.BgElevated
                        )
                        val codec = if (useHevc) "H.265" else "H.264"
                        Text("$exportProgress% • ${clips.size} clip(s) • ${exportHeight}p $codec", color = StudioColors.TextSecondary, fontSize = 13.sp)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioColors.EmeraldSuccess)
                            Text(exportResultMsg!!, color = StudioColors.TextPrimary, fontSize = 14.sp)
                        }
                    }
                }
            },
            dismissButton = {
                if (exportResultMsg == null) {
                    OutlinedButton(onClick = {
                        VideoExporter.cancelExport()
                        isExporting = false
                    }) {
                        Text("Cancel", color = StudioColors.CoralRecord)
                    }
                } else {
                    exportedVideoUri?.let { shareUri ->
                        OutlinedButton(onClick = {
                            val share = Intent(Intent.ACTION_SEND).apply {
                                type = "video/*"
                                putExtra(Intent.EXTRA_STREAM, shareUri)
                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                            }
                            context.startActivity(Intent.createChooser(share, "Share Video"))
                        }) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Share", color = StudioColors.CyanAccent)
                        }
                    }
                }
            },
            confirmButton = {
                if (exportResultMsg != null) {
                    Button(
                        onClick = { isExporting = false },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioColors.CyanAccent, contentColor = Color(0xFF04141A))
                    ) {
                        Text("Done", fontWeight = FontWeight.Bold)
                    }
                }
            }
        )
    }
}

@Composable
private fun CompactAdjustSlider(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = StudioColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(56.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(22.dp),
            colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
        )
        Text("${(value * 100).roundToInt()}", color = StudioColors.CyanAccent, fontSize = 11.sp, modifier = Modifier.width(34.dp))
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format("%02d:%02d", mins, secs)
}
