package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Terminal
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.model.PcAppType

@Composable
private fun ChristmasIconOrnamentOverlay(
    showDetails: Boolean,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        // Soft Snow-Drift Cap nestled along the upper edge
        val snowCap = Path().apply {
            moveTo(0f, h * 0.22f)
            quadraticTo(w * 0.16f, h * 0.04f, w * 0.36f, h * 0.13f)
            quadraticTo(w * 0.56f, h * 0.21f, w * 0.78f, h * 0.10f)
            quadraticTo(w * 0.91f, h * 0.04f, w, h * 0.17f)
            lineTo(w, 0f)
            lineTo(0f, 0f)
            close()
        }
        drawPath(
            snowCap,
            brush = Brush.verticalGradient(
                listOf(
                    Color.White.copy(alpha = 0.72f),
                    ChristmasColors.SnowTint.copy(alpha = 0.28f)
                ),
                startY = 0f,
                endY = h * 0.24f
            )
        )

        if (showDetails) {
            // Tiny Festive Holly Sprig at top-right corner
            drawHollySprig(
                center = Offset(w * 0.80f, h * 0.18f),
                scalePx = w * 0.16f,
                rotationDeg = 18f,
                alpha = 0.96f
            )
            // Delicate Star Gold twinkle at bottom-left
            drawChristmasStar(
                center = Offset(w * 0.20f, h * 0.80f),
                radius = w * 0.085f,
                rotationDeg = 12f,
                color = ChristmasColors.StarGold,
                alpha = 0.92f
            )
        }
    }
}

@Composable
fun PcAppIconBadge(
    appType: PcAppType,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val (icon, bgColors, tint) = when (appType) {
        PcAppType.THIS_PC -> Triple(
            Icons.Rounded.Computer,
            listOf(Color(0xFF0F766E), Color(0xFF0369A1)),
            ChristmasColors.SnowWhite
        )
        PcAppType.SETTINGS -> Triple(
            Icons.Rounded.Settings,
            listOf(Color(0xFFBE123C), Color(0xFF4C0519)),
            ChristmasColors.StarGold
        )
        PcAppType.PHOTOS -> Triple(
            Icons.Rounded.PhotoLibrary,
            listOf(Color(0xFF15803D), Color(0xFF0284C7)),
            ChristmasColors.SnowWhite
        )
        PcAppType.MEDIA_PLAYER -> Triple(
            Icons.Rounded.PlayCircle,
            listOf(Color(0xFFDC2626), Color(0xFF881337)),
            ChristmasColors.CandleGold
        )
        PcAppType.MUSIC_PLAYER -> Triple(
            Icons.Rounded.MusicNote,
            listOf(Color(0xFFD97706), Color(0xFF14532D)),
            ChristmasColors.SnowWhite
        )
        PcAppType.NOTEPAD -> Triple(
            Icons.Rounded.Description,
            listOf(Color(0xFF0284C7), Color(0xFF1E3A8A)),
            ChristmasColors.CandleGold
        )
        PcAppType.TERMINAL -> Triple(
            Icons.Rounded.Terminal,
            listOf(Color(0xFF082226), Color(0xFF134E4A)),
            ChristmasColors.FrostIce
        )
        PcAppType.CALCULATOR -> Triple(
            Icons.Rounded.Calculate,
            listOf(Color(0xFFB45309), Color(0xFF451A03)),
            ChristmasColors.StarGold
        )
        PcAppType.BROWSER -> Triple(
            Icons.Rounded.Language,
            listOf(Color.White, Color(0xFFE0F2FE)),
            Color(0xFF1A73E8)
        )
        PcAppType.PAINT -> Triple(
            Icons.Rounded.Brush,
            listOf(Color(0xFFE11D48), Color(0xFF15803D)),
            ChristmasColors.SnowWhite
        )
        PcAppType.TASK_MANAGER -> Triple(
            Icons.Rounded.Memory,
            listOf(Color(0xFF16A34A), Color(0xFF064E3B)),
            ChristmasColors.StarGold
        )
        PcAppType.RECYCLE_BIN -> Triple(
            Icons.Rounded.DeleteOutline,
            listOf(Color(0xFF1E3A3A), Color(0xFF0F172A)),
            ChristmasColors.FrostIce
        )
    }

    if (appType == PcAppType.BROWSER) {
        ChromeEmblemIcon(size = size, modifier = modifier)
        return
    }

    val shape = RoundedCornerShape(size * 0.25f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(Brush.linearGradient(bgColors))
            .border(
                width = 1.15.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ChristmasColors.SnowWhite.copy(alpha = 0.72f),
                        ChristmasColors.StarGold.copy(alpha = 0.65f),
                        ChristmasColors.SantaCrimson.copy(alpha = 0.55f)
                    )
                ),
                shape = shape
            )
    ) {
        Icon(
            imageVector = icon,
            contentDescription = appType.defaultTitle,
            tint = tint,
            modifier = Modifier
                .padding(top = size * 0.08f)
                .size(size * 0.56f)
        )
        ChristmasIconOrnamentOverlay(showDetails = size >= 24.dp)
    }
}

@Composable
fun ChromeEmblemIcon(size: Dp, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(size * 0.25f)
    Box(
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFFF8FAFC), Color(0xFFDCEEFB))
                )
            )
            .border(
                width = 1.15.dp,
                brush = Brush.linearGradient(
                    listOf(ChristmasColors.SnowWhite, ChristmasColors.StarGold.copy(alpha = 0.75f))
                ),
                shape = shape
            )
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(size * 0.13f)
        ) {
            val r = this.size.minDimension / 2f
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            drawArc(
                color = Color(0xFFEA4335),
                startAngle = -150f,
                sweepAngle = 120f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f)
            )
            drawArc(
                color = Color(0xFFFBBC05),
                startAngle = -30f,
                sweepAngle = 120f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f)
            )
            drawArc(
                color = Color(0xFF34A853),
                startAngle = 90f,
                sweepAngle = 120f,
                useCenter = true,
                topLeft = Offset(center.x - r, center.y - r),
                size = Size(r * 2f, r * 2f)
            )
            drawCircle(color = Color.White, radius = r * 0.48f, center = center)
            drawCircle(color = Color(0xFF1A73E8), radius = r * 0.36f, center = center)
        }
        ChristmasIconOrnamentOverlay(showDetails = size >= 24.dp)
    }
}

@Composable
fun AndroidAppIconImage(
    drawable: Drawable?,
    label: String,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val bitmap: ImageBitmap? = remember(drawable) {
        drawable?.let {
            runCatching { it.toBitmap(96, 96).asImageBitmap() }.getOrNull()
        }
    }
    val shape = RoundedCornerShape(size * 0.25f)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(shape)
            .background(
                Brush.linearGradient(
                    listOf(ChristmasColors.PineGreen, ChristmasColors.BerryDeep)
                )
            )
            .border(
                width = 1.15.dp,
                brush = Brush.linearGradient(
                    listOf(
                        ChristmasColors.SnowWhite.copy(alpha = 0.78f),
                        ChristmasColors.StarGold.copy(alpha = 0.70f),
                        ChristmasColors.SantaCrimson.copy(alpha = 0.65f)
                    )
                ),
                shape = shape
            )
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = label,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(1.5.dp)
                    .clip(RoundedCornerShape(size * 0.22f))
            )
        } else {
            Icon(
                imageVector = Icons.Rounded.Computer,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(size * 0.56f)
            )
        }
        ChristmasIconOrnamentOverlay(showDetails = size >= 24.dp)
    }
}

@Composable
fun FontaineWindowsLogo(size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val gap = this.size.width * 0.11f
        val pane = (this.size.width - gap) / 2f
        val r = CornerRadius(this.size.width * 0.12f, this.size.width * 0.12f)

        drawRoundRect(
            color = ChristmasColors.SantaCrimson,
            topLeft = Offset(0f, 0f),
            size = Size(pane, pane),
            cornerRadius = r
        )
        drawRoundRect(
            color = Color(0xFF16A34A),
            topLeft = Offset(pane + gap, 0f),
            size = Size(pane, pane),
            cornerRadius = r
        )
        drawRoundRect(
            color = ChristmasColors.FrostIce,
            topLeft = Offset(0f, pane + gap),
            size = Size(pane, pane),
            cornerRadius = r
        )
        drawRoundRect(
            color = ChristmasColors.StarGold,
            topLeft = Offset(pane + gap, pane + gap),
            size = Size(pane, pane),
            cornerRadius = r
        )
        // Snow-white frost highlight along top two panes
        drawRoundRect(
            color = Color.White.copy(alpha = 0.52f),
            topLeft = Offset(0f, 0f),
            size = Size(pane, pane * 0.28f),
            cornerRadius = r
        )
        drawRoundRect(
            color = Color.White.copy(alpha = 0.52f),
            topLeft = Offset(pane + gap, 0f),
            size = Size(pane, pane * 0.28f),
            cornerRadius = r
        )
        // Golden Christmas Star sparkle at center intersection
        drawChristmasStar(
            center = Offset(this.size.width * 0.5f, this.size.height * 0.5f),
            radius = this.size.minDimension * 0.18f,
            rotationDeg = 0f,
            color = ChristmasColors.StarGold,
            alpha = 0.96f
        )
    }
}
