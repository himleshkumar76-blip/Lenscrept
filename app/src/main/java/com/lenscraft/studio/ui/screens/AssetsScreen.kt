package com.lenscraft.studio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.AssetCatalogManager
import com.lenscraft.studio.media.AssetCategory
import com.lenscraft.studio.media.StudioAsset
import com.lenscraft.studio.theme.StudioColors
import kotlinx.coroutines.launch

@Composable
fun AssetsScreen(
    onUseAsset: (StudioAsset) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(AssetCategory.ALL) }
    var onlyFavorites by remember { mutableStateOf(false) }

    var allAssets by remember { mutableStateOf(AssetCatalogManager.getAllAssets(context)) }
    var favIds by remember { mutableStateOf(AssetCatalogManager.getFavorites(context)) }
    var activeDownloadId by remember { mutableStateOf<String?>(null) }
    var downloadProgress by remember { mutableIntStateOf(0) }
    var pauseRequested by remember { mutableStateOf(false) }
    var syncStatus by remember { mutableStateOf<String?>(null) }

    val filtered = remember(allAssets, searchQuery, selectedCategory, onlyFavorites, favIds) {
        allAssets.filter { asset ->
            val catOk = selectedCategory == AssetCategory.ALL || asset.category == selectedCategory
            val favOk = !onlyFavorites || favIds.contains(asset.id)
            val qOk = searchQuery.isBlank() ||
                asset.title.contains(searchQuery, ignoreCase = true) ||
                asset.subcategory.contains(searchQuery, ignoreCase = true)
            catOk && favOk && qOk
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
                    Text("Creative Assets", color = StudioColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("Verified CDN Downloads • Offline Cache", color = StudioColors.TextSecondary, fontSize = 12.sp)
                }
                IconButton(
                    onClick = {
                        scope.launch {
                            syncStatus = "Syncing HTTPS catalog..."
                            AssetCatalogManager.syncRemoteCatalog(context)
                                .onSuccess { count ->
                                    allAssets = AssetCatalogManager.getAllAssets(context)
                                    syncStatus = "Synced $count online assets!"
                                }
                                .onFailure { err ->
                                    syncStatus = err.message
                                }
                        }
                    },
                    modifier = Modifier.clip(CircleShape).background(StudioColors.BgCard)
                ) {
                    Icon(Icons.Rounded.CloudSync, contentDescription = "Sync Online Assets", tint = StudioColors.CyanAccent)
                }
            }
        }

        syncStatus?.let { msg ->
            item { Text(msg, color = StudioColors.CyanAccent, fontSize = 12.sp) }
        }

        item {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = StudioColors.TextMuted) },
                placeholder = { Text("Search transitions, fonts, music, backgrounds...", fontSize = 13.sp) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = StudioColors.CyanAccent,
                    unfocusedBorderColor = StudioColors.BorderSubtle,
                    focusedTextColor = StudioColors.TextPrimary,
                    unfocusedTextColor = StudioColors.TextPrimary
                )
            )
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (onlyFavorites) StudioColors.CoralRecord else StudioColors.BgCard)
                        .clickable { onlyFavorites = !onlyFavorites }
                        .padding(horizontal = 12.dp, vertical = 7.dp)
                ) {
                    Text("Favorites", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }

                AssetCategory.entries.forEach { cat ->
                    val active = cat == selectedCategory
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) StudioColors.CyanAccent else StudioColors.BgCard)
                            .clickable { selectedCategory = cat }
                            .padding(horizontal = 12.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = cat.label,
                            color = if (active) Color(0xFF04141A) else StudioColors.TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        items(filtered, key = { it.id }) { asset ->
            val isFav = favIds.contains(asset.id)
            val availableOffline = AssetCatalogManager.isAssetAvailableOffline(context, asset)
            val isDownloading = activeDownloadId == asset.id

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioColors.BgCard)
                    .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(16.dp))
                    .clickable {
                        if (availableOffline) {
                            AssetCatalogManager.recordRecent(context, asset.id)
                            onUseAsset(asset)
                        } else if (isDownloading) {
                            pauseRequested = true
                        } else {
                            pauseRequested = false
                            activeDownloadId = asset.id
                            downloadProgress = 0
                            scope.launch {
                                AssetCatalogManager.downloadAndVerifyAsset(
                                    context = context,
                                    asset = asset,
                                    onProgress = { pct -> downloadProgress = pct },
                                    shouldPause = { pauseRequested }
                                ).onSuccess {
                                    syncStatus = "${asset.title} verified & saved offline!"
                                }.onFailure { err ->
                                    syncStatus = err.message
                                }
                                activeDownloadId = null
                            }
                        }
                    }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(asset.previewColorHex))
                        )
                        Column {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(asset.title, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                if (asset.isNew) {
                                    Text("NEW", color = StudioColors.CyanAccent, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold)
                                }
                            }
                            Text("${asset.category.label} • ${asset.subcategory}", color = StudioColors.TextSecondary, fontSize = 11.sp)
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { favIds = AssetCatalogManager.toggleFavorite(context, asset.id) }) {
                            Icon(
                                imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                                contentDescription = "Favorite",
                                tint = if (isFav) StudioColors.CoralRecord else StudioColors.TextMuted
                            )
                        }
                        Icon(
                            imageVector = when {
                                availableOffline -> Icons.Rounded.CheckCircle
                                isDownloading -> Icons.Rounded.Pause
                                else -> Icons.Rounded.CloudDownload
                            },
                            contentDescription = null,
                            tint = when {
                                availableOffline -> StudioColors.EmeraldSuccess
                                isDownloading -> StudioColors.AmberGold
                                else -> StudioColors.CyanAccent
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth().height(4.dp).clip(RoundedCornerShape(2.dp)),
                        color = StudioColors.CyanAccent,
                        trackColor = StudioColors.BgElevated
                    )
                }
            }
        }
    }
}
