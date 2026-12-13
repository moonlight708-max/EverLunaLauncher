package com.example.ui.components

import android.os.SystemClock
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

internal object ChristmasColors {
    val SantaCrimson = Color(0xFFE11D48)
    val SantaRed = Color(0xFFDC2626)
    val BerryDeep = Color(0xFF4C0818)
    val PineGreen = Color(0xFF15803D)
    val HollyLeaf = Color(0xFF22C55E)
    val StarGold = Color(0xFFFFD86B)
    val CandleGold = Color(0xFFFFF3C4)
    val FrostIce = Color(0xFF8BE9FD)
    val SnowWhite = Color(0xFFFFFFFF)
    val SnowTint = Color(0xFFE0F2FE)
    val WinterMidnight = Color(0xFF06151C)
    val PineVelvet = Color(0xFF0C2729)
    val PineDeep = Color(0xFF091E20)
}

internal fun xmasDet(seed: Int): Float {
    var x = seed * 747796405 + 289133645
    x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
    x = (x ushr 22) xor x
    return ((x and 0xFFFF) / 32767.5f) - 1f
}

/**
 * Draws a crisp 6-branch crystalline dendrite snowflake with side needles and a glowing center hex.
 */
internal fun DrawScope.drawSnowflakeCrystal(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    alpha: Float,
    detailed: Boolean = true
) {
    if (alpha <= 0.02f || radius <= 1.2f) return
    val strokeW = (radius * 0.14f).coerceIn(0.85f, 3.2f)
    rotate(degrees = rotationDeg, pivot = center) {
        // Soft frosty aura behind crystal
        drawCircle(
            color = color.copy(alpha = alpha * 0.22f),
            radius = radius * 1.18f,
            center = center
        )
        for (arm in 0 until 6) {
            val ang = (arm * 60.0) * PI / 180.0
            val cosA = cos(ang).toFloat()
            val sinA = sin(ang).toFloat()
            val tip = Offset(center.x + cosA * radius, center.y + sinA * radius)

            // Main branch
            drawLine(
                color = color.copy(alpha = alpha),
                start = center,
                end = tip,
                strokeWidth = strokeW,
                cap = StrokeCap.Round
            )

            if (detailed && radius >= 3.5f) {
                // Outer V-needles
                val mid1 = Offset(center.x + cosA * radius * 0.62f, center.y + sinA * radius * 0.62f)
                val needleLen1 = radius * 0.34f
                val leftAng = ang - 0.72
                val rightAng = ang + 0.72
                drawLine(
                    color = color.copy(alpha = alpha * 0.92f),
                    start = mid1,
                    end = Offset(mid1.x + cos(leftAng).toFloat() * needleLen1, mid1.y + sin(leftAng).toFloat() * needleLen1),
                    strokeWidth = strokeW * 0.82f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = color.copy(alpha = alpha * 0.92f),
                    start = mid1,
                    end = Offset(mid1.x + cos(rightAng).toFloat() * needleLen1, mid1.y + sin(rightAng).toFloat() * needleLen1),
                    strokeWidth = strokeW * 0.82f,
                    cap = StrokeCap.Round
                )
                // Inner V-needles on larger snowflakes
                if (radius >= 7.5f) {
                    val mid2 = Offset(center.x + cosA * radius * 0.34f, center.y + sinA * radius * 0.34f)
                    val needleLen2 = radius * 0.24f
                    drawLine(
                        color = color.copy(alpha = alpha * 0.82f),
                        start = mid2,
                        end = Offset(mid2.x + cos(leftAng).toFloat() * needleLen2, mid2.y + sin(leftAng).toFloat() * needleLen2),
                        strokeWidth = strokeW * 0.72f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = color.copy(alpha = alpha * 0.82f),
                        start = mid2,
                        end = Offset(mid2.x + cos(rightAng).toFloat() * needleLen2, mid2.y + sin(rightAng).toFloat() * needleLen2),
                        strokeWidth = strokeW * 0.72f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        drawCircle(
            color = Color.White.copy(alpha = alpha * 0.96f),
            radius = (radius * 0.18f).coerceAtLeast(1.1f),
            center = center
        )
    }
}

/**
 * Draws a festive 4-point Bethlehem Christmas Star with crisp bevels and glowing core.
 */
internal fun DrawScope.drawChristmasStar(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    alpha: Float,
    coreWhite: Boolean = true
) {
    if (alpha <= 0.02f || radius <= 0.8f) return
    val inner = radius * 0.25f
    rotate(degrees = rotationDeg, pivot = center) {
        val star = Path().apply {
            moveTo(center.x, center.y - radius * 1.55f)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius * 1.55f, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius * 1.55f)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius * 1.55f, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(
            star,
            color = color.copy(alpha = alpha * 0.30f),
            style = Stroke(width = radius * 0.55f, join = StrokeJoin.Round)
        )
        drawPath(star, color = color.copy(alpha = alpha))
        if (coreWhite) {
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.96f),
                radius = radius * 0.26f,
                center = center
            )
        }
    }
}

internal fun DrawScope.drawFrostBokeh(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    if (alpha <= 0.02f || radius <= 1.0f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.56f),
                color.copy(alpha = alpha * 0.30f),
                color.copy(alpha = alpha * 0.10f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.35f
        ),
        radius = radius * 1.35f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = alpha * 0.50f),
        radius = radius * 0.88f,
        center = center,
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(0.75f))
    )
}

/**
 * Draws a decorative Holly Sprig (two glossy evergreen leaves + three bright crimson berries).
 */
internal fun DrawScope.drawHollySprig(
    center: Offset,
    scalePx: Float,
    rotationDeg: Float,
    alpha: Float
) {
    if (alpha <= 0.02f || scalePx <= 2f) return
    rotate(degrees = rotationDeg, pivot = center) {
        for (side in listOf(-1f, 1f)) {
            val leafAngle = side * 28f
            rotate(degrees = leafAngle, pivot = center) {
                val leaf = Path().apply {
                    moveTo(center.x, center.y)
                    quadraticTo(
                        center.x + side * scalePx * 0.52f,
                        center.y - scalePx * 0.58f,
                        center.x + side * scalePx * 1.15f,
                        center.y - scalePx * 0.20f
                    )
                    quadraticTo(
                        center.x + side * scalePx * 0.55f,
                        center.y + scalePx * 0.34f,
                        center.x,
                        center.y
                    )
                    close()
                }
                drawPath(
                    leaf,
                    brush = Brush.linearGradient(
                        listOf(
                            ChristmasColors.HollyLeaf.copy(alpha = alpha * 0.95f),
                            ChristmasColors.PineGreen.copy(alpha = alpha * 0.95f)
                        ),
                        start = center,
                        end = Offset(center.x + side * scalePx * 1.1f, center.y)
                    )
                )
                drawPath(
                    leaf,
                    color = ChristmasColors.StarGold.copy(alpha = alpha * 0.55f),
                    style = Stroke(width = (scalePx * 0.08f).coerceAtLeast(0.7f), join = StrokeJoin.Round)
                )
            }
        }
        val berryR = (scalePx * 0.22f).coerceAtLeast(1.4f)
        val berries = listOf(
            Offset(center.x - berryR * 0.85f, center.y + berryR * 0.35f),
            Offset(center.x + berryR * 0.85f, center.y + berryR * 0.35f),
            Offset(center.x, center.y - berryR * 0.65f)
        )
        berries.forEach { b ->
            drawCircle(
                color = ChristmasColors.SantaRed.copy(alpha = alpha),
                radius = berryR,
                center = b
            )
            drawCircle(
                color = Color.White.copy(alpha = alpha * 0.72f),
                radius = berryR * 0.32f,
                center = Offset(b.x - berryR * 0.28f, b.y - berryR * 0.28f)
            )
        }
    }
}

/**
 * Draws a charming golden sleigh jingle bell with highlight glint and festive ribbon top.
 */
internal fun DrawScope.drawJingleBell(
    center: Offset,
    radius: Float,
    tiltDeg: Float,
    alpha: Float
) {
    if (alpha <= 0.02f || radius <= 2f) return
    rotate(degrees = tiltDeg, pivot = center) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = alpha),
                    ChristmasColors.StarGold.copy(alpha = alpha),
                    Color(0xFFD97706).copy(alpha = alpha)
                ),
                center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f),
                radius = radius * 1.25f
            ),
            radius = radius,
            center = center
        )
        drawCircle(
            color = Color(0xFF78350F).copy(alpha = alpha * 0.75f),
            radius = radius,
            center = center,
            style = Stroke(width = (radius * 0.14f).coerceAtLeast(0.8f))
        )
        // Bell acoustic slit
        drawLine(
            color = Color(0xFF451A03).copy(alpha = alpha * 0.85f),
            start = Offset(center.x - radius * 0.55f, center.y + radius * 0.25f),
            end = Offset(center.x + radius * 0.55f, center.y + radius * 0.25f),
            strokeWidth = (radius * 0.18f).coerceAtLeast(1.0f),
            cap = StrokeCap.Round
        )
        drawCircle(
            color = Color(0xFF451A03).copy(alpha = alpha * 0.90f),
            radius = radius * 0.20f,
            center = Offset(center.x, center.y + radius * 0.28f)
        )
        // Little red festive bow ring at top
        drawCircle(
            color = ChristmasColors.SantaCrimson.copy(alpha = alpha),
            radius = radius * 0.28f,
            center = Offset(center.x, center.y - radius * 0.92f)
        )
    }
}

/**
 * Draws a glowing snowflake + holly + fairy-light Christmas seal wreath.
 */
internal fun DrawScope.drawChristmasWreathSeal(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    alpha: Float,
    strokePx: Float
) {
    if (alpha <= 0.02f || radius <= 6f) return
    // Frost-cyan & warm-gold outer shimmer rings
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(
                ChristmasColors.StarGold,
                ChristmasColors.SnowWhite,
                ChristmasColors.FrostIce,
                ChristmasColors.SantaCrimson,
                ChristmasColors.StarGold
            ),
            center = center
        ),
        radius = radius,
        center = center,
        alpha = alpha * 0.82f,
        style = Stroke(width = strokePx)
    )
    drawCircle(
        color = ChristmasColors.PineGreen.copy(alpha = alpha * 0.45f),
        radius = radius * 0.84f,
        center = center,
        style = Stroke(width = strokePx * 1.4f)
    )
    // 6-branch central snowflake emblem
    drawSnowflakeCrystal(
        center = center,
        radius = radius * 0.62f,
        rotationDeg = rotationDeg * 0.5f,
        color = ChristmasColors.SnowTint,
        alpha = alpha * 0.92f,
        detailed = true
    )
    // 8 festive fairy light & holly nodes around the wreath
    for (i in 0 until 8) {
        val ang = (rotationDeg + i * 45f) * PI / 180.0
        val pt = Offset(center.x + cos(ang).toFloat() * radius, center.y + sin(ang).toFloat() * radius)
        when (i % 3) {
            0 -> drawHollySprig(
                center = pt,
                scalePx = (radius * 0.14f).coerceIn(4.dp.toPx(), 10.dp.toPx()),
                rotationDeg = (ang * 180.0 / PI).toFloat() + 90f,
                alpha = alpha
            )
            1 -> drawChristmasStar(
                center = pt,
                radius = (radius * 0.07f).coerceIn(2.4.dp.toPx(), 5.5.dp.toPx()),
                rotationDeg = -rotationDeg * 1.4f + i * 25f,
                color = ChristmasColors.StarGold,
                alpha = alpha
            )
            else -> drawFrostBokeh(
                center = pt,
                radius = (radius * 0.065f).coerceIn(2.2.dp.toPx(), 5.0.dp.toPx()),
                color = if (i % 2 == 0) ChristmasColors.SantaCrimson else ChristmasColors.FrostIce,
                alpha = alpha * 0.95f
            )
        }
    }
}

/**
 * Draws a softly curved Aurora / Sleigh-Magic Winter Ribbon stream between two points.
 */
internal fun DrawScope.drawWinterFrostStream(
    start: Offset,
    end: Offset,
    beamWidthPx: Float,
    primaryColor: Color,
    secondaryColor: Color,
    phase: Float,
    alpha: Float
) {
    if (alpha <= 0.02f) return
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(8f)
    val dirX = dx / dist
    val dirY = dy / dist
    val perpX = -dirY
    val perpY = dirX

    // Soft outer winter mist halo
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                ChristmasColors.StarGold.copy(alpha = alpha * 0.36f),
                primaryColor.copy(alpha = alpha * 0.25f),
                secondaryColor.copy(alpha = alpha * 0.14f),
                Color.Transparent
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 4.2f,
        cap = StrokeCap.Round
    )
    // Core frost-gold beam
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.92f),
                primaryColor.copy(alpha = alpha * 0.80f),
                secondaryColor.copy(alpha = alpha * 0.60f)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 1.35f,
        cap = StrokeCap.Round
    )
    // Silky spiraling frost-and-gold ribbons
    if (dist > 18.dp.toPx()) {
        val steps = 18
        val pathA = Path()
        val pathB = Path()
        for (s in 0..steps) {
            val f = s.toFloat() / steps.toFloat()
            val env = sin(f * PI).toFloat()
            val wave = sin(f * PI * 3.6 + phase * 9.0).toFloat()
            val offA = wave * beamWidthPx * 1.35f * env
            val offB = -wave * beamWidthPx * 1.15f * env
            val bx = start.x + dx * f
            val by = start.y + dy * f
            if (s == 0) {
                pathA.moveTo(bx + perpX * offA, by + perpY * offA)
                pathB.moveTo(bx + perpX * offB, by + perpY * offB)
            } else {
                pathA.lineTo(bx + perpX * offA, by + perpY * offA)
                pathB.lineTo(bx + perpX * offB, by + perpY * offB)
            }
        }
        drawPath(
            pathA,
            color = primaryColor.copy(alpha = alpha * 0.78f),
            style = Stroke(width = (beamWidthPx * 0.30f).coerceAtLeast(1.1.dp.toPx()), cap = StrokeCap.Round)
        )
        drawPath(
            pathB,
            color = secondaryColor.copy(alpha = alpha * 0.74f),
            style = Stroke(width = (beamWidthPx * 0.25f).coerceAtLeast(0.95.dp.toPx()), cap = StrokeCap.Round)
        )
    }
    drawSnowflakeCrystal(
        center = Offset(end.x - dirX * 2f, end.y - dirY * 2f),
        radius = beamWidthPx * 1.45f,
        rotationDeg = phase * 110f,
        color = ChristmasColors.SnowWhite,
        alpha = alpha * 0.92f,
        detailed = true
    )
}

/**
 * Continuous Falling Snowflakes overlay across the entire Christmas desktop & lock screen.
 * Multi-depth snow particles: distant soft snow dust, mid-ground bokeh flakes, and foreground
 * rotating 6-branch crystalline snowflakes drifting smoothly with gentle winter breeze.
 */
@Composable
fun ChristmasSnowfallOverlay(
    modifier: Modifier = Modifier,
    densityMultiplier: Float = 1f
) {
    var frameSec by remember { mutableLongStateOf(0L) }
    var elapsedSec by remember { androidx.compose.runtime.mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        val startNs = SystemClock.elapsedRealtimeNanos()
        while (true) {
            withFrameNanos { nowNs ->
                elapsedSec = ((nowNs - startNs) / 1_000_000_000.0).toFloat()
                frameSec = nowNs
            }
        }
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val _tick = frameSec
        val t = elapsedSec
        val w = size.width
        val h = size.height
        if (w <= 10f || h <= 10f) return@Canvas

        // 1. Far background gentle snow dust (26 particles)
        val dustCount = (26 * densityMultiplier).toInt().coerceAtLeast(10)
        for (i in 0 until dustCount) {
            val sx = ((xmasDet(i * 19 + 3) * 0.5f + 0.5f) * 1.04f - 0.02f)
            val sySeed = (xmasDet(i * 31 + 7) * 0.5f + 0.5f)
            val speedY = 0.036f + (i % 5) * 0.008f
            val sway = sin(t * (0.75f + (i % 3) * 0.22f) + i * 1.7f) * 18.dp.toPx()
            val windDrift = (t * 0.012f * ((i % 3) - 0.3f))
            val x = (((sx + windDrift) % 1f + 1f) % 1f) * w + sway
            val y = (((sySeed + t * speedY) % 1.08f) - 0.04f) * h
            val r = (1.4f + (i % 3) * 0.65f).dp.toPx()
            drawCircle(
                color = ChristmasColors.SnowTint.copy(alpha = 0.26f + (i % 4) * 0.06f),
                radius = r,
                center = Offset(x, y)
            )
        }

        // 2. Midground frosted snow bokeh flakes (22 particles)
        val midCount = (22 * densityMultiplier).toInt().coerceAtLeast(8)
        for (i in 0 until midCount) {
            val sx = (xmasDet(i * 43 + 11) * 0.5f + 0.5f)
            val sySeed = (xmasDet(i * 59 + 13) * 0.5f + 0.5f)
            val speedY = 0.055f + (i % 4) * 0.012f
            val sway = sin(t * (0.95f + (i % 4) * 0.18f) + i * 2.1f) * 26.dp.toPx()
            val windDrift = t * 0.018f
            val x = (((sx + windDrift) % 1f + 1f) % 1f) * w + sway
            val y = (((sySeed + t * speedY) % 1.10f) - 0.05f) * h
            val r = (2.6f + (i % 4) * 0.9f).dp.toPx()
            val col = if (i % 7 == 0) ChristmasColors.CandleGold else ChristmasColors.SnowWhite
            drawFrostBokeh(
                center = Offset(x, y),
                radius = r,
                color = col,
                alpha = 0.38f + (i % 3) * 0.09f
            )
        }

        // 3. Foreground rotating 6-branch crystalline snowflakes (18 particles)
        val crystalCount = (18 * densityMultiplier).toInt().coerceAtLeast(6)
        for (i in 0 until crystalCount) {
            val sx = (xmasDet(i * 71 + 29) * 0.5f + 0.5f)
            val sySeed = (xmasDet(i * 89 + 37) * 0.5f + 0.5f)
            val speedY = 0.072f + (i % 5) * 0.014f
            val sway = sin(t * (1.15f + (i % 3) * 0.25f) + i * 2.4f) * 32.dp.toPx()
            val windDrift = t * 0.024f
            val x = (((sx + windDrift) % 1f + 1f) % 1f) * w + sway
            val y = (((sySeed + t * speedY) % 1.12f) - 0.06f) * h
            val radius = (5.0f + (i % 4) * 2.1f).dp.toPx()
            val rotSpeed = if (i % 2 == 0) 24f else -20f
            val rot = t * rotSpeed + i * 33f
            val twinkle = 0.72f + 0.28f * sin(t * 2.6f + i * 1.9f)
            drawSnowflakeCrystal(
                center = Offset(x, y),
                radius = radius,
                rotationDeg = rot,
                color = if (i % 3 == 0) ChristmasColors.FrostIce else ChristmasColors.SnowWhite,
                alpha = 0.68f * twinkle,
                detailed = true
            )
        }
    }
}

/**
 * Christmas Trackpad Summon & Dismiss Animation (no skill — pure appear & vanish magic):
 * - Summon: Star of Bethlehem opens overhead -> winter frost & golden sleigh-dust ribbons cascade
 *   down into the pad -> blooms into a rotating Christmas Wreath & 6-Branch Snowflake Seal with flying
 *   snowflakes, holly berries, and golden fairy-light bokeh.
 * - Dismiss: Trackpad folds cleanly into an inward-spinning Christmas Snowflake Seal & ascends upward
 *   on a gentle Winter Blizzard Swirl of snow crystals and sleigh-bell stardust.
 */
@Composable
internal fun TrackpadScreenChristmasOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    padCenterPx: Offset
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val cx = padCenterPx.x.coerceIn(40f, size.width - 40f)
        val cy = padCenterPx.y.coerceIn(40f, size.height - 40f)
        val padCenter = Offset(cx, cy)

        if (isAppear) {
            val skyGlow = (exp(-p * 5.0f) + if (p > 0.14f) exp(-(p - 0.14f) * 6.0f) * 0.55f else 0f).coerceIn(0f, 1f)
            val starCenter = Offset(cx, 28.dp.toPx())
            val starReveal = sin((p / 0.74f).coerceIn(0f, 1f) * PI).toFloat()

            // Soft winter twilight mist & Star of Bethlehem overhead
            if (skyGlow > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ChristmasColors.CandleGold.copy(alpha = skyGlow * 0.22f),
                            ChristmasColors.FrostIce.copy(alpha = skyGlow * 0.12f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = (cy + 150.dp.toPx()).coerceAtMost(size.height)
                    )
                )
            }

            if (starReveal > 0.02f) {
                val starR = 20.dp.toPx() * (0.4f + 0.6f * starReveal)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = starReveal * 0.85f),
                            ChristmasColors.StarGold.copy(alpha = starReveal * 0.44f),
                            Color.Transparent
                        ),
                        center = starCenter,
                        radius = starR * 2.5f
                    ),
                    radius = starR * 2.5f,
                    center = starCenter
                )
                drawChristmasStar(
                    center = starCenter,
                    radius = starR,
                    rotationDeg = p * 45f,
                    color = ChristmasColors.StarGold,
                    alpha = starReveal * 0.96f
                )
            }

            // 5 Converging Winter Frost & Golden Sleigh-Dust Streams descending to the Trackpad
            if (p < 0.74f) {
                val beamT = (p / 0.74f).coerceIn(0f, 1f)
                val reach = (beamT / 0.26f).coerceIn(0f, 1f)
                val beamAlpha = sin(beamT * PI).toFloat() * 0.96f
                val beamOffsets = listOf(-84f, -40f, 0f, 40f, 84f)
                beamOffsets.forEachIndexed { idx, xOffDp ->
                    val startPt = Offset(cx + xOffDp.dp.toPx(), 20.dp.toPx())
                    val curEnd = Offset(
                        startPt.x + (cx - startPt.x) * reach,
                        startPt.y + (cy - startPt.y) * reach
                    )
                    drawWinterFrostStream(
                        start = startPt,
                        end = curEnd,
                        beamWidthPx = (if (idx == 2) 5.0f else 2.8f).dp.toPx() * (1f - beamT * 0.25f),
                        primaryColor = when (idx % 3) {
                            0 -> ChristmasColors.FrostIce
                            1 -> ChristmasColors.StarGold
                            else -> ChristmasColors.SantaCrimson
                        },
                        secondaryColor = ChristmasColors.SnowWhite,
                        phase = p * 3.4f + idx * 0.22f,
                        alpha = beamAlpha * (if (idx == 2) 1f else 0.78f)
                    )
                }
            }

            // Trackpad Blooming Christmas Wreath & Snowflake Mandala + Festive Scatter
            if (p >= 0.12f) {
                val bloomT = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
                val eased = 1f - (1f - bloomT) * (1f - bloomT)
                val bloomAlpha = (1f - bloomT).coerceIn(0f, 1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = bloomAlpha * 0.78f),
                            ChristmasColors.FrostIce.copy(alpha = bloomAlpha * 0.36f),
                            ChristmasColors.StarGold.copy(alpha = bloomAlpha * 0.24f),
                            Color.Transparent
                        ),
                        center = padCenter,
                        radius = 135.dp.toPx() * (0.4f + 0.6f * eased)
                    ),
                    radius = 135.dp.toPx() * (0.4f + 0.6f * eased),
                    center = padCenter
                )

                val wreathR = 26.dp.toPx() + 98.dp.toPx() * eased
                drawChristmasWreathSeal(
                    center = padCenter,
                    radius = wreathR,
                    rotationDeg = bloomT * 130f,
                    alpha = bloomAlpha * 0.94f,
                    strokePx = 1.8.dp.toPx()
                )

                for (i in 0 until 24) {
                    val ang = (i * (360.0 / 24.0) + fxToken * 19.0 + bloomT * 28.0) * PI / 180.0
                    val dist = 24.dp.toPx() + (if (i % 2 == 0) 158.dp.toPx() else 110.dp.toPx()) * eased
                    val sx = cx + cos(ang).toFloat() * dist
                    val sy = cy + sin(ang).toFloat() * dist * 0.76f
                    when (i % 4) {
                        0 -> drawSnowflakeCrystal(
                            center = Offset(sx, sy),
                            radius = (6.8f + (i % 3) * 1.4f).dp.toPx() * (1f - bloomT * 0.3f),
                            rotationDeg = bloomT * 140f + i * 20f,
                            color = ChristmasColors.SnowWhite,
                            alpha = bloomAlpha * 0.95f
                        )
                        1 -> drawChristmasStar(
                            center = Offset(sx, sy),
                            radius = 4.2.dp.toPx() * (1f - bloomT * 0.3f),
                            rotationDeg = -bloomT * 180f + i * 25f,
                            color = ChristmasColors.StarGold,
                            alpha = bloomAlpha * 0.95f
                        )
                        2 -> drawHollySprig(
                            center = Offset(sx, sy),
                            scalePx = 7.5.dp.toPx() * (1f - bloomT * 0.25f),
                            rotationDeg = (ang * 180.0 / PI).toFloat() + bloomT * 60f,
                            alpha = bloomAlpha * 0.90f
                        )
                        else -> drawFrostBokeh(
                            center = Offset(sx, sy),
                            radius = (5.0f + (i % 3) * 1.5f).dp.toPx(),
                            color = if (i % 2 == 0) ChristmasColors.SantaCrimson else ChristmasColors.FrostIce,
                            alpha = bloomAlpha * 0.85f
                        )
                    }
                }
            }
        } else {
            // Trackpad Dismiss: Inward Snowflake Seal Fold + Ascending Winter Snow Swirl
            val foldT = (p / 0.56f).coerceIn(0f, 1f)
            val foldAlpha = (1f - foldT * foldT).coerceIn(0f, 1f)
            if (p < 0.56f) {
                val rNow = (112.dp.toPx() * (1f - foldT * 0.78f)).coerceAtLeast(10.dp.toPx())
                drawChristmasWreathSeal(
                    center = padCenter,
                    radius = rNow,
                    rotationDeg = -foldT * 195f,
                    alpha = foldAlpha * 0.92f,
                    strokePx = 1.7.dp.toPx()
                )
            }
            if (p > 0.12f) {
                val liftT = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
                val liftEase = 1f - (1f - liftT) * (1f - liftT)
                val streamAlpha = sin(liftT * PI).toFloat() * 0.94f
                val headY = cy + (-32f - cy) * liftEase
                val tailY = cy + (-32f - cy) * (liftT * liftT)
                if (tailY > headY + 4f) {
                    drawWinterFrostStream(
                        start = Offset(cx, tailY),
                        end = Offset(cx, headY),
                        beamWidthPx = 5.8.dp.toPx() * (1f - liftT * 0.35f),
                        primaryColor = ChristmasColors.FrostIce,
                        secondaryColor = ChristmasColors.StarGold,
                        phase = p * 3.8f,
                        alpha = streamAlpha
                    )
                }
                for (m in 0 until 22) {
                    val mAng = (xmasDet(fxToken * 43 + m * 29) * PI).toFloat()
                    val spread = 14.dp.toPx() + (m % 5) * 15.dp.toPx()
                    val swirl = sin(liftT * 6.5f + m) * 10.dp.toPx()
                    val mx = cx + cos(mAng) * spread * (0.4f + 0.6f * liftT) + swirl
                    val my = cy - liftT * (58.dp.toPx() + (m % 4) * 26.dp.toPx())
                    val fade = (1f - liftT) * 0.92f
                    if (m % 3 == 0) {
                        drawSnowflakeCrystal(
                            center = Offset(mx, my),
                            radius = 5.4.dp.toPx() * (1f - liftT * 0.3f),
                            rotationDeg = liftT * 180f + m * 25f,
                            color = ChristmasColors.SnowWhite,
                            alpha = fade
                        )
                    } else if (m % 3 == 1) {
                        drawChristmasStar(
                            center = Offset(mx, my),
                            radius = 3.8.dp.toPx() * (1f - liftT * 0.35f),
                            rotationDeg = -liftT * 160f + m * 20f,
                            color = ChristmasColors.StarGold,
                            alpha = fade
                        )
                    } else {
                        drawFrostBokeh(
                            center = Offset(mx, my),
                            radius = 4.0.dp.toPx(),
                            color = ChristmasColors.SantaCrimson,
                            alpha = fade * 0.85f
                        )
                    }
                }
            }
        }
    }
}

/**
 * Christmas Cursor Summon & Dismiss Animation:
 * - Summon: Descending Winter Starbeam -> Crystalline Snowflake Seal, Crimson/Gold/Ice rings,
 *   and twinkling snowflakes radiating softly around the pointer.
 * - Dismiss: Warm Sleigh-Bell Glow + Rising Blizzard Swirl lifting upward into snowflakes & fairy sparks.
 */
@Composable
internal fun CursorScreenChristmasOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    cursorPosPx: Offset
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val cx = cursorPosPx.x.coerceIn(12f, size.width - 12f)
        val cy = cursorPosPx.y.coerceIn(12f, size.height - 12f)
        val anchor = Offset(cx, cy)

        if (isAppear) {
            val rayReach = (p / 0.25f).coerceIn(0f, 1f)
            val rayAlpha = (1f - ((p - 0.16f).coerceAtLeast(0f) / 0.56f)).coerceIn(0f, 1f)
            val zenith = Offset(cx, -24f)
            val curTip = Offset(cx, -24f + (cy + 24f) * rayReach)

            drawWinterFrostStream(
                start = zenith,
                end = curTip,
                beamWidthPx = 4.4.dp.toPx() * (1f - p * 0.25f),
                primaryColor = ChristmasColors.FrostIce,
                secondaryColor = ChristmasColors.StarGold,
                phase = p * 3.0f,
                alpha = rayAlpha
            )

            if (p >= 0.14f) {
                val impactT = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val eased = 1f - (1f - impactT) * (1f - impactT)
                val impactAlpha = (1f - impactT).coerceIn(0f, 1f)

                val flareHalfW = (28.dp.toPx() + 110.dp.toPx() * eased) * (1f - impactT * 0.35f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            ChristmasColors.FrostIce.copy(alpha = impactAlpha * 0.55f),
                            Color.White.copy(alpha = impactAlpha * 0.94f),
                            ChristmasColors.StarGold.copy(alpha = impactAlpha * 0.62f),
                            Color.Transparent
                        ),
                        startX = cx - flareHalfW,
                        endX = cx + flareHalfW
                    ),
                    start = Offset(cx - flareHalfW, cy),
                    end = Offset(cx + flareHalfW, cy),
                    strokeWidth = 3.0.dp.toPx() * (1f - impactT * 0.5f),
                    cap = StrokeCap.Round
                )

                drawChristmasWreathSeal(
                    center = anchor,
                    radius = 16.dp.toPx() + 54.dp.toPx() * eased,
                    rotationDeg = impactT * 165f,
                    alpha = impactAlpha * 0.88f,
                    strokePx = 1.4.dp.toPx()
                )

                drawCircle(
                    color = ChristmasColors.FrostIce.copy(alpha = impactAlpha * 0.85f),
                    radius = 10.dp.toPx() + 108.dp.toPx() * eased,
                    center = anchor,
                    style = Stroke(width = 2.2.dp.toPx() * (1f - impactT * 0.55f))
                )
                drawCircle(
                    color = ChristmasColors.SantaCrimson.copy(alpha = impactAlpha * 0.72f),
                    radius = 6.dp.toPx() + 72.dp.toPx() * eased,
                    center = anchor,
                    style = Stroke(width = 1.7.dp.toPx() * (1f - impactT * 0.45f))
                )

                for (i in 0 until 16) {
                    val ang = (i * (360.0 / 16.0) + fxToken * 17.0) * PI / 180.0
                    val dist = 12.dp.toPx() + (if (i % 2 == 0) 94.dp.toPx() else 60.dp.toPx()) * eased
                    val sx = cx + cos(ang).toFloat() * dist
                    val sy = cy + sin(ang).toFloat() * dist
                    if (i % 2 == 0) {
                        drawSnowflakeCrystal(
                            center = Offset(sx, sy),
                            radius = 4.5.dp.toPx() * (1f - impactT * 0.35f),
                            rotationDeg = impactT * 160f + i * 22f,
                            color = ChristmasColors.SnowWhite,
                            alpha = impactAlpha * 0.95f
                        )
                    } else {
                        drawChristmasStar(
                            center = Offset(sx, sy),
                            radius = 3.0.dp.toPx() * (1f - impactT * 0.4f),
                            rotationDeg = -impactT * 170f + i * 20f,
                            color = if (i % 3 == 1) ChristmasColors.StarGold else ChristmasColors.SantaCrimson,
                            alpha = impactAlpha * 0.94f
                        )
                    }
                }
            }
        } else {
            val igniteAlpha = exp(-p * 5.0f).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = igniteAlpha * 0.85f),
                        ChristmasColors.StarGold.copy(alpha = igniteAlpha * 0.48f),
                        ChristmasColors.FrostIce.copy(alpha = igniteAlpha * 0.28f),
                        Color.Transparent
                    ),
                    center = anchor,
                    radius = 64.dp.toPx()
                ),
                radius = 64.dp.toPx(),
                center = anchor
            )

            if (p < 0.68f) {
                val liftP = (p / 0.68f).coerceIn(0f, 1f)
                val headY = cy + (-28f - cy) * (1f - (1f - (liftP / 0.38f).coerceIn(0f, 1f)).let { it * it })
                val tailY = cy + (-28f - cy) * (liftP * liftP)
                val rayAlpha = (1f - liftP * liftP).coerceIn(0f, 1f)
                if (tailY > headY + 4f) {
                    drawWinterFrostStream(
                        start = Offset(cx, tailY),
                        end = Offset(cx, headY),
                        beamWidthPx = 4.0.dp.toPx() * (1f - liftP * 0.35f),
                        primaryColor = ChristmasColors.StarGold,
                        secondaryColor = ChristmasColors.FrostIce,
                        phase = p * 3.8f,
                        alpha = rayAlpha
                    )
                }
            }

            if (p > 0.05f) {
                val dustT = ((p - 0.05f) / 0.95f).coerceIn(0f, 1f)
                val dustEnv = ((dustT / 0.14f).coerceIn(0f, 1f)) * (1f - dustT * dustT)
                for (d in 0 until 30) {
                    val baseAngle = (xmasDet(fxToken * 73 + d * 41) * PI).toFloat()
                    val radialSpread = (6.dp.toPx() + ((d % 7) / 6f) * 38.dp.toPx()) * (0.35f + 0.65f * dustT)
                    val swayX = sin(dustT * 6.0f + d * 1.2f) * 7.dp.toPx()
                    val floatUp = dustT * (28.dp.toPx() + (d % 4) * 14.dp.toPx())
                    val dx = cx + cos(baseAngle) * radialSpread + swayX
                    val dy = cy - ((d % 5) / 4f) * 76.dp.toPx() * (0.2f + 0.8f * dustT) - floatUp

                    val twinkle = 0.50f + 0.50f * sin(dustT * 11f + d * 2.0f).let { it * it }
                    val alpha = (dustEnv * twinkle).coerceIn(0f, 1f)
                    if (alpha > 0.02f) {
                        when (d % 3) {
                            0 -> drawSnowflakeCrystal(
                                center = Offset(dx, dy),
                                radius = (3.4f + (d % 3) * 0.9f).dp.toPx() * (1f - dustT * 0.25f),
                                rotationDeg = dustT * 150f + d * 24f,
                                color = ChristmasColors.SnowWhite,
                                alpha = alpha * 0.94f
                            )
                            1 -> drawChristmasStar(
                                center = Offset(dx, dy),
                                radius = (2.4f + (d % 3) * 0.7f).dp.toPx() * (1f - dustT * 0.3f),
                                rotationDeg = -dustT * 140f + d * 22f,
                                color = ChristmasColors.StarGold,
                                alpha = alpha * 0.94f
                            )
                            else -> drawFrostBokeh(
                                center = Offset(dx, dy),
                                radius = (2.8f + (d % 3) * 0.8f).dp.toPx(),
                                color = if (d % 2 == 0) ChristmasColors.SantaCrimson else ChristmasColors.FrostIce,
                                alpha = alpha * 0.80f
                            )
                        }
                    }
                }
            }
        }
    }
}
