package com.lenscraft.studio.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Compare
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FilterFrames
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.AiPortraitCleaner
import com.lenscraft.studio.media.BackgroundMode
import com.lenscraft.studio.media.ExportImageFormat
import com.lenscraft.studio.media.LensFilter
import com.lenscraft.studio.media.LensFilters
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.min
import kotlin.math.roundToInt

private enum class PhotoTool(val label: String, val icon: ImageVector) {
    FILTERS("Filters", Icons.Rounded.AutoFixHigh),
    ADJUST("Adjust", Icons.Rounded.Tune),
    CROP("Crop", Icons.Rounded.Crop),
    AI_BG("AI BG", Icons.Rounded.AutoAwesome),
    DRAW("Draw", Icons.Rounded.Brush),
    TEXT("Text", Icons.Rounded.TextFields),
    FRAMES("Frame", Icons.Rounded.FilterFrames)
}

private enum class FrameStyle(val label: String) {
    NONE("None"),
    WHITE("Minimal"),
    NEON("Neon"),
    CINEMA("Cinema")
}

private data class DrawStroke(
    val points: List<Offset>,
    val color: Color,
    val widthPx: Float
)

@Composable
fun PhotoEditorScreen(
    initialUri: Uri? = null,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf(initialUri) }
    var baseBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var workingBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    var showBefore by remember { mutableStateOf(false) }

    var activeTool by remember { mutableStateOf(PhotoTool.FILTERS) }
    var selectedCategory by remember { mutableStateOf("All") }
    var selectedFilter by remember { mutableStateOf(LensFilters.all.first()) }
    var filterIntensity by remember { mutableFloatStateOf(1f) }

    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(1f) }
    var saturation by remember { mutableFloatStateOf(1f) }
    var warmth by remember { mutableFloatStateOf(0f) }
    var vignette by remember { mutableFloatStateOf(0f) }

    var bgMode by remember { mutableStateOf(BackgroundMode.DSLR_BLUR) }
    var overlayText by remember { mutableStateOf("") }
    var overlayEmoji by remember { mutableStateOf("") }
    var frameStyle by remember { mutableStateOf(FrameStyle.NONE) }
    var targetResolution by remember { mutableIntStateOf(0) }
    var selectedFormat by remember { mutableStateOf(ExportImageFormat.JPEG) }

    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var currentBrushColor by remember { mutableStateOf(StudioColors.CyanAccent) }
    var activeStrokePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }

    var savedUri by remember { mutableStateOf<Uri?>(null) }
    var statusMsg by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            savedUri = null
            statusMsg = null
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        isProcessing = true
        val bmp = decodePhotoSafely(context, uri)
        baseBitmap = bmp
        workingBitmap = bmp
        strokes.clear()
        isProcessing = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.BgCanvas)
    ) {
        // Top Bar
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

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = { showBefore = !showBefore },
                    enabled = baseBitmap != null
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Compare,
                        contentDescription = "Before/After",
                        tint = if (showBefore) StudioColors.AmberGold else StudioColors.TextSecondary
                    )
                }

                IconButton(
                    onClick = {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = "Open Photo", tint = StudioColors.TextPrimary)
                }

                savedUri?.let { shareUri ->
                    IconButton(onClick = {
                        val share = Intent(Intent.ACTION_SEND).apply {
                            type = "image/*"
                            putExtra(Intent.EXTRA_STREAM, shareUri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(share, "Share Photo"))
                    }) {
                        Icon(Icons.Rounded.Share, contentDescription = "Share", tint = StudioColors.CyanAccent)
                    }
                }

                Button(
                    onClick = {
                        val bmp = workingBitmap ?: return@Button
                        scope.launch {
                            isProcessing = true
                            val rendered = renderFinalPhoto(
                                source = bmp,
                                filter = selectedFilter,
                                intensity = filterIntensity,
                                brightness = brightness,
                                contrast = contrast,
                                saturation = saturation,
                                warmth = warmth,
                                vignette = vignette,
                                strokes = strokes.toList(),
                                overlayText = overlayText,
                                overlayEmoji = overlayEmoji,
                                frameStyle = frameStyle
                            )
                            AiPortraitCleaner.saveHighResToGallery(
                                context = context,
                                bitmap = rendered,
                                filePrefix = "LensCraft_Photo",
                                targetMaxEdge = targetResolution,
                                format = selectedFormat
                            ).onSuccess { uri ->
                                savedUri = uri
                                statusMsg = "Saved to Pictures/LensCraft!"
                            }.onFailure {
                                statusMsg = "Save failed: ${it.message}"
                            }
                            isProcessing = false
                        }
                    },
                    enabled = workingBitmap != null && !isProcessing,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = StudioColors.CyanAccent,
                        contentColor = Color(0xFF04141A)
                    )
                ) {
                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Photo Canvas Area
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .background(Color(0xFF06070A))
                .padding(12.dp),
            contentAlignment = Alignment.Center
        ) {
            val displayBmp = if (showBefore) baseBitmap else workingBitmap
            if (displayBmp == null) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = null,
                        tint = StudioColors.CyanAccent,
                        modifier = Modifier.size(48.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Tap to open a photo", color = StudioColors.TextPrimary, fontWeight = FontWeight.SemiBold)
                }
            } else {
                val imgBmp = remember(displayBmp) { displayBmp.asImageBitmap() }
                val cmValues = remember(selectedFilter, filterIntensity, brightness, contrast, saturation, warmth) {
                    selectedFilter.toAndroidColorMatrix(
                        intensity = filterIntensity,
                        extraBrightness = brightness,
                        extraContrast = contrast,
                        extraSaturation = saturation,
                        extraWarmth = warmth
                    ).array
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(
                            width = when (frameStyle) {
                                FrameStyle.NONE -> 0.dp
                                FrameStyle.WHITE -> 8.dp
                                FrameStyle.NEON -> 4.dp
                                FrameStyle.CINEMA -> 2.dp
                            },
                            color = when (frameStyle) {
                                FrameStyle.NONE -> Color.Transparent
                                FrameStyle.WHITE -> Color.White
                                FrameStyle.NEON -> StudioColors.CyanAccent
                                FrameStyle.CINEMA -> Color.Black
                            }
                        )
                ) {
                    Image(
                        bitmap = imgBmp,
                        contentDescription = "Photo Canvas",
                        contentScale = ContentScale.Fit,
                        colorFilter = if (showBefore) null else ColorFilter.colorMatrix(ColorMatrix(cmValues)),
                        modifier = Modifier.fillMaxSize()
                    )

                    // Freehand Drawing Canvas
                    if (!showBefore) {
                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    if (activeTool == PhotoTool.DRAW) {
                                        Modifier.pointerInput(currentBrushColor) {
                                            detectDragGestures(
                                                onDragStart = { offset ->
                                                    activeStrokePoints = listOf(offset)
                                                },
                                                onDrag = { change, _ ->
                                                    change.consume()
                                                    activeStrokePoints = activeStrokePoints + change.position
                                                },
                                                onDragEnd = {
                                                    if (activeStrokePoints.size > 1) {
                                                        strokes.add(DrawStroke(activeStrokePoints, currentBrushColor, 10f))
                                                    }
                                                    activeStrokePoints = emptyList()
                                                }
                                            )
                                        }
                                    } else Modifier
                                )
                        ) {
                            strokes.forEach { s ->
                                for (i in 0 until s.points.size - 1) {
                                    drawLine(
                                        color = s.color,
                                        start = s.points[i],
                                        end = s.points[i + 1],
                                        strokeWidth = s.widthPx,
                                        cap = StrokeCap.Round
                                    )
                                }
                            }
                            for (i in 0 until activeStrokePoints.size - 1) {
                                drawLine(
                                    color = currentBrushColor,
                                    start = activeStrokePoints[i],
                                    end = activeStrokePoints[i + 1],
                                    strokeWidth = 10f,
                                    cap = StrokeCap.Round
                                )
                            }
                            if (vignette > 0.02f) {
                                drawCircle(
                                    color = Color.Black.copy(alpha = vignette * 0.45f),
                                    radius = size.maxDimension * 0.65f,
                                    style = Stroke(width = size.maxDimension * 0.35f)
                                )
                            }
                        }
                    }

                    // Cinema Bars
                    if (frameStyle == FrameStyle.CINEMA) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .align(Alignment.TopCenter)
                                .background(Color.Black)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(28.dp)
                                .align(Alignment.BottomCenter)
                                .background(Color.Black)
                        )
                    }

                    // Text & Emoji Overlay
                    if (!showBefore && (overlayText.isNotBlank() || overlayEmoji.isNotBlank())) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 26.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = "${overlayEmoji.trim()} ${overlayText.trim()}".trim(),
                                color = Color.White,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (showBefore) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color.Black.copy(alpha = 0.7f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text("ORIGINAL", color = StudioColors.AmberGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = StudioColors.CyanAccent)
                }
            }
        }

        statusMsg?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(StudioColors.EmeraldSuccess.copy(alpha = 0.16f))
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = StudioColors.EmeraldSuccess, modifier = Modifier.size(16.dp))
                Text(msg, color = StudioColors.TextPrimary, fontSize = 12.sp)
            }
        }

        // Active Tool Controls Panel
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .background(StudioColors.BgSurface)
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            when (activeTool) {
                PhotoTool.FILTERS -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        // Category Chips
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            LensFilters.categories.forEach { cat ->
                                val active = cat == selectedCategory
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                        .clickable { selectedCategory = cat }
                                        .padding(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(cat, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        // Filter Chips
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
                                        .padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Text(
                                        text = f.name,
                                        color = if (active) Color(0xFF04141A) else StudioColors.TextPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        // Intensity Slider
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Intensity", color = StudioColors.TextSecondary, fontSize = 11.sp, modifier = Modifier.width(58.dp))
                            Slider(
                                value = filterIntensity,
                                onValueChange = { filterIntensity = it },
                                modifier = Modifier.weight(1f).height(24.dp),
                                colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
                            )
                            Text("${(filterIntensity * 100).roundToInt()}%", color = StudioColors.CyanAccent, fontSize = 11.sp, modifier = Modifier.width(36.dp))
                        }
                    }
                }

                PhotoTool.ADJUST -> {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        PhotoAdjRow("Bright", brightness, -0.4f..0.4f) { brightness = it }
                        PhotoAdjRow("Contrast", contrast, 0.6f..1.5f) { contrast = it }
                        PhotoAdjRow("Sat", saturation, 0f..1.8f) { saturation = it }
                        PhotoAdjRow("Warmth", warmth, -0.6f..0.6f) { warmth = it }
                        PhotoAdjRow("Vignette", vignette, 0f..1f) { vignette = it }
                    }
                }

                PhotoTool.CROP -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val bmp = workingBitmap ?: return@Button
                                    val m = Matrix().apply { postRotate(90f) }
                                    workingBitmap = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioColors.BgCard)
                            ) {
                                Icon(Icons.Rounded.CropRotate, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Rotate 90°", fontSize = 11.sp)
                            }
                            Button(
                                onClick = {
                                    val bmp = workingBitmap ?: return@Button
                                    val m = Matrix().apply { preScale(-1f, 1f) }
                                    workingBitmap = Bitmap.createBitmap(bmp, 0, 0, bmp.width, bmp.height, m, true)
                                },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = StudioColors.BgCard)
                            ) {
                                Icon(Icons.Rounded.Flip, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Flip H", fontSize = 11.sp)
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf("1:1" to 1f, "4:5" to 4f / 5f, "16:9" to 16f / 9f).forEach { (lbl, ratio) ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(StudioColors.BgElevated)
                                        .clickable {
                                            val bmp = workingBitmap ?: return@clickable
                                            workingBitmap = cropToAspect(bmp, ratio)
                                        }
                                        .padding(vertical = 8.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text("Crop $lbl", color = StudioColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                PhotoTool.AI_BG -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BackgroundMode.entries.forEach { mode ->
                                val active = mode == bgMode
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                                        .clickable {
                                            bgMode = mode
                                            if (mode == BackgroundMode.REMOVE_TRANSPARENT) {
                                                selectedFormat = ExportImageFormat.PNG
                                            }
                                            val src = baseBitmap ?: return@clickable
                                            scope.launch {
                                                isProcessing = true
                                                AiPortraitCleaner.cleanPortrait(src, bgMode = mode)
                                                    .onSuccess { workingBitmap = it }
                                                isProcessing = false
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = mode.label,
                                        color = if (active) Color(0xFF04141A) else Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(0 to "Original", 1920 to "1080p", 2560 to "2K").forEach { (res, lbl) ->
                                val active = targetResolution == res
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) StudioColors.VioletAccent else StudioColors.BgCard)
                                        .clickable { targetResolution = res }
                                        .padding(vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(lbl, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            ExportImageFormat.entries.forEach { fmt ->
                                val active = selectedFormat == fmt
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                                        .clickable { selectedFormat = fmt }
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        fmt.label,
                                        color = if (active) Color(0xFF04141A) else Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                PhotoTool.DRAW -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf(
                                    StudioColors.CyanAccent,
                                    Color.White,
                                    StudioColors.CoralRecord,
                                    StudioColors.AmberGold,
                                    StudioColors.VioletAccent
                                ).forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c)
                                            .border(
                                                width = if (c == currentBrushColor) 3.dp else 1.dp,
                                                color = Color.White,
                                                shape = CircleShape
                                            )
                                            .clickable { currentBrushColor = c }
                                    )
                                }
                            }
                            TextButton(onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) }) {
                                Icon(Icons.AutoMirrored.Rounded.Undo, contentDescription = "Undo", tint = StudioColors.TextPrimary)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Undo", color = StudioColors.TextPrimary, fontSize = 12.sp)
                            }
                        }
                        Text("Drag finger on the photo above to draw", color = StudioColors.TextSecondary, fontSize = 12.sp)
                    }
                }

                PhotoTool.TEXT -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = overlayText,
                            onValueChange = { overlayText = it },
                            placeholder = { Text("Type text overlay...", fontSize = 12.sp) },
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
                            listOf("🔥", "✨", "👑", "❤️", "😎", "Clear").forEach { em ->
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
                                        .padding(horizontal = 10.dp, vertical = 5.dp)
                                ) {
                                    Text(em, color = StudioColors.TextPrimary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }

                PhotoTool.FRAMES -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FrameStyle.entries.forEach { st ->
                            val active = st == frameStyle
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                                    .clickable { frameStyle = st }
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = st.label,
                                    color = if (active) Color(0xFF04141A) else Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Bottom Tool Dock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(StudioColors.BgCanvas)
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            PhotoTool.entries.forEach { tool ->
                val active = tool == activeTool
                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (active) StudioColors.BgElevated else Color.Transparent)
                        .clickable { activeTool = tool }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = tool.icon,
                        contentDescription = tool.label,
                        tint = if (active) StudioColors.CyanAccent else StudioColors.TextSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = tool.label,
                        color = if (active) StudioColors.CyanAccent else StudioColors.TextSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun PhotoAdjRow(
    label: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onChange: (Float) -> Unit
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = StudioColors.TextSecondary, fontSize = 10.sp, modifier = Modifier.width(54.dp))
        Slider(
            value = value,
            onValueChange = onChange,
            valueRange = range,
            modifier = Modifier.weight(1f).height(20.dp),
            colors = SliderDefaults.colors(thumbColor = StudioColors.CyanAccent, activeTrackColor = StudioColors.CyanAccent)
        )
    }
}

private fun cropToAspect(src: Bitmap, ratio: Float): Bitmap {
    val w = src.width
    val h = src.height
    val currentRatio = w.toFloat() / h.toFloat()
    val (cw, ch) = if (currentRatio > ratio) {
        (h * ratio).roundToInt().coerceAtMost(w) to h
    } else {
        w to (w / ratio).roundToInt().coerceAtMost(h)
    }
    val x = ((w - cw) / 2).coerceAtLeast(0)
    val y = ((h - ch) / 2).coerceAtLeast(0)
    return Bitmap.createBitmap(src, x, y, cw, ch)
}

private suspend fun renderFinalPhoto(
    source: Bitmap,
    filter: LensFilter,
    intensity: Float,
    brightness: Float,
    contrast: Float,
    saturation: Float,
    warmth: Float,
    vignette: Float,
    strokes: List<DrawStroke>,
    overlayText: String,
    overlayEmoji: String,
    frameStyle: FrameStyle
): Bitmap = withContext(Dispatchers.Default) {
    val filtered = LensFilters.applyToBitmap(
        source = source,
        filter = filter,
        intensity = intensity,
        extraBrightness = brightness,
        extraContrast = contrast,
        extraSaturation = saturation,
        extraWarmth = warmth
    )
    val canvas = Canvas(filtered)

    if (vignette > 0.02f) {
        val rad = maxOf(filtered.width, filtered.height) * 0.72f
        val p = Paint().apply {
            shader = RadialGradient(
                filtered.width / 2f,
                filtered.height / 2f,
                rad,
                intArrayOf(0x00000000, ((vignette * 180).roundToInt() shl 24)),
                floatArrayOf(0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, filtered.width.toFloat(), filtered.height.toFloat(), p)
    }

    if (strokes.isNotEmpty()) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        strokes.forEach { s ->
            p.color = s.color.toArgb()
            p.strokeWidth = s.widthPx * (filtered.width / 400f).coerceAtLeast(1f)
            val path = Path()
            s.points.forEachIndexed { idx, pt ->
                if (idx == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
            }
            canvas.drawPath(path, p)
        }
    }

    if (overlayText.isNotBlank() || overlayEmoji.isNotBlank()) {
        val text = "${overlayEmoji.trim()} ${overlayText.trim()}".trim()
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = min(filtered.width, filtered.height) * 0.06f
            textAlign = Paint.Align.CENTER
            setShadowLayer(8f, 0f, 3f, android.graphics.Color.BLACK)
        }
        canvas.drawText(text, filtered.width / 2f, filtered.height * 0.9f, tp)
    }

    if (frameStyle != FrameStyle.NONE) {
        val fp = Paint().apply {
            style = Paint.Style.STROKE
            strokeWidth = min(filtered.width, filtered.height) * 0.025f
            color = when (frameStyle) {
                FrameStyle.WHITE -> android.graphics.Color.WHITE
                FrameStyle.NEON -> 0xFF00E5FF.toInt()
                else -> android.graphics.Color.BLACK
            }
        }
        canvas.drawRect(0f, 0f, filtered.width.toFloat(), filtered.height.toFloat(), fp)
    }
    filtered
}

private suspend fun decodePhotoSafely(context: Context, uri: Uri): Bitmap? =
    withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val src = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val maxDim = maxOf(w, h)
                    if (maxDim > 2560) {
                        val scale = 2560f / maxDim.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }
        }.getOrNull()
    }
