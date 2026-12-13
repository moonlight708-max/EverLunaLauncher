package com.example.ui.components

import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.semantics.SemanticsPropertyKey
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.model.CursorShape
import kotlin.math.PI
import kotlin.math.cos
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

data class ShockwaveColorPalette(
    val primary: Color,
    val secondary: Color,
    val core: Color,
    val tier: Int
)

/**
 * Progressive Light Form I color spectrum as the user charges the Light Radiance Burst (0%..300%):
 * Tier 0-1: Solar Gold + Prism Cyan + Dawn Ivory
 * Tier 2:   Opal Rose + Celestial Aqua + Pearl
 * Tier 3:   Radiant Sun-Amber + Diamond Prism + Pure Cream
 * Tier 4:   Diamond Supernova White + Prismatic Gold
 */
fun shockwavePaletteForCharge(
    chargeLevel: Float,
    isFormTwo: Boolean = false,
    cursorForm: Int = 1
): ShockwaveColorPalette {
    val c = chargeLevel.coerceIn(0f, 3.0f)

    val dawnGold = Color(0xFFFFD86B)
    val prismCyan = Color(0xFF7AF6FF)
    val dawnIvory = Color(0xFFFFFDF0)

    val opalRose = Color(0xFFFFA6E2)
    val aquaPrism = Color(0xFF69F6FF)
    val pearlCore = Color(0xFFFFF7FC)

    val sunAmber = Color(0xFFFFB636)
    val diamondAqua = Color(0xFF9DFBFF)
    val sunCream = Color(0xFFFFFFEE)

    val supernovaDiamond = Color(0xFFFFFFFF)
    val supernovaGold = Color(0xFFFFE97D)

    return when {
        c < 1.15f -> ShockwaveColorPalette(
            primary = dawnGold,
            secondary = prismCyan,
            core = dawnIvory,
            tier = if (c >= 1.0f) 1 else 0
        )
        c < 1.90f -> {
            val t = ((c - 1.15f) / 0.75f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(dawnGold, opalRose, t),
                secondary = lerp(prismCyan, aquaPrism, t),
                core = lerp(dawnIvory, pearlCore, t),
                tier = 2
            )
        }
        c < 2.55f -> {
            val t = ((c - 1.90f) / 0.65f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(opalRose, sunAmber, t),
                secondary = lerp(aquaPrism, diamondAqua, t),
                core = lerp(pearlCore, sunCream, t),
                tier = 3
            )
        }
        else -> {
            val t = ((c - 2.55f) / 0.45f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(sunAmber, supernovaDiamond, t),
                secondary = lerp(diamondAqua, supernovaGold, t),
                core = lerp(sunCream, Color.White, t),
                tier = 4
            )
        }
    }
}

data class ThunderShockwaveEvent(
    val token: Int = 0,
    val originXpx: Float = 0f,
    val originYpx: Float = 0f,
    val powerLevel: Float = 1f,
    val isFormTwo: Boolean = false,
    val cursorForm: Int = 1,
    val effectStyle: Int = 0,
    val triggeredAtMs: Long = 0L
)

@Stable
class ThunderShockwaveHostState {
    var isActive by mutableStateOf(false)
    var originXpx by mutableFloatStateOf(0f)
    var originYpx by mutableFloatStateOf(0f)
    var currentRadiusPx by mutableFloatStateOf(0f)
    var normalizedProgress by mutableFloatStateOf(0f)
    var powerLevel by mutableFloatStateOf(1f)
    var isFormTwo by mutableStateOf(false)
    var cursorForm by mutableStateOf(1)
    var effectStyle by mutableStateOf(0)
    var waveSpeedPxPerMs by mutableFloatStateOf(2.0f)
    var waveStartUptimeMs by mutableLongStateOf(0L)
    var frameUptimeMs by mutableLongStateOf(0L)
}

val LocalThunderShockwave = compositionLocalOf<ThunderShockwaveHostState?> { null }

/**
 * Reacts with smooth buoyant Light-Wave levitation, iridescent prismatic glass sheen,
 * and specular 4-point diamond glint when a Light Radiance wave sweeps over UI elements.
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

            val power = activeHost.powerLevel.coerceIn(1f, 3f)
            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val impactTimeMs = activeHost.waveStartUptimeMs + (dist / activeHost.waveSpeedPxPerMs.coerceAtLeast(0.4f)).toLong()
            val elapsedAfterHitMs = activeHost.frameUptimeMs - impactTimeMs
            if (elapsedAfterHitMs < 0L) return@graphicsLayer

            val waveNorm = (elapsedAfterHitMs / 640f).coerceIn(0f, 1f)
            if (waveNorm >= 1f) return@graphicsLayer

            val powerMult = 1f + (power - 1f) * 0.52f
            val env = (1f - waveNorm) * (1f - waveNorm)
            val swell = sin(waveNorm * PI).toFloat()
            val rippleHarmonic = sin(waveNorm * PI * 1.85).toFloat() * env

            val dirX = dx / dist
            val dirY = dy / dist
            val glidePx = 11.dp.toPx() * intensity * powerMult * rippleHarmonic

            translationX = dirX * glidePx * 0.65f
            translationY = dirY * glidePx * 0.45f - (11.dp.toPx() * intensity * powerMult * swell)

            val sc = 1f + (0.16f * intensity * powerMult * swell).coerceAtMost(0.30f)
            scaleX = sc
            scaleY = sc
            rotationZ = (dx / 300f).coerceIn(-1f, 1f) * 5.2f * intensity * powerMult * swell
        }
        .drawWithContent {
            drawContent()
            val activeHost = host
            val center = itemCenterPx
            if (activeHost == null || !activeHost.isActive || center == null) return@drawWithContent

            val power = activeHost.powerLevel.coerceIn(1f, 3f)
            val cr = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())
            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val impactTimeMs = activeHost.waveStartUptimeMs + (dist / activeHost.waveSpeedPxPerMs.coerceAtLeast(0.4f)).toLong()
            val elapsedAfterHitMs = activeHost.frameUptimeMs - impactTimeMs
            if (elapsedAfterHitMs < 0L) return@drawWithContent

            val surgeNorm = (elapsedAfterHitMs / 620f).coerceIn(0f, 1f)
            if (surgeNorm >= 1f) return@drawWithContent

            val powerMult = 1f + (power - 1f) * 0.46f
            val palette = shockwavePaletteForCharge(power)
            val surgeAlpha = (sin(surgeNorm * PI).toFloat() * (1f - surgeNorm * 0.30f)).coerceIn(0f, 1f)
            if (surgeAlpha <= 0.01f) return@drawWithContent

            val effectiveStrength = (intensity * powerMult).coerceIn(0.45f, 1.85f)

            // Soft Luminous Prism Wash + Diagonal Glass Sheen Sweep
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = (surgeAlpha * 0.28f * effectiveStrength).coerceAtMost(0.65f)),
                        palette.core.copy(alpha = (surgeAlpha * 0.32f * effectiveStrength).coerceAtMost(0.70f)),
                        palette.secondary.copy(alpha = (surgeAlpha * 0.24f * effectiveStrength).coerceAtMost(0.60f))
                    )
                ),
                cornerRadius = cr
            )
            val clipRoundPath = Path().apply {
                addRoundRect(RoundRect(0f, 0f, size.width, size.height, cr))
            }
            clipPath(clipRoundPath) {
                val sheenX = -size.width * 0.4f + (size.width * 1.8f) * surgeNorm
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette.secondary.copy(alpha = surgeAlpha * 0.48f),
                            Color.White.copy(alpha = surgeAlpha * 0.72f),
                            palette.primary.copy(alpha = surgeAlpha * 0.42f),
                            Color.Transparent
                        ),
                        startX = sheenX - 24.dp.toPx(),
                        endX = sheenX + 24.dp.toPx()
                    ),
                    start = Offset(sheenX - 12.dp.toPx(), 0f),
                    end = Offset(sheenX + 12.dp.toPx(), size.height),
                    strokeWidth = 34.dp.toPx()
                )
            }
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = surgeAlpha * 0.94f),
                        Color.White.copy(alpha = surgeAlpha * 0.90f),
                        palette.secondary.copy(alpha = surgeAlpha * 0.94f)
                    )
                ),
                cornerRadius = cr,
                style = Stroke(width = (1.9.dp.toPx() * effectiveStrength).coerceIn(1.1.dp.toPx(), 3.4.dp.toPx()))
            )

            // Facing Edge Prism Lens Glint + 4-Point Specular Star
            val impactEdgeX = (size.width * 0.5f - (dx / dist) * size.width * 0.40f).coerceIn(4f, size.width - 4f)
            val impactEdgeY = (size.height * 0.5f - (dy / dist) * size.height * 0.40f).coerceIn(4f, size.height - 4f)
            val glintPos = Offset(impactEdgeX, impactEdgeY)
            val starR = 5.6.dp.toPx() * effectiveStrength * (1f - surgeNorm * 0.28f)
            drawCircle(
                color = palette.primary.copy(alpha = surgeAlpha * 0.45f),
                radius = starR * 1.45f,
                center = glintPos
            )
            val starPath = Path().apply {
                val inner = starR * 0.25f
                moveTo(glintPos.x, glintPos.y - starR * 1.35f)
                lineTo(glintPos.x + inner, glintPos.y - inner)
                lineTo(glintPos.x + starR * 1.35f, glintPos.y)
                lineTo(glintPos.x + inner, glintPos.y + inner)
                lineTo(glintPos.x, glintPos.y + starR * 1.35f)
                lineTo(glintPos.x - inner, glintPos.y + inner)
                lineTo(glintPos.x - starR * 1.35f, glintPos.y)
                lineTo(glintPos.x - inner, glintPos.y - inner)
                close()
            }
            drawPath(starPath, color = Color.White.copy(alpha = surgeAlpha * 0.95f))
        }
}
