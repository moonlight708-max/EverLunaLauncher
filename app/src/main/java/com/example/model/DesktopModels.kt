package com.example.model

import android.graphics.drawable.Drawable

enum class PcAppType(val defaultTitle: String) {
    THIS_PC("This PC"),
    SETTINGS("Settings"),
    PHOTOS("Hydro Photos"),
    MEDIA_PLAYER("Media Player"),
    MUSIC_PLAYER("Hydro Music"),
    NOTEPAD("Notepad"),
    TERMINAL("HydroShell"),
    CALCULATOR("Calculator"),
    BROWSER("Chrome"),
    PAINT("Hydro Paint"),
    TASK_MANAGER("Task Manager"),
    RECYCLE_BIN("Recycle Bin")
}

enum class VirtualDesktopId(val label: String) {
    DESKTOP_1("Desktop 1"),
    DESKTOP_2("Desktop 2")
}

data class PcWindow(
    val id: String,
    val appType: PcAppType,
    val title: String,
    val desktopId: VirtualDesktopId = VirtualDesktopId.DESKTOP_1,
    val xDp: Float = 90f,
    val yDp: Float = 36f,
    val widthDp: Float = 720f,
    val heightDp: Float = 430f,
    val isMinimized: Boolean = false,
    val isMaximized: Boolean = false,
    val zIndex: Int = 1,
    val payloadPath: String? = null,
    val payloadTitle: String? = null
)

data class DesktopShortcut(
    val id: String,
    val label: String,
    val appType: PcAppType? = null,
    val androidPackageName: String? = null,
    val col: Int = 0,
    val row: Int = 0
)

data class InstalledApp(
    val packageName: String,
    val label: String,
    val icon: Drawable?
)

enum class MimeCategory {
    FOLDER,
    IMAGE,
    VIDEO,
    AUDIO,
    TEXT,
    APK,
    ARCHIVE,
    OTHER
}

data class DeviceFileItem(
    val name: String,
    val path: String,
    val isDirectory: Boolean,
    val sizeBytes: Long,
    val lastModified: Long,
    val mimeCategory: MimeCategory,
    val childCount: Int = 0
)

data class StorageVolumeInfo(
    val name: String,
    val driveLetter: String,
    val rootPath: String,
    val totalBytes: Long,
    val freeBytes: Long
) {
    val usedBytes: Long get() = (totalBytes - freeBytes).coerceAtLeast(0L)
    val usedFraction: Float
        get() = if (totalBytes > 0L) (usedBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
}

enum class WallpaperTheme(val title: String, val subtitle: String) {
    OPERA_EPICLESE("Opera Epiclese", "Midnight Hydro Rose & Gold Crest"),
    PNEUMA_AZURE("Pneuma Azure", "Luminous Fontaine Daylight Waters"),
    OUSIA_ABYSS("Ousia Abyss", "Deep Violet-Blue Hydro Ripple"),
    SALON_SOLITAIRE("Salon Solitaire", "Royal Velvet Sapphire & Bubbles"),
    CUSTOM_IMAGE("Custom Image", "Selected from Phone Gallery"),
    CUSTOM_VIDEO("Live Video", "Looping Video Wallpaper")
}

enum class OrientationMode(val label: String) {
    LANDSCAPE_PC("PC Landscape"),
    AUTO_ROTATE("Auto-Rotate"),
    PORTRAIT("Portrait")
}

enum class ResolutionPreset(val label: String, val scale: Float) {
    ULTRA_4K("Ultra 4K PC (55%)", 0.55f),
    FHD_1080P("1080p PC (68%)", 0.68f),
    HD_LAPTOP("HD Laptop (85%)", 0.85f),
    NATIVE("Native (100%)", 1.00f)
}

enum class TaskbarAlignment(val label: String) {
    CENTER("Center (Win 11)"),
    LEFT("Left (Classic)")
}

enum class SettingsTab(val title: String) {
    DISPLAY("Display"),
    PERSONALIZATION("Personalization"),
    MOUSE("Mouse & Trackpad"),
    APPS("Apps"),
    SYSTEM("About PC")
}

enum class CursorShape {
    ARROW,
    HAND,
    TEXT,
    MOVE,
    RESIZE
}

enum class FileSortField(val label: String) {
    NAME("Name"),
    DATE("Date modified"),
    SIZE("Size"),
    TYPE("Type")
}

data class RecycleBinEntry(
    val id: String,
    val originalPath: String,
    val stagedPath: String,
    val name: String,
    val isDirectory: Boolean,
    val deletedAt: Long,
    val sizeBytes: Long
)

data class SystemTelemetry(
    val batteryPercent: Int = 100,
    val isCharging: Boolean = false,
    val isWifiConnected: Boolean = true,
    val wifiName: String = "Fontaine-5G",
    val totalRamMb: Long = 0L,
    val availableRamMb: Long = 0L,
    val deviceModel: String = "",
    val androidVersion: String = "",
    val cpuCores: Int = 8,
    val formattedTime: String = "12:00",
    val formattedDate: String = "12/10/2026",
    val formattedDayOfWeek: String = "Thursday"
)

data class ClipboardFileOp(
    val paths: List<String>,
    val isCut: Boolean
)

data class AudioTrack(
    val path: String,
    val title: String,
    val artist: String = "Unknown Artist",
    val durationMs: Long = 0L,
    val sizeBytes: Long = 0L
)

enum class MusicRepeatMode(val label: String) {
    OFF("Repeat Off"),
    ALL("Repeat All"),
    ONE("Repeat One")
}

data class MusicPlaybackState(
    val libraryTracks: List<AudioTrack> = emptyList(),
    val queue: List<AudioTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffle: Boolean = false,
    val repeatMode: MusicRepeatMode = MusicRepeatMode.ALL,
    val volume: Float = 0.85f,
    val isActiveSession: Boolean = false
) {
    val currentTrack: AudioTrack?
        get() = queue.getOrNull(currentIndex)
}

data class AudioBeatFrame(
    val bass: Float = 0f,
    val mid: Float = 0f,
    val treble: Float = 0f,
    val overall: Float = 0f,
    val beatHit: Float = 0f
)

data class AudioBeatTimeline(
    val trackPath: String = "",
    val frameIntervalMs: Int = 25,
    val frames: List<AudioBeatFrame> = emptyList()
) {
    fun sampleAt(positionMs: Long): AudioBeatFrame {
        if (frames.isEmpty() || positionMs < 0L) return AudioBeatFrame()
        val exact = positionMs.toFloat() / frameIntervalMs.toFloat()
        val idx0 = exact.toInt().coerceIn(0, frames.lastIndex)
        val idx1 = (idx0 + 1).coerceAtMost(frames.lastIndex)
        val frac = (exact - idx0).coerceIn(0f, 1f)
        val f0 = frames[idx0]
        val f1 = frames[idx1]
        val prevIdx = (idx0 - 1).coerceAtLeast(0)
        val peakHit = maxOf(
            f0.beatHit + (f1.beatHit - f0.beatHit) * frac,
            frames[prevIdx].beatHit * 0.72f
        )
        return AudioBeatFrame(
            bass = f0.bass + (f1.bass - f0.bass) * frac,
            mid = f0.mid + (f1.mid - f0.mid) * frac,
            treble = f0.treble + (f1.treble - f0.treble) * frac,
            overall = f0.overall + (f1.overall - f0.overall) * frac,
            beatHit = peakHit.coerceIn(0f, 1f)
        )
    }
}
