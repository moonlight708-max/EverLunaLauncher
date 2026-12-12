package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Exclusive Supreme Form III feature: Astral Empress Celestial Aura & Sanctuary Domain.
 * Non-touch-blocking full-screen visual sanctuary:
 * - Soft luminous cosmic edge aura rim
 * - Double-layered lotus corner seals with orbiting stars
 * - Drifting celestial feathers & constellation dust
 * - Living 8-star Supreme Constellation Halo & delicate aura arcs tracking the cursor
 * Strictly hidden in Forms I & II.
 */
@Composable
fun GoddessDomainAmbientOverlay(
    cursorPosPx: Offset,
    modifier: Modifier = Modifier
) {
    val cyan = Color(0xFF00F5FF)
    val gold = Color(0xFFFFE066)
    val rose = Color(0xFFFF4ECD)

    val domainInfinite = rememberInfiniteTransition(label = "goddess_domain_ambient")
    val orbitCycle by domainInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "domain_orbit_cycle"
    )
    val shimmerPulse by domainInfinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "domain_shimmer_pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val padInset = 10.dp.toPx()
        val armLen = 42.dp.toPx()
        val innerArm = 24.dp.toPx()

        // 0. Subtle Supreme Cosmic Edge Aura Rim
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.Transparent,
                    cyan.copy(alpha = 0.055f * shimmerPulse),
                    rose.copy(alpha = 0.075f * shimmerPulse)
                ),
                center = Offset(w * 0.5f, h * 0.5f),
                radius = maxOf(w, h) * 0.72f
            )
        )

        // 1. Exclusive Form III Screen-Edge Celestial Corner Filigree Brackets & Lotus Seals
        val corners = listOf(
            Triple(padInset, padInset, 1f to 1f),
            Triple(w - padInset, padInset, -1f to 1f),
            Triple(w - padInset, h - padInset, -1f to -1f),
            Triple(padInset, h - padInset, 1f to -1f)
        )
        corners.forEachIndexed { idx, (cx, cy, dirs) ->
            val (sx, sy) = dirs
            val cornerPath = Path().apply {
                moveTo(cx + sx * armLen, cy)
                lineTo(cx + sx * 7.dp.toPx(), cy)
                quadraticTo(cx, cy, cx, cy + sy * 7.dp.toPx())
                lineTo(cx, cy + sy * armLen)
            }
            val innerArc = Path().apply {
                moveTo(cx + sx * innerArm, cy + sy * 5.dp.toPx())
                quadraticTo(cx + sx * 6.dp.toPx(), cy + sy * 6.dp.toPx(), cx + sx * 5.dp.toPx(), cy + sy * innerArm)
            }
            val cCol = when (idx % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            drawPath(
                path = cornerPath,
                brush = Brush.linearGradient(
                    colors = listOf(cCol.copy(alpha = 0.62f * shimmerPulse), gold.copy(alpha = 0.78f * shimmerPulse)),
                    start = Offset(cx, cy),
                    end = Offset(cx + sx * armLen, cy + sy * armLen)
                ),
                style = Stroke(width = 1.85.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = innerArc,
                color = rose.copy(alpha = 0.46f * shimmerPulse),
                style = Stroke(width = 1.15.dp.toPx(), cap = StrokeCap.Round)
            )
            val sealCenter = Offset(cx + sx * 8.dp.toPx(), cy + sy * 8.dp.toPx())
            drawCircle(
                color = cCol.copy(alpha = 0.16f * shimmerPulse),
                radius = 9.dp.toPx(),
                center = sealCenter
            )
            drawFourPointStar(
                center = sealCenter,
                radius = 4.6.dp.toPx() * shimmerPulse,
                rotationDeg = orbitCycle * 360f + idx * 45f,
                color = gold,
                alpha = 0.84f * shimmerPulse
            )
        }

        // 2. Drifting Celestial Feathers, Astral Stars & Constellation Dust
        for (i in 0 until 24) {
            val seed = (i * 0.131f) % 1f
            val x = (((seed * 1.47f + sin(orbitCycle * 2.0 * PI + i * 0.9).toFloat() * 0.028f) % 1f) * w)
            val y = ((1f - ((orbitCycle * 0.88f + seed * 1.82f) % 1f)) * h)
            val twinkle = 0.38f + 0.62f * sin(orbitCycle * 6.0 * PI + i * 1.7).toFloat().let { it * it }
            val col = when (i % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            when (i % 4) {
                0 -> drawCelestialFeather(
                    center = Offset(x, y),
                    length = 8.5.dp.toPx(),
                    rotationDeg = orbitCycle * 120f + i * 37f,
                    primaryColor = col,
                    secondaryColor = if (col == cyan) rose else cyan,
                    alpha = 0.46f * twinkle * shimmerPulse
                )
                1, 2 -> drawFourPointStar(
                    center = Offset(x, y),
                    radius = (2.1f + (i % 3) * 0.85f).dp.toPx(),
                    rotationDeg = orbitCycle * 190f + i * 33f,
                    color = col,
                    alpha = 0.48f * twinkle * shimmerPulse
                )
                else -> {
                    val orbR = 2.0.dp.toPx()
                    drawCircle(color = col.copy(alpha = 0.24f * twinkle), radius = orbR * 2.0f, center = Offset(x, y))
                    drawCircle(color = Color.White.copy(alpha = 0.52f * twinkle), radius = orbR * 0.55f, center = Offset(x, y))
                }
            }
        }

        // 3. Living Supreme Empress 8-Star Constellation Sanctuary Halo tracking the Cursor
        val cx = cursorPosPx.x.coerceIn(18f, w - 18f)
        val cy = cursorPosPx.y.coerceIn(18f, h - 18f)
        val cursorDomainCenter = Offset(cx + 5.dp.toPx(), cy + 9.dp.toPx())
        val domainR = 46.dp.toPx() * (0.94f + 0.06f * shimmerPulse)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyan.copy(alpha = 0.14f * shimmerPulse),
                    rose.copy(alpha = 0.10f * shimmerPulse),
                    gold.copy(alpha = 0.05f * shimmerPulse),
                    Color.Transparent
                ),
                center = cursorDomainCenter,
                radius = domainR * 1.75f
            ),
            radius = domainR * 1.75f,
            center = cursorDomainCenter
        )

        drawOval(
            color = gold.copy(alpha = 0.22f * shimmerPulse),
            topLeft = Offset(cursorDomainCenter.x - domainR * 1.06f, cursorDomainCenter.y - domainR * 0.78f),
            size = Size(domainR * 2.12f, domainR * 1.56f),
            style = Stroke(width = 0.9.dp.toPx())
        )

        val satPts = ArrayList<Offset>(8)
        for (s in 0 until 8) {
            val ang = (orbitCycle * 360.0 + s * 45.0) * PI / 180.0
            val sx = cursorDomainCenter.x + cos(ang).toFloat() * domainR
            val sy = cursorDomainCenter.y + sin(ang).toFloat() * (domainR * 0.74f)
            satPts.add(Offset(sx, sy))
        }
        for (s in satPts.indices) {
            val p1 = satPts[s]
            val p2 = satPts[(s + 1) % satPts.size]
            val p3 = satPts[(s + 3) % satPts.size]
            drawLine(
                color = (if (s % 2 == 0) cyan else gold).copy(alpha = 0.22f * shimmerPulse),
                start = p1,
                end = p2,
                strokeWidth = 0.85.dp.toPx()
            )
            if (s % 2 == 0) {
                drawLine(
                    color = rose.copy(alpha = 0.14f * shimmerPulse),
                    start = p1,
                    end = p3,
                    strokeWidth = 0.65.dp.toPx()
                )
            }
            val sCol = when (s % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            drawFourPointStar(
                center = p1,
                radius = (if (s % 2 == 0) 3.0f else 2.2f).dp.toPx() * shimmerPulse,
                rotationDeg = -orbitCycle * 360f + s * 30f,
                color = sCol,
                alpha = 0.68f * shimmerPulse
            )
        }
    }
}

/**
 * Exclusive Supreme Form III Click Chain-Lightning Arcs & Starlight Burst (fires when Domain is active).
 */
@Composable
fun GoddessDomainClickArcOverlay(
    progress: Float,
    fxToken: Int,
    clickPosPx: Offset
) {
    val cyan = Color(0xFF00F5FF)
    val gold = Color(0xFFFFE066)
    val rose = Color(0xFFFF4ECD)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val alpha = (1f - p * p).coerceIn(0f, 1f)
        val tick = (p * 20f).toInt() + fxToken * 43
        val origin = Offset(
            clickPosPx.x.coerceIn(12f, size.width - 12f),
            clickPosPx.y.coerceIn(12f, size.height - 12f)
        )
        val reach = 1f - (1f - (p / 0.34f).coerceIn(0f, 1f)).let { it * it }

        for (i in 0 until 6) {
            val baseAng = (i * 60.0 + fxToken * 31.0) * PI / 180.0
            val len = (52.dp.toPx() + (i % 3) * 20.dp.toPx()) * reach
            val endPt = Offset(
                origin.x + cos(baseAng).toFloat() * len,
                origin.y + sin(baseAng).toFloat() * len
            )
            val col = when (i % 3) {
                0 -> cyan
                1 -> rose
                else -> gold
            }
            drawBranchedSkyBolt(
                start = origin,
                end = endPt,
                boltColor = col,
                coreColor = Color.White,
                strokePx = 1.75.dp.toPx(),
                jitterAmpPx = 9.5.dp.toPx(),
                alpha = alpha * 0.92f,
                seed = tick * 19 + i * 59,
                spawnForks = true
            )
            if (reach > 0.55f) {
                drawFourPointStar(
                    center = endPt,
                    radius = 4.0.dp.toPx() * (1f - p * 0.45f),
                    rotationDeg = p * 190f + i * 36f,
                    color = col,
                    alpha = alpha * 0.94f
                )
            }
        }
    }
}

/**
 * Exclusive Supreme Form III Feature: Celestial Lightning Warp Teleport FX connecting departure -> arrival.
 */
@Composable
fun GoddessWarpFxOverlay(
    progress: Float,
    fxToken: Int,
    fromPosPx: Offset,
    toPosPx: Offset
) {
    val cyan = Color(0xFF00F5FF)
    val gold = Color(0xFFFFE066)
    val rose = Color(0xFFFF4ECD)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val alpha = (1f - p * p).coerceIn(0f, 1f)
        val tick = (p * 26f).toInt() + fxToken * 61

        val departure = Offset(fromPosPx.x.coerceIn(14f, size.width - 14f), fromPosPx.y.coerceIn(14f, size.height - 14f))
        val arrival = Offset(toPosPx.x.coerceIn(14f, size.width - 14f), toPosPx.y.coerceIn(14f, size.height - 14f))

        val reach = (p / 0.22f).coerceIn(0f, 1f)
        val easedReach = 1f - (1f - reach) * (1f - reach)
        val beamTip = Offset(
            departure.x + (arrival.x - departure.x) * easedReach,
            departure.y + (arrival.y - departure.y) * easedReach
        )

        // 1. Folding departure Eclipse Lotus Seal
        if (p < 0.65f) {
            val depT = (p / 0.65f).coerceIn(0f, 1f)
            drawGoddessLotusCrest(
                center = departure,
                radius = (38.dp.toPx() * (1f - depT * 0.72f)).coerceAtLeast(8.dp.toPx()),
                rotationDeg = -depT * 260f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = (1f - depT) * 0.94f,
                strokePx = 1.5.dp.toPx()
            )
        }

        // 2. Teleport Celestial Beam + Branched Arcs between Departure & Arrival
        drawLightningEnergyBeam(
            start = departure,
            end = beamTip,
            beamColor = cyan,
            secondaryColor = rose,
            beamWidthPx = (4.6f * (1f - p * 0.42f)).dp.toPx(),
            phase = p * 5.2f,
            alpha = alpha * 0.96f,
            seed = tick * 23 + 11,
            drawMachRings = true
        )
        drawBranchedSkyBolt(
            start = departure,
            end = beamTip,
            boltColor = gold,
            coreColor = Color.White,
            strokePx = 2.1.dp.toPx(),
            jitterAmpPx = 16.dp.toPx(),
            alpha = alpha * 0.92f,
            seed = tick * 31 + 37,
            spawnForks = true
        )

        // 3. Blooming Arrival Celestial Portal + Feathers & Starlight Shards
        if (p >= 0.10f) {
            val arrT = ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)
            val easedA = 1f - (1f - arrT) * (1f - arrT)
            val arrAlpha = (1f - arrT).coerceIn(0f, 1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = arrAlpha * 0.90f),
                        gold.copy(alpha = arrAlpha * 0.56f),
                        cyan.copy(alpha = arrAlpha * 0.36f),
                        Color.Transparent
                    ),
                    center = arrival,
                    radius = 76.dp.toPx()
                ),
                radius = 76.dp.toPx(),
                center = arrival
            )
            drawGoddessLotusCrest(
                center = arrival,
                radius = 12.dp.toPx() + 62.dp.toPx() * easedA,
                rotationDeg = arrT * 230f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = arrAlpha * 0.96f,
                strokePx = 1.6.dp.toPx()
            )
            val rx = 10.dp.toPx() + 96.dp.toPx() * easedA
            val ry = rx * 0.35f
            drawOval(
                color = gold.copy(alpha = arrAlpha * 0.92f),
                topLeft = Offset(arrival.x - rx, arrival.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.4.dp.toPx() * (1f - arrT * 0.5f))
            )

            for (k in 0 until 20) {
                val ang = (k * 18.0 + fxToken * 17.0) * PI / 180.0
                val dist = 10.dp.toPx() + (if (k % 2 == 0) 74.dp.toPx() else 48.dp.toPx()) * easedA
                val sx = arrival.x + cos(ang).toFloat() * dist
                val sy = arrival.y + sin(ang).toFloat() * dist * 0.72f
                val col = when (k % 3) {
                    0 -> cyan
                    1 -> gold
                    else -> rose
                }
                if (k % 4 == 0) {
                    drawCelestialFeather(
                        center = Offset(sx, sy),
                        length = 10.dp.toPx() * (1f - arrT * 0.4f),
                        rotationDeg = arrT * 180f + k * 24f,
                        primaryColor = col,
                        secondaryColor = if (col == cyan) rose else cyan,
                        alpha = arrAlpha * 0.94f
                    )
                } else {
                    drawFourPointStar(
                        center = Offset(sx, sy),
                        radius = (if (k % 2 == 0) 4.2.dp.toPx() else 2.8.dp.toPx()) * (1f - arrT * 0.45f),
                        rotationDeg = arrT * 220f + k * 25f,
                        color = col,
                        alpha = arrAlpha * 0.96f
                    )
                }
            }
        }
    }
}

/**
 * Exclusive Supreme Form III Skill 2: "Thiên Lôi Tinh Tú Tối Thượng / Supreme Celestial Starfall Judgment".
 * Forms I & II do NOT have this skill.
 * Multi-stage visual spectacle:
 * 1) Cosmic Astral Eclipse Gate & Triple Rotating Astrolabe opens high in the heavens.
 * 2) 11..17 Celestial Starfall Lances with helical trails rain down across cursor & desktop.
 * 3) Each impact blooms into a 12-petal 3D Lotus Crater, weaves a Full Constellation Lightning Web,
 *    and dissolves into drifting iridescent celestial feathers & golden-cyan starlight motes.
 */
@Composable
fun GoddessJudgmentSkillOverlay(
    progress: Float,
    fxToken: Int,
    originPx: Offset,
    powerLevel: Float = 1f
) {
    val cyan = Color(0xFF00F5FF)
    val gold = Color(0xFFFFE066)
    val rose = Color(0xFFFF4ECD)
    val pale = Color(0xFFFFFFFF)

    val power = powerLevel.coerceIn(1f, 2f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val tick = (p * 46f).toInt() + fxToken * 89
        val ox = originPx.x.coerceIn(28f, size.width - 28f)
        val oy = originPx.y.coerceIn(28f, size.height - 28f)

        val masterAlpha = when {
            p < 0.08f -> (p / 0.08f).coerceIn(0f, 1f)
            p > 0.85f -> (1f - (p - 0.85f) / 0.15f).coerceIn(0f, 1f)
            else -> 1f
        }

        val zenith = Offset(size.width * 0.5f, size.height * 0.12f)

        // 1. Astral Twilight Veil + Sky Zenith Cosmic Eclipse Astrolabe Gate
        val veilAlpha = sin(p * PI).toFloat() * (0.40f + (power - 1f) * 0.12f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF0B011E).copy(alpha = veilAlpha * 1.25f),
                    Color(0xFF1F084A).copy(alpha = veilAlpha * 0.78f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.82f
            )
        )

        val gateReveal = (p / 0.20f).coerceIn(0f, 1f)
        val gateFade = if (p > 0.64f) (1f - (p - 0.64f) / 0.34f).coerceIn(0f, 1f) else 1f
        val gateAlpha = masterAlpha * gateReveal * gateFade
        if (gateAlpha > 0.02f) {
            val gateR = (84.dp.toPx() + 68.dp.toPx() * (1f - (1f - gateReveal) * (1f - gateReveal))) * (0.95f + (power - 1f) * 0.22f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF0A021C).copy(alpha = gateAlpha * 0.84f),
                        gold.copy(alpha = gateAlpha * 0.42f),
                        cyan.copy(alpha = gateAlpha * 0.30f),
                        rose.copy(alpha = gateAlpha * 0.20f),
                        Color.Transparent
                    ),
                    center = zenith,
                    radius = gateR * 2.0f
                ),
                radius = gateR * 2.0f,
                center = zenith
            )
            // Eclipse Core Disc & Corona Rim
            drawCircle(
                color = Color(0xFF09011A).copy(alpha = gateAlpha * 0.82f),
                radius = gateR * 0.46f,
                center = zenith
            )
            drawCircle(
                color = gold.copy(alpha = gateAlpha * 0.90f),
                radius = gateR * 0.48f,
                center = zenith,
                style = Stroke(width = 2.4.dp.toPx())
            )
            // Triple 3D Perspective Sky Astrolabe Ellipses
            drawOval(
                color = cyan.copy(alpha = gateAlpha * 0.86f),
                topLeft = Offset(zenith.x - gateR * 1.78f, zenith.y - gateR * 0.44f),
                size = Size(gateR * 3.56f, gateR * 0.88f),
                style = Stroke(width = 2.3.dp.toPx())
            )
            drawOval(
                color = gold.copy(alpha = gateAlpha * 0.88f),
                topLeft = Offset(zenith.x - gateR * 1.30f, zenith.y - gateR * 0.32f),
                size = Size(gateR * 2.60f, gateR * 0.64f),
                style = Stroke(width = 1.8.dp.toPx())
            )
            drawOval(
                color = rose.copy(alpha = gateAlpha * 0.80f),
                topLeft = Offset(zenith.x - gateR * 0.92f, zenith.y - gateR * 0.22f),
                size = Size(gateR * 1.84f, gateR * 0.44f),
                style = Stroke(width = 1.3.dp.toPx())
            )
            drawGoddessLotusCrest(
                center = zenith,
                radius = gateR * 0.92f,
                rotationDeg = p * 200f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = gateAlpha * 0.94f,
                strokePx = 1.75.dp.toPx()
            )
        }

        // 2. Cascading Supreme Starfall Lances (Center Mega-Lance + Desktop Sweep Lances)
        val lanceCount = if (power >= 1.45f) 17 else 11
        val impacts = mutableListOf<Offset>()

        for (i in 0 until lanceCount) {
            val isMainCursorLance = (i == 0)
            val targetPt = if (isMainCursorLance) {
                Offset(ox, oy)
            } else {
                val laneFrac = (i - 0.5f) / (lanceCount - 1).toFloat()
                val tx = size.width * (0.06f + 0.88f * laneFrac) + lightningJitter(fxToken + i * 37) * 26.dp.toPx()
                val ty = size.height * (0.26f + ((i * 37) % 5) * 0.145f)
                Offset(tx.coerceIn(36f, size.width - 36f), ty.coerceIn(58f, size.height - 44f))
            }
            impacts.add(targetPt)

            val launchStart = if (isMainCursorLance) 0.07f else 0.11f + ((i - 1) * 0.028f)
            val lanceDur = if (isMainCursorLance) 0.58f else 0.44f
            val localT = ((p - launchStart) / lanceDur).coerceIn(0f, 1f)
            if (localT <= 0f || localT >= 1f) continue

            val skyX = if (isMainCursorLance) ox else targetPt.x + (if (i % 2 == 0) -68.dp.toPx() else 68.dp.toPx())
            val skyOrigin = Offset(skyX.coerceIn(10f, size.width - 10f), -28f)
            val reach = (localT / 0.22f).coerceIn(0f, 1f)
            val easedReach = 1f - (1f - reach) * (1f - reach)
            val curTip = Offset(
                skyOrigin.x + (targetPt.x - skyOrigin.x) * easedReach,
                skyOrigin.y + (targetPt.y - skyOrigin.y) * easedReach
            )
            val beamAlpha = (sin(localT * PI).toFloat() * 1.18f).coerceIn(0f, 1f) * masterAlpha
            val lanceCol = when (i % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            val lanceSecCol = when (i % 3) {
                0 -> gold
                1 -> rose
                else -> cyan
            }

            drawLightningEnergyBeam(
                start = skyOrigin,
                end = curTip,
                beamColor = lanceCol,
                secondaryColor = lanceSecCol,
                beamWidthPx = (if (isMainCursorLance) 7.2f else 4.2f).let { it * (0.95f + (power - 1f) * 0.25f) }.dp.toPx(),
                phase = p * 5.2f + i * 0.26f,
                alpha = beamAlpha,
                seed = tick * 29 + i * 71,
                drawMachRings = isMainCursorLance || i % 2 == 0
            )

            // Impact Explosion: Lotus Portal + Twin 3D Ellipses + Starburst
            if (localT >= 0.20f) {
                val impT = ((localT - 0.20f) / 0.80f).coerceIn(0f, 1f)
                val easedImp = 1f - (1f - impT) * (1f - impT)
                val impAlpha = (1f - impT).coerceIn(0f, 1f) * masterAlpha
                val impScale = if (isMainCursorLance) 1.55f else 0.96f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = impAlpha * 0.94f),
                            gold.copy(alpha = impAlpha * 0.60f),
                            lanceCol.copy(alpha = impAlpha * 0.36f),
                            Color.Transparent
                        ),
                        center = targetPt,
                        radius = 78.dp.toPx() * impScale
                    ),
                    radius = 78.dp.toPx() * impScale,
                    center = targetPt
                )

                val ovalRx = (12.dp.toPx() + 98.dp.toPx() * easedImp) * impScale
                val ovalRy = ovalRx * 0.34f
                drawOval(
                    color = lanceCol.copy(alpha = impAlpha * 0.94f),
                    topLeft = Offset(targetPt.x - ovalRx, targetPt.y - ovalRy),
                    size = Size(ovalRx * 2f, ovalRy * 2f),
                    style = Stroke(width = 2.7.dp.toPx() * (1f - impT * 0.5f))
                )
                drawOval(
                    color = gold.copy(alpha = impAlpha * 0.90f),
                    topLeft = Offset(targetPt.x - ovalRx * 0.68f, targetPt.y - ovalRy * 0.68f),
                    size = Size(ovalRx * 1.36f, ovalRy * 1.36f),
                    style = Stroke(width = 1.9.dp.toPx() * (1f - impT * 0.5f))
                )

                drawGoddessLotusCrest(
                    center = targetPt,
                    radius = (18.dp.toPx() + 54.dp.toPx() * easedImp) * impScale,
                    rotationDeg = impT * (if (i % 2 == 0) 220f else -220f),
                    primaryColor = lanceCol,
                    secondaryColor = lanceSecCol,
                    goldColor = gold,
                    alpha = impAlpha * 0.94f,
                    strokePx = 1.45.dp.toPx()
                )
            }
        }

        // 3. Constellation Chain-Lightning Web linking Starfall impact sites
        if (p in 0.36f..0.92f && impacts.size >= 3) {
            val webT = ((p - 0.36f) / 0.56f).coerceIn(0f, 1f)
            val webAlpha = sin(webT * PI).toFloat() * masterAlpha * 0.90f
            for (idx in 0 until impacts.size - 1) {
                val ptA = impacts[idx]
                val ptB = impacts[(idx + 1) % impacts.size]
                if (hypot((ptB.x - ptA.x).toDouble(), (ptB.y - ptA.y).toDouble()) < size.width * 0.74f) {
                    drawBranchedSkyBolt(
                        start = ptA,
                        end = ptB,
                        boltColor = if (idx % 2 == 0) cyan else rose,
                        coreColor = gold,
                        strokePx = 1.95.dp.toPx(),
                        jitterAmpPx = 14.dp.toPx(),
                        alpha = webAlpha,
                        seed = tick * 17 + idx * 43,
                        spawnForks = idx % 2 == 0
                    )
                }
            }
        }

        // 4. Gently Falling Starlight Embers & Iridescent Celestial Feathers across Screen
        if (p > 0.18f) {
            val fallT = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
            val fallAlpha = sin(fallT * PI).toFloat() * masterAlpha
            for (fIdx in 0 until 52) {
                val seed = fxToken * 73 + fIdx * 41
                val baseX = ((fIdx + 0.5f) / 52f) * size.width + lightningJitter(seed) * 28.dp.toPx()
                val startY = ((fIdx * 29) % 7) * (size.height * 0.12f)
                val fallDist = fallT * (155.dp.toPx() + (fIdx % 4) * 44.dp.toPx())
                val swayX = sin(fallT * 8.4f + fIdx * 1.1f) * 16.dp.toPx()
                val fx = (baseX + swayX).coerceIn(6f, size.width - 6f)
                val fy = (startY + fallDist).coerceIn(6f, size.height - 6f)
                val col = when (fIdx % 4) {
                    0 -> cyan
                    1 -> gold
                    2 -> rose
                    else -> pale
                }
                if (fIdx % 3 == 0) {
                    drawCelestialFeather(
                        center = Offset(fx, fy),
                        length = (9.5f + (fIdx % 3) * 2.5f).dp.toPx() * (1f - fallT * 0.25f),
                        rotationDeg = fallT * 150f + fIdx * 33f,
                        primaryColor = col,
                        secondaryColor = if (col == cyan) rose else cyan,
                        alpha = fallAlpha * 0.90f
                    )
                } else {
                    val r = (2.5f + (fIdx % 3) * 1.15f).dp.toPx() * (1f - fallT * 0.3f)
                    drawFourPointStar(
                        center = Offset(fx, fy),
                        radius = r,
                        rotationDeg = fallT * 210f + fIdx * 27f,
                        color = col,
                        alpha = fallAlpha * 0.96f
                    )
                }
            }
        }
    }
}
