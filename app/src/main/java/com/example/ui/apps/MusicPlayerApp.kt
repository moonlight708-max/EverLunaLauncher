package com.example.ui.apps

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.AudioTrack
import com.example.model.MusicPlaybackState
import com.example.model.MusicRepeatMode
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
import java.util.Locale

@Composable
fun MusicPlayerApp(
    musicState: MusicPlaybackState,
    hasStorageAccess: Boolean,
    onRequestStoragePermission: () -> Unit,
    onOpenThisPc: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onPickAudioUri: (Uri) -> Unit,
    onPlayTrack: (AudioTrack) -> Unit,
    onTogglePlayPause: () -> Unit,
    onNextTrack: () -> Unit,
    onPreviousTrack: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onStopMusic: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
        onResult = { uri: Uri? ->
            uri?.let(onPickAudioUri)
        }
    )

    val filteredTracks = remember(musicState.libraryTracks, searchQuery) {
        if (searchQuery.isBlank()) musicState.libraryTracks
        else musicState.libraryTracks.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.artist.contains(searchQuery, ignoreCase = true)
        }
    }

    val currentTrack = musicState.currentTrack

    Row(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssalMidnight.copy(alpha = 0.72f))
    ) {
        // Left Stage: Spinning Fontaine Vinyl + Controls
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .width(300.dp)
                .fillMaxHeight()
                .background(FontaineNavy.copy(alpha = 0.75f))
                .border(1.dp, HydroCardBorder.copy(alpha = 0.35f))
                .padding(16.dp)
        ) {
            // Top badge
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(HydroCyan.copy(alpha = 0.14f))
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("Background Ready", style = MaterialTheme.typography.labelSmall, color = HydroCyan)
                }

                if (musicState.isActiveSession) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(WindowCloseRed.copy(alpha = 0.2f))
                            .border(1.dp, WindowCloseRed.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onStopMusic)
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                            .testTag("music_window_stop_button")
                    ) {
                        Text("Stop", style = MaterialTheme.typography.labelSmall, color = WindowCloseRed)
                    }
                }
            }

            // Spinning Hydro Vinyl Disc
            HydroVinylDisc(
                isPlaying = musicState.isPlaying,
                modifier = Modifier.size(148.dp)
            )

            // Song Metadata
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = currentTrack?.title ?: "No Track Selected",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = PneumaIce,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = currentTrack?.artist ?: "Pick an audio track on the right",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }

            // Seek Slider & Times
            Column(modifier = Modifier.fillMaxWidth()) {
                val dur = musicState.durationMs.coerceAtLeast(1L)
                val pos = musicState.positionMs.coerceIn(0L, dur)
                Slider(
                    value = pos.toFloat(),
                    onValueChange = { onSeekTo(it.toLong()) },
                    valueRange = 0f..dur.toFloat(),
                    enabled = currentTrack != null,
                    colors = SliderDefaults.colors(
                        thumbColor = RoyalGold,
                        activeTrackColor = HydroCyan,
                        inactiveTrackColor = HydroSurfaceElevated
                    ),
                    modifier = Modifier.fillMaxWidth().height(26.dp)
                )
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(formatAudioTime(pos), style = MaterialTheme.typography.labelSmall, color = HydroCyan)
                    Text(formatAudioTime(musicState.durationMs), style = MaterialTheme.typography.labelSmall, color = TextMuted)
                }
            }

            // Transport Controls
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(onClick = onToggleShuffle, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.Shuffle,
                        contentDescription = "Shuffle",
                        tint = if (musicState.isShuffle) HydroCyan else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onPreviousTrack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.SkipPrevious, contentDescription = "Previous track", tint = PneumaIce)
                }
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(HydroCyan, Color(0xFF0284C7))))
                        .border(1.5.dp, RoyalGold.copy(alpha = 0.7f), CircleShape)
                        .clickable(onClick = onTogglePlayPause)
                        .testTag("music_window_play_pause")
                ) {
                    Icon(
                        imageVector = if (musicState.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = if (musicState.isPlaying) "Pause" else "Play",
                        tint = AbyssalMidnight,
                        modifier = Modifier.size(26.dp)
                    )
                }
                IconButton(onClick = onNextTrack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.SkipNext, contentDescription = "Next track", tint = PneumaIce)
                }
                IconButton(onClick = onCycleRepeat, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (musicState.repeatMode == MusicRepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        contentDescription = musicState.repeatMode.label,
                        tint = if (musicState.repeatMode != MusicRepeatMode.OFF) RoyalGold else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Volume Control
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Rounded.VolumeUp, contentDescription = null, tint = HydroCyan, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Slider(
                    value = musicState.volume,
                    onValueChange = onVolumeChange,
                    colors = SliderDefaults.colors(
                        thumbColor = HydroCyan,
                        activeTrackColor = HydroCyan,
                        inactiveTrackColor = HydroSurfaceElevated
                    ),
                    modifier = Modifier.weight(1f).height(24.dp)
                )
                Text("${(musicState.volume * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
            }
        }

        // Right Pane: Library & Search
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HydroGlassDark.copy(alpha = 0.85f))
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                // Search Box
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AbyssalMidnight.copy(alpha = 0.75f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(HydroCyan),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text("Search music tracks...", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            }
                            inner()
                        }
                    )
                }

                IconButton(onClick = onRefreshLibrary, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Library", tint = HydroCyan, modifier = Modifier.size(18.dp))
                }

                Button(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = HydroCyan.copy(alpha = 0.22f), contentColor = HydroCyan)
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Add Audio")
                }

                Button(
                    onClick = onOpenThisPc,
                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = PneumaIce)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    Text("This PC")
                }
            }

            if (filteredTracks.isEmpty()) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(20.dp)
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.AudioFile, contentDescription = null, tint = HydroCyan.copy(alpha = 0.7f), modifier = Modifier.size(44.dp))
                        Text(
                            text = if (!hasStorageAccess) "Pick any audio file or grant storage access to scan all songs"
                            else "No audio tracks found yet",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextSecondary,
                            textAlign = TextAlign.Center
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                colors = ButtonDefaults.buttonColors(containerColor = HydroCyan, contentColor = AbyssalMidnight)
                            ) {
                                Text("Pick Audio File")
                            }
                            if (!hasStorageAccess) {
                                Button(
                                    onClick = onRequestStoragePermission,
                                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = HydroCyan)
                                ) {
                                    Text("Grant Storage Permission")
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) {
                    items(filteredTracks, key = { it.path }) { track ->
                        val isCurrent = currentTrack?.path == track.path
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (isCurrent) HydroCyan.copy(alpha = 0.2f)
                                    else HydroSurfaceElevated.copy(alpha = 0.45f)
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (isCurrent) HydroCyan else HydroCardBorder.copy(alpha = 0.3f),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable { onPlayTrack(track) }
                                .padding(horizontal = 12.dp, vertical = 9.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(if (isCurrent) HydroCyan.copy(alpha = 0.25f) else OusiaIndigo.copy(alpha = 0.28f))
                            ) {
                                Icon(
                                    imageVector = if (isCurrent && musicState.isPlaying) Icons.Rounded.GraphicEq else Icons.Rounded.AudioFile,
                                    contentDescription = null,
                                    tint = if (isCurrent) HydroCyan else PneumaIce,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isCurrent) HydroCyan else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (track.durationMs > 0L) {
                                Text(
                                    text = formatAudioTime(track.durationMs),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isCurrent) RoyalGold else TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HydroVinylDisc(
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "vinyl_spin")
    val angle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "disc_rotation"
    )
    val effectiveAngle = if (isPlaying) angle else 0f

    Canvas(modifier = modifier) {
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)

        // Outer glowing Hydro halo
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(HydroCyan.copy(alpha = if (isPlaying) 0.28f else 0.12f), Color.Transparent),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )

        rotate(degrees = effectiveAngle, pivot = center) {
            val discR = r * 0.9f
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        Color(0xFF0A162D),
                        Color(0xFF162C54),
                        Color(0xFF0A162D),
                        Color(0xFF1E3A6D),
                        Color(0xFF0A162D)
                    ),
                    center = center
                ),
                radius = discR,
                center = center
            )
            // Concentric Hydro grooves
            for (i in 1..4) {
                drawCircle(
                    color = HydroCyan.copy(alpha = 0.14f),
                    radius = discR * (0.46f + i * 0.11f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            // Gold rotating accent notch so spin is clearly visible
            drawArc(
                color = RoyalGold.copy(alpha = 0.8f),
                startAngle = 25f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(center.x - discR * 0.78f, center.y - discR * 0.78f),
                size = androidx.compose.ui.geometry.Size(discR * 1.56f, discR * 1.56f),
                style = Stroke(width = 2.dp.toPx())
            )
            // Center Fontaine sapphire gem label
            drawCircle(
                brush = Brush.radialGradient(listOf(HydroCyan, Color(0xFF1D4ED8))),
                radius = discR * 0.34f,
                center = center
            )
            drawCircle(
                color = RoyalGold,
                radius = discR * 0.34f,
                center = center,
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawCircle(
                color = AbyssalMidnight,
                radius = discR * 0.09f,
                center = center
            )
        }
    }
}

fun formatAudioTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
