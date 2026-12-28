package com.lenscraft.studio.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.text.style.BackgroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import androidx.annotation.OptIn
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast
import androidx.media3.effect.HslAdjustment
import androidx.media3.effect.MatrixTransformation
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.OverlaySettings
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbAdjustment
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.SpeedChangeEffect
import androidx.media3.effect.TextOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs
import kotlin.math.sin

enum class VideoEffectType(val label: String, val category: String) {
    NONE("None", "Basic"),
    GLITCH("Glitch RGB", "Motion"),
    SHAKE("Shake", "Motion"),
    FLASH("Flash", "Transition"),
    MOTION_BLUR("Motion Blur", "Motion"),
    NEON("Neon Glow", "Color"),
    LIGHT_LEAK("Light Leak", "Cinema"),
    FILM("Film Grain", "Retro"),
    RETRO("Retro VHS", "Retro"),
    ZOOM_3D("3D Zoom", "Motion"),
    PARTICLE("Sparkles", "Overlay")
}

enum class ClipTransition(val label: String) {
    NONE("Cut"),
    FADE("Fade"),
    FLASH("Flash"),
    ZOOM("Zoom"),
    BLUR("Blur"),
    GLITCH("Glitch")
}

data class TimelineClip(
    val id: String,
    val uri: Uri,
    val title: String,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = 0L,
    val speed: Float = 1.0f,
    val transitionAfter: ClipTransition = ClipTransition.NONE
)

data class VideoExportConfig(
    val clips: List<TimelineClip>,
    val filter: LensFilter,
    val filterIntensity: Float = 1f,
    val brightness: Float = 0f,
    val contrast: Float = 1f,
    val saturation: Float = 1f,
    val warmth: Float = 0f,
    val shadows: Float = 0f,
    val highlights: Float = 0f,
    val sharpen: Float = 0f,
    val vignette: Float = 0f,
    val targetHeight: Int = 1080,
    val aspectRatio: Float? = null,
    val effectType: VideoEffectType = VideoEffectType.NONE,
    val effectIntensity: Float = 0.7f,
    val overlayText: String = "",
    val muteOriginalAudio: Boolean = false,
    val musicUri: Uri? = null,
    val voiceOverUri: Uri? = null,
    val useHevc: Boolean = false,
    val clipAnimation: ClipAnimationType = ClipAnimationType.NONE,
    val rotationDeg: Float = 0f,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
    val scaleFactor: Float = 1f,
    val opacity: Float = 1f,
    val hueShift: Float = 0f,
    val exposure: Float = 0f,
    val fadeAmount: Float = 0f,
    val audioEffectPreset: AudioEffectPreset = AudioEffectPreset.NONE,
    val stickerEmoji: String = "",
    val textStyle: TextStyleConfig = TextStyleConfig()
)

object VideoExporter {
    @Volatile
    private var activeTransformer: Transformer? = null
    @Volatile
    private var cancelled = false

    fun cancelExport() {
        cancelled = true
        activeTransformer?.cancel()
    }

    /**
     * Builds real GPU Media3 Effects used identically by BOTH live ExoPlayer preview
     * and final MP4 Transformer export (Brightness, Contrast, HSL, RGB Warmth/Tint, FX).
     */
    @OptIn(UnstableApi::class)
    fun buildColorAndFxEffects(
        filter: LensFilter,
        filterIntensity: Float,
        brightness: Float,
        contrast: Float,
        saturation: Float,
        warmth: Float,
        shadows: Float = 0f,
        highlights: Float = 0f,
        sharpen: Float = 0f,
        vignette: Float = 0f,
        effectType: VideoEffectType,
        effectIntensity: Float,
        transitionIn: ClipTransition = ClipTransition.NONE,
        includePresentation: Boolean = false,
        aspectRatio: Float? = null,
        targetHeight: Int = 1080,
        overlayText: String = ""
    ): List<Effect> = buildList {
        val tInt = filterIntensity.coerceIn(0f, 1f)
        val effBright = (filter.brightness * tInt + brightness).coerceIn(-0.9f, 0.9f)
        val effContrast = (((1f + (filter.contrast - 1f) * tInt) * contrast) - 1f).coerceIn(-0.9f, 0.9f)
        val effSat = (((1f + (filter.saturation - 1f) * tInt) * saturation) - 1f) * 100f
        val effWarmth = filter.warmth * tInt + warmth

        if (effBright != 0f) add(Brightness(effBright))
        if (effContrast != 0f) add(Contrast(effContrast))
        if (effSat != 0f || filter.hueShift != 0f) {
            add(
                HslAdjustment.Builder()
                    .adjustHue(filter.hueShift.coerceIn(-180f, 180f))
                    .adjustSaturation(effSat.coerceIn(-100f, 100f))
                    .build()
            )
        }

        val rScale = (1f + (filter.tintR - 1f) * tInt + effWarmth * 0.14f).coerceIn(0.55f, 1.45f)
        val gScale = (1f + (filter.tintG - 1f) * tInt + effWarmth * 0.04f).coerceIn(0.55f, 1.45f)
        val bScale = (1f + (filter.tintB - 1f) * tInt - effWarmth * 0.14f).coerceIn(0.55f, 1.45f)
        if (abs(rScale - 1f) > 0.01f || abs(gScale - 1f) > 0.01f || abs(bScale - 1f) > 0.01f) {
            add(
                RgbAdjustment.Builder()
                    .setRedScale(rScale)
                    .setGreenScale(gScale)
                    .setBlueScale(bScale)
                    .build()
            )
        }

        val glEffect = StudioGlEffect(
            vignette = vignette,
            shadows = shadows,
            highlights = highlights,
            sharpen = sharpen,
            effectType = effectType,
            effectIntensity = effectIntensity,
            transitionIn = transitionIn
        )
        if (vignette > 0.01f || abs(shadows) > 0.01f || abs(highlights) > 0.01f ||
            sharpen > 0.01f || effectType != VideoEffectType.NONE || transitionIn != ClipTransition.NONE
        ) {
            add(glEffect)
        }

                if (overlayText.isNotBlank()) {
            val span = SpannableString(overlayText.trim()).apply {
                setSpan(ForegroundColorSpan(Color.WHITE), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            val settings = OverlaySettings.Builder()
                .setOverlayFrameAnchor(0f, -0.75f)
                .build()
            val textOverlay = TextOverlay.createStaticTextOverlay(span, settings)
            add(OverlayEffect(listOf(textOverlay)))
        }

        if (includePresentation) {
            aspectRatio?.let { ratio ->
                add(
                    Presentation.createForAspectRatio(
                        ratio,
                        Presentation.LAYOUT_SCALE_TO_FIT_WITH_CROP
                    )
                )
            }
            add(Presentation.createForHeight(targetHeight))
        }
    }

    @OptIn(UnstableApi::class)
    suspend fun exportVideo(
        context: Context,
        config: VideoExportConfig,
        onProgress: (Int) -> Unit
    ): Result<Uri> = withContext(Dispatchers.Main) {
        runCatching {
            require(config.clips.isNotEmpty()) { "No video clips in timeline" }
            cancelled = false
            val tempOut = File(context.cacheDir, "lenscraft_export_${System.currentTimeMillis()}.mp4")
            if (tempOut.exists()) tempOut.delete()

            // Build Multi-Clip Video Sequence with per-clip trim, speed, and GLSL transition
            val editedClips = config.clips.mapIndexed { idx, clip ->
                val miBuilder = MediaItem.Builder().setUri(clip.uri)
                if (clip.trimEndMs > clip.trimStartMs && clip.trimEndMs > 0L) {
                    miBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.trimStartMs)
                            .setEndPositionMs(clip.trimEndMs)
                            .build()
                    )
                }

                val transIn = if (idx > 0) config.clips[idx - 1].transitionAfter else ClipTransition.NONE
                val clipVideoEffects = buildColorAndFxEffects(
                    filter = config.filter,
                    filterIntensity = config.filterIntensity,
                    brightness = config.brightness,
                    contrast = config.contrast,
                    saturation = config.saturation,
                    warmth = config.warmth,
                    shadows = config.shadows,
                    highlights = config.highlights,
                    sharpen = config.sharpen,
                    vignette = config.vignette,
                    effectType = config.effectType,
                    effectIntensity = config.effectIntensity,
                    transitionIn = transIn,
                    includePresentation = true,
                    aspectRatio = config.aspectRatio,
                    targetHeight = config.targetHeight,
                    overlayText = config.overlayText
                ).toMutableList()

                // CapCut-style Transform + Real Frame-by-Frame Keyframe Animation (MatrixTransformation)
                val hasTransform = config.rotationDeg != 0f || config.flipH || config.flipV || abs(config.scaleFactor - 1f) > 0.01f
                if (hasTransform || config.clipAnimation != ClipAnimationType.NONE) {
                    val baseRot = config.rotationDeg
                    val baseSx = (if (config.flipH) -1f else 1f) * config.scaleFactor.coerceIn(0.5f, 2.5f)
                    val baseSy = (if (config.flipV) -1f else 1f) * config.scaleFactor.coerceIn(0.5f, 2.5f)
                    val animType = config.clipAnimation
                    clipVideoEffects.add(MatrixTransformation { timeUs ->
                        val tSec = (timeUs.coerceAtLeast(0L)).toDouble() / 1_000_000.0
                        val p = (tSec / 10.0).coerceIn(0.0, 1.0).toFloat()
                        val m = Matrix()
                        var animScale = 1f
                        var animTx = 0f
                        var animTy = 0f
                        var animRot = 0f
                        when (animType) {
                            ClipAnimationType.ZOOM_IN -> animScale = 1f + 0.2f * p
                            ClipAnimationType.ZOOM_OUT -> animScale = 1.2f - 0.2f * p
                            ClipAnimationType.FLASH_SHAKE -> {
                                val env = (1f - (tSec / 1.5).coerceIn(0.0, 1.0).toFloat())
                                animTx = 0.04f * env * sin(tSec * 28.0).toFloat()
                                animScale = 1f + 0.08f * env
                            }
                            ClipAnimationType.SLIDE_LEFT -> animTx = (1f - (tSec / 0.8).coerceIn(0.0, 1.0).toFloat()) * 0.45f
                            ClipAnimationType.SLIDE_RIGHT -> animTx = -(1f - (tSec / 0.8).coerceIn(0.0, 1.0).toFloat()) * 0.45f
                            ClipAnimationType.SWING_BOTTOM -> animTy = (1f - (tSec / 0.8).coerceIn(0.0, 1.0).toFloat()) * 0.35f
                            ClipAnimationType.PULSE -> animScale = 1.04f + 0.05f * sin(tSec * 2.6).toFloat()
                            ClipAnimationType.SPIN_ZOOM -> {
                                val k = (tSec / 1.2).coerceIn(0.0, 1.0).toFloat()
                                animRot = (1f - k) * 360f
                                animScale = 0.6f + 0.4f * k
                            }
                            ClipAnimationType.BOUNCE -> animTy = 0.035f * abs(sin(tSec * 4.5)).toFloat()
                            ClipAnimationType.PAN_LR -> {
                                animScale = 1.12f
                                animTx = -0.06f + 0.12f * p
                            }
                            else -> {}
                        }
                        m.postRotate(baseRot + animRot)
                        m.postScale(baseSx * animScale, baseSy * animScale)
                        m.postTranslate(animTx, animTy)
                        m
                    })
                }

                // Extended Adjust: Exposure, Hue Shift, Fade
                if (abs(config.exposure) > 0.01f || abs(config.fadeAmount) > 0.01f) {
                    val bShift = (config.exposure * 0.35f + config.fadeAmount * 0.12f).coerceIn(-0.6f, 0.6f)
                    clipVideoEffects.add(Brightness(bShift))
                }
                if (abs(config.hueShift) > 1f) {
                    clipVideoEffects.add(HslAdjustment.Builder().adjustHue(config.hueShift.coerceIn(-180f, 180f)).build())
                }

                // Optional Sticker Emoji Overlay
                if (config.stickerEmoji.isNotBlank()) {
                    val spSticker = SpannableString(config.stickerEmoji).apply {
                        setSpan(RelativeSizeSpan(2.4f), 0, length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    }
                    clipVideoEffects.add(OverlayEffect(listOf(TextOverlay.createStaticTextOverlay(spSticker))))
                }

                if (abs(clip.speed - 1.0f) > 0.02f) {
                    clipVideoEffects.add(0, SpeedChangeEffect(clip.speed.coerceIn(0.25f, 4.0f)))
                }

                val pitchFactor = when (config.audioEffectPreset) {
                    AudioEffectPreset.DEEP -> 0.78f
                    AudioEffectPreset.CHIPMUNK -> 1.32f
                    AudioEffectPreset.ROBOT -> 0.90f
                    else -> 1.0f
                }
                val audioProcessors = if (!config.muteOriginalAudio && (abs(clip.speed - 1.0f) > 0.02f || abs(pitchFactor - 1.0f) > 0.01f)) {
                    listOf(SonicAudioProcessor().apply {
                        setSpeed(clip.speed.coerceIn(0.25f, 4.0f))
                        setPitch(pitchFactor)
                    })
                } else {
                    emptyList()
                }

                val itemBuilder = EditedMediaItem.Builder(miBuilder.build())
                    .setEffects(Effects(audioProcessors, clipVideoEffects))
                if (config.muteOriginalAudio) {
                    itemBuilder.setRemoveAudio(true)
                }
                itemBuilder.build()
            }

            val sequences = mutableListOf<EditedMediaItemSequence>()
            sequences.add(EditedMediaItemSequence.Builder(editedClips).build())

            // Mix Background Music & Voice-Over tracks into the exported MP4
            config.musicUri?.let { mUri ->
                val musicItem = EditedMediaItem.Builder(MediaItem.fromUri(mUri))
                    .setRemoveVideo(true)
                    .build()
                sequences.add(
                    EditedMediaItemSequence.Builder(listOf(musicItem))
                        .setIsLooping(true)
                        .build()
                )
            }
            config.voiceOverUri?.let { vUri ->
                val voItem = EditedMediaItem.Builder(MediaItem.fromUri(vUri))
                    .setRemoveVideo(true)
                    .build()
                sequences.add(EditedMediaItemSequence.Builder(listOf(voItem)).build())
            }

            val composition = Composition.Builder(sequences).build()

            var completed = false
            var exportError: Throwable? = null

            val transformer = Transformer.Builder(context)
                .setVideoMimeType(if (config.useHevc) MimeTypes.VIDEO_H265 else MimeTypes.VIDEO_H264)
                .addListener(object : Transformer.Listener {
                    override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                        completed = true
                    }

                    override fun onError(
                        composition: Composition,
                        exportResult: ExportResult,
                        exportException: ExportException
                    ) {
                        exportError = exportException
                        completed = true
                    }
                })
                .build()

            activeTransformer = transformer
            transformer.start(composition, tempOut.absolutePath)

            val holder = ProgressHolder()
            while (!completed && !cancelled) {
                val state = transformer.getProgress(holder)
                if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress.coerceIn(0, 99))
                }
                delay(150)
            }

            activeTransformer = null
            if (cancelled) {
                tempOut.delete()
                error("Export cancelled")
            }

            exportError?.let { throw it }
            onProgress(100)

            saveVideoToGallery(context, tempOut)
        }
    }

    private suspend fun saveVideoToGallery(context: Context, tempFile: File): Uri =
        withContext(Dispatchers.IO) {
            val fileName = "LensCraft_${System.currentTimeMillis()}.mp4"
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Video.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_MOVIES}/LensCraft"
                    )
                    put(MediaStore.Video.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("Could not create video entry in Gallery")

            resolver.openOutputStream(uri)?.use { out ->
                tempFile.inputStream().use { input ->
                    input.copyTo(out)
                }
            } ?: error("Failed to write exported video")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
            tempFile.delete()
            uri
        }
}
