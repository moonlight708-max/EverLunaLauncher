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
 * Computes progressive lightning colors as the user holds the Thunder Skill longer:
 * - 0.0..1.15  -> Electric Cyan & Royal Gold (Storm Tier 1)
 * - 1.15..1.90 -> Vivid Violet & Neon Magenta (Plasma Tier 2)
 * - 1.90..2.55 -> Crimson Scarlet & Molten Amber (Inferno Tier 3)
 * - 2.55..3.00 -> Blazing Solar Flame & Radiant White-Gold (Supernova MAX)
 */
fun shockwavePaletteForCharge(chargeLevel: Float): ShockwaveColorPalette {
    val c = chargeLevel.coerceIn(0f, 3.0f)
    val cyan = Color(0xFF00E5FF)
    val gold = Color(0xFFFFD54F)
    val paleGold = Color(0xFFFFF8D6)

    val violet = Color(0xFFB388FF)
    val magenta = Color(0xFFFF4081)
    val paleViolet = Color(0xFFF8BBD0)

    val crimson = Color(0xFFFF1744)
    val moltenOrange = Color(0xFFFF9100)
    val paleFlame = Color(0xFFFFE0B2)

    val solarFlame = Color(0xFFFF3D00)
    val solarGold = Color(0xFFFFEA00)

    return when {
        c < 1.15f -> ShockwaveColorPalette(
            primary = cyan,
            secondary = gold,
            core = paleGold,
            tier = if (c >= 1.0f) 1 else 0
        )
        c < 1.90f -> {
            val t = ((c - 1.15f) / 0.75f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(cyan, violet, t),
                secondary = lerp(gold, magenta, t),
                core = lerp(paleGold, paleViolet, t),
                tier = 2
            )
        }
        c < 2.55f -> {
            val t = ((c - 1.90f) / 0.65f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(violet, crimson, t),
                secondary = lerp(magenta, moltenOrange, t),
                core = lerp(paleViolet, paleFlame, t),
                tier = 3
            )
        }
        else -> {
            val t = ((c - 2.55f) / 0.45f).coerceIn(0f, 1f)
            ShockwaveColorPalette(
                primary = lerp(crimson, solarFlame, t),
                secondary = lerp(moltenOrange, solarGold, t),
                core = lerp(paleFlame, Color.White, t),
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
    val triggeredAtMs: Long = 0L
)

@Stable
class ThunderShockwaveHostState {
    var isWaveActive by mutableStateOf(false)
    var isBurnActive by mutableStateOf(false)
    var originXpx by mutableFloatStateOf(0f)
    var originYpx by mutableFloatStateOf(0f)
    var currentRadiusPx by mutableFloatStateOf(0f)
    var normalizedProgress by mutableFloatStateOf(0f)
    var powerLevel by mutableFloatStateOf(1f)
    var waveSpeedPxPerMs by mutableFloatStateOf(2.0f)
    var waveStartUptimeMs by mutableLongStateOf(0L)
    var frameUptimeMs by mutableLongStateOf(0L)
    var burnDurationMs by mutableFloatStateOf(5200f)

    val isActive: Boolean
        get() = isWaveActive || isBurnActive
}

val LocalThunderShockwave = compositionLocalOf<ThunderShockwaveHostState?> { null }

private fun scorchNoise(seed: Int): Float {
    var x = seed * 747796405 + 289133645
    x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
    x = (x ushr 22) xor x
    return ((x and 0xFFFF) / 32767.5f) - 1f
}

/**
 * Reacts physically, electrically, and catches fire/scorch marks when the cursor's Thunder Shockwave
 * sweeps past this composable's physical screen coordinates, gradually cooling down over time ("một hồi sẽ hết").
 */
fun Modifier.thunderShockwaveReactive(
    intensity: Float = 1f,
    cornerRadiusDp: Dp = 10.dp,
    isBatteryBar: Boolean = false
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
            val impactTimeMs = activeHost.waveStartUptimeMs + (dist / activeHost.waveSpeedPxPerMs.coerceAtLeast(0.4f)).toLong()
            val elapsedAfterHitMs = activeHost.frameUptimeMs - impactTimeMs
            if (elapsedAfterHitMs < 0L) return@graphicsLayer

            val power = activeHost.powerLevel.coerceIn(1f, 3f)
            val powerMult = 1f + (power - 1f) * 0.65f

            // Physical blast displacement right as the wave strikes (0..520ms)
            val kickNorm = (elapsedAfterHitMs / 520f).coerceIn(0f, 1f)
            if (kickNorm < 1f) {
                val env = (1f - kickNorm) * (1f - kickNorm)
                val kickWave = sin(kickNorm * PI * 2.8).toFloat() * env
                val pulseBoost = sin(kickNorm * PI).toFloat() * env
                val dirX = dx / dist
                val dirY = dy / dist
                val knockPx = 17.dp.toPx() * intensity * powerMult * kickWave
                val jitterX = sin(elapsedAfterHitMs * 0.085f + center.x * 0.1f) * 2.2.dp.toPx() * intensity * powerMult * env
                val jitterY = cos(elapsedAfterHitMs * 0.095f + center.y * 0.1f) * 1.8.dp.toPx() * intensity * powerMult * env

                translationX = dirX * knockPx + jitterX
                translationY = dirY * knockPx - (7.dp.toPx() * intensity * powerMult * pulseBoost) + jitterY

                val sc = 1f + (0.22f * intensity * powerMult * pulseBoost).coerceAtMost(0.42f)
                scaleX = sc
                scaleY = sc
                rotationZ = (dx / 240f).coerceIn(-1f, 1f) * 14f * intensity * powerMult * kickWave
            } else if (isBatteryBar) {
                // Subtle heat shimmer tremor while Battery is burning
                val burnT = (elapsedAfterHitMs / activeHost.burnDurationMs.coerceAtLeast(1000f)).coerceIn(0f, 1f)
                if (burnT < 0.75f) {
                    val heatShake = (1f - burnT / 0.75f) * 0.85.dp.toPx()
                    translationY = sin(activeHost.frameUptimeMs * 0.032f) * heatShake
                }
            }
        }
        .drawWithContent {
            drawContent()
            val activeHost = host
            val center = itemCenterPx
            if (activeHost == null || !activeHost.isActive || center == null) return@drawWithContent

            val dx = center.x - activeHost.originXpx
            val dy = center.y - activeHost.originYpx
            val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
            val impactTimeMs = activeHost.waveStartUptimeMs + (dist / activeHost.waveSpeedPxPerMs.coerceAtLeast(0.4f)).toLong()
            val elapsedAfterHitMs = activeHost.frameUptimeMs - impactTimeMs
            if (elapsedAfterHitMs < 0L) return@drawWithContent

            val power = activeHost.powerLevel.coerceIn(1f, 3f)
            val powerMult = 1f + (power - 1f) * 0.55f
            val palette = shockwavePaletteForCharge(power)
            val cr = CornerRadius(cornerRadiusDp.toPx(), cornerRadiusDp.toPx())
            val effectiveStrength = (intensity * powerMult).coerceIn(0.45f, 1.85f)

            // 1. Color-Matched Lightning Surge Wash right on shockwave passage (0..460ms)
            val surgeNorm = (elapsedAfterHitMs / 460f).coerceIn(0f, 1f)
            if (surgeNorm < 1f) {
                val surgeAlpha = (sin(surgeNorm * PI).toFloat() * (1f - surgeNorm * 0.48f)).coerceIn(0f, 1f)
                if (surgeAlpha > 0.01f) {
                    drawRoundRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = (surgeAlpha * 0.36f * effectiveStrength).coerceAtMost(0.75f)),
                                palette.secondary.copy(alpha = (surgeAlpha * 0.30f * effectiveStrength).coerceAtMost(0.68f)),
                                palette.core.copy(alpha = (surgeAlpha * 0.22f * effectiveStrength).coerceAtMost(0.55f))
                            )
                        ),
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(
                                palette.primary.copy(alpha = surgeAlpha * 0.94f),
                                palette.secondary.copy(alpha = surgeAlpha * 0.94f)
                            )
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = (2.1.dp.toPx() * effectiveStrength).coerceIn(1.2.dp.toPx(), 3.6.dp.toPx()))
                    )
                    val impactEdgeX = (size.width * 0.5f - (dx / dist) * size.width * 0.42f).coerceIn(2f, size.width - 2f)
                    val impactEdgeY = (size.height * 0.5f - (dy / dist) * size.height * 0.42f).coerceIn(2f, size.height - 2f)
                    val sparkPos = Offset(impactEdgeX, impactEdgeY)
                    drawCircle(
                        color = palette.secondary.copy(alpha = surgeAlpha * 0.62f),
                        radius = 6.5.dp.toPx() * effectiveStrength,
                        center = sparkPos
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = surgeAlpha * 0.95f),
                        radius = 2.2.dp.toPx() * effectiveStrength,
                        center = sparkPos
                    )
                }
            }

            // 2. Scorched & Burning Fire Effect ("các ứng dụng sẽ bị cháy và thanh pin thì sẽ có hiệu ứng cháy một hồi sẽ hết")
            val burnDurMs = activeHost.burnDurationMs.coerceAtLeast(1800f)
            val burnT = (elapsedAfterHitMs / burnDurMs).coerceIn(0f, 1f)
            if (burnT < 1f) {
                val igniteRamp = (elapsedAfterHitMs / 110f).coerceIn(0f, 1f)
                val coolCurve = ((1f - burnT) / 0.72f).coerceIn(0f, 1f).let { it * it }
                val baseFireScale = if (isBatteryBar) 1.38f else intensity.coerceIn(0.42f, 1.15f)
                val burnHeat = (igniteRamp * coolCurve * (0.72f + (power - 1f) * 0.24f) * baseFireScale).coerceIn(0f, 1.45f)

                if (burnHeat > 0.015f) {
                    val nowMs = activeHost.frameUptimeMs
                    val tSec = nowMs * 0.001f
                    val itemSeed = (center.x.toInt() * 37 + center.y.toInt() * 53)
                    val flicker = 0.78f + 0.22f * sin(tSec * 22f + itemSeed) * cos(tSec * 14f + itemSeed * 0.3f)
                    val fireAlpha = (burnHeat * 0.92f).coerceIn(0f, 1f)

                    val scorchBlack = Color(0xFF140702)
                    val deepCrimson = Color(0xFFFF2A00)
                    val blazeOrange = Color(0xFFFF7B00)
                    val emberGold = Color(0xFFFFD54F)
                    val hotCore = Color(0xFFFFF6C2)

                    // 2A. Charred soot/burn overlay over the app/battery tile
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                scorchBlack.copy(alpha = (fireAlpha * 0.42f).coerceAtMost(0.58f)),
                                deepCrimson.copy(alpha = (fireAlpha * 0.22f * flicker).coerceAtMost(0.36f)),
                                scorchBlack.copy(alpha = (fireAlpha * 0.50f).coerceAtMost(0.64f))
                            )
                        ),
                        cornerRadius = cr
                    )

                    // 2B. Molten glowing ember rim
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                emberGold.copy(alpha = fireAlpha * 0.92f * flicker),
                                deepCrimson.copy(alpha = fireAlpha * 0.88f),
                                blazeOrange.copy(alpha = fireAlpha * 0.80f * flicker)
                            )
                        ),
                        cornerRadius = cr,
                        style = Stroke(width = (if (isBatteryBar) 2.2f else 1.5f).dp.toPx() * fireAlpha.coerceAtLeast(0.45f))
                    )

                    // 2C. Animated flickering flame tongues licking upward from the app & Battery bar
                    val flameCount = if (isBatteryBar) 5 else if (size.width > 120.dp.toPx()) 5 else 3
                    val baseFlameY = if (isBatteryBar) size.height * 0.22f else size.height * 0.28f
                    val maxFlameH = (if (isBatteryBar) 24.dp.toPx() else 19.dp.toPx()) *
                        (0.65f + (power - 1f) * 0.32f) * burnHeat.coerceIn(0.25f, 1.25f)

                    for (f in 0 until flameCount) {
                        val frac = (f + 0.5f) / flameCount.toFloat()
                        val fx = size.width * (0.12f + 0.76f * frac)
                        val wavePhase = tSec * (8.5f + f * 1.9f) + itemSeed * 0.17f + f * 2.1f
                        val tongueJitter = 0.75f + 0.25f * sin(wavePhase * 1.4f)
                        val h = maxFlameH * tongueJitter * (0.72f + ((f + 1) % 2) * 0.32f)
                        val halfW = (size.width / (flameCount * 1.65f)).coerceIn(3.5.dp.toPx(), 11.dp.toPx())
                        val swayX = sin(wavePhase) * 4.5.dp.toPx()

                        val outerPath = Path().apply {
                            moveTo(fx - halfW, baseFlameY + 3.dp.toPx())
                            quadraticTo(
                                fx - halfW * 1.15f,
                                baseFlameY - h * 0.45f,
                                fx + swayX,
                                baseFlameY - h
                            )
                            quadraticTo(
                                fx + halfW * 1.15f + swayX * 0.35f,
                                baseFlameY - h * 0.45f,
                                fx + halfW,
                                baseFlameY + 3.dp.toPx()
                            )
                            close()
                        }
                        drawPath(
                            path = outerPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    deepCrimson.copy(alpha = fireAlpha * 0.90f),
                                    blazeOrange.copy(alpha = fireAlpha * 0.92f),
                                    emberGold.copy(alpha = fireAlpha * 0.70f)
                                ),
                                startY = baseFlameY - h,
                                endY = baseFlameY + 3.dp.toPx()
                            )
                        )

                        val innerPath = Path().apply {
                            val iw = halfW * 0.52f
                            val ih = h * 0.62f
                            moveTo(fx - iw, baseFlameY + 1.5.dp.toPx())
                            quadraticTo(fx - iw * 0.8f, baseFlameY - ih * 0.4f, fx + swayX * 0.55f, baseFlameY - ih)
                            quadraticTo(fx + iw * 0.8f, baseFlameY - ih * 0.4f, fx + iw, baseFlameY + 1.5.dp.toPx())
                            close()
                        }
                        drawPath(
                            path = innerPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    emberGold.copy(alpha = fireAlpha * 0.92f),
                                    hotCore.copy(alpha = fireAlpha * 0.95f)
                                ),
                                startY = baseFlameY - h * 0.62f,
                                endY = baseFlameY + 2.dp.toPx()
                            )
                        )
                    }

                    // 2D. Rising glowing ember sparks & fading soot wisps ("một hồi sẽ hết")
                    val emberCount = if (isBatteryBar) 8 else 4
                    val cycleMs = if (isBatteryBar) 720L else 880L
                    for (e in 0 until emberCount) {
                        val lifePos = ((nowMs + (itemSeed and 0xFF) * 7L + e * 173L) % cycleMs).toFloat() / cycleMs.toFloat()
                        val seedX = scorchNoise(itemSeed + e * 41)
                        val ex = size.width * 0.5f + seedX * (size.width * 0.42f) + sin(lifePos * 9f + e) * 3.dp.toPx()
                        val risePx = (if (isBatteryBar) 36.dp.toPx() else 28.dp.toPx()) * lifePos * (0.7f + burnHeat * 0.35f)
                        val ey = size.height * 0.35f - risePx
                        val eAlpha = (1f - lifePos) * fireAlpha
                        if (eAlpha > 0.03f) {
                            val r = ((1.3f + (e % 2) * 0.8f).dp.toPx()) * (1f - lifePos * 0.45f)
                            val col = if (lifePos < 0.65f) {
                                if (e % 2 == 0) emberGold else deepCrimson
                            } else {
                                Color(0xFF6D4C41)
                            }
                            drawCircle(color = col.copy(alpha = eAlpha * 0.45f), radius = r * 2.1f, center = Offset(ex, ey))
                            drawCircle(color = col.copy(alpha = eAlpha * 0.95f), radius = r, center = Offset(ex, ey))
                        }
                    }

                    // 2E. Dedicated Extra Thermal Overheat Aura for the Battery Bar
                    if (isBatteryBar) {
                        val batCenter = Offset(size.width * 0.45f, size.height * 0.45f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    emberGold.copy(alpha = fireAlpha * 0.38f * flicker),
                                    deepCrimson.copy(alpha = fireAlpha * 0.30f),
                                    Color.Transparent
                                ),
                                center = batCenter,
                                radius = maxOf(size.width, size.height) * 1.15f
                            ),
                            radius = maxOf(size.width, size.height) * 1.15f,
                            center = batCenter
                        )
                    }
                }
            }
        }
}
