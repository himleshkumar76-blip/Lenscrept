package com.lenscraft.studio

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.CameraAlt
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MovieCreation
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lenscraft.studio.media.AssetCatalogManager
import com.lenscraft.studio.media.AssistantAction
import com.lenscraft.studio.media.ProjectStore
import com.lenscraft.studio.media.SavedProject
import com.lenscraft.studio.media.StudioTemplate
import com.lenscraft.studio.media.VideoEffectType
import com.lenscraft.studio.theme.LensCraftTheme
import com.lenscraft.studio.theme.StudioColors
import com.lenscraft.studio.ui.screens.AiCleanScreen
import com.lenscraft.studio.ui.screens.AssetsScreen
import com.lenscraft.studio.ui.screens.EffectsStudioScreen
import com.lenscraft.studio.ui.screens.GalleryProfileScreen
import com.lenscraft.studio.ui.screens.HomeEditScreen
import com.lenscraft.studio.ui.screens.PhotoEditorScreen
import com.lenscraft.studio.ui.screens.ProCameraScreen
import com.lenscraft.studio.ui.screens.TemplatesScreen
import com.lenscraft.studio.ui.screens.LensCraftAssistantDialog
import com.lenscraft.studio.ui.screens.LensCraftCopilotFab
import com.lenscraft.studio.ui.screens.VideoEditorScreen

private enum class StudioTab(val label: String, val icon: ImageVector) {
    HOME("Home", Icons.Rounded.Home),
    CAMERA("Camera", Icons.Rounded.CameraAlt),
    EDIT("Edit", Icons.Rounded.ContentCut),
    EFFECTS("Effects", Icons.Rounded.AutoFixHigh),
    MORE("Studio", Icons.Rounded.Layers)
}

private enum class EditSubMode {
    HUB, AI_CLEAN, TEMPLATES
}

private enum class MoreSubMode {
    HUB, ASSETS, PROFILE, SETTINGS
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.lenscraft.studio.media.CrashLogger.install(this)
        enableEdgeToEdge()
        setContent {
            LensCraftTheme {
                LensCraftApp()
            }
        }
    }
}

@Composable
private fun LensCraftApp() {
    val context = LocalContext.current

    var currentTab by remember { mutableStateOf(StudioTab.HOME) }
    var editSubMode by remember { mutableStateOf(EditSubMode.HUB) }
    var moreSubMode by remember { mutableStateOf(MoreSubMode.HUB) }

    var activeVideoUri by remember { mutableStateOf<Uri?>(null) }
    var activePhotoUri by remember { mutableStateOf<Uri?>(null) }
    var activeTemplate by remember { mutableStateOf<StudioTemplate?>(null) }
    var activeSavedProject by remember { mutableStateOf<SavedProject?>(null) }
    var activeFilterId by remember { mutableStateOf<String?>(null) }
    var activeEffect by remember { mutableStateOf<VideoEffectType?>(null) }

    var pendingTemplate by remember { mutableStateOf<StudioTemplate?>(null) }
    var pendingFilterId by remember { mutableStateOf<String?>(null) }
    var pendingEffect by remember { mutableStateOf<VideoEffectType?>(null) }

    var recentProjects by remember { mutableStateOf<List<SavedProject>>(emptyList()) }
    var showGlobalCopilot by remember { mutableStateOf(false) }

    LaunchedEffect(activeVideoUri, currentTab) {
        recentProjects = ProjectStore.loadAll(context)
    }

    val videoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            activeTemplate = pendingTemplate
            activeFilterId = pendingFilterId
            activeEffect = pendingEffect
            activeSavedProject = null
            activeVideoUri = uri
        }
        pendingTemplate = null
        pendingFilterId = null
        pendingEffect = null
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            activePhotoUri = uri
        }
    }

    val videoUri = activeVideoUri
    if (videoUri != null) {
        VideoEditorScreen(
            videoUri = videoUri,
            initialTemplate = activeTemplate,
            initialFilterId = activeFilterId ?: activeSavedProject?.filterId,
            initialEffect = activeEffect,
            initialSpeed = activeSavedProject?.speed,
            initialAspectLabel = activeSavedProject?.aspectLabel,
            onBack = {
                activeVideoUri = null
                activeTemplate = null
                activeSavedProject = null
                activeFilterId = null
                activeEffect = null
            }
        )
        return
    }

    val photoUri = activePhotoUri
    if (photoUri != null) {
        PhotoEditorScreen(
            initialUri = photoUri,
            onBack = { activePhotoUri = null }
        )
        return
    }

    Scaffold(
        containerColor = StudioColors.BgCanvas,
        floatingActionButton = {
            if (currentTab != StudioTab.CAMERA) {
                LensCraftCopilotFab(onClick = { showGlobalCopilot = true })
            }
        },
        bottomBar = {
            NavigationBar(
                containerColor = StudioColors.BgSurface,
                contentColor = StudioColors.TextPrimary
            ) {
                StudioTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            currentTab = tab
                            if (tab == StudioTab.EDIT) editSubMode = EditSubMode.HUB
                            if (tab == StudioTab.MORE) moreSubMode = MoreSubMode.HUB
                        },
                        icon = { Icon(imageVector = tab.icon, contentDescription = tab.label) },
                        label = {
                            Text(
                                text = tab.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = StudioColors.CyanAccent,
                            selectedTextColor = StudioColors.CyanAccent,
                            unselectedIconColor = StudioColors.TextMuted,
                            unselectedTextColor = StudioColors.TextMuted,
                            indicatorColor = StudioColors.CyanAccent.copy(alpha = 0.14f)
                        )
                    )
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioColors.BgCanvas)
                .padding(innerPadding)
        ) {
            when (currentTab) {
                StudioTab.HOME -> HomeEditScreen(
                    recentProjects = recentProjects,
                    onNewVideoClick = {
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onNewPhotoClick = {
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onOpenAiClean = {
                        currentTab = StudioTab.EDIT
                        editSubMode = EditSubMode.AI_CLEAN
                    },
                    onOpenCamera = { currentTab = StudioTab.CAMERA },
                    onOpenTemplates = {
                        currentTab = StudioTab.EDIT
                        editSubMode = EditSubMode.TEMPLATES
                    },
                    onOpenSettings = {
                        currentTab = StudioTab.MORE
                        moreSubMode = MoreSubMode.SETTINGS
                    },
                    onOpenProject = { proj ->
                        activeTemplate = null
                        activeSavedProject = proj
                        activeVideoUri = Uri.parse(proj.uriString)
                    }
                )

                StudioTab.CAMERA -> ProCameraScreen(
                    onEditRecordedVideo = { recordedUri ->
                        activeTemplate = null
                        activeSavedProject = null
                        activeVideoUri = recordedUri
                    }
                )

                StudioTab.EDIT -> {
                    when (editSubMode) {
                        EditSubMode.HUB -> EditHubScreen(
                            onOpenVideoEditor = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            },
                            onOpenPhotoEditor = {
                                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            },
                            onOpenAiClean = { editSubMode = EditSubMode.AI_CLEAN },
                            onOpenTemplates = { editSubMode = EditSubMode.TEMPLATES }
                        )
                        EditSubMode.AI_CLEAN -> AiCleanScreen()
                        EditSubMode.TEMPLATES -> TemplatesScreen(
                            onUseTemplate = { template ->
                                pendingTemplate = template
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            }
                        )
                    }
                }

                StudioTab.EFFECTS -> EffectsStudioScreen(
                    onLaunchVideoWithFilter = { filterId ->
                        pendingFilterId = filterId
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    },
                    onLaunchVideoWithEffect = { fx ->
                        pendingEffect = fx
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                )

                StudioTab.MORE -> {
                    when (moreSubMode) {
                        MoreSubMode.HUB -> MoreHubScreen(
                            onOpenAssets = { moreSubMode = MoreSubMode.ASSETS },
                            onOpenProjectsProfile = { moreSubMode = MoreSubMode.PROFILE },
                            onOpenSettings = { moreSubMode = MoreSubMode.SETTINGS }
                        )
                        MoreSubMode.ASSETS -> AssetsScreen(
                            onUseAsset = {
                                videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                            }
                        )
                        MoreSubMode.PROFILE -> GalleryProfileScreen(
                            draftProjects = recentProjects,
                            onOpenPhoto = { uri -> activePhotoUri = uri },
                            onOpenVideo = { uri -> activeVideoUri = uri },
                            onOpenProject = { proj ->
                                activeSavedProject = proj
                                activeVideoUri = Uri.parse(proj.uriString)
                            }
                        )
                        MoreSubMode.SETTINGS -> StudioSettingsScreen()
                    }
                }
            }
        }
    }

    if (showGlobalCopilot) {
        LensCraftAssistantDialog(
            inEditor = false,
            onExecuteAction = { action ->
                when (action) {
                    is AssistantAction.NavigateTab -> {
                        when (action.tabKey) {
                            "HOME" -> currentTab = StudioTab.HOME
                            "CAMERA" -> currentTab = StudioTab.CAMERA
                            "EDIT" -> { currentTab = StudioTab.EDIT; editSubMode = EditSubMode.HUB }
                            "EFFECTS" -> currentTab = StudioTab.EFFECTS
                            "MORE" -> { currentTab = StudioTab.MORE; moreSubMode = MoreSubMode.HUB }
                        }
                        showGlobalCopilot = false
                    }
                    is AssistantAction.OpenAiClean -> {
                        currentTab = StudioTab.EDIT
                        editSubMode = EditSubMode.AI_CLEAN
                        showGlobalCopilot = false
                    }
                    is AssistantAction.OpenTemplates -> {
                        currentTab = StudioTab.EDIT
                        editSubMode = EditSubMode.TEMPLATES
                        showGlobalCopilot = false
                    }
                    is AssistantAction.OpenAssets -> {
                        currentTab = StudioTab.MORE
                        moreSubMode = MoreSubMode.ASSETS
                        showGlobalCopilot = false
                    }
                    is AssistantAction.OpenProfile -> {
                        currentTab = StudioTab.MORE
                        moreSubMode = MoreSubMode.PROFILE
                        showGlobalCopilot = false
                    }
                    is AssistantAction.OpenSettings -> {
                        currentTab = StudioTab.MORE
                        moreSubMode = MoreSubMode.SETTINGS
                        showGlobalCopilot = false
                    }
                    is AssistantAction.PickVideo -> {
                        showGlobalCopilot = false
                        videoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly))
                    }
                    is AssistantAction.PickPhoto -> {
                        showGlobalCopilot = false
                        photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    }
                    else -> Unit
                }
            },
            onDismiss = { showGlobalCopilot = false }
        )
    }
}

@Composable
private fun EditHubScreen(
    onOpenVideoEditor: () -> Unit,
    onOpenPhotoEditor: () -> Unit,
    onOpenAiClean: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(StudioColors.BgCanvas),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Edit Studio", color = StudioColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Professional Video, Photo, AI & Templates", color = StudioColors.TextSecondary, fontSize = 12.sp)
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.MovieCreation,
                title = "CapCut-Style Video Editor",
                subtitle = "Timeline • Trim • Speed • FX • Voice-Over • 4K Export",
                accent = StudioColors.CyanAccent,
                onClick = onOpenVideoEditor
            )
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.Image,
                title = "Pro Photo Studio",
                subtitle = "Crop • Rotate • 105+ Filters • AI BG • Draw • Frames",
                accent = StudioColors.CoralRecord,
                onClick = onOpenPhotoEditor
            )
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.AutoAwesome,
                title = "1-Tap AI Portrait Studio",
                subtitle = "DSLR Bokeh Blur • Cutout • 2K/4K Upscale",
                accent = StudioColors.EmeraldSuccess,
                onClick = onOpenAiClean
            )
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.DashboardCustomize,
                title = "Templates Marketplace",
                subtitle = "Reels, Cinematic & Photography templates",
                accent = StudioColors.VioletAccent,
                onClick = onOpenTemplates
            )
        }
    }
}

@Composable
private fun MoreHubScreen(
    onOpenAssets: () -> Unit,
    onOpenProjectsProfile: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().background(StudioColors.BgCanvas),
        contentPadding = PaddingValues(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Studio Hub", color = StudioColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
            Text("Assets, Projects, Gallery & Cloud Settings", color = StudioColors.TextSecondary, fontSize = 12.sp)
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.Folder,
                title = "Assets Library",
                subtitle = "Transitions, Fonts (EN/HI), Music, Stock Backgrounds",
                accent = StudioColors.CyanAccent,
                onClick = onOpenAssets
            )
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.Person,
                title = "Projects, Gallery & Cloud AI",
                subtitle = "Photos, Videos, Drafts, Favorites & AI Proxy",
                accent = StudioColors.VioletAccent,
                onClick = onOpenProjectsProfile
            )
        }
        item {
            StudioHubRow(
                icon = Icons.Rounded.Settings,
                title = "Studio & Asset Server Settings",
                subtitle = "Configure Online Asset Manifest URL & Privacy",
                accent = StudioColors.EmeraldSuccess,
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun StudioSettingsScreen() {
    val context = LocalContext.current
    var manifestUrl by remember { mutableStateOf(AssetCatalogManager.getManifestUrl(context)) }
    var savedMsg by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier.fillMaxSize().background(StudioColors.BgCanvas).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Studio Settings", color = StudioColors.TextPrimary, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        Text(
            text = "Configure an HTTPS JSON manifest URL to download new Effects, Transitions, Fonts, and Templates without updating the APK.",
            color = StudioColors.TextSecondary,
            fontSize = 12.sp
        )
        OutlinedTextField(
            value = manifestUrl,
            onValueChange = { manifestUrl = it },
            label = { Text("Online Asset Manifest JSON URL") },
            placeholder = { Text("https://cdn.example.com/lenscraft-assets.json") },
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
                AssetCatalogManager.saveManifestUrl(context, manifestUrl)
                savedMsg = "Asset Manifest URL saved!"
            },
            colors = ButtonDefaults.buttonColors(containerColor = StudioColors.CyanAccent, contentColor = Color(0xFF04141A)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.size(6.dp))
            Text("Save Asset Server URL", fontWeight = FontWeight.Bold)
        }
        savedMsg?.let { Text(it, color = StudioColors.EmeraldSuccess, fontSize = 12.sp) }
    }
}

@Composable
private fun StudioHubRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(StudioColors.BgCard)
            .border(1.dp, StudioColors.BorderSubtle, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Box(
            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(14.dp)).background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(26.dp))
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = StudioColors.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, color = StudioColors.TextSecondary, fontSize = 12.sp)
        }
    }
}
