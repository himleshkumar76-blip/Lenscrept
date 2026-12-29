package com.lenscraft.studio.ui.screens

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.speech.RecognizerIntent
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ClosedCaption
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.FileProvider
import com.lenscraft.studio.media.AiBackendClient
import com.lenscraft.studio.media.AiEditPlan
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Combined Cloud AI Auto-Edit Director + Audio Auto-Caption (.srt) dialog
 * connecting directly to the user's configured HTTPS Render Gemini backend.
 */
@Composable
fun LensCraftAiDirectorDialog(
    durationSec: Int,
    aspectLabel: String,
    onApplyPlan: (AiEditPlan) -> Unit,
    onApplyCaptionLine: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var mode by remember { mutableIntStateOf(0) } // 0 = AI Auto-Edit, 1 = Auto-Caption (.srt)
    var promptText by remember { mutableStateOf("") }
    var mood by remember { mutableStateOf("Cinematic") }
    var captionLang by remember { mutableStateOf("hi") }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf("") }
    var lastPlan by remember { mutableStateOf<AiEditPlan?>(null) }
    var srtResult by remember { mutableStateOf("") }

    val speechLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val spoken = res.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.trim().orEmpty()
            if (spoken.isNotEmpty()) {
                promptText = if (promptText.isBlank()) spoken else "$promptText $spoken"
            }
        }
    }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) {
            busy = true
            status = "⏳ ${if (captionLang == "en") "English" else "हिंदी"} Auto-Caption (.srt) बन रहा है..."
            scope.launch {
                val pair = withContext(Dispatchers.IO) {
                    runCatching {
                        val mime = context.contentResolver.getType(uri) ?: "audio/mp3"
                        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                        if (bytes.size > 5_500_000) return@runCatching "TOO_LARGE" to mime
                        Base64.encodeToString(bytes, Base64.NO_WRAP) to mime
                    }.getOrNull()
                }
                if (pair == null) {
                    busy = false
                    status = "❌ ऑडियो पढ़ा नहीं जा सका।"
                    return@launch
                }
                if (pair.first == "TOO_LARGE") {
                    busy = false
                    status = "⚠️ क्लिप बड़ी है (अधिकतम ~5 MB / 1–2 मिनट की ऑडियो चुनें)।"
                    return@launch
                }
                AiBackendClient.requestAutoCaptionSrt(context, pair.first, pair.second, captionLang)
                    .onSuccess { srt ->
                        busy = false
                        srtResult = srt
                        status = "✅ Auto-Caption (.srt) तैयार!"
                    }
                    .onFailure { err ->
                        busy = false
                        status = "❌ ${err.message}"
                    }
            }
        }
    }

    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 28.dp),
            shape = RoundedCornerShape(20.dp),
            color = StudioColors.BgSurface
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("✨ AI Director & Auto-Captions", color = StudioColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close", tint = StudioColors.TextSecondary)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == 0,
                        onClick = { mode = 0; status = "" },
                        leadingIcon = { Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("AI Auto-Edit", fontSize = 12.sp) }
                    )
                    FilterChip(
                        selected = mode == 1,
                        onClick = { mode = 1; status = "" },
                        leadingIcon = { Icon(Icons.Rounded.ClosedCaption, null, modifier = Modifier.size(16.dp)) },
                        label = { Text("Auto-Caption .srt", fontSize = 12.sp) }
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (mode == 0) {
                        Text(
                            "बताएं कि यह वीडियो कैसा एडिट करना है — AI पूरा प्लान (Trim, Speed, Filter, Animation, AI Grade, Text, Audio FX) बनाकर आपकी टाइमलाइन पर अपने आप लागू करेगा।",
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        OutlinedTextField(
                            value = promptText,
                            onValueChange = { promptText = it },
                            label = { Text("जैसे: इसे फनी तेज Reel जैसा एडिट करो", fontSize = 12.sp) },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 3,
                            trailingIcon = {
                                IconButton(onClick = {
                                    val i = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                                        putExtra(RecognizerIntent.EXTRA_LANGUAGE, "hi-IN")
                                        putExtra(RecognizerIntent.EXTRA_PROMPT, "एडिट निर्देश बोलें...")
                                    }
                                    runCatching { speechLauncher.launch(i) }
                                }) {
                                    Icon(Icons.Rounded.Mic, contentDescription = "Speak", tint = StudioColors.CyanAccent)
                                }
                            }
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                        ) {
                            listOf("Cinematic", "Comedy", "Sad", "Suspense", "Vlog", "Study").forEach { m ->
                                FilterChip(selected = mood == m, onClick = { mood = m }, label = { Text(m, fontSize = 11.5.sp) })
                            }
                        }
                        Button(
                            enabled = !busy,
                            onClick = {
                                busy = true
                                status = "⏳ Cloud AI एडिट प्लान बना रहा है..."
                                scope.launch {
                                    AiBackendClient.requestAutoEditPlan(
                                        context = context,
                                        videoDescription = promptText.ifBlank { "Indian creator $mood reel" },
                                        durationSec = durationSec.coerceAtLeast(5),
                                        format = aspectLabel,
                                        mood = mood
                                    ).onSuccess { plan ->
                                        busy = false
                                        lastPlan = plan
                                        status = "✅ प्लान तैयार! नीचे 'टाइमलाइन पर लागू करें' दबाएं।"
                                    }.onFailure { err ->
                                        busy = false
                                        status = "❌ ${err.message}"
                                    }
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioColors.CyanAccent, contentColor = Color(0xFF041318)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Thinking..." else "✨ AI Auto-Edit प्लान बनाएं", fontWeight = FontWeight.Bold)
                        }
                        lastPlan?.let { p ->
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = StudioColors.BgCard),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(p.summary, color = StudioColors.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                    Text(
                                        "Trim: ${p.trimStartSec.toInt()}s–${p.trimEndSec.toInt()}s • Speed: ${p.speedMultiplier}x • Filter: ${p.filterPreset} • Anim: ${p.animationName}",
                                        color = StudioColors.CyanAccent,
                                        fontSize = 11.5.sp
                                    )
                                    if (p.overlayText.isNotBlank()) {
                                        Text("Text: ${p.overlayText}", color = StudioColors.TextSecondary, fontSize = 11.5.sp)
                                    }
                                    Button(
                                        onClick = {
                                            onApplyPlan(p)
                                            Toast.makeText(context, "AI एडिट टाइमलाइन पर लागू हो गया!", Toast.LENGTH_SHORT).show()
                                            onDismiss()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text("✅ टाइमलाइन पर लागू करें", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else {
                        Text(
                            "भाषा चुनें और फ़ोन से छोटी ऑडियो क्लिप (~5 MB / 1–2 मिनट) चुनें — Gemini टाइमकोड वाली .srt सबटाइटल फ़ाइल बनाएगा।",
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = captionLang == "hi", onClick = { captionLang = "hi" }, label = { Text("हिंदी", fontSize = 12.sp) })
                            FilterChip(selected = captionLang == "en", onClick = { captionLang = "en" }, label = { Text("English", fontSize = 12.sp) })
                        }
                        Button(
                            enabled = !busy,
                            onClick = { audioPicker.launch("audio/*") },
                            colors = ButtonDefaults.buttonColors(containerColor = StudioColors.CyanAccent, contentColor = Color(0xFF041318)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (busy) "Generating..." else "🎧 ऑडियो चुनें → Auto-Caption (.srt)", fontWeight = FontWeight.Bold)
                        }
                        if (srtResult.isNotBlank()) {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = StudioColors.BgCard),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    SelectionContainer {
                                        Text(srtResult, color = StudioColors.TextPrimary, fontSize = 12.sp, lineHeight = 17.sp)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                                        OutlinedButton(
                                            onClick = {
                                                val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                                cb.setPrimaryClip(ClipData.newPlainText("LensCraft SRT", srtResult))
                                                Toast.makeText(context, "SRT कॉपी हो गया!", Toast.LENGTH_SHORT).show()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("📋 कॉपी", fontSize = 11.5.sp) }
                                        Button(
                                            onClick = {
                                                val clean = srtResult.replace("```srt", "").replace("```", "").trim()
                                                val f = File(context.cacheDir, "lenscraft_captions_${System.currentTimeMillis()}.srt")
                                                f.writeText(clean, Charsets.UTF_8)
                                                val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", f)
                                                val sh = Intent(Intent.ACTION_SEND).apply {
                                                    type = "application/x-subrip"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(sh, ".srt शेयर करें"))
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(Icons.Rounded.Share, null, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(".srt शेयर", fontSize = 11.5.sp)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            val firstLine = srtResult.lines()
                                                .map { it.trim() }
                                                .firstOrNull { it.length >= 4 && !it.contains("-->") && !it.all { ch -> ch.isDigit() } && !it.startsWith("```") }
                                                .orEmpty()
                                            if (firstLine.isNotBlank()) {
                                                onApplyCaptionLine(firstLine.take(48))
                                                Toast.makeText(context, "पहली लाइन वीडियो टेक्स्ट में लग गई!", Toast.LENGTH_SHORT).show()
                                                onDismiss()
                                            }
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("➕ पहली लाइन वीडियो पर लगाएं", fontSize = 11.5.sp) }
                                }
                            }
                        }
                    }
                    if (status.isNotBlank()) {
                        Text(status, color = StudioColors.CyanAccent, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
