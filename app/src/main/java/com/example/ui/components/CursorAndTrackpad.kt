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
import java.util.concurrent.Executors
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
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mouse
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
import com.example.ui.theme.AbyssalMidnight
import com.example.ui.theme.FontaineNavy
import com.example.ui.theme.HydroCardBorder
import com.example.ui.theme.HydroCyan
import com.example.ui.theme.HydroGlassDark
import com.example.ui.theme.HydroSurfaceElevated
import com.example.ui.theme.PneumaIce
import com.example.ui.theme.RoyalGold
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh

private object CursorClickAudioEngine {
    private const val SAMPLE_RATE = 44100
    private val executor = Executors.newSingleThreadExecutor()
    private var leftSlot = 0

    // Two round-robin static thunder-clap tracks so rapid clicks never cut off each other's tail
    private val leftTracks: List<AudioTrack?> by lazy {
        listOf(101, 277).map { seedOffset ->
            createStaticTrack(
                buildRealisticThunderSamples(
                    durationMs = 175,
                    hasPreLeader = false,
                    doubleStrike = false,
                    echoTapsMs = listOf(42.0, 92.0),
                    decayRate = 6.4,
                    crackIntensity = 0.85,
                    rumbleIntensity = 0.92,
                    amplitude = 0.72,
                    seedOffset = seedOffset
                )
            )
        }
    }

    private val rightTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildRealisticThunderSamples(
                durationMs = 240,
                hasPreLeader = false,
                doubleStrike = true,
                echoTapsMs = listOf(58.0, 125.0),
                decayRate = 5.2,
                crackIntensity = 0.82,
                rumbleIntensity = 1.0,
                amplitude = 0.74,
                seedOffset = 509
            )
        )
    }

    private val summonTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildRealisticThunderSamples(
                durationMs = 960,
                hasPreLeader = true,
                doubleStrike = true,
                echoTapsMs = listOf(135.0, 295.0, 485.0, 670.0),
                decayRate = 2.6,
                crackIntensity = 0.95,
                rumbleIntensity = 1.25,
                amplitude = 0.82,
                seedOffset = 911
            )
        )
    }

    private val dismissTrack: AudioTrack? by lazy {
        createStaticTrack(
            buildRealisticThunderSamples(
                durationMs = 620,
                hasPreLeader = false,
                doubleStrike = false,
                echoTapsMs = listOf(105.0, 240.0, 395.0),
                decayRate = 3.5,
                crackIntensity = 0.78,
                rumbleIntensity = 1.05,
                amplitude = 0.74,
                seedOffset = 433
            )
        )
    }

    private val shockwaveTier1Track: AudioTrack? by lazy {
        createStaticTrack(
            buildRealisticThunderSamples(
                durationMs = 1350,
                hasPreLeader = true,
                doubleStrike = true,
                echoTapsMs = listOf(140.0, 320.0, 560.0, 860.0),
                decayRate = 2.0,
                crackIntensity = 1.15,
                rumbleIntensity = 1.45,
                amplitude = 0.88,
                seedOffset = 1337
            )
        )
    }

    private val shockwaveTier2Track: AudioTrack? by lazy {
        createStaticTrack(
            buildRealisticThunderSamples(
                durationMs = 1720,
                hasPreLeader = true,
                doubleStrike = true,
                echoTapsMs = listOf(125.0, 290.0, 510.0, 790.0, 1120.0),
                decayRate = 1.65,
                crackIntensity = 1.38,
                rumbleIntensity = 1.72,
                amplitude = 0.93,
                seedOffset = 2029,
                fireRoarIntensity = 0.45
            )
        )
    }

    private val shockwaveTier3Track: AudioTrack? by lazy {
        createStaticTrack(
            buildRealisticThunderSamples(
                durationMs = 2150,
                hasPreLeader = true,
                doubleStrike = true,
                echoTapsMs = listOf(105.0, 240.0, 430.0, 680.0, 990.0, 1340.0),
                decayRate = 1.35,
                crackIntensity = 1.65,
                rumbleIntensity = 2.05,
                amplitude = 0.97,
                seedOffset = 3371,
                fireRoarIntensity = 0.85
            )
        )
    }

    private val tier1ReadyTrack: AudioTrack? by lazy {
        createStaticTrack(buildChargeReadySamples(baseHz = 1120.0, endHz = 1660.0, seedOffset = 773))
    }

    private val tier2ReadyTrack: AudioTrack? by lazy {
        createStaticTrack(buildChargeReadySamples(baseHz = 1480.0, endHz = 2240.0, seedOffset = 887))
    }

    private val tier3ReadyTrack: AudioTrack? by lazy {
        createStaticTrack(buildChargeReadySamples(baseHz = 1860.0, endHz = 2920.0, seedOffset = 991))
    }

    private val chargeExecutor = Executors.newSingleThreadExecutor()
    private val chargeStateLock = Any()
    @Volatile private var isChargingActive = false
    @Volatile private var liveChargeLevel = 0f
    private var chargeStreamRunning = false

    private fun buildChargeReadySamples(
        baseHz: Double = 1180.0,
        endHz: Double = 1700.0,
        seedOffset: Int = 773
    ): ShortArray {
        val durationMs = 165
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val env = (norm / 0.08).coerceIn(0.0, 1.0) * exp(-norm * 6.0)
            val freq = baseHz + (endHz - baseHz) * norm
            val shimmer = sin(2.0 * PI * freq * t) * 0.44 +
                sin(2.0 * PI * (freq * 1.5) * t) * 0.24
            val noise = deterministicNoise(i, seedOffset)
            val snap = (noise - prev) * 0.40 * exp(-norm * 13.0)
            prev = noise
            val sample = ((shimmer + snap) * env * 0.62 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun deterministicNoise(index: Int, seedOffset: Int): Double {
        var x = (index + seedOffset) * 747796405 + 289133645
        x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
        x = (x ushr 22) xor x
        return ((x and 0xFFFF) / 32767.5) - 1.0
    }

    /**
     * Synthesizes realistic atmospheric lightning & thunder without synthetic sine-beep sweeps:
     * 1) High-passed stepped leader crackles (air ionization snaps)
     * 2) Broadband close thunderclap punch (multi-band pink/brown noise + soft tanh saturation)
     * 3) Rolling sky echoes (delayed progressively low-passed storm reflections)
     */
    private fun buildRealisticThunderSamples(
        durationMs: Int,
        hasPreLeader: Boolean,
        doubleStrike: Boolean,
        echoTapsMs: List<Double>,
        decayRate: Double,
        crackIntensity: Double,
        rumbleIntensity: Double,
        amplitude: Double,
        seedOffset: Int,
        fireRoarIntensity: Double = 0.0
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        val rawBuf = DoubleArray(count)

        // Multi-pole filtered noise banks for organic low rumble, mid punch, and crisp crackle
        var lpDeep = 0.0
        var lpMid = 0.0
        var lpCrack = 0.0
        var prevRaw = 0.0
        var subBassAcc = 0.0

        val mainStrikeMs = if (hasPreLeader) 30.0 else 1.5

        for (i in 0 until count) {
            val n = deterministicNoise(i, seedOffset)
            // Pink-ish mid-low atmospheric texture
            lpDeep += 0.014 * (n - lpDeep)      // ~95Hz rumble
            lpMid += 0.055 * (n - lpMid)        // ~380Hz chest punch (clearly audible on phone speakers)
            lpCrack += 0.34 * (n - lpCrack)     // ~2.5kHz air rip
            val hpAir = n - prevRaw             // Crisp 6kHz-16kHz electric snap
            prevRaw = n

            // Ultra-low pressure thump via leaky integrator (no tonal pitch!)
            subBassAcc = (subBassAcc * 0.992) + lpDeep * 0.045

            val tMs = (i * 1000.0) / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()

            // Stepped leader micro-crackles before main thunderbolt on summon
            val leaderEnv = if (hasPreLeader && tMs < mainStrikeMs) {
                val burstGate = if (((i / 180) + seedOffset) % 3 == 0) 1.0 else 0.25
                (tMs / mainStrikeMs) * 0.42 * burstGate
            } else 0.0

            // Primary thunderbolt crack
            val dtMain = tMs - mainStrikeMs
            val mainCrackEnv = if (dtMain >= 0.0) {
                val attack = (dtMain / 1.2).coerceIn(0.0, 1.0)
                attack * exp(-dtMain / 14.0)
            } else 0.0

            // Secondary lightning fork crack
            val dtFork = tMs - (mainStrikeMs + 34.0)
            val forkCrackEnv = if (doubleStrike && dtFork >= 0.0) {
                exp(-dtFork / 12.0) * 0.65
            } else 0.0

            // Crisp non-periodic thunderclap crunch
            val clapCrunch = (hpAir * 0.48 + lpCrack * 0.72) * (leaderEnv + mainCrackEnv + forkCrackEnv) * crackIntensity

            // Heavy rolling rumble (main boom + slow organic modulation)
            val mainBoomEnv = if (dtMain >= 0.0) {
                val atk = (dtMain / 4.5).coerceIn(0.0, 1.0)
                atk * exp(-norm * decayRate)
            } else leaderEnv * 0.25

            val swellMod = 0.72 + 0.28 * sin(tMs * 0.042 + seedOffset) * sin(tMs * 0.019)
            val baseRumble = (lpDeep * 2.1 + lpMid * 1.15 + subBassAcc * 1.8) * mainBoomEnv * swellMod * rumbleIntensity

            // Blazing inferno roar + sizzling fire pops on high-tier shockwave blasts
            val fireSizzle = if (fireRoarIntensity > 0.01 && dtMain >= 0.0) {
                val fireEnv = ((dtMain / 25.0).coerceIn(0.0, 1.0)) * exp(-norm * 1.65)
                val emberPop = if (((i * 17 + seedOffset) and 511) < 12) 1.85 else 0.35
                (lpMid * 0.95 + lpCrack * 0.55 + hpAir * 0.22 * emberPop) * fireEnv * fireRoarIntensity
            } else 0.0

            rawBuf[i] = clapCrunch + baseRumble + fireSizzle
        }

        // Layer delayed rolling thunder echoes from distant cloud reflections
        val echoMix = rawBuf.copyOf()
        echoTapsMs.forEachIndexed { tapIdx, delayMs ->
            val delaySamples = ((delayMs * SAMPLE_RATE) / 1000.0).toInt()
            val gain = 0.56 * exp(-tapIdx * 0.45)
            var echoLp = 0.0
            val lpRate = (0.14 * exp(-tapIdx * 0.35)).coerceAtLeast(0.025)
            for (i in delaySamples until count) {
                echoLp += lpRate * (rawBuf[i - delaySamples] - echoLp)
                echoMix[i] += echoLp * gain
            }
        }

        // Soft analog-style tanh saturation + clean tail fade-out for maximum punch without harsh clipping
        for (i in 0 until count) {
            val norm = i.toDouble() / count.toDouble()
            val tailFade = if (norm > 0.80) ((1.0 - norm) / 0.20).coerceIn(0.0, 1.0) else 1.0
            val driven = tanh(echoMix[i] * 1.38) * tailFade
            val sample = (driven * amplitude * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = sample.toShort()
        }
        return out
    }

    private fun createStaticTrack(samples: ShortArray): AudioTrack? {
        return runCatching {
            val bytes = samples.size * 2
            val attrsBuilder = AudioAttributes.Builder()
                // Use USAGE_MEDIA so Android AudioPlaybackCapture / screen recorders capture clicks and thunder FX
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

    fun updateSkillChargeAudio(active: Boolean, chargeLevel: Float) {
        liveChargeLevel = chargeLevel.coerceIn(0f, 3.0f)
        if (!active) {
            isChargingActive = false
            return
        }
        isChargingActive = true
        synchronized(chargeStateLock) {
            if (chargeStreamRunning) return
            chargeStreamRunning = true
        }
        chargeExecutor.execute {
            var streamTrack: AudioTrack? = null
            try {
                val minBufBytes = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                val attrsBuilder = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    attrsBuilder.setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_ALL)
                }
                streamTrack = AudioTrack.Builder()
                    .setAudioAttributes(attrsBuilder.build())
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(SAMPLE_RATE)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(minBufBytes * 2)
                    .build()

                if (streamTrack.state != AudioTrack.STATE_INITIALIZED) return@execute
                streamTrack.play()

                val chunkSamples = 512
                val pcm = ShortArray(chunkSamples)
                var phase1 = 0.0
                var phase2 = 0.0
                var lfoPhase = 0.0
                var smoothCharge = liveChargeLevel.toDouble()
                var sampleIdx = 0
                var lpCrackle = 0.0
                var prevNoise = 0.0

                while (isChargingActive) {
                    val target = liveChargeLevel.toDouble()
                    for (i in 0 until chunkSamples) {
                        smoothCharge += (target - smoothCharge) * 0.004
                        val c = smoothCharge.coerceIn(0.0, 3.0)
                        val rampIn = (sampleIdx / (SAMPLE_RATE * 0.045)).coerceIn(0.0, 1.0)
                        // Rising Tesla coil pitch + high-voltage LFO pulse as charge climbs 0..300%
                        val baseHz = 118.0 + c * 145.0 + (c * c) * 18.0
                        val pulseRateHz = 7.0 + c * 6.5
                        phase1 = (phase1 + 2.0 * PI * baseHz / SAMPLE_RATE) % (2.0 * PI)
                        phase2 = (phase2 + 2.0 * PI * (baseHz * 2.01) / SAMPLE_RATE) % (2.0 * PI)
                        lfoPhase = (lfoPhase + 2.0 * PI * pulseRateHz / SAMPLE_RATE) % (2.0 * PI)

                        val hum = sin(phase1) * 0.45 + sin(phase2) * 0.28 + sin(phase1 * 3.0) * (0.14 + c * 0.06)
                        val n = deterministicNoise(sampleIdx, 409)
                        lpCrackle += 0.22 * (n - lpCrackle)
                        val spark = n - prevNoise
                        prevNoise = n

                        // Crackle bursts get denser and sharper at higher charge tiers
                        val snapGate = if (((sampleIdx * 13 + (c * 100).toInt()) and 255) < (14 + (c * 22).toInt())) 1.75 else 0.35
                        val arcNoise = (lpCrackle * 0.42 + spark * 0.34) * snapGate * (0.35 + c * 0.30)
                        val lfoMod = 0.78 + 0.22 * sin(lfoPhase)
                        val gain = (0.28 + c * 0.14).coerceAtMost(0.68)
                        val sig = tanh((hum * lfoMod + arcNoise) * (1.1 + c * 0.25)) * rampIn * gain
                        pcm[i] = (sig * Short.MAX_VALUE).toInt()
                            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                            .toShort()
                        sampleIdx++
                    }
                    streamTrack.write(pcm, 0, chunkSamples)
                }
            } catch (_: Throwable) {
                // Ignore audio interruption cleanly
            } finally {
                runCatching {
                    streamTrack?.pause()
                    streamTrack?.flush()
                    streamTrack?.release()
                }
                synchronized(chargeStateLock) {
                    chargeStreamRunning = false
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

    fun playThunderShockwave(powerLevel: Float) {
        when {
            powerLevel >= 2.35f -> triggerTrack(shockwaveTier3Track)
            powerLevel >= 1.55f -> triggerTrack(shockwaveTier2Track)
            else -> triggerTrack(shockwaveTier1Track)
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
        var clickRippleColor by remember { mutableStateOf(HydroCyan) }
        var skillChargeProgress by remember { mutableFloatStateOf(0f) }
        val shockwaveFxProgress = remember { Animatable(1f) }
        var shockwaveFxToken by remember { mutableIntStateOf(0) }
        var shockwavePowerLevel by remember { mutableFloatStateOf(1f) }
        var shockwaveAnchorPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }

        DisposableEffect(Unit) {
            onDispose {
                CursorClickAudioEngine.updateSkillChargeAudio(false, 0f)
            }
        }

        // Trackpad floating position in dp
        var padXDp by remember { mutableFloatStateOf((screenWidthDp - settings.trackpadWidthDp - 16f).coerceAtLeast(0f)) }
        var padYDp by remember { mutableFloatStateOf((screenHeightDp - settings.trackpadHeightDp - 56f).coerceAtLeast(0f)) }

        // Trackpad & Cursor appear/disappear transition + distinct screen-wide lightning FX states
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

        // Keep pad inside screen bounds (all 4 edges 0..max, allowing placement right down to the taskbar/Wi-Fi/Battery edge)
        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(0f, (screenWidthDp - settings.trackpadWidthDp).coerceAtLeast(0f))
            padYDp = padYDp.coerceIn(0f, (screenHeightDp - settings.trackpadHeightDp).coerceAtLeast(0f))
        }

        // Orchestrate trackpad appear/vanish animation, screen-wide storm portal FX, and thunder audio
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
                        animationSpec = tween(durationMillis = if (appearing) 720 else 520, easing = LinearEasing)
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
                delay(75L)
                trackpadPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.56f, stiffness = 310f)
                )
            } else {
                trackpadPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 390, easing = FastOutSlowInEasing)
                )
            }
        }

        // Orchestrate cursor appear (downward lightning strike) & vanish (upward lightning bolt + lingering dust)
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
                        animationSpec = tween(durationMillis = if (shouldShowCursor) 760 else 920, easing = LinearEasing)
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
                delay(85L)
                cursorPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.50f, stiffness = 340f)
                )
            } else {
                cursorPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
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
                    clickRippleColor = HydroCyan
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchClick(desktopRootView, cursorXpx, cursorYpx)
                },
                onRightClick = {
                    clickRippleColor = RoyalGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playRightClick()
                    PcTouchInjector.dispatchRightClickLongPress(desktopRootView, cursorXpx, cursorYpx, scope)
                },
                onLeftButtonDown = {
                    clickRippleColor = RoyalGold
                    clickRippleToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchDown(desktopRootView, cursorXpx, cursorYpx)
                },
                onLeftButtonUp = { downTime ->
                    PcTouchInjector.dispatchUp(desktopRootView, downTime, cursorXpx, cursorYpx)
                },
                onScrollDelta = { _ -> },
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
                onSkillChargingAudio = { active, level ->
                    if (settings.cursorSoundEnabled && active) {
                        CursorClickAudioEngine.updateSkillChargeAudio(true, level)
                    } else {
                        CursorClickAudioEngine.updateSkillChargeAudio(false, 0f)
                    }
                },
                onSkillTierReached = { tier ->
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playChargeTierUp(tier)
                },
                onReleaseShockwaveSkill = { powerLevel ->
                    CursorClickAudioEngine.updateSkillChargeAudio(false, 0f)
                    skillChargeProgress = 0f
                    val clampedPower = powerLevel.coerceIn(1f, 3f)
                    shockwaveAnchorPx = Offset(cursorXpx, cursorYpx)
                    shockwavePowerLevel = clampedPower
                    shockwaveFxToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playThunderShockwave(clampedPower)
                    onTriggerShockwave(cursorXpx, cursorYpx, clampedPower)
                    scope.launch {
                        shockwaveFxProgress.snapTo(0f)
                        shockwaveFxProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = (1180 + ((clampedPower - 1f) * 240)).toInt(),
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
                CursorClickAudioEngine.updateSkillChargeAudio(false, 0f)
            }
        }

        // Screen-wide Storm Portal & Branched Lightning Transition Overlay for Trackpad Appear / Disappear
        if (settings.cursorAnimationEnabled && trackpadScreenFxProgress.value < 1f) {
            val padCenterPx = Offset(
                x = (padXDp + settings.trackpadWidthDp * 0.5f) * density.density,
                y = (padYDp + settings.trackpadHeightDp * 0.5f) * density.density
            )
            TrackpadScreenLightningOverlay(
                progress = trackpadScreenFxProgress.value,
                isAppear = trackpadIsAppearing,
                fxToken = trackpadFxToken,
                padCenterPx = padCenterPx
            )
        }

        // Distinct Screen-wide Downward Thunder Strike (Appear) & Upward Bolt + Lingering Dust (Disappear) for Cursor
        if (settings.cursorAnimationEnabled && cursorScreenFxProgress.value < 1f) {
            CursorScreenLightningOverlay(
                progress = cursorScreenFxProgress.value,
                isAppear = cursorIsAppearing,
                fxToken = cursorFxToken,
                cursorPosPx = cursorFxAnchorPx
            )
        }

        // Epic Full-Screen Thunder Shockwave Burst released at 100%..300% Skill Charge
        if (shockwaveFxProgress.value < 1f) {
            CursorShockwaveOverlay(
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

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBranchedSkyBolt(
    start: Offset,
    end: Offset,
    boltColor: Color,
    coreColor: Color,
    strokePx: Float,
    jitterAmpPx: Float,
    alpha: Float,
    seed: Int,
    spawnForks: Boolean
) {
    if (alpha <= 0.02f) return
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(10f)
    val perpX = -dy / dist
    val perpY = dx / dist
    val steps = 9
    val path = Path()
    val forkPoints = mutableListOf<Pair<Offset, Double>>()
    val baseAngle = atan2(dy.toDouble(), dx.toDouble())

    for (s in 0..steps) {
        val f = s.toFloat() / steps.toFloat()
        val env = sin(f * PI).toFloat()
        val j = if (s == 0 || s == steps) 0f else lightningJitter(seed + s * 29) * jitterAmpPx * env
        val px = start.x + dx * f + perpX * j
        val py = start.y + dy * f + perpY * j
        if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
        if (spawnForks && (s == 3 || s == 6)) {
            val side = if (s == 3) 1.0 else -1.0
            forkPoints.add(Offset(px, py) to (baseAngle + side * (0.48 + lightningJitter(seed + s * 11) * 0.22)))
        }
    }

    drawPath(path, color = boltColor.copy(alpha = alpha * 0.26f), style = Stroke(width = strokePx * 3.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color = boltColor.copy(alpha = alpha * 0.94f), style = Stroke(width = strokePx * 1.3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(path, color = coreColor.copy(alpha = alpha * 0.96f), style = Stroke(width = strokePx * 0.50f, cap = StrokeCap.Round, join = StrokeJoin.Round))

    forkPoints.forEachIndexed { idx, (origin, ang) ->
        val forkLen = dist * (0.28f - idx * 0.05f)
        val mid = Offset(
            origin.x + cos(ang).toFloat() * (forkLen * 0.55f) + perpX * lightningJitter(seed + idx * 91) * (jitterAmpPx * 0.4f),
            origin.y + sin(ang).toFloat() * (forkLen * 0.55f) + perpY * lightningJitter(seed + idx * 91) * (jitterAmpPx * 0.4f)
        )
        val tip = Offset(
            mid.x + cos(ang + 0.22).toFloat() * (forkLen * 0.5f),
            mid.y + sin(ang + 0.22).toFloat() * (forkLen * 0.5f)
        )
        val forkPath = Path().apply {
            moveTo(origin.x, origin.y)
            lineTo(mid.x, mid.y)
            lineTo(tip.x, tip.y)
        }
        drawPath(forkPath, color = boltColor.copy(alpha = alpha * 0.20f), style = Stroke(width = strokePx * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(forkPath, color = boltColor.copy(alpha = alpha * 0.78f), style = Stroke(width = strokePx * 0.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
        drawPath(forkPath, color = coreColor.copy(alpha = alpha * 0.85f), style = Stroke(width = strokePx * 0.30f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
}

@Composable
private fun TrackpadScreenLightningOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    padCenterPx: Offset
) {
    val electricBlue = Color(0xFF00E5FF)
    val electricGold = Color(0xFFFFD54F)
    val paleGold = Color(0xFFFFF8D6)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val fadeOut = (1f - p).coerceIn(0f, 1f)
        val tick = (p * 16f).toInt() + fxToken * 37
        val cx = padCenterPx.x.coerceIn(32f, size.width - 32f)
        val cy = padCenterPx.y.coerceIn(32f, size.height - 32f)
        val target = Offset(cx, cy)

        val flashFlicker = if (isAppear) {
            val f1 = exp(-p * 7.5f)
            val f2 = if (p > 0.14f) exp(-(p - 0.14f) * 9.0f) * 0.75f else 0f
            (f1 + f2).coerceIn(0f, 1f)
        } else {
            val f1 = exp(-((p - 0.32f).coerceAtLeast(0f)) * 7.5f) * sin(p * PI).toFloat()
            f1.coerceIn(0f, 1f)
        }

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.White.copy(alpha = flashFlicker * 0.26f),
                    electricBlue.copy(alpha = flashFlicker * 0.22f),
                    electricGold.copy(alpha = flashFlicker * 0.14f),
                    Color.Transparent
                ),
                center = target,
                radius = maxOf(size.width, size.height) * 0.68f
            ),
            radius = maxOf(size.width, size.height) * 0.68f,
            center = target
        )

        if (isAppear) {
            val skyOrigins = listOf(
                Offset(cx - size.width * 0.26f, -12f),
                Offset(cx + size.width * 0.04f, -16f),
                Offset(cx + size.width * 0.28f, -10f)
            )
            val strikeReach = (p / 0.28f).coerceIn(0f, 1f)
            val strikeAlpha = ((1f - (p - 0.12f).coerceAtLeast(0f) / 0.62f)).coerceIn(0f, 1f)
            skyOrigins.forEachIndexed { idx, skyStart ->
                val isBlue = idx != 1
                val curEnd = Offset(
                    skyStart.x + (target.x - skyStart.x) * strikeReach,
                    skyStart.y + (target.y - skyStart.y) * strikeReach
                )
                drawBranchedSkyBolt(
                    start = skyStart,
                    end = curEnd,
                    boltColor = if (isBlue) electricBlue else electricGold,
                    coreColor = if (isBlue) PneumaIce else paleGold,
                    strokePx = if (idx == 1) 2.2.dp.toPx() else 1.7.dp.toPx(),
                    jitterAmpPx = 22.dp.toPx(),
                    alpha = strikeAlpha,
                    seed = tick * 19 + idx * 107,
                    spawnForks = true
                )
            }

            val portalR = 26.dp.toPx() + 145.dp.toPx() * (1f - (1f - p) * (1f - p))
            val portalAlpha = sin(p * PI).toFloat() * 0.92f
            val spinBase = p * 270f
            for (k in 0 until 4) {
                val isBlue = k % 2 == 0
                drawJaggedLightningArc(
                    center = target,
                    radius = portalR * (0.78f + (k % 2) * 0.18f),
                    startAngleDeg = spinBase * (if (isBlue) 1f else -1f) + k * 90f,
                    sweepAngleDeg = 68f,
                    segments = 7,
                    jitterAmpPx = 5.5.dp.toPx() * fadeOut,
                    boltColor = if (isBlue) electricBlue else electricGold,
                    coreColor = if (isBlue) PneumaIce else paleGold,
                    strokePx = 1.6.dp.toPx(),
                    alpha = portalAlpha,
                    seed = tick * 13 + k * 67,
                    addBranch = k < 2
                )
            }

            if (p > 0.18f) {
                val sp = ((p - 0.18f) / 0.82f).coerceIn(0f, 1f)
                val easedSp = 1f - (1f - sp) * (1f - sp)
                val sparkAlpha = (1f - sp) * 0.95f
                for (i in 0 until 20) {
                    val ang = (i * 18.0 + fxToken * 17.0) * PI / 180.0
                    val dist = (28.dp.toPx() + (if (i % 2 == 0) 175.dp.toPx() else 120.dp.toPx()) * easedSp)
                    val sx = target.x + cos(ang).toFloat() * dist
                    val sy = target.y + sin(ang).toFloat() * dist
                    val r = (if (i % 2 == 0) 4.4.dp.toPx() else 3.0.dp.toPx()) * (1f - sp * 0.55f)
                    val col = if (i % 2 == 0) electricBlue else electricGold
                    rotate(degrees = sp * 140f + i * 25f, pivot = Offset(sx, sy)) {
                        val star = Path().apply {
                            val inner = r * 0.28f
                            moveTo(sx, sy - r * 1.5f)
                            lineTo(sx + inner, sy - inner)
                            lineTo(sx + r * 1.5f, sy)
                            lineTo(sx + inner, sy + inner)
                            lineTo(sx, sy + r * 1.5f)
                            lineTo(sx - inner, sy + inner)
                            lineTo(sx - r * 1.5f, sy)
                            lineTo(sx - inner, sy - inner)
                            close()
                        }
                        drawPath(star, color = col.copy(alpha = sparkAlpha))
                        drawCircle(color = Color.White.copy(alpha = sparkAlpha * 0.85f), radius = r * 0.25f, center = Offset(sx, sy))
                    }
                }
            }
        } else {
            val implodeP = (p / 0.45f).coerceIn(0f, 1f)
            if (p < 0.52f) {
                val implodeR = (135.dp.toPx() * (1f - implodeP * 0.86f)).coerceAtLeast(8.dp.toPx())
                val implodeAlpha = (1f - (p / 0.52f)).coerceIn(0f, 1f)
                for (k in 0 until 4) {
                    val isBlue = k % 2 == 0
                    drawJaggedLightningArc(
                        center = target,
                        radius = implodeR,
                        startAngleDeg = -p * 420f + k * 90f,
                        sweepAngleDeg = 72f,
                        segments = 6,
                        jitterAmpPx = 4.5.dp.toPx(),
                        boltColor = if (isBlue) electricBlue else electricGold,
                        coreColor = if (isBlue) PneumaIce else paleGold,
                        strokePx = 1.6.dp.toPx(),
                        alpha = implodeAlpha,
                        seed = tick * 17 + k * 59,
                        addBranch = false
                    )
                }
            }

            if (p > 0.28f) {
                val burstP = ((p - 0.28f) / 0.72f).coerceIn(0f, 1f)
                val easedB = 1f - (1f - burstP) * (1f - burstP)
                val burstAlpha = (1f - burstP) * 0.94f

                drawCircle(
                    color = electricGold.copy(alpha = burstAlpha * 0.78f),
                    radius = 12.dp.toPx() + 140.dp.toPx() * easedB,
                    center = target,
                    style = Stroke(width = (2.6f * (1f - burstP * 0.6f)).dp.toPx())
                )
                drawCircle(
                    color = electricBlue.copy(alpha = burstAlpha * 0.68f),
                    radius = 8.dp.toPx() + 190.dp.toPx() * easedB,
                    center = target,
                    style = Stroke(width = (2.0f * (1f - burstP * 0.6f)).dp.toPx())
                )

                for (i in 0 until 18) {
                    val ang = (i * 20.0 + fxToken * 23.0) * PI / 180.0
                    val dist = 10.dp.toPx() + (if (i % 2 == 0) 155.dp.toPx() else 105.dp.toPx()) * easedB
                    val sx = target.x + cos(ang).toFloat() * dist
                    val sy = target.y + sin(ang).toFloat() * dist - burstP * 16.dp.toPx()
                    val r = (if (i % 3 == 0) 4.2.dp.toPx() else 2.8.dp.toPx()) * (1f - burstP * 0.5f)
                    val col = if (i % 2 == 0) electricBlue else electricGold
                    drawCircle(color = col.copy(alpha = burstAlpha * 0.45f), radius = r * 1.8f, center = Offset(sx, sy))
                    drawCircle(color = Color.White.copy(alpha = burstAlpha), radius = r * 0.65f, center = Offset(sx, sy))
                }
            }
        }
    }
}

/**
 * Distinct screen-wide lightning FX dedicated exclusively to the PC Cursor:
 * - Appear: Heavy downward thunderbolt column striking directly onto the cursor + 3D perspective shockwaves & crystal shards.
 * - Disappear: High-velocity upward lightning spear launching straight skyward + lingering shimmering electric dust motes.
 */
@Composable
private fun CursorScreenLightningOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    cursorPosPx: Offset
) {
    val electricBlue = Color(0xFF00E5FF)
    val electricGold = Color(0xFFFFD54F)
    val paleGold = Color(0xFFFFF8D6)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val tick = (p * 20f).toInt() + fxToken * 53
        val cx = cursorPosPx.x.coerceIn(20f, size.width - 20f)
        val cy = cursorPosPx.y.coerceIn(20f, size.height - 20f)
        val anchor = Offset(cx, cy)

        if (isAppear) {
            // 1A. Vertical Atmospheric Sky-Column Illumination over the Cursor Strike Line
            val impactT = ((p - 0.14f).coerceAtLeast(0f) / 0.86f).coerceIn(0f, 1f)
            val skyFlash = (exp(-p * 6.5f) + if (p > 0.14f) exp(-(p - 0.14f) * 8.5f) * 0.9f else 0f).coerceIn(0f, 1f)

            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        electricBlue.copy(alpha = skyFlash * 0.16f),
                        Color.White.copy(alpha = skyFlash * 0.18f),
                        electricGold.copy(alpha = skyFlash * 0.14f),
                        Color.Transparent
                    ),
                    startX = cx - 110.dp.toPx(),
                    endX = cx + 110.dp.toPx()
                ),
                topLeft = Offset((cx - 110.dp.toPx()).coerceAtLeast(0f), 0f),
                size = Size(220.dp.toPx(), cy + 80.dp.toPx())
            )

            // 2A. Massive Downward Sky-to-Cursor Lightning Strike (races straight down to anchor!)
            val strikeReach = (p / 0.22f).coerceIn(0f, 1f)
            val strikeAlpha = ((1f - (p - 0.16f).coerceAtLeast(0f) / 0.56f)).coerceIn(0f, 1f)
            val boltTop = Offset(cx + lightningJitter(fxToken * 17) * 18.dp.toPx(), -22f)
            val boltCurrentTip = Offset(
                boltTop.x + (cx - boltTop.x) * strikeReach,
                boltTop.y + (cy - boltTop.y) * strikeReach
            )

            // Main intense Gold-cored & Blue-haloed downward thunderbolt
            drawBranchedSkyBolt(
                start = boltTop,
                end = boltCurrentTip,
                boltColor = electricBlue,
                coreColor = Color.White,
                strokePx = 3.2.dp.toPx(),
                jitterAmpPx = 20.dp.toPx(),
                alpha = strikeAlpha,
                seed = tick * 23 + 11,
                spawnForks = true
            )
            // Intertwined Secondary Royal Gold Helix Bolt
            drawBranchedSkyBolt(
                start = Offset(boltTop.x + 14.dp.toPx(), -18f),
                end = boltCurrentTip,
                boltColor = electricGold,
                coreColor = paleGold,
                strokePx = 1.9.dp.toPx(),
                jitterAmpPx = 26.dp.toPx(),
                alpha = strikeAlpha * 0.92f,
                seed = tick * 31 + 97,
                spawnForks = true
            )

            // 3A. Ground-Plane 3D Perspective Shockwaves & Upward Rebound Sparks on Impact
            if (p >= 0.14f) {
                val easedImpact = 1f - (1f - impactT) * (1f - impactT)
                val impactAlpha = (1f - impactT).coerceIn(0f, 1f)

                // Impact Bloom
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = impactAlpha * 0.78f),
                            electricGold.copy(alpha = impactAlpha * 0.45f),
                            electricBlue.copy(alpha = impactAlpha * 0.25f),
                            Color.Transparent
                        ),
                        center = anchor,
                        radius = 72.dp.toPx()
                    ),
                    radius = 72.dp.toPx(),
                    center = anchor
                )

                // Twin 3D Elliptical Impact Rings (distinct horizontal perspective waves)
                val rx1 = 14.dp.toPx() + 148.dp.toPx() * easedImpact
                val ry1 = rx1 * 0.34f
                drawOval(
                    color = electricBlue.copy(alpha = impactAlpha * 0.88f),
                    topLeft = Offset(cx - rx1, cy - ry1),
                    size = Size(rx1 * 2f, ry1 * 2f),
                    style = Stroke(width = (3.0f * (1f - impactT * 0.6f)).dp.toPx())
                )
                val rx2 = 8.dp.toPx() + 104.dp.toPx() * easedImpact
                val ry2 = rx2 * 0.34f
                drawOval(
                    color = electricGold.copy(alpha = impactAlpha * 0.90f),
                    topLeft = Offset(cx - rx2, cy - ry2),
                    size = Size(rx2 * 2f, ry2 * 2f),
                    style = Stroke(width = (2.2f * (1f - impactT * 0.5f)).dp.toPx())
                )

                // 14 Rebounding Diamond Shards & Star Sparks bursting upward and outward from impact
                for (i in 0 until 14) {
                    val spreadAng = (-165.0 + i * (150.0 / 13.0)) * PI / 180.0
                    val launchDist = 16.dp.toPx() + (if (i % 2 == 0) 118.dp.toPx() else 78.dp.toPx()) * easedImpact
                    val sx = cx + cos(spreadAng).toFloat() * launchDist
                    val sy = cy + sin(spreadAng).toFloat() * launchDist + (impactT * impactT * 26.dp.toPx())
                    val col = if (i % 2 == 0) electricBlue else electricGold
                    val r = (if (i % 3 == 0) 3.8.dp.toPx() else 2.5.dp.toPx()) * (1f - impactT * 0.55f)
                    drawCircle(color = col.copy(alpha = impactAlpha * 0.48f), radius = r * 1.9f, center = Offset(sx, sy))
                    drawCircle(color = Color.White.copy(alpha = impactAlpha * 0.95f), radius = r * 0.65f, center = Offset(sx, sy))
                }
            }
        } else {
            // 1B. DISAPPEAR: Cursor Ignites & Launches a Lightning Bolt Straight Upward Off Screen!
            val igniteAlpha = exp(-p * 6.0f).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = igniteAlpha * 0.72f),
                        electricGold.copy(alpha = igniteAlpha * 0.48f),
                        electricBlue.copy(alpha = igniteAlpha * 0.28f),
                        Color.Transparent
                    ),
                    center = anchor,
                    radius = 56.dp.toPx()
                ),
                radius = 56.dp.toPx(),
                center = anchor
            )

            // Expanding compact ground departure ring
            if (p < 0.55f) {
                val ringT = (p / 0.55f).coerceIn(0f, 1f)
                val rx = 6.dp.toPx() + 68.dp.toPx() * (1f - (1f - ringT) * (1f - ringT))
                val ry = rx * 0.36f
                drawOval(
                    color = electricGold.copy(alpha = (1f - ringT) * 0.85f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 2.0.dp.toPx())
                )
            }

            // 2B. Upward Sky-Launching Lightning Bolt (shoots straight up from cursor -> top edge -26f)
            if (p < 0.64f) {
                val launchP = (p / 0.64f).coerceIn(0f, 1f)
                // Head rockets upward quickly (0..0.38), tail follows upward into the sky (0.20..1.0)
                val headReach = (launchP / 0.36f).coerceIn(0f, 1f)
                val tailLift = ((launchP - 0.16f) / 0.84f).coerceIn(0f, 1f)
                val easedHead = 1f - (1f - headReach) * (1f - headReach)
                val easedTail = tailLift * tailLift

                val topEdgeY = -26f
                val headY = cy + (topEdgeY - cy) * easedHead
                val tailY = cy + (topEdgeY - cy) * easedTail
                val boltAlpha = (1f - launchP * launchP).coerceIn(0f, 1f)

                if (tailY > headY + 6f) {
                    val tailOrigin = Offset(cx, tailY)
                    val skyTarget = Offset(cx + lightningJitter(fxToken * 19) * 10.dp.toPx(), headY)

                    // Glowing vertical ion vapor beam behind the ascending bolt
                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = boltAlpha * 0.35f),
                                electricBlue.copy(alpha = boltAlpha * 0.25f),
                                electricGold.copy(alpha = boltAlpha * 0.18f),
                                Color.Transparent
                            ),
                            startY = headY.coerceAtLeast(0f),
                            endY = cy
                        ),
                        start = Offset(cx, headY.coerceAtLeast(0f)),
                        end = Offset(cx, cy),
                        strokeWidth = 14.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Primary Ascending Electric Gold & Blue Spear Bolts
                    drawBranchedSkyBolt(
                        start = tailOrigin,
                        end = skyTarget,
                        boltColor = electricGold,
                        coreColor = paleGold,
                        strokePx = 2.8.dp.toPx(),
                        jitterAmpPx = 15.dp.toPx(),
                        alpha = boltAlpha,
                        seed = tick * 29 + 3,
                        spawnForks = true
                    )
                    drawBranchedSkyBolt(
                        start = Offset(tailOrigin.x + 4.dp.toPx(), tailOrigin.y),
                        end = Offset(skyTarget.x - 5.dp.toPx(), skyTarget.y),
                        boltColor = electricBlue,
                        coreColor = Color.White,
                        strokePx = 2.0.dp.toPx(),
                        jitterAmpPx = 18.dp.toPx(),
                        alpha = boltAlpha * 0.94f,
                        seed = tick * 37 + 71,
                        spawnForks = true
                    )

                    // Blazing Ascension Spearhead Orb at the tip shooting upward
                    if (headY > -12f) {
                        drawCircle(
                            color = electricBlue.copy(alpha = boltAlpha * 0.45f),
                            radius = 16.dp.toPx(),
                            center = skyTarget
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = boltAlpha * 0.96f),
                            radius = 5.dp.toPx(),
                            center = skyTarget
                        )
                    }
                }
            }

            // 3B. Lingering Electric Dust & Shimmering Motes ("để lại tí bụi nx")
            if (p > 0.06f) {
                val dustT = ((p - 0.06f) / 0.94f).coerceIn(0f, 1f)
                val dustEnvelope = ((dustT / 0.12f).coerceIn(0f, 1f)) * (1f - dustT * dustT)
                for (d in 0 until 32) {
                    val seed = fxToken * 97 + d * 41
                    val baseAngle = (lightningJitter(seed) * PI).toFloat()
                    val radialSpread = (4.dp.toPx() + ((d % 7) / 6f) * 34.dp.toPx()) * (0.4f + 0.6f * dustT)
                    val heightOffset = ((d % 5) / 4f) * 84.dp.toPx()
                    val swayX = sin(dustT * 7.5f + d * 1.1f) * 5.dp.toPx()
                    val floatUp = dustT * (18.dp.toPx() + (d % 4) * 9.dp.toPx())

                    val dx = cx + cos(baseAngle) * radialSpread + swayX
                    val dy = cy - heightOffset * (0.25f + 0.75f * dustT) - floatUp + sin(baseAngle) * (radialSpread * 0.45f)

                    val twinkle = 0.45f + 0.55f * sin(dustT * 14f + d * 2.3f).let { it * it }
                    val alpha = (dustEnvelope * twinkle).coerceIn(0f, 1f)
                    if (alpha > 0.02f) {
                        val moteRadius = (1.1f + (d % 3) * 0.75f).dp.toPx() * (1f - dustT * 0.35f)
                        val moteColor = when (d % 4) {
                            0 -> electricBlue
                            1 -> electricGold
                            2 -> PneumaIce
                            else -> paleGold
                        }
                        // Soft dust glow halo + bright fine speck core
                        drawCircle(
                            color = moteColor.copy(alpha = alpha * 0.42f),
                            radius = moteRadius * 2.4f,
                            center = Offset(dx, dy)
                        )
                        drawCircle(
                            color = moteColor.copy(alpha = alpha * 0.90f),
                            radius = moteRadius,
                            center = Offset(dx, dy)
                        )
                        if (d % 3 == 0) {
                            drawCircle(
                                color = Color.White.copy(alpha = alpha * 0.92f),
                                radius = moteRadius * 0.45f,
                                center = Offset(dx, dy)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CursorShockwaveOverlay(
    progress: Float,
    fxToken: Int,
    originPx: Offset,
    powerLevel: Float = 1f
) {
    val power = powerLevel.coerceIn(1f, 3f)
    val palette = shockwavePaletteForCharge(power)
    val fireRed = Color(0xFFFF3D00)
    val fireOrange = Color(0xFFFF9100)
    val fireGold = Color(0xFFFFEA00)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val powerBoost = 1f + (power - 1f) * 0.45f
        val tick = (p * (24f + power * 6f)).toInt() + fxToken * 67
        val ox = originPx.x.coerceIn(8f, size.width - 8f)
        val oy = originPx.y.coerceIn(8f, size.height - 8f)
        val origin = Offset(ox, oy)
        val screenDiag = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
        val maxWaveRadius = screenDiag * 1.15f

        // 1. Intense Atmospheric Discharge Flash around Origin + Screen Tint when Overcharged
        val flashAlpha = exp(-p * (6.2f - power * 0.7f)).coerceIn(0f, 1f)
        if (flashAlpha > 0.02f) {
            if (power >= 1.5f) {
                drawRect(
                    color = palette.primary.copy(alpha = flashAlpha * (0.08f + (power - 1.5f) * 0.07f))
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (flashAlpha * 0.78f * powerBoost).coerceAtMost(0.95f)),
                        palette.secondary.copy(alpha = (flashAlpha * 0.50f * powerBoost).coerceAtMost(0.85f)),
                        palette.primary.copy(alpha = (flashAlpha * 0.34f * powerBoost).coerceAtMost(0.75f)),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = (maxWaveRadius * 0.52f).coerceAtLeast(80f)
                ),
                radius = (maxWaveRadius * 0.52f).coerceAtLeast(80f),
                center = origin
            )
        }

        // 2. Massive Expanding Triple Shockwave Rings (Lightning Plasma + Blazing Fire Ring!)
        val leadRadius = (p * maxWaveRadius).coerceAtLeast(6.dp.toPx())
        val waveAlpha = (1f - p * 0.86f).coerceIn(0f, 1f)

        // Outer heat/plasma pressure corona
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.primary.copy(alpha = waveAlpha * 0.18f),
                    fireOrange.copy(alpha = waveAlpha * 0.22f * powerBoost.coerceAtMost(1.5f)),
                    Color.White.copy(alpha = waveAlpha * 0.42f),
                    palette.secondary.copy(alpha = waveAlpha * 0.26f),
                    Color.Transparent
                ),
                center = origin,
                radius = (leadRadius + 46.dp.toPx() * powerBoost).coerceAtLeast(12f)
            ),
            radius = (leadRadius + 46.dp.toPx() * powerBoost).coerceAtLeast(12f),
            center = origin
        )

        // Lead Evolved-Color Lightning Shockwave Ring
        drawCircle(
            color = palette.primary.copy(alpha = waveAlpha * 0.90f),
            radius = leadRadius,
            center = origin,
            style = Stroke(width = (5.4f * powerBoost * (1f - p * 0.42f)).dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = waveAlpha * 0.92f),
            radius = leadRadius,
            center = origin,
            style = Stroke(width = (2.0f * powerBoost * (1f - p * 0.38f)).dp.toPx())
        )

        // Crackling Jagged Electric Arcs riding around the shockwave ring perimeter
        val arcSegs = if (power >= 2.0f) 10 else 8
        for (seg in 0 until arcSegs) {
            val isPrimaryArc = seg % 2 == 0
            drawJaggedLightningArc(
                center = origin,
                radius = leadRadius,
                startAngleDeg = p * 110f * (if (isPrimaryArc) 1f else -1f) + seg * (360f / arcSegs),
                sweepAngleDeg = (360f / arcSegs) * 0.72f,
                segments = 6,
                jitterAmpPx = (9.5f * powerBoost * (1f - p * 0.30f)).dp.toPx(),
                boltColor = if (isPrimaryArc) palette.primary else palette.secondary,
                coreColor = if (isPrimaryArc) Color.White else palette.core,
                strokePx = (1.9f + (power - 1f) * 0.55f).dp.toPx(),
                alpha = waveAlpha * 0.94f,
                seed = tick * 19 + seg * 53,
                addBranch = seg % 2 == 0 || power >= 1.8f
            )
        }

        // Trailing Blazing Fire & Plasma Ignition Wave (igniting apps & battery bar in its wake!)
        if (p > 0.045f) {
            val p2 = ((p - 0.045f) / 0.955f).coerceIn(0f, 1f)
            val r2 = (p2 * maxWaveRadius * 0.93f).coerceAtLeast(4.dp.toPx())
            val alpha2 = (1f - p2).coerceIn(0f, 1f) * 0.90f
            drawCircle(
                color = palette.secondary.copy(alpha = alpha2),
                radius = r2,
                center = origin,
                style = Stroke(width = (3.8f * powerBoost * (1f - p2 * 0.38f)).dp.toPx())
            )
            // Scorching fire-wake inner ring
            val rFire = (r2 * 0.89f).coerceAtLeast(2.dp.toPx())
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(fireRed.copy(alpha = alpha2 * 0.75f), fireOrange.copy(alpha = alpha2 * 0.85f), fireGold.copy(alpha = alpha2 * 0.75f), fireRed.copy(alpha = alpha2 * 0.75f)),
                    center = origin
                ),
                radius = rFire,
                center = origin,
                style = Stroke(width = (3.0f * powerBoost * (1f - p2 * 0.4f)).dp.toPx())
            )
        }

        // 3. Scaled Radial Branched Lightning Bolts radiating across the screen (14 -> 26 bolts!)
        if (p < 0.78f) {
            val boltP = (p / 0.78f).coerceIn(0f, 1f)
            val boltLen = (26.dp.toPx() + maxWaveRadius * (0.58f + (power - 1f) * 0.14f) * (1f - (1f - boltP) * (1f - boltP)))
            val boltAlpha = (1f - boltP).coerceIn(0f, 1f) * 0.96f
            val boltCount = 14 + ((power - 1f) * 6f).toInt()
            for (k in 0 until boltCount) {
                val ang = (k * (360.0 / boltCount) + fxToken * 17.0) * PI / 180.0
                val endPt = Offset(
                    ox + cos(ang).toFloat() * boltLen,
                    oy + sin(ang).toFloat() * boltLen
                )
                val isPrimary = k % 2 == 0
                drawBranchedSkyBolt(
                    start = origin,
                    end = endPt,
                    boltColor = if (isPrimary) palette.primary else palette.secondary,
                    coreColor = if (isPrimary) Color.White else palette.core,
                    strokePx = (if (k % 3 == 0) 2.4f else 1.7f).let { it * (1f + (power - 1f) * 0.25f) }.dp.toPx(),
                    jitterAmpPx = (16f + (power - 1f) * 5f).dp.toPx(),
                    alpha = boltAlpha,
                    seed = tick * 17 + k * 79,
                    spawnForks = k % 2 == 0 || power >= 1.6f
                )
            }
        }

        // 4. High-Velocity Electric & Fiery Ember Sparks blasted outward with the wavefront
        val sparkAlpha = (1f - p).coerceIn(0f, 1f)
        val sparkCount = 32 + ((power - 1f) * 16f).toInt()
        for (i in 0 until sparkCount) {
            val ang = (i * (360.0 / sparkCount) + fxToken * 29.0) * PI / 180.0
            val dist = (leadRadius * (0.42f + (i % 5) * 0.135f)).coerceAtLeast(10f)
            val sx = ox + cos(ang).toFloat() * dist
            val sy = oy + sin(ang).toFloat() * dist
            val col = when (i % 3) {
                0 -> palette.primary
                1 -> palette.secondary
                else -> fireOrange
            }
            val r = (if (i % 3 == 0) 4.8.dp.toPx() else 3.0.dp.toPx()) * powerBoost.coerceAtMost(1.4f) * (1f - p * 0.42f)
            drawCircle(color = col.copy(alpha = sparkAlpha * 0.50f), radius = r * 2.1f, center = Offset(sx, sy))
            drawCircle(color = Color.White.copy(alpha = sparkAlpha * 0.94f), radius = r * 0.65f, center = Offset(sx, sy))
        }
    }
}

private data class PadSurfaceSpark(
    val x: Float,
    val y: Float,
    val bornAtMs: Long,
    val isBlue: Boolean,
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
    onScrollDelta: (Float) -> Unit,
    onScrollStart: () -> Long,
    onScrollMove: (Long, Float) -> Unit,
    onScrollEnd: (Long, Float) -> Unit,
    onHoldingChanged: (Boolean) -> Unit,
    onHideTrackpad: () -> Unit,
    onSkillChargeChanged: (Float) -> Unit,
    onSkillChargingAudio: (Boolean, Float) -> Unit,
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
    val surfaceSparks = remember { mutableStateListOf<PadSurfaceSpark>() }
    var surfaceFrameMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var lastSparkEmitPos by remember { mutableStateOf<Offset?>(null) }
    var isSkillCharging by remember { mutableStateOf(false) }
    var skillCharge by remember { mutableFloatStateOf(0f) }

    // Smooth drag-tilt physics when moving the floating trackpad window
    var padDragVelX by remember { mutableFloatStateOf(0f) }
    var isDraggingPad by remember { mutableStateOf(false) }
    val padDragTilt by animateFloatAsState(
        targetValue = if (animationsEnabled && isDraggingPad) (padDragVelX * 0.28f).coerceIn(-6.5f, 6.5f) else 0f,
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
    val electricBlue = Color(0xFF00E5FF)
    val electricGold = Color(0xFFFFD54F)
    val paleGold = Color(0xFFFFF8D6)

    val padInfinite = rememberInfiniteTransition(label = "trackpad_lightning")
    val padCycle by padInfinite.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "pad_lightning_cycle"
    )
    val padPulse by padInfinite.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pad_lightning_pulse"
    )

    // Decay touchpad finger wake sparks smoothly at 60fps
    LaunchedEffect(surfaceSparks.size, animationsEnabled) {
        if (!animationsEnabled) {
            surfaceSparks.clear()
            return@LaunchedEffect
        }
        while (surfaceSparks.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                surfaceFrameMs = now
                surfaceSparks.removeAll { now - it.bornAtMs >= 380L }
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
            onSkillChargingAudio(false, 0f)
        }
    }

    val chargePalette = shockwavePaletteForCharge(skillCharge)
    val shapeLabel = when {
        isSkillCharging && skillCharge >= 2.95f -> "MAX 300% 🔥 Release!"
        isSkillCharging && skillCharge >= 2.0f -> "INFERNO ${(skillCharge * 100).toInt()}% 🔥"
        isSkillCharging && skillCharge >= 1.0f -> "OVERCHARGE ${(skillCharge * 100).toInt()}% ⚡"
        isSkillCharging -> "Charging ⚡ ${(skillCharge * 100).toInt()}%"
        isHoldingNow -> "Thunder Hold • Dragging"
        else -> when (cursorShape) {
            CursorShape.ARROW -> "Thunder Pad"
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
                    val scale = 0.36f + 0.64f * p
                    scaleX = scale
                    scaleY = 0.28f + 0.72f * p
                    rotationX = (1f - p.coerceIn(0f, 1f)) * 28f
                    rotationZ = (1f - p.coerceIn(0f, 1f)) * -4.5f + padDragTilt
                    translationY = (1f - p) * with(density) { 28.dp.toPx() }
                } else {
                    val scale = 0.16f + 0.84f * p
                    scaleX = scale
                    scaleY = scale
                    rotationX = (1f - p.coerceIn(0f, 1f)) * -20f
                    rotationZ = (1f - p.coerceIn(0f, 1f)) * 9f + padDragTilt
                    translationY = (1f - p) * with(density) { -12.dp.toPx() }
                }
            }
            .size(width = liveWidthDp.dp, height = liveHeightDp.dp)
            .shadow(18.dp, RoundedCornerShape(14.dp), ambientColor = electricBlue, spotColor = electricGold)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color(0xFF061126).copy(alpha = 0.92f),
                        Color(0xFF0B1A34).copy(alpha = 0.90f),
                        Color(0xFF17182B).copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = if (isHoldingNow) {
                        listOf(electricGold, electricBlue, electricGold)
                    } else {
                        listOf(electricBlue, electricGold, electricBlue)
                    }
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("virtual_trackpad")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Blue & Gold Thunder Header Bar with - / + Size Controls + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(30.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = listOf(
                                Color(0xFF07162E).copy(alpha = 0.96f),
                                Color(0xFF111C38).copy(alpha = 0.94f),
                                Color(0xFF1B1928).copy(alpha = 0.96f)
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
                    .padding(horizontal = 8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(
                        Icons.Rounded.Mouse,
                        contentDescription = null,
                        tint = if (isHoldingNow) electricGold else electricBlue,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                    Text(
                        text = shapeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHoldingNow) electricGold else if (cursorShape == CursorShape.ARROW) PneumaIce else electricBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Minus (-) / Plus (+) Trackpad Size Controls
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 22.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF0E2142))
                            .border(0.8.dp, electricBlue.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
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
                            tint = electricBlue,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 22.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(Color(0xFF231D12))
                            .border(0.8.dp, electricGold.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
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
                            tint = electricGold,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(2.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(0.7.dp, electricGold.copy(alpha = 0.35f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onHideTrackpad)
                            .testTag("trackpad_hide_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide Trackpad", tint = paleGold, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Thin Blue-Gold divider bar under header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Brush.horizontalGradient(listOf(electricBlue.copy(alpha = 0.7f), electricGold.copy(alpha = 0.85f), electricBlue.copy(alpha = 0.7f))))
            )

            // Middle Touch Surface + Right Scroll Strip
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Touchpad Surface (Slide = move cursor, Tap = click, Press & Hold = HOLD/DRAG state, 2-finger tap = Right click)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(10.dp))
                        .background(
                            Brush.radialGradient(
                                colors = if (isHoldingNow) {
                                    listOf(
                                        Color(0xFF3A2A0E).copy(alpha = 0.90f),
                                        Color(0xFF0A162C).copy(alpha = 0.95f)
                                    )
                                } else {
                                    listOf(
                                        Color(0xFF0D2850).copy(alpha = 0.86f),
                                        Color(0xFF050D1E).copy(alpha = 0.94f)
                                    )
                                }
                            )
                        )
                        .border(
                            width = if (isHoldingNow) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isHoldingNow) {
                                    listOf(electricGold, electricBlue, electricGold)
                                } else {
                                    listOf(electricBlue.copy(alpha = 0.65f), electricGold.copy(alpha = 0.55f))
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
                                lastSparkEmitPos = down.position
                                if (animationsEnabled) {
                                    surfaceSparks.add(PadSurfaceSpark(down.position.x, down.position.y, downTimeMs, isBlue = true, radius = 14f))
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
                                            val prevSpark = lastSparkEmitPos
                                            if (prevSpark == null || hypot((primary.position.x - prevSpark.x).toDouble(), (primary.position.y - prevSpark.y).toDouble()) >= 14.0) {
                                                lastSparkEmitPos = primary.position
                                                surfaceSparks.add(
                                                    PadSurfaceSpark(
                                                        x = primary.position.x,
                                                        y = primary.position.y,
                                                        bornAtMs = SystemClock.uptimeMillis(),
                                                        isBlue = (surfaceSparks.size % 2 == 0) && !isHoldingThisGesture,
                                                        radius = 10f
                                                    )
                                                )
                                                if (surfaceSparks.size > 18) surfaceSparks.removeAt(0)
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
                                    lastSparkEmitPos = null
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
                    // Blue & Gold matrix dots + fluid finger wake ripples & crackling surface bolts
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val step = 18.dp.toPx()
                        var row = 0
                        var y = step
                        while (y < size.height - 6f) {
                            var col = 0
                            var x = step
                            while (x < size.width - 6f) {
                                val useGold = ((row + col) % 2 == 1) || isHoldingNow
                                drawCircle(
                                    color = (if (useGold) electricGold else electricBlue).copy(
                                        alpha = if (isHoldingNow) 0.28f else 0.16f
                                    ),
                                    radius = 1.25.dp.toPx(),
                                    center = Offset(x, y)
                                )
                                x += step
                                col++
                            }
                            y += step
                            row++
                        }

                        // Liquid electric finger wake ripples on the pad surface
                        if (animationsEnabled && surfaceSparks.isNotEmpty()) {
                            val nowMs = surfaceFrameMs
                            surfaceSparks.forEach { sp ->
                                val t = ((nowMs - sp.bornAtMs).toFloat() / 380f).coerceIn(0f, 1f)
                                val a = (1f - t) * 0.72f
                                val col = if (sp.isBlue) electricBlue else electricGold
                                drawCircle(
                                    color = col.copy(alpha = a),
                                    radius = (sp.radius * (0.4f + t * 1.4f)).dp.toPx(),
                                    center = Offset(sp.x, sp.y),
                                    style = Stroke(width = 1.2.dp.toPx() * (1f - t * 0.5f))
                                )
                            }
                        }

                        // Active finger lightning aura inside the touchpad surface
                        val touchPt = activeTouchPos
                        if (animationsEnabled && touchPt != null) {
                            val padTick = (padCycle * 15f).toInt()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        electricBlue.copy(alpha = 0.36f),
                                        electricGold.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    center = touchPt,
                                    radius = 30.dp.toPx()
                                ),
                                radius = 30.dp.toPx(),
                                center = touchPt
                            )
                            for (a in 0..3) {
                                val ang = (padCycle * 7f + a * 90f) * PI / 180.0
                                drawRadialStrikeBolt(
                                    origin = touchPt,
                                    angleRad = ang,
                                    length = 20.dp.toPx(),
                                    jitterAmpPx = 2.8.dp.toPx(),
                                    boltColor = if (a % 2 == 0) electricBlue else electricGold,
                                    coreColor = if (a % 2 == 0) PneumaIce else paleGold,
                                    strokePx = 1.15.dp.toPx(),
                                    alpha = 0.92f,
                                    seed = padTick * 11 + a * 43
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isHoldingNow) "HOLD ACTIVE • Slide to drag" else "Slide • Tap click • Hold drag",
                        fontSize = 9.sp,
                        fontWeight = if (isHoldingNow) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isHoldingNow) electricGold else PneumaIce.copy(alpha = 0.58f),
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 4.dp)
                    )
                }

                // Vertical Scroll Strip (Blue & Gold Lightning Accent)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF0A1C3A).copy(alpha = 0.85f))
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(electricBlue.copy(alpha = 0.65f), electricGold.copy(alpha = 0.65f))),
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
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Scroll", tint = electricGold, modifier = Modifier.size(15.dp))
                }
            }

            // Bottom Left / Thunder Skill / Drag-Lock / Right Click Buttons + Resize Handle (Blue & Gold Theme)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .padding(start = 6.dp, end = 4.dp, bottom = 5.dp)
            ) {
                // Left Click (Electric Blue pill with spring press animation)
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
                                listOf(Color(0xFF0B2447).copy(alpha = 0.94f), Color(0xFF0E2C56).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, if (leftBtnPressed) electricGold else electricBlue.copy(alpha = 0.62f), RoundedCornerShape(8.dp))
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
                    Text("Left", style = MaterialTheme.typography.labelSmall, color = electricBlue, fontWeight = FontWeight.SemiBold)
                }

                // Thunder Shockwave Skill Button (Hold 0..100%..300% Overcharge & Release!)
                val isSkillReady = isSkillCharging && skillCharge >= 0.995f
                val isSupernovaMax = isSkillCharging && skillCharge >= 2.95f
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(1.30f)
                        .fillMaxHeight()
                        .graphicsLayer {
                            if (isSkillReady) {
                                val speedMult = 0.65f + (skillCharge - 1f).coerceAtLeast(0f) * 0.45f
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
                        .background(Color(0xFF09162D).copy(alpha = 0.95f))
                        .border(
                            width = if (isSkillReady) 1.7.dp else 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = if (isSkillCharging) {
                                    listOf(chargePalette.primary, chargePalette.core, chargePalette.secondary)
                                } else {
                                    listOf(electricBlue, electricGold)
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
                                onSkillChargingAudio(true, 0f)
                                val startMs = SystemClock.uptimeMillis()
                                var highestTier = 0
                                val job = trackpadScope.launch {
                                    while (true) {
                                        val elapsed = (SystemClock.uptimeMillis() - startMs).toFloat()
                                        // 0..950ms -> 0..1.0 (100%); 950..3150ms -> 1.0..3.0 (300% Overcharge!)
                                        val p = if (elapsed <= 950f) {
                                            (elapsed / 950f).coerceIn(0f, 1f)
                                        } else {
                                            (1f + (elapsed - 950f) / 1100f).coerceIn(1f, 3.0f)
                                        }
                                        skillCharge = p
                                        onSkillChargeChanged(p)
                                        onSkillChargingAudio(true, p)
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
                                    onSkillChargingAudio(false, 0f)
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
                    // Live Electric & Overcharge Progress Fill Bar
                    if (isSkillCharging && skillCharge > 0f) {
                        val barFraction = if (skillCharge <= 1f) {
                            skillCharge.coerceIn(0.05f, 1f)
                        } else {
                            // Fill whole bar & surge across overcharge tiers
                            1f
                        }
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
                                            chargePalette.core.copy(alpha = if (isSupernovaMax) 0.78f else 0.42f)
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
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = "Thunder Shockwave Skill",
                            tint = if (isSkillCharging) chargePalette.core else electricBlue,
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
                            color = if (isSkillCharging) Color.White else electricGold,
                            maxLines = 1
                        )
                    }
                }

                // Toggle Drag-Lock button (Dual Blue / Gold switch)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.68f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isDragClickHeld) electricGold.copy(alpha = 0.25f) else Color(0xFF0D1B35).copy(alpha = 0.85f))
                        .border(
                            width = 1.dp,
                            color = if (isDragClickHeld) electricGold else electricBlue.copy(alpha = 0.35f),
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
                        tint = if (isDragClickHeld) electricGold else PneumaIce,
                        modifier = Modifier.size(13.dp)
                    )
                }

                // Right Click (Lightning Gold pill)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .weight(0.95f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            Brush.horizontalGradient(
                                listOf(Color(0xFF241D0F).copy(alpha = 0.94f), Color(0xFF2D2310).copy(alpha = 0.92f))
                            )
                        )
                        .border(1.dp, electricGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onRightClick)
                        .testTag("trackpad_right_click")
                ) {
                    Text("Right", style = MaterialTheme.typography.labelSmall, color = electricGold, fontWeight = FontWeight.SemiBold)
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
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(electricBlue.copy(alpha = 0.85f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(electricBlue.copy(alpha = 0.85f)))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(electricGold))
                        }
                    }
                }
            }
        }

        // Animated Blue & Gold Perimeter Lightning Arcs + Diagonal Materialize Sweep on the Trackpad
        if (animationsEnabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val tick = (padCycle * 13f).toInt()
                val w = size.width
                val h = size.height
                val perimeter = 2f * (w + h)
                val boltSpan = perimeter * 0.14f

                fun pointOnPerimeter(distAlong: Float): Offset {
                    val d = ((distAlong % perimeter) + perimeter) % perimeter
                    return when {
                        d <= w -> Offset(d, 1.5.dp.toPx())
                        d <= w + h -> Offset(w - 1.5.dp.toPx(), d - w)
                        d <= 2f * w + h -> Offset(w - (d - w - h), h - 1.5.dp.toPx())
                        else -> Offset(1.5.dp.toPx(), h - (d - 2f * w - h))
                    }
                }

                // Materializing & dissolving electric diagonal light sheen strictly inside the trackpad bounds
                if (presence in 0.08f..0.98f) {
                    val norm = ((presence - 0.08f) / 0.90f).coerceIn(0f, 1f)
                    val sweepX = if (isAppearing) w * norm else w * (1f - norm)
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, electricBlue.copy(alpha = 0.35f), paleGold.copy(alpha = 0.45f), Color.Transparent),
                            start = Offset(sweepX - 36.dp.toPx(), 0f),
                            end = Offset(sweepX + 36.dp.toPx(), h)
                        ),
                        start = Offset(sweepX - 24.dp.toPx(), 0f),
                        end = Offset(sweepX + 24.dp.toPx(), h),
                        strokeWidth = 34.dp.toPx()
                    )
                }

                // 2 travelling Blue & 2 travelling Gold lightning arcs sliding along the trackpad border
                for (arcIdx in 0 until 4) {
                    val isBlue = arcIdx % 2 == 0
                    val dir = if (isBlue) 1f else -1f
                    val baseOffset = (padCycle / 100f) * perimeter * dir + arcIdx * (perimeter * 0.25f)
                    val path = Path()
                    val segs = 6
                    for (s in 0..segs) {
                        val f = s.toFloat() / segs.toFloat()
                        val pt = pointOnPerimeter(baseOffset + boltSpan * f)
                        val env = sin(f * PI).toFloat()
                        val jx = if (s == 0 || s == segs) 0f else lightningJitter(tick * 13 + arcIdx * 53 + s * 17) * 3.0.dp.toPx() * env
                        val jy = if (s == 0 || s == segs) 0f else lightningJitter(tick * 19 + arcIdx * 37 + s * 23) * 3.0.dp.toPx() * env
                        if (s == 0) path.moveTo(pt.x + jx, pt.y + jy) else path.lineTo(pt.x + jx, pt.y + jy)
                    }
                    val boltColor = if (isSkillCharging) {
                        if (isBlue) chargePalette.primary else chargePalette.secondary
                    } else {
                        if (isBlue) electricBlue else electricGold
                    }
                    val coreColor = if (isSkillCharging) chargePalette.core else if (isBlue) PneumaIce else paleGold
                    val alpha = (0.72f + if (isHoldingNow || isSkillCharging) 0.25f else 0f) * padPulse
                    drawPath(path, color = boltColor.copy(alpha = alpha * 0.30f), style = Stroke(width = 4.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = boltColor.copy(alpha = alpha * 0.92f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = coreColor.copy(alpha = alpha * 0.95f), style = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
            }
        }
    }
}

private enum class ParticleKind {
    LIGHTNING_ARC,
    FOUR_POINT_STAR,
    HYDRO_DROPLET,
    RING_SPARK
}

private data class HydroTrailParticle(
    val x: Float,
    val y: Float,
    val vx: Float,
    val vy: Float,
    val radius: Float,
    val color: Color,
    val bornAtMs: Long,
    val lifeMs: Long = 540L,
    val kind: ParticleKind = ParticleKind.LIGHTNING_ARC,
    val spinDeg: Float = 0f
)

private data class WakeRibbonPoint(
    val x: Float,
    val y: Float,
    val bornAtMs: Long
)

private fun lightningJitter(seed: Int): Float {
    var x = seed * 747796405 + 289133645
    x = ((x ushr ((x ushr 28) + 4)) xor x) * 277803737
    x = (x ushr 22) xor x
    return ((x and 0xFFFF) / 32767.5f) - 1f
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawJaggedLightningArc(
    center: Offset,
    radius: Float,
    startAngleDeg: Float,
    sweepAngleDeg: Float,
    segments: Int,
    jitterAmpPx: Float,
    boltColor: Color,
    coreColor: Color,
    strokePx: Float,
    alpha: Float,
    seed: Int,
    addBranch: Boolean
) {
    if (alpha <= 0.01f) return
    val path = Path()
    var branchStart: Offset? = null
    var branchAngleRad = 0.0
    for (s in 0..segments) {
        val frac = s.toFloat() / segments.toFloat()
        val angRad = (startAngleDeg + sweepAngleDeg * frac) * PI / 180.0
        // Taper jitter at ends so each bolt begins and ends cleanly on the orbital aura
        val env = sin(frac * PI).toFloat()
        val rJitter = if (s == 0 || s == segments) 0f else lightningJitter(seed + s * 31) * jitterAmpPx * (0.35f + 0.65f * env)
        val r = radius + rJitter
        val px = center.x + cos(angRad).toFloat() * r
        val py = center.y + sin(angRad).toFloat() * r
        if (s == 0) path.moveTo(px, py) else path.lineTo(px, py)
        if (addBranch && s == segments / 2) {
            branchStart = Offset(px, py)
            branchAngleRad = angRad + lightningJitter(seed + 99) * 0.48
        }
    }

    // Outer plasma glow
    drawPath(
        path = path,
        color = boltColor.copy(alpha = alpha * 0.30f),
        style = Stroke(width = strokePx * 2.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Saturated electric blue or gold bolt
    drawPath(
        path = path,
        color = boltColor.copy(alpha = alpha * 0.94f),
        style = Stroke(width = strokePx * 1.15f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Razor-sharp white-hot core
    drawPath(
        path = path,
        color = coreColor.copy(alpha = alpha * 0.96f),
        style = Stroke(width = strokePx * 0.45f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )

    // Forked lightning spur kicking outward from the aura arc
    if (branchStart != null) {
        val bMid = Offset(
            branchStart.x + cos(branchAngleRad + 0.25).toFloat() * (jitterAmpPx * 1.15f),
            branchStart.y + sin(branchAngleRad + 0.25).toFloat() * (jitterAmpPx * 1.15f)
        )
        val bTip = Offset(
            bMid.x + cos(branchAngleRad - 0.32).toFloat() * (jitterAmpPx * 1.05f),
            bMid.y + sin(branchAngleRad - 0.32).toFloat() * (jitterAmpPx * 1.05f)
        )
        val branchPath = Path().apply {
            moveTo(branchStart.x, branchStart.y)
            lineTo(bMid.x, bMid.y)
            lineTo(bTip.x, bTip.y)
        }
        drawPath(
            path = branchPath,
            color = boltColor.copy(alpha = alpha * 0.28f),
            style = Stroke(width = strokePx * 2.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = branchPath,
            color = boltColor.copy(alpha = alpha * 0.85f),
            style = Stroke(width = strokePx * 0.85f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        drawPath(
            path = branchPath,
            color = coreColor.copy(alpha = alpha * 0.9f),
            style = Stroke(width = strokePx * 0.32f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRadialStrikeBolt(
    origin: Offset,
    angleRad: Double,
    length: Float,
    jitterAmpPx: Float,
    boltColor: Color,
    coreColor: Color,
    strokePx: Float,
    alpha: Float,
    seed: Int
) {
    if (alpha <= 0.01f || length <= 2f) return
    val perpX = -sin(angleRad).toFloat()
    val perpY = cos(angleRad).toFloat()
    val dirX = cos(angleRad).toFloat()
    val dirY = sin(angleRad).toFloat()
    val steps = 5
    val strikePath = Path().apply {
        moveTo(origin.x, origin.y)
        for (i in 1..steps) {
            val f = i.toFloat() / steps.toFloat()
            val j = if (i == steps) 0f else lightningJitter(seed + i * 17) * jitterAmpPx * sin(f * PI).toFloat()
            lineTo(
                origin.x + dirX * (length * f) + perpX * j,
                origin.y + dirY * (length * f) + perpY * j
            )
        }
    }
    drawPath(
        path = strikePath,
        color = boltColor.copy(alpha = alpha * 0.34f),
        style = Stroke(width = strokePx * 2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = strikePath,
        color = boltColor.copy(alpha = alpha * 0.95f),
        style = Stroke(width = strokePx * 1.1f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = strikePath,
        color = coreColor.copy(alpha = alpha * 0.95f),
        style = Stroke(width = strokePx * 0.42f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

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
    val particles = remember { mutableStateListOf<HydroTrailParticle>() }
    val wakePoints = remember { mutableStateListOf<WakeRibbonPoint>() }
    var lastEmitX by remember { mutableFloatStateOf(xPx) }
    var lastEmitY by remember { mutableFloatStateOf(yPx) }
    var frameClockMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var isActivelyMoving by remember { mutableStateOf(false) }

    val isHoverInteractive = shape != CursorShape.ARROW || isHolding
    val hoverScale by animateFloatAsState(
        targetValue = when {
            isHolding -> 0.95f
            animationsEnabled && shape != CursorShape.ARROW -> 1.18f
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
    // Apply smooth velocity-based kinetic tilt to both primary cursor appearances (ARROW & HAND) as well as MOVE
    val rawTilt = if (animationsEnabled && isActivelyMoving && (shape == CursorShape.ARROW || shape == CursorShape.HAND || shape == CursorShape.MOVE)) {
        (velX * 0.55f).coerceIn(-16f, 16f)
    } else 0f
    val cursorTilt by animateFloatAsState(
        targetValue = rawTilt,
        animationSpec = spring(dampingRatio = 0.66f, stiffness = 310f),
        label = "cursor_tilt"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "cursor_aura")
    val auraRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "aura_rotation"
    )
    val counterRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "counter_rotation"
    )
    val auraPulse by infiniteTransition.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 860, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "aura_pulse"
    )
    val lightningCycle by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 100f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "lightning_cycle"
    )

    // Track active movement smoothly across ALL cursor shapes (ARROW, HAND, TEXT, MOVE, RESIZE)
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
        if (dist >= 3.5f) {
            wakePoints.add(WakeRibbonPoint(xPx + 2f, yPx + 3f, now))
            if (wakePoints.size > 24) wakePoints.removeAt(0)
        }
        if (dist >= 8.5f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val electricBlue = Color(0xFF00E5FF)
            val electricGold = Color(0xFFFFD54F)
            val palette = listOf(electricBlue, RoyalGold, HydroCyan, electricGold, PneumaIce)
            val color = palette[particles.size % palette.size]
            val kind = when (particles.size % 4) {
                0 -> ParticleKind.LIGHTNING_ARC
                1 -> ParticleKind.FOUR_POINT_STAR
                2 -> ParticleKind.HYDRO_DROPLET
                else -> ParticleKind.RING_SPARK
            }
            val driftAngle = atan2(velY.toDouble(), velX.toDouble()) + PI + ((particles.size % 5) - 2) * 0.44
            val driftSpeed = (0.42f + (speedNow * 0.04f)).coerceAtMost(1.65f)
            particles.add(
                HydroTrailParticle(
                    x = xPx + 3f,
                    y = yPx + 5f,
                    vx = cos(driftAngle).toFloat() * driftSpeed,
                    vy = sin(driftAngle).toFloat() * driftSpeed - 0.10f,
                    radius = when (kind) {
                        ParticleKind.LIGHTNING_ARC -> 5.2f
                        ParticleKind.FOUR_POINT_STAR -> 4.6f
                        else -> 3.5f
                    },
                    color = color,
                    bornAtMs = now,
                    lifeMs = 540L,
                    kind = kind,
                    spinDeg = (particles.size * 47) % 360f
                )
            )
            if (particles.size > 36) particles.removeAt(0)
        }
        delay(135L)
        isActivelyMoving = false
    }

    // Thunder strike click burst: dual Blue & Gold shockwaves + electric spark shower
    LaunchedEffect(rippleToken) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                for (i in 0 until 16) {
                    val angle = (i * (360.0 / 16.0)) * PI / 180.0
                    val burstSpeed = if (i % 2 == 0) 2.4f else 1.5f
                    particles.add(
                        HydroTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * burstSpeed,
                            vy = sin(angle).toFloat() * burstSpeed,
                            radius = if (i % 2 == 0) 5.0f else 3.6f,
                            color = if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFFD54F),
                            bornAtMs = now,
                            lifeMs = 500L,
                            kind = when (i % 3) {
                                0 -> ParticleKind.LIGHTNING_ARC
                                1 -> ParticleKind.FOUR_POINT_STAR
                                else -> ParticleKind.HYDRO_DROPLET
                            },
                            spinDeg = (i * 22.5f)
                        )
                    )
                }
                while (particles.size > 48) particles.removeAt(0)
            }
            rippleProgress.snapTo(0f)
            rippleProgress.animateTo(1f, animationSpec = tween(durationMillis = 450))
        }
    }

    // Drive particle & wake ribbon decay smoothly
    LaunchedEffect(particles.size, wakePoints.size, animationsEnabled) {
        if (!animationsEnabled) return@LaunchedEffect
        while (particles.isNotEmpty() || wakePoints.isNotEmpty()) {
            withFrameNanos {
                val now = SystemClock.uptimeMillis()
                frameClockMs = now
                particles.removeAll { now - it.bornAtMs >= it.lifeMs }
                wakePoints.removeAll { now - it.bornAtMs >= 300L }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val now = frameClockMs
        val electricBlue = Color(0xFF00E5FF)
        val electricGold = Color(0xFFFFD54F)
        val paleGold = Color(0xFFFFF8D6)
        val boltTick = (lightningCycle * 15f).toInt()

        // Localized cursor appear/disappear transition parameters (zero full-screen flash)
        val pClamped = presence.coerceIn(0f, 1.15f)
        val pUnit = presence.coerceIn(0f, 1f)
        val cursorAnimAlpha = if (isAppearing) (pUnit / 0.45f).coerceIn(0f, 1f) else pUnit
        val cursorAnimScale = if (isAppearing) (0.20f + 0.80f * pClamped) else (0.14f + 0.86f * pUnit)
        val cursorAnimTwistDeg = if (isAppearing) (1f - pUnit) * -28f else (1f - pUnit) * 40f

        // Aura center aligned seamlessly behind each cursor appearance
        val auraCenter = when (shape) {
            CursorShape.ARROW -> Offset(xPx + 4.5f * density, yPx + 7.5f * density)
            CursorShape.HAND -> Offset(xPx + 2.0f * density, yPx + 8.5f * density)
            else -> Offset(xPx, yPx)
        }

        // 0. Localized Cursor Appear & Disappear Electric Vortex Burst (compact around cursor only)
        if (animationsEnabled && pUnit in 0.02f..0.98f) {
            val transTick = (pUnit * 18f).toInt() + boltTick
            if (isAppearing) {
                val convergeR = 40.dp.toPx() * (1f - pUnit * 0.65f)
                val fxAlpha = sin(pUnit * PI).toFloat() * 0.94f
                for (k in 0 until 3) {
                    val isBlue = k % 2 == 0
                    drawJaggedLightningArc(
                        center = auraCenter,
                        radius = convergeR * (0.85f + k * 0.12f),
                        startAngleDeg = pUnit * 280f * (if (isBlue) 1f else -1f) + k * 120f,
                        sweepAngleDeg = 76f,
                        segments = 6,
                        jitterAmpPx = 3.2.dp.toPx() * (1f - pUnit * 0.5f),
                        boltColor = if (isBlue) electricBlue else electricGold,
                        coreColor = if (isBlue) PneumaIce else paleGold,
                        strokePx = 1.45.dp.toPx(),
                        alpha = fxAlpha,
                        seed = transTick * 17 + k * 61,
                        addBranch = false
                    )
                }
                for (s in 0 until 6) {
                    val ang = (s * 60.0 + pUnit * 110.0) * PI / 180.0
                    drawRadialStrikeBolt(
                        origin = auraCenter,
                        angleRad = ang,
                        length = (10.dp.toPx() + 18.dp.toPx() * pUnit),
                        jitterAmpPx = 2.6.dp.toPx(),
                        boltColor = if (s % 2 == 0) electricBlue else electricGold,
                        coreColor = if (s % 2 == 0) PneumaIce else paleGold,
                        strokePx = 1.15.dp.toPx(),
                        alpha = (1f - pUnit) * 0.92f,
                        seed = transTick * 23 + s * 43
                    )
                }
            } else {
                val vanishT = 1f - pUnit
                val easedV = 1f - (1f - vanishT) * (1f - vanishT)
                val vanishAlpha = (1f - vanishT) * 0.95f
                drawCircle(
                    color = electricBlue.copy(alpha = vanishAlpha * 0.80f),
                    radius = 6.dp.toPx() + 30.dp.toPx() * easedV,
                    center = auraCenter,
                    style = Stroke(width = 1.8.dp.toPx() * (1f - vanishT * 0.5f))
                )
                drawCircle(
                    color = electricGold.copy(alpha = vanishAlpha * 0.75f),
                    radius = 4.dp.toPx() + 22.dp.toPx() * easedV,
                    center = auraCenter,
                    style = Stroke(width = 1.4.dp.toPx())
                )
                for (s in 0 until 8) {
                    val ang = (s * 45.0 - vanishT * 90.0) * PI / 180.0
                    val dist = 6.dp.toPx() + 28.dp.toPx() * easedV
                    val sx = auraCenter.x + cos(ang).toFloat() * dist
                    val sy = auraCenter.y + sin(ang).toFloat() * dist
                    val col = if (s % 2 == 0) electricBlue else electricGold
                    drawCircle(color = col.copy(alpha = vanishAlpha * 0.55f), radius = 3.0.dp.toPx() * (1f - vanishT * 0.4f), center = Offset(sx, sy))
                    drawCircle(color = Color.White.copy(alpha = vanishAlpha), radius = 1.2.dp.toPx(), center = Offset(sx, sy))
                }
            }
        }

        // 1. Twin Intertwined Lightning Aura (shifts color smoothly while holding Thunder Skill!)
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            val activeChargePalette = if (skillCharge > 0.01f) shockwavePaletteForCharge(skillCharge) else null
            val auraPrimary = activeChargePalette?.primary ?: electricBlue
            val auraSecondary = activeChargePalette?.secondary ?: electricGold
            val auraCore1 = activeChargePalette?.core ?: PneumaIce
            val auraCore2 = activeChargePalette?.core ?: paleGold

            val baseAuraRadius = when {
                skillCharge > 0.01f -> 15.5.dp.toPx() + skillCharge.coerceAtMost(3f) * 3.0.dp.toPx()
                isHolding -> 18.5.dp.toPx()
                isHoverInteractive -> 16.5.dp.toPx()
                else -> 14.5.dp.toPx()
            }
            val dynamicRadius = (baseAuraRadius * auraPulse + (moveEnergy * 3.5.dp.toPx())) * cursorAnimScale
            val auraIntensity = (if (isHolding || skillCharge > 0.01f) 1.0f else if (isHoverInteractive) 0.92f else (0.76f + moveEnergy * 0.24f)) * cursorAnimAlpha

            // Soft plasma atmospheric halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        auraPrimary.copy(alpha = 0.24f * auraIntensity),
                        auraSecondary.copy(alpha = 0.16f * auraIntensity),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = (dynamicRadius * 1.45f).coerceAtLeast(1f)
                ),
                radius = (dynamicRadius * 1.45f).coerceAtLeast(1f),
                center = auraCenter
            )

            // Subtle energy containment rings
            drawCircle(
                color = auraPrimary.copy(alpha = (0.20f + moveEnergy * 0.16f) * cursorAnimAlpha),
                radius = dynamicRadius * 0.92f,
                center = auraCenter,
                style = Stroke(width = 0.9.dp.toPx())
            )
            drawCircle(
                color = auraSecondary.copy(alpha = (0.18f + moveEnergy * 0.14f) * cursorAnimAlpha),
                radius = dynamicRadius * 1.05f,
                center = auraCenter,
                style = Stroke(width = 0.85.dp.toPx())
            )

            // 3 Primary Lightning Arcs orbiting clockwise around the cursor
            for (b in 0 until 3) {
                val arcSeed = boltTick * 19 + b * 137
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = dynamicRadius * (0.94f + (b % 2) * 0.08f),
                    startAngleDeg = auraRotation + b * 120f + cursorAnimTwistDeg,
                    sweepAngleDeg = 64f + moveEnergy * 18f,
                    segments = 7,
                    jitterAmpPx = (2.8f + moveEnergy * 1.8f + skillCharge * 1.1f + if (isHolding) 1.2f else 0f) * density,
                    boltColor = auraPrimary,
                    coreColor = auraCore1,
                    strokePx = (1.35f + moveEnergy * 0.35f + skillCharge * 0.25f) * density,
                    alpha = auraIntensity,
                    seed = arcSeed,
                    addBranch = b == 0 || isHoverInteractive || moveEnergy > 0.35f || skillCharge > 0.5f
                )
            }

            // 3 Secondary Lightning Arcs orbiting counter-clockwise, interwoven with primary arcs
            for (g in 0 until 3) {
                val arcSeed = boltTick * 23 + g * 193 + 500
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = dynamicRadius * (1.03f - (g % 2) * 0.07f),
                    startAngleDeg = counterRotation + g * 120f + 42f - cursorAnimTwistDeg,
                    sweepAngleDeg = 58f + moveEnergy * 18f,
                    segments = 7,
                    jitterAmpPx = (2.8f + moveEnergy * 1.8f + skillCharge * 1.1f + if (isHolding) 1.2f else 0f) * density,
                    boltColor = auraSecondary,
                    coreColor = auraCore2,
                    strokePx = (1.30f + moveEnergy * 0.35f + skillCharge * 0.25f) * density,
                    alpha = auraIntensity * 0.96f,
                    seed = arcSeed,
                    addBranch = g == 1 || isHolding || moveEnergy > 0.45f || skillCharge > 0.5f
                )
            }

            // Orbiting electric charge nodes (Blue & Gold pairs)
            val nodeCount = if (isHoverInteractive || moveEnergy > 0.3f) 4 else 2
            for (n in 0 until nodeCount) {
                val angleRad = (auraRotation * 1.5f + cursorAnimTwistDeg + n * (360f / nodeCount)) * PI / 180.0
                val nr = dynamicRadius * 1.02f
                val nx = auraCenter.x + cos(angleRad).toFloat() * nr
                val ny = auraCenter.y + sin(angleRad).toFloat() * nr
                val nodeColor = if (n % 2 == 0) electricBlue else electricGold
                drawCircle(color = nodeColor.copy(alpha = 0.35f * cursorAnimAlpha), radius = 3.2.dp.toPx(), center = Offset(nx, ny))
                drawCircle(color = Color.White.copy(alpha = 0.92f * cursorAnimAlpha), radius = 1.2.dp.toPx(), center = Offset(nx, ny))
            }
        }

        // 2. Dual Intertwined Blue & Gold Lightning Wake behind Cursor Movement (active for ALL shapes!)
        if (animationsEnabled && wakePoints.size >= 2 && cursorAnimAlpha > 0.05f) {
            val blueWake = Path()
            val goldWake = Path()
            val coreWake = Path()
            for (i in wakePoints.indices) {
                val pt = wakePoints[i]
                val prev = wakePoints[(i - 1).coerceAtLeast(0)]
                val dx = pt.x - prev.x
                val dy = pt.y - prev.y
                val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                val nx = -dy / segLen
                val ny = dx / segLen
                val progress = i.toFloat() / (wakePoints.size - 1).coerceAtLeast(1).toFloat()
                val zigzag = lightningJitter(boltTick * 7 + i * 29) * (2.6f * density * (1f - progress * 0.4f))
                val wave = sin(i * 1.35f + lightningCycle * 0.45f) * (2.4f * density)

                val bx = pt.x + nx * (wave + zigzag)
                val by = pt.y + ny * (wave + zigzag)
                val gx = pt.x - nx * (wave - zigzag * 0.85f)
                val gy = pt.y - ny * (wave - zigzag * 0.85f)
                if (i == 0) {
                    blueWake.moveTo(bx, by)
                    goldWake.moveTo(gx, gy)
                    coreWake.moveTo(pt.x, pt.y)
                } else {
                    blueWake.lineTo(bx, by)
                    goldWake.lineTo(gx, gy)
                    coreWake.lineTo(pt.x, pt.y)
                }
            }
            val tailAge = ((now - wakePoints.last().bornAtMs).toFloat() / 300f).coerceIn(0f, 1f)
            val wakeAlpha = (1f - tailAge) * 0.88f * cursorAnimAlpha
            if (wakeAlpha > 0.03f) {
                // Blue lightning wake glow + core
                drawPath(blueWake, color = electricBlue.copy(alpha = wakeAlpha * 0.30f), style = Stroke(width = 5.2f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(blueWake, color = electricBlue.copy(alpha = wakeAlpha * 0.88f), style = Stroke(width = 1.65f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // Gold lightning wake glow + core
                drawPath(goldWake, color = electricGold.copy(alpha = wakeAlpha * 0.28f), style = Stroke(width = 4.8f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawPath(goldWake, color = RoyalGold.copy(alpha = wakeAlpha * 0.86f), style = Stroke(width = 1.55f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
                // White electric spine
                drawPath(coreWake, color = Color.White.copy(alpha = wakeAlpha * 0.65f), style = Stroke(width = 0.85f * density, cap = StrokeCap.Round, join = StrokeJoin.Round))
            }
        }

        // 3. Electric Sparks, Lightning Bolts, Plasma Orbs & Starlight Particles
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            particles.forEach { p ->
                val t = ((now - p.bornAtMs).toFloat() / p.lifeMs.toFloat()).coerceIn(0f, 1f)
                val eased = 1f - (1f - t) * (1f - t)
                val alpha = (1f - t) * 0.95f * cursorAnimAlpha
                val px = p.x + p.vx * (eased * 32f * density)
                val py = p.y + p.vy * (eased * 32f * density)
                val r = p.radius * density * (1f - t * 0.38f)

                when (p.kind) {
                    ParticleKind.LIGHTNING_ARC -> {
                        rotate(degrees = p.spinDeg + t * 55f, pivot = Offset(px, py)) {
                            val bolt = Path().apply {
                                moveTo(px - r * 1.4f, py - r * 0.6f)
                                lineTo(px - r * 0.2f, py + r * 0.45f)
                                lineTo(px + r * 0.35f, py - r * 0.4f)
                                lineTo(px + r * 1.4f, py + r * 0.65f)
                            }
                            drawPath(bolt, color = p.color.copy(alpha = alpha * 0.35f), style = Stroke(width = 3.2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(bolt, color = p.color.copy(alpha = alpha), style = Stroke(width = 1.35.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                            drawPath(bolt, color = Color.White.copy(alpha = alpha * 0.9f), style = Stroke(width = 0.55.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        }
                    }
                    ParticleKind.FOUR_POINT_STAR -> {
                        rotate(degrees = p.spinDeg + t * 120f, pivot = Offset(px, py)) {
                            val star = Path().apply {
                                val inner = r * 0.30f
                                moveTo(px, py - r * 1.55f)
                                lineTo(px + inner, py - inner)
                                lineTo(px + r * 1.55f, py)
                                lineTo(px + inner, py + inner)
                                lineTo(px, py + r * 1.55f)
                                lineTo(px - inner, py + inner)
                                lineTo(px - r * 1.55f, py)
                                lineTo(px - inner, py - inner)
                                close()
                            }
                            drawPath(star, color = p.color.copy(alpha = alpha))
                            drawCircle(color = Color.White.copy(alpha = alpha * 0.88f), radius = r * 0.25f, center = Offset(px, py))
                        }
                    }
                    ParticleKind.HYDRO_DROPLET -> {
                        drawCircle(color = p.color.copy(alpha = alpha * 0.36f), radius = r * 1.65f, center = Offset(px, py))
                        drawCircle(color = p.color.copy(alpha = alpha), radius = r * 0.78f, center = Offset(px, py))
                    }
                    ParticleKind.RING_SPARK -> {
                        drawCircle(
                            color = p.color.copy(alpha = alpha),
                            radius = r * (1.0f + t * 0.55f),
                            center = Offset(px, py),
                            style = Stroke(width = 1.2.dp.toPx())
                        )
                    }
                }
            }
        }

        // 4. Interactive Hover / Holding Charge Ring & Thunder Skill Overcharge Vortex (0%..300%)
        if (skillCharge > 0.01f && cursorAnimAlpha > 0.02f) {
            val chargePalette = shockwavePaletteForCharge(skillCharge)
            val isReady = skillCharge >= 0.995f
            val overchargeFraction = (skillCharge - 1f).coerceIn(0f, 2f)
            val chargeRadius = (26.dp.toPx() - skillCharge.coerceAtMost(1f) * 5.dp.toPx() + overchargeFraction * 3.5.dp.toPx()) * cursorAnimScale
            val spinBoost = lightningCycle * (16f + skillCharge * 18f)

            // Outer gathering plasma glow shifting colors with hold time!
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        chargePalette.core.copy(alpha = (0.32f + overchargeFraction * 0.16f).coerceAtMost(0.65f)),
                        chargePalette.primary.copy(alpha = (0.26f + overchargeFraction * 0.14f).coerceAtMost(0.55f)),
                        chargePalette.secondary.copy(alpha = 0.22f * skillCharge.coerceAtMost(1.5f)),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = chargeRadius * (1.85f + overchargeFraction * 0.25f)
                ),
                radius = chargeRadius * (1.85f + overchargeFraction * 0.25f),
                center = auraCenter
            )

            // Base circular charge meter track
            drawArc(
                color = chargePalette.primary.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(auraCenter.x - chargeRadius, auraCenter.y - chargeRadius),
                size = Size(chargeRadius * 2f, chargeRadius * 2f),
                style = Stroke(width = 2.4.dp.toPx())
            )
            // First 100% progress sweep
            drawArc(
                brush = Brush.sweepGradient(
                    colors = listOf(chargePalette.primary, chargePalette.secondary, chargePalette.core, chargePalette.primary),
                    center = auraCenter
                ),
                startAngle = -90f,
                sweepAngle = 360f * skillCharge.coerceIn(0f, 1f),
                useCenter = false,
                topLeft = Offset(auraCenter.x - chargeRadius, auraCenter.y - chargeRadius),
                size = Size(chargeRadius * 2f, chargeRadius * 2f),
                style = Stroke(width = (2.4f + skillCharge.coerceAtMost(2.5f) * 1.1f).dp.toPx(), cap = StrokeCap.Round)
            )
            // Outer Overcharge ring (100% -> 300%)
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

            // Accelerating lightning arcs gathering inward in current charge color
            val gatherCount = when {
                skillCharge >= 2.2f -> 7
                isReady -> 5
                else -> 3
            }
            for (c in 0 until gatherCount) {
                val isPrimary = c % 2 == 0
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = chargeRadius * (1.14f + (c % 2) * 0.18f),
                    startAngleDeg = spinBoost * (if (isPrimary) 1f else -1f) + c * (360f / gatherCount),
                    sweepAngleDeg = 70f + skillCharge.coerceAtMost(2.5f) * 18f,
                    segments = 7,
                    jitterAmpPx = (2.5f + skillCharge * 2.4f).dp.toPx(),
                    boltColor = if (isPrimary) chargePalette.primary else chargePalette.secondary,
                    coreColor = if (isReady) Color.White else chargePalette.core,
                    strokePx = (1.35f + skillCharge * 0.55f).dp.toPx(),
                    alpha = (0.85f + skillCharge * 0.08f).coerceAtMost(1f),
                    seed = boltTick * 29 + c * 97,
                    addBranch = true
                )
            }

            // Converging inward plasma sparks sucked into the cursor
            val sparkPullCount = if (isReady) 10 else 6
            for (s in 0 until sparkPullCount) {
                val phase = ((lightningCycle * (0.045f + overchargeFraction * 0.02f) + s / sparkPullCount.toFloat()) % 1f)
                val dist = chargeRadius * (1.90f + overchargeFraction * 0.35f) * (1f - phase)
                val ang = (s * (360.0 / sparkPullCount) + spinBoost * 0.25) * PI / 180.0
                val sx = auraCenter.x + cos(ang).toFloat() * dist
                val sy = auraCenter.y + sin(ang).toFloat() * dist
                drawCircle(
                    color = (if (s % 2 == 0) chargePalette.primary else chargePalette.secondary).copy(alpha = (1f - phase * 0.25f) * skillCharge.coerceAtMost(1.3f).coerceAtMost(1f)),
                    radius = (2.4f * (1f - phase * 0.38f)).dp.toPx(),
                    center = Offset(sx, sy)
                )
            }
        } else if ((animationsEnabled || isHolding) && hoverHaloExpand > 0.05f && cursorAnimAlpha > 0.02f) {
            val chargeR = (if (isHolding) 13.5.dp.toPx() else 12.0.dp.toPx()) * hoverHaloExpand * cursorAnimScale
            if (isHolding) {
                drawCircle(
                    color = RoyalGold.copy(alpha = 0.92f * cursorAnimAlpha),
                    radius = chargeR,
                    center = auraCenter,
                    style = Stroke(width = 1.9.dp.toPx())
                )
                drawCircle(
                    color = electricBlue.copy(alpha = 0.85f * cursorAnimAlpha),
                    radius = chargeR * 0.76f,
                    center = auraCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            } else {
                drawArc(
                    color = electricBlue.copy(alpha = 0.78f * hoverHaloExpand * cursorAnimAlpha),
                    startAngle = auraRotation,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = androidx.compose.ui.geometry.Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawArc(
                    color = electricGold.copy(alpha = 0.82f * hoverHaloExpand * cursorAnimAlpha),
                    startAngle = counterRotation + 180f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = Offset(auraCenter.x - chargeR, auraCenter.y - chargeR),
                    size = androidx.compose.ui.geometry.Size(chargeR * 2f, chargeR * 2f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        // 5. Electric Thunder & Plasma Shockwaves on Click (Blue & Gold Lightning Strikes!)
        if (rippleProgress.value < 1f) {
            val p = rippleProgress.value
            val r1 = (4.dp.toPx() + 26.dp.toPx() * p)
            drawCircle(
                color = electricBlue.copy(alpha = (1f - p) * 0.90f),
                radius = r1,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.3.dp.toPx() * (1f - p * 0.5f))
            )
            if (animationsEnabled && p > 0.08f) {
                val p2 = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                val r2 = (2.dp.toPx() + 20.dp.toPx() * p2)
                drawCircle(
                    color = electricGold.copy(alpha = (1f - p2) * 0.84f),
                    radius = r2,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.7.dp.toPx())
                )
            }
            if (animationsEnabled) {
                val boltLen = (8.dp.toPx() + 24.dp.toPx() * p)
                val boltAlpha = (1f - p)
                for (k in 0 until 8) {
                    val strikeAngle = (k * 45.0 + rippleToken * 19.0) * PI / 180.0
                    val isBlueBolt = k % 2 == 0
                    drawRadialStrikeBolt(
                        origin = Offset(xPx, yPx),
                        angleRad = strikeAngle,
                        length = boltLen,
                        jitterAmpPx = 3.2.dp.toPx(),
                        boltColor = if (isBlueBolt) electricBlue else electricGold,
                        coreColor = if (isBlueBolt) PneumaIce else paleGold,
                        strokePx = 1.35.dp.toPx(),
                        alpha = boltAlpha,
                        seed = boltTick * 13 + k * 71 + rippleToken * 37
                    )
                }
            }
        }

        // 6. Foreground Crystal Cursor Shapes with Appear/Disappear Elastic Scale + Twist
        if (cursorAnimAlpha > 0.02f) {
            val moveScaleBoost = 1f + moveEnergy * 0.07f
            val scaleFactor = 1.15f * density * hoverScale * moveScaleBoost
            val outlineColor = (if (isHolding) RoyalGold else Color(0xFF030A18)).copy(alpha = cursorAnimAlpha)
            scale(scale = cursorAnimScale, pivot = Offset(xPx, yPx)) {
                rotate(degrees = cursorAnimTwistDeg, pivot = Offset(xPx, yPx)) {
                    when (shape) {
                        CursorShape.ARROW -> {
                            rotate(degrees = cursorTilt, pivot = Offset(xPx, yPx)) {
                                val arrow = Path().apply {
                                    moveTo(xPx, yPx)
                                    lineTo(xPx, yPx + 18.5f * scaleFactor)
                                    lineTo(xPx + 4.7f * scaleFactor, yPx + 14.0f * scaleFactor)
                                    lineTo(xPx + 8.3f * scaleFactor, yPx + 21.2f * scaleFactor)
                                    lineTo(xPx + 11.1f * scaleFactor, yPx + 19.7f * scaleFactor)
                                    lineTo(xPx + 7.5f * scaleFactor, yPx + 12.8f * scaleFactor)
                                    lineTo(xPx + 13.6f * scaleFactor, yPx + 12.3f * scaleFactor)
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        arrow,
                                        color = (if (isHolding) electricGold else electricBlue).copy(alpha = (0.35f + moveEnergy * 0.45f) * cursorAnimAlpha),
                                        style = Stroke(width = 4.6f * scaleFactor, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(arrow, color = outlineColor, style = Stroke(width = 2.8f * scaleFactor, join = StrokeJoin.Round))
                                drawPath(
                                    path = arrow,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.linearGradient(
                                        colors = if (isHolding) {
                                            listOf(paleGold, electricGold, PneumaIce)
                                        } else {
                                            listOf(Color.White, PneumaIce, Color(0xFFBAE6FD))
                                        },
                                        start = Offset(xPx, yPx),
                                        end = Offset(xPx + 13f * scaleFactor, yPx + 20f * scaleFactor)
                                    )
                                )
                                val facet = Path().apply {
                                    moveTo(xPx + 1.2f * scaleFactor, yPx + 2.4f * scaleFactor)
                                    lineTo(xPx + 1.2f * scaleFactor, yPx + 13.6f * scaleFactor)
                                    lineTo(xPx + 4.3f * scaleFactor, yPx + 10.7f * scaleFactor)
                                    lineTo(xPx + 9.6f * scaleFactor, yPx + 10.3f * scaleFactor)
                                    close()
                                }
                                drawPath(
                                    path = facet,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.White.copy(alpha = 0.72f), electricBlue.copy(alpha = 0.28f)),
                                        startY = yPx,
                                        endY = yPx + 14f * scaleFactor
                                    )
                                )
                                drawCircle(
                                    color = (if (isHolding) electricGold else electricBlue).copy(alpha = cursorAnimAlpha),
                                    radius = 1.95f * scaleFactor,
                                    center = Offset(xPx + 2.4f * scaleFactor, yPx + 4.6f * scaleFactor)
                                )
                                drawCircle(
                                    color = (if (isHolding) Color.White else RoyalGold).copy(alpha = cursorAnimAlpha),
                                    radius = 0.95f * scaleFactor,
                                    center = Offset(xPx + 2.4f * scaleFactor, yPx + 4.6f * scaleFactor)
                                )
                            }
                        }

                        CursorShape.HAND -> {
                            rotate(degrees = cursorTilt * 0.88f, pivot = Offset(xPx, yPx)) {
                                val hand = Path().apply {
                                    moveTo(xPx, yPx)
                                    lineTo(xPx - 1.5f * scaleFactor, yPx + 1.2f * scaleFactor)
                                    lineTo(xPx - 1.5f * scaleFactor, yPx + 9.5f * scaleFactor)
                                    lineTo(xPx - 4.8f * scaleFactor, yPx + 7.2f * scaleFactor)
                                    lineTo(xPx - 6.4f * scaleFactor, yPx + 8.8f * scaleFactor)
                                    lineTo(xPx - 2.2f * scaleFactor, yPx + 15.5f * scaleFactor)
                                    lineTo(xPx - 0.5f * scaleFactor, yPx + 19.2f * scaleFactor)
                                    lineTo(xPx + 8.2f * scaleFactor, yPx + 19.2f * scaleFactor)
                                    lineTo(xPx + 9.8f * scaleFactor, yPx + 14.2f * scaleFactor)
                                    lineTo(xPx + 9.8f * scaleFactor, yPx + 8.0f * scaleFactor)
                                    lineTo(xPx + 7.5f * scaleFactor, yPx + 7.2f * scaleFactor)
                                    lineTo(xPx + 5.2f * scaleFactor, yPx + 6.5f * scaleFactor)
                                    lineTo(xPx + 2.2f * scaleFactor, yPx + 6.2f * scaleFactor)
                                    lineTo(xPx + 2.2f * scaleFactor, yPx + 1.2f * scaleFactor)
                                    close()
                                }
                                if (animationsEnabled) {
                                    drawPath(
                                        hand,
                                        color = (if (moveEnergy > 0.25f) electricGold else electricBlue).copy(alpha = (0.42f + moveEnergy * 0.40f) * cursorAnimAlpha),
                                        style = Stroke(width = 4.4f * scaleFactor, join = StrokeJoin.Round)
                                    )
                                }
                                drawPath(hand, color = outlineColor, style = Stroke(width = 2.5f * scaleFactor, join = StrokeJoin.Round))
                                drawPath(
                                    path = hand,
                                    alpha = cursorAnimAlpha,
                                    brush = Brush.verticalGradient(
                                        colors = if (isHolding) {
                                            listOf(paleGold, electricGold, PneumaIce)
                                        } else {
                                            listOf(Color.White, PneumaIce, Color(0xFFBAE6FD))
                                        },
                                        startY = yPx,
                                        endY = yPx + 19f * scaleFactor
                                    )
                                )
                                drawCircle(
                                    color = electricBlue.copy(alpha = cursorAnimAlpha),
                                    radius = 1.9f * scaleFactor,
                                    center = Offset(xPx + 0.35f * scaleFactor, yPx + 1.2f * scaleFactor)
                                )
                                drawCircle(
                                    color = RoyalGold.copy(alpha = cursorAnimAlpha),
                                    radius = 0.9f * scaleFactor,
                                    center = Offset(xPx + 0.35f * scaleFactor, yPx + 1.2f * scaleFactor)
                                )
                            }
                        }

                        CursorShape.TEXT -> {
                            val halfH = 9.5f * scaleFactor
                            val serif = 3.8f * scaleFactor
                            drawLine(outlineColor, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(Color.White.copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 1.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(electricBlue.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(electricGold.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                        }

                        CursorShape.MOVE -> {
                            rotate(degrees = cursorTilt * 0.5f, pivot = Offset(xPx, yPx)) {
                                val arm = 8.5f * scaleFactor
                                drawLine(outlineColor, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(outlineColor, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(electricBlue.copy(alpha = cursorAnimAlpha), Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(electricGold.copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawCircle(Color.White.copy(alpha = cursorAnimAlpha), radius = 2.0f * scaleFactor, center = Offset(xPx, yPx))
                            }
                        }

                        CursorShape.RESIZE -> {
                            val d = 7.5f * scaleFactor
                            drawLine(outlineColor, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(electricGold.copy(alpha = cursorAnimAlpha), Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                            drawCircle(electricBlue.copy(alpha = cursorAnimAlpha), radius = 2.1f * scaleFactor, center = Offset(xPx - d, yPx - d))
                            drawCircle(electricGold.copy(alpha = cursorAnimAlpha), radius = 2.1f * scaleFactor, center = Offset(xPx + d, yPx + d))
                        }
                    }
                }
            }
        }
    }
}
