package com.lenscraft.studio.ui.screens

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.RenderEffect
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CaptureRequest
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Range
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Cameraswitch
import androidx.compose.material.icons.rounded.FlashOff
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HdrOn
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.lenscraft.studio.media.AiPortraitCleaner
import com.lenscraft.studio.media.ArFaceEffect
import com.lenscraft.studio.media.FaceArEngine
import com.lenscraft.studio.media.FaceArEngine.drawComposeArFace
import com.lenscraft.studio.media.TrackedFace
import java.util.concurrent.Executors
import com.lenscraft.studio.media.ExportImageFormat
import com.lenscraft.studio.media.LensFilters
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private enum class WhiteBalancePreset(val label: String, val awbMode: Int) {
    AUTO("AWB", CaptureRequest.CONTROL_AWB_MODE_AUTO),
    DAYLIGHT("Day", CaptureRequest.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUDY("Cloudy", CaptureRequest.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    TUNGSTEN("Warm", CaptureRequest.CONTROL_AWB_MODE_INCANDESCENT),
    FLUORESCENT("Cool", CaptureRequest.CONTROL_AWB_MODE_FLUORESCENT)
}

private data class CameraHardwareCaps(
    val supports4k: Boolean = false,
    val supports60Fps: Boolean = false,
    val supportsManualIso: Boolean = false,
    val supportsRaw: Boolean = false,
    val isoRange: Range<Int>? = null
)

@OptIn(ExperimentalCamera2Interop::class, ExperimentalGetImage::class)
@Composable
fun ProCameraScreen(
    onEditRecordedVideo: (Uri) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    var hasAudioPerm by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        hasCameraPerm = result[Manifest.permission.CAMERA] == true || hasCameraPerm
        hasAudioPerm = result[Manifest.permission.RECORD_AUDIO] == true || hasAudioPerm
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }
    var flashOn by remember { mutableStateOf(false) }
    var hdrOn by remember { mutableStateOf(false) }
    var nightMode by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(true) }
    var dslrPortraitMode by remember { mutableStateOf(true) }
    var timerSec by remember { mutableIntStateOf(0) }
    var countdown by remember { mutableIntStateOf(0) }

    var isVideoMode by remember { mutableStateOf(false) }
    var videoQuality4k by remember { mutableStateOf(false) }
    var video60Fps by remember { mutableStateOf(false) }
    var hwCaps by remember { mutableStateOf(CameraHardwareCaps()) }

    // Camera2 Manual Controls
    var showProPanel by remember { mutableStateOf(true) }
    var manualFocusEnabled by remember { mutableStateOf(false) }
    var focusDistance by remember { mutableFloatStateOf(0.5f) }
    var manualExposureEnabled by remember { mutableStateOf(false) }
    var manualIso by remember { mutableIntStateOf(400) }
    var manualShutterMs by remember { mutableIntStateOf(16) } // 1/60s ~ 16ms
    var exposureCompIndex by remember { mutableIntStateOf(0) }
    var wbPreset by remember { mutableStateOf(WhiteBalancePreset.AUTO) }
    var zoomRatio by remember { mutableFloatStateOf(0f) }

    var arFaceEffect by remember { mutableStateOf(ArFaceEffect.NONE) }
    var trackedFaces by remember { mutableStateOf<List<TrackedFace>>(emptyList()) }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    var selectedFilter by remember { mutableStateOf(LensFilters.all.first()) }
    var filterIntensity by remember { mutableFloatStateOf(0.85f) }

    var isCapturing by remember { mutableStateOf(false) }
    var isRecording by remember { mutableStateOf(false) }
    var recordSeconds by remember { mutableIntStateOf(0) }
    var statusBanner by remember { mutableStateOf<String?>(null) }
    var lastRecordedVideoUri by remember { mutableStateOf<Uri?>(null) }

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    LaunchedEffect(selectedFilter, filterIntensity) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            if (selectedFilter.id == "original") {
                previewView.setRenderEffect(null)
            } else {
                val cm = selectedFilter.toAndroidColorMatrix(filterIntensity)
                previewView.setRenderEffect(
                    RenderEffect.createColorFilterEffect(ColorMatrixColorFilter(cm))
                )
            }
        }
    }
    var cameraRef by remember { mutableStateOf<Camera?>(null) }
    var imageCaptureRef by remember { mutableStateOf<ImageCapture?>(null) }
    var videoCaptureRef by remember { mutableStateOf<VideoCapture<Recorder>?>(null) }
    var activeRecording by remember { mutableStateOf<Recording?>(null) }

    DisposableEffect(Unit) {
        onDispose { activeRecording?.stop(); analysisExecutor.shutdown() }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordSeconds = 0
            while (isRecording) {
                delay(1000)
                recordSeconds++
            }
        }
    }

    LaunchedEffect(flashOn, cameraRef) {
        cameraRef?.cameraControl?.enableTorch(flashOn && lensFacing == CameraSelector.LENS_FACING_BACK)
    }

    LaunchedEffect(zoomRatio, cameraRef) {
        cameraRef?.cameraControl?.setLinearZoom(zoomRatio)
    }

    // Apply Exposure, ISO, Shutter Speed, Manual Focus & White Balance via Camera2CameraControl
    LaunchedEffect(
        cameraRef, exposureCompIndex, hdrOn, nightMode,
        manualFocusEnabled, focusDistance, manualExposureEnabled, manualIso, manualShutterMs, wbPreset
    ) {
        val cam = cameraRef ?: return@LaunchedEffect
        if (!manualExposureEnabled) {
            val range = cam.cameraInfo.exposureState.exposureCompensationRange
            val targetEv = (exposureCompIndex + (if (nightMode) 2 else 0) + (if (hdrOn) 1 else 0))
                .coerceIn(range.lower, range.upper)
            cam.cameraControl.setExposureCompensationIndex(targetEv)
        }

        runCatching {
            val c2 = Camera2CameraControl.from(cam.cameraControl)
            val opts = CaptureRequestOptions.Builder().apply {
                setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, wbPreset.awbMode)
                if (manualFocusEnabled) {
                    setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CaptureRequest.CONTROL_AF_MODE_OFF)
                    setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, focusDistance * 10f)
                } else {
                    setCaptureRequestOption(
                        CaptureRequest.CONTROL_AF_MODE,
                        CaptureRequest.CONTROL_AF_MODE_CONTINUOUS_PICTURE
                    )
                }
                if (manualExposureEnabled && hwCaps.supportsManualIso) {
                    val isoRange = hwCaps.isoRange
                    val clampedIso = if (isoRange != null) manualIso.coerceIn(isoRange.lower, isoRange.upper) else manualIso
                    setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_OFF)
                    setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, clampedIso)
                    setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, manualShutterMs * 1_000_000L)
                } else {
                    setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CaptureRequest.CONTROL_AE_MODE_ON)
                }
            }.build()
            c2.setCaptureRequestOptions(opts)
        }
    }

    LaunchedEffect(hasCameraPerm, lensFacing, isVideoMode, videoQuality4k, video60Fps, arFaceEffect) {
        if (!hasCameraPerm) return@LaunchedEffect
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            val provider = cameraProviderFuture.get()

            val previewBuilder = Preview.Builder()
            if (isVideoMode && video60Fps && hwCaps.supports60Fps) {
                Camera2Interop.Extender(previewBuilder).setCaptureRequestOption(
                    CaptureRequest.CONTROL_AE_TARGET_FPS_RANGE,
                    Range(30, 60)
                )
            }
            val preview = previewBuilder.build().also {
                it.surfaceProvider = previewView.surfaceProvider
            }

            val imgCapture = ImageCapture.Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .build()
            imageCaptureRef = imgCapture

            val qualitySelector = if (videoQuality4k && hwCaps.supports4k) {
                QualitySelector.fromOrderedList(listOf(Quality.UHD, Quality.FHD, Quality.HD))
            } else {
                QualitySelector.fromOrderedList(listOf(Quality.FHD, Quality.HD))
            }
            val recorder = Recorder.Builder()
                .setQualitySelector(qualitySelector)
                .build()
            val vidCapture = VideoCapture.withOutput(recorder)
            videoCaptureRef = vidCapture

            val selector = CameraSelector.Builder().requireLensFacing(lensFacing).build()
            runCatching {
                provider.unbindAll()
                val cam = if (isVideoMode) {
                    trackedFaces = emptyList()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, vidCapture)
                } else if (arFaceEffect != ArFaceEffect.NONE) {
                    val analysis = ImageAnalysis.Builder()
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build()
                    analysis.setAnalyzer(analysisExecutor) { proxy ->
                        val mediaImage = proxy.image
                        if (mediaImage != null) {
                            val rot = proxy.imageInfo.rotationDegrees
                            val inputImg = InputImage.fromMediaImage(mediaImage, rot)
                            val uprightW = if (rot == 90 || rot == 270) proxy.height else proxy.width
                            val uprightH = if (rot == 90 || rot == 270) proxy.width else proxy.height
                            FaceArEngine.liveDetector.process(inputImg)
                                .addOnSuccessListener { faces ->
                                    trackedFaces = FaceArEngine.toTrackedFaces(
                                        faces = faces,
                                        imgWidth = uprightW,
                                        imgHeight = uprightH,
                                        mirrorX = lensFacing == CameraSelector.LENS_FACING_FRONT
                                    )
                                }
                                .addOnCompleteListener { proxy.close() }
                        } else {
                            proxy.close()
                        }
                    }
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCapture, analysis)
                } else {
                    trackedFaces = emptyList()
                    provider.bindToLifecycle(lifecycleOwner, selector, preview, imgCapture)
                }
                cameraRef = cam

                // Dynamically inspect actual hardware capabilities
                val c2Info = Camera2CameraInfo.from(cam.cameraInfo)
                val isoR = c2Info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
                val fpsRanges = c2Info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_AVAILABLE_TARGET_FPS_RANGES)
                val capsArr = c2Info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
                val uhdOk = QualitySelector.isQualitySupported(cam.cameraInfo, Quality.UHD)
                val fps60Ok = fpsRanges?.any { it.upper >= 60 } == true
                val rawOk = capsArr?.contains(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES_RAW) == true

                hwCaps = CameraHardwareCaps(
                    supports4k = uhdOk,
                    supports60Fps = fps60Ok,
                    supportsManualIso = isoR != null,
                    supportsRaw = rawOk,
                    isoRange = isoR
                )
                if (!uhdOk) videoQuality4k = false
                if (!fps60Ok) video60Fps = false
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun captureHighResPhoto() {
        val ic = imageCaptureRef ?: return
        isCapturing = true
        statusBanner = "Processing Photo..."
        val tempFile = File(context.cacheDir, "pro_cam_${System.currentTimeMillis()}.jpg")
        val opts = ImageCapture.OutputFileOptions.Builder(tempFile).build()
        ic.takePicture(
            opts,
            ContextCompat.getMainExecutor(context),
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                    scope.launch {
                        val raw = BitmapFactory.decodeFile(tempFile.absolutePath)
                        tempFile.delete()
                        if (raw != null) {
                            val oriented = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                                val m = Matrix().apply { preScale(-1f, 1f) }
                                Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, m, true)
                            } else raw

                            val filtered = if (selectedFilter.id != "original") {
                                LensFilters.applyToBitmap(
                                    source = oriented,
                                    filter = selectedFilter,
                                    intensity = filterIntensity,
                                    extraBrightness = if (nightMode) 0.08f else 0f
                                )
                            } else oriented

                            val portraitBmp = if (dslrPortraitMode) {
                                AiPortraitCleaner.cleanPortrait(
                                    source = filtered,
                                    bokehStrength = 0.65f,
                                    clarityBoost = 0.45f,
                                    glowBoost = 0.25f
                                ).getOrDefault(filtered)
                            } else filtered

                            val finalBmp = if (arFaceEffect != ArFaceEffect.NONE) {
                                FaceArEngine.applyArEffectToBitmap(portraitBmp, arFaceEffect)
                            } else portraitBmp

                            AiPortraitCleaner.saveHighResToGallery(
                                context = context,
                                bitmap = finalBmp,
                                filePrefix = if (dslrPortraitMode) "LensCraft_DSLR" else "LensCraft_Pro",
                                targetMaxEdge = 0, // Preserve native sensor resolution (no fake upscaling)
                                format = ExportImageFormat.JPEG
                            ).onSuccess {
                                statusBanner = "Saved (${finalBmp.width}x${finalBmp.height})!"
                            }.onFailure {
                                statusBanner = "Save failed: ${it.message}"
                            }
                        }
                        isCapturing = false
                    }
                }

                override fun onError(exception: ImageCaptureException) {
                    statusBanner = "Capture failed: ${exception.message}"
                    isCapturing = false
                }
            }
        )
    }

    if (!hasCameraPerm) {
        Box(
            modifier = Modifier.fillMaxSize().background(StudioColors.BgCanvas).padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Pro DSLR Camera Access", color = StudioColors.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Allow Camera & Audio for manual Camera2 controls, supported 4K video, and natural portrait bokeh.",
                    color = StudioColors.TextSecondary,
                    fontSize = 13.sp
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = { permLauncher.launch(arrayOf(Manifest.permission.CAMERA, Manifest.permission.RECORD_AUDIO)) },
                    colors = ButtonDefaults.buttonColors(containerColor = StudioColors.CyanAccent, contentColor = Color(0xFF04141A))
                ) {
                    Text("Enable Pro Camera", fontWeight = FontWeight.Bold)
                }
            }
        }
        return
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && selectedFilter.id != "original") {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(selectedFilter.badgeColor.copy(alpha = 0.14f * filterIntensity))
            )
        }

        if (!isVideoMode && arFaceEffect != ArFaceEffect.NONE && trackedFaces.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                trackedFaces.forEach { face ->
                    drawComposeArFace(face, arFaceEffect)
                }
            }
        }

        if (showGrid) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val c = Color.White.copy(alpha = 0.32f)
                drawLine(c, Offset(size.width / 3f, 0f), Offset(size.width / 3f, size.height), 1.5f)
                drawLine(c, Offset(size.width * 2f / 3f, 0f), Offset(size.width * 2f / 3f, size.height), 1.5f)
                drawLine(c, Offset(0f, size.height / 3f), Offset(size.width, size.height / 3f), 1.5f)
                drawLine(c, Offset(0f, size.height * 2f / 3f), Offset(size.width, size.height * 2f / 3f), 1.5f)
            }
        }

        // Top DSLR Camera Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                IconButton(
                    onClick = { flashOn = !flashOn },
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(
                        imageVector = if (flashOn) Icons.Rounded.FlashOn else Icons.Rounded.FlashOff,
                        contentDescription = "Flash",
                        tint = if (flashOn) StudioColors.AmberGold else Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = { hdrOn = !hdrOn },
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.HdrOn, contentDescription = "HDR", tint = if (hdrOn) StudioColors.CyanAccent else Color.White, modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = { nightMode = !nightMode },
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.NightsStay, contentDescription = "Night Mode", tint = if (nightMode) StudioColors.AmberGold else Color.White, modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = { showGrid = !showGrid },
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.GridOn, contentDescription = "Grid", tint = if (showGrid) StudioColors.CyanAccent else Color.White, modifier = Modifier.size(18.dp))
                }

                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.Black.copy(alpha = 0.45f))
                        .clickable {
                            timerSec = when (timerSec) {
                                0 -> 3
                                3 -> 5
                                5 -> 10
                                else -> 0
                            }
                        }
                        .padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Timer, contentDescription = "Timer", tint = if (timerSec > 0) StudioColors.CyanAccent else Color.White, modifier = Modifier.size(16.dp))
                    if (timerSec > 0) {
                        Text("${timerSec}s", color = StudioColors.CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(
                    modifier = Modifier
                        .height(36.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (dslrPortraitMode) StudioColors.CyanAccent else Color.Black.copy(alpha = 0.5f))
                        .clickable { dslrPortraitMode = !dslrPortraitMode }
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = if (dslrPortraitMode) Color(0xFF04141A) else Color.White, modifier = Modifier.size(15.dp))
                    Text(if (dslrPortraitMode) "DSLR" else "Std", color = if (dslrPortraitMode) Color(0xFF04141A) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }

                IconButton(
                    onClick = { showProPanel = !showProPanel },
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(if (showProPanel) StudioColors.VioletAccent else Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.Tune, contentDescription = "Pro Controls", tint = Color.White, modifier = Modifier.size(18.dp))
                }

                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK
                        else CameraSelector.LENS_FACING_FRONT
                    },
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.45f))
                ) {
                    Icon(Icons.Rounded.Cameraswitch, contentDescription = "Flip", tint = Color.White, modifier = Modifier.size(18.dp))
                }
            }
        }

        if (countdown > 0) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("$countdown", color = StudioColors.CyanAccent, fontSize = 84.sp, fontWeight = FontWeight.ExtraBold)
            }
        }

        if (isRecording) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 56.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.CoralRecord)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            ) {
                val mins = recordSeconds / 60
                val secs = recordSeconds % 60
                Text(String.format("● %02d:%02d", mins, secs), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        Column(
            modifier = Modifier.align(Alignment.TopCenter).padding(top = 56.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            statusBanner?.let { msg ->
                Box(
                    modifier = Modifier.clip(RoundedCornerShape(14.dp)).background(Color.Black.copy(alpha = 0.72f)).padding(horizontal = 14.dp, vertical = 7.dp)
                ) {
                    Text(msg, color = StudioColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
            lastRecordedVideoUri?.let { uri ->
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioColors.VioletAccent)
                        .clickable { onEditRecordedVideo(uri) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Text("Edit in Video Studio", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Bottom Pro Controls & Shutter
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(Color.Black.copy(alpha = 0.68f))
                .padding(bottom = 12.dp, top = 6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (showProPanel) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    WhiteBalancePreset.entries.forEach { wb ->
                        val active = wb == wbPreset
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) StudioColors.AmberGold else Color.White.copy(alpha = 0.14f))
                                .clickable { wbPreset = wb }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(wb.label, color = if (active) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (manualFocusEnabled) StudioColors.CyanAccent else Color.White.copy(alpha = 0.14f))
                            .clickable { manualFocusEnabled = !manualFocusEnabled }
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(if (manualFocusEnabled) "MF" else "AF", color = if (manualFocusEnabled) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    if (hwCaps.supportsManualIso) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (manualExposureEnabled) StudioColors.CoralRecord else Color.White.copy(alpha = 0.14f))
                                .clickable { manualExposureEnabled = !manualExposureEnabled }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(if (manualExposureEnabled) "M-ISO $manualIso" else "Auto AE", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    if (isVideoMode) {
                        if (hwCaps.supports4k) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (videoQuality4k) StudioColors.VioletAccent else Color.White.copy(alpha = 0.14f))
                                    .clickable { videoQuality4k = !videoQuality4k }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(if (videoQuality4k) "4K UHD" else "1080p", color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        if (hwCaps.supports60Fps) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (video60Fps) StudioColors.CyanAccent else Color.White.copy(alpha = 0.14f))
                                    .clickable { video60Fps = !video60Fps }
                                    .padding(horizontal = 9.dp, vertical = 4.dp)
                            ) {
                                Text(if (video60Fps) "60 FPS" else "30 FPS", color = if (video60Fps) Color.Black else Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                if (manualExposureEnabled && hwCaps.supportsManualIso) {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("ISO", color = StudioColors.CoralRecord, fontSize = 10.sp, modifier = Modifier.width(26.dp))
                        Slider(
                            value = manualIso.toFloat(),
                            onValueChange = { manualIso = it.roundToInt() },
                            valueRange = (hwCaps.isoRange?.lower?.toFloat() ?: 100f)..(hwCaps.isoRange?.upper?.toFloat()?.coerceAtMost(3200f) ?: 1600f),
                            modifier = Modifier.weight(1f).height(20.dp),
                            colors = SliderDefaults.colors(thumbColor = StudioColors.CoralRecord, activeTrackColor = StudioColors.CoralRecord)
                        )
                        Text("1/${(1000 / manualShutterMs).coerceAtLeast(1)}s", color = StudioColors.AmberGold, fontSize = 10.sp, modifier = Modifier.padding(start = 8.dp).width(44.dp))
                        Slider(
                            value = manualShutterMs.toFloat(),
                            onValueChange = { manualShutterMs = it.roundToInt() },
                            valueRange = 2f..60f,
                            modifier = Modifier.weight(0.9f).height(20.dp),
                            colors = SliderDefaults.colors(thumbColor = StudioColors.AmberGold, activeTrackColor = StudioColors.AmberGold)
                        )
                    }
                } else {
                    Row(modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("EV", color = StudioColors.AmberGold, fontSize = 10.sp, modifier = Modifier.width(24.dp))
                        Slider(
                            value = exposureCompIndex.toFloat(),
                            onValueChange = { exposureCompIndex = it.roundToInt() },
                            valueRange = -4f..4f,
                            modifier = Modifier.weight(1f).height(20.dp),
                            colors = SliderDefaults.colors(thumbColor = StudioColors.AmberGold, activeTrackColor = StudioColors.AmberGold)
                        )
                        Text(if (manualFocusEnabled) "Focus" else "Zoom", color = StudioColors.CyanAccent, fontSize = 10.sp, modifier = Modifier.padding(start = 8.dp).width(34.dp))
                        Slider(
                            value = if (manualFocusEnabled) focusDistance else zoomRatio,
                            onValueChange = { if (manualFocusEnabled) focusDistance = it else zoomRatio = it },
                            modifier = Modifier.weight(1f).height(20.dp),
                            colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
                        )
                    }
                }
            }

            if (!isVideoMode) {
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ArFaceEffect.entries.forEach { fx ->
                        val active = fx == arFaceEffect
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) StudioColors.VioletAccent else Color.White.copy(alpha = 0.12f))
                                .clickable { arFaceEffect = fx }
                                .padding(horizontal = 9.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = if (fx == ArFaceEffect.NONE) "AR: Off" else fx.label,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LensFilters.all.take(30).forEach { filter ->
                    val active = filter.id == selectedFilter.id
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) StudioColors.CyanAccent else Color.White.copy(alpha = 0.12f))
                            .border(1.dp, if (active) StudioColors.CyanAccent else filter.badgeColor.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            .clickable { selectedFilter = filter }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Text(filter.name, color = if (active) Color(0xFF04141A) else Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "PHOTO",
                    color = if (!isVideoMode) StudioColors.CyanAccent else Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = !isRecording) { isVideoMode = false }.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(70.dp)
                        .clip(CircleShape)
                        .border(4.dp, Color.White, CircleShape)
                        .padding(6.dp)
                        .clip(if (isRecording) RoundedCornerShape(14.dp) else CircleShape)
                        .background(
                            when {
                                isRecording -> StudioColors.CoralRecord
                                isVideoMode -> StudioColors.CoralRecord
                                else -> Color.White
                            }
                        )
                        .clickable(enabled = !isCapturing && countdown == 0) {
                            if (isVideoMode) {
                                if (!hasAudioPerm) {
                                    permLauncher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
                                    return@clickable
                                }
                                val vc = videoCaptureRef ?: return@clickable
                                if (isRecording) {
                                    activeRecording?.stop()
                                    activeRecording = null
                                    isRecording = false
                                } else {
                                    val values = ContentValues().apply {
                                        put(MediaStore.Video.Media.DISPLAY_NAME, "LensCraft_Vid_${System.currentTimeMillis()}.mp4")
                                        put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                                            put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/LensCraft")
                                        }
                                    }
                                    val output = MediaStoreOutputOptions.Builder(
                                        context.contentResolver,
                                        MediaStore.Video.Media.EXTERNAL_CONTENT_URI
                                    ).setContentValues(values).build()

                                    activeRecording = vc.output
                                        .prepareRecording(context, output)
                                        .withAudioEnabled()
                                        .start(ContextCompat.getMainExecutor(context)) { event ->
                                            if (event is VideoRecordEvent.Finalize) {
                                                isRecording = false
                                                if (!event.hasError()) {
                                                    lastRecordedVideoUri = event.outputResults.outputUri
                                                    statusBanner = "Video saved to Movies/LensCraft!"
                                                } else {
                                                    statusBanner = "Record error: ${event.error}"
                                                }
                                            }
                                        }
                                    isRecording = true
                                    lastRecordedVideoUri = null
                                    statusBanner = null
                                }
                            } else {
                                if (timerSec > 0) {
                                    scope.launch {
                                        for (t in timerSec downTo 1) {
                                            countdown = t
                                            delay(1000)
                                        }
                                        countdown = 0
                                        captureHighResPhoto()
                                    }
                                } else {
                                    captureHighResPhoto()
                                }
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    if (isCapturing) {
                        CircularProgressIndicator(color = StudioColors.CyanAccent, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = "VIDEO",
                    color = if (isVideoMode) StudioColors.CoralRecord else Color.White.copy(alpha = 0.6f),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable(enabled = !isRecording) { isVideoMode = true }.padding(horizontal = 16.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK
                        else CameraSelector.LENS_FACING_FRONT
                    },
                    enabled = !isRecording,
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Cameraswitch,
                        contentDescription = "Selfie / Flip Camera",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}
