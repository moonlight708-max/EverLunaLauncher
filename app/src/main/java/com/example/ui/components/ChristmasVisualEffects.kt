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
 * Draws a charming Striped Peppermint Candy Cane with glossy sheen.
 */
internal fun DrawScope.drawCandyCane(
    center: Offset,
    scalePx: Float,
    rotationDeg: Float,
    alpha: Float
) {
    if (alpha <= 0.02f || scalePx <= 3f) return
    rotate(degrees = rotationDeg, pivot = center) {
        val strokeW = (scalePx * 0.24f).coerceAtLeast(1.8f)
        val canePath = Path().apply {
            moveTo(center.x - scalePx * 0.14f, center.y + scalePx * 0.65f)
            lineTo(center.x - scalePx * 0.14f, center.y - scalePx * 0.28f)
            quadraticTo(
                center.x - scalePx * 0.14f, center.y - scalePx * 0.68f,
                center.x + scalePx * 0.18f, center.y - scalePx * 0.68f
            )
            quadraticTo(
                center.x + scalePx * 0.44f, center.y - scalePx * 0.68f,
                center.x + scalePx * 0.44f, center.y - scalePx * 0.34f
            )
        }
        drawPath(
            canePath,
            color = ChristmasColors.BerryDeep.copy(alpha = alpha * 0.72f),
            style = Stroke(width = strokeW * 1.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            canePath,
            color = ChristmasColors.SnowWhite.copy(alpha = alpha),
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            canePath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    ChristmasColors.SantaCrimson,
                    ChristmasColors.SnowWhite,
                    ChristmasColors.SantaCrimson,
                    ChristmasColors.SnowWhite,
                    ChristmasColors.SantaCrimson
                ),
                startY = center.y - scalePx * 0.7f,
                endY = center.y + scalePx * 0.7f
            ),
            alpha = alpha * 0.92f,
            style = Stroke(width = strokeW * 0.78f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

/**
 * Draws a lush Satin Christmas Gift Bow with looping crimson ribbons, gold trim, and a central jingle gem.
 */
internal fun DrawScope.drawGiftBow(
    center: Offset,
    scalePx: Float,
    rotationDeg: Float,
    alpha: Float
) {
    if (alpha <= 0.02f || scalePx <= 4f) return
    rotate(degrees = rotationDeg, pivot = center) {
        for (side in listOf(-1f, 1f)) {
            // Flowing tail
            val tail = Path().apply {
                moveTo(center.x, center.y)
                quadraticTo(
                    center.x + side * scalePx * 0.55f,
                    center.y + scalePx * 0.35f,
                    center.x + side * scalePx * 0.86f,
                    center.y + scalePx * 0.78f
                )
                lineTo(center.x + side * scalePx * 0.52f, center.y + scalePx * 0.62f)
                lineTo(center.x + side * scalePx * 0.36f, center.y + scalePx * 0.84f)
                close()
            }
            drawPath(
                tail,
                brush = Brush.linearGradient(
                    listOf(ChristmasColors.SantaCrimson, Color(0xFF9F1239)),
                    start = center,
                    end = Offset(center.x + side * scalePx * 0.8f, center.y + scalePx * 0.8f)
                ),
                alpha = alpha * 0.94f
            )

            // Satin bow loop
            val loop = Path().apply {
                moveTo(center.x, center.y)
                cubicTo(
                    center.x + side * scalePx * 0.48f, center.y - scalePx * 0.72f,
                    center.x + side * scalePx * 1.15f, center.y - scalePx * 0.42f,
                    center.x + side * scalePx * 0.98f, center.y + scalePx * 0.06f
                )
                cubicTo(
                    center.x + side * scalePx * 0.76f, center.y + scalePx * 0.34f,
                    center.x + side * scalePx * 0.30f, center.y + scalePx * 0.22f,
                    center.x, center.y
                )
                close()
            }
            drawPath(
                loop,
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFB7185),
                        ChristmasColors.SantaCrimson,
                        Color(0xFF881337)
                    ),
                    center = Offset(center.x + side * scalePx * 0.48f, center.y - scalePx * 0.16f),
                    radius = scalePx * 0.95f
                ),
                alpha = alpha
            )
            drawPath(
                loop,
                color = ChristmasColors.StarGold.copy(alpha = alpha * 0.82f),
                style = Stroke(width = (scalePx * 0.07f).coerceAtLeast(1.0f), join = StrokeJoin.Round)
            )
        }
        // Central gold knot
        drawCircle(
            brush = Brush.radialGradient(
                listOf(Color.White, ChristmasColors.StarGold, Color(0xFFD97706)),
                center = Offset(center.x - scalePx * 0.06f, center.y - scalePx * 0.06f),
                radius = scalePx * 0.28f
            ),
            radius = scalePx * 0.22f,
            center = center,
            alpha = alpha
        )
    }
}

/**
 * Draws a sleek glowing miniature Santa Sleigh silhouette for Midnight Departure / Wallpaper accents.
 */
internal fun DrawScope.drawSleighSilhouette(
    center: Offset,
    scalePx: Float,
    tiltDeg: Float,
    color: Color,
    alpha: Float
) {
    if (alpha <= 0.02f || scalePx <= 4f) return
    rotate(degrees = tiltDeg, pivot = center) {
        // Curved sleigh runner
        val runner = Path().apply {
            moveTo(center.x - scalePx * 0.95f, center.y + scalePx * 0.44f)
            lineTo(center.x + scalePx * 0.78f, center.y + scalePx * 0.44f)
            quadraticTo(
                center.x + scalePx * 1.12f, center.y + scalePx * 0.42f,
                center.x + scalePx * 1.05f, center.y + scalePx * 0.14f
            )
        }
        drawPath(
            runner,
            color = ChristmasColors.StarGold.copy(alpha = alpha),
            style = Stroke(width = (scalePx * 0.10f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
        // Sleigh body
        val body = Path().apply {
            moveTo(center.x - scalePx * 0.75f, center.y + scalePx * 0.25f)
            lineTo(center.x - scalePx * 0.88f, center.y - scalePx * 0.30f)
            quadraticTo(
                center.x - scalePx * 0.30f, center.y - scalePx * 0.10f,
                center.x + scalePx * 0.15f, center.y - scalePx * 0.06f
            )
            quadraticTo(
                center.x + scalePx * 0.55f, center.y - scalePx * 0.34f,
                center.x + scalePx * 0.78f, center.y + scalePx * 0.10f
            )
            lineTo(center.x + scalePx * 0.55f, center.y + scalePx * 0.26f)
            close()
        }
        drawPath(body, color = color.copy(alpha = alpha))
        // Tiny reindeer lead star
        drawCircle(
            color = ChristmasColors.SantaCrimson.copy(alpha = alpha * 0.92f),
            radius = scalePx * 0.11f,
            center = Offset(center.x + scalePx * 1.48f, center.y - scalePx * 0.06f)
        )
    }
}

/**
 * NEW Christmas Trackpad Appear & Disappear Animation:
 * - Appear ("Gift Ribbon Unbox & Crystal Snowglobe Awakening"):
 *   Two crimson-and-gold satin ribbons sweep in horizontally from opposite sides to tie a glowing
 *   Christmas Gift Bow at the pad center, then pop open a translucent Frost Snowglobe Dome scattering
 *   candy canes, holly sprigs, jingle bells, golden stars, and snowflakes!
 * - Disappear ("Midnight Parcel Wrap & Sleigh Departure"):
 *   Satin ribbons tuck softly back over the pad as a golden lantern glow condenses, then a luminous
 *   Santa Sleigh sweeps diagonally into the starry sky trailing sleigh-bell stardust and swirling snow.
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
            // Phase 1 (0..0.42): Sweeping horizontal crimson-and-gold gift ribbons closing toward center
            val sweepT = (p / 0.42f).coerceIn(0f, 1f)
            val sweepEase = 1f - (1f - sweepT) * (1f - sweepT) * (1f - sweepT)
            val ribbonAlpha = if (p < 0.55f) sin((p / 0.55f) * PI).toFloat().coerceIn(0f, 1f) else 0f

            if (ribbonAlpha > 0.01f) {
                val leftStart = Offset(0f, cy)
                val leftEnd = Offset(cx * sweepEase, cy)
                val rightStart = Offset(size.width, cy)
                val rightEnd = Offset(size.width - (size.width - cx) * sweepEase, cy)

                drawWinterFrostStream(
                    start = leftStart,
                    end = leftEnd,
                    beamWidthPx = 4.6.dp.toPx(),
                    primaryColor = ChristmasColors.SantaCrimson,
                    secondaryColor = ChristmasColors.StarGold,
                    phase = p * 3.6f,
                    alpha = ribbonAlpha * 0.94f
                )
                drawWinterFrostStream(
                    start = rightStart,
                    end = rightEnd,
                    beamWidthPx = 4.6.dp.toPx(),
                    primaryColor = ChristmasColors.PineGreen,
                    secondaryColor = ChristmasColors.StarGold,
                    phase = -p * 3.6f + 0.5f,
                    alpha = ribbonAlpha * 0.94f
                )
            }

            // Phase 2 (0.20..0.70): Satin Gift Bow snaps & pops open at pad center
            if (p in 0.16f..0.76f) {
                val bowT = ((p - 0.16f) / 0.60f).coerceIn(0f, 1f)
                val bowPop = sin(bowT * PI).toFloat()
                drawGiftBow(
                    center = Offset(cx, cy - 12.dp.toPx() * bowT),
                    scalePx = (24.dp.toPx() + 18.dp.toPx() * bowPop),
                    rotationDeg = sin(bowT * PI * 2).toFloat() * 9f,
                    alpha = bowPop * 0.96f
                )
            }

            // Phase 3 (0.24..1.0): Crystal Snowglobe Dome + Festive Unbox Scatter (Candy Canes, Bells, Holly, Snow)
            if (p >= 0.22f) {
                val domeT = ((p - 0.22f) / 0.78f).coerceIn(0f, 1f)
                val eased = 1f - (1f - domeT) * (1f - domeT)
                val domeAlpha = (1f - domeT).coerceIn(0f, 1f)
                val globeR = 26.dp.toPx() + 118.dp.toPx() * eased

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = domeAlpha * 0.65f),
                            ChristmasColors.FrostIce.copy(alpha = domeAlpha * 0.34f),
                            ChristmasColors.SantaCrimson.copy(alpha = domeAlpha * 0.16f),
                            Color.Transparent
                        ),
                        center = padCenter,
                        radius = globeR * 1.25f
                    ),
                    radius = globeR * 1.25f,
                    center = padCenter
                )
                // Snowglobe dual crystalline rings
                drawCircle(
                    color = ChristmasColors.FrostIce.copy(alpha = domeAlpha * 0.85f),
                    radius = globeR,
                    center = padCenter,
                    style = Stroke(width = 2.2.dp.toPx() * (1f - domeT * 0.45f))
                )
                drawCircle(
                    color = ChristmasColors.StarGold.copy(alpha = domeAlpha * 0.75f),
                    radius = globeR * 0.78f,
                    center = padCenter,
                    style = Stroke(width = 1.5.dp.toPx())
                )

                // Festive Unboxing Burst: Candy Canes, Jingle Bells, Holly, Snowflakes, Stars
                for (i in 0 until 24) {
                    val ang = (i * (360.0 / 24.0) + fxToken * 23.0 + domeT * 22.0) * PI / 180.0
                    val dist = 22.dp.toPx() + (if (i % 2 == 0) 152.dp.toPx() else 104.dp.toPx()) * eased
                    val sx = cx + cos(ang).toFloat() * dist
                    val sy = cy + sin(ang).toFloat() * dist * 0.76f - domeT * 12.dp.toPx()
                    when (i % 5) {
                        0 -> drawCandyCane(
                            center = Offset(sx, sy),
                            scalePx = 9.5.dp.toPx() * (1f - domeT * 0.25f),
                            rotationDeg = (ang * 180.0 / PI).toFloat() + domeT * 85f,
                            alpha = domeAlpha * 0.94f
                        )
                        1 -> drawJingleBell(
                            center = Offset(sx, sy),
                            radius = 4.6.dp.toPx() * (1f - domeT * 0.25f),
                            tiltDeg = sin(domeT * 14f + i) * 24f,
                            alpha = domeAlpha * 0.95f
                        )
                        2 -> drawHollySprig(
                            center = Offset(sx, sy),
                            scalePx = 7.4.dp.toPx() * (1f - domeT * 0.25f),
                            rotationDeg = (ang * 180.0 / PI).toFloat() - domeT * 50f,
                            alpha = domeAlpha * 0.92f
                        )
                        3 -> drawSnowflakeCrystal(
                            center = Offset(sx, sy),
                            radius = 6.2.dp.toPx() * (1f - domeT * 0.30f),
                            rotationDeg = domeT * 165f + i * 19f,
                            color = ChristmasColors.SnowWhite,
                            alpha = domeAlpha * 0.96f
                        )
                        else -> drawChristmasStar(
                            center = Offset(sx, sy),
                            radius = 4.2.dp.toPx() * (1f - domeT * 0.30f),
                            rotationDeg = -domeT * 155f + i * 27f,
                            color = ChristmasColors.StarGold,
                            alpha = domeAlpha * 0.96f
                        )
                    }
                }
            }
        } else {
            // Disappear: Cozy Parcel Ribbon Tie + Santa Sleigh Gliding Across the Starry Sky
            val wrapT = (p / 0.45f).coerceIn(0f, 1f)
            val wrapAlpha = (1f - wrapT * wrapT).coerceIn(0f, 1f)
            if (wrapAlpha > 0.02f) {
                drawGiftBow(
                    center = padCenter,
                    scalePx = 28.dp.toPx() * (0.4f + 0.6f * (1f - wrapT)),
                    rotationDeg = wrapT * 35f,
                    alpha = wrapAlpha * 0.92f
                )
            }

            // Ascending diagonal Sleigh Arc departing into the starry night
            val flightT = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
            val flightEase = 1f - (1f - flightT) * (1f - flightT)
            val startPos = Offset(cx - 32.dp.toPx(), cy)
            val endPos = Offset((cx + 220.dp.toPx()).coerceAtMost(size.width + 40f), -28.dp.toPx())
            val sleighPos = Offset(
                startPos.x + (endPos.x - startPos.x) * flightEase,
                startPos.y + (endPos.y - startPos.y) * flightEase - sin(flightEase * PI).toFloat() * 44.dp.toPx()
            )
            val flightAlpha = sin(flightT * PI).toFloat().coerceIn(0f, 1f)

            if (flightAlpha > 0.02f) {
                drawWinterFrostStream(
                    start = padCenter,
                    end = sleighPos,
                    beamWidthPx = 4.5.dp.toPx() * (1f - flightT * 0.4f),
                    primaryColor = ChristmasColors.StarGold,
                    secondaryColor = ChristmasColors.SantaCrimson,
                    phase = p * 4.2f,
                    alpha = flightAlpha * 0.85f
                )
                drawSleighSilhouette(
                    center = sleighPos,
                    scalePx = 16.dp.toPx(),
                    tiltDeg = -18f,
                    color = ChristmasColors.SantaCrimson,
                    alpha = flightAlpha
                )
            }

            // Chimney snow-flurry embers drifting softly upward
            for (m in 0 until 20) {
                val mAng = (xmasDet(fxToken * 37 + m * 23) * PI).toFloat()
                val spread = 16.dp.toPx() + (m % 5) * 18.dp.toPx()
                val mx = cx + cos(mAng) * spread * (0.35f + 0.65f * p) + p * 34.dp.toPx()
                val my = cy - p * (54.dp.toPx() + (m % 4) * 32.dp.toPx())
                val fade = (1f - p) * 0.92f
                when (m % 3) {
                    0 -> drawSnowflakeCrystal(
                        center = Offset(mx, my),
                        radius = 4.8.dp.toPx() * (1f - p * 0.25f),
                        rotationDeg = p * 170f + m * 20f,
                        color = ChristmasColors.SnowWhite,
                        alpha = fade
                    )
                    1 -> drawChristmasStar(
                        center = Offset(mx, my),
                        radius = 3.4.dp.toPx() * (1f - p * 0.30f),
                        rotationDeg = -p * 140f + m * 25f,
                        color = ChristmasColors.StarGold,
                        alpha = fade
                    )
                    else -> drawFrostBokeh(
                        center = Offset(mx, my),
                        radius = 3.8.dp.toPx(),
                        color = if (m % 2 == 0) ChristmasColors.SantaCrimson else ChristmasColors.FrostIce,
                        alpha = fade * 0.86f
                    )
                }
            }
        }
    }
}

/**
 * NEW Christmas Cursor Appear & Disappear Animation:
 * - Appear ("Peppermint Swirl Portal & Jingle Spark"):
 *   Spinning Crimson-and-White Peppermint arcs swirl into the cursor spawn point while golden
 *   jingle bells & crisp snowflakes pop outward — no vertical top beam!
 * - Disappear ("Frost Crystal Dissolve & Aurora Wisp"):
 *   Expands into an icy Aurora mint-and-frost snowflake halo that dissolves into floating snowdust
 *   and twinkling stars drifting gently upward.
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
            val portalEnv = sin(p * PI).toFloat().coerceIn(0f, 1f)
            val eased = 1f - (1f - p) * (1f - p)
            val portalR = (48.dp.toPx() * (1f - eased * 0.72f)).coerceAtLeast(8.dp.toPx())

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = portalEnv * 0.72f),
                        ChristmasColors.SantaCrimson.copy(alpha = portalEnv * 0.32f),
                        ChristmasColors.StarGold.copy(alpha = portalEnv * 0.22f),
                        Color.Transparent
                    ),
                    center = anchor,
                    radius = portalR * 2.2f
                ),
                radius = portalR * 2.2f,
                center = anchor
            )

            // Rotating Peppermint Swirl Spiral Arcs (Crimson + Snow + Gold)
            for (arm in 0 until 6) {
                val baseAng = arm * 60f + p * 340f
                val arcCol = when (arm % 3) {
                    0 -> ChristmasColors.SantaCrimson
                    1 -> ChristmasColors.SnowWhite
                    else -> ChristmasColors.StarGold
                }
                drawArc(
                    color = arcCol.copy(alpha = portalEnv * 0.94f),
                    startAngle = baseAng,
                    sweepAngle = 42f,
                    useCenter = false,
                    topLeft = Offset(cx - portalR, cy - portalR),
                    size = Size(portalR * 2f, portalR * 2f),
                    style = Stroke(width = 3.2.dp.toPx() * (1f - p * 0.4f), cap = StrokeCap.Round)
                )
            }

            // Inner glowing starburst ring
            if (p >= 0.16f) {
                val popT = ((p - 0.16f) / 0.84f).coerceIn(0f, 1f)
                val popEase = 1f - (1f - popT) * (1f - popT)
                val popAlpha = (1f - popT).coerceIn(0f, 1f)
                drawCircle(
                    color = ChristmasColors.StarGold.copy(alpha = popAlpha * 0.85f),
                    radius = 8.dp.toPx() + 56.dp.toPx() * popEase,
                    center = anchor,
                    style = Stroke(width = 1.9.dp.toPx() * (1f - popT * 0.45f))
                )
                for (i in 0 until 12) {
                    val ang = (i * 30.0 + fxToken * 21.0 + popT * 40.0) * PI / 180.0
                    val dist = 10.dp.toPx() + (if (i % 2 == 0) 64.dp.toPx() else 42.dp.toPx()) * popEase
                    val sx = cx + cos(ang).toFloat() * dist
                    val sy = cy + sin(ang).toFloat() * dist
                    when (i % 3) {
                        0 -> drawCandyCane(
                            center = Offset(sx, sy),
                            scalePx = 5.5.dp.toPx() * (1f - popT * 0.3f),
                            rotationDeg = popT * 180f + i * 30f,
                            alpha = popAlpha * 0.92f
                        )
                        1 -> drawSnowflakeCrystal(
                            center = Offset(sx, sy),
                            radius = 4.2.dp.toPx() * (1f - popT * 0.3f),
                            rotationDeg = -popT * 150f + i * 25f,
                            color = ChristmasColors.SnowWhite,
                            alpha = popAlpha * 0.96f
                        )
                        else -> drawChristmasStar(
                            center = Offset(sx, sy),
                            radius = 3.2.dp.toPx() * (1f - popT * 0.35f),
                            rotationDeg = popT * 120f,
                            color = ChristmasColors.StarGold,
                            alpha = popAlpha * 0.95f
                        )
                    }
                }
            }
        } else {
            // Disappear: Frost Crystal Dissolve & Northern Aurora Wisp (no rising beam)
            val dissolveAlpha = (1f - p * p).coerceIn(0f, 1f)
            val eased = 1f - (1f - p) * (1f - p)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ChristmasColors.FrostIce.copy(alpha = dissolveAlpha * 0.72f),
                        ChristmasColors.HollyLeaf.copy(alpha = dissolveAlpha * 0.30f),
                        Color.Transparent
                    ),
                    center = anchor,
                    radius = 58.dp.toPx() * (0.4f + 0.6f * eased)
                ),
                radius = 58.dp.toPx() * (0.4f + 0.6f * eased),
                center = anchor
            )

            drawSnowflakeCrystal(
                center = anchor,
                radius = 12.dp.toPx() + 30.dp.toPx() * eased,
                rotationDeg = p * 95f,
                color = ChristmasColors.FrostIce,
                alpha = dissolveAlpha * 0.90f,
                detailed = true
            )

            for (d in 0 until 22) {
                val ang = (xmasDet(fxToken * 53 + d * 31) * PI).toFloat()
                val spread = (8.dp.toPx() + (d % 5) * 14.dp.toPx()) * eased
                val swayX = sin(p * 7.5f + d) * 6.dp.toPx()
                val liftY = p * (18.dp.toPx() + (d % 4) * 12.dp.toPx())
                val dx = cx + cos(ang) * spread + swayX
                val dy = cy + sin(ang) * spread * 0.7f - liftY
                val twinkle = 0.55f + 0.45f * sin(p * 10f + d * 1.7f)
                val alpha = (dissolveAlpha * twinkle).coerceIn(0f, 1f)
                if (d % 3 == 0) {
                    drawSnowflakeCrystal(
                        center = Offset(dx, dy),
                        radius = 3.6.dp.toPx() * (1f - p * 0.3f),
                        rotationDeg = p * 140f + d * 24f,
                        color = ChristmasColors.SnowWhite,
                        alpha = alpha
                    )
                } else if (d % 3 == 1) {
                    drawFrostBokeh(
                        center = Offset(dx, dy),
                        radius = 3.2.dp.toPx(),
                        color = if (d % 2 == 0) ChristmasColors.HollyLeaf else ChristmasColors.FrostIce,
                        alpha = alpha * 0.85f
                    )
                } else {
                    drawChristmasStar(
                        center = Offset(dx, dy),
                        radius = 2.6.dp.toPx(),
                        rotationDeg = -p * 120f,
                        color = ChristmasColors.StarGold,
                        alpha = alpha
                    )
                }
            }
        }
    }
}

