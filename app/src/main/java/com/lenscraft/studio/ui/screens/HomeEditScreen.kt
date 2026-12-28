package com.lenscraft.studio.ui.screens

import android.text.format.DateUtils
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.SavedProject
import com.lenscraft.studio.theme.StudioColors

@Composable
fun HomeEditScreen(
    recentProjects: List<SavedProject>,
    onNewVideoClick: () -> Unit,
    onNewPhotoClick: () -> Unit,
    onOpenAiClean: () -> Unit,
    onOpenCamera: () -> Unit,
    onOpenTemplates: () -> Unit,
    onOpenProject: (SavedProject) -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioColors.BgCanvas),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(Brush.linearGradient(listOf(StudioColors.CyanAccent, StudioColors.VioletAccent))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = Color(0xFF061018), modifier = Modifier.size(22.dp))
                    }
                    Column {
                        Text("LensCraft Studio", color = StudioColors.TextPrimary, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                        Text("Snapchat • Insta • CapCut Suite", color = StudioColors.TextSecondary, fontSize = 12.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(StudioColors.BgElevated)
                        .border(1.dp, StudioColors.CyanAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Text("PRO 4K", color = StudioColors.CyanAccent, fontSize = 11.sp, fontWeight = FontWeight.ExtraBold)
                }
            }
        }

        // Dual Hero Cards: + Video Project & + Photo Studio
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1.2f)
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF00E5FF), Color(0xFF7C4DFF))))
                        .clickable(onClick = onNewVideoClick)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "New Video", tint = Color.White, modifier = Modifier.size(26.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("New Video", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("Timeline • FX • 4K", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(126.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFFFF4081), Color(0xFF7C4DFF))))
                        .clickable(onClick = onNewPhotoClick)
                        .padding(14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.22f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Image, contentDescription = "Edit Photo", tint = Color.White, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Edit Photo", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                        Text("105+ Filters • AI", color = Color.White.copy(alpha = 0.85f), fontSize = 11.sp)
                    }
                }
            }
        }

        // 3 Quick Tools
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickToolCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.AutoAwesome,
                    label = "AI Clean",
                    sub = "2K/4K DSLR",
                    accent = StudioColors.CyanAccent,
                    onClick = onOpenAiClean
                )
                QuickToolCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.CameraAlt,
                    label = "Snap Cam",
                    sub = "AR & Makeup",
                    accent = StudioColors.CoralRecord,
                    onClick = onOpenCamera
                )
                QuickToolCard(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Rounded.DashboardCustomize,
                    label = "Templates",
                    sub = "Reels Ready",
                    accent = StudioColors.VioletAccent,
                    onClick = onOpenTemplates
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Projects", color = StudioColors.TextPrimary, fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
                Text("${recentProjects.size} saved", color = StudioColors.TextMuted, fontSize = 12.sp)
            }
        }

        if (recentProjects.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(StudioColors.BgCard)
                        .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(18.dp))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Rounded.MovieCreation, contentDescription = null, tint = StudioColors.TextMuted, modifier = Modifier.size(34.dp))
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("No projects yet", color = StudioColors.TextSecondary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        Text("Tap New Video or Edit Photo to begin", color = StudioColors.TextMuted, fontSize = 12.sp)
                    }
                }
            }
        } else {
            items(recentProjects, key = { it.id }) { project ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(StudioColors.BgCard)
                        .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(16.dp))
                        .clickable { onOpenProject(project) }
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(StudioColors.BgElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = StudioColors.CyanAccent, modifier = Modifier.size(26.dp))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(project.title, color = StudioColors.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        val relTime = DateUtils.getRelativeTimeSpanString(project.updatedAt)
                        Text("${project.aspectLabel} • ${project.speed}x • $relTime", color = StudioColors.TextSecondary, fontSize = 12.sp)
                    }
                    Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = StudioColors.TextMuted)
                }
            }
        }
    }
}

@Composable
private fun QuickToolCard(
    modifier: Modifier = Modifier,
    icon: ImageVector,
    label: String,
    sub: String,
    accent: Color,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(StudioColors.BgCard)
            .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 13.dp, horizontal = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(accent.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(20.dp))
        }
        Spacer(modifier = Modifier.height(7.dp))
        Text(label, color = StudioColors.TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(sub, color = StudioColors.TextMuted, fontSize = 10.sp)
    }
}
