package com.example.ui.components

import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import coil.compose.rememberAsyncImagePainter
import com.example.model.WallpaperTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FurinaWallpaper(
    theme: WallpaperTheme,
    customWallpaperUri: String?,
    customVideoWallpaperUri: String? = null,
    muteVideoWallpaper: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (theme == WallpaperTheme.CUSTOM_VIDEO && !customVideoWallpaperUri.isNullOrBlank()) {
        Box(modifier = modifier.fillMaxSize()) {
            VideoLiveWallpaper(
                videoUri = customVideoWallpaperUri,
                muted = muteVideoWallpaper,
                modifier = Modifier.fillMaxSize()
            )
            ChristmasSnowfallOverlay(densityMultiplier = 0.85f)
        }
        return
    }

    if (theme == WallpaperTheme.CUSTOM_IMAGE && !customWallpaperUri.isNullOrBlank()) {
        Box(modifier = modifier.fillMaxSize().background(ChristmasColors.WinterMidnight)) {
            Image(
                painter = rememberAsyncImagePainter(model = customWallpaperUri),
                contentDescription = "Custom desktop wallpaper",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x22040B12),
                                Color(0x44040B12)
                            )
                        )
                    )
            )
            ChristmasSnowfallOverlay(densityMultiplier = 0.85f)
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "christmas_winter_bg")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "xmas_phase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.86f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "xmas_pulse"
    )

    // [0]=skyTop, [1]=skyMid, [2]=skyHorizonGlow, [3]=auroraAccent, [4]=hillBack, [5]=hillFront
    val palette = when (theme) {
        WallpaperTheme.OPERA_EPICLESE, WallpaperTheme.CUSTOM_VIDEO -> listOf(
            Color(0xFF041018), // Deep Silent Night
            Color(0xFF0A242B), // Evergreen Twilight
            Color(0xFF133E3E), // Frost Horizon
            Color(0xFF34D399), // Pine Aurora
            Color(0xFF092222), // Distant Pine Ridge
            Color(0xFF061618)  // Foreground Snow-Pine Silhouette
        )
        WallpaperTheme.PNEUMA_AZURE -> listOf(
            Color(0xFF051329),
            Color(0xFF0C2A4D),
            Color(0xFF1A4B78),
            Color(0xFF7DD3FC),
            Color(0xFF0B223C),
            Color(0xFF071629)
        )
        WallpaperTheme.OUSIA_ABYSS -> listOf(
            Color(0xFF150610),
            Color(0xFF2B0A1A),
            Color(0xFF4C1124),
            Color(0xFFF43F5E),
            Color(0xFF1C0C14),
            Color(0xFF10070B)
        )
        WallpaperTheme.SALON_SOLITAIRE, WallpaperTheme.CUSTOM_IMAGE -> listOf(
            Color(0xFF04131A),
            Color(0xFF0C2C33),
            Color(0xFF164A47),
            Color(0xFF5EEAD4),
            Color(0xFF092425),
            Color(0xFF05171A)
        )
    }

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val moonCenter = Offset(w * 0.74f, h * 0.24f)

            // 1. Starlit Christmas Night Sky Gradient
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(palette[0], palette[1], palette[2]),
                    startY = 0f,
                    endY = h * 0.85f
                )
            )

            // 2. Soft Northern Aurora Veil
            for (band in 0..1) {
                val auroraPath = Path()
                val baseY = h * (0.20f + band * 0.11f)
                auroraPath.moveTo(0f, baseY)
                val steps = 28
                for (i in 0..steps) {
                    val f = i.toFloat() / steps
                    val wave = sin(f * 2.2 * PI + phase * 2 * PI + band * 1.5).toFloat() * h * 0.055f
                    auroraPath.lineTo(w * f, baseY + wave)
                }
                drawPath(
                    path = auroraPath,
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            palette[3].copy(alpha = 0.16f - band * 0.04f),
                            ChristmasColors.StarGold.copy(alpha = 0.10f),
                            palette[3].copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    ),
                    style = Stroke(width = (34f - band * 10f) * density, cap = StrokeCap.Round)
                )
            }

            // 3. Twinkling Night Stars
            for (s in 0 until 42) {
                val sx = (xmasDet(s * 37 + 5) * 0.5f + 0.5f) * w
                val sy = (xmasDet(s * 53 + 9) * 0.5f + 0.5f) * (h * 0.62f)
                val twinkle = 0.35f + 0.65f * sin(phase * 2 * PI * (1 + (s % 3)) + s * 1.3f).toFloat().let { it * it }
                if (s % 6 == 0) {
                    drawChristmasStar(
                        center = Offset(sx, sy),
                        radius = (3.0f + (s % 3) * 0.9f) * density,
                        rotationDeg = s * 12f,
                        color = if (s % 12 == 0) ChristmasColors.StarGold else ChristmasColors.SnowTint,
                        alpha = 0.72f * twinkle
                    )
                } else {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.55f * twinkle),
                        radius = (1.1f + (s % 2) * 0.6f) * density,
                        center = Offset(sx, sy)
                    )
                }
            }

            // 4. Glowing Winter Full Moon & Bethlehem Star Halo
            val moonR = minOf(w, h) * 0.095f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ChristmasColors.CandleGold.copy(alpha = 0.36f * pulse),
                        ChristmasColors.FrostIce.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = moonCenter,
                    radius = moonR * 3.8f
                ),
                radius = moonR * 3.8f,
                center = moonCenter
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFFEF2), Color(0xFFFDE68A), Color(0xFFE2E8F0)),
                    center = Offset(moonCenter.x - moonR * 0.25f, moonCenter.y - moonR * 0.25f),
                    radius = moonR * 1.25f
                ),
                radius = moonR,
                center = moonCenter
            )

            // 4b. Distant Santa Sleigh gliding gracefully across the aurora & moonlit sky
            val sleighX = w * ((phase * 1.3f) % 1.25f - 0.12f)
            val sleighY = h * 0.22f - sin(phase * 2f * PI).toFloat() * h * 0.045f
            for (d in 1..6) {
                drawChristmasStar(
                    center = Offset(sleighX - d * 14.dp.toPx(), sleighY + d * 2.dp.toPx()),
                    radius = (2.6f - d * 0.28f).dp.toPx().coerceAtLeast(0.8f),
                    rotationDeg = phase * 360f + d * 25f,
                    color = ChristmasColors.StarGold,
                    alpha = (0.72f - d * 0.10f).coerceAtLeast(0.05f)
                )
            }
            drawSleighSilhouette(
                center = Offset(sleighX, sleighY),
                scalePx = 11.dp.toPx(),
                tiltDeg = -8f,
                color = ChristmasColors.SantaCrimson.copy(alpha = 0.85f),
                alpha = 0.78f
            )

            // 5. Distant Snowy Hills
            val backHill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.72f)
                quadraticTo(w * 0.28f, h * 0.60f, w * 0.54f, h * 0.70f)
                quadraticTo(w * 0.80f, h * 0.78f, w, h * 0.64f)
                lineTo(w, h)
                close()
            }
            drawPath(backHill, color = palette[4])

            // Snow rim on distant hill
            val backSnowRim = Path().apply {
                moveTo(0f, h * 0.72f)
                quadraticTo(w * 0.28f, h * 0.60f, w * 0.54f, h * 0.70f)
                quadraticTo(w * 0.80f, h * 0.78f, w, h * 0.64f)
            }
            drawPath(
                backSnowRim,
                color = ChristmasColors.SnowTint.copy(alpha = 0.34f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )

            // 6. Silhouetted Snow-Dusted Pine Tree Forest across Horizon
            val treeCount = 15
            for (tIdx in 0 until treeCount) {
                val tx = (tIdx + 0.35f) / treeCount * w
                val baseTreeY = h * (0.76f + (tIdx % 3) * 0.025f)
                val treeH = h * (0.14f + (tIdx % 4) * 0.032f)
                val treeW = treeH * 0.54f
                val treePath = Path().apply {
                    moveTo(tx, baseTreeY - treeH)
                    lineTo(tx + treeW * 0.5f, baseTreeY)
                    lineTo(tx - treeW * 0.5f, baseTreeY)
                    close()
                }
                drawPath(treePath, color = palette[5])
                // Snow cap on tree tip
                val capPath = Path().apply {
                    moveTo(tx, baseTreeY - treeH)
                    lineTo(tx + treeW * 0.22f, baseTreeY - treeH * 0.62f)
                    lineTo(tx, baseTreeY - treeH * 0.68f)
                    lineTo(tx - treeW * 0.22f, baseTreeY - treeH * 0.62f)
                    close()
                }
                drawPath(capPath, color = ChristmasColors.SnowWhite.copy(alpha = 0.42f))
            }

            // 7. Foreground Hero Decorated Christmas Tree on Right-Center Skyline
            val heroX = w * 0.62f
            val heroBaseY = h * 0.86f
            val heroH = h * 0.42f
            val heroW = heroH * 0.58f

            // Warm hearth glow beneath the tree
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        ChristmasColors.StarGold.copy(alpha = 0.24f * pulse),
                        ChristmasColors.SantaCrimson.copy(alpha = 0.12f),
                        Color.Transparent
                    ),
                    center = Offset(heroX, heroBaseY - heroH * 0.36f),
                    radius = heroH * 0.85f
                ),
                radius = heroH * 0.85f,
                center = Offset(heroX, heroBaseY - heroH * 0.36f)
            )

            // Layered evergreen tiers
            for (tier in 0..2) {
                val topY = heroBaseY - heroH * (1.0f - tier * 0.22f)
                val botY = heroBaseY - heroH * (0.50f - tier * 0.25f)
                val tierW = heroW * (0.48f + tier * 0.26f)
                val tierPath = Path().apply {
                    moveTo(heroX, topY)
                    lineTo(heroX + tierW * 0.5f, botY)
                    quadraticTo(heroX, botY + 10.dp.toPx(), heroX - tierW * 0.5f, botY)
                    close()
                }
                drawPath(
                    tierPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFF14533D), Color(0xFF0A2E23)),
                        startY = topY,
                        endY = botY
                    )
                )
            }

            // Twinkling Christmas ornaments & fairy lights on the Hero Tree
            val ornamentOffsets = listOf(
                0.0f to 0.78f,
                -0.14f to 0.68f, 0.12f to 0.65f,
                -0.22f to 0.52f, 0.03f to 0.49f, 0.23f to 0.54f,
                -0.30f to 0.36f, -0.08f to 0.33f, 0.14f to 0.37f, 0.31f to 0.35f,
                -0.36f to 0.18f, -0.15f to 0.15f, 0.08f to 0.19f, 0.28f to 0.16f
            )
            ornamentOffsets.forEachIndexed { idx, (oxFrac, oyFrac) ->
                val ox = heroX + oxFrac * heroW
                val oy = heroBaseY - oyFrac * heroH
                val blink = 0.55f + 0.45f * sin(phase * 2 * PI * 3 + idx * 1.1).toFloat()
                val bulbCol = when (idx % 4) {
                    0 -> ChristmasColors.StarGold
                    1 -> ChristmasColors.SantaCrimson
                    2 -> ChristmasColors.FrostIce
                    else -> Color(0xFF4ADE80)
                }
                drawCircle(
                    color = bulbCol.copy(alpha = 0.36f * blink),
                    radius = 7.5.dp.toPx(),
                    center = Offset(ox, oy)
                )
                drawCircle(
                    color = bulbCol.copy(alpha = 0.96f * blink),
                    radius = 2.8.dp.toPx(),
                    center = Offset(ox, oy)
                )
            }

            // Shining Christmas Star Topper on Hero Tree
            val topperCenter = Offset(heroX, heroBaseY - heroH - 4.dp.toPx())
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ChristmasColors.StarGold.copy(alpha = 0.65f * pulse), Color.Transparent),
                    center = topperCenter,
                    radius = 24.dp.toPx()
                ),
                radius = 24.dp.toPx(),
                center = topperCenter
            )
            drawChristmasStar(
                center = topperCenter,
                radius = 9.5.dp.toPx(),
                rotationDeg = sin(phase * 2 * PI).toFloat() * 8f,
                color = ChristmasColors.StarGold,
                alpha = 0.98f
            )

            // 7b. Cozy Warm-Lit Snowy Winter Cabin on Left Hillside
            val cabX = w * 0.24f
            val cabY = h * 0.78f
            val cabW = 46.dp.toPx()
            val cabH = 28.dp.toPx()
            // Chimney & warm drifting winter smoke puffs
            drawRect(
                color = Color(0xFF3F1D2B),
                topLeft = Offset(cabX + cabW * 0.20f, cabY - cabH - 12.dp.toPx()),
                size = Size(8.dp.toPx(), 14.dp.toPx())
            )
            for (sm in 0..3) {
                val smPhase = (phase * 4f + sm * 0.25f) % 1f
                drawCircle(
                    color = ChristmasColors.SnowTint.copy(alpha = (1f - smPhase) * 0.28f),
                    radius = (3.5f + smPhase * 5.5f).dp.toPx(),
                    center = Offset(
                        cabX + cabW * 0.24f + sin(smPhase * 4f) * 6.dp.toPx() + smPhase * 8.dp.toPx(),
                        cabY - cabH - 14.dp.toPx() - smPhase * 26.dp.toPx()
                    )
                )
            }
            drawRect(
                color = Color(0xFF2B171D),
                topLeft = Offset(cabX - cabW * 0.5f, cabY - cabH),
                size = Size(cabW, cabH)
            )
            // Snowy gable roof
            val roof = Path().apply {
                moveTo(cabX - cabW * 0.62f, cabY - cabH + 2.dp.toPx())
                lineTo(cabX, cabY - cabH - 18.dp.toPx())
                lineTo(cabX + cabW * 0.62f, cabY - cabH + 2.dp.toPx())
                close()
            }
            drawPath(roof, color = Color(0xFF4C0818))
            drawPath(
                Path().apply {
                    moveTo(cabX - cabW * 0.64f, cabY - cabH + 2.dp.toPx())
                    lineTo(cabX, cabY - cabH - 19.dp.toPx())
                    lineTo(cabX + cabW * 0.64f, cabY - cabH + 2.dp.toPx())
                },
                color = ChristmasColors.SnowWhite.copy(alpha = 0.85f),
                style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Warm glowing cabin windows
            drawRect(
                color = ChristmasColors.StarGold.copy(alpha = 0.88f * pulse.coerceAtMost(1f)),
                topLeft = Offset(cabX - cabW * 0.30f, cabY - cabH * 0.66f),
                size = Size(10.dp.toPx(), 10.dp.toPx())
            )
            drawRect(
                color = ChristmasColors.CandleGold.copy(alpha = 0.90f),
                topLeft = Offset(cabX + cabW * 0.08f, cabY - cabH * 0.66f),
                size = Size(10.dp.toPx(), 10.dp.toPx())
            )

            // 7c. Wrapped Christmas Gift Boxes & Cheerful Snowman near Hero Tree
            val gift1X = heroX - heroW * 0.34f
            val giftY = heroBaseY - 12.dp.toPx()
            drawRect(color = ChristmasColors.SantaCrimson, topLeft = Offset(gift1X, giftY), size = Size(16.dp.toPx(), 13.dp.toPx()))
            drawRect(color = ChristmasColors.StarGold, topLeft = Offset(gift1X + 6.5.dp.toPx(), giftY), size = Size(3.dp.toPx(), 13.dp.toPx()))
            drawRect(color = ChristmasColors.StarGold, topLeft = Offset(gift1X, giftY + 5.dp.toPx()), size = Size(16.dp.toPx(), 3.dp.toPx()))

            val gift2X = heroX + heroW * 0.14f
            drawRect(color = ChristmasColors.PineGreen, topLeft = Offset(gift2X, giftY - 2.dp.toPx()), size = Size(18.dp.toPx(), 15.dp.toPx()))
            drawRect(color = ChristmasColors.SnowWhite, topLeft = Offset(gift2X + 7.5.dp.toPx(), giftY - 2.dp.toPx()), size = Size(3.dp.toPx(), 15.dp.toPx()))
            drawRect(color = ChristmasColors.SantaCrimson, topLeft = Offset(gift2X, giftY + 4.dp.toPx()), size = Size(18.dp.toPx(), 3.dp.toPx()))

            // Cute Snowman beside the Christmas tree
            val smX = heroX + heroW * 0.44f
            val smBaseY = heroBaseY + 2.dp.toPx()
            drawCircle(color = ChristmasColors.SnowTint, radius = 12.dp.toPx(), center = Offset(smX, smBaseY - 11.dp.toPx()))
            drawCircle(color = ChristmasColors.SnowWhite, radius = 8.5.dp.toPx(), center = Offset(smX, smBaseY - 27.dp.toPx()))
            drawCircle(color = ChristmasColors.SnowWhite, radius = 6.2.dp.toPx(), center = Offset(smX, smBaseY - 39.dp.toPx()))
            // Red festive scarf + hat
            drawLine(
                color = ChristmasColors.SantaCrimson,
                start = Offset(smX - 6.dp.toPx(), smBaseY - 33.dp.toPx()),
                end = Offset(smX + 7.dp.toPx(), smBaseY - 33.dp.toPx()),
                strokeWidth = 3.2.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawLine(
                color = ChristmasColors.SantaCrimson,
                start = Offset(smX + 4.dp.toPx(), smBaseY - 33.dp.toPx()),
                end = Offset(smX + 8.dp.toPx(), smBaseY - 24.dp.toPx()),
                strokeWidth = 2.6.dp.toPx(),
                cap = StrokeCap.Round
            )
            drawRect(color = Color(0xFF1E293B), topLeft = Offset(smX - 5.dp.toPx(), smBaseY - 52.dp.toPx()), size = Size(10.dp.toPx(), 8.dp.toPx()))
            drawLine(color = Color(0xFF1E293B), start = Offset(smX - 7.5.dp.toPx(), smBaseY - 44.dp.toPx()), end = Offset(smX + 7.5.dp.toPx(), smBaseY - 44.dp.toPx()), strokeWidth = 2.2.dp.toPx(), cap = StrokeCap.Round)

            // 8. Soft Foreground Snowbank
            val frontSnow = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.85f)
                quadraticTo(w * 0.32f, h * 0.78f, w * 0.62f, h * 0.84f)
                quadraticTo(w * 0.86f, h * 0.89f, w, h * 0.82f)
                lineTo(w, h)
                close()
            }
            drawPath(
                frontSnow,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFF1A3A47), Color(0xFF0A1D26)),
                    startY = h * 0.78f,
                    endY = h
                )
            )
            drawPath(
                Path().apply {
                    moveTo(0f, h * 0.85f)
                    quadraticTo(w * 0.32f, h * 0.78f, w * 0.62f, h * 0.84f)
                    quadraticTo(w * 0.86f, h * 0.89f, w, h * 0.82f)
                },
                color = ChristmasColors.SnowWhite.copy(alpha = 0.36f),
                style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round)
            )

            // 9. Delicate Festive Fairy-Light Garland & Shimmering Icicles Draped Across Top Corners
            val garlandDroop = 16.dp.toPx()
            val garlandPath = Path().apply {
                moveTo(0f, 4.dp.toPx())
                quadraticTo(w * 0.25f, garlandDroop * 1.4f, w * 0.5f, 5.dp.toPx())
                quadraticTo(w * 0.75f, garlandDroop * 1.4f, w, 4.dp.toPx())
            }
            drawPath(
                garlandPath,
                color = Color(0xFF14532D).copy(alpha = 0.80f),
                style = Stroke(width = 2.2.dp.toPx(), cap = StrokeCap.Round)
            )
            val bulbCount = 24
            for (b in 1 until bulbCount) {
                val u = b.toFloat() / bulbCount.toFloat()
                val bx = w * u
                val localU = (u * 2f) % 1f
                val by = 4.dp.toPx() + 4f * localU * (1f - localU) * (garlandDroop * 1.05f)
                val blink = 0.58f + 0.42f * sin(phase * 2 * PI * 4 + b * 0.9).toFloat()
                val bCol = when (b % 4) {
                    0 -> ChristmasColors.StarGold
                    1 -> ChristmasColors.SantaCrimson
                    2 -> ChristmasColors.FrostIce
                    else -> ChristmasColors.HollyLeaf
                }
                // Tiny shimmering crystal icicle between lights
                if (b % 2 == 1) {
                    val icicleLen = (7f + (b % 3) * 3f).dp.toPx()
                    drawLine(
                        brush = Brush.verticalGradient(
                            listOf(ChristmasColors.SnowWhite.copy(alpha = 0.55f), ChristmasColors.FrostIce.copy(alpha = 0.15f)),
                            startY = by,
                            endY = by + icicleLen
                        ),
                        start = Offset(bx - 12.dp.toPx(), by),
                        end = Offset(bx - 12.dp.toPx(), by + icicleLen),
                        strokeWidth = 1.6.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }
                drawCircle(
                    color = bCol.copy(alpha = 0.30f * blink),
                    radius = 7.dp.toPx(),
                    center = Offset(bx, by + 2.dp.toPx())
                )
                drawCircle(
                    color = bCol.copy(alpha = 0.92f * blink),
                    radius = 2.4.dp.toPx(),
                    center = Offset(bx, by + 2.dp.toPx())
                )
            }
        }

        // Continuous Animated Falling Snowflakes
        ChristmasSnowfallOverlay(densityMultiplier = 1f)
    }
}

@Composable
private fun VideoLiveWallpaper(
    videoUri: String,
    muted: Boolean,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mediaPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
    var activeSurface by remember { mutableStateOf<Surface?>(null) }
    var textureViewRef by remember { mutableStateOf<TextureView?>(null) }
    var videoWidth by remember { mutableStateOf(0) }
    var videoHeight by remember { mutableStateOf(0) }

    fun applyCenterCrop(view: TextureView?, vw: Int, vh: Int) {
        if (view == null || vw <= 0 || vh <= 0) return
        val viewW = view.width.toFloat()
        val viewH = view.height.toFloat()
        if (viewW <= 0f || viewH <= 0f) return

        val scaleX: Float
        val scaleY: Float
        val videoRatio = vw.toFloat() / vh.toFloat()
        val viewRatio = viewW / viewH
        if (videoRatio > viewRatio) {
            scaleX = videoRatio / viewRatio
            scaleY = 1f
        } else {
            scaleX = 1f
            scaleY = viewRatio / videoRatio
        }
        val matrix = Matrix()
        matrix.setScale(scaleX, scaleY, viewW / 2f, viewH / 2f)
        view.setTransform(matrix)
    }

    LaunchedEffect(muted, mediaPlayer) {
        val vol = if (muted) 0f else 0.7f
        runCatching { mediaPlayer?.setVolume(vol, vol) }
    }

    LaunchedEffect(videoUri, activeSurface) {
        val surface = activeSurface ?: return@LaunchedEffect
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null

        val mp = MediaPlayer()
        runCatching {
            mp.setDataSource(context, Uri.parse(videoUri))
            mp.setSurface(surface)
            mp.isLooping = true
            val vol = if (muted) 0f else 0.7f
            mp.setVolume(vol, vol)
            mp.setOnVideoSizeChangedListener { _, w, h ->
                videoWidth = w
                videoHeight = h
                applyCenterCrop(textureViewRef, w, h)
            }
            mp.setOnPreparedListener { prepared ->
                videoWidth = prepared.videoWidth
                videoHeight = prepared.videoHeight
                applyCenterCrop(textureViewRef, videoWidth, videoHeight)
                prepared.start()
            }
            mp.prepareAsync()
            mediaPlayer = mp
        }.onFailure {
            runCatching { mp.release() }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> runCatching {
                    if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
                }
                Lifecycle.Event.ON_RESUME -> runCatching {
                    mediaPlayer?.start()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            runCatching { mediaPlayer?.release() }
            mediaPlayer = null
            runCatching { activeSurface?.release() }
            activeSurface = null
        }
    }

    Box(modifier = modifier.fillMaxSize().background(ChristmasColors.WinterMidnight)) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).apply {
                    surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                        override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) {
                            activeSurface = Surface(st)
                            applyCenterCrop(this@apply, videoWidth, videoHeight)
                        }

                        override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {
                            applyCenterCrop(this@apply, videoWidth, videoHeight)
                        }

                        override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                            runCatching { mediaPlayer?.release() }
                            mediaPlayer = null
                            runCatching { activeSurface?.release() }
                            activeSurface = null
                            return true
                        }

                        override fun onSurfaceTextureUpdated(st: SurfaceTexture) = Unit
                    }
                }
            },
            update = { tv ->
                textureViewRef = tv
                applyCenterCrop(tv, videoWidth, videoHeight)
            },
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x28040B12),
                            Color(0x18040B12),
                            Color(0x44040B12)
                        )
                    )
                )
        )
    }
}
