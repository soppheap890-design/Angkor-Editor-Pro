package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.SaveAlt
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.AngkorDestination
import com.example.ui.AngkorViewModel
import com.example.ui.screens.AudioScreen
import com.example.ui.screens.EffectsAndTextScreen
import com.example.ui.screens.ExportScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.VideoEditorScreen
import com.example.ui.theme.AngkorBlack
import com.example.ui.theme.AngkorBlue
import com.example.ui.theme.AngkorGlassSurface
import com.example.ui.theme.AngkorRed
import com.example.ui.theme.AngkorRedContainer
import com.example.ui.theme.AngkorWhite
import com.example.ui.theme.AngkorEditorTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            AngkorEditorTheme {
                AngkorEditorApp()
            }
        }
    }
}

private data class NavTab(
    val dest: AngkorDestination,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val bottomTabs = listOf(
    NavTab(AngkorDestination.HOME, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    NavTab(AngkorDestination.EDITOR, Icons.Filled.Movie, Icons.Outlined.Movie, "nav_editor"),
    NavTab(AngkorDestination.AUDIO, Icons.Filled.MusicNote, Icons.Outlined.MusicNote, "nav_audio"),
    NavTab(AngkorDestination.EFFECTS, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_effects"),
    NavTab(AngkorDestination.EXPORT, Icons.Filled.SaveAlt, Icons.Outlined.SaveAlt, "nav_export")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AngkorEditorApp(
    viewModel: AngkorViewModel = viewModel()
) {
    val destination by viewModel.destination.collectAsStateWithLifecycle()
    val strings by viewModel.strings.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val project by viewModel.project.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()
    val selectedClipIndex by viewModel.selectedClipIndex.collectAsStateWithLifecycle()
    val selectedTextId by viewModel.selectedTextId.collectAsStateWithLifecycle()
    val selectedImageId by viewModel.selectedImageId.collectAsStateWithLifecycle()
    val playheadMs by viewModel.playheadMs.collectAsStateWithLifecycle()
    val isPlaying by viewModel.isPlaying.collectAsStateWithLifecycle()
    val isRecordingVoice by viewModel.isRecordingVoice.collectAsStateWithLifecycle()
    val exportState by viewModel.exportState.collectAsStateWithLifecycle()
    val importedFonts by viewModel.importedFonts.collectAsStateWithLifecycle()
    val hardwareAccel by viewModel.hardwareAccel.collectAsStateWithLifecycle()
    val highQualityPreview by viewModel.highQualityPreview.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        toastMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    if (destination == AngkorDestination.SPLASH) {
        SplashScreen(onFinished = viewModel::finishSplash)
        return
    }

    if (destination != AngkorDestination.HOME) {
        BackHandler {
            viewModel.navigateTo(AngkorDestination.HOME)
        }
    }

    fun labelFor(dest: AngkorDestination): String = when (dest) {
        AngkorDestination.HOME -> strings.home
        AngkorDestination.EDITOR -> strings.videoEditor
        AngkorDestination.AUDIO -> strings.audio
        AngkorDestination.EFFECTS -> strings.effects
        AngkorDestination.EXPORT -> strings.export
        AngkorDestination.SETTINGS -> strings.settings
        AngkorDestination.SPLASH -> strings.appTitle
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = AngkorBlack,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    title = {
                        Text(
                            text = if (destination == AngkorDestination.HOME) strings.appTitle else labelFor(destination),
                            style = MaterialTheme.typography.headlineMedium,
                            color = AngkorWhite
                        )
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.navigateTo(AngkorDestination.SETTINGS) },
                            modifier = Modifier.testTag("top_settings_button")
                        ) {
                            Icon(
                                imageVector = if (destination == AngkorDestination.SETTINGS) {
                                    Icons.Filled.Settings
                                } else {
                                    Icons.Outlined.Settings
                                },
                                contentDescription = strings.settings,
                                tint = if (destination == AngkorDestination.SETTINGS) AngkorBlue else AngkorWhite
                            )
                        }
                    },
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = AngkorBlack,
                        titleContentColor = AngkorWhite
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = AngkorGlassSurface,
                        contentColor = AngkorWhite
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = destination == tab.dest
                            val label = labelFor(tab.dest)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(tab.dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = AngkorRed,
                                    selectedTextColor = AngkorWhite,
                                    indicatorColor = AngkorRedContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = AngkorGlassSurface,
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        bottomTabs.forEach { tab ->
                            val selected = destination == tab.dest
                            val label = labelFor(tab.dest)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { viewModel.navigateTo(tab.dest) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = label
                                    )
                                },
                                label = { Text(label, maxLines = 1) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = AngkorRed,
                                    selectedTextColor = AngkorWhite,
                                    indicatorColor = AngkorRedContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    val contentModifier = Modifier.widthIn(max = 760.dp)
                    when (destination) {
                        AngkorDestination.HOME -> {
                            HomeScreen(
                                strings = strings,
                                savedProjects = savedProjects,
                                onImportVideos = { uris -> viewModel.importVideos(uris, openEditor = true) },
                                onImportImages = { uris ->
                                    viewModel.importImages(uris)
                                    viewModel.navigateTo(AngkorDestination.EFFECTS)
                                },
                                onNewProject = viewModel::createNewProject,
                                onOpenProject = viewModel::openProject,
                                onDeleteProject = viewModel::deleteSavedProject,
                                modifier = contentModifier
                            )
                        }

                        AngkorDestination.EDITOR -> {
                            VideoEditorScreen(
                                strings = strings,
                                project = project,
                                selectedClipIndex = selectedClipIndex,
                                selectedTextId = selectedTextId,
                                selectedImageId = selectedImageId,
                                playheadMs = playheadMs,
                                isPlaying = isPlaying,
                                onImportMoreVideos = { uris -> viewModel.importVideos(uris, openEditor = false) },
                                onSelectClip = viewModel::selectClip,
                                onPlayPauseToggle = { viewModel.setPlaying(!isPlaying) },
                                onPlayheadUpdate = viewModel::updatePlayhead,
                                onUpdateSelectedClip = viewModel::updateSelectedClip,
                                onSplitClip = viewModel::splitSelectedClipAtPlayhead,
                                onMoveClip = viewModel::moveSelectedClip,
                                onDeleteClip = viewModel::deleteSelectedClip,
                                onSelectText = viewModel::selectTextLayer,
                                onMoveText = { id, x, y, newSize ->
                                    viewModel.updateTextLayer(id) {
                                        it.copy(
                                            xFraction = x,
                                            yFraction = y,
                                            fontSizeSp = newSize ?: it.fontSizeSp
                                        )
                                    }
                                },
                                onSelectImage = viewModel::selectImageLayer,
                                onMoveImage = { id, x, y ->
                                    viewModel.updateImageLayer(id) { it.copy(xFraction = x, yFraction = y) }
                                },
                                modifier = contentModifier
                            )
                        }

                        AngkorDestination.AUDIO -> {
                            AudioScreen(
                                strings = strings,
                                audioConfig = project.audioConfig,
                                isRecordingVoice = isRecordingVoice,
                                onPickBgm = viewModel::pickBgm,
                                onClearBgm = viewModel::clearBgm,
                                onToggleVoiceRecording = viewModel::toggleVoiceRecording,
                                onUpdateAudioConfig = viewModel::updateAudioConfig,
                                onShowMessage = viewModel::showToast,
                                modifier = contentModifier
                            )
                        }

                        AngkorDestination.EFFECTS -> {
                            EffectsAndTextScreen(
                                strings = strings,
                                language = language,
                                project = project,
                                selectedTextId = selectedTextId,
                                selectedImageId = selectedImageId,
                                importedFonts = importedFonts,
                                onSelectFilter = viewModel::selectFilter,
                                onSelectTransition = viewModel::selectTransition,
                                onUpdateAdjustments = viewModel::updateAdjustments,
                                onAddTextLayer = { viewModel.addTextLayer() },
                                onSelectTextLayer = viewModel::selectTextLayer,
                                onUpdateTextLayer = viewModel::updateTextLayer,
                                onDeleteTextLayer = viewModel::deleteTextLayer,
                                onImportFont = viewModel::importCustomFont,
                                onAddSticker = viewModel::addSticker,
                                onImportImages = viewModel::importImages,
                                onSelectImageLayer = viewModel::selectImageLayer,
                                onUpdateImageLayer = viewModel::updateImageLayer,
                                onDeleteImageLayer = viewModel::deleteImageLayer,
                                modifier = contentModifier
                            )
                        }

                        AngkorDestination.EXPORT -> {
                            ExportScreen(
                                strings = strings,
                                exportState = exportState,
                                clipCount = project.clips.size,
                                onSelectResolution = viewModel::setExportResolution,
                                onSelectFps = viewModel::setExportFps,
                                onSelectCodec = viewModel::setExportCodec,
                                onStartExport = viewModel::startExport,
                                modifier = contentModifier
                            )
                        }

                        AngkorDestination.SETTINGS -> {
                            SettingsScreen(
                                strings = strings,
                                currentLanguage = language,
                                hardwareAccel = hardwareAccel,
                                highQualityPreview = highQualityPreview,
                                onSelectLanguage = viewModel::setLanguage,
                                onHardwareAccelChange = viewModel::setHardwareAccel,
                                onHighQualityPreviewChange = viewModel::setHighQualityPreview,
                                modifier = contentModifier
                            )
                        }

                        AngkorDestination.SPLASH -> Unit
                    }
                }
            }
        }
    }
}
