package com.example.ui

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.DesktopShortcut
import com.example.model.PcAppType
import com.example.model.SettingsTab
import com.example.ui.apps.BrowserApp
import com.example.ui.apps.CalculatorApp
import com.example.ui.apps.MediaPlayerApp
import com.example.ui.apps.MusicPlayerApp
import com.example.ui.apps.NotepadApp
import com.example.ui.apps.PaintApp
import com.example.ui.apps.PhotosViewerApp
import com.example.ui.apps.RecycleBinApp
import com.example.ui.apps.SettingsApp
import com.example.ui.apps.TaskManagerApp
import com.example.ui.apps.TerminalApp
import com.example.ui.apps.ThisPcApp
import com.example.ui.apps.HydroVinylDisc
import com.example.ui.apps.formatAudioTime
import com.example.ui.components.AndroidAppIconImage
import com.example.ui.components.CalendarFlyout
import com.example.ui.components.ChristmasColors
import com.example.ui.components.DesktopWindowFrame
import com.example.ui.components.FurinaWallpaper
import com.example.ui.components.LockScreenOverlay
import com.example.ui.components.PcAppIconBadge
import com.example.ui.components.QuickSettingsFlyout
import com.example.ui.components.SearchOverlay
import com.example.ui.components.StartMenuOverlay
import com.example.ui.components.TaskViewOverlay
import com.example.ui.components.Windows11Taskbar
import com.example.ui.components.cursorOccluding
import com.example.ui.components.drawChristmasStar
import com.example.ui.components.drawSnowflakeCrystal
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroEmerald
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import com.example.viewmodel.DesktopViewModel
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun DesktopScreen(
    viewModel: DesktopViewModel,
    onRequestStoragePermission: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val musicState by viewModel.musicState.collectAsStateWithLifecycle()
    val beatTimeline by viewModel.beatTimeline.collectAsStateWithLifecycle()

    BackHandler(enabled = true) {
        when {
            uiState.isLocked -> Unit
            uiState.isStartMenuOpen || uiState.isQuickSettingsOpen || uiState.isCalendarOpen ||
                uiState.isSearchOpen || uiState.isTaskViewOpen || uiState.contextMenu.visible -> {
                viewModel.closeAllOverlays()
            }
            else -> {
                val topWin = uiState.windows
                    .filter { it.desktopId == uiState.activeDesktop && !it.isMinimized }
                    .maxByOrNull { it.zIndex }
                if (topWin != null) {
                    viewModel.minimizeWindow(topWin.id)
                }
            }
        }
    }

    val baseDensity = LocalDensity.current
    val virtualDensity = remember(baseDensity, settings.virtualScale) {
        Density(
            density = baseDensity.density * settings.virtualScale,
            fontScale = baseDensity.fontScale
        )
    }

    // Root container handles optional system bar insets only when immersive fullscreen is OFF
    val rootModifier = if (settings.immersiveFullscreen) {
        Modifier
            .fillMaxSize()
            .background(AbyssalMidnight)
    } else {
        Modifier
            .fillMaxSize()
            .background(AbyssalMidnight)
            .windowInsetsPadding(WindowInsets.navigationBars)
            .windowInsetsPadding(WindowInsets.displayCutout)
    }

    CompositionLocalProvider(
        LocalDensity provides virtualDensity
    ) {
        Box(modifier = rootModifier) {
            // Animated Furina Hydro Wallpaper (full-bleed edge-to-edge)
            FurinaWallpaper(
                theme = settings.wallpaperTheme,
                customWallpaperUri = settings.customWallpaperUri,
                customVideoWallpaperUri = settings.customVideoWallpaperUri,
                muteVideoWallpaper = settings.muteVideoWallpaper,
                modifier = Modifier.fillMaxSize()
            )

            Column(modifier = Modifier.fillMaxSize()) {
                // Desktop Workspace Area (above 48dp Taskbar)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val desktopWidthDp = maxWidth.value
                    val desktopHeightDp = maxHeight.value
                    val currentDensity = LocalDensity.current

                    var marqueeStart by remember { mutableStateOf<Offset?>(null) }
                    var marqueeEnd by remember { mutableStateOf<Offset?>(null) }

                    // Empty Desktop Interaction Layer (Tap to clear, Long-press for Context Menu, Drag for Marquee)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(currentDensity.density) {
                                detectTapGestures(
                                    onTap = {
                                        viewModel.closeAllOverlays()
                                        viewModel.selectShortcut(null)
                                    },
                                    onLongPress = { offset ->
                                        viewModel.closeAllOverlays()
                                        viewModel.showContextMenu(
                                            xDp = (offset.x / currentDensity.density).coerceIn(8f, (desktopWidthDp - 200f).coerceAtLeast(8f)),
                                            yDp = (offset.y / currentDensity.density).coerceIn(8f, (desktopHeightDp - 220f).coerceAtLeast(8f))
                                        )
                                    }
                                )
                            }
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { start ->
                                        viewModel.closeAllOverlays()
                                        marqueeStart = start
                                        marqueeEnd = start
                                    },
                                    onDrag = { change, _ ->
                                        change.consume()
                                        marqueeEnd = change.position
                                    },
                                    onDragEnd = {
                                        marqueeStart = null
                                        marqueeEnd = null
                                    },
                                    onDragCancel = {
                                        marqueeStart = null
                                        marqueeEnd = null
                                    }
                                )
                            }
                    )

                    // Marquee Selection Rectangle
                    if (marqueeStart != null && marqueeEnd != null) {
                        val s = marqueeStart!!
                        val e = marqueeEnd!!
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val left = min(s.x, e.x)
                            val top = min(s.y, e.y)
                            val w = kotlin.math.abs(e.x - s.x)
                            val h = kotlin.math.abs(e.y - s.y)
                            drawRect(
                                color = HydroCyan.copy(alpha = 0.16f),
                                topLeft = Offset(left, top),
                                size = Size(w, h)
                            )
                            drawRect(
                                color = HydroCyan.copy(alpha = 0.75f),
                                topLeft = Offset(left, top),
                                size = Size(w, h),
                                style = Stroke(width = 1.5.dp.toPx())
                            )
                        }
                    }

                    // Desktop Shortcuts Grid (Built-in + User-Pinned Android Apps)
                    val pinnedDesktopApps = remember(uiState.installedApps, settings.desktopAndroidPackages) {
                        uiState.installedApps.filter { it.packageName in settings.desktopAndroidPackages }
                    }
                    val allShortcuts = remember(viewModel.builtInShortcuts, pinnedDesktopApps) {
                        viewModel.builtInShortcuts + pinnedDesktopApps.mapIndexed { index, app ->
                            DesktopShortcut(
                                id = "android_${app.packageName}",
                                label = app.label,
                                androidPackageName = app.packageName,
                                col = 2 + (index + 2) / 4,
                                row = (index + 2) % 4
                            )
                        }
                    }

                    val rowsPerCol = ((desktopHeightDp - 24f) / 92f).toInt().coerceAtLeast(3)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(14.dp)
                    ) {
                        val columns = allShortcuts.chunked(rowsPerCol)
                        columns.forEach { colItems ->
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                colItems.forEach { shortcut ->
                                    val selected = uiState.selectedShortcutId == shortcut.id
                                    val androidApp = shortcut.androidPackageName?.let { pkg ->
                                        uiState.installedApps.firstOrNull { it.packageName == pkg }
                                    }
                                    DesktopIconTile(
                                        shortcut = shortcut,
                                        androidApp = androidApp,
                                        selected = selected,
                                        onClick = {
                                            viewModel.closeAllOverlays()
                                            if (shortcut.appType != null) {
                                                viewModel.openApp(shortcut.appType)
                                            } else if (shortcut.androidPackageName != null) {
                                                viewModel.launchAndroidApp(shortcut.androidPackageName)
                                            }
                                        },
                                        onLongClick = {
                                            viewModel.selectShortcut(shortcut.id)
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Floating Fontaine Desktop Info Widget + Persistent Lobby Music Mini-Bar (rendered underneath windows)
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 16.dp, end = 16.dp)
                    ) {
                        if (settings.showDesktopWidget) {
                            FontaineDesktopWidget(
                                telemetry = uiState.telemetry,
                                virtualScale = settings.virtualScale,
                                isLiveVideo = settings.wallpaperTheme == com.example.model.WallpaperTheme.CUSTOM_VIDEO,
                                onScaleClick = { viewModel.openApp(PcAppType.SETTINGS, settingsTab = SettingsTab.DISPLAY) },
                                onWallpaperClick = { viewModel.openApp(PcAppType.SETTINGS, settingsTab = SettingsTab.PERSONALIZATION) }
                            )
                        }

                        if (musicState.isActiveSession && musicState.currentTrack != null) {
                            LobbyMusicWidget(
                                musicState = musicState,
                                beatTimeline = beatTimeline,
                                readLivePositionMs = { viewModel.currentAudioPositionMs() },
                                onTogglePlayPause = { viewModel.toggleMusicPlayPause() },
                                onPrevious = { viewModel.previousMusicTrack() },
                                onNext = { viewModel.nextMusicTrack() },
                                onOpenPlayer = { viewModel.openApp(PcAppType.MUSIC_PLAYER) },
                                onStopMusic = { viewModel.stopAndDismissMusic() }
                            )
                        }
                    }

                    // Active Desktop Floating Windows
                    val activeWindows = uiState.windows
                        .filter { it.desktopId == uiState.activeDesktop }
                        .sortedBy { it.zIndex }
                    val topZ = activeWindows.filter { !it.isMinimized }.maxOfOrNull { it.zIndex } ?: -1

                    activeWindows.forEach { win ->
                        DesktopWindowFrame(
                            window = win,
                            isFocused = !win.isMinimized && win.zIndex == topZ,
                            desktopWidthDp = desktopWidthDp,
                            desktopHeightDp = desktopHeightDp,
                            glassOpacity = settings.glassOpacity,
                            onFocus = { viewModel.focusWindow(win.id) },
                            onMove = { dx, dy -> viewModel.moveWindow(win.id, dx, dy, desktopWidthDp, desktopHeightDp) },
                            onResize = { dw, dh -> viewModel.resizeWindow(win.id, dw, dh, desktopWidthDp, desktopHeightDp) },
                            onMinimize = { viewModel.minimizeWindow(win.id) },
                            onToggleMaximize = { viewModel.toggleMaximizeWindow(win.id) },
                            onSnapLeft = { viewModel.snapWindow(win.id, true, desktopWidthDp, desktopHeightDp) },
                            onSnapRight = { viewModel.snapWindow(win.id, false, desktopWidthDp, desktopHeightDp) },
                            onClose = { viewModel.closeWindow(win.id) }
                        ) {
                            when (win.appType) {
                                PcAppType.THIS_PC -> ThisPcApp(
                                    repository = viewModel.repository,
                                    hasStorageAccess = uiState.hasStorageAccess,
                                    storageVolumes = uiState.storageVolumes,
                                    clipboard = uiState.fileClipboard,
                                    onRequestStoragePermission = onRequestStoragePermission,
                                    onOpenFile = { viewModel.openFileInPcApp(it) },
                                    onSetClipboard = { paths, cut -> viewModel.setFileClipboard(paths, cut) },
                                    onClearClipboard = { viewModel.clearFileClipboard() },
                                    onMoveToRecycleBin = { path, done -> viewModel.moveFileToRecycleBin(path, done) },
                                    onSetWallpaperFromFile = { viewModel.setWallpaperFromFile(it) },
                                    onSetVideoWallpaper = { viewModel.setVideoWallpaperFromFile(it) },
                                    onShowToast = { viewModel.showToast(it) }
                                )
                                PcAppType.SETTINGS -> SettingsApp(
                                    initialTab = uiState.settingsInitialTab,
                                    settings = settings,
                                    installedApps = uiState.installedApps,
                                    telemetry = uiState.telemetry,
                                    storageVolumes = uiState.storageVolumes,
                                    repository = viewModel.repository,
                                    onSetVirtualScale = { viewModel.setVirtualScale(it) },
                                    onSetImmersiveFullscreen = { viewModel.setImmersiveFullscreen(it) },
                                    onSetOrientationMode = { viewModel.setOrientationMode(it) },
                                    onSetWallpaperTheme = { theme, uri -> viewModel.setWallpaperTheme(theme, uri) },
                                    onSetTaskbarAlignment = { viewModel.setTaskbarAlignment(it) },
                                    onSetGlassOpacity = { viewModel.setGlassOpacity(it) },
                                    onSetUserName = { viewModel.setUserName(it) },
                                    onLaunchAndroidApp = { viewModel.launchAndroidApp(it) },
                                    onTogglePinApp = { viewModel.togglePinnedPackage(it) },
                                    onToggleDesktopApp = { viewModel.toggleDesktopPackage(it) },
                                    onOpenAppInfo = { viewModel.repository.openAndroidAppInfo(it) },
                                    onUninstallApp = { viewModel.repository.uninstallAndroidApp(it) },
                                    onSetTrackpadEnabled = { viewModel.setTrackpadEnabled(it) },
                                    onSetCursorVisible = { viewModel.setCursorVisible(it) },
                                    onSetTrackpadSize = { w, h -> viewModel.setTrackpadSize(w, h) },
                                    onSetCursorSensitivity = { viewModel.setCursorSensitivity(it) },
                                    onPickWallpaperUri = { uri, isVideo -> viewModel.setWallpaperFromPickedUri(uri, isVideo) },
                                    onSetMuteVideoWallpaper = { viewModel.setMuteVideoWallpaper(it) },
                                    onSetCursorAnimationEnabled = { viewModel.setCursorAnimationEnabled(it) },
                                    onSetCursorSoundEnabled = { viewModel.setCursorSoundEnabled(it) },
                                    onSetShowDesktopWidget = { viewModel.setShowDesktopWidget(it) }
                                )
                                PcAppType.PHOTOS -> PhotosViewerApp(
                                    repository = viewModel.repository,
                                    initialFilePath = win.payloadPath,
                                    hasStorageAccess = uiState.hasStorageAccess,
                                    onRequestStoragePermission = onRequestStoragePermission,
                                    onOpenThisPc = { viewModel.openApp(PcAppType.THIS_PC) },
                                    onSetWallpaper = { viewModel.setWallpaperFromFile(it) },
                                    onUpdateTitle = { viewModel.updateWindowTitle(win.id, it) }
                                )
                                PcAppType.MEDIA_PLAYER -> MediaPlayerApp(
                                    repository = viewModel.repository,
                                    initialFilePath = win.payloadPath,
                                    hasStorageAccess = uiState.hasStorageAccess,
                                    onRequestStoragePermission = onRequestStoragePermission,
                                    onOpenThisPc = { viewModel.openApp(PcAppType.THIS_PC) },
                                    onSetVideoWallpaper = { viewModel.setVideoWallpaperFromFile(it) },
                                    onUpdateTitle = { viewModel.updateWindowTitle(win.id, it) }
                                )
                                PcAppType.MUSIC_PLAYER -> MusicPlayerApp(
                                    musicState = musicState,
                                    beatTimeline = beatTimeline,
                                    readLivePositionMs = { viewModel.currentAudioPositionMs() },
                                    hasStorageAccess = uiState.hasStorageAccess,
                                    hiddenTrackCount = settings.removedAudioPaths.size,
                                    onRequestStoragePermission = onRequestStoragePermission,
                                    onOpenThisPc = { viewModel.openApp(PcAppType.THIS_PC) },
                                    onRefreshLibrary = { viewModel.loadAudioLibrary() },
                                    onPickAudioUri = { viewModel.playPickedAudioUri(it) },
                                    onPlayTrack = { viewModel.playAudioTrack(it) },
                                    onRemoveTrack = { viewModel.removeMusicTrack(it) },
                                    onRemoveDuplicates = { viewModel.removeDuplicateMusicTracks() },
                                    onRestoreRemoved = { viewModel.restoreRemovedMusicTracks() },
                                    onTogglePlayPause = { viewModel.toggleMusicPlayPause() },
                                    onNextTrack = { viewModel.nextMusicTrack() },
                                    onPreviousTrack = { viewModel.previousMusicTrack() },
                                    onSeekTo = { viewModel.seekMusicTo(it) },
                                    onToggleShuffle = { viewModel.toggleMusicShuffle() },
                                    onCycleRepeat = { viewModel.cycleMusicRepeat() },
                                    onVolumeChange = { viewModel.setMusicVolume(it) },
                                    onStopMusic = { viewModel.stopAndDismissMusic() }
                                )
                                PcAppType.NOTEPAD -> NotepadApp(
                                    repository = viewModel.repository,
                                    initialFilePath = win.payloadPath,
                                    onShowToast = { viewModel.showToast(it) },
                                    onUpdateTitle = { viewModel.updateWindowTitle(win.id, it) }
                                )
                                PcAppType.CALCULATOR -> CalculatorApp()
                                PcAppType.TERMINAL -> TerminalApp(
                                    repository = viewModel.repository,
                                    telemetry = uiState.telemetry
                                )
                                PcAppType.TASK_MANAGER -> TaskManagerApp(
                                    windows = uiState.windows,
                                    telemetry = uiState.telemetry,
                                    onFocusWindow = { viewModel.focusWindow(it) },
                                    onCloseWindow = { viewModel.closeWindow(it) }
                                )
                                PcAppType.BROWSER -> BrowserApp(
                                    onOpenInExternalChrome = { url ->
                                        if (!viewModel.repository.openInChrome(url)) {
                                            viewModel.showToast("Chrome app not available on device")
                                        }
                                    }
                                )
                                PcAppType.PAINT -> PaintApp(
                                    repository = viewModel.repository,
                                    onSetWallpaperFromFile = { viewModel.setWallpaperFromFile(it) },
                                    onShowToast = { viewModel.showToast(it) }
                                )
                                PcAppType.RECYCLE_BIN -> RecycleBinApp(
                                    entries = uiState.recycleBin,
                                    repository = viewModel.repository,
                                    onRestore = { viewModel.restoreRecycleEntry(it) },
                                    onDeletePermanently = { viewModel.deleteRecycleEntryPermanently(it) },
                                    onEmptyAll = { viewModel.emptyRecycleBin() }
                                )
                            }
                        }
                    }

                    // Desktop Right-Click / Long-Press Context Menu
                    if (uiState.contextMenu.visible) {
                        val menuDensity = LocalDensity.current
                        Column(
                            modifier = Modifier
                                .offset {
                                    with(menuDensity) {
                                        IntOffset(
                                            uiState.contextMenu.xDp.dp.toPx().roundToInt(),
                                            uiState.contextMenu.yDp.dp.toPx().roundToInt()
                                        )
                                    }
                                }
                                .width(226.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(0xFF0A2422).copy(alpha = 0.96f),
                                            Color(0xFF280B15).copy(alpha = 0.95f)
                                        )
                                    )
                                )
                                .border(
                                    width = 1.2.dp,
                                    brush = Brush.linearGradient(
                                        listOf(ChristmasColors.StarGold.copy(alpha = 0.72f), ChristmasColors.FrostIce.copy(alpha = 0.62f))
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .cursorOccluding()
                                .padding(6.dp)
                        ) {
                            DesktopContextMenuItem(Icons.Rounded.Refresh, "Refresh Desktop") {
                                viewModel.refreshPermissionsAndSystem()
                                viewModel.loadInstalledApps()
                                viewModel.closeAllOverlays()
                                viewModel.showToast("Desktop refreshed")
                            }
                            DesktopContextMenuItem(Icons.Rounded.Mouse, if (settings.isTrackpadEnabled) "Hide Virtual Trackpad" else "Show Virtual Trackpad") {
                                viewModel.setTrackpadEnabled(!settings.isTrackpadEnabled)
                                viewModel.closeAllOverlays()
                            }
                            DesktopContextMenuItem(Icons.Rounded.DisplaySettings, "Display & Scale Settings") {
                                viewModel.openApp(PcAppType.SETTINGS, settingsTab = SettingsTab.DISPLAY)
                            }
                            DesktopContextMenuItem(Icons.Rounded.Palette, "Personalize Theme & Video") {
                                viewModel.openApp(PcAppType.SETTINGS, settingsTab = SettingsTab.PERSONALIZATION)
                            }
                            DesktopContextMenuItem(Icons.Rounded.Widgets, if (settings.showDesktopWidget) "Hide Desktop Widget" else "Show Desktop Widget") {
                                viewModel.setShowDesktopWidget(!settings.showDesktopWidget)
                                viewModel.closeAllOverlays()
                            }
                            DesktopContextMenuItem(Icons.Rounded.Terminal, "Open in HydroShell") {
                                viewModel.openApp(PcAppType.TERMINAL)
                            }
                            DesktopContextMenuItem(Icons.Rounded.Settings, "Android System Settings") {
                                viewModel.closeAllOverlays()
                                viewModel.repository.openAndroidSystemSettings()
                            }
                        }
                    }

                    // Task View Overlay
                    TaskViewOverlay(
                        visible = uiState.isTaskViewOpen,
                        uiState = uiState,
                        onSwitchDesktop = { viewModel.switchDesktop(it) },
                        onSelectWindow = { viewModel.focusWindow(it) },
                        onCloseWindow = { viewModel.closeWindow(it) },
                        onDismiss = { viewModel.closeAllOverlays() }
                    )

                    // Start Menu Flyout
                    StartMenuOverlay(
                        visible = uiState.isStartMenuOpen,
                        uiState = uiState,
                        settings = settings,
                        onDismiss = { viewModel.closeAllOverlays() },
                        onOpenPcApp = { viewModel.openApp(it) },
                        onOpenFile = {
                            viewModel.closeAllOverlays()
                            viewModel.openFileInPcApp(it)
                        },
                        onLaunchAndroidApp = { viewModel.launchAndroidApp(it) },
                        onTogglePinApp = { viewModel.togglePinnedPackage(it) },
                        onToggleDesktopApp = { viewModel.toggleDesktopPackage(it) },
                        onOpenAppInfo = { viewModel.repository.openAndroidAppInfo(it) },
                        onLockScreen = { viewModel.lockScreen() },
                        onExitToSystemSettings = {
                            viewModel.closeAllOverlays()
                            viewModel.repository.openAndroidSystemSettings()
                        },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    )

                    // Search Flyout
                    SearchOverlay(
                        visible = uiState.isSearchOpen,
                        query = uiState.searchQuery,
                        installedApps = uiState.installedApps,
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onOpenPcApp = { app, tab -> viewModel.openApp(app, settingsTab = tab) },
                        onLaunchAndroidApp = { viewModel.launchAndroidApp(it) },
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 10.dp)
                    )

                    // Quick Settings Flyout
                    QuickSettingsFlyout(
                        visible = uiState.isQuickSettingsOpen,
                        uiState = uiState,
                        settings = settings,
                        onToggleImmersive = { viewModel.setImmersiveFullscreen(!settings.immersiveFullscreen) },
                        onToggleCursorSound = { viewModel.setCursorSoundEnabled(!settings.cursorSoundEnabled) },
                        onSelectPresetScale = { viewModel.setVirtualScale(it) },
                        onVolumeChange = { viewModel.setVolumeLevel(it) },
                        onOpenDisplaySettings = { viewModel.openApp(PcAppType.SETTINGS, settingsTab = SettingsTab.DISPLAY) },
                        onOpenAndroidSettings = {
                            viewModel.closeAllOverlays()
                            viewModel.repository.openAndroidSystemSettings()
                        },
                        onToggleTrackpad = { viewModel.setTrackpadEnabled(!settings.isTrackpadEnabled) },
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                    )

                    // Calendar Flyout
                    CalendarFlyout(
                        visible = uiState.isCalendarOpen,
                        telemetry = uiState.telemetry,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 10.dp, bottom = 10.dp)
                    )

                    // Subtle Toast Notification Pill
                    androidx.compose.animation.AnimatedVisibility(
                        visible = uiState.toastMessage != null,
                        enter = fadeIn(),
                        exit = fadeOut(),
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            Color(0xFF0A2622).copy(alpha = 0.94f),
                                            Color(0xFF3E0F1D).copy(alpha = 0.92f)
                                        )
                                    )
                                )
                                .border(1.2.dp, ChristmasColors.StarGold.copy(alpha = 0.75f), RoundedCornerShape(20.dp))
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = uiState.toastMessage.orEmpty(),
                                style = MaterialTheme.typography.bodyMedium,
                                color = ChristmasColors.SnowWhite
                            )
                        }
                    }
                }

                // Windows 11 Taskbar
                Windows11Taskbar(
                    uiState = uiState,
                    settings = settings,
                    musicState = musicState,
                    onStartClick = { viewModel.toggleStartMenu() },
                    onSearchClick = { viewModel.toggleSearch() },
                    onTaskViewClick = { viewModel.toggleTaskView() },
                    onQuickSettingsClick = { viewModel.toggleQuickSettings() },
                    onCalendarClick = { viewModel.toggleCalendar() },
                    onShowDesktopClick = { viewModel.minimizeAllWindows() },
                    onOpenPcApp = { viewModel.openApp(it) },
                    onWindowTaskbarClick = { viewModel.focusOrRestoreWindow(it) },
                    onLaunchAndroidApp = { viewModel.launchAndroidApp(it) },
                    onToggleTrackpad = { viewModel.setTrackpadEnabled(!settings.isTrackpadEnabled) },
                    onToggleMusicPlayPause = { viewModel.toggleMusicPlayPause() },
                    onStopMusic = { viewModel.stopAndDismissMusic() }
                )
            }

            // Lock Screen
            LockScreenOverlay(
                visible = uiState.isLocked,
                telemetry = uiState.telemetry,
                userName = settings.userName,
                onUnlock = { viewModel.unlockScreen() }
            )
        }
    }
}

@Composable
private fun DesktopIconTile(
    shortcut: DesktopShortcut,
    androidApp: com.example.model.InstalledApp?,
    selected: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(84.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (selected) {
                    Brush.verticalGradient(
                        listOf(
                            ChristmasColors.SantaCrimson.copy(alpha = 0.32f),
                            ChristmasColors.PineGreen.copy(alpha = 0.30f)
                        )
                    )
                } else {
                    SolidColor(Color(0xFF06161B).copy(alpha = 0.24f))
                }
            )
            .border(
                width = if (selected) 1.2.dp else 0.6.dp,
                brush = if (selected) {
                    Brush.linearGradient(listOf(ChristmasColors.StarGold, ChristmasColors.FrostIce))
                } else {
                    SolidColor(ChristmasColors.SnowWhite.copy(alpha = 0.14f))
                },
                shape = RoundedCornerShape(12.dp)
            )
            .pointerInput(shortcut.id) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() }
                )
            }
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag("desktop_icon_${shortcut.id}")
    ) {
        if (shortcut.appType != null) {
            PcAppIconBadge(appType = shortcut.appType, size = 42.dp)
        } else {
            AndroidAppIconImage(drawable = androidApp?.icon, label = shortcut.label, size = 42.dp)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = shortcut.label,
            style = MaterialTheme.typography.labelMedium,
            color = if (selected) ChristmasColors.CandleGold else ChristmasColors.SnowWhite,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun DesktopContextMenuItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Icon(icon, contentDescription = null, tint = ChristmasColors.StarGold, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
    }
}

@Composable
private fun FontaineDesktopWidget(
    telemetry: com.example.model.SystemTelemetry,
    virtualScale: Float,
    isLiveVideo: Boolean,
    onScaleClick: () -> Unit,
    onWallpaperClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val usedRamMb = (telemetry.totalRamMb - telemetry.availableRamMb).coerceAtLeast(0L)
    val ramPercent = if (telemetry.totalRamMb > 0L) ((usedRamMb * 100f) / telemetry.totalRamMb).toInt() else 0

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .width(242.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    listOf(
                        Color(0xFF0A2422).copy(alpha = 0.84f),
                        Color(0xFF280B15).copy(alpha = 0.80f)
                    )
                )
            )
            .border(
                width = 1.25.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ChristmasColors.SnowWhite.copy(alpha = 0.65f),
                        ChristmasColors.StarGold.copy(alpha = 0.78f),
                        ChristmasColors.SantaCrimson.copy(alpha = 0.65f)
                    )
                ),
                shape = RoundedCornerShape(16.dp)
            )
            .padding(12.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(2.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(
                    Brush.horizontalGradient(
                        listOf(ChristmasColors.SantaCrimson, ChristmasColors.StarGold, ChristmasColors.FrostIce, ChristmasColors.HollyLeaf)
                    )
                )
        )
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Canvas(modifier = Modifier.size(26.dp)) {
                    drawSnowflakeCrystal(
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.44f,
                        rotationDeg = 15f,
                        color = ChristmasColors.FrostIce,
                        alpha = 0.96f
                    )
                    drawChristmasStar(
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        radius = size.minDimension * 0.20f,
                        rotationDeg = 0f,
                        color = ChristmasColors.StarGold,
                        alpha = 0.98f
                    )
                }
                Column {
                    Text(
                        text = telemetry.formattedTime,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChristmasColors.SnowWhite
                    )
                    Text(
                        text = "Xmas • ${telemetry.formattedDayOfWeek.take(3)}, ${telemetry.formattedDate}",
                        style = MaterialTheme.typography.labelMedium,
                        color = ChristmasColors.StarGold
                    )
                }
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(ChristmasColors.SantaCrimson.copy(alpha = 0.26f))
                    .border(1.dp, ChristmasColors.StarGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onScaleClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
                    .testTag("desktop_widget_scale_badge")
            ) {
                Text(
                    text = "${(virtualScale * 100).toInt()}% PC",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChristmasColors.CandleGold
                )
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF0C2A29).copy(alpha = 0.78f))
                    .border(0.7.dp, ChristmasColors.FrostIce.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.Memory, contentDescription = null, tint = ChristmasColors.FrostIce, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text("RAM $ramPercent%", style = MaterialTheme.typography.labelSmall, color = TextPrimary)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF31101C).copy(alpha = 0.74f))
                    .border(0.7.dp, ChristmasColors.StarGold.copy(alpha = 0.38f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onWallpaperClick)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Text(
                    text = if (isLiveVideo) "Live Video" else "Bat ${telemetry.batteryPercent}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLiveVideo) ChristmasColors.StarGold else ChristmasColors.HollyLeaf,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun LobbyMusicWidget(
    musicState: com.example.model.MusicPlaybackState,
    beatTimeline: com.example.model.AudioBeatTimeline,
    readLivePositionMs: () -> Long,
    onTogglePlayPause: () -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onOpenPlayer: () -> Unit,
    onStopMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = musicState.currentTrack ?: return
    val beatState = com.example.ui.apps.rememberLiveBeatFrame(
        isPlaying = musicState.isPlaying,
        beatTimeline = beatTimeline,
        readLivePositionMs = readLivePositionMs
    )
    val progress = if (musicState.durationMs > 0L) {
        (musicState.positionMs.toFloat() / musicState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Column(
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
            .width(235.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(HydroGlassDark.copy(alpha = 0.84f))
            .border(
                width = 1.dp,
                color = HydroCyan.copy(alpha = 0.48f),
                shape = RoundedCornerShape(14.dp)
            )
            .cursorOccluding()
            .padding(12.dp)
            .testTag("lobby_music_widget")
    ) {
        // Header with Beat-Reactive Vinyl icon, Title, and prominent Close / Stop Music button
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            HydroVinylDisc(
                isPlaying = musicState.isPlaying,
                beatState = beatState,
                modifier = Modifier
                    .size(32.dp)
                    .clickable(onClick = onOpenPlayer)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(onClick = onOpenPlayer)
            ) {
                Text(
                    text = track.title,
                    style = MaterialTheme.typography.labelMedium,
                    color = PneumaIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = track.artist,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            // Turn off music right from the desktop lobby
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(24.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(WindowCloseRed.copy(alpha = 0.22f))
                    .border(1.dp, WindowCloseRed.copy(alpha = 0.55f), RoundedCornerShape(6.dp))
                    .clickable(onClick = onStopMusic)
                    .testTag("lobby_music_stop_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Turn off music",
                    tint = WindowCloseRed,
                    modifier = Modifier.size(14.dp)
                )
            }
        }

        // Compact Live Beat Wave Strip right inside Lobby Widget
        com.example.ui.apps.HydroBeatWaveVisualizer(
            beatState = beatState,
            isPlaying = musicState.isPlaying,
            barCount = 18,
            compact = true,
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
        )

        // Progress Bar + Time
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            LinearProgressIndicator(
                progress = { progress },
                color = HydroCyan,
                trackColor = FontaineNavy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
            )
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(formatAudioTime(musicState.positionMs), style = MaterialTheme.typography.labelSmall, color = HydroCyan)
                Text(formatAudioTime(musicState.durationMs), style = MaterialTheme.typography.labelSmall, color = TextMuted)
            }
        }

        // Controls Row: Prev, Play/Pause, Next, Open Window, Stop Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(FontaineNavy.copy(alpha = 0.75f))
                        .clickable(onClick = onPrevious)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous", tint = PneumaIce, modifier = Modifier.size(16.dp))
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(32.dp)
                        .clip(RoundedCornerShape(9.dp))
                        .background(HydroCyan)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("lobby_music_play_pause")
                ) {
                    Icon(
                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (musicState.isPlaying) "Pause" else "Play",
                        tint = AbyssalMidnight,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(7.dp))
                        .background(FontaineNavy.copy(alpha = 0.75f))
                        .clickable(onClick = onNext)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next", tint = PneumaIce, modifier = Modifier.size(16.dp))
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(HydroCyan.copy(alpha = 0.14f))
                    .clickable(onClick = onOpenPlayer)
                    .padding(horizontal = 8.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.OpenInNew, contentDescription = "Open Hydro Music", tint = HydroCyan, modifier = Modifier.size(12.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Open", style = MaterialTheme.typography.labelSmall, color = HydroCyan)
            }
        }
    }
}
