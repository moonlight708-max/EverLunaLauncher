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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
        VideoLiveWallpaper(
            videoUri = customVideoWallpaperUri,
            muted = muteVideoWallpaper,
            modifier = modifier
        )
        return
    }

    if (theme == WallpaperTheme.CUSTOM_IMAGE && !customWallpaperUri.isNullOrBlank()) {
        Box(modifier = modifier.fillMaxSize().background(Color(0xFF040B1A))) {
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
                                Color(0x22040B1A),
                                Color(0x44040B1A)
                            )
                        )
                    )
            )
        }
        return
    }

    val infiniteTransition = rememberInfiniteTransition(label = "furina_hydro_bg")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "hydro_phase"
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hydro_pulse"
    )

    val palette = when (theme) {
        WallpaperTheme.OPERA_EPICLESE, WallpaperTheme.CUSTOM_VIDEO -> listOf(
            Color(0xFF030816),
            Color(0xFF091B3D),
            Color(0xFF0E3A6B),
            Color(0xFF18C8FF),
            Color(0xFFFACC15)
        )
        WallpaperTheme.PNEUMA_AZURE -> listOf(
            Color(0xFF051830),
            Color(0xFF0B3A6A),
            Color(0xFF166CA3),
            Color(0xFF7DD3FC),
            Color(0xFFFDE68A)
        )
        WallpaperTheme.OUSIA_ABYSS -> listOf(
            Color(0xFF050618),
            Color(0xFF141845),
            Color(0xFF282B78),
            Color(0xFF38BDF8),
            Color(0xFFA78BFA)
        )
        WallpaperTheme.SALON_SOLITAIRE, WallpaperTheme.CUSTOM_IMAGE -> listOf(
            Color(0xFF040D22),
            Color(0xFF0D234D),
            Color(0xFF16427C),
            Color(0xFF22D3EE),
            Color(0xFFFBBF24)
        )
    }

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val cx = w * 0.52f
        val cy = h * 0.46f

        // Base deep ocean gradient
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(palette[2], palette[1], palette[0]),
                center = Offset(cx, cy),
                radius = maxOf(w, h) * 0.9f
            )
        )

        // Bioluminescent Hydro aura glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    palette[3].copy(alpha = 0.24f),
                    palette[3].copy(alpha = 0.06f),
                    Color.Transparent
                ),
                center = Offset(cx, cy),
                radius = minOf(w, h) * 0.56f * pulse
            ),
            radius = minOf(w, h) * 0.56f * pulse,
            center = Offset(cx, cy)
        )

        // Flowing Hydro silk ribbons
        for (layer in 0..2) {
            val ribbonPath = Path()
            val yBase = h * (0.34f + layer * 0.16f)
            ribbonPath.moveTo(0f, yBase)
            val steps = 28
            for (i in 0..steps) {
                val t = i.toFloat() / steps
                val x = w * t
                val wave = sin(t * 2f * PI + phase * 2f * PI + layer * 1.4f).toFloat() * (h * 0.08f)
                ribbonPath.lineTo(x, yBase + wave)
            }
            drawPath(
                path = ribbonPath,
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        palette[3].copy(alpha = 0.22f - layer * 0.05f),
                        palette[4].copy(alpha = 0.14f),
                        Color.Transparent
                    )
                ),
                style = Stroke(width = (3.5f - layer * 0.7f) * density)
            )
        }

        // Fontaine Rose-Window / Hydro Archon Clockwork Emblem in center
        val emblemRadius = minOf(w, h) * 0.24f
        rotate(degrees = phase * 360f * 0.25f, pivot = Offset(cx, cy)) {
            drawCircle(
                color = palette[3].copy(alpha = 0.22f),
                radius = emblemRadius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.6f * density)
            )
            drawCircle(
                color = palette[4].copy(alpha = 0.26f),
                radius = emblemRadius * 0.76f,
                center = Offset(cx, cy),
                style = Stroke(width = 1.2f * density)
            )
            // 8-point Fontaine compass star
            for (k in 0 until 8) {
                val angle = (k * 45.0) * PI / 180.0
                val innerR = emblemRadius * 0.36f
                val outerR = emblemRadius * (if (k % 2 == 0) 1.06f else 0.84f)
                drawLine(
                    color = (if (k % 2 == 0) palette[4] else palette[3]).copy(alpha = 0.28f),
                    start = Offset(
                        cx + (cos(angle) * innerR).toFloat(),
                        cy + (sin(angle) * innerR).toFloat()
                    ),
                    end = Offset(
                        cx + (cos(angle) * outerR).toFloat(),
                        cy + (sin(angle) * outerR).toFloat()
                    ),
                    strokeWidth = (if (k % 2 == 0) 2f else 1.2f) * density
                )
            }
        }

        // Central luminous Hydro droplet diamond
        val dropR = emblemRadius * 0.24f
        val dropPath = Path().apply {
            moveTo(cx, cy - dropR * 1.35f)
            lineTo(cx + dropR * 0.85f, cy + dropR * 0.15f)
            lineTo(cx, cy + dropR * 1.15f)
            lineTo(cx - dropR * 0.85f, cy + dropR * 0.15f)
            close()
        }
        drawPath(
            path = dropPath,
            brush = Brush.verticalGradient(
                colors = listOf(
                    palette[3].copy(alpha = 0.45f),
                    palette[2].copy(alpha = 0.25f)
                )
            )
        )
        drawPath(
            path = dropPath,
            color = palette[4].copy(alpha = 0.48f),
            style = Stroke(width = 1.4f * density)
        )

        // Drifting Hydro bubbles
        for (i in 0 until 18) {
            val seed = (i * 0.173f) % 1f
            val bx = ((seed * 1.37f + sin(phase * 2 * PI + i).toFloat() * 0.03f) % 1f) * w
            val by = ((1f - ((phase * 1.2f + seed * 2.1f) % 1f)) * h)
            val br = (4f + (i % 5) * 3.5f) * density
            drawCircle(
                color = palette[3].copy(alpha = 0.14f + (i % 3) * 0.05f),
                radius = br,
                center = Offset(bx, by)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.22f),
                radius = br * 0.35f,
                center = Offset(bx - br * 0.28f, by - br * 0.28f)
            )
        }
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

    Box(modifier = modifier.fillMaxSize().background(Color(0xFF040B1A))) {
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

        // Subtle legibility scrim so desktop icons and labels stay sharp over bright videos
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0x28040B1A),
                            Color(0x18040B1A),
                            Color(0x44040B1A)
                        )
                    )
                )
        )
    }
}
