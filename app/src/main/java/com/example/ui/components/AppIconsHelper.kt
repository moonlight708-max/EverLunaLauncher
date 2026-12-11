package com.example.ui.components

import android.graphics.drawable.Drawable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.example.model.PcAppType
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroEmerald
import com.example.ui.theme.OusiaIndigo
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold

@Composable
fun PcAppIconBadge(
    appType: PcAppType,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    val (icon, bgColors, tint) = when (appType) {
        PcAppType.THIS_PC -> Triple(
            Icons.Rounded.Computer,
            listOf(Color(0xFF0EA5E9), Color(0xFF1D4ED8)),
            Color(0xFFF0F9FF)
        )
        PcAppType.SETTINGS -> Triple(
            Icons.Rounded.Settings,
            listOf(Color(0xFF334155), Color(0xFF0F172A)),
            HydroCyan
        )
        PcAppType.PHOTOS -> Triple(
            Icons.Rounded.PhotoLibrary,
            listOf(Color(0xFF06B6D4), Color(0xFF3B82F6)),
            Color.White
        )
        PcAppType.MEDIA_PLAYER -> Triple(
            Icons.Rounded.PlayCircle,
            listOf(Color(0xFF6366F1), Color(0xFF0EA5E9)),
            Color.White
        )
        PcAppType.MUSIC_PLAYER -> Triple(
            Icons.Rounded.MusicNote,
            listOf(Color(0xFF0EA5E9), Color(0xFF8B5CF6)),
            Color(0xFFF0F9FF)
        )
        PcAppType.NOTEPAD -> Triple(
            Icons.Rounded.Description,
            listOf(Color(0xFF0284C7), Color(0xFF0369A1)),
            PneumaIce
        )
        PcAppType.TERMINAL -> Triple(
            Icons.Rounded.Terminal,
            listOf(Color(0xFF0F172A), Color(0xFF1E293B)),
            HydroCyan
        )
        PcAppType.CALCULATOR -> Triple(
            Icons.Rounded.Calculate,
            listOf(Color(0xFF1E3A8A), Color(0xFF0F172A)),
            RoyalGold
        )
        PcAppType.BROWSER -> Triple(
            Icons.Rounded.Language,
            listOf(Color.White, Color(0xFFF1F5F9)),
            Color(0xFF1A73E8)
        )
        PcAppType.PAINT -> Triple(
            Icons.Rounded.Brush,
            listOf(Color(0xFFEC4899), Color(0xFF06B6D4)),
            Color.White
        )
        PcAppType.TASK_MANAGER -> Triple(
            Icons.Rounded.Memory,
            listOf(Color(0xFF059669), Color(0xFF0F766E)),
            Color(0xFFECFDF5)
        )
        PcAppType.RECYCLE_BIN -> Triple(
            Icons.Rounded.DeleteOutline,
            listOf(Color(0xFF1E293B), Color(0xFF334155)),
            PneumaIce
        )
    }

    if (appType == PcAppType.BROWSER) {
        ChromeEmblemIcon(size = size, modifier = modifier)
        return
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.24f))
            .background(Brush.linearGradient(bgColors))
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.22f),
                shape = RoundedCornerShape(size * 0.24f)
            )
            .padding(size * 0.18f)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = appType.defaultTitle,
            tint = tint,
            modifier = Modifier.size(size * 0.64f)
        )
    }
}

@Composable
fun ChromeEmblemIcon(size: Dp, modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.24f))
            .background(Color.White)
            .padding(size * 0.1f)
    ) {
        val r = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        // Red top arc
        drawArc(
            color = Color(0xFFEA4335),
            startAngle = -150f,
            sweepAngle = 120f,
            useCenter = true,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f)
        )
        // Yellow right/bottom arc
        drawArc(
            color = Color(0xFFFBBC05),
            startAngle = -30f,
            sweepAngle = 120f,
            useCenter = true,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f)
        )
        // Green left arc
        drawArc(
            color = Color(0xFF34A853),
            startAngle = 90f,
            sweepAngle = 120f,
            useCenter = true,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f)
        )
        // White ring
        drawCircle(color = Color.White, radius = r * 0.48f, center = center)
        // Blue center core
        drawCircle(color = Color(0xFF1A73E8), radius = r * 0.36f, center = center)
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
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = label,
            contentScale = ContentScale.Crop,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f))
        )
    } else {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .size(size)
                .clip(RoundedCornerShape(size * 0.24f))
                .background(Brush.linearGradient(listOf(OusiaIndigo, HydroEmerald)))
        ) {
            Icon(
                imageVector = Icons.Rounded.Computer,
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(size * 0.6f)
            )
        }
    }
}

@Composable
fun FontaineWindowsLogo(size: Dp = 24.dp, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier.size(size)) {
        val gap = this.size.width * 0.1f
        val pane = (this.size.width - gap) / 2f
        val r = CornerRadius(this.size.width * 0.08f, this.size.width * 0.08f)

        drawRoundRect(
            color = Color(0xFF7DD3FC),
            topLeft = Offset(0f, 0f),
            size = Size(pane, pane),
            cornerRadius = r
        )
        drawRoundRect(
            color = Color(0xFF38BDF8),
            topLeft = Offset(pane + gap, 0f),
            size = Size(pane, pane),
            cornerRadius = r
        )
        drawRoundRect(
            color = Color(0xFF38BDF8),
            topLeft = Offset(0f, pane + gap),
            size = Size(pane, pane),
            cornerRadius = r
        )
        drawRoundRect(
            color = Color(0xFF0284C7),
            topLeft = Offset(pane + gap, pane + gap),
            size = Size(pane, pane),
            cornerRadius = r
        )
    }
}
