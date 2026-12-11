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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Restore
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
import androidx.compose.ui.graphics.StrokeJoin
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
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

@Composable
fun rememberLiveBeatFrame(
    isPlaying: Boolean,
    beatTimeline: AudioBeatTimeline,
    readLivePositionMs: () -> Long
): State<AudioBeatFrame> {
    val frameState = remember { mutableStateOf(AudioBeatFrame()) }

    LaunchedEffect(isPlaying, beatTimeline) {
        if (!isPlaying) {
            var lastNs = 0L
            while (frameState.value.overall > 0.008f || frameState.value.beatHit > 0.008f) {
                withFrameNanos { nowNs ->
                    val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    lastNs = nowNs
                    val decay = exp(-dt * 14f)
                    val cur = frameState.value
                    frameState.value = AudioBeatFrame(
                        bass = cur.bass * decay,
                        mid = cur.mid * decay,
                        treble = cur.treble * decay,
                        overall = cur.overall * decay,
                        beatHit = cur.beatHit * decay
                    )
                }
            }
            frameState.value = AudioBeatFrame()
            return@LaunchedEffect
        }

        var lastNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                // Lead by +28ms to offset Compose display/audio-pipeline latency so beat peaks hit right on sound
                val posMs = readLivePositionMs() + 28L
                val target = if (beatTimeline.frames.isNotEmpty()) {
                    beatTimeline.sampleAt(posMs)
                } else {
                    val t = SystemClock.uptimeMillis() / 1000f
                    val gentle = (0.09f + 0.05f * sin(t * 4.5f)).coerceIn(0.04f, 0.18f)
                    AudioBeatFrame(bass = gentle, mid = gentle, treble = gentle, overall = gentle, beatHit = 0f)
                }
                val prev = frameState.value
                fun smoothRate(c: Float, targetVal: Float, attackHz: Float, releaseHz: Float): Float {
                    val rate = if (targetVal > c) attackHz else releaseHz
                    val alpha = (1f - exp(-dt * rate)).coerceIn(0f, 1f)
                    return (c + (targetVal - c) * alpha).coerceIn(0f, 1f)
                }
                frameState.value = AudioBeatFrame(
                    bass = smoothRate(prev.bass, target.bass, attackHz = 95f, releaseHz = 12.5f),
                    mid = smoothRate(prev.mid, target.mid, attackHz = 75f, releaseHz = 13.5f),
                    treble = smoothRate(prev.treble, target.treble, attackHz = 90f, releaseHz = 16.0f),
                    overall = smoothRate(prev.overall, target.overall, attackHz = 80f, releaseHz = 12.0f),
                    beatHit = smoothRate(prev.beatHit, target.beatHit, attackHz = 140f, releaseHz = 13.5f)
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
    hiddenTrackCount: Int = 0,
    onRequestStoragePermission: () -> Unit,
    onOpenThisPc: () -> Unit,
    onRefreshLibrary: () -> Unit,
    onPickAudioUri: (Uri) -> Unit,
    onPlayTrack: (AudioTrack) -> Unit,
    onRemoveTrack: (AudioTrack) -> Unit = {},
    onRemoveDuplicates: () -> Unit = {},
    onRestoreRemoved: () -> Unit = {},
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

    // Hold State object without delegating at root so parent UI & playlist NEVER recompose at 60-120Hz!
    val beatState = rememberLiveBeatFrame(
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

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(AbyssalMidnight.copy(alpha = 0.72f))
    ) {
        val leftStageWidth = if (maxWidth > 960.dp) 316.dp else 288.dp
        val vinylSize = (maxHeight * 0.27f).coerceIn(128.dp, 184.dp)
        val visualizerHeight = (maxHeight * 0.30f).coerceIn(146.dp, 224.dp)

        Row(modifier = Modifier.fillMaxSize()) {
            // Left Stage: Spinning Beat-Reactive Fontaine Vinyl + Controls
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .width(leftStageWidth)
                    .fillMaxHeight()
                    .background(FontaineNavy.copy(alpha = 0.78f))
                    .border(1.dp, HydroCardBorder.copy(alpha = 0.35f))
                    .padding(15.dp)
            ) {
                // Top badge
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    BeatSyncStatusBadge(
                        isPlaying = musicState.isPlaying,
                        beatState = beatState
                    )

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
                    beatState = beatState,
                    modifier = Modifier.size(vinylSize)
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

        // Right Pane: Toolbar + Aurora Beat Visualizer + Playlist with Delete & Deduplicate
        Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(HydroGlassDark.copy(alpha = 0.85f))
                    .padding(horizontal = 10.dp, vertical = 7.dp)
            ) {
                // Search Box
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(AbyssalMidnight.copy(alpha = 0.75f))
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.6f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 9.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = TextMuted, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(5.dp))
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = TextPrimary),
                        cursorBrush = SolidColor(HydroCyan),
                        modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            if (searchQuery.isEmpty()) {
                                Text("Search songs...", style = MaterialTheme.typography.labelMedium, color = TextMuted)
                            }
                            inner()
                        }
                    )
                }

                // Clean Duplicate Songs pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    modifier = Modifier
                        .height(32.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(RoyalGold.copy(alpha = 0.16f))
                        .border(0.9.dp, RoyalGold.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onRemoveDuplicates)
                        .padding(horizontal = 8.dp)
                        .testTag("music_dedupe_button")
                ) {
                    Icon(Icons.Rounded.AutoFixHigh, contentDescription = "Clean Duplicates", tint = RoyalGold, modifier = Modifier.size(14.dp))
                    Text("Clean Dupes", fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = RoyalGold)
                }

                if (hiddenTrackCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier
                            .height(32.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(HydroSurfaceElevated)
                            .border(0.8.dp, HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                            .clickable(onClick = onRestoreRemoved)
                            .padding(horizontal = 7.dp)
                            .testTag("music_restore_button")
                    ) {
                        Icon(Icons.Rounded.Restore, contentDescription = "Restore Removed", tint = PneumaIce, modifier = Modifier.size(14.dp))
                        Text("$hiddenTrackCount", fontSize = 10.sp, color = PneumaIce)
                    }
                }

                IconButton(onClick = onRefreshLibrary, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh Library", tint = HydroCyan, modifier = Modifier.size(17.dp))
                }

                Button(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    colors = ButtonDefaults.buttonColors(containerColor = HydroCyan.copy(alpha = 0.22f), contentColor = HydroCyan),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Add", fontSize = 11.sp)
                }

                Button(
                    onClick = onOpenThisPc,
                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = PneumaIce),
                    contentPadding = PaddingValues(horizontal = 9.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Icon(Icons.Rounded.FolderOpen, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Files", fontSize = 11.sp)
                }
            }

            // Live Beat-Reactive Aurora, Shockwave & Mirrored Reflection Visualizer Stage
            // Centers active wave geometry inside widthIn(max = 780.dp) so fullscreen NEVER stretches bars flat!
            if (currentTrack != null || musicState.isActiveSession) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                        .height(visualizerHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xFF040917),
                                    Color(0xFF0B1C3D),
                                    Color(0xFF040B1E)
                                )
                            )
                        )
                        .border(1.dp, HydroCardBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                        .testTag("music_beat_visualizer")
                ) {
                    // Draw-phase border pulse (zero recomposition overhead)
                    Canvas(modifier = Modifier.matchParentSize()) {
                        val hit = beatState.value.beatHit
                        val corner = 16.dp.toPx()
                        val strokePx = (1.0f + hit * 1.6f).dp.toPx()
                        drawRoundRect(
                            brush = Brush.horizontalGradient(
                                if (hit > 0.34f) listOf(HydroCyan, RoyalGold, HydroCyan)
                                else listOf(
                                    HydroCyan.copy(alpha = 0.40f),
                                    OusiaIndigo.copy(alpha = 0.55f),
                                    HydroCyan.copy(alpha = 0.40f)
                                )
                            ),
                            cornerRadius = CornerRadius(corner, corner),
                            style = Stroke(width = strokePx)
                        )
                    }

                    HydroBeatWaveVisualizer(
                        beatState = beatState,
                        isPlaying = musicState.isPlaying,
                        barCount = 44,
                        modifier = Modifier
                            .widthIn(max = 780.dp)
                            .fillMaxSize()
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )

                    BeatVisualizerHudOverlay(
                        beatState = beatState,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                    )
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
                            else "No audio tracks in playlist",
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
                            if (hiddenTrackCount > 0) {
                                Button(
                                    onClick = onRestoreRemoved,
                                    colors = ButtonDefaults.buttonColors(containerColor = HydroSurfaceElevated, contentColor = RoyalGold)
                                ) {
                                    Text("Restore Hidden ($hiddenTrackCount)")
                                }
                            } else if (!hasStorageAccess) {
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
                    contentPadding = PaddingValues(10.dp),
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
                                .padding(start = 10.dp, end = 6.dp, top = 8.dp, bottom = 8.dp)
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
                            Spacer(modifier = Modifier.width(10.dp))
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
                                    color = if (isCurrent) RoyalGold else TextMuted,
                                    modifier = Modifier.padding(end = 6.dp)
                                )
                            }
                            // Delete / Remove Song from Playlist button
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(RoundedCornerShape(7.dp))
                                    .background(WindowCloseRed.copy(alpha = 0.14f))
                                    .clickable { onRemoveTrack(track) }
                                    .testTag("music_remove_track_${track.path.hashCode()}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Remove from list",
                                    tint = WindowCloseRed.copy(alpha = 0.9f),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun BeatSyncStatusBadge(
    isPlaying: Boolean,
    beatState: State<AudioBeatFrame>
) {
    val beatHit = beatState.value.beatHit
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(
                if (beatHit > 0.35f) RoyalGold.copy(alpha = 0.22f)
                else HydroCyan.copy(alpha = 0.14f)
            )
            .padding(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = if (beatHit > 0.35f) RoyalGold else HydroCyan,
            modifier = Modifier.size(14.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = if (isPlaying) "Beat Sync Active" else "Background Ready",
            style = MaterialTheme.typography.labelSmall,
            color = if (beatHit > 0.35f) RoyalGold else HydroCyan
        )
    }
}

@Composable
private fun BeatVisualizerHudOverlay(
    beatState: State<AudioBeatFrame>,
    modifier: Modifier = Modifier
) {
    val beat = beatState.value
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
    ) {
        val bassPct = (beat.bass * 100).toInt()
        val midPct = (beat.mid * 100).toInt()
        val highPct = (beat.treble * 100).toInt()
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.52f))
                .padding(horizontal = 7.dp, vertical = 3.dp)
        ) {
            Text(
                text = "BASS $bassPct% • MID $midPct% • HIGH $highPct%",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = if (bassPct >= 62) RoyalGold else HydroCyan
            )
        }
        if (beat.beatHit > 0.28f) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(RoyalGold.copy(alpha = (0.18f + beat.beatHit * 0.24f).coerceIn(0f, 0.44f)))
                    .border(0.9.dp, RoyalGold.copy(alpha = 0.92f), RoundedCornerShape(6.dp))
                    .padding(horizontal = 7.dp, vertical = 3.dp)
            ) {
                Text(
                    text = if (beat.beatHit > 0.65f) "HEAVY DROP" else "BEAT PULSE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = RoyalGold
                )
            }
        }
    }
}

private data class BeatSparkParticle(
    var xRatio: Float,
    var yOffset: Float,
    var vx: Float,
    var vy: Float,
    var alpha: Float,
    var sizeDp: Float,
    var isGold: Boolean
)

private data class BeatShockwave(
    var progress: Float,
    var strength: Float,
    var isGold: Boolean
)

@Composable
fun HydroBeatWaveVisualizer(
    beatState: State<AudioBeatFrame>,
    isPlaying: Boolean,
    barCount: Int = 44,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val peakCaps = remember { mutableStateListOf<Float>().apply { repeat(80) { add(0f) } } }
    val beatSparks = remember { mutableStateListOf<BeatSparkParticle>() }
    val shockwaves = remember { mutableStateListOf<BeatShockwave>() }
    var phaseRad by remember { mutableFloatStateOf(0f) }
    var lastShockwaveMs by remember { mutableStateOf(0L) }
    var prevBeatHit by remember { mutableFloatStateOf(0f) }

    // Single continuous 60/120fps physics tick loop (NEVER restarted per beatFrame!)
    LaunchedEffect(isPlaying) {
        if (!isPlaying) {
            beatSparks.clear()
            shockwaves.clear()
            prevBeatHit = 0f
            for (k in peakCaps.indices) peakCaps[k] = 0f
            return@LaunchedEffect
        }

        var lastNs = 0L
        while (true) {
            withFrameNanos { nowNs ->
                val dt = if (lastNs == 0L) 0.016f else ((nowNs - lastNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNs = nowNs
                val scale60 = dt * 60f
                val beatFrame = beatState.value

                val energyDrive = (beatFrame.overall * 0.14f + beatFrame.beatHit * 0.24f)
                phaseRad = (phaseRad + (0.07f + energyDrive) * scale60) % (2f * PI.toFloat())

                if (!compact) {
                    val nowMs = SystemClock.uptimeMillis()
                    val risingBeat = beatFrame.beatHit > 0.30f && beatFrame.beatHit >= prevBeatHit * 0.90f
                    if (risingBeat && (nowMs - lastShockwaveMs) > 125L) {
                        lastShockwaveMs = nowMs
                        if (shockwaves.size < 6) {
                            shockwaves.add(
                                BeatShockwave(
                                    progress = 0f,
                                    strength = beatFrame.beatHit.coerceIn(0.3f, 1f),
                                    isGold = beatFrame.beatHit > 0.54f
                                )
                            )
                        }
                        val sparkBurst = if (beatFrame.beatHit > 0.62f) 4 else 2
                        if (beatSparks.size < 30) {
                            repeat(sparkBurst) {
                                beatSparks.add(
                                    BeatSparkParticle(
                                        xRatio = 0.22f + Random.nextFloat() * 0.56f,
                                        yOffset = 0f,
                                        vx = (Random.nextFloat() - 0.5f) * 0.0024f,
                                        vy = 1.8f + beatFrame.beatHit * 3.6f + Random.nextFloat() * 1.2f,
                                        alpha = 0.96f,
                                        sizeDp = 1.6f + beatFrame.beatHit * 2.0f,
                                        isGold = beatFrame.beatHit > 0.50f || Random.nextBoolean()
                                    )
                                )
                            }
                        }
                    }
                    prevBeatHit = beatFrame.beatHit

                    val waveIt = shockwaves.listIterator()
                    while (waveIt.hasNext()) {
                        val sw = waveIt.next()
                        sw.progress += (0.036f + sw.strength * 0.022f) * scale60
                        if (sw.progress >= 1f) waveIt.remove()
                    }

                    val it = beatSparks.listIterator()
                    while (it.hasNext()) {
                        val p = it.next()
                        p.xRatio = (p.xRatio + p.vx * scale60).coerceIn(0.05f, 0.95f)
                        p.yOffset += p.vy * scale60
                        p.vy *= exp(-dt * 1.8f)
                        p.alpha -= 0.030f * scale60
                        if (p.alpha <= 0.02f) it.remove()
                    }
                }
            }
        }
    }

    Canvas(modifier = modifier) {
        val beatFrame = beatState.value
        val w = size.width
        val h = size.height
        val horizonY = if (compact) h * 0.90f else h * 0.64f
        val maxUpperH = if (compact) h * 0.86f else horizonY * 0.90f
        val maxReflectH = h - horizonY
        val beatPunch = (beatFrame.beatHit * 0.76f + beatFrame.bass * 0.34f).coerceIn(0f, 1.25f)

        // Adaptive bar count & capped bar width so fullscreen windows show more crisp bars instead of fat blocks!
        val effectiveBars = if (compact) barCount else (w / 14.dp.toPx()).toInt().coerceIn(34, 64)
        val slotW = w / effectiveBars.toFloat()
        val maxBarCapPx = if (compact) 4.dp.toPx() else 5.8.dp.toPx()
        val barW = min(slotW * 0.56f, maxBarCapPx).coerceAtLeast(1.8.dp.toPx())
        val centerIdx = (effectiveBars - 1) / 2f

        // 1. Dual Stage Aurora Spotlight Glow (bounded by height & width so never stretches awkwardly)
        if (!compact && (beatFrame.bass > 0.05f || beatFrame.beatHit > 0.05f)) {
            val focalSpan = min(w, h * 4.2f)
            val centerGlowR = (focalSpan * 0.42f) * (0.36f + beatPunch * 0.66f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        (if (beatFrame.beatHit > 0.42f) RoyalGold else HydroCyan).copy(
                            alpha = (0.10f + beatFrame.bass * 0.16f + beatFrame.beatHit * 0.34f).coerceIn(0f, 0.64f)
                        ),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.5f, horizonY),
                    radius = centerGlowR
                ),
                radius = centerGlowR,
                center = Offset(w * 0.5f, horizonY)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(OusiaIndigo.copy(alpha = (0.24f * beatFrame.mid).coerceIn(0f, 0.32f)), Color.Transparent),
                    center = Offset(w * 0.22f, horizonY * 0.58f),
                    radius = focalSpan * 0.24f
                ),
                radius = focalSpan * 0.24f,
                center = Offset(w * 0.22f, horizonY * 0.58f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(HydroCyan.copy(alpha = (0.20f * beatFrame.treble).coerceIn(0f, 0.28f)), Color.Transparent),
                    center = Offset(w * 0.78f, horizonY * 0.58f),
                    radius = focalSpan * 0.22f
                ),
                radius = focalSpan * 0.22f,
                center = Offset(w * 0.78f, horizonY * 0.58f)
            )
        }

        // 1b. Expanding Hydro-Gold Shockwave Rings bounded cleanly inside horizonY
        if (!compact) {
            val maxWaveRadius = min(w * 0.45f, horizonY * 1.95f)
            shockwaves.forEach { sw ->
                val ringRadius = (maxWaveRadius * 0.14f) + (maxWaveRadius * 0.86f * sw.progress * (0.75f + sw.strength * 0.30f))
                val ringAlpha = ((1f - sw.progress) * (0.36f + sw.strength * 0.48f)).coerceIn(0f, 0.85f)
                val ringColor = if (sw.isGold) RoyalGold else HydroCyan
                val arcHeight = (ringRadius * 0.42f).coerceAtMost(horizonY * 0.92f)
                drawArc(
                    color = ringColor.copy(alpha = ringAlpha),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(w * 0.5f - ringRadius, horizonY - arcHeight),
                    size = Size(ringRadius * 2f, arcHeight * 2f),
                    style = Stroke(width = (1.2f + (1f - sw.progress) * 2.2f * sw.strength).dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 2. Beat-Locked Dual Harmonic Liquid Waveform Ribbons
        if (!compact) {
            val samples = 96
            val upperWavePath = Path()
            val fillAreaPath = Path()
            val secondaryWavePath = Path()
            val waveAmp = (h * 0.03f) + maxUpperH * (0.07f + beatFrame.overall * 0.32f + beatFrame.beatHit * 0.62f)

            fillAreaPath.moveTo(0f, horizonY)
            for (i in 0..samples) {
                val nx = i.toFloat() / samples.toFloat()
                val x = nx * w
                val bellEnvelope = sin(nx * PI.toFloat()).coerceAtLeast(0f).pow(1.25f)
                val primaryHarmonic = abs(
                    sin(nx * 3.5f * PI.toFloat() + phaseRad * 1.2f) * 0.65f +
                        sin(nx * 8.0f * PI.toFloat() - phaseRad * 2.1f) * 0.35f
                )
                val secondaryHarmonic = abs(
                    sin(nx * 5.5f * PI.toFloat() - phaseRad * 1.5f) * 0.7f +
                        sin(nx * 11.0f * PI.toFloat() + phaseRad * 1.9f) * 0.3f
                )
                val y = horizonY - (primaryHarmonic * waveAmp * bellEnvelope)
                val yAlt = horizonY - (secondaryHarmonic * waveAmp * 0.64f * bellEnvelope)

                if (i == 0) {
                    upperWavePath.moveTo(x, y)
                    secondaryWavePath.moveTo(x, yAlt)
                } else {
                    upperWavePath.lineTo(x, y)
                    secondaryWavePath.lineTo(x, yAlt)
                }
                fillAreaPath.lineTo(x, y)
            }
            fillAreaPath.lineTo(w, horizonY)
            fillAreaPath.close()

            drawPath(
                path = fillAreaPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        (if (beatFrame.beatHit > 0.40f) RoyalGold else HydroCyan).copy(
                            alpha = (0.14f + beatFrame.beatHit * 0.26f).coerceIn(0f, 0.44f)
                        ),
                        OusiaIndigo.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    startY = horizonY - waveAmp,
                    endY = horizonY
                )
            )
            drawPath(
                path = secondaryWavePath,
                color = PneumaIce.copy(alpha = (0.24f + beatFrame.mid * 0.24f).coerceIn(0.2f, 0.5f)),
                style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
            drawPath(
                path = upperWavePath,
                brush = Brush.horizontalGradient(
                    if (beatFrame.beatHit > 0.38f) {
                        listOf(HydroCyan.copy(alpha = 0.72f), RoyalGold, Color.White, RoyalGold, HydroCyan.copy(alpha = 0.72f))
                    } else {
                        listOf(HydroCyan.copy(alpha = 0.55f), PneumaIce.copy(alpha = 0.85f), HydroCyan.copy(alpha = 0.55f))
                    }
                ),
                style = Stroke(width = (1.3f + beatFrame.beatHit * 2.2f).dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }

        // 3. Symmetrical Beat-Synced Spectrum Bars + Mirrored Water Reflection
        for (i in 0 until effectiveBars) {
            val distFromCenter = abs(i - centerIdx) / centerIdx.coerceAtLeast(1f)
            val bandEnergy = when {
                distFromCenter < 0.38f -> (beatFrame.bass * 0.58f) + (beatFrame.beatHit * 0.72f)
                distFromCenter < 0.72f -> (beatFrame.mid * 0.64f) + (beatFrame.bass * 0.18f) + (beatFrame.beatHit * 0.36f)
                else -> (beatFrame.treble * 0.84f) + (beatFrame.overall * 0.18f) + (beatFrame.beatHit * 0.16f)
            }
            val harmonicRipple = 0.82f + 0.18f * abs(sin(phaseRad * 1.1f + i * 0.55f))
            val level = if (isPlaying) {
                (0.04f + bandEnergy * harmonicRipple).coerceIn(0.04f, 1.0f)
            } else {
                0.04f
            }

            if (i < peakCaps.size) {
                val curCap = peakCaps[i]
                peakCaps[i] = if (level >= curCap) level else (curCap - 0.015f).coerceAtLeast(level)
            }

            val barH = maxUpperH * level
            val xLeft = i * slotW + (slotW - barW) * 0.5f
            val topY = horizonY - barH

            val barBrush = Brush.verticalGradient(
                colors = if (level > 0.66f || (distFromCenter < 0.40f && beatFrame.beatHit > 0.36f)) {
                    listOf(Color.White, RoyalGold, HydroCyan)
                } else {
                    listOf(PneumaIce, HydroCyan, Color(0xFF1D4ED8))
                },
                startY = topY,
                endY = horizonY
            )

            drawRoundRect(
                brush = barBrush,
                topLeft = Offset(xLeft, topY),
                size = Size(barW, barH.coerceAtLeast(2.dp.toPx())),
                cornerRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
            )

            if (!compact) {
                val reflectH = (barH * 0.44f).coerceAtMost(maxReflectH * 0.92f)
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            (if (beatFrame.beatHit > 0.38f) RoyalGold else HydroCyan).copy(alpha = 0.34f),
                            Color.Transparent
                        ),
                        startY = horizonY,
                        endY = horizonY + reflectH
                    ),
                    topLeft = Offset(xLeft, horizonY + 1.dp.toPx()),
                    size = Size(barW, reflectH.coerceAtLeast(1.5.dp.toPx())),
                    cornerRadius = CornerRadius(barW * 0.4f, barW * 0.4f)
                )

                if (i < peakCaps.size && peakCaps[i] > 0.10f) {
                    val capY = horizonY - (maxUpperH * peakCaps[i]) - 3.5.dp.toPx()
                    drawRoundRect(
                        color = RoyalGold.copy(alpha = 0.96f),
                        topLeft = Offset(xLeft, capY),
                        size = Size(barW, 2.2.dp.toPx()),
                        cornerRadius = CornerRadius(1.dp.toPx(), 1.dp.toPx())
                    )
                }
            }
        }

        // 4. Luminous Waterline + Beat Droplet Sparks
        if (!compact) {
            drawLine(
                brush = Brush.horizontalGradient(
                    listOf(
                        Color.Transparent,
                        HydroCyan.copy(alpha = (0.55f + beatFrame.beatHit * 0.35f).coerceIn(0f, 1f)),
                        RoyalGold.copy(alpha = (0.45f + beatFrame.beatHit * 0.55f).coerceIn(0f, 1f)),
                        HydroCyan.copy(alpha = (0.55f + beatFrame.beatHit * 0.35f).coerceIn(0f, 1f)),
                        Color.Transparent
                    )
                ),
                start = Offset(0f, horizonY),
                end = Offset(w, horizonY),
                strokeWidth = (1.0f + beatFrame.beatHit * 1.1f).dp.toPx()
            )
            beatSparks.forEach { p ->
                val sx = p.xRatio * w
                val sy = (horizonY - p.yOffset * density).coerceIn(2f, horizonY)
                drawCircle(
                    color = (if (p.isGold) RoyalGold else PneumaIce).copy(alpha = p.alpha.coerceIn(0f, 1f)),
                    radius = p.sizeDp.dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        }
    }
}

@Composable
fun HydroVinylDisc(
    isPlaying: Boolean,
    beatState: State<AudioBeatFrame>,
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
        val beat = beatState.value
        val beatIntensity = beat.beatHit
        val bassIntensity = beat.bass
        val r = size.minDimension / 2f
        val center = Offset(size.width / 2f, size.height / 2f)
        val beatPulseScale = if (isPlaying) 1f + (beatIntensity * 0.088f + bassIntensity * 0.035f) else 1f

        val haloAlpha = if (isPlaying) (0.18f + bassIntensity * 0.28f + beatIntensity * 0.38f).coerceIn(0.14f, 0.74f) else 0.12f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    (if (beatIntensity > 0.40f) RoyalGold else HydroCyan).copy(alpha = haloAlpha),
                    Color.Transparent
                ),
                center = center,
                radius = r
            ),
            radius = r,
            center = center
        )

        if (isPlaying && beatIntensity > 0.24f) {
            drawCircle(
                color = RoyalGold.copy(alpha = beatIntensity * 0.72f),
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
            for (i in 1..4) {
                drawCircle(
                    color = HydroCyan.copy(alpha = 0.14f + bassIntensity * 0.14f),
                    radius = discR * (0.46f + i * 0.11f),
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )
            }
            drawArc(
                color = RoyalGold.copy(alpha = 0.85f),
                startAngle = 25f,
                sweepAngle = 55f,
                useCenter = false,
                topLeft = Offset(center.x - discR * 0.78f, center.y - discR * 0.78f),
                size = Size(discR * 1.56f, discR * 1.56f),
                style = Stroke(width = 2.dp.toPx())
            )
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
