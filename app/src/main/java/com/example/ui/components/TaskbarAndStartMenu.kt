package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LauncherSettingsState
import com.example.model.DeviceFileItem
import com.example.model.InstalledApp
import com.example.model.MusicPlaybackState
import com.example.model.OrientationMode
import com.example.model.PcAppType
import com.example.model.PcWindow
import com.example.model.ResolutionPreset
import com.example.model.SettingsTab
import com.example.model.SystemTelemetry
import com.example.model.TaskbarAlignment
import com.example.model.VirtualDesktopId
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroEmerald
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import com.example.viewmodel.DesktopUiState
import java.util.Calendar

@Composable
fun Windows11Taskbar(
    uiState: DesktopUiState,
    settings: LauncherSettingsState,
    musicState: MusicPlaybackState,
    onStartClick: () -> Unit,
    onSearchClick: () -> Unit,
    onTaskViewClick: () -> Unit,
    onQuickSettingsClick: () -> Unit,
    onCalendarClick: () -> Unit,
    onShowDesktopClick: () -> Unit,
    onOpenPcApp: (PcAppType) -> Unit,
    onWindowTaskbarClick: (String) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onToggleTrackpad: () -> Unit,
    onToggleMusicPlayPause: () -> Unit,
    onStopMusic: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeDesktopWindows = uiState.windows.filter { it.desktopId == uiState.activeDesktop }
    val maxZ = activeDesktopWindows.filter { !it.isMinimized }.maxOfOrNull { it.zIndex } ?: -1
    val pinnedBuiltIns = listOf(
        PcAppType.THIS_PC,
        PcAppType.BROWSER,
        PcAppType.PAINT,
        PcAppType.PHOTOS,
        PcAppType.MEDIA_PLAYER,
        PcAppType.MUSIC_PLAYER,
        PcAppType.TERMINAL,
        PcAppType.SETTINGS
    )

    val taskbarInfinite = rememberInfiniteTransition(label = "taskbar_xmas_lights")
    val lightTick by taskbarInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "taskbar_light_tick"
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        Color(0xFF071B1E).copy(alpha = 0.94f),
                        Color(0xFF0E2C29).copy(alpha = 0.92f),
                        Color(0xFF280C17).copy(alpha = 0.92f),
                        Color(0xFF071B1E).copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.horizontalGradient(
                    listOf(
                        ChristmasColors.FrostIce.copy(alpha = 0.42f),
                        ChristmasColors.StarGold.copy(alpha = 0.52f),
                        ChristmasColors.SantaCrimson.copy(alpha = 0.46f)
                    )
                ),
                shape = androidx.compose.ui.graphics.RectangleShape
            )
            .cursorOccluding()
            .padding(horizontal = 8.dp)
    ) {
        // Festive twinkling Christmas Fairy-Light Garland along the top edge of Taskbar
        Canvas(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(6.dp)
        ) {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        ChristmasColors.SantaCrimson.copy(alpha = 0.85f),
                        ChristmasColors.StarGold.copy(alpha = 0.92f),
                        ChristmasColors.FrostIce.copy(alpha = 0.85f),
                        ChristmasColors.HollyLeaf.copy(alpha = 0.85f),
                        ChristmasColors.StarGold.copy(alpha = 0.92f),
                        ChristmasColors.SantaCrimson.copy(alpha = 0.85f)
                    )
                ),
                start = Offset(0f, 1.dp.toPx()),
                end = Offset(size.width, 1.dp.toPx()),
                strokeWidth = 1.6.dp.toPx()
            )
            val bulbCount = 24
            for (i in 1 until bulbCount) {
                val bx = size.width * (i.toFloat() / bulbCount.toFloat())
                val blink = 0.52f + 0.48f * kotlin.math.sin(lightTick + i * 0.85f)
                val bCol = when (i % 4) {
                    0 -> ChristmasColors.StarGold
                    1 -> ChristmasColors.SantaCrimson
                    2 -> ChristmasColors.FrostIce
                    else -> ChristmasColors.HollyLeaf
                }
                drawCircle(
                    color = bCol.copy(alpha = 0.30f * blink),
                    radius = 4.2.dp.toPx(),
                    center = Offset(bx, 2.2.dp.toPx())
                )
                drawCircle(
                    color = bCol.copy(alpha = 0.95f * blink),
                    radius = 1.6.dp.toPx(),
                    center = Offset(bx, 2.2.dp.toPx())
                )
            }
        }
        // Left side indicator (Desktop Name or mini weather/status)
        if (settings.taskbarAlignment == TaskbarAlignment.CENTER) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onTaskViewClick)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(HydroCyan)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = uiState.activeDesktop.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextSecondary
                )
            }
        }

        // Center or Left main taskbar icon strip
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.align(
                if (settings.taskbarAlignment == TaskbarAlignment.CENTER) Alignment.Center else Alignment.CenterStart
            )
        ) {
            // Start Button
            TaskbarIconSlot(
                isActive = uiState.isStartMenuOpen,
                hasIndicator = uiState.isStartMenuOpen,
                onClick = onStartClick,
                modifier = Modifier.testTag("taskbar_start_button")
            ) {
                FontaineWindowsLogo(size = 20.dp)
            }

            // Festive Winter Search Pill
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(17.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color(0xFF10302F).copy(alpha = 0.84f),
                                Color(0xFF28121A).copy(alpha = 0.78f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.horizontalGradient(
                            listOf(
                                ChristmasColors.SnowWhite.copy(alpha = 0.55f),
                                ChristmasColors.StarGold.copy(alpha = 0.65f)
                            )
                        ),
                        shape = RoundedCornerShape(17.dp)
                    )
                    .clickable(onClick = onSearchClick)
                    .padding(horizontal = 10.dp)
                    .testTag("taskbar_search_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = ChristmasColors.StarGold,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Search Xmas",
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChristmasColors.SnowTint
                )
            }

            // Task View (Virtual Desktops)
            TaskbarIconSlot(
                isActive = uiState.isTaskViewOpen,
                hasIndicator = uiState.isTaskViewOpen,
                onClick = onTaskViewClick,
                modifier = Modifier.testTag("taskbar_task_view")
            ) {
                Icon(
                    imageVector = Icons.Rounded.ViewCarousel,
                    contentDescription = "Task View",
                    tint = PneumaIce,
                    modifier = Modifier.size(19.dp)
                )
            }

            // Pinned Built-in PC Apps
            pinnedBuiltIns.forEach { appType ->
                val runningWin = activeDesktopWindows.firstOrNull { it.appType == appType }
                val isFocused = runningWin != null && !runningWin.isMinimized && runningWin.zIndex == maxZ
                TaskbarIconSlot(
                    isActive = isFocused,
                    hasIndicator = runningWin != null,
                    onClick = {
                        if (runningWin != null) onWindowTaskbarClick(runningWin.id)
                        else onOpenPcApp(appType)
                    },
                    modifier = Modifier.testTag("taskbar_app_${appType.name.lowercase()}")
                ) {
                    PcAppIconBadge(appType = appType, size = 24.dp)
                }
            }

            // Other open windows not in pinnedBuiltIns
            activeDesktopWindows
                .filter { it.appType !in pinnedBuiltIns }
                .forEach { win ->
                    val isFocused = !win.isMinimized && win.zIndex == maxZ
                    TaskbarIconSlot(
                        isActive = isFocused,
                        hasIndicator = true,
                        onClick = { onWindowTaskbarClick(win.id) }
                    ) {
                        PcAppIconBadge(appType = win.appType, size = 24.dp)
                    }
                }

            // Pinned Android Apps on Taskbar
            val pinnedAndroid = uiState.installedApps.filter { it.packageName in settings.pinnedAndroidPackages }
            pinnedAndroid.forEach { app ->
                TaskbarIconSlot(
                    isActive = false,
                    hasIndicator = false,
                    onClick = { onLaunchAndroidApp(app.packageName) }
                ) {
                    AndroidAppIconImage(drawable = app.icon, label = app.label, size = 24.dp)
                }
            }
        }

        // System Tray (Right)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            // Persistent Music Mini-Pill with Close/Stop Button in Tray
            val trayTrack = musicState.currentTrack
            if (musicState.isActiveSession && trayTrack != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(HydroCyan.copy(alpha = 0.16f))
                        .border(1.dp, HydroCyan.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                        .clickable { onOpenPcApp(PcAppType.MUSIC_PLAYER) }
                        .padding(horizontal = 7.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MusicNote,
                        contentDescription = null,
                        tint = RoyalGold,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = trayTrack.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = PneumaIce,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(74.dp)
                    )
                    Icon(
                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (musicState.isPlaying) "Pause Music" else "Play Music",
                        tint = HydroCyan,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onToggleMusicPlayPause)
                    )
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Stop Music",
                        tint = WindowCloseRed,
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onStopMusic)
                            .testTag("taskbar_music_stop_button")
                    )
                }
            }

            // Virtual Trackpad & PC Cursor Quick Toggle (Christmas Noel Pad)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .height(34.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (settings.isTrackpadEnabled) {
                            Brush.horizontalGradient(
                                listOf(
                                    ChristmasColors.SantaCrimson.copy(alpha = 0.34f),
                                    ChristmasColors.PineGreen.copy(alpha = 0.34f)
                                )
                            )
                        } else {
                            SolidColor(Color.White.copy(alpha = 0.05f))
                        }
                    )
                    .border(
                        width = 1.dp,
                        brush = if (settings.isTrackpadEnabled) {
                            Brush.horizontalGradient(
                                listOf(ChristmasColors.SantaCrimson, ChristmasColors.StarGold, ChristmasColors.FrostIce)
                            )
                        } else {
                            SolidColor(HydroCardBorder.copy(alpha = 0.5f))
                        },
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onToggleTrackpad)
                    .padding(horizontal = 8.dp)
                    .testTag("taskbar_trackpad_toggle")
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Mouse,
                        contentDescription = "Toggle Virtual Trackpad",
                        tint = if (settings.isTrackpadEnabled) ChristmasColors.StarGold else TextSecondary,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (settings.isTrackpadEnabled) "Noel Pad" else "Pad",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (settings.isTrackpadEnabled) FontWeight.SemiBold else FontWeight.Medium,
                        color = if (settings.isTrackpadEnabled) ChristmasColors.SnowWhite else TextSecondary
                    )
                }
            }

            // Quick Settings Pill (Wifi, Volume, Battery - unclipped so battery flames flicker freely!)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .height(36.dp)
                    .background(
                        color = if (uiState.isQuickSettingsOpen) HydroSurfaceElevated.copy(alpha = 0.85f)
                        else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(onClick = onQuickSettingsClick)
                    .padding(horizontal = 6.dp)
                    .testTag("taskbar_quick_settings")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(3.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                        contentDescription = "Network status",
                        tint = if (uiState.telemetry.isWifiConnected) PneumaIce else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VolumeUp,
                        contentDescription = "Volume",
                        tint = PneumaIce,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 3.dp, vertical = 2.dp)
                ) {
                    Icon(
                        imageVector = if (uiState.telemetry.isCharging) Icons.Rounded.BatteryChargingFull else Icons.Rounded.BatteryFull,
                        contentDescription = "Battery",
                        tint = if (uiState.telemetry.batteryPercent <= 20) WindowCloseRed else HydroEmerald,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "${uiState.telemetry.batteryPercent}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }
            }

            // Clock & Date
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        if (uiState.isCalendarOpen) HydroSurfaceElevated.copy(alpha = 0.85f)
                        else Color.Transparent
                    )
                    .clickable(onClick = onCalendarClick)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
                    .testTag("taskbar_clock")
            ) {
                Text(
                    text = uiState.telemetry.formattedTime,
                    style = MaterialTheme.typography.labelMedium,
                    color = TextPrimary
                )
                Text(
                    text = uiState.telemetry.formattedDate,
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
            }

            // Show Desktop Peppermint Sliver
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                ChristmasColors.SantaCrimson.copy(alpha = 0.85f),
                                ChristmasColors.SnowWhite.copy(alpha = 0.85f),
                                ChristmasColors.StarGold.copy(alpha = 0.85f)
                            )
                        )
                    )
                    .clickable(onClick = onShowDesktopClick)
                    .testTag("taskbar_show_desktop")
            )
        }
    }
}

@Composable
private fun TaskbarIconSlot(
    isActive: Boolean,
    hasIndicator: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(38.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (isActive) {
                    Brush.verticalGradient(
                        listOf(
                            ChristmasColors.SantaCrimson.copy(alpha = 0.28f),
                            ChristmasColors.PineGreen.copy(alpha = 0.30f)
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(
                            Color.White.copy(alpha = 0.08f),
                            Color.White.copy(alpha = 0.03f)
                        )
                    )
                }
            )
            .border(
                width = if (isActive) 1.dp else 0.7.dp,
                brush = if (isActive) {
                    Brush.linearGradient(
                        listOf(
                            ChristmasColors.SnowWhite.copy(alpha = 0.78f),
                            ChristmasColors.StarGold.copy(alpha = 0.85f),
                            ChristmasColors.SantaCrimson.copy(alpha = 0.72f)
                        )
                    )
                } else {
                    SolidColor(ChristmasColors.SnowWhite.copy(alpha = 0.14f))
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
    ) {
        content()
        if (hasIndicator) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 2.dp)
                    .width(if (isActive) 18.dp else 8.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(
                        if (isActive) {
                            Brush.horizontalGradient(
                                listOf(ChristmasColors.SantaCrimson, ChristmasColors.StarGold, ChristmasColors.FrostIce)
                            )
                        } else {
                            SolidColor(ChristmasColors.FrostIce.copy(alpha = 0.72f))
                        }
                    )
            )
        }
    }
}

@Composable
fun StartMenuOverlay(
    visible: Boolean,
    uiState: DesktopUiState,
    settings: LauncherSettingsState,
    onDismiss: () -> Unit,
    onOpenPcApp: (PcAppType) -> Unit,
    onOpenFile: (DeviceFileItem) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleDesktopApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onLockScreen: () -> Unit,
    onExitToSystemSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 },
        modifier = modifier
    ) {
        var showAllApps by remember { mutableStateOf(false) }
        var localSearch by remember { mutableStateOf("") }

        val filteredAndroidApps = remember(uiState.installedApps, localSearch) {
            if (localSearch.isBlank()) uiState.installedApps
            else uiState.installedApps.filter { it.label.contains(localSearch, ignoreCase = true) }
        }

        Column(
            modifier = Modifier
                .width(560.dp)
                .height(470.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A2422).copy(alpha = 0.95f),
                            FontaineNavy.copy(alpha = 0.95f),
                            Color(0xFF280B15).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.4.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            ChristmasColors.SnowWhite.copy(alpha = 0.68f),
                            ChristmasColors.StarGold.copy(alpha = 0.75f),
                            ChristmasColors.SantaCrimson.copy(alpha = 0.68f)
                        )
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .cursorOccluding()
                .clickable(enabled = false, onClick = {})
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                ChristmasColors.SantaCrimson,
                                ChristmasColors.StarGold,
                                ChristmasColors.SnowWhite,
                                ChristmasColors.HollyLeaf,
                                ChristmasColors.SantaCrimson
                            )
                        )
                    )
            )
            // Search Bar inside Start Menu
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
                    .height(38.dp)
                    .clip(RoundedCornerShape(19.dp))
                    .background(AbyssalMidnight.copy(alpha = 0.75f))
                    .border(1.dp, HydroCardBorder, RoundedCornerShape(19.dp))
                    .padding(horizontal = 14.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = localSearch,
                    onValueChange = {
                        localSearch = it
                        if (it.isNotEmpty()) showAllApps = true
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(HydroCyan),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (localSearch.isEmpty()) {
                            Text("Search for PC apps, Android apps, or files...", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        inner()
                    }
                )
                if (localSearch.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear",
                        tint = TextSecondary,
                        modifier = Modifier.size(16.dp).clickable { localSearch = "" }
                    )
                }
            }

            // Header Toggle (Pinned vs All Apps)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
            ) {
                Text(
                    text = if (showAllApps) "All Applications (${filteredAndroidApps.size})" else "Pinned",
                    style = MaterialTheme.typography.titleMedium,
                    color = PneumaIce
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(HydroSurfaceElevated)
                        .clickable { showAllApps = !showAllApps }
                        .padding(horizontal = 10.dp, vertical = 5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Apps,
                        contentDescription = null,
                        tint = HydroCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = if (showAllApps) "Back to Pinned" else "All Apps",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextPrimary
                    )
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = TextSecondary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (showAllApps) {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(filteredAndroidApps, key = { it.packageName }) { app ->
                        val isPinned = app.packageName in settings.pinnedAndroidPackages
                        val isOnDesktop = app.packageName in settings.desktopAndroidPackages
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLaunchAndroidApp(app.packageName) }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            AndroidAppIconImage(drawable = app.icon, label = app.label, size = 30.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onTogglePinApp(app.packageName) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.PushPin,
                                    contentDescription = "Pin to Taskbar",
                                    tint = if (isPinned) HydroCyan else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(onClick = { onToggleDesktopApp(app.packageName) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DesktopWindows,
                                    contentDescription = "Add to Desktop",
                                    tint = if (isOnDesktop) RoyalGold else TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            IconButton(onClick = { onOpenAppInfo(app.packageName) }, modifier = Modifier.size(32.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.Info,
                                    contentDescription = "App Info",
                                    tint = TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            } else {
                // Pinned Grid + Recommended Recent Files
                Column(modifier = Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(5),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(PcAppType.entries) { appType ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onOpenPcApp(appType) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                PcAppIconBadge(appType = appType, size = 34.dp)
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = appType.defaultTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        items(uiState.installedApps.take(5)) { app ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onLaunchAndroidApp(app.packageName) }
                                    .padding(vertical = 8.dp, horizontal = 4.dp)
                            ) {
                                AndroidAppIconImage(drawable = app.icon, label = app.label, size = 34.dp)
                                Spacer(modifier = Modifier.height(5.dp))
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Recommended / Recent Phone Files
                    Text(
                        text = "Recommended",
                        style = MaterialTheme.typography.titleMedium,
                        color = PneumaIce,
                        modifier = Modifier.padding(vertical = 6.dp)
                    )
                    if (uiState.recentFiles.isEmpty()) {
                        Text(
                            text = if (uiState.hasStorageAccess) "No recent media files found"
                            else "Open This PC to grant storage access and see recent files",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenPcApp(PcAppType.THIS_PC) }
                                .padding(vertical = 6.dp)
                        )
                    } else {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.recentFiles.take(6)) { file ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .width(160.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(HydroSurfaceElevated.copy(alpha = 0.65f))
                                        .clickable { onOpenFile(file) }
                                        .padding(8.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(HydroCyan.copy(alpha = 0.18f))
                                    ) {
                                        Text(
                                            text = file.name.substringAfterLast('.', "FILE").uppercase().take(4),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HydroCyan
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = file.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                }
            }

            // Bottom User & Power Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(AbyssalMidnight.copy(alpha = 0.72f))
                    .border(width = 1.dp, color = HydroCardBorder.copy(alpha = 0.35f))
                    .padding(horizontal = 18.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable {
                            onDismiss()
                            onOpenPcApp(PcAppType.SETTINGS)
                        }
                        .padding(4.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(HydroCyan, Color(0xFF1D4ED8))))
                            .border(1.dp, RoyalGold.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Text(
                            text = settings.userName.take(1).uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = settings.userName,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(onClick = onLockScreen, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Lock, contentDescription = "Lock PC", tint = PneumaIce, modifier = Modifier.size(18.dp))
                    }
                    IconButton(onClick = onExitToSystemSettings, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.PowerSettingsNew, contentDescription = "Android Settings", tint = RoyalGold, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun QuickSettingsFlyout(
    visible: Boolean,
    uiState: DesktopUiState,
    settings: LauncherSettingsState,
    onToggleImmersive: () -> Unit,
    onToggleCursorSound: () -> Unit,
    onSelectPresetScale: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onOpenDisplaySettings: () -> Unit,
    onOpenAndroidSettings: () -> Unit,
    onToggleTrackpad: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 },
        modifier = modifier
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .width(340.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0B2524).copy(alpha = 0.96f),
                            Color(0xFF210B14).copy(alpha = 0.95f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(ChristmasColors.StarGold.copy(alpha = 0.72f), ChristmasColors.FrostIce.copy(alpha = 0.62f))
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                .cursorOccluding()
                .clickable(enabled = false, onClick = {})
                .padding(14.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                QuickTile(
                    icon = if (uiState.telemetry.isWifiConnected) Icons.Rounded.Wifi else Icons.Rounded.WifiOff,
                    label = uiState.telemetry.wifiName,
                    active = uiState.telemetry.isWifiConnected,
                    onClick = onOpenAndroidSettings,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.Mouse,
                    label = "Trackpad",
                    active = settings.isTrackpadEnabled,
                    onClick = onToggleTrackpad,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.Fullscreen,
                    label = "Fullscreen",
                    active = settings.immersiveFullscreen,
                    onClick = onToggleImmersive,
                    modifier = Modifier.weight(1f)
                )
                QuickTile(
                    icon = Icons.Rounded.VolumeUp,
                    label = "Click Sound",
                    active = settings.cursorSoundEnabled,
                    onClick = onToggleCursorSound,
                    modifier = Modifier.weight(1f)
                )
            }

            // Quick Virtual Resolution Switcher
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Virtual Display Scale", style = MaterialTheme.typography.labelMedium, color = PneumaIce)
                    Text("${(settings.virtualScale * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = HydroCyan)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    ResolutionPreset.entries.forEach { preset ->
                        val active = kotlin.math.abs(settings.virtualScale - preset.scale) < 0.02f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (active) HydroCyan.copy(alpha = 0.22f) else HydroSurfaceElevated)
                                .border(1.dp, if (active) HydroCyan else HydroCardBorder, RoundedCornerShape(8.dp))
                                .clickable { onSelectPresetScale(preset.scale) }
                                .padding(vertical = 6.dp)
                        ) {
                            Text(
                                text = "${(preset.scale * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (active) HydroCyan else TextPrimary
                            )
                        }
                    }
                }
            }

            // Volume slider
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VolumeUp, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = uiState.volumeLevel,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = HydroCyan,
                        activeTrackColor = HydroCyan,
                        inactiveTrackColor = HydroSurfaceElevated
                    ),
                    modifier = Modifier.weight(1f)
                )
                Text("${(uiState.volumeLevel * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }

            // Footer
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "Battery ${uiState.telemetry.batteryPercent}% • RAM ${uiState.telemetry.availableRamMb} MB free",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextSecondary
                )
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = "Display Settings",
                    tint = HydroCyan,
                    modifier = Modifier
                        .size(20.dp)
                        .clickable(onClick = onOpenDisplaySettings)
                )
            }
        }
    }
}

@Composable
private fun QuickTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .height(62.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (active) {
                    Brush.linearGradient(
                        listOf(
                            ChristmasColors.SantaCrimson.copy(alpha = 0.34f),
                            ChristmasColors.PineGreen.copy(alpha = 0.34f)
                        )
                    )
                } else {
                    SolidColor(HydroSurfaceElevated.copy(alpha = 0.85f))
                }
            )
            .border(
                width = 1.dp,
                color = if (active) ChristmasColors.StarGold.copy(alpha = 0.88f) else HydroCardBorder.copy(alpha = 0.65f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(6.dp)
    ) {
        Icon(icon, contentDescription = label, tint = if (active) ChristmasColors.StarGold else TextSecondary, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.height(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun CalendarFlyout(
    visible: Boolean,
    telemetry: SystemTelemetry,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 },
        modifier = modifier
    ) {
        val cal = remember { Calendar.getInstance() }
        val today = cal.get(Calendar.DAY_OF_MONTH)
        val maxDays = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val firstDayCal = (cal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
        val startOffset = (firstDayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY).coerceAtLeast(0)

        Column(
            modifier = Modifier
                .width(300.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A2422).copy(alpha = 0.96f),
                            Color(0xFF280B15).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.2.dp,
                    brush = Brush.linearGradient(
                        listOf(ChristmasColors.StarGold.copy(alpha = 0.72f), ChristmasColors.FrostIce.copy(alpha = 0.62f))
                    ),
                    shape = RoundedCornerShape(14.dp)
                )
                .clickable(enabled = false, onClick = {})
                .padding(14.dp)
        ) {
            Text("Merry Christmas • ${telemetry.formattedDayOfWeek}", style = MaterialTheme.typography.titleMedium, color = ChristmasColors.StarGold)
            Text("${telemetry.formattedDate} • ${telemetry.formattedTime}", style = MaterialTheme.typography.headlineMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(10.dp))

            val dayHeaders = listOf("Su", "Mo", "Tu", "We", "Th", "Fr", "Sa")
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                dayHeaders.forEach { d ->
                    Text(
                        text = d,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.width(34.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(6.dp))

            val totalCells = startOffset + maxDays
            val rows = (totalCells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                for (r in 0 until rows) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        for (c in 0 until 7) {
                            val cellIdx = r * 7 + c
                            val dayNum = cellIdx - startOffset + 1
                            val valid = dayNum in 1..maxDays
                            val isToday = valid && dayNum == today
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isToday) Brush.linearGradient(listOf(ChristmasColors.SantaCrimson, Color(0xFF9F1239)))
                                        else SolidColor(Color.Transparent)
                                    )
                                    .then(
                                        if (isToday) Modifier.border(1.3.dp, ChristmasColors.StarGold, CircleShape) else Modifier
                                    )
                            ) {
                                if (valid) {
                                    Text(
                                        text = dayNum.toString(),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (isToday) ChristmasColors.SnowWhite else TextPrimary,
                                        fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TaskViewOverlay(
    visible: Boolean,
    uiState: DesktopUiState,
    onSwitchDesktop: (VirtualDesktopId) -> Unit,
    onSelectWindow: (String) -> Unit,
    onCloseWindow: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(AbyssalMidnight.copy(alpha = 0.85f))
                .clickable(onClick = onDismiss)
                .padding(24.dp)
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                Text("Winter Desktops & Open Windows", style = MaterialTheme.typography.headlineMedium, color = ChristmasColors.CandleGold)

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    VirtualDesktopId.entries.forEach { desktop ->
                        val active = uiState.activeDesktop == desktop
                        val count = uiState.windows.count { it.desktopId == desktop }
                        Column(
                            modifier = Modifier
                                .width(205.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (active) {
                                        Brush.linearGradient(
                                            listOf(
                                                Color(0xFF143C36).copy(alpha = 0.94f),
                                                Color(0xFF42101F).copy(alpha = 0.92f)
                                            )
                                        )
                                    } else {
                                        SolidColor(FontaineNavy.copy(alpha = 0.92f))
                                    }
                                )
                                .border(
                                    width = if (active) 1.6.dp else 1.dp,
                                    brush = if (active) {
                                        Brush.horizontalGradient(listOf(ChristmasColors.SantaCrimson, ChristmasColors.StarGold, ChristmasColors.FrostIce))
                                    } else {
                                        SolidColor(HydroCardBorder)
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                )
                                .clickable { onSwitchDesktop(desktop) }
                                .padding(14.dp)
                        ) {
                            Text(desktop.label, style = MaterialTheme.typography.titleMedium, color = if (active) ChristmasColors.StarGold else TextPrimary)
                            Text("$count open window(s)", style = MaterialTheme.typography.bodyMedium, color = if (active) ChristmasColors.SnowTint else TextSecondary)
                        }
                    }
                }

                val deskWindows = uiState.windows.filter { it.desktopId == uiState.activeDesktop }
                if (deskWindows.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No open windows on ${uiState.activeDesktop.label}", color = TextMuted)
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(210.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(deskWindows, key = { it.id }) { win ->
                            Column(
                                modifier = Modifier
                                    .height(130.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(
                                                ChristmasColors.PineVelvet.copy(alpha = 0.94f),
                                                Color(0xFF280B15).copy(alpha = 0.90f)
                                            )
                                        )
                                    )
                                    .border(1.1.dp, ChristmasColors.StarGold.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectWindow(win.id)
                                        onDismiss()
                                    }
                                    .padding(12.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                        PcAppIconBadge(appType = win.appType, size = 22.dp)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(win.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = "Close",
                                        tint = TextSecondary,
                                        modifier = Modifier.size(18.dp).clickable { onCloseWindow(win.id) }
                                    )
                                }
                                Spacer(modifier = Modifier.weight(1f))
                                Text(
                                    text = if (win.isMinimized) "Minimized" else if (win.isMaximized) "Maximized" else "Floating Window",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = HydroCyan
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun SearchOverlay(
    visible: Boolean,
    query: String,
    installedApps: List<InstalledApp>,
    onQueryChange: (String) -> Unit,
    onOpenPcApp: (PcAppType, SettingsTab?) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + slideInVertically { it / 4 },
        exit = fadeOut() + slideOutVertically { it / 4 },
        modifier = modifier
    ) {
        val pcMatches = remember(query) {
            PcAppType.entries.filter {
                query.isBlank() || it.defaultTitle.contains(query, ignoreCase = true)
            }
        }
        val androidMatches = remember(query, installedApps) {
            if (query.isBlank()) installedApps.take(6)
            else installedApps.filter { it.label.contains(query, ignoreCase = true) }.take(12)
        }

        Column(
            modifier = Modifier
                .width(500.dp)
                .height(420.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A2422).copy(alpha = 0.96f),
                            FontaineNavy.copy(alpha = 0.96f),
                            Color(0xFF280B15).copy(alpha = 0.94f)
                        )
                    )
                )
                .border(
                    width = 1.3.dp,
                    brush = Brush.linearGradient(
                        listOf(ChristmasColors.SnowWhite.copy(alpha = 0.65f), ChristmasColors.StarGold.copy(alpha = 0.72f), ChristmasColors.SantaCrimson.copy(alpha = 0.65f))
                    ),
                    shape = RoundedCornerShape(16.dp)
                )
                .clickable(enabled = false, onClick = {})
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(AbyssalMidnight.copy(alpha = 0.82f))
                    .border(1.dp, ChristmasColors.StarGold.copy(alpha = 0.65f), RoundedCornerShape(20.dp))
                    .padding(horizontal = 14.dp)
            ) {
                Icon(Icons.Rounded.Search, contentDescription = null, tint = ChristmasColors.StarGold, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = TextPrimary),
                    cursorBrush = SolidColor(HydroCyan),
                    modifier = Modifier.weight(1f),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text("Type to search PC tools, settings, or Android apps...", color = TextMuted, style = MaterialTheme.typography.bodyMedium)
                        }
                        inner()
                    }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                if (pcMatches.isNotEmpty()) {
                    item {
                        Text("PC System Apps", style = MaterialTheme.typography.labelMedium, color = HydroCyan, modifier = Modifier.padding(vertical = 4.dp))
                    }
                    items(pcMatches) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onOpenPcApp(app, null) }
                                .padding(8.dp)
                        ) {
                            PcAppIconBadge(appType = app, size = 28.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(app.defaultTitle, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                    }
                }
                if (androidMatches.isNotEmpty()) {
                    item {
                        Text("Installed Android Apps", style = MaterialTheme.typography.labelMedium, color = RoyalGold, modifier = Modifier.padding(vertical = 4.dp))
                    }
                    items(androidMatches) { app ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onLaunchAndroidApp(app.packageName) }
                                .padding(8.dp)
                        ) {
                            AndroidAppIconImage(drawable = app.icon, label = app.label, size = 28.dp)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(app.label, style = MaterialTheme.typography.bodyLarge, color = TextPrimary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LockScreenOverlay(
    visible: Boolean,
    telemetry: SystemTelemetry,
    userName: String,
    onUnlock: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xEB041016),
                            Color(0xF00B2226),
                            Color(0xF5041016)
                        )
                    )
                )
                .clickable(onClick = onUnlock)
        ) {
            ChristmasSnowfallOverlay(densityMultiplier = 0.8f)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 36.dp)
                ) {
                    Text(
                        text = telemetry.formattedTime,
                        fontSize = 68.sp,
                        fontWeight = FontWeight.Bold,
                        color = PneumaIce
                    )
                    Text(
                        text = "Merry Christmas • ${telemetry.formattedDayOfWeek}, ${telemetry.formattedDate}",
                        style = MaterialTheme.typography.titleLarge,
                        color = ChristmasColors.StarGold
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 24.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(ChristmasColors.SantaCrimson, ChristmasColors.PineGreen)))
                            .border(2.dp, ChristmasColors.StarGold, CircleShape)
                    ) {
                        Text(
                            text = userName.take(1).uppercase(),
                            style = MaterialTheme.typography.headlineMedium,
                            color = Color.White
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(userName, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Tap anywhere to Sign In to EverLuna Christmas Launcher",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PneumaIce.copy(alpha = 0.85f)
                    )
                }
            }
        }
    }
}
