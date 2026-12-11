package com.example.ui.apps

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.Colorize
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
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.SystemRepository
import com.example.ui.components.cursorOccluding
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
import kotlin.math.sin
import kotlin.random.Random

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
    NONE("Mirror Off"),
    HORIZONTAL("H-Mirror"),
    VERTICAL("V-Mirror")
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

    var canvasBgColor by remember { mutableStateOf(Color.White) }
    val elements = remember { mutableStateListOf<PaintElement>() }
    val undoStack = remember { mutableStateListOf<PaintCanvasSnapshot>() }
    val redoStack = remember { mutableStateListOf<PaintCanvasSnapshot>() }

    var liveDraftElement by remember { mutableStateOf<PaintElement?>(null) }
    var liveMirrorDraft by remember { mutableStateOf<PaintElement?>(null) }
    var canvasPixelSize by remember { mutableStateOf(IntSize(1000, 600)) }

    var pendingTextNormPos by remember { mutableStateOf<Offset?>(null) }
    var pendingTextDraft by remember { mutableStateOf("") }
    var lastSavedPath by remember { mutableStateOf<String?>(null) }

    val colorPalette = remember {
        listOf(
            Color(0xFF090F24),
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
        scope.launch(Dispatchers.Default) {
            val bitmap = renderArtworkBitmap(1600, 1000, bg, currentElements)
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

    // Studio Atmosphere Backdrop
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(Color(0xFF0E2042), Color(0xFF060E1F), Color(0xFF030814))
                )
            )
            .testTag("hydro_paint_window")
    ) {
        // Subtle architectural drafting dots on the dark studio desk
        Canvas(modifier = Modifier.fillMaxSize()) {
            val spacing = 22.dp.toPx()
            var y = spacing * 0.5f
            while (y < size.height) {
                var x = spacing * 0.5f
                while (x < size.width) {
                    drawCircle(
                        color = HydroCyan.copy(alpha = 0.08f),
                        radius = 1.dp.toPx(),
                        center = Offset(x, y)
                    )
                    x += spacing
                }
                y += spacing
            }
        }

        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(8.dp)
        ) {
            // Top Floating Glass Command Bar (3 harmonious pods)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Left Pod: Atelier Crest + Undo/Redo/Clear
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(HydroGlassDark.copy(alpha = 0.90f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(HydroCyan, Color(0xFF2563EB))))
                    ) {
                        Icon(Icons.Rounded.Brush, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                    }
                    Column {
                        Text(
                            text = "Atelier Paint",
                            style = MaterialTheme.typography.labelMedium,
                            color = PneumaIce,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${elements.size} layer strokes",
                            fontSize = 9.sp,
                            color = TextMuted
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))
                    StudioPillAction(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        label = "Undo",
                        enabled = undoStack.isNotEmpty(),
                        onClick = { performUndo() }
                    )
                    StudioPillAction(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        label = "Redo",
                        enabled = redoStack.isNotEmpty(),
                        onClick = { performRedo() }
                    )
                    StudioPillAction(
                        icon = Icons.Rounded.DeleteSweep,
                        label = "Clear",
                        enabled = elements.isNotEmpty(),
                        accent = WindowCloseRed,
                        onClick = {
                            pushUndoSnapshot()
                            elements.clear()
                            onShowToast("Canvas cleared")
                        }
                    )
                }

                // Center Pod: Paper Backdrops + Assist Toggles (Grid / Symmetry)
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(HydroGlassDark.copy(alpha = 0.88f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Text("Canvas", fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
                    listOf(
                        "White" to Color.White,
                        "Cream" to Color(0xFFFAF3E0),
                        "Midnight" to Color(0xFF071124),
                        "Slate" to Color(0xFF1E293B)
                    ).forEach { (paperLabel, paperColor) ->
                        val isCurrentBg = canvasBgColor == paperColor
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(paperColor)
                                .border(
                                    width = if (isCurrentBg) 2.2.dp else 1.dp,
                                    color = if (isCurrentBg) HydroCyan else HydroCardBorder,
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

                    Spacer(modifier = Modifier.width(4.dp))

                    StudioTogglePill(
                        icon = Icons.Rounded.GridOn,
                        label = "Grid",
                        active = showGrid,
                        onClick = { showGrid = !showGrid }
                    )

                    StudioTogglePill(
                        icon = Icons.Rounded.Flip,
                        label = mirrorMode.label,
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
                }

                // Right Pod: Wallpaper & Save PNG
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(HydroGlassDark.copy(alpha = 0.90f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.55f), RoundedCornerShape(14.dp))
                        .padding(horizontal = 8.dp, vertical = 5.dp)
                ) {
                    if (lastSavedPath != null) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(HydroEmerald.copy(alpha = 0.16f))
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = HydroEmerald, modifier = Modifier.size(12.dp))
                            Text("Saved", fontSize = 10.sp, color = HydroEmerald)
                        }
                    }

                    OutlinedButton(
                        onClick = { exportAndSave(applyAsWallpaper = true) },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .height(31.dp)
                            .testTag("paint_set_wallpaper_button"),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.Wallpaper, contentDescription = null, tint = RoyalGold, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Wallpaper", fontSize = 11.sp, color = RoyalGold, fontWeight = FontWeight.Medium)
                    }

                    Button(
                        onClick = { exportAndSave(applyAsWallpaper = false) },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight),
                        modifier = Modifier
                            .height(31.dp)
                            .testTag("paint_save_button"),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Save PNG", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Middle Studio Workspace: 2-Column Floating Tool Palette + Elevated Artboard
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                // Left Floating 2-Column Tool Palette (all 14 tools organized cleanly)
                Column(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .width(114.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(HydroGlassDark.copy(alpha = 0.90f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.5f), RoundedCornerShape(16.dp))
                        .verticalScroll(rememberScrollState())
                        .padding(8.dp)
                ) {
                    listOf("Brushes", "Tools", "Shapes").forEach { groupName ->
                        val groupTools = PaintTool.entries.filter { it.group == groupName }
                        Text(
                            text = groupName.uppercase(),
                            fontSize = 8.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextMuted,
                            modifier = Modifier.padding(start = 2.dp, top = 2.dp)
                        )
                        val rows = groupTools.chunked(2)
                        rows.forEach { pair ->
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                pair.forEach { tool ->
                                    AtelierToolTile(
                                        tool = tool,
                                        active = selectedTool == tool,
                                        onClick = { selectedTool = tool },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (pair.size == 1) {
                                    Spacer(modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Elevated Artboard Stage
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xFF040A17).copy(alpha = 0.72f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                        .padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .shadow(18.dp, RoundedCornerShape(10.dp))
                            .clip(RoundedCornerShape(10.dp))
                            .clipToBounds()
                            .background(canvasBgColor)
                            .border(1.4.dp, HydroCyan.copy(alpha = 0.45f), RoundedCornerShape(10.dp))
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
                                    Color.Black.copy(alpha = 0.09f)
                                } else {
                                    Color.White.copy(alpha = 0.11f)
                                }
                                for (i in 1..7) {
                                    val gx = size.width * (i / 8f)
                                    drawLine(gridColor, Offset(gx, 0f), Offset(gx, size.height), strokeWidth = 1f)
                                }
                                for (j in 1..4) {
                                    val gy = size.height * (j / 5f)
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
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                    )
                                }
                                MirrorMode.VERTICAL -> {
                                    drawLine(
                                        color = RoyalGold.copy(alpha = 0.65f),
                                        start = Offset(0f, size.height * 0.5f),
                                        end = Offset(size.width, size.height * 0.5f),
                                        strokeWidth = 1.5.dp.toPx(),
                                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 8f))
                                    )
                                }
                                MirrorMode.NONE -> Unit
                            }
                        }

                        // Subtle Floating Canvas HUD Pill
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(FontaineNavy.copy(alpha = 0.72f))
                                .border(0.8.dp, HydroCyan.copy(alpha = 0.38f), RoundedCornerShape(8.dp))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "${selectedTool.label} • ${strokeSizeDp.toInt()}px • ${canvasPixelSize.width}×${canvasPixelSize.height}",
                                fontSize = 10.sp,
                                color = PneumaIce
                            )
                        }
                    }
                }
            }

            // Bottom Floating Studio Dock: Live Brush Stroke Preview + Sliders + Swatches
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(HydroGlassDark.copy(alpha = 0.92f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.55f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            ) {
                // Live Stroke Preview Card
                LiveBrushPreviewPad(
                    tool = selectedTool,
                    color = selectedColor,
                    strokeSizeDp = strokeSizeDp,
                    opacity = strokeOpacity
                )

                // Quick Size Presets + Sliders
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    listOf(4f, 10f, 20f, 34f).forEach { preset ->
                        val active = abs(strokeSizeDp - preset) < 2.5f
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(if (active) HydroCyan.copy(alpha = 0.24f) else HydroSurfaceElevated)
                                .border(
                                    1.dp,
                                    if (active) HydroCyan else HydroCardBorder.copy(alpha = 0.35f),
                                    CircleShape
                                )
                                .clickable { strokeSizeDp = preset }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size((preset * 0.34f + 2f).coerceIn(3f, 14f).dp)
                                    .clip(CircleShape)
                                    .background(if (active) HydroCyan else PneumaIce)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.width(102.dp)) {
                    Text("Size ${strokeSizeDp.toInt()}px", fontSize = 9.sp, color = TextSecondary)
                    Slider(
                        value = strokeSizeDp,
                        onValueChange = { strokeSizeDp = it },
                        valueRange = 2f..44f,
                        colors = SliderDefaults.colors(thumbColor = HydroCyan, activeTrackColor = HydroCyan),
                        modifier = Modifier.height(20.dp)
                    )
                }

                Column(modifier = Modifier.width(92.dp)) {
                    Text("Alpha ${(strokeOpacity * 100).toInt()}%", fontSize = 9.sp, color = TextSecondary)
                    Slider(
                        value = strokeOpacity,
                        onValueChange = { strokeOpacity = it },
                        valueRange = 0.15f..1.0f,
                        colors = SliderDefaults.colors(thumbColor = RoyalGold, activeTrackColor = RoyalGold),
                        modifier = Modifier.height(20.dp)
                    )
                }

                // Shape Fill Toggle
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (shapeFilled) RoyalGold.copy(alpha = 0.22f) else HydroSurfaceElevated)
                        .border(
                            1.dp,
                            if (shapeFilled) RoyalGold else HydroCardBorder.copy(alpha = 0.45f),
                            RoundedCornerShape(9.dp)
                        )
                        .clickable { shapeFilled = !shapeFilled }
                        .padding(horizontal = 9.dp, vertical = 7.dp)
                ) {
                    Text(
                        text = if (shapeFilled) "Filled" else "Outline",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (shapeFilled) RoyalGold else PneumaIce
                    )
                }

                // Jewel Color Swatches Strip
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 2.dp)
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
                                .size(25.dp)
                                .scale(swatchScale)
                                .clip(CircleShape)
                                .background(swatch)
                                .border(
                                    width = if (isSelected) 2.5.dp else 1.dp,
                                    color = if (isSelected) RoyalGold else Color.White.copy(alpha = 0.35f),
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
private fun AtelierToolTile(
    tool: PaintTool,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scale by animateFloatAsState(
        targetValue = if (active) 1.04f else 1.0f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 420f),
        label = "tool_tile_scale"
    )
    val bgColor by animateColorAsState(
        targetValue = if (active) HydroCyan.copy(alpha = 0.24f) else HydroSurfaceElevated.copy(alpha = 0.55f),
        label = "tool_tile_bg"
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .scale(scale)
            .clip(RoundedCornerShape(10.dp))
            .background(bgColor)
            .border(
                width = if (active) 1.3.dp else 0.7.dp,
                color = if (active) HydroCyan else HydroCardBorder.copy(alpha = 0.30f),
                shape = RoundedCornerShape(10.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 6.dp, horizontal = 3.dp)
            .testTag("paint_tool_${tool.name.lowercase()}")
    ) {
        Icon(
            imageVector = tool.icon,
            contentDescription = tool.label,
            tint = if (active) HydroCyan else PneumaIce,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = tool.label,
            fontSize = 9.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) HydroCyan else TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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
            .size(width = 64.dp, height = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(AbyssalMidnight.copy(alpha = 0.85f))
            .border(1.dp, HydroCardBorder.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val w = size.width
            val h = size.height
            val previewPath = Path().apply {
                moveTo(0f, h * 0.72f)
                cubicTo(w * 0.30f, h * 0.08f, w * 0.65f, h * 0.95f, w, h * 0.28f)
            }
            val effectiveColor = (if (tool == PaintTool.ERASER) PneumaIce else color).copy(
                alpha = if (tool == PaintTool.MARKER) (opacity * 0.48f) else opacity
            )
            val widthPx = (strokeSizeDp * 0.38f).coerceIn(2f, 13f).dp.toPx()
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

@Composable
private fun StudioPillAction(
    icon: ImageVector,
    label: String,
    enabled: Boolean = true,
    accent: Color = PneumaIce,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(HydroSurfaceElevated.copy(alpha = if (enabled) 0.85f else 0.32f))
            .border(0.8.dp, HydroCardBorder.copy(alpha = if (enabled) 0.45f else 0.16f), RoundedCornerShape(8.dp))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (enabled) accent else TextMuted,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            color = if (enabled) TextPrimary else TextMuted
        )
    }
}

@Composable
private fun StudioTogglePill(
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
            .background(if (active) activeColor.copy(alpha = 0.20f) else HydroSurfaceElevated.copy(alpha = 0.65f))
            .border(
                1.dp,
                if (active) activeColor else HydroCardBorder.copy(alpha = 0.4f),
                RoundedCornerShape(8.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (active) activeColor else TextSecondary,
            modifier = Modifier.size(13.dp)
        )
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
            color = if (active) activeColor else TextSecondary
        )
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
