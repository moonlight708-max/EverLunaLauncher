package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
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
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

internal object LightFormOneColors {
    val SolarGold = Color(0xFFFFD86B)
    val PrismCyan = Color(0xFF7AF6FF)
    val OpalRose = Color(0xFFFFA8E2)
    val DawnIvory = Color(0xFFFFF8DF)
    val PearlWhite = Color(0xFFFFFFFF)
    val TwilightDeep = Color(0xFF0A142B)
    val TwilightMid = Color(0xFF13244A)
    val TwilightAccent = Color(0xFF1C1D42)
}

internal fun lightDet(seed: Int): Float {
    var x = seed * 747796405 + 289133645
    x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
    x = (x ushr 22) xor x
    return ((x and 0xFFFF) / 32767.5f) - 1f
}

internal fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    alpha: Float,
    coreWhite: Boolean = true
) {
    if (alpha <= 0.02f || radius <= 0.8f) return
    val inner = radius * 0.24f
    rotate(degrees = rotationDeg, pivot = center) {
        val star = Path().apply {
            moveTo(center.x, center.y - radius * 1.50f)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius * 1.50f, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius * 1.50f)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius * 1.50f, center.y)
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
            drawCircle(color = Color.White.copy(alpha = alpha * 0.96f), radius = radius * 0.25f, center = center)
        }
    }
}

internal fun DrawScope.drawLensFlareBokeh(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    if (alpha <= 0.02f || radius <= 1.2f) return
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.52f),
                color.copy(alpha = alpha * 0.28f),
                color.copy(alpha = alpha * 0.14f),
                Color.Transparent
            ),
            center = center,
            radius = radius * 1.35f
        ),
        radius = radius * 1.35f,
        center = center
    )
    drawCircle(
        color = color.copy(alpha = alpha * 0.58f),
        radius = radius * 0.92f,
        center = center,
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(0.85f))
    )
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.42f),
        radius = radius * 0.22f,
        center = Offset(center.x - radius * 0.28f, center.y - radius * 0.28f)
    )
}

internal fun DrawScope.drawFacetedPrismShard(
    center: Offset,
    size: Float,
    rotationDeg: Float,
    primaryColor: Color,
    secondaryColor: Color,
    alpha: Float
) {
    if (alpha <= 0.02f || size <= 1.5f) return
    val halfH = size
    val halfW = size * 0.52f
    rotate(degrees = rotationDeg, pivot = center) {
        val diamond = Path().apply {
            moveTo(center.x, center.y - halfH)
            lineTo(center.x + halfW, center.y)
            lineTo(center.x, center.y + halfH)
            lineTo(center.x - halfW, center.y)
            close()
        }
        drawPath(
            path = diamond,
            brush = Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = alpha * 0.92f),
                    primaryColor.copy(alpha = alpha * 0.85f),
                    secondaryColor.copy(alpha = alpha * 0.78f)
                ),
                start = Offset(center.x, center.y - halfH),
                end = Offset(center.x, center.y + halfH)
            )
        )
        // Bright prism refraction ridge
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.95f),
            start = Offset(center.x, center.y - halfH * 0.86f),
            end = Offset(center.x, center.y + halfH * 0.86f),
            strokeWidth = (size * 0.12f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )
        drawPath(
            path = diamond,
            color = Color.White.copy(alpha = alpha * 0.65f),
            style = Stroke(width = (size * 0.08f).coerceAtLeast(0.65f), join = StrokeJoin.Round)
        )
    }
}

internal fun DrawScope.drawVolumetricLightBeam(
    start: Offset,
    end: Offset,
    beamWidthPx: Float,
    primaryColor: Color,
    secondaryColor: Color,
    phase: Float,
    alpha: Float,
    drawHelixRibbons: Boolean = true
) {
    if (alpha <= 0.02f) return
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(8f)
    val dirX = dx / dist
    val dirY = dy / dist
    val perpX = -dirY
    val perpY = dirX

    // 1. Soft atmospheric god-ray halo
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.34f),
                primaryColor.copy(alpha = alpha * 0.24f),
                secondaryColor.copy(alpha = alpha * 0.12f),
                Color.Transparent
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 4.4f,
        cap = StrokeCap.Round
    )

    // 2. Luminous prism light shaft
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.92f),
                primaryColor.copy(alpha = alpha * 0.82f),
                secondaryColor.copy(alpha = alpha * 0.64f)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 1.65f,
        cap = StrokeCap.Round
    )

    // 3. Razor-pure diamond core filament
    drawLine(
        color = Color.White.copy(alpha = alpha * 0.96f),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 0.56f,
        cap = StrokeCap.Round
    )

    // 4. Silky sinusoidal light ribbons coiling gently along the beam (zero jaggedness)
    if (drawHelixRibbons && dist > 20.dp.toPx()) {
        val steps = 20
        val ribbonA = Path()
        val ribbonB = Path()
        for (s in 0..steps) {
            val f = s.toFloat() / steps.toFloat()
            val env = sin(f * PI).toFloat()
            val wave = sin(f * PI * 4.0 + phase * 10.0).toFloat()
            val offA = wave * beamWidthPx * 1.15f * env
            val offB = -wave * beamWidthPx * 1.05f * env
            val bx = start.x + dx * f
            val by = start.y + dy * f
            if (s == 0) {
                ribbonA.moveTo(bx + perpX * offA, by + perpY * offA)
                ribbonB.moveTo(bx + perpX * offB, by + perpY * offB)
            } else {
                ribbonA.lineTo(bx + perpX * offA, by + perpY * offA)
                ribbonB.lineTo(bx + perpX * offB, by + perpY * offB)
            }
        }
        drawPath(
            ribbonA,
            color = primaryColor.copy(alpha = alpha * 0.72f),
            style = Stroke(width = (beamWidthPx * 0.30f).coerceAtLeast(1.1.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            ribbonB,
            color = secondaryColor.copy(alpha = alpha * 0.68f),
            style = Stroke(width = (beamWidthPx * 0.25f).coerceAtLeast(0.95.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }

    // 5. Traveling starlight flare near terminus
    val tipPos = Offset(end.x - dirX * 2f, end.y - dirY * 2f)
    drawFourPointStar(
        center = tipPos,
        radius = beamWidthPx * 1.45f,
        rotationDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + phase * 120f,
        color = primaryColor,
        alpha = alpha * 0.90f
    )
}

internal fun DrawScope.drawSolarMandalaCrest(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    primaryColor: Color,
    secondaryColor: Color,
    goldColor: Color,
    alpha: Float,
    strokePx: Float
) {
    if (alpha <= 0.02f || radius <= 5f) return

    // Refractive outer and inner harmonic lens rings
    drawCircle(
        brush = Brush.sweepGradient(
            colors = listOf(goldColor, Color.White, secondaryColor, primaryColor, goldColor),
            center = center
        ),
        radius = radius,
        center = center,
        alpha = alpha * 0.85f,
        style = Stroke(width = strokePx)
    )
    drawCircle(
        color = secondaryColor.copy(alpha = alpha * 0.56f),
        radius = radius * 0.78f,
        center = center,
        style = Stroke(width = strokePx * 0.72f)
    )
    drawCircle(
        color = goldColor.copy(alpha = alpha * 0.44f),
        radius = radius * 0.44f,
        center = center,
        style = Stroke(width = strokePx * 0.65f)
    )

    // 12 Smooth Optical Sun-Petals
    val petalCount = 12
    for (pIdx in 0 until petalCount) {
        val ang = (rotationDeg + pIdx * (360f / petalCount)) * PI / 180.0
        val perp = ang + PI * 0.5
        val isMajor = pIdx % 2 == 0
        val rBase = radius * 0.20f
        val rTip = radius * (if (isMajor) 0.92f else 0.70f)
        val rMid = (rBase + rTip) * 0.52f
        val halfW = radius * (if (isMajor) 0.11f else 0.08f)

        val base = Offset(center.x + cos(ang).toFloat() * rBase, center.y + sin(ang).toFloat() * rBase)
        val tip = Offset(center.x + cos(ang).toFloat() * rTip, center.y + sin(ang).toFloat() * rTip)
        val c1 = Offset(center.x + cos(ang).toFloat() * rMid + cos(perp).toFloat() * halfW, center.y + sin(ang).toFloat() * rMid + sin(perp).toFloat() * halfW)
        val c2 = Offset(center.x + cos(ang).toFloat() * rMid - cos(perp).toFloat() * halfW, center.y + sin(ang).toFloat() * rMid - sin(perp).toFloat() * halfW)

        val petal = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo(c1.x, c1.y, tip.x, tip.y)
            quadraticTo(c2.x, c2.y, base.x, base.y)
            close()
        }
        val fillCol = if (isMajor) primaryColor else secondaryColor
        drawPath(petal, color = fillCol.copy(alpha = alpha * 0.22f))
        drawPath(petal, color = goldColor.copy(alpha = alpha * 0.72f), style = Stroke(width = strokePx * 0.68f, join = StrokeJoin.Round))
    }

    drawFourPointStar(
        center = center,
        radius = radius * 0.24f,
        rotationDeg = -rotationDeg * 1.2f,
        color = goldColor,
        alpha = alpha * 0.96f
    )
}

internal fun DrawScope.drawPrismAstrolabeRing(
    center: Offset,
    rx: Float,
    ry: Float,
    tiltDeg: Float,
    spinDeg: Float,
    primaryColor: Color,
    secondaryColor: Color,
    alpha: Float,
    strokePx: Float
) {
    if (alpha <= 0.02f || rx <= 4f) return
    rotate(degrees = tiltDeg, pivot = center) {
        drawOval(
            brush = Brush.horizontalGradient(
                listOf(primaryColor.copy(alpha = alpha * 0.85f), Color.White.copy(alpha = alpha * 0.92f), secondaryColor.copy(alpha = alpha * 0.85f))
            ),
            topLeft = Offset(center.x - rx, center.y - ry),
            size = Size(rx * 2f, ry * 2f),
            style = Stroke(width = strokePx)
        )
        for (i in 0 until 3) {
            val a = (spinDeg + i * 120f) * PI / 180.0
            val nodePt = Offset(center.x + cos(a).toFloat() * rx, center.y + sin(a).toFloat() * ry)
            drawFourPointStar(
                center = nodePt,
                radius = (strokePx * 2.2f).coerceIn(2.6.dp.toPx(), 5.0.dp.toPx()),
                rotationDeg = spinDeg * 1.6f + i * 35f,
                color = if (i % 2 == 0) primaryColor else secondaryColor,
                alpha = alpha
            )
        }
    }
}

/**
 * Distinct Light Form I Trackpad Summon & Dismiss Animation:
 * - Summon: Overhead Solar Prism Aperture opens -> 5 Converging Volumetric Sunbeams stream down through
 *   helical light ribbons -> blooms into a 3D Tilted Solar Astrolabe & dispersing bokeh/prism diamonds.
 * - Dismiss: Trackpad folds cleanly into a Solar Mandala Aperture & ascends skyward on a Pillar of Dawn.
 */
@Composable
internal fun TrackpadScreenLightOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    padCenterPx: Offset
) {
    val solarGold = LightFormOneColors.SolarGold
    val prismCyan = LightFormOneColors.PrismCyan
    val opalRose = LightFormOneColors.OpalRose
    val ivory = LightFormOneColors.DawnIvory

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val cx = padCenterPx.x.coerceIn(40f, size.width - 40f)
        val cy = padCenterPx.y.coerceIn(40f, size.height - 40f)
        val padCenter = Offset(cx, cy)

        if (isAppear) {
            val skyFlash = (exp(-p * 5.2f) + if (p > 0.14f) exp(-(p - 0.14f) * 6.5f) * 0.65f else 0f).coerceIn(0f, 1f)
            val apertureCenter = Offset(cx, 26.dp.toPx())
            val apertureReveal = sin((p / 0.72f).coerceIn(0f, 1f) * PI).toFloat()

            // Overhead Golden Dawn Veil & Solar Aperture
            if (skyFlash > 0.01f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            ivory.copy(alpha = skyFlash * 0.24f),
                            solarGold.copy(alpha = skyFlash * 0.12f),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = (cy + 140.dp.toPx()).coerceAtMost(size.height)
                    )
                )
            }

            if (apertureReveal > 0.02f) {
                val apRx = 82.dp.toPx() * (0.35f + 0.65f * apertureReveal)
                val apRy = apRx * 0.26f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color.White.copy(alpha = apertureReveal * 0.85f), solarGold.copy(alpha = apertureReveal * 0.42f), Color.Transparent),
                        center = apertureCenter,
                        radius = apRx * 1.4f
                    ),
                    radius = apRx * 1.4f,
                    center = apertureCenter
                )
                drawPrismAstrolabeRing(
                    center = apertureCenter,
                    rx = apRx,
                    ry = apRy,
                    tiltDeg = sin(p * 5f) * 4f,
                    spinDeg = p * 220f,
                    primaryColor = solarGold,
                    secondaryColor = prismCyan,
                    alpha = apertureReveal * 0.92f,
                    strokePx = 1.8.dp.toPx()
                )
            }

            // 5 Converging Volumetric Sunbeams sweeping down into the Trackpad Landing Zone
            if (p < 0.74f) {
                val beamT = (p / 0.74f).coerceIn(0f, 1f)
                val reach = (beamT / 0.24f).coerceIn(0f, 1f)
                val beamAlpha = sin(beamT * PI).toFloat() * 0.96f
                val beamOffsets = listOf(-86f, -42f, 0f, 42f, 86f)
                beamOffsets.forEachIndexed { idx, xOffDp ->
                    val startPt = Offset(cx + xOffDp.dp.toPx(), 18.dp.toPx())
                    val curEnd = Offset(
                        startPt.x + (cx - startPt.x) * reach,
                        startPt.y + (cy - startPt.y) * reach
                    )
                    drawVolumetricLightBeam(
                        start = startPt,
                        end = curEnd,
                        beamWidthPx = (if (idx == 2) 5.2f else 3.0f).dp.toPx() * (1f - beamT * 0.25f),
                        primaryColor = if (idx % 2 == 0) solarGold else prismCyan,
                        secondaryColor = if (idx == 2) ivory else opalRose,
                        phase = p * 3.5f + idx * 0.25f,
                        alpha = beamAlpha * (if (idx == 2) 1f else 0.78f),
                        drawHelixRibbons = idx == 2
                    )
                }
            }

            // Trackpad Solar Mandala Seal Bloom & Expanding Optical Interference Waves
            if (p >= 0.12f) {
                val bloomT = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
                val eased = 1f - (1f - bloomT) * (1f - bloomT)
                val bloomAlpha = (1f - bloomT).coerceIn(0f, 1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = bloomAlpha * 0.82f),
                            solarGold.copy(alpha = bloomAlpha * 0.45f),
                            prismCyan.copy(alpha = bloomAlpha * 0.28f),
                            Color.Transparent
                        ),
                        center = padCenter,
                        radius = 128.dp.toPx() * (0.4f + 0.6f * eased)
                    ),
                    radius = 128.dp.toPx() * (0.4f + 0.6f * eased),
                    center = padCenter
                )

                val mandalaR = 26.dp.toPx() + 92.dp.toPx() * eased
                drawSolarMandalaCrest(
                    center = padCenter,
                    radius = mandalaR,
                    rotationDeg = bloomT * 145f,
                    primaryColor = solarGold,
                    secondaryColor = prismCyan,
                    goldColor = ivory,
                    alpha = bloomAlpha * 0.92f,
                    strokePx = 1.65.dp.toPx()
                )
                drawPrismAstrolabeRing(
                    center = padCenter,
                    rx = 28.dp.toPx() + 178.dp.toPx() * eased,
                    ry = (28.dp.toPx() + 178.dp.toPx() * eased) * 0.42f,
                    tiltDeg = -14f + bloomT * 18f,
                    spinDeg = -bloomT * 210f,
                    primaryColor = prismCyan,
                    secondaryColor = opalRose,
                    alpha = bloomAlpha * 0.88f,
                    strokePx = 2.0.dp.toPx()
                )

                // Dispersing Faceted Prism Shards + Bokeh Light Orbs
                for (i in 0 until 24) {
                    val ang = (i * (360.0 / 24.0) + fxToken * 17.0 + bloomT * 32.0) * PI / 180.0
                    val dist = 26.dp.toPx() + (if (i % 2 == 0) 156.dp.toPx() else 108.dp.toPx()) * eased
                    val sx = cx + cos(ang).toFloat() * dist
                    val sy = cy + sin(ang).toFloat() * dist * 0.72f
                    val col = when (i % 3) {
                        0 -> solarGold
                        1 -> prismCyan
                        else -> opalRose
                    }
                    when (i % 3) {
                        0 -> drawFacetedPrismShard(
                            center = Offset(sx, sy),
                            size = (6.5f + (i % 3) * 1.5f).dp.toPx() * (1f - bloomT * 0.35f),
                            rotationDeg = (ang * 180.0 / PI).toFloat() + 90f,
                            primaryColor = col,
                            secondaryColor = ivory,
                            alpha = bloomAlpha * 0.94f
                        )
                        1 -> drawLensFlareBokeh(
                            center = Offset(sx, sy),
                            radius = (5.0f + (i % 4) * 1.8f).dp.toPx(),
                            color = col,
                            alpha = bloomAlpha * 0.85f
                        )
                        else -> drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = 4.2.dp.toPx() * (1f - bloomT * 0.3f),
                            rotationDeg = bloomT * 200f + i * 25f,
                            color = col,
                            alpha = bloomAlpha * 0.96f
                        )
                    }
                }
            }
        } else {
            // Trackpad Dismiss: Inward Golden Fold + Ascending Pillar of Dawn
            val foldT = (p / 0.56f).coerceIn(0f, 1f)
            val foldAlpha = (1f - foldT * foldT).coerceIn(0f, 1f)
            if (p < 0.56f) {
                val rNow = (108.dp.toPx() * (1f - foldT * 0.78f)).coerceAtLeast(10.dp.toPx())
                drawSolarMandalaCrest(
                    center = padCenter,
                    radius = rNow,
                    rotationDeg = -foldT * 210f,
                    primaryColor = prismCyan,
                    secondaryColor = solarGold,
                    goldColor = ivory,
                    alpha = foldAlpha * 0.90f,
                    strokePx = 1.6.dp.toPx()
                )
            }
            if (p > 0.14f) {
                val liftT = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val liftEase = 1f - (1f - liftT) * (1f - liftT)
                val beamAlpha = sin(liftT * PI).toFloat() * 0.94f
                val headY = cy + (-32f - cy) * liftEase
                val tailY = cy + (-32f - cy) * (liftT * liftT)
                if (tailY > headY + 4f) {
                    drawVolumetricLightBeam(
                        start = Offset(cx, tailY),
                        end = Offset(cx, headY),
                        beamWidthPx = 6.2.dp.toPx() * (1f - liftT * 0.35f),
                        primaryColor = solarGold,
                        secondaryColor = prismCyan,
                        phase = p * 3.8f,
                        alpha = beamAlpha,
                        drawHelixRibbons = true
                    )
                }
                for (m in 0 until 20) {
                    val mAng = (lightDet(fxToken * 43 + m * 29) * PI).toFloat()
                    val spread = 14.dp.toPx() + (m % 5) * 14.dp.toPx()
                    val mx = cx + cos(mAng) * spread * (0.4f + 0.6f * liftT)
                    val my = cy - liftT * (55.dp.toPx() + (m % 4) * 26.dp.toPx())
                    val mCol = if (m % 2 == 0) solarGold else prismCyan
                    drawFacetedPrismShard(
                        center = Offset(mx, my),
                        size = 5.0.dp.toPx() * (1f - liftT * 0.35f),
                        rotationDeg = liftT * 180f + m * 22f,
                        primaryColor = mCol,
                        secondaryColor = Color.White,
                        alpha = (1f - liftT) * 0.90f
                    )
                }
            }
        }
    }
}

/**
 * Distinct Light Form I Cursor Summon & Dismiss Animation:
 * - Summon: Slender Descending Dawnbeam Pillar from Zenith -> Chromatic Optical Interference Rings & Crystallizing 4-Point Starburst.
 * - Dismiss: Ascending Ray of Dawn lifting cleanly skyward with gentle twinkling star-motes and bokeh light dust.
 */
@Composable
internal fun CursorScreenLightOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    cursorPosPx: Offset
) {
    val solarGold = LightFormOneColors.SolarGold
    val prismCyan = LightFormOneColors.PrismCyan
    val opalRose = LightFormOneColors.OpalRose
    val ivory = LightFormOneColors.DawnIvory

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val cx = cursorPosPx.x.coerceIn(12f, size.width - 12f)
        val cy = cursorPosPx.y.coerceIn(12f, size.height - 12f)
        val anchor = Offset(cx, cy)

        if (isAppear) {
            val rayReach = (p / 0.24f).coerceIn(0f, 1f)
            val rayAlpha = (1f - ((p - 0.16f).coerceAtLeast(0f) / 0.56f)).coerceIn(0f, 1f)
            val zenith = Offset(cx, -24f)
            val curTip = Offset(cx, -24f + (cy + 24f) * rayReach)

            // Descending Dawnbeam Pillar
            drawVolumetricLightBeam(
                start = zenith,
                end = curTip,
                beamWidthPx = 4.6.dp.toPx() * (1f - p * 0.25f),
                primaryColor = ivory,
                secondaryColor = prismCyan,
                phase = p * 3.0f,
                alpha = rayAlpha,
                drawHelixRibbons = true
            )

            if (p >= 0.14f) {
                val impactT = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                val eased = 1f - (1f - impactT) * (1f - impactT)
                val impactAlpha = (1f - impactT).coerceIn(0f, 1f)

                // Soft Anamorphic Horizontal Lens-Flare Streak at Cursor Anchor
                val flareHalfW = (32.dp.toPx() + 128.dp.toPx() * eased) * (1f - impactT * 0.35f)
                drawLine(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            prismCyan.copy(alpha = impactAlpha * 0.52f),
                            Color.White.copy(alpha = impactAlpha * 0.94f),
                            solarGold.copy(alpha = impactAlpha * 0.58f),
                            Color.Transparent
                        ),
                        startX = cx - flareHalfW,
                        endX = cx + flareHalfW
                    ),
                    start = Offset(cx - flareHalfW, cy),
                    end = Offset(cx + flareHalfW, cy),
                    strokeWidth = 3.2.dp.toPx() * (1f - impactT * 0.5f),
                    cap = StrokeCap.Round
                )

                drawSolarMandalaCrest(
                    center = anchor,
                    radius = 16.dp.toPx() + 56.dp.toPx() * eased,
                    rotationDeg = impactT * 170f,
                    primaryColor = solarGold,
                    secondaryColor = prismCyan,
                    goldColor = ivory,
                    alpha = impactAlpha * 0.88f,
                    strokePx = 1.4.dp.toPx()
                )

                // Twin Chromatic Interference Rings
                val r1 = 10.dp.toPx() + 116.dp.toPx() * eased
                val r2 = 6.dp.toPx() + 78.dp.toPx() * eased
                drawCircle(
                    color = prismCyan.copy(alpha = impactAlpha * 0.86f),
                    radius = r1,
                    center = anchor,
                    style = Stroke(width = 2.4.dp.toPx() * (1f - impactT * 0.55f))
                )
                drawCircle(
                    color = solarGold.copy(alpha = impactAlpha * 0.84f),
                    radius = r2,
                    center = anchor,
                    style = Stroke(width = 1.8.dp.toPx() * (1f - impactT * 0.45f))
                )

                for (i in 0 until 16) {
                    val ang = (i * (360.0 / 16.0) + fxToken * 17.0) * PI / 180.0
                    val dist = 12.dp.toPx() + (if (i % 2 == 0) 98.dp.toPx() else 64.dp.toPx()) * eased
                    val sx = cx + cos(ang).toFloat() * dist
                    val sy = cy + sin(ang).toFloat() * dist
                    val col = when (i % 3) {
                        0 -> solarGold
                        1 -> prismCyan
                        else -> opalRose
                    }
                    drawFourPointStar(
                        center = Offset(sx, sy),
                        radius = (if (i % 2 == 0) 3.8.dp.toPx() else 2.6.dp.toPx()) * (1f - impactT * 0.4f),
                        rotationDeg = impactT * 185f + i * 22f,
                        color = col,
                        alpha = impactAlpha * 0.96f
                    )
                }
            }
        } else {
            // Cursor Dismiss: Ascending Ray of Dawn + Slow-Drifting Bokeh & Prism Motes
            val igniteAlpha = exp(-p * 5.2f).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = igniteAlpha * 0.86f),
                        solarGold.copy(alpha = igniteAlpha * 0.52f),
                        prismCyan.copy(alpha = igniteAlpha * 0.30f),
                        Color.Transparent
                    ),
                    center = anchor,
                    radius = 66.dp.toPx()
                ),
                radius = 66.dp.toPx(),
                center = anchor
            )

            if (p < 0.68f) {
                val liftP = (p / 0.68f).coerceIn(0f, 1f)
                val headY = cy + (-28f - cy) * (1f - (1f - (liftP / 0.38f).coerceIn(0f, 1f)).let { it * it })
                val tailY = cy + (-28f - cy) * (liftP * liftP)
                val rayAlpha = (1f - liftP * liftP).coerceIn(0f, 1f)
                if (tailY > headY + 4f) {
                    drawVolumetricLightBeam(
                        start = Offset(cx, tailY),
                        end = Offset(cx, headY),
                        beamWidthPx = 4.2.dp.toPx() * (1f - liftP * 0.35f),
                        primaryColor = solarGold,
                        secondaryColor = prismCyan,
                        phase = p * 4.0f,
                        alpha = rayAlpha,
                        drawHelixRibbons = true
                    )
                }
            }

            if (p > 0.05f) {
                val dustT = ((p - 0.05f) / 0.95f).coerceIn(0f, 1f)
                val dustEnv = ((dustT / 0.14f).coerceIn(0f, 1f)) * (1f - dustT * dustT)
                for (d in 0 until 32) {
                    val baseAngle = (lightDet(fxToken * 73 + d * 41) * PI).toFloat()
                    val radialSpread = (6.dp.toPx() + ((d % 7) / 6f) * 38.dp.toPx()) * (0.35f + 0.65f * dustT)
                    val swayX = sin(dustT * 5.8f + d * 1.15f) * 6.5.dp.toPx()
                    val floatUp = dustT * (26.dp.toPx() + (d % 4) * 14.dp.toPx())
                    val dx = cx + cos(baseAngle) * radialSpread + swayX
                    val dy = cy - ((d % 5) / 4f) * 76.dp.toPx() * (0.2f + 0.8f * dustT) - floatUp

                    val twinkle = 0.48f + 0.52f * sin(dustT * 12f + d * 2.1f).let { it * it }
                    val alpha = (dustEnv * twinkle).coerceIn(0f, 1f)
                    if (alpha > 0.02f) {
                        val col = when (d % 3) {
                            0 -> solarGold
                            1 -> prismCyan
                            else -> opalRose
                        }
                        if (d % 2 == 0) {
                            drawFourPointStar(
                                center = Offset(dx, dy),
                                radius = (2.2f + (d % 3) * 0.8f).dp.toPx() * (1f - dustT * 0.3f),
                                rotationDeg = dustT * 130f + d * 24f,
                                color = col,
                                alpha = alpha * 0.94f
                            )
                        } else {
                            drawLensFlareBokeh(
                                center = Offset(dx, dy),
                                radius = (2.8f + (d % 3) * 0.9f).dp.toPx(),
                                color = col,
                                alpha = alpha * 0.78f
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-Screen Light Form I Ultimate ("Light Radiance Burst") at 100%..300% Hold Charge:
 * 1. Luminous Dawn Supernova Iris Flash + Anamorphic Optical Lens-Flare Streak
 * 2. Triple Chromatic Dispersion Interference Wavefronts (silky curved harmonic ripples, zero jagged lines)
 * 3. 12 Rotating Volumetric God-Ray Pillars fanning outward across the viewport
 * 4. Expanding Sacred Solar Mandala + 3D Tilted Refracting Astrolabe Rings
 * 5. Shower of Faceted Prism Shards, Bokeh Orbs, and 4-Point Starlight Twinkles
 */
@Composable
internal fun LightRadianceSkillOverlay(
    progress: Float,
    fxToken: Int,
    originPx: Offset,
    powerLevel: Float = 1f
) {
    val power = powerLevel.coerceIn(1f, 3f)
    val palette = shockwavePaletteForCharge(power)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val powerBoost = 1f + (power - 1f) * 0.42f
        val ox = originPx.x.coerceIn(8f, size.width - 8f)
        val oy = originPx.y.coerceIn(8f, size.height - 8f)
        val origin = Offset(ox, oy)
        val screenDiag = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
        val maxWaveRadius = screenDiag * 1.15f

        // 1. Radiant Iris Flash + Anamorphic Horizontal Lens-Flare Streak
        val flashAlpha = exp(-p * (5.2f - power * 0.6f)).coerceIn(0f, 1f)
        if (flashAlpha > 0.02f) {
            drawRect(
                color = palette.primary.copy(alpha = flashAlpha * (0.10f + (power - 1f) * 0.06f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (flashAlpha * 0.94f * powerBoost).coerceAtMost(0.98f)),
                        palette.primary.copy(alpha = (flashAlpha * 0.62f * powerBoost).coerceAtMost(0.92f)),
                        palette.secondary.copy(alpha = (flashAlpha * 0.42f * powerBoost).coerceAtMost(0.84f)),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = (maxWaveRadius * 0.62f).coerceAtLeast(90f)
                ),
                radius = (maxWaveRadius * 0.62f).coerceAtLeast(90f),
                center = origin
            )
        }

        if (p < 0.72f) {
            val flareT = (p / 0.72f).coerceIn(0f, 1f)
            val flareAlpha = sin(flareT * PI).toFloat() * 0.96f
            val flareHalfW = size.width * (0.38f + 0.56f * flareT) * powerBoost.coerceAtMost(1.35f)
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette.secondary.copy(alpha = flareAlpha * 0.56f),
                        Color.White.copy(alpha = flareAlpha * 0.98f),
                        palette.primary.copy(alpha = flareAlpha * 0.68f),
                        Color.Transparent
                    ),
                    startX = ox - flareHalfW,
                    endX = ox + flareHalfW
                ),
                start = Offset(ox - flareHalfW, oy),
                end = Offset(ox + flareHalfW, oy),
                strokeWidth = (5.4f * powerBoost * (1f - flareT * 0.45f)).dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color.Transparent, Color.White.copy(alpha = flareAlpha * 0.35f), Color.Transparent),
                    startX = ox - flareHalfW * 0.7f,
                    endX = ox + flareHalfW * 0.7f
                ),
                start = Offset(ox - flareHalfW * 0.7f, oy),
                end = Offset(ox + flareHalfW * 0.7f, oy),
                strokeWidth = (18.dp.toPx() * (1f - flareT * 0.4f)),
                cap = StrokeCap.Round
            )
        }

        // 2. Triple Chromatic Dispersion Shockwave Rings
        val leadRadius = (p * maxWaveRadius).coerceAtLeast(8.dp.toPx())
        val waveAlpha = (1f - p * 0.80f).coerceIn(0f, 1f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.secondary.copy(alpha = waveAlpha * 0.24f),
                    Color.White.copy(alpha = waveAlpha * 0.54f),
                    palette.primary.copy(alpha = waveAlpha * 0.34f),
                    Color.Transparent
                ),
                center = origin,
                radius = (leadRadius + 58.dp.toPx() * powerBoost).coerceAtLeast(16f)
            ),
            radius = (leadRadius + 58.dp.toPx() * powerBoost).coerceAtLeast(16f),
            center = origin
        )
        drawCircle(
            color = palette.primary.copy(alpha = waveAlpha * 0.90f),
            radius = leadRadius,
            center = origin,
            style = Stroke(width = (5.5f * powerBoost * (1f - p * 0.42f)).dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = waveAlpha * 0.96f),
            radius = leadRadius * 0.992f,
            center = origin,
            style = Stroke(width = (2.1f * powerBoost * (1f - p * 0.36f)).dp.toPx())
        )
        if (p > 0.045f) {
            val p2 = ((p - 0.045f) / 0.955f).coerceIn(0f, 1f)
            val r2 = (p2 * maxWaveRadius * 0.88f).coerceAtLeast(6.dp.toPx())
            val alpha2 = (1f - p2).coerceIn(0f, 1f) * 0.90f
            drawCircle(
                color = palette.secondary.copy(alpha = alpha2),
                radius = r2,
                center = origin,
                style = Stroke(width = (3.8f * powerBoost * (1f - p2 * 0.38f)).dp.toPx())
            )
            if (p2 > 0.09f) {
                val p3 = ((p2 - 0.09f) / 0.91f).coerceIn(0f, 1f)
                drawCircle(
                    color = LightFormOneColors.OpalRose.copy(alpha = (1f - p3) * 0.72f),
                    radius = (p3 * maxWaveRadius * 0.74f).coerceAtLeast(4.dp.toPx()),
                    center = origin,
                    style = Stroke(width = (2.4f * powerBoost * (1f - p3 * 0.42f)).dp.toPx())
                )
            }
        }

        // 3. 12 Rotating Volumetric God-Ray Pillars fanning outward from origin
        if (p < 0.88f) {
            val rayP = (p / 0.88f).coerceIn(0f, 1f)
            val extend = (rayP / 0.16f).coerceIn(0f, 1f)
            val easedExtend = 1f - (1f - extend) * (1f - extend)
            val rayAlpha = (1f - rayP * rayP).coerceIn(0f, 1f)
            val rayCount = 12 + ((power - 1f) * 3f).toInt()
            val rayMaxLen = maxWaveRadius * (0.95f + (power - 1f) * 0.18f) * easedExtend
            val spinDeg = p * 38f

            for (rIdx in 0 until rayCount) {
                val angRad = (rIdx * (360.0 / rayCount) + fxToken * 15.0 + spinDeg) * PI / 180.0
                val isMajor = rIdx % 2 == 0
                val endPt = Offset(
                    ox + cos(angRad).toFloat() * rayMaxLen * (if (isMajor) 1.0f else 0.78f),
                    oy + sin(angRad).toFloat() * rayMaxLen * (if (isMajor) 1.0f else 0.78f)
                )
                drawVolumetricLightBeam(
                    start = origin,
                    end = endPt,
                    beamWidthPx = (if (isMajor) 5.6f else 3.4f).let { it * powerBoost * (1f - rayP * 0.34f) }.dp.toPx(),
                    primaryColor = if (isMajor) palette.primary else palette.secondary,
                    secondaryColor = if (rIdx % 3 == 2) LightFormOneColors.OpalRose else palette.core,
                    phase = p * 3.2f + rIdx * 0.21f,
                    alpha = rayAlpha * (if (isMajor) 0.94f else 0.76f),
                    drawHelixRibbons = isMajor
                )
            }

            // 4. Blooming Sacred Solar Mandala & Tilted 3D Refracting Astrolabe Rings at origin
            val mandalaR = (38.dp.toPx() + 82.dp.toPx() * rayP) * powerBoost
            drawSolarMandalaCrest(
                center = origin,
                radius = mandalaR,
                rotationDeg = -p * 185f,
                primaryColor = palette.primary,
                secondaryColor = palette.secondary,
                goldColor = palette.core,
                alpha = rayAlpha * 0.95f,
                strokePx = (2.1f * powerBoost).dp.toPx()
            )
            drawPrismAstrolabeRing(
                center = origin,
                rx = mandalaR * 1.48f,
                ry = mandalaR * 0.46f,
                tiltDeg = 18f - p * 22f,
                spinDeg = p * 240f,
                primaryColor = palette.secondary,
                secondaryColor = palette.primary,
                alpha = rayAlpha * 0.82f,
                strokePx = 1.6.dp.toPx()
            )
            drawPrismAstrolabeRing(
                center = origin,
                rx = mandalaR * 1.32f,
                ry = mandalaR * 0.42f,
                tiltDeg = -22f + p * 24f,
                spinDeg = -p * 260f,
                primaryColor = palette.primary,
                secondaryColor = LightFormOneColors.OpalRose,
                alpha = rayAlpha * 0.78f,
                strokePx = 1.4.dp.toPx()
            )
        }

        // 5. Shower of Faceted Prism Shards, Optical Bokeh Orbs, and 4-Point Starlight Twinkles
        val moteAlpha = (1f - p).coerceIn(0f, 1f)
        val moteCount = 46 + ((power - 1f) * 16f).toInt()
        for (i in 0 until moteCount) {
            val ang = (i * (360.0 / moteCount) + fxToken * 23.0 + p * 26.0) * PI / 180.0
            val dist = (leadRadius * (0.28f + (i % 5) * 0.16f)).coerceAtLeast(14f)
            val mx = ox + cos(ang).toFloat() * dist
            val my = oy + sin(ang).toFloat() * dist
            val col = when (i % 4) {
                0 -> palette.primary
                1 -> palette.secondary
                2 -> LightFormOneColors.OpalRose
                else -> palette.core
            }
            val sizeBoost = powerBoost.coerceAtMost(1.38f) * (1f - p * 0.35f)
            when (i % 3) {
                0 -> drawFacetedPrismShard(
                    center = Offset(mx, my),
                    size = (6.8.dp.toPx() + (i % 3) * 1.8.dp.toPx()) * sizeBoost,
                    rotationDeg = (ang * 180.0 / PI).toFloat() + 90f + p * 95f,
                    primaryColor = col,
                    secondaryColor = Color.White,
                    alpha = moteAlpha * 0.92f
                )
                1 -> drawLensFlareBokeh(
                    center = Offset(mx, my),
                    radius = (5.4.dp.toPx() + (i % 4) * 1.6.dp.toPx()) * sizeBoost,
                    color = col,
                    alpha = moteAlpha * 0.80f
                )
                else -> drawFourPointStar(
                    center = Offset(mx, my),
                    radius = (4.2.dp.toPx() + (i % 3) * 1.2.dp.toPx()) * sizeBoost,
                    rotationDeg = p * 190f + i * 24f,
                    color = col,
                    alpha = moteAlpha * 0.96f
                )
            }
        }
    }
}
