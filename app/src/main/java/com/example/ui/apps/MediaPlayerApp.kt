package com.example.ui.apps

import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.VideoFile
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.data.SystemRepository
import com.example.model.DeviceFileItem
import com.example.model.MimeCategory
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.OusiaIndigo
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WindowCloseRed
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

@Composable
fun MediaPlayerApp(
    repository: SystemRepository,
    initialFilePath: String?,
    hasStorageAccess: Boolean,
    onRequestStoragePermission: () -> Unit,
    onOpenThisPc: () -> Unit,
    onSetVideoWallpaper: (String) -> Unit,
    onUpdateTitle: (String) -> Unit
) {
    var activePath by remember(initialFilePath) { mutableStateOf(initialFilePath) }
    var libraryVideos by remember { mutableStateOf<List<DeviceFileItem>>(emptyList()) }
    var siblings by remember { mutableStateOf<List<DeviceFileItem>>(emptyList()) }

    LaunchedEffect(activePath, hasStorageAccess) {
        if (activePath != null) {
            onUpdateTitle("Media Player — ${File(activePath!!).name}")
            siblings = withContext(Dispatchers.IO) {
                repository.getSiblingMediaFiles(activePath!!, MimeCategory.VIDEO)
            }
        } else {
            onUpdateTitle("Media Player")
            if (hasStorageAccess) {
                libraryVideos = withContext(Dispatchers.IO) {
                    val dirs = listOf(
                        File(repository.getPrimaryStoragePath(), "Movies"),
                        File(repository.getPrimaryStoragePath(), "DCIM/Camera"),
                        File(repository.getPrimaryStoragePath(), "Download")
                    )
                    dirs.flatMap { d ->
                        if (d.exists() && d.isDirectory) {
                            repository.listFiles(d.absolutePath).filter { it.mimeCategory == MimeCategory.VIDEO }
                        } else emptyList()
                    }.sortedByDescending { it.lastModified }
                }
            }
        }
    }

    if (activePath == null) {
        Column(modifier = Modifier.fillMaxSize().background(AbyssalMidnight.copy(alpha = 0.65f))) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HydroGlassDark.copy(alpha = 0.85f))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Phone Video Library (${libraryVideos.size})", style = MaterialTheme.typography.titleMedium, color = PneumaIce)
                }
                Button(
                    onClick = onOpenThisPc,
                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = HydroCyan)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Browse in This PC")
                }
            }

            if (!hasStorageAccess) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Storage permission needed to browse phone videos", color = TextSecondary)
                        Button(
                            onClick = onRequestStoragePermission,
                            colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight)
                        ) {
                            Text("Grant Storage Permission")
                        }
                    }
                }
            } else if (libraryVideos.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No videos found in Movies, Camera, or Download", color = TextMuted)
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(libraryVideos, key = { it.path }) { vid ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(HydroSurfaceElevated.copy(alpha = 0.55f))
                                .border(1.dp, HydroCardBorder.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                .clickable { activePath = vid.path }
                                .padding(10.dp)
                        ) {
                            Icon(Icons.Rounded.VideoFile, contentDescription = null, tint = OusiaIndigo, modifier = Modifier.size(28.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(vid.name, style = MaterialTheme.typography.titleMedium, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(repository.formatBytes(vid.sizeBytes), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            }
                            Icon(Icons.Rounded.PlayArrow, contentDescription = "Play", tint = HydroCyan, modifier = Modifier.size(24.dp))
                        }
                    }
                }
            }
        }
        return
    }

    var videoViewRef by remember { mutableStateOf<VideoView?>(null) }
    var mediaPlayerRef by remember { mutableStateOf<MediaPlayer?>(null) }
    var isPlaying by remember(activePath) { mutableStateOf(true) }
    var isMuted by remember { mutableStateOf(false) }
    var speed by remember { mutableFloatStateOf(1f) }
    var durationMs by remember(activePath) { mutableIntStateOf(0) }
    var positionMs by remember(activePath) { mutableIntStateOf(0) }
    var errorMessage by remember(activePath) { mutableStateOf<String?>(null) }

    LaunchedEffect(activePath, isPlaying, videoViewRef) {
        while (true) {
            val vv = videoViewRef
            if (vv != null && vv.isPlaying) {
                positionMs = vv.currentPosition
                if (durationMs <= 0 && vv.duration > 0) durationMs = vv.duration
            }
            delay(350L)
        }
    }

    DisposableEffect(activePath) {
        onDispose {
            runCatching { videoViewRef?.stopPlayback() }
        }
    }

    val currentIdx = siblings.indexOfFirst { it.path == activePath }

    Column(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Top Header
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .fillMaxWidth()
                .background(FontaineNavy.copy(alpha = 0.9f))
                .padding(horizontal = 10.dp, vertical = 4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                IconButton(onClick = { activePath = null }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Library", tint = HydroCyan, modifier = Modifier.size(18.dp))
                }
                Text(
                    text = File(activePath!!).name,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            val speeds = listOf(0.5f, 1.0f, 1.25f, 1.5f, 2.0f)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(RoyalGold.copy(alpha = 0.2f))
                        .border(1.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                        .clickable { activePath?.let { onSetVideoWallpaper(it) } }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.Wallpaper, contentDescription = "Set as Live Wallpaper", tint = RoyalGold, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Live Wallpaper", style = MaterialTheme.typography.labelSmall, color = RoyalGold)
                }
                Spacer(modifier = Modifier.width(4.dp))
                speeds.forEach { s ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (speed == s) HydroCyan.copy(alpha = 0.25f) else HydroSurfaceElevated)
                            .clickable {
                                speed = s
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                    runCatching {
                                        mediaPlayerRef?.let { mp ->
                                            mp.playbackParams = mp.playbackParams.setSpeed(s)
                                        }
                                    }
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text("${s}x", style = MaterialTheme.typography.labelSmall, color = if (speed == s) HydroCyan else TextSecondary)
                    }
                }
            }
        }

        // Video Surface
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.weight(1f).fillMaxWidth().background(Color.Black)
        ) {
            if (errorMessage != null) {
                Text(errorMessage ?: "Playback error", color = WindowCloseRed)
            } else {
                AndroidView(
                    factory = { ctx ->
                        VideoView(ctx).apply {
                            setOnPreparedListener { mp ->
                                mediaPlayerRef = mp
                                durationMs = mp.duration.coerceAtLeast(0)
                                val vol = if (isMuted) 0f else 1f
                                mp.setVolume(vol, vol)
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && speed != 1f) {
                                    runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                                }
                                start()
                                isPlaying = true
                            }
                            setOnCompletionListener {
                                isPlaying = false
                                if (currentIdx in 0 until (siblings.size - 1)) {
                                    activePath = siblings[currentIdx + 1].path
                                }
                            }
                            setOnErrorListener { _, what, extra ->
                                errorMessage = "Unable to play video (code $what/$extra)"
                                true
                            }
                        }
                    },
                    update = { view ->
                        videoViewRef = view
                        val targetUri = Uri.fromFile(File(activePath!!))
                        if (view.tag != activePath) {
                            view.tag = activePath
                            view.setVideoURI(targetUri)
                            view.requestFocus()
                            view.start()
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Bottom Furina Media Controls
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(FontaineNavy.copy(alpha = 0.94f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(formatDuration(positionMs), style = MaterialTheme.typography.labelSmall, color = HydroCyan)
                Spacer(modifier = Modifier.width(8.dp))
                Slider(
                    value = if (durationMs > 0) positionMs.toFloat().coerceIn(0f, durationMs.toFloat()) else 0f,
                    onValueChange = { pos ->
                        positionMs = pos.toInt()
                        videoViewRef?.seekTo(pos.toInt())
                    },
                    valueRange = 0f..durationMs.coerceAtLeast(1).toFloat(),
                    colors = SliderDefaults.colors(
                        thumbColor = RoyalGold,
                        activeTrackColor = HydroCyan,
                        inactiveTrackColor = HydroSurfaceElevated
                    ),
                    modifier = Modifier.weight(1f).height(26.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(formatDuration(durationMs), style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    enabled = currentIdx > 0,
                    onClick = { activePath = siblings[currentIdx - 1].path },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous video", tint = if (currentIdx > 0) PneumaIce else TextMuted)
                }
                IconButton(
                    onClick = {
                        val target = (positionMs - 10_000).coerceAtLeast(0)
                        positionMs = target
                        videoViewRef?.seekTo(target)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Replay10, contentDescription = "Back 10s", tint = TextPrimary)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(HydroCyan)
                        .clickable {
                            val vv = videoViewRef ?: return@clickable
                            if (vv.isPlaying) {
                                vv.pause()
                                isPlaying = false
                            } else {
                                vv.start()
                                isPlaying = true
                            }
                        }
                ) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (isPlaying) "Pause" else "Play",
                        tint = AbyssalMidnight
                    )
                }
                IconButton(
                    onClick = {
                        val target = (positionMs + 10_000).coerceAtMost(durationMs)
                        positionMs = target
                        videoViewRef?.seekTo(target)
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.Forward10, contentDescription = "Forward 10s", tint = TextPrimary)
                }
                IconButton(
                    enabled = currentIdx in 0 until (siblings.size - 1),
                    onClick = { activePath = siblings[currentIdx + 1].path },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next video", tint = if (currentIdx in 0 until (siblings.size - 1)) PneumaIce else TextMuted)
                }
                Spacer(modifier = Modifier.width(12.dp))
                IconButton(
                    onClick = {
                        isMuted = !isMuted
                        val vol = if (isMuted) 0f else 1f
                        runCatching { mediaPlayerRef?.setVolume(vol, vol) }
                    },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (isMuted) Icons.AutoMirrored.Rounded.VolumeOff else Icons.AutoMirrored.Rounded.VolumeUp,
                        contentDescription = "Mute",
                        tint = if (isMuted) WindowCloseRed else PneumaIce
                    )
                }
            }
        }
    }
}

private fun formatDuration(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val mins = totalSec / 60
    val secs = totalSec % 60
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
