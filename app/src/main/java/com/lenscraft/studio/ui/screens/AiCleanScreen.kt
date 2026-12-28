package com.lenscraft.studio.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.AiPortraitCleaner
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun AiCleanScreen(
    initialImageUri: Uri? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var selectedUri by remember { mutableStateOf(initialImageUri) }
    var originalBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var cleanedBitmap by remember { mutableStateOf<Bitmap?>(null) }

    var bokehStrength by remember { mutableFloatStateOf(0.68f) }
    var clarityBoost by remember { mutableFloatStateOf(0.45f) }
    var glowBoost by remember { mutableFloatStateOf(0.35f) }
    var splitFraction by remember { mutableFloatStateOf(0.55f) }
    var targetResolution by remember { mutableIntStateOf(2560) } // 1920=HD, 2560=2K, 3840=4K

    var isProcessing by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedUri = uri
            statusMessage = null
        }
    }

    LaunchedEffect(selectedUri) {
        val uri = selectedUri ?: return@LaunchedEffect
        isProcessing = true
        statusMessage = null
        val loaded = decodeBitmapSafely(context, uri)
        originalBitmap = loaded
        if (loaded != null) {
            AiPortraitCleaner.cleanPortrait(loaded, bokehStrength, clarityBoost, glowBoost)
                .onSuccess { cleanedBitmap = it }
                .onFailure { statusMessage = "AI Clean failed: ${it.message}" }
        }
        isProcessing = false
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.BgCanvas)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = "AI Portrait Studio",
                    color = StudioColors.TextPrimary,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "DSLR background blur • Crisp 2K / 4K save",
                    color = StudioColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioColors.BgCard)
                    .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(12.dp))
                    .clickable {
                        picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AddPhotoAlternate,
                        contentDescription = "Pick Photo",
                        tint = StudioColors.CyanAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Photo",
                        color = StudioColors.TextPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Before / After Interactive Preview
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(StudioColors.BgCard)
                .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(20.dp)),
            contentAlignment = Alignment.Center
        ) {
            val orig = originalBitmap
            val clean = cleanedBitmap

            if (orig == null) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            picker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .clip(CircleShape)
                            .background(StudioColors.CyanAccent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AddPhotoAlternate,
                            contentDescription = null,
                            tint = StudioColors.CyanAccent,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = "Tap to select a portrait photo",
                        color = StudioColors.TextPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = "Keeps real background with DSLR blur & 4K clarity",
                        color = StudioColors.TextMuted,
                        fontSize = 12.sp
                    )
                }
            } else {
                val origImg = remember(orig) { orig.asImageBitmap() }
                val cleanImg = remember(clean) { (clean ?: orig).asImageBitmap() }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures { change, _ ->
                                change.consume()
                                val frac = (change.position.x / size.width.toFloat()).coerceIn(0.05f, 0.95f)
                                splitFraction = frac
                            }
                        }
                ) {
                    val totalW = constraints.maxWidth
                    val splitX = (totalW * splitFraction).roundToInt()

                    // Full After (Cleaned) behind
                    Image(
                        bitmap = cleanImg,
                        contentDescription = "AI Cleaned",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Left clipped Before (Original)
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(with(LocalDensity.current) { splitX.toDp() })
                            .clipToBounds()
                    ) {
                        Image(
                            bitmap = origImg,
                            contentDescription = "Original",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(
                                width = this@BoxWithConstraints.maxWidth,
                                height = this@BoxWithConstraints.maxHeight
                            )
                        )
                    }

                    // Divider line + handle
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(splitX - 1, 0) }
                            .width(2.dp)
                            .fillMaxHeight()
                            .background(Color.White)
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(splitX - 18, (constraints.maxHeight / 2) - 18) }
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(StudioColors.CyanAccent),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CompareArrows,
                            contentDescription = "Compare",
                            tint = Color(0xFF04141A),
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    // Before / After Labels
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.Black.copy(alpha = 0.55f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("Before", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(StudioColors.CyanAccent.copy(alpha = 0.9f))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("AI 2K", color = Color(0xFF04141A), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isProcessing) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = StudioColors.CyanAccent)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "AI Cleaning & Enhancing...",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Sliders Panel
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(StudioColors.BgCard)
                .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(18.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            CleanSliderRow("DSLR Background Blur", bokehStrength) { bokehStrength = it }
            CleanSliderRow("Subject Clarity", clarityBoost) { clarityBoost = it }
            CleanSliderRow("Portrait Glow", glowBoost) { glowBoost = it }

            Spacer(modifier = Modifier.height(4.dp))

            // Resolution Selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    1920 to "HD 1080p",
                    2560 to "2K Ultra",
                    3840 to "4K Max"
                ).forEach { (dim, label) ->
                    val active = targetResolution == dim
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (active) StudioColors.VioletAccent else StudioColors.BgElevated)
                            .clickable { targetResolution = dim }
                            .padding(vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = {
                    val orig = originalBitmap ?: return@Button
                    scope.launch {
                        isProcessing = true
                        statusMessage = null
                        AiPortraitCleaner.cleanPortrait(orig, bokehStrength, clarityBoost, glowBoost)
                            .onSuccess { cleanedBitmap = it }
                            .onFailure { statusMessage = "Error: ${it.message}" }
                        isProcessing = false
                    }
                },
                enabled = originalBitmap != null && !isProcessing,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.BgElevated,
                    contentColor = StudioColors.CyanAccent
                )
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Apply AI", fontWeight = FontWeight.Bold)
            }

            Button(
                onClick = {
                    val bmp = cleanedBitmap ?: originalBitmap ?: return@Button
                    scope.launch {
                        isProcessing = true
                        AiPortraitCleaner.saveHighResToGallery(
                            context = context,
                            bitmap = bmp,
                            filePrefix = "LensCraft_AI",
                            targetMaxEdge = targetResolution
                        ).onSuccess {
                            statusMessage = "Saved to Pictures/LensCraft!"
                        }.onFailure {
                            statusMessage = "Save failed: ${it.message}"
                        }
                        isProcessing = false
                    }
                },
                enabled = (cleanedBitmap ?: originalBitmap) != null && !isProcessing,
                modifier = Modifier
                    .weight(1.2f)
                    .height(48.dp),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = StudioColors.CyanAccent,
                    contentColor = Color(0xFF04141A)
                )
            ) {
                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Save Portrait", fontWeight = FontWeight.Bold)
            }
        }

        statusMessage?.let { msg ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(StudioColors.EmeraldSuccess.copy(alpha = 0.14f))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = StudioColors.EmeraldSuccess,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = msg,
                    color = StudioColors.TextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun CleanSliderRow(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(label, color = StudioColors.TextSecondary, fontSize = 12.sp)
            Text("${(value * 100).roundToInt()}%", color = StudioColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            colors = SliderDefaults.colors(
                thumbColor = StudioColors.CyanAccent,
                activeTrackColor = StudioColors.CyanAccent,
                inactiveTrackColor = StudioColors.BgElevated
            )
        )
    }
}

private suspend fun decodeBitmapSafely(context: Context, uri: Uri): Bitmap? =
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
