package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.OrientationMode
import com.example.model.TaskbarAlignment
import com.example.model.WallpaperTheme
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.launcherDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "everluna_launcher_prefs"
)

data class LauncherSettingsState(
    val virtualScale: Float = 0.55f,
    val wallpaperTheme: WallpaperTheme = WallpaperTheme.OPERA_EPICLESE,
    val customWallpaperUri: String? = null,
    val customVideoWallpaperUri: String? = null,
    val muteVideoWallpaper: Boolean = true,
    val immersiveFullscreen: Boolean = true,
    val orientationMode: OrientationMode = OrientationMode.LANDSCAPE_PC,
    val taskbarAlignment: TaskbarAlignment = TaskbarAlignment.CENTER,
    val glassOpacity: Float = 0.84f,
    val userName: String = "Furina de Fontaine",
    val pinnedAndroidPackages: Set<String> = emptySet(),
    val desktopAndroidPackages: Set<String> = emptySet(),
    val isTrackpadEnabled: Boolean = true,
    val isCursorVisible: Boolean = true,
    val cursorForm: Int = 1,
    val isCursorFormTwo: Boolean = false,
    val cursorAnimationEnabled: Boolean = true,
    val cursorSoundEnabled: Boolean = true,
    val showDesktopWidget: Boolean = true,
    val trackpadWidthDp: Float = 268f,
    val trackpadHeightDp: Float = 182f,
    val cursorSensitivity: Float = 1.65f,
    val removedAudioPaths: Set<String> = emptySet()
)

class LauncherPreferences(private val context: Context) {

    private object Keys {
        val VIRTUAL_SCALE = floatPreferencesKey("virtual_scale")
        val WALLPAPER_THEME = stringPreferencesKey("wallpaper_theme")
        val CUSTOM_WALLPAPER_URI = stringPreferencesKey("custom_wallpaper_uri")
        val CUSTOM_VIDEO_URI = stringPreferencesKey("custom_video_wallpaper_uri")
        val MUTE_VIDEO_WALLPAPER = booleanPreferencesKey("mute_video_wallpaper")
        val IMMERSIVE_FULLSCREEN = booleanPreferencesKey("immersive_fullscreen")
        val ORIENTATION_MODE = stringPreferencesKey("orientation_mode")
        val TASKBAR_ALIGNMENT = stringPreferencesKey("taskbar_alignment")
        val GLASS_OPACITY = floatPreferencesKey("glass_opacity")
        val USER_NAME = stringPreferencesKey("user_name")
        val PINNED_PACKAGES = stringSetPreferencesKey("pinned_packages")
        val DESKTOP_PACKAGES = stringSetPreferencesKey("desktop_packages")
        val TRACKPAD_ENABLED = booleanPreferencesKey("trackpad_enabled")
        val CURSOR_VISIBLE = booleanPreferencesKey("cursor_visible")
        val CURSOR_FORM = intPreferencesKey("cursor_form")
        val CURSOR_FORM_TWO = booleanPreferencesKey("cursor_form_two")
        val CURSOR_ANIMATION = booleanPreferencesKey("cursor_animation_enabled")
        val CURSOR_SOUND_ENABLED = booleanPreferencesKey("cursor_sound_enabled")
        val SHOW_DESKTOP_WIDGET = booleanPreferencesKey("show_desktop_widget")
        val TRACKPAD_WIDTH_DP = floatPreferencesKey("trackpad_width_dp")
        val TRACKPAD_HEIGHT_DP = floatPreferencesKey("trackpad_height_dp")
        val CURSOR_SENSITIVITY = floatPreferencesKey("cursor_sensitivity")
        val REMOVED_AUDIO_PATHS = stringSetPreferencesKey("removed_audio_paths")
    }

    val settingsFlow: Flow<LauncherSettingsState> = context.launcherDataStore.data.map { prefs ->
        val wallpaper = prefs[Keys.WALLPAPER_THEME]?.let { name ->
            WallpaperTheme.entries.firstOrNull { it.name == name }
        } ?: WallpaperTheme.OPERA_EPICLESE

        val orientation = prefs[Keys.ORIENTATION_MODE]?.let { name ->
            OrientationMode.entries.firstOrNull { it.name == name }
        } ?: OrientationMode.LANDSCAPE_PC

        val alignment = prefs[Keys.TASKBAR_ALIGNMENT]?.let { name ->
            TaskbarAlignment.entries.firstOrNull { it.name == name }
        } ?: TaskbarAlignment.CENTER

        val legacyFormTwo = prefs[Keys.CURSOR_FORM_TWO] ?: false
        val resolvedCursorForm = (prefs[Keys.CURSOR_FORM] ?: if (legacyFormTwo) 2 else 1).coerceIn(1, 3)

        LauncherSettingsState(
            virtualScale = (prefs[Keys.VIRTUAL_SCALE] ?: 0.55f).coerceIn(0.45f, 1.0f),
            wallpaperTheme = wallpaper,
            customWallpaperUri = prefs[Keys.CUSTOM_WALLPAPER_URI],
            customVideoWallpaperUri = prefs[Keys.CUSTOM_VIDEO_URI],
            muteVideoWallpaper = prefs[Keys.MUTE_VIDEO_WALLPAPER] ?: true,
            immersiveFullscreen = prefs[Keys.IMMERSIVE_FULLSCREEN] ?: true,
            orientationMode = OrientationMode.LANDSCAPE_PC,
            taskbarAlignment = alignment,
            glassOpacity = (prefs[Keys.GLASS_OPACITY] ?: 0.84f).coerceIn(0.55f, 0.96f),
            userName = prefs[Keys.USER_NAME] ?: "Furina de Fontaine",
            pinnedAndroidPackages = prefs[Keys.PINNED_PACKAGES] ?: emptySet(),
            desktopAndroidPackages = prefs[Keys.DESKTOP_PACKAGES] ?: emptySet(),
            isTrackpadEnabled = prefs[Keys.TRACKPAD_ENABLED] ?: true,
            isCursorVisible = prefs[Keys.CURSOR_VISIBLE] ?: true,
            cursorForm = resolvedCursorForm,
            isCursorFormTwo = resolvedCursorForm == 2,
            cursorAnimationEnabled = prefs[Keys.CURSOR_ANIMATION] ?: true,
            cursorSoundEnabled = prefs[Keys.CURSOR_SOUND_ENABLED] ?: true,
            showDesktopWidget = prefs[Keys.SHOW_DESKTOP_WIDGET] ?: true,
            trackpadWidthDp = (prefs[Keys.TRACKPAD_WIDTH_DP] ?: 268f).coerceIn(160f, 480f),
            trackpadHeightDp = (prefs[Keys.TRACKPAD_HEIGHT_DP] ?: 182f).coerceIn(120f, 350f),
            cursorSensitivity = (prefs[Keys.CURSOR_SENSITIVITY] ?: 1.65f).coerceIn(0.75f, 3.2f),
            removedAudioPaths = prefs[Keys.REMOVED_AUDIO_PATHS] ?: emptySet()
        )
    }

    suspend fun setVirtualScale(scale: Float) {
        context.launcherDataStore.edit { it[Keys.VIRTUAL_SCALE] = scale.coerceIn(0.45f, 1.0f) }
    }

    suspend fun setWallpaperTheme(theme: WallpaperTheme, customUri: String? = null) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.WALLPAPER_THEME] = theme.name
            if (customUri != null) {
                if (theme == WallpaperTheme.CUSTOM_VIDEO) {
                    prefs[Keys.CUSTOM_VIDEO_URI] = customUri
                } else {
                    prefs[Keys.CUSTOM_WALLPAPER_URI] = customUri
                }
            }
        }
    }

    suspend fun setMuteVideoWallpaper(muted: Boolean) {
        context.launcherDataStore.edit { it[Keys.MUTE_VIDEO_WALLPAPER] = muted }
    }

    suspend fun setImmersiveFullscreen(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.IMMERSIVE_FULLSCREEN] = enabled }
    }

    suspend fun setOrientationMode(mode: OrientationMode) {
        context.launcherDataStore.edit { it[Keys.ORIENTATION_MODE] = mode.name }
    }

    suspend fun setTaskbarAlignment(alignment: TaskbarAlignment) {
        context.launcherDataStore.edit { it[Keys.TASKBAR_ALIGNMENT] = alignment.name }
    }

    suspend fun setGlassOpacity(opacity: Float) {
        context.launcherDataStore.edit { it[Keys.GLASS_OPACITY] = opacity.coerceIn(0.55f, 0.96f) }
    }

    suspend fun setUserName(name: String) {
        val clean = name.trim().ifEmpty { "Furina de Fontaine" }
        context.launcherDataStore.edit { it[Keys.USER_NAME] = clean }
    }

    suspend fun togglePinnedPackage(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.PINNED_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.PINNED_PACKAGES] = current
        }
    }

    suspend fun toggleDesktopPackage(packageName: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.DESKTOP_PACKAGES]?.toMutableSet() ?: mutableSetOf()
            if (!current.add(packageName)) current.remove(packageName)
            prefs[Keys.DESKTOP_PACKAGES] = current
        }
    }

    suspend fun setTrackpadEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TRACKPAD_ENABLED] = enabled
            if (enabled) prefs[Keys.CURSOR_VISIBLE] = true
        }
    }

    suspend fun setCursorVisible(visible: Boolean) {
        context.launcherDataStore.edit { it[Keys.CURSOR_VISIBLE] = visible }
    }

    suspend fun setCursorForm(form: Int) {
        val clamped = form.coerceIn(1, 3)
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.CURSOR_FORM] = clamped
            prefs[Keys.CURSOR_FORM_TWO] = (clamped == 2)
        }
    }

    suspend fun setCursorFormTwo(enabled: Boolean) {
        setCursorForm(if (enabled) 2 else 1)
    }

    suspend fun setCursorAnimationEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CURSOR_ANIMATION] = enabled }
    }

    suspend fun setCursorSoundEnabled(enabled: Boolean) {
        context.launcherDataStore.edit { it[Keys.CURSOR_SOUND_ENABLED] = enabled }
    }

    suspend fun setShowDesktopWidget(show: Boolean) {
        context.launcherDataStore.edit { it[Keys.SHOW_DESKTOP_WIDGET] = show }
    }

    suspend fun setTrackpadSize(widthDp: Float, heightDp: Float) {
        context.launcherDataStore.edit { prefs ->
            prefs[Keys.TRACKPAD_WIDTH_DP] = widthDp.coerceIn(160f, 480f)
            prefs[Keys.TRACKPAD_HEIGHT_DP] = heightDp.coerceIn(120f, 350f)
        }
    }

    suspend fun setCursorSensitivity(sensitivity: Float) {
        context.launcherDataStore.edit { it[Keys.CURSOR_SENSITIVITY] = sensitivity.coerceIn(0.75f, 3.2f) }
    }

    suspend fun addRemovedAudioPath(path: String) {
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.REMOVED_AUDIO_PATHS]?.toMutableSet() ?: mutableSetOf()
            current.add(path)
            prefs[Keys.REMOVED_AUDIO_PATHS] = current
        }
    }

    suspend fun addRemovedAudioPaths(paths: Collection<String>) {
        if (paths.isEmpty()) return
        context.launcherDataStore.edit { prefs ->
            val current = prefs[Keys.REMOVED_AUDIO_PATHS]?.toMutableSet() ?: mutableSetOf()
            current.addAll(paths)
            prefs[Keys.REMOVED_AUDIO_PATHS] = current
        }
    }

    suspend fun clearRemovedAudioPaths() {
        context.launcherDataStore.edit { it[Keys.REMOVED_AUDIO_PATHS] = emptySet() }
    }
}
