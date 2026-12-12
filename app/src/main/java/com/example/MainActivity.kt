package com.example

import android.Manifest
import android.content.pm.ActivityInfo
import android.os.Build
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.DesktopScreen
import com.example.ui.components.CursorAndTrackpadLayer
import com.example.ui.theme.FurinaWinTheme
import com.example.viewmodel.DesktopViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: DesktopViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        applyImmersiveMode(enabled = true)

        val rootFrame = FrameLayout(this)

        val desktopComposeView = ComposeView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setContent {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val lifecycleOwner = LocalLifecycleOwner.current

                val legacyStoragePermissionLauncher = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestMultiplePermissions()
                ) {
                    viewModel.refreshPermissionsAndSystem()
                }

                // Re-apply immersive mode & refresh storage permissions whenever returning from Android Settings
                DisposableEffect(lifecycleOwner, settings.immersiveFullscreen) {
                    val observer = LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            applyImmersiveMode(settings.immersiveFullscreen)
                            viewModel.refreshPermissionsAndSystem()
                        }
                    }
                    lifecycleOwner.lifecycle.addObserver(observer)
                    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                }

                LaunchedEffect(settings.immersiveFullscreen) {
                    applyImmersiveMode(settings.immersiveFullscreen)
                }

                LaunchedEffect(Unit) {
                    requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                }

                FurinaWinTheme {
                    DesktopScreen(
                        viewModel = viewModel,
                        onRequestStoragePermission = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                startActivity(viewModel.buildStoragePermissionIntent())
                            } else {
                                legacyStoragePermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.READ_EXTERNAL_STORAGE,
                                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                                    )
                                )
                            }
                        }
                    )
                }
            }
        }

        val cursorOverlayComposeView = ComposeView(this).apply {
            layoutParams = FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
            setContent {
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val uiState by viewModel.uiState.collectAsStateWithLifecycle()

                FurinaWinTheme {
                    if (!uiState.isLocked) {
                        CursorAndTrackpadLayer(
                            settings = settings,
                            desktopRootView = desktopComposeView,
                            onToggleTrackpad = { enabled -> viewModel.setTrackpadEnabled(enabled) },
                            onResizeTrackpad = { w, h -> viewModel.setTrackpadSize(w, h) },
                            onToggleFormTwo = { enabled -> viewModel.setCursorFormTwo(enabled) },
                            onSelectCursorForm = { form -> viewModel.setCursorForm(form) },
                            onTriggerShockwave = { xPx, yPx, power -> viewModel.triggerCursorShockwave(xPx, yPx, power, effectStyle = 0) },
                            onTriggerJudgmentSkill = { xPx, yPx, power -> viewModel.triggerCursorShockwave(xPx, yPx, power, effectStyle = 1) }
                        )
                    }
                }
            }
        }

        rootFrame.addView(desktopComposeView)
        rootFrame.addView(cursorOverlayComposeView)
        setContentView(rootFrame)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyImmersiveMode(viewModel.settings.value.immersiveFullscreen)
        }
    }

    private fun applyImmersiveMode(enabled: Boolean) {
        WindowCompat.setDecorFitsSystemWindows(window, !enabled)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        if (enabled) {
            controller.systemBarsBehavior =
                WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}
