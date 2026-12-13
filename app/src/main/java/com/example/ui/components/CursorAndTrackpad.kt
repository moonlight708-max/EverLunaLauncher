package com.example.ui.components

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SwapVert
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.LauncherSettingsState
import com.example.model.CursorShape
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure-code Crystalline Light Audio Engine:
 * Replaces harsh noise/thunder with luminous crystal bells, celestial harp arpeggios,
 * harmonic prism chimes, and dawn supernova chords.
 */
private object CursorClickAudioEngine {
    private const val SAMPLE_RATE = 44100
    private val executor = Executors.newSingleThreadExecutor()
    private var leftSlot = 0

    private val leftTracks: List<AudioTrack?> by lazy {
        listOf(1318.51, 1396.91).map { rootHz ->
            createStaticTrack(
                buildCrystalTapSamples(
                    durationMs = 120,
                    baseHz = rootHz,
                    secondHz = rootHz * 1.5,
                    amplitude = 0.56
                )
            )
        }
    }

    private val rightTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildTwoNoteChimeSamples(
                durationMs = 175,
                firstHz = 1174.66,
                secondHz = 1760.0,
                amplitude = 0.60
            )
        )
    }

    private val summonTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildCelestialHarpArpeggioSamples(
                durationMs = 820,
                notesHz = listOf(523.25, 659.25, 783.99, 987.77, 1174.66, 1567.98),
                noteSpacingSec = 0.055,
                amplitude = 0.72
            )
        )
    }

    private val dismissTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildCelestialHarpArpeggioSamples(
                durationMs = 540,
                notesHz = listOf(1567.98, 1174.66, 987.77, 659.25),
                noteSpacingSec = 0.055,
                amplitude = 0.64
            )
        )
    }

    private val tier1ReadyTrack: AudioTrack? by lazy {
        createStaticTrack(buildChargeTierChimeSamples(baseHz = 1046.50, endHz = 1567.98))
    }

    private val tier2ReadyTrack: AudioTrack? by lazy {
        createStaticTrack(buildChargeTierChimeSamples(baseHz = 1318.51, endHz = 1975.53))
    }

    private val tier3ReadyTrack: AudioTrack? by lazy {
        createStaticTrack(buildChargeTierChimeSamples(baseHz = 1567.98, endHz = 2637.02))
    }

    private val radianceTier1Track: AudioTrack? by lazy {
        createStaticTrack(
            buildLightRadianceChordSamples(
                durationMs = 1380,
                chordHz = listOf(261.63, 392.00, 523.25, 659.25, 783.99, 1046.50),
                amplitude = 0.78
            )
        )
    }

    private val radianceTier2Track: AudioTrack? by lazy {
        createStaticTrack(
            buildLightRadianceChordSamples(
                durationMs = 1680,
                chordHz = listOf(293.66, 440.00, 587.33, 739.99, 880.00, 1174.66, 1479.98),
                amplitude = 0.84
            )
        )
    }

    private val radianceTier3Track: AudioTrack? by lazy {
        createStaticTrack(
            buildLightRadianceChordSamples(
                durationMs = 2020,
                chordHz = listOf(329.63, 493.88, 659.25, 830.61, 987.77, 1318.51, 1661.22, 1975.53),
                amplitude = 0.88
            )
        )
    }

    private fun buildCrystalTapSamples(
        durationMs: Int,
        baseHz: Double,
        secondHz: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val atk = (t / 0.0025).coerceIn(0.0, 1.0)
            val env = atk * exp(-t * 42.0) * (if (norm > 0.82) (1.0 - norm) / 0.18 else 1.0)
            val bell = sin(2.0 * PI * baseHz * t) * 0.56 +
                sin(2.0 * PI * secondHz * t) * 0.28 +
                sin(2.0 * PI * (baseHz * 2.0) * t) * 0.16 * exp(-t * 68.0)
            val sample = (tanh(bell * env * 1.25) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildTwoNoteChimeSamples(
        durationMs: Int,
        firstHz: Double,
        secondHz: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val tail = if (norm > 0.84) ((1.0 - norm) / 0.16).coerceIn(0.0, 1.0) else 1.0
            val env1 = (t / 0.003).coerceIn(0.0, 1.0) * exp(-t * 28.0)
            val dt2 = t - 0.038
            val env2 = if (dt2 > 0.0) (dt2 / 0.003).coerceIn(0.0, 1.0) * exp(-dt2 * 24.0) else 0.0
            val tone = (sin(2.0 * PI * firstHz * t) * 0.45 + sin(2.0 * PI * firstHz * 2.0 * t) * 0.14) * env1 +
                (sin(2.0 * PI * secondHz * t) * 0.52 + sin(2.0 * PI * secondHz * 2.0 * t) * 0.16) * env2
            val sample = (tanh(tone * tail * 1.2) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildCelestialHarpArpeggioSamples(
        durationMs: Int,
        notesHz: List<Double>,
        noteSpacingSec: Double,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val tail = if (norm > 0.80) ((1.0 - norm) / 0.20).coerceIn(0.0, 1.0) else 1.0
            var mix = 0.0
            notesHz.forEachIndexed { idx, freq ->
                val dt = t - idx * noteSpacingSec
                if (dt >= 0.0) {
                    val atk = (dt / 0.006).coerceIn(0.0, 1.0)
                    val dec = exp(-dt * 4.8)
                    val note = sin(2.0 * PI * freq * dt) * 0.34 +
                        sin(2.0 * PI * (freq * 2.0) * dt) * 0.12 * exp(-dt * 9.0) +
                        sin(2.0 * PI * (freq * 3.0) * dt) * 0.05 * exp(-dt * 15.0)
                    mix += note * atk * dec
                }
            }
            val sample = (tanh(mix * tail * 1.15) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildChargeTierChimeSamples(
        baseHz: Double,
        endHz: Double
    ): ShortArray {
        val durationMs = 175
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val env = (norm / 0.06).coerceIn(0.0, 1.0) * exp(-norm * 5.2)
            val freq = baseHz + (endHz - baseHz) * (norm * 0.45)
            val bell = sin(2.0 * PI * freq * t) * 0.46 +
                sin(2.0 * PI * (freq * 1.5) * t) * 0.24 +
                sin(2.0 * PI * (freq * 2.0) * t) * 0.12
            val sample = (tanh(bell * env * 1.18) * 0.62 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun buildLightRadianceChordSamples(
        durationMs: Int,
        chordHz: List<Double>,
        amplitude: Double
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val tail = if (norm > 0.78) ((1.0 - norm) / 0.22).coerceIn(0.0, 1.0) else 1.0

            // Warm rising optical bloom + pure harmonic chord shimmer
            val warmSubEnv = (t / 0.025).coerceIn(0.0, 1.0) * exp(-t * 3.8)
            val warmSub = sin(2.0 * PI * 130.81 * t) * 0.24 * warmSubEnv

            var chordMix = 0.0
            chordHz.forEachIndexed { idx, freq ->
                val onset = idx * 0.022
                val dt = t - onset
                if (dt >= 0.0) {
                    val atk = (dt / 0.012).coerceIn(0.0, 1.0)
                    val dec = exp(-dt * (2.2 + idx * 0.22))
                    val chorus = 1.0 + 0.0022 * sin(2.0 * PI * 4.5 * t + idx)
                    val partial = sin(2.0 * PI * freq * chorus * dt) * 0.26 +
                        sin(2.0 * PI * (freq * 2.0) * dt) * 0.09 * exp(-dt * 4.2)
                    chordMix += partial * atk * dec
                }
            }
            val shimmerEnv = (t / 0.04).coerceIn(0.0, 1.0) * exp(-t * 2.9)
            val shimmerSweepHz = 1280.0 + 960.0 * sin(norm * PI * 0.5)
            val shimmerAir = (sin(2.0 * PI * shimmerSweepHz * t) * 0.09 + sin(2.0 * PI * (shimmerSweepHz * 1.25) * t) * 0.06) * shimmerEnv

            val combined = (warmSub + chordMix + shimmerAir) * tail
            val sample = (tanh(combined * 1.16) * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        return runCatching {
            val bytes = samples.size * 2
            val attrsBuilder = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                attrsBuilder.setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
            }
            val attrs = attrsBuilder.build()
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            AudioTrack.Builder()
                .setAudioAttributes(attrs)
                .setAudioFormat(format)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(bytes)
                .build().apply {
                    write(samples, 0, samples.size)
                }
        }.getOrNull()
    }

    private fun triggerTrack(track: AudioTrack?) {
        executor.execute {
            runCatching {
                track?.let { t ->
                    if (t.state != AudioTrack.STATE_INITIALIZED) return@let
                    if (t.playState != AudioTrack.PLAYSTATE_STOPPED) {
                        t.stop()
                    }
                    t.reloadStaticData()
                    t.play()
                }
            }
        }
    }

    fun playLeftClick() {
        if (leftTracks.isEmpty()) return
        val idx = leftSlot % leftTracks.size
        leftSlot++
        triggerTrack(leftTracks[idx])
    }

    fun playRightClick() = triggerTrack(rightTrack)

    fun playTrackpadSummon() = triggerTrack(summonTrack)

    fun playTrackpadDismiss() = triggerTrack(dismissTrack)

    fun playChargeTierUp(tier: Int) {
        when (tier) {
            1 -> triggerTrack(tier1ReadyTrack)
            2 -> triggerTrack(tier2ReadyTrack)
            else -> triggerTrack(tier3ReadyTrack)
        }
    }

    fun playLightRadianceSkill(powerLevel: Float) {
        when {
            powerLevel >= 2.35f -> triggerTrack(radianceTier3Track)
            powerLevel >= 1.55f -> triggerTrack(radianceTier2Track)
            else -> triggerTrack(radianceTier1Track)
        }
    }
}

/**
 * Inspects the Compose semantics tree of [desktopRootView] in reverse draw order
 * to determine the authentic PC cursor shape at physical screen coordinates ([xPx], [yPx]).
 */
fun detectCursorShapeAt(desktopRootView: ViewGroup?, xPx: Float, yPx: Float): CursorShape {
    val root = (desktopRootView?.getChildAt(0) as? RootForTest) ?: return CursorShape.ARROW
    val rootNode = runCatching { root.semanticsOwner.unmergedRootSemanticsNode }.getOrNull()
        ?: return CursorShape.ARROW
    return hitTestSemanticsNode(rootNode, Offset(xPx, yPx)) ?: CursorShape.ARROW
}

private fun hitTestSemanticsNode(node: SemanticsNode, point: Offset): CursorShape? {
    val children = node.children
    for (i in children.indices.reversed()) {
        val childResult = hitTestSemanticsNode(children[i], point)
        if (childResult != null) return childResult
    }

    val bounds = node.boundsInRoot
    if (bounds.width <= 0f || bounds.height <= 0f || !bounds.contains(point)) return null

    val cfg = node.config
    cfg.getOrNull(CursorShapeOverrideKey)?.let { return it }

    val isDisabled = cfg.contains(SemanticsProperties.Disabled)
    if (!isDisabled) {
        if (cfg.contains(SemanticsActions.SetText) || cfg.contains(SemanticsProperties.EditableText)) {
            return CursorShape.TEXT
        }
        if (cfg.contains(SemanticsActions.OnClick) ||
            cfg.contains(SemanticsActions.OnLongClick) ||
            cfg.contains(SemanticsProperties.Role)
        ) {
            return CursorShape.HAND
        }
    }

    if (cfg.getOrNull(IsCursorOccludingKey) == true) {
        return CursorShape.ARROW
    }
    return null
}

object PcTouchInjector {

    fun dispatchClick(target: View?, xPx: Float, yPx: Float) {
        if (target == null) return
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        val up = MotionEvent.obtain(downTime, downTime + 24L, MotionEvent.ACTION_UP, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(down)
        target.dispatchTouchEvent(up)
        down.recycle()
        up.recycle()
    }

    fun dispatchRightClickLongPress(target: View?, xPx: Float, yPx: Float, scope: CoroutineScope) {
        if (target == null) return
        scope.launch {
            val downTime = SystemClock.uptimeMillis()
            val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            target.dispatchTouchEvent(down)
            down.recycle()

            delay(ViewConfiguration.getLongPressTimeout().toLong() + 90L)

            val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, xPx, yPx, 0).apply {
                source = InputDevice.SOURCE_TOUCHSCREEN
            }
            target.dispatchTouchEvent(up)
            up.recycle()
        }
    }

    fun dispatchDown(target: View?, xPx: Float, yPx: Float): Long {
        if (target == null) return 0L
        val downTime = SystemClock.uptimeMillis()
        val down = MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(down)
        down.recycle()
        return downTime
    }

    fun dispatchMove(target: View?, downTime: Long, xPx: Float, yPx: Float) {
        if (target == null || downTime == 0L) return
        val move = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_MOVE, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(move)
        move.recycle()
    }

    fun dispatchUp(target: View?, downTime: Long, xPx: Float, yPx: Float) {
        if (target == null || downTime == 0L) return
        val up = MotionEvent.obtain(downTime, SystemClock.uptimeMillis(), MotionEvent.ACTION_UP, xPx, yPx, 0).apply {
            source = InputDevice.SOURCE_TOUCHSCREEN
        }
        target.dispatchTouchEvent(up)
        up.recycle()
    }
}

@Composable
fun CursorAndTrackpadLayer(
    settings: LauncherSettingsState,
    desktopRootView: ViewGroup?,
    onToggleTrackpad: (Boolean) -> Unit,
    onResizeTrackpad: (Float, Float) -> Unit,
    onTriggerShockwave: (Float, Float, Float) -> Unit = { _, _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenWidthPx = with(density) { maxWidth.toPx() }.coerceAtLeast(100f)
        val screenHeightPx = with(density) { maxHeight.toPx() }.coerceAtLeast(100f)
        val screenWidthDp = maxWidth.value
        val screenHeightDp = maxHeight.value

        var cursorXpx by remember { mutableFloatStateOf(screenWidthPx * 0.5f) }
        var cursorYpx by remember { mutableFloatStateOf(screenHeightPx * 0.45f) }
        var cursorVelX by remember { mutableFloatStateOf(0f) }
        var cursorVelY by remember { mutableFloatStateOf(0f) }
        var cursorShape by remember { mutableStateOf(CursorShape.ARROW) }
        var isCursorHolding by remember { mutableStateOf(false) }
        var clickRippleToken by remember { mutableIntStateOf(0) }
        var clickRippleColor by remember { mutableStateOf(LightFormOneColors.SolarGold) }
        var skillChargeProgress by remember { mutableFloatStateOf(0f) }
        val shockwaveFxProgress = remember { Animatable(1f) }
        var shockwaveFxToken by remember { mutableIntStateOf(0) }
        var shockwavePowerLevel by remember { mutableFloatStateOf(1f) }
        var shockwaveAnchorPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }

        // Trackpad floating position in dp
        var padXDp by remember { mutableFloatStateOf((screenWidthDp - settings.trackpadWidthDp - 16f).coerceAtLeast(0f)) }
        var padYDp by remember { mutableFloatStateOf((screenHeightDp - settings.trackpadHeightDp - 56f).coerceAtLeast(0f)) }

        // Trackpad & Cursor appear/disappear transition + distinct Light FX states
        var hasInitializedToggle by remember { mutableStateOf(false) }
        var lastKnownTrackpadEnabled by remember { mutableStateOf(settings.isTrackpadEnabled) }
        val trackpadPresence = remember { Animatable(if (settings.isTrackpadEnabled) 1f else 0f) }
        val trackpadScreenFxProgress = remember { Animatable(1f) }
        var trackpadIsAppearing by remember { mutableStateOf(settings.isTrackpadEnabled) }
        var trackpadFxToken by remember { mutableIntStateOf(0) }

        val shouldShowCursor = settings.isCursorVisible && settings.isTrackpadEnabled
        var hasInitializedCursorToggle by remember { mutableStateOf(false) }
        var lastKnownCursorVisible by remember { mutableStateOf(shouldShowCursor) }
        val cursorPresence = remember { Animatable(if (shouldShowCursor) 1f else 0f) }
        val cursorScreenFxProgress = remember { Animatable(1f) }
        var cursorIsAppearing by remember { mutableStateOf(shouldShowCursor) }
        var cursorFxToken by remember { mutableIntStateOf(0) }
        var cursorFxAnchorPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }

        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(0f, (screenWidthDp - settings.trackpadWidthDp).coerceAtLeast(0f))
            padYDp = padYDp.coerceIn(0f, (screenHeightDp - settings.trackpadHeightDp).coerceAtLeast(0f))
        }

        // Orchestrate trackpad appear/vanish animation, Solar Prism Aperture FX, and crystal harp audio
        LaunchedEffect(settings.isTrackpadEnabled) {
            if (!hasInitializedToggle) {
                hasInitializedToggle = true
                lastKnownTrackpadEnabled = settings.isTrackpadEnabled
                trackpadPresence.snapTo(if (settings.isTrackpadEnabled) 1f else 0f)
                return@LaunchedEffect
            }
            if (lastKnownTrackpadEnabled == settings.isTrackpadEnabled) return@LaunchedEffect
            lastKnownTrackpadEnabled = settings.isTrackpadEnabled

            val appearing = settings.isTrackpadEnabled
            trackpadIsAppearing = appearing
            trackpadFxToken++

            if (settings.cursorSoundEnabled) {
                if (appearing) {
                    CursorClickAudioEngine.playTrackpadSummon()
                } else {
                    CursorClickAudioEngine.playTrackpadDismiss()
                }
            }

            if (settings.cursorAnimationEnabled) {
                launch {
                    trackpadScreenFxProgress.snapTo(0f)
                    trackpadScreenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (appearing) 940 else 640,
                            easing = LinearEasing
                        )
                    )
                }
            } else {
                trackpadScreenFxProgress.snapTo(1f)
            }

            if (!settings.cursorAnimationEnabled) {
                trackpadPresence.snapTo(if (appearing) 1f else 0f)
                return@LaunchedEffect
            }

            if (appearing) {
                trackpadPresence.snapTo(0.01f)
                delay(90L)
                trackpadPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 270f)
                )
            } else {
                trackpadPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
                )
            }
        }

        // Orchestrate cursor appear/vanish animation & Dawnbeam Pillar FX
        LaunchedEffect(shouldShowCursor) {
            if (!hasInitializedCursorToggle) {
                hasInitializedCursorToggle = true
                lastKnownCursorVisible = shouldShowCursor
                cursorPresence.snapTo(if (shouldShowCursor) 1f else 0f)
                return@LaunchedEffect
            }
            if (lastKnownCursorVisible == shouldShowCursor) return@LaunchedEffect
            lastKnownCursorVisible = shouldShowCursor

            cursorIsAppearing = shouldShowCursor
            cursorFxAnchorPx = Offset(cursorXpx, cursorYpx)
            cursorFxToken++

            if (settings.cursorAnimationEnabled) {
                launch {
                    cursorScreenFxProgress.snapTo(0f)
                    cursorScreenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (shouldShowCursor) 920 else 960,
                            easing = LinearEasing
                        )
                    )
                }
            } else {
                cursorScreenFxProgress.snapTo(1f)
            }

            if (!settings.cursorAnimationEnabled) {
                cursorPresence.snapTo(if (shouldShowCursor) 1f else 0f)
                return@LaunchedEffect
            }

            if (shouldShowCursor) {
                cursorPresence.snapTo(0.01f)
                delay(95L)
                cursorPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.48f, stiffness = 310f)
                )
            } else {
                cursorPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 250, easing = FastOutSlowInEasing)
                )
            }
        }

        // Continuously sample hover target shape while cursor is visible
        LaunchedEffect(settings.isCursorVisible, settings.isTrackpadEnabled) {
            if (!settings.isCursorVisible || !settings.isTrackpadEnabled) return@LaunchedEffect
            while (true) {
                cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                delay(65L)
            }
        }

        val padCenterPxNow = Offset(
            x = (padXDp + settings.trackpadWidthDp * 0.5f) * density.density,
            y = (padYDp + settings.trackpadHeightDp * 0.5f) * density.density
        )

        if (settings.isTrackpadEnabled || trackpadPresence.value > 0.015f) {
            VirtualTrackpadOverlay(
                xDp = padXDp,
                yDp = padYDp,
                widthDp = settings.trackpadWidthDp,
                heightDp = settings.trackpadHeightDp,
                presence = trackpadPresence.value,
                isAppearing = trackpadIsAppearing,
                animationsEnabled = settings.cursorAnimationEnabled,
                cursorShape = cursorShape,
                sensitivity = settings.cursorSensitivity,
                onMovePad = { dxDp, dyDp, currentW, currentH ->
                    padXDp = (padXDp + dxDp).coerceIn(0f, (screenWidthDp - currentW).coerceAtLeast(0f))
                    padYDp = (padYDp + dyDp).coerceIn(0f, (screenHeightDp - currentH).coerceAtLeast(0f))
                },
                onResizePad = { newW, newH ->
                    onResizeTrackpad(newW, newH)
                },
                onMoveCursor = { dxPx, dyPx, activeDownTime ->
                    cursorXpx = (cursorXpx + dxPx).coerceIn(0f, (screenWidthPx - 1f).coerceAtLeast(0f))
                    cursorYpx = (cursorYpx + dyPx).coerceIn(0f, (screenHeightPx - 1f).coerceAtLeast(0f))
                    cursorVelX = dxPx
                    cursorVelY = dyPx
                    cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                    if (activeDownTime != 0L) {
                        PcTouchInjector.dispatchMove(desktopRootView, activeDownTime, cursorXpx, cursorYpx)
                    }
                },
                onLeftClick = {
                    clickRippleColor = LightFormOneColors.PrismCyan
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchClick(desktopRootView, cursorXpx, cursorYpx)
                },
                onRightClick = {
                    clickRippleColor = LightFormOneColors.SolarGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playRightClick()
                    PcTouchInjector.dispatchRightClickLongPress(desktopRootView, cursorXpx, cursorYpx, scope)
                },
                onLeftButtonDown = {
                    clickRippleColor = LightFormOneColors.SolarGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onLeftButtonUp = { downTime ->
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, cursorYpx)
                },
                onScrollStart = {
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onScrollMove = { downTime, offsetY ->
                    val targetY = (cursorYpx + offsetY).coerceIn(4f, screenHeightPx - 4f)
                    PcTouchInjector.dispatchMove(desktopRootView, downTime, cursorXpx, targetY)
                },
                onScrollEnd = { downTime, offsetY ->
                    val targetY = (cursorYpx + offsetY).coerceIn(4f, screenHeightPx - 4f)
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, targetY)
                },
                onHoldingChanged = { isCursorHolding = it },
                onHideTrackpad = { onToggleTrackpad(false) },
                onSkillChargeChanged = { skillChargeProgress = it },
                onSkillTierReached = { tier ->
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playChargeTierUp(tier)
                },
                onReleaseShockwaveSkill = { powerLevel ->
                    skillChargeProgress = 0f
                    val clampedPower = powerLevel.coerceIn(1f, 3f)
                    shockwaveAnchorPx = Offset(cursorXpx, cursorYpx)
                    shockwavePowerLevel = clampedPower
                    shockwaveFxToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLightRadianceSkill(clampedPower)
                    onTriggerShockwave(cursorXpx, cursorYpx, clampedPower)
                    scope.launch {
                        shockwaveFxProgress.snapTo(0f)
                        shockwaveFxProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = (1420 + ((clampedPower - 1f) * 280)).toInt(),
                                easing = LinearEasing
                            )
                        )
                    }
                }
            )
        } else {
            LaunchedEffect(Unit) {
                isCursorHolding = false
                skillChargeProgress = 0f
            }
        }

        // Distinct Screen-Wide Solar Prism Aperture (Trackpad Appear / Dismiss)
        if (settings.cursorAnimationEnabled && trackpadScreenFxProgress.value < 1f) {
            TrackpadScreenLightOverlay(
                progress = trackpadScreenFxProgress.value,
                isAppear = trackpadIsAppearing,
                fxToken = trackpadFxToken,
                padCenterPx = padCenterPxNow
            )
        }

        // Distinct Screen-Wide Descending Dawnbeam Pillar & Chromatic Interference (Cursor Appear / Dismiss)
        if (settings.cursorAnimationEnabled && cursorScreenFxProgress.value < 1f) {
            CursorScreenLightOverlay(
                progress = cursorScreenFxProgress.value,
                isAppear = cursorIsAppearing,
                fxToken = cursorFxToken,
                cursorPosPx = cursorFxAnchorPx
            )
        }

        // Full-Screen Light Radiance Burst Supernova (100%..300% Hold Charge Release)
        if (shockwaveFxProgress.value < 1f) {
            LightRadianceSkillOverlay(
                progress = shockwaveFxProgress.value,
                fxToken = shockwaveFxToken,
                originPx = shockwaveAnchorPx,
                powerLevel = shockwavePowerLevel
            )
        }

        if (shouldShowCursor || cursorPresence.value > 0.015f) {
            PcCursorOverlay(
                xPx = cursorXpx,
                yPx = cursorYpx,
                velX = cursorVelX,
                velY = cursorVelY,
                shape = cursorShape,
                isHolding = isCursorHolding,
                rippleToken = clickRippleToken,
                rippleColor = clickRippleColor,
                animationsEnabled = settings.cursorAnimationEnabled,
                presence = cursorPresence.value,
                isAppearing = cursorIsAppearing,
                skillCharge = skillChargeProgress
            )
        }
    }
}

private data class PadLightRipple(
    val x: Float,
    val y: Float,
    val bornAtMs: Long,
    val isGold: Boolean,
    val radius: Float
)

@Composable
private fun VirtualTrackpadOverlay(
    xDp: Float,
    yDp: Float,
    widthDp: Float,
    heightDp: Float,
    presence: Float,
    isAppearing: Boolean,
    animationsEnabled: Boolean,
    cursorShape: CursorShape,
    sensitivity: Float,
    onMovePad: (Float, Float, Float, Float) -> Unit,
    onResizePad: (Float, Float) -> Unit,
    onMoveCursor: (dxPx: Float, dyPx: Float, activeDragDownTime: Long) -> Unit,
    onLeftClick: () -> Unit,
    onRightClick: () -> Unit,
    onLeftButtonDown: () -> Long,
    onLeftButtonUp: (Long) -> Unit,
    onScrollStart: () -> Long,
    onScrollMove: (Long, Float) -> Unit,
    onScrollEnd: (Long, Float) -> Unit,
    onHoldingChanged: (Boolean) -> Unit,
    onHideTrackpad: () -> Unit,
    onSkillChargeChanged: (Float) -> Unit,
    onSkillTierReached: (Int) -> Unit,
    onReleaseShockwaveSkill: (Float) -> Unit
) {
    val density = LocalDensity.current
    val trackpadScope = rememberCoroutineScope()
    var liveWidthDp by remember(widthDp) { mutableFloatStateOf(widthDp) }
    var liveHeightDp by remember(heightDp) { mutableFloatStateOf(heightDp) }
    var isDragClickHeld by remember { mutableStateOf(false) }
    var isTouchpadHolding by remember { mutableStateOf(false) }
    var heldDownTime by remember { mutableLongStateOf(0L) }
    var lastTapUpTimeMs by remember { mutableLongStateOf(0L) }
    var activeTouchPos by remember { mutableStateOf<Offset?>(null) }
    val surfaceRipples = remember { mutableStateListOf<PadLightRipple>() }
    var surfaceFrameMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var lastRippleEmitPos by remember { mutableStateOf<Offset?>(null) }
    var isSkillCharging by remember { mutableStateOf(false) }
    var skillCharge by remember { mutableFloatStateOf(0f) }

    var padDragVelX by remember { mutableFloatStateOf(0f) }
    var isDraggingPad by remember { mutableStateOf(false) }
    val padDragTilt by animateFloatAsState(
        targetValue = if (animationsEnabled && isDraggingPad) (padDragVelX * 0.25f).coerceIn(-6.0f, 6.0f) else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 340f),
        label = "pad_drag_tilt"
    )
    var leftBtnPressed by remember { mutableStateOf(false) }
    val leftBtnScale by animateFloatAsState(
        targetValue = if (leftBtnPressed) 0.93f else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = 520f),
        label = "left_btn_scale"
    )

    val isHoldingNow = isDragClickHeld || isTouchpadHolding
    val solarGold = LightFormOneColors.SolarGold
    val prismCyan = LightFormOneColors.PrismCyan
    val opalRose = LightFormOneColors.OpalRose
    val dawnIvory = LightFormOneColors.DawnIvory

    val padInfinite = rememberInfiniteTransition(label = "trackpad_light")
    val padCycle by padInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pad_light_cycle"
    )
    val padPulse by padInfinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pad_light_pulse"
    )

    LaunchedEffect(surfaceRipples.size, animationsEnabled) {
        if (!animationsEnabled) {
            surfaceRipples.clear()
            return@LaunchedEffect
        }
        while (surfaceRipples.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                surfaceFrameMs = now
                surfaceRipples.removeAll { now - it.bornAtMs >= 440L }
            }
        }
    }

    LaunchedEffect(isHoldingNow) {
        onHoldingChanged(isHoldingNow)
    }

    DisposableEffect(Unit) {
        onDispose {
            if (heldDownTime != 0L) {
                onLeftButtonUp(heldDownTime)
                heldDownTime = 0L
            }
            onHoldingChanged(false)
            onSkillChargeChanged(0f)
        }
    }

    val chargePalette = shockwavePaletteForCharge(skillCharge)
    val shapeLabel = when {
        isSkillCharging && skillCharge >= 2.95f -> "MAX 300% ✦ Release!"
        isSkillCharging && skillCharge >= 2.0f -> "SOLAR ${(skillCharge * 100).toInt()}% ✦"
        isSkillCharging && skillCharge >= 1.0f -> "RADIANT ${(skillCharge * 100).toInt()}% ✦"
        isSkillCharging -> "Gathering ✦ ${(skillCharge * 100).toInt()}%"
        isHoldingNow -> "Dawn Hold • Drag"
        else -> when (cursorShape) {
            CursorShape.ARROW -> "Light Form I"
            CursorShape.HAND -> "Link / Click"
            CursorShape.TEXT -> "Text Input"
            CursorShape.MOVE -> "Move Window"
            CursorShape.RESIZE -> "Resize"
        }
    }

    Box(
        modifier = Modifier
            .offset {
                with(density) {
                    IntOffset(xDp.dp.toPx().roundToInt(), yDp.dp.toPx().roundToInt())
                }
            }
            .graphicsLayer {
                val p = presence.coerceIn(0f, 1.15f)
                alpha = presence.coerceIn(0f, 1f)
                cameraDistance = 14f * density.density
                if (isAppearing) {
                    val scale = 0.44f + 0.56f * p
                    scaleX = scale
                    scaleY = 0.36f + 0.64f * p
                    rotationX = (1f - p.coerceIn(0f, 1f)) * 20f
                    rotationZ = (1f - p.coerceIn(0f, 1f)) * -3.5f + padDragTilt
                    translationY = (1f - p) * with(density) { 22.dp.toPx() }
                } else {
                    val scale = 0.20f + 0.80f * p
                    scaleX = scale
                    scaleY = scale
                    rotationX = (1f - p.coerceIn(0f, 1f)) * -16f
                    rotationZ = padDragTilt
                    translationY = (1f - p) * with(density) { -20.dp.toPx() }
                }
            }
            .size(width = liveWidthDp.dp, height = liveHeightDp.dp)
            .shadow(22.dp, RoundedCornerShape(14.dp), ambientColor = solarGold, spotColor = prismCyan)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        LightFormOneColors.TwilightDeep.copy(alpha = 0.94f),
                        LightFormOneColors.TwilightMid.copy(alpha = 0.92f),
                        LightFormOneColors.TwilightAccent.copy(alpha = 0.94f)
                    )
                )
            )
            .border(
                width = if (isHoldingNow) 1.8.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    colors = if (isHoldingNow) {
                        listOf(dawnIvory, solarGold, prismCyan, solarGold)
                    } else {
                        listOf(solarGold, dawnIvory.copy(alpha = 0.88f), prismCyan, opalRose.copy(alpha = 0.85f))
                    }
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("virtual_trackpad")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Header Bar (Draggable + Size Controls + Hide)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(31.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF0D1936).copy(alpha = 0.96f),
                                Color(0xFF182A52).copy(alpha = 0.94f),
                                Color(0xFF231F44).copy(alpha = 0.96f)
                            )
                        )
                    )
                    .pointerInput(density.density) {
                        detectDragGestures(
                            onDragStart = { isDraggingPad = true },
                            onDragEnd = {
                                isDraggingPad = false
                                padDragVelX = 0f
                            },
                            onDragCancel = {
                                isDraggingPad = false
                                padDragVelX = 0f
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                padDragVelX = dragAmount.x
                                onMovePad(
                                    dragAmount.x / density.density,
                                    dragAmount.y / density.density,
                                    liveWidthDp,
                                    liveHeightDp
                                )
                            }
                        )
                    }
                    .padding(horizontal = 7.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        tint = if (isHoldingNow) solarGold else prismCyan,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = shapeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHoldingNow) solarGold else if (cursorShape == CursorShape.ARROW) dawnIvory else prismCyan,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                // Controls: Minus (-), Plus (+), Close
                Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 21.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF112144))
                            .border(0.8.dp, prismCyan.copy(alpha = 0.60f), RoundedCornerShape(5.dp))
                            .clickable {
                                val newW = (liveWidthDp - 28f).coerceIn(160f, 480f)
                                val newH = (liveHeightDp - 20f).coerceIn(120f, 350f)
                                liveWidthDp = newW
                                liveHeightDp = newH
                                onResizePad(newW, newH)
                            }
                            .testTag("trackpad_size_minus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Shrink Trackpad",
                            tint = prismCyan,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 21.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF282012))
                            .border(0.8.dp, solarGold.copy(alpha = 0.70f), RoundedCornerShape(5.dp))
                            .clickable {
                                val newW = (liveWidthDp + 28f).coerceIn(160f, 480f)
                                val newH = (liveHeightDp + 20f).coerceIn(120f, 350f)
                                liveWidthDp = newW
                                liveHeightDp = newH
                                onResizePad(newW, newH)
                            }
                            .testTag("trackpad_size_plus")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Enlarge Trackpad",
                            tint = solarGold,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(1.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.11f))
                            .border(0.7.dp, solarGold.copy(alpha = 0.45f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onHideTrackpad)
                            .testTag("trackpad_hide_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide Trackpad", tint = dawnIvory, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Luminous Dawn-Prism Accent Divider
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.4.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(
                                prismCyan.copy(alpha = 0.85f),
                                dawnIvory.copy(alpha = 0.95f),
                                solarGold.copy(alpha = 0.95f),
                                opalRose.copy(alpha = 0.82f),
                                prismCyan.copy(alpha = 0.85f)
                            )
                        )
                    )
            )

            // Middle Touch Surface + Right Scroll Strip
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Touchpad Surface
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                colors = if (isHoldingNow) {
                                    listOf(
                                        Color(0xFF423415).copy(alpha = 0.92f),
                                        Color(0xFF162447).copy(alpha = 0.95f),
                                        Color(0xFF0A1328).copy(alpha = 0.97f)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF1A2D58).copy(alpha = 0.90f),
                                        Color(0xFF0F1C3A).copy(alpha = 0.94f),
                                        Color(0xFF081022).copy(alpha = 0.96f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = if (isHoldingNow) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isHoldingNow) {
                                    listOf(solarGold, dawnIvory, prismCyan)
                                } else {
                                    listOf(prismCyan.copy(alpha = 0.65f), solarGold.copy(alpha = 0.68f))
                                }
                            ),
                            shape = RoundedCornerShape(10.dp)
                        )
                        .pointerInput(sensitivity, animationsEnabled) {
                            val slop = viewConfiguration.touchSlop * 1.35f
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                val downTimeMs = SystemClock.uptimeMillis()
                                var totalMoveDist = 0f
                                var lastPos = down.position
                                activeTouchPos = down.position
                                lastRippleEmitPos = down.position
                                if (animationsEnabled) {
                                    surfaceRipples.add(PadLightRipple(down.position.x, down.position.y, downTimeMs, isGold = true, radius = 15f))
                                }
                                var isHoldingThisGesture = false
                                var hadSecondFinger = false

                                val sinceLastTap = downTimeMs - lastTapUpTimeMs
                                val holdThresholdMs = if (sinceLastTap in 1L..260L) 75L else 230L

                                val holdJob = trackpadScope.launch {
                                    delay(holdThresholdMs)
                                    if (!hadSecondFinger && !isHoldingThisGesture && !isDragClickHeld && totalMoveDist <= slop) {
                                        isHoldingThisGesture = true
                                        isTouchpadHolding = true
                                        heldDownTime = onLeftButtonDown()
                                    }
                                }

                                try {
                                    while (true) {
                                        val event = awaitPointerEvent()
                                        val pressed = event.changes.filter { it.pressed }
                                        if (pressed.size >= 2) {
                                            hadSecondFinger = true
                                            holdJob.cancel()
                                        }
                                        if (pressed.isEmpty()) break

                                        val primary = event.changes.firstOrNull { it.id == down.id } ?: pressed.first()
                                        activeTouchPos = primary.position
                                        if (animationsEnabled) {
                                            val prevRipple = lastRippleEmitPos
                                            if (prevRipple == null || hypot((primary.position.x - prevRipple.x).toDouble(), (primary.position.y - prevRipple.y).toDouble()) >= 14.0) {
                                                lastRippleEmitPos = primary.position
                                                surfaceRipples.add(
                                                    PadLightRipple(
                                                        x = primary.position.x,
                                                        y = primary.position.y,
                                                        bornAtMs = SystemClock.uptimeMillis(),
                                                        isGold = (surfaceRipples.size % 2 == 0) || isHoldingThisGesture,
                                                        radius = 11f
                                                    )
                                                )
                                                if (surfaceRipples.size > 18) surfaceRipples.removeAt(0)
                                            }
                                        }
                                        val delta = primary.position - lastPos
                                        lastPos = primary.position
                                        val stepDist = hypot(delta.x.toDouble(), delta.y.toDouble()).toFloat()
                                        totalMoveDist += stepDist

                                        if (totalMoveDist > slop && !isHoldingThisGesture) {
                                            holdJob.cancel()
                                        }

                                        if (delta != Offset.Zero) {
                                            primary.consume()
                                            val activeDt = if (isHoldingThisGesture || isDragClickHeld) heldDownTime else 0L
                                            onMoveCursor(delta.x * sensitivity, delta.y * sensitivity, activeDt)
                                        }
                                    }
                                } finally {
                                    holdJob.cancel()
                                    activeTouchPos = null
                                    lastRippleEmitPos = null
                                }

                                val upTimeMs = SystemClock.uptimeMillis()
                                when {
                                    isHoldingThisGesture -> {
                                        isTouchpadHolding = false
                                        onLeftButtonUp(heldDownTime)
                                        heldDownTime = 0L
                                    }
                                    hadSecondFinger && totalMoveDist <= slop * 2.5f && (upTimeMs - downTimeMs) < 380L -> {
                                        onRightClick()
                                    }
                                    totalMoveDist <= slop && (upTimeMs - downTimeMs) < 260L -> {
                                        if (isDragClickHeld) {
                                            isDragClickHeld = false
                                            onLeftButtonUp(heldDownTime)
                                            heldDownTime = 0L
                                        } else {
                                            lastTapUpTimeMs = upTimeMs
                                            onLeftClick()
                                        }
                                    }
                                }
                            }
                        }
                        .testTag("trackpad_touch_surface")
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        // Subtle diamond dot matrix
                        val step = 18.dp.toPx()
                        var row = 0
                        var y = step
                        while (y < size.height - 6f) {
                            var col = 0
                            var x = step
                            while (x < size.width - 6f) {
                                val useGold = ((row + col) % 2 == 1) || isHoldingNow
                                drawCircle(
                                    color = (if (useGold) solarGold else prismCyan).copy(
                                        alpha = if (isHoldingNow) 0.28f else 0.15f
                                    ),
                                    radius = 1.2.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                x += step
                                col++
                            }
                            y += step
                            row++
                        }

                        // Rotating Solar Sunburst Astrolabe Compass Watermark
                        val padCenter = Offset(size.width * 0.5f, size.height * 0.5f)
                        val mandalaR = minOf(size.width, size.height) * 0.36f
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    solarGold.copy(alpha = 0.14f * padPulse),
                                    prismCyan.copy(alpha = 0.08f * padPulse),
                                    Color.Transparent
                                ),
                                center = padCenter,
                                radius = mandalaR * 1.45f
                            ),
                            radius = mandalaR * 1.45f,
                            center = padCenter
                        )
                        drawSolarMandalaCrest(
                            center = padCenter,
                            radius = mandalaR,
                            rotationDeg = padCycle * 3.6f,
                            primaryColor = solarGold,
                            secondaryColor = prismCyan,
                            goldColor = dawnIvory,
                            alpha = 0.34f * padPulse,
                            strokePx = 1.15.dp.toPx()
                        )
                        for (orb in 0 until 6) {
                            val orbAng = (-padCycle * 3.6f + orb * 60f) * PI / 180.0
                            val orbPt = Offset(
                                padCenter.x + cos(orbAng).toFloat() * (mandalaR * 1.04f),
                                padCenter.y + sin(orbAng).toFloat() * (mandalaR * 1.04f)
                            )
                            drawFourPointStar(
                                center = orbPt,
                                radius = if (orb % 2 == 0) 3.4.dp.toPx() else 2.5.dp.toPx(),
                                rotationDeg = padCycle * 5.0f + orb * 30f,
                                color = when (orb % 3) {
                                    0 -> solarGold
                                    1 -> prismCyan
                                    else -> opalRose
                                },
                                alpha = 0.46f * padPulse
                            )
                        }

                        // Optical Water-Light Ripples along finger motion
                        if (animationsEnabled && surfaceRipples.isNotEmpty()) {
                            val nowMs = surfaceFrameMs
                            surfaceRipples.forEach { sp ->
                                val t = ((nowMs - sp.bornAtMs).toFloat() / 440f).coerceIn(0f, 1f)
                                val a = (1f - t) * 0.72f
                                val col = if (sp.isGold) solarGold else prismCyan
                                drawCircle(
                                    color = col.copy(alpha = a),
                                    radius = (sp.radius * (0.35f + t * 1.55f)).dp.toPx(),
                                    center = Offset(sp.x, sp.y),
                                    style = Stroke(width = 1.25.dp.toPx() * (1f - t * 0.45f))
                                )
                                drawFourPointStar(
                                    center = Offset(sp.x, sp.y),
                                    radius = (sp.radius * 0.36f * (1f - t * 0.4f)).dp.toPx(),
                                    rotationDeg = t * 140f,
                                    color = dawnIvory,
                                    alpha = a * 0.80f
                                )
                            }
                        }

                        // Active Touch Solar Halo & Starburst Glow (zero jagged lines)
                        val touchPt = activeTouchPos
                        if (animationsEnabled && touchPt != null) {
                            val auraR = 32.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color.White.copy(alpha = 0.36f),
                                        solarGold.copy(alpha = 0.34f),
                                        prismCyan.copy(alpha = 0.22f),
                                        Color.Transparent
                                    ),
                                    center = touchPt,
                                    radius = auraR
                                ),
                                radius = auraR,
                                center = touchPt
                            )
                            drawSolarMandalaCrest(
                                center = touchPt,
                                radius = 16.dp.toPx(),
                                rotationDeg = padCycle * 7.2f,
                                primaryColor = solarGold,
                                secondaryColor = prismCyan,
                                goldColor = dawnIvory,
                                alpha = 0.74f,
                                strokePx = 0.95.dp.toPx()
                            )
                            drawFourPointStar(
                                center = touchPt,
                                radius = 7.5.dp.toPx(),
                                rotationDeg = -padCycle * 5.0f,
                                color = dawnIvory,
                                alpha = 0.94f
                            )
                        }
                    }
                    Text(
                        text = if (isHoldingNow) "HOLD ACTIVE • Slide to drag" else "Slide • Tap click • Hold drag",
                        fontSize = 9.sp,
                        fontWeight = if (isHoldingNow) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isHoldingNow) solarGold else dawnIvory.copy(alpha = 0.56f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    )
                }

                // Vertical Scroll Strip
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF102042).copy(alpha = 0.88f))
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(prismCyan.copy(alpha = 0.65f), solarGold.copy(alpha = 0.70f))),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .pointerInput(Unit) {
                            var scrollDownTime = 0L
                            var accumulatedY = 0f
                            detectDragGestures(
                                onDragStart = {
                                    accumulatedY = 0f
                                    scrollDownTime = onScrollStart()
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    accumulatedY += dragAmount.y
                                    onScrollMove(scrollDownTime, accumulatedY)
                                },
                                onDragEnd = {
                                    onScrollEnd(scrollDownTime, accumulatedY)
                                    scrollDownTime = 0L
                                },
                                onDragCancel = {
                                    onScrollEnd(scrollDownTime, accumulatedY)
                                    scrollDownTime = 0L
                                }
                            )
                        }
                ) {
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Scroll", tint = solarGold, modifier = Modifier.size(15.dp))
                }
            }

            // Bottom Action Bar: Left / Light Radiance Skill / Drag-Lock / Right / Resize
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .padding(start = 6.dp, end = 4.dp, bottom = 5.dp)
            ) {
                // Left Click
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.05f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = leftBtnScale
                            scaleY = leftBtnScale
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF0E2549).copy(alpha = 0.94f), Color(0xFF14315D).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, if (leftBtnPressed) solarGold else prismCyan.copy(alpha = 0.68f), RoundedCornerShape(8.dp))
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                leftBtnPressed = true
                                val dt = onLeftButtonDown()
                                heldDownTime = dt
                                isDragClickHeld = true
                                try {
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })
                                } finally {
                                    leftBtnPressed = false
                                }
                                isDragClickHeld = false
                                onLeftButtonUp(dt)
                                heldDownTime = 0L
                            }
                        }
                        .testTag("trackpad_left_click")
                ) {
                    Text("Left", style = MaterialTheme.typography.labelSmall, color = prismCyan, fontWeight = FontWeight.SemiBold)
                }

                // Light Radiance Skill Button (Hold to gather 0..100%..300%, release for Dawn Radiance Burst!)
                val isSkillReady = isSkillCharging && skillCharge >= 0.995f
                val isSupernovaMax = isSkillCharging && skillCharge >= 2.95f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.30f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            if (isSkillReady) {
                                val speedMult = 0.55f + (skillCharge - 1f).coerceAtLeast(0f) * 0.35f
                                val amp = 0.045f + (skillCharge - 1f).coerceAtLeast(0f) * 0.025f
                                val pulse = 1.0f + sin(padCycle * speedMult) * amp
                                scaleX = pulse
                                scaleY = pulse
                            } else if (isSkillCharging) {
                                scaleX = 0.96f
                                scaleY = 0.96f
                            }
                        }
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF101D3B).copy(alpha = 0.95f))
                        .border(
                            width = if (isSkillReady) 1.7.dp else 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = if (isSkillCharging) {
                                    listOf(chargePalette.primary, chargePalette.core, chargePalette.secondary)
                                } else {
                                    listOf(solarGold, dawnIvory, prismCyan)
                                }
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false)
                                isSkillCharging = true
                                skillCharge = 0f
                                onSkillChargeChanged(0f)
                                val startMs = SystemClock.uptimeMillis()
                                var highestTier = 0
                                val job = trackpadScope.launch {
                                    while (true) {
                                        val elapsed = (SystemClock.uptimeMillis() - startMs).toFloat()
                                        val p = if (elapsed <= 950f) {
                                            (elapsed / 950f).coerceIn(0f, 1f)
                                        } else {
                                            (1f + (elapsed - 950f) / 1100f).coerceIn(1f, 3.0f)
                                        }
                                        skillCharge = p
                                        onSkillChargeChanged(p)
                                        if (p >= 1.0f && highestTier < 1) {
                                            highestTier = 1
                                            onSkillTierReached(1)
                                        } else if (p >= 2.0f && highestTier < 2) {
                                            highestTier = 2
                                            onSkillTierReached(2)
                                        } else if (p >= 2.98f && highestTier < 3) {
                                            highestTier = 3
                                            onSkillTierReached(3)
                                        }
                                        delay(16L)
                                    }
                                }
                                try {
                                    do {
                                        val event = awaitPointerEvent()
                                    } while (event.changes.any { it.pressed })
                                } finally {
                                    job.cancel()
                                    val finalCharge = skillCharge
                                    isSkillCharging = false
                                    skillCharge = 0f
                                    onSkillChargeChanged(0f)
                                    if (finalCharge >= 0.995f) {
                                        onReleaseShockwaveSkill(finalCharge.coerceIn(1f, 3.0f))
                                    }
                                }
                            }
                        }
                        .testTag("trackpad_skill_button")
                ) {
                    if (isSkillCharging && skillCharge > 0f) {
                        val barFraction = if (skillCharge <= 1f) skillCharge.coerceIn(0.05f, 1f) else 1f
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(barFraction)
                                .align(Alignment.CenterStart)
                                .background(
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            chargePalette.primary.copy(alpha = if (isSkillReady) 0.78f else 0.50f),
                                            chargePalette.secondary.copy(alpha = if (isSkillReady) 0.88f else 0.58f),
                                            chargePalette.core.copy(alpha = if (isSupernovaMax) 0.82f else 0.44f)
                                        )
                                    )
                                )
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flare,
                            contentDescription = "Light Radiance Skill",
                            tint = if (isSkillCharging) chargePalette.core else solarGold,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = when {
                                isSupernovaMax -> "MAX!"
                                isSkillCharging -> "${(skillCharge * 100).toInt()}%"
                                else -> "Skill"
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isSkillCharging) Color.White else dawnIvory,
                            maxLines = 1
                        )
                    }
                }

                // Toggle Drag-Lock button
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.68f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isDragClickHeld) solarGold.copy(alpha = 0.25f)
                            else Color(0xFF101F3E).copy(alpha = 0.88f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDragClickHeld) solarGold else prismCyan.copy(alpha = 0.38f),
                            shape = RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            if (isDragClickHeld) {
                                isDragClickHeld = false
                                onLeftButtonUp(heldDownTime)
                                heldDownTime = 0L
                            } else {
                                heldDownTime = onLeftButtonDown()
                                isDragClickHeld = true
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.OpenWith,
                        contentDescription = "Drag Lock",
                        tint = if (isDragClickHeld) solarGold else dawnIvory,
                        modifier = Modifier.size(13.dp)
                    )
                }

                // Right Click
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF282112).copy(alpha = 0.94f), Color(0xFF332914).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, solarGold.copy(alpha = 0.68f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onRightClick)
                        .testTag("trackpad_right_click")
                ) {
                    Text("Right", style = MaterialTheme.typography.labelSmall, color = solarGold, fontWeight = FontWeight.SemiBold)
                }

                // Corner Resize Handle for Trackpad
                Box(
                    contentAlignment = Alignment.BottomEnd,
                    modifier = Modifier
                        .size(26.dp)
                        .pointerInput(density.density) {
                            detectDragGestures(
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    liveWidthDp = (liveWidthDp + dragAmount.x / density.density).coerceIn(160f, 480f)
                                    liveHeightDp = (liveHeightDp + dragAmount.y / density.density).coerceIn(120f, 350f)
                                },
                                onDragEnd = {
                                    onResizePad(liveWidthDp, liveHeightDp)
                                }
                            )
                        }
                        .padding(3.dp)
                        .testTag("trackpad_resize_handle")
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp), horizontalAlignment = Alignment.End) {
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(prismCyan.copy(alpha = 0.85f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(prismCyan.copy(alpha = 0.85f)))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(solarGold))
                        }
                    }
                }
            }
        }

        // Silky Animated Perimeter Light Sheen + Gliding Prism Arcs + Corner Diamond Flares
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val perimeter = 2f * (w + h)
                val arcSpan = perimeter * 0.14f

                fun pointOnPerimeter(distAlong: Float): Offset {
                    val d = ((distAlong % perimeter) + perimeter) % perimeter
                    return when {
                        d <= w -> Offset(d, 1.5.dp.toPx())
                        d <= w + h -> Offset(w - 1.5.dp.toPx(), d - w)
                        d <= 2f * w + h -> Offset(w - (d - w - h), h - 1.5.dp.toPx())
                        else -> Offset(1.5.dp.toPx(), h - (d - 2f * w - h))
                    }
                }

                // Diagonal iridescent prism glass sweep across the trackpad card
                val idleSweepPhase = (padCycle % 33.3f) / 33.3f
                val activeSweepNorm = if (presence in 0.08f..0.98f) {
                    ((presence - 0.08f) / 0.90f).coerceIn(0f, 1f)
                } else idleSweepPhase
                val sweepAlpha = if (presence in 0.08f..0.98f) 0.42f else (sin(idleSweepPhase * PI).toFloat() * 0.15f)
                val sweepX = if (isAppearing || presence >= 0.98f) (w + 48.dp.toPx()) * activeSweepNorm - 24.dp.toPx() else w * (1f - activeSweepNorm)
                if (sweepAlpha > 0.01f) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                prismCyan.copy(alpha = sweepAlpha * 0.58f),
                                Color.White.copy(alpha = sweepAlpha * 0.85f),
                                solarGold.copy(alpha = sweepAlpha * 0.55f),
                                Color.Transparent
                            ),
                            start = Offset(sweepX - 36.dp.toPx(), 0f),
                            end = Offset(sweepX + 36.dp.toPx(), h)
                        ),
                        start = Offset(sweepX - 24.dp.toPx(), 0f),
                        end = Offset(sweepX + 24.dp.toPx(), h),
                        strokeWidth = 34.dp.toPx()
                    )
                }

                // Corner Gold Filigree Brackets & Faceted Starlight Flares
                val padCorners = listOf(
                    Offset(3.dp.toPx(), 3.dp.toPx()),
                    Offset(w - 3.dp.toPx(), 3.dp.toPx()),
                    Offset(w - 3.dp.toPx(), h - 3.dp.toPx()),
                    Offset(3.dp.toPx(), h - 3.dp.toPx())
                )
                padCorners.forEachIndexed { idx, cornerPt ->
                    val sx = if (idx == 0 || idx == 3) 1f else -1f
                    val sy = if (idx == 0 || idx == 1) 1f else -1f
                    val cInset = 1.8.dp.toPx()
                    val bLen = 13.dp.toPx()
                    val bx = if (sx > 0) cInset else w - cInset
                    val by = if (sy > 0) cInset else h - cInset
                    val bracket = Path().apply {
                        moveTo(bx + sx * bLen, by)
                        lineTo(bx, by)
                        lineTo(bx, by + sy * bLen)
                    }
                    drawPath(bracket, color = solarGold.copy(alpha = 0.72f * padPulse), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawFourPointStar(
                        center = cornerPt,
                        radius = (if (isSkillCharging) 4.2.dp.toPx() else 3.2.dp.toPx()) * padPulse,
                        rotationDeg = padCycle * 3.6f + idx * 45f,
                        color = if (isSkillCharging) chargePalette.primary else if (idx % 2 == 0) solarGold else prismCyan,
                        alpha = 0.92f
                    )
                }

                // Smooth Gliding Light Ribbons chasing along the perimeter (zero jaggedness)
                val gliderCount = 4
                for (arcIdx in 0 until gliderCount) {
                    val isGold = arcIdx % 2 == 0
                    val dir = if (isGold) 1f else -1f
                    val baseOffset = (padCycle / 100f) * perimeter * dir + arcIdx * (perimeter / gliderCount.toFloat())
                    val path = Path()
                    val segs = 12
                    for (s in 0..segs) {
                        val f = s.toFloat() / segs.toFloat()
                        val pt = pointOnPerimeter(baseOffset + arcSpan * f)
                        if (s == 0) path.moveTo(pt.x, pt.y) else path.lineTo(pt.x, pt.y)
                    }
                    val beamCol = when {
                        isSkillCharging -> if (isGold) chargePalette.primary else chargePalette.secondary
                        isGold -> solarGold
                        else -> prismCyan
                    }
                    val alpha = (0.70f + if (isHoldingNow || isSkillCharging) 0.25f else 0f) * padPulse
                    drawPath(path, color = beamCol.copy(alpha = alpha * 0.28f), style = Stroke(width = 4.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = beamCol.copy(alpha = alpha * 0.92f), style = Stroke(width = 1.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = Color.White.copy(alpha = alpha * 0.95f), style = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

private enum class LightParticleKind {
    PRISM_SHARD,
    FOUR_POINT_STAR,
    BOKEH_ORB,
    LIGHT_RING
}

private data class LightTrailParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val bornAtMs: Long,
    val lifeMs: Long = 620L,
    val kind: LightParticleKind = LightParticleKind.FOUR_POINT_STAR,
    val spinDeg: Float = 0f
)

private data class LightRibbonPoint(
    val x: Float,
    val y: Float,
    val bornAtMs: Long
)

@Composable
private fun PcCursorOverlay(
    xPx: Float,
    yPx: Float,
    velX: Float,
    velY: Float,
    shape: CursorShape,
    isHolding: Boolean,
    rippleToken: Int,
    rippleColor: Color,
    animationsEnabled: Boolean,
    presence: Float = 1f,
    isAppearing: Boolean = true,
    skillCharge: Float = 0f
) {
    val rippleProgress = remember { Animatable(1f) }
    val particles = remember { mutableStateListOf<LightTrailParticle>() }
    val wakePoints = remember { mutableStateListOf<LightRibbonPoint>() }
    var lastEmitX by remember { mutableFloatStateOf(xPx) }
    var lastEmitY by remember { mutableFloatStateOf(yPx) }
    var frameClockMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var isActivelyMoving by remember { mutableStateOf(false) }

    val isHoverInteractive = shape != CursorShape.ARROW || isHolding
    val hoverScale by animateFloatAsState(
        targetValue = when {
            isHolding -> 0.95f
            animationsEnabled && shape != CursorShape.ARROW -> 1.16f
            else -> 1.0f
        },
        animationSpec = spring(dampingRatio = 0.52f, stiffness = 460f),
        label = "cursor_hover_scale"
    )

    val hoverHaloExpand by animateFloatAsState(
        targetValue = if ((animationsEnabled && isHoverInteractive) || isHolding) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.60f, stiffness = 360f),
        label = "cursor_halo_expand"
    )

    val moveEnergy by animateFloatAsState(
        targetValue = if (animationsEnabled && isActivelyMoving) 1f else 0f,
        animationSpec = tween(durationMillis = 160),
        label = "cursor_move_energy"
    )

    val speedNow = hypot(velX.toDouble(), velY.toDouble()).toFloat()
    val rawTilt = if (animationsEnabled && isActivelyMoving && (shape == CursorShape.ARROW || shape == CursorShape.HAND || shape == CursorShape.MOVE)) {
        (velX * 0.55f).coerceIn(-16f, 16f)
    } else 0f
    val cursorTilt by animateFloatAsState(
        targetValue = rawTilt,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 310f),
        label = "cursor_tilt"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_light_aura")
    val auraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "light_aura_rotation"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2500, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "light_counter_rotation"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "light_aura_pulse"
    )
    val lightCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "light_cycle"
    )

    // Smooth Light-Ribbon Wake & Prism Particle Emission
    LaunchedEffect(xPx, yPx, animationsEnabled) {
        if (!animationsEnabled) {
            isActivelyMoving = false
            particles.clear()
            wakePoints.clear()
            return@LaunchedEffect
        }
        isActivelyMoving = true
        val now = SystemClock.uptimeMillis()
        val dist = hypot((xPx - lastEmitX).toDouble(), (yPx - lastEmitY).toDouble()).toFloat()
        if (dist >= 3.2f) {
            wakePoints.add(LightRibbonPoint(xPx + 2f, yPx + 3f, now))
            if (wakePoints.size > 26) wakePoints.removeAt(0)
        }
        if (dist >= 8.0f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val palette = listOf(
                LightFormOneColors.SolarGold,
                LightFormOneColors.PrismCyan,
                LightFormOneColors.OpalRose,
                LightFormOneColors.DawnIvory
            )
            val color = palette[particles.size % palette.size]
            val kind = when (particles.size % 4) {
                0 -> LightParticleKind.PRISM_SHARD
                1 -> LightParticleKind.FOUR_POINT_STAR
                2 -> LightParticleKind.BOKEH_ORB
                else -> LightParticleKind.LIGHT_RING
            }
            val driftAngle = atan2(velY.toDouble(), velX.toDouble()) + PI + ((particles.size % 5) - 2) * 0.40
            val driftSpeed = (0.38f + (speedNow * 0.036f)).coerceAtMost(1.65f)
            particles.add(
                LightTrailParticle(
                    x = xPx + 3f,
                    y = yPx + 5f,
                    vx = cos(driftAngle).toFloat() * driftSpeed,
                    vy = sin(driftAngle).toFloat() * driftSpeed - 0.12f,
                    radius = when (kind) {
                        LightParticleKind.PRISM_SHARD -> 5.8f
                        LightParticleKind.FOUR_POINT_STAR -> 5.0f
                        LightParticleKind.BOKEH_ORB -> 4.6f
                        LightParticleKind.LIGHT_RING -> 3.8f
                    },
                    color = color,
                    bornAtMs = now,
                    lifeMs = 640L,
                    kind = kind,
                    spinDeg = (particles.size * 43) % 360f
                )
            )
            if (particles.size > 40) particles.removeAt(0)
        }
        delay(135L)
        isActivelyMoving = false
    }

    // Prism Starlight Burst on Click
    LaunchedEffect(rippleToken) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                val sparkCount = 18
                for (i in 0 until sparkCount) {
                    val angle = (i * (360.0 / sparkCount.toDouble())) * PI / 180.0
                    val burstSpeed = if (i % 2 == 0) 2.35f else 1.45f
                    val sparkColor = when (i % 3) {
                        0 -> LightFormOneColors.SolarGold
                        1 -> LightFormOneColors.PrismCyan
                        else -> LightFormOneColors.OpalRose
                    }
                    particles.add(
                        LightTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * burstSpeed,
                            vy = sin(angle).toFloat() * burstSpeed,
                            radius = if (i % 2 == 0) 5.2f else 3.8f,
                            color = sparkColor,
                            bornAtMs = now,
                            lifeMs = 540L,
                            kind = when (i % 3) {
                                0 -> LightParticleKind.PRISM_SHARD
                                1 -> LightParticleKind.FOUR_POINT_STAR
                                else -> LightParticleKind.BOKEH_ORB
                            },
                            spinDeg = (i * (360f / sparkCount))
                        )
                    )
                }
                while (particles.size > 52) particles.removeAt(0)
            }
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 480))
        }
    }

    LaunchedEffect(particles.size, wakePoints.size, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (particles.isNotEmpty() || wakePoints.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameClockMs = now
                particles.removeAll { now - it.bornAtMs >= it.lifeMs }
                wakePoints.removeAll { now - it.bornAtMs >= 360L }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val now = frameClockMs
        val solarGold = LightFormOneColors.SolarGold
        val prismCyan = LightFormOneColors.PrismCyan
        val opalRose = LightFormOneColors.OpalRose
        val dawnIvory = LightFormOneColors.DawnIvory

        val pClamped = presence.coerceIn(0f, 1.15f)
        val pUnit = presence.coerceIn(0f, 1f)
        val cursorAnimAlpha = if (isAppearing) (pUnit / 0.45f).coerceIn(0f, 1f) else pUnit
        val cursorAnimScale = if (isAppearing) (0.24f + 0.76f * pClamped) else (0.16f + 0.84f * pUnit)
        val cursorAnimTwistDeg = if (isAppearing) (1f - pUnit) * -22f else (1f - pUnit) * 28f

        val auraCenter = when (shape) {
            CursorShape.ARROW -> Offset(xPx + 4.8f * density, yPx + 8.5f * density)
            CursorShape.HAND -> Offset(xPx + 2.0f * density, yPx + 8.5f * density)
            else -> Offset(xPx, yPx)
        }

        // 0. Localized Cursor Appear & Disappear Solar Lens Bloom
        if (animationsEnabled && pUnit in 0.02f..0.98f) {
            if (isAppearing) {
                val convergeR = 52.dp.toPx() * (1f - pUnit * 0.62f)
                val fxAlpha = sin(pUnit * PI).toFloat() * 0.96f
                drawSolarMandalaCrest(
                    center = auraCenter,
                    radius = convergeR,
                    rotationDeg = pUnit * 190f,
                    primaryColor = solarGold,
                    secondaryColor = prismCyan,
                    goldColor = dawnIvory,
                    alpha = fxAlpha * 0.94f,
                    strokePx = 1.35.dp.toPx()
                )
                for (s in 0 until 8) {
                    val ang = (s * 45.0 + pUnit * 140.0) * PI / 180.0
                    val sx = auraCenter.x + cos(ang).toFloat() * convergeR
                    val sy = auraCenter.y + sin(ang).toFloat() * convergeR
                    drawFacetedPrismShard(
                        center = Offset(sx, sy),
                        size = 4.6.dp.toPx() * fxAlpha,
                        rotationDeg = (ang * 180.0 / PI).toFloat() + 90f,
                        primaryColor = if (s % 2 == 0) solarGold else prismCyan,
                        secondaryColor = Color.White,
                        alpha = fxAlpha
                    )
                }
            } else {
                val vanishT = 1f - pUnit
                val easedV = 1f - (1f - vanishT) * (1f - vanishT)
                val vanishAlpha = (1f - vanishT) * 0.95f
                drawCircle(
                    color = prismCyan.copy(alpha = vanishAlpha * 0.78f),
                    radius = 8.dp.toPx() + 34.dp.toPx() * easedV,
                    center = auraCenter,
                    style = Stroke(width = 1.7.dp.toPx() * (1f - vanishT * 0.5f))
                )
                drawCircle(
                    color = solarGold.copy(alpha = vanishAlpha * 0.76f),
                    radius = 4.dp.toPx() + 24.dp.toPx() * easedV,
                    center = auraCenter,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                for (s in 0 until 8) {
                    val ang = (s * 45.0 - vanishT * 95.0) * PI / 180.0
                    val dist = 6.dp.toPx() + 30.dp.toPx() * easedV
                    val sx = auraCenter.x + cos(ang).toFloat() * dist
                    val sy = auraCenter.y + sin(ang).toFloat() * dist - vanishT * 10.dp.toPx()
                    drawFourPointStar(
                        center = Offset(sx, sy),
                        radius = 3.2.dp.toPx() * (1f - vanishT * 0.4f),
                        rotationDeg = vanishT * 160f + s * 22f,
                        color = if (s % 2 == 0) solarGold else prismCyan,
                        alpha = vanishAlpha
                    )
                }
            }
        }

        // 1. Solar Sunburst Halo & Counter-Rotating Iridescent Prism Arcs (zero jagged lines)
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            val activeChargePalette = if (skillCharge > 0.01f) shockwavePaletteForCharge(skillCharge) else null
            val auraPrimary = activeChargePalette?.primary ?: solarGold
            val auraSecondary = activeChargePalette?.secondary ?: prismCyan
            val auraCore = activeChargePalette?.core ?: dawnIvory

            val baseAuraRadius = when {
                skillCharge > 0.01f -> 16.5.dp.toPx() + skillCharge.coerceAtMost(3f) * 3.2.dp.toPx()
                isHolding -> 19.5.dp.toPx()
                isHoverInteractive -> 18.0.dp.toPx()
                else -> 16.0.dp.toPx()
            }
            val dynamicRadius = (baseAuraRadius * auraPulse + (moveEnergy * 3.6.dp.toPx())) * cursorAnimScale
            val auraIntensity = (if (isHolding || skillCharge > 0.01f) 1.0f else if (isHoverInteractive) 0.94f else (0.80f + moveEnergy * 0.20f)) * cursorAnimAlpha

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraCore.copy(alpha = 0.28f * auraIntensity),
                        auraPrimary.copy(alpha = 0.26f * auraIntensity),
                        auraSecondary.copy(alpha = 0.16f * auraIntensity),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = (dynamicRadius * 1.70f).coerceAtLeast(1f)
                ),
                radius = (dynamicRadius * 1.70f).coerceAtLeast(1f),
                center = auraCenter
            )

            drawSolarMandalaCrest(
                center = auraCenter,
                radius = dynamicRadius * 1.12f,
                rotationDeg = auraRotation * 0.55f + cursorAnimTwistDeg,
                primaryColor = auraPrimary,
                secondaryColor = auraSecondary,
                goldColor = auraCore,
                alpha = (0.42f + moveEnergy * 0.26f) * cursorAnimAlpha,
                strokePx = 0.95.dp.toPx()
            )

            // Smooth Rotating Luminous Light Arcs (outer Solar + inner Cyan + Opal accents)
            for (arcIdx in 0 until 3) {
                val startAng = auraRotation + arcIdx * 120f + cursorAnimTwistDeg
                val arcR = dynamicRadius * 1.02f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(auraPrimary.copy(alpha = 0.15f), Color.White, auraPrimary),
                        center = auraCenter
                    ),
                    startAngle = startAng,
                    sweepAngle = 72f + moveEnergy * 18f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - arcR, auraCenter.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    alpha = auraIntensity * 0.92f,
                    style = Stroke(width = (1.6f + moveEnergy * 0.35f).dp.toPx(), cap = StrokeCap.Round)
                )
            }
            for (arcIdx in 0 until 3) {
                val startAng = counterRotation + arcIdx * 120f + 50f - cursorAnimTwistDeg
                val arcR = dynamicRadius * 0.86f
                drawArc(
                    color = (if (arcIdx == 2) opalRose else auraSecondary).copy(alpha = auraIntensity * 0.88f),
                    startAngle = startAng,
                    sweepAngle = 62f + moveEnergy * 16f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - arcR, auraCenter.y - arcR),
                    size = Size(arcR * 2f, arcR * 2f),
                    style = Stroke(width = (1.35f + moveEnergy * 0.3f).dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Orbiting Starlight & Faceted Diamond Nodes
            val nodeCount = 4
            for (n in 0 until nodeCount) {
                val angleRad = (auraRotation * 1.35f + cursorAnimTwistDeg + n * 90f) * PI / 180.0
                val nr = dynamicRadius * 1.10f
                val pt = Offset(auraCenter.x + cos(angleRad).toFloat() * nr, auraCenter.y + sin(angleRad).toFloat() * nr)
                val nCol = when (n % 3) {
                    0 -> solarGold
                    1 -> prismCyan
                    else -> opalRose
                }
                drawFourPointStar(
                    center = pt,
                    radius = if (n % 2 == 0) 3.4.dp.toPx() else 2.6.dp.toPx(),
                    rotationDeg = counterRotation * 1.6f + n * 45f,
                    color = nCol,
                    alpha = 0.94f * cursorAnimAlpha
                )
            }
        }

        // 2. Silky Intertwined Iridescent Light-Ribbon Wake behind Cursor Movement
        if (animationsEnabled && wakePoints.size >= 2 && cursorAnimAlpha > 0.05f) {
            val tailAge = ((now - wakePoints.last().bornAtMs).toFloat() / 360f).coerceIn(0f, 1f)
            val wakeAlpha = (1f - tailAge) * 0.94f * cursorAnimAlpha
            if (wakeAlpha > 0.03f) {
                val countMinusOne = (wakePoints.size - 1).coerceAtLeast(1).toFloat()
                var prevGold = Offset.Zero
                var prevCyan = Offset.Zero
                var prevCore = Offset.Zero
                for (i in wakePoints.indices) {
                    val pt = wakePoints[i]
                    val prev = wakePoints[(i - 1).coerceAtLeast(0)]
                    val dx = pt.x - prev.x
                    val dy = pt.y - prev.y
                    val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val nx = -dy / segLen
                    val ny = dx / segLen
                    val progress = i.toFloat() / countMinusOne
                    val wave = sin(i * 0.85f + lightCycle * 0.35f) * (2.6f * density * progress)

                    val curGold = Offset(pt.x + nx * wave, pt.y + ny * wave)
                    val curCyan = Offset(pt.x - nx * wave, pt.y - ny * wave)
                    val curCore = Offset(pt.x, pt.y)
                    if (i > 0) {
                        val segAlpha = wakeAlpha * (0.16f + 0.84f * progress * progress)
                        val wFactor = 0.28f + 0.72f * progress
                        drawLine(solarGold.copy(alpha = segAlpha * 0.32f), prevGold, curGold, strokeWidth = 5.4f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(solarGold.copy(alpha = segAlpha * 0.92f), prevGold, curGold, strokeWidth = 1.75f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(prismCyan.copy(alpha = segAlpha * 0.30f), prevCyan, curCyan, strokeWidth = 4.8f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(prismCyan.copy(alpha = segAlpha * 0.88f), prevCyan, curCyan, strokeWidth = 1.6f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = segAlpha * 0.82f), prevCore, curCore, strokeWidth = 0.95f * density * wFactor, cap = StrokeCap.Round)
                    }
                    prevGold = curGold
                    prevCyan = curCyan
                    prevCore = curCore
                }
            }
        }

        // 3. Prism Shards, 4-Point Stars, Bokeh Orbs & Light Rings
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            particles.forEach { p ->
                val t = ((now - p.bornAtMs).toFloat() / p.lifeMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val alpha = (1f - t) * 0.94f * cursorAnimAlpha
                val px = p.x + p.vx * (eased * 34f * density)
                val py = p.y + p.vy * (eased * 34f * density)
                val r = p.radius * density * (1f - t * 0.35f)

                when (p.kind) {
                    LightParticleKind.PRISM_SHARD -> {
                        drawFacetedPrismShard(
                            center = Offset(px, py),
                            size = r * 1.15f,
                            rotationDeg = p.spinDeg + t * 90f,
                            primaryColor = p.color,
                            secondaryColor = Color.White,
                            alpha = alpha
                        )
                    }
                    LightParticleKind.FOUR_POINT_STAR -> {
                        drawFourPointStar(
                            center = Offset(px, py),
                            radius = r,
                            rotationDeg = p.spinDeg + t * 130f,
                            color = p.color,
                            alpha = alpha
                        )
                    }
                    LightParticleKind.BOKEH_ORB -> {
                        drawLensFlareBokeh(
                            center = Offset(px, py),
                            radius = r * 1.15f,
                            color = p.color,
                            alpha = alpha * 0.85f
                        )
                    }
                    LightParticleKind.LIGHT_RING -> {
                        drawCircle(
                            color = p.color.copy(alpha = alpha),
                            radius = r * (1.0f + t * 0.65f),
                            center = Offset(px, py),
                            style = Stroke(width = 1.25.dp.toPx())
                        )
                    }
                }
            }
        }

        // 4. Light Radiance Hold-to-Charge Convergence Ring (0%..300%)
        if (skillCharge > 0.01f && cursorAnimAlpha > 0.02f) {
            val chargePalette = shockwavePaletteForCharge(skillCharge)
            val isReady = skillCharge >= 0.995f
            val overchargeFraction = (skillCharge - 1f).coerceIn(0f, 2f)
            val chargeRadius = (26.dp.toPx() - skillCharge.coerceAtMost(1f) * 5.dp.toPx() + overchargeFraction * 3.5.dp.toPx()) * cursorAnimScale
            val spinBoost = lightCycle * (14f + skillCharge * 15f)

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        chargePalette.core.copy(alpha = (0.36f + overchargeFraction * 0.16f).coerceAtMost(0.72f)),
                        chargePalette.primary.copy(alpha = (0.28f + overchargeFraction * 0.14f).coerceAtMost(0.58f)),
                        chargePalette.secondary.copy(alpha = 0.22f * skillCharge.coerceAtMost(1.5f)),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = chargeRadius * (1.90f + overchargeFraction * 0.25f)
                ),
                radius = chargeRadius * (1.90f + overchargeFraction * 0.25f),
                center = auraCenter
            )
            drawArc(
                color = chargePalette.primary.copy(alpha = 0.30f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(auraCenter.x - chargeRadius, auraCenter.y - chargeRadius),
                size = Size(chargeRadius * 2f, chargeRadius * 2f),
                style = Stroke(width = 2.4.dp.toPx())
            )
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(chargePalette.primary, chargePalette.core, chargePalette.secondary, chargePalette.primary),
                    center = auraCenter
                ),
                startAngle = -90f,
                sweepAngle = 360f * skillCharge.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(auraCenter.x - chargeRadius, auraCenter.y - chargeRadius),
                size = Size(chargeRadius * 2f, chargeRadius * 2f),
                style = Stroke(width = (2.4f + skillCharge.coerceAtMost(2.5f) * 1.1f).dp.toPx(), cap = StrokeCap.Round)
            )
            if (isReady && overchargeFraction > 0.02f) {
                val outerR = chargeRadius + 5.5.dp.toPx()
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(chargePalette.secondary, Color.White, chargePalette.primary, chargePalette.secondary),
                        center = auraCenter
                    ),
                    startAngle = -90f + spinBoost * 0.25f,
                    sweepAngle = 360f * (overchargeFraction / 2f).coerceIn(0.05f, 1f),
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - outerR, auraCenter.y - outerR),
                    size = Size(outerR * 2f, outerR * 2f),
                    style = Stroke(width = (2.2f + overchargeFraction * 0.9f).dp.toPx(), cap = StrokeCap.Round)
                )
            }

            // Spiraling Light Motes & Faceted Shards converging inward into the Cursor Core
            val moteCount = if (isReady) 12 else 7
            for (s in 0 until moteCount) {
                val phase = ((lightCycle * (0.042f + overchargeFraction * 0.018f) + s / moteCount.toFloat()) % 1f)
                val dist = chargeRadius * (1.95f + overchargeFraction * 0.32f) * (1f - phase)
                val ang = (s * (360.0 / moteCount) + spinBoost * 0.22) * PI / 180.0
                val sx = auraCenter.x + cos(ang).toFloat() * dist
                val sy = auraCenter.y + sin(ang).toFloat() * dist
                val moteCol = if (s % 2 == 0) chargePalette.primary else chargePalette.secondary
                drawFourPointStar(
                    center = Offset(sx, sy),
                    radius = (3.2f * (1f - phase * 0.35f)).dp.toPx(),
                    rotationDeg = spinBoost + s * 30f,
                    color = moteCol,
                    alpha = (1f - phase * 0.2f) * skillCharge.coerceAtMost(1f)
                )
            }
        } else if ((animationsEnabled || isHolding) && hoverHaloExpand > 0.05f && cursorAnimAlpha > 0.02f) {
            val chargeR = (if (isHolding) 13.5.dp.toPx() else 12.0.dp.toPx()) * hoverHaloExpand * cursorAnimScale
            if (isHolding) {
                drawCircle(
                    color = solarGold.copy(alpha = 0.92f * cursorAnimAlpha),
                    radius = chargeR,
                    center = auraCenter,
                    style = Stroke(width = 1.9.dp.toPx())
                )
                drawCircle(
                    color = prismCyan.copy(alpha = 0.85f * cursorAnimAlpha),
                    radius = chargeR * 0.76f,
                    center = auraCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            } else {
                drawArc(
                    color = prismCyan.copy(alpha = 0.78f * hoverHaloExpand * cursorAnimAlpha),
                    startAngle = auraRotation,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = solarGold.copy(alpha = 0.82f * hoverHaloExpand * cursorAnimAlpha),
                    startAngle = counterRotation + 180f,
                    sweepAngle = 105f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 5. Chromatic Dispersion Click Rings & Starlight Ray Burst
        if (rippleProgress.value < 1f) {
            val p = rippleProgress.value
            val r1 = 4.dp.toPx() + 28.dp.toPx() * p
            drawCircle(
                color = rippleColor.copy(alpha = (1f - p) * 0.92f),
                radius = r1,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.2.dp.toPx() * (1f - p * 0.5f))
            )
            if (animationsEnabled && p > 0.08f) {
                val p2 = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                val r2 = 2.dp.toPx() + 21.dp.toPx() * p2
                drawCircle(
                    color = solarGold.copy(alpha = (1f - p2) * 0.86f),
                    radius = r2,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.6.dp.toPx())
                )
                drawSolarMandalaCrest(
                    center = Offset(xPx, yPx),
                    radius = r2 * 0.92f,
                    rotationDeg = p2 * 165f,
                    primaryColor = solarGold,
                    secondaryColor = prismCyan,
                    goldColor = dawnIvory,
                    alpha = (1f - p2) * 0.72f,
                    strokePx = 1.05.dp.toPx()
                )
            }
            if (animationsEnabled) {
                val rayLen = 8.dp.toPx() + 22.dp.toPx() * p
                val rayAlpha = (1f - p) * 0.94f
                val rayCount = 8
                for (k in 0 until rayCount) {
                    val rayAngle = (k * (360.0 / rayCount) + rippleToken * 17.0) * PI / 180.0
                    val endPt = Offset(xPx + cos(rayAngle).toFloat() * rayLen, yPx + sin(rayAngle).toFloat() * rayLen)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.White.copy(alpha = rayAlpha),
                                (if (k % 2 == 0) solarGold else prismCyan).copy(alpha = rayAlpha * 0.85f),
                                Color.Transparent
                            ),
                            start = Offset(xPx, yPx),
                            end = endPt
                        ),
                        start = Offset(xPx, yPx),
                        end = endPt,
                        strokeWidth = 2.0.dp.toPx() * (1f - p * 0.45f),
                        cap = StrokeCap.Round
                    )
                }
            }
        }

        // 6. Foreground Light Form I Crystal Cursor Shapes
        if (cursorAnimAlpha > 0.02f) {
            val moveScaleBoost = 1f + moveEnergy * 0.06f
            val scaleFactor = 1.15f * density * hoverScale * moveScaleBoost
            val outlineColor = (if (isHolding) solarGold else Color(0xFF0E1D42)).copy(alpha = cursorAnimAlpha)
            scale(scale = cursorAnimScale, pivot = Offset(xPx, yPx)) {
                rotate(degrees = cursorAnimTwistDeg, pivot = Offset(xPx, yPx)) {
                    when (shape) {
                        CursorShape.ARROW -> {
                            rotate(degrees = cursorTilt, pivot = Offset(xPx, yPx)) {
                                // Winged Dawn-Prism Crystal Spear
                                val wingSpread = 1f + (auraPulse - 1f) * 0.55f + moveEnergy * 0.18f
                                val leftWing = Path().apply {
                                    moveTo(xPx - 0.6f * scaleFactor, yPx + 7.5f * scaleFactor)
                                    cubicTo(
                                        xPx - 5.8f * scaleFactor * wingSpread, yPx + 8.6f * scaleFactor,
                                        xPx - 7.4f * scaleFactor * wingSpread, yPx + 12.0f * scaleFactor,
                                        xPx - 5.6f * scaleFactor * wingSpread, yPx + 14.8f * scaleFactor
                                    )
                                    quadraticTo(
                                        xPx - 2.6f * scaleFactor * wingSpread, yPx + 15.8f * scaleFactor,
                                        xPx + 0.1f * scaleFactor, yPx + 16.5f * scaleFactor
                                    )
                                    close()
                                }
                                val rightWing = Path().apply {
                                    moveTo(xPx + 6.4f * scaleFactor, yPx + 4.4f * scaleFactor)
                                    cubicTo(
                                        xPx + 12.4f * scaleFactor * wingSpread, yPx + 4.8f * scaleFactor,
                                        xPx + 16.2f * scaleFactor * wingSpread, yPx + 6.8f * scaleFactor,
                                        xPx + 16.8f * scaleFactor * wingSpread, yPx + 8.8f * scaleFactor
                                    )
                                    quadraticTo(
                                        xPx + 12.8f * scaleFactor * wingSpread, yPx + 10.6f * scaleFactor,
                                        xPx + 9.4f * scaleFactor, yPx + 11.4f * scaleFactor
                                    )
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        path = leftWing,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.82f * cursorAnimAlpha), prismCyan.copy(alpha = 0.68f * cursorAnimAlpha)),
                                            start = Offset(xPx, yPx + 8f * scaleFactor),
                                            end = Offset(xPx - 7f * scaleFactor, yPx + 15f * scaleFactor)
                                        )
                                    )
                                    drawPath(leftWing, color = solarGold.copy(alpha = 0.85f * cursorAnimAlpha), style = Stroke(width = 1.0f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = rightWing,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.84f * cursorAnimAlpha), solarGold.copy(alpha = 0.72f * cursorAnimAlpha)),
                                            start = Offset(xPx + 6f * scaleFactor, yPx + 4f * scaleFactor),
                                            end = Offset(xPx + 17f * scaleFactor, yPx + 9f * scaleFactor)
                                        )
                                    )
                                    drawPath(rightWing, color = prismCyan.copy(alpha = 0.85f * cursorAnimAlpha), style = Stroke(width = 1.0f * scaleFactor, join = StrokeJoin.Round))
                                }

                                val arrow = Path().apply {
                                    moveTo(xPx, yPx)
                                    lineTo(xPx + 0.3f * scaleFactor, yPx + 20.6f * scaleFactor)
                                    lineTo(xPx + 4.6f * scaleFactor, yPx + 15.2f * scaleFactor)
                                    lineTo(xPx + 8.6f * scaleFactor, yPx + 22.8f * scaleFactor)
                                    lineTo(xPx + 11.4f * scaleFactor, yPx + 21.0f * scaleFactor)
                                    lineTo(xPx + 7.6f * scaleFactor, yPx + 13.6f * scaleFactor)
                                    lineTo(xPx + 14.8f * scaleFactor, yPx + 11.8f * scaleFactor)
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        arrow,
                                        color = (if (moveEnergy > 0.25f) solarGold else prismCyan).copy(alpha = (0.44f + moveEnergy * 0.40f) * cursorAnimAlpha),
                                        style = Stroke(width = 4.6f * scaleFactor, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(arrow, color = outlineColor, style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                drawPath(
                                    path = arrow,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.linearGradient(
                                        colors = if (isHolding) {
                                            listOf(Color.White, solarGold, prismCyan)
                                        } else {
                                            listOf(Color.White, dawnIvory, Color(0xFFB3F7FF))
                                        },
                                        start = Offset(xPx, yPx),
                                        end = Offset(xPx + 14f * scaleFactor, yPx + 21f * scaleFactor)
                                    )
                                )
                                // Refractive inner prism facet
                                val facet = Path().apply {
                                    moveTo(xPx + 1.2f * scaleFactor, yPx + 2.4f * scaleFactor)
                                    lineTo(xPx + 1.2f * scaleFactor, yPx + 15.0f * scaleFactor)
                                    lineTo(xPx + 4.6f * scaleFactor, yPx + 11.4f * scaleFactor)
                                    lineTo(xPx + 10.6f * scaleFactor, yPx + 10.8f * scaleFactor)
                                    close()
                                }
                                drawPath(
                                    path = facet,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.White.copy(alpha = 0.88f), prismCyan.copy(alpha = 0.46f)),
                                        startY = yPx,
                                        endY = yPx + 15f * scaleFactor
                                    )
                                )
                                drawLine(
                                    color = solarGold.copy(alpha = cursorAnimAlpha * 0.94f),
                                    start = Offset(xPx + 5.2f * scaleFactor, yPx + 14.2f * scaleFactor),
                                    end = Offset(xPx + 9.4f * scaleFactor, yPx + 21.2f * scaleFactor),
                                    strokeWidth = 1.45f * scaleFactor,
                                    cap = StrokeCap.Round
                                )
                                val gemCenter = Offset(xPx + 2.7f * scaleFactor, yPx + 5.4f * scaleFactor)
                                drawFourPointStar(
                                    center = gemCenter,
                                    radius = 2.35f * scaleFactor,
                                    rotationDeg = auraRotation * 0.35f,
                                    color = if (isHolding) solarGold else prismCyan,
                                    alpha = cursorAnimAlpha
                                )
                                drawCircle(
                                    color = (if (isHolding) Color.White else solarGold).copy(alpha = cursorAnimAlpha),
                                    radius = 0.9f * scaleFactor,
                                    center = gemCenter
                                )
                            }
                        }

                        CursorShape.HAND -> {
                            rotate(degrees = cursorTilt * 0.88f, pivot = Offset(xPx, yPx)) {
                                val hand = Path().apply {
                                    moveTo(xPx, yPx)
                                    lineTo(xPx - 1.6f * scaleFactor, yPx + 1.3f * scaleFactor)
                                    lineTo(xPx - 1.6f * scaleFactor, yPx + 9.8f * scaleFactor)
                                    lineTo(xPx - 5.0f * scaleFactor, yPx + 7.2f * scaleFactor)
                                    lineTo(xPx - 6.8f * scaleFactor, yPx + 8.8f * scaleFactor)
                                    lineTo(xPx - 2.4f * scaleFactor, yPx + 16.0f * scaleFactor)
                                    lineTo(xPx - 0.6f * scaleFactor, yPx + 20.0f * scaleFactor)
                                    lineTo(xPx + 8.6f * scaleFactor, yPx + 20.0f * scaleFactor)
                                    lineTo(xPx + 10.4f * scaleFactor, yPx + 14.5f * scaleFactor)
                                    lineTo(xPx + 10.4f * scaleFactor, yPx + 8.0f * scaleFactor)
                                    lineTo(xPx + 7.6f * scaleFactor, yPx + 7.0f * scaleFactor)
                                    lineTo(xPx + 5.2f * scaleFactor, yPx + 6.4f * scaleFactor)
                                    lineTo(xPx + 2.3f * scaleFactor, yPx + 6.0f * scaleFactor)
                                    lineTo(xPx + 2.3f * scaleFactor, yPx + 1.3f * scaleFactor)
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        hand,
                                        color = (if (moveEnergy > 0.25f) solarGold else prismCyan).copy(alpha = (0.45f + moveEnergy * 0.38f) * cursorAnimAlpha),
                                        style = Stroke(width = 4.6f * scaleFactor, join = StrokeJoin.Round)
                                    )
                                    drawArc(
                                        brush = Brush.horizontalGradient(listOf(prismCyan, solarGold, opalRose)),
                                        startAngle = 15f,
                                        sweepAngle = 150f,
                                        useCenter = false,
                                        topLeft = Offset(xPx - 2.2f * scaleFactor, yPx + 16.2f * scaleFactor),
                                        size = Size(12.6f * scaleFactor, 5.2f * scaleFactor),
                                        style = Stroke(width = 1.35f * scaleFactor, cap = StrokeCap.Round)
                                    )
                                }
                                drawPath(hand, color = outlineColor, style = Stroke(width = 2.5f * scaleFactor, join = StrokeJoin.Round))
                                drawPath(
                                    path = hand,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.verticalGradient(
                                        colors = if (isHolding) {
                                            listOf(Color.White, solarGold, prismCyan)
                                        } else {
                                            listOf(Color.White, dawnIvory, Color(0xFFA8F2FF))
                                        },
                                        startY = yPx,
                                        endY = yPx + 20f * scaleFactor
                                    )
                                )
                                drawLine(
                                    color = solarGold.copy(alpha = cursorAnimAlpha * 0.90f),
                                    start = Offset(xPx + 0.5f * scaleFactor, yPx + 17.4f * scaleFactor),
                                    end = Offset(xPx + 7.8f * scaleFactor, yPx + 17.4f * scaleFactor),
                                    strokeWidth = 1.4f * scaleFactor,
                                    cap = StrokeCap.Round
                                )
                                val tipStar = Offset(xPx + 0.35f * scaleFactor, yPx + 1.3f * scaleFactor)
                                drawFourPointStar(
                                    center = tipStar,
                                    radius = 2.2f * scaleFactor,
                                    rotationDeg = auraRotation * 0.4f,
                                    color = prismCyan,
                                    alpha = cursorAnimAlpha
                                )
                                drawCircle(
                                    color = solarGold.copy(alpha = cursorAnimAlpha),
                                    radius = 0.9f * scaleFactor,
                                    center = tipStar
                                )
                            }
                        }

                        CursorShape.TEXT -> {
                            val halfH = 9.5f * scaleFactor
                            val serif = 3.8f * scaleFactor
                            drawLine(outlineColor, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(dawnIvory.copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 1.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(prismCyan.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(solarGold.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                        }

                        CursorShape.MOVE -> {
                            rotate(degrees = cursorTilt * 0.5f, pivot = Offset(xPx, yPx)) {
                                val arm = 8.5f * scaleFactor
                                drawLine(outlineColor, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(outlineColor, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(prismCyan.copy(alpha = cursorAnimAlpha), Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(solarGold.copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawFourPointStar(
                                    center = Offset(xPx, yPx),
                                    radius = 2.7f * scaleFactor,
                                    rotationDeg = auraRotation * 0.5f,
                                    color = dawnIvory,
                                    alpha = cursorAnimAlpha
                                )
                            }
                        }

                        CursorShape.RESIZE -> {
                            val d = 7.5f * scaleFactor
                            drawLine(outlineColor, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(solarGold.copy(alpha = cursorAnimAlpha), Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                            drawFourPointStar(center = Offset(xPx - d, yPx - d), radius = 2.2f * scaleFactor, rotationDeg = 45f, color = prismCyan, alpha = cursorAnimAlpha)
                            drawFourPointStar(center = Offset(xPx + d, yPx + d), radius = 2.2f * scaleFactor, rotationDeg = 45f, color = solarGold, alpha = cursorAnimAlpha)
                        }
                    }
                }
            }
        }
    }
}
