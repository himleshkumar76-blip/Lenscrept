package com.lenscraft.studio.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.sqrt

data class FrameMetrics(
    val avgLuma: Float,
    val contrastStd: Float,
    val avgSaturation: Float,
    val warmBalance: Float,
    val shadowPct: Float,
    val highlightPct: Float
)

data class FrameAdvice(
    val metrics: FrameMetrics,
    val headline: String,
    val message: String,
    val actionLabel: String,
    val brightnessDelta: Float = 0f,
    val exposureDelta: Float = 0f,
    val contrastDelta: Float = 0f,
    val saturationDelta: Float = 0f,
    val warmthDelta: Float = 0f,
    val sharpenDelta: Float = 0f,
    val suggestedFilterId: String? = null,
    val needsChange: Boolean = true
)

/**
 * On-device frame analyzer that inspects real pixel luminance, contrast, saturation,
 * highlights/shadows, and color cast to give honest, human-like editing advice.
 */
object FrameAdvisor {

    suspend fun analyzeVideoFrame(
        context: Context,
        videoUri: Uri,
        positionMs: Long
    ): FrameAdvice? = withContext(Dispatchers.IO) {
        val mmr = MediaMetadataRetriever()
        val rawBmp = runCatching {
            mmr.setDataSource(context, videoUri)
            mmr.getFrameAtTime(positionMs.coerceAtLeast(0L) * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: mmr.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        }.getOrNull()
        runCatching { mmr.release() }

        val bmp = rawBmp ?: return@withContext null
        val small = runCatching { Bitmap.createScaledBitmap(bmp, 128, 72, true) }.getOrDefault(bmp)
        val metrics = computeMetrics(small)
        if (small !== bmp) runCatching { small.recycle() }
        runCatching { bmp.recycle() }
        buildAdvice(metrics)
    }

    private fun computeMetrics(bitmap: Bitmap): FrameMetrics {
        val w = bitmap.width
        val h = bitmap.height
        val total = (w * h).coerceAtLeast(1)
        val pixels = IntArray(total)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)

        var sumLuma = 0.0
        var sumLumaSq = 0.0
        var sumSat = 0.0
        var sumR = 0.0
        var sumB = 0.0
        var shadows = 0
        var highlights = 0
        val hsv = FloatArray(3)

        for (px in pixels) {
            val r = Color.red(px) / 255f
            val g = Color.green(px) / 255f
            val b = Color.blue(px) / 255f
            val luma = 0.2126f * r + 0.7152f * g + 0.0722f * b
            sumLuma += luma
            sumLumaSq += (luma * luma)
            if (luma < 0.16f) shadows++
            if (luma > 0.90f) highlights++
            Color.RGBToHSV(Color.red(px), Color.green(px), Color.blue(px), hsv)
            sumSat += hsv[1]
            sumR += r
            sumB += b
        }

        val avgLuma = (sumLuma / total).toFloat()
        val variance = ((sumLumaSq / total) - (avgLuma * avgLuma)).coerceAtLeast(0.0)
        val contrastStd = sqrt(variance).toFloat()
        val avgSat = (sumSat / total).toFloat()
        val warmBalance = ((sumR - sumB) / total).toFloat()

        return FrameMetrics(
            avgLuma = avgLuma,
            contrastStd = contrastStd,
            avgSaturation = avgSat,
            warmBalance = warmBalance,
            shadowPct = shadows.toFloat() / total,
            highlightPct = highlights.toFloat() / total
        )
    }

    private fun buildAdvice(m: FrameMetrics): FrameAdvice {
        val tips = mutableListOf<String>()
        var dBright = 0f
        var dExp = 0f
        var dContrast = 0f
        var dSat = 0f
        var dWarm = 0f
        var dSharp = 0f
        var filterId: String? = null

        val lumaPct = (m.avgLuma * 100).toInt()
        val satPct = (m.avgSaturation * 100).toInt()

        when {
            m.avgLuma < 0.30f -> {
                dBright = 0.16f
                dExp = 0.12f
                tips.add("Sir, is frame mein roshni kaafi kam hai (Brightness $lumaPct%) — thoda brightness aur exposure badhana sahi rahega.")
            }
            m.avgLuma < 0.40f && m.shadowPct > 0.32f -> {
                dBright = 0.10f
                dExp = 0.06f
                tips.add("Sir, shadow areas thode dark hain (Brightness $lumaPct%) — halka sa brightness badhayein toh details clear dikhengi.")
            }
            m.avgLuma > 0.74f || m.highlightPct > 0.25f -> {
                dBright = -0.10f
                dExp = -0.14f
                tips.add("Sir, video thoda overexposed/bright lag raha hai (Brightness $lumaPct%) — thoda exposure kam karna behtar rahega.")
            }
        }

        if (m.contrastStd < 0.17f) {
            dContrast = 0.18f
            dSharp = 0.12f
            tips.add("Contrast thoda flat lag raha hai — halka contrast aur sharpen dene se video crisp aur pro lagega.")
        }

        when {
            m.avgSaturation < 0.20f -> {
                dSat = 0.22f
                tips.add("Colors thode dull/pheeke hain (Saturation $satPct%) — thoda saturation badhayein toh look lively ho jayega.")
            }
            m.avgSaturation > 0.62f -> {
                dSat = -0.14f
                tips.add("Colors kaafi tez/oversaturated hain (Saturation $satPct%) — thoda kam karne se skin tone natural lagega.")
            }
        }

        when {
            m.warmBalance > 0.13f -> {
                dWarm = -0.12f
                tips.add("Image thodi zyada peeli/warm lag rahi hai — warmth halka cool karne se balance achha aayega.")
            }
            m.warmBalance < -0.11f -> {
                dWarm = 0.12f
                tips.add("Tone thoda neela/cool lag raha hai — warmth thoda badhane se face glow natural lagega.")
            }
        }

        if (tips.isEmpty()) {
            return FrameAdvice(
                metrics = m,
                headline = "Sir, lighting aur colors already balanced hain!",
                message = "Is frame ki brightness ($lumaPct%) aur saturation ($satPct%) bilkul sahi dikh rahi hai. Chahein toh halka Cinematic look ya subtle sharpen try kar sakte hain.",
                actionLabel = "Subtle Cinematic Touch Lagayein",
                contrastDelta = 0.06f,
                sharpenDelta = 0.08f,
                suggestedFilterId = "cinematic_warm",
                needsChange = false
            )
        }

        val actionParts = mutableListOf<String>()
        if (dBright != 0f) actionParts.add("Brightness ${if (dBright > 0) "+" else ""}${(dBright * 100).toInt()}")
        if (dExp != 0f) actionParts.add("Exposure ${if (dExp > 0) "+" else ""}${(dExp * 100).toInt()}")
        if (dContrast != 0f) actionParts.add("Contrast ${if (dContrast > 0) "+" else ""}${(dContrast * 100).toInt()}")
        if (dSat != 0f) actionParts.add("Sat ${if (dSat > 0) "+" else ""}${(dSat * 100).toInt()}")
        if (dWarm != 0f) actionParts.add("Warmth ${if (dWarm > 0) "+" else ""}${(dWarm * 100).toInt()}")

        val headline = when {
            m.avgLuma < 0.35f -> "Sir, thodi roshni badhani chahiye"
            m.avgLuma > 0.74f -> "Sir, highlights thode zyada hain"
            m.contrastStd < 0.17f -> "Sir, thoda depth aur sharpness add karein"
            m.avgSaturation < 0.20f -> "Sir, colors thode dull lag rahe hain"
            else -> "Sir, color balance sudhar sakte hain"
        }

        return FrameAdvice(
            metrics = m,
            headline = headline,
            message = tips.joinToString(" "),
            actionLabel = "Apply: ${actionParts.joinToString(" • ")}",
            brightnessDelta = dBright,
            exposureDelta = dExp,
            contrastDelta = dContrast,
            saturationDelta = dSat,
            warmthDelta = dWarm,
            sharpenDelta = dSharp,
            suggestedFilterId = filterId,
            needsChange = true
        )
    }
}
