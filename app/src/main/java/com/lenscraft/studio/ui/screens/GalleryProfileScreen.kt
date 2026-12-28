package com.lenscraft.studio.ui.screens

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.TextButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.AiBackendClient
import com.lenscraft.studio.media.BackendAiConfig
import com.lenscraft.studio.media.SavedProject
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class MediaGalleryItem(
    val id: Long,
    val title: String,
    val uri: Uri,
    val isVideo: Boolean
)

@Composable
fun GalleryProfileScreen(
    draftProjects: List<SavedProject>,
    onOpenPhoto: (Uri) -> Unit,
    onOpenVideo: (Uri) -> Unit,
    onOpenProject: (SavedProject) -> Unit
) {
    val context = LocalContext.current

    var selectedTab by remember { mutableStateOf("Media") } // Media, Drafts, Cloud AI
    var galleryItems by remember { mutableStateOf<List<MediaGalleryItem>>(emptyList()) }
    var favoriteIds by remember { mutableStateOf<Set<Long>>(emptySet()) }

    val initialCfg = remember { AiBackendClient.loadConfig(context) }
    var backendUrl by remember { mutableStateOf(initialCfg.endpointUrl) }
    var backendToken by remember { mutableStateOf(initialCfg.bearerToken) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedTab) {
        if (selectedTab == "Media") {
            galleryItems = queryLensCraftMedia(context)
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.BgCanvas),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Studio Profile & Gallery", color = StudioColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Your LensCraft exports, drafts & AI privacy settings", color = StudioColors.TextSecondary, fontSize = 12.sp)
                }
            }
        }

        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Media", "Drafts", "Cloud AI").forEach { tab ->
                    val active = tab == selectedTab
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                            .clickable { selectedTab = tab }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = tab,
                            color = if (active) Color(0xFF04141A) else StudioColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        when (selectedTab) {
            "Media" -> {
                if (galleryItems.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioColors.BgCard)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No LensCraft photos or videos yet. Capture or export to see them here!",
                                color = StudioColors.TextSecondary,
                                fontSize = 13.sp
                            )
                        }
                    }
                } else {
                    items(galleryItems, key = { "${it.isVideo}_${it.id}" }) { item ->
                        val isFav = favoriteIds.contains(item.id)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioColors.BgCard)
                                .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(14.dp))
                                .clickable {
                                    if (item.isVideo) onOpenVideo(item.uri) else onOpenPhoto(item.uri)
                                }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(StudioColors.BgElevated),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (item.isVideo) Icons.Rounded.Movie else Icons.Rounded.Image,
                                        contentDescription = null,
                                        tint = if (item.isVideo) StudioColors.VioletAccent else StudioColors.CyanAccent
                                    )
                                }
                                Column {
                                    Text(
                                        text = item.title,
                                        color = StudioColors.TextPrimary,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (item.isVideo) "Video • Tap to edit" else "Photo • Tap to edit",
                                        color = StudioColors.TextMuted,
                                        fontSize = 11.sp
                                    )
                                }
                            }
                            IconButton(onClick = {
                                favoriteIds = if (isFav) favoriteIds - item.id else favoriteIds + item.id
                            }) {
                                Icon(
                                    imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                    contentDescription = "Favorite",
                                    tint = if (isFav) StudioColors.CoralRecord else StudioColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            "Drafts" -> {
                if (draftProjects.isEmpty()) {
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(StudioColors.BgCard)
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No saved drafts yet.", color = StudioColors.TextSecondary, fontSize = 13.sp)
                        }
                    }
                } else {
                    items(draftProjects, key = { it.id }) { proj ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(StudioColors.BgCard)
                                .clickable { onOpenProject(proj) }
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(proj.title, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("${proj.aspectLabel} • ${proj.speed}x", color = StudioColors.TextSecondary, fontSize = 12.sp)
                            }
                            Text("Open", color = StudioColors.CyanAccent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            "Cloud AI" -> {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .background(StudioColors.BgCard)
                            .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(18.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.Security, contentDescription = null, tint = StudioColors.EmeraldSuccess)
                            Text("Secure Cloud AI Proxy", color = StudioColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        }
                        Text(
                            text = "On-device AI (Portrait Blur, Face Tracking, 105+ Filters) works 100% offline. For heavy cloud AI (Object Removal, Auto-Captions, 4K+ Generative Upscale), connect your own secure HTTPS backend proxy. No API keys are stored in the APK.",
                            color = StudioColors.TextSecondary,
                            fontSize = 12.sp
                        )

                        OutlinedTextField(
                            value = backendUrl,
                            onValueChange = { backendUrl = it },
                            label = { Text("Backend Proxy HTTPS URL") },
                            placeholder = { Text("https://your-ai-proxy.example.com") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StudioColors.CyanAccent,
                                unfocusedBorderColor = StudioColors.BorderSubtle,
                                focusedTextColor = StudioColors.TextPrimary,
                                unfocusedTextColor = StudioColors.TextPrimary
                            )
                        )

                        OutlinedTextField(
                            value = backendToken,
                            onValueChange = { backendToken = it },
                            label = { Text("Session / Proxy Bearer Token (Optional)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = StudioColors.CyanAccent,
                                unfocusedBorderColor = StudioColors.BorderSubtle,
                                focusedTextColor = StudioColors.TextPrimary,
                                unfocusedTextColor = StudioColors.TextPrimary
                            )
                        )

                        Button(
                            onClick = {
                                AiBackendClient.saveConfig(context, BackendAiConfig(backendUrl, backendToken))
                                savedMsg = "Cloud AI backend settings saved securely."
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = StudioColors.CyanAccent,
                                contentColor = Color(0xFF04141A)
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.CloudDone, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Save Backend Config", fontWeight = FontWeight.Bold)
                        }

                        savedMsg?.let {
                            Text(it, color = StudioColors.EmeraldSuccess, fontSize = 12.sp)
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(10.dp))
                    AppUpdaterCard()
                    Spacer(modifier = Modifier.height(10.dp))
                    var crashText by remember { mutableStateOf(com.lenscraft.studio.media.CrashLogger.readLastCrash(context)) }
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = StudioColors.BgCard),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("🛠️ Crash Log (Diagnostics)", color = StudioColors.TextPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                if (crashText.isBlank()) "✅ कोई क्रैश रिकॉर्ड नहीं मिला।" else crashText.take(260) + if (crashText.length > 260) "..." else "",
                                color = StudioColors.TextSecondary,
                                fontSize = 11.sp
                            )
                            if (crashText.isNotBlank()) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(onClick = {
                                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                                        cb.setPrimaryClip(android.content.ClipData.newPlainText("LensCraft Crash Log", crashText))
                                    }) { Text("Copy Log", fontSize = 11.5.sp) }
                                    TextButton(onClick = {
                                        com.lenscraft.studio.media.CrashLogger.clear(context)
                                        crashText = ""
                                    }) { Text("Clear", fontSize = 11.5.sp, color = StudioColors.CoralRecord) }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun queryLensCraftMedia(context: Context): List<MediaGalleryItem> =
    withContext(Dispatchers.IO) {
        val list = mutableListOf<MediaGalleryItem>()
        runCatching {
            val imgProj = arrayOf(MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME)
            context.contentResolver.query(
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                imgProj,
                "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?",
                arrayOf("LensCraft%"),
                "${MediaStore.Images.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                while (c.moveToNext() && list.size < 40) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                    list.add(MediaGalleryItem(id, c.getString(nameCol), uri, isVideo = false))
                }
            }

            val vidProj = arrayOf(MediaStore.Video.Media._ID, MediaStore.Video.Media.DISPLAY_NAME)
            context.contentResolver.query(
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
                vidProj,
                "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ?",
                arrayOf("LensCraft%"),
                "${MediaStore.Video.Media.DATE_ADDED} DESC"
            )?.use { c ->
                val idCol = c.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = c.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                while (c.moveToNext() && list.size < 80) {
                    val id = c.getLong(idCol)
                    val uri = ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, id)
                    list.add(MediaGalleryItem(id, c.getString(nameCol), uri, isVideo = true))
                }
            }
        }
        list
    }
