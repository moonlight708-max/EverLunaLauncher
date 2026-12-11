package com.example.ui.apps

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Circle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Colorize
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Draw
import androidx.compose.material.icons.rounded.Flip
import androidx.compose.material.icons.rounded.FormatColorFill
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.HorizontalRule
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Rectangle
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TextFields
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SystemRepository
import com.example.ui.components.cursorOccluding
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroEmerald
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

private val StudioChromeBg = Color(0xFF0E1422)
private val StudioDeskBg = Color(0xFF070B13)
private val StudioPillBg = Color(0xFF192235)
private val StudioDivider = Color.White.copy(alpha = 0.08f)

private enum class PaintTool(
    val label: String,
    val icon: ImageVector,
    val group: String,
    val isShape: Boolean = false
) {
    BRUSH("Brush", Icons.Rounded.Brush, "Brushes"),
    PEN("Pen", Icons.Rounded.Draw, "Brushes"),
    MARKER("Marker", Icons.Rounded.AutoGraph, "Brushes"),
    NEON("Neon", Icons.Rounded.AutoFixHigh, "Brushes"),
    SPRAY("Spray", Icons.Rounded.BlurOn, "Brushes"),
    ERASER("Eraser", Icons.Rounded.DeleteSweep, "Brushes"),
    FILL("Fill", Icons.Rounded.FormatColorFill, "Tools"),
    EYEDROPPER("Picker", Icons.Rounded.Colorize, "Tools"),
    TEXT("Text", Icons.Rounded.TextFields, "Tools"),
    LINE("Line", Icons.Rounded.HorizontalRule, "Shapes", isShape = true),
    ARROW("Arrow", Icons.Rounded.NorthEast, "Shapes", isShape = true),
    RECTANGLE("Rect", Icons.Rounded.Rectangle, "Shapes", isShape = true),
    CIRCLE("Circle", Icons.Rounded.Circle, "Shapes", isShape = true),
    STAR("Star", Icons.Rounded.Star, "Shapes", isShape = true)
}

private enum class MirrorMode(val label: String) {
    NONE("Off"),
    HORIZONTAL("H"),
    VERTICAL("V")
}

private sealed interface PaintElement {
    data class StrokePath(
        val normPoints: List<Offset>,
        val color: Color,
        val strokeWidthFactor: Float,
        val alpha: Float,
        val tool: PaintTool,
        val sprayDots: List<Offset> = emptyList()
    ) : PaintElement

    data class ShapeItem(
        val startNorm: Offset,
        val endNorm: Offset,
        val color: Color,
        val strokeWidthFactor: Float,
        val alpha: Float,
        val filled: Boolean,
        val tool: PaintTool
    ) : PaintElement

    data class TextItem(
        val posNorm: Offset,
        val text: String,
        val color: Color,
        val sizeFactor: Float
    ) : PaintElement
}

private data class PaintCanvasSnapshot(
    val elements: List<PaintElement>,
    val backgroundColor: Color
)

@Composable
fun PaintApp(
    repository: SystemRepository,
    onSetWallpaperFromFile: (String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val scope = rememberCoroutineScope()

    var selectedTool by remember { mutableStateOf(PaintTool.BRUSH) }
    var selectedColor by remember { mutableStateOf(Color(0xFF00B4D8)) }
    var strokeSizeDp by remember { mutableFloatStateOf(9f) }
    var strokeOpacity by remember { mutableFloatStateOf(1.0f) }
    var shapeFilled by remember { mutableStateOf(false) }
    var showGrid by remember { mutableStateOf(false) }
    var mirrorMode by remember { mutableStateOf(MirrorMode.NONE) }
    var showBrushSettings by remember { mutableStateOf(false) }

    var canvasBgColor by remember { mutableStateOf(Color.White) }
    val elements = remember { mutableStateListOf<PaintElement>() }
    val undoStack = remember { mutableStateListOf<PaintCanvasSnapshot>() }
    val redoStack = remember { mutableStateListOf<PaintCanvasSnapshot>() }

    var liveDraftElement by remember { mutableStateOf<PaintElement?>(null) }
    var liveMirrorDraft by remember { mutableStateOf<PaintElement?>(null) }
    var canvasPixelSize by remember { mutableStateOf(IntSize(1000, 620)) }

    var pendingTextNormPos by remember { mutableStateOf<Offset?>(null) }
    var pendingTextDraft by remember { mutableStateOf("") }
    var lastSavedPath by remember { mutableStateOf<String?>(null) }

    val colorPalette = remember {
        listOf(
            Color(0xFF0B1120),
            Color(0xFFFFFFFF),
            Color(0xFF94A3B8),
            Color(0xFFEF4444),
            Color(0xFFF97316),
            Color(0xFFFACC15),
            Color(0xFF22C55E),
            Color(0xFF10B981),
            Color(0xFF00B4D8),
            Color(0xFF38BDF8),
            Color(0xFF2563EB),
            Color(0xFF6366F1),
            Color(0xFF9333EA),
            Color(0xFFEC4899),
            Color(0xFFF5D0FE),
            Color(0xFFFDE047),
            Color(0xFFD97706),
            Color(0xFF78350F)
        )
    }

    fun pushUndoSnapshot() {
        undoStack.add(PaintCanvasSnapshot(elements.toList(), canvasBgColor))
        if (undoStack.size > 40) undoStack.removeAt(0)
        redoStack.clear()
    }

    fun performUndo() {
        if (undoStack.isEmpty()) return
        redoStack.add(PaintCanvasSnapshot(elements.toList(), canvasBgColor))
        val prev = undoStack.removeAt(undoStack.lastIndex)
        elements.clear()
        elements.addAll(prev.elements)
        canvasBgColor = prev.backgroundColor
    }

    fun performRedo() {
        if (redoStack.isEmpty()) return
        undoStack.add(PaintCanvasSnapshot(elements.toList(), canvasBgColor))
        val next = redoStack.removeAt(redoStack.lastIndex)
        elements.clear()
        elements.addAll(next.elements)
        canvasBgColor = next.backgroundColor
    }

    fun exportAndSave(applyAsWallpaper: Boolean) {
        val currentElements = elements.toList()
        val bg = canvasBgColor
        val cw = canvasPixelSize.width.coerceAtLeast(1)
        val ch = canvasPixelSize.height.coerceAtLeast(1)
        val exportWidth = 1600
        val exportHeight = ((exportWidth * ch.toFloat()) / cw.toFloat()).roundToInt().coerceIn(720, 1400)
        scope.launch(Dispatchers.Default) {
            val bitmap = renderArtworkBitmap(exportWidth, exportHeight, bg, currentElements)
            val fileName = "EverLuna_Paint_${System.currentTimeMillis()}.png"
            val result = withContext(Dispatchers.IO) {
                repository.savePaintBitmap(bitmap, fileName)
            }
            bitmap.recycle()
            withContext(Dispatchers.Main) {
                result.onSuccess { path ->
                    lastSavedPath = path
                    if (applyAsWallpaper) onSetWallpaperFromFile(path)
                    else onShowToast("Saved drawing: $fileName")
                }.onFailure { err ->
                    onShowToast(err.message ?: "Unable to save drawing")
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioDeskBg)
            .testTag("hydro_paint_window")
    ) {
        // Slim, Modern Studio Top Header (38.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(StudioChromeBg)
                .padding(horizontal = 10.dp)
        ) {
            // Active tool indicator badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(HydroCyan.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Icon(
                    imageVector = selectedTool.icon,
                    contentDescription = selectedTool.label,
                    tint = HydroCyan,
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    text = selectedTool.label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = PneumaIce
                )
            }

            VerticalDivider(color = StudioDivider, modifier = Modifier.height(18.dp))

            // Minimal Icon Actions: Undo / Redo / Clear
            StudioIconAction(
                icon = Icons.AutoMirrored.Rounded.Undo,
                description = "Undo",
                enabled = undoStack.isNotEmpty(),
                onClick = { performUndo() }
            )
            StudioIconAction(
                icon = Icons.AutoMirrored.Rounded.Redo,
                description = "Redo",
                enabled = redoStack.isNotEmpty(),
                onClick = { performRedo() }
            )
            StudioIconAction(
                icon = Icons.Rounded.DeleteOutline,
                description = "Clear Canvas",
                enabled = elements.isNotEmpty(),
                tint = if (elements.isNotEmpty()) WindowCloseRed else TextMuted,
                onClick = {
                    pushUndoSnapshot()
                    elements.clear()
                    onShowToast("Canvas cleared")
                }
            )

            Spacer(modifier = Modifier.weight(1f))

            // Paper Color Dots (White, Cream, Midnight, Slate)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(9.dp))
                    .background(StudioPillBg)
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text("Paper", fontSize = 10.sp, color = TextSecondary)
                listOf(
                    "White" to Color.White,
                    "Cream" to Color(0xFFFAF3E0),
                    "Midnight" to Color(0xFF071124),
                    "Slate" to Color(0xFF1E293B)
                ).forEach { (paperLabel, paperColor) ->
                    val isCurrentBg = canvasBgColor == paperColor
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(paperColor)
                            .border(
                                width = if (isCurrentBg) 2.dp else 0.8.dp,
                                color = if (isCurrentBg) HydroCyan else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape
                            )
                            .clickable {
                                if (canvasBgColor != paperColor) {
                                    pushUndoSnapshot()
                                    canvasBgColor = paperColor
                                }
                            }
                            .testTag("paint_paper_$paperLabel")
                    )
                }
            }

            // Grid Toggle & Mirror Symmetry Toggle
            StudioCompactChip(
                icon = Icons.Rounded.GridOn,
                label = "Grid",
                active = showGrid,
                onClick = { showGrid = !showGrid }
            )

            StudioCompactChip(
                icon = Icons.Rounded.Flip,
                label = if (mirrorMode == MirrorMode.NONE) "Mirror" else "Mirror:${mirrorMode.label}",
                active = mirrorMode != MirrorMode.NONE,
                activeColor = RoyalGold,
                onClick = {
                    mirrorMode = when (mirrorMode) {
                        MirrorMode.NONE -> MirrorMode.HORIZONTAL
                        MirrorMode.HORIZONTAL -> MirrorMode.VERTICAL
                        MirrorMode.VERTICAL -> MirrorMode.NONE
                    }
                }
            )

            Spacer(modifier = Modifier.weight(1f))

            // Floating Brush Settings Popover Trigger
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (showBrushSettings) HydroCyan.copy(alpha = 0.22f) else StudioPillBg)
                    .border(
                        width = if (showBrushSettings) 1.dp else 0.dp,
                        color = if (showBrushSettings) HydroCyan.copy(alpha = 0.65f) else Color.Transparent,
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable { showBrushSettings = !showBrushSettings }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("paint_brush_settings_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = "Brush Settings",
                    tint = if (showBrushSettings) HydroCyan else PneumaIce,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${strokeSizeDp.toInt()}px • ${(strokeOpacity * 100).toInt()}%",
                    fontSize = 10.sp,
                    color = PneumaIce,
                    fontWeight = FontWeight.Medium
                )
            }

            if (lastSavedPath != null) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = "Saved",
                    tint = HydroEmerald,
                    modifier = Modifier.size(15.dp)
                )
            }

            // Set Wallpaper icon-button
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(StudioPillBg)
                    .clickable { exportAndSave(applyAsWallpaper = true) }
                    .padding(horizontal = 8.dp, vertical = 5.dp)
                    .testTag("paint_set_wallpaper_button")
            ) {
                Icon(Icons.Rounded.Wallpaper, contentDescription = "Set Wallpaper", tint = RoyalGold, modifier = Modifier.size(13.dp))
                Text("Wallpaper", fontSize = 10.sp, color = RoyalGold, fontWeight = FontWeight.Medium)
            }

            // Primary Save PNG CTA
            Button(
                onClick = { exportAndSave(applyAsWallpaper = false) },
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight),
                modifier = Modifier
                    .height(26.dp)
                    .testTag("paint_save_button"),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(13.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("Save PNG", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }

        HorizontalDivider(color = StudioDivider, thickness = 1.dp)

        // Middle Workspace: Slim Left Icon Tool Rail (46.dp) + Huge Maximized Drawing Artboard
        Row(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            // Left Vertical Tool Rail (Clean, Calm Icon-Only Buttons)
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier
                    .width(46.dp)
                    .fillMaxHeight()
                    .background(StudioChromeBg)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 6.dp, horizontal = 4.dp)
            ) {
                val groups = listOf("Brushes", "Tools", "Shapes")
                groups.forEachIndexed { gIndex, groupName ->
                    PaintTool.entries.filter { it.group == groupName }.forEach { tool ->
                        MinimalToolButton(
                            tool = tool,
                            active = selectedTool == tool,
                            onClick = { selectedTool = tool }
                        )
                    }
                    if (gIndex < groups.lastIndex) {
                        HorizontalDivider(
                            color = StudioDivider,
                            modifier = Modifier
                                .padding(vertical = 4.dp, horizontal = 6.dp)
                        )
                    }
                }
            }

            VerticalDivider(color = StudioDivider, thickness = 1.dp)

            // Maximized Drawing Canvas Desk (Minimal 5.dp surround so white canvas is huge & tall!)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .background(StudioDeskBg)
                    .padding(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .shadow(14.dp, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))
                        .clipToBounds()
                        .background(canvasBgColor)
                        .border(0.6.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(6.dp))
                        .cursorOccluding()
                        .onSizeChanged { canvasPixelSize = it }
                        .pointerInput(
                            selectedTool,
                            selectedColor,
                            strokeSizeDp,
                            strokeOpacity,
                            shapeFilled,
                            mirrorMode
                        ) {
                            awaitEachGesture {
                                val firstDown = awaitFirstDown(requireUnconsumed = false)
                                val w = size.width.toFloat().coerceAtLeast(1f)
                                val h = size.height.toFloat().coerceAtLeast(1f)
                                val baseDim = min(w, h)
                                val startNorm = Offset(
                                    (firstDown.position.x / w).coerceIn(0f, 1f),
                                    (firstDown.position.y / h).coerceIn(0f, 1f)
                                )
                                firstDown.consume()

                                when (selectedTool) {
                                    PaintTool.FILL -> {
                                        if (canvasBgColor != selectedColor) {
                                            pushUndoSnapshot()
                                            canvasBgColor = selectedColor
                                        }
                                        return@awaitEachGesture
                                    }

                                    PaintTool.EYEDROPPER -> {
                                        val picked = sampleColorAt(startNorm, elements, canvasBgColor)
                                        selectedColor = picked
                                        onShowToast("Picked #${Integer.toHexString(picked.toArgb()).uppercase()}")
                                        return@awaitEachGesture
                                    }

                                    PaintTool.TEXT -> {
                                        pendingTextNormPos = startNorm
                                        pendingTextDraft = ""
                                        return@awaitEachGesture
                                    }

                                    else -> Unit
                                }

                                val strokeFactor = ((strokeSizeDp * density) / baseDim).coerceIn(0.002f, 0.14f)
                                val activeColor = if (selectedTool == PaintTool.ERASER) canvasBgColor else selectedColor
                                val effectiveAlpha = when (selectedTool) {
                                    PaintTool.MARKER -> (strokeOpacity * 0.48f).coerceIn(0.15f, 0.7f)
                                    PaintTool.ERASER -> 1.0f
                                    else -> strokeOpacity
                                }

                                val freePoints = mutableListOf(startNorm)
                                val sprayDots = mutableListOf<Offset>()
                                if (selectedTool == PaintTool.SPRAY) {
                                    repeat(14) {
                                        val ang = Random.nextFloat() * 2f * PI.toFloat()
                                        val rad = Random.nextFloat() * strokeFactor * 1.4f
                                        sprayDots.add(
                                            Offset(
                                                (startNorm.x + cos(ang) * rad).coerceIn(0f, 1f),
                                                (startNorm.y + sin(ang) * rad).coerceIn(0f, 1f)
                                            )
                                        )
                                    }
                                }

                                fun buildDraft(currNorm: Offset): PaintElement {
                                    return if (selectedTool.isShape) {
                                        PaintElement.ShapeItem(
                                            startNorm = startNorm,
                                            endNorm = currNorm,
                                            color = activeColor,
                                            strokeWidthFactor = strokeFactor,
                                            alpha = effectiveAlpha,
                                            filled = shapeFilled,
                                            tool = selectedTool
                                        )
                                    } else {
                                        PaintElement.StrokePath(
                                            normPoints = freePoints.toList(),
                                            color = activeColor,
                                            strokeWidthFactor = strokeFactor,
                                            alpha = effectiveAlpha,
                                            tool = selectedTool,
                                            sprayDots = sprayDots.toList()
                                        )
                                    }
                                }

                                val initialDraft = buildDraft(startNorm)
                                liveDraftElement = initialDraft
                                liveMirrorDraft = mirrorElement(initialDraft, mirrorMode)
                                var latestNorm = startNorm

                                while (true) {
                                    val event = awaitPointerEvent()
                                    val pressed = event.changes.filter { it.pressed }
                                    if (pressed.isEmpty()) break
                                    val ch = event.changes.firstOrNull { it.id == firstDown.id } ?: pressed.first()
                                    ch.consume()
                                    val currNorm = Offset(
                                        (ch.position.x / w).coerceIn(0f, 1f),
                                        (ch.position.y / h).coerceIn(0f, 1f)
                                    )
                                    latestNorm = currNorm
                                    if (!selectedTool.isShape) {
                                        val lastP = freePoints.last()
                                        if (hypot((currNorm.x - lastP.x).toDouble(), (currNorm.y - lastP.y).toDouble()) > 0.0018) {
                                            freePoints.add(currNorm)
                                            if (selectedTool == PaintTool.SPRAY) {
                                                repeat(12) {
                                                    val ang = Random.nextFloat() * 2f * PI.toFloat()
                                                    val rad = Random.nextFloat() * strokeFactor * 1.5f
                                                    sprayDots.add(
                                                        Offset(
                                                            (currNorm.x + cos(ang) * rad).coerceIn(0f, 1f),
                                                            (currNorm.y + sin(ang) * rad).coerceIn(0f, 1f)
                                                        )
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    val updated = buildDraft(latestNorm)
                                    liveDraftElement = updated
                                    liveMirrorDraft = mirrorElement(updated, mirrorMode)
                                }

                                val committed = buildDraft(latestNorm)
                                val mirrored = mirrorElement(committed, mirrorMode)
                                pushUndoSnapshot()
                                elements.add(committed)
                                if (mirrored != null) elements.add(mirrored)
                                liveDraftElement = null
                                liveMirrorDraft = null
                            }
                        }
                        .testTag("paint_canvas_surface")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(color = canvasBgColor)
                        elements.forEach { elem ->
                            drawPaintElement(elem, size.width, size.height, canvasBgColor)
                        }
                        liveDraftElement?.let { draft ->
                            drawPaintElement(draft, size.width, size.height, canvasBgColor)
                        }
                        liveMirrorDraft?.let { mirror ->
                            drawPaintElement(mirror, size.width, size.height, canvasBgColor)
                        }

                        // Optional studio drafting grid
                        if (showGrid) {
                            val gridColor = if (canvasBgColor == Color.White || canvasBgColor == Color(0xFFFAF3E0)) {
                                Color.Black.copy(alpha = 0.08f)
                            } else {
                                Color.White.copy(alpha = 0.10f)
                            }
                            for (i in 1..9) {
                                val gx = size.width * (i / 10f)
                                drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                            }
                            for (j in 1..5) {
                                val gy = size.height * (j / 6f)
                                drawLine(gridColor, Offset(0f, gy), Offset(size.width, gy), strokeWidth = 1f)
                            }
                        }

                        // Mirror symmetry guide line
                        when (mirrorMode) {
                            MirrorMode.HORIZONTAL -> {
                                drawLine(
                                    color = RoyalGold.copy(alpha = 0.65f),
                                    start = Offset(size.width * 0.5f, 0f),
                                    end = Offset(size.width * 0.5f, size.height),
                                    strokeWidth = 1.4.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                )
                            }
                            MirrorMode.VERTICAL -> {
                                drawLine(
                                    color = RoyalGold.copy(alpha = 0.65f),
                                    start = Offset(0f, size.height * 0.5f),
                                    end = Offset(size.width, size.height * 0.5f),
                                    strokeWidth = 1.4.dp.toPx(),
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                )
                            }
                            MirrorMode.NONE -> Unit
                        }
                    }
                }

                // Floating Brush & Shape Popover Card (only opens when user taps Brush Settings)
                androidx.compose.animation.AnimatedVisibility(
                    visible = showBrushSettings,
                    enter = fadeIn() + scaleIn(initialScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
                    exit = fadeOut() + scaleOut(targetScale = 0.92f, transformOrigin = TransformOrigin(1f, 0f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .width(248.dp)
                            .shadow(16.dp, RoundedCornerShape(14.dp))
                            .clip(RoundedCornerShape(14.dp))
                            .background(StudioChromeBg.copy(alpha = 0.97f))
                            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(14.dp))
                            .padding(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "${selectedTool.label} Settings",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PneumaIce,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Brush Settings",
                                tint = TextSecondary,
                                modifier = Modifier
                                    .size(16.dp)
                                    .clickable { showBrushSettings = false }
                            )
                        }

                        LiveBrushPreviewPad(
                            tool = selectedTool,
                            color = selectedColor,
                            strokeSizeDp = strokeSizeDp,
                            opacity = strokeOpacity
                        )

                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Brush Size", fontSize = 10.sp, color = TextSecondary)
                                Text("${strokeSizeDp.toInt()} px", fontSize = 10.sp, color = HydroCyan, fontWeight = FontWeight.SemiBold)
                            }
                            Slider(
                                value = strokeSizeDp,
                                onValueChange = { strokeSizeDp = it },
                                valueRange = 2f..48f,
                                colors = SliderDefaults.colors(thumbColor = HydroCyan, activeTrackColor = HydroCyan),
                                modifier = Modifier.height(24.dp)
                            )
                        }

                        Column {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("Opacity", fontSize = 10.sp, color = TextSecondary)
                                Text("${(strokeOpacity * 100).toInt()}%", fontSize = 10.sp, color = RoyalGold, fontWeight = FontWeight.SemiBold)
                            }
                            Slider(
                                value = strokeOpacity,
                                onValueChange = { strokeOpacity = it },
                                valueRange = 0.15f..1.0f,
                                colors = SliderDefaults.colors(thumbColor = RoyalGold, activeTrackColor = RoyalGold),
                                modifier = Modifier.height(24.dp)
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Shape Mode", fontSize = 10.sp, color = TextSecondary)
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (shapeFilled) RoyalGold.copy(alpha = 0.22f) else StudioPillBg)
                                    .border(1.dp, if (shapeFilled) RoyalGold else StudioDivider, RoundedCornerShape(8.dp))
                                    .clickable { shapeFilled = !shapeFilled }
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = if (shapeFilled) "Filled Shape" else "Outline Only",
                                    fontSize = 10.sp,
                                    color = if (shapeFilled) RoyalGold else PneumaIce,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = StudioDivider, thickness = 1.dp)

        // Slim Bottom Quick-Size & Color Swatch Strip (38.dp)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .background(StudioChromeBg)
                .padding(horizontal = 10.dp)
        ) {
            // Quick 1-tap stroke size dots
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                listOf(4f, 10f, 20f, 34f).forEach { preset ->
                    val active = abs(strokeSizeDp - preset) < 2.5f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(23.dp)
                            .clip(CircleShape)
                            .background(if (active) HydroCyan.copy(alpha = 0.22f) else StudioPillBg)
                            .border(
                                1.dp,
                                if (active) HydroCyan else Color.White.copy(alpha = 0.12f),
                                CircleShape
                            )
                            .clickable { strokeSizeDp = preset }
                    ) {
                        Box(
                            modifier = Modifier
                                .size((preset * 0.30f + 2f).coerceIn(3f, 13f).dp)
                                .clip(CircleShape)
                                .background(if (active) HydroCyan else PneumaIce)
                        )
                    }
                }
            }

            // Fill / Outline micro-toggle for shapes
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .clip(RoundedCornerShape(7.dp))
                    .background(if (shapeFilled) RoyalGold.copy(alpha = 0.20f) else StudioPillBg)
                    .border(
                        0.8.dp,
                        if (shapeFilled) RoyalGold else Color.White.copy(alpha = 0.12f),
                        RoundedCornerShape(7.dp)
                    )
                    .clickable { shapeFilled = !shapeFilled }
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = if (shapeFilled) "Fill" else "Stroke",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (shapeFilled) RoyalGold else PneumaIce
                )
            }

            VerticalDivider(color = StudioDivider, modifier = Modifier.height(18.dp))

            // Clean Jewel Color Swatches Row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState())
            ) {
                colorPalette.forEach { swatch ->
                    val isSelected = selectedColor == swatch
                    val swatchScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.18f else 1.0f,
                        animationSpec = spring(dampingRatio = 0.6f, stiffness = 450f),
                        label = "swatch_scale"
                    )
                    Box(
                        modifier = Modifier
                            .size(21.dp)
                            .scale(swatchScale)
                            .clip(CircleShape)
                            .background(swatch)
                            .border(
                                width = if (isSelected) 2.2.dp else 0.9.dp,
                                color = if (isSelected) RoyalGold else Color.White.copy(alpha = 0.28f),
                                shape = CircleShape
                            )
                            .clickable {
                                selectedColor = swatch
                                if (selectedTool == PaintTool.ERASER) {
                                    selectedTool = PaintTool.BRUSH
                                }
                            }
                    )
                }
            }
        }
    }

    // Text Stamp Dialog
    if (pendingTextNormPos != null) {
        AlertDialog(
            onDismissRequest = { pendingTextNormPos = null },
            containerColor = FontaineNavy,
            title = { Text("Add Text to Canvas", color = PneumaIce) },
            text = {
                OutlinedTextField(
                    value = pendingTextDraft,
                    onValueChange = { pendingTextDraft = it },
                    placeholder = { Text("Type text label...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val pos = pendingTextNormPos
                        val txt = pendingTextDraft.trim()
                        if (pos != null && txt.isNotEmpty()) {
                            pushUndoSnapshot()
                            val factor = (strokeSizeDp / 340f).coerceIn(0.03f, 0.14f)
                            elements.add(
                                PaintElement.TextItem(
                                    posNorm = pos,
                                    text = txt,
                                    color = selectedColor.copy(alpha = strokeOpacity),
                                    sizeFactor = factor
                                )
                            )
                        }
                        pendingTextNormPos = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight)
                ) {
                    Text("Place Text")
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingTextNormPos = null }) {
                    Text("Cancel", color = TextSecondary)
                }
            }
        )
    }
}

@Composable
private fun MinimalToolButton(
    tool: PaintTool,
    active: Boolean,
    onClick: () -> Unit
) {
    val scale by animateFloatAsState(
        targetValue = if (active) 1.06f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "tool_btn_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) HydroCyan.copy(alpha = 0.24f) else Color.Transparent,
        label = "tool_btn_bg"
    )
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(width = 34.dp, height = 27.dp)
            .scale(scale)
            .clip(RoundedCornerShape(8.dp))
            .background(bgColor)
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) HydroCyan.copy(alpha = 0.75f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .testTag("paint_tool_${tool.name.lowercase()}")
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = tool.label,
            tint = if (active) HydroCyan else PneumaIce.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp)
        )
    }
}

@Composable
private fun StudioIconAction(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    tint: Color = PneumaIce,
    onClick: () -> Unit
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(26.dp)
            .clip(RoundedCornerShape(7.dp))
            .background(if (enabled) StudioPillBg else Color.Transparent)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = description,
            tint = if (enabled) tint else TextMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(14.dp)
        )
    }
}

@Composable
private fun StudioCompactChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    activeColor: Color = HydroCyan,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(if (active) activeColor.copy(alpha = 0.20f) else StudioPillBg)
            .border(
                width = if (active) 1.dp else 0.dp,
                color = if (active) activeColor.copy(alpha = 0.7f) else Color.Transparent,
                shape = RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else TextSecondary,
            modifier = Modifier.size(12.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) activeColor else TextSecondary
        )
    }
}

@Composable
private fun LiveBrushPreviewPad(
    tool: PaintTool,
    color: Color,
    strokeSizeDp: Float,
    opacity: Float
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(StudioDeskBg)
            .border(1.dp, StudioDivider, RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(8.dp)) {
            val w = size.width
            val h = size.height
            val previewPath = Path().apply {
                moveTo(0f, h * 0.72f)
                cubicTo(w * 0.30f, h * 0.08f, w * 0.65f, h * 0.95f, w, h * 0.28f)
            }
            val effectiveColor = (if (tool == PaintTool.ERASER) PneumaIce else color).copy(
                alpha = if (tool == PaintTool.MARKER) (opacity * 0.48f) else opacity
            )
            val widthPx = (strokeSizeDp * 0.38f).coerceIn(2f, 14f).dp.toPx()
            if (tool == PaintTool.NEON) {
                drawPath(
                    previewPath,
                    color = color.copy(alpha = 0.35f * opacity),
                    style = Stroke(width = widthPx * 1.9f, cap = StrokeCap.Round)
                )
                drawPath(
                    previewPath,
                    color = Color.White.copy(alpha = 0.95f * opacity),
                    style = Stroke(width = widthPx * 0.55f, cap = StrokeCap.Round)
                )
            } else {
                drawPath(
                    previewPath,
                    color = effectiveColor,
                    style = Stroke(width = widthPx, cap = StrokeCap.Round)
                )
            }
        }
    }
}

private fun mirrorOffset(pt: Offset, mode: MirrorMode): Offset = when (mode) {
    MirrorMode.HORIZONTAL -> Offset(1f - pt.x, pt.y)
    MirrorMode.VERTICAL -> Offset(pt.x, 1f - pt.y)
    MirrorMode.NONE -> pt
}

private fun mirrorElement(elem: PaintElement, mode: MirrorMode): PaintElement? {
    if (mode == MirrorMode.NONE) return null
    return when (elem) {
        is PaintElement.StrokePath -> elem.copy(
            normPoints = elem.normPoints.map { mirrorOffset(it, mode) },
            sprayDots = elem.sprayDots.map { mirrorOffset(it, mode) }
        )
        is PaintElement.ShapeItem -> elem.copy(
            startNorm = mirrorOffset(elem.startNorm, mode),
            endNorm = mirrorOffset(elem.endNorm, mode)
        )
        is PaintElement.TextItem -> null
    }
}

private fun DrawScope.drawPaintElement(
    element: PaintElement,
    w: Float,
    h: Float,
    bgColor: Color
) {
    val baseDim = min(w, h)
    when (element) {
        is PaintElement.StrokePath -> {
            val strokePx = (element.strokeWidthFactor * baseDim).coerceAtLeast(1.5f)
            val drawColor = if (element.tool == PaintTool.ERASER) bgColor else element.color.copy(alpha = element.alpha)

            if (element.tool == PaintTool.SPRAY) {
                val dotRadius = (strokePx * 0.14f).coerceAtLeast(1.3f)
                element.sprayDots.forEach { d ->
                    drawCircle(
                        color = drawColor,
                        radius = dotRadius,
                        center = Offset(d.x * w, d.y * h)
                    )
                }
                return
            }

            if (element.normPoints.size == 1) {
                val p = Offset(element.normPoints[0].x * w, element.normPoints[0].y * h)
                if (element.tool == PaintTool.NEON) {
                    drawCircle(color = element.color.copy(alpha = 0.28f), radius = strokePx * 1.15f, center = p)
                    drawCircle(color = Color.White.copy(alpha = 0.95f), radius = strokePx * 0.38f, center = p)
                } else {
                    drawCircle(color = drawColor, radius = strokePx * 0.5f, center = p)
                }
                return
            }

            val path = buildSmoothComposePath(element.normPoints, w, h)
            when (element.tool) {
                PaintTool.NEON -> {
                    drawPath(
                        path = path,
                        color = element.color.copy(alpha = 0.24f * element.alpha),
                        style = Stroke(width = strokePx * 2.4f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = element.color.copy(alpha = 0.58f * element.alpha),
                        style = Stroke(width = strokePx * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                    drawPath(
                        path = path,
                        color = Color.White.copy(alpha = 0.95f * element.alpha),
                        style = Stroke(width = strokePx * 0.52f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                PaintTool.PEN -> {
                    drawPath(
                        path = path,
                        color = drawColor,
                        style = Stroke(width = (strokePx * 0.55f).coerceAtLeast(1.5f), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
                PaintTool.MARKER -> {
                    drawPath(
                        path = path,
                        color = drawColor,
                        style = Stroke(width = strokePx * 1.85f, cap = StrokeCap.Square, join = StrokeJoin.Bevel)
                    )
                }
                else -> {
                    drawPath(
                        path = path,
                        color = drawColor,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        is PaintElement.ShapeItem -> {
            val strokePx = (element.strokeWidthFactor * baseDim).coerceAtLeast(2f)
            val color = element.color.copy(alpha = element.alpha)
            val s = Offset(element.startNorm.x * w, element.startNorm.y * h)
            val e = Offset(element.endNorm.x * w, element.endNorm.y * h)
            val left = min(s.x, e.x)
            val top = min(s.y, e.y)
            val width = abs(e.x - s.x)
            val height = abs(e.y - s.y)
            val style = if (element.filled) Fill else Stroke(width = strokePx, cap = StrokeCap.Round, join = StrokeJoin.Round)

            when (element.tool) {
                PaintTool.LINE -> {
                    drawLine(color = color, start = s, end = e, strokeWidth = strokePx, cap = StrokeCap.Round)
                }
                PaintTool.ARROW -> {
                    drawLine(color = color, start = s, end = e, strokeWidth = strokePx, cap = StrokeCap.Round)
                    val angle = atan2((e.y - s.y).toDouble(), (e.x - s.x).toDouble())
                    val headLen = max(strokePx * 3.0f, 14f)
                    val a1 = angle - 0.52
                    val a2 = angle + 0.52
                    drawLine(
                        color = color,
                        start = e,
                        end = Offset(e.x - (headLen * cos(a1)).toFloat(), e.y - (headLen * sin(a1)).toFloat()),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color,
                        start = e,
                        end = Offset(e.x - (headLen * cos(a2)).toFloat(), e.y - (headLen * sin(a2)).toFloat()),
                        strokeWidth = strokePx,
                        cap = StrokeCap.Round
                    )
                }
                PaintTool.RECTANGLE -> {
                    drawRect(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        style = style
                    )
                }
                PaintTool.CIRCLE -> {
                    drawOval(
                        color = color,
                        topLeft = Offset(left, top),
                        size = Size(width, height),
                        style = style
                    )
                }
                PaintTool.STAR -> {
                    val cx = (s.x + e.x) * 0.5f
                    val cy = (s.y + e.y) * 0.5f
                    val outerR = max(width, height) * 0.5f
                    val innerR = outerR * 0.42f
                    val starPath = Path()
                    for (i in 0 until 10) {
                        val r = if (i % 2 == 0) outerR else innerR
                        val deg = -90.0 + i * 36.0
                        val rad = deg * PI / 180.0
                        val px = cx + (r * cos(rad)).toFloat()
                        val py = cy + (r * sin(rad)).toFloat()
                        if (i == 0) starPath.moveTo(px, py) else starPath.lineTo(px, py)
                    }
                    starPath.close()
                    drawPath(path = starPath, color = color, style = style)
                }
                else -> Unit
            }
        }

        is PaintElement.TextItem -> {
            val textPx = (element.sizeFactor * baseDim).coerceAtLeast(18f)
            val paint = Paint().apply {
                color = element.color.toArgb()
                textSize = textPx
                isAntiAlias = true
                isFakeBoldText = true
            }
            drawContext.canvas.nativeCanvas.drawText(
                element.text,
                element.posNorm.x * w,
                element.posNorm.y * h,
                paint
            )
        }
    }
}

private fun buildSmoothComposePath(points: List<Offset>, w: Float, h: Float): Path {
    val path = Path()
    if (points.isEmpty()) return path
    val p0 = Offset(points[0].x * w, points[0].y * h)
    path.moveTo(p0.x, p0.y)
    if (points.size == 2) {
        path.lineTo(points[1].x * w, points[1].y * h)
        return path
    }
    for (i in 1 until points.size - 1) {
        val curr = Offset(points[i].x * w, points[i].y * h)
        val next = Offset(points[i + 1].x * w, points[i + 1].y * h)
        val midX = (curr.x + next.x) * 0.5f
        val midY = (curr.y + next.y) * 0.5f
        path.quadraticTo(curr.x, curr.y, midX, midY)
    }
    val last = points.last()
    path.lineTo(last.x * w, last.y * h)
    return path
}

private fun sampleColorAt(norm: Offset, elements: List<PaintElement>, bgColor: Color): Color {
    val tol = 0.035f
    for (i in elements.indices.reversed()) {
        when (val elem = elements[i]) {
            is PaintElement.StrokePath -> {
                if (elem.tool == PaintTool.ERASER) continue
                val hit = elem.normPoints.any { pt ->
                    hypot((pt.x - norm.x).toDouble(), (pt.y - norm.y).toDouble()) < tol
                }
                if (hit) return elem.color
            }
            is PaintElement.ShapeItem -> {
                val minX = min(elem.startNorm.x, elem.endNorm.x) - tol
                val maxX = max(elem.startNorm.x, elem.endNorm.x) + tol
                val minY = min(elem.startNorm.y, elem.endNorm.y) - tol
                val maxY = max(elem.startNorm.y, elem.endNorm.y) + tol
                if (norm.x in minX..maxX && norm.y in minY..maxY) {
                    return elem.color
                }
            }
            is PaintElement.TextItem -> {
                if (abs(elem.posNorm.x - norm.x) < 0.08f && abs(elem.posNorm.y - norm.y) < 0.05f) {
                    return elem.color
                }
            }
        }
    }
    return bgColor
}

private fun renderArtworkBitmap(
    width: Int,
    height: Int,
    bgColor: Color,
    elements: List<PaintElement>
): Bitmap {
    val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bmp)
    canvas.drawColor(bgColor.toArgb())
    val w = width.toFloat()
    val h = height.toFloat()
    val baseDim = min(w, h)

    elements.forEach { elem ->
        when (elem) {
            is PaintElement.StrokePath -> {
                val strokePx = (elem.strokeWidthFactor * baseDim).coerceAtLeast(2f)
                val color = if (elem.tool == PaintTool.ERASER) bgColor else elem.color.copy(alpha = elem.alpha)
                val paint = Paint().apply {
                    isAntiAlias = true
                    this.color = color.toArgb()
                    style = Paint.Style.STROKE
                    strokeCap = if (elem.tool == PaintTool.MARKER) Paint.Cap.SQUARE else Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    strokeWidth = when (elem.tool) {
                        PaintTool.PEN -> (strokePx * 0.55f).coerceAtLeast(2f)
                        PaintTool.MARKER -> strokePx * 1.85f
                        else -> strokePx
                    }
                }

                if (elem.tool == PaintTool.SPRAY) {
                    paint.style = Paint.Style.FILL
                    val r = (strokePx * 0.14f).coerceAtLeast(1.6f)
                    elem.sprayDots.forEach { d ->
                        canvas.drawCircle(d.x * w, d.y * h, r, paint)
                    }
                } else if (elem.normPoints.size == 1) {
                    paint.style = Paint.Style.FILL
                    canvas.drawCircle(elem.normPoints[0].x * w, elem.normPoints[0].y * h, strokePx * 0.5f, paint)
                } else if (elem.normPoints.size >= 2) {
                    val path = android.graphics.Path()
                    path.moveTo(elem.normPoints[0].x * w, elem.normPoints[0].y * h)
                    for (i in 1 until elem.normPoints.size - 1) {
                        val cx = elem.normPoints[i].x * w
                        val cy = elem.normPoints[i].y * h
                        val nx = elem.normPoints[i + 1].x * w
                        val ny = elem.normPoints[i + 1].y * h
                        path.quadTo(cx, cy, (cx + nx) * 0.5f, (cy + ny) * 0.5f)
                    }
                    val last = elem.normPoints.last()
                    path.lineTo(last.x * w, last.y * h)

                    if (elem.tool == PaintTool.NEON) {
                        paint.color = elem.color.copy(alpha = 0.25f * elem.alpha).toArgb()
                        paint.strokeWidth = strokePx * 2.4f
                        canvas.drawPath(path, paint)
                        paint.color = elem.color.copy(alpha = 0.6f * elem.alpha).toArgb()
                        paint.strokeWidth = strokePx * 1.45f
                        canvas.drawPath(path, paint)
                        paint.color = Color.White.copy(alpha = 0.95f * elem.alpha).toArgb()
                        paint.strokeWidth = strokePx * 0.52f
                        canvas.drawPath(path, paint)
                    } else {
                        canvas.drawPath(path, paint)
                    }
                }
            }

            is PaintElement.ShapeItem -> {
                val strokePx = (elem.strokeWidthFactor * baseDim).coerceAtLeast(2.5f)
                val paint = Paint().apply {
                    isAntiAlias = true
                    color = elem.color.copy(alpha = elem.alpha).toArgb()
                    style = if (elem.filled) Paint.Style.FILL else Paint.Style.STROKE
                    strokeWidth = strokePx
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                }
                val sx = elem.startNorm.x * w
                val sy = elem.startNorm.y * h
                val ex = elem.endNorm.x * w
                val ey = elem.endNorm.y * h
                val left = min(sx, ex)
                val top = min(sy, ey)
                val right = max(sx, ex)
                val bottom = max(sy, ey)

                when (elem.tool) {
                    PaintTool.LINE -> canvas.drawLine(sx, sy, ex, ey, paint)
                    PaintTool.ARROW -> {
                        canvas.drawLine(sx, sy, ex, ey, paint)
                        val angle = atan2((ey - sy).toDouble(), (ex - sx).toDouble())
                        val headLen = max(strokePx * 3.0f, 18f)
                        canvas.drawLine(ex, ey, ex - (headLen * cos(angle - 0.52)).toFloat(), ey - (headLen * sin(angle - 0.52)).toFloat(), paint)
                        canvas.drawLine(ex, ey, ex - (headLen * cos(angle + 0.52)).toFloat(), ey - (headLen * sin(angle + 0.52)).toFloat(), paint)
                    }
                    PaintTool.RECTANGLE -> canvas.drawRect(left, top, right, bottom, paint)
                    PaintTool.CIRCLE -> canvas.drawOval(left, top, right, bottom, paint)
                    PaintTool.STAR -> {
                        val cx = (sx + ex) * 0.5f
                        val cy = (sy + ey) * 0.5f
                        val outerR = max(right - left, bottom - top) * 0.5f
                        val innerR = outerR * 0.42f
                        val star = android.graphics.Path()
                        for (i in 0 until 10) {
                            val r = if (i % 2 == 0) outerR else innerR
                            val rad = (-90.0 + i * 36.0) * PI / 180.0
                            val px = cx + (r * cos(rad)).toFloat()
                            val py = cy + (r * sin(rad)).toFloat()
                            if (i == 0) star.moveTo(px, py) else star.lineTo(px, py)
                        }
                        star.close()
                        canvas.drawPath(star, paint)
                    }
                    else -> Unit
                }
            }

            is PaintElement.TextItem -> {
                val textPx = (elem.sizeFactor * baseDim).coerceAtLeast(22f)
                val paint = Paint().apply {
                    isAntiAlias = true
                    color = elem.color.toArgb()
                    textSize = textPx
                    isFakeBoldText = true
                }
                canvas.drawText(elem.text, elem.posNorm.x * w, elem.posNorm.y * h, paint)
            }
        }
    }
    return bmp
}
