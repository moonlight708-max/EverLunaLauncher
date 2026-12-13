package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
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
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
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
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure-code Festive Christmas Audio Engine:
 * Crisp sleigh jingle-bell taps and warm holiday music-box chimes
 * on pointer clicks and Trackpad/Cursor summon & dismiss.
 */
private object CursorClickAudioEngine {
    private const val SAMPLE_RATE = 44100
    private val executor = Executors.newSingleThreadExecutor()
    private var leftSlot = 0

    private val leftTracks: List<AudioTrack?> by lazy {
        listOf(1567.98, 1760.00).map { rootHz ->
            createStaticTrack(
                buildJingleBellTapSamples(
                    durationMs = 135,
                    baseHz = rootHz,
                    amplitude = 0.56
                )
            )
        }
    }

    private val rightTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildMusicBoxTwoNoteSamples(
                durationMs = 185,
                firstHz = 1318.51,
                secondHz = 1975.53,
                amplitude = 0.60
            )
        )
    }

    // Festive rising Christmas carillon chime (C5-E5-G5-B5-D6-G6 + sleigh shimmer)
    private val summonTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildFestiveMusicBoxArpeggioSamples(
                durationMs = 840,
                notesHz = listOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1567.98),
                noteSpacingSec = 0.056,
                amplitude = 0.72
            )
        )
    }

    // Gentle descending music-box fade
    private val dismissTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildFestiveMusicBoxArpeggioSamples(
                durationMs = 560,
                notesHz = listOf(1567.98, 1174.66, 987.77, 659.25),
                noteSpacingSec = 0.058,
                amplitude = 0.64
            )
        )
    }

    private fun buildJingleBellTapSamples(
        durationMs: Int,
        baseHz: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val atk = (t / 0.002).coerceIn(0.0, 1.0)
            val env = atk * exp(-t * 36.0) * (if (norm > 0.80) (1.0 - norm) / 0.20 else 1.0)
            // Classic sleigh-bell bright inharmonic ratios + celeste octave
            val bell = sin(2.0 * PI * baseHz * t) * 0.48 +
                sin(2.0 * PI * (baseHz * 1.498) * t) * 0.28 +
                sin(2.0 * PI * (baseHz * 2.38) * t) * 0.16 * exp(-t * 48.0) +
                sin(2.0 * PI * (baseHz * 3.12) * t) * 0.10 * exp(-t * 62.0)
            val sample = (tanh(bell * env * 1.25) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildMusicBoxTwoNoteSamples(
        durationMs: Int,
        firstHz: Double,
        secondHz: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val tail = if (norm > 0.84) ((1.0 - norm) / 0.16).coerceIn(0.0, 1.0) else 1.0
            val env1 = (t / 0.003).coerceIn(0.0, 1.0) * exp(-t * 26.0)
            val dt2 = t - 0.042
            val env2 = if (dt2 > 0.0) (dt2 / 0.003).coerceIn(0.0, 1.0) * exp(-dt2 * 22.0) else 0.0
            val tone = (sin(2.0 * PI * firstHz * t) * 0.45 + sin(2.0 * PI * firstHz * 2.0 * t) * 0.16) * env1 +
                (sin(2.0 * PI * secondHz * t) * 0.52 + sin(2.0 * PI * secondHz * 2.0 * t) * 0.18) * env2
            val sample = (tanh(tone * tail * 1.18) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildFestiveMusicBoxArpeggioSamples(
        durationMs: Int,
        notesHz: List<Double>,
        noteSpacingSec: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val tail = if (norm > 0.80) ((1.0 - norm) / 0.20).coerceIn(0.0, 1.0) else 1.0
            var mix = 0.0
            notesHz.forEachIndexed { idx, freq ->
                val dt = t - idx * noteSpacingSec
                if (dt >= 0.0) {
                    val atk = (dt / 0.005).coerceIn(0.0, 1.0)
                    val dec = exp(-dt * 4.6)
                    val note = sin(2.0 * PI * freq * dt) * 0.34 +
                        sin(2.0 * PI * (freq * 2.0) * dt) * 0.14 * exp(-dt * 8.5) +
                        sin(2.0 * PI * (freq * 3.01) * dt) * 0.06 * exp(-dt * 14.0)
                    mix += note * atk * dec
                }
            }
            // Subtle high sleigh-bell sparkle at onset
            val bellEnv = (t / 0.004).coerceIn(0.0, 1.0) * exp(-t * 14.0)
            mix += (sin(2.0 * PI * 3135.96 * t) * 0.08 + sin(2.0 * PI * 4186.01 * t) * 0.05) * bellEnv
            val sample = (tanh(mix * tail * 1.15) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        return runCatching {
            val bytes = samples.size * 2
            val attrsBuilder = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                attrsBuilder.setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
            }
            val attrs = attrsBuilder.build()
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
                    if (t.state != AudioTrack.STATE_INITIALIZED) return@let
                    if (t.playState != AudioTrack.PLAYSTATE_STOPPED) {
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
        var clickRippleColor by remember { mutableStateOf(ChristmasColors.FrostIce) }

        // Trackpad floating position in dp
        var padXDp by remember { mutableFloatStateOf((screenWidthDp - settings.trackpadWidthDp - 16f).coerceAtLeast(0f)) }
        var padYDp by remember { mutableFloatStateOf((screenHeightDp - settings.trackpadHeightDp - 56f).coerceAtLeast(0f)) }

        // Trackpad & Cursor appear/disappear transition + Christmas snow-magic FX states
        var hasInitializedToggle by remember { mutableStateOf(false) }
        var lastKnownTrackpadEnabled by remember { mutableStateOf(settings.isTrackpadEnabled) }
        val trackpadPresence = remember { Animatable(if (settings.isTrackpadEnabled) 1f else 0f) }
        val trackpadScreenFxProgress = remember { Animatable(1f) }
        var trackpadIsAppearing by remember { mutableStateOf(settings.isTrackpadEnabled) }
        var trackpadFxToken by remember { mutableIntStateOf(0) }

        val shouldShowCursor = settings.isCursorVisible && settings.isTrackpadEnabled
        var hasInitializedCursorToggle by remember { mutableStateOf(false) }
        var lastKnownCursorVisible by remember { mutableStateOf(shouldShowCursor) }
        val cursorPresence = remember { Animatable(if (shouldShowCursor) 1f else 0f) }
        val cursorScreenFxProgress = remember { Animatable(1f) }
        var cursorIsAppearing by remember { mutableStateOf(shouldShowCursor) }
        var cursorFxToken by remember { mutableIntStateOf(0) }
        var cursorFxAnchorPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }

        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(0f, (screenWidthDp - settings.trackpadWidthDp).coerceAtLeast(0f))
            padYDp = padYDp.coerceIn(0f, (screenHeightDp - settings.trackpadHeightDp).coerceAtLeast(0f))
        }

        // Orchestrate trackpad appear/vanish animation, Christmas Star & Snowfall FX, and music-box audio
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
            trackpadIsAppearing = appearing
            trackpadFxToken++

            if (settings.cursorSoundEnabled) {
                if (appearing) {
                    CursorClickAudioEngine.playTrackpadSummon()
                } else {
                    CursorClickAudioEngine.playTrackpadDismiss()
                }
            }

            if (settings.cursorAnimationEnabled) {
                launch {
                    trackpadScreenFxProgress.snapTo(0f)
                    trackpadScreenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (appearing) 960 else 660,
                            easing = LinearEasing
                        )
                    )
                }
            } else {
                trackpadScreenFxProgress.snapTo(1f)
            }

            if (!settings.cursorAnimationEnabled) {
                trackpadPresence.snapTo(if (appearing) 1f else 0f)
                return@LaunchedEffect
            }

            if (appearing) {
                trackpadPresence.snapTo(0.01f)
                delay(90L)
                trackpadPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 270f)
                )
            } else {
                trackpadPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }

        // Orchestrate cursor appear/vanish animation & Winter Starbeam FX
        LaunchedEffect(shouldShowCursor) {
            if (!hasInitializedCursorToggle) {
                hasInitializedCursorToggle = true
                lastKnownCursorVisible = shouldShowCursor
                cursorPresence.snapTo(if (shouldShowCursor) 1f else 0f)
                return@LaunchedEffect
            }
            if (lastKnownCursorVisible == shouldShowCursor) return@LaunchedEffect
            lastKnownCursorVisible = shouldShowCursor

            cursorIsAppearing = shouldShowCursor
            cursorFxAnchorPx = Offset(cursorXpx, cursorYpx)
            cursorFxToken++

            if (settings.cursorAnimationEnabled) {
                launch {
                    cursorScreenFxProgress.snapTo(0f)
                    cursorScreenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (shouldShowCursor) 920 else 940,
                            easing = LinearEasing
                        )
                    )
                }
            } else {
                cursorScreenFxProgress.snapTo(1f)
            }

            if (!settings.cursorAnimationEnabled) {
                cursorPresence.snapTo(if (shouldShowCursor) 1f else 0f)
                return@LaunchedEffect
            }

            if (shouldShowCursor) {
                cursorPresence.snapTo(0.01f)
                delay(95L)
                cursorPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = 310f)
                )
            } else {
                cursorPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing)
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

        val padCenterPxNow = Offset(
            x = (padXDp + settings.trackpadWidthDp * 0.5f) * density.density,
            y = (padYDp + settings.trackpadHeightDp * 0.5f) * density.density
        )

        if (settings.isTrackpadEnabled || trackpadPresence.value > 0.015f) {
            VirtualTrackpadOverlay(
                xDp = padXDp,
                yDp = padYDp,
                widthDp = settings.trackpadWidthDp,
                heightDp = settings.trackpadHeightDp,
                presence = trackpadPresence.value,
                isAppearing = trackpadIsAppearing,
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
                    clickRippleColor = ChristmasColors.FrostIce
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchClick(desktopRootView, cursorXpx, cursorYpx)
                },
                onRightClick = {
                    clickRippleColor = ChristmasColors.SantaCrimson
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playRightClick()
                    PcTouchInjector.dispatchRightClickLongPress(desktopRootView, cursorXpx, cursorYpx, scope)
                },
                onLeftButtonDown = {
                    clickRippleColor = ChristmasColors.StarGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onLeftButtonUp = { downTime ->
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, cursorYpx)
                },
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
            LaunchedEffect(Unit) {
                isCursorHolding = false
            }
        }

        // Screen-Wide Christmas Wreath & Snowfall Summon / Dismiss Overlay for Trackpad
        if (settings.cursorAnimationEnabled && trackpadScreenFxProgress.value < 1f) {
            TrackpadScreenChristmasOverlay(
                progress = trackpadScreenFxProgress.value,
                isAppear = trackpadIsAppearing,
                fxToken = trackpadFxToken,
                padCenterPx = padCenterPxNow
            )
        }

        // Screen-Wide Winter Starbeam & Blizzard Swirl Summon / Dismiss Overlay for Cursor
        if (settings.cursorAnimationEnabled && cursorScreenFxProgress.value < 1f) {
            CursorScreenChristmasOverlay(
                progress = cursorScreenFxProgress.value,
                isAppear = cursorIsAppearing,
                fxToken = cursorFxToken,
                cursorPosPx = cursorFxAnchorPx
            )
        }

        if (shouldShowCursor || cursorPresence.value > 0.015f) {
            PcCursorOverlay(
                xPx = cursorXpx,
                yPx = cursorYpx,
                velX = cursorVelX,
                velY = cursorVelY,
                shape = cursorShape,
                isHolding = isCursorHolding,
                rippleToken = clickRippleToken,
                rippleColor = clickRippleColor,
                animationsEnabled = settings.cursorAnimationEnabled,
                presence = cursorPresence.value,
                isAppearing = cursorIsAppearing
            )
        }
    }
}

private data class PadSnowRipple(
    val x: Float,
    val y: Float,
    val bornAtMs: Long,
    val isGold: Boolean,
    val radius: Float
)

@Composable
private fun VirtualTrackpadOverlay(
    xDp: Float,
    yDp: Float,
    widthDp: Float,
    heightDp: Float,
    presence: Float,
    isAppearing: Boolean,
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
    val surfaceRipples = remember { mutableStateListOf<PadSnowRipple>() }
    var surfaceFrameMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var lastRippleEmitPos by remember { mutableStateOf<Offset?>(null) }

    var padDragVelX by remember { mutableFloatStateOf(0f) }
    var isDraggingPad by remember { mutableStateOf(false) }
    val padDragTilt by animateFloatAsState(
        targetValue = if (animationsEnabled && isDraggingPad) (padDragVelX * 0.25f).coerceIn(-6.0f, 6.0f) else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 340f),
        label = "pad_drag_tilt"
    )
    var leftBtnPressed by remember { mutableStateOf(false) }
    val leftBtnScale by animateFloatAsState(
        targetValue = if (leftBtnPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "left_btn_scale"
    )

    val isHoldingNow = isDragClickHeld || isTouchpadHolding
    val starGold = ChristmasColors.StarGold
    val frostIce = ChristmasColors.FrostIce
    val santaCrimson = ChristmasColors.SantaCrimson
    val snowWhite = ChristmasColors.SnowWhite

    val padInfinite = rememberInfiniteTransition(label = "trackpad_xmas")
    val padCycle by padInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pad_xmas_cycle"
    )
    val padPulse by padInfinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pad_xmas_pulse"
    )

    LaunchedEffect(surfaceRipples.size, animationsEnabled) {
        if (!animationsEnabled) {
            surfaceRipples.clear()
            return@LaunchedEffect
        }
        while (surfaceRipples.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                surfaceFrameMs = now
                surfaceRipples.removeAll { now - it.bornAtMs >= 460L }
            }
        }
    }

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

    val shapeLabel = when {
        isHoldingNow -> "Noel Hold • Drag"
        else -> when (cursorShape) {
            CursorShape.ARROW -> "Merry Christmas"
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
                val p = presence.coerceIn(0f, 1.15f)
                alpha = presence.coerceIn(0f, 1f)
                cameraDistance = 16f * density.density
                if (isAppearing) {
                    val scale = 0.26f + 0.74f * p
                    scaleX = scale
                    scaleY = scale
                    rotationX = (1f - p.coerceIn(0f, 1f)) * 18f
                    rotationY = (1f - p.coerceIn(0f, 1f)) * -22f
                    rotationZ = (1f - p.coerceIn(0f, 1f)) * 4f + padDragTilt
                    translationY = (1f - p) * with(density) { 18.dp.toPx() }
                } else {
                    val scale = 0.15f + 0.85f * p
                    scaleX = scale
                    scaleY = scale
                    rotationX = (1f - p.coerceIn(0f, 1f)) * -18f
                    rotationZ = (1f - p.coerceIn(0f, 1f)) * 12f + padDragTilt
                    translationX = (1f - p) * with(density) { 26.dp.toPx() }
                    translationY = (1f - p) * with(density) { -28.dp.toPx() }
                }
            }
            .size(width = liveWidthDp.dp, height = liveHeightDp.dp)
            .shadow(22.dp, RoundedCornerShape(14.dp), ambientColor = santaCrimson, spotColor = frostIce)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        ChristmasColors.WinterMidnight.copy(alpha = 0.95f),
                        ChristmasColors.PineVelvet.copy(alpha = 0.94f),
                        ChristmasColors.BerryDeep.copy(alpha = 0.95f)
                    )
                )
            )
            .border(
                width = if (isHoldingNow) 1.8.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    colors = if (isHoldingNow) {
                        listOf(starGold, snowWhite, santaCrimson, frostIce)
                    } else {
                        listOf(santaCrimson, starGold.copy(alpha = 0.9f), frostIce.copy(alpha = 0.9f), ChristmasColors.HollyLeaf.copy(alpha = 0.85f))
                    }
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("virtual_trackpad")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar (Draggable + Size Controls + Hide)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(31.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0A2424).copy(alpha = 0.96f),
                                Color(0xFF133A32).copy(alpha = 0.94f),
                                Color(0xFF3E0F1D).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .pointerInput(density.density) {
                        detectDragGestures(
                            onDragStart = { isDraggingPad = true },
                            onDragEnd = {
                                isDraggingPad = false
                                padDragVelX = 0f
                            },
                            onDragCancel = {
                                isDraggingPad = false
                                padDragVelX = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                padDragVelX = dragAmount.x
                                onMovePad(
                                    dragAmount.x / density.density,
                                    dragAmount.y / density.density,
                                    liveWidthDp,
                                    liveHeightDp
                                )
                            }
                        )
                    }
                    .padding(horizontal = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = if (isHoldingNow) starGold else frostIce,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = shapeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHoldingNow) starGold else if (cursorShape == CursorShape.ARROW) ChristmasColors.CandleGold else frostIce,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                // Controls: Minus (-), Plus (+), Close
                Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 21.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0F2D2F))
                            .border(0.8.dp, frostIce.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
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
                            tint = frostIce,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 21.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF3A121C))
                            .border(0.8.dp, starGold.copy(alpha = 0.75f), RoundedCornerShape(5.dp))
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
                            tint = starGold,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(1.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.12f))
                            .border(0.7.dp, santaCrimson.copy(alpha = 0.65f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onHideTrackpad)
                            .testTag("trackpad_hide_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide Trackpad", tint = snowWhite, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Festive Candy-Cane & Gold Garland Divider
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp)
            ) {
                val segW = 10.dp.toPx()
                val count = (size.width / segW).toInt() + 2
                for (i in 0 until count) {
                    val col = when (i % 3) {
                        0 -> santaCrimson
                        1 -> snowWhite
                        else -> ChristmasColors.HollyLeaf
                    }
                    drawRect(
                        color = col.copy(alpha = 0.90f),
                        topLeft = Offset(i * segW, 0f),
                        size = Size(segW, size.height)
                    )
                }
            }

            // Middle Touch Surface + Right Scroll Strip
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Touchpad Surface
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                colors = if (isHoldingNow) {
                                    listOf(
                                        Color(0xFF4C1423).copy(alpha = 0.92f),
                                        Color(0xFF14352F).copy(alpha = 0.95f),
                                        Color(0xFF07171C).copy(alpha = 0.97f)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF153B38).copy(alpha = 0.90f),
                                        Color(0xFF0B2428).copy(alpha = 0.94f),
                                        Color(0xFF051319).copy(alpha = 0.96f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = if (isHoldingNow) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isHoldingNow) {
                                    listOf(starGold, santaCrimson, frostIce)
                                } else {
                                    listOf(frostIce.copy(alpha = 0.65f), starGold.copy(alpha = 0.68f))
                                }
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .pointerInput(sensitivity, animationsEnabled) {
                            val slop = viewConfiguration.touchSlop * 1.35f
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downTimeMs = SystemClock.uptimeMillis()
                                var totalMoveDist = 0f
                                var lastPos = down.position
                                activeTouchPos = down.position
                                lastRippleEmitPos = down.position
                                if (animationsEnabled) {
                                    surfaceRipples.add(PadSnowRipple(down.position.x, down.position.y, downTimeMs, isGold = true, radius = 15f))
                                }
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
                                        if (animationsEnabled) {
                                            val prevRipple = lastRippleEmitPos
                                            if (prevRipple == null || hypot((primary.position.x - prevRipple.x).toDouble(), (primary.position.y - prevRipple.y).toDouble()) >= 14.0) {
                                                lastRippleEmitPos = primary.position
                                                surfaceRipples.add(
                                                    PadSnowRipple(
                                                        x = primary.position.x,
                                                        y = primary.position.y,
                                                        bornAtMs = SystemClock.uptimeMillis(),
                                                        isGold = (surfaceRipples.size % 2 == 0) || isHoldingThisGesture,
                                                        radius = 11f
                                                    )
                                                )
                                                if (surfaceRipples.size > 18) surfaceRipples.removeAt(0)
                                            }
                                        }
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
                                    lastRippleEmitPos = null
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
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Gentle indoor falling snow motes inside the trackpad surface
                        val padT = padCycle / 100f
                        for (sf in 0 until 14) {
                            val sxSeed = (xmasDet(sf * 23 + 9) * 0.5f + 0.5f)
                            val sySeed = (xmasDet(sf * 31 + 17) * 0.5f + 0.5f)
                            val sway = sin(padT * 2f * PI + sf * 1.4f).toFloat() * 8.dp.toPx()
                            val x = sxSeed * size.width + sway
                            val y = ((sySeed + padT * (1f + (sf % 2))) % 1f) * size.height
                            if (sf % 3 == 0) {
                                drawSnowflakeCrystal(
                                    center = Offset(x, y),
                                    radius = 3.2.dp.toPx(),
                                    rotationDeg = padT * 180f + sf * 30f,
                                    color = snowWhite,
                                    alpha = 0.28f,
                                    detailed = false
                                )
                            } else {
                                drawCircle(
                                    color = (if (sf % 4 == 1) starGold else frostIce).copy(alpha = 0.24f),
                                    radius = 1.4.dp.toPx(),
                                    center = Offset(x, y)
                                )
                            }
                        }

                        // Rotating Christmas Wreath & Snowflake Watermark in Center
                        val padCenter = Offset(size.width * 0.5f, size.height * 0.5f)
                        val wreathR = minOf(size.width, size.height) * 0.36f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    frostIce.copy(alpha = 0.14f * padPulse),
                                    starGold.copy(alpha = 0.09f * padPulse),
                                    Color.Transparent
                                ),
                                center = padCenter,
                                radius = wreathR * 1.45f
                            ),
                            radius = wreathR * 1.45f,
                            center = padCenter
                        )
                        drawChristmasWreathSeal(
                            center = padCenter,
                            radius = wreathR,
                            rotationDeg = padCycle * 3.6f,
                            alpha = 0.36f * padPulse,
                            strokePx = 1.15.dp.toPx()
                        )

                        // Expanding Frost Snowflake Ripples along finger slide
                        if (animationsEnabled && surfaceRipples.isNotEmpty()) {
                            val nowMs = surfaceFrameMs
                            surfaceRipples.forEach { sp ->
                                val t = ((nowMs - sp.bornAtMs).toFloat() / 460f).coerceIn(0f, 1f)
                                val a = (1f - t) * 0.76f
                                val col = if (sp.isGold) starGold else frostIce
                                drawCircle(
                                    color = col.copy(alpha = a),
                                    radius = (sp.radius * (0.35f + t * 1.55f)).dp.toPx(),
                                    center = Offset(sp.x, sp.y),
                                    style = Stroke(width = 1.25.dp.toPx() * (1f - t * 0.45f))
                                )
                                drawSnowflakeCrystal(
                                    center = Offset(sp.x, sp.y),
                                    radius = (sp.radius * 0.42f * (1f - t * 0.35f)).dp.toPx(),
                                    rotationDeg = t * 120f,
                                    color = snowWhite,
                                    alpha = a * 0.85f,
                                    detailed = true
                                )
                            }
                        }

                        // Active Touch Snowflake & Starburst Halo
                        val touchPt = activeTouchPos
                        if (animationsEnabled && touchPt != null) {
                            val auraR = 30.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.36f),
                                        frostIce.copy(alpha = 0.32f),
                                        santaCrimson.copy(alpha = 0.18f),
                                        Color.Transparent
                                    ),
                                    center = touchPt,
                                    radius = auraR
                                ),
                                radius = auraR,
                                center = touchPt
                            )
                            drawSnowflakeCrystal(
                                center = touchPt,
                                radius = 14.dp.toPx(),
                                rotationDeg = padCycle * 5.0f,
                                color = snowWhite,
                                alpha = 0.85f,
                                detailed = true
                            )
                            drawChristmasStar(
                                center = touchPt,
                                radius = 6.2.dp.toPx(),
                                rotationDeg = -padCycle * 5.0f,
                                color = starGold,
                                alpha = 0.94f
                            )
                        }
                    }
                    Text(
                        text = if (isHoldingNow) "HOLD ACTIVE • Slide to drag" else "Slide • Tap click • Hold drag",
                        fontSize = 9.sp,
                        fontWeight = if (isHoldingNow) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isHoldingNow) starGold else ChristmasColors.SnowTint.copy(alpha = 0.62f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    )
                }

                // Vertical Scroll Strip
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0E2B2A).copy(alpha = 0.90f))
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(frostIce.copy(alpha = 0.68f), santaCrimson.copy(alpha = 0.72f))),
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
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Scroll", tint = starGold, modifier = Modifier.size(15.dp))
                }
            }

            // Bottom Action Bar: Left / Drag-Lock / Right / Resize (NO SKILL BUTTON)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .padding(start = 6.dp, end = 4.dp, bottom = 5.dp)
            ) {
                // Left Click
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.15f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = leftBtnScale
                            scaleY = leftBtnScale
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0F2E2F).copy(alpha = 0.94f), Color(0xFF16423D).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, if (leftBtnPressed) starGold else frostIce.copy(alpha = 0.72f), RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                leftBtnPressed = true
                                val dt = onLeftButtonDown()
                                heldDownTime = dt
                                isDragClickHeld = true
                                try {
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })
                                } finally {
                                    leftBtnPressed = false
                                }
                                isDragClickHeld = false
                                onLeftButtonUp(dt)
                                heldDownTime = 0L
                            }
                        }
                        .testTag("trackpad_left_click")
                ) {
                    Text("Left", style = MaterialTheme.typography.labelSmall, color = frostIce, fontWeight = FontWeight.SemiBold)
                }

                // Toggle Drag-Lock button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.75f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isDragClickHeld) starGold.copy(alpha = 0.28f)
                            else Color(0xFF132D2B).copy(alpha = 0.90f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDragClickHeld) starGold else ChristmasColors.HollyLeaf.copy(alpha = 0.55f),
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
                        tint = if (isDragClickHeld) starGold else ChristmasColors.CandleGold,
                        modifier = Modifier.size(14.dp)
                    )
                }

                // Right Click
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.10f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF420E1B).copy(alpha = 0.94f), Color(0xFF561524).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, santaCrimson.copy(alpha = 0.80f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onRightClick)
                        .testTag("trackpad_right_click")
                ) {
                    Text("Right", style = MaterialTheme.typography.labelSmall, color = ChristmasColors.CandleGold, fontWeight = FontWeight.SemiBold)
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
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(frostIce.copy(alpha = 0.88f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(santaCrimson.copy(alpha = 0.88f)))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(starGold))
                        }
                    }
                }
            }
        }

        // Festive Snow Frost Sheen, Corner Holly Sprigs & Gliding Holiday Lights
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val perimeter = 2f * (w + h)
                val arcSpan = perimeter * 0.13f

                fun pointOnPerimeter(distAlong: Float): Offset {
                    val d = ((distAlong % perimeter) + perimeter) % perimeter
                    return when {
                        d <= w -> Offset(d, 1.5.dp.toPx())
                        d <= w + h -> Offset(w - 1.5.dp.toPx(), d - w)
                        d <= 2f * w + h -> Offset(w - (d - w - h), h - 1.5.dp.toPx())
                        else -> Offset(1.5.dp.toPx(), h - (d - 2f * w - h))
                    }
                }

                // Diagonal frost sheen sweep across the trackpad
                val idleSweepPhase = (padCycle % 33.3f) / 33.3f
                val activeSweepNorm = if (presence in 0.08f..0.98f) {
                    ((presence - 0.08f) / 0.90f).coerceIn(0f, 1f)
                } else idleSweepPhase
                val sweepAlpha = if (presence in 0.08f..0.98f) 0.40f else (sin(idleSweepPhase * PI).toFloat() * 0.14f)
                val sweepX = if (isAppearing || presence >= 0.98f) (w + 48.dp.toPx()) * activeSweepNorm - 24.dp.toPx() else w * (1f - activeSweepNorm)
                if (sweepAlpha > 0.01f) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                frostIce.copy(alpha = sweepAlpha * 0.55f),
                                Color.White.copy(alpha = sweepAlpha * 0.82f),
                                starGold.copy(alpha = sweepAlpha * 0.50f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - 36.dp.toPx(), 0f),
                            end = Offset(sweepX + 36.dp.toPx(), h)
                        ),
                        start = Offset(sweepX - 24.dp.toPx(), 0f),
                        end = Offset(sweepX + 24.dp.toPx(), h),
                        strokeWidth = 34.dp.toPx()
                    )
                }

                // Subtle Frosted Snow Drifts on Top Corners
                val snowCornerLeft = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(44.dp.toPx(), 0f)
                    quadraticTo(24.dp.toPx(), 6.dp.toPx(), 0f, 8.dp.toPx())
                    close()
                }
                val snowCornerRight = Path().apply {
                    moveTo(w, 0f)
                    lineTo(w - 44.dp.toPx(), 0f)
                    quadraticTo(w - 24.dp.toPx(), 6.dp.toPx(), w, 8.dp.toPx())
                    close()
                }
                drawPath(snowCornerLeft, color = snowWhite.copy(alpha = 0.24f))
                drawPath(snowCornerRight, color = snowWhite.copy(alpha = 0.24f))

                // Corner Holly Sprigs & Snowflakes
                drawHollySprig(
                    center = Offset(8.dp.toPx(), 6.dp.toPx()),
                    scalePx = 6.2.dp.toPx(),
                    rotationDeg = -25f,
                    alpha = 0.92f
                )
                drawHollySprig(
                    center = Offset(w - 8.dp.toPx(), 6.dp.toPx()),
                    scalePx = 6.2.dp.toPx(),
                    rotationDeg = 25f,
                    alpha = 0.92f
                )
                drawSnowflakeCrystal(
                    center = Offset(4.dp.toPx(), h - 4.dp.toPx()),
                    radius = 4.2.dp.toPx() * padPulse,
                    rotationDeg = padCycle * 3.6f,
                    color = frostIce,
                    alpha = 0.90f
                )
                drawJingleBell(
                    center = Offset(w - 5.dp.toPx(), h - 5.dp.toPx()),
                    radius = 3.6.dp.toPx() * padPulse,
                    tiltDeg = sin(padCycle * 0.25f) * 14f,
                    alpha = 0.92f
                )

                // Gliding Christmas Fairy-Light Ribbons chasing along perimeter
                val gliderCount = 4
                for (arcIdx in 0 until gliderCount) {
                    val isCrimson = arcIdx % 2 == 0
                    val dir = if (isCrimson) 1f else -1f
                    val baseOffset = (padCycle / 100f) * perimeter * dir + arcIdx * (perimeter / gliderCount.toFloat())
                    val path = Path()
                    val segs = 12
                    for (s in 0..segs) {
                        val f = s.toFloat() / segs.toFloat()
                        val pt = pointOnPerimeter(baseOffset + arcSpan * f)
                        if (s == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    val beamCol = when (arcIdx) {
                        0 -> santaCrimson
                        1 -> starGold
                        2 -> ChristmasColors.HollyLeaf
                        else -> frostIce
                    }
                    val alpha = (0.72f + if (isHoldingNow) 0.22f else 0f) * padPulse
                    drawPath(path, color = beamCol.copy(alpha = alpha * 0.28f), style = Stroke(width = 4.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = beamCol.copy(alpha = alpha * 0.92f), style = Stroke(width = 1.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = Color.White.copy(alpha = alpha * 0.92f), style = Stroke(width = 0.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

private enum class XmasParticleKind {
    SNOWFLAKE,
    CHRISTMAS_STAR,
    FROST_BOKEH,
    HOLLY_SPARK
}

private data class XmasTrailParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val bornAtMs: Long,
    val lifeMs: Long = 640L,
    val kind: XmasParticleKind = XmasParticleKind.SNOWFLAKE,
    val spinDeg: Float = 0f
)

private data class FrostRibbonPoint(
    val x: Float,
    val y: Float,
    val bornAtMs: Long
)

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
    animationsEnabled: Boolean,
    presence: Float = 1f,
    isAppearing: Boolean = true
) {
    val rippleProgress = remember { Animatable(1f) }
    val particles = remember { mutableStateListOf<XmasTrailParticle>() }
    val wakePoints = remember { mutableStateListOf<FrostRibbonPoint>() }
    var lastEmitX by remember { mutableFloatStateOf(xPx) }
    var lastEmitY by remember { mutableFloatStateOf(yPx) }
    var frameClockMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var isActivelyMoving by remember { mutableStateOf(false) }

    val isHoverInteractive = shape != CursorShape.ARROW || isHolding
    val hoverScale by animateFloatAsState(
        targetValue = when {
            isHolding -> 0.95f
            animationsEnabled && shape != CursorShape.ARROW -> 1.15f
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
    val rawTilt = if (animationsEnabled && isActivelyMoving && (shape == CursorShape.ARROW || shape == CursorShape.HAND || shape == CursorShape.MOVE)) {
        (velX * 0.55f).coerceIn(-16f, 16f)
    } else 0f
    val cursorTilt by animateFloatAsState(
        targetValue = rawTilt,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 310f),
        label = "cursor_tilt"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_xmas_aura")
    val auraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "xmas_aura_rotation"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "xmas_counter_rotation"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "xmas_aura_pulse"
    )
    val lightCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "xmas_cycle"
    )

    // Smooth Winter Frost & Snowflake Wake Emission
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
        if (dist >= 3.2f) {
            wakePoints.add(FrostRibbonPoint(xPx + 2f, yPx + 3f, now))
            if (wakePoints.size > 24) wakePoints.removeAt(0)
        }
        if (dist >= 8.0f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val palette = listOf(
                ChristmasColors.SnowWhite,
                ChristmasColors.FrostIce,
                ChristmasColors.StarGold,
                ChristmasColors.SantaCrimson
            )
            val color = palette[particles.size % palette.size]
            val kind = when (particles.size % 4) {
                0 -> XmasParticleKind.SNOWFLAKE
                1 -> XmasParticleKind.CHRISTMAS_STAR
                2 -> XmasParticleKind.FROST_BOKEH
                else -> XmasParticleKind.HOLLY_SPARK
            }
            val driftAngle = atan2(velY.toDouble(), velX.toDouble()) + PI + ((particles.size % 5) - 2) * 0.42
            val driftSpeed = (0.38f + (speedNow * 0.036f)).coerceAtMost(1.6f)
            particles.add(
                XmasTrailParticle(
                    x = xPx + 3f,
                    y = yPx + 5f,
                    vx = cos(driftAngle).toFloat() * driftSpeed,
                    vy = sin(driftAngle).toFloat() * driftSpeed + 0.16f,
                    radius = when (kind) {
                        XmasParticleKind.SNOWFLAKE -> 5.2f
                        XmasParticleKind.CHRISTMAS_STAR -> 4.2f
                        XmasParticleKind.FROST_BOKEH -> 4.4f
                        XmasParticleKind.HOLLY_SPARK -> 3.6f
                    },
                    color = color,
                    bornAtMs = now,
                    lifeMs = 680L,
                    kind = kind,
                    spinDeg = (particles.size * 41) % 360f
                )
            )
            if (particles.size > 40) particles.removeAt(0)
        }
        delay(135L)
        isActivelyMoving = false
    }

    // Snowflake & Golden Starburst on Click
    LaunchedEffect(rippleToken) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                val sparkCount = 16
                for (i in 0 until sparkCount) {
                    val angle = (i * (360.0 / sparkCount.toDouble())) * PI / 180.0
                    val burstSpeed = if (i % 2 == 0) 2.25f else 1.40f
                    val sparkColor = when (i % 3) {
                        0 -> ChristmasColors.SnowWhite
                        1 -> ChristmasColors.StarGold
                        else -> ChristmasColors.SantaCrimson
                    }
                    particles.add(
                        XmasTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * burstSpeed,
                            vy = sin(angle).toFloat() * burstSpeed,
                            radius = if (i % 2 == 0) 5.0f else 3.6f,
                            color = sparkColor,
                            bornAtMs = now,
                            lifeMs = 560L,
                            kind = when (i % 3) {
                                0 -> XmasParticleKind.SNOWFLAKE
                                1 -> XmasParticleKind.CHRISTMAS_STAR
                                else -> XmasParticleKind.FROST_BOKEH
                            },
                            spinDeg = (i * (360f / sparkCount))
                        )
                    )
                }
                while (particles.size > 52) particles.removeAt(0)
            }
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 480))
        }
    }

    LaunchedEffect(particles.size, wakePoints.size, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (particles.isNotEmpty() || wakePoints.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameClockMs = now
                particles.removeAll { now - it.bornAtMs >= it.lifeMs }
                wakePoints.removeAll { now - it.bornAtMs >= 360L }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val now = frameClockMs
        val starGold = ChristmasColors.StarGold
        val frostIce = ChristmasColors.FrostIce
        val santaCrimson = ChristmasColors.SantaCrimson
        val snowWhite = ChristmasColors.SnowWhite
        val hollyGreen = ChristmasColors.HollyLeaf

        val pClamped = presence.coerceIn(0f, 1.15f)
        val pUnit = presence.coerceIn(0f, 1f)
        val cursorAnimAlpha = if (isAppearing) (pUnit / 0.45f).coerceIn(0f, 1f) else pUnit
        val cursorAnimScale = if (isAppearing) (0.24f + 0.76f * pClamped) else (0.16f + 0.84f * pUnit)
        val cursorAnimTwistDeg = if (isAppearing) (1f - pUnit) * -22f else (1f - pUnit) * 28f

        val auraCenter = when (shape) {
            CursorShape.ARROW -> Offset(xPx + 4.8f * density, yPx + 8.5f * density)
            CursorShape.HAND -> Offset(xPx + 2.0f * density, yPx + 8.5f * density)
            else -> Offset(xPx, yPx)
        }

        // 0. Localized Cursor Appear (Peppermint Swirl) & Disappear (Frost Crystal Dissolve)
        if (animationsEnabled && pUnit in 0.02f..0.98f) {
            if (isAppearing) {
                val portalR = (36.dp.toPx() * (1f - pUnit * 0.68f)).coerceAtLeast(6.dp.toPx())
                val fxAlpha = sin(pUnit * PI).toFloat() * 0.96f
                for (arm in 0 until 6) {
                    val arcCol = when (arm % 3) {
                        0 -> santaCrimson
                        1 -> snowWhite
                        else -> starGold
                    }
                    drawArc(
                        color = arcCol.copy(alpha = fxAlpha * 0.92f),
                        startAngle = arm * 60f + pUnit * 280f,
                        sweepAngle = 40f,
                        useCenter = false,
                        topLeft = Offset(auraCenter.x - portalR, auraCenter.y - portalR),
                        size = Size(portalR * 2f, portalR * 2f),
                        style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                drawJingleBell(
                    center = Offset(auraCenter.x, auraCenter.y - portalR * 0.4f),
                    radius = 3.2.dp.toPx(),
                    tiltDeg = sin(pUnit * 12f) * 20f,
                    alpha = fxAlpha * 0.90f
                )
            } else {
                val vanishT = 1f - pUnit
                val easedV = 1f - (1f - vanishT) * (1f - vanishT)
                val vanishAlpha = (1f - vanishT) * 0.95f
                drawSnowflakeCrystal(
                    center = auraCenter,
                    radius = 10.dp.toPx() + 26.dp.toPx() * easedV,
                    rotationDeg = vanishT * 125f,
                    color = frostIce,
                    alpha = vanishAlpha * 0.90f,
                    detailed = true
                )
                for (s in 0 until 8) {
                    val ang = (s * 45.0 + vanishT * 70.0) * PI / 180.0
                    val dist = 8.dp.toPx() + 28.dp.toPx() * easedV
                    val sx = auraCenter.x + cos(ang).toFloat() * dist
                    val sy = auraCenter.y + sin(ang).toFloat() * dist - vanishT * 12.dp.toPx()
                    drawFrostBokeh(
                        center = Offset(sx, sy),
                        radius = 3.2.dp.toPx(),
                        color = if (s % 2 == 0) hollyGreen else frostIce,
                        alpha = vanishAlpha * 0.86f
                    )
                }
            }
        }

        // 1. Festive Winter Snowflake Halo & Holiday Arcs
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            val baseAuraRadius = when {
                isHolding -> 19.5.dp.toPx()
                isHoverInteractive -> 18.0.dp.toPx()
                else -> 16.0.dp.toPx()
            }
            val dynamicRadius = (baseAuraRadius * auraPulse + (moveEnergy * 3.5.dp.toPx())) * cursorAnimScale
            val auraIntensity = (if (isHolding) 1.0f else if (isHoverInteractive) 0.94f else (0.78f + moveEnergy * 0.22f)) * cursorAnimAlpha

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        snowWhite.copy(alpha = 0.24f * auraIntensity),
                        frostIce.copy(alpha = 0.24f * auraIntensity),
                        santaCrimson.copy(alpha = 0.14f * auraIntensity),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = (dynamicRadius * 1.72f).coerceAtLeast(1f)
                ),
                radius = (dynamicRadius * 1.72f).coerceAtLeast(1f),
                center = auraCenter
            )

            drawChristmasWreathSeal(
                center = auraCenter,
                radius = dynamicRadius * 1.08f,
                rotationDeg = auraRotation * 0.45f + cursorAnimTwistDeg,
                alpha = (0.36f + moveEnergy * 0.24f) * cursorAnimAlpha,
                strokePx = 0.90.dp.toPx()
            )

            // Rotating Crimson-Gold & Frost-Ice Arcs
            for (arcIdx in 0 until 3) {
                val startAng = auraRotation + arcIdx * 120f + cursorAnimTwistDeg
                val arcR = dynamicRadius * 1.02f
                val col = when (arcIdx) {
                    0 -> santaCrimson
                    1 -> starGold
                    else -> hollyGreen
                }
                drawArc(
                    color = col.copy(alpha = auraIntensity * 0.88f),
                    startAngle = startAng,
                    sweepAngle = 70f + moveEnergy * 18f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - arcR, auraCenter.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = (1.55f + moveEnergy * 0.3f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
            for (arcIdx in 0 until 3) {
                val startAng = counterRotation + arcIdx * 120f + 45f - cursorAnimTwistDeg
                val arcR = dynamicRadius * 0.86f
                drawArc(
                    color = frostIce.copy(alpha = auraIntensity * 0.85f),
                    startAngle = startAng,
                    sweepAngle = 60f + moveEnergy * 16f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - arcR, auraCenter.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = (1.25f + moveEnergy * 0.25f).dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting Crystalline Snowflakes & Golden Christmas Stars
            for (n in 0 until 4) {
                val angleRad = (auraRotation * 1.25f + cursorAnimTwistDeg + n * 90f) * PI / 180.0
                val nr = dynamicRadius * 1.12f
                val pt = Offset(auraCenter.x + cos(angleRad).toFloat() * nr, auraCenter.y + sin(angleRad).toFloat() * nr)
                if (n % 2 == 0) {
                    drawSnowflakeCrystal(
                        center = pt,
                        radius = 3.6.dp.toPx(),
                        rotationDeg = counterRotation * 1.4f + n * 35f,
                        color = snowWhite,
                        alpha = 0.94f * cursorAnimAlpha
                    )
                } else {
                    drawChristmasStar(
                        center = pt,
                        radius = 2.8.dp.toPx(),
                        rotationDeg = counterRotation * 1.6f + n * 45f,
                        color = starGold,
                        alpha = 0.94f * cursorAnimAlpha
                    )
                }
            }
        }

        // 2. Silky Winter Frost & Santa-Gold Ribbon Wake behind Movement
        if (animationsEnabled && wakePoints.size >= 2 && cursorAnimAlpha > 0.05f) {
            val tailAge = ((now - wakePoints.last().bornAtMs).toFloat() / 360f).coerceIn(0f, 1f)
            val wakeAlpha = (1f - tailAge) * 0.94f * cursorAnimAlpha
            if (wakeAlpha > 0.03f) {
                val countMinusOne = (wakePoints.size - 1).coerceAtLeast(1).toFloat()
                var prevFrost = Offset.Zero
                var prevCrimson = Offset.Zero
                var prevCore = Offset.Zero
                for (i in wakePoints.indices) {
                    val pt = wakePoints[i]
                    val prev = wakePoints[(i - 1).coerceAtLeast(0)]
                    val dx = pt.x - prev.x
                    val dy = pt.y - prev.y
                    val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val nx = -dy / segLen
                    val ny = dx / segLen
                    val progress = i.toFloat() / countMinusOne
                    val wave = sin(i * 0.85f + lightCycle * 0.35f) * (2.5f * density * progress)

                    val curFrost = Offset(pt.x + nx * wave, pt.y + ny * wave)
                    val curCrimson = Offset(pt.x - nx * wave, pt.y - ny * wave)
                    val curCore = Offset(pt.x, pt.y)
                    if (i > 0) {
                        val segAlpha = wakeAlpha * (0.16f + 0.84f * progress * progress)
                        val wFactor = 0.28f + 0.72f * progress
                        drawLine(frostIce.copy(alpha = segAlpha * 0.32f), prevFrost, curFrost, strokeWidth = 5.2f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(frostIce.copy(alpha = segAlpha * 0.92f), prevFrost, curFrost, strokeWidth = 1.75f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(santaCrimson.copy(alpha = segAlpha * 0.26f), prevCrimson, curCrimson, strokeWidth = 4.6f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(starGold.copy(alpha = segAlpha * 0.86f), prevCrimson, curCrimson, strokeWidth = 1.5f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = segAlpha * 0.84f), prevCore, curCore, strokeWidth = 0.95f * density * wFactor, cap = StrokeCap.Round)
                    }
                    prevFrost = curFrost
                    prevCrimson = curCrimson
                    prevCore = curCore
                }
            }
        }

        // 3. Falling Snowflakes, Stars, Frost Bokeh & Holly Sparks Trail
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            particles.forEach { p ->
                val t = ((now - p.bornAtMs).toFloat() / p.lifeMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val alpha = (1f - t) * 0.94f * cursorAnimAlpha
                val px = p.x + p.vx * (eased * 34f * density)
                val py = p.y + p.vy * (eased * 34f * density)
                val r = p.radius * density * (1f - t * 0.32f)

                when (p.kind) {
                    XmasParticleKind.SNOWFLAKE -> {
                        drawSnowflakeCrystal(
                            center = Offset(px, py),
                            radius = r * 1.1f,
                            rotationDeg = p.spinDeg + t * 120f,
                            color = p.color,
                            alpha = alpha,
                            detailed = true
                        )
                    }
                    XmasParticleKind.CHRISTMAS_STAR -> {
                        drawChristmasStar(
                            center = Offset(px, py),
                            radius = r,
                            rotationDeg = p.spinDeg + t * 140f,
                            color = p.color,
                            alpha = alpha
                        )
                    }
                    XmasParticleKind.FROST_BOKEH -> {
                        drawFrostBokeh(
                            center = Offset(px, py),
                            radius = r * 1.12f,
                            color = p.color,
                            alpha = alpha * 0.86f
                        )
                    }
                    XmasParticleKind.HOLLY_SPARK -> {
                        drawCircle(
                            color = (if (p.spinDeg.toInt() % 2 == 0) santaCrimson else hollyGreen).copy(alpha = alpha),
                            radius = r * 0.65f,
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        // Interactive Hover / Hold Ring
        if ((animationsEnabled || isHolding) && hoverHaloExpand > 0.05f && cursorAnimAlpha > 0.02f) {
            val chargeR = (if (isHolding) 13.5.dp.toPx() else 12.0.dp.toPx()) * hoverHaloExpand * cursorAnimScale
            if (isHolding) {
                drawCircle(
                    color = starGold.copy(alpha = 0.92f * cursorAnimAlpha),
                    radius = chargeR,
                    center = auraCenter,
                    style = Stroke(width = 1.9.dp.toPx())
                )
                drawCircle(
                    color = frostIce.copy(alpha = 0.85f * cursorAnimAlpha),
                    radius = chargeR * 0.76f,
                    center = auraCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            } else {
                drawArc(
                    color = frostIce.copy(alpha = 0.78f * hoverHaloExpand * cursorAnimAlpha),
                    startAngle = auraRotation,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = santaCrimson.copy(alpha = 0.82f * hoverHaloExpand * cursorAnimAlpha),
                    startAngle = counterRotation + 180f,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 4. Snowflake & Starlight Click Burst
        if (rippleProgress.value < 1f) {
            val p = rippleProgress.value
            val r1 = 4.dp.toPx() + 28.dp.toPx() * p
            drawCircle(
                color = rippleColor.copy(alpha = (1f - p) * 0.92f),
                radius = r1,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.2.dp.toPx() * (1f - p * 0.5f))
            )
            if (animationsEnabled && p > 0.08f) {
                val p2 = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                val r2 = 2.dp.toPx() + 21.dp.toPx() * p2
                drawCircle(
                    color = starGold.copy(alpha = (1f - p2) * 0.86f),
                    radius = r2,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.5.dp.toPx())
                )
                drawSnowflakeCrystal(
                    center = Offset(xPx, yPx),
                    radius = r2 * 0.85f,
                    rotationDeg = p2 * 145f,
                    color = snowWhite,
                    alpha = (1f - p2) * 0.78f
                )
            }
            if (animationsEnabled) {
                val rayLen = 8.dp.toPx() + 22.dp.toPx() * p
                val rayAlpha = (1f - p) * 0.94f
                val rayCount = 6
                for (k in 0 until rayCount) {
                    val rayAngle = (k * (360.0 / rayCount) + rippleToken * 17.0) * PI / 180.0
                    val endPt = Offset(xPx + cos(rayAngle).toFloat() * rayLen, yPx + sin(rayAngle).toFloat() * rayLen)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = rayAlpha),
                                (if (k % 2 == 0) frostIce else starGold).copy(alpha = rayAlpha * 0.85f),
                                Color.Transparent
                            ),
                            start = Offset(xPx, yPx),
                            end = endPt
                        ),
                        start = Offset(xPx, yPx),
                        end = endPt,
                        strokeWidth = 2.0.dp.toPx() * (1f - p * 0.45f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 5. Foreground Christmas Pointer Shapes
        if (cursorAnimAlpha > 0.02f) {
            val moveScaleBoost = 1f + moveEnergy * 0.06f
            val scaleFactor = 1.15f * density * hoverScale * moveScaleBoost
            val outlineColor = (if (isHolding) starGold else Color(0xFF1F0A14)).copy(alpha = cursorAnimAlpha)
            scale(scale = cursorAnimScale, pivot = Offset(xPx, yPx)) {
                rotate(degrees = cursorAnimTwistDeg, pivot = Offset(xPx, yPx)) {
                    when (shape) {
                        CursorShape.ARROW -> {
                            rotate(degrees = cursorTilt, pivot = Offset(xPx, yPx)) {
                                val arrow = Path().apply {
                                    moveTo(xPx, yPx)
                                    lineTo(xPx + 0.3f * scaleFactor, yPx + 20.6f * scaleFactor)
                                    lineTo(xPx + 4.6f * scaleFactor, yPx + 15.2f * scaleFactor)
                                    lineTo(xPx + 8.6f * scaleFactor, yPx + 22.8f * scaleFactor)
                                    lineTo(xPx + 11.4f * scaleFactor, yPx + 21.0f * scaleFactor)
                                    lineTo(xPx + 7.6f * scaleFactor, yPx + 13.6f * scaleFactor)
                                    lineTo(xPx + 14.8f * scaleFactor, yPx + 11.8f * scaleFactor)
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        arrow,
                                        color = (if (moveEnergy > 0.25f) starGold else frostIce).copy(alpha = (0.46f + moveEnergy * 0.38f) * cursorAnimAlpha),
                                        style = Stroke(width = 4.6f * scaleFactor, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(arrow, color = outlineColor, style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                // Snow-White & Frost-Crystal pointer body
                                drawPath(
                                    path = arrow,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.linearGradient(
                                        colors = if (isHolding) {
                                            listOf(Color.White, starGold, santaCrimson)
                                        } else {
                                            listOf(Color.White, Color(0xFFF0F9FF), Color(0xFFBAE6FD))
                                        },
                                        start = Offset(xPx, yPx),
                                        end = Offset(xPx + 14f * scaleFactor, yPx + 21f * scaleFactor)
                                    )
                                )
                                // Festive Crimson Candy-Cane Inner Stripe on Blade
                                val candyStripe = Path().apply {
                                    moveTo(xPx + 1.4f * scaleFactor, yPx + 3.2f * scaleFactor)
                                    lineTo(xPx + 1.4f * scaleFactor, yPx + 14.6f * scaleFactor)
                                    lineTo(xPx + 4.2f * scaleFactor, yPx + 11.6f * scaleFactor)
                                    lineTo(xPx + 9.2f * scaleFactor, yPx + 10.8f * scaleFactor)
                                    close()
                                }
                                drawPath(
                                    path = candyStripe,
                                    alpha = cursorAnimAlpha * 0.88f,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(santaCrimson, Color(0xFFBE123C)),
                                        startY = yPx + 2f * scaleFactor,
                                        endY = yPx + 15f * scaleFactor
                                    )
                                )
                                // Golden tail highlight
                                drawLine(
                                    color = starGold.copy(alpha = cursorAnimAlpha * 0.95f),
                                    start = Offset(xPx + 5.2f * scaleFactor, yPx + 14.2f * scaleFactor),
                                    end = Offset(xPx + 9.4f * scaleFactor, yPx + 21.2f * scaleFactor),
                                    strokeWidth = 1.5f * scaleFactor,
                                    cap = StrokeCap.Round
                                )

                                // Cute Santa Hat perched on the back ridge (leaves the click tip razor-sharp!)
                                val hatAnchorX = xPx + 7.4f * scaleFactor
                                val hatAnchorY = yPx + 5.4f * scaleFactor
                                val santaCap = Path().apply {
                                    moveTo(hatAnchorX - 4.0f * scaleFactor, hatAnchorY + 1.0f * scaleFactor)
                                    quadraticTo(
                                        hatAnchorX + 0.5f * scaleFactor, hatAnchorY - 6.8f * scaleFactor,
                                        hatAnchorX + 7.2f * scaleFactor, hatAnchorY - 3.6f * scaleFactor
                                    )
                                    quadraticTo(
                                        hatAnchorX + 4.4f * scaleFactor, hatAnchorY + 0.6f * scaleFactor,
                                        hatAnchorX + 4.6f * scaleFactor, hatAnchorY + 2.8f * scaleFactor
                                    )
                                    close()
                                }
                                drawPath(
                                    santaCap,
                                    brush = Brush.linearGradient(
                                        colors = listOf(Color(0xFFEF4444), Color(0xFFB91C1C)),
                                        start = Offset(hatAnchorX, hatAnchorY - 6f * scaleFactor),
                                        end = Offset(hatAnchorX + 5f * scaleFactor, hatAnchorY + 2f * scaleFactor)
                                    ),
                                    alpha = cursorAnimAlpha
                                )
                                drawPath(
                                    santaCap,
                                    color = outlineColor,
                                    style = Stroke(width = 1.0f * scaleFactor, join = StrokeJoin.Round)
                                )
                                // Fluffy snow-white hat brim
                                drawLine(
                                    color = snowWhite.copy(alpha = cursorAnimAlpha),
                                    start = Offset(hatAnchorX - 4.2f * scaleFactor, hatAnchorY + 0.9f * scaleFactor),
                                    end = Offset(hatAnchorX + 4.9f * scaleFactor, hatAnchorY + 2.9f * scaleFactor),
                                    strokeWidth = 2.6f * scaleFactor,
                                    cap = StrokeCap.Round
                                )
                                // Fluffy pom-pom at hat tip
                                drawCircle(
                                    color = snowWhite.copy(alpha = cursorAnimAlpha),
                                    radius = 1.9f * scaleFactor,
                                    center = Offset(hatAnchorX + 7.6f * scaleFactor, hatAnchorY - 3.3f * scaleFactor)
                                )

                                // Mini Golden Jingle Bell / Snowflake Gem near hilt
                                val gemCenter = Offset(xPx + 2.8f * scaleFactor, yPx + 6.4f * scaleFactor)
                                drawSnowflakeCrystal(
                                    center = gemCenter,
                                    radius = 2.3f * scaleFactor,
                                    rotationDeg = auraRotation * 0.35f,
                                    color = starGold,
                                    alpha = cursorAnimAlpha,
                                    detailed = false
                                )
                            }
                        }

                        CursorShape.HAND -> {
                            rotate(degrees = cursorTilt * 0.88f, pivot = Offset(xPx, yPx)) {
                                val hand = Path().apply {
                                    moveTo(xPx, yPx)
                                    lineTo(xPx - 1.6f * scaleFactor, yPx + 1.3f * scaleFactor)
                                    lineTo(xPx - 1.6f * scaleFactor, yPx + 9.8f * scaleFactor)
                                    lineTo(xPx - 5.0f * scaleFactor, yPx + 7.2f * scaleFactor)
                                    lineTo(xPx - 6.8f * scaleFactor, yPx + 8.8f * scaleFactor)
                                    lineTo(xPx - 2.4f * scaleFactor, yPx + 16.0f * scaleFactor)
                                    lineTo(xPx - 0.6f * scaleFactor, yPx + 20.0f * scaleFactor)
                                    lineTo(xPx + 8.6f * scaleFactor, yPx + 20.0f * scaleFactor)
                                    lineTo(xPx + 10.4f * scaleFactor, yPx + 14.5f * scaleFactor)
                                    lineTo(xPx + 10.4f * scaleFactor, yPx + 8.0f * scaleFactor)
                                    lineTo(xPx + 7.6f * scaleFactor, yPx + 7.0f * scaleFactor)
                                    lineTo(xPx + 5.2f * scaleFactor, yPx + 6.4f * scaleFactor)
                                    lineTo(xPx + 2.3f * scaleFactor, yPx + 6.0f * scaleFactor)
                                    lineTo(xPx + 2.3f * scaleFactor, yPx + 1.3f * scaleFactor)
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        hand,
                                        color = (if (moveEnergy > 0.25f) starGold else frostIce).copy(alpha = (0.45f + moveEnergy * 0.38f) * cursorAnimAlpha),
                                        style = Stroke(width = 4.6f * scaleFactor, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(hand, color = outlineColor, style = Stroke(width = 2.5f * scaleFactor, join = StrokeJoin.Round))
                                // Santa Velvet Crimson Mitten / Glove
                                drawPath(
                                    path = hand,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.verticalGradient(
                                        colors = if (isHolding) {
                                            listOf(starGold, Color(0xFFEF4444), Color(0xFF9F1239))
                                        } else {
                                            listOf(Color(0xFFF43F5E), Color(0xFFDC2626), Color(0xFF9F1239))
                                        },
                                        startY = yPx,
                                        endY = yPx + 20f * scaleFactor
                                    )
                                )
                                // Fluffy Snow-White Fur Cuff on Santa Glove
                                drawLine(
                                    color = snowWhite.copy(alpha = cursorAnimAlpha),
                                    start = Offset(xPx - 0.8f * scaleFactor, yPx + 18.2f * scaleFactor),
                                    end = Offset(xPx + 8.8f * scaleFactor, yPx + 18.2f * scaleFactor),
                                    strokeWidth = 3.2f * scaleFactor,
                                    cap = StrokeCap.Round
                                )
                                drawJingleBell(
                                    center = Offset(xPx + 4.0f * scaleFactor, yPx + 14.0f * scaleFactor),
                                    radius = 2.1f * scaleFactor,
                                    tiltDeg = 0f,
                                    alpha = cursorAnimAlpha
                                )
                                drawSnowflakeCrystal(
                                    center = Offset(xPx + 0.35f * scaleFactor, yPx + 1.3f * scaleFactor),
                                    radius = 2.1f * scaleFactor,
                                    rotationDeg = auraRotation * 0.4f,
                                    color = snowWhite,
                                    alpha = cursorAnimAlpha,
                                    detailed = false
                                )
                            }
                        }

                        CursorShape.TEXT -> {
                            // Peppermint Candy-Cane I-Beam
                            val halfH = 9.5f * scaleFactor
                            val serif = 3.8f * scaleFactor
                            drawLine(outlineColor, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(
                                brush = Brush.verticalGradient(
                                    colors = listOf(santaCrimson, snowWhite, santaCrimson, snowWhite, santaCrimson),
                                    startY = yPx - halfH,
                                    endY = yPx + halfH
                                ),
                                start = Offset(xPx, yPx - halfH),
                                end = Offset(xPx, yPx + halfH),
                                strokeWidth = 1.8f * scaleFactor,
                                cap = StrokeCap.Round
                            )
                            drawLine(starGold.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(starGold.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                        }

                        CursorShape.MOVE -> {
                            rotate(degrees = cursorTilt * 0.5f, pivot = Offset(xPx, yPx)) {
                                val arm = 8.5f * scaleFactor
                                drawLine(outlineColor, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(outlineColor, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(frostIce.copy(alpha = cursorAnimAlpha), Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(santaCrimson.copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawSnowflakeCrystal(
                                    center = Offset(xPx, yPx),
                                    radius = 3.2f * scaleFactor,
                                    rotationDeg = auraRotation * 0.5f,
                                    color = starGold,
                                    alpha = cursorAnimAlpha,
                                    detailed = false
                                )
                            }
                        }

                        CursorShape.RESIZE -> {
                            val d = 7.5f * scaleFactor
                            drawLine(outlineColor, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(starGold.copy(alpha = cursorAnimAlpha), Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                            drawSnowflakeCrystal(center = Offset(xPx - d, yPx - d), radius = 2.4f * scaleFactor, rotationDeg = 45f, color = frostIce, alpha = cursorAnimAlpha, detailed = false)
                            drawSnowflakeCrystal(center = Offset(xPx + d, yPx + d), radius = 2.4f * scaleFactor, rotationDeg = 45f, color = santaCrimson, alpha = cursorAnimAlpha, detailed = false)
                        }
                    }
                }
            }
        }
    }
}
