package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import java.util.concurrent.Executors
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LauncherSettingsState
import com.example.model.CursorShape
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private object CursorClickAudioEngine {
    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()
    private var leftSlot = 0

    // Two round-robin static thunder-snap tracks so rapid double clicks never truncate each other
    private val leftTracks: List<AudioTrack?> by lazy {
        listOf(101, 277).map { seedOffset ->
            createStaticTrack(
                buildThunderClickSamples(
                    durationMs = 105,
                    bassStartHz = 215.0,
                    bassEndHz = 46.0,
                    crackStartHz = 2850.0,
                    doubleCrack = false,
                    amplitude = 0.56,
                    seedOffset = seedOffset
                )
            )
        }
    }

    private val rightTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildThunderClickSamples(
                durationMs = 135,
                bassStartHz = 175.0,
                bassEndHz = 40.0,
                crackStartHz = 2250.0,
                doubleCrack = true,
                amplitude = 0.56,
                seedOffset = 509
            )
        )
    }

    private val summonTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildThunderTransitionSamples(
                durationMs = 430,
                isAppear = true,
                amplitude = 0.58
            )
        )
    }

    private val dismissTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildThunderTransitionSamples(
                durationMs = 290,
                isAppear = false,
                amplitude = 0.50
            )
        )
    }

    private fun deterministicNoise(index: Int, seedOffset: Int): Double {
        var x = (index + seedOffset) * 747796405 + 289133645
        x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
        x = (x ushr 22) xor x
        return ((x and 0xFFFF) / 32767.5) - 1.0
    }

    private fun buildThunderClickSamples(
        durationMs: Int,
        bassStartHz: Double,
        bassEndHz: Double,
        crackStartHz: Double,
        doubleCrack: Boolean,
        amplitude: Double,
        seedOffset: Int
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var bassPhase = 0.0
        var crackPhase = 0.0
        var lowPassRumble = 0.0
        for (i in 0 until count) {
            val norm = i.toDouble() / count.toDouble()
            val tMs = norm * durationMs
            val bassFreq = bassStartHz + (bassEndHz - bassStartHz) * (norm * (2.0 - norm))
            bassPhase += 2.0 * PI * bassFreq / SAMPLE_RATE.toDouble()

            val crackFreq = crackStartHz * exp(-norm * 4.5) + 420.0
            crackPhase += 2.0 * PI * crackFreq / SAMPLE_RATE.toDouble()

            val rawNoise = deterministicNoise(i, seedOffset)
            lowPassRumble += 0.075 * (rawNoise - lowPassRumble)

            // Crisp lightning crack transient in first 22ms + optional secondary arc at 24ms
            val crackEnv1 = exp(-tMs / 6.5)
            val crackEnv2 = if (doubleCrack && tMs >= 24.0) exp(-(tMs - 24.0) / 7.5) * 0.72 else 0.0
            val crackSignal = (rawNoise * 0.65 + sin(crackPhase) * 0.35) * (crackEnv1 + crackEnv2)

            // Low thunder body punch + rumble tail
            val bodyEnv = exp(-norm * 4.4)
            val thunderBody = (sin(bassPhase) * 0.58 + lowPassRumble * 0.95) * bodyEnv

            // Smooth tail fade on last 15% to avoid click artifacts
            val endFade = if (norm > 0.85) ((1.0 - norm) / 0.15).coerceIn(0.0, 1.0) else 1.0
            val attack = (tMs / 1.5).coerceIn(0.0, 1.0)
            val mixed = (crackSignal * 0.55 + thunderBody * 0.75) * attack * endFade
            val sample = (mixed * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildThunderTransitionSamples(
        durationMs: Int,
        isAppear: Boolean,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var bassPhase = 0.0
        var arcPhase = 0.0
        var lpRumble = 0.0
        val seed = if (isAppear) 911 else 433
        for (i in 0 until count) {
            val norm = i.toDouble() / count.toDouble()
            val tMs = norm * durationMs
            val rawNoise = deterministicNoise(i, seed)
            lpRumble += 0.055 * (rawNoise - lpRumble)

            val bassFreq = if (isAppear) {
                235.0 * exp(-norm * 2.8) + 42.0
            } else {
                160.0 * exp(-norm * 3.5) + 36.0
            }
            bassPhase += 2.0 * PI * bassFreq / SAMPLE_RATE.toDouble()

            val arcFreq = if (isAppear) {
                680.0 + 1150.0 * (1.0 - exp(-norm * 4.2))
            } else {
                1480.0 * exp(-norm * 3.8) + 210.0
            }
            arcPhase += 2.0 * PI * arcFreq / SAMPLE_RATE.toDouble()

            // Thunder strike peak right around 28ms on appear (after swift electric charge), or 0ms snap on dismiss
            val boltCrack = if (isAppear) {
                val preCharge = if (tMs < 28.0) (tMs / 28.0) * 0.35 else 0.0
                val mainStrike = if (tMs >= 26.0) exp(-(tMs - 26.0) / 15.0) else 0.0
                val afterShock = if (tMs >= 88.0) exp(-(tMs - 88.0) / 18.0) * 0.45 else 0.0
                (rawNoise * 0.65 + sin(arcPhase) * 0.35) * (preCharge + mainStrike + afterShock)
            } else {
                val snap = exp(-tMs / 13.0)
                (rawNoise * 0.55 + sin(arcPhase) * 0.45) * snap
            }

            val rumbleEnv = if (isAppear) {
                val build = (tMs / 32.0).coerceIn(0.0, 1.0)
                build * exp(-norm * 2.9)
            } else {
                exp(-norm * 3.8)
            }
            val rumble = (sin(bassPhase) * 0.48 + lpRumble * 1.15) * rumbleEnv

            val tailFade = if (norm > 0.84) ((1.0 - norm) / 0.16).coerceIn(0.0, 1.0) else 1.0
            val mixed = (boltCrack * 0.54 + rumble * 0.78) * tailFade
            val sample = (mixed * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        return runCatching {
            val bytes = samples.size * 2
            val attrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bytes)
                .build().apply {
                    write(samples, 0, samples.size)
                }
        }.getOrNull()
    }

    private fun triggerTrack(track: AudioTrack?) {
        executor.execute {
            runCatching {
                track?.let { t ->
                    if (t.playState == AudioTrack.PLAYSTATE_PLAYING) {
                        t.stop()
                    }
                    t.reloadStaticData()
                    t.play()
                }
            }
        }
    }

    fun playLeftClick() {
        if (leftTracks.isEmpty()) return
        val idx = leftSlot % leftTracks.size
        leftSlot++
        triggerTrack(leftTracks[idx])
    }

    fun playRightClick() = triggerTrack(rightTrack)

    fun playTrackpadSummon() = triggerTrack(summonTrack)

    fun playTrackpadDismiss() = triggerTrack(dismissTrack)
}

/**
 * Inspects the Compose semantics tree of [desktopRootView] in reverse draw order
 * to determine the authentic PC cursor shape at physical screen coordinates ([xPx], [yPx]).
 */
fun detectCursorShapeAt(desktopRootView: ViewGroup?, xPx: Float, yPx: Float): CursorShape {
    val root = (desktopRootView?.getChildAt(0) as? RootForTest) ?: return CursorShape.ARROW
    val rootNode = runCatching { root.semanticsOwner.unmergedRootSemanticsNode }.getOrNull()
        ?: return CursorShape.ARROW
    return hitTestSemanticsNode(rootNode, Offset(xPx, yPx)) ?: CursorShape.ARROW
}

private fun hitTestSemanticsNode(node: SemanticsNode, point: Offset): CursorShape? {
    val children = node.children
    for (i in children.indices.reversed()) {
        val childResult = hitTestSemanticsNode(children[i], point)
        if (childResult != null) return childResult
    }

    val bounds = node.boundsInRoot
    if (bounds.width <= 0f || bounds.height <= 0f || !bounds.contains(point)) return null

    val cfg = node.config
    cfg.getOrNull(CursorShapeOverrideKey)?.let { return it }

    val isDisabled = cfg.contains(SemanticsProperties.Disabled)
    if (!isDisabled) {
        if (cfg.contains(SemanticsActions.SetText) || cfg.contains(SemanticsProperties.EditableText)) {
            return CursorShape.TEXT
        }
        if (cfg.contains(SemanticsActions.OnClick) ||
            cfg.contains(SemanticsActions.OnLongClick) ||
            cfg.contains(SemanticsProperties.Role)
        ) {
            return CursorShape.HAND
        }
    }

    if (cfg.getOrNull(IsCursorOccludingKey) == true) {
        return CursorShape.ARROW
    }
    return null
}

object PcTouchInjector {

    fun dispatchClick(target: View?, xPx: Float, yPx: Float) {
        if (target == null) return
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        val up = MotionEvent.obtain(downTime, downTime + 24L, MotionEvent.ACTION_UP, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(down)
        target.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    fun dispatchRightClickLongPress(target: View?, xPx: Float, yPx: Float, scope: CoroutineScope) {
        if (target == null) return
        scope.launch {
            val downTime = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            target.dispatchTouchEvent(down)
            down.recycle()

            delay(ViewConfiguration.getLongPressTimeout().toLong() + 90L)

            val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, xPx, yPx, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            target.dispatchTouchEvent(up)
            up.recycle()
        }
    }

    fun dispatchDown(target: View?, xPx: Float, yPx: Float): Long {
        if (target == null) return 0L
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(down)
        down.recycle()
        return downTime
    }

    fun dispatchMove(target: View?, downTime: Long, xPx: Float, yPx: Float) {
        if (target == null || downTime == 0L) return
        val move = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(move)
        move.recycle()
    }

    fun dispatchUp(target: View?, downTime: Long, xPx: Float, yPx: Float) {
        if (target == null || downTime == 0L) return
        val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(up)
        up.recycle()
    }
}

@Composable
fun CursorAndTrackpadLayer(
    settings: LauncherSettingsState,
    desktopRootView: ViewGroup?,
    onToggleTrackpad: (Boolean) -> Unit,
    onResizeTrackpad: (Float, Float) -> Unit
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val screenHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val screenWidthDp = maxWidth.value
        val screenHeightDp = maxHeight.value

        var cursorXpx by remember { mutableFloatStateOf(screenWidthPx * 0.5f) }
        var cursorYpx by remember { mutableFloatStateOf(screenHeightPx * 0.45f) }
        var cursorVelX by remember { mutableFloatStateOf(0f) }
        var cursorVelY by remember { mutableFloatStateOf(0f) }
        var cursorShape by remember { mutableStateOf(CursorShape.ARROW) }
        var isCursorHolding by remember { mutableStateOf(false) }
        var clickRippleToken by remember { mutableIntStateOf(0) }
        var clickRippleColor by remember { mutableStateOf(HydroCyan) }

        // Trackpad floating position in dp
        var padXDp by remember { mutableFloatStateOf((screenWidthDp - settings.trackpadWidthDp - 16f).coerceAtLeast(0f)) }
        var padYDp by remember { mutableFloatStateOf((screenHeightDp - settings.trackpadHeightDp - 56f).coerceAtLeast(0f)) }

        // Trackpad appear/disappear transition + screen-wide lightning burst state
        var hasInitializedToggle by remember { mutableStateOf(false) }
        var lastKnownTrackpadEnabled by remember { mutableStateOf(settings.isTrackpadEnabled) }
        val trackpadPresence = remember { Animatable(if (settings.isTrackpadEnabled) 1f else 0f) }
        val screenFxProgress = remember { Animatable(1f) }
        var screenFxIsAppear by remember { mutableStateOf(settings.isTrackpadEnabled) }
        var screenFxToken by remember { mutableIntStateOf(0) }

        // Keep pad inside screen bounds (all 4 edges 0..max, allowing placement right down to the taskbar/Wi-Fi/Battery edge)
        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(0f, (screenWidthDp - settings.trackpadWidthDp).coerceAtLeast(0f))
            padYDp = padYDp.coerceIn(0f, (screenHeightDp - settings.trackpadHeightDp).coerceAtLeast(0f))
        }

        // Orchestrate trackpad appear/vanish animation, screen-wide lightning FX, and summon/dismiss thunder audio
        LaunchedEffect(settings.isTrackpadEnabled) {
            if (!hasInitializedToggle) {
                hasInitializedToggle = true
                lastKnownTrackpadEnabled = settings.isTrackpadEnabled
                trackpadPresence.snapTo(if (settings.isTrackpadEnabled) 1f else 0f)
                return@LaunchedEffect
            }
            if (lastKnownTrackpadEnabled == settings.isTrackpadEnabled) return@LaunchedEffect
            lastKnownTrackpadEnabled = settings.isTrackpadEnabled

            val appearing = settings.isTrackpadEnabled
            screenFxIsAppear = appearing
            screenFxToken++

            if (settings.cursorSoundEnabled) {
                if (appearing) {
                    CursorClickAudioEngine.playTrackpadSummon()
                } else {
                    CursorClickAudioEngine.playTrackpadDismiss()
                }
            }

            if (settings.cursorAnimationEnabled) {
                launch {
                    screenFxProgress.snapTo(0f)
                    screenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = if (appearing) 580 else 460, easing = LinearEasing)
                    )
                }
            } else {
                screenFxProgress.snapTo(1f)
            }

            if (appearing) {
                trackpadPresence.snapTo(0.02f)
                trackpadPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f)
                )
            } else {
                trackpadPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing)
                )
            }
        }

        // Continuously sample hover target shape while cursor is visible
        LaunchedEffect(settings.isCursorVisible, settings.isTrackpadEnabled) {
            if (!settings.isCursorVisible || !settings.isTrackpadEnabled) return@LaunchedEffect
            while (true) {
                cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                delay(65L)
            }
        }

        if (settings.isTrackpadEnabled || trackpadPresence.value > 0.015f) {
            VirtualTrackpadOverlay(
                xDp = padXDp,
                yDp = padYDp,
                widthDp = settings.trackpadWidthDp,
                heightDp = settings.trackpadHeightDp,
                presence = trackpadPresence.value,
                animationsEnabled = settings.cursorAnimationEnabled,
                cursorShape = cursorShape,
                sensitivity = settings.cursorSensitivity,
                onMovePad = { dxDp, dyDp, currentW, currentH ->
                    padXDp = (padXDp + dxDp).coerceIn(0f, (screenWidthDp - currentW).coerceAtLeast(0f))
                    padYDp = (padYDp + dyDp).coerceIn(0f, (screenHeightDp - currentH).coerceAtLeast(0f))
                },
                onResizePad = { newW, newH ->
                    onResizeTrackpad(newW, newH)
                },
                onMoveCursor = { dxPx, dyPx, activeDownTime ->
                    cursorXpx = (cursorXpx + dxPx).coerceIn(0f, (screenWidthPx - 1f).coerceAtLeast(0f))
                    cursorYpx = (cursorYpx + dyPx).coerceIn(0f, (screenHeightPx - 1f).coerceAtLeast(0f))
                    cursorVelX = dxPx
                    cursorVelY = dyPx
                    cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                    if (activeDownTime != 0L) {
                        PcTouchInjector.dispatchMove(desktopRootView, activeDownTime, cursorXpx, cursorYpx)
                    }
                },
                onLeftClick = {
                    clickRippleColor = HydroCyan
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchClick(desktopRootView, cursorXpx, cursorYpx)
                },
                onRightClick = {
                    clickRippleColor = RoyalGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playRightClick()
                    PcTouchInjector.dispatchRightClickLongPress(desktopRootView, cursorXpx, cursorYpx, scope)
                },
                onLeftButtonDown = {
                    clickRippleColor = RoyalGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onLeftButtonUp = { downTime ->
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, cursorYpx)
                },
                onScrollDelta = { _ -> },
                onScrollStart = {
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onScrollMove = { downTime, offsetY ->
                    val targetY = (cursorYpx + offsetY).coerceIn(4f, screenHeightPx - 4f)
                    PcTouchInjector.dispatchMove(desktopRootView, downTime, cursorXpx, targetY)
                },
                onScrollEnd = { downTime, offsetY ->
                    val targetY = (cursorYpx + offsetY).coerceIn(4f, screenHeightPx - 4f)
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, targetY)
                },
                onHoldingChanged = { isCursorHolding = it },
                onHideTrackpad = { onToggleTrackpad(false) }
            )
        } else {
            LaunchedEffect(Unit) { isCursorHolding = false }
        }

        // Screen-wide Blue & Gold lightning transition overlay on Trackpad Appear / Disappear
        if (settings.cursorAnimationEnabled && screenFxProgress.value < 1f) {
            val padCenterPx = Offset(
                x = (padXDp + settings.trackpadWidthDp * 0.5f) * density.density,
                y = (padYDp + settings.trackpadHeightDp * 0.5f) * density.density
            )
            TrackpadScreenLightningOverlay(
                progress = screenFxProgress.value,
                isAppear = screenFxIsAppear,
                fxToken = screenFxToken,
                padCenterPx = padCenterPx
            )
        }

        if (settings.isCursorVisible && settings.isTrackpadEnabled) {
            PcCursorOverlay(
                xPx = cursorXpx,
                yPx = cursorYpx,
                velX = cursorVelX,
                velY = cursorVelY,
                shape = cursorShape,
                isHolding = isCursorHolding,
                rippleToken = clickRippleToken,
                rippleColor = clickRippleColor,
                animationsEnabled = settings.cursorAnimationEnabled
            )
        }
    }
}

@Composable
private fun TrackpadScreenLightningOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    padCenterPx: Offset
) {
    val electricBlue = Color(0xFF00E5FF)
    val electricGold = Color(0xFFFFD54F)
    val paleGold = Color(0xFFFFF8D6)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val env = sin(p * PI).toFloat()
        val fadeOut = (1f - p).coerceIn(0f, 1f)
        val tick = (p * 14f).toInt() + fxToken * 31
        val cx = padCenterPx.x.coerceIn(24f, size.width - 24f)
        val cy = padCenterPx.y.coerceIn(24f, size.height - 24f)
        val target = Offset(cx, cy)

        // 1. Subtle screen-wide storm vignette & luminous electric perimeter frame
        val edgeGlowAlpha = env * (if (isAppear) 0.42f else 0.34f)
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    (if (isAppear) electricBlue else electricGold).copy(alpha = edgeGlowAlpha * 0.30f),
                    (if (isAppear) electricGold else electricBlue).copy(alpha = edgeGlowAlpha * 0.48f)
                ),
                center = target,
                radius = maxOf(size.width, size.height) * 0.85f
            )
        )
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    electricBlue.copy(alpha = edgeGlowAlpha),
                    electricGold.copy(alpha = edgeGlowAlpha),
                    electricBlue.copy(alpha = edgeGlowAlpha)
                )
            ),
            topLeft = Offset(2.dp.toPx(), 2.dp.toPx()),
            size = Size(size.width - 4.dp.toPx(), size.height - 4.dp.toPx()),
            cornerRadius = CornerRadius(10.dp.toPx(), 10.dp.toPx()),
            style = Stroke(width = 3.2.dp.toPx())
        )

        // 2. Screen-wide Blue & Gold lightning bolts converging to (Appear) or dispersing from (Disappear) the trackpad
        val perimeterAnchors = listOf(
            Offset(0f, 0f),
            Offset(size.width * 0.33f, 0f),
            Offset(size.width * 0.68f, 0f),
            Offset(size.width, 0f),
            Offset(size.width, size.height * 0.48f),
            Offset(size.width, size.height),
            Offset(size.width * 0.55f, size.height),
            Offset(0f, size.height),
            Offset(0f, size.height * 0.52f)
        )

        perimeterAnchors.forEachIndexed { idx, edgeAnchor ->
            val isBlue = idx % 2 == 0
            val boltColor = if (isBlue) electricBlue else electricGold
            val coreColor = if (isBlue) PneumaIce else paleGold
            val dx = target.x - edgeAnchor.x
            val dy = target.y - edgeAnchor.y
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(10f)
            val ux = dx / dist
            val uy = dy / dist
            val perpX = -uy
            val perpY = ux

            val startPt: Offset
            val endPt: Offset
            val segAlpha: Float
            if (isAppear) {
                val reach = (p * 1.45f).coerceIn(0f, 1f)
                startPt = edgeAnchor
                endPt = Offset(edgeAnchor.x + dx * reach, edgeAnchor.y + dy * reach)
                segAlpha = fadeOut * 0.92f
            } else {
                val depart = (p * 1.25f).coerceIn(0f, 1f)
                startPt = Offset(target.x - dx * (depart * 0.35f), target.y - dy * (depart * 0.35f))
                endPt = Offset(target.x - dx * depart, target.y - dy * depart)
                segAlpha = fadeOut * 0.88f
            }

            if (segAlpha > 0.03f) {
                val boltPath = Path()
                val steps = 8
                for (s in 0..steps) {
                    val f = s.toFloat() / steps.toFloat()
                    val bx = startPt.x + (endPt.x - startPt.x) * f
                    val by = startPt.y + (endPt.y - startPt.y) * f
                    val jitterEnv = sin(f * PI).toFloat()
                    val j = if (s == 0 || s == steps) 0f else lightningJitter(tick * 17 + idx * 41 + s * 13) * 26.dp.toPx() * jitterEnv
                    val px = bx + perpX * j
                    val py = by + perpY * j
                    if (s == 0) boltPath.moveTo(px, py) else boltPath.lineTo(px, py)
                }
                drawPath(boltPath, color = boltColor.copy(alpha = segAlpha * 0.28f), style = Stroke(width = 6.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(boltPath, color = boltColor.copy(alpha = segAlpha * 0.92f), style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(boltPath, color = coreColor.copy(alpha = segAlpha * 0.95f), style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // 3. Expanding (Appear) or Imploding-to-Burst (Disappear) Dual Blue & Gold Shockwave Rings
        val maxRingR = maxOf(size.width, size.height) * 0.55f
        if (isAppear) {
            val rBlue = 24.dp.toPx() + maxRingR * p
            val rGold = 14.dp.toPx() + maxRingR * 0.78f * p
            drawCircle(
                color = electricBlue.copy(alpha = fadeOut * 0.72f),
                radius = rBlue,
                center = target,
                style = Stroke(width = (3.4f * (1f - p * 0.6f)).dp.toPx())
            )
            drawCircle(
                color = electricGold.copy(alpha = fadeOut * 0.68f),
                radius = rGold,
                center = target,
                style = Stroke(width = (2.6f * (1f - p * 0.6f)).dp.toPx())
            )
        } else {
            val shrinkR = (130.dp.toPx() * (1f - p * 0.82f)).coerceAtLeast(8.dp.toPx())
            val disperseR = 24.dp.toPx() + maxRingR * 0.65f * p
            drawCircle(
                color = electricGold.copy(alpha = fadeOut * 0.82f),
                radius = shrinkR,
                center = target,
                style = Stroke(width = 2.8.dp.toPx())
            )
            drawCircle(
                color = electricBlue.copy(alpha = fadeOut * 0.60f),
                radius = disperseR,
                center = target,
                style = Stroke(width = 2.0.dp.toPx())
            )
        }
    }
}

@Composable
private fun VirtualTrackpadOverlay(
    xDp: Float,
    yDp: Float,
    widthDp: Float,
    heightDp: Float,
    presence: Float,
    animationsEnabled: Boolean,
    cursorShape: CursorShape,
    sensitivity: Float,
    onMovePad: (Float, Float, Float, Float) -> Unit,
    onResizePad: (Float, Float) -> Unit,
    onMoveCursor: (dxPx: Float, dyPx: Float, activeDragDownTime: Long) -> Unit,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onLeftButtonDown: () -> Long,
    onLeftButtonUp: (Long) -> Unit,
    onScrollDelta: (Float) -> Unit,
    onScrollStart: () -> Long,
    onScrollMove: (Long, Float) -> Unit,
    onScrollEnd: (Long, Float) -> Unit,
    onHoldingChanged: (Boolean) -> Unit,
    onHideTrackpad: () -> Unit
) {
    val density = LocalDensity.current
    val trackpadScope = rememberCoroutineScope()
    var liveWidthDp by remember(widthDp) { mutableFloatStateOf(widthDp) }
    var liveHeightDp by remember(heightDp) { mutableFloatStateOf(heightDp) }
    var isDragClickHeld by remember { mutableStateOf(false) }
    var isTouchpadHolding by remember { mutableStateOf(false) }
    var heldDownTime by remember { mutableLongStateOf(0L) }
    var lastTapUpTimeMs by remember { mutableLongStateOf(0L) }
    var activeTouchPos by remember { mutableStateOf<Offset?>(null) }

    val isHoldingNow = isDragClickHeld || isTouchpadHolding
    val electricBlue = Color(0xFF00E5FF)
    val electricGold = Color(0xFFFFD54F)
    val paleGold = Color(0xFFFFF8D6)

    val padInfinite = rememberInfiniteTransition(label = "trackpad_lightning")
    val padCycle by padInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pad_lightning_cycle"
    )
    val padPulse by padInfinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pad_lightning_pulse"
    )

    LaunchedEffect(isHoldingNow) {
        onHoldingChanged(isHoldingNow)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (heldDownTime != 0L) {
                onLeftButtonUp(heldDownTime)
                heldDownTime = 0L
            }
            onHoldingChanged(false)
        }
    }

    val shapeLabel = if (isHoldingNow) {
        "Thunder Hold • Dragging"
    } else {
        when (cursorShape) {
            CursorShape.ARROW -> "Thunder Pad"
            CursorShape.HAND -> "Link / Click"
            CursorShape.TEXT -> "Text Input"
            CursorShape.MOVE -> "Move Window"
            CursorShape.RESIZE -> "Resize"
        }
    }

    Box(
        modifier = Modifier
            .offset {
                with(density) {
                    IntOffset(xDp.dp.toPx().roundToInt(), yDp.dp.toPx().roundToInt())
                }
            }
            .graphicsLayer {
                alpha = presence.coerceIn(0f, 1f)
                val s = 0.72f + 0.28f * presence
                scaleX = s
                scaleY = 0.68f + 0.32f * presence
                translationY = (1f - presence) * with(density) { 26.dp.toPx() }
            }
            .size(width = liveWidthDp.dp, height = liveHeightDp.dp)
            .shadow(18.dp, RoundedCornerShape(14.dp), ambientColor = electricBlue, spotColor = electricGold)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF061126).copy(alpha = 0.92f),
                        Color(0xFF0B1A34).copy(alpha = 0.90f),
                        Color(0xFF17182B).copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = if (isHoldingNow) {
                        listOf(electricGold, electricBlue, electricGold)
                    } else {
                        listOf(electricBlue, electricGold, electricBlue)
                    }
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("virtual_trackpad")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Blue & Gold Thunder Header Bar with - / + Size Controls + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF07162E).copy(alpha = 0.96f),
                                Color(0xFF111C38).copy(alpha = 0.94f),
                                Color(0xFF1B1928).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .pointerInput(density.density) {
                        detectDragGestures { change, dragAmount ->
                            change.consume()
                            onMovePad(
                                dragAmount.x / density.density,
                                dragAmount.y / density.density,
                                liveWidthDp,
                                liveHeightDp
                            )
                        }
                    }
                    .padding(horizontal = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.Mouse,
                        contentDescription = null,
                        tint = if (isHoldingNow) electricGold else electricBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = shapeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHoldingNow) electricGold else if (cursorShape == CursorShape.ARROW) PneumaIce else electricBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Minus (-) / Plus (+) Trackpad Size Controls
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 22.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0E2142))
                            .border(0.8.dp, electricBlue.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
                            .clickable {
                                val newW = (liveWidthDp - 28f).coerceIn(160f, 480f)
                                val newH = (liveHeightDp - 20f).coerceIn(120f, 350f)
                                liveWidthDp = newW
                                liveHeightDp = newH
                                onResizePad(newW, newH)
                            }
                            .testTag("trackpad_size_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Shrink Trackpad",
                            tint = electricBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 22.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF231D12))
                            .border(0.8.dp, electricGold.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
                            .clickable {
                                val newW = (liveWidthDp + 28f).coerceIn(160f, 480f)
                                val newH = (liveHeightDp + 20f).coerceIn(120f, 350f)
                                liveWidthDp = newW
                                liveHeightDp = newH
                                onResizePad(newW, newH)
                            }
                            .testTag("trackpad_size_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Enlarge Trackpad",
                            tint = electricGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(0.7.dp, electricGold.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onHideTrackpad)
                            .testTag("trackpad_hide_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide Trackpad", tint = paleGold, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Thin Blue-Gold divider bar under header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(electricBlue.copy(alpha = 0.7f), electricGold.copy(alpha = 0.85f), electricBlue.copy(alpha = 0.7f))))
            )

            // Middle Touch Surface + Right Scroll Strip
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Touchpad Surface (Slide = move cursor, Tap = click, Press & Hold = HOLD/DRAG state, 2-finger tap = Right click)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                colors = if (isHoldingNow) {
                                    listOf(
                                        Color(0xFF3A2A0E).copy(alpha = 0.90f),
                                        Color(0xFF0A162C).copy(alpha = 0.95f)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF0D2850).copy(alpha = 0.86f),
                                        Color(0xFF050D1E).copy(alpha = 0.94f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = if (isHoldingNow) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isHoldingNow) {
                                    listOf(electricGold, electricBlue, electricGold)
                                } else {
                                    listOf(electricBlue.copy(alpha = 0.65f), electricGold.copy(alpha = 0.55f))
                                }
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .pointerInput(sensitivity) {
                            val slop = viewConfiguration.touchSlop * 1.35f
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downTimeMs = SystemClock.uptimeMillis()
                                var totalMoveDist = 0f
                                var lastPos = down.position
                                activeTouchPos = down.position
                                var isHoldingThisGesture = false
                                var hadSecondFinger = false

                                val sinceLastTap = downTimeMs - lastTapUpTimeMs
                                val holdThresholdMs = if (sinceLastTap in 1L..260L) 75L else 230L

                                val holdJob = trackpadScope.launch {
                                    delay(holdThresholdMs)
                                    if (!hadSecondFinger && !isHoldingThisGesture && !isDragClickHeld && totalMoveDist <= slop) {
                                        isHoldingThisGesture = true
                                        isTouchpadHolding = true
                                        heldDownTime = onLeftButtonDown()
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.size >= 2) {
                                            hadSecondFinger = true
                                            holdJob.cancel()
                                        }
                                        if (pressed.isEmpty()) break

                                        val primary = event.changes.firstOrNull { it.id == down.id } ?: pressed.first()
                                        activeTouchPos = primary.position
                                        val delta = primary.position - lastPos
                                        lastPos = primary.position
                                        val stepDist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                        totalMoveDist += stepDist

                                        if (totalMoveDist > slop && !isHoldingThisGesture) {
                                            holdJob.cancel()
                                        }

                                        if (delta != Offset.Zero) {
                                            primary.consume()
                                            val activeDt = if (isHoldingThisGesture || isDragClickHeld) heldDownTime else 0L
                                            onMoveCursor(delta.x * sensitivity, delta.y * sensitivity, activeDt)
                                        }
                                    }
                                } finally {
                                    holdJob.cancel()
                                    activeTouchPos = null
                                }

                                val upTimeMs = SystemClock.uptimeMillis()
                                when {
                                    isHoldingThisGesture -> {
                                        isTouchpadHolding = false
                                        onLeftButtonUp(heldDownTime)
                                        heldDownTime = 0L
                                    }
                                    hadSecondFinger && totalMoveDist <= slop * 2.5f && (upTimeMs - downTimeMs) < 380L -> {
                                        onRightClick()
                                    }
                                    totalMoveDist <= slop && (upTimeMs - downTimeMs) < 260L -> {
                                        if (isDragClickHeld) {
                                            isDragClickHeld = false
                                            onLeftButtonUp(heldDownTime)
                                            heldDownTime = 0L
                                        } else {
                                            lastTapUpTimeMs = upTimeMs
                                            onLeftClick()
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("trackpad_touch_surface")
                ) {
                    // Blue & Gold matrix dots + interactive electric touch spark & crackling surface bolts
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 18.dp.toPx()
                        var row = 0
                        var y = step
                        while (y < size.height - 6f) {
                            var col = 0
                            var x = step
                            while (x < size.width - 6f) {
                                val useGold = ((row + col) % 2 == 1) || isHoldingNow
                                drawCircle(
                                    color = (if (useGold) electricGold else electricBlue).copy(
                                        alpha = if (isHoldingNow) 0.28f else 0.16f
                                    ),
                                    radius = 1.25.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                x += step
                                col++
                            }
                            y += step
                            row++
                        }

                        // Active finger lightning aura inside the touchpad surface
                        val touchPt = activeTouchPos
                        if (animationsEnabled && touchPt != null) {
                            val padTick = (padCycle * 15f).toInt()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        electricBlue.copy(alpha = 0.34f),
                                        electricGold.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    center = touchPt,
                                    radius = 28.dp.toPx()
                                ),
                                radius = 28.dp.toPx(),
                                center = touchPt
                            )
                            for (a in 0..3) {
                                val ang = (padCycle * 7f + a * 90f) * PI / 180.0
                                drawRadialStrikeBolt(
                                    origin = touchPt,
                                    angleRad = ang,
                                    length = 19.dp.toPx(),
                                    jitterAmpPx = 2.6.dp.toPx(),
                                    boltColor = if (a % 2 == 0) electricBlue else electricGold,
                                    coreColor = if (a % 2 == 0) PneumaIce else paleGold,
                                    strokePx = 1.1.dp.toPx(),
                                    alpha = 0.90f,
                                    seed = padTick * 11 + a * 43
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isHoldingNow) "HOLD ACTIVE • Slide to drag" else "Slide • Tap click • Hold drag",
                        fontSize = 9.sp,
                        fontWeight = if (isHoldingNow) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isHoldingNow) electricGold else PneumaIce.copy(alpha = 0.58f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    )
                }

                // Vertical Scroll Strip (Blue & Gold Lightning Accent)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A1C3A).copy(alpha = 0.85f))
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(electricBlue.copy(alpha = 0.65f), electricGold.copy(alpha = 0.65f))),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .pointerInput(Unit) {
                            var scrollDownTime = 0L
                            var accumulatedY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accumulatedY = 0f
                                    scrollDownTime = onScrollStart()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumulatedY += dragAmount.y
                                    onScrollMove(scrollDownTime, accumulatedY)
                                },
                                onDragEnd = {
                                    onScrollEnd(scrollDownTime, accumulatedY)
                                    scrollDownTime = 0L
                                },
                                onDragCancel = {
                                    onScrollEnd(scrollDownTime, accumulatedY)
                                    scrollDownTime = 0L
                                }
                            )
                        }
                ) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Scroll", tint = electricGold, modifier = Modifier.size(15.dp))
                }
            }

            // Bottom Left / Drag-Lock / Right Click Buttons + Resize Handle (Blue & Gold Theme)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(34.dp)
                    .padding(start = 6.dp, end = 4.dp, bottom = 5.dp)
            ) {
                // Left Click (Electric Blue pill)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.3f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0B2447).copy(alpha = 0.94f), Color(0xFF0E2C56).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, electricBlue.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                val dt = onLeftButtonDown()
                                heldDownTime = dt
                                isDragClickHeld = true
                                do {
                                    val event = awaitPointerEvent()
                                } while (event.changes.any { it.pressed })
                                isDragClickHeld = false
                                onLeftButtonUp(dt)
                                heldDownTime = 0L
                            }
                        }
                        .testTag("trackpad_left_click")
                ) {
                    Text("Left", style = MaterialTheme.typography.labelSmall, color = electricBlue, fontWeight = FontWeight.SemiBold)
                }

                // Toggle Drag-Lock button (Dual Blue / Gold switch)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.75f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDragClickHeld) electricGold.copy(alpha = 0.25f) else Color(0xFF0D1B35).copy(alpha = 0.85f))
                        .border(
                            width = 1.dp,
                            color = if (isDragClickHeld) electricGold else electricBlue.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            if (isDragClickHeld) {
                                isDragClickHeld = false
                                onLeftButtonUp(heldDownTime)
                                heldDownTime = 0L
                            } else {
                                heldDownTime = onLeftButtonDown()
                                isDragClickHeld = true
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = "Drag Lock",
                        tint = if (isDragClickHeld) electricGold else PneumaIce,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Right Click (Lightning Gold pill)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF241D0F).copy(alpha = 0.94f), Color(0xFF2D2310).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, electricGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onRightClick)
                        .testTag("trackpad_right_click")
                ) {
                    Text("Right", style = MaterialTheme.typography.labelSmall, color = electricGold, fontWeight = FontWeight.SemiBold)
                }

                // Corner Resize Handle for Trackpad
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier
                        .size(26.dp)
                        .pointerInput(density.density) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    liveWidthDp = (liveWidthDp + dragAmount.x / density.density).coerceIn(160f, 480f)
                                    liveHeightDp = (liveHeightDp + dragAmount.y / density.density).coerceIn(120f, 350f)
                                },
                                onDragEnd = {
                                    onResizePad(liveWidthDp, liveHeightDp)
                                }
                            )
                        }
                        .padding(3.dp)
                        .testTag("trackpad_resize_handle")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(electricBlue.copy(alpha = 0.85f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(electricBlue.copy(alpha = 0.85f)))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(electricGold))
                        }
                    }
                }
            }
        }

        // Animated Blue & Gold Perimeter Lightning Arcs crackling around the Trackpad frame
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = (padCycle * 13f).toInt()
                val w = size.width
                val h = size.height
                val perimeter = 2f * (w + h)
                val boltSpan = perimeter * 0.14f

                fun pointOnPerimeter(distAlong: Float): Offset {
                    val d = ((distAlong % perimeter) + perimeter) % perimeter
                    return when {
                        d <= w -> Offset(d, 1.5.dp.toPx())
                        d <= w + h -> Offset(w - 1.5.dp.toPx(), d - w)
                        d <= 2f * w + h -> Offset(w - (d - w - h), h - 1.5.dp.toPx())
                        else -> Offset(1.5.dp.toPx(), h - (d - 2f * w - h))
                    }
                }

                // 2 travelling Blue & 2 travelling Gold lightning arcs sliding along the trackpad border
                for (arcIdx in 0 until 4) {
                    val isBlue = arcIdx % 2 == 0
                    val dir = if (isBlue) 1f else -1f
                    val baseOffset = (padCycle / 100f) * perimeter * dir + arcIdx * (perimeter * 0.25f)
                    val path = Path()
                    val segs = 6
                    for (s in 0..segs) {
                        val f = s.toFloat() / segs.toFloat()
                        val pt = pointOnPerimeter(baseOffset + boltSpan * f)
                        val env = sin(f * PI).toFloat()
                        val jx = if (s == 0 || s == segs) 0f else lightningJitter(tick * 13 + arcIdx * 53 + s * 17) * 3.0.dp.toPx() * env
                        val jy = if (s == 0 || s == segs) 0f else lightningJitter(tick * 19 + arcIdx * 37 + s * 23) * 3.0.dp.toPx() * env
                        if (s == 0) path.moveTo(pt.x + jx, pt.y + jy) else path.lineTo(pt.x + jx, pt.y + jy)
                    }
                    val boltColor = if (isBlue) electricBlue else electricGold
                    val coreColor = if (isBlue) PneumaIce else paleGold
                    val alpha = (0.72f + if (isHoldingNow) 0.24f else 0f) * padPulse
                    drawPath(path, color = boltColor.copy(alpha = alpha * 0.30f), style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = boltColor.copy(alpha = alpha * 0.92f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = coreColor.copy(alpha = alpha * 0.95f), style = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

private enum class ParticleKind {
    LIGHTNING_ARC,
    FOUR_POINT_STAR,
    HYDRO_DROPLET,
    RING_SPARK
}

private data class HydroTrailParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val bornAtMs: Long,
    val lifeMs: Long = 540L,
    val kind: ParticleKind = ParticleKind.LIGHTNING_ARC,
    val spinDeg: Float = 0f
)

private data class WakeRibbonPoint(
    val x: Float,
    val y: Float,
    val bornAtMs: Long
)

private fun lightningJitter(seed: Int): Float {
    var x = seed * 747796405 + 289133645
    x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
    x = (x ushr 22) xor x
    return ((x and 0xFFFF) / 32767.5f) - 1f
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJaggedLightningArc(
    center: Offset,
    radius: Float,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    segments: Int,
    jitterAmpPx: Float,
    boltColor: Color,
    coreColor: Color,
    strokePx: Float,
    alpha: Float,
    seed: Int,
    addBranch: Boolean
) {
    if (alpha <= 0.01f) return
    val path = Path()
    var branchStart: Offset? = null
    var branchAngleRad = 0.0
    for (s in 0..segments) {
        val frac = s.toFloat() / segments.toFloat()
        val angRad = (startAngleDeg + sweepAngleDeg * frac) * PI / 180.0
        // Taper jitter at ends so each bolt begins and ends cleanly on the orbital aura
        val env = sin(frac * PI).toFloat()
        val rJitter = if (s == 0 || s == segments) 0f else lightningJitter(seed + s * 31) * jitterAmpPx * (0.35f + 0.65f * env)
        val r = radius + rJitter
        val px = center.x + cos(angRad).toFloat() * r
        val py = center.y + sin(angRad).toFloat() * r
        if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
        if (addBranch && s == segments / 2) {
            branchStart = Offset(px, py)
            branchAngleRad = angRad + lightningJitter(seed + 99) * 0.48
        }
    }

    // Outer plasma glow
    drawPath(
        path = path,
        color = boltColor.copy(alpha = alpha * 0.30f),
        style = Stroke(width = strokePx * 2.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Saturated electric blue or gold bolt
    drawPath(
        path = path,
        color = boltColor.copy(alpha = alpha * 0.94f),
        style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Razor-sharp white-hot core
    drawPath(
        path = path,
        color = coreColor.copy(alpha = alpha * 0.96f),
        style = Stroke(width = strokePx * 0.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Forked lightning spur kicking outward from the aura arc
    if (branchStart != null) {
        val bMid = Offset(
            branchStart.x + cos(branchAngleRad + 0.25).toFloat() * (jitterAmpPx * 1.15f),
            branchStart.y + sin(branchAngleRad + 0.25).toFloat() * (jitterAmpPx * 1.15f)
        )
        val bTip = Offset(
            bMid.x + cos(branchAngleRad - 0.32).toFloat() * (jitterAmpPx * 1.05f),
            bMid.y + sin(branchAngleRad - 0.32).toFloat() * (jitterAmpPx * 1.05f)
        )
        val branchPath = Path().apply {
            moveTo(branchStart.x, branchStart.y)
            lineTo(bMid.x, bMid.y)
            lineTo(bTip.x, bTip.y)
        }
        drawPath(
            path = branchPath,
            color = boltColor.copy(alpha = alpha * 0.28f),
            style = Stroke(width = strokePx * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = branchPath,
            color = boltColor.copy(alpha = alpha * 0.85f),
            style = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = branchPath,
            color = coreColor.copy(alpha = alpha * 0.9f),
            style = Stroke(width = strokePx * 0.32f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRadialStrikeBolt(
    origin: Offset,
    angleRad: Double,
    length: Float,
    jitterAmpPx: Float,
    boltColor: Color,
    coreColor: Color,
    strokePx: Float,
    alpha: Float,
    seed: Int
) {
    if (alpha <= 0.01f || length <= 2f) return
    val perpX = -sin(angleRad).toFloat()
    val perpY = cos(angleRad).toFloat()
    val dirX = cos(angleRad).toFloat()
    val dirY = sin(angleRad).toFloat()
    val steps = 5
    val strikePath = Path().apply {
        moveTo(origin.x, origin.y)
        for (i in 1..steps) {
            val f = i.toFloat() / steps.toFloat()
            val j = if (i == steps) 0f else lightningJitter(seed + i * 17) * jitterAmpPx * sin(f * PI).toFloat()
            lineTo(
                origin.x + dirX * (length * f) + perpX * j,
                origin.y + dirY * (length * f) + perpY * j
            )
        }
    }
    drawPath(
        path = strikePath,
        color = boltColor.copy(alpha = alpha * 0.34f),
        style = Stroke(width = strokePx * 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = strikePath,
        color = boltColor.copy(alpha = alpha * 0.95f),
        style = Stroke(width = strokePx * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = strikePath,
        color = coreColor.copy(alpha = alpha * 0.95f),
        style = Stroke(width = strokePx * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

@Composable
private fun PcCursorOverlay(
    xPx: Float,
    yPx: Float,
    velX: Float,
    velY: Float,
    shape: CursorShape,
    isHolding: Boolean,
    rippleToken: Int,
    rippleColor: Color,
    animationsEnabled: Boolean
) {
    val rippleProgress = remember { Animatable(1f) }
    val particles = remember { mutableStateListOf<HydroTrailParticle>() }
    val wakePoints = remember { mutableStateListOf<WakeRibbonPoint>() }
    var lastEmitX by remember { mutableFloatStateOf(xPx) }
    var lastEmitY by remember { mutableFloatStateOf(yPx) }
    var frameClockMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var isActivelyMoving by remember { mutableStateOf(false) }

    val isHoverInteractive = shape != CursorShape.ARROW || isHolding
    val hoverScale by animateFloatAsState(
        targetValue = when {
            isHolding -> 0.95f
            animationsEnabled && shape != CursorShape.ARROW -> 1.18f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "cursor_hover_scale"
    )

    val hoverHaloExpand by animateFloatAsState(
        targetValue = if ((animationsEnabled && isHoverInteractive) || isHolding) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 360f),
        label = "cursor_halo_expand"
    )

    val moveEnergy by animateFloatAsState(
        targetValue = if (animationsEnabled && isActivelyMoving) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "cursor_move_energy"
    )

    val speedNow = hypot(velX.toDouble(), velY.toDouble()).toFloat()
    // Apply smooth velocity-based kinetic tilt to both primary cursor appearances (ARROW & HAND) as well as MOVE
    val rawTilt = if (animationsEnabled && isActivelyMoving && (shape == CursorShape.ARROW || shape == CursorShape.HAND || shape == CursorShape.MOVE)) {
        (velX * 0.55f).coerceIn(-16f, 16f)
    } else 0f
    val cursorTilt by animateFloatAsState(
        targetValue = rawTilt,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 310f),
        label = "cursor_tilt"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_aura")
    val auraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_rotation"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_rotation"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 860, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )
    val lightningCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning_cycle"
    )

    // Track active movement smoothly across ALL cursor shapes (ARROW, HAND, TEXT, MOVE, RESIZE)
    LaunchedEffect(xPx, yPx, animationsEnabled) {
        if (!animationsEnabled) {
            isActivelyMoving = false
            particles.clear()
            wakePoints.clear()
            return@LaunchedEffect
        }
        isActivelyMoving = true
        val now = SystemClock.uptimeMillis()
        val dist = hypot((xPx - lastEmitX).toDouble(), (yPx - lastEmitY).toDouble()).toFloat()
        if (dist >= 3.5f) {
            wakePoints.add(WakeRibbonPoint(xPx + 2f, yPx + 3f, now))
            if (wakePoints.size > 24) wakePoints.removeAt(0)
        }
        if (dist >= 8.5f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val electricBlue = Color(0xFF00E5FF)
            val electricGold = Color(0xFFFFD54F)
            val palette = listOf(electricBlue, RoyalGold, HydroCyan, electricGold, PneumaIce)
            val color = palette[particles.size % palette.size]
            val kind = when (particles.size % 4) {
                0 -> ParticleKind.LIGHTNING_ARC
                1 -> ParticleKind.FOUR_POINT_STAR
                2 -> ParticleKind.HYDRO_DROPLET
                else -> ParticleKind.RING_SPARK
            }
            val driftAngle = atan2(velY.toDouble(), velX.toDouble()) + PI + ((particles.size % 5) - 2) * 0.44
            val driftSpeed = (0.42f + (speedNow * 0.04f)).coerceAtMost(1.65f)
            particles.add(
                HydroTrailParticle(
                    x = xPx + 3f,
                    y = yPx + 5f,
                    vx = cos(driftAngle).toFloat() * driftSpeed,
                    vy = sin(driftAngle).toFloat() * driftSpeed - 0.10f,
                    radius = when (kind) {
                        ParticleKind.LIGHTNING_ARC -> 5.2f
                        ParticleKind.FOUR_POINT_STAR -> 4.6f
                        else -> 3.5f
                    },
                    color = color,
                    bornAtMs = now,
                    lifeMs = 540L,
                    kind = kind,
                    spinDeg = (particles.size * 47) % 360f
                )
            )
            if (particles.size > 36) particles.removeAt(0)
        }
        delay(135L)
        isActivelyMoving = false
    }

    // Thunder strike click burst: dual Blue & Gold shockwaves + electric spark shower
    LaunchedEffect(rippleToken) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                for (i in 0 until 16) {
                    val angle = (i * (360.0 / 16.0)) * PI / 180.0
                    val burstSpeed = if (i % 2 == 0) 2.4f else 1.5f
                    particles.add(
                        HydroTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * burstSpeed,
                            vy = sin(angle).toFloat() * burstSpeed,
                            radius = if (i % 2 == 0) 5.0f else 3.6f,
                            color = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFFD54F),
                            bornAtMs = now,
                            lifeMs = 500L,
                            kind = when (i % 3) {
                                0 -> ParticleKind.LIGHTNING_ARC
                                1 -> ParticleKind.FOUR_POINT_STAR
                                else -> ParticleKind.HYDRO_DROPLET
                            },
                            spinDeg = (i * 22.5f)
                        )
                    )
                }
                while (particles.size > 48) particles.removeAt(0)
            }
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 450))
        }
    }

    // Drive particle & wake ribbon decay smoothly
    LaunchedEffect(particles.size, wakePoints.size, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (particles.isNotEmpty() || wakePoints.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameClockMs = now
                particles.removeAll { now - it.bornAtMs >= it.lifeMs }
                wakePoints.removeAll { now - it.bornAtMs >= 300L }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val now = frameClockMs
        val electricBlue = Color(0xFF00E5FF)
        val electricGold = Color(0xFFFFD54F)
        val paleGold = Color(0xFFFFF8D6)
        val boltTick = (lightningCycle * 15f).toInt()

        // Aura center aligned seamlessly behind each cursor appearance
        val auraCenter = when (shape) {
            CursorShape.ARROW -> Offset(xPx + 4.5f * density, yPx + 7.5f * density)
            CursorShape.HAND -> Offset(xPx + 2.0f * density, yPx + 8.5f * density)
            else -> Offset(xPx, yPx)
        }

        // 1. Twin Intertwined Blue & Gold Lightning Aura (always wraps the cursor across all shapes!)
        if (animationsEnabled) {
            val baseAuraRadius = when {
                isHolding -> 18.5.dp.toPx()
                isHoverInteractive -> 16.5.dp.toPx()
                else -> 14.5.dp.toPx()
            }
            val dynamicRadius = baseAuraRadius * auraPulse + (moveEnergy * 3.5.dp.toPx())
            val auraIntensity = if (isHolding) 1.0f else if (isHoverInteractive) 0.92f else (0.76f + moveEnergy * 0.24f)

            // Soft Blue-Gold plasma atmospheric halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        electricBlue.copy(alpha = 0.22f * auraIntensity),
                        electricGold.copy(alpha = 0.14f * auraIntensity),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = dynamicRadius * 1.45f
                ),
                radius = dynamicRadius * 1.45f,
                center = auraCenter
            )

            // Subtle energy containment rings (Blue + Gold)
            drawCircle(
                color = electricBlue.copy(alpha = 0.20f + moveEnergy * 0.16f),
                radius = dynamicRadius * 0.92f,
                center = auraCenter,
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawCircle(
                color = electricGold.copy(alpha = 0.18f + moveEnergy * 0.14f),
                radius = dynamicRadius * 1.05f,
                center = auraCenter,
                style = Stroke(width = 0.85.dp.toPx())
            )

            // 3 Electric Blue Lightning Arcs orbiting clockwise around the cursor
            for (b in 0 until 3) {
                val arcSeed = boltTick * 19 + b * 137
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = dynamicRadius * (0.94f + (b % 2) * 0.08f),
                    startAngleDeg = auraRotation + b * 120f,
                    sweepAngleDeg = 64f + moveEnergy * 18f,
                    segments = 7,
                    jitterAmpPx = (2.8f + moveEnergy * 1.8f + if (isHolding) 1.2f else 0f) * density,
                    boltColor = electricBlue,
                    coreColor = PneumaIce,
                    strokePx = (1.35f + moveEnergy * 0.35f) * density,
                    alpha = auraIntensity,
                    seed = arcSeed,
                    addBranch = b == 0 || isHoverInteractive || moveEnergy > 0.35f
                )
            }

            // 3 Electric Gold Lightning Arcs orbiting counter-clockwise, interwoven with the Blue arcs
            for (g in 0 until 3) {
                val arcSeed = boltTick * 23 + g * 193 + 500
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = dynamicRadius * (1.03f - (g % 2) * 0.07f),
                    startAngleDeg = counterRotation + g * 120f + 42f,
                    sweepAngleDeg = 58f + moveEnergy * 18f,
                    segments = 7,
                    jitterAmpPx = (2.8f + moveEnergy * 1.8f + if (isHolding) 1.2f else 0f) * density,
                    boltColor = electricGold,
                    coreColor = paleGold,
                    strokePx = (1.30f + moveEnergy * 0.35f) * density,
                    alpha = auraIntensity * 0.96f,
                    seed = arcSeed,
                    addBranch = g == 1 || isHolding || moveEnergy > 0.45f
                )
            }

            // Orbiting electric charge nodes (Blue & Gold pairs)
            val nodeCount = if (isHoverInteractive || moveEnergy > 0.3f) 4 else 2
            for (n in 0 until nodeCount) {
                val angleRad = (auraRotation * 1.5f + n * (360f / nodeCount)) * PI / 180.0
                val nr = dynamicRadius * 1.02f
                val nx = auraCenter.x + cos(angleRad).toFloat() * nr
                val ny = auraCenter.y + sin(angleRad).toFloat() * nr
                val nodeColor = if (n % 2 == 0) electricBlue else electricGold
                drawCircle(color = nodeColor.copy(alpha = 0.35f), radius = 3.2.dp.toPx(), center = Offset(nx, ny))
                drawCircle(color = Color.White.copy(alpha = 0.92f), radius = 1.2.dp.toPx(), center = Offset(nx, ny))
            }
        }

        // 2. Dual Intertwined Blue & Gold Lightning Wake behind Cursor Movement (active for ALL shapes!)
        if (animationsEnabled && wakePoints.size >= 2) {
            val blueWake = Path()
            val goldWake = Path()
            val coreWake = Path()
            for (i in wakePoints.indices) {
                val pt = wakePoints[i]
                val prev = wakePoints[(i - 1).coerceAtLeast(0)]
                val dx = pt.x - prev.x
                val dy = pt.y - prev.y
                val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                val nx = -dy / segLen
                val ny = dx / segLen
                val progress = i.toFloat() / (wakePoints.size - 1).coerceAtLeast(1).toFloat()
                val zigzag = lightningJitter(boltTick * 7 + i * 29) * (2.6f * density * (1f - progress * 0.4f))
                val wave = sin(i * 1.35f + lightningCycle * 0.45f) * (2.4f * density)

                val bx = pt.x + nx * (wave + zigzag)
                val by = pt.y + ny * (wave + zigzag)
                val gx = pt.x - nx * (wave - zigzag * 0.85f)
                val gy = pt.y - ny * (wave - zigzag * 0.85f)
                if (i == 0) {
                    blueWake.moveTo(bx, by)
                    goldWake.moveTo(gx, gy)
                    coreWake.moveTo(pt.x, pt.y)
                } else {
                    blueWake.lineTo(bx, by)
                    goldWake.lineTo(gx, gy)
                    coreWake.lineTo(pt.x, pt.y)
                }
            }
            val tailAge = ((now - wakePoints.last().bornAtMs).toFloat() / 300f).coerceIn(0f, 1f)
            val wakeAlpha = (1f - tailAge) * 0.88f
            if (wakeAlpha > 0.03f) {
                // Blue lightning wake glow + core
                drawPath(blueWake, color = electricBlue.copy(alpha = wakeAlpha * 0.30f), style = Stroke(width = 5.2f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(blueWake, color = electricBlue.copy(alpha = wakeAlpha * 0.88f), style = Stroke(width = 1.65f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Gold lightning wake glow + core
                drawPath(goldWake, color = electricGold.copy(alpha = wakeAlpha * 0.28f), style = Stroke(width = 4.8f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(goldWake, color = RoyalGold.copy(alpha = wakeAlpha * 0.86f), style = Stroke(width = 1.55f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // White electric spine
                drawPath(coreWake, color = Color.White.copy(alpha = wakeAlpha * 0.65f), style = Stroke(width = 0.85f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // 3. Electric Sparks, Lightning Bolts, Plasma Orbs & Starlight Particles
        if (animationsEnabled) {
            particles.forEach { p ->
                val t = ((now - p.bornAtMs).toFloat() / p.lifeMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val alpha = (1f - t) * 0.95f
                val px = p.x + p.vx * (eased * 32f * density)
                val py = p.y + p.vy * (eased * 32f * density)
                val r = p.radius * density * (1f - t * 0.38f)

                when (p.kind) {
                    ParticleKind.LIGHTNING_ARC -> {
                        rotate(degrees = p.spinDeg + t * 55f, pivot = Offset(px, py)) {
                            val bolt = Path().apply {
                                moveTo(px - r * 1.4f, py - r * 0.6f)
                                lineTo(px - r * 0.2f, py + r * 0.45f)
                                lineTo(px + r * 0.35f, py - r * 0.4f)
                                lineTo(px + r * 1.4f, py + r * 0.65f)
                            }
                            drawPath(bolt, color = p.color.copy(alpha = alpha * 0.35f), style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(bolt, color = p.color.copy(alpha = alpha), style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(bolt, color = Color.White.copy(alpha = alpha * 0.9f), style = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    ParticleKind.FOUR_POINT_STAR -> {
                        rotate(degrees = p.spinDeg + t * 120f, pivot = Offset(px, py)) {
                            val star = Path().apply {
                                val inner = r * 0.30f
                                moveTo(px, py - r * 1.55f)
                                lineTo(px + inner, py - inner)
                                lineTo(px + r * 1.55f, py)
                                lineTo(px + inner, py + inner)
                                lineTo(px, py + r * 1.55f)
                                lineTo(px - inner, py + inner)
                                lineTo(px - r * 1.55f, py)
                                lineTo(px - inner, py - inner)
                                close()
                            }
                            drawPath(star, color = p.color.copy(alpha = alpha))
                            drawCircle(color = Color.White.copy(alpha = alpha * 0.88f), radius = r * 0.25f, center = Offset(px, py))
                        }
                    }
                    ParticleKind.HYDRO_DROPLET -> {
                        drawCircle(color = p.color.copy(alpha = alpha * 0.36f), radius = r * 1.65f, center = Offset(px, py))
                        drawCircle(color = p.color.copy(alpha = alpha), radius = r * 0.78f, center = Offset(px, py))
                    }
                    ParticleKind.RING_SPARK -> {
                        drawCircle(
                            color = p.color.copy(alpha = alpha),
                            radius = r * (1.0f + t * 0.55f),
                            center = Offset(px, py),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }
        }

        // 4. Interactive Hover / Holding Charge Ring
        if ((animationsEnabled || isHolding) && hoverHaloExpand > 0.05f) {
            val chargeR = (if (isHolding) 13.5.dp.toPx() else 12.0.dp.toPx()) * hoverHaloExpand
            if (isHolding) {
                drawCircle(
                    color = RoyalGold.copy(alpha = 0.92f),
                    radius = chargeR,
                    center = auraCenter,
                    style = Stroke(width = 1.9.dp.toPx())
                )
                drawCircle(
                    color = electricBlue.copy(alpha = 0.85f),
                    radius = chargeR * 0.76f,
                    center = auraCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            } else {
                drawArc(
                    color = electricBlue.copy(alpha = 0.78f * hoverHaloExpand),
                    startAngle = auraRotation,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = androidx.compose.ui.geometry.Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = electricGold.copy(alpha = 0.82f * hoverHaloExpand),
                    startAngle = counterRotation + 180f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = androidx.compose.ui.geometry.Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 5. Electric Thunder & Plasma Shockwaves on Click (Blue & Gold Lightning Strikes!)
        if (rippleProgress.value < 1f) {
            val p = rippleProgress.value
            val r1 = (4.dp.toPx() + 26.dp.toPx() * p)
            drawCircle(
                color = electricBlue.copy(alpha = (1f - p) * 0.90f),
                radius = r1,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.3.dp.toPx() * (1f - p * 0.5f))
            )
            if (animationsEnabled && p > 0.08f) {
                val p2 = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                val r2 = (2.dp.toPx() + 20.dp.toPx() * p2)
                drawCircle(
                    color = electricGold.copy(alpha = (1f - p2) * 0.84f),
                    radius = r2,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.7.dp.toPx())
                )
            }
            if (animationsEnabled) {
                val boltLen = (8.dp.toPx() + 24.dp.toPx() * p)
                val boltAlpha = (1f - p)
                for (k in 0 until 8) {
                    val strikeAngle = (k * 45.0 + rippleToken * 19.0) * PI / 180.0
                    val isBlueBolt = k % 2 == 0
                    drawRadialStrikeBolt(
                        origin = Offset(xPx, yPx),
                        angleRad = strikeAngle,
                        length = boltLen,
                        jitterAmpPx = 3.2.dp.toPx(),
                        boltColor = if (isBlueBolt) electricBlue else electricGold,
                        coreColor = if (isBlueBolt) PneumaIce else paleGold,
                        strokePx = 1.35.dp.toPx(),
                        alpha = boltAlpha,
                        seed = boltTick * 13 + k * 71 + rippleToken * 37
                    )
                }
            }
        }

        // 6. Foreground Crystal Cursor Shapes (Both ARROW & HAND and utility cursors have kinetic motion!)
        val moveScaleBoost = 1f + moveEnergy * 0.07f
        val scale = 1.15f * density * hoverScale * moveScaleBoost
        val outlineColor = if (isHolding) RoyalGold else Color(0xFF030A18)
        when (shape) {
            CursorShape.ARROW -> {
                rotate(degrees = cursorTilt, pivot = Offset(xPx, yPx)) {
                    val arrow = Path().apply {
                        moveTo(xPx, yPx)
                        lineTo(xPx, yPx + 18.5f * scale)
                        lineTo(xPx + 4.7f * scale, yPx + 14.0f * scale)
                        lineTo(xPx + 8.3f * scale, yPx + 21.2f * scale)
                        lineTo(xPx + 11.1f * scale, yPx + 19.7f * scale)
                        lineTo(xPx + 7.5f * scale, yPx + 12.8f * scale)
                        lineTo(xPx + 13.6f * scale, yPx + 12.3f * scale)
                        close()
                    }
                    // Electric outer rim glow when moving
                    if (animationsEnabled) {
                        drawPath(
                            arrow,
                            color = (if (isHolding) electricGold else electricBlue).copy(alpha = 0.35f + moveEnergy * 0.45f),
                            style = Stroke(width = 4.6f * scale, join = StrokeJoin.Round)
                        )
                    }
                    drawPath(arrow, color = outlineColor, style = Stroke(width = 2.8f * scale, join = StrokeJoin.Round))
                    drawPath(
                        path = arrow,
                        brush = Brush.linearGradient(
                            colors = if (isHolding) {
                                listOf(paleGold, electricGold, PneumaIce)
                            } else {
                                listOf(Color.White, PneumaIce, Color(0xFFBAE6FD))
                            },
                            start = Offset(xPx, yPx),
                            end = Offset(xPx + 13f * scale, yPx + 20f * scale)
                        )
                    )
                    // Inner faceted crystal highlight
                    val facet = Path().apply {
                        moveTo(xPx + 1.2f * scale, yPx + 2.4f * scale)
                        lineTo(xPx + 1.2f * scale, yPx + 13.6f * scale)
                        lineTo(xPx + 4.3f * scale, yPx + 10.7f * scale)
                        lineTo(xPx + 9.6f * scale, yPx + 10.3f * scale)
                        close()
                    }
                    drawPath(
                        path = facet,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.72f), electricBlue.copy(alpha = 0.28f)),
                            startY = yPx,
                            endY = yPx + 14f * scale
                        )
                    )
                    // Charged Blue & Gold lightning crest gem
                    drawCircle(color = if (isHolding) electricGold else electricBlue, radius = 1.95f * scale, center = Offset(xPx + 2.4f * scale, yPx + 4.6f * scale))
                    drawCircle(color = if (isHolding) Color.White else RoyalGold, radius = 0.95f * scale, center = Offset(xPx + 2.4f * scale, yPx + 4.6f * scale))
                }
            }

            CursorShape.HAND -> {
                rotate(degrees = cursorTilt * 0.88f, pivot = Offset(xPx, yPx)) {
                    val hand = Path().apply {
                        moveTo(xPx, yPx)
                        lineTo(xPx - 1.5f * scale, yPx + 1.2f * scale)
                        lineTo(xPx - 1.5f * scale, yPx + 9.5f * scale)
                        lineTo(xPx - 4.8f * scale, yPx + 7.2f * scale)
                        lineTo(xPx - 6.4f * scale, yPx + 8.8f * scale)
                        lineTo(xPx - 2.2f * scale, yPx + 15.5f * scale)
                        lineTo(xPx - 0.5f * scale, yPx + 19.2f * scale)
                        lineTo(xPx + 8.2f * scale, yPx + 19.2f * scale)
                        lineTo(xPx + 9.8f * scale, yPx + 14.2f * scale)
                        lineTo(xPx + 9.8f * scale, yPx + 8.0f * scale)
                        lineTo(xPx + 7.5f * scale, yPx + 7.2f * scale)
                        lineTo(xPx + 5.2f * scale, yPx + 6.5f * scale)
                        lineTo(xPx + 2.2f * scale, yPx + 6.2f * scale)
                        lineTo(xPx + 2.2f * scale, yPx + 1.2f * scale)
                        close()
                    }
                    if (animationsEnabled) {
                        drawPath(
                            hand,
                            color = (if (moveEnergy > 0.25f) electricGold else electricBlue).copy(alpha = 0.42f + moveEnergy * 0.40f),
                            style = Stroke(width = 4.4f * scale, join = StrokeJoin.Round)
                        )
                    }
                    drawPath(hand, color = outlineColor, style = Stroke(width = 2.5f * scale, join = StrokeJoin.Round))
                    drawPath(
                        path = hand,
                        brush = Brush.verticalGradient(
                            colors = if (isHolding) {
                                listOf(paleGold, electricGold, PneumaIce)
                            } else {
                                listOf(Color.White, PneumaIce, Color(0xFFBAE6FD))
                            },
                            startY = yPx,
                            endY = yPx + 19f * scale
                        )
                    )
                    // Dual Blue + Gold spark tip on pointing finger
                    drawCircle(color = electricBlue, radius = 1.9f * scale, center = Offset(xPx + 0.35f * scale, yPx + 1.2f * scale))
                    drawCircle(color = RoyalGold, radius = 0.9f * scale, center = Offset(xPx + 0.35f * scale, yPx + 1.2f * scale))
                }
            }

            CursorShape.TEXT -> {
                val halfH = 9.5f * scale
                val serif = 3.8f * scale
                drawLine(outlineColor, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                drawLine(outlineColor, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.9f * scale, cap = StrokeCap.Round)
                drawLine(outlineColor, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.9f * scale, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 1.6f * scale, cap = StrokeCap.Round)
                drawLine(electricBlue, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scale, cap = StrokeCap.Round)
                drawLine(electricGold, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scale, cap = StrokeCap.Round)
            }

            CursorShape.MOVE -> {
                rotate(degrees = cursorTilt * 0.5f, pivot = Offset(xPx, yPx)) {
                    val arm = 8.5f * scale
                    drawLine(outlineColor, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                    drawLine(outlineColor, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                    drawLine(electricBlue, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                    drawLine(electricGold, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                    drawCircle(Color.White, radius = 2.0f * scale, center = Offset(xPx, yPx))
                }
            }

            CursorShape.RESIZE -> {
                val d = 7.5f * scale
                drawLine(outlineColor, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scale, cap = StrokeCap.Round)
                drawLine(electricGold, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawCircle(electricBlue, radius = 2.1f * scale, center = Offset(xPx - d, yPx - d))
                drawCircle(electricGold, radius = 2.1f * scale, center = Offset(xPx + d, yPx + d))
            }
        }
    }
}
