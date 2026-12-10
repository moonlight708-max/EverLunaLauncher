package com.example.ui.components

import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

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
        var cursorShape by remember { mutableStateOf(CursorShape.ARROW) }
        var clickRippleToken by remember { mutableIntStateOf(0) }
        var clickRippleColor by remember { mutableStateOf(HydroCyan) }

        // Trackpad floating position in dp
        var padXDp by remember { mutableFloatStateOf((screenWidthDp - settings.trackpadWidthDp - 24f).coerceAtLeast(12f)) }
        var padYDp by remember { mutableFloatStateOf((screenHeightDp - settings.trackpadHeightDp - 64f).coerceAtLeast(12f)) }

        // Keep pad inside bounds when screen size or trackpad size changes
        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(8f, (screenWidthDp - settings.trackpadWidthDp - 8f).coerceAtLeast(8f))
            padYDp = padYDp.coerceIn(8f, (screenHeightDp - settings.trackpadHeightDp - 54f).coerceAtLeast(8f))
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
                onMovePad = { dxDp, dyDp ->
                    padXDp = (padXDp + dxDp).coerceIn(6f, (screenWidthDp - settings.trackpadWidthDp - 6f).coerceAtLeast(6f))
                    padYDp = (padYDp + dyDp).coerceIn(6f, (screenHeightDp - settings.trackpadHeightDp - 52f).coerceAtLeast(6f))
                },
                onResizePad = { newW, newH ->
                    onResizeTrackpad(newW, newH)
                },
                onMoveCursor = { dxPx, dyPx, activeDownTime ->
                    cursorXpx = (cursorXpx + dxPx).coerceIn(2f, screenWidthPx - 4f)
                    cursorYpx = (cursorYpx + dyPx).coerceIn(2f, screenHeightPx - 4f)
                    cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                    if (activeDownTime != 0L) {
                        PcTouchInjector.dispatchMove(desktopRootView, activeDownTime, cursorXpx, cursorYpx)
                    }
                },
                onLeftClick = {
                    clickRippleColor = HydroCyan
                    clickRippleToken++
                    PcTouchInjector.dispatchClick(desktopRootView, cursorXpx, cursorYpx)
                },
                onRightClick = {
                    clickRippleColor = RoyalGold
                    clickRippleToken++
                    PcTouchInjector.dispatchRightClickLongPress(desktopRootView, cursorXpx, cursorYpx, scope)
                },
                onLeftButtonDown = {
                    clickRippleColor = HydroCyan
                    clickRippleToken++
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onLeftButtonUp = { downTime ->
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, cursorYpx)
                },
                onScrollDelta = { scrollDyPx ->
                    // Handled via start/move/end scroll injection below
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
                onHideTrackpad = { onToggleTrackpad(false) }
            )
        }

        if (settings.isCursorVisible && settings.isTrackpadEnabled) {
            PcCursorOverlay(
                xPx = cursorXpx,
                yPx = cursorYpx,
                shape = cursorShape,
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
    onMovePad: (Float, Float) -> Unit,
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
    onHideTrackpad: () -> Unit
) {
    val density = LocalDensity.current
    var liveWidthDp by remember(widthDp) { mutableFloatStateOf(widthDp) }
    var liveHeightDp by remember(heightDp) { mutableFloatStateOf(heightDp) }
    var isDragClickHeld by remember { mutableStateOf(false) }
    var heldDownTime by remember { mutableLongStateOf(0L) }

    val shapeLabel = when (cursorShape) {
        CursorShape.ARROW -> "Pointer"
        CursorShape.HAND -> "Link / Click"
        CursorShape.TEXT -> "Text Input"
        CursorShape.MOVE -> "Move Window"
        CursorShape.RESIZE -> "Resize"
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
        // Draggable Header Bar with Size Presets + Close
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
                        onMovePad(dragAmount.x / density.density, dragAmount.y / density.density)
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

            // Quick S / M / L Trackpad Size Presets
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                listOf(
                    "S" to (200f to 145f),
                    "M" to (268f to 182f),
                    "L" to (350f to 235f)
                ).forEach { (label, dims) ->
                    val isCurrent = kotlin.math.abs(liveWidthDp - dims.first) < 16f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 20.dp, height = 18.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(if (isCurrent) HydroCyan.copy(alpha = 0.25f) else HydroSurfaceElevated)
                            .clickable {
                                liveWidthDp = dims.first
                                liveHeightDp = dims.second
                                onResizePad(dims.first, dims.second)
                            }
                    ) {
                        Text(label, fontSize = 9.sp, color = if (isCurrent) HydroCyan else TextSecondary)
                    }
                }
                Spacer(modifier = Modifier.width(3.dp))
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
            // Touchpad Surface
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF0E254B).copy(alpha = 0.85f),
                                AbyssalMidnight.copy(alpha = 0.92f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = if (isDragClickHeld) RoyalGold else HydroCardBorder.copy(alpha = 0.55f),
                        shape = RoundedCornerShape(10.dp)
                    )
                    .pointerInput(sensitivity, isDragClickHeld) {
                        detectDragGestures(
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onMoveCursor(
                                    dragAmount.x * sensitivity,
                                    dragAmount.y * sensitivity,
                                    if (isDragClickHeld) heldDownTime else 0L
                                )
                            }
                        )
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = { onLeftClick() },
                            onLongPress = { onRightClick() }
                        )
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
                                color = HydroCyan.copy(alpha = 0.14f),
                                radius = 1.2.dp.toPx(),
                                center = Offset(x, y)
                            )
                            x += step
                        }
                        y += step
                    }
                }
                Text(
                    text = if (isDragClickHeld) "DRAG MODE ACTIVE" else "Slide to move • Tap to click",
                    fontSize = 9.sp,
                    color = if (isDragClickHeld) RoyalGold else TextMuted,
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
                                liveWidthDp = (liveWidthDp + dragAmount.x / density.density).coerceIn(180f, 460f)
                                liveHeightDp = (liveHeightDp + dragAmount.y / density.density).coerceIn(135f, 340f)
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

private data class HydroTrailParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val bornAtMs: Long,
    val lifeMs: Long = 440L
)

@Composable
private fun PcCursorOverlay(
    xPx: Float,
    yPx: Float,
    shape: CursorShape,
    rippleToken: Int,
    rippleColor: Color,
    animationsEnabled: Boolean
) {
    val rippleProgress = remember { Animatable(1f) }
    val particles = remember { mutableStateListOf<HydroTrailParticle>() }
    var lastEmitX by remember { mutableFloatStateOf(xPx) }
    var lastEmitY by remember { mutableFloatStateOf(yPx) }
    var frameClockMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }

    val isHoverInteractive = shape != CursorShape.ARROW
    val hoverScale by animateFloatAsState(
        targetValue = if (animationsEnabled && isHoverInteractive) 1.14f else 1.0f,
        animationSpec = spring(dampingRatio = 0.6f, stiffness = 420f),
        label = "cursor_hover_scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_aura")
    val auraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_rotation"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )

    // Emit shimmering Hydro trail diamonds as cursor glides
    LaunchedEffect(xPx, yPx, animationsEnabled) {
        if (!animationsEnabled) {
            particles.clear()
            return@LaunchedEffect
        }
        val dist = hypot((xPx - lastEmitX).toDouble(), (yPx - lastEmitY).toDouble()).toFloat()
        if (dist >= 14f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val now = SystemClock.uptimeMillis()
            val palette = listOf(HydroCyan, PneumaIce, RoyalGold)
            val color = palette[particles.size % palette.size]
            particles.add(
                HydroTrailParticle(
                    x = xPx + 4f,
                    y = yPx + 6f,
                    vx = ((particles.size % 3) - 1) * 0.25f,
                    vy = 0.55f,
                    radius = 3.2f,
                    color = color,
                    bornAtMs = now,
                    lifeMs = 420L
                )
            )
            if (particles.size > 18) particles.removeAt(0)
        }
    }

    // Click burst: ring + 6 radial Hydro droplet sparkles
    LaunchedEffect(rippleToken) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * PI / 180.0
                    particles.add(
                        HydroTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * 1.45f,
                            vy = sin(angle).toFloat() * 1.45f,
                            radius = 3.8f,
                            color = if (i % 2 == 0) rippleColor else PneumaIce,
                            bornAtMs = now,
                            lifeMs = 380L
                        )
                    )
                }
                while (particles.size > 24) particles.removeAt(0)
            }
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 340))
        }
    }

    // Drive particle decay smoothly while any particle is alive
    LaunchedEffect(particles.size, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (particles.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameClockMs = now
                particles.removeAll { now - it.bornAtMs >= it.lifeMs }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        // Draw Hydro trail & click burst diamond particles
        if (animationsEnabled) {
            val now = frameClockMs
            particles.forEach { p ->
                val t = ((now - p.bornAtMs).toFloat() / p.lifeMs.toFloat()).coerceIn(0f, 1f)
                val alpha = (1f - t) * 0.85f
                val px = p.x + p.vx * (t * 24f * density)
                val py = p.y + p.vy * (t * 24f * density)
                val r = p.radius * density * (1f - t * 0.55f)
                val diamond = Path().apply {
                    moveTo(px, py - r * 1.35f)
                    lineTo(px + r, py)
                    lineTo(px, py + r * 1.35f)
                    lineTo(px - r, py)
                    close()
                }
                drawPath(diamond, color = p.color.copy(alpha = alpha))
            }
        }

        // Rotating Fontaine Hydro Aura Ring on interactive hover
        if (animationsEnabled && isHoverInteractive) {
            val auraR = 13.dp.toPx() * auraPulse
            val auraColor = when (shape) {
                CursorShape.HAND -> HydroCyan
                CursorShape.TEXT -> PneumaIce
                CursorShape.MOVE -> HydroCyan
                CursorShape.RESIZE -> RoyalGold
                CursorShape.ARROW -> HydroCyan
            }
            drawCircle(
                color = auraColor.copy(alpha = 0.22f),
                radius = auraR,
                center = Offset(xPx, yPx)
            )
            drawArc(
                color = auraColor.copy(alpha = 0.72f),
                startAngle = auraRotation,
                sweepAngle = 115f,
                useCenter = false,
                topLeft = Offset(xPx - auraR, yPx - auraR),
                size = androidx.compose.ui.geometry.Size(auraR * 2f, auraR * 2f),
                style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
            )
            drawArc(
                color = RoyalGold.copy(alpha = 0.65f),
                startAngle = auraRotation + 180f,
                sweepAngle = 75f,
                useCenter = false,
                topLeft = Offset(xPx - auraR, yPx - auraR),
                size = androidx.compose.ui.geometry.Size(auraR * 2f, auraR * 2f),
                style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // Click Ripple Ring
        if (rippleProgress.value < 1f) {
            val r = (5.dp.toPx() + 20.dp.toPx() * rippleProgress.value)
            drawCircle(
                color = rippleColor.copy(alpha = (1f - rippleProgress.value) * 0.85f),
                radius = r,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.2.dp.toPx())
            )
        }

        val scale = 1.15f * density * hoverScale
        when (shape) {
            CursorShape.ARROW -> {
                val arrow = Path().apply {
                    moveTo(xPx, yPx)
                    lineTo(xPx, yPx + 18f * scale)
                    lineTo(xPx + 4.6f * scale, yPx + 13.8f * scale)
                    lineTo(xPx + 8.2f * scale, yPx + 20.8f * scale)
                    lineTo(xPx + 10.9f * scale, yPx + 19.4f * scale)
                    lineTo(xPx + 7.4f * scale, yPx + 12.6f * scale)
                    lineTo(xPx + 13.2f * scale, yPx + 12.2f * scale)
                    close()
                }
                drawPath(arrow, color = Color(0xFF040B1A), style = Stroke(width = 2.5f * scale, join = StrokeJoin.Round))
                drawPath(arrow, color = Color.White)
                drawCircle(color = HydroCyan.copy(alpha = 0.9f), radius = 1.6f * scale, center = Offset(xPx + 1.5f * scale, yPx + 2.3f * scale))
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
                drawPath(hand, color = Color(0xFF040B1A), style = Stroke(width = 2.3f * scale, join = StrokeJoin.Round))
                drawPath(hand, color = Color.White)
                drawCircle(color = HydroCyan, radius = 1.5f * scale, center = Offset(xPx + 0.3f * scale, yPx + 1.2f * scale))
            }

            CursorShape.TEXT -> {
                val halfH = 9.5f * scale
                val serif = 3.8f * scale
                drawLine(Color(0xFF040B1A), Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.2f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFF040B1A), Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.8f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFF040B1A), Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.8f * scale, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 1.6f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scale, cap = StrokeCap.Round)
            }

            CursorShape.MOVE -> {
                val arm = 8.5f * scale
                drawLine(Color(0xFF040B1A), Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                drawLine(Color(0xFF040B1A), Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawLine(HydroCyan, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 2.2f * scale, center = Offset(xPx, yPx))
            }

            CursorShape.RESIZE -> {
                val d = 7.5f * scale
                drawLine(Color(0xFF040B1A), Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scale, cap = StrokeCap.Round)
                drawLine(RoyalGold, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scale, cap = StrokeCap.Round)
                drawCircle(Color.White, radius = 2.0f * scale, center = Offset(xPx - d, yPx - d))
                drawCircle(Color.White, radius = 2.0f * scale, center = Offset(xPx + d, yPx + d))
            }
        }
    }
}
