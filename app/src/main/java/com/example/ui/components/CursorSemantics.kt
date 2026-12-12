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
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Computes progressive lightning colors as the user holds the Thunder Skill longer,
 * adapting seamlessly for both Form I (Storm Blue-Gold) and VIP Form II (Sovereign Violet-Crimson-Gold).
 */
fun shockwavePaletteForCharge(
    chargeLevel: Float,
    isFormTwo: Boolean = false,
    cursorForm: Int = if (isFormTwo) 2 else 1
): ShockwaveColorPalette {
    val c = chargeLevel.coerceIn(0f, 3.0f)
    val basePrimary = when (cursorForm) {
        3 -> Color(0xFF00F5FF)
        2 -> Color(0xFFD500F9)
        else -> Color(0xFF00E5FF)
    }
    val baseSecondary = when (cursorForm) {
        3 -> Color(0xFFFF4ECD)
        2 -> Color(0xFFFFD740)
        else -> Color(0xFFFFD54F)
    }
    val baseCore = when (cursorForm) {
        3 -> Color(0xFFFFE066)
        2 -> Color(0xFFFFF5E1)
        else -> Color(0xFFFFF8D6)
    }

    val violet = when (cursorForm) {
        3 -> Color(0xFFE040FB)
        2 -> Color(0xFFFF1744)
        else -> Color(0xFFB388FF)
    }
    val magenta = when (cursorForm) {
        3 -> Color(0xFFFFD740)
        2 -> Color(0xFFFF6D00)
        else -> Color(0xFFFF4081)
    }
    val paleViolet = Color(0xFFFCE4EC)

    val crimson = when (cursorForm) {
        3 -> Color(0xFFFF4081)
        2 -> Color(0xFF00E5FF)
        else -> Color(0xFFFF1744)
    }
    val moltenGold = if (cursorForm == 3) Color(0xFFFFE57F) else Color(0xFFFFAB00)
    val palePlasma = Color(0xFFE0F7FA)

    val supernovaCore = Color(0xFFFFEA00)
    val solarCrimson = if (cursorForm == 3) Color(0xFFFF80AB) else Color(0xFFFF3D00)

    return when {
        c < 1.15f -> ShockwaveColorPalette(
            primary = basePrimary,
            secondary = baseSecondary,
            core = baseCore,
            tier = if (c >= 1.0f) 1 else 0
        )
        c < 1.90f -> {
            val t = ((c - 1.15f) / 0.75f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(basePrimary, violet, t),
                secondary = lerp(baseSecondary, magenta, t),
                core = lerp(baseCore, paleViolet, t),
                tier = 2
            )
        }
        c < 2.55f -> {
            val t = ((c - 1.90f) / 0.65f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(violet, crimson, t),
                secondary = lerp(magenta, moltenGold, t),
                core = lerp(paleViolet, palePlasma, t),
                tier = 3
            )
        }
        else -> {
            val t = ((c - 2.55f) / 0.45f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(crimson, solarCrimson, t),
                secondary = lerp(moltenGold, supernovaCore, t),
                core = lerp(palePlasma, Color.White, t),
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
    val cursorForm: Int = if (isFormTwo) 2 else 1,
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
 * Reacts physically and electrically when the cursor's Thunder Shockwave (style 0)
 * or Form 3 Exclusive Celestial Starfall Judgment (style 1) sweeps past this composable's
 * physical screen coordinates—without triggering Compose recompositions during the wave.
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
            if (activeHost.effectStyle == 1) {
                // Form 3 Exclusive Skill 2: Top-to-Bottom Starfall Levitation & Celestial Chime Pulse
                val cascadeDelayMs = ((center.y * 0.42f + kotlin.math.abs(center.x - activeHost.originXpx) * 0.25f) /
                    activeHost.waveSpeedPxPerMs.coerceAtLeast(0.45f)).toLong().coerceIn(80L, 1150L)
                val elapsedAfterHitMs = activeHost.frameUptimeMs - (activeHost.waveStartUptimeMs + cascadeDelayMs)
                if (elapsedAfterHitMs < 0L) return@graphicsLayer

                val levNorm = (elapsedAfterHitMs / 760f).coerceIn(0f, 1f)
                if (levNorm >= 1f) return@graphicsLayer

                val powerMult = 1f + (power - 1f) * 0.45f
                val riseEnv = sin(levNorm * PI).toFloat()
                val floatHarmonic = sin(levNorm * PI * 3.0).toFloat() * (1f - levNorm)
                val dirFromCursor = if (center.x >= activeHost.originXpx) 1f else -1f

                translationY = (-16.dp.toPx() * intensity * powerMult * riseEnv) + (3.dp.toPx() * intensity * floatHarmonic)
                translationX = dirFromCursor * 3.5.dp.toPx() * intensity * floatHarmonic
                val sc = 1f + (0.20f * intensity * powerMult * riseEnv).coerceAtMost(0.34f)
                scaleX = sc
                scaleY = sc
                rotationZ = dirFromCursor * 5.5f * intensity * floatHarmonic
                return@graphicsLayer
            }

            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val impactTimeMs = activeHost.waveStartUptimeMs + (dist / activeHost.waveSpeedPxPerMs.coerceAtLeast(0.4f)).toLong()
            val elapsedAfterHitMs = activeHost.frameUptimeMs - impactTimeMs
            if (elapsedAfterHitMs < 0L) return@graphicsLayer

            val kickNorm = (elapsedAfterHitMs / 540f).coerceIn(0f, 1f)
            if (kickNorm >= 1f) return@graphicsLayer

            val powerMult = 1f + (power - 1f) * 0.62f
            val env = (1f - kickNorm) * (1f - kickNorm)
            val kickWave = sin(kickNorm * PI * 2.7).toFloat() * env
            val pulseBoost = sin(kickNorm * PI).toFloat() * env

            val dirX = dx / dist
            val dirY = dy / dist
            val knockPx = 17.dp.toPx() * intensity * powerMult * kickWave
            val jitterX = sin(elapsedAfterHitMs * 0.08f + center.x * 0.1f) * 1.8.dp.toPx() * intensity * powerMult * env
            val jitterY = cos(elapsedAfterHitMs * 0.09f + center.y * 0.1f) * 1.5.dp.toPx() * intensity * powerMult * env

            translationX = dirX * knockPx + jitterX
            translationY = dirY * knockPx - (7.dp.toPx() * intensity * powerMult * pulseBoost) + jitterY

            val sc = 1f + (0.22f * intensity * powerMult * pulseBoost).coerceAtMost(0.42f)
            scaleX = sc
            scaleY = sc
            rotationZ = (dx / 240f).coerceIn(-1f, 1f) * 14f * intensity * powerMult * kickWave
        }
        .drawWithContent {
            drawContent()
            val activeHost = host
            val center = itemCenterPx
            if (activeHost == null || !activeHost.isActive || center == null) return@drawWithContent

            val power = activeHost.powerLevel.coerceIn(1f, 3f)
            val cr = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())

            if (activeHost.effectStyle == 1) {
                // Form 3 Exclusive Skill 2: Golden-Cyan-Rose Celestial Crown Flash & Descending Starlight Glint
                val cascadeDelayMs = ((center.y * 0.42f + kotlin.math.abs(center.x - activeHost.originXpx) * 0.25f) /
                    activeHost.waveSpeedPxPerMs.coerceAtLeast(0.45f)).toLong().coerceIn(80L, 1150L)
                val elapsedAfterHitMs = activeHost.frameUptimeMs - (activeHost.waveStartUptimeMs + cascadeDelayMs)
                if (elapsedAfterHitMs < 0L) return@drawWithContent

                val levNorm = (elapsedAfterHitMs / 760f).coerceIn(0f, 1f)
                if (levNorm >= 1f) return@drawWithContent

                val starAlpha = sin(levNorm * PI).toFloat().coerceIn(0f, 1f)
                val cyanGoddess = Color(0xFF38F3FF)
                val roseGoddess = Color(0xFFFF6EC7)
                val goldGoddess = Color(0xFFFFDF73)
                val strength = (intensity * (1f + (power - 1f) * 0.35f)).coerceIn(0.5f, 1.8f)

                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            goldGoddess.copy(alpha = (starAlpha * 0.36f * strength).coerceAtMost(0.75f)),
                            cyanGoddess.copy(alpha = (starAlpha * 0.28f * strength).coerceAtMost(0.65f)),
                            roseGoddess.copy(alpha = (starAlpha * 0.24f * strength).coerceAtMost(0.60f))
                        )
                    ),
                    cornerRadius = cr
                )
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            goldGoddess.copy(alpha = starAlpha * 0.96f),
                            cyanGoddess.copy(alpha = starAlpha * 0.94f),
                            roseGoddess.copy(alpha = starAlpha * 0.94f)
                        )
                    ),
                    cornerRadius = cr,
                    style = Stroke(width = (2.4.dp.toPx() * strength).coerceIn(1.2.dp.toPx(), 4.0.dp.toPx()))
                )

                val crownTop = Offset(size.width * 0.5f, 3.dp.toPx())
                val starR = 6.2.dp.toPx() * strength * (1f - levNorm * 0.3f)
                drawLine(Color.White.copy(alpha = starAlpha * 0.95f), Offset(crownTop.x - starR, crownTop.y), Offset(crownTop.x + starR, crownTop.y), strokeWidth = 1.6.dp.toPx())
                drawLine(goldGoddess.copy(alpha = starAlpha * 0.95f), Offset(crownTop.x, crownTop.y - starR), Offset(crownTop.x, crownTop.y + starR), strokeWidth = 1.6.dp.toPx())
                return@drawWithContent
            }

            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val impactTimeMs = activeHost.waveStartUptimeMs + (dist / activeHost.waveSpeedPxPerMs.coerceAtLeast(0.4f)).toLong()
            val elapsedAfterHitMs = activeHost.frameUptimeMs - impactTimeMs
            if (elapsedAfterHitMs < 0L) return@drawWithContent

            val surgeNorm = (elapsedAfterHitMs / 520f).coerceIn(0f, 1f)
            if (surgeNorm >= 1f) return@drawWithContent

            val form = activeHost.cursorForm
            val isGoddess = form == 3
            val isSovereign = form == 2
            val powerMult = (1f + (power - 1f) * 0.54f) * when (form) {
                3 -> 1.24f
                2 -> 1.12f
                else -> 1f
            }
            val palette = shockwavePaletteForCharge(power, activeHost.isFormTwo, form)
            val surgeAlpha = (sin(surgeNorm * PI).toFloat() * (1f - surgeNorm * 0.42f)).coerceIn(0f, 1f)
            if (surgeAlpha <= 0.01f) return@drawWithContent

            val effectiveStrength = (intensity * powerMult).coerceIn(0.45f, 1.95f)

            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = (surgeAlpha * 0.38f * effectiveStrength).coerceAtMost(0.80f)),
                        palette.secondary.copy(alpha = (surgeAlpha * 0.32f * effectiveStrength).coerceAtMost(0.74f)),
                        palette.core.copy(alpha = (surgeAlpha * 0.26f * effectiveStrength).coerceAtMost(0.62f))
                    )
                ),
                cornerRadius = cr
            )
            drawRoundRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        palette.primary.copy(alpha = surgeAlpha * 0.96f),
                        palette.secondary.copy(alpha = surgeAlpha * 0.96f)
                    )
                ),
                cornerRadius = cr,
                style = Stroke(width = (2.2.dp.toPx() * effectiveStrength).coerceIn(1.2.dp.toPx(), 4.0.dp.toPx()))
            )

            val impactEdgeX = (size.width * 0.5f - (dx / dist) * size.width * 0.42f).coerceIn(2f, size.width - 2f)
            val impactEdgeY = (size.height * 0.5f - (dy / dist) * size.height * 0.42f).coerceIn(2f, size.height - 2f)
            val sparkPos = Offset(impactEdgeX, impactEdgeY)
            drawCircle(
                color = palette.secondary.copy(alpha = surgeAlpha * 0.65f),
                radius = 6.8.dp.toPx() * effectiveStrength,
                center = sparkPos
            )
            drawCircle(
                color = Color.White.copy(alpha = surgeAlpha * 0.96f),
                radius = 2.3.dp.toPx() * effectiveStrength,
                center = sparkPos
            )
            if (isGoddess || isSovereign) {
                val oppositeEdgeX = (size.width * 0.5f + (dx / dist) * size.width * 0.46f).coerceIn(2f, size.width - 2f)
                val oppositeEdgeY = (size.height * 0.5f + (dy / dist) * size.height * 0.46f).coerceIn(2f, size.height - 2f)
                drawLine(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.White.copy(alpha = surgeAlpha * 0.92f),
                            palette.primary.copy(alpha = surgeAlpha * 0.78f),
                            palette.secondary.copy(alpha = surgeAlpha * 0.48f)
                        ),
                        start = sparkPos,
                        end = Offset(oppositeEdgeX, oppositeEdgeY)
                    ),
                    start = sparkPos,
                    end = Offset(oppositeEdgeX, oppositeEdgeY),
                    strokeWidth = (if (isGoddess) 2.5f else 1.8f).dp.toPx() * effectiveStrength
                )
            }
            if (isGoddess) {
                val starR = 5.5.dp.toPx() * effectiveStrength * (1f - surgeNorm * 0.35f)
                drawLine(
                    color = Color.White.copy(alpha = surgeAlpha * 0.92f),
                    start = Offset(sparkPos.x - starR, sparkPos.y),
                    end = Offset(sparkPos.x + starR, sparkPos.y),
                    strokeWidth = 1.6.dp.toPx()
                )
                drawLine(
                    color = palette.core.copy(alpha = surgeAlpha * 0.92f),
                    start = Offset(sparkPos.x, sparkPos.y - starR),
                    end = Offset(sparkPos.x, sparkPos.y + starR),
                    strokeWidth = 1.6.dp.toPx()
                )
            }
        }
}
