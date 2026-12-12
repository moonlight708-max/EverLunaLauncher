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
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Exclusive Form III feature: Celestial Goddess Sanctuary Domain Overlay.
 * Non-touch-blocking full-screen visual sanctuary (corner celestial lotus filigree,
 * drifting astral starlight motes, and a living constellation domain halo tracking the cursor).
 * Forms I & II never display this domain.
 */
@Composable
fun GoddessDomainAmbientOverlay(
    cursorPosPx: Offset,
    modifier: Modifier = Modifier
) {
    val cyan = Color(0xFF38F3FF)
    val gold = Color(0xFFFFDF73)
    val rose = Color(0xFFFF6EC7)

    val domainInfinite = rememberInfiniteTransition(label = "goddess_domain_ambient")
    val orbitCycle by domainInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "domain_orbit_cycle"
    )
    val shimmerPulse by domainInfinite.animateFloat(
        initialValue = 0.72f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2300, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "domain_shimmer_pulse"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val padInset = 10.dp.toPx()
        val armLen = 36.dp.toPx()
        val innerArm = 20.dp.toPx()

        // 1. Exclusive Form III Screen-Edge Celestial Corner Filigree Brackets & Star Jewels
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
                lineTo(cx + sx * 6.dp.toPx(), cy)
                quadraticTo(cx, cy, cx, cy + sy * 6.dp.toPx())
                lineTo(cx, cy + sy * armLen)
            }
            val innerArc = Path().apply {
                moveTo(cx + sx * innerArm, cy + sy * 4.dp.toPx())
                quadraticTo(cx + sx * 5.dp.toPx(), cy + sy * 5.dp.toPx(), cx + sx * 4.dp.toPx(), cy + sy * innerArm)
            }
            val cCol = when (idx % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            drawPath(
                path = cornerPath,
                brush = Brush.linearGradient(
                    colors = listOf(cCol.copy(alpha = 0.52f * shimmerPulse), gold.copy(alpha = 0.65f * shimmerPulse)),
                    start = Offset(cx, cy),
                    end = Offset(cx + sx * armLen, cy + sy * armLen)
                ),
                style = Stroke(width = 1.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = innerArc,
                color = rose.copy(alpha = 0.38f * shimmerPulse),
                style = Stroke(width = 1.0.dp.toPx(), cap = StrokeCap.Round)
            )
            drawFourPointStar(
                center = Offset(cx + sx * 6.dp.toPx(), cy + sy * 6.dp.toPx()),
                radius = 4.0.dp.toPx() * shimmerPulse,
                rotationDeg = orbitCycle * 360f + idx * 45f,
                color = gold,
                alpha = 0.72f * shimmerPulse
            )
        }

        // 2. Gentle Drifting Celestial Astral Petals & Constellation Dust across Sky
        for (i in 0 until 20) {
            val seed = (i * 0.137f) % 1f
            val x = (((seed * 1.43f + sin(orbitCycle * 2.0 * PI + i * 0.9).toFloat() * 0.025f) % 1f) * w)
            val y = ((1f - ((orbitCycle * 0.9f + seed * 1.8f) % 1f)) * h)
            val twinkle = 0.35f + 0.65f * sin(orbitCycle * 6.0 * PI + i * 1.7).toFloat().let { it * it }
            val col = when (i % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            val starR = (1.9f + (i % 3) * 0.85f).dp.toPx()
            if (i % 2 == 0) {
                drawFourPointStar(
                    center = Offset(x, y),
                    radius = starR,
                    rotationDeg = orbitCycle * 180f + i * 33f,
                    color = col,
                    alpha = 0.42f * twinkle * shimmerPulse
                )
            } else {
                drawCircle(color = col.copy(alpha = 0.24f * twinkle), radius = starR * 1.8f, center = Offset(x, y))
                drawCircle(color = Color.White.copy(alpha = 0.48f * twinkle), radius = starR * 0.55f, center = Offset(x, y))
            }
        }

        // 3. Living Goddess Sanctuary Constellation Halo drifting softly around the Cursor
        val cx = cursorPosPx.x.coerceIn(16f, w - 16f)
        val cy = cursorPosPx.y.coerceIn(16f, h - 16f)
        val cursorDomainCenter = Offset(cx + 5.dp.toPx(), cy + 9.dp.toPx())
        val domainR = 40.dp.toPx() * (0.94f + 0.06f * shimmerPulse)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    cyan.copy(alpha = 0.12f * shimmerPulse),
                    rose.copy(alpha = 0.08f * shimmerPulse),
                    Color.Transparent
                ),
                center = cursorDomainCenter,
                radius = domainR * 1.65f
            ),
            radius = domainR * 1.65f,
            center = cursorDomainCenter
        )

        val satPts = ArrayList<Offset>(6)
        for (s in 0 until 6) {
            val ang = (orbitCycle * 360.0 + s * 60.0) * PI / 180.0
            val sx = cursorDomainCenter.x + cos(ang).toFloat() * domainR
            val sy = cursorDomainCenter.y + sin(ang).toFloat() * (domainR * 0.72f)
            satPts.add(Offset(sx, sy))
        }
        for (s in satPts.indices) {
            val p1 = satPts[s]
            val p2 = satPts[(s + 1) % satPts.size]
            drawLine(
                color = (if (s % 2 == 0) cyan else gold).copy(alpha = 0.20f * shimmerPulse),
                start = p1,
                end = p2,
                strokeWidth = 0.85.dp.toPx()
            )
            val sCol = when (s % 3) {
                0 -> cyan
                1 -> gold
                else -> rose
            }
            drawFourPointStar(
                center = p1,
                radius = 2.6.dp.toPx() * shimmerPulse,
                rotationDeg = -orbitCycle * 360f + s * 30f,
                color = sCol,
                alpha = 0.62f * shimmerPulse
            )
        }
    }
}

/**
 * Exclusive Form III Click Chain-Lightning Arcs (fires when Goddess Domain is active).
 */
@Composable
fun GoddessDomainClickArcOverlay(
    progress: Float,
    fxToken: Int,
    clickPosPx: Offset
) {
    val cyan = Color(0xFF38F3FF)
    val gold = Color(0xFFFFDF73)
    val rose = Color(0xFFFF6EC7)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val alpha = (1f - p * p).coerceIn(0f, 1f)
        val tick = (p * 18f).toInt() + fxToken * 43
        val origin = Offset(
            clickPosPx.x.coerceIn(12f, size.width - 12f),
            clickPosPx.y.coerceIn(12f, size.height - 12f)
        )
        val reach = 1f - (1f - (p / 0.35f).coerceIn(0f, 1f)).let { it * it }

        for (i in 0 until 5) {
            val baseAng = (i * 72.0 + fxToken * 31.0) * PI / 180.0
            val len = (48.dp.toPx() + (i % 3) * 18.dp.toPx()) * reach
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
                strokePx = 1.65.dp.toPx(),
                jitterAmpPx = 9.dp.toPx(),
                alpha = alpha * 0.90f,
                seed = tick * 19 + i * 59,
                spawnForks = true
            )
            if (reach > 0.6f) {
                drawFourPointStar(
                    center = endPt,
                    radius = 3.6.dp.toPx() * (1f - p * 0.45f),
                    rotationDeg = p * 180f + i * 36f,
                    color = col,
                    alpha = alpha * 0.92f
                )
            }
        }
    }
}

/**
 * Exclusive Form III Feature: Celestial Lightning Warp Teleport FX connecting departure -> arrival.
 */
@Composable
fun GoddessWarpFxOverlay(
    progress: Float,
    fxToken: Int,
    fromPosPx: Offset,
    toPosPx: Offset
) {
    val cyan = Color(0xFF38F3FF)
    val gold = Color(0xFFFFDF73)
    val rose = Color(0xFFFF6EC7)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val alpha = (1f - p * p).coerceIn(0f, 1f)
        val tick = (p * 24f).toInt() + fxToken * 61

        val departure = Offset(fromPosPx.x.coerceIn(14f, size.width - 14f), fromPosPx.y.coerceIn(14f, size.height - 14f))
        val arrival = Offset(toPosPx.x.coerceIn(14f, size.width - 14f), toPosPx.y.coerceIn(14f, size.height - 14f))

        val reach = (p / 0.24f).coerceIn(0f, 1f)
        val easedReach = 1f - (1f - reach) * (1f - reach)
        val beamTip = Offset(
            departure.x + (arrival.x - departure.x) * easedReach,
            departure.y + (arrival.y - departure.y) * easedReach
        )

        // 1. Folding departure Lotus Seal
        if (p < 0.65f) {
            val depT = (p / 0.65f).coerceIn(0f, 1f)
            drawGoddessLotusCrest(
                center = departure,
                radius = (34.dp.toPx() * (1f - depT * 0.72f)).coerceAtLeast(8.dp.toPx()),
                rotationDeg = -depT * 240f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = (1f - depT) * 0.92f,
                strokePx = 1.4.dp.toPx()
            )
        }

        // 2. Teleport Celestial Beam + Branched Arcs between Departure & Arrival
        drawLightningEnergyBeam(
            start = departure,
            end = beamTip,
            beamColor = cyan,
            secondaryColor = rose,
            beamWidthPx = (4.2f * (1f - p * 0.45f)).dp.toPx(),
            phase = p * 5.0f,
            alpha = alpha * 0.94f,
            seed = tick * 23 + 11,
            drawMachRings = true
        )
        drawBranchedSkyBolt(
            start = departure,
            end = beamTip,
            boltColor = gold,
            coreColor = Color.White,
            strokePx = 2.0.dp.toPx(),
            jitterAmpPx = 16.dp.toPx(),
            alpha = alpha * 0.90f,
            seed = tick * 31 + 37,
            spawnForks = true
        )

        // 3. Blooming Arrival Celestial Portal + Starlight Shards
        if (p >= 0.12f) {
            val arrT = ((p - 0.12f) / 0.88f).coerceIn(0f, 1f)
            val easedA = 1f - (1f - arrT) * (1f - arrT)
            val arrAlpha = (1f - arrT).coerceIn(0f, 1f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = arrAlpha * 0.88f),
                        gold.copy(alpha = arrAlpha * 0.52f),
                        cyan.copy(alpha = arrAlpha * 0.34f),
                        Color.Transparent
                    ),
                    center = arrival,
                    radius = 68.dp.toPx()
                ),
                radius = 68.dp.toPx(),
                center = arrival
            )
            drawGoddessLotusCrest(
                center = arrival,
                radius = 12.dp.toPx() + 56.dp.toPx() * easedA,
                rotationDeg = arrT * 210f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = arrAlpha * 0.96f,
                strokePx = 1.5.dp.toPx()
            )
            val rx = 10.dp.toPx() + 86.dp.toPx() * easedA
            val ry = rx * 0.36f
            drawOval(
                color = gold.copy(alpha = arrAlpha * 0.90f),
                topLeft = Offset(arrival.x - rx, arrival.y - ry),
                size = Size(rx * 2f, ry * 2f),
                style = Stroke(width = 2.2.dp.toPx() * (1f - arrT * 0.5f))
            )

            for (k in 0 until 16) {
                val ang = (k * 22.5 + fxToken * 17.0) * PI / 180.0
                val dist = 10.dp.toPx() + (if (k % 2 == 0) 68.dp.toPx() else 44.dp.toPx()) * easedA
                val sx = arrival.x + cos(ang).toFloat() * dist
                val sy = arrival.y + sin(ang).toFloat() * dist * 0.72f
                drawFourPointStar(
                    center = Offset(sx, sy),
                    radius = (if (k % 2 == 0) 4.0.dp.toPx() else 2.6.dp.toPx()) * (1f - arrT * 0.45f),
                    rotationDeg = arrT * 220f + k * 25f,
                    color = when (k % 3) {
                        0 -> cyan
                        1 -> gold
                        else -> rose
                    },
                    alpha = arrAlpha * 0.96f
                )
            }
        }
    }
}

/**
 * Brand-New Exclusive Form III Skill 2: "Celestial Starfall Judgment / Thiên Lôi Tinh Tú".
 * Forms I & II do NOT have this skill.
 * Multi-stage visual spectacle:
 * 1) Sky Zenith Celestial Goddess Astrolabe Gate & Starlight Rift opens high above.
 * 2) 9..15 angled Celestial Lightning Lances rain down in staggered waves across the launcher & cursor.
 * 3) Every strike blooms into a 3D perspective Lotus Portal, weaves a Constellation Chain-Lightning Web,
 *    and dissolves into drifting celestial golden-cyan starlight motes.
 */
@Composable
fun GoddessJudgmentSkillOverlay(
    progress: Float,
    fxToken: Int,
    originPx: Offset,
    powerLevel: Float = 1f
) {
    val cyan = Color(0xFF38F3FF)
    val gold = Color(0xFFFFDF73)
    val rose = Color(0xFFFF6EC7)
    val pale = Color(0xFFFFFBFF)

    val power = powerLevel.coerceIn(1f, 2f)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val tick = (p * 42f).toInt() + fxToken * 83
        val ox = originPx.x.coerceIn(28f, size.width - 28f)
        val oy = originPx.y.coerceIn(28f, size.height - 28f)

        val masterAlpha = when {
            p < 0.08f -> (p / 0.08f).coerceIn(0f, 1f)
            p > 0.84f -> (1f - (p - 0.84f) / 0.16f).coerceIn(0f, 1f)
            else -> 1f
        }

        val zenith = Offset(size.width * 0.5f, size.height * 0.12f)

        // 1. Astral Twilight Veil + Sky Zenith Celestial Astrolabe Gate
        val veilAlpha = sin(p * PI).toFloat() * (0.34f + (power - 1f) * 0.10f)
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF100328).copy(alpha = veilAlpha * 1.15f),
                    Color(0xFF1C083D).copy(alpha = veilAlpha * 0.72f),
                    Color.Transparent
                ),
                startY = 0f,
                endY = size.height * 0.78f
            )
        )

        val gateReveal = (p / 0.22f).coerceIn(0f, 1f)
        val gateFade = if (p > 0.62f) (1f - (p - 0.62f) / 0.34f).coerceIn(0f, 1f) else 1f
        val gateAlpha = masterAlpha * gateReveal * gateFade
        if (gateAlpha > 0.02f) {
            val gateR = (78.dp.toPx() + 62.dp.toPx() * (1f - (1f - gateReveal) * (1f - gateReveal))) * (0.95f + (power - 1f) * 0.20f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = gateAlpha * 0.45f),
                        gold.copy(alpha = gateAlpha * 0.34f),
                        cyan.copy(alpha = gateAlpha * 0.24f),
                        rose.copy(alpha = gateAlpha * 0.16f),
                        Color.Transparent
                    ),
                    center = zenith,
                    radius = gateR * 1.9f
                ),
                radius = gateR * 1.9f,
                center = zenith
            )
            // 3D Perspective Sky Astrolabe Ellipses
            drawOval(
                color = cyan.copy(alpha = gateAlpha * 0.82f),
                topLeft = Offset(zenith.x - gateR * 1.65f, zenith.y - gateR * 0.42f),
                size = Size(gateR * 3.30f, gateR * 0.84f),
                style = Stroke(width = 2.2.dp.toPx())
            )
            drawOval(
                color = gold.copy(alpha = gateAlpha * 0.86f),
                topLeft = Offset(zenith.x - gateR * 1.18f, zenith.y - gateR * 0.30f),
                size = Size(gateR * 2.36f, gateR * 0.60f),
                style = Stroke(width = 1.7.dp.toPx())
            )
            drawGoddessLotusCrest(
                center = zenith,
                radius = gateR * 0.86f,
                rotationDeg = p * 180f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = gateAlpha * 0.92f,
                strokePx = 1.65.dp.toPx()
            )
        }

        // 2. Cascading Celestial Starfall Lances (Center Cursor Mega-Lance + Desktop Sweep Lances)
        val lanceCount = if (power >= 1.45f) 13 else 9
        val impacts = mutableListOf<Offset>()

        for (i in 0 until lanceCount) {
            val isMainCursorLance = (i == 0)
            val targetPt = if (isMainCursorLance) {
                Offset(ox, oy)
            } else {
                val laneFrac = (i - 0.5f) / (lanceCount - 1).toFloat()
                val tx = size.width * (0.08f + 0.84f * laneFrac) + lightningJitter(fxToken + i * 37) * 28.dp.toPx()
                val ty = size.height * (0.28f + ((i * 37) % 5) * 0.14f)
                Offset(tx.coerceIn(36f, size.width - 36f), ty.coerceIn(60f, size.height - 46f))
            }
            impacts.add(targetPt)

            val launchStart = if (isMainCursorLance) 0.08f else 0.12f + ((i - 1) * 0.036f)
            val lanceDur = if (isMainCursorLance) 0.56f else 0.42f
            val localT = ((p - launchStart) / lanceDur).coerceIn(0f, 1f)
            if (localT <= 0f || localT >= 1f) continue

            val skyX = if (isMainCursorLance) ox else targetPt.x + (if (i % 2 == 0) -65.dp.toPx() else 65.dp.toPx())
            val skyOrigin = Offset(skyX.coerceIn(10f, size.width - 10f), -28f)
            val reach = (localT / 0.24f).coerceIn(0f, 1f)
            val easedReach = 1f - (1f - reach) * (1f - reach)
            val curTip = Offset(
                skyOrigin.x + (targetPt.x - skyOrigin.x) * easedReach,
                skyOrigin.y + (targetPt.y - skyOrigin.y) * easedReach
            )
            val beamAlpha = (sin(localT * PI).toFloat() * 1.15f).coerceIn(0f, 1f) * masterAlpha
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
                beamWidthPx = (if (isMainCursorLance) 6.6f else 4.0f).let { it * (0.95f + (power - 1f) * 0.24f) }.dp.toPx(),
                phase = p * 5.0f + i * 0.28f,
                alpha = beamAlpha,
                seed = tick * 29 + i * 71,
                drawMachRings = isMainCursorLance || i % 2 == 0
            )

            // Impact Explosion: Lotus Portal + 3D Ellipses + Starburst
            if (localT >= 0.22f) {
                val impT = ((localT - 0.22f) / 0.78f).coerceIn(0f, 1f)
                val easedImp = 1f - (1f - impT) * (1f - impT)
                val impAlpha = (1f - impT).coerceIn(0f, 1f) * masterAlpha
                val impScale = if (isMainCursorLance) 1.45f else 0.92f

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = impAlpha * 0.92f),
                            gold.copy(alpha = impAlpha * 0.56f),
                            lanceCol.copy(alpha = impAlpha * 0.34f),
                            Color.Transparent
                        ),
                        center = targetPt,
                        radius = 74.dp.toPx() * impScale
                    ),
                    radius = 74.dp.toPx() * impScale,
                    center = targetPt
                )

                val ovalRx = (12.dp.toPx() + 92.dp.toPx() * easedImp) * impScale
                val ovalRy = ovalRx * 0.34f
                drawOval(
                    color = lanceCol.copy(alpha = impAlpha * 0.94f),
                    topLeft = Offset(targetPt.x - ovalRx, targetPt.y - ovalRy),
                    size = Size(ovalRx * 2f, ovalRy * 2f),
                    style = Stroke(width = 2.6.dp.toPx() * (1f - impT * 0.5f))
                )
                drawOval(
                    color = gold.copy(alpha = impAlpha * 0.88f),
                    topLeft = Offset(targetPt.x - ovalRx * 0.68f, targetPt.y - ovalRy * 0.68f),
                    size = Size(ovalRx * 1.36f, ovalRy * 1.36f),
                    style = Stroke(width = 1.8.dp.toPx() * (1f - impT * 0.5f))
                )

                drawGoddessLotusCrest(
                    center = targetPt,
                    radius = (18.dp.toPx() + 50.dp.toPx() * easedImp) * impScale,
                    rotationDeg = impT * (if (i % 2 == 0) 210f else -210f),
                    primaryColor = lanceCol,
                    secondaryColor = lanceSecCol,
                    goldColor = gold,
                    alpha = impAlpha * 0.92f,
                    strokePx = 1.4.dp.toPx()
                )
            }
        }

        // 3. Constellation Chain-Lightning Web linking Starfall impact sites (p = 0.40..0.88)
        if (p in 0.40f..0.90f && impacts.size >= 3) {
            val webT = ((p - 0.40f) / 0.50f).coerceIn(0f, 1f)
            val webAlpha = sin(webT * PI).toFloat() * masterAlpha * 0.86f
            for (idx in 0 until impacts.size - 1) {
                val ptA = impacts[idx]
                val ptB = impacts[(idx + 1) % impacts.size]
                if (hypot((ptB.x - ptA.x).toDouble(), (ptB.y - ptA.y).toDouble()) < size.width * 0.72f) {
                    drawBranchedSkyBolt(
                        start = ptA,
                        end = ptB,
                        boltColor = if (idx % 2 == 0) cyan else rose,
                        coreColor = gold,
                        strokePx = 1.85.dp.toPx(),
                        jitterAmpPx = 14.dp.toPx(),
                        alpha = webAlpha,
                        seed = tick * 17 + idx * 43,
                        spawnForks = idx % 2 == 0
                    )
                }
            }
        }

        // 4. Gently Falling Starlight Embers & Celestial Feathers across Screen
        if (p > 0.20f) {
            val fallT = ((p - 0.20f) / 0.80f).coerceIn(0f, 1f)
            val fallAlpha = sin(fallT * PI).toFloat() * masterAlpha
            for (fIdx in 0 until 44) {
                val seed = fxToken * 73 + fIdx * 41
                val baseX = ((fIdx + 0.5f) / 44f) * size.width + lightningJitter(seed) * 28.dp.toPx()
                val startY = ((fIdx * 29) % 7) * (size.height * 0.12f)
                val fallDist = fallT * (145.dp.toPx() + (fIdx % 4) * 42.dp.toPx())
                val swayX = sin(fallT * 8f + fIdx * 1.1f) * 14.dp.toPx()
                val fx = (baseX + swayX).coerceIn(6f, size.width - 6f)
                val fy = (startY + fallDist).coerceIn(6f, size.height - 6f)
                val col = when (fIdx % 4) {
                    0 -> cyan
                    1 -> gold
                    2 -> rose
                    else -> pale
                }
                val r = (2.4f + (fIdx % 3) * 1.15f).dp.toPx() * (1f - fallT * 0.3f)
                drawFourPointStar(
                    center = Offset(fx, fy),
                    radius = r,
                    rotationDeg = fallT * 200f + fIdx * 27f,
                    color = col,
                    alpha = fallAlpha * 0.94f
                )
            }
        }
    }
}
