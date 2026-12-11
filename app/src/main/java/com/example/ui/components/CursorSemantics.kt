package com.example.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CursorShape
import kotlin.math.PI
import kotlin.math.hypot
import kotlin.math.sin

val IsCursorOccludingKey = SemanticsPropertyKey<Boolean>("IsCursorOccluding")
val CursorShapeOverrideKey = SemanticsPropertyKey<CursorShape>("CursorShapeOverride")

fun Modifier.cursorOccluding(): Modifier = semantics {
    this[IsCursorOccludingKey] = true
}

fun Modifier.cursorShape(shape: CursorShape): Modifier = semantics {
    this[CursorShapeOverrideKey] = shape
}

data class ThunderShockwaveEvent(
    val token: Int = 0,
    val originXpx: Float = 0f,
    val originYpx: Float = 0f,
    val triggeredAtMs: Long = 0L
)

@Stable
class ThunderShockwaveHostState {
    var isActive by mutableStateOf(false)
    var originXpx by mutableFloatStateOf(0f)
    var originYpx by mutableFloatStateOf(0f)
    var currentRadiusPx by mutableFloatStateOf(0f)
    var normalizedProgress by mutableFloatStateOf(0f)
}

val LocalThunderShockwave = compositionLocalOf<ThunderShockwaveHostState?> { null }

/**
 * Reacts physically and electrically when the cursor's Thunder Shockwave sweeps past this composable's
 * physical screen coordinates—without triggering Compose recompositions during the wave!
 */
fun Modifier.thunderShockwaveReactive(
    intensity: Float = 1f,
    cornerRadiusDp: Dp = 10.dp
): Modifier = composed {
    val host = LocalThunderShockwave.current
    var itemCenterPx by remember { mutableStateOf<Offset?>(null) }

    this
        .onGloballyPositioned { coords ->
            if (!coords.isAttached) return@onGloballyPositioned
            val pos = coords.positionInWindow()
            itemCenterPx = Offset(
                x = pos.x + coords.size.width * 0.5f,
                y = pos.y + coords.size.height * 0.5f
            )
        }
        .graphicsLayer {
            val activeHost = host
            val center = itemCenterPx
            if (activeHost == null || !activeHost.isActive || center == null) return@graphicsLayer

            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val lagPx = activeHost.currentRadiusPx - dist
            if (lagPx <= 0f) return@graphicsLayer

            val elapsedNorm = (lagPx / 540f).coerceIn(0f, 1f)
            if (elapsedNorm >= 1f) return@graphicsLayer

            val env = (1f - elapsedNorm) * (1f - elapsedNorm)
            val kickWave = sin(elapsedNorm * PI * 2.5).toFloat() * env
            val pulseBoost = sin(elapsedNorm * PI).toFloat() * env

            val dirX = dx / dist
            val dirY = dy / dist
            val knockPx = 16.dp.toPx() * intensity * kickWave
            translationX = dirX * knockPx
            translationY = dirY * knockPx - (6.dp.toPx() * intensity * pulseBoost)

            val sc = 1f + 0.22f * intensity * pulseBoost
            scaleX = sc
            scaleY = sc
            rotationZ = (dx / 240f).coerceIn(-1f, 1f) * 13f * intensity * kickWave
        }
        .drawWithContent {
            drawContent()
            val activeHost = host
            val center = itemCenterPx
            if (activeHost == null || !activeHost.isActive || center == null) return@drawWithContent

            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val lagPx = activeHost.currentRadiusPx - dist
            if (lagPx <= 0f) return@drawWithContent

            val elapsedNorm = (lagPx / 540f).coerceIn(0f, 1f)
            if (elapsedNorm >= 1f) return@drawWithContent

            val surgeAlpha = (sin(elapsedNorm * PI).toFloat() * (1f - elapsedNorm * 0.55f)).coerceIn(0f, 1f)
            if (surgeAlpha <= 0.01f) return@drawWithContent

            val electricBlue = Color(0xFF00E5FF)
            val electricGold = Color(0xFFFFD54F)
            val cr = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())
            val effectiveStrength = intensity.coerceIn(0.45f, 1.15f)

            // 1. Electric Blue-Gold surge wash over the item
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        electricBlue.copy(alpha = surgeAlpha * 0.34f * effectiveStrength),
                        electricGold.copy(alpha = surgeAlpha * 0.28f * effectiveStrength),
                        Color.White.copy(alpha = surgeAlpha * 0.16f * effectiveStrength)
                    )
                ),
                cornerRadius = cr
            )

            // 2. Crackling Blue & Gold border aura
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        electricBlue.copy(alpha = surgeAlpha * 0.92f),
                        electricGold.copy(alpha = surgeAlpha * 0.92f)
                    )
                ),
                cornerRadius = cr,
                style = Stroke(width = (1.9.dp.toPx() * effectiveStrength).coerceAtLeast(1.2.dp.toPx()))
            )

            // 3. Impact spark glint on the side facing the shockwave origin
            val impactEdgeX = (size.width * 0.5f - (dx / dist) * size.width * 0.42f).coerceIn(2f, size.width - 2f)
            val impactEdgeY = (size.height * 0.5f - (dy / dist) * size.height * 0.42f).coerceIn(2f, size.height - 2f)
            val sparkPos = Offset(impactEdgeX, impactEdgeY)
            drawCircle(
                color = electricGold.copy(alpha = surgeAlpha * 0.55f),
                radius = 6.dp.toPx() * effectiveStrength,
                center = sparkPos
            )
            drawCircle(
                color = Color.White.copy(alpha = surgeAlpha * 0.92f),
                radius = 2.dp.toPx() * effectiveStrength,
                center = sparkPos
            )
        }
}
