package com.example.ui.apps

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DesktopWindows
import androidx.compose.material.icons.rounded.DisplaySettings
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Launch
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LauncherSettingsState
import com.example.data.SystemRepository
import com.example.model.InstalledApp
import com.example.model.OrientationMode
import com.example.model.ResolutionPreset
import com.example.model.SettingsTab
import com.example.model.StorageVolumeInfo
import com.example.model.SystemTelemetry
import com.example.model.TaskbarAlignment
import com.example.model.WallpaperTheme
import com.example.ui.components.AndroidAppIconImage
import com.example.ui.components.ChristmasColors
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import kotlin.math.abs

@Composable
fun SettingsApp(
    initialTab: SettingsTab,
    settings: LauncherSettingsState,
    installedApps: List<InstalledApp>,
    telemetry: SystemTelemetry,
    storageVolumes: List<StorageVolumeInfo>,
    repository: SystemRepository,
    onSetVirtualScale: (Float) -> Unit,
    onSetImmersiveFullscreen: (Boolean) -> Unit,
    onSetOrientationMode: (OrientationMode) -> Unit,
    onSetWallpaperTheme: (WallpaperTheme, String?) -> Unit,
    onSetTaskbarAlignment: (TaskbarAlignment) -> Unit,
    onSetGlassOpacity: (Float) -> Unit,
    onSetUserName: (String) -> Unit,
    onLaunchAndroidApp: (String) -> Unit,
    onTogglePinApp: (String) -> Unit,
    onToggleDesktopApp: (String) -> Unit,
    onOpenAppInfo: (String) -> Unit,
    onUninstallApp: (String) -> Unit,
    onSetTrackpadEnabled: (Boolean) -> Unit,
    onSetCursorVisible: (Boolean) -> Unit,
    onSetTrackpadSize: (Float, Float) -> Unit,
    onSetCursorSensitivity: (Float) -> Unit,
    onPickWallpaperUri: (Uri, Boolean) -> Unit,
    onSetMuteVideoWallpaper: (Boolean) -> Unit,
    onSetCursorAnimationEnabled: (Boolean) -> Unit,
    onSetCursorSoundEnabled: (Boolean) -> Unit,
    onSetShowDesktopWidget: (Boolean) -> Unit
) {
    var activeTab by remember(initialTab) { mutableStateOf(initialTab) }
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            uri?.let { onPickWallpaperUri(it, false) }
        }
    )
    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
        onResult = { uri: Uri? ->
            uri?.let { onPickWallpaperUri(it, true) }
        }
    )

    Row(modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.6f))) {
        // Left Christmas Navigation Rail
        Column(
            verticalArrangement = Arrangement.spacedBy(7.dp),
            modifier = Modifier
                .width(190.dp)
                .fillMaxHeight()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xFF0A2422).copy(alpha = 0.88f),
                            FontaineNavy.copy(alpha = 0.86f),
                            Color(0xFF280B15).copy(alpha = 0.84f)
                        )
                    )
                )
                .border(1.dp, ChristmasColors.StarGold.copy(alpha = 0.35f))
                .padding(12.dp)
        ) {
            Text(
                "Xmas Settings",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = ChristmasColors.StarGold,
                modifier = Modifier.padding(bottom = 4.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(ChristmasColors.SantaCrimson, ChristmasColors.StarGold, ChristmasColors.FrostIce)
                        )
                    )
            )
            Spacer(modifier = Modifier.height(2.dp))
            SettingsTabItem(Icons.Rounded.DisplaySettings, SettingsTab.DISPLAY, activeTab == SettingsTab.DISPLAY) {
                activeTab = SettingsTab.DISPLAY
            }
            SettingsTabItem(Icons.Rounded.Palette, SettingsTab.PERSONALIZATION, activeTab == SettingsTab.PERSONALIZATION) {
                activeTab = SettingsTab.PERSONALIZATION
            }
            SettingsTabItem(Icons.Rounded.Mouse, SettingsTab.MOUSE, activeTab == SettingsTab.MOUSE) {
                activeTab = SettingsTab.MOUSE
            }
            SettingsTabItem(Icons.Rounded.Apps, SettingsTab.APPS, activeTab == SettingsTab.APPS) {
                activeTab = SettingsTab.APPS
            }
            SettingsTabItem(Icons.Rounded.Info, SettingsTab.SYSTEM, activeTab == SettingsTab.SYSTEM) {
                activeTab = SettingsTab.SYSTEM
            }
        }

        // Right Content Pane
        LazyColumn(
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.weight(1f).fillMaxHeight()
        ) {
            when (activeTab) {
                SettingsTab.DISPLAY -> {
                    item {
                        Text("Display & Virtual Monitor", style = MaterialTheme.typography.headlineMedium, color = PneumaIce)
                    }
                    item {
                        PcVirtualResolutionScaleCard(
                            currentScale = settings.virtualScale,
                            onScaleChange = onSetVirtualScale
                        )
                    }
                    item {
                        SettingsSectionCard(
                            title = "Immersive Fullscreen Mode",
                            subtitle = "Hide Android's 3-button navigation bar, gesture pill, and status bar for a pure PC screen."
                        ) {
                            Switch(
                                checked = settings.immersiveFullscreen,
                                onCheckedChange = onSetImmersiveFullscreen,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = HydroCyan
                                )
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(
                            title = "Screen Orientation",
                            subtitle = "EverLuna Launcher runs exclusively in horizontal PC Landscape mode."
                        ) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(HydroCyan.copy(alpha = 0.2f))
                                    .border(1.dp, HydroCyan, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text("Landscape Locked", style = MaterialTheme.typography.labelMedium, color = HydroCyan)
                            }
                        }
                    }
                }

                SettingsTab.PERSONALIZATION -> {
                    item {
                        Text("Personalization & Christmas Theme", style = MaterialTheme.typography.headlineMedium, color = PneumaIce)
                    }
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HydroGlassDark.copy(alpha = 0.72f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Christmas Desktop Wallpaper", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = {
                                            photoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = HydroCyan)
                                    ) {
                                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pick Photo")
                                    }
                                    Button(
                                        onClick = {
                                            videoPickerLauncher.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                                            )
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = HydroCyan.copy(alpha = 0.2f), contentColor = HydroCyan)
                                    ) {
                                        Icon(Icons.Rounded.VideoLibrary, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Pick Video")
                                    }
                                }
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                WallpaperTheme.entries
                                    .filter { it != WallpaperTheme.CUSTOM_IMAGE && (it != WallpaperTheme.CUSTOM_VIDEO || settings.customVideoWallpaperUri != null) }
                                    .forEach { theme ->
                                        val selected = settings.wallpaperTheme == theme
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(if (selected) HydroCyan.copy(alpha = 0.16f) else HydroSurfaceElevated.copy(alpha = 0.6f))
                                                .border(1.dp, if (selected) HydroCyan else HydroCardBorder, RoundedCornerShape(10.dp))
                                                .clickable {
                                                    val uri = if (theme == WallpaperTheme.CUSTOM_VIDEO) settings.customVideoWallpaperUri else null
                                                    onSetWallpaperTheme(theme, uri)
                                                }
                                                .padding(12.dp)
                                        ) {
                                            Column {
                                                Text(theme.title, style = MaterialTheme.typography.titleMedium, color = if (selected) HydroCyan else TextPrimary)
                                                Text(theme.subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                            }
                                            if (selected) {
                                                Text("Active", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                                            }
                                        }
                                    }
                            }
                        }
                    }

                    item {
                        SettingsSectionCard(
                            title = "Mute Video Wallpaper",
                            subtitle = "Silence audio from looping live video wallpapers while keeping the desktop calm."
                        ) {
                            Switch(
                                checked = settings.muteVideoWallpaper,
                                onCheckedChange = onSetMuteVideoWallpaper,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = HydroCyan
                                )
                            )
                        }
                    }

                    item {
                        SettingsSectionCard(
                            title = "Desktop Info Widget",
                            subtitle = "Show floating Fontaine time, RAM, battery, and scale telemetry card on the desktop."
                        ) {
                            Switch(
                                checked = settings.showDesktopWidget,
                                onCheckedChange = onSetShowDesktopWidget,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = HydroCyan
                                )
                            )
                        }
                    }

                    item {
                        SettingsSectionCard(
                            title = "Taskbar Alignment",
                            subtitle = "Align Taskbar apps in the center (Windows 11) or left."
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TaskbarAlignment.entries.forEach { align ->
                                    val selected = settings.taskbarAlignment == align
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) HydroCyan.copy(alpha = 0.2f) else HydroSurfaceElevated)
                                            .border(1.dp, if (selected) HydroCyan else HydroCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { onSetTaskbarAlignment(align) }
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    ) {
                                        Text(align.label, style = MaterialTheme.typography.labelMedium, color = if (selected) HydroCyan else TextPrimary)
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HydroGlassDark.copy(alpha = 0.72f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Window Acrylic Glass Opacity", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("${(settings.glassOpacity * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, color = HydroCyan)
                            }
                            Slider(
                                value = settings.glassOpacity,
                                onValueChange = onSetGlassOpacity,
                                valueRange = 0.65f..0.96f,
                                colors = SliderDefaults.colors(thumbColor = HydroCyan, activeTrackColor = HydroCyan)
                            )
                        }
                    }

                    item {
                        var nameDraft by remember(settings.userName) { mutableStateOf(settings.userName) }
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HydroGlassDark.copy(alpha = 0.72f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Text("PC Account Name", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = nameDraft,
                                    onValueChange = { nameDraft = it },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                Button(
                                    onClick = { onSetUserName(nameDraft) },
                                    colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight)
                                ) {
                                    Text("Save")
                                }
                            }
                        }
                    }
                }

                SettingsTab.APPS -> {
                    item {
                        Text("Installed Android Apps (${installedApps.size})", style = MaterialTheme.typography.headlineMedium, color = PneumaIce)
                    }
                    items(installedApps, key = { it.packageName }) { app ->
                        val pinned = app.packageName in settings.pinnedAndroidPackages
                        val onDesktop = app.packageName in settings.desktopAndroidPackages
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(HydroGlassDark.copy(alpha = 0.7f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            AndroidAppIconImage(drawable = app.icon, label = app.label, size = 34.dp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(app.packageName, style = MaterialTheme.typography.labelSmall, color = TextMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            IconButton(onClick = { onLaunchAndroidApp(app.packageName) }) {
                                Icon(Icons.Rounded.Launch, contentDescription = "Open", tint = HydroCyan)
                            }
                            IconButton(onClick = { onTogglePinApp(app.packageName) }) {
                                Icon(Icons.Rounded.PushPin, contentDescription = "Pin to Taskbar", tint = if (pinned) HydroCyan else TextMuted)
                            }
                            IconButton(onClick = { onToggleDesktopApp(app.packageName) }) {
                                Icon(Icons.Rounded.DesktopWindows, contentDescription = "Desktop Shortcut", tint = if (onDesktop) RoyalGold else TextMuted)
                            }
                            IconButton(onClick = { onOpenAppInfo(app.packageName) }) {
                                Icon(Icons.Rounded.Info, contentDescription = "Info", tint = TextSecondary)
                            }
                            IconButton(onClick = { onUninstallApp(app.packageName) }) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Uninstall", tint = WindowCloseRed)
                            }
                        }
                    }
                }

                SettingsTab.MOUSE -> {
                    item {
                        Text("PC Mouse Cursor & Virtual Trackpad", style = MaterialTheme.typography.headlineMedium, color = PneumaIce)
                    }
                    item {
                        SettingsSectionCard(
                            title = "Virtual Trackpad",
                            subtitle = "Show floating resizable Christmas Frost & Holly touchpad with snow summon/dismiss effects, drag lock, and scroll bar."
                        ) {
                            Switch(
                                checked = settings.isTrackpadEnabled,
                                onCheckedChange = onSetTrackpadEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = HydroCyan
                                )
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(
                            title = "PC Mouse Cursor",
                            subtitle = "Christmas pointer changes shape automatically over buttons, links, text fields, and window edges."
                        ) {
                            Switch(
                                checked = settings.isCursorVisible,
                                onCheckedChange = onSetCursorVisible,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = HydroCyan
                                )
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(
                            title = "Christmas Frost Aura & Falling Snow FX",
                            subtitle = "Wrap the cursor in a swirling snowflake & holly aura with frost-ribbon trails and winter summon/dismiss animations."
                        ) {
                            Switch(
                                checked = settings.cursorAnimationEnabled,
                                onCheckedChange = onSetCursorAnimationEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = RoyalGold
                                )
                            )
                        }
                    }
                    item {
                        SettingsSectionCard(
                            title = "Jingle Bell Click & Toggle Audio",
                            subtitle = "Play festive sleigh jingle bells and music-box chimes on clicks and when summoning or dismissing the trackpad."
                        ) {
                            Switch(
                                checked = settings.cursorSoundEnabled,
                                onCheckedChange = onSetCursorSoundEnabled,
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = AbyssalMidnight,
                                    checkedTrackColor = HydroCyan
                                )
                            )
                        }
                    }
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HydroGlassDark.copy(alpha = 0.72f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                                .padding(14.dp)
                        ) {
                            Text("Trackpad Dimensions", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(
                                    "Compact" to (200f to 145f),
                                    "Standard" to (268f to 182f),
                                    "Wide" to (350f to 235f)
                                ).forEach { (label, dims) ->
                                    val selected = abs(settings.trackpadWidthDp - dims.first) < 16f
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (selected) HydroCyan.copy(alpha = 0.2f) else HydroSurfaceElevated)
                                            .border(1.dp, if (selected) HydroCyan else HydroCardBorder, RoundedCornerShape(8.dp))
                                            .clickable { onSetTrackpadSize(dims.first, dims.second) }
                                            .padding(horizontal = 12.dp, vertical = 7.dp)
                                    ) {
                                        Text("$label (${dims.first.toInt()}×${dims.second.toInt()})", style = MaterialTheme.typography.labelMedium, color = if (selected) HydroCyan else TextPrimary)
                                    }
                                }
                            }
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Trackpad Width", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("${settings.trackpadWidthDp.toInt()} dp", style = MaterialTheme.typography.labelMedium, color = HydroCyan)
                            }
                            Slider(
                                value = settings.trackpadWidthDp,
                                onValueChange = { onSetTrackpadSize(it, settings.trackpadHeightDp) },
                                valueRange = 180f..460f,
                                colors = SliderDefaults.colors(thumbColor = HydroCyan, activeTrackColor = HydroCyan)
                            )
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Trackpad Height", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("${settings.trackpadHeightDp.toInt()} dp", style = MaterialTheme.typography.labelMedium, color = HydroCyan)
                            }
                            Slider(
                                value = settings.trackpadHeightDp,
                                onValueChange = { onSetTrackpadSize(settings.trackpadWidthDp, it) },
                                valueRange = 135f..340f,
                                colors = SliderDefaults.colors(thumbColor = HydroCyan, activeTrackColor = HydroCyan)
                            )
                            Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                Text("Pointer Speed", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                Text("${String.format("%.2f", settings.cursorSensitivity)}x", style = MaterialTheme.typography.labelMedium, color = RoyalGold)
                            }
                            Slider(
                                value = settings.cursorSensitivity,
                                onValueChange = onSetCursorSensitivity,
                                valueRange = 0.75f..3.2f,
                                colors = SliderDefaults.colors(thumbColor = RoyalGold, activeTrackColor = RoyalGold)
                            )
                        }
                    }
                }

                SettingsTab.SYSTEM -> {
                    item {
                        Text("About EverLuna Launcher", style = MaterialTheme.typography.headlineMedium, color = PneumaIce)
                    }
                    item {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(HydroGlassDark.copy(alpha = 0.8f))
                                .border(1.dp, HydroCyan.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(16.dp)
                        ) {
                            Text("Device Specifications", style = MaterialTheme.typography.titleLarge, color = HydroCyan)
                            SpecRow("Device Name", telemetry.deviceModel)
                            SpecRow("OS Kernel", telemetry.androidVersion)
                            SpecRow("Processor Cores", "${telemetry.cpuCores} Logical Cores")
                            SpecRow("Installed RAM", "${telemetry.totalRamMb} MB (${telemetry.availableRamMb} MB available)")
                            SpecRow("Battery", "${telemetry.batteryPercent}% (${if (telemetry.isCharging) "Charging" else "Discharging"})")
                            storageVolumes.forEach { vol ->
                                SpecRow(
                                    "${vol.name} (${vol.driveLetter})",
                                    "${repository.formatBytes(vol.freeBytes)} free / ${repository.formatBytes(vol.totalBytes)}"
                                )
                            }
                            SpecRow("Edition", "EverLuna Launcher — Christmas Winter Edition (v1.0)")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PcVirtualResolutionScaleCard(
    currentScale: Float,
    onScaleChange: (Float) -> Unit,
    modifier: Modifier = Modifier
) {
    val minScale = 0.45f
    val maxScale = 1.00f
    var trackWidthPx by remember { mutableFloatStateOf(1f) }
    val pct = (currentScale * 100).toInt()
    val fraction = ((currentScale - minScale) / (maxScale - minScale)).coerceIn(0f, 1f)

    Column(
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0A1424))
            .border(1.dp, Color(0xFF1E3758), RoundedCornerShape(14.dp))
            .padding(18.dp)
    ) {
        Row(
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PC Virtual Resolution Scale",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Lower scale expands virtual desktop width and shrinks UI elements to look like a real wide PC monitor.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "$pct%",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = HydroCyan,
                modifier = Modifier.testTag("resolution_scale_percent")
            )
        }

        // Custom Cyan Capsule Slider matching the screenshot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp)
                .onSizeChanged { trackWidthPx = it.width.toFloat().coerceAtLeast(1f) }
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val f = (offset.x / trackWidthPx).coerceIn(0f, 1f)
                        val newScale = minScale + f * (maxScale - minScale)
                        onScaleChange((newScale * 100).toInt() / 100f)
                    }
                }
                .pointerInput(Unit) {
                    detectHorizontalDragGestures { change, _ ->
                        change.consume()
                        val f = (change.position.x / trackWidthPx).coerceIn(0f, 1f)
                        val newScale = minScale + f * (maxScale - minScale)
                        onScaleChange((newScale * 100).toInt() / 100f)
                    }
                }
                .testTag("resolution_scale_slider")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val trackH = 18.dp.toPx()
                val cy = size.height / 2f
                val top = cy - trackH / 2f
                val thumbX = (size.width * fraction).coerceIn(8.dp.toPx(), size.width - 8.dp.toPx())
                val gap = 7.dp.toPx()

                // Right inactive track
                val rightStart = (thumbX + gap).coerceAtMost(size.width)
                if (size.width - rightStart > 4f) {
                    drawRoundRect(
                        color = Color(0xFF393949),
                        topLeft = Offset(rightStart, top),
                        size = Size(size.width - rightStart, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }

                // Small end dot on the right
                drawCircle(
                    color = HydroCyan.copy(alpha = 0.85f),
                    radius = 2.5.dp.toPx(),
                    center = Offset(size.width - 9.dp.toPx(), cy)
                )

                // Left active cyan capsule
                val leftWidth = (thumbX - gap).coerceAtLeast(0f)
                if (leftWidth > 4f) {
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            listOf(Color(0xFF0EA5E9), Color(0xFF18C8FF), Color(0xFF38BDF8))
                        ),
                        topLeft = Offset(0f, top),
                        size = Size(leftWidth, trackH),
                        cornerRadius = CornerRadius(trackH / 2f, trackH / 2f)
                    )
                }

                // Vertical glowing cyan pill thumb
                val pillW = 4.dp.toPx()
                val pillH = 34.dp.toPx()
                drawRoundRect(
                    color = HydroCyan,
                    topLeft = Offset(thumbX - pillW / 2f, cy - pillH / 2f),
                    size = Size(pillW, pillH),
                    cornerRadius = CornerRadius(pillW / 2f, pillW / 2f)
                )
            }
        }

        // 4 Preset Chips matching the screenshot
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ResolutionPreset.entries.forEach { preset ->
                val isSelected = abs(currentScale - preset.scale) < 0.015f
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            if (isSelected) {
                                Brush.horizontalGradient(
                                    listOf(ChristmasColors.SantaCrimson.copy(alpha = 0.28f), ChristmasColors.PineGreen.copy(alpha = 0.28f))
                                )
                            } else {
                                SolidColor(Color(0xFF0E2326))
                            }
                        )
                        .border(
                            width = if (isSelected) 1.4.dp else 1.dp,
                            color = if (isSelected) ChristmasColors.StarGold else HydroCardBorder.copy(alpha = 0.65f),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .clickable { onScaleChange(preset.scale) }
                        .padding(horizontal = 14.dp, vertical = 9.dp)
                        .testTag("resolution_preset_${(preset.scale * 100).toInt()}")
                ) {
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (isSelected) ChristmasColors.StarGold else TextPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsTabItem(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tab: SettingsTab,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (selected) {
                    Brush.horizontalGradient(
                        listOf(
                            ChristmasColors.SantaCrimson.copy(alpha = 0.34f),
                            ChristmasColors.PineGreen.copy(alpha = 0.32f)
                        )
                    )
                } else {
                    SolidColor(Color.White.copy(alpha = 0.03f))
                }
            )
            .border(
                width = if (selected) 1.1.dp else 0.7.dp,
                brush = if (selected) {
                    Brush.horizontalGradient(
                        listOf(ChristmasColors.SantaCrimson, ChristmasColors.StarGold, ChristmasColors.FrostIce)
                    )
                } else {
                    SolidColor(Color.White.copy(alpha = 0.08f))
                },
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        if (selected) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(16.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(ChristmasColors.StarGold)
            )
            Spacer(modifier = Modifier.width(7.dp))
        }
        Icon(
            icon,
            contentDescription = null,
            tint = if (selected) ChristmasColors.StarGold else ChristmasColors.FrostIce.copy(alpha = 0.78f),
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(9.dp))
        Text(
            tab.title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = if (selected) ChristmasColors.SnowWhite else TextPrimary
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    subtitle: String,
    trailing: @Composable () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                Brush.horizontalGradient(
                    listOf(
                        ChristmasColors.PineVelvet.copy(alpha = 0.78f),
                        Color(0xFF1A1420).copy(alpha = 0.74f)
                    )
                )
            )
            .border(1.dp, ChristmasColors.StarGold.copy(alpha = 0.32f), RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        }
        trailing()
    }
}

@Composable
private fun SpecRow(label: String, value: String) {
    Row(
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, fontWeight = FontWeight.Medium)
    }
}
