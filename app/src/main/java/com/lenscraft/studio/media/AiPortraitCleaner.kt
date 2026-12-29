package com.lenscraft.studio.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.Segmentation
import com.google.mlkit.vision.segmentation.SegmentationMask
import com.google.mlkit.vision.segmentation.selfie.SelfieSegmenterOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.OutputStream
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class BackgroundMode(val label: String) {
    DSLR_BLUR("DSLR Blur"),
    REMOVE_TRANSPARENT("Cutout"),
    STUDIO_DARK("Studio Dark"),
    NEON_GRADIENT("Neon Glow"),
    SUNSET_GRADIENT("Sunset"),
    PURE_WHITE("Clean White")
}

enum class ExportImageFormat(val label: String, val ext: String, val mime: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png"),
    WEBP("WebP", "webp", "image/webp")
}

object AiPortraitCleaner {

    private val segmenter by lazy {
        val options = SelfieSegmenterOptions.Builder()
            .setDetectorMode(SelfieSegmenterOptions.SINGLE_IMAGE_MODE)
            .enableRawSizeMask()
            .build()
        Segmentation.getClient(options)
    }

    suspend fun cleanPortrait(
        source: Bitmap,
        bokehStrength: Float = 0.65f,
        clarityBoost: Float = 0.45f,
        glowBoost: Float = 0.35f,
        bgMode: BackgroundMode = BackgroundMode.DSLR_BLUR
    ): Result<Bitmap> = withContext(Dispatchers.Default) {
        runCatching {
            val working = ensureMaxDimension(source, 2560)
            val mask = runSegmentation(working)

            val w = working.width
            val h = working.height

            val bgBitmap: Bitmap? = when (bgMode) {
                BackgroundMode.DSLR_BLUR -> {
                    val blurRadius = (4 + bokehStrength * 22).roundToInt().coerceIn(2, 26)
                    fastStackBlur(working, blurRadius)
                }
                BackgroundMode.REMOVE_TRANSPARENT -> null
                BackgroundMode.STUDIO_DARK -> createGradientBg(w, h, 0xFF0E1320.toInt(), 0xFF1F2740.toInt())
                BackgroundMode.NEON_GRADIENT -> createGradientBg(w, h, 0xFF00E5FF.toInt(), 0xFF7C4DFF.toInt())
                BackgroundMode.SUNSET_GRADIENT -> createGradientBg(w, h, 0xFFFF6E40.toInt(), 0xFF8E24AA.toInt())
                BackgroundMode.PURE_WHITE -> createGradientBg(w, h, 0xFFF8FAFC.toInt(), 0xFFE2E8F0.toInt())
            }

            val enhancedFg = enhanceSubject(working, clarityBoost, glowBoost)

            val maskW = mask.width
            val maskH = mask.height
            val maskBuf = mask.buffer
            maskBuf.rewind()
            val maskFloats = FloatArray(maskW * maskH)
            maskBuf.asFloatBuffer().get(maskFloats)

            val bgPixels = IntArray(w * h)
            bgBitmap?.getPixels(bgPixels, 0, w, 0, 0, w, h)
            val fgPixels = IntArray(w * h)
            enhancedFg.getPixels(fgPixels, 0, w, 0, 0, w, h)

            val outPixels = IntArray(w * h)
            val scaleX = maskW.toFloat() / w.toFloat()
            val scaleY = maskH.toFloat() / h.toFloat()

            for (y in 0 until h) {
                val my = (y * scaleY).toInt().coerceIn(0, maskH - 1)
                val rowOffset = y * w
                val maskRowOffset = my * maskW
                for (x in 0 until w) {
                    val mx = (x * scaleX).toInt().coerceIn(0, maskW - 1)
                    val rawConf = maskFloats[maskRowOffset + mx].coerceIn(0f, 1f)
                    val alpha = smoothStep(0.28f, 0.78f, rawConf)

                    val idx = rowOffset + x
                    val fg = fgPixels[idx]
                    if (bgMode == BackgroundMode.REMOVE_TRANSPARENT) {
                        val aOut = (alpha * 255f).roundToInt().coerceIn(0, 255)
                        outPixels[idx] = (aOut shl 24) or (fg and 0x00FFFFFF)
                    } else {
                        val bg = bgPixels[idx]
                        val r = (((fg ushr 16) and 0xFF) * alpha + ((bg ushr 16) and 0xFF) * (1f - alpha)).toInt()
                        val g = (((fg ushr 8) and 0xFF) * alpha + ((bg ushr 8) and 0xFF) * (1f - alpha)).toInt()
                        val b = ((fg and 0xFF) * alpha + (bg and 0xFF) * (1f - alpha)).toInt()
                        outPixels[idx] = (0xFF shl 24) or (r shl 16) or (g shl 8) or b
                    }
                }
            }

            if (bgBitmap != null && bgBitmap !== working) bgBitmap.recycle()
            if (enhancedFg !== working) enhancedFg.recycle()

            Bitmap.createBitmap(outPixels, w, h, Bitmap.Config.ARGB_8888)
        }
    }

    /**
     * Saves photo at its true native/edited resolution (targetMaxEdge <= 0 preserves original dimensions)
     * in JPEG, PNG, or WebP format without fake upscaling.
     */
    suspend fun saveHighResToGallery(
        context: Context,
        bitmap: Bitmap,
        filePrefix: String = "LensCraft",
        targetMaxEdge: Int = 0,
        format: ExportImageFormat = ExportImageFormat.JPEG
    ): Result<Uri> = withContext(Dispatchers.IO) {
        runCatching {
            val exportBitmap = if (targetMaxEdge > 0 && max(bitmap.width, bitmap.height) > targetMaxEdge) {
                ensureMaxDimension(bitmap, targetMaxEdge)
            } else {
                bitmap
            }
            val fileName = "${filePrefix}_${System.currentTimeMillis()}.${format.ext}"

            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                put(MediaStore.Images.Media.MIME_TYPE, format.mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/LensCraft"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
            }

            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: error("MediaStore could not create output file")

            resolver.openOutputStream(uri)?.use { out: OutputStream ->
                when (format) {
                    ExportImageFormat.PNG -> exportBitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    ExportImageFormat.JPEG -> exportBitmap.compress(Bitmap.CompressFormat.JPEG, 98, out)
                    ExportImageFormat.WEBP -> {
                        val fmt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            Bitmap.CompressFormat.WEBP_LOSSY
                        } else {
                            @Suppress("DEPRECATION")
                            Bitmap.CompressFormat.WEBP
                        }
                        exportBitmap.compress(fmt, 96, out)
                    }
                }
            } ?: error("Failed to open output stream")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }

            if (exportBitmap !== bitmap) exportBitmap.recycle()
            uri
        }
    }

    private fun createGradientBg(w: Int, h: Int, c1: Int, c2: Int): Bitmap {
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), c1, c2, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
        return out
    }

    private suspend fun runSegmentation(bitmap: Bitmap): SegmentationMask =
        suspendCancellableCoroutine { cont ->
            val input = InputImage.fromBitmap(bitmap, 0)
            segmenter.process(input)
                .addOnSuccessListener { mask ->
                    if (cont.isActive) cont.resume(mask)
                }
                .addOnFailureListener { e ->
                    if (cont.isActive) cont.resumeWithException(e)
                }
        }

    private fun enhanceSubject(
        source: Bitmap,
        clarityBoost: Float,
        glowBoost: Float
    ): Bitmap {
        val out = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val cm = ColorMatrix()

        val sat = ColorMatrix()
        sat.setSaturation(1f + glowBoost * 0.25f)
        cm.postConcat(sat)

        val c = 1f + clarityBoost * 0.22f
        val t = (1f - c) * 128f + glowBoost * 12f
        val contrastMatrix = ColorMatrix(
            floatArrayOf(
                c, 0f, 0f, 0f, t,
                0f, c, 0f, 0f, t,
                0f, 0f, c, 0f, t,
                0f, 0f, 0f, 1f, 0f
            )
        )
        cm.postConcat(contrastMatrix)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(cm)
        }
        canvas.drawBitmap(source, 0f, 0f, paint)
        return out
    }

    private fun ensureMaxDimension(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim) return bitmap.copy(Bitmap.Config.ARGB_8888, false)
        val scale = maxDim.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            bitmap,
            (w * scale).roundToInt().coerceAtLeast(1),
            (h * scale).roundToInt().coerceAtLeast(1),
            true
        )
    }

    private fun smoothStep(edge0: Float, edge1: Float, x: Float): Float {
        val t = ((x - edge0) / (edge1 - edge0)).coerceIn(0f, 1f)
        return t * t * (3f - 2f * t)
    }

    private fun fastStackBlur(source: Bitmap, radius: Int): Bitmap {
        val smallW = (source.width / 4).coerceAtLeast(32)
        val smallH = (source.height / 4).coerceAtLeast(32)
        val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)

        val pixels = IntArray(smallW * smallH)
        val temp = IntArray(smallW * smallH)
        small.getPixels(pixels, 0, smallW, 0, 0, smallW, smallH)

        val r = (radius / 2).coerceIn(1, 14)
        for (y in 0 until smallH) {
            val row = y * smallW
            for (x in 0 until smallW) {
                var rs = 0
                var gs = 0
                var bs = 0
                var count = 0
                val start = max(0, x - r)
                val end = min(smallW - 1, x + r)
                for (kx in start..end) {
                    val p = pixels[row + kx]
                    rs += (p ushr 16) and 0xFF
                    gs += (p ushr 8) and 0xFF
                    bs += p and 0xFF
                    count++
                }
                temp[row + x] = (0xFF shl 24) or ((rs / count) shl 16) or ((gs / count) shl 8) or (bs / count)
            }
        }
        for (x in 0 until smallW) {
            for (y in 0 until smallH) {
                var rs = 0
                var gs = 0
                var bs = 0
                var count = 0
                val start = max(0, y - r)
                val end = min(smallH - 1, y + r)
                for (ky in start..end) {
                    val p = temp[ky * smallW + x]
                    rs += (p ushr 16) and 0xFF
                    gs += (p ushr 8) and 0xFF
                    bs += p and 0xFF
                    count++
                }
                pixels[y * smallW + x] = (0xFF shl 24) or ((rs / count) shl 16) or ((gs / count) shl 8) or (bs / count)
            }
        }

        small.setPixels(pixels, 0, smallW, 0, 0, smallW, smallH)
        val upscaled = Bitmap.createScaledBitmap(small, source.width, source.height, true)
        small.recycle()
        return upscaled
    }
}
