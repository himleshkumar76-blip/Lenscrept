package com.lenscraft.studio.ui.screens

import android.app.Activity
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.lenscraft.studio.media.AssistantAction
import com.lenscraft.studio.media.FrameAdvice
import com.lenscraft.studio.media.LensCraftAssistantEngine
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.launch

private data class CopilotMessage(val fromUser: Boolean, val text: String)

/** Floating circular AI Copilot trigger button usable anywhere in the app. */
@Composable
fun LensCraftCopilotFab(
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    FloatingActionButton(
        onClick = onClick,
        shape = CircleShape,
        containerColor = Color.Transparent,
        contentColor = Color.White,
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(listOf(StudioColors.CyanAccent, StudioColors.VioletAccent))
            )
            .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape)
    ) {
        Icon(
            imageVector = Icons.Rounded.AutoAwesome,
            contentDescription = "AI Copilot",
            tint = Color(0xFF041318),
            modifier = Modifier.size(24.dp)
        )
    }
}

/**
 * Full-app voice & text AI Copilot dialog.
 * - Outside editor: navigates tabs, opens Camera, Video/Photo picker, Templates, Assets, Profile, Settings.
 * - Inside editor: adjusts brightness/contrast/sat/warmth/exposure/sharpen, filters, speed, ratio,
 *   text overlay, mute/play, undo/redo, before/after, export, presets, AND runs real on-device
 *   pixel analysis to give honest Hindi/Hinglish editing advice.
 */
@Composable
fun LensCraftAssistantDialog(
    inEditor: Boolean,
    onAnalyzeFrame: (suspend () -> FrameAdvice?)? = null,
    onApplyAdvice: ((FrameAdvice) -> Unit)? = null,
    onExecuteAction: (AssistantAction) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var isAnalyzing by remember { mutableStateOf(false) }
    var latestAdvice by remember { mutableStateOf<FrameAdvice?>(null) }

    val messages = remember {
        mutableStateListOf(
            CopilotMessage(
                fromUser = false,
                text = if (inEditor) {
                    "Namaste sir! Main aapka LensCraft AI Editor hoon. Bolkar ya likhkar kuch bhi karwayein — ya frame check karke main khud sahi lighting/color advice doonga."
                } else {
                    "Namaste sir! Main pura LensCraft app control kar sakta hoon. Boliye: 'Camera kholo', 'Video edit karo', 'Templates kholo', ya 'Settings kholo'."
                }
            )
        )
    }

    fun runFrameAnalysis() {
        if (onAnalyzeFrame == null) return
        scope.launch {
            isAnalyzing = true
            val advice = onAnalyzeFrame()
            latestAdvice = advice
            isAnalyzing = false
            if (advice != null) {
                messages.add(CopilotMessage(fromUser = false, text = advice.message))
            } else {
                messages.add(CopilotMessage(fromUser = false, text = "Sir, is video ka frame read nahi ho paya. Thoda play/pause karke dobara try karein."))
            }
        }
    }

    fun handleCommand(raw: String) {
        val clean = raw.trim()
        if (clean.isBlank()) return
        messages.add(CopilotMessage(fromUser = true, text = clean))
        val action = LensCraftAssistantEngine.parse(clean, inEditor = inEditor)
        messages.add(CopilotMessage(fromUser = false, text = action.reply))
        inputText = ""

        if (action is AssistantAction.AnalyzeCurrentFrame) {
            runFrameAnalysis()
        } else {
            onExecuteAction(action)
        }
    }

    // Auto-analyze current video frame when Copilot opens inside the editor
    LaunchedEffect(inEditor) {
        if (inEditor && onAnalyzeFrame != null && latestAdvice == null) {
            runFrameAnalysis()
        }
    }

    val voiceLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
            if (!spoken.isNullOrBlank()) {
                handleCommand(spoken)
            }
        }
    }

    fun startVoice() {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "Boliye sir — kya karna hai?")
        }
        runCatching { voiceLauncher.launch(intent) }
            .onFailure {
                messages.add(
                    CopilotMessage(
                        fromUser = false,
                        text = "Sir, is phone par voice service available nahi mili — kripya neeche likhkar command dein."
                    )
                )
            }
    }

    val quickChips = remember(inEditor) {
        if (inEditor) {
            listOf(
                "Frame check karo",
                "Brightness badhao",
                "Cinematic filter lagao",
                "9:16 karo",
                "Before after",
                "Export 1080p",
                "Reset karo"
            )
        } else {
            listOf(
                "Camera kholo",
                "Video edit karo",
                "Photo edit karo",
                "Templates kholo",
                "AI clean kholo",
                "Gallery kholo",
                "Settings kholo"
            )
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .clip(RoundedCornerShape(22.dp))
                .background(StudioColors.BgSurface)
                .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(22.dp))
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(StudioColors.CyanAccent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioColors.CyanAccent, modifier = Modifier.size(18.dp))
                    }
                    Column {
                        Text("LensCraft AI Copilot", color = StudioColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text(
                            if (inEditor) "Live Editor Mentor • Voice Control" else "Full-App Voice Control",
                            color = StudioColors.CyanAccent,
                            fontSize = 10.5.sp
                        )
                    }
                }
                IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioColors.TextSecondary)
                }
            }

            // Live Frame Advice Card (Editor mode only)
            if (inEditor && onAnalyzeFrame != null) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(StudioColors.BgCard)
                        .border(1.dp, StudioColors.CyanAccent.copy(alpha = 0.35f), RoundedCornerShape(14.dp))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.Visibility, contentDescription = null, tint = StudioColors.CyanAccent, modifier = Modifier.size(16.dp))
                            Text(
                                latestAdvice?.headline ?: "Checking current frame...",
                                color = StudioColors.TextPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (isAnalyzing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                color = StudioColors.CyanAccent,
                                strokeWidth = 2.dp
                            )
                        }
                    }

                    latestAdvice?.let { advice ->
                        val m = advice.metrics
                        Text(
                            text = "Luma ${(m.avgLuma * 100).toInt()}% • Contrast ${(m.contrastStd * 100).toInt()}% • Sat ${(m.avgSaturation * 100).toInt()}% • Tone ${if (m.warmBalance > 0.08f) "Warm" else if (m.warmBalance < -0.08f) "Cool" else "Neutral"}",
                            color = StudioColors.TextSecondary,
                            fontSize = 10.sp
                        )
                        if (onApplyAdvice != null) {
                            Button(
                                onClick = {
                                    onApplyAdvice(advice)
                                    messages.add(CopilotMessage(fromUser = false, text = "Ji sir, meri advice apply kar di! Ab video dekhiye aur batayein kaisa lag raha hai."))
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = StudioColors.CyanAccent,
                                    contentColor = Color(0xFF041318)
                                ),
                                modifier = Modifier.fillMaxWidth().height(34.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(advice.actionLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Chat history
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 120.dp, max = 230.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(StudioColors.BgCanvas)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(messages) { msg ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = if (msg.fromUser) Arrangement.End else Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.86f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (msg.fromUser) StudioColors.VioletAccent.copy(alpha = 0.30f)
                                    else StudioColors.BgElevated
                                )
                                .border(
                                    0.75.dp,
                                    if (msg.fromUser) StudioColors.VioletAccent.copy(alpha = 0.55f) else StudioColors.BorderSubtle,
                                    RoundedCornerShape(12.dp)
                                )
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = msg.text,
                                color = StudioColors.TextPrimary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Quick command chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickChips.forEach { chip ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .background(StudioColors.BgCard)
                            .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(20.dp))
                            .clickable { handleCommand(chip) }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(chip, color = StudioColors.CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                    }
                }
            }

            // Input bar with Mic + Send
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                IconButton(
                    onClick = { startVoice() },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StudioColors.CyanAccent.copy(alpha = 0.16f))
                        .border(1.dp, StudioColors.CyanAccent, CircleShape)
                ) {
                    Icon(Icons.Rounded.Mic, contentDescription = "Voice Command", tint = StudioColors.CyanAccent)
                }

                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = { Text("Boliye ya likhiye...", color = StudioColors.TextMuted, fontSize = 12.sp) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = StudioColors.CyanAccent,
                        unfocusedBorderColor = StudioColors.BorderSubtle,
                        focusedTextColor = StudioColors.TextPrimary,
                        unfocusedTextColor = StudioColors.TextPrimary,
                        focusedContainerColor = StudioColors.BgCard,
                        unfocusedContainerColor = StudioColors.BgCard
                    )
                )

                IconButton(
                    onClick = { handleCommand(inputText) },
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(StudioColors.CyanAccent)
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Send", tint = Color(0xFF041318), modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}
