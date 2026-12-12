package com.example.viewmodel

import android.app.Application
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AudioBeatAnalyzer
import com.example.data.LauncherPreferences
import com.example.data.LauncherSettingsState
import com.example.data.SystemRepository
import com.example.model.AudioBeatTimeline
import com.example.model.AudioTrack
import com.example.model.ClipboardFileOp
import com.example.model.DesktopShortcut
import com.example.model.DeviceFileItem
import com.example.model.InstalledApp
import com.example.model.MimeCategory
import com.example.model.MusicPlaybackState
import com.example.model.MusicRepeatMode
import com.example.model.OrientationMode
import com.example.model.PcAppType
import com.example.model.PcWindow
import com.example.model.RecycleBinEntry
import com.example.model.SettingsTab
import com.example.model.StorageVolumeInfo
import com.example.model.SystemTelemetry
import com.example.model.TaskbarAlignment
import com.example.model.VirtualDesktopId
import com.example.model.WallpaperTheme
import com.example.ui.components.ThunderShockwaveEvent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.math.abs

data class ContextMenuState(
    val visible: Boolean = false,
    val xDp: Float = 0f,
    val yDp: Float = 0f,
    val targetShortcut: DesktopShortcut? = null
)

data class DesktopUiState(
    val windows: List<PcWindow> = emptyList(),
    val activeDesktop: VirtualDesktopId = VirtualDesktopId.DESKTOP_1,
    val isStartMenuOpen: Boolean = false,
    val isQuickSettingsOpen: Boolean = false,
    val isCalendarOpen: Boolean = false,
    val isSearchOpen: Boolean = false,
    val isTaskViewOpen: Boolean = false,
    val isLocked: Boolean = false,
    val searchQuery: String = "",
    val selectedShortcutId: String? = null,
    val contextMenu: ContextMenuState = ContextMenuState(),
    val installedApps: List<InstalledApp> = emptyList(),
    val hasStorageAccess: Boolean = false,
    val storageVolumes: List<StorageVolumeInfo> = emptyList(),
    val recentFiles: List<DeviceFileItem> = emptyList(),
    val telemetry: SystemTelemetry = SystemTelemetry(),
    val recycleBin: List<RecycleBinEntry> = emptyList(),
    val fileClipboard: ClipboardFileOp? = null,
    val settingsInitialTab: SettingsTab = SettingsTab.DISPLAY,
    val volumeLevel: Float = 0.72f,
    val brightnessMockLevel: Float = 0.85f,
    val toastMessage: String? = null
)

class DesktopViewModel(application: Application) : AndroidViewModel(application) {

    val repository = SystemRepository(application)
    private val preferences = LauncherPreferences(application)

    val settings: StateFlow<LauncherSettingsState> = preferences.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = LauncherSettingsState()
        )

    private val _uiState = MutableStateFlow(DesktopUiState())
    val uiState: StateFlow<DesktopUiState> = _uiState.asStateFlow()

    private val _musicState = MutableStateFlow(MusicPlaybackState())
    val musicState: StateFlow<MusicPlaybackState> = _musicState.asStateFlow()

    private val _beatTimeline = MutableStateFlow(AudioBeatTimeline())
    val beatTimeline: StateFlow<AudioBeatTimeline> = _beatTimeline.asStateFlow()

    private val _shockwaveEvent = MutableStateFlow(ThunderShockwaveEvent())
    val shockwaveEvent: StateFlow<ThunderShockwaveEvent> = _shockwaveEvent.asStateFlow()

    fun triggerCursorShockwave(
        originXpx: Float,
        originYpx: Float,
        powerLevel: Float = 1f,
        effectStyle: Int = 0
    ) {
        val currentForm = settings.value.cursorForm.coerceIn(1, 3)
        _shockwaveEvent.update { current ->
            ThunderShockwaveEvent(
                token = current.token + 1,
                originXpx = originXpx,
                originYpx = originYpx,
                powerLevel = powerLevel.coerceIn(1f, 3f),
                isFormTwo = currentForm == 2,
                cursorForm = currentForm,
                effectStyle = effectStyle,
                triggeredAtMs = SystemClock.uptimeMillis()
            )
        }
    }

    private var musicPlayer: MediaPlayer? = null
    private var musicProgressJob: Job? = null
    private var beatAnalysisJob: Job? = null
    @Volatile private var syncedAudioPosMs: Long = 0L
    @Volatile private var syncedAudioRealtimeMs: Long = 0L
    @Volatile private var syncedIsPlaying: Boolean = false

    private var topZIndex = 10

    val builtInShortcuts: List<DesktopShortcut> = listOf(
        DesktopShortcut("sc_this_pc", "This PC", PcAppType.THIS_PC, col = 0, row = 0),
        DesktopShortcut("sc_photos", "Hydro Photos", PcAppType.PHOTOS, col = 0, row = 1),
        DesktopShortcut("sc_media", "Media Player", PcAppType.MEDIA_PLAYER, col = 0, row = 2),
        DesktopShortcut("sc_music", "Hydro Music", PcAppType.MUSIC_PLAYER, col = 0, row = 3),
        DesktopShortcut("sc_browser", "Chrome", PcAppType.BROWSER, col = 1, row = 0),
        DesktopShortcut("sc_paint", "Hydro Paint", PcAppType.PAINT, col = 2, row = 3),
        DesktopShortcut("sc_settings", "Settings", PcAppType.SETTINGS, col = 1, row = 1),
        DesktopShortcut("sc_notepad", "Notepad", PcAppType.NOTEPAD, col = 1, row = 2),
        DesktopShortcut("sc_terminal", "HydroShell", PcAppType.TERMINAL, col = 1, row = 3),
        DesktopShortcut("sc_calc", "Calculator", PcAppType.CALCULATOR, col = 2, row = 0),
        DesktopShortcut("sc_taskmgr", "Task Manager", PcAppType.TASK_MANAGER, col = 2, row = 1),
        DesktopShortcut("sc_recycle", "Recycle Bin", PcAppType.RECYCLE_BIN, col = 2, row = 2)
    )

    init {
        refreshPermissionsAndSystem()
        loadInstalledApps()
        loadAudioLibrary()
        startTelemetryTicker()
    }

    private fun startTelemetryTicker() {
        viewModelScope.launch(Dispatchers.Default) {
            while (true) {
                val telemetry = repository.readTelemetry()
                _uiState.update { it.copy(telemetry = telemetry) }
                delay(5000L)
            }
        }
    }

    fun refreshPermissionsAndSystem() {
        viewModelScope.launch(Dispatchers.IO) {
            val granted = repository.hasAllFilesAccess()
            val volumes = repository.getStorageVolumes()
            val recent = if (granted) repository.getRecentMediaFiles(8) else emptyList()
            val hidden = preferences.settingsFlow.first().removedAudioPaths
            val audioTracks = repository.loadDeviceAudioTracks().filterNot { it.path in hidden }
            val telemetry = repository.readTelemetry()
            _uiState.update {
                it.copy(
                    hasStorageAccess = granted,
                    storageVolumes = volumes,
                    recentFiles = recent,
                    telemetry = telemetry
                )
            }
            _musicState.update { state ->
                val filteredQueue = state.queue.filterNot { it.path in hidden }
                val activeQueue = if (filteredQueue.isEmpty()) audioTracks else filteredQueue
                state.copy(libraryTracks = audioTracks, queue = activeQueue)
            }
        }
    }

    fun loadInstalledApps() {
        viewModelScope.launch(Dispatchers.IO) {
            val apps = repository.loadInstalledApps()
            _uiState.update { it.copy(installedApps = apps) }
        }
    }

    fun buildStoragePermissionIntent(): Intent = repository.buildManageAllFilesIntent()

    fun openApp(
        appType: PcAppType,
        payloadPath: String? = null,
        payloadTitle: String? = null,
        settingsTab: SettingsTab? = null
    ) {
        closeAllOverlays()
        if (settingsTab != null) {
            _uiState.update { it.copy(settingsInitialTab = settingsTab) }
        }

        val currentDesktop = _uiState.value.activeDesktop
        val existing = _uiState.value.windows.firstOrNull {
            it.appType == appType && it.desktopId == currentDesktop && payloadPath == null
        }
        if (existing != null) {
            focusOrRestoreWindow(existing.id)
            return
        }

        // If payloadPath is provided for Photos/MediaPlayer/Notepad, reuse existing viewer window or spawn one
        val reusableViewer = if (payloadPath != null &&
            (appType == PcAppType.PHOTOS || appType == PcAppType.MEDIA_PLAYER || appType == PcAppType.NOTEPAD)
        ) {
            _uiState.value.windows.firstOrNull { it.appType == appType && it.desktopId == currentDesktop }
        } else null

        if (reusableViewer != null) {
            topZIndex++
            _uiState.update { state ->
                state.copy(
                    windows = state.windows.map { win ->
                        if (win.id == reusableViewer.id) {
                            win.copy(
                                title = payloadTitle ?: appType.defaultTitle,
                                payloadPath = payloadPath,
                                payloadTitle = payloadTitle,
                                isMinimized = false,
                                zIndex = topZIndex
                            )
                        } else win
                    }
                )
            }
            return
        }

        val cascadeOffset = (_uiState.value.windows.size % 5) * 26f
        val (defaultW, defaultH) = when (appType) {
            PcAppType.CALCULATOR -> 340f to 470f
            PcAppType.THIS_PC -> 820f to 470f
            PcAppType.SETTINGS -> 780f to 470f
            PcAppType.PHOTOS, PcAppType.MEDIA_PLAYER -> 760f to 460f
            PcAppType.MUSIC_PLAYER -> 740f to 460f
            PcAppType.BROWSER -> 840f to 480f
            PcAppType.PAINT -> 960f to 610f
            PcAppType.TERMINAL -> 680f to 400f
            PcAppType.NOTEPAD -> 640f to 420f
            PcAppType.TASK_MANAGER -> 700f to 440f
            PcAppType.RECYCLE_BIN -> 640f to 400f
        }
        topZIndex++
        val newWindow = PcWindow(
            id = UUID.randomUUID().toString(),
            appType = appType,
            title = payloadTitle ?: appType.defaultTitle,
            desktopId = currentDesktop,
            xDp = if (appType == PcAppType.PAINT) 50f + cascadeOffset else 70f + cascadeOffset,
            yDp = if (appType == PcAppType.PAINT) 12f + cascadeOffset else 24f + cascadeOffset,
            widthDp = defaultW,
            heightDp = defaultH,
            isMinimized = false,
            isMaximized = false,
            zIndex = topZIndex,
            payloadPath = payloadPath,
            payloadTitle = payloadTitle
        )
        _uiState.update { it.copy(windows = it.windows + newWindow) }
    }

    fun openFileInPcApp(item: DeviceFileItem) {
        when (item.mimeCategory) {
            MimeCategory.IMAGE -> openApp(PcAppType.PHOTOS, item.path, item.name)
            MimeCategory.VIDEO -> openApp(PcAppType.MEDIA_PLAYER, item.path, item.name)
            MimeCategory.AUDIO -> {
                playAudioFilePath(item.path)
                openApp(PcAppType.MUSIC_PLAYER, item.path, item.name)
            }
            MimeCategory.TEXT -> openApp(PcAppType.NOTEPAD, item.path, item.name)
            else -> {
                repository.openFileExternally(item.path).onFailure {
                    showToast("No external app found for ${item.name}")
                }
            }
        }
    }

    fun focusWindow(windowId: String) {
        topZIndex++
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) it.copy(zIndex = topZIndex, isMinimized = false) else it
                }
            )
        }
    }

    fun focusOrRestoreWindow(windowId: String) {
        val target = _uiState.value.windows.firstOrNull { it.id == windowId } ?: return
        val maxZ = _uiState.value.windows.maxOfOrNull { it.zIndex } ?: 0
        if (!target.isMinimized && target.zIndex == maxZ) {
            minimizeWindow(windowId)
        } else {
            focusWindow(windowId)
        }
    }

    fun minimizeWindow(windowId: String) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) it.copy(isMinimized = true) else it
                }
            )
        }
    }

    fun toggleMaximizeWindow(windowId: String) {
        topZIndex++
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) {
                        it.copy(isMaximized = !it.isMaximized, isMinimized = false, zIndex = topZIndex)
                    } else it
                }
            )
        }
    }

    fun snapWindow(windowId: String, leftHalf: Boolean, desktopWidthDp: Float, desktopHeightDp: Float) {
        topZIndex++
        val halfW = (desktopWidthDp / 2f).coerceAtLeast(300f)
        val x = if (leftHalf) 0f else halfW
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) {
                        it.copy(
                            isMaximized = false,
                            isMinimized = false,
                            xDp = x,
                            yDp = 0f,
                            widthDp = halfW,
                            heightDp = desktopHeightDp,
                            zIndex = topZIndex
                        )
                    } else it
                }
            )
        }
    }

    fun moveWindow(windowId: String, deltaXDp: Float, deltaYDp: Float, maxWidthDp: Float, maxHeightDp: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id == windowId && !win.isMaximized) {
                        val newX = (win.xDp + deltaXDp).coerceIn(-win.widthDp + 120f, (maxWidthDp - 120f).coerceAtLeast(0f))
                        val newY = (win.yDp + deltaYDp).coerceIn(0f, (maxHeightDp - 44f).coerceAtLeast(0f))
                        win.copy(xDp = newX, yDp = newY)
                    } else win
                }
            )
        }
    }

    fun resizeWindow(windowId: String, deltaWDp: Float, deltaHDp: Float, maxWidthDp: Float, maxHeightDp: Float) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map { win ->
                    if (win.id == windowId && !win.isMaximized) {
                        val newW = (win.widthDp + deltaWDp).coerceIn(300f, maxWidthDp.coerceAtLeast(320f))
                        val newH = (win.heightDp + deltaHDp).coerceIn(220f, maxHeightDp.coerceAtLeast(240f))
                        win.copy(widthDp = newW, heightDp = newH)
                    } else win
                }
            )
        }
    }

    fun closeWindow(windowId: String) {
        _uiState.update { state ->
            state.copy(windows = state.windows.filterNot { it.id == windowId })
        }
    }

    fun updateWindowTitle(windowId: String, newTitle: String) {
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.id == windowId) it.copy(title = newTitle) else it
                }
            )
        }
    }

    fun minimizeAllWindows() {
        closeAllOverlays()
        val current = _uiState.value.activeDesktop
        val allMinimized = _uiState.value.windows
            .filter { it.desktopId == current }
            .all { it.isMinimized }
        _uiState.update { state ->
            state.copy(
                windows = state.windows.map {
                    if (it.desktopId == current) it.copy(isMinimized = !allMinimized) else it
                }
            )
        }
    }

    fun switchDesktop(desktopId: VirtualDesktopId) {
        _uiState.update { it.copy(activeDesktop = desktopId, isTaskViewOpen = false) }
    }

    fun toggleStartMenu() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = !it.isStartMenuOpen,
                isQuickSettingsOpen = false,
                isCalendarOpen = false,
                isSearchOpen = false,
                isTaskViewOpen = false,
                contextMenu = ContextMenuState()
            )
        }
    }

    fun toggleQuickSettings() {
        _uiState.update {
            it.copy(
                isQuickSettingsOpen = !it.isQuickSettingsOpen,
                isStartMenuOpen = false,
                isCalendarOpen = false,
                isSearchOpen = false,
                isTaskViewOpen = false,
                contextMenu = ContextMenuState()
            )
        }
    }

    fun toggleCalendar() {
        _uiState.update {
            it.copy(
                isCalendarOpen = !it.isCalendarOpen,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isSearchOpen = false,
                isTaskViewOpen = false,
                contextMenu = ContextMenuState()
            )
        }
    }

    fun toggleSearch() {
        _uiState.update {
            it.copy(
                isSearchOpen = !it.isSearchOpen,
                searchQuery = if (!it.isSearchOpen) "" else it.searchQuery,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isCalendarOpen = false,
                isTaskViewOpen = false,
                contextMenu = ContextMenuState()
            )
        }
    }

    fun toggleTaskView() {
        _uiState.update {
            it.copy(
                isTaskViewOpen = !it.isTaskViewOpen,
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isCalendarOpen = false,
                isSearchOpen = false,
                contextMenu = ContextMenuState()
            )
        }
    }

    fun updateSearchQuery(q: String) {
        _uiState.update { it.copy(searchQuery = q) }
    }

    fun closeAllOverlays() {
        _uiState.update {
            it.copy(
                isStartMenuOpen = false,
                isQuickSettingsOpen = false,
                isCalendarOpen = false,
                isSearchOpen = false,
                isTaskViewOpen = false,
                contextMenu = ContextMenuState()
            )
        }
    }

    fun selectShortcut(id: String?) {
        _uiState.update { it.copy(selectedShortcutId = id, contextMenu = ContextMenuState()) }
    }

    fun showContextMenu(xDp: Float, yDp: Float, shortcut: DesktopShortcut? = null) {
        _uiState.update {
            it.copy(
                selectedShortcutId = shortcut?.id,
                contextMenu = ContextMenuState(visible = true, xDp = xDp, yDp = yDp, targetShortcut = shortcut)
            )
        }
    }

    fun lockScreen() {
        closeAllOverlays()
        _uiState.update { it.copy(isLocked = true) }
    }

    fun unlockScreen() {
        _uiState.update { it.copy(isLocked = false) }
    }

    fun launchAndroidApp(packageName: String) {
        closeAllOverlays()
        if (!repository.launchAndroidApp(packageName)) {
            showToast("Unable to launch application")
        }
    }

    fun togglePinnedPackage(packageName: String) {
        viewModelScope.launch { preferences.togglePinnedPackage(packageName) }
    }

    fun toggleDesktopPackage(packageName: String) {
        viewModelScope.launch { preferences.toggleDesktopPackage(packageName) }
    }

    fun setVirtualScale(scale: Float) {
        viewModelScope.launch { preferences.setVirtualScale(scale) }
    }

    fun setWallpaperTheme(theme: WallpaperTheme, customUri: String? = null) {
        viewModelScope.launch { preferences.setWallpaperTheme(theme, customUri) }
    }

    fun setWallpaperFromFile(filePath: String) {
        val uri = android.net.Uri.fromFile(File(filePath)).toString()
        setWallpaperTheme(WallpaperTheme.CUSTOM_IMAGE, uri)
        showToast("Desktop photo wallpaper updated")
    }

    fun setVideoWallpaperFromFile(filePath: String) {
        val uri = android.net.Uri.fromFile(File(filePath)).toString()
        setWallpaperTheme(WallpaperTheme.CUSTOM_VIDEO, uri)
        showToast("Live video wallpaper applied")
    }

    fun setWallpaperFromPickedUri(uri: android.net.Uri, isVideo: Boolean) {
        viewModelScope.launch(Dispatchers.IO) {
            val savedUri = repository.importWallpaperToInternal(uri, isVideo)
                .getOrElse { uri.toString() }
            val theme = if (isVideo) WallpaperTheme.CUSTOM_VIDEO else WallpaperTheme.CUSTOM_IMAGE
            preferences.setWallpaperTheme(theme, savedUri)
            showToast(if (isVideo) "Live video wallpaper applied" else "Desktop photo wallpaper updated")
        }
    }

    fun setMuteVideoWallpaper(muted: Boolean) {
        viewModelScope.launch { preferences.setMuteVideoWallpaper(muted) }
    }

    fun setImmersiveFullscreen(enabled: Boolean) {
        viewModelScope.launch { preferences.setImmersiveFullscreen(enabled) }
    }

    fun setOrientationMode(mode: OrientationMode) {
        viewModelScope.launch { preferences.setOrientationMode(mode) }
    }

    fun setTaskbarAlignment(alignment: TaskbarAlignment) {
        viewModelScope.launch { preferences.setTaskbarAlignment(alignment) }
    }

    fun setGlassOpacity(opacity: Float) {
        viewModelScope.launch { preferences.setGlassOpacity(opacity) }
    }

    fun setUserName(name: String) {
        viewModelScope.launch { preferences.setUserName(name) }
    }

    fun setTrackpadEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setTrackpadEnabled(enabled) }
    }

    fun setCursorVisible(visible: Boolean) {
        viewModelScope.launch { preferences.setCursorVisible(visible) }
    }

    fun setCursorForm(form: Int) {
        viewModelScope.launch { preferences.setCursorForm(form) }
    }

    fun setCursorFormTwo(enabled: Boolean) {
        viewModelScope.launch { preferences.setCursorForm(if (enabled) 2 else 1) }
    }

    fun setCursorAnimationEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setCursorAnimationEnabled(enabled) }
    }

    fun setCursorSoundEnabled(enabled: Boolean) {
        viewModelScope.launch { preferences.setCursorSoundEnabled(enabled) }
    }

    fun setShowDesktopWidget(show: Boolean) {
        viewModelScope.launch { preferences.setShowDesktopWidget(show) }
    }

    fun setTrackpadSize(widthDp: Float, heightDp: Float) {
        viewModelScope.launch { preferences.setTrackpadSize(widthDp, heightDp) }
    }

    fun setCursorSensitivity(sensitivity: Float) {
        viewModelScope.launch { preferences.setCursorSensitivity(sensitivity) }
    }

    fun setVolumeLevel(level: Float) {
        _uiState.update { it.copy(volumeLevel = level.coerceIn(0f, 1f)) }
    }

    fun setFileClipboard(paths: List<String>, isCut: Boolean) {
        _uiState.update { it.copy(fileClipboard = ClipboardFileOp(paths, isCut)) }
        showToast(if (isCut) "Cut ${paths.size} item(s)" else "Copied ${paths.size} item(s)")
    }

    fun clearFileClipboard() {
        _uiState.update { it.copy(fileClipboard = null) }
    }

    fun moveFileToRecycleBin(path: String, onDone: () -> Unit = {}) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.moveToRecycleBin(path)
                .onSuccess { entry ->
                    _uiState.update { it.copy(recycleBin = listOf(entry) + it.recycleBin) }
                    showToast("Moved ${entry.name} to Recycle Bin")
                    onDone()
                }
                .onFailure { err ->
                    showToast(err.message ?: "Delete failed")
                }
        }
    }

    fun restoreRecycleEntry(entry: RecycleBinEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.restoreFromRecycleBin(entry)
                .onSuccess {
                    _uiState.update { it.copy(recycleBin = it.recycleBin.filterNot { e -> e.id == entry.id }) }
                    showToast("Restored ${entry.name}")
                }
                .onFailure { showToast(it.message ?: "Restore failed") }
        }
    }

    fun emptyRecycleBin() {
        val entries = _uiState.value.recycleBin
        viewModelScope.launch(Dispatchers.IO) {
            entries.forEach { repository.deletePermanently(it.stagedPath) }
            _uiState.update { it.copy(recycleBin = emptyList()) }
            showToast("Recycle Bin emptied")
        }
    }

    fun deleteRecycleEntryPermanently(entry: RecycleBinEntry) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.deletePermanently(entry.stagedPath)
            _uiState.update { it.copy(recycleBin = it.recycleBin.filterNot { e -> e.id == entry.id }) }
        }
    }

    fun showToast(msg: String) {
        _uiState.update { it.copy(toastMessage = msg) }
        viewModelScope.launch {
            delay(2600L)
            _uiState.update { if (it.toastMessage == msg) it.copy(toastMessage = null) else it }
        }
    }

    // --- Persistent Background Music Engine (keeps playing when Music window tab is closed) ---

    fun loadAudioLibrary() {
        viewModelScope.launch(Dispatchers.IO) {
            val hidden = preferences.settingsFlow.first().removedAudioPaths
            val tracks = repository.loadDeviceAudioTracks().filterNot { it.path in hidden }
            _musicState.update { state ->
                val filteredQueue = state.queue.filterNot { it.path in hidden }
                val queue = if (filteredQueue.isEmpty()) tracks else filteredQueue
                state.copy(libraryTracks = tracks, queue = queue)
            }
        }
    }

    fun removeMusicTrack(track: AudioTrack) {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.addRemovedAudioPath(track.path)
            repository.deleteImportedAudioCopyIfOwned(track.path)
            withContext(Dispatchers.Main) {
                val curState = _musicState.value
                val wasCurrent = curState.currentTrack?.path == track.path
                val wasPlaying = curState.isPlaying
                val oldIdx = curState.currentIndex

                val newLib = curState.libraryTracks.filterNot { it.path == track.path }
                val newQueue = curState.queue.filterNot { it.path == track.path }

                if (wasCurrent) {
                    if (newQueue.isEmpty()) {
                        stopAndDismissMusic()
                        _musicState.update { it.copy(libraryTracks = newLib, queue = emptyList()) }
                    } else {
                        val nextIdx = oldIdx.coerceIn(0, newQueue.lastIndex)
                        _musicState.update { it.copy(libraryTracks = newLib, queue = newQueue) }
                        if (wasPlaying) {
                            playAudioTrack(newQueue[nextIdx], newQueue)
                        } else {
                            releaseMusicPlayerOnly()
                            _musicState.update {
                                it.copy(
                                    libraryTracks = newLib,
                                    queue = newQueue,
                                    currentIndex = nextIdx,
                                    isPlaying = false,
                                    positionMs = 0L,
                                    durationMs = newQueue[nextIdx].durationMs
                                )
                            }
                        }
                    }
                } else {
                    val activePath = curState.currentTrack?.path
                    val updatedIdx = if (activePath != null) newQueue.indexOfFirst { it.path == activePath } else -1
                    _musicState.update {
                        it.copy(
                            libraryTracks = newLib,
                            queue = newQueue,
                            currentIndex = updatedIdx
                        )
                    }
                }
                showToast("Removed \"${track.title}\" from playlist")
            }
        }
    }

    fun removeDuplicateMusicTracks() {
        val currentLib = _musicState.value.libraryTracks
        val seenKeys = HashSet<String>()
        val dupes = mutableListOf<AudioTrack>()
        currentLib.forEach { t ->
            val normTitle = t.title.lowercase(java.util.Locale.getDefault())
                .replace(Regex("\\s*\\(\\d+\\)\\s*$"), "")
                .replace(Regex("\\s+"), " ")
                .trim()
            val key = "$normTitle|${t.durationMs / 2000L}"
            if (!seenKeys.add(key)) {
                dupes.add(t)
            }
        }
        if (dupes.isEmpty()) {
            showToast("No duplicate tracks found")
            return
        }
        val dupePaths = dupes.map { it.path }.toSet()
        viewModelScope.launch(Dispatchers.IO) {
            preferences.addRemovedAudioPaths(dupePaths)
            dupePaths.forEach { repository.deleteImportedAudioCopyIfOwned(it) }
            withContext(Dispatchers.Main) {
                val cur = _musicState.value
                val newLib = cur.libraryTracks.filterNot { it.path in dupePaths }
                val newQueue = cur.queue.filterNot { it.path in dupePaths }
                val activePath = cur.currentTrack?.path
                val newIdx = if (activePath != null && activePath !in dupePaths) {
                    newQueue.indexOfFirst { it.path == activePath }
                } else if (newQueue.isNotEmpty()) 0 else -1

                if (activePath != null && activePath in dupePaths) {
                    if (newQueue.isNotEmpty() && cur.isPlaying) {
                        _musicState.update { it.copy(libraryTracks = newLib, queue = newQueue) }
                        playAudioTrack(newQueue[0], newQueue)
                    } else {
                        stopAndDismissMusic()
                        _musicState.update { it.copy(libraryTracks = newLib, queue = newQueue) }
                    }
                } else {
                    _musicState.update {
                        it.copy(libraryTracks = newLib, queue = newQueue, currentIndex = newIdx)
                    }
                }
                showToast("Removed ${dupes.size} duplicate track(s)")
            }
        }
    }

    fun restoreRemovedMusicTracks() {
        viewModelScope.launch(Dispatchers.IO) {
            preferences.clearRemovedAudioPaths()
            val tracks = repository.loadDeviceAudioTracks()
            withContext(Dispatchers.Main) {
                _musicState.update { st ->
                    val mergedQueue = if (st.queue.isEmpty()) tracks else st.queue
                    st.copy(libraryTracks = tracks, queue = mergedQueue)
                }
                showToast("Restored hidden music tracks")
            }
        }
    }

    fun playAudioFilePath(filePath: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val file = File(filePath)
            if (!file.exists()) return@launch
            val existingLibrary = _musicState.value.libraryTracks
            val siblingAudio = repository.getSiblingMediaFiles(filePath, MimeCategory.AUDIO)
                .map { repository.buildAudioTrackFromFile(File(it.path)) }
            val merged = (existingLibrary + siblingAudio).distinctBy { it.path }
            val target = merged.firstOrNull { it.path == filePath } ?: repository.buildAudioTrackFromFile(file)
            val queue = if (siblingAudio.any { it.path == filePath }) siblingAudio else (listOf(target) + merged).distinctBy { it.path }
            withContext(Dispatchers.Main) {
                playAudioTrack(target, queue)
            }
        }
    }

    fun playPickedAudioUri(uri: Uri) {
        viewModelScope.launch(Dispatchers.IO) {
            repository.importAudioFromUri(uri)
                .onSuccess { track ->
                    val updatedLib = (listOf(track) + _musicState.value.libraryTracks).distinctBy { it.path }
                    _musicState.update { it.copy(libraryTracks = updatedLib) }
                    withContext(Dispatchers.Main) {
                        playAudioTrack(track, updatedLib)
                    }
                }
                .onFailure { err ->
                    showToast(err.message ?: "Unable to open audio file")
                }
        }
    }

    fun playAudioTrack(track: AudioTrack, newQueue: List<AudioTrack>? = null) {
        val queue = newQueue ?: _musicState.value.queue.ifEmpty { _musicState.value.libraryTracks }.ifEmpty { listOf(track) }
        val index = queue.indexOfFirst { it.path == track.path }.let { if (it >= 0) it else 0 }

        releaseMusicPlayerOnly()
        startBeatAnalysisForTrack(track.path)
        val vol = _musicState.value.volume

        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(track.path)
                setVolume(vol, vol)
                setOnPreparedListener { player ->
                    val totalDur = player.duration.toLong().coerceAtLeast(track.durationMs)
                    player.start()
                    anchorAudioClock(0L, playing = true)
                    _musicState.update {
                        it.copy(
                            queue = queue,
                            currentIndex = index,
                            isPlaying = true,
                            positionMs = 0L,
                            durationMs = totalDur,
                            isActiveSession = true
                        )
                    }
                    startMusicProgressLoop()
                }
                setOnCompletionListener {
                    handleTrackCompletion()
                }
                setOnErrorListener { _, _, _ ->
                    showToast("Playback error for ${track.title}")
                    _musicState.update { it.copy(isPlaying = false) }
                    true
                }
                prepareAsync()
            }
            musicPlayer = mp
            _musicState.update {
                it.copy(
                    queue = queue,
                    currentIndex = index,
                    isPlaying = false,
                    positionMs = 0L,
                    durationMs = track.durationMs,
                    isActiveSession = true
                )
            }
        }.onFailure { err ->
            showToast(err.message ?: "Failed to play ${track.title}")
        }
    }

    private fun handleTrackCompletion() {
        val st = _musicState.value
        when (st.repeatMode) {
            MusicRepeatMode.ONE -> {
                val track = st.currentTrack ?: return
                playAudioTrack(track, st.queue)
            }
            MusicRepeatMode.ALL -> {
                if (st.queue.isNotEmpty()) nextMusicTrack()
            }
            MusicRepeatMode.OFF -> {
                if (st.currentIndex in 0 until (st.queue.size - 1)) {
                    nextMusicTrack()
                } else {
                    _musicState.update { it.copy(isPlaying = false, positionMs = 0L) }
                }
            }
        }
    }

    fun toggleMusicPlayPause() {
        val mp = musicPlayer
        val st = _musicState.value
        if (mp == null) {
            val fallback = st.currentTrack ?: st.libraryTracks.firstOrNull()
            if (fallback != null) playAudioTrack(fallback, st.queue.ifEmpty { st.libraryTracks })
            return
        }
        runCatching {
            if (mp.isPlaying) {
                val curPos = runCatching { mp.currentPosition.toLong() }.getOrDefault(currentAudioPositionMs())
                mp.pause()
                anchorAudioClock(curPos, playing = false)
                _musicState.update { it.copy(isPlaying = false, positionMs = curPos.coerceAtLeast(0L)) }
            } else {
                val curPos = runCatching { mp.currentPosition.toLong() }.getOrDefault(_musicState.value.positionMs)
                mp.start()
                anchorAudioClock(curPos, playing = true)
                _musicState.update { it.copy(isPlaying = true, isActiveSession = true) }
                startMusicProgressLoop()
            }
        }
    }

    fun nextMusicTrack() {
        val st = _musicState.value
        if (st.queue.isEmpty()) return
        val nextIdx = if (st.isShuffle && st.queue.size > 1) {
            val candidates = st.queue.indices.filter { it != st.currentIndex }
            candidates.random()
        } else {
            (st.currentIndex + 1) % st.queue.size
        }
        playAudioTrack(st.queue[nextIdx], st.queue)
    }

    fun previousMusicTrack() {
        val st = _musicState.value
        if (st.queue.isEmpty()) return
        if (st.positionMs > 3500L) {
            seekMusicTo(0L)
            return
        }
        val prevIdx = if (st.currentIndex - 1 < 0) st.queue.lastIndex else st.currentIndex - 1
        playAudioTrack(st.queue[prevIdx], st.queue)
    }

    fun seekMusicTo(posMs: Long) {
        val clamped = posMs.coerceAtLeast(0L)
        runCatching {
            musicPlayer?.seekTo(clamped.toInt())
            val playingNow = runCatching { musicPlayer?.isPlaying }.getOrNull() == true
            anchorAudioClock(clamped, playing = playingNow)
            _musicState.update { it.copy(positionMs = clamped) }
        }
    }

    fun toggleMusicShuffle() {
        _musicState.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun cycleMusicRepeat() {
        _musicState.update { st ->
            val next = when (st.repeatMode) {
                MusicRepeatMode.OFF -> MusicRepeatMode.ALL
                MusicRepeatMode.ALL -> MusicRepeatMode.ONE
                MusicRepeatMode.ONE -> MusicRepeatMode.OFF
            }
            st.copy(repeatMode = next)
        }
    }

    fun setMusicVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        runCatching { musicPlayer?.setVolume(clamped, clamped) }
        _musicState.update { it.copy(volume = clamped) }
    }

    private fun anchorAudioClock(posMs: Long, playing: Boolean) {
        syncedAudioPosMs = posMs.coerceAtLeast(0L)
        syncedAudioRealtimeMs = SystemClock.elapsedRealtime()
        syncedIsPlaying = playing
    }

    fun currentAudioPositionMs(): Long {
        if (!syncedIsPlaying) return syncedAudioPosMs
        val elapsed = (SystemClock.elapsedRealtime() - syncedAudioRealtimeMs).coerceAtLeast(0L)
        return (syncedAudioPosMs + elapsed).coerceAtLeast(0L)
    }

    private fun startBeatAnalysisForTrack(path: String) {
        if (_beatTimeline.value.trackPath == path && _beatTimeline.value.frames.isNotEmpty()) return
        beatAnalysisJob?.cancel()
        _beatTimeline.value = AudioBeatTimeline(trackPath = path)
        beatAnalysisJob = viewModelScope.launch(Dispatchers.IO) {
            AudioBeatAnalyzer.analyzeTrackProgressive(path) { updated ->
                if (_musicState.value.currentTrack?.path == path) {
                    _beatTimeline.value = updated
                }
            }
        }
    }

    fun stopAndDismissMusic() {
        beatAnalysisJob?.cancel()
        beatAnalysisJob = null
        _beatTimeline.value = AudioBeatTimeline()
        releaseMusicPlayerOnly()
        _musicState.update {
            it.copy(
                currentIndex = -1,
                isPlaying = false,
                positionMs = 0L,
                durationMs = 0L,
                isActiveSession = false
            )
        }
        showToast("Music playback stopped")
    }

    private fun startMusicProgressLoop() {
        musicProgressJob?.cancel()
        musicProgressJob = viewModelScope.launch {
            while (true) {
                val mp = musicPlayer
                if (mp != null && runCatching { mp.isPlaying }.getOrDefault(false)) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L).coerceAtLeast(0L)
                    val dur = runCatching { mp.duration.toLong() }.getOrDefault(0L)
                    val nowRt = SystemClock.elapsedRealtime()
                    val extrapolated = syncedAudioPosMs + (nowRt - syncedAudioRealtimeMs)
                    val drift = pos - extrapolated
                    if (!syncedIsPlaying || abs(drift) > 42L) {
                        syncedAudioPosMs = pos
                        syncedAudioRealtimeMs = nowRt
                    } else if (abs(drift) > 6L) {
                        // Gentle phase-locked correction without visual stutter
                        syncedAudioPosMs = extrapolated + (drift / 3L)
                        syncedAudioRealtimeMs = nowRt
                    }
                    syncedIsPlaying = true
                    _musicState.update {
                        it.copy(
                            positionMs = pos,
                            durationMs = if (dur > 0L) dur else it.durationMs,
                            isPlaying = true
                        )
                    }
                }
                delay(60L)
            }
        }
    }

    private fun releaseMusicPlayerOnly() {
        musicProgressJob?.cancel()
        musicProgressJob = null
        syncedIsPlaying = false
        syncedAudioPosMs = 0L
        syncedAudioRealtimeMs = 0L
        runCatching {
            musicPlayer?.stop()
        }
        runCatching {
            musicPlayer?.release()
        }
        musicPlayer = null
    }

    override fun onCleared() {
        super.onCleared()
        beatAnalysisJob?.cancel()
        releaseMusicPlayerOnly()
    }
}
