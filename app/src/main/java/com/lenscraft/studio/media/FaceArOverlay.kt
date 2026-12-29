package com.lenscraft.studio.media

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetector
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

enum class ArFaceEffect(val label: String) {
    NONE("Clean Pro"),
    CYBER_VISOR("Cyber Visor"),
    GOLD_CROWN("Crown"),
    AURA_EYES("Aura Eyes"),
    HEART_BLUSH("Rose Blush"),
    HALO_RING("Halo")
}

data class TrackedFace(
    val normLeft: Float,
    val normTop: Float,
    val normRight: Float,
    val normBottom: Float,
    val leftEyeX: Float,
    val leftEyeY: Float,
    val rightEyeX: Float,
    val rightEyeY: Float,
    val leftCheekX: Float,
    val leftCheekY: Float,
    val rightCheekX: Float,
    val rightCheekY: Float
)

object FaceArEngine {

    val liveDetector: FaceDetector by lazy {
        val opts = FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .build()
        FaceDetection.getClient(opts)
    }

    fun toTrackedFaces(
        faces: List<Face>,
        imgWidth: Int,
        imgHeight: Int,
        mirrorX: Boolean
    ): List<TrackedFace> {
        val w = imgWidth.coerceAtLeast(1).toFloat()
        val h = imgHeight.coerceAtLeast(1).toFloat()
        return faces.map { f ->
            val box = f.boundingBox
            fun mapX(px: Float): Float {
                val nx = (px / w).coerceIn(0f, 1f)
                return if (mirrorX) 1f - nx else nx
            }
            fun mapY(py: Float): Float = (py / h).coerceIn(0f, 1f)

            val rawL = mapX(box.left.toFloat())
            val rawR = mapX(box.right.toFloat())
            val nLeft = minOf(rawL, rawR)
            val nRight = maxOf(rawL, rawR)
            val nTop = mapY(box.top.toFloat())
            val nBot = mapY(box.bottom.toFloat())
            val fw = (nRight - nLeft).coerceAtLeast(0.05f)
            val fh = (nBot - nTop).coerceAtLeast(0.05f)

            val le = f.getLandmark(FaceLandmark.LEFT_EYE)?.position
            val re = f.getLandmark(FaceLandmark.RIGHT_EYE)?.position
            val lc = f.getLandmark(FaceLandmark.LEFT_CHEEK)?.position
            val rc = f.getLandmark(FaceLandmark.RIGHT_CHEEK)?.position

            TrackedFace(
                normLeft = nLeft,
                normTop = nTop,
                normRight = nRight,
                normBottom = nBot,
                leftEyeX = le?.let { mapX(it.x) } ?: (nLeft + fw * 0.32f),
                leftEyeY = le?.let { mapY(it.y) } ?: (nTop + fh * 0.38f),
                rightEyeX = re?.let { mapX(it.x) } ?: (nLeft + fw * 0.68f),
                rightEyeY = re?.let { mapY(it.y) } ?: (nTop + fh * 0.38f),
                leftCheekX = lc?.let { mapX(it.x) } ?: (nLeft + fw * 0.25f),
                leftCheekY = lc?.let { mapY(it.y) } ?: (nTop + fh * 0.62f),
                rightCheekX = rc?.let { mapX(it.x) } ?: (nLeft + fw * 0.75f),
                rightCheekY = rc?.let { mapY(it.y) } ?: (nTop + fh * 0.62f)
            )
        }
    }

    fun DrawScope.drawComposeArFace(face: TrackedFace, effect: ArFaceEffect) {
        if (effect == ArFaceEffect.NONE) return
        val w = size.width
        val h = size.height
        val fLeft = face.normLeft * w
        val fRight = face.normRight * w
        val fTop = face.normTop * h
        val fw = (fRight - fLeft).coerceAtLeast(20f)
        val cx = (fLeft + fRight) / 2f

        val lx = face.leftEyeX * w
        val ly = face.leftEyeY * h
        val rx = face.rightEyeX * w
        val ry = face.rightEyeY * h
        val eyeMidX = (lx + rx) / 2f
        val eyeMidY = (ly + ry) / 2f

        when (effect) {
            ArFaceEffect.CYBER_VISOR -> {
                val vw = fw * 0.88f
                val vh = fw * 0.24f
                drawRoundRect(
                    color = Color(0x6600E5FF),
                    topLeft = Offset(eyeMidX - vw / 2f, eyeMidY - vh / 2f),
                    size = Size(vw, vh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(vh * 0.4f, vh * 0.4f)
                )
                drawRoundRect(
                    color = Color(0xFF00E5FF),
                    topLeft = Offset(eyeMidX - vw / 2f, eyeMidY - vh / 2f),
                    size = Size(vw, vh),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(vh * 0.4f, vh * 0.4f),
                    style = Stroke(width = 5f)
                )
            }
            ArFaceEffect.GOLD_CROWN -> {
                val cw = fw * 0.72f
                val ch = fw * 0.34f
                val base = fTop - fw * 0.04f
                val path = Path().apply {
                    moveTo(cx - cw / 2f, base)
                    lineTo(cx - cw * 0.48f, base - ch * 0.85f)
                    lineTo(cx - cw * 0.20f, base - ch * 0.35f)
                    lineTo(cx, base - ch)
                    lineTo(cx + cw * 0.20f, base - ch * 0.35f)
                    lineTo(cx + cw * 0.48f, base - ch * 0.85f)
                    lineTo(cx + cw / 2f, base)
                    close()
                }
                drawPath(path, Color(0xFFFFC107))
                drawPath(path, Color(0xFFFFF8E1), style = Stroke(width = 4f))
                drawCircle(Color(0xFF00E5FF), radius = fw * 0.04f, center = Offset(cx, base - ch * 0.32f))
            }
            ArFaceEffect.AURA_EYES -> {
                val r = fw * 0.13f
                drawCircle(Color(0x5500E5FF), radius = r * 1.3f, center = Offset(lx, ly))
                drawCircle(Color(0xFF00E5FF), radius = r, center = Offset(lx, ly), style = Stroke(width = 4f))
                drawCircle(Color(0x557C4DFF), radius = r * 1.3f, center = Offset(rx, ry))
                drawCircle(Color(0xFF00E5FF), radius = r, center = Offset(rx, ry), style = Stroke(width = 4f))
            }
            ArFaceEffect.HEART_BLUSH -> {
                val r = fw * 0.12f
                drawCircle(Color(0x55FF4081), radius = r, center = Offset(face.leftCheekX * w, face.leftCheekY * h))
                drawCircle(Color(0x55FF4081), radius = r, center = Offset(face.rightCheekX * w, face.rightCheekY * h))
            }
            ArFaceEffect.HALO_RING -> {
                val hw = fw * 0.72f
                val hh = fw * 0.18f
                val hy = fTop - fw * 0.22f
                drawOval(
                    color = Color(0x55FFD54F),
                    topLeft = Offset(cx - hw / 2f, hy - hh / 2f),
                    size = Size(hw, hh),
                    style = Stroke(width = 12f)
                )
                drawOval(
                    color = Color(0xFFFFF176),
                    topLeft = Offset(cx - hw / 2f, hy - hh / 2f),
                    size = Size(hw, hh),
                    style = Stroke(width = 5f)
                )
            }
            ArFaceEffect.NONE -> Unit
        }
    }

    suspend fun applyArEffectToBitmap(source: Bitmap, effect: ArFaceEffect): Bitmap {
        if (effect == ArFaceEffect.NONE) return source
        val faces = detectFacesSuspend(source)
        if (faces.isEmpty()) return source

        val tracked = toTrackedFaces(faces, source.width, source.height, mirrorX = false)
        val out = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = AndroidCanvas(out)
        val w = out.width.toFloat()
        val h = out.height.toFloat()

        tracked.forEach { face ->
            val fLeft = face.normLeft * w
            val fRight = face.normRight * w
            val fTop = face.normTop * h
            val fw = (fRight - fLeft).coerceAtLeast(20f)
            val cx = (fLeft + fRight) / 2f
            val lx = face.leftEyeX * w
            val ly = face.leftEyeY * h
            val rx = face.rightEyeX * w
            val ry = face.rightEyeY * h
            val eyeMidX = (lx + rx) / 2f
            val eyeMidY = (ly + ry) / 2f

            when (effect) {
                ArFaceEffect.CYBER_VISOR -> {
                    val vw = fw * 0.88f
                    val vh = fw * 0.24f
                    val rect = RectF(eyeMidX - vw / 2f, eyeMidY - vh / 2f, eyeMidX + vw / 2f, eyeMidY + vh / 2f)
                    val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x6600E5FF }
                    val strokeP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF00E5FF.toInt()
                        style = Paint.Style.STROKE
                        strokeWidth = (fw * 0.025f).coerceAtLeast(4f)
                    }
                    canvas.drawRoundRect(rect, vh * 0.4f, vh * 0.4f, fillP)
                    canvas.drawRoundRect(rect, vh * 0.4f, vh * 0.4f, strokeP)
                }
                ArFaceEffect.GOLD_CROWN -> {
                    val cw = fw * 0.72f
                    val ch = fw * 0.34f
                    val base = fTop - fw * 0.04f
                    val p = AndroidPath().apply {
                        moveTo(cx - cw / 2f, base)
                        lineTo(cx - cw * 0.48f, base - ch * 0.85f)
                        lineTo(cx - cw * 0.20f, base - ch * 0.35f)
                        lineTo(cx, base - ch)
                        lineTo(cx + cw * 0.20f, base - ch * 0.35f)
                        lineTo(cx + cw * 0.48f, base - ch * 0.85f)
                        lineTo(cx + cw / 2f, base)
                        close()
                    }
                    val fillP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFC107.toInt() }
                    val gemP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF00E5FF.toInt() }
                    canvas.drawPath(p, fillP)
                    canvas.drawCircle(cx, base - ch * 0.32f, fw * 0.04f, gemP)
                }
                ArFaceEffect.AURA_EYES -> {
                    val r = fw * 0.13f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFF00E5FF.toInt()
                        style = Paint.Style.STROKE
                        strokeWidth = (fw * 0.02f).coerceAtLeast(4f)
                    }
                    canvas.drawCircle(lx, ly, r, p)
                    canvas.drawCircle(rx, ry, r, p)
                }
                ArFaceEffect.HEART_BLUSH -> {
                    val r = fw * 0.12f
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x55FF4081 }
                    canvas.drawCircle(face.leftCheekX * w, face.leftCheekY * h, r, p)
                    canvas.drawCircle(face.rightCheekX * w, face.rightCheekY * h, r, p)
                }
                ArFaceEffect.HALO_RING -> {
                    val hw = fw * 0.72f
                    val hh = fw * 0.18f
                    val hy = fTop - fw * 0.22f
                    val rect = RectF(cx - hw / 2f, hy - hh / 2f, cx + hw / 2f, hy + hh / 2f)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        color = 0xFFFFF176.toInt()
                        style = Paint.Style.STROKE
                        strokeWidth = (fw * 0.03f).coerceAtLeast(5f)
                    }
                    canvas.drawOval(rect, p)
                }
                ArFaceEffect.NONE -> Unit
            }
        }
        return out
    }

    private suspend fun detectFacesSuspend(bmp: Bitmap): List<Face> =
        suspendCancellableCoroutine { cont ->
            val img = InputImage.fromBitmap(bmp, 0)
            liveDetector.process(img)
                .addOnSuccessListener { faces -> if (cont.isActive) cont.resume(faces) }
                .addOnFailureListener { if (cont.isActive) cont.resume(emptyList()) }
        }
}
