package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.CropSquare
import androidx.compose.material.icons.rounded.FilterNone
import androidx.compose.material.icons.rounded.Minimize
import androidx.compose.material.icons.rounded.VerticalSplit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.example.model.CursorShape
import com.example.model.PcWindow
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import kotlin.math.roundToInt

@Composable
fun DesktopWindowFrame(
    window: PcWindow,
    isFocused: Boolean,
    desktopWidthDp: Float,
    desktopHeightDp: Float,
    glassOpacity: Float,
    onFocus: () -> Unit,
    onMove: (Float, Float) -> Unit,
    onResize: (Float, Float) -> Unit,
    onMinimize: () -> Unit,
    onToggleMaximize: () -> Unit,
    onSnapLeft: () -> Unit,
    onSnapRight: () -> Unit,
    onClose: () -> Unit,
    content: @Composable () -> Unit
) {
    if (window.isMinimized) return

    val density = LocalDensity.current
    val effectiveX = if (window.isMaximized) 0f else window.xDp
    val effectiveY = if (window.isMaximized) 0f else window.yDp
    val effectiveW = if (window.isMaximized) desktopWidthDp else window.widthDp.coerceAtMost(desktopWidthDp.coerceAtLeast(320f))
    val effectiveH = if (window.isMaximized) desktopHeightDp else window.heightDp.coerceAtMost(desktopHeightDp.coerceAtLeast(240f))

    val shape = if (window.isMaximized) RoundedCornerShape(0.dp) else RoundedCornerShape(12.dp)
    val borderBrush = if (isFocused) {
        Brush.linearGradient(
            listOf(
                ChristmasColors.StarGold.copy(alpha = 0.85f),
                ChristmasColors.SantaCrimson.copy(alpha = 0.72f),
                ChristmasColors.FrostIce.copy(alpha = 0.78f)
            )
        )
    } else {
        Brush.linearGradient(
            listOf(
                HydroCardBorder.copy(alpha = 0.55f),
                ChristmasColors.FrostIce.copy(alpha = 0.25f)
            )
        )
    }

    Box(
        modifier = Modifier
            .zIndex(window.zIndex.toFloat())
            .offset {
                with(density) {
                    IntOffset(effectiveX.dp.toPx().roundToInt(), effectiveY.dp.toPx().roundToInt())
                }
            }
            .size(width = effectiveW.dp, height = effectiveH.dp)
            .shadow(
                elevation = if (isFocused) 22.dp else 8.dp,
                shape = shape,
                ambientColor = if (isFocused) ChristmasColors.StarGold.copy(alpha = 0.28f) else HydroCyan.copy(alpha = 0.18f),
                spotColor = Color.Black
            )
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(
                        ChristmasColors.PineVelvet.copy(alpha = glassOpacity.coerceIn(0.68f, 0.96f)),
                        FontaineNavy.copy(alpha = glassOpacity.coerceIn(0.72f, 0.96f))
                    )
                )
            )
            .border(width = if (isFocused) 1.4.dp else 1.dp, brush = borderBrush, shape = shape)
            .cursorOccluding()
            .pointerInput(window.id) {
                detectTapGestures(onPress = {
                    onFocus()
                })
            }
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Christmas Frosted Velvet Title Bar
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(38.dp)
                    .cursorShape(CursorShape.MOVE)
                    .background(
                        Brush.horizontalGradient(
                            colors = if (isFocused) {
                                listOf(
                                    Color(0xFF0A2622).copy(alpha = 0.96f),
                                    Color(0xFF133B33).copy(alpha = 0.95f),
                                    Color(0xFF42101E).copy(alpha = 0.94f)
                                )
                            } else {
                                listOf(
                                    FontaineNavy.copy(alpha = 0.92f),
                                    Color(0xFF10242A).copy(alpha = 0.92f)
                                )
                            }
                        )
                    )
                    .pointerInput(window.id, window.isMaximized) {
                        detectTapGestures(
                            onTap = { onFocus() },
                            onDoubleTap = { onToggleMaximize() }
                        )
                    }
                    .pointerInput(window.id, window.isMaximized, density.density) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                if (!window.isMaximized) {
                                    val dxDp = dragAmount.x / density.density
                                    val dyDp = dragAmount.y / density.density
                                    onMove(dxDp, dyDp)
                                }
                            }
                        )
                    }
                    .padding(horizontal = 10.dp)
            ) {
                PcAppIconBadge(appType = window.appType, size = 20.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = window.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (isFocused) TextPrimary else TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )

                // Snap Left / Right pills
                WindowCaptionButton(
                    icon = Icons.Rounded.VerticalSplit,
                    contentDescription = "Snap Left",
                    tint = TextSecondary,
                    onClick = onSnapLeft,
                    modifier = Modifier.testTag("window_snap_left_${window.appType.name.lowercase()}")
                )
                Spacer(modifier = Modifier.width(2.dp))
                // Minimize
                WindowCaptionButton(
                    icon = Icons.Rounded.Minimize,
                    contentDescription = "Minimize",
                    tint = TextPrimary,
                    onClick = onMinimize,
                    modifier = Modifier.testTag("window_min_${window.appType.name.lowercase()}")
                )
                Spacer(modifier = Modifier.width(2.dp))
                // Maximize / Restore
                WindowCaptionButton(
                    icon = if (window.isMaximized) Icons.Rounded.FilterNone else Icons.Rounded.CropSquare,
                    contentDescription = if (window.isMaximized) "Restore" else "Maximize",
                    tint = PneumaIce,
                    onClick = onToggleMaximize,
                    modifier = Modifier.testTag("window_max_${window.appType.name.lowercase()}")
                )
                Spacer(modifier = Modifier.width(2.dp))
                // Close
                WindowCaptionButton(
                    icon = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    bgColor = WindowCloseRed.copy(alpha = 0.25f),
                    onClick = onClose,
                    modifier = Modifier.testTag("window_close_${window.appType.name.lowercase()}")
                )
            }

            // Festive Christmas Ribbon & Frost Garland Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.5.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                Color.Transparent,
                                if (isFocused) ChristmasColors.SantaCrimson.copy(alpha = 0.85f) else HydroCardBorder.copy(alpha = 0.4f),
                                if (isFocused) ChristmasColors.StarGold.copy(alpha = 0.92f) else HydroCardBorder.copy(alpha = 0.4f),
                                if (isFocused) ChristmasColors.FrostIce.copy(alpha = 0.85f) else Color.Transparent,
                                if (isFocused) ChristmasColors.HollyLeaf.copy(alpha = 0.78f) else Color.Transparent,
                                Color.Transparent
                            )
                        )
                    )
            )

            // App Body
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .weight(1f)
            ) {
                content()
            }
        }

        // Bottom-right resize grip when not maximized
        if (!window.isMaximized) {
            Box(
                contentAlignment = Alignment.BottomEnd,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .size(22.dp)
                    .cursorShape(CursorShape.RESIZE)
                    .pointerInput(window.id, density.density) {
                        detectDragGestures(
                            onDragStart = { onFocus() },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                onResize(
                                    dragAmount.x / density.density,
                                    dragAmount.y / density.density
                                )
                            }
                        )
                    }
                    .padding(4.dp)
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ChristmasColors.FrostIce.copy(alpha = 0.78f)))
                    Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ChristmasColors.SantaCrimson.copy(alpha = 0.80f)))
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(ChristmasColors.StarGold.copy(alpha = 0.90f)))
                    }
                }
            }
        }
    }
}

@Composable
private fun WindowCaptionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    tint: Color,
    bgColor: Color = Color.White.copy(alpha = 0.06f),
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(30.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .clickable(onClick = onClick)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(15.dp)
        )
    }
}
