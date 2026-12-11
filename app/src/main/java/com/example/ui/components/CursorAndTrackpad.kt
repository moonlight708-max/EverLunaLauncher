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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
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

    private val leftTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildClickSamples(
                durationMs = 22,
                fStart = 1650.0,
                fEnd = 820.0,
                snapWeight = 0.55,
                amplitude = 0.42
            )
        )
    }

    private val rightTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildClickSamples(
                durationMs = 28,
                fStart = 1180.0,
                fEnd = 640.0,
                snapWeight = 0.42,
                amplitude = 0.40
            )
        )
    }

    // 4-note Fontaine crystal pentatonic water-drop chimes for smooth cursor glide without audio clipping
    private val moveTracks: List<AudioTrack?> by lazy {
        listOf(1860.0, 2090.0, 2480.0, 2790.0).map { baseFreq ->
            createStaticTrack(
                buildGlideChimeSamples(
                    durationMs = 17,
                    fStart = baseFreq,
                    fEnd = baseFreq * 1.18,
                    amplitude = 0.16
                )
            )
        }
    }

    private val hoverSnapTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildGlideChimeSamples(
                durationMs = 24,
                fStart = 2240.0,
                fEnd = 2980.0,
                amplitude = 0.18
            )
        )
    }

    private fun buildClickSamples(
        durationMs: Int,
        fStart: Double,
        fEnd: Double,
        snapWeight: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val norm = i.toDouble() / count.toDouble()
            val freq = fStart + (fEnd - fStart) * norm
            phase += 2.0 * PI * freq / SAMPLE_RATE.toDouble()
            val bodyEnv = exp(-norm * 6.5)
            val snapEnv = exp(-norm * 28.0)
            val wave = sin(phase) * bodyEnv + (sin(phase * 2.35) * snapWeight * snapEnv)
            val sample = (wave * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildGlideChimeSamples(
        durationMs: Int,
        fStart: Double,
        fEnd: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val norm = i.toDouble() / count.toDouble()
            val freq = fStart + (fEnd - fStart) * norm
            phase += 2.0 * PI * freq / SAMPLE_RATE.toDouble()
            // Soft attack (first 12%) + silky water-bell decay so consecutive glide ticks sound smooth & glassy
            val attack = (norm / 0.12).coerceIn(0.0, 1.0)
            val env = attack * exp(-norm * 5.2)
            val wave = sin(phase) * 0.82 + sin(phase * 2.0) * 0.18
            val sample = (wave * env * amplitude * Short.MAX_VALUE).toInt()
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

    fun playLeftClick() = triggerTrack(leftTrack)

    fun playRightClick() = triggerTrack(rightTrack)

    fun playMoveGlide(stepIndex: Int) {
        if (moveTracks.isEmpty()) return
        triggerTrack(moveTracks[stepIndex % moveTracks.size])
    }

    fun playHoverSnap() = triggerTrack(hoverSnapTrack)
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
        var moveAudioDistAccumPx by remember { mutableFloatStateOf(0f) }
        var lastMoveSoundMs by remember { mutableLongStateOf(0L) }
        var moveChimeStep by remember { mutableIntStateOf(0) }
        var lastHoverSnapMs by remember { mutableLongStateOf(0L) }
        var prevCursorShapeForSound by remember { mutableStateOf(CursorShape.ARROW) }

        // Trackpad floating position in dp
        var padXDp by remember { mutableFloatStateOf((screenWidthDp - settings.trackpadWidthDp - 16f).coerceAtLeast(0f)) }
        var padYDp by remember { mutableFloatStateOf((screenHeightDp - settings.trackpadHeightDp - 56f).coerceAtLeast(0f)) }

        // Keep pad inside screen bounds (all 4 edges 0..max, allowing placement right down to the taskbar/Wi-Fi/Battery edge)
        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(0f, (screenWidthDp - settings.trackpadWidthDp).coerceAtLeast(0f))
            padYDp = padYDp.coerceIn(0f, (screenHeightDp - settings.trackpadHeightDp).coerceAtLeast(0f))
        }

        // Continuously sample hover target shape while cursor is visible
        LaunchedEffect(settings.isCursorVisible, settings.isTrackpadEnabled) {
            if (!settings.isCursorVisible || !settings.isTrackpadEnabled) return@LaunchedEffect
            while (true) {
                cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                delay(65L)
            }
        }

        if (settings.isTrackpadEnabled) {
            VirtualTrackpadOverlay(
                xDp = padXDp,
                yDp = padYDp,
                widthDp = settings.trackpadWidthDp,
                heightDp = settings.trackpadHeightDp,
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
                    val newShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                    val nowAudioMs = SystemClock.uptimeMillis()
                    if (settings.cursorSoundEnabled) {
                        val stepDist = hypot(dxPx.toDouble(), dyPx.toDouble()).toFloat()
                        moveAudioDistAccumPx += stepDist
                        if (newShape != prevCursorShapeForSound && newShape != CursorShape.ARROW && (nowAudioMs - lastHoverSnapMs) >= 140L) {
                            lastHoverSnapMs = nowAudioMs
                            CursorClickAudioEngine.playHoverSnap()
                        } else if (moveAudioDistAccumPx >= 46f && (nowAudioMs - lastMoveSoundMs) >= 62L) {
                            moveAudioDistAccumPx = 0f
                            lastMoveSoundMs = nowAudioMs
                            val pitchOffset = if (stepDist > 16f) 2 else if (stepDist > 8f) 1 else 0
                            moveChimeStep = (moveChimeStep + 1 + pitchOffset) % 4
                            CursorClickAudioEngine.playMoveGlide(moveChimeStep)
                        }
                    }
                    prevCursorShapeForSound = newShape
                    cursorShape = newShape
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
private fun VirtualTrackpadOverlay(
    xDp: Float,
    yDp: Float,
    widthDp: Float,
    heightDp: Float,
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

    val isHoldingNow = isDragClickHeld || isTouchpadHolding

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
        "Holding • Dragging"
    } else {
        when (cursorShape) {
            CursorShape.ARROW -> "Pointer"
            CursorShape.HAND -> "Link / Click"
            CursorShape.TEXT -> "Text Input"
            CursorShape.MOVE -> "Move Window"
            CursorShape.RESIZE -> "Resize"
        }
    }

    Column(
        modifier = Modifier
            .offset {
                with(density) {
                    IntOffset(xDp.dp.toPx().roundToInt(), yDp.dp.toPx().roundToInt())
                }
            }
            .size(width = liveWidthDp.dp, height = liveHeightDp.dp)
            .shadow(16.dp, RoundedCornerShape(14.dp))
            .clip(RoundedCornerShape(14.dp))
            .background(FontaineNavy.copy(alpha = 0.88f))
            .border(1.2.dp, HydroCyan.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
            .testTag("virtual_trackpad")
    ) {
        // Draggable Header Bar with - / + Size Controls + Close
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp)
                .background(HydroGlassDark.copy(alpha = 0.94f))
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
                Icon(Icons.Rounded.Mouse, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = shapeLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (cursorShape == CursorShape.ARROW) PneumaIce else HydroCyan,
                    fontWeight = FontWeight.Medium
                )
            }

            // Minus (-) / Plus (+) Trackpad Size Controls
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 22.dp, height = 20.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(HydroSurfaceElevated)
                        .border(0.8.dp, HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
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
                        tint = PneumaIce,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(width = 22.dp, height = 20.dp)
                        .clip(RoundedCornerShape(5.dp))
                        .background(HydroSurfaceElevated)
                        .border(0.8.dp, HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(5.dp))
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
                        tint = HydroCyan,
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable(onClick = onHideTrackpad)
                        .testTag("trackpad_hide_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Hide Trackpad", tint = TextPrimary, modifier = Modifier.size(12.dp))
                }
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
                                    Color(0xFF342812).copy(alpha = 0.88f),
                                    AbyssalMidnight.copy(alpha = 0.94f)
                                )
                            } else {
                                listOf(
                                    Color(0xFF0E254B).copy(alpha = 0.85f),
                                    AbyssalMidnight.copy(alpha = 0.92f)
                                )
                            }
                        )
                    )
                    .border(
                        width = if (isHoldingNow) 1.6.dp else 1.dp,
                        color = if (isHoldingNow) RoyalGold else HydroCardBorder.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .pointerInput(sensitivity) {
                        val slop = viewConfiguration.touchSlop * 1.35f
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            val downTimeMs = SystemClock.uptimeMillis()
                            var totalMoveDist = 0f
                            var lastPos = down.position
                            var isHoldingThisGesture = false
                            var hadSecondFinger = false

                            // Hold-to-Drag: press & hold ~230ms (or tap-then-hold ~75ms) enters cursor hold state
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
                // Subtle Fontaine diamond dot matrix
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val step = 18.dp.toPx()
                    var y = step
                    while (y < size.height - 6f) {
                        var x = step
                        while (x < size.width - 6f) {
                            drawCircle(
                                color = (if (isHoldingNow) RoyalGold else HydroCyan).copy(alpha = if (isHoldingNow) 0.22f else 0.14f),
                                radius = 1.2.dp.toPx(),
                                center = Offset(x, y)
                            )
                            x += step
                        }
                        y += step
                    }
                }
                Text(
                    text = if (isHoldingNow) "HOLD ACTIVE • Slide to drag" else "Slide • Tap click • Hold drag",
                    fontSize = 9.sp,
                    fontWeight = if (isHoldingNow) FontWeight.SemiBold else FontWeight.Normal,
                    color = if (isHoldingNow) RoyalGold else TextMuted,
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
                    .background(HydroSurfaceElevated.copy(alpha = 0.72f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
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
                Icon(Icons.Rounded.SwapVert, contentDescription = "Scroll", tint = HydroCyan, modifier = Modifier.size(15.dp))
            }
        }

        // Bottom Left / Drag-Lock / Right Click Buttons + Resize Handle
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .padding(start = 6.dp, end = 4.dp, bottom = 5.dp)
        ) {
            // Left Click (supports holding down to drag windows/sliders!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1.3f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HydroSurfaceElevated.copy(alpha = 0.9f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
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
                Text("Left", style = MaterialTheme.typography.labelSmall, color = PneumaIce)
            }

            // Toggle Drag-Lock button (for 1-handed window dragging)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(0.75f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isDragClickHeld) RoyalGold.copy(alpha = 0.25f) else HydroSurfaceElevated.copy(alpha = 0.65f))
                    .border(1.dp, if (isDragClickHeld) RoyalGold else HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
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
                    tint = if (isDragClickHeld) RoyalGold else TextSecondary,
                    modifier = Modifier.size(14.dp)
                )
            }

            // Right Click
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1.1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(8.dp))
                    .background(HydroSurfaceElevated.copy(alpha = 0.9f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .clickable(onClick = onRightClick)
                    .testTag("trackpad_right_click")
            ) {
                Text("Right", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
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
                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(HydroCyan.copy(alpha = 0.65f)))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(HydroCyan.copy(alpha = 0.65f)))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(RoyalGold))
                    }
                }
            }
        }
    }
}

private enum class ParticleKind {
    FOUR_POINT_STAR,
    HYDRO_DROPLET,
    RING_SPARK,
    BUBBLE_ORB
}

private data class HydroTrailParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val bornAtMs: Long,
    val lifeMs: Long = 580L,
    val kind: ParticleKind = ParticleKind.FOUR_POINT_STAR,
    val spinDeg: Float = 0f
)

private data class WakeRibbonPoint(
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
    animationsEnabled: Boolean
) {
    val rippleProgress = remember { Animatable(1f) }
    val particles = remember { mutableStateListOf<HydroTrailParticle>() }
    val wakePoints = remember { mutableStateListOf<WakeRibbonPoint>() }
    var lastEmitX by remember { mutableFloatStateOf(xPx) }
    var lastEmitY by remember { mutableFloatStateOf(yPx) }
    var frameClockMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var lastMoveMs by remember { mutableLongStateOf(0L) }

    val isHoverInteractive = shape != CursorShape.ARROW || isHolding
    val hoverScale by animateFloatAsState(
        targetValue = when {
            isHolding -> 0.94f
            animationsEnabled && shape != CursorShape.ARROW -> 1.20f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "cursor_hover_scale"
    )

    val hoverHaloExpand by animateFloatAsState(
        targetValue = if ((animationsEnabled && isHoverInteractive) || isHolding) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = 360f),
        label = "cursor_halo_expand"
    )

    val speedNow = hypot(velX.toDouble(), velY.toDouble()).toFloat()
    val rawTilt = if (animationsEnabled && shape == CursorShape.ARROW && (SystemClock.uptimeMillis() - lastMoveMs) < 160L) {
        (velX * 0.50f).coerceIn(-14f, 14f)
    } else 0f
    val cursorTilt by animateFloatAsState(
        targetValue = rawTilt,
        animationSpec = spring(dampingRatio = 0.70f, stiffness = 290f),
        label = "cursor_tilt"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_aura")
    val auraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_rotation"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_rotation"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    // Emit dual glowing comet wake + Hydro celestial star/bubble/droplet particles
    LaunchedEffect(xPx, yPx, animationsEnabled) {
        if (!animationsEnabled) {
            particles.clear()
            wakePoints.clear()
            return@LaunchedEffect
        }
        val now = SystemClock.uptimeMillis()
        lastMoveMs = now
        val dist = hypot((xPx - lastEmitX).toDouble(), (yPx - lastEmitY).toDouble()).toFloat()
        if (dist >= 4f) {
            wakePoints.add(WakeRibbonPoint(xPx + 2f, yPx + 2f, now))
            if (wakePoints.size > 24) wakePoints.removeAt(0)
        }
        if (dist >= 9f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val palette = listOf(HydroCyan, PneumaIce, RoyalGold, Color(0xFF7DD3FC), Color(0xFFC4B5FD))
            val color = palette[particles.size % palette.size]
            val kind = when (particles.size % 4) {
                0 -> ParticleKind.FOUR_POINT_STAR
                1 -> ParticleKind.HYDRO_DROPLET
                2 -> ParticleKind.BUBBLE_ORB
                else -> ParticleKind.RING_SPARK
            }
            val driftAngle = atan2(velY.toDouble(), velX.toDouble()) + PI + ((particles.size % 5) - 2) * 0.42
            val driftSpeed = (0.38f + (speedNow * 0.035f)).coerceAtMost(1.45f)
            particles.add(
                HydroTrailParticle(
                    x = xPx + 3f,
                    y = yPx + 4f,
                    vx = cos(driftAngle).toFloat() * driftSpeed,
                    vy = sin(driftAngle).toFloat() * driftSpeed - 0.12f,
                    radius = when (kind) {
                        ParticleKind.FOUR_POINT_STAR -> 4.6f
                        ParticleKind.BUBBLE_ORB -> 4.0f
                        else -> 3.4f
                    },
                    color = color,
                    bornAtMs = now,
                    lifeMs = 600L,
                    kind = kind,
                    spinDeg = (particles.size * 41) % 360f
                )
            )
            if (particles.size > 34) particles.removeAt(0)
        }
    }

    // Click splash burst: 3 concentric Hydro shockwaves + 14 radial celestial sparkles
    LaunchedEffect(rippleToken) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                for (i in 0 until 14) {
                    val angle = (i * (360.0 / 14.0)) * PI / 180.0
                    val burstSpeed = if (i % 2 == 0) 2.25f else 1.40f
                    particles.add(
                        HydroTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * burstSpeed,
                            vy = sin(angle).toFloat() * burstSpeed,
                            radius = if (i % 2 == 0) 4.8f else 3.5f,
                            color = when {
                                i % 3 == 0 -> RoyalGold
                                i % 2 == 0 -> rippleColor
                                else -> PneumaIce
                            },
                            bornAtMs = now,
                            lifeMs = 520L,
                            kind = when (i % 3) {
                                0 -> ParticleKind.FOUR_POINT_STAR
                                1 -> ParticleKind.BUBBLE_ORB
                                else -> ParticleKind.HYDRO_DROPLET
                            },
                            spinDeg = (i * 27f)
                        )
                    )
                }
                while (particles.size > 44) particles.removeAt(0)
            }
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 460))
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
                wakePoints.removeAll { now - it.bornAtMs >= 310L }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val now = frameClockMs

        // 1. Ambient breathing Hydro spotlight + idle celestial ring
        if (animationsEnabled) {
            val glowRadius = (20.dp.toPx() * auraPulse)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (isHolding) RoyalGold else HydroCyan).copy(alpha = if (isHoverInteractive) 0.28f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(xPx + 4f * density, yPx + 6f * density),
                    radius = glowRadius
                ),
                radius = glowRadius,
                center = Offset(xPx + 4f * density, yPx + 6f * density)
            )

            // Delicate always-on idle Fontaine orbital arc & 2 micro-motes when resting as ARROW
            if (!isHoverInteractive && !isHolding) {
                val idleR = 9.5.dp.toPx() * auraPulse
                drawArc(
                    color = HydroCyan.copy(alpha = 0.42f),
                    startAngle = auraRotation,
                    sweepAngle = 78f,
                    useCenter = false,
                    topLeft = Offset(xPx - idleR, yPx - idleR),
                    size = androidx.compose.ui.geometry.Size(idleR * 2f, idleR * 2f),
                    style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round)
                )
                for (m in 0..1) {
                    val deg = counterRotation + m * 180f
                    val rad = deg * PI / 180.0
                    drawCircle(
                        color = (if (m == 0) RoyalGold else PneumaIce).copy(alpha = 0.72f),
                        radius = 1.25.dp.toPx(),
                        center = Offset(xPx + cos(rad).toFloat() * idleR, yPx + sin(rad).toFloat() * idleR)
                    )
                }
            }
        }

        // 2. Dual-layered luminous comet wake ribbon behind cursor movement
        if (animationsEnabled && wakePoints.size >= 2) {
            for (i in 1 until wakePoints.size) {
                val prev = wakePoints[i - 1]
                val curr = wakePoints[i]
                val ageFraction = ((now - curr.bornAtMs).toFloat() / 310f).coerceIn(0f, 1f)
                val progressFraction = i.toFloat() / wakePoints.size.toFloat()
                val alpha = (1f - ageFraction) * progressFraction * 0.72f
                if (alpha > 0.02f) {
                    // Wide soft aqua-violet aura stream
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFF6366F1).copy(alpha = alpha * 0.30f), HydroCyan.copy(alpha = alpha * 0.48f))
                        ),
                        start = Offset(prev.x, prev.y),
                        end = Offset(curr.x, curr.y),
                        strokeWidth = (2.6f + 4.8f * progressFraction) * density,
                        cap = StrokeCap.Round
                    )
                    // Bright crisp inner filament core
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(PneumaIce.copy(alpha = alpha * 0.65f), Color.White.copy(alpha = alpha * 0.90f))
                        ),
                        start = Offset(prev.x, prev.y),
                        end = Offset(curr.x, curr.y),
                        strokeWidth = (0.9f + 1.8f * progressFraction) * density,
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 3. Hydro 4-point starlight, bubble orbs, droplet pearls & ring sparks
        if (animationsEnabled) {
            particles.forEach { p ->
                val t = ((now - p.bornAtMs).toFloat() / p.lifeMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val alpha = (1f - t) * 0.94f
                val buoyancyY = if (p.kind == ParticleKind.BUBBLE_ORB) -t * 14f * density else 0f
                val px = p.x + p.vx * (eased * 30f * density)
                val py = p.y + p.vy * (eased * 30f * density) + buoyancyY
                val r = p.radius * density * (1f - t * 0.42f)

                when (p.kind) {
                    ParticleKind.FOUR_POINT_STAR -> {
                        rotate(degrees = p.spinDeg + t * 115f, pivot = Offset(px, py)) {
                            val star = Path().apply {
                                val inner = r * 0.32f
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
                            drawCircle(color = Color.White.copy(alpha = alpha * 0.85f), radius = r * 0.25f, center = Offset(px, py))
                        }
                    }
                    ParticleKind.HYDRO_DROPLET -> {
                        drawCircle(
                            color = p.color.copy(alpha = alpha * 0.35f),
                            radius = r * 1.65f,
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = p.color.copy(alpha = alpha),
                            radius = r * 0.78f,
                            center = Offset(px, py)
                        )
                    }
                    ParticleKind.BUBBLE_ORB -> {
                        drawCircle(
                            color = p.color.copy(alpha = alpha * 0.85f),
                            radius = r * 1.15f,
                            center = Offset(px, py),
                            style = Stroke(width = 1.0.dp.toPx())
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = alpha * 0.75f),
                            radius = r * 0.28f,
                            center = Offset(px - r * 0.35f, py - r * 0.35f)
                        )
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

        // 4. Orbital Fontaine Clockwork & Hold/Drag Halo
        if ((animationsEnabled || isHolding) && hoverHaloExpand > 0.05f) {
            val outerR = (if (isHolding) 16.5.dp.toPx() else 15.dp.toPx()) * auraPulse * hoverHaloExpand
            val innerR = 10.5.dp.toPx() * hoverHaloExpand
            val auraColor = if (isHolding) {
                RoyalGold
            } else {
                when (shape) {
                    CursorShape.HAND -> HydroCyan
                    CursorShape.TEXT -> PneumaIce
                    CursorShape.MOVE -> HydroCyan
                    CursorShape.RESIZE -> RoyalGold
                    CursorShape.ARROW -> HydroCyan
                }
            }
            drawCircle(
                color = auraColor.copy(alpha = (if (isHolding) 0.30f else 0.20f) * hoverHaloExpand),
                radius = outerR,
                center = Offset(xPx, yPx)
            )
            if (isHolding) {
                drawCircle(
                    color = RoyalGold.copy(alpha = 0.94f),
                    radius = 12.dp.toPx() * hoverHaloExpand,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 2.0.dp.toPx())
                )
                drawCircle(
                    color = RoyalGold,
                    radius = 2.6.dp.toPx(),
                    center = Offset(xPx, yPx)
                )
            }
            drawArc(
                color = auraColor.copy(alpha = 0.88f * hoverHaloExpand),
                startAngle = auraRotation,
                sweepAngle = 108f,
                useCenter = false,
                topLeft = Offset(xPx - outerR, yPx - outerR),
                size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = (if (isHolding) HydroCyan else RoyalGold).copy(alpha = 0.84f * hoverHaloExpand),
                startAngle = auraRotation + 180f,
                sweepAngle = 84f,
                useCenter = false,
                topLeft = Offset(xPx - outerR, yPx - outerR),
                size = androidx.compose.ui.geometry.Size(outerR * 2f, outerR * 2f),
                style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
            )
            for (k in 0 until 4) {
                val deg = counterRotation + k * 90f
                val rad = deg * PI / 180.0
                val ox = xPx + cos(rad).toFloat() * innerR
                val oy = yPx + sin(rad).toFloat() * innerR
                drawCircle(
                    color = if (k % 2 == 0 || isHolding) RoyalGold else PneumaIce,
                    radius = 1.75.dp.toPx() * hoverHaloExpand,
                    center = Offset(ox, oy)
                )
            }
        }

        // 5. Triple concentric Hydro splash waves on click
        if (rippleProgress.value < 1f) {
            val p = rippleProgress.value
            val r1 = (4.dp.toPx() + 26.dp.toPx() * p)
            drawCircle(
                color = rippleColor.copy(alpha = (1f - p) * 0.92f),
                radius = r1,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.4.dp.toPx() * (1f - p * 0.5f))
            )
            if (animationsEnabled && p > 0.10f) {
                val p2 = ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)
                val r2 = (2.dp.toPx() + 18.dp.toPx() * p2)
                drawCircle(
                    color = RoyalGold.copy(alpha = (1f - p2) * 0.78f),
                    radius = r2,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.6.dp.toPx())
                )
            }
            if (animationsEnabled && p > 0.22f) {
                val p3 = ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
                val r3 = (6.dp.toPx() + 34.dp.toPx() * p3)
                drawCircle(
                    color = PneumaIce.copy(alpha = (1f - p3) * 0.45f),
                    radius = r3,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.1.dp.toPx())
                )
            }
        }

        // 6. Foreground Fontaine Crystal Cursor Shape
        val scale = 1.15f * density * hoverScale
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
                    drawPath(arrow, color = outlineColor, style = Stroke(width = 2.8f * scale, join = StrokeJoin.Round))
                    drawPath(
                        path = arrow,
                        brush = Brush.linearGradient(
                            colors = if (isHolding) {
                                listOf(Color(0xFFFFF7D6), RoyalGold, PneumaIce)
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
                            colors = listOf(Color.White.copy(alpha = 0.65f), HydroCyan.copy(alpha = 0.25f)),
                            startY = yPx,
                            endY = yPx + 14f * scale
                        )
                    )
                    // Hydro prism gem crest
                    drawCircle(color = if (isHolding) RoyalGold else HydroCyan, radius = 1.85f * scale, center = Offset(xPx + 2.4f * scale, yPx + 4.6f * scale))
                    drawCircle(color = if (isHolding) Color.White else RoyalGold, radius = 0.9f * scale, center = Offset(xPx + 2.4f * scale, yPx + 4.6f * scale))
                }
            }

            CursorShape.HAND -> {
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
                drawPath(hand, color = Color(0xFF030A18), style = Stroke(width = 2.4f * scale, join = StrokeJoin.Round))
                drawPath(
                    path = hand,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.White, PneumaIce),
                        startY = yPx,
                        endY = yPx + 19f * scale
                    )
                )
                drawCircle(color = HydroCyan, radius = 1.6f * scale, center = Offset(xPx + 0.3f * scale, yPx + 1.2f * scale))
            }

            CursorShape.TEXT -> {
                val halfH = 9.5f * scale
                val serif = 3.8f * scale
                drawLine(Color(0xFF030A18), Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFF030A18), Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.9f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFF030A18), Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.9f * scale, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 1.6f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scale, cap = StrokeCap.Round)
            }

            CursorShape.MOVE -> {
                val arm = 8.5f * scale
                drawLine(Color(0xFF030A18), Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFF030A18), Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawCircle(RoyalGold, radius = 2.3f * scale, center = Offset(xPx, yPx))
            }

            CursorShape.RESIZE -> {
                val d = 7.5f * scale
                drawLine(Color(0xFF030A18), Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scale, cap = StrokeCap.Round)
                drawLine(RoyalGold, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawCircle(HydroCyan, radius = 2.1f * scale, center = Offset(xPx - d, yPx - d))
                drawCircle(HydroCyan, radius = 2.1f * scale, center = Offset(xPx + d, yPx + d))
            }
        }
    }
}
