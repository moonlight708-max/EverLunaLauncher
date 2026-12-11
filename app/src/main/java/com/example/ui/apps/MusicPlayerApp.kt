package com.example.ui.apps

import android.net.Uri
import android.os.SystemClock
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AudioBeatFrame
import com.example.model.AudioBeatTimeline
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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun rememberLiveBeatFrame(
    isPlaying: Boolean,
    beatTimeline: AudioBeatTimeline,
    readLivePositionMs: () -> Long
): State<AudioBeatFrame> {
    val frameState = remember { mutableStateOf(AudioBeatFrame()) }

    LaunchedEffect(isPlaying, beatTimeline) {
        if (!isPlaying) {
            while (frameState.value.overall > 0.01f || frameState.value.beatHit > 0.01f) {
                withFrameNanos {
                    val cur = frameState.value
                    frameState.value = AudioBeatFrame(
                        bass = cur.bass * 0.80f,
                        mid = cur.mid * 0.80f,
                        treble = cur.treble * 0.80f,
                        overall = cur.overall * 0.80f,
                        beatHit = cur.beatHit * 0.76f
                    )
                }
            }
            frameState.value = AudioBeatFrame()
            return@LaunchedEffect
        }

        while (true) {
            withFrameNanos {
                val posMs = readLivePositionMs()
                val target = if (beatTimeline.frames.isNotEmpty()) {
                    beatTimeline.sampleAt(posMs)
                } else {
                    val t = SystemClock.uptimeMillis() / 1000f
                    val gentle = (0.14f + 0.08f * sin(t * 5.2f)).coerceIn(0.05f, 0.25f)
                    AudioBeatFrame(bass = gentle, mid = gentle, treble = gentle, overall = gentle, beatHit = 0f)
                }
                val prev = frameState.value
                fun smooth(c: Float, t: Float, up: Float, down: Float): Float {
                    val k = if (t > c) up else down
                    return (c + (t - c) * k).coerceIn(0f, 1f)
                }
                frameState.value = AudioBeatFrame(
                    bass = smooth(prev.bass, target.bass, 0.72f, 0.22f),
                    mid = smooth(prev.mid, target.mid, 0.65f, 0.24f),
                    treble = smooth(prev.treble, target.treble, 0.68f, 0.28f),
                    overall = smooth(prev.overall, target.overall, 0.65f, 0.22f),
                    beatHit = smooth(prev.beatHit, target.beatHit, 0.85f, 0.16f)
                )
            }
        }
    }
    return frameState
}

@Composable
fun MusicPlayerApp(
    musicState: MusicPlaybackState,
    beatTimeline: AudioBeatTimeline = AudioBeatTimeline(),
    readLivePositionMs: () -> Long = { musicState.positionMs },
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

    val liveBeat by rememberLiveBeatFrame(
        isPlaying = musicState.isPlaying,
        beatTimeline = beatTimeline,
        readLivePositionMs = readLivePositionMs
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
        // Left Stage: Spinning Beat-Reactive Fontaine Vinyl + Controls
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier
                .width(300.dp)
                .fillMaxHeight()
                .background(FontaineNavy.copy(alpha = 0.78f))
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
                        .background(
                            if (liveBeat.beatHit > 0.35f) RoyalGold.copy(alpha = 0.22f)
                            else HydroCyan.copy(alpha = 0.14f)
                        )
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                ) {
                    Icon(
                        Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = if (liveBeat.beatHit > 0.35f) RoyalGold else HydroCyan,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = if (musicState.isPlaying) "Beat Sync Active" else "Background Ready",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (liveBeat.beatHit > 0.35f) RoyalGold else HydroCyan
                    )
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

            // Spinning Beat-Reactive Hydro Vinyl Disc
            HydroVinylDisc(
                isPlaying = musicState.isPlaying,
                beatIntensity = liveBeat.beatHit,
                bassIntensity = liveBeat.bass,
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

        // Right Pane: Library + Live Beat-Reactive Spectrum Wave Stage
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

            // Live Beat-Reactive Audio Spectrum & Waveform Visualizer Stage
            if (currentTrack != null || musicState.isActiveSession) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp)
                        .height(108.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF061126),
                                    Color(0xFF0D2144).copy(alpha = 0.92f)
                                )
                            )
                        )
                        .border(
                            width = (1.0f + liveBeat.beatHit * 1.1f).dp,
                            color = if (liveBeat.beatHit > 0.45f) RoyalGold.copy(alpha = 0.85f)
                            else HydroCyan.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .testTag("music_beat_visualizer")
                ) {
                    HydroBeatWaveVisualizer(
                        beatFrame = liveBeat,
                        isPlaying = musicState.isPlaying,
                        barCount = 34,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    )

                    // Live Bass / Beat Kick Indicator Pills
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        val bassPct = (liveBeat.bass * 100).toInt()
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.Black.copy(alpha = 0.45f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "BASS $bassPct%",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (bassPct >= 60) RoyalGold else HydroCyan
                            )
                        }
                        if (liveBeat.beatHit > 0.35f) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(RoyalGold.copy(alpha = 0.25f))
                                    .border(0.8.dp, RoyalGold, RoundedCornerShape(6.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "BEAT DROP",
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoyalGold
                                )
                            }
                        }
                    }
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
fun HydroBeatWaveVisualizer(
    beatFrame: AudioBeatFrame,
    isPlaying: Boolean,
    barCount: Int = 34,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val peakCaps = remember(barCount) { mutableStateListOf<Float>().apply { repeat(barCount) { add(0f) } } }
    var phaseRad by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(isPlaying, beatFrame) {
        if (isPlaying) {
            phaseRad = (phaseRad + 0.12f + beatFrame.overall * 0.24f) % (2f * PI.toFloat())
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val midY = h * 0.54f
        val maxBarH = if (compact) h * 0.85f else h * 0.78f

        // 1. Sub-bass shockwave glow behind center when heavy beat hits
        if (!compact && (beatFrame.bass > 0.1f || beatFrame.beatHit > 0.1f)) {
            val glowR = (w * 0.42f) * (0.55f + beatFrame.bass * 0.45f + beatFrame.beatHit * 0.35f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        if (beatFrame.beatHit > 0.42f) RoyalGold.copy(alpha = 0.26f * beatFrame.beatHit)
                        else HydroCyan.copy(alpha = 0.22f * beatFrame.bass),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, midY),
                    radius = glowR
                ),
                radius = glowR,
                center = Offset(w * 0.5f, midY)
            )
        }

        // 2. Oscilloscope Dual Hydro Wave Ribbon (scales sharply with beat energy)
        if (!compact) {
            val wavePathPrimary = Path()
            val wavePathSecondary = Path()
            val samples = 72
            val waveAmp = (h * 0.06f) + (h * 0.34f) * (beatFrame.overall * 0.65f + beatFrame.beatHit * 0.85f)
            for (i in 0..samples) {
                val nx = i.toFloat() / samples.toFloat()
                val x = nx * w
                // Taper at edges so waveform stays framed nicely
                val edgeWindow = sin(nx * PI.toFloat())
                val carrier = sin(nx * 5f * PI.toFloat() + phaseRad * 1.4f) * 0.65f +
                    sin(nx * 11f * PI.toFloat() - phaseRad * 2.1f) * 0.35f
                val y1 = midY + carrier * waveAmp * edgeWindow
                val y2 = midY - carrier * waveAmp * 0.65f * edgeWindow
                if (i == 0) {
                    wavePathPrimary.moveTo(x, y1)
                    wavePathSecondary.moveTo(x, y2)
                } else {
                    wavePathPrimary.lineTo(x, y1)
                    wavePathSecondary.lineTo(x, y2)
                }
            }
            drawPath(
                path = wavePathPrimary,
                color = (if (beatFrame.beatHit > 0.45f) RoyalGold else HydroCyan).copy(alpha = 0.52f),
                style = Stroke(width = (1.6f + beatFrame.beatHit * 1.8f).dp.toPx(), cap = StrokeCap.Round)
            )
            drawPath(
                path = wavePathSecondary,
                color = PneumaIce.copy(alpha = 0.32f),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
            )
        }

        // 3. Symmetrical Frequency Spectrum Bars (Center = Bass/Kick, Middle = Vocals/Mids, Outer = Treble)
        val slotW = w / barCount.toFloat()
        val barW = (slotW * 0.62f).coerceAtLeast(2.dp.toPx())
        val centerIdx = (barCount - 1) / 2f

        for (i in 0 until barCount) {
            val distFromCenter = abs(i - centerIdx) / centerIdx.coerceAtLeast(1f) // 0 at center, 1 at edges
            val bandEnergy = when {
                distFromCenter < 0.34f -> {
                    // Sub-bass & heavy kick zone
                    (beatFrame.bass * 0.92f + beatFrame.beatHit * 0.62f)
                }
                distFromCenter < 0.68f -> {
                    // Midrange & vocal punch zone
                    (beatFrame.mid * 0.85f + beatFrame.bass * 0.25f + beatFrame.beatHit * 0.25f)
                }
                else -> {
                    // Treble & hi-hat shimmer zone
                    (beatFrame.treble * 0.95f + beatFrame.overall * 0.22f)
                }
            }
            val rippleMod = 0.78f + 0.22f * abs(sin(phaseRad + i * 0.58f))
            val level = if (isPlaying) {
                (0.06f + bandEnergy * rippleMod).coerceIn(0.06f, 1.0f)
            } else {
                0.05f
            }

            if (i < peakCaps.size) {
                val curCap = peakCaps[i]
                peakCaps[i] = if (level >= curCap) level else (curCap - 0.018f).coerceAtLeast(level)
            }

            val barH = maxBarH * level
            val xLeft = i * slotW + (slotW - barW) * 0.5f
            val topY = if (compact) h - barH else midY - barH * 0.58f
            val drawnH = if (compact) barH else barH

            val barBrush = Brush.verticalGradient(
                colors = if (level > 0.72f || (distFromCenter < 0.35f && beatFrame.beatHit > 0.42f)) {
                    listOf(RoyalGold, HydroCyan, Color(0xFF1D4ED8))
                } else {
                    listOf(PneumaIce, HydroCyan, Color(0xFF0369A1))
                },
                startY = topY,
                endY = topY + drawnH
            )

            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(xLeft, topY),
                size = Size(barW, drawnH.coerceAtLeast(2.dp.toPx())),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )

            // Peak-hold golden cap
            if (!compact && i < peakCaps.size && peakCaps[i] > 0.14f) {
                val capY = midY - (maxBarH * peakCaps[i]) * 0.58f - 3.dp.toPx()
                drawRoundRect(
                    color = RoyalGold.copy(alpha = 0.9f),
                    topLeft = Offset(xLeft, capY),
                    size = Size(barW, 2.dp.toPx()),
                    cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun HydroVinylDisc(
    isPlaying: Boolean,
    beatIntensity: Float = 0f,
    bassIntensity: Float = 0f,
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
        val beatPulseScale = if (isPlaying) 1f + (beatIntensity * 0.085f + bassIntensity * 0.035f) else 1f

        // Outer glowing Hydro halo expanding dynamically with bass & beat kicks
        val haloAlpha = if (isPlaying) (0.20f + bassIntensity * 0.28f + beatIntensity * 0.35f).coerceIn(0.15f, 0.72f) else 0.12f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (beatIntensity > 0.42f) RoyalGold else HydroCyan).copy(alpha = haloAlpha),
                    Color.Transparent
                ),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )

        // Shockwave ring on heavy beat kicks
        if (isPlaying && beatIntensity > 0.25f) {
            drawCircle(
                color = RoyalGold.copy(alpha = beatIntensity * 0.7f),
                radius = r * (0.86f + beatIntensity * 0.12f),
                center = center,
                style = Stroke(width = (1.5f + beatIntensity * 1.5f).dp.toPx())
            )
        }

        rotate(degrees = effectiveAngle, pivot = center) {
            val discR = r * 0.85f * beatPulseScale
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
                    color = HydroCyan.copy(alpha = 0.14f + bassIntensity * 0.14f),
                    radius = discR * (0.46f + i * 0.11f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            // Gold rotating accent notch so spin is clearly visible
            drawArc(
                color = RoyalGold.copy(alpha = 0.85f),
                startAngle = 25f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(center.x - discR * 0.78f, center.y - discR * 0.78f),
                size = Size(discR * 1.56f, discR * 1.56f),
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
