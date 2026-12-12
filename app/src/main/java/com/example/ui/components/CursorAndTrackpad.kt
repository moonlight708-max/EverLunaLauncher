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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Flare
import androidx.compose.material.icons.rounded.Mouse
import androidx.compose.material.icons.rounded.NearMe
import androidx.compose.material.icons.rounded.OpenWith
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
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
import androidx.compose.ui.graphics.drawscope.clipPath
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
                crackIntensity = 1.42,
                rumbleIntensity = 1.78,
                amplitude = 0.93,
                seedOffset = 2029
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
                crackIntensity = 1.68,
                rumbleIntensity = 2.08,
                amplitude = 0.97,
                seedOffset = 3371
            )
        )
    }

    private val formTransformTo3Track: AudioTrack? by lazy {
        createStaticTrack(buildFormTransformSamples(targetForm = 3, seedOffset = 5233))
    }

    private val formTransformTo2Track: AudioTrack? by lazy {
        createStaticTrack(buildFormTransformSamples(targetForm = 2, seedOffset = 4111))
    }

    private val formTransformTo1Track: AudioTrack? by lazy {
        createStaticTrack(buildFormTransformSamples(targetForm = 1, seedOffset = 4777))
    }

    private val goddessBeamShockwaveTrack: AudioTrack? by lazy {
        createStaticTrack(buildGoddessBeamShockwaveSamples(seedOffset = 6199))
    }

    private val goddessJudgmentSkillTrack: AudioTrack? by lazy {
        createStaticTrack(buildGoddessJudgmentSamples(seedOffset = 7331))
    }

    private val goddessWarpTrack: AudioTrack? by lazy {
        createStaticTrack(buildGoddessWarpSamples(seedOffset = 8191))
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

    private fun buildFormTransformSamples(
        targetForm: Int,
        seedOffset: Int
    ): ShortArray {
        val baseThunder = buildRealisticThunderSamples(
            durationMs = if (targetForm == 3) 2250 else 1520,
            hasPreLeader = true,
            doubleStrike = true,
            echoTapsMs = if (targetForm == 3) {
                listOf(120.0, 310.0, 560.0, 880.0, 1260.0, 1650.0)
            } else {
                listOf(130.0, 320.0, 580.0, 920.0)
            },
            decayRate = if (targetForm == 3) 1.55 else 1.95,
            crackIntensity = if (targetForm == 3) 1.34 else 1.18,
            rumbleIntensity = if (targetForm == 3) 1.72 else 1.52,
            amplitude = 0.84,
            seedOffset = seedOffset
        )
        val count = baseThunder.size
        val out = ShortArray(count)
        // Layer an ascending crystalline celestial chime / goddess harp chord culminating at morph impact
        val freqs = when (targetForm) {
            3 -> listOf(440.0, 554.37, 659.25, 880.0, 1108.73, 1318.51, 1760.0)
            2 -> listOf(329.63, 493.88, 659.25, 987.77, 1318.51)
            else -> listOf(392.00, 587.33, 783.99, 1174.66)
        }
        val impactPeakNorm = if (targetForm == 3) 0.48 else 0.44
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val preShimmer = ((norm / impactPeakNorm).coerceIn(0.0, 1.0)) * 0.45
            val postBloom = if (norm >= impactPeakNorm) {
                exp(-(norm - impactPeakNorm) * (if (targetForm == 3) 3.2 else 4.0))
            } else 0.0
            val bellEnv = (preShimmer + postBloom).coerceIn(0.0, 1.15)
            var chord = 0.0
            freqs.forEachIndexed { idx, f ->
                val staggerStart = idx * 0.045
                if (norm >= staggerStart) {
                    val weight = 1.0 / (1.0 + idx * 0.36)
                    chord += sin(2.0 * PI * f * t) * weight * (if (targetForm == 3) 0.16 else 0.14)
                }
            }
            val mixed = (baseThunder[i].toDouble() / Short.MAX_VALUE) * 0.82 + chord * bellEnv
            out[i] = (tanh(mixed * 1.14) * 0.92 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun buildGoddessBeamShockwaveSamples(seedOffset: Int): ShortArray {
        val baseThunder = buildRealisticThunderSamples(
            durationMs = 1950,
            hasPreLeader = true,
            doubleStrike = true,
            echoTapsMs = listOf(115.0, 270.0, 480.0, 760.0, 1100.0),
            decayRate = 1.45,
            crackIntensity = 1.55,
            rumbleIntensity = 1.88,
            amplitude = 0.94,
            seedOffset = seedOffset
        )
        val count = baseThunder.size
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val beamEnv = ((norm - 0.02).coerceAtLeast(0.0) / 0.06).coerceIn(0.0, 1.0) * exp(-norm * 3.6)
            val sweepHz = 1120.0 * exp(-norm * 1.8) + 280.0
            val beamResonance = (sin(2.0 * PI * sweepHz * t) * 0.18 + sin(2.0 * PI * (sweepHz * 1.5) * t) * 0.10) * beamEnv
            val mixed = (baseThunder[i].toDouble() / Short.MAX_VALUE) * 0.88 + beamResonance
            out[i] = (tanh(mixed * 1.15) * 0.94 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun buildGoddessJudgmentSamples(seedOffset: Int): ShortArray {
        val baseThunder = buildRealisticThunderSamples(
            durationMs = 2100,
            hasPreLeader = true,
            doubleStrike = true,
            echoTapsMs = listOf(95.0, 210.0, 360.0, 560.0, 820.0, 1140.0),
            decayRate = 1.40,
            crackIntensity = 1.48,
            rumbleIntensity = 1.75,
            amplitude = 0.92,
            seedOffset = seedOffset
        )
        val count = baseThunder.size
        val out = ShortArray(count)
        // Ascending Celestial Starfall Harp Arpeggio + Staggered Lance Resonances
        val notesHz = listOf(523.25, 659.25, 783.99, 987.77, 1318.51, 1567.98)
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            var starChime = 0.0
            notesHz.forEachIndexed { idx, freq ->
                val onset = 0.04 + idx * 0.065
                if (norm >= onset) {
                    val localT = norm - onset
                    val env = (localT / 0.02).coerceIn(0.0, 1.0) * exp(-localT * 5.2)
                    starChime += (sin(2.0 * PI * freq * t) * 0.14 + sin(2.0 * PI * freq * 2.0 * t) * 0.05) * env
                }
            }
            val mixed = (baseThunder[i].toDouble() / Short.MAX_VALUE) * 0.82 + starChime
            out[i] = (tanh(mixed * 1.14) * 0.94 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

    private fun buildGoddessWarpSamples(seedOffset: Int): ShortArray {
        val durationMs = 290
        val count = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(count)
        var prev = 0.0
        for (i in 0 until count) {
            val t = i.toDouble() / SAMPLE_RATE.toDouble()
            val norm = i.toDouble() / count.toDouble()
            val noise = deterministicNoise(i, seedOffset)
            val snap = (noise - prev) * 0.55 * exp(-norm * 18.0)
            prev = noise
            val env = (norm / 0.05).coerceIn(0.0, 1.0) * exp(-norm * 5.4)
            val chime = (sin(2.0 * PI * 1174.66 * t) * 0.34 +
                sin(2.0 * PI * 1760.0 * t) * 0.24 +
                sin(2.0 * PI * 2349.32 * t) * 0.14) * env
            val mixed = tanh((snap + chime) * 1.15) * 0.82
            out[i] = (mixed * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return out
    }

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
        seedOffset: Int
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

            rawBuf[i] = clapCrunch + baseRumble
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

    fun playLeftClick() {
        if (leftTracks.isEmpty()) return
        val idx = leftSlot % leftTracks.size
        leftSlot++
        triggerTrack(leftTracks[idx])
    }

    fun playRightClick() = triggerTrack(rightTrack)

    fun playTrackpadSummon() = triggerTrack(summonTrack)

    fun playTrackpadDismiss() = triggerTrack(dismissTrack)

    fun playFormTransform(targetForm: Int) {
        when (targetForm) {
            3 -> triggerTrack(formTransformTo3Track)
            2 -> triggerTrack(formTransformTo2Track)
            else -> triggerTrack(formTransformTo1Track)
        }
    }

    fun playChargeTierUp(tier: Int) {
        when (tier) {
            1 -> triggerTrack(tier1ReadyTrack)
            2 -> triggerTrack(tier2ReadyTrack)
            else -> triggerTrack(tier3ReadyTrack)
        }
    }

    fun playThunderShockwave(powerLevel: Float, cursorForm: Int = 1) {
        if (cursorForm == 3) {
            triggerTrack(goddessBeamShockwaveTrack)
            return
        }
        when {
            powerLevel >= 2.35f -> triggerTrack(shockwaveTier3Track)
            powerLevel >= 1.55f -> triggerTrack(shockwaveTier2Track)
            else -> triggerTrack(shockwaveTier1Track)
        }
    }

    fun playGoddessJudgmentSkill() {
        triggerTrack(goddessJudgmentSkillTrack)
    }

    fun playGoddessWarp() {
        triggerTrack(goddessWarpTrack)
    }
}

private data class FormVisualPalette(
    val primary: Color,
    val gold: Color,
    val accent: Color,
    val paleCore: Color,
    val primaryCore: Color
)

private fun paletteForCursorForm(cursorForm: Int): FormVisualPalette = when (cursorForm) {
    3 -> FormVisualPalette(
        primary = Color(0xFF00F5FF),
        gold = Color(0xFFFFE066),
        accent = Color(0xFFFF4ECD),
        paleCore = Color(0xFFFFFFFF),
        primaryCore = Color(0xFFE8FBFF)
    )
    2 -> FormVisualPalette(
        primary = Color(0xFFD500F9),
        gold = Color(0xFFFFD740),
        accent = Color(0xFFFF1744),
        paleCore = Color(0xFFFFF5E1),
        primaryCore = Color(0xFFF3E5F5)
    )
    else -> FormVisualPalette(
        primary = Color(0xFF00E5FF),
        gold = Color(0xFFFFD54F),
        accent = HydroCyan,
        paleCore = Color(0xFFFFF8D6),
        primaryCore = PneumaIce
    )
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
    onToggleFormTwo: (Boolean) -> Unit = {},
    onSelectCursorForm: (Int) -> Unit = { form -> onToggleFormTwo(form == 2) },
    onTriggerShockwave: (Float, Float, Float) -> Unit = { _, _, _ -> },
    onTriggerJudgmentSkill: (Float, Float, Float) -> Unit = { _, _, _ -> }
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val currentCursorForm = settings.cursorForm.coerceIn(1, 3)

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
        var shockwaveCursorForm by remember { mutableIntStateOf(currentCursorForm) }
        var shockwaveAnchorPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }

        // Exclusive Form III states (never shown in Forms I or II)
        var isGoddessDomainActive by remember { mutableStateOf(true) }
        val judgmentFxProgress = remember { Animatable(1f) }
        var judgmentFxToken by remember { mutableIntStateOf(0) }
        var judgmentAnchorPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }
        var judgmentPowerLevel by remember { mutableFloatStateOf(1f) }
        val warpFxProgress = remember { Animatable(1f) }
        var warpFxToken by remember { mutableIntStateOf(0) }
        var warpFromPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }
        var warpToPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }
        var warpZoneIndex by remember { mutableIntStateOf(0) }
        val domainClickArcProgress = remember { Animatable(1f) }
        var domainClickArcToken by remember { mutableIntStateOf(0) }
        var domainClickArcPosPx by remember { mutableStateOf(Offset(screenWidthPx * 0.5f, screenHeightPx * 0.45f)) }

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

        // Form I -> Form II (Thunder Eyes) -> Form III (Divine Goddess of Lightning) Awakening states
        var hasInitializedFormToggle by remember { mutableStateOf(false) }
        var lastKnownForm by remember { mutableIntStateOf(currentCursorForm) }
        var displayedCursorForm by remember { mutableIntStateOf(currentCursorForm) }
        val eyesTransformProgress = remember { Animatable(1f) }
        var eyesFxToken by remember { mutableIntStateOf(0) }
        var eyesToFormTwo by remember { mutableStateOf(currentCursorForm == 2) }
        val goddessTransformProgress = remember { Animatable(1f) }
        var goddessFxToken by remember { mutableIntStateOf(0) }

        // Keep pad inside screen bounds
        LaunchedEffect(screenWidthDp, screenHeightDp, settings.trackpadWidthDp, settings.trackpadHeightDp) {
            padXDp = padXDp.coerceIn(0f, (screenWidthDp - settings.trackpadWidthDp).coerceAtLeast(0f))
            padYDp = padYDp.coerceIn(0f, (screenHeightDp - settings.trackpadHeightDp).coerceAtLeast(0f))
        }

        // Orchestrate VIP Form Awakening with pre-transformation buildup BEFORE Cursor & Trackpad morph!
        LaunchedEffect(currentCursorForm) {
            if (!hasInitializedFormToggle) {
                hasInitializedFormToggle = true
                lastKnownForm = currentCursorForm
                displayedCursorForm = currentCursorForm
                return@LaunchedEffect
            }
            if (lastKnownForm == currentCursorForm) return@LaunchedEffect
            lastKnownForm = currentCursorForm

            if (settings.cursorSoundEnabled) {
                CursorClickAudioEngine.playFormTransform(currentCursorForm)
            }
            if (settings.cursorAnimationEnabled) {
                if (currentCursorForm == 3) {
                    eyesTransformProgress.snapTo(1f)
                    goddessFxToken++
                    launch {
                        goddessTransformProgress.snapTo(0f)
                        goddessTransformProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 3150, easing = LinearEasing)
                        )
                    }
                    // Pre-transformation resonance surge on current Cursor & Trackpad BEFORE Supreme Goddess beams hit
                    if (settings.isTrackpadEnabled) {
                        launch {
                            trackpadPresence.animateTo(1.07f, animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing))
                            trackpadPresence.animateTo(0.88f, animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing))
                        }
                    }
                    if (shouldShowCursor) {
                        launch {
                            cursorPresence.animateTo(1.14f, animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing))
                            cursorPresence.animateTo(0.82f, animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing))
                        }
                    }
                    // Wait until Supreme Goddess manifests & unleashes twin Supreme Astral Beams onto Cursor & Trackpad (~48% mark)
                    delay(1520L)
                    displayedCursorForm = 3
                    clickRippleColor = Color(0xFF00F5FF)
                    clickRippleToken++
                    if (settings.isTrackpadEnabled) {
                        launch {
                            trackpadPresence.snapTo(0.72f)
                            trackpadPresence.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.42f, stiffness = 320f)
                            )
                        }
                    }
                    if (shouldShowCursor) {
                        launch {
                            cursorPresence.snapTo(0.52f)
                            cursorPresence.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.38f, stiffness = 340f)
                            )
                        }
                    }
                } else {
                    goddessTransformProgress.snapTo(1f)
                    eyesToFormTwo = (currentCursorForm == 2)
                    eyesFxToken++
                    launch {
                        eyesTransformProgress.snapTo(0f)
                        eyesTransformProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(durationMillis = 1780, easing = LinearEasing)
                        )
                    }
                    if (settings.isTrackpadEnabled) {
                        launch {
                            trackpadPresence.animateTo(0.92f, animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing))
                        }
                    }
                    if (shouldShowCursor) {
                        launch {
                            cursorPresence.animateTo(0.84f, animationSpec = tween(durationMillis = 740, easing = FastOutSlowInEasing))
                        }
                    }
                    // Wait until Thunder Eyes snap open & strike Cursor + Trackpad (~44% mark)
                    delay(780L)
                    displayedCursorForm = currentCursorForm
                    clickRippleColor = if (currentCursorForm == 2) Color(0xFFD500F9) else HydroCyan
                    clickRippleToken++
                    if (settings.isTrackpadEnabled) {
                        launch {
                            trackpadPresence.snapTo(0.78f)
                            trackpadPresence.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.44f, stiffness = 340f)
                            )
                        }
                    }
                    if (shouldShowCursor) {
                        launch {
                            cursorPresence.snapTo(0.60f)
                            cursorPresence.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(dampingRatio = 0.40f, stiffness = 360f)
                            )
                        }
                    }
                }
            } else {
                displayedCursorForm = currentCursorForm
                eyesTransformProgress.snapTo(1f)
                goddessTransformProgress.snapTo(1f)
            }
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

            val isForm3Fx = displayedCursorForm == 3
            if (settings.cursorAnimationEnabled) {
                launch {
                    trackpadScreenFxProgress.snapTo(0f)
                    trackpadScreenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (isForm3Fx) {
                                if (appearing) 1060 else 820
                            } else {
                                if (appearing) 780 else 560
                            },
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
                delay(if (isForm3Fx) 125L else 75L)
                trackpadPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = if (isForm3Fx) {
                        spring(dampingRatio = 0.54f, stiffness = 250f)
                    } else {
                        spring(dampingRatio = 0.54f, stiffness = 310f)
                    }
                )
            } else {
                trackpadPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = if (isForm3Fx) 500 else 390, easing = FastOutSlowInEasing)
                )
            }
        }

        // Orchestrate cursor appear & vanish (with bespoke Celestial Descent / Ascension for Form III)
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

            val isForm3Fx = displayedCursorForm == 3
            if (settings.cursorAnimationEnabled) {
                launch {
                    cursorScreenFxProgress.snapTo(0f)
                    cursorScreenFxProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(
                            durationMillis = if (isForm3Fx) {
                                if (shouldShowCursor) 1120 else 1180
                            } else {
                                if (shouldShowCursor) 820 else 960
                            },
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
                delay(if (isForm3Fx) 130L else 85L)
                cursorPresence.animateTo(
                    targetValue = 1f,
                    animationSpec = if (isForm3Fx) {
                        spring(dampingRatio = 0.44f, stiffness = 285f)
                    } else {
                        spring(dampingRatio = 0.48f, stiffness = 340f)
                    }
                )
            } else {
                cursorPresence.animateTo(
                    targetValue = 0f,
                    animationSpec = tween(durationMillis = if (isForm3Fx) 290 else 220, easing = FastOutSlowInEasing)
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

        // Exclusive Form III Feature 1: Celestial Sanctuary Ambient Domain (strictly hidden in Forms I & II)
        if (displayedCursorForm == 3 &&
            isGoddessDomainActive &&
            settings.cursorAnimationEnabled &&
            (settings.isTrackpadEnabled || shouldShowCursor)
        ) {
            GoddessDomainAmbientOverlay(
                cursorPosPx = Offset(cursorXpx, cursorYpx)
            )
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
                cursorForm = displayedCursorForm,
                isGoddessDomainActive = isGoddessDomainActive,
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
                    clickRippleColor = when (displayedCursorForm) {
                        3 -> Color(0xFF38F3FF)
                        2 -> Color(0xFFD500F9)
                        else -> HydroCyan
                    }
                    clickRippleToken++
                    if (displayedCursorForm == 3 && isGoddessDomainActive && settings.cursorAnimationEnabled) {
                        domainClickArcPosPx = Offset(cursorXpx, cursorYpx)
                        domainClickArcToken++
                        scope.launch {
                            domainClickArcProgress.snapTo(0f)
                            domainClickArcProgress.animateTo(1f, animationSpec = tween(durationMillis = 340, easing = LinearEasing))
                        }
                    }
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playLeftClick()
                    PcTouchInjector.dispatchClick(desktopRootView, cursorXpx, cursorYpx)
                },
                onRightClick = {
                    clickRippleColor = when (displayedCursorForm) {
                        3 -> Color(0xFFFF6EC7)
                        2 -> Color(0xFFFFD740)
                        else -> RoyalGold
                    }
                    clickRippleToken++
                    if (displayedCursorForm == 3 && isGoddessDomainActive && settings.cursorAnimationEnabled) {
                        domainClickArcPosPx = Offset(cursorXpx, cursorYpx)
                        domainClickArcToken++
                        scope.launch {
                            domainClickArcProgress.snapTo(0f)
                            domainClickArcProgress.animateTo(1f, animationSpec = tween(durationMillis = 340, easing = LinearEasing))
                        }
                    }
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playRightClick()
                    PcTouchInjector.dispatchRightClickLongPress(desktopRootView, cursorXpx, cursorYpx, scope)
                },
                onLeftButtonDown = {
                    clickRippleColor = when (displayedCursorForm) {
                        3 -> Color(0xFFFFDF73)
                        2 -> Color(0xFFFFD740)
                        else -> RoyalGold
                    }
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
                onCycleCursorForm = { onSelectCursorForm((currentCursorForm % 3) + 1) },
                onToggleGoddessDomain = {
                    if (displayedCursorForm == 3) {
                        isGoddessDomainActive = !isGoddessDomainActive
                    }
                },
                onTriggerWarp = {
                    if (displayedCursorForm == 3) {
                        val targets = listOf(
                            Offset(screenWidthPx * 0.16f, screenHeightPx * 0.25f),
                            Offset(screenWidthPx * 0.50f, (screenHeightPx - 24f * density.density).coerceAtLeast(48f)),
                            Offset(screenWidthPx * 0.50f, screenHeightPx * 0.45f)
                        )
                        val dest = targets[warpZoneIndex % targets.size]
                        warpZoneIndex = (warpZoneIndex + 1) % targets.size
                        warpFromPx = Offset(cursorXpx, cursorYpx)
                        warpToPx = dest
                        cursorXpx = dest.x
                        cursorYpx = dest.y
                        cursorVelX = 0f
                        cursorVelY = 0f
                        cursorShape = detectCursorShapeAt(desktopRootView, cursorXpx, cursorYpx)
                        warpFxToken++
                        clickRippleColor = Color(0xFFFFDF73)
                        clickRippleToken++
                        if (settings.cursorSoundEnabled) CursorClickAudioEngine.playGoddessWarp()
                        if (settings.cursorAnimationEnabled) {
                            scope.launch {
                                warpFxProgress.snapTo(0f)
                                warpFxProgress.animateTo(1f, animationSpec = tween(durationMillis = 520, easing = LinearEasing))
                            }
                        }
                    }
                },
                onTriggerJudgmentSkill = { powerLevel ->
                    if (displayedCursorForm == 3) {
                        val clampedPower = powerLevel.coerceIn(1f, 2f)
                        judgmentAnchorPx = Offset(cursorXpx, cursorYpx)
                        judgmentPowerLevel = clampedPower
                        judgmentFxToken++
                        if (settings.cursorSoundEnabled) CursorClickAudioEngine.playGoddessJudgmentSkill()
                        onTriggerJudgmentSkill(cursorXpx, cursorYpx, clampedPower)
                        scope.launch {
                            judgmentFxProgress.snapTo(0f)
                            judgmentFxProgress.animateTo(
                                targetValue = 1f,
                                animationSpec = tween(
                                    durationMillis = (2050 + ((clampedPower - 1f) * 280)).toInt(),
                                    easing = LinearEasing
                                )
                            )
                        }
                    }
                },
                onSkillChargeChanged = { skillChargeProgress = it },
                onSkillTierReached = { tier ->
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playChargeTierUp(tier)
                },
                onReleaseShockwaveSkill = { powerLevel ->
                    skillChargeProgress = 0f
                    val clampedPower = powerLevel.coerceIn(1f, 3f)
                    val activeForm = displayedCursorForm
                    shockwaveAnchorPx = Offset(cursorXpx, cursorYpx)
                    shockwavePowerLevel = clampedPower
                    shockwaveCursorForm = activeForm
                    shockwaveFxToken++
                    if (settings.cursorSoundEnabled) CursorClickAudioEngine.playThunderShockwave(clampedPower, activeForm)
                    onTriggerShockwave(cursorXpx, cursorYpx, clampedPower)
                    scope.launch {
                        shockwaveFxProgress.snapTo(0f)
                        shockwaveFxProgress.animateTo(
                            targetValue = 1f,
                            animationSpec = tween(
                                durationMillis = ((if (activeForm == 3) 1520 else 1240) + ((clampedPower - 1f) * 240)).toInt(),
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

        // Screen-wide Storm Portal & Sacred Rune Lightning Transition Overlay for Trackpad Appear / Disappear
        if (settings.cursorAnimationEnabled && trackpadScreenFxProgress.value < 1f) {
            TrackpadScreenLightningOverlay(
                progress = trackpadScreenFxProgress.value,
                isAppear = trackpadIsAppearing,
                fxToken = trackpadFxToken,
                padCenterPx = padCenterPxNow,
                cursorForm = displayedCursorForm
            )
        }

        // Distinct Screen-wide Downward Thunder Strike (Appear) & Upward Bolt + Lingering Dust (Disappear) for Cursor
        if (settings.cursorAnimationEnabled && cursorScreenFxProgress.value < 1f) {
            CursorScreenLightningOverlay(
                progress = cursorScreenFxProgress.value,
                isAppear = cursorIsAppearing,
                fxToken = cursorFxToken,
                cursorPosPx = cursorFxAnchorPx,
                cursorForm = displayedCursorForm
            )
        }

        // Epic Thunder Eyes Awakening Transformation Animation (Form I <-> Form II)
        if (settings.cursorAnimationEnabled && eyesTransformProgress.value < 1f) {
            ThunderEyesTransformOverlay(
                progress = eyesTransformProgress.value,
                toFormTwo = eyesToFormTwo,
                fxToken = eyesFxToken,
                padCenterPx = padCenterPxNow,
                cursorPosPx = Offset(cursorXpx, cursorYpx)
            )
        }

        // Divine Final Form III Transformation Animation: Pure-Code Goddess of Lightning Ascension
        if (settings.cursorAnimationEnabled && goddessTransformProgress.value < 1f) {
            GoddessLightningTransformOverlay(
                progress = goddessTransformProgress.value,
                fxToken = goddessFxToken,
                padCenterPx = padCenterPxNow,
                cursorPosPx = Offset(cursorXpx, cursorYpx)
            )
        }

        // Exclusive Form III Chain-Lightning Click Arcs & Warp Blink FX
        if (displayedCursorForm == 3 && settings.cursorAnimationEnabled && domainClickArcProgress.value < 1f) {
            GoddessDomainClickArcOverlay(
                progress = domainClickArcProgress.value,
                fxToken = domainClickArcToken,
                clickPosPx = domainClickArcPosPx
            )
        }
        if (displayedCursorForm == 3 && settings.cursorAnimationEnabled && warpFxProgress.value < 1f) {
            GoddessWarpFxOverlay(
                progress = warpFxProgress.value,
                fxToken = warpFxToken,
                fromPosPx = warpFromPx,
                toPosPx = warpToPx
            )
        }

        // Full-Screen Lightning Shockwave / Form III Divine Energy Beam Barrage at 100%..300% Skill Charge
        if (shockwaveFxProgress.value < 1f) {
            CursorShockwaveOverlay(
                progress = shockwaveFxProgress.value,
                fxToken = shockwaveFxToken,
                originPx = shockwaveAnchorPx,
                powerLevel = shockwavePowerLevel,
                cursorForm = shockwaveCursorForm
            )
        }

        // Brand-New Exclusive Form III Skill 2: Celestial Starfall Judgment
        if (judgmentFxProgress.value < 1f) {
            GoddessJudgmentSkillOverlay(
                progress = judgmentFxProgress.value,
                fxToken = judgmentFxToken,
                originPx = judgmentAnchorPx,
                powerLevel = judgmentPowerLevel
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
                skillCharge = skillChargeProgress,
                cursorForm = displayedCursorForm
            )
        }
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawBranchedSkyBolt(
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

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawRuneCircle(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    primaryColor: Color,
    secondaryColor: Color,
    alpha: Float,
    strokePx: Float
) {
    if (alpha <= 0.02f || radius <= 4f) return
    drawCircle(
        color = primaryColor.copy(alpha = alpha * 0.70f),
        radius = radius,
        center = center,
        style = Stroke(width = strokePx)
    )
    drawCircle(
        color = secondaryColor.copy(alpha = alpha * 0.58f),
        radius = radius * 0.78f,
        center = center,
        style = Stroke(width = strokePx * 0.75f)
    )
    for (sq in 0 until 2) {
        val poly = Path()
        val baseAngle = rotationDeg + sq * 45f
        for (v in 0 until 4) {
            val a = (baseAngle + v * 90f) * PI / 180.0
            val px = center.x + cos(a).toFloat() * (radius * 0.94f)
            val py = center.y + sin(a).toFloat() * (radius * 0.94f)
            if (v == 0) poly.moveTo(px, py) else poly.lineTo(px, py)
        }
        poly.close()
        drawPath(
            path = poly,
            color = (if (sq == 0) primaryColor else secondaryColor).copy(alpha = alpha * 0.68f),
            style = Stroke(width = strokePx * 0.85f, join = StrokeJoin.Round)
        )
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color,
    alpha: Float,
    coreWhite: Boolean = true
) {
    if (alpha <= 0.02f || radius <= 0.8f) return
    val inner = radius * 0.28f
    rotate(degrees = rotationDeg, pivot = center) {
        val star = Path().apply {
            moveTo(center.x, center.y - radius * 1.45f)
            lineTo(center.x + inner, center.y - inner)
            lineTo(center.x + radius * 1.45f, center.y)
            lineTo(center.x + inner, center.y + inner)
            lineTo(center.x, center.y + radius * 1.45f)
            lineTo(center.x - inner, center.y + inner)
            lineTo(center.x - radius * 1.45f, center.y)
            lineTo(center.x - inner, center.y - inner)
            close()
        }
        drawPath(star, color = color.copy(alpha = alpha * 0.34f), style = Stroke(width = radius * 0.55f, join = StrokeJoin.Round))
        drawPath(star, color = color.copy(alpha = alpha))
        if (coreWhite) {
            drawCircle(color = Color.White.copy(alpha = alpha * 0.94f), radius = radius * 0.26f, center = center)
        }
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawGoddessLotusCrest(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    primaryColor: Color,
    secondaryColor: Color,
    goldColor: Color,
    alpha: Float,
    strokePx: Float
) {
    if (alpha <= 0.02f || radius <= 5f) return
    drawRuneCircle(
        center = center,
        radius = radius,
        rotationDeg = rotationDeg,
        primaryColor = primaryColor,
        secondaryColor = goldColor,
        alpha = alpha * 0.84f,
        strokePx = strokePx
    )
    // 8-petal celestial lightning lotus inside the crest
    val petalCount = 8
    for (pIdx in 0 until petalCount) {
        val ang = (rotationDeg * 1.15f + pIdx * (360f / petalCount)) * PI / 180.0
        val perp = ang + PI * 0.5
        val rTip = radius * 0.72f
        val rBase = radius * 0.22f
        val rMid = radius * 0.48f
        val width = radius * 0.14f
        val base = Offset(center.x + cos(ang).toFloat() * rBase, center.y + sin(ang).toFloat() * rBase)
        val tip = Offset(center.x + cos(ang).toFloat() * rTip, center.y + sin(ang).toFloat() * rTip)
        val c1 = Offset(
            center.x + cos(ang).toFloat() * rMid + cos(perp).toFloat() * width,
            center.y + sin(ang).toFloat() * rMid + sin(perp).toFloat() * width
        )
        val c2 = Offset(
            center.x + cos(ang).toFloat() * rMid - cos(perp).toFloat() * width,
            center.y + sin(ang).toFloat() * rMid - sin(perp).toFloat() * width
        )
        val petal = Path().apply {
            moveTo(base.x, base.y)
            quadraticTo(c1.x, c1.y, tip.x, tip.y)
            quadraticTo(c2.x, c2.y, base.x, base.y)
            close()
        }
        val petalColor = if (pIdx % 2 == 0) primaryColor else secondaryColor
        drawPath(petal, color = petalColor.copy(alpha = alpha * 0.26f))
        drawPath(petal, color = goldColor.copy(alpha = alpha * 0.78f), style = Stroke(width = strokePx * 0.72f, join = StrokeJoin.Round))
    }
    drawFourPointStar(
        center = center,
        radius = radius * 0.26f,
        rotationDeg = -rotationDeg * 1.4f,
        color = goldColor,
        alpha = alpha * 0.94f
    )
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCelestialFeather(
    center: Offset,
    length: Float,
    rotationDeg: Float,
    primaryColor: Color,
    secondaryColor: Color,
    alpha: Float
) {
    if (alpha <= 0.02f || length <= 2f) return
    val halfL = length * 0.5f
    val halfW = length * 0.24f
    rotate(degrees = rotationDeg, pivot = center) {
        val plume = Path().apply {
            moveTo(center.x - halfL, center.y)
            cubicTo(
                center.x - halfL * 0.35f, center.y - halfW * 1.25f,
                center.x + halfL * 0.35f, center.y - halfW * 0.95f,
                center.x + halfL, center.y
            )
            cubicTo(
                center.x + halfL * 0.35f, center.y + halfW * 0.95f,
                center.x - halfL * 0.35f, center.y + halfW * 1.25f,
                center.x - halfL, center.y
            )
            close()
        }
        drawPath(
            path = plume,
            brush = Brush.linearGradient(
                colors = listOf(Color.White.copy(alpha = alpha * 0.92f), primaryColor.copy(alpha = alpha * 0.85f), secondaryColor.copy(alpha = alpha * 0.72f)),
                start = Offset(center.x - halfL, center.y),
                end = Offset(center.x + halfL, center.y)
            )
        )
        drawPath(plume, color = Color.White.copy(alpha = alpha * 0.58f), style = Stroke(width = (length * 0.06f).coerceAtLeast(0.8f)))
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.85f),
            start = Offset(center.x - halfL * 0.85f, center.y),
            end = Offset(center.x + halfL * 0.88f, center.y),
            strokeWidth = (length * 0.055f).coerceAtLeast(0.75f),
            cap = StrokeCap.Round
        )
    }
}

internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawLightningEnergyBeam(
    start: Offset,
    end: Offset,
    beamColor: Color,
    secondaryColor: Color,
    beamWidthPx: Float,
    phase: Float,
    alpha: Float,
    seed: Int,
    drawMachRings: Boolean = true
) {
    if (alpha <= 0.02f) return
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(8f)
    val dirX = dx / dist
    val dirY = dy / dist
    val perpX = -dirY
    val perpY = dirX
    val angleDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat()

    // 1. Wide atmospheric plasma bloom
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.44f),
                beamColor.copy(alpha = alpha * 0.30f),
                secondaryColor.copy(alpha = alpha * 0.16f)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 4.2f,
        cap = StrokeCap.Round
    )

    // 2. Saturated focused energy sheath
    drawLine(
        brush = Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.96f),
                beamColor.copy(alpha = alpha * 0.94f),
                secondaryColor.copy(alpha = alpha * 0.85f)
            ),
            start = start,
            end = end
        ),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 1.85f,
        cap = StrokeCap.Round
    )

    // 3. Razor-sharp white-hot laser core
    drawLine(
        color = Color.White.copy(alpha = alpha * 0.98f),
        start = start,
        end = end,
        strokeWidth = beamWidthPx * 0.72f,
        cap = StrokeCap.Round
    )

    // 4. Counter-twisting helical lightning coils around the energy ray
    val steps = 14
    val coilA = Path()
    val coilB = Path()
    for (s in 0..steps) {
        val f = s.toFloat() / steps.toFloat()
        val env = sin(f * PI).toFloat()
        val wave = sin(f * PI * 5.5 + phase * 16.0).toFloat()
        val jitter = lightningJitter(seed + s * 37) * beamWidthPx * 0.65f
        val offA = (wave * beamWidthPx * 1.45f + jitter) * env
        val offB = (-wave * beamWidthPx * 1.35f - jitter * 0.8f) * env
        val bx = start.x + dx * f
        val by = start.y + dy * f
        val ax = bx + perpX * offA
        val ay = by + perpY * offA
        val cx = bx + perpX * offB
        val cy = by + perpY * offB
        if (s == 0) {
            coilA.moveTo(ax, ay)
            coilB.moveTo(cx, cy)
        } else {
            coilA.lineTo(ax, ay)
            coilB.lineTo(cx, cy)
        }
    }
    drawPath(coilA, color = beamColor.copy(alpha = alpha * 0.94f), style = Stroke(width = (beamWidthPx * 0.42f).coerceAtLeast(1.2.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(coilA, color = Color.White.copy(alpha = alpha * 0.90f), style = Stroke(width = (beamWidthPx * 0.16f).coerceAtLeast(0.7.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawPath(coilB, color = secondaryColor.copy(alpha = alpha * 0.90f), style = Stroke(width = (beamWidthPx * 0.36f).coerceAtLeast(1.0.dp.toPx()), cap = StrokeCap.Round, join = StrokeJoin.Round))

    // 5. Travelling Mach acceleration shock-rings along the beam
    if (drawMachRings && dist > 30.dp.toPx()) {
        for (rIdx in 0 until 3) {
            val ringFrac = ((phase * 1.6f + rIdx * 0.32f) % 0.92f).coerceIn(0.08f, 0.95f)
            val rc = Offset(start.x + dx * ringFrac, start.y + dy * ringFrac)
            val ringH = beamWidthPx * (1.8f + rIdx * 0.45f)
            val ringW = ringH * 0.42f
            rotate(degrees = angleDeg, pivot = rc) {
                drawOval(
                    color = (if (rIdx % 2 == 0) Color.White else secondaryColor).copy(alpha = alpha * 0.86f * (1f - ringFrac * 0.35f)),
                    topLeft = Offset(rc.x - ringW, rc.y - ringH),
                    size = Size(ringW * 2f, ringH * 2f),
                    style = Stroke(width = (beamWidthPx * 0.25f).coerceAtLeast(1.1.dp.toPx()))
                )
            }
        }
    }

    // 6. Tip plasma impact flare
    val tipPos = Offset(end.x - dirX * 2f, end.y - dirY * 2f)
    drawFourPointStar(
        center = tipPos,
        radius = beamWidthPx * 1.65f,
        rotationDeg = angleDeg + phase * 180f,
        color = secondaryColor,
        alpha = alpha * 0.92f
    )
}

@Composable
private fun TrackpadScreenLightningOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    padCenterPx: Offset,
    cursorForm: Int = 1
) {
    val formPal = paletteForCursorForm(cursorForm)
    val electricPrimary = formPal.primary
    val electricGold = formPal.gold
    val accentFlare = formPal.accent
    val paleCore = formPal.paleCore

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val fadeOut = (1f - p).coerceIn(0f, 1f)
        val tick = (p * 22f).toInt() + fxToken * 37
        val cx = padCenterPx.x.coerceIn(32f, size.width - 32f)
        val cy = padCenterPx.y.coerceIn(32f, size.height - 32f)
        val target = Offset(cx, cy)

        if (cursorForm == 3) {
            // BESPOKE FORM III SUPREME TRACKPAD APPEAR / DISAPPEAR: Cosmic Eclipse Portal & 12-Petal Empress Sanctuary
            val f3Flash = if (isAppear) {
                (exp(-p * 4.8f) + if (p > 0.14f) exp(-(p - 0.14f) * 5.8f) * 0.92f else 0f).coerceIn(0f, 1f)
            } else {
                (exp(-((p - 0.22f).coerceAtLeast(0f)) * 5.2f) * sin(p * PI).toFloat()).coerceIn(0f, 1f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = f3Flash * 0.42f),
                        electricPrimary.copy(alpha = f3Flash * 0.34f),
                        accentFlare.copy(alpha = f3Flash * 0.26f),
                        electricGold.copy(alpha = f3Flash * 0.18f),
                        Color.Transparent
                    ),
                    center = target,
                    radius = maxOf(size.width, size.height) * 0.88f
                ),
                radius = maxOf(size.width, size.height) * 0.88f,
                center = target
            )

            if (isAppear) {
                // Cosmic Eclipse Sky Portal opening overhead + sweeping aurora veils
                val portalCenter = Offset(cx, 24.dp.toPx())
                val portalEnv = sin((p / 0.86f).coerceIn(0f, 1f) * PI).toFloat()
                if (portalEnv > 0.02f) {
                    val portalRx = 58.dp.toPx() * (0.55f + 0.45f * portalEnv)
                    val portalRy = 18.dp.toPx() * (0.55f + 0.45f * portalEnv)
                    drawOval(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color(0xFF0A0320).copy(alpha = portalEnv * 0.86f),
                                accentFlare.copy(alpha = portalEnv * 0.32f),
                                Color.Transparent
                            ),
                            center = portalCenter,
                            radius = portalRx * 1.4f
                        ),
                        topLeft = Offset(portalCenter.x - portalRx * 1.4f, portalCenter.y - portalRy * 1.8f),
                        size = Size(portalRx * 2.8f, portalRy * 3.6f)
                    )
                    drawOval(
                        color = electricGold.copy(alpha = portalEnv * 0.88f),
                        topLeft = Offset(portalCenter.x - portalRx, portalCenter.y - portalRy),
                        size = Size(portalRx * 2f, portalRy * 2f),
                        style = Stroke(width = 2.0.dp.toPx())
                    )
                    drawOval(
                        color = electricPrimary.copy(alpha = portalEnv * 0.72f),
                        topLeft = Offset(portalCenter.x - portalRx * 1.24f, portalCenter.y - portalRy * 1.24f),
                        size = Size(portalRx * 2.48f, portalRy * 2.48f),
                        style = Stroke(width = 1.3.dp.toPx())
                    )
                }

                // Twin sweeping cosmic aurora ribbons into sanctuary
                val curtainAlpha = sin(p * PI).toFloat() * 0.38f
                for (cIdx in 0..1) {
                    val veil = Path().apply {
                        moveTo(if (cIdx == 0) 0f else size.width, 0f)
                        quadraticTo(
                            cx + (if (cIdx == 0) -155f else 155f) * (1f - p * 0.45f),
                            cy * 0.46f,
                            cx,
                            cy
                        )
                    }
                    drawPath(
                        path = veil,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                (if (cIdx == 0) electricPrimary else accentFlare).copy(alpha = curtainAlpha),
                                electricGold.copy(alpha = curtainAlpha * 0.65f),
                                Color.Transparent
                            )
                        ),
                        style = Stroke(width = 24.dp.toPx(), cap = StrokeCap.Round)
                    )
                }

                // 5 Converging Supreme Energy Pillars from the Cosmic Eclipse Portal onto Trackpad
                val beamReach = (p / 0.25f).coerceIn(0f, 1f)
                val beamAlpha = (1f - ((p - 0.18f).coerceAtLeast(0f) / 0.68f)).coerceIn(0f, 1f)
                val skyPillars = listOf(
                    Triple(Offset(cx - size.width * 0.30f, -18f), electricPrimary, 2.4.dp.toPx()),
                    Triple(Offset(cx - size.width * 0.14f, -22f), accentFlare, 3.2.dp.toPx()),
                    Triple(Offset(cx, -26f), electricGold, 5.4.dp.toPx()),
                    Triple(Offset(cx + size.width * 0.14f, -22f), accentFlare, 3.2.dp.toPx()),
                    Triple(Offset(cx + size.width * 0.30f, -18f), electricPrimary, 2.4.dp.toPx())
                )
                skyPillars.forEachIndexed { bIdx, (skyStart, bCol, bW) ->
                    val curEnd = Offset(
                        skyStart.x + (target.x - skyStart.x) * beamReach,
                        skyStart.y + (target.y - skyStart.y) * beamReach
                    )
                    drawLightningEnergyBeam(
                        start = skyStart,
                        end = curEnd,
                        beamColor = bCol,
                        secondaryColor = paleCore,
                        beamWidthPx = bW,
                        phase = p * 4.2f + bIdx * 0.30f,
                        alpha = beamAlpha * (if (bIdx == 2) 1.0f else 0.84f),
                        seed = tick * 23 + bIdx * 79,
                        drawMachRings = bIdx == 2
                    )
                }
                // Twin helical strands hugging the center pillar
                listOf(-1f to electricPrimary, 1f to accentFlare).forEach { (sideSign, col) ->
                    val curY = -20f + (cy + 20f) * beamReach
                    val helix = Path().apply {
                        moveTo(cx + sideSign * 26.dp.toPx(), -16f)
                        cubicTo(
                            cx - sideSign * 30.dp.toPx(), curY * 0.34f,
                            cx + sideSign * 30.dp.toPx(), curY * 0.70f,
                            cx, curY
                        )
                    }
                    drawPath(helix, color = col.copy(alpha = beamAlpha * 0.78f), style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round))
                }

                // Blooming 12-Petal 3D Perspective Empress Sanctuary beneath Trackpad
                val easedP = 1f - (1f - p) * (1f - p)
                val sanctR = 34.dp.toPx() + 196.dp.toPx() * easedP
                val sanctAlpha = sin(p * PI).toFloat() * 0.98f
                val ovalRx = sanctR * 1.24f
                val ovalRy = sanctR * 0.40f

                drawOval(
                    color = electricPrimary.copy(alpha = sanctAlpha * 0.74f),
                    topLeft = Offset(cx - ovalRx, cy - ovalRy),
                    size = Size(ovalRx * 2f, ovalRy * 2f),
                    style = Stroke(width = 2.4.dp.toPx())
                )
                drawOval(
                    color = accentFlare.copy(alpha = sanctAlpha * 0.68f),
                    topLeft = Offset(cx - ovalRx * 0.78f, cy - ovalRy * 0.78f),
                    size = Size(ovalRx * 1.56f, ovalRy * 1.56f),
                    style = Stroke(width = 1.7.dp.toPx())
                )
                drawOval(
                    color = electricGold.copy(alpha = sanctAlpha * 0.62f),
                    topLeft = Offset(cx - ovalRx * 0.54f, cy - ovalRy * 0.54f),
                    size = Size(ovalRx * 1.08f, ovalRy * 1.08f),
                    style = Stroke(width = 1.3.dp.toPx())
                )

                // 12 Glowing Celestial Lotus Petals unfolding smoothly
                for (pet in 0 until 12) {
                    val petAng = (pet * 30.0 + p * 74.0) * PI / 180.0
                    val isMajor = pet % 2 == 0
                    val lenFactor = if (isMajor) 1.12f else 0.84f
                    val pTip = Offset(
                        cx + cos(petAng).toFloat() * (sanctR * lenFactor),
                        cy + sin(petAng).toFloat() * (sanctR * lenFactor * 0.82f)
                    )
                    val cR = sanctR * (if (isMajor) 0.66f else 0.50f)
                    val pPath = Path().apply {
                        moveTo(cx, cy)
                        quadraticTo(cx + cos(petAng - 0.22).toFloat() * cR, cy + sin(petAng - 0.22).toFloat() * cR * 0.8f, pTip.x, pTip.y)
                        quadraticTo(cx + cos(petAng + 0.22).toFloat() * cR, cy + sin(petAng + 0.22).toFloat() * cR * 0.8f, cx, cy)
                        close()
                    }
                    val pCol = when (pet % 3) {
                        0 -> electricPrimary
                        1 -> accentFlare
                        else -> electricGold
                    }
                    drawPath(pPath, color = pCol.copy(alpha = sanctAlpha * 0.16f))
                    drawPath(pPath, color = electricGold.copy(alpha = sanctAlpha * 0.54f), style = Stroke(width = 1.1.dp.toPx()))
                }

                drawGoddessLotusCrest(
                    center = target,
                    radius = sanctR * 0.94f,
                    rotationDeg = p * 185f,
                    primaryColor = electricPrimary,
                    secondaryColor = accentFlare,
                    goldColor = electricGold,
                    alpha = sanctAlpha * 0.95f,
                    strokePx = 1.7.dp.toPx()
                )
                drawRuneCircle(
                    center = target,
                    radius = sanctR * 0.60f,
                    rotationDeg = -p * 245f,
                    primaryColor = accentFlare,
                    secondaryColor = electricGold,
                    alpha = sanctAlpha * 0.80f,
                    strokePx = 1.3.dp.toPx()
                )

                // Drifting Celestial Feathers & 4-Point Constellation Stars
                if (p > 0.10f) {
                    val sp = ((p - 0.10f) / 0.90f).coerceIn(0f, 1f)
                    val easedSp = 1f - (1f - sp) * (1f - sp)
                    val sparkAlpha = (1f - sp) * 0.98f
                    for (f in 0 until 20) {
                        val fAng = (f * 18.0 + fxToken * 23.0 + sp * 42.0) * PI / 180.0
                        val fDist = 24.dp.toPx() + (if (f % 2 == 0) 210.dp.toPx() else 142.dp.toPx()) * easedSp
                        val fx = target.x + cos(fAng).toFloat() * fDist
                        val fy = target.y + sin(fAng).toFloat() * fDist * 0.86f - sp * 14.dp.toPx()
                        val fCol = when (f % 3) {
                            0 -> electricPrimary
                            1 -> accentFlare
                            else -> electricGold
                        }
                        drawCelestialFeather(
                            center = Offset(fx, fy),
                            length = (13.dp.toPx() + (f % 3) * 3.dp.toPx()) * (1f - sp * 0.25f),
                            rotationDeg = (fAng * 180.0 / PI).toFloat() + sp * 95f,
                            primaryColor = fCol,
                            secondaryColor = paleCore,
                            alpha = sparkAlpha * 0.88f
                        )
                    }
                    for (i in 0 until 36) {
                        val ang = (i * 10.0 + fxToken * 19.0) * PI / 180.0
                        val dist = 28.dp.toPx() + (if (i % 2 == 0) 220.dp.toPx() else 152.dp.toPx()) * easedSp
                        val sx = target.x + cos(ang).toFloat() * dist
                        val sy = target.y + sin(ang).toFloat() * dist
                        val col = when (i % 3) {
                            0 -> electricPrimary
                            1 -> electricGold
                            else -> accentFlare
                        }
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = (if (i % 2 == 0) 5.0.dp.toPx() else 3.2.dp.toPx()) * (1f - sp * 0.42f),
                            rotationDeg = sp * 195f + i * 24f,
                            color = col,
                            alpha = sparkAlpha
                        )
                    }
                }
            } else {
                // Form III Supreme Trackpad Disappear: Triple Seal Collapse + Twin-Helix Ascension Beam + Swirling Feather Vortex
                if (p < 0.52f) {
                    val sealT = (p / 0.52f).coerceIn(0f, 1f)
                    val sealR = (176.dp.toPx() * (1f - sealT * 0.86f)).coerceAtLeast(10.dp.toPx())
                    val sealAlpha = (1f - sealT) * 0.94f
                    drawOval(
                        color = electricGold.copy(alpha = sealAlpha * 0.72f),
                        topLeft = Offset(cx - sealR * 1.15f, cy - sealR * 0.36f),
                        size = Size(sealR * 2.3f, sealR * 0.72f),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                    drawGoddessLotusCrest(
                        center = target,
                        radius = sealR,
                        rotationDeg = -sealT * 270f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentFlare,
                        goldColor = electricGold,
                        alpha = sealAlpha,
                        strokePx = 1.65.dp.toPx()
                    )
                    drawRuneCircle(
                        center = target,
                        radius = sealR * 0.62f,
                        rotationDeg = sealT * 310f,
                        primaryColor = accentFlare,
                        secondaryColor = electricGold,
                        alpha = sealAlpha * 0.85f,
                        strokePx = 1.25.dp.toPx()
                    )
                }

                if (p > 0.14f) {
                    val ascT = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    val easedA = 1f - (1f - ascT) * (1f - ascT)
                    val ascAlpha = (1f - ascT * ascT) * 0.98f
                    val pillarTopY = cy + (-36f - cy) * (ascT / 0.40f).coerceIn(0f, 1f)

                    // Exit Cosmic Eclipse gate at top
                    drawOval(
                        color = electricGold.copy(alpha = ascAlpha * 0.78f),
                        topLeft = Offset(cx - 52.dp.toPx(), 4.dp.toPx()),
                        size = Size(104.dp.toPx(), 24.dp.toPx()),
                        style = Stroke(width = 1.8.dp.toPx())
                    )

                    drawLightningEnergyBeam(
                        start = target,
                        end = Offset(cx, pillarTopY),
                        beamColor = electricPrimary,
                        secondaryColor = accentFlare,
                        beamWidthPx = (5.8f * (1f - ascT * 0.52f)).dp.toPx(),
                        phase = p * 4.4f,
                        alpha = ascAlpha,
                        seed = tick * 29 + 11,
                        drawMachRings = true
                    )
                    listOf(-1f to accentFlare, 1f to electricGold).forEach { (sideSign, col) ->
                        val helix = Path().apply {
                            moveTo(cx, cy)
                            cubicTo(
                                cx + sideSign * 30.dp.toPx(), (cy + pillarTopY) * 0.66f,
                                cx - sideSign * 30.dp.toPx(), (cy + pillarTopY) * 0.32f,
                                cx, pillarTopY
                            )
                        }
                        drawPath(helix, color = col.copy(alpha = ascAlpha * 0.78f), style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round))
                    }

                    // Twin blooming lotus shockwave rings
                    val ringR1 = 14.dp.toPx() + 195.dp.toPx() * easedA
                    val ringR2 = 8.dp.toPx() + 142.dp.toPx() * easedA
                    drawCircle(color = electricGold.copy(alpha = ascAlpha * 0.88f), radius = ringR1, center = target, style = Stroke(width = 2.4.dp.toPx() * (1f - ascT * 0.48f)))
                    drawCircle(color = accentFlare.copy(alpha = ascAlpha * 0.82f), radius = ringR2, center = target, style = Stroke(width = 1.8.dp.toPx() * (1f - ascT * 0.48f)))

                    // Swirling celestial feathers & ascending star motes
                    for (f in 0 until 22) {
                        val fAng = (f * (360.0 / 22.0) + ascT * 110.0 + fxToken * 17.0) * PI / 180.0
                        val fDist = 18.dp.toPx() + (if (f % 2 == 0) 170.dp.toPx() else 112.dp.toPx()) * easedA
                        val fx = target.x + cos(fAng).toFloat() * fDist
                        val fy = target.y + sin(fAng).toFloat() * fDist * 0.85f - ascT * (48.dp.toPx() + (f % 3) * 14.dp.toPx())
                        val fCol = when (f % 3) {
                            0 -> electricPrimary
                            1 -> accentFlare
                            else -> electricGold
                        }
                        drawCelestialFeather(
                            center = Offset(fx, fy),
                            length = (12.dp.toPx() + (f % 3) * 2.8.dp.toPx()) * (1f - ascT * 0.25f),
                            rotationDeg = (fAng * 180.0 / PI).toFloat() - ascT * 140f,
                            primaryColor = fCol,
                            secondaryColor = paleCore,
                            alpha = ascAlpha * 0.90f
                        )
                    }
                    for (i in 0 until 38) {
                        val ang = (i * (360.0 / 38.0) + fxToken * 23.0) * PI / 180.0
                        val dist = 12.dp.toPx() + (if (i % 2 == 0) 186.dp.toPx() else 126.dp.toPx()) * easedA
                        val sx = target.x + cos(ang).toFloat() * dist + sin(ascT * 8f + i) * 5.dp.toPx()
                        val sy = target.y + sin(ang).toFloat() * dist - ascT * (42.dp.toPx() + (i % 4) * 12.dp.toPx())
                        val col = when (i % 3) {
                            0 -> electricPrimary
                            1 -> electricGold
                            else -> accentFlare
                        }
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = (if (i % 3 == 0) 4.6.dp.toPx() else 3.0.dp.toPx()) * (1f - ascT * 0.42f),
                            rotationDeg = -ascT * 190f + i * 28f,
                            color = col,
                            alpha = ascAlpha
                        )
                    }
                }
            }
        } else {
            val flashFlicker = if (isAppear) {
                val f1 = exp(-p * 6.8f)
                val f2 = if (p > 0.13f) exp(-(p - 0.13f) * 8.0f) * 0.88f else 0f
                (f1 + f2).coerceIn(0f, 1f)
            } else {
                (exp(-((p - 0.28f).coerceAtLeast(0f)) * 7.0f) * sin(p * PI).toFloat()).coerceIn(0f, 1f)
            }

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = flashFlicker * 0.34f),
                        electricPrimary.copy(alpha = flashFlicker * 0.28f),
                        electricGold.copy(alpha = flashFlicker * 0.20f),
                        Color.Transparent
                    ),
                    center = target,
                    radius = maxOf(size.width, size.height) * 0.76f
                ),
                radius = maxOf(size.width, size.height) * 0.76f,
                center = target
            )

            if (isAppear) {
                val skyOrigins = listOf(
                    Offset(cx - size.width * 0.27f, -14f),
                    Offset(cx + size.width * 0.03f, -18f),
                    Offset(cx + size.width * 0.29f, -12f)
                )
                val strikeReach = (p / 0.24f).coerceIn(0f, 1f)
                val strikeAlpha = ((1f - (p - 0.12f).coerceAtLeast(0f) / 0.64f)).coerceIn(0f, 1f)
                skyOrigins.forEachIndexed { idx, skyStart ->
                    val isPrimary = idx != 1
                    val curEnd = Offset(
                        skyStart.x + (target.x - skyStart.x) * strikeReach,
                        skyStart.y + (target.y - skyStart.y) * strikeReach
                    )
                    drawBranchedSkyBolt(
                        start = skyStart,
                        end = curEnd,
                        boltColor = if (isPrimary) electricPrimary else electricGold,
                        coreColor = if (isPrimary) Color.White else paleCore,
                        strokePx = if (idx == 1) 2.7.dp.toPx() else 1.9.dp.toPx(),
                        jitterAmpPx = 22.dp.toPx(),
                        alpha = strikeAlpha,
                        seed = tick * 19 + idx * 107,
                        spawnForks = true
                    )
                }

                val easedP = 1f - (1f - p) * (1f - p)
                val portalR = 28.dp.toPx() + 168.dp.toPx() * easedP
                val portalAlpha = sin(p * PI).toFloat() * 0.96f
                val spinBase = p * 310f

                // 3D Perspective Magic Summon Ring beneath Trackpad
                val ovalRx = portalR * 1.15f
                val ovalRy = portalR * 0.42f
                drawOval(
                    color = electricPrimary.copy(alpha = portalAlpha * 0.62f),
                    topLeft = Offset(cx - ovalRx, cy - ovalRy),
                    size = Size(ovalRx * 2f, ovalRy * 2f),
                    style = Stroke(width = 2.0.dp.toPx())
                )
                drawOval(
                    color = electricGold.copy(alpha = portalAlpha * 0.56f),
                    topLeft = Offset(cx - ovalRx * 0.78f, cy - ovalRy * 0.78f),
                    size = Size(ovalRx * 1.56f, ovalRy * 1.56f),
                    style = Stroke(width = 1.4.dp.toPx())
                )

                // Twin Counter-Rotating Celestial Rune Portal Circles
                drawRuneCircle(
                    center = target,
                    radius = portalR * 0.92f,
                    rotationDeg = spinBase * 0.48f,
                    primaryColor = electricPrimary,
                    secondaryColor = electricGold,
                    alpha = portalAlpha * 0.80f,
                    strokePx = 1.65.dp.toPx()
                )
                drawRuneCircle(
                    center = target,
                    radius = portalR * 0.60f,
                    rotationDeg = -spinBase * 0.68f,
                    primaryColor = electricGold,
                    secondaryColor = accentFlare,
                    alpha = portalAlpha * 0.72f,
                    strokePx = 1.25.dp.toPx()
                )

                for (k in 0 until 6) {
                    val isPrimary = k % 2 == 0
                    drawJaggedLightningArc(
                        center = target,
                        radius = portalR * (0.74f + (k % 2) * 0.22f),
                        startAngleDeg = spinBase * (if (isPrimary) 1f else -1f) + k * 60f,
                        sweepAngleDeg = 68f,
                        segments = 7,
                        jitterAmpPx = 6.2.dp.toPx() * fadeOut,
                        boltColor = if (isPrimary) electricPrimary else if (cursorForm >= 2 && k == 5) accentFlare else electricGold,
                        coreColor = if (isPrimary) Color.White else paleCore,
                        strokePx = 1.75.dp.toPx(),
                        alpha = portalAlpha,
                        seed = tick * 13 + k * 67,
                        addBranch = k < 3
                    )
                }

                if (p > 0.14f) {
                    val sp = ((p - 0.14f) / 0.86f).coerceIn(0f, 1f)
                    val easedSp = 1f - (1f - sp) * (1f - sp)
                    val sparkAlpha = (1f - sp) * 0.96f
                    for (i in 0 until 28) {
                        val ang = (i * (360.0 / 28.0) + fxToken * 17.0) * PI / 180.0
                        val dist = (26.dp.toPx() + (if (i % 2 == 0) 195.dp.toPx() else 132.dp.toPx()) * easedSp)
                        val sx = target.x + cos(ang).toFloat() * dist
                        val sy = target.y + sin(ang).toFloat() * dist
                        val r = (if (i % 2 == 0) 4.4.dp.toPx() else 3.0.dp.toPx()) * (1f - sp * 0.50f)
                        val col = when (i % 3) {
                            0 -> electricPrimary
                            1 -> electricGold
                            else -> accentFlare
                        }
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = r,
                            rotationDeg = sp * 165f + i * 23f,
                            color = col,
                            alpha = sparkAlpha
                        )
                    }
                }
            } else {
                val implodeP = (p / 0.45f).coerceIn(0f, 1f)
                if (p < 0.52f) {
                    val implodeR = (145.dp.toPx() * (1f - implodeP * 0.86f)).coerceAtLeast(8.dp.toPx())
                    val implodeAlpha = (1f - (p / 0.52f)).coerceIn(0f, 1f)
                    drawRuneCircle(
                        center = target,
                        radius = implodeR * 0.92f,
                        rotationDeg = -p * 320f,
                        primaryColor = electricPrimary,
                        secondaryColor = electricGold,
                        alpha = implodeAlpha * 0.78f,
                        strokePx = 1.45.dp.toPx()
                    )
                    for (k in 0 until 4) {
                        val isPrimary = k % 2 == 0
                        drawJaggedLightningArc(
                            center = target,
                            radius = implodeR,
                            startAngleDeg = -p * 440f + k * 90f,
                            sweepAngleDeg = 72f,
                            segments = 6,
                            jitterAmpPx = 4.8.dp.toPx(),
                            boltColor = if (isPrimary) electricPrimary else electricGold,
                            coreColor = if (isPrimary) Color.White else paleCore,
                            strokePx = 1.65.dp.toPx(),
                            alpha = implodeAlpha,
                            seed = tick * 17 + k * 59,
                            addBranch = false
                        )
                    }
                }

                if (p > 0.26f) {
                    val burstP = ((p - 0.26f) / 0.74f).coerceIn(0f, 1f)
                    val easedB = 1f - (1f - burstP) * (1f - burstP)
                    val burstAlpha = (1f - burstP) * 0.95f

                    drawCircle(
                        color = electricGold.copy(alpha = burstAlpha * 0.80f),
                        radius = 12.dp.toPx() + 150.dp.toPx() * easedB,
                        center = target,
                        style = Stroke(width = (2.6f * (1f - burstP * 0.6f)).dp.toPx())
                    )
                    drawCircle(
                        color = electricPrimary.copy(alpha = burstAlpha * 0.70f),
                        radius = 8.dp.toPx() + 205.dp.toPx() * easedB,
                        center = target,
                        style = Stroke(width = (2.1f * (1f - burstP * 0.6f)).dp.toPx())
                    )

                    for (i in 0 until 24) {
                        val ang = (i * 15.0 + fxToken * 23.0) * PI / 180.0
                        val dist = 10.dp.toPx() + (if (i % 2 == 0) 168.dp.toPx() else 115.dp.toPx()) * easedB
                        val sx = target.x + cos(ang).toFloat() * dist
                        val sy = target.y + sin(ang).toFloat() * dist - burstP * 18.dp.toPx()
                        val r = (if (i % 3 == 0) 4.0.dp.toPx() else 2.6.dp.toPx()) * (1f - burstP * 0.48f)
                        val col = if (i % 2 == 0) electricPrimary else electricGold
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = r,
                            rotationDeg = -burstP * 140f + i * 30f,
                            color = col,
                            alpha = burstAlpha
                        )
                    }
                }
            }
        }
    }
}

/**
 * Distinct screen-wide VIP lightning FX dedicated to the PC Cursor:
 * - Appear: Twin-helix downward thunderbolt pillar striking directly onto the cursor + dual 3D rune halos & 4-point star shards.
 * - Disappear: High-velocity upward lightning spear with luminous spearhead cone + lingering twinkling starlight motes.
 */
@Composable
private fun CursorScreenLightningOverlay(
    progress: Float,
    isAppear: Boolean,
    fxToken: Int,
    cursorPosPx: Offset,
    cursorForm: Int = 1
) {
    val formPal = paletteForCursorForm(cursorForm)
    val electricPrimary = formPal.primary
    val electricGold = formPal.gold
    val accentSpark = formPal.accent
    val paleCore = formPal.paleCore

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val tick = (p * 24f).toInt() + fxToken * 53
        val cx = cursorPosPx.x.coerceIn(20f, size.width - 20f)
        val cy = cursorPosPx.y.coerceIn(20f, size.height - 20f)
        val anchor = Offset(cx, cy)

        if (cursorForm == 3) {
            // BESPOKE FORM III SUPREME CURSOR APPEAR / DISAPPEAR: Cosmic Eclipse Valkyrie Descent & Empress Feather Ascension
            if (isAppear) {
                val impactT = ((p - 0.14f).coerceAtLeast(0f) / 0.86f).coerceIn(0f, 1f)
                val skyFlash = (exp(-p * 4.8f) + if (p > 0.14f) exp(-(p - 0.14f) * 5.8f) * 0.94f else 0f).coerceIn(0f, 1f)

                drawRect(
                    brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color.Transparent,
                            electricPrimary.copy(alpha = skyFlash * 0.28f),
                            accentSpark.copy(alpha = skyFlash * 0.24f),
                            Color.White.copy(alpha = skyFlash * 0.30f),
                            electricGold.copy(alpha = skyFlash * 0.22f),
                            Color.Transparent
                        ),
                        startX = cx - 155.dp.toPx(),
                        endX = cx + 155.dp.toPx()
                    ),
                    topLeft = Offset((cx - 155.dp.toPx()).coerceAtLeast(0f), 0f),
                    size = Size(310.dp.toPx(), cy + 120.dp.toPx())
                )

                val beamReach = (p / 0.20f).coerceIn(0f, 1f)
                val beamAlpha = (1f - ((p - 0.18f).coerceAtLeast(0f) / 0.62f)).coerceIn(0f, 1f)
                val topOrigin = Offset(cx, -24f)
                val curTip = Offset(cx, topOrigin.y + (cy - topOrigin.y) * beamReach)

                // Top Cosmic Eclipse Rift opening directly over Cursor target
                val riftEnv = sin((p / 0.78f).coerceIn(0f, 1f) * PI).toFloat()
                if (riftEnv > 0.02f) {
                    val rRx = 38.dp.toPx() * (0.5f + 0.5f * riftEnv)
                    val rRy = 12.dp.toPx() * (0.5f + 0.5f * riftEnv)
                    val riftCenter = Offset(cx, 16.dp.toPx())
                    drawOval(
                        color = Color(0xFF0B0324).copy(alpha = riftEnv * 0.86f),
                        topLeft = Offset(riftCenter.x - rRx, riftCenter.y - rRy),
                        size = Size(rRx * 2f, rRy * 2f)
                    )
                    drawOval(
                        color = electricGold.copy(alpha = riftEnv * 0.90f),
                        topLeft = Offset(riftCenter.x - rRx, riftCenter.y - rRy),
                        size = Size(rRx * 2f, rRy * 2f),
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                }

                // Supreme Triple-Helix Valkyrie Energy Beam + Twin Flanking Lances
                drawLightningEnergyBeam(
                    start = topOrigin,
                    end = curTip,
                    beamColor = electricPrimary,
                    secondaryColor = electricGold,
                    beamWidthPx = 6.4.dp.toPx(),
                    phase = p * 4.5f,
                    alpha = beamAlpha,
                    seed = tick * 23 + 7,
                    drawMachRings = true
                )
                listOf(-1f to (cx - 48.dp.toPx()), 1f to (cx + 48.dp.toPx())).forEachIndexed { idx, (_, sx) ->
                    val flankTip = Offset(sx + (cx - sx) * beamReach, topOrigin.y + (cy - topOrigin.y) * beamReach)
                    drawLightningEnergyBeam(
                        start = Offset(sx, -16f),
                        end = flankTip,
                        beamColor = if (idx == 0) accentSpark else electricGold,
                        secondaryColor = paleCore,
                        beamWidthPx = 2.6.dp.toPx(),
                        phase = p * 3.8f + idx * 0.4f,
                        alpha = beamAlpha * 0.78f,
                        seed = tick * 19 + idx * 47,
                        drawMachRings = false
                    )
                }
                listOf(-1f to accentSpark, 1f to electricGold, 0.55f to electricPrimary).forEach { (sideSign, col) ->
                    val helix = Path().apply {
                        moveTo(cx + sideSign * 26.dp.toPx(), -18f)
                        cubicTo(
                            cx - sideSign * 30.dp.toPx(), curTip.y * 0.35f,
                            cx + sideSign * 30.dp.toPx(), curTip.y * 0.70f,
                            cx, curTip.y
                        )
                    }
                    drawPath(helix, color = col.copy(alpha = beamAlpha * 0.78f), style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round))
                }

                if (p >= 0.14f) {
                    val easedImpact = 1f - (1f - impactT) * (1f - impactT)
                    val impactAlpha = (1f - impactT).coerceIn(0f, 1f)

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = impactAlpha * 0.92f),
                                electricGold.copy(alpha = impactAlpha * 0.60f),
                                accentSpark.copy(alpha = impactAlpha * 0.42f),
                                electricPrimary.copy(alpha = impactAlpha * 0.32f),
                                Color.Transparent
                            ),
                            center = anchor,
                            radius = 104.dp.toPx()
                        ),
                        radius = 104.dp.toPx(),
                        center = anchor
                    )

                    // Blooming 12-Petal Empress Lotus Crest at impact
                    val lotusR = 24.dp.toPx() + 88.dp.toPx() * easedImpact
                    for (pet in 0 until 12) {
                        val petAng = (pet * 30.0 + impactT * 96.0) * PI / 180.0
                        val isMajor = pet % 2 == 0
                        val lenF = if (isMajor) 1.18f else 0.86f
                        val pTip = Offset(cx + cos(petAng).toFloat() * lotusR * lenF, cy + sin(petAng).toFloat() * lotusR * lenF * 0.72f)
                        val cR = lotusR * (if (isMajor) 0.66f else 0.48f)
                        val pPath = Path().apply {
                            moveTo(cx, cy)
                            quadraticTo(cx + cos(petAng - 0.22).toFloat() * cR, cy + sin(petAng - 0.22).toFloat() * cR * 0.7f, pTip.x, pTip.y)
                            quadraticTo(cx + cos(petAng + 0.22).toFloat() * cR, cy + sin(petAng + 0.22).toFloat() * cR * 0.7f, cx, cy)
                            close()
                        }
                        val petCol = when (pet % 3) {
                            0 -> electricPrimary
                            1 -> accentSpark
                            else -> electricGold
                        }
                        drawPath(pPath, color = petCol.copy(alpha = impactAlpha * 0.22f))
                        drawPath(pPath, color = electricGold.copy(alpha = impactAlpha * 0.66f), style = Stroke(width = 1.1.dp.toPx()))
                    }

                    drawGoddessLotusCrest(
                        center = anchor,
                        radius = lotusR * 0.94f,
                        rotationDeg = impactT * 215f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentSpark,
                        goldColor = electricGold,
                        alpha = impactAlpha * 0.94f,
                        strokePx = 1.65.dp.toPx()
                    )

                    val rx1 = 18.dp.toPx() + 188.dp.toPx() * easedImpact
                    val ry1 = rx1 * 0.34f
                    drawOval(
                        color = electricPrimary.copy(alpha = impactAlpha * 0.94f),
                        topLeft = Offset(cx - rx1, cy - ry1),
                        size = Size(rx1 * 2f, ry1 * 2f),
                        style = Stroke(width = (3.2f * (1f - impactT * 0.58f)).dp.toPx())
                    )
                    val rx2 = 12.dp.toPx() + 132.dp.toPx() * easedImpact
                    val ry2 = rx2 * 0.34f
                    drawOval(
                        color = accentSpark.copy(alpha = impactAlpha * 0.92f),
                        topLeft = Offset(cx - rx2, cy - ry2),
                        size = Size(rx2 * 2f, ry2 * 2f),
                        style = Stroke(width = (2.3f * (1f - impactT * 0.5f)).dp.toPx())
                    )
                    val rx3 = 8.dp.toPx() + 86.dp.toPx() * easedImpact
                    val ry3 = rx3 * 0.34f
                    drawOval(
                        color = electricGold.copy(alpha = impactAlpha * 0.86f),
                        topLeft = Offset(cx - rx3, cy - ry3),
                        size = Size(rx3 * 2f, ry3 * 2f),
                        style = Stroke(width = (1.6f * (1f - impactT * 0.5f)).dp.toPx())
                    )

                    // Scattering Iridescent Feathers + 4-Point Constellation Stars
                    for (f in 0 until 14) {
                        val fAng = (f * (360.0 / 14.0) + fxToken * 21.0 + impactT * 38.0) * PI / 180.0
                        val fDist = 18.dp.toPx() + (if (f % 2 == 0) 136.dp.toPx() else 90.dp.toPx()) * easedImpact
                        val fx = cx + cos(fAng).toFloat() * fDist
                        val fy = cy + sin(fAng).toFloat() * fDist * 0.72f - impactT * 12.dp.toPx()
                        val fCol = when (f % 3) {
                            0 -> electricPrimary
                            1 -> accentSpark
                            else -> electricGold
                        }
                        drawCelestialFeather(
                            center = Offset(fx, fy),
                            length = (11.5.dp.toPx() + (f % 3) * 2.5.dp.toPx()) * (1f - impactT * 0.22f),
                            rotationDeg = (fAng * 180.0 / PI).toFloat() + impactT * 110f,
                            primaryColor = fCol,
                            secondaryColor = paleCore,
                            alpha = impactAlpha * 0.92f
                        )
                    }
                    for (i in 0 until 26) {
                        val spreadAng = (i * (360.0 / 26.0) + fxToken * 17.0) * PI / 180.0
                        val launchDist = 16.dp.toPx() + (if (i % 2 == 0) 148.dp.toPx() else 98.dp.toPx()) * easedImpact
                        val sx = cx + cos(spreadAng).toFloat() * launchDist
                        val sy = cy + sin(spreadAng).toFloat() * launchDist * 0.72f
                        val col = when (i % 3) {
                            0 -> electricPrimary
                            1 -> electricGold
                            else -> accentSpark
                        }
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = (if (i % 3 == 0) 4.6.dp.toPx() else 2.9.dp.toPx()) * (1f - impactT * 0.42f),
                            rotationDeg = impactT * 245f + i * 24f,
                            color = col,
                            alpha = impactAlpha * 0.98f
                        )
                    }
                }
            } else {
                // Form III Supreme Cursor Disappear: Empress Ascension Beam + Cosmic Rift + Swirling Feathers
                val igniteAlpha = exp(-p * 4.6f).coerceIn(0f, 1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = igniteAlpha * 0.90f),
                            electricGold.copy(alpha = igniteAlpha * 0.60f),
                            accentSpark.copy(alpha = igniteAlpha * 0.42f),
                            electricPrimary.copy(alpha = igniteAlpha * 0.30f),
                            Color.Transparent
                        ),
                        center = anchor,
                        radius = 84.dp.toPx()
                    ),
                    radius = 84.dp.toPx(),
                    center = anchor
                )

                if (p < 0.62f) {
                    val ringT = (p / 0.62f).coerceIn(0f, 1f)
                    val easedR = 1f - (1f - ringT) * (1f - ringT)
                    drawGoddessLotusCrest(
                        center = anchor,
                        radius = 12.dp.toPx() + 50.dp.toPx() * easedR,
                        rotationDeg = -ringT * 270f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentSpark,
                        goldColor = electricGold,
                        alpha = (1f - ringT) * 0.94f,
                        strokePx = 1.5.dp.toPx()
                    )
                }

                if (p < 0.70f) {
                    val launchP = (p / 0.70f).coerceIn(0f, 1f)
                    val headReach = (launchP / 0.34f).coerceIn(0f, 1f)
                    val tailLift = ((launchP - 0.16f) / 0.84f).coerceIn(0f, 1f)
                    val easedHead = 1f - (1f - headReach) * (1f - headReach)
                    val easedTail = tailLift * tailLift
                    val headY = cy + (-32f - cy) * easedHead
                    val tailY = cy + (-32f - cy) * easedTail
                    val beamAlpha = (1f - launchP * launchP).coerceIn(0f, 1f)

                    // Exit Cosmic Eclipse Rift at top
                    drawOval(
                        color = electricGold.copy(alpha = beamAlpha * 0.82f),
                        topLeft = Offset(cx - 34.dp.toPx(), 4.dp.toPx()),
                        size = Size(68.dp.toPx(), 16.dp.toPx()),
                        style = Stroke(width = 1.6.dp.toPx())
                    )

                    if (tailY > headY + 6f) {
                        val skyTarget = Offset(cx, headY)
                        drawLightningEnergyBeam(
                            start = Offset(cx, tailY),
                            end = skyTarget,
                            beamColor = electricPrimary,
                            secondaryColor = accentSpark,
                            beamWidthPx = (5.6f * (1f - launchP * 0.42f)).dp.toPx(),
                            phase = p * 4.6f,
                            alpha = beamAlpha,
                            seed = tick * 31 + 17,
                            drawMachRings = true
                        )
                        if (headY > -14f) {
                            drawFourPointStar(
                                center = skyTarget,
                                radius = 16.dp.toPx() * (1f - launchP * 0.38f),
                                rotationDeg = p * 325f,
                                color = electricGold,
                                alpha = beamAlpha * 0.98f
                            )
                            drawCircle(color = Color.White.copy(alpha = beamAlpha), radius = 4.4.dp.toPx(), center = skyTarget)
                        }
                    }
                }

                if (p > 0.04f) {
                    val dustT = ((p - 0.04f) / 0.96f).coerceIn(0f, 1f)
                    val dustEnv = ((dustT / 0.12f).coerceIn(0f, 1f)) * (1f - dustT * dustT)
                    for (f in 0 until 18) {
                        val fAng = (f * 20.0 + dustT * 145.0 + fxToken * 19.0) * PI / 180.0
                        val fDist = (10.dp.toPx() + (f % 5) * 11.dp.toPx()) * (0.35f + 0.75f * dustT)
                        val fx = cx + cos(fAng).toFloat() * fDist
                        val fy = cy - dustT * (38.dp.toPx() + (f % 4) * 18.dp.toPx()) + sin(fAng).toFloat() * (fDist * 0.42f)
                        val fCol = when (f % 3) {
                            0 -> electricPrimary
                            1 -> accentSpark
                            else -> electricGold
                        }
                        drawCelestialFeather(
                            center = Offset(fx, fy),
                            length = (10.5.dp.toPx() + (f % 3) * 2.dp.toPx()) * (1f - dustT * 0.25f),
                            rotationDeg = (fAng * 180.0 / PI).toFloat() - dustT * 130f,
                            primaryColor = fCol,
                            secondaryColor = paleCore,
                            alpha = dustEnv * 0.92f
                        )
                    }
                    for (d in 0 until 44) {
                        val seed = fxToken * 97 + d * 43
                        val baseAngle = (lightningJitter(seed) * PI).toFloat()
                        val radialSpread = (6.dp.toPx() + ((d % 8) / 7f) * 48.dp.toPx()) * (0.4f + 0.6f * dustT)
                        val heightOffset = ((d % 6) / 5f) * 120.dp.toPx()
                        val swayX = sin(dustT * 7.2f + d * 1.15f) * 7.5.dp.toPx()
                        val floatUp = dustT * (28.dp.toPx() + (d % 4) * 12.dp.toPx())

                        val dx = cx + cos(baseAngle) * radialSpread + swayX
                        val dy = cy - heightOffset * (0.22f + 0.78f * dustT) - floatUp + sin(baseAngle) * (radialSpread * 0.42f)

                        val twinkle = 0.48f + 0.52f * sin(dustT * 14f + d * 2.1f).let { it * it }
                        val alpha = (dustEnv * twinkle).coerceIn(0f, 1f)
                        if (alpha > 0.02f) {
                            val moteRadius = (1.5f + (d % 3) * 0.85f).dp.toPx() * (1f - dustT * 0.28f)
                            val moteColor = when (d % 4) {
                                0 -> electricPrimary
                                1 -> electricGold
                                2 -> accentSpark
                                else -> paleCore
                            }
                            if (d % 2 == 0) {
                                drawFourPointStar(
                                    center = Offset(dx, dy),
                                    radius = moteRadius * 1.48f,
                                    rotationDeg = dustT * 170f + d * 27f,
                                    color = moteColor,
                                    alpha = alpha * 0.95f
                                )
                            } else {
                                drawCircle(color = moteColor.copy(alpha = alpha * 0.50f), radius = moteRadius * 2.5f, center = Offset(dx, dy))
                                drawCircle(color = Color.White.copy(alpha = alpha * 0.94f), radius = moteRadius, center = Offset(dx, dy))
                            }
                        }
                    }
                }
            }
        } else if (isAppear) {
            val impactT = ((p - 0.14f).coerceAtLeast(0f) / 0.86f).coerceIn(0f, 1f)
            val skyFlash = (exp(-p * 6.2f) + if (p > 0.14f) exp(-(p - 0.14f) * 8.0f) * 0.94f else 0f).coerceIn(0f, 1f)

            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(
                        Color.Transparent,
                        electricPrimary.copy(alpha = skyFlash * 0.22f),
                        Color.White.copy(alpha = skyFlash * 0.26f),
                        electricGold.copy(alpha = skyFlash * 0.18f),
                        Color.Transparent
                    ),
                    startX = cx - 125.dp.toPx(),
                    endX = cx + 125.dp.toPx()
                ),
                topLeft = Offset((cx - 125.dp.toPx()).coerceAtLeast(0f), 0f),
                size = Size(250.dp.toPx(), cy + 92.dp.toPx())
            )

            val strikeReach = (p / 0.21f).coerceIn(0f, 1f)
            val strikeAlpha = ((1f - (p - 0.16f).coerceAtLeast(0f) / 0.56f)).coerceIn(0f, 1f)
            val boltTop = Offset(cx + lightningJitter(fxToken * 17) * 18.dp.toPx(), -22f)
            val boltCurrentTip = Offset(
                boltTop.x + (cx - boltTop.x) * strikeReach,
                boltTop.y + (cy - boltTop.y) * strikeReach
            )

            // Primary heavy sky bolt + counter-twisting gold & crimson helix bolts
            drawBranchedSkyBolt(
                start = boltTop,
                end = boltCurrentTip,
                boltColor = electricPrimary,
                coreColor = Color.White,
                strokePx = 3.6.dp.toPx(),
                jitterAmpPx = 20.dp.toPx(),
                alpha = strikeAlpha,
                seed = tick * 23 + 11,
                spawnForks = true
            )
            drawBranchedSkyBolt(
                start = Offset(boltTop.x + 15.dp.toPx(), -18f),
                end = boltCurrentTip,
                boltColor = electricGold,
                coreColor = paleCore,
                strokePx = 2.1.dp.toPx(),
                jitterAmpPx = 27.dp.toPx(),
                alpha = strikeAlpha * 0.94f,
                seed = tick * 31 + 97,
                spawnForks = true
            )
            drawBranchedSkyBolt(
                start = Offset(boltTop.x - 16.dp.toPx(), -18f),
                end = boltCurrentTip,
                boltColor = accentSpark,
                coreColor = Color.White,
                strokePx = 1.6.dp.toPx(),
                jitterAmpPx = 24.dp.toPx(),
                alpha = strikeAlpha * 0.85f,
                seed = tick * 41 + 53,
                spawnForks = false
            )

            if (p >= 0.14f) {
                val easedImpact = 1f - (1f - impactT) * (1f - impactT)
                val impactAlpha = (1f - impactT).coerceIn(0f, 1f)

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color.White.copy(alpha = impactAlpha * 0.85f),
                            electricGold.copy(alpha = impactAlpha * 0.52f),
                            electricPrimary.copy(alpha = impactAlpha * 0.32f),
                            Color.Transparent
                        ),
                        center = anchor,
                        radius = 84.dp.toPx()
                    ),
                    radius = 84.dp.toPx(),
                    center = anchor
                )

                // Counter-rotating celestial impact rune crests
                drawRuneCircle(
                    center = anchor,
                    radius = (18.dp.toPx() + 74.dp.toPx() * easedImpact),
                    rotationDeg = impactT * 195f,
                    primaryColor = electricPrimary,
                    secondaryColor = electricGold,
                    alpha = impactAlpha * 0.84f,
                    strokePx = 1.5.dp.toPx()
                )
                drawRuneCircle(
                    center = anchor,
                    radius = (12.dp.toPx() + 48.dp.toPx() * easedImpact),
                    rotationDeg = -impactT * 240f,
                    primaryColor = electricGold,
                    secondaryColor = accentSpark,
                    alpha = impactAlpha * 0.70f,
                    strokePx = 1.15.dp.toPx()
                )

                // Twin 3D Elliptical Impact Rings
                val rx1 = 14.dp.toPx() + 164.dp.toPx() * easedImpact
                val ry1 = rx1 * 0.34f
                drawOval(
                    color = electricPrimary.copy(alpha = impactAlpha * 0.92f),
                    topLeft = Offset(cx - rx1, cy - ry1),
                    size = Size(rx1 * 2f, ry1 * 2f),
                    style = Stroke(width = (3.2f * (1f - impactT * 0.6f)).dp.toPx())
                )
                val rx2 = 8.dp.toPx() + 114.dp.toPx() * easedImpact
                val ry2 = rx2 * 0.34f
                drawOval(
                    color = electricGold.copy(alpha = impactAlpha * 0.94f),
                    topLeft = Offset(cx - rx2, cy - ry2),
                    size = Size(rx2 * 2f, ry2 * 2f),
                    style = Stroke(width = (2.4f * (1f - impactT * 0.5f)).dp.toPx())
                )

                for (i in 0 until 18) {
                    val spreadAng = (-168.0 + i * (156.0 / 17.0)) * PI / 180.0
                    val launchDist = 16.dp.toPx() + (if (i % 2 == 0) 130.dp.toPx() else 86.dp.toPx()) * easedImpact
                    val sx = cx + cos(spreadAng).toFloat() * launchDist
                    val sy = cy + sin(spreadAng).toFloat() * launchDist + (impactT * impactT * 26.dp.toPx())
                    val col = when (i % 3) {
                        0 -> electricPrimary
                        1 -> electricGold
                        else -> accentSpark
                    }
                    val r = (if (i % 3 == 0) 4.0.dp.toPx() else 2.7.dp.toPx()) * (1f - impactT * 0.52f)
                    drawFourPointStar(
                        center = Offset(sx, sy),
                        radius = r,
                        rotationDeg = impactT * 210f + i * 24f,
                        color = col,
                        alpha = impactAlpha * 0.96f
                    )
                }
            }
        } else {
            val igniteAlpha = exp(-p * 5.8f).coerceIn(0f, 1f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = igniteAlpha * 0.78f),
                        electricGold.copy(alpha = igniteAlpha * 0.52f),
                        electricPrimary.copy(alpha = igniteAlpha * 0.32f),
                        Color.Transparent
                    ),
                    center = anchor,
                    radius = 66.dp.toPx()
                ),
                radius = 66.dp.toPx(),
                center = anchor
            )

            if (p < 0.58f) {
                val ringT = (p / 0.58f).coerceIn(0f, 1f)
                val rx = 6.dp.toPx() + 78.dp.toPx() * (1f - (1f - ringT) * (1f - ringT))
                val ry = rx * 0.36f
                drawOval(
                    color = electricGold.copy(alpha = (1f - ringT) * 0.88f),
                    topLeft = Offset(cx - rx, cy - ry),
                    size = Size(rx * 2f, ry * 2f),
                    style = Stroke(width = 2.1.dp.toPx())
                )
                drawRuneCircle(
                    center = anchor,
                    radius = 10.dp.toPx() + 34.dp.toPx() * ringT,
                    rotationDeg = -ringT * 240f,
                    primaryColor = electricPrimary,
                    secondaryColor = accentSpark,
                    alpha = (1f - ringT) * 0.78f,
                    strokePx = 1.2.dp.toPx()
                )
            }

            if (p < 0.64f) {
                val launchP = (p / 0.64f).coerceIn(0f, 1f)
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

                    drawLine(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = boltAlpha * 0.42f),
                                electricPrimary.copy(alpha = boltAlpha * 0.30f),
                                electricGold.copy(alpha = boltAlpha * 0.22f),
                                Color.Transparent
                            ),
                            startY = headY.coerceAtLeast(0f),
                            endY = cy
                        ),
                        start = Offset(cx, headY.coerceAtLeast(0f)),
                        end = Offset(cx, cy),
                        strokeWidth = 16.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    drawBranchedSkyBolt(
                        start = tailOrigin,
                        end = skyTarget,
                        boltColor = electricGold,
                        coreColor = paleCore,
                        strokePx = 3.0.dp.toPx(),
                        jitterAmpPx = 15.dp.toPx(),
                        alpha = boltAlpha,
                        seed = tick * 29 + 3,
                        spawnForks = true
                    )
                    drawBranchedSkyBolt(
                        start = Offset(tailOrigin.x + 5.dp.toPx(), tailOrigin.y),
                        end = Offset(skyTarget.x - 5.dp.toPx(), skyTarget.y),
                        boltColor = electricPrimary,
                        coreColor = Color.White,
                        strokePx = 2.2.dp.toPx(),
                        jitterAmpPx = 19.dp.toPx(),
                        alpha = boltAlpha * 0.94f,
                        seed = tick * 37 + 71,
                        spawnForks = true
                    )

                    if (headY > -12f) {
                        // Aerodynamic luminous spearhead cone shooting straight upward
                        val spearCone = Path().apply {
                            moveTo(skyTarget.x, skyTarget.y - 14.dp.toPx())
                            lineTo(skyTarget.x - 8.dp.toPx(), skyTarget.y + 8.dp.toPx())
                            lineTo(skyTarget.x, skyTarget.y + 2.dp.toPx())
                            lineTo(skyTarget.x + 8.dp.toPx(), skyTarget.y + 8.dp.toPx())
                            close()
                        }
                        drawPath(spearCone, color = electricPrimary.copy(alpha = boltAlpha * 0.65f))
                        drawCircle(
                            color = electricPrimary.copy(alpha = boltAlpha * 0.45f),
                            radius = 18.dp.toPx(),
                            center = skyTarget
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = boltAlpha * 0.98f),
                            radius = 5.5.dp.toPx(),
                            center = skyTarget
                        )
                    }
                }
            }

            if (p > 0.06f) {
                val dustT = ((p - 0.06f) / 0.94f).coerceIn(0f, 1f)
                val dustEnvelope = ((dustT / 0.12f).coerceIn(0f, 1f)) * (1f - dustT * dustT)
                for (d in 0 until 38) {
                    val seed = fxToken * 97 + d * 41
                    val baseAngle = (lightningJitter(seed) * PI).toFloat()
                    val radialSpread = (4.dp.toPx() + ((d % 7) / 6f) * 38.dp.toPx()) * (0.4f + 0.6f * dustT)
                    val heightOffset = ((d % 5) / 4f) * 90.dp.toPx()
                    val swayX = sin(dustT * 7.5f + d * 1.1f) * 5.5.dp.toPx()
                    val floatUp = dustT * (20.dp.toPx() + (d % 4) * 10.dp.toPx())

                    val dx = cx + cos(baseAngle) * radialSpread + swayX
                    val dy = cy - heightOffset * (0.25f + 0.75f * dustT) - floatUp + sin(baseAngle) * (radialSpread * 0.45f)

                    val twinkle = 0.45f + 0.55f * sin(dustT * 15f + d * 2.3f).let { it * it }
                    val alpha = (dustEnvelope * twinkle).coerceIn(0f, 1f)
                    if (alpha > 0.02f) {
                        val moteRadius = (1.2f + (d % 3) * 0.8f).dp.toPx() * (1f - dustT * 0.35f)
                        val moteColor = when (d % 4) {
                            0 -> electricPrimary
                            1 -> electricGold
                            2 -> accentSpark
                            else -> paleCore
                        }
                        if (d % 3 == 0) {
                            drawFourPointStar(
                                center = Offset(dx, dy),
                                radius = moteRadius * 1.35f,
                                rotationDeg = dustT * 140f + d * 29f,
                                color = moteColor,
                                alpha = alpha * 0.92f
                            )
                        } else {
                            drawCircle(
                                color = moteColor.copy(alpha = alpha * 0.44f),
                                radius = moteRadius * 2.4f,
                                center = Offset(dx, dy)
                            )
                            drawCircle(
                                color = moteColor.copy(alpha = alpha * 0.90f),
                                radius = moteRadius,
                                center = Offset(dx, dy)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Epic full-screen Thunder Eyes Awakening animation ("đôi mắt sấm sét") played when toggling
 * between Form I and VIP Form II: summons a towering pair of lightning eyes in the storm sky,
 * firing twin judgment thunderbolts down into both the Cursor and Trackpad!
 */
@Composable
private fun ThunderEyesTransformOverlay(
    progress: Float,
    toFormTwo: Boolean,
    fxToken: Int,
    padCenterPx: Offset,
    cursorPosPx: Offset
) {
    val primaryGlow = if (toFormTwo) Color(0xFFD500F9) else Color(0xFF00E5FF)
    val irisEdge = if (toFormTwo) Color(0xFFFF1744) else Color(0xFF00B8D4)
    val irisGold = if (toFormTwo) Color(0xFFFFD740) else Color(0xFFFFEA00)
    val deepVeil = if (toFormTwo) Color(0xFF0D021A) else Color(0xFF020B1C)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val tick = (p * 36f).toInt() + fxToken * 89

        val masterAlpha = when {
            p < 0.14f -> (p / 0.14f).coerceIn(0f, 1f)
            p > 0.80f -> (1f - (p - 0.80f) / 0.20f).coerceIn(0f, 1f)
            else -> 1f
        }

        val skyCenter = Offset(size.width * 0.5f, size.height * 0.25f)

        // 1. Imperial Storm Veil, Radial Atmospheric Aura & Towering Celestial Crown Halo
        drawRect(color = deepVeil.copy(alpha = masterAlpha * 0.60f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryGlow.copy(alpha = masterAlpha * 0.36f),
                    irisGold.copy(alpha = masterAlpha * 0.20f),
                    irisEdge.copy(alpha = masterAlpha * 0.12f),
                    Color.Transparent
                ),
                center = skyCenter,
                radius = maxOf(size.width, size.height) * 0.62f
            ),
            radius = maxOf(size.width, size.height) * 0.62f,
            center = skyCenter
        )

        val crownRadius = (size.width * 0.20f).coerceIn(72.dp.toPx(), 165.dp.toPx())
        drawRuneCircle(
            center = skyCenter,
            radius = crownRadius,
            rotationDeg = p * 95f,
            primaryColor = primaryGlow,
            secondaryColor = irisGold,
            alpha = masterAlpha * 0.42f,
            strokePx = 1.4.dp.toPx()
        )
        drawRuneCircle(
            center = skyCenter,
            radius = crownRadius * 0.72f,
            rotationDeg = -p * 135f,
            primaryColor = irisEdge,
            secondaryColor = irisGold,
            alpha = masterAlpha * 0.34f,
            strokePx = 1.05.dp.toPx()
        )

        val eyeSpacing = (size.width * 0.128f).coerceIn(50.dp.toPx(), 112.dp.toPx())

        // Pre-Awakening Resonance Arcs spiraling up from Cursor & Trackpad BEFORE Thunder Eyes strike (p = 0..0.44)
        if (p < 0.48f) {
            val preT = (p / 0.48f).coerceIn(0f, 1f)
            val preAlpha = sin(preT * PI).toFloat() * 0.85f
            listOf(cursorPosPx, padCenterPx).forEachIndexed { idx, anchor ->
                drawRuneCircle(
                    center = anchor,
                    radius = (18.dp.toPx() + 44.dp.toPx() * (1f - preT)),
                    rotationDeg = preT * (if (idx == 0) 240f else -240f),
                    primaryColor = primaryGlow,
                    secondaryColor = irisGold,
                    alpha = preAlpha,
                    strokePx = 1.4.dp.toPx()
                )
                drawBranchedSkyBolt(
                    start = anchor,
                    end = Offset(skyCenter.x + (if (idx == 0) -eyeSpacing else eyeSpacing), skyCenter.y),
                    boltColor = if (idx == 0) primaryGlow else irisEdge,
                    coreColor = Color.White,
                    strokePx = 1.6.dp.toPx(),
                    jitterAmpPx = 16.dp.toPx(),
                    alpha = preAlpha * 0.72f,
                    seed = tick * 19 + idx * 59,
                    spawnForks = false
                )
            }
        }

        // Slit-opening animation: builds fiercely before eyes snap wide open right before Judgment Strike!
        val rawOpen = when {
            p < 0.14f -> 0.05f
            p < 0.38f -> 0.05f + 0.95f * ((p - 0.14f) / 0.24f).let { 1f - (1f - it) * (1f - it) }
            p > 0.84f -> (1f - (p - 0.84f) / 0.16f).coerceAtLeast(0.05f)
            else -> 1f
        }

        val eyeHalfW = (size.width * 0.075f).coerceIn(30.dp.toPx(), 64.dp.toPx())
        val eyeHalfH = eyeHalfW * 0.46f * rawOpen
        val leftEyeCenter = Offset(skyCenter.x - eyeSpacing, skyCenter.y)
        val rightEyeCenter = Offset(skyCenter.x + eyeSpacing, skyCenter.y)

        // Eye-awakening horizontal flash glint right when both eyes snap open
        val snapGlint = if (p in 0.34f..0.58f) {
            sin(((p - 0.34f) / 0.24f) * PI).toFloat()
        } else 0f

        listOf(-1f to leftEyeCenter, 1f to rightEyeCenter).forEachIndexed { idx, (dirSign, eyePos) ->
            val tiltDeg = if (dirSign < 0f) 7.5f else -7.5f
            rotate(degrees = tiltDeg, pivot = eyePos) {
                val outerCorner = Offset(eyePos.x + dirSign * eyeHalfW * 1.06f, eyePos.y - 3.dp.toPx())
                val innerCorner = Offset(eyePos.x - dirSign * eyeHalfW * 0.98f, eyePos.y + 4.dp.toPx())
                val topApex = Offset(eyePos.x, eyePos.y - eyeHalfH)
                val botApex = Offset(eyePos.x, eyePos.y + eyeHalfH)

                val eyePath = Path().apply {
                    moveTo(innerCorner.x, innerCorner.y)
                    quadraticTo(topApex.x, topApex.y - eyeHalfH * 0.56f, outerCorner.x, outerCorner.y)
                    quadraticTo(botApex.x, botApex.y + eyeHalfH * 0.46f, innerCorner.x, innerCorner.y)
                    close()
                }

                // Fierce Electro-Eyebrow Energy Crest + Double-Arc Plasma Flare arching above each eye
                if (rawOpen > 0.18f) {
                    val browPath = Path().apply {
                        moveTo(innerCorner.x - dirSign * 4.dp.toPx(), innerCorner.y - 7.dp.toPx())
                        quadraticTo(
                            topApex.x,
                            topApex.y - eyeHalfH * 0.95f - 8.dp.toPx(),
                            outerCorner.x + dirSign * 16.dp.toPx(),
                            outerCorner.y - 11.dp.toPx()
                        )
                    }
                    val upperFlareBrow = Path().apply {
                        moveTo(eyePos.x, eyePos.y - eyeHalfH - 8.dp.toPx())
                        quadraticTo(
                            outerCorner.x + dirSign * 6.dp.toPx(),
                            outerCorner.y - 14.dp.toPx(),
                            outerCorner.x + dirSign * 22.dp.toPx(),
                            outerCorner.y - 17.dp.toPx()
                        )
                    }
                    drawPath(browPath, color = primaryGlow.copy(alpha = masterAlpha * 0.44f), style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(browPath, color = irisGold.copy(alpha = masterAlpha * 0.92f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(upperFlareBrow, color = (if (toFormTwo) irisEdge else primaryGlow).copy(alpha = masterAlpha * 0.72f), style = Stroke(width = 1.3.dp.toPx(), cap = StrokeCap.Round))
                }

                // Luminous Sclera Outline Aura
                drawPath(
                    path = eyePath,
                    color = primaryGlow.copy(alpha = masterAlpha * 0.54f),
                    style = Stroke(width = 10.dp.toPx(), join = StrokeJoin.Round)
                )
                drawPath(
                    path = eyePath,
                    color = Color(0xFF070210).copy(alpha = masterAlpha * 0.95f)
                )

                // Clipped Detailed Iris with Radial Luminance Fibers, Rune Ring & Sovereign Star Crest
                clipPath(path = eyePath) {
                    val irisR = (eyeHalfW * 0.50f).coerceAtLeast(8.dp.toPx())
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                Color.White.copy(alpha = masterAlpha),
                                irisGold.copy(alpha = masterAlpha * 0.97f),
                                irisEdge.copy(alpha = masterAlpha * 0.92f),
                                primaryGlow.copy(alpha = masterAlpha * 0.80f),
                                Color.Transparent
                            ),
                            center = eyePos,
                            radius = irisR * 1.40f
                        ),
                        radius = irisR * 1.40f,
                        center = eyePos
                    )

                    for (sp in 0 until 16) {
                        val fiberAng = (sp * 22.5 + p * 40f * dirSign) * PI / 180.0
                        val r0 = irisR * 0.34f
                        val r1 = irisR * 0.82f
                        drawLine(
                            color = (if (sp % 2 == 0) Color.White else irisGold).copy(alpha = masterAlpha * 0.48f),
                            start = Offset(eyePos.x + cos(fiberAng).toFloat() * r0, eyePos.y + sin(fiberAng).toFloat() * r0),
                            end = Offset(eyePos.x + cos(fiberAng).toFloat() * r1, eyePos.y + sin(fiberAng).toFloat() * r1),
                            strokeWidth = 1.0.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }

                    drawCircle(
                        color = Color.White.copy(alpha = masterAlpha * 0.96f),
                        radius = irisR * 0.80f,
                        center = eyePos,
                        style = Stroke(width = 1.9.dp.toPx())
                    )
                    drawCircle(
                        color = irisGold.copy(alpha = masterAlpha * 0.94f),
                        radius = irisR * 0.58f,
                        center = eyePos,
                        style = Stroke(width = 1.5.dp.toPx())
                    )
                    for (sig in 0 until 4) {
                        val sAng = (sig * 90.0 - p * 210.0 * dirSign) * PI / 180.0
                        val sx = eyePos.x + cos(sAng).toFloat() * (irisR * 0.69f)
                        val sy = eyePos.y + sin(sAng).toFloat() * (irisR * 0.69f)
                        drawCircle(color = Color.White.copy(alpha = masterAlpha * 0.95f), radius = 1.6.dp.toPx(), center = Offset(sx, sy))
                    }

                    val crestR = irisR * 0.48f
                    val innerCrest = crestR * 0.23f
                    rotate(degrees = p * 280f * dirSign, pivot = eyePos) {
                        val crest = Path().apply {
                            moveTo(eyePos.x, eyePos.y - crestR)
                            lineTo(eyePos.x + innerCrest, eyePos.y - innerCrest)
                            lineTo(eyePos.x + crestR, eyePos.y)
                            lineTo(eyePos.x + innerCrest, eyePos.y + innerCrest)
                            lineTo(eyePos.x, eyePos.y + crestR)
                            lineTo(eyePos.x - innerCrest, eyePos.y + innerCrest)
                            lineTo(eyePos.x - crestR, eyePos.y)
                            lineTo(eyePos.x - innerCrest, eyePos.y - innerCrest)
                            close()
                        }
                        drawPath(crest, color = Color(0xFF0A0216).copy(alpha = masterAlpha * 0.94f))
                        drawPath(crest, color = irisGold.copy(alpha = masterAlpha * 0.96f), style = Stroke(width = 1.4.dp.toPx()))
                    }
                    drawCircle(
                        color = Color.White.copy(alpha = masterAlpha * 0.98f),
                        radius = irisR * 0.17f,
                        center = Offset(eyePos.x - irisR * 0.30f, eyePos.y - irisR * 0.26f)
                    )
                }

                drawPath(
                    path = eyePath,
                    brush = Brush.horizontalGradient(listOf(irisGold, Color.White, primaryGlow)),
                    alpha = masterAlpha,
                    style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                )

                if (snapGlint > 0.02f) {
                    drawFourPointStar(
                        center = eyePos,
                        radius = eyeHalfW * (0.45f + snapGlint * 0.72f),
                        rotationDeg = p * 85f * dirSign,
                        color = irisGold,
                        alpha = snapGlint * 0.88f
                    )
                }

                if (rawOpen > 0.25f) {
                    val tailEnd = Offset(outerCorner.x + dirSign * (94.dp.toPx() + p * 52.dp.toPx()), outerCorner.y - 14.dp.toPx())
                    drawBranchedSkyBolt(
                        start = outerCorner,
                        end = tailEnd,
                        boltColor = if (toFormTwo) irisEdge else primaryGlow,
                        coreColor = Color.White,
                        strokePx = 2.2.dp.toPx(),
                        jitterAmpPx = 12.dp.toPx(),
                        alpha = masterAlpha * 0.92f,
                        seed = tick * 17 + idx * 97,
                        spawnForks = true
                    )
                }
            }
        }

        // 2. Dual Helical Judgment Awakening Bolts striking Cursor & Trackpad right at Morph Impact (p = 0.36..0.90)
        if (p in 0.36f..0.90f) {
            val strikeT = ((p - 0.36f) / 0.54f).coerceIn(0f, 1f)
            val reach = (strikeT / 0.18f).coerceIn(0f, 1f)
            val beamAlpha = sin(strikeT * PI).toFloat() * 0.98f

            listOf(
                leftEyeCenter to cursorPosPx,
                rightEyeCenter to padCenterPx
            ).forEachIndexed { idx, (originEye, destPt) ->
                val curDest = Offset(
                    originEye.x + (destPt.x - originEye.x) * reach,
                    originEye.y + (destPt.y - originEye.y) * reach
                )
                drawBranchedSkyBolt(
                    start = originEye,
                    end = curDest,
                    boltColor = if (idx == 0) primaryGlow else irisGold,
                    coreColor = Color.White,
                    strokePx = 3.4.dp.toPx(),
                    jitterAmpPx = 22.dp.toPx(),
                    alpha = beamAlpha,
                    seed = tick * 23 + idx * 131,
                    spawnForks = true
                )
                drawBranchedSkyBolt(
                    start = originEye,
                    end = curDest,
                    boltColor = if (idx == 0) irisGold else irisEdge,
                    coreColor = Color.White,
                    strokePx = 2.0.dp.toPx(),
                    jitterAmpPx = 28.dp.toPx(),
                    alpha = beamAlpha * 0.90f,
                    seed = tick * 37 + idx * 173 + 19,
                    spawnForks = false
                )
                if (reach > 0.80f) {
                    val runeR = 26.dp.toPx() + 105.dp.toPx() * strikeT
                    drawRuneCircle(
                        center = destPt,
                        radius = runeR,
                        rotationDeg = strikeT * (if (idx == 0) 260f else -260f),
                        primaryColor = primaryGlow,
                        secondaryColor = irisGold,
                        alpha = beamAlpha * 0.94f,
                        strokePx = 1.75.dp.toPx()
                    )
                    drawRuneCircle(
                        center = destPt,
                        radius = runeR * 0.62f,
                        rotationDeg = -strikeT * (if (idx == 0) 320f else -320f),
                        primaryColor = irisEdge,
                        secondaryColor = irisGold,
                        alpha = beamAlpha * 0.80f,
                        strokePx = 1.3.dp.toPx()
                    )
                }
            }
        }

        // 3. Swirling Awakening 4-Point Starlight & Plasma Shards across the screen
        val sparkCount = 34
        for (i in 0 until sparkCount) {
            val ang = (i * (360.0 / sparkCount) + p * 105.0) * PI / 180.0
            val dist = 36.dp.toPx() + (i % 5) * 44.dp.toPx() + p * 155.dp.toPx()
            val sx = skyCenter.x + cos(ang).toFloat() * dist
            val sy = skyCenter.y + sin(ang).toFloat() * (dist * 0.56f)
            val col = when (i % 3) {
                0 -> primaryGlow
                1 -> irisGold
                else -> irisEdge
            }
            val r = (2.8f + (i % 3) * 1.15f).dp.toPx() * masterAlpha
            drawFourPointStar(
                center = Offset(sx, sy),
                radius = r,
                rotationDeg = p * 220f + i * 27f,
                color = col,
                alpha = masterAlpha * 0.94f
            )
        }
    }
}

/**
 * Pure-code (zero AI images) Celestial Goddess of Lightning transformation animation for Final Form III.
 * Multi-stage VIP choreography (~2820ms):
 * 1) Pre-appearance Astral Storm Gathering (p = 0.00..0.28): rotating magic circles, sky lightning & ascending resonance wisps from Cursor/Trackpad BEFORE the Goddess reveals herself.
 * 2) Radiant & Alluring Goddess Manifestation (p = 0.16..0.52): sculpted pearlescent-moonlight silhouette, collarbone & hourglass celestial silk gown with gold filigree, rosy blush, fuller rose-pearl lips, seductive almond starlight eyes with winged lashes, swaying thunder-silk hair locks, crystal earrings & Raijin lotus halo.
 * 3) Ascension Beam Metamorphosis (p = 0.46..0.94): twin hand-orbs blast Divine Lightning Energy Beams down to morph Cursor & Trackpad right at impact!
 */
@Composable
private fun GoddessLightningTransformOverlay(
    progress: Float,
    fxToken: Int,
    padCenterPx: Offset,
    cursorPosPx: Offset
) {
    val cyan = Color(0xFF00F5FF)
    val rose = Color(0xFFFF4ECD)
    val softBlush = Color(0xFFFF7EB6)
    val gold = Color(0xFFFFE066)
    val cosmosVeil = Color(0xFF050112)
    val hairTop = Color(0xFFFFF8FF)
    val hairMid = Color(0xFFD5B0FF)
    val hairDeep = Color(0xFF3E187C)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val tick = (p * 56f).toInt() + fxToken * 101

        val masterAlpha = when {
            p < 0.09f -> (p / 0.09f).coerceIn(0f, 1f)
            p > 0.88f -> (1f - (p - 0.88f) / 0.12f).coerceIn(0f, 1f)
            else -> 1f
        }
        // Stage 2 Supreme Goddess revelation (p = 0.16..0.42)
        val goddessReveal = ((p - 0.16f) / 0.24f).coerceIn(0f, 1f)
        val easedReveal = 1f - (1f - goddessReveal) * (1f - goddessReveal)
        val goddessAlpha = masterAlpha * easedReveal
        val appearScale = 0.88f + 0.12f * easedReveal

        val floatY = sin(p * 11f) * 3.8.dp.toPx() - (1f - easedReveal) * 20.dp.toPx()
        val goddessCenter = Offset(size.width * 0.5f, size.height * 0.30f + floatY)
        val figUnit = (minOf(size.width, size.height) * 0.00348f).coerceIn(0.98f.dp.toPx(), 1.90f.dp.toPx())

        // 1. Deep Cosmic Astral Eclipse Backdrop & Tri-Color Aurora Curtains
        drawRect(color = cosmosVeil.copy(alpha = masterAlpha * 0.78f))
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF280B5C).copy(alpha = masterAlpha * 0.62f),
                    cyan.copy(alpha = masterAlpha * 0.30f),
                    rose.copy(alpha = masterAlpha * 0.24f),
                    gold.copy(alpha = masterAlpha * 0.14f),
                    Color.Transparent
                ),
                center = goddessCenter,
                radius = maxOf(size.width, size.height) * 0.78f
            ),
            radius = maxOf(size.width, size.height) * 0.78f,
            center = goddessCenter
        )

        for (aIdx in 0..3) {
            val auroraPath = Path().apply {
                val yBase = goddessCenter.y + (aIdx - 1.5f) * 28f * figUnit
                moveTo(-24f, yBase + 40f * figUnit)
                cubicTo(
                    size.width * 0.28f,
                    yBase - 72f * figUnit + sin(p * 9.5f + aIdx * 1.3f) * 22f * figUnit,
                    size.width * 0.72f,
                    yBase + 72f * figUnit - cos(p * 9.5f + aIdx * 1.3f) * 22f * figUnit,
                    size.width + 24f,
                    yBase - 34f * figUnit
                )
            }
            drawPath(
                path = auroraPath,
                brush = Brush.horizontalGradient(
                    colors = when (aIdx % 3) {
                        0 -> listOf(Color.Transparent, cyan.copy(alpha = masterAlpha * 0.26f), rose.copy(alpha = masterAlpha * 0.28f), Color.Transparent)
                        1 -> listOf(Color.Transparent, gold.copy(alpha = masterAlpha * 0.24f), cyan.copy(alpha = masterAlpha * 0.22f), Color.Transparent)
                        else -> listOf(Color.Transparent, rose.copy(alpha = masterAlpha * 0.24f), gold.copy(alpha = masterAlpha * 0.20f), Color.Transparent)
                    }
                ),
                style = Stroke(width = 20f * figUnit, cap = StrokeCap.Round)
            )
        }

        // 1b. STAGE 1: Supreme Cosmic Eclipse Portal & Converging Energy Threads (p = 0.00..0.48)
        val ritualCenter = Offset(size.width * 0.5f, size.height * 0.30f)
        if (p < 0.52f) {
            val preT = (p / 0.52f).coerceIn(0f, 1f)
            val preEnv = sin(preT * PI).toFloat()
            val summonR = (48f + 92f * (1f - (1f - preT) * (1f - preT))) * figUnit

            // Cosmic Dark Eclipse Disc + Gold Corona Ring
            drawCircle(
                color = Color(0xFF0A021D).copy(alpha = preEnv * 0.78f),
                radius = summonR * 0.52f,
                center = ritualCenter
            )
            drawCircle(
                color = gold.copy(alpha = preEnv * 0.88f),
                radius = summonR * 0.54f,
                center = ritualCenter,
                style = Stroke(width = 2.6.dp.toPx())
            )
            drawOval(
                color = cyan.copy(alpha = preEnv * 0.76f),
                topLeft = Offset(ritualCenter.x - summonR * 1.45f, ritualCenter.y - summonR * 0.36f),
                size = Size(summonR * 2.90f, summonR * 0.72f),
                style = Stroke(width = 2.1.dp.toPx())
            )
            drawOval(
                color = rose.copy(alpha = preEnv * 0.72f),
                topLeft = Offset(ritualCenter.x - summonR * 1.04f, ritualCenter.y - summonR * 0.26f),
                size = Size(summonR * 2.08f, summonR * 0.52f),
                style = Stroke(width = 1.6.dp.toPx())
            )
            drawGoddessLotusCrest(
                center = ritualCenter,
                radius = summonR * 0.90f,
                rotationDeg = p * 240f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = preEnv * 0.84f,
                strokePx = 1.65.dp.toPx()
            )
            // Ascending lightning threads rising from Cursor & Trackpad into the Supreme Eclipse Gate
            listOf(cursorPosPx to cyan, padCenterPx to rose).forEachIndexed { idx, (anchorPt, col) ->
                drawGoddessLotusCrest(
                    center = anchorPt,
                    radius = (22.dp.toPx() + 58.dp.toPx() * (1f - preT)),
                    rotationDeg = p * (if (idx == 0) 290f else -290f),
                    primaryColor = col,
                    secondaryColor = gold,
                    goldColor = gold,
                    alpha = preEnv * 0.88f,
                    strokePx = 1.4.dp.toPx()
                )
                drawBranchedSkyBolt(
                    start = anchorPt,
                    end = Offset(ritualCenter.x + (if (idx == 0) -68f else 68f) * figUnit, ritualCenter.y + 34f * figUnit),
                    boltColor = col,
                    coreColor = Color.White,
                    strokePx = 2.0.dp.toPx(),
                    jitterAmpPx = 19.dp.toPx(),
                    alpha = preEnv * 0.82f,
                    seed = tick * 23 + idx * 71,
                    spawnForks = true
                )
            }
        }

        // 2. Grand Supreme Empress Cosmic Eclipse Halo & 8 Constellation Star-Orbs
        val haloCenter = Offset(goddessCenter.x, goddessCenter.y - 4f * figUnit)
        val haloRadius = 112f * figUnit * appearScale
        if (goddessAlpha > 0.02f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFF1A0745).copy(alpha = goddessAlpha * 0.72f),
                        Color(0xFF330C68).copy(alpha = goddessAlpha * 0.44f),
                        Color.Transparent
                    ),
                    center = haloCenter,
                    radius = haloRadius * 1.15f
                ),
                radius = haloRadius * 1.15f,
                center = haloCenter
            )
            drawGoddessLotusCrest(
                center = haloCenter,
                radius = haloRadius,
                rotationDeg = p * 78f,
                primaryColor = cyan,
                secondaryColor = rose,
                goldColor = gold,
                alpha = goddessAlpha * 0.86f,
                strokePx = 1.75.dp.toPx()
            )
            drawCircle(
                color = gold.copy(alpha = goddessAlpha * 0.72f),
                radius = haloRadius * 1.20f,
                center = haloCenter,
                style = Stroke(width = 1.75.dp.toPx())
            )
            drawCircle(
                color = rose.copy(alpha = goddessAlpha * 0.52f),
                radius = haloRadius * 1.32f,
                center = haloCenter,
                style = Stroke(width = 1.15.dp.toPx())
            )
            val orbPoints = ArrayList<Offset>(8)
            for (orbIdx in 0 until 8) {
                val orbAng = (orbIdx * 45.0 + p * 74.0) * PI / 180.0
                orbPoints.add(
                    Offset(
                        haloCenter.x + cos(orbAng).toFloat() * (haloRadius * 1.20f),
                        haloCenter.y + sin(orbAng).toFloat() * (haloRadius * 1.20f)
                    )
                )
            }
            for (orbIdx in 0 until 8) {
                drawLine(
                    color = (if (orbIdx % 2 == 0) cyan else gold).copy(alpha = goddessAlpha * 0.34f),
                    start = orbPoints[orbIdx],
                    end = orbPoints[(orbIdx + 3) % 8],
                    strokeWidth = 1.05.dp.toPx()
                )
                drawLine(
                    color = rose.copy(alpha = goddessAlpha * 0.22f),
                    start = orbPoints[orbIdx],
                    end = orbPoints[(orbIdx + 2) % 8],
                    strokeWidth = 0.8.dp.toPx()
                )
            }
            for (orbIdx in 0 until 8) {
                val orbPos = orbPoints[orbIdx]
                val orbCol = when (orbIdx % 3) {
                    0 -> cyan
                    1 -> rose
                    else -> gold
                }
                drawCircle(color = orbCol.copy(alpha = goddessAlpha * 0.44f), radius = 12.5f * figUnit, center = orbPos)
                drawCircle(color = orbCol.copy(alpha = goddessAlpha * 0.96f), radius = 6.2f * figUnit, center = orbPos, style = Stroke(width = 1.65.dp.toPx()))
                drawFourPointStar(
                    center = orbPos,
                    radius = 5.6f * figUnit,
                    rotationDeg = p * 200f + orbIdx * 30f,
                    color = orbCol,
                    alpha = goddessAlpha
                )
            }
        }

        // 3. Rebuilt Supreme Ultimate Celestial Empress Silhouette & Enchanting Portrait
        if (goddessAlpha > 0.02f) {
            scale(scale = appearScale, pivot = goddessCenter) {
                val hairSway = sin(p * 11.5f) * 7.6f * figUnit
                val hairSwayB = cos(p * 9.2f) * 5.8f * figUnit

                // 3a. Twin-Ribbon Ethereal Hagoromo Silk Halo Mantle framing her entire upper form
                val hagoromoOuter = Path().apply {
                    moveTo(goddessCenter.x - 134f * figUnit, goddessCenter.y + 98f * figUnit + hairSwayB)
                    cubicTo(
                        goddessCenter.x - 94f * figUnit, goddessCenter.y - 46f * figUnit,
                        goddessCenter.x + 94f * figUnit, goddessCenter.y - 46f * figUnit,
                        goddessCenter.x + 134f * figUnit, goddessCenter.y + 98f * figUnit - hairSwayB
                    )
                }
                drawPath(
                    path = hagoromoOuter,
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, cyan.copy(alpha = goddessAlpha * 0.48f), rose.copy(alpha = goddessAlpha * 0.56f), gold.copy(alpha = goddessAlpha * 0.48f), Color.Transparent)),
                    style = Stroke(width = 15f * figUnit, cap = StrokeCap.Round)
                )
                drawPath(
                    path = hagoromoOuter,
                    brush = Brush.horizontalGradient(listOf(Color.Transparent, Color.White.copy(alpha = goddessAlpha * 0.84f), gold.copy(alpha = goddessAlpha * 0.80f), Color.Transparent)),
                    style = Stroke(width = 2.8f * figUnit, cap = StrokeCap.Round)
                )

                // 3b. Grand 6-Layer Curved Celestial Seraph Wings (3 upper + 3 sweeping lower plumes per side)
                listOf(-1f, 1f).forEach { side ->
                    val wingLift = sin(p * 10.5f) * 4.0f * figUnit
                    for (wLayer in 0..5) {
                        val isUpper = wLayer < 3
                        val localIdx = if (isUpper) wLayer else wLayer - 3
                        val base = Offset(
                            goddessCenter.x + side * (26f + localIdx * 2f) * figUnit,
                            goddessCenter.y + (if (isUpper) 40f + localIdx * 8f else 66f + localIdx * 9f) * figUnit
                        )
                        val tip = Offset(
                            goddessCenter.x + side * (if (isUpper) 114f - localIdx * 13f else 92f - localIdx * 12f) * figUnit,
                            goddessCenter.y + (if (isUpper) 4f + localIdx * 15f else 56f + localIdx * 18f) * figUnit + wingLift * (1f - localIdx * 0.14f)
                        )
                        val innerRoot = Offset(
                            goddessCenter.x + side * (42f - localIdx * 3f) * figUnit,
                            goddessCenter.y + (if (isUpper) 52f + localIdx * 8f else 78f + localIdx * 9f) * figUnit
                        )
                        val wing = Path().apply {
                            moveTo(base.x, base.y)
                            cubicTo(
                                goddessCenter.x + side * (if (isUpper) 62f - localIdx * 6f else 54f - localIdx * 5f) * figUnit,
                                goddessCenter.y + (if (isUpper) 16f + localIdx * 11f else 48f + localIdx * 13f) * figUnit,
                                goddessCenter.x + side * (if (isUpper) 92f - localIdx * 9f else 76f - localIdx * 8f) * figUnit,
                                goddessCenter.y + (if (isUpper) 2f + localIdx * 14f else 46f + localIdx * 15f) * figUnit + wingLift,
                                tip.x,
                                tip.y
                            )
                            quadraticTo(
                                goddessCenter.x + side * (if (isUpper) 78f - localIdx * 8f else 66f - localIdx * 8f) * figUnit,
                                goddessCenter.y + (if (isUpper) 42f + localIdx * 12f else 74f + localIdx * 13f) * figUnit + wingLift * 0.4f,
                                innerRoot.x,
                                innerRoot.y
                            )
                            close()
                        }
                        val wCol = when (wLayer % 3) {
                            0 -> cyan
                            1 -> rose
                            else -> gold
                        }
                        drawPath(
                            path = wing,
                            brush = Brush.linearGradient(
                                colors = listOf(Color.White.copy(alpha = goddessAlpha * 0.90f), wCol.copy(alpha = goddessAlpha * 0.72f)),
                                start = base,
                                end = tip
                            )
                        )
                        drawPath(wing, color = gold.copy(alpha = goddessAlpha * 0.88f), style = Stroke(width = 1.15.dp.toPx(), join = StrokeJoin.Round))
                        drawLine(
                            color = Color.White.copy(alpha = goddessAlpha * 0.72f),
                            start = base,
                            end = tip,
                            strokeWidth = 0.85.dp.toPx(),
                            cap = StrokeCap.Round
                        )
                    }
                }

                // 3c. Lush Waist-Length Silvery-Lavender-to-Violet-Cyan Flowing Goddess Hair
                listOf(-1f, 1f).forEach { side ->
                    val backHair = Path().apply {
                        moveTo(goddessCenter.x + side * 5f * figUnit, goddessCenter.y - 58f * figUnit)
                        cubicTo(
                            goddessCenter.x + side * 58f * figUnit, goddessCenter.y - 54f * figUnit,
                            goddessCenter.x + side * (86f * figUnit + hairSway * side), goddessCenter.y + 18f * figUnit,
                            goddessCenter.x + side * (98f * figUnit + hairSway * side), goddessCenter.y + 104f * figUnit
                        )
                        cubicTo(
                            goddessCenter.x + side * 66f * figUnit, goddessCenter.y + 84f * figUnit,
                            goddessCenter.x + side * 46f * figUnit, goddessCenter.y + 114f * figUnit + hairSwayB,
                            goddessCenter.x + side * 22f * figUnit, goddessCenter.y + 102f * figUnit
                        )
                        close()
                    }
                    drawPath(
                        path = backHair,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                hairTop.copy(alpha = goddessAlpha * 0.98f),
                                hairMid.copy(alpha = goddessAlpha * 0.95f),
                                hairDeep.copy(alpha = goddessAlpha * 0.92f),
                                (if (side < 0) cyan else rose).copy(alpha = goddessAlpha * 0.82f)
                            ),
                            startY = goddessCenter.y - 58f * figUnit,
                            endY = goddessCenter.y + 114f * figUnit
                        )
                    )
                    drawPath(
                        path = backHair,
                        color = (if (side < 0) cyan else rose).copy(alpha = goddessAlpha * 0.68f),
                        style = Stroke(width = 1.5.dp.toPx(), join = StrokeJoin.Round)
                    )
                    drawBranchedSkyBolt(
                        start = Offset(goddessCenter.x + side * 54f * figUnit, goddessCenter.y + 34f * figUnit),
                        end = Offset(goddessCenter.x + side * (114f * figUnit + hairSway * side), goddessCenter.y + 86f * figUnit),
                        boltColor = if (side < 0) cyan else rose,
                        coreColor = Color.White,
                        strokePx = 1.65.dp.toPx(),
                        jitterAmpPx = 7.dp.toPx(),
                        alpha = goddessAlpha * 0.84f,
                        seed = tick * 19 + (if (side < 0) 13 else 79),
                        spawnForks = true
                    )
                }

                // 3d. Graceful Extended Goddess Arms & Slender Hands Lifting Twin Cosmic Orbs
                val leftOrb = Offset(goddessCenter.x - 80f * figUnit, goddessCenter.y + 42f * figUnit)
                val rightOrb = Offset(goddessCenter.x + 80f * figUnit, goddessCenter.y + 42f * figUnit)
                listOf(-1f to leftOrb, 1f to rightOrb).forEach { (side, orbPos) ->
                    val shoulderPt = Offset(goddessCenter.x + side * 28f * figUnit, goddessCenter.y + 42f * figUnit)
                    val elbowPt = Offset(goddessCenter.x + side * 52f * figUnit, goddessCenter.y + 56f * figUnit)
                    val wristPt = Offset(orbPos.x - side * 8f * figUnit, orbPos.y + 9f * figUnit)
                    val armPath = Path().apply {
                        moveTo(shoulderPt.x, shoulderPt.y - 4f * figUnit)
                        quadraticTo(elbowPt.x, elbowPt.y - 5f * figUnit, wristPt.x, wristPt.y - 3f * figUnit)
                        lineTo(wristPt.x, wristPt.y + 3.4f * figUnit)
                        quadraticTo(elbowPt.x - side * 2f * figUnit, elbowPt.y + 5f * figUnit, shoulderPt.x - side * 2f * figUnit, shoulderPt.y + 5f * figUnit)
                        close()
                    }
                    drawPath(
                        path = armPath,
                        brush = Brush.linearGradient(
                            colors = listOf(Color(0xFFFFF8FC).copy(alpha = goddessAlpha), Color(0xFFECD5FA).copy(alpha = goddessAlpha)),
                            start = shoulderPt,
                            end = wristPt
                        )
                    )
                    // Translucent celestial wrist silk cuff + golden bangle
                    drawCircle(
                        color = gold.copy(alpha = goddessAlpha * 0.94f),
                        radius = 4.2f * figUnit,
                        center = wristPt,
                        style = Stroke(width = 1.35.dp.toPx())
                    )
                    drawCircle(
                        color = (if (side < 0) cyan else rose).copy(alpha = goddessAlpha * 0.42f),
                        radius = 6.5f * figUnit,
                        center = wristPt
                    )
                }

                // 3e. Sculpted Feminine Torso, Exposed Shoulders, Imperial Silk Corset, High-Slit Gown & Luminous Thigh Silhouette
                // Luminous Lower Hip & Graceful Slender Thighs peeking cleanly beneath high-slit celestial skirt
                listOf(-1f, 1f).forEach { side ->
                    val thigh = Path().apply {
                        moveTo(goddessCenter.x + side * 5f * figUnit, goddessCenter.y + 94f * figUnit)
                        cubicTo(
                            goddessCenter.x + side * 26f * figUnit, goddessCenter.y + 96f * figUnit,
                            goddessCenter.x + side * 28f * figUnit, goddessCenter.y + 114f * figUnit,
                            goddessCenter.x + side * 21f * figUnit, goddessCenter.y + 132f * figUnit
                        )
                        lineTo(goddessCenter.x + side * 4f * figUnit, goddessCenter.y + 132f * figUnit)
                        cubicTo(
                            goddessCenter.x + side * 5f * figUnit, goddessCenter.y + 114f * figUnit,
                            goddessCenter.x + side * 4f * figUnit, goddessCenter.y + 104f * figUnit,
                            goddessCenter.x + side * 5f * figUnit, goddessCenter.y + 94f * figUnit
                        )
                        close()
                    }
                    drawPath(
                        path = thigh,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFFFFF6FB).copy(alpha = goddessAlpha * 0.96f),
                                Color(0xFFF0D5FA).copy(alpha = goddessAlpha * 0.90f),
                                Color.Transparent
                            ),
                            startY = goddessCenter.y + 94f * figUnit,
                            endY = goddessCenter.y + 132f * figUnit
                        )
                    )
                    // Delicate golden-cyan astral garter band & star jewel
                    val garterY = goddessCenter.y + 112f * figUnit
                    drawLine(
                        color = gold.copy(alpha = goddessAlpha * 0.90f),
                        start = Offset(goddessCenter.x + side * 5.5f * figUnit, garterY),
                        end = Offset(goddessCenter.x + side * 25.5f * figUnit, garterY + 1.5f * figUnit),
                        strokeWidth = 1.55.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                    drawFourPointStar(
                        center = Offset(goddessCenter.x + side * 22f * figUnit, garterY + 1.2f * figUnit),
                        radius = 3.2f * figUnit,
                        rotationDeg = p * 90f,
                        color = if (side < 0) cyan else rose,
                        alpha = goddessAlpha * 0.95f
                    )
                }

                // Luminous Bare Upper Chest / Shoulders & Delicate Collarbones
                val upperBust = Path().apply {
                    moveTo(goddessCenter.x - 10f * figUnit, goddessCenter.y + 24f * figUnit)
                    cubicTo(
                        goddessCenter.x - 22f * figUnit, goddessCenter.y + 32f * figUnit,
                        goddessCenter.x - 35f * figUnit, goddessCenter.y + 37f * figUnit,
                        goddessCenter.x - 36f * figUnit, goddessCenter.y + 51f * figUnit
                    )
                    lineTo(goddessCenter.x + 36f * figUnit, goddessCenter.y + 51f * figUnit)
                    cubicTo(
                        goddessCenter.x + 35f * figUnit, goddessCenter.y + 37f * figUnit,
                        goddessCenter.x + 22f * figUnit, goddessCenter.y + 32f * figUnit,
                        goddessCenter.x + 10f * figUnit, goddessCenter.y + 24f * figUnit
                    )
                    close()
                }
                drawPath(
                    path = upperBust,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFBFE).copy(alpha = goddessAlpha), Color(0xFFF6E3FA).copy(alpha = goddessAlpha * 0.96f)),
                        center = Offset(goddessCenter.x, goddessCenter.y + 42f * figUnit),
                        radius = 34f * figUnit
                    )
                )

                // Sculpted Imperial Sweetheart Corset Bodice & Flowing High-Slit Silk Skirt Panels
                val imperialCorset = Path().apply {
                    moveTo(goddessCenter.x - 29f * figUnit, goddessCenter.y + 47f * figUnit)
                    quadraticTo(goddessCenter.x - 13f * figUnit, goddessCenter.y + 43f * figUnit, goddessCenter.x, goddessCenter.y + 55f * figUnit)
                    quadraticTo(goddessCenter.x + 13f * figUnit, goddessCenter.y + 43f * figUnit, goddessCenter.x + 29f * figUnit, goddessCenter.y + 47f * figUnit)
                    // Curved bust & slender hourglass waist
                    cubicTo(
                        goddessCenter.x + 32f * figUnit, goddessCenter.y + 62f * figUnit,
                        goddessCenter.x + 17f * figUnit, goddessCenter.y + 72f * figUnit,
                        goddessCenter.x + 18f * figUnit, goddessCenter.y + 84f * figUnit
                    )
                    // Center imperial petal drape + wide billowing side silk skirt panels
                    lineTo(goddessCenter.x + 58f * figUnit, goddessCenter.y + 124f * figUnit)
                    quadraticTo(goddessCenter.x + 26f * figUnit, goddessCenter.y + 104f * figUnit, goddessCenter.x + 12f * figUnit, goddessCenter.y + 102f * figUnit)
                    lineTo(goddessCenter.x, goddessCenter.y + 126f * figUnit)
                    lineTo(goddessCenter.x - 12f * figUnit, goddessCenter.y + 102f * figUnit)
                    quadraticTo(goddessCenter.x - 26f * figUnit, goddessCenter.y + 104f * figUnit, goddessCenter.x - 58f * figUnit, goddessCenter.y + 124f * figUnit)
                    lineTo(goddessCenter.x - 18f * figUnit, goddessCenter.y + 84f * figUnit)
                    cubicTo(
                        goddessCenter.x - 17f * figUnit, goddessCenter.y + 72f * figUnit,
                        goddessCenter.x - 32f * figUnit, goddessCenter.y + 62f * figUnit,
                        goddessCenter.x - 29f * figUnit, goddessCenter.y + 47f * figUnit
                    )
                    close()
                }
                drawPath(
                    path = imperialCorset,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color(0xFF641FA8).copy(alpha = goddessAlpha * 0.98f),
                            Color(0xFF340D6E).copy(alpha = goddessAlpha * 0.98f),
                            Color(0xFF17053B).copy(alpha = goddessAlpha * 0.96f),
                            Color.Transparent
                        ),
                        startY = goddessCenter.y + 44f * figUnit,
                        endY = goddessCenter.y + 128f * figUnit
                    )
                )
                // Golden Imperial Sweetheart Corset Trim & Glowing Lotus Waist Crest
                val corsetRim = Path().apply {
                    moveTo(goddessCenter.x - 29f * figUnit, goddessCenter.y + 47f * figUnit)
                    quadraticTo(goddessCenter.x - 13f * figUnit, goddessCenter.y + 43f * figUnit, goddessCenter.x, goddessCenter.y + 55f * figUnit)
                    quadraticTo(goddessCenter.x + 13f * figUnit, goddessCenter.y + 43f * figUnit, goddessCenter.x + 29f * figUnit, goddessCenter.y + 47f * figUnit)
                }
                drawPath(corsetRim, color = gold.copy(alpha = goddessAlpha * 0.96f), style = Stroke(width = 2.0.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                drawLine(
                    brush = Brush.horizontalGradient(listOf(cyan.copy(alpha = goddessAlpha * 0.9f), gold.copy(alpha = goddessAlpha), rose.copy(alpha = goddessAlpha * 0.9f))),
                    start = Offset(goddessCenter.x - 19f * figUnit, goddessCenter.y + 82f * figUnit),
                    end = Offset(goddessCenter.x + 19f * figUnit, goddessCenter.y + 82f * figUnit),
                    strokeWidth = 2.5.dp.toPx(),
                    cap = StrokeCap.Round
                )
                drawFourPointStar(
                    center = Offset(goddessCenter.x, goddessCenter.y + 62f * figUnit),
                    radius = 6.2f * figUnit,
                    rotationDeg = p * 85f,
                    color = cyan,
                    alpha = goddessAlpha * 0.98f
                )
                drawFourPointStar(
                    center = Offset(goddessCenter.x, goddessCenter.y + 82f * figUnit),
                    radius = 5.4f * figUnit,
                    rotationDeg = -p * 75f,
                    color = gold,
                    alpha = goddessAlpha * 0.98f
                )
                drawCircle(color = rose.copy(alpha = goddessAlpha * 0.92f), radius = 2.4f * figUnit, center = Offset(goddessCenter.x, goddessCenter.y + 62f * figUnit))

                // 3f. Swan Neck, Golden-Star Choker, Sculpted Collarbones & Captivating Goddess Face
                val neckPath = Path().apply {
                    moveTo(goddessCenter.x - 6.8f * figUnit, goddessCenter.y + 12f * figUnit)
                    lineTo(goddessCenter.x - 8.6f * figUnit, goddessCenter.y + 38f * figUnit)
                    quadraticTo(goddessCenter.x, goddessCenter.y + 44f * figUnit, goddessCenter.x + 8.6f * figUnit, goddessCenter.y + 38f * figUnit)
                    lineTo(goddessCenter.x + 6.8f * figUnit, goddessCenter.y + 12f * figUnit)
                    close()
                }
                drawPath(
                    path = neckPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(Color(0xFFDDC5F4).copy(alpha = goddessAlpha), Color(0xFFFFF8FC).copy(alpha = goddessAlpha)),
                        startY = goddessCenter.y + 12f * figUnit,
                        endY = goddessCenter.y + 44f * figUnit
                    )
                )
                val chokerArc = Path().apply {
                    moveTo(goddessCenter.x - 7.8f * figUnit, goddessCenter.y + 28.5f * figUnit)
                    quadraticTo(goddessCenter.x, goddessCenter.y + 32.0f * figUnit, goddessCenter.x + 7.8f * figUnit, goddessCenter.y + 28.5f * figUnit)
                }
                drawPath(chokerArc, color = gold.copy(alpha = goddessAlpha * 0.95f), style = Stroke(width = 1.4.dp.toPx(), cap = StrokeCap.Round))
                drawCircle(color = cyan.copy(alpha = goddessAlpha * 0.90f), radius = 1.9f * figUnit, center = Offset(goddessCenter.x, goddessCenter.y + 31.8f * figUnit))
                drawCircle(color = Color.White.copy(alpha = goddessAlpha), radius = 0.95f * figUnit, center = Offset(goddessCenter.x, goddessCenter.y + 31.8f * figUnit))

                listOf(-1f, 1f).forEach { side ->
                    val collar = Path().apply {
                        moveTo(goddessCenter.x + side * 4f * figUnit, goddessCenter.y + 39.5f * figUnit)
                        quadraticTo(goddessCenter.x + side * 14f * figUnit, goddessCenter.y + 37.5f * figUnit, goddessCenter.x + side * 24f * figUnit, goddessCenter.y + 39.2f * figUnit)
                    }
                    drawPath(collar, color = Color(0xFFD995EE).copy(alpha = goddessAlpha * 0.48f), style = Stroke(width = 1.1.dp.toPx(), cap = StrokeCap.Round))
                }

                // Graceful Sculpted Anime Chin & Oval Face
                val facePath = Path().apply {
                    moveTo(goddessCenter.x, goddessCenter.y - 38f * figUnit)
                    cubicTo(
                        goddessCenter.x + 23.5f * figUnit, goddessCenter.y - 38f * figUnit,
                        goddessCenter.x + 23.0f * figUnit, goddessCenter.y - 7f * figUnit,
                        goddessCenter.x + 16.0f * figUnit, goddessCenter.y + 11.5f * figUnit
                    )
                    cubicTo(
                        goddessCenter.x + 9.4f * figUnit, goddessCenter.y + 22.8f * figUnit,
                        goddessCenter.x + 2.8f * figUnit, goddessCenter.y + 26.8f * figUnit,
                        goddessCenter.x, goddessCenter.y + 26.8f * figUnit
                    )
                    cubicTo(
                        goddessCenter.x - 2.8f * figUnit, goddessCenter.y + 26.8f * figUnit,
                        goddessCenter.x - 9.4f * figUnit, goddessCenter.y + 22.8f * figUnit,
                        goddessCenter.x - 16.0f * figUnit, goddessCenter.y + 11.5f * figUnit
                    )
                    cubicTo(
                        goddessCenter.x - 23.0f * figUnit, goddessCenter.y - 7f * figUnit,
                        goddessCenter.x - 23.5f * figUnit, goddessCenter.y - 38f * figUnit,
                        goddessCenter.x, goddessCenter.y - 38f * figUnit
                    )
                    close()
                }
                drawPath(
                    path = facePath,
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFFCFE).copy(alpha = goddessAlpha), Color(0xFFFDF0FC).copy(alpha = goddessAlpha), Color(0xFFEBD3FC).copy(alpha = goddessAlpha)),
                        center = Offset(goddessCenter.x, goddessCenter.y - 2f * figUnit),
                        radius = 36f * figUnit
                    )
                )
                drawPath(facePath, color = cyan.copy(alpha = goddessAlpha * 0.30f), style = Stroke(width = 1.05.dp.toPx()))

                // Soft Rosy Cheek Blush + Dangling Starlight Earrings
                listOf(-1f, 1f).forEach { dir ->
                    val cheek = Offset(goddessCenter.x + dir * 12.2f * figUnit, goddessCenter.y + 6.4f * figUnit)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(softBlush.copy(alpha = goddessAlpha * 0.36f), Color.Transparent),
                            center = cheek,
                            radius = 8.6f * figUnit
                        ),
                        radius = 8.6f * figUnit,
                        center = cheek
                    )
                    val earTop = Offset(goddessCenter.x + dir * 22.4f * figUnit, goddessCenter.y + 4.5f * figUnit)
                    val earBot = Offset(earTop.x + hairSway * 0.14f, earTop.y + 14.5f * figUnit)
                    drawLine(gold.copy(alpha = goddessAlpha * 0.94f), earTop, earBot, strokeWidth = 1.1.dp.toPx(), cap = StrokeCap.Round)
                    drawFourPointStar(
                        center = earBot,
                        radius = 4.0f * figUnit,
                        rotationDeg = p * 100f * dir,
                        color = if (dir < 0f) cyan else rose,
                        alpha = goddessAlpha * 0.98f
                    )
                }

                // Nose Highlight + Glossy Cupid's-Bow Smile Lips
                drawCircle(color = softBlush.copy(alpha = goddessAlpha * 0.28f), radius = 1.6f * figUnit, center = Offset(goddessCenter.x, goddessCenter.y + 7.8f * figUnit))
                drawLine(
                    color = Color(0xFFB386D8).copy(alpha = goddessAlpha * 0.38f),
                    start = Offset(goddessCenter.x, goddessCenter.y + 2.4f * figUnit),
                    end = Offset(goddessCenter.x - 0.4f * figUnit, goddessCenter.y + 9.2f * figUnit),
                    strokeWidth = 0.90.dp.toPx(),
                    cap = StrokeCap.Round
                )
                val upperLip = Path().apply {
                    moveTo(goddessCenter.x - 5.2f * figUnit, goddessCenter.y + 15.8f * figUnit)
                    quadraticTo(goddessCenter.x - 2.0f * figUnit, goddessCenter.y + 14.2f * figUnit, goddessCenter.x, goddessCenter.y + 15.4f * figUnit)
                    quadraticTo(goddessCenter.x + 2.0f * figUnit, goddessCenter.y + 14.2f * figUnit, goddessCenter.x + 5.2f * figUnit, goddessCenter.y + 15.8f * figUnit)
                    quadraticTo(goddessCenter.x, goddessCenter.y + 16.9f * figUnit, goddessCenter.x - 5.2f * figUnit, goddessCenter.y + 15.8f * figUnit)
                    close()
                }
                val lowerLip = Path().apply {
                    moveTo(goddessCenter.x - 4.3f * figUnit, goddessCenter.y + 16.3f * figUnit)
                    quadraticTo(goddessCenter.x, goddessCenter.y + 20.4f * figUnit, goddessCenter.x + 4.3f * figUnit, goddessCenter.y + 16.3f * figUnit)
                    close()
                }
                drawPath(upperLip, color = Color(0xFFE4489A).copy(alpha = goddessAlpha * 0.88f))
                drawPath(lowerLip, color = Color(0xFFFF73B9).copy(alpha = goddessAlpha * 0.92f))
                drawCircle(color = Color.White.copy(alpha = goddessAlpha * 0.92f), radius = 1.25f * figUnit, center = Offset(goddessCenter.x + 0.8f * figUnit, goddessCenter.y + 17.6f * figUnit))

                // 3g. Alluring Jewel-Cut Supreme Anime Goddess Eyes (Double Eyelid, Rose Shadow, Winged Lashes, Luminous Gem Irises)
                val eyeOpen = when {
                    p < 0.20f -> 0.06f
                    p < 0.42f -> 0.06f + 0.94f * ((p - 0.20f) / 0.22f).let { 1f - (1f - it) * (1f - it) }
                    p > 0.88f -> (1f - (p - 0.88f) / 0.12f).coerceAtLeast(0.06f)
                    else -> 1f
                }
                val snapGlint = if (p in 0.40f..0.62f) sin(((p - 0.40f) / 0.22f) * PI).toFloat() else 0f

                listOf(-1f, 1f).forEach { dir ->
                    val eCenter = Offset(goddessCenter.x + dir * 9.8f * figUnit, goddessCenter.y - 1.5f * figUnit)
                    val eW = 7.4f * figUnit
                    val eH = 4.9f * figUnit * eyeOpen

                    // Soft warm-rose & orchid outer-lid shading
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(rose.copy(alpha = goddessAlpha * 0.28f), Color.Transparent),
                            center = Offset(eCenter.x + dir * 2.6f * figUnit, eCenter.y - 1.7f * figUnit),
                            radius = eW * 1.3f
                        ),
                        radius = eW * 1.3f,
                        center = Offset(eCenter.x + dir * 2.6f * figUnit, eCenter.y - 1.7f * figUnit)
                    )

                    val brow = Path().apply {
                        moveTo(eCenter.x - dir * eW * 0.84f, eCenter.y - 7.6f * figUnit)
                        quadraticTo(eCenter.x + dir * 0.8f * figUnit, eCenter.y - 10.2f * figUnit, eCenter.x + dir * eW * 1.06f, eCenter.y - 6.8f * figUnit)
                    }
                    drawPath(brow, color = Color(0xFF56348B).copy(alpha = goddessAlpha * 0.82f), style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round))

                    // Upturned captivating almond-cat anime eye contour
                    val innerCorner = Offset(eCenter.x - dir * eW * 0.88f, eCenter.y + 1.4f * figUnit)
                    val outerCorner = Offset(eCenter.x + dir * eW * 1.04f, eCenter.y - 0.8f * figUnit)
                    val eyeShape = Path().apply {
                        moveTo(innerCorner.x, innerCorner.y)
                        cubicTo(
                            eCenter.x - dir * eW * 0.28f, eCenter.y - eH * 1.44f,
                            eCenter.x + dir * eW * 0.60f, eCenter.y - eH * 1.40f,
                            outerCorner.x, outerCorner.y
                        )
                        cubicTo(
                            eCenter.x + dir * eW * 0.52f, eCenter.y + eH * 1.08f,
                            eCenter.x - dir * eW * 0.36f, eCenter.y + eH * 1.05f,
                            innerCorner.x, innerCorner.y
                        )
                        close()
                    }

                    if (eyeOpen > 0.30f) {
                        val crease = Path().apply {
                            moveTo(innerCorner.x + dir * 1.0f * figUnit, innerCorner.y - 3.6f * figUnit * eyeOpen)
                            cubicTo(
                                eCenter.x - dir * eW * 0.24f, eCenter.y - eH * 1.70f - 1.6f * figUnit,
                                eCenter.x + dir * eW * 0.56f, eCenter.y - eH * 1.62f - 1.4f * figUnit,
                                outerCorner.x - dir * 0.4f * figUnit, outerCorner.y - 2.3f * figUnit * eyeOpen
                            )
                        }
                        drawPath(crease, color = Color(0xFF7B4DA8).copy(alpha = goddessAlpha * 0.58f), style = Stroke(width = 0.85.dp.toPx(), cap = StrokeCap.Round))
                    }

                    drawPath(eyeShape, color = Color(0xFFFFFBFF).copy(alpha = goddessAlpha * 0.99f))
                    clipPath(eyeShape) {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color(0xFFCBB6E8).copy(alpha = goddessAlpha * 0.46f), Color.Transparent),
                                startY = eCenter.y - eH * 1.4f,
                                endY = eCenter.y
                            )
                        )
                        val irisRx = 4.3f * figUnit
                        val irisRy = 5.0f * figUnit
                        val irisCenter = Offset(eCenter.x - dir * 0.30f * figUnit, eCenter.y - 0.1f * figUnit)
                        val irisTopLeft = Offset(irisCenter.x - irisRx, irisCenter.y - irisRy)
                        val irisSize = Size(irisRx * 2f, irisRy * 2f)

                        drawOval(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color(0xFF150638).copy(alpha = goddessAlpha),
                                    Color(0xFF421E9E).copy(alpha = goddessAlpha),
                                    Color(0xFF19BCEF).copy(alpha = goddessAlpha),
                                    Color(0xFF8FFBFF).copy(alpha = goddessAlpha * 0.96f)
                                ),
                                startY = irisCenter.y - irisRy,
                                endY = irisCenter.y + irisRy
                            ),
                            topLeft = irisTopLeft,
                            size = irisSize
                        )
                        drawArc(
                            brush = Brush.verticalGradient(
                                colors = listOf(Color.Transparent, rose.copy(alpha = goddessAlpha * 0.72f), gold.copy(alpha = goddessAlpha * 0.78f)),
                                startY = irisCenter.y,
                                endY = irisCenter.y + irisRy
                            ),
                            startAngle = 16f,
                            sweepAngle = 148f,
                            useCenter = false,
                            topLeft = Offset(irisCenter.x - irisRx * 0.78f, irisCenter.y - irisRy * 0.78f),
                            size = Size(irisRx * 1.56f, irisRy * 1.56f),
                            style = Stroke(width = 1.9f * figUnit, cap = StrokeCap.Round)
                        )
                        drawOval(
                            color = Color(0xFF12042B).copy(alpha = goddessAlpha * 0.92f),
                            topLeft = Offset(irisCenter.x - irisRx * 0.40f, irisCenter.y - irisRy * 0.45f),
                            size = Size(irisRx * 0.80f, irisRy * 0.90f)
                        )
                        drawOval(
                            color = Color(0xFF200A4B).copy(alpha = goddessAlpha * 0.84f),
                            topLeft = irisTopLeft,
                            size = irisSize,
                            style = Stroke(width = 0.95.dp.toPx())
                        )
                        drawOval(
                            color = Color.White.copy(alpha = goddessAlpha * 0.98f),
                            topLeft = Offset(irisCenter.x - irisRx * 0.56f, irisCenter.y - irisRy * 0.52f),
                            size = Size(irisRx * 0.50f, irisRy * 0.38f)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = goddessAlpha * 0.94f),
                            radius = irisRx * 0.17f,
                            center = Offset(irisCenter.x + irisRx * 0.38f, irisCenter.y + irisRy * 0.38f)
                        )
                        drawCircle(
                            color = Color(0xFFE0FCFF).copy(alpha = goddessAlpha * 0.85f),
                            radius = irisRx * 0.11f,
                            center = Offset(irisCenter.x + irisRx * 0.42f, irisCenter.y - irisRy * 0.30f)
                        )
                    }

                    drawCircle(color = softBlush.copy(alpha = goddessAlpha * 0.48f), radius = 1.35f * figUnit, center = innerCorner)
                    val lowerLid = Path().apply {
                        moveTo(eCenter.x - dir * eW * 0.35f, eCenter.y + eH * 0.94f)
                        quadraticTo(eCenter.x + dir * eW * 0.52f, eCenter.y + eH * 0.86f, outerCorner.x, outerCorner.y)
                    }
                    drawPath(lowerLid, color = Color(0xFF4B2878).copy(alpha = goddessAlpha * 0.60f), style = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round))

                    val upperLash = Path().apply {
                        moveTo(innerCorner.x - dir * 0.3f * figUnit, innerCorner.y - 0.1f * figUnit)
                        cubicTo(
                            eCenter.x - dir * eW * 0.28f, eCenter.y - eH * 1.50f,
                            eCenter.x + dir * eW * 0.64f, eCenter.y - eH * 1.46f,
                            outerCorner.x + dir * 2.6f * figUnit, outerCorner.y - 2.3f * figUnit
                        )
                    }
                    drawPath(upperLash, color = Color(0xFF170633).copy(alpha = goddessAlpha), style = Stroke(width = 2.1.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(upperLash, color = cyan.copy(alpha = goddessAlpha * 0.48f), style = Stroke(width = 0.65.dp.toPx(), cap = StrokeCap.Round))

                    val lashFlick1 = Path().apply {
                        moveTo(outerCorner.x - dir * 0.5f * figUnit, outerCorner.y - 0.8f * figUnit)
                        quadraticTo(outerCorner.x + dir * 2.0f * figUnit, outerCorner.y - 2.0f * figUnit, outerCorner.x + dir * 3.8f * figUnit, outerCorner.y - 4.0f * figUnit)
                    }
                    val lashFlick2 = Path().apply {
                        moveTo(outerCorner.x - dir * 1.3f * figUnit, outerCorner.y - 1.4f * figUnit)
                        quadraticTo(outerCorner.x + dir * 1.0f * figUnit, outerCorner.y - 3.0f * figUnit, outerCorner.x + dir * 2.5f * figUnit, outerCorner.y - 4.7f * figUnit)
                    }
                    drawPath(lashFlick1, color = Color(0xFF170633).copy(alpha = goddessAlpha * 0.94f), style = Stroke(width = 1.25.dp.toPx(), cap = StrokeCap.Round))
                    drawPath(lashFlick2, color = Color(0xFF170633).copy(alpha = goddessAlpha * 0.80f), style = Stroke(width = 0.95.dp.toPx(), cap = StrokeCap.Round))

                    if (snapGlint > 0.02f) {
                        drawFourPointStar(
                            center = Offset(outerCorner.x + dir * 2.8f * figUnit, outerCorner.y - 2.8f * figUnit),
                            radius = 5.8f * figUnit * snapGlint,
                            rotationDeg = p * 75f * dir,
                            color = gold,
                            alpha = snapGlint * 0.92f
                        )
                    }
                }

                // 3h. Hime Side-Braids, Golden Star Hairpins, Forehead Wisps & Imperial Winged Empress Diadem Crown
                listOf(-1f, 1f).forEach { side ->
                    val sideBang = Path().apply {
                        moveTo(goddessCenter.x, goddessCenter.y - 44f * figUnit)
                        cubicTo(
                            goddessCenter.x + side * 22f * figUnit, goddessCenter.y - 42f * figUnit,
                            goddessCenter.x + side * 29f * figUnit, goddessCenter.y - 10f * figUnit,
                            goddessCenter.x + side * (24f * figUnit + hairSway * 0.36f), goddessCenter.y + 42f * figUnit
                        )
                        cubicTo(
                            goddessCenter.x + side * 18f * figUnit, goddessCenter.y + 14f * figUnit,
                            goddessCenter.x + side * 15f * figUnit, goddessCenter.y - 18f * figUnit,
                            goddessCenter.x, goddessCenter.y - 24f * figUnit
                        )
                        close()
                    }
                    drawPath(
                        path = sideBang,
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = goddessAlpha * 0.98f), hairMid.copy(alpha = goddessAlpha * 0.94f)),
                            startY = goddessCenter.y - 44f * figUnit,
                            endY = goddessCenter.y + 42f * figUnit
                        )
                    )
                    drawPath(sideBang, color = (if (side < 0) cyan else gold).copy(alpha = goddessAlpha * 0.56f), style = Stroke(width = 0.95.dp.toPx()))

                    // Golden star hairpin clipping the side hime lock
                    drawFourPointStar(
                        center = Offset(goddessCenter.x + side * 21f * figUnit, goddessCenter.y - 14f * figUnit),
                        radius = 4.0f * figUnit,
                        rotationDeg = 15f * side,
                        color = gold,
                        alpha = goddessAlpha * 0.96f
                    )

                    val innerWisp = Path().apply {
                        moveTo(goddessCenter.x + side * 1.5f * figUnit, goddessCenter.y - 36f * figUnit)
                        cubicTo(
                            goddessCenter.x + side * 7.8f * figUnit, goddessCenter.y - 28f * figUnit,
                            goddessCenter.x + side * 10.6f * figUnit, goddessCenter.y - 16f * figUnit,
                            goddessCenter.x + side * (12.5f * figUnit + hairSway * 0.12f), goddessCenter.y - 10f * figUnit
                        )
                        cubicTo(
                            goddessCenter.x + side * 7.5f * figUnit, goddessCenter.y - 17f * figUnit,
                            goddessCenter.x + side * 4.8f * figUnit, goddessCenter.y - 26f * figUnit,
                            goddessCenter.x, goddessCenter.y - 32f * figUnit
                        )
                        close()
                    }
                    drawPath(path = innerWisp, color = hairTop.copy(alpha = goddessAlpha * 0.92f))

                    // Curved Feathered Empress Tiara Wing
                    val crownWing = Path().apply {
                        moveTo(goddessCenter.x + side * 4f * figUnit, goddessCenter.y - 31f * figUnit)
                        quadraticTo(
                            goddessCenter.x + side * 19f * figUnit, goddessCenter.y - 49f * figUnit,
                            goddessCenter.x + side * 34f * figUnit, goddessCenter.y - 48f * figUnit
                        )
                        quadraticTo(
                            goddessCenter.x + side * 24f * figUnit, goddessCenter.y - 32f * figUnit,
                            goddessCenter.x + side * 16f * figUnit, goddessCenter.y - 25f * figUnit
                        )
                        close()
                    }
                    drawPath(crownWing, brush = Brush.linearGradient(listOf(gold.copy(alpha = goddessAlpha), cyan.copy(alpha = goddessAlpha * 0.94f), rose.copy(alpha = goddessAlpha * 0.85f))))
                    drawPath(crownWing, color = Color.White.copy(alpha = goddessAlpha * 0.92f), style = Stroke(width = 1.0.dp.toPx(), join = StrokeJoin.Round))
                }

                // Floating Sacred Crown Halo Arch + Forehead Empress Gem
                drawArc(
                    brush = Brush.horizontalGradient(listOf(cyan, gold, rose)),
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(goddessCenter.x - 24f * figUnit, goddessCenter.y - 58f * figUnit),
                    size = Size(48f * figUnit, 22f * figUnit),
                    alpha = goddessAlpha * 0.92f,
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
                drawFourPointStar(
                    center = Offset(goddessCenter.x, goddessCenter.y - 32f * figUnit),
                    radius = 8.4f * figUnit,
                    rotationDeg = p * 65f,
                    color = gold,
                    alpha = goddessAlpha
                )
                drawFourPointStar(
                    center = Offset(goddessCenter.x, goddessCenter.y - 15.5f * figUnit),
                    radius = 3.4f * figUnit,
                    rotationDeg = 0f,
                    color = cyan,
                    alpha = goddessAlpha * 0.96f
                )

                // 3i. Twin Summoned Supreme Resonance Orbs held above her Slender Hands
                val orbBloom = ((p - 0.34f) / 0.16f).coerceIn(0f, 1f)
                if (orbBloom > 0.02f) {
                    listOf(leftOrb to cyan, rightOrb to rose).forEachIndexed { oIdx, (oPos, oCol) ->
                        drawGoddessLotusCrest(
                            center = oPos,
                            radius = (20f + orbBloom * 5f) * figUnit,
                            rotationDeg = p * 360f * (if (oIdx == 0) 1f else -1f),
                            primaryColor = oCol,
                            secondaryColor = gold,
                            goldColor = gold,
                            alpha = goddessAlpha * orbBloom * 0.94f,
                            strokePx = 1.35.dp.toPx()
                        )
                        drawCircle(color = oCol.copy(alpha = goddessAlpha * orbBloom * 0.62f), radius = 14f * figUnit, center = oPos)
                        drawCircle(color = Color.White.copy(alpha = goddessAlpha * orbBloom), radius = 5.6f * figUnit, center = oPos)
                    }
                }

                // 4. STAGE 3: Twin Supreme Astral Beams blasting down & awakening Cursor + Trackpad (p = 0.45..0.96)
                if (p in 0.45f..0.97f) {
                    val beamT = ((p - 0.45f) / 0.52f).coerceIn(0f, 1f)
                    val reach = (beamT / 0.16f).coerceIn(0f, 1f)
                    val beamAlpha = sin(beamT * PI).toFloat() * 0.98f

                    listOf(
                        Triple(leftOrb, cursorPosPx, cyan),
                        Triple(rightOrb, padCenterPx, rose)
                    ).forEachIndexed { bIdx, (srcOrb, destPt, col) ->
                        val curDest = Offset(
                            srcOrb.x + (destPt.x - srcOrb.x) * reach,
                            srcOrb.y + (destPt.y - srcOrb.y) * reach
                        )
                        drawLightningEnergyBeam(
                            start = srcOrb,
                            end = curDest,
                            beamColor = col,
                            secondaryColor = gold,
                            beamWidthPx = 6.2.dp.toPx(),
                            phase = p * 4.6f + bIdx * 0.4f,
                            alpha = beamAlpha,
                            seed = tick * 23 + bIdx * 131
                        )
                        if (reach > 0.78f) {
                            val impactR = 36.dp.toPx() + 114.dp.toPx() * beamT
                            drawGoddessLotusCrest(
                                center = destPt,
                                radius = impactR,
                                rotationDeg = beamT * (if (bIdx == 0) 280f else -280f),
                                primaryColor = cyan,
                                secondaryColor = rose,
                                goldColor = gold,
                                alpha = beamAlpha * 0.96f,
                                strokePx = 1.75.dp.toPx()
                            )
                        }
                    }
                }
            }
        }

        // 5. Celestial 4-Point Stars & Glowing Iridescent Feathers Drifting Across the Supreme Sky
        for (i in 0 until 54) {
            val ang = (i * (360.0 / 54.0) + p * 115.0) * PI / 180.0
            val dist = 38.dp.toPx() + (i % 6) * 44.dp.toPx() + p * 185.dp.toPx()
            val sx = goddessCenter.x + cos(ang).toFloat() * dist
            val sy = goddessCenter.y + sin(ang).toFloat() * (dist * 0.62f)
            val col = when (i % 3) {
                0 -> cyan
                1 -> rose
                else -> gold
            }
            if (i % 3 == 0) {
                drawCelestialFeather(
                    center = Offset(sx, sy),
                    length = (10f + (i % 3) * 3f).dp.toPx(),
                    rotationDeg = p * 140f + i * 32f,
                    primaryColor = col,
                    secondaryColor = if (col == cyan) rose else cyan,
                    alpha = masterAlpha * 0.88f
                )
            } else {
                val r = (2.8f + (i % 3) * 1.35f).dp.toPx() * masterAlpha
                drawFourPointStar(
                    center = Offset(sx, sy),
                    radius = r,
                    rotationDeg = p * 250f + i * 24f,
                    color = col,
                    alpha = masterAlpha * 0.96f
                )
            }
        }
    }
}

@Composable
private fun CursorShockwaveOverlay(
    progress: Float,
    fxToken: Int,
    originPx: Offset,
    powerLevel: Float = 1f,
    cursorForm: Int = 1
) {
    val power = powerLevel.coerceIn(1f, 3f)
    val isGoddessBeam = cursorForm == 3
    val palette = shockwavePaletteForCharge(power, cursorForm == 2, cursorForm)

    Canvas(modifier = Modifier.fillMaxSize()) {
        val p = progress.coerceIn(0f, 1f)
        val powerBoost = (1f + (power - 1f) * 0.45f) * (if (isGoddessBeam) 1.15f else 1f)
        val tick = (p * (28f + power * 6f)).toInt() + fxToken * 67
        val ox = originPx.x.coerceIn(8f, size.width - 8f)
        val oy = originPx.y.coerceIn(8f, size.height - 8f)
        val origin = Offset(ox, oy)
        val screenDiag = hypot(size.width.toDouble(), size.height.toDouble()).toFloat()
        val maxWaveRadius = screenDiag * 1.15f

        // 1. Pure Atmospheric Lightning Flash around Origin
        val flashAlpha = exp(-p * (6.0f - power * 0.7f)).coerceIn(0f, 1f)
        if (flashAlpha > 0.02f) {
            if (power >= 1.5f || isGoddessBeam) {
                drawRect(
                    color = palette.primary.copy(alpha = flashAlpha * (0.09f + (power - 1.0f) * 0.06f))
                )
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = (flashAlpha * 0.88f * powerBoost).coerceAtMost(0.98f)),
                        palette.secondary.copy(alpha = (flashAlpha * 0.58f * powerBoost).coerceAtMost(0.90f)),
                        palette.primary.copy(alpha = (flashAlpha * 0.42f * powerBoost).coerceAtMost(0.82f)),
                        Color.Transparent
                    ),
                    center = origin,
                    radius = (maxWaveRadius * 0.58f).coerceAtLeast(80f)
                ),
                radius = (maxWaveRadius * 0.58f).coerceAtLeast(80f),
                center = origin
            )
        }

        // 2. Massive Expanding Triple-Harmonic Plasma & Lightning Shockwave Rings
        val leadRadius = (p * maxWaveRadius).coerceAtLeast(6.dp.toPx())
        val waveAlpha = (1f - p * 0.82f).coerceIn(0f, 1f)

        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color.Transparent,
                    palette.primary.copy(alpha = waveAlpha * 0.24f),
                    Color.White.copy(alpha = waveAlpha * 0.50f),
                    palette.secondary.copy(alpha = waveAlpha * 0.34f),
                    Color.Transparent
                ),
                center = origin,
                radius = (leadRadius + 54.dp.toPx() * powerBoost).coerceAtLeast(12f)
            ),
            radius = (leadRadius + 54.dp.toPx() * powerBoost).coerceAtLeast(12f),
            center = origin
        )

        drawCircle(
            color = palette.primary.copy(alpha = waveAlpha * 0.92f),
            radius = leadRadius,
            center = origin,
            style = Stroke(width = (5.8f * powerBoost * (1f - p * 0.42f)).dp.toPx())
        )
        drawCircle(
            color = Color.White.copy(alpha = waveAlpha * 0.94f),
            radius = leadRadius,
            center = origin,
            style = Stroke(width = (2.2f * powerBoost * (1f - p * 0.38f)).dp.toPx())
        )

        val arcSegs = if (isGoddessBeam || power >= 2.0f) 12 else 8
        for (seg in 0 until arcSegs) {
            val isPrimaryArc = seg % 2 == 0
            drawJaggedLightningArc(
                center = origin,
                radius = leadRadius,
                startAngleDeg = p * 120f * (if (isPrimaryArc) 1f else -1f) + seg * (360f / arcSegs),
                sweepAngleDeg = (360f / arcSegs) * 0.74f,
                segments = 6,
                jitterAmpPx = (10.5f * powerBoost * (1f - p * 0.30f)).dp.toPx(),
                boltColor = if (isPrimaryArc) palette.primary else palette.secondary,
                coreColor = if (isPrimaryArc) Color.White else palette.core,
                strokePx = (2.0f + (power - 1f) * 0.58f).dp.toPx(),
                alpha = waveAlpha * 0.95f,
                seed = tick * 19 + seg * 53,
                addBranch = seg % 2 == 0 || power >= 1.7f
            )
        }

        // Trailing Secondary & Tertiary Ion Pulse Rings + Counter-Rotating Sacred Crest
        if (p > 0.045f) {
            val p2 = ((p - 0.045f) / 0.955f).coerceIn(0f, 1f)
            val r2 = (p2 * maxWaveRadius * 0.90f).coerceAtLeast(4.dp.toPx())
            val alpha2 = (1f - p2).coerceIn(0f, 1f) * 0.92f
            drawCircle(
                color = palette.secondary.copy(alpha = alpha2),
                radius = r2,
                center = origin,
                style = Stroke(width = (4.0f * powerBoost * (1f - p2 * 0.38f)).dp.toPx())
            )
            if (p2 > 0.10f) {
                val p3 = ((p2 - 0.10f) / 0.90f).coerceIn(0f, 1f)
                drawCircle(
                    color = palette.core.copy(alpha = (1f - p3) * 0.68f),
                    radius = (p3 * maxWaveRadius * 0.76f).coerceAtLeast(4.dp.toPx()),
                    center = origin,
                    style = Stroke(width = (2.2f * powerBoost * (1f - p3 * 0.45f)).dp.toPx())
                )
            }
            if (p2 < 0.78f) {
                val crestR = (r2 * 0.48f).coerceAtLeast(12.dp.toPx())
                if (isGoddessBeam) {
                    drawGoddessLotusCrest(
                        center = origin,
                        radius = crestR,
                        rotationDeg = p * 210f,
                        primaryColor = palette.primary,
                        secondaryColor = palette.secondary,
                        goldColor = palette.core,
                        alpha = alpha2 * 0.88f,
                        strokePx = (1.75f * powerBoost).dp.toPx()
                    )
                } else {
                    drawRuneCircle(
                        center = origin,
                        radius = crestR,
                        rotationDeg = p * 230f,
                        primaryColor = palette.primary,
                        secondaryColor = palette.secondary,
                        alpha = alpha2 * 0.80f,
                        strokePx = (1.65f * powerBoost).dp.toPx()
                    )
                    drawRuneCircle(
                        center = origin,
                        radius = crestR * 0.64f,
                        rotationDeg = -p * 290f,
                        primaryColor = palette.secondary,
                        secondaryColor = palette.core,
                        alpha = alpha2 * 0.68f,
                        strokePx = (1.25f * powerBoost).dp.toPx()
                    )
                }
            }
        }

        // 3. Form-Specific Signature Ultimate Lightning Barrage (Upgraded across all 3 forms!)
        if (isGoddessBeam) {
            if (p < 0.90f) {
                val beamP = (p / 0.90f).coerceIn(0f, 1f)
                val extend = (beamP / 0.15f).coerceIn(0f, 1f)
                val easedExtend = 1f - (1f - extend) * (1f - extend)
                val beamAlpha = (1f - beamP * beamP).coerceIn(0f, 1f)
                val rayCount = 14 + ((power - 1f) * 3.5f).toInt()
                val rayMaxLen = maxWaveRadius * (1.02f + (power - 1f) * 0.18f) * easedExtend
                val spinAngle = p * 52f

                // Supreme Cosmic Eclipse Horizon Tint + Triple Eclipse Halo at origin
                val horizonFlash = (1f - (p / 0.45f).coerceIn(0f, 1f))
                if (horizonFlash > 0.01f) {
                    drawRect(color = Color(0xFF1A093E).copy(alpha = horizonFlash * 0.24f))
                }

                // 12-Petal Blooming Supreme Goddess Lotus Mandala + Counter-Rotating Seal
                val divineMandalaR = (44.dp.toPx() + 68.dp.toPx() * beamP) * powerBoost
                for (pet in 0 until 12) {
                    val petAng = (pet * 30.0 + p * 74.0) * PI / 180.0
                    val isMajor = pet % 2 == 0
                    val lenScale = if (isMajor) 1.24f else 0.92f
                    val petTip = Offset(
                        ox + cos(petAng).toFloat() * (divineMandalaR * lenScale),
                        oy + sin(petAng).toFloat() * (divineMandalaR * lenScale)
                    )
                    val sideA = petAng - 0.21
                    val sideB = petAng + 0.21
                    val ctrlR = divineMandalaR * (if (isMajor) 0.76f else 0.56f)
                    val petal = Path().apply {
                        moveTo(ox, oy)
                        quadraticTo(ox + cos(sideA).toFloat() * ctrlR, oy + sin(sideA).toFloat() * ctrlR, petTip.x, petTip.y)
                        quadraticTo(ox + cos(sideB).toFloat() * ctrlR, oy + sin(sideB).toFloat() * ctrlR, ox, oy)
                        close()
                    }
                    val pCol = when (pet % 3) {
                        0 -> palette.primary
                        1 -> palette.secondary
                        else -> palette.core
                    }
                    drawPath(petal, color = pCol.copy(alpha = beamAlpha * 0.22f))
                    drawPath(petal, color = pCol.copy(alpha = beamAlpha * 0.68f), style = Stroke(width = 1.25.dp.toPx()))
                }
                drawGoddessLotusCrest(
                    center = origin,
                    radius = divineMandalaR,
                    rotationDeg = -p * 265f,
                    primaryColor = palette.primary,
                    secondaryColor = palette.secondary,
                    goldColor = palette.core,
                    alpha = beamAlpha * 0.96f,
                    strokePx = 2.3.dp.toPx()
                )
                drawRuneCircle(
                    center = origin,
                    radius = divineMandalaR * 0.62f,
                    rotationDeg = p * 310f,
                    primaryColor = palette.secondary,
                    secondaryColor = palette.core,
                    alpha = beamAlpha * 0.84f,
                    strokePx = 1.4.dp.toPx()
                )
                drawCircle(
                    color = palette.core.copy(alpha = beamAlpha * 0.68f),
                    radius = divineMandalaR * 1.28f,
                    center = origin,
                    style = Stroke(width = 1.7.dp.toPx())
                )
                for (oIdx in 0 until 12) {
                    val oAng = (oIdx * 30.0 + p * 185.0) * PI / 180.0
                    val oPt = Offset(
                        ox + cos(oAng).toFloat() * (divineMandalaR * 1.28f),
                        oy + sin(oAng).toFloat() * (divineMandalaR * 1.28f)
                    )
                    drawFourPointStar(
                        center = oPt,
                        radius = (if (oIdx % 2 == 0) 5.2f else 3.4f).let { it * powerBoost }.dp.toPx(),
                        rotationDeg = p * 230f + oIdx * 30f,
                        color = if (oIdx % 2 == 0) palette.primary else palette.secondary,
                        alpha = beamAlpha * 0.98f
                    )
                }

                // Multi-Ray Tri-Color Supreme Lightning Energy Beams + Golden Filaments
                for (rIdx in 0 until rayCount) {
                    val angDeg = rIdx * (360.0 / rayCount) + fxToken * 19.0 + spinAngle
                    val angRad = angDeg * PI / 180.0
                    val isMajor = rIdx % 2 == 0
                    val lenNow = rayMaxLen * (if (isMajor) 1.0f else 0.82f)
                    val beamEnd = Offset(
                        ox + cos(angRad).toFloat() * lenNow,
                        oy + sin(angRad).toFloat() * lenNow
                    )
                    val rayPrimary = when (rIdx % 3) {
                        0 -> palette.primary
                        1 -> palette.secondary
                        else -> palette.core
                    }
                    val raySecondary = if (isMajor) palette.core else palette.primary
                    drawLightningEnergyBeam(
                        start = origin,
                        end = beamEnd,
                        beamColor = rayPrimary,
                        secondaryColor = raySecondary,
                        beamWidthPx = (if (isMajor) 6.2f else 4.0f).let { it * (0.94f + (power - 1f) * 0.26f) * (1f - beamP * 0.34f) }.dp.toPx(),
                        phase = p * 4.5f + rIdx * 0.18f,
                        alpha = beamAlpha,
                        seed = tick * 29 + rIdx * 83,
                        drawMachRings = true
                    )
                }

                // Descending Sky-to-Screen Goddess Judgment Thunderbolts + Constellation Impact Links
                val skyBoltCount = 8 + ((power - 1f) * 1.5f).toInt()
                val skyHits = ArrayList<Offset>(skyBoltCount)
                for (sIdx in 0 until skyBoltCount) {
                    val xFrac = (sIdx + 0.5f) / skyBoltCount.toFloat()
                    val xHit = size.width * xFrac + lightningJitter(fxToken + sIdx * 31) * 28.dp.toPx()
                    val yHit = (size.height * (0.34f + (sIdx % 3) * 0.22f)).coerceAtMost(size.height - 20f)
                    val hitPt = Offset(xHit, yHit)
                    skyHits.add(hitPt)
                    drawBranchedSkyBolt(
                        start = Offset(xHit + lightningJitter(sIdx * 17) * 24.dp.toPx(), -18f),
                        end = hitPt,
                        boltColor = if (sIdx % 2 == 0) palette.primary else palette.secondary,
                        coreColor = Color.White,
                        strokePx = 2.8.dp.toPx(),
                        jitterAmpPx = 20.dp.toPx(),
                        alpha = beamAlpha * 0.88f,
                        seed = tick * 19 + sIdx * 101,
                        spawnForks = true
                    )
                }
                for (cIdx in 0 until skyHits.size - 1) {
                    val a = skyHits[cIdx]
                    val b = skyHits[cIdx + 1]
                    drawLine(
                        color = palette.core.copy(alpha = beamAlpha * 0.42f),
                        start = a,
                        end = b,
                        strokeWidth = 1.3.dp.toPx()
                    )
                    drawFourPointStar(
                        center = a,
                        radius = 5.2.dp.toPx() * (1f - beamP * 0.35f),
                        rotationDeg = p * 180f + cIdx * 30f,
                        color = palette.core,
                        alpha = beamAlpha * 0.92f
                    )
                }
            }
        } else if (cursorForm == 2 && p < 0.82f) {
            // Form II Upgrade: Sovereign Imperial Octagon Mandala + Cross-Slash Energy Beams + Branched Bolts
            val boltP = (p / 0.82f).coerceIn(0f, 1f)
            val extend = (boltP / 0.20f).coerceIn(0f, 1f)
            val easedExtend = 1f - (1f - extend) * (1f - extend)
            val boltAlpha = (1f - boltP).coerceIn(0f, 1f) * 0.96f

            drawRuneCircle(
                center = origin,
                radius = (30.dp.toPx() + 48.dp.toPx() * boltP) * powerBoost,
                rotationDeg = -p * 260f,
                primaryColor = palette.primary,
                secondaryColor = palette.secondary,
                alpha = boltAlpha * 0.90f,
                strokePx = 1.9.dp.toPx()
            )
            // 4 Heavy Sovereign Imperial Energy Cross-Slash Beams
            val slashCount = if (power >= 2.0f) 6 else 4
            val slashLen = maxWaveRadius * (0.78f + (power - 1f) * 0.14f) * easedExtend
            for (s in 0 until slashCount) {
                val angRad = (s * (360.0 / slashCount) + 45.0 + fxToken * 15.0) * PI / 180.0
                drawLightningEnergyBeam(
                    start = origin,
                    end = Offset(ox + cos(angRad).toFloat() * slashLen, oy + sin(angRad).toFloat() * slashLen),
                    beamColor = if (s % 2 == 0) palette.primary else palette.secondary,
                    secondaryColor = palette.core,
                    beamWidthPx = (3.8f * (1f + (power - 1f) * 0.22f) * (1f - boltP * 0.35f)).dp.toPx(),
                    phase = p * 3.4f + s * 0.25f,
                    alpha = boltAlpha * 0.92f,
                    seed = tick * 23 + s * 67,
                    drawMachRings = s % 2 == 0
                )
            }
            val boltLen = (28.dp.toPx() + maxWaveRadius * (0.65f + (power - 1f) * 0.15f) * easedExtend)
            val boltCount = 18 + ((power - 1f) * 6f).toInt()
            for (k in 0 until boltCount) {
                val ang = (k * (360.0 / boltCount) + fxToken * 17.0) * PI / 180.0
                val endPt = Offset(ox + cos(ang).toFloat() * boltLen, oy + sin(ang).toFloat() * boltLen)
                val isPrimary = k % 2 == 0
                drawBranchedSkyBolt(
                    start = origin,
                    end = endPt,
                    boltColor = if (isPrimary) palette.primary else palette.secondary,
                    coreColor = if (isPrimary) Color.White else palette.core,
                    strokePx = (if (k % 3 == 0) 2.6f else 1.9f).let { it * (1f + (power - 1f) * 0.25f) }.dp.toPx(),
                    jitterAmpPx = (16f + (power - 1f) * 5f).dp.toPx(),
                    alpha = boltAlpha,
                    seed = tick * 17 + k * 79,
                    spawnForks = true
                )
            }
        } else if (p < 0.80f) {
            // Form I Upgrade: Storm Tempest Discharge + Cardinal Storm Rays + Radial Branched Thunderbolts
            val boltP = (p / 0.80f).coerceIn(0f, 1f)
            val extend = (boltP / 0.22f).coerceIn(0f, 1f)
            val easedExtend = 1f - (1f - extend) * (1f - extend)
            val boltLen = (26.dp.toPx() + maxWaveRadius * (0.64f + (power - 1f) * 0.15f) * easedExtend)
            val boltAlpha = (1f - boltP).coerceIn(0f, 1f) * 0.96f

            if (power >= 1.6f) {
                val cardinalLen = maxWaveRadius * 0.72f * easedExtend
                for (cIdx in 0 until 4) {
                    val angRad = (cIdx * 90.0 + p * 36.0) * PI / 180.0
                    drawLightningEnergyBeam(
                        start = origin,
                        end = Offset(ox + cos(angRad).toFloat() * cardinalLen, oy + sin(angRad).toFloat() * cardinalLen),
                        beamColor = if (cIdx % 2 == 0) palette.primary else palette.secondary,
                        secondaryColor = palette.core,
                        beamWidthPx = (3.2f * (1f - boltP * 0.35f)).dp.toPx(),
                        phase = p * 3.0f + cIdx * 0.3f,
                        alpha = boltAlpha * 0.84f,
                        seed = tick * 19 + cIdx * 43,
                        drawMachRings = false
                    )
                }
            }
            val boltCount = 18 + ((power - 1f) * 6f).toInt()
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
                    strokePx = (if (k % 3 == 0) 2.5f else 1.8f).let { it * (1f + (power - 1f) * 0.25f) }.dp.toPx(),
                    jitterAmpPx = (16f + (power - 1f) * 5f).dp.toPx(),
                    alpha = boltAlpha,
                    seed = tick * 17 + k * 79,
                    spawnForks = k % 2 == 0 || power >= 1.5f
                )
            }
        }

        // 4. High-Velocity 4-Point Starlight, Celestial Feathers (Form 3) & Plasma Shrapnel blasted outward
        val sparkAlpha = (1f - p).coerceIn(0f, 1f)
        if (isGoddessBeam) {
            val featherCount = 18 + ((power - 1f) * 4f).toInt()
            for (f in 0 until featherCount) {
                val fAng = (f * (360.0 / featherCount) + fxToken * 21.0 + p * 35.0) * PI / 180.0
                val fDist = (leadRadius * (0.34f + (f % 4) * 0.16f)).coerceAtLeast(16f)
                val fx = ox + cos(fAng).toFloat() * fDist
                val fy = oy + sin(fAng).toFloat() * fDist
                val fCol = when (f % 3) {
                    0 -> palette.primary
                    1 -> palette.secondary
                    else -> palette.core
                }
                drawCelestialFeather(
                    center = Offset(fx, fy),
                    length = (13.dp.toPx() + (f % 3) * 3.dp.toPx()) * (1f - p * 0.25f),
                    rotationDeg = (fAng * 180.0 / PI).toFloat() + p * 120f,
                    primaryColor = fCol,
                    secondaryColor = Color.White,
                    alpha = sparkAlpha * 0.90f
                )
            }
        }
        val sparkCount = (if (isGoddessBeam) 60 else 38) + ((power - 1f) * 16f).toInt()
        for (i in 0 until sparkCount) {
            val ang = (i * (360.0 / sparkCount) + fxToken * 29.0) * PI / 180.0
            val dist = (leadRadius * (0.40f + (i % 5) * 0.14f)).coerceAtLeast(10f)
            val sx = ox + cos(ang).toFloat() * dist
            val sy = oy + sin(ang).toFloat() * dist
            val col = when (i % 3) {
                0 -> palette.primary
                1 -> palette.secondary
                else -> palette.core
            }
            val r = (if (i % 3 == 0) 4.8.dp.toPx() else 3.0.dp.toPx()) * powerBoost.coerceAtMost(1.45f) * (1f - p * 0.40f)
            if (i % 2 == 0) {
                drawFourPointStar(
                    center = Offset(sx, sy),
                    radius = r,
                    rotationDeg = p * 210f + i * 25f,
                    color = col,
                    alpha = sparkAlpha * 0.96f
                )
            } else {
                drawCircle(color = col.copy(alpha = sparkAlpha * 0.50f), radius = r * 1.9f, center = Offset(sx, sy))
                drawCircle(color = Color.White.copy(alpha = sparkAlpha * 0.94f), radius = r * 0.65f, center = Offset(sx, sy))
            }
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
    cursorForm: Int = 1,
    isGoddessDomainActive: Boolean = true,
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
    onCycleCursorForm: () -> Unit = {},
    onToggleGoddessDomain: () -> Unit = {},
    onTriggerWarp: () -> Unit = {},
    onTriggerJudgmentSkill: (Float) -> Unit = {},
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
    val surfaceSparks = remember { mutableStateListOf<PadSurfaceSpark>() }
    var surfaceFrameMs by remember { mutableLongStateOf(SystemClock.uptimeMillis()) }
    var lastSparkEmitPos by remember { mutableStateOf<Offset?>(null) }
    var isSkillCharging by remember { mutableStateOf(false) }
    var skillCharge by remember { mutableFloatStateOf(0f) }
    var isJudgmentCharging by remember { mutableStateOf(false) }
    var judgmentCharge by remember { mutableFloatStateOf(0f) }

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
    val isFormTwo = cursorForm == 2
    val isFormThree = cursorForm == 3
    val formPalette = paletteForCursorForm(cursorForm)
    val accentPrimary = formPalette.primary
    val accentGold = formPalette.gold
    val accentSpark = formPalette.accent
    val paleCore = formPalette.paleCore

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
        }
    }

    val chargePalette = shockwavePaletteForCharge(skillCharge, isFormTwo, cursorForm)
    val shapeLabel = when {
        isSkillCharging && skillCharge >= 2.95f -> "MAX 300% ⚡ Release!"
        isSkillCharging && skillCharge >= 2.0f -> "SUPERCHARGE ${(skillCharge * 100).toInt()}% ⚡"
        isSkillCharging && skillCharge >= 1.0f -> "OVERCHARGE ${(skillCharge * 100).toInt()}% ⚡"
        isSkillCharging -> "Charging ⚡ ${(skillCharge * 100).toInt()}%"
        isHoldingNow -> when (cursorForm) {
            3 -> "Supreme Hold • Drag"
            2 -> "Sovereign Hold • Drag"
            else -> "Thunder Hold • Drag"
        }
        else -> when (cursorShape) {
            CursorShape.ARROW -> when (cursorForm) {
                3 -> "Supreme Goddess III"
                2 -> "Sovereign Pad II"
                else -> "Thunder Pad"
            }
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
                if (isFormThree) {
                    // Bespoke Form III Celestial Trackpad Materialization & Starlight Ascension
                    if (isAppearing) {
                        val scale = 0.48f + 0.52f * p
                        scaleX = scale
                        scaleY = scale
                        rotationY = (1f - p.coerceIn(0f, 1f)) * 22f
                        rotationX = (1f - p.coerceIn(0f, 1f)) * 16f
                        rotationZ = padDragTilt
                        translationY = (1f - p) * with(density) { -18.dp.toPx() }
                    } else {
                        val scale = 0.24f + 0.76f * p
                        scaleX = scale
                        scaleY = scale
                        rotationY = (1f - p.coerceIn(0f, 1f)) * -18f
                        rotationX = (1f - p.coerceIn(0f, 1f)) * -14f
                        rotationZ = padDragTilt
                        translationY = (1f - p) * with(density) { -26.dp.toPx() }
                    }
                } else {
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
            }
            .size(width = liveWidthDp.dp, height = liveHeightDp.dp)
            .shadow(if (isFormThree) 26.dp else if (isFormTwo) 22.dp else 18.dp, RoundedCornerShape(14.dp), ambientColor = accentPrimary, spotColor = accentGold)
            .clip(RoundedCornerShape(14.dp))
            .background(
                Brush.linearGradient(
                    colors = when {
                        isFormThree -> listOf(
                            Color(0xFF0C0322).copy(alpha = 0.95f),
                            Color(0xFF1F0947).copy(alpha = 0.93f),
                            Color(0xFF440F49).copy(alpha = 0.94f),
                            Color(0xFF110428).copy(alpha = 0.95f)
                        )
                        isFormTwo -> listOf(
                            Color(0xFF0D041A).copy(alpha = 0.94f),
                            Color(0xFF19082E).copy(alpha = 0.92f),
                            Color(0xFF230A1E).copy(alpha = 0.94f)
                        )
                        else -> listOf(
                            Color(0xFF061126).copy(alpha = 0.92f),
                            Color(0xFF0B1A34).copy(alpha = 0.90f),
                            Color(0xFF17182B).copy(alpha = 0.92f)
                        )
                    }
                )
            )
            .border(
                width = if (isFormThree) 2.0.dp else if (isFormTwo) 1.7.dp else 1.5.dp,
                brush = Brush.linearGradient(
                    colors = when {
                        isHoldingNow -> listOf(accentGold, accentPrimary, accentGold)
                        isFormThree -> listOf(accentPrimary, accentGold, accentSpark, accentGold, accentPrimary)
                        isFormTwo -> listOf(accentPrimary, accentGold, Color(0xFFFF1744), accentGold)
                        else -> listOf(accentPrimary, accentGold, accentPrimary)
                    }
                ),
                shape = RoundedCornerShape(14.dp)
            )
            .testTag("virtual_trackpad")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Draggable Header Bar with Form I/II/III Awakening Pill + - / + Size Controls + Close
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(31.dp)
                    .background(
                        Brush.horizontalGradient(
                            colors = when {
                                isFormThree -> listOf(
                                    Color(0xFF1C0940).copy(alpha = 0.97f),
                                    Color(0xFF2E1058).copy(alpha = 0.95f),
                                    Color(0xFF421040).copy(alpha = 0.97f)
                                )
                                isFormTwo -> listOf(
                                    Color(0xFF140526).copy(alpha = 0.97f),
                                    Color(0xFF230B38).copy(alpha = 0.95f),
                                    Color(0xFF2B0E22).copy(alpha = 0.97f)
                                )
                                else -> listOf(
                                    Color(0xFF07162E).copy(alpha = 0.96f),
                                    Color(0xFF111C38).copy(alpha = 0.94f),
                                    Color(0xFF1B1928).copy(alpha = 0.96f)
                                )
                            }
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
                        imageVector = if (cursorForm >= 2) Icons.Rounded.AutoAwesome else Icons.Rounded.Mouse,
                        contentDescription = null,
                        tint = if (isHoldingNow) accentGold else accentPrimary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = shapeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isHoldingNow) accentGold else if (cursorShape == CursorShape.ARROW) paleCore else accentPrimary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1
                    )
                }

                // Controls: Form Cycle Pill (I / II / III), Minus (-), Plus (+), Close
                Row(horizontalArrangement = Arrangement.spacedBy(3.5.dp), verticalAlignment = Alignment.CenterVertically) {
                    // VIP Form I -> II -> III Awakening Cycle Button
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .height(21.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(
                                Brush.horizontalGradient(
                                    colors = when (cursorForm) {
                                        3 -> listOf(Color(0xFF1B0944), Color(0xFF62144D))
                                        2 -> listOf(Color(0xFF3E0E66), Color(0xFF591032))
                                        else -> listOf(Color(0xFF0E294D), Color(0xFF282210))
                                    }
                                )
                            )
                            .border(
                                width = 1.dp,
                                brush = Brush.horizontalGradient(
                                    if (isFormThree) listOf(accentPrimary, accentGold, accentSpark) else listOf(accentPrimary, accentGold)
                                ),
                                shape = RoundedCornerShape(6.dp)
                            )
                            .clickable(onClick = onCycleCursorForm)
                            .padding(horizontal = 6.dp)
                            .testTag("trackpad_form_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = when (cursorForm) {
                                    3 -> "Switch to Form I"
                                    2 -> "Awaken Final Form III"
                                    else -> "Awaken Form II"
                                },
                                tint = accentGold,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = when (cursorForm) {
                                    3 -> "III"
                                    2 -> "II"
                                    else -> "I"
                                },
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 21.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isFormThree) Color(0xFF200B45) else if (isFormTwo) Color(0xFF220A38) else Color(0xFF0E2142))
                            .border(0.8.dp, accentPrimary.copy(alpha = 0.55f), RoundedCornerShape(5.dp))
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
                            tint = accentPrimary,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(width = 21.dp, height = 20.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .background(if (isFormThree) Color(0xFF3B1242) else Color(0xFF261C0E))
                            .border(0.8.dp, accentGold.copy(alpha = 0.65f), RoundedCornerShape(5.dp))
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
                            tint = accentGold,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(1.dp))
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(20.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(0.7.dp, accentGold.copy(alpha = 0.40f), RoundedCornerShape(4.dp))
                            .clickable(onClick = onHideTrackpad)
                            .testTag("trackpad_hide_button")
                    ) {
                        Icon(Icons.Rounded.Close, contentDescription = "Hide Trackpad", tint = paleCore, modifier = Modifier.size(12.dp))
                    }
                }
            }

            // Accent Divider Bar under Header (Upgraded across all 3 forms)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (isFormThree) 1.5.dp else 1.2.dp)
                    .background(
                        Brush.horizontalGradient(
                            when {
                                isFormThree -> listOf(accentPrimary.copy(alpha = 0.85f), accentGold.copy(alpha = 0.96f), accentSpark.copy(alpha = 0.92f), accentGold.copy(alpha = 0.96f), accentPrimary.copy(alpha = 0.85f))
                                isFormTwo -> listOf(accentPrimary.copy(alpha = 0.82f), accentGold.copy(alpha = 0.94f), accentSpark.copy(alpha = 0.88f), accentPrimary.copy(alpha = 0.82f))
                                else -> listOf(accentPrimary.copy(alpha = 0.80f), accentGold.copy(alpha = 0.92f), paleCore.copy(alpha = 0.85f), accentPrimary.copy(alpha = 0.80f))
                            }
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
                                colors = when {
                                    isHoldingNow && isFormThree -> listOf(Color(0xFF6B1659).copy(alpha = 0.94f), Color(0xFF280A4B).copy(alpha = 0.95f), Color(0xFF0E0422).copy(alpha = 0.97f))
                                    isHoldingNow && isFormTwo -> listOf(Color(0xFF471636).copy(alpha = 0.92f), Color(0xFF100420).copy(alpha = 0.96f))
                                    isHoldingNow -> listOf(Color(0xFF3A2A0E).copy(alpha = 0.90f), Color(0xFF0A162C).copy(alpha = 0.95f))
                                    isFormThree -> listOf(Color(0xFF39116E).copy(alpha = 0.92f), Color(0xFF1A073E).copy(alpha = 0.95f), Color(0xFF0A031D).copy(alpha = 0.97f))
                                    isFormTwo -> listOf(Color(0xFF280C4A).copy(alpha = 0.88f), Color(0xFF0A0316).copy(alpha = 0.95f))
                                    else -> listOf(Color(0xFF0D2850).copy(alpha = 0.86f), Color(0xFF050D1E).copy(alpha = 0.94f))
                                }
                            )
                        )
                        .border(
                            width = if (isHoldingNow) 1.5.dp else 1.dp,
                            brush = Brush.linearGradient(
                                colors = if (isHoldingNow) {
                                    listOf(accentGold, accentPrimary, accentGold)
                                } else {
                                    listOf(accentPrimary.copy(alpha = 0.70f), accentGold.copy(alpha = 0.60f))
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
                                    color = (if (useGold) accentGold else accentPrimary).copy(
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

                        // Form I VIP Storm Compass / Form II Imperial Crown-Octagram / Form III Goddess Celestial Astrolabe Crest Watermark
                        val padCenter = Offset(size.width * 0.5f, size.height * 0.5f)
                        if (isFormThree) {
                            val r = minOf(size.width, size.height) * 0.41f
                            // Inner cosmic nebula glow & double filigree frame
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        accentSpark.copy(alpha = 0.14f * padPulse),
                                        accentPrimary.copy(alpha = 0.09f * padPulse),
                                        Color.Transparent
                                    ),
                                    center = padCenter,
                                    radius = r * 1.45f
                                ),
                                radius = r * 1.45f,
                                center = padCenter
                            )
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(accentPrimary.copy(alpha = 0.24f), accentSpark.copy(alpha = 0.18f), accentGold.copy(alpha = 0.24f))
                                ),
                                topLeft = Offset(3.5.dp.toPx(), 3.5.dp.toPx()),
                                size = Size(size.width - 7.dp.toPx(), size.height - 7.dp.toPx()),
                                cornerRadius = CornerRadius(7.dp.toPx(), 7.dp.toPx()),
                                style = Stroke(width = 1.15.dp.toPx())
                            )
                            // 12-Petal Translucent Supreme Astrolabe Blossom
                            for (pet in 0 until 12) {
                                val petAng = (pet * 30.0 + padCycle * 2.4f) * PI / 180.0
                                val tipDist = r * (if (pet % 2 == 0) 0.95f else 0.72f)
                                val pTip = Offset(padCenter.x + cos(petAng).toFloat() * tipDist, padCenter.y + sin(petAng).toFloat() * tipDist)
                                val ctrlR = tipDist * 0.56f
                                val pPath = Path().apply {
                                    moveTo(padCenter.x, padCenter.y)
                                    quadraticTo(padCenter.x + cos(petAng - 0.19).toFloat() * ctrlR, padCenter.y + sin(petAng - 0.19).toFloat() * ctrlR, pTip.x, pTip.y)
                                    quadraticTo(padCenter.x + cos(petAng + 0.19).toFloat() * ctrlR, padCenter.y + sin(petAng + 0.19).toFloat() * ctrlR, padCenter.x, padCenter.y)
                                    close()
                                }
                                drawPath(pPath, color = (if (pet % 2 == 0) accentPrimary else accentSpark).copy(alpha = 0.08f * padPulse))
                                drawPath(pPath, color = accentGold.copy(alpha = 0.22f * padPulse), style = Stroke(width = 0.75.dp.toPx()))
                            }
                            drawGoddessLotusCrest(
                                center = padCenter,
                                radius = r,
                                rotationDeg = padCycle * 3.6f,
                                primaryColor = accentPrimary,
                                secondaryColor = accentSpark,
                                goldColor = accentGold,
                                alpha = 0.48f * padPulse,
                                strokePx = 1.3.dp.toPx()
                            )
                            drawRuneCircle(
                                center = padCenter,
                                radius = r * 0.62f,
                                rotationDeg = -padCycle * 5.4f,
                                primaryColor = accentSpark,
                                secondaryColor = accentGold,
                                alpha = 0.34f * padPulse,
                                strokePx = 1.05.dp.toPx()
                            )
                            // 8-Star Sacred Constellation Web
                            val orbList = ArrayList<Offset>(8)
                            for (orb in 0 until 8) {
                                val orbAng = (padCycle * 3.6f + orb * 45f) * PI / 180.0
                                val orbPt = Offset(
                                    padCenter.x + cos(orbAng).toFloat() * (r * 0.96f),
                                    padCenter.y + sin(orbAng).toFloat() * (r * 0.96f)
                                )
                                orbList.add(orbPt)
                            }
                            for (orb in 0 until 8) {
                                val pA = orbList[orb]
                                val pB = orbList[(orb + 3) % 8]
                                val pNext = orbList[(orb + 1) % 8]
                                drawLine(
                                    color = accentGold.copy(alpha = 0.20f * padPulse),
                                    start = pA,
                                    end = pB,
                                    strokeWidth = 0.75.dp.toPx()
                                )
                                drawLine(
                                    color = accentPrimary.copy(alpha = 0.14f * padPulse),
                                    start = pA,
                                    end = pNext,
                                    strokeWidth = 0.65.dp.toPx()
                                )
                                drawFourPointStar(
                                    center = pA,
                                    radius = if (orb % 2 == 0) 4.4.dp.toPx() else 3.0.dp.toPx(),
                                    rotationDeg = -padCycle * 7.2f + orb * 22.5f,
                                    color = when (orb % 3) {
                                        0 -> accentPrimary
                                        1 -> accentGold
                                        else -> accentSpark
                                    },
                                    alpha = 0.64f * padPulse
                                )
                            }
                        } else if (isFormTwo) {
                            val r = minOf(size.width, size.height) * 0.32f
                            drawRuneCircle(
                                center = padCenter,
                                radius = r,
                                rotationDeg = padCycle * 3.6f,
                                primaryColor = accentPrimary,
                                secondaryColor = accentGold,
                                alpha = 0.36f * padPulse,
                                strokePx = 1.25.dp.toPx()
                            )
                            drawRuneCircle(
                                center = padCenter,
                                radius = r * 0.68f,
                                rotationDeg = -padCycle * 4.8f,
                                primaryColor = accentSpark,
                                secondaryColor = accentGold,
                                alpha = 0.28f * padPulse,
                                strokePx = 1.0.dp.toPx()
                            )
                            val starR = r * 0.54f
                            val starInner = starR * 0.25f
                            val crest = Path().apply {
                                moveTo(padCenter.x, padCenter.y - starR)
                                lineTo(padCenter.x + starInner, padCenter.y - starInner)
                                lineTo(padCenter.x + starR, padCenter.y)
                                lineTo(padCenter.x + starInner, padCenter.y + starInner)
                                lineTo(padCenter.x, padCenter.y + starR)
                                lineTo(padCenter.x - starInner, padCenter.y + starInner)
                                lineTo(padCenter.x - starR, padCenter.y)
                                lineTo(padCenter.x - starInner, padCenter.y - starInner)
                                close()
                            }
                            drawPath(crest, color = accentGold.copy(alpha = 0.32f * padPulse))
                            drawPath(crest, color = accentSpark.copy(alpha = 0.24f * padPulse), style = Stroke(width = 0.85.dp.toPx()))
                            for (orb in 0 until 4) {
                                val orbAng = (padCycle * 4.2f + orb * 90f) * PI / 180.0
                                val orbPt = Offset(
                                    padCenter.x + cos(orbAng).toFloat() * (r * 0.94f),
                                    padCenter.y + sin(orbAng).toFloat() * (r * 0.94f)
                                )
                                drawFourPointStar(
                                    center = orbPt,
                                    radius = 3.2.dp.toPx(),
                                    rotationDeg = padCycle * 6f + orb * 45f,
                                    color = if (orb % 2 == 0) accentSpark else accentGold,
                                    alpha = 0.44f * padPulse
                                )
                            }
                        } else {
                            // Form I VIP Upgrade: 8-Point Storm Compass + Dual Orbital Arcs + Compass Nodes
                            val r = minOf(size.width, size.height) * 0.28f
                            drawRuneCircle(
                                center = padCenter,
                                radius = r,
                                rotationDeg = padCycle * 3.0f,
                                primaryColor = accentPrimary,
                                secondaryColor = accentGold,
                                alpha = 0.26f * padPulse,
                                strokePx = 1.05.dp.toPx()
                            )
                            val compassR = r * 0.62f
                            drawLine(
                                color = accentPrimary.copy(alpha = 0.24f * padPulse),
                                start = Offset(padCenter.x - compassR, padCenter.y),
                                end = Offset(padCenter.x + compassR, padCenter.y),
                                strokeWidth = 1.0.dp.toPx()
                            )
                            drawLine(
                                color = accentGold.copy(alpha = 0.24f * padPulse),
                                start = Offset(padCenter.x, padCenter.y - compassR),
                                end = Offset(padCenter.x, padCenter.y + compassR),
                                strokeWidth = 1.0.dp.toPx()
                            )
                            drawFourPointStar(
                                center = padCenter,
                                radius = r * 0.30f,
                                rotationDeg = -padCycle * 2.4f,
                                color = accentPrimary,
                                alpha = 0.28f * padPulse
                            )
                            for (orb in 0 until 4) {
                                val orbAng = (padCycle * 3.6f + orb * 90f) * PI / 180.0
                                val orbPt = Offset(
                                    padCenter.x + cos(orbAng).toFloat() * (r * 0.96f),
                                    padCenter.y + sin(orbAng).toFloat() * (r * 0.96f)
                                )
                                drawCircle(
                                    color = (if (orb % 2 == 0) accentPrimary else accentGold).copy(alpha = 0.38f * padPulse),
                                    radius = 2.4.dp.toPx(),
                                    center = orbPt
                                )
                            }
                        }

                        // Liquid electric finger wake ripples on the pad surface
                        if (animationsEnabled && surfaceSparks.isNotEmpty()) {
                            val nowMs = surfaceFrameMs
                            surfaceSparks.forEach { sp ->
                                val t = ((nowMs - sp.bornAtMs).toFloat() / 380f).coerceIn(0f, 1f)
                                val a = (1f - t) * 0.74f
                                val col = if (isFormThree) (if (sp.isBlue) accentPrimary else accentSpark) else if (sp.isBlue) accentPrimary else accentGold
                                drawCircle(
                                    color = col.copy(alpha = a),
                                    radius = (sp.radius * (0.4f + t * 1.45f)).dp.toPx(),
                                    center = Offset(sp.x, sp.y),
                                    style = Stroke(width = 1.25.dp.toPx() * (1f - t * 0.5f))
                                )
                                if (isFormThree) {
                                    drawFourPointStar(
                                        center = Offset(sp.x, sp.y),
                                        radius = (sp.radius * 0.45f * (1f - t * 0.4f)).dp.toPx(),
                                        rotationDeg = t * 160f,
                                        color = accentGold,
                                        alpha = a * 0.85f
                                    )
                                }
                            }
                        }

                        // Active finger lightning aura inside the touchpad surface (+ 6-Bolt Prism Vortex in Form III)
                        val touchPt = activeTouchPos
                        if (animationsEnabled && touchPt != null) {
                            val padTick = (padCycle * 15f).toInt()
                            val auraR = if (isFormThree) 38.dp.toPx() else 30.dp.toPx()
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = if (isFormThree) listOf(
                                        Color.White.copy(alpha = 0.28f),
                                        accentPrimary.copy(alpha = 0.36f),
                                        accentSpark.copy(alpha = 0.26f),
                                        accentGold.copy(alpha = 0.16f),
                                        Color.Transparent
                                    ) else listOf(
                                        accentPrimary.copy(alpha = 0.36f),
                                        accentGold.copy(alpha = 0.20f),
                                        Color.Transparent
                                    ),
                                    center = touchPt,
                                    radius = auraR
                                ),
                                radius = auraR,
                                center = touchPt
                            )
                            if (isFormThree) {
                                drawGoddessLotusCrest(
                                    center = touchPt,
                                    radius = 18.dp.toPx(),
                                    rotationDeg = padCycle * 9f,
                                    primaryColor = accentPrimary,
                                    secondaryColor = accentSpark,
                                    goldColor = accentGold,
                                    alpha = 0.72f,
                                    strokePx = 1.0.dp.toPx()
                                )
                            }
                            val touchBoltCount = if (isFormThree) 6 else 4
                            for (a in 0 until touchBoltCount) {
                                val ang = (padCycle * 7f + a * (360f / touchBoltCount)) * PI / 180.0
                                val bCol = when {
                                    isFormThree -> when (a % 3) {
                                        0 -> accentPrimary
                                        1 -> accentGold
                                        else -> accentSpark
                                    }
                                    a % 2 == 0 -> accentPrimary
                                    else -> accentGold
                                }
                                drawRadialStrikeBolt(
                                    origin = touchPt,
                                    angleRad = ang,
                                    length = if (isFormThree) 24.dp.toPx() else 20.dp.toPx(),
                                    jitterAmpPx = 2.9.dp.toPx(),
                                    boltColor = bCol,
                                    coreColor = if (a % 2 == 0) accentSpark else paleCore,
                                    strokePx = 1.2.dp.toPx(),
                                    alpha = 0.94f,
                                    seed = padTick * 11 + a * 43
                                )
                            }
                        }
                    }
                    Text(
                        text = if (isHoldingNow) "HOLD ACTIVE • Slide to drag" else "Slide • Tap click • Hold drag",
                        fontSize = 9.sp,
                        fontWeight = if (isHoldingNow) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isHoldingNow) accentGold else paleCore.copy(alpha = 0.58f),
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
                        .background(
                            when {
                                isFormThree -> Color(0xFF230C4A).copy(alpha = 0.90f)
                                isFormTwo -> Color(0xFF1E0836).copy(alpha = 0.88f)
                                else -> Color(0xFF0A1C3A).copy(alpha = 0.85f)
                            }
                        )
                        .border(
                            width = 1.dp,
                            brush = Brush.verticalGradient(listOf(accentPrimary.copy(alpha = 0.68f), accentGold.copy(alpha = 0.68f))),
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
                    Icon(Icons.Rounded.SwapVert, contentDescription = "Scroll", tint = accentGold, modifier = Modifier.size(15.dp))
                }
            }

            // Bottom Left / Thunder Skill / Drag-Lock / Right Click Buttons + Resize Handle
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
                                when {
                                    isFormThree -> listOf(Color(0xFF1E0D4D).copy(alpha = 0.95f), Color(0xFF341261).copy(alpha = 0.93f))
                                    isFormTwo -> listOf(Color(0xFF230A3D).copy(alpha = 0.94f), Color(0xFF330C4F).copy(alpha = 0.92f))
                                    else -> listOf(Color(0xFF0B2447).copy(alpha = 0.94f), Color(0xFF0E2C56).copy(alpha = 0.92f))
                                }
                            )
                        )
                        .border(1.dp, if (leftBtnPressed) accentGold else accentPrimary.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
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
                    Text("Left", style = MaterialTheme.typography.labelSmall, color = accentPrimary, fontWeight = FontWeight.SemiBold)
                }

                // Thunder Shockwave Skill Button (Silent charge 0..100%..300% + release blast!)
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
                        .background((if (isFormThree) Color(0xFF210A42) else if (isFormTwo) Color(0xFF1A072E) else Color(0xFF09162D)).copy(alpha = 0.95f))
                        .border(
                            width = if (isSkillReady) 1.7.dp else 1.dp,
                            brush = Brush.horizontalGradient(
                                colors = if (isSkillCharging) {
                                    listOf(chargePalette.primary, chargePalette.core, chargePalette.secondary)
                                } else {
                                    listOf(accentPrimary, accentGold)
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
                            tint = if (isSkillCharging) chargePalette.core else accentPrimary,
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
                            color = if (isSkillCharging) Color.White else accentGold,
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
                            if (isDragClickHeld) accentGold.copy(alpha = 0.25f)
                            else (if (isFormThree) Color(0xFF280D48) else if (isFormTwo) Color(0xFF1F0A33) else Color(0xFF0D1B35)).copy(alpha = 0.85f)
                        )
                        .border(
                            width = 1.dp,
                            color = if (isDragClickHeld) accentGold else accentPrimary.copy(alpha = 0.35f),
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
                        tint = if (isDragClickHeld) accentGold else paleCore,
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
                                when {
                                    isFormThree -> listOf(Color(0xFF420D3A).copy(alpha = 0.95f), Color(0xFF3E2614).copy(alpha = 0.93f))
                                    isFormTwo -> listOf(Color(0xFF360B22).copy(alpha = 0.94f), Color(0xFF33210D).copy(alpha = 0.92f))
                                    else -> listOf(Color(0xFF241D0F).copy(alpha = 0.94f), Color(0xFF2D2310).copy(alpha = 0.92f))
                                }
                            )
                        )
                        .border(1.dp, accentGold.copy(alpha = 0.65f), RoundedCornerShape(8.dp))
                        .clickable(onClick = onRightClick)
                        .testTag("trackpad_right_click")
                ) {
                    Text("Right", style = MaterialTheme.typography.labelSmall, color = accentGold, fontWeight = FontWeight.SemiBold)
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
                        Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(accentPrimary.copy(alpha = 0.85f)))
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(accentPrimary.copy(alpha = 0.85f)))
                            Box(modifier = Modifier.size(4.dp).clip(CircleShape).background(accentGold))
                        }
                    }
                }
            }

            // Exclusive Form III Command Strip (Skill 2: Starfall Judgment, Domain Toggle, Celestial Warp)
            // Strictly hidden in Forms I & II.
            if (isFormThree) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (liveHeightDp < 148f) 22.dp else 25.dp)
                        .padding(start = 6.dp, end = 6.dp, bottom = 4.dp)
                ) {
                    // Exclusive Skill 2: Celestial Starfall Judgment (Tap for 1.0x or Hold to charge up to 2.0x)
                    val isJudgmentOverdrive = isJudgmentCharging && judgmentCharge >= 1.45f
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.32f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(
                                        Color(0xFF280B4D).copy(alpha = 0.96f),
                                        Color(0xFF531347).copy(alpha = 0.96f)
                                    )
                                )
                            )
                            .border(
                                width = if (isJudgmentCharging) 1.35.dp else 1.dp,
                                brush = Brush.horizontalGradient(
                                    if (isJudgmentOverdrive) listOf(Color.White, accentGold, accentSpark)
                                    else listOf(accentGold, accentSpark, accentPrimary)
                                ),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    isJudgmentCharging = true
                                    judgmentCharge = 1.0f
                                    val startMs = SystemClock.uptimeMillis()
                                    var notifiedTier2 = false
                                    val job = trackpadScope.launch {
                                        while (true) {
                                            val elapsed = (SystemClock.uptimeMillis() - startMs).toFloat()
                                            val charge = if (elapsed <= 200f) {
                                                1.0f
                                            } else {
                                                (1.0f + (elapsed - 200f) / 850f).coerceIn(1.0f, 2.0f)
                                            }
                                            judgmentCharge = charge
                                            if (charge >= 1.98f && !notifiedTier2) {
                                                notifiedTier2 = true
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
                                        val finalP = judgmentCharge.coerceIn(1.0f, 2.0f)
                                        isJudgmentCharging = false
                                        judgmentCharge = 0f
                                        onTriggerJudgmentSkill(finalP)
                                    }
                                }
                            }
                            .testTag("trackpad_form3_skill2")
                    ) {
                        if (isJudgmentCharging) {
                            val barFrac = (judgmentCharge - 1f).coerceIn(0.08f, 1f)
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(barFrac)
                                    .align(Alignment.CenterStart)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(
                                                accentGold.copy(alpha = 0.45f),
                                                accentSpark.copy(alpha = 0.65f)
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
                                contentDescription = "Starfall Judgment Skill",
                                tint = if (isJudgmentOverdrive) Color.White else accentGold,
                                modifier = Modifier.size(11.dp)
                            )
                            Text(
                                text = when {
                                    isJudgmentCharging && judgmentCharge >= 1.95f -> "200%!"
                                    isJudgmentCharging -> "${(judgmentCharge * 100).toInt()}%"
                                    else -> "Starfall"
                                },
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                        }
                    }

                    // Exclusive Feature 1: Goddess Celestial Domain & Chain-Lightning Arcs Toggle
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1.05f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                if (isGoddessDomainActive) {
                                    Brush.horizontalGradient(listOf(Color(0xFF142A4C), Color(0xFF33145C)))
                                } else {
                                    Brush.horizontalGradient(listOf(Color(0xFF1A0A32), Color(0xFF1A0A32)))
                                }
                            )
                            .border(
                                width = 1.dp,
                                color = if (isGoddessDomainActive) accentPrimary else accentPrimary.copy(alpha = 0.35f),
                                shape = RoundedCornerShape(7.dp)
                            )
                            .clickable(onClick = onToggleGoddessDomain)
                            .testTag("trackpad_form3_domain_toggle")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = "Toggle Celestial Domain",
                                tint = if (isGoddessDomainActive) accentPrimary else TextMuted,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = if (isGoddessDomainActive) "Domain" else "Aura Off",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isGoddessDomainActive) paleCore else TextMuted,
                                maxLines = 1
                            )
                        }
                    }

                    // Exclusive Feature 2: Instant Celestial Lightning Warp Teleport
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(0.90f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(7.dp))
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF2E125E), Color(0xFF47124C))
                                )
                            )
                            .border(1.dp, accentSpark.copy(alpha = 0.78f), RoundedCornerShape(7.dp))
                            .clickable(onClick = onTriggerWarp)
                            .testTag("trackpad_form3_warp")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NearMe,
                                contentDescription = "Celestial Lightning Warp",
                                tint = accentSpark,
                                modifier = Modifier.size(10.dp)
                            )
                            Text(
                                text = "Warp",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentGold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Animated Perimeter Lightning Arcs + Ambient Energy Sheen + Corner Corona Sparks on Trackpad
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

                // Ambient periodic diagonal shimmer sweep across the glass card
                val idleSweepPhase = (padCycle % 33.3f) / 33.3f
                val activeSweepNorm = if (presence in 0.08f..0.98f) {
                    ((presence - 0.08f) / 0.90f).coerceIn(0f, 1f)
                } else idleSweepPhase
                val sweepAlpha = if (presence in 0.08f..0.98f) 0.45f else (sin(idleSweepPhase * PI).toFloat() * 0.14f)
                val sweepX = if (isAppearing || presence >= 0.98f) (w + 48.dp.toPx()) * activeSweepNorm - 24.dp.toPx() else w * (1f - activeSweepNorm)
                if (sweepAlpha > 0.01f) {
                    drawLine(
                        brush = Brush.linearGradient(
                            colors = listOf(Color.Transparent, accentPrimary.copy(alpha = sweepAlpha * 0.65f), paleCore.copy(alpha = sweepAlpha), Color.Transparent),
                            start = Offset(sweepX - 36.dp.toPx(), 0f),
                            end = Offset(sweepX + 36.dp.toPx(), h)
                        ),
                        start = Offset(sweepX - 24.dp.toPx(), 0f),
                        end = Offset(sweepX + 24.dp.toPx(), h),
                        strokeWidth = 34.dp.toPx()
                    )
                }

                // Luminous 4-corner electric corona nodes (+ Celestial Goddess Corner Filigree Brackets in Form III)
                val padCorners = listOf(
                    Offset(3.dp.toPx(), 3.dp.toPx()),
                    Offset(w - 3.dp.toPx(), 3.dp.toPx()),
                    Offset(w - 3.dp.toPx(), h - 3.dp.toPx()),
                    Offset(3.dp.toPx(), h - 3.dp.toPx())
                )
                padCorners.forEachIndexed { idx, cornerPt ->
                    val cornerCol = when {
                        isSkillCharging -> chargePalette.primary
                        isFormThree -> when (idx % 3) {
                            0 -> accentPrimary
                            1 -> accentGold
                            else -> accentSpark
                        }
                        idx % 2 == 0 -> accentPrimary
                        else -> accentGold
                    }
                    val rNode = (if (isFormThree) 4.8.dp.toPx() else if (isFormTwo || isSkillCharging) 3.6.dp.toPx() else 2.6.dp.toPx()) * padPulse
                    if (isFormThree) {
                        val sx = if (idx == 0 || idx == 3) 1f else -1f
                        val sy = if (idx == 0 || idx == 1) 1f else -1f
                        val cInset = 1.8.dp.toPx()
                        val bLen = 16.dp.toPx()
                        val bx = if (sx > 0) cInset else w - cInset
                        val by = if (sy > 0) cInset else h - cInset
                        val bracket = Path().apply {
                            moveTo(bx + sx * bLen, by)
                            lineTo(bx, by)
                            lineTo(bx, by + sy * bLen)
                        }
                        val innerBracket = Path().apply {
                            moveTo(bx + sx * (bLen * 0.65f), by + sy * 3.dp.toPx())
                            lineTo(bx + sx * 3.dp.toPx(), by + sy * 3.dp.toPx())
                            lineTo(bx + sx * 3.dp.toPx(), by + sy * (bLen * 0.65f))
                        }
                        drawPath(bracket, color = accentGold.copy(alpha = 0.88f * padPulse), style = Stroke(width = 1.7.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawPath(innerBracket, color = accentPrimary.copy(alpha = 0.72f * padPulse), style = Stroke(width = 1.05.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                        drawFourPointStar(
                            center = cornerPt,
                            radius = rNode,
                            rotationDeg = padCycle * 3.6f + idx * 45f,
                            color = cornerCol,
                            alpha = 0.98f
                        )
                    } else {
                        drawCircle(color = cornerCol.copy(alpha = 0.36f), radius = rNode * 1.9f, center = cornerPt)
                        drawCircle(color = Color.White.copy(alpha = 0.85f), radius = rNode * 0.55f, center = cornerPt)
                    }
                }

                val perimeterArcCount = if (isFormThree) 7 else 4
                for (arcIdx in 0 until perimeterArcCount) {
                    val isPrimary = arcIdx % 2 == 0
                    val dir = if (isPrimary) 1f else -1f
                    val baseOffset = (padCycle / 100f) * perimeter * dir + arcIdx * (perimeter / perimeterArcCount.toFloat())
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
                    val boltColor = when {
                        isSkillCharging -> if (isPrimary) chargePalette.primary else chargePalette.secondary
                        isFormThree -> when (arcIdx % 3) {
                            0 -> accentPrimary
                            1 -> accentGold
                            else -> accentSpark
                        }
                        isFormTwo && arcIdx == 3 -> Color(0xFFFF1744)
                        isPrimary -> accentPrimary
                        else -> accentGold
                    }
                    val coreColor = if (isSkillCharging) chargePalette.core else if (isFormThree) paleCore else if (isPrimary) accentSpark else paleCore
                    val alpha = (0.74f + if (isHoldingNow || isSkillCharging || isFormThree) 0.25f else 0f) * padPulse
                    drawPath(path, color = boltColor.copy(alpha = alpha * 0.32f), style = Stroke(width = 4.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = boltColor.copy(alpha = alpha * 0.94f), style = Stroke(width = 1.45.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                    drawPath(path, color = coreColor.copy(alpha = alpha * 0.96f), style = Stroke(width = 0.6.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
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

internal fun lightningJitter(seed: Int): Float {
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
    skillCharge: Float = 0f,
    cursorForm: Int = 1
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

    // Track active movement smoothly across ALL cursor shapes
    LaunchedEffect(xPx, yPx, animationsEnabled, cursorForm) {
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
            if (wakePoints.size > 26) wakePoints.removeAt(0)
        }
        if (dist >= 8.0f) {
            lastEmitX = xPx
            lastEmitY = yPx
            val palette = when (cursorForm) {
                3 -> listOf(Color(0xFF00F5FF), Color(0xFFFFE066), Color(0xFFFF4ECD), Color(0xFFFFFFFF), Color(0xFFBA68FF))
                2 -> listOf(Color(0xFFD500F9), Color(0xFFFFD740), Color(0xFFFF1744), Color(0xFFFFF5E1), Color(0xFFE040FB))
                else -> listOf(Color(0xFF00E5FF), RoyalGold, HydroCyan, Color(0xFFFFD54F), PneumaIce)
            }
            val color = palette[particles.size % palette.size]
            val kind = when (particles.size % 4) {
                0 -> ParticleKind.LIGHTNING_ARC
                1 -> ParticleKind.FOUR_POINT_STAR
                2 -> if (cursorForm >= 2) ParticleKind.FOUR_POINT_STAR else ParticleKind.HYDRO_DROPLET
                else -> ParticleKind.RING_SPARK
            }
            val driftAngle = atan2(velY.toDouble(), velX.toDouble()) + PI + ((particles.size % 5) - 2) * 0.44
            val driftSpeed = (0.42f + (speedNow * 0.04f)).coerceAtMost(1.75f)
            particles.add(
                HydroTrailParticle(
                    x = xPx + 3f,
                    y = yPx + 5f,
                    vx = cos(driftAngle).toFloat() * driftSpeed,
                    vy = sin(driftAngle).toFloat() * driftSpeed - 0.10f,
                    radius = when (kind) {
                        ParticleKind.LIGHTNING_ARC -> when (cursorForm) {
                            3 -> 6.4f
                            2 -> 5.6f
                            else -> 5.2f
                        }
                        ParticleKind.FOUR_POINT_STAR -> when (cursorForm) {
                            3 -> 5.8f
                            2 -> 5.1f
                            else -> 4.6f
                        }
                        else -> 3.6f
                    },
                    color = color,
                    bornAtMs = now,
                    lifeMs = when (cursorForm) {
                        3 -> 680L
                        2 -> 590L
                        else -> 540L
                    },
                    kind = kind,
                    spinDeg = (particles.size * 47) % 360f
                )
            )
            if (particles.size > 40) particles.removeAt(0)
        }
        delay(135L)
        isActivelyMoving = false
    }

    // Thunder strike click burst: Form I (Blue-Gold), Form II (Violet-Crimson-Gold), Form III (Supreme Cyan-Gold-Sakura)
    LaunchedEffect(rippleToken, cursorForm) {
        if (rippleToken > 0) {
            if (animationsEnabled) {
                val now = SystemClock.uptimeMillis()
                val sparkCount = when (cursorForm) {
                    3 -> 28
                    2 -> 20
                    else -> 16
                }
                for (i in 0 until sparkCount) {
                    val angle = (i * (360.0 / sparkCount.toDouble())) * PI / 180.0
                    val burstSpeed = if (i % 2 == 0) 2.5f else 1.55f
                    val sparkColor = when (cursorForm) {
                        3 -> when (i % 3) {
                            0 -> Color(0xFF00F5FF)
                            1 -> Color(0xFFFFE066)
                            else -> Color(0xFFFF4ECD)
                        }
                        2 -> when (i % 3) {
                            0 -> Color(0xFFD500F9)
                            1 -> Color(0xFFFFD740)
                            else -> Color(0xFFFF1744)
                        }
                        else -> if (i % 2 == 0) Color(0xFF00E5FF) else Color(0xFFFFD54F)
                    }
                    particles.add(
                        HydroTrailParticle(
                            x = xPx,
                            y = yPx,
                            vx = cos(angle).toFloat() * burstSpeed,
                            vy = sin(angle).toFloat() * burstSpeed,
                            radius = if (i % 2 == 0) 5.2f else 3.8f,
                            color = sparkColor,
                            bornAtMs = now,
                            lifeMs = 520L,
                            kind = when (i % 3) {
                                0 -> ParticleKind.LIGHTNING_ARC
                                1 -> ParticleKind.FOUR_POINT_STAR
                                else -> ParticleKind.RING_SPARK
                            },
                            spinDeg = (i * (360f / sparkCount))
                        )
                    )
                }
                while (particles.size > 52) particles.removeAt(0)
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
                wakePoints.removeAll { now - it.bornAtMs >= 320L }
            }
        }
    }

    Canvas(modifier = Modifier.fillMaxSize()) {
        val now = frameClockMs
        val isFormTwo = cursorForm == 2
        val isFormThree = cursorForm == 3
        val formPalette = paletteForCursorForm(cursorForm)
        val electricPrimary = formPalette.primary
        val electricGold = formPalette.gold
        val accentEdge = formPalette.accent
        val paleCore = formPalette.paleCore
        val primaryCore = formPalette.primaryCore
        val boltTick = (lightningCycle * 15f).toInt()

        val pClamped = presence.coerceIn(0f, 1.15f)
        val pUnit = presence.coerceIn(0f, 1f)
        val cursorAnimAlpha = if (isAppearing) (pUnit / 0.45f).coerceIn(0f, 1f) else pUnit
        val cursorAnimScale = if (isAppearing) (0.20f + 0.80f * pClamped) else (0.14f + 0.86f * pUnit)
        val cursorAnimTwistDeg = if (isAppearing) (1f - pUnit) * -28f else (1f - pUnit) * 40f

        val auraCenter = when (shape) {
            CursorShape.ARROW -> when (cursorForm) {
                3 -> Offset(xPx + 5.0f * density, yPx + 9.0f * density)
                2 -> Offset(xPx + 4.8f * density, yPx + 8.5f * density)
                else -> Offset(xPx + 4.5f * density, yPx + 7.5f * density)
            }
            CursorShape.HAND -> Offset(xPx + 2.0f * density, yPx + 8.5f * density)
            else -> Offset(xPx, yPx)
        }

        // 0. Localized Cursor Appear & Disappear Vortex Burst (Bespoke Lotus Blossom for Form III; Forms I & II unchanged)
        if (animationsEnabled && pUnit in 0.02f..0.98f) {
            val transTick = (pUnit * 18f).toInt() + boltTick
            if (isFormThree) {
                if (isAppearing) {
                    val convergeR = 60.dp.toPx() * (1f - pUnit * 0.62f)
                    val fxAlpha = sin(pUnit * PI).toFloat() * 0.98f
                    drawGoddessLotusCrest(
                        center = auraCenter,
                        radius = convergeR,
                        rotationDeg = pUnit * 215f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentEdge,
                        goldColor = electricGold,
                        alpha = fxAlpha * 0.96f,
                        strokePx = 1.4.dp.toPx()
                    )
                    drawRuneCircle(
                        center = auraCenter,
                        radius = convergeR * 0.62f,
                        rotationDeg = -pUnit * 285f,
                        primaryColor = accentEdge,
                        secondaryColor = electricGold,
                        alpha = fxAlpha * 0.86f,
                        strokePx = 1.1.dp.toPx()
                    )
                    for (f in 0 until 6) {
                        val fAng = (f * 60.0 + pUnit * 120.0) * PI / 180.0
                        val fx = auraCenter.x + cos(fAng).toFloat() * (convergeR * 0.92f)
                        val fy = auraCenter.y + sin(fAng).toFloat() * (convergeR * 0.92f)
                        drawCelestialFeather(
                            center = Offset(fx, fy),
                            length = 9.dp.toPx() * fxAlpha,
                            rotationDeg = (fAng * 180.0 / PI).toFloat() + pUnit * 90f,
                            primaryColor = if (f % 2 == 0) electricPrimary else accentEdge,
                            secondaryColor = paleCore,
                            alpha = fxAlpha * 0.90f
                        )
                    }
                    for (s in 0 until 8) {
                        val ang = (s * 45.0 + pUnit * 160.0) * PI / 180.0
                        val sx = auraCenter.x + cos(ang).toFloat() * convergeR * 1.06f
                        val sy = auraCenter.y + sin(ang).toFloat() * convergeR * 1.06f
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = 4.0.dp.toPx() * fxAlpha,
                            rotationDeg = -pUnit * 220f + s * 45f,
                            color = when (s % 3) {
                                0 -> electricPrimary
                                1 -> electricGold
                                else -> accentEdge
                            },
                            alpha = fxAlpha
                        )
                    }
                } else {
                    val vanishT = 1f - pUnit
                    val easedV = 1f - (1f - vanishT) * (1f - vanishT)
                    val vanishAlpha = (1f - vanishT) * 0.96f
                    drawGoddessLotusCrest(
                        center = auraCenter,
                        radius = 10.dp.toPx() + 40.dp.toPx() * easedV,
                        rotationDeg = -vanishT * 245f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentEdge,
                        goldColor = electricGold,
                        alpha = vanishAlpha * 0.94f,
                        strokePx = 1.35.dp.toPx()
                    )
                    drawCircle(
                        color = accentEdge.copy(alpha = vanishAlpha * 0.76f),
                        radius = 6.dp.toPx() + 28.dp.toPx() * easedV,
                        center = auraCenter,
                        style = Stroke(width = 1.65.dp.toPx())
                    )
                    for (f in 0 until 6) {
                        val fAng = (f * 60.0 - vanishT * 135.0) * PI / 180.0
                        val dist = 10.dp.toPx() + 34.dp.toPx() * easedV
                        drawCelestialFeather(
                            center = Offset(auraCenter.x + cos(fAng).toFloat() * dist, auraCenter.y + sin(fAng).toFloat() * dist - vanishT * 12.dp.toPx()),
                            length = 8.5.dp.toPx() * (1f - vanishT * 0.3f),
                            rotationDeg = (fAng * 180.0 / PI).toFloat() - vanishT * 110f,
                            primaryColor = if (f % 2 == 0) accentEdge else electricGold,
                            secondaryColor = paleCore,
                            alpha = vanishAlpha * 0.88f
                        )
                    }
                    for (s in 0 until 12) {
                        val ang = (s * 30.0 - vanishT * 110.0) * PI / 180.0
                        val dist = 8.dp.toPx() + 36.dp.toPx() * easedV
                        val sx = auraCenter.x + cos(ang).toFloat() * dist
                        val sy = auraCenter.y + sin(ang).toFloat() * dist - vanishT * 10.dp.toPx()
                        val col = when (s % 3) {
                            0 -> electricPrimary
                            1 -> electricGold
                            else -> accentEdge
                        }
                        drawFourPointStar(
                            center = Offset(sx, sy),
                            radius = 3.8.dp.toPx() * (1f - vanishT * 0.45f),
                            rotationDeg = vanishT * 180f + s * 25f,
                            color = col,
                            alpha = vanishAlpha
                        )
                    }
                }
            } else if (isAppearing) {
                val convergeR = (if (isFormTwo) 46.dp.toPx() else 40.dp.toPx()) * (1f - pUnit * 0.65f)
                val fxAlpha = sin(pUnit * PI).toFloat() * 0.94f
                if (isFormTwo) {
                    drawRuneCircle(
                        center = auraCenter,
                        radius = convergeR * 0.90f,
                        rotationDeg = pUnit * 220f,
                        primaryColor = electricPrimary,
                        secondaryColor = electricGold,
                        alpha = fxAlpha * 0.85f,
                        strokePx = 1.2.dp.toPx()
                    )
                }
                val burstArcCount = if (isFormTwo) 4 else 3
                for (k in 0 until burstArcCount) {
                    val isPrimary = k % 2 == 0
                    val arcCol = if (isPrimary) electricPrimary else electricGold
                    drawJaggedLightningArc(
                        center = auraCenter,
                        radius = convergeR * (0.85f + k * 0.11f),
                        startAngleDeg = pUnit * 280f * (if (isPrimary) 1f else -1f) + k * (360f / burstArcCount),
                        sweepAngleDeg = 76f,
                        segments = 6,
                        jitterAmpPx = 3.2.dp.toPx() * (1f - pUnit * 0.5f),
                        boltColor = arcCol,
                        coreColor = if (isPrimary) primaryCore else paleCore,
                        strokePx = 1.45.dp.toPx(),
                        alpha = fxAlpha,
                        seed = transTick * 17 + k * 61,
                        addBranch = cursorForm >= 2
                    )
                }
                for (s in 0 until 6) {
                    val ang = (s * 60.0 + pUnit * 110.0) * PI / 180.0
                    drawRadialStrikeBolt(
                        origin = auraCenter,
                        angleRad = ang,
                        length = (10.dp.toPx() + 18.dp.toPx() * pUnit),
                        jitterAmpPx = 2.6.dp.toPx(),
                        boltColor = if (s % 2 == 0) electricPrimary else electricGold,
                        coreColor = if (s % 2 == 0) primaryCore else paleCore,
                        strokePx = 1.15.dp.toPx(),
                        alpha = (1f - pUnit) * 0.92f,
                        seed = transTick * 23 + s * 43
                    )
                }
            } else {
                val vanishT = 1f - pUnit
                val easedV = 1f - (1f - vanishT) * (1f - vanishT)
                val vanishAlpha = (1f - vanishT) * 0.95f
                if (isFormTwo) {
                    drawRuneCircle(
                        center = auraCenter,
                        radius = 8.dp.toPx() + 28.dp.toPx() * easedV,
                        rotationDeg = -vanishT * 240f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentEdge,
                        alpha = vanishAlpha * 0.85f,
                        strokePx = 1.15.dp.toPx()
                    )
                }
                drawCircle(
                    color = electricPrimary.copy(alpha = vanishAlpha * 0.80f),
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
                    val col = if (s % 2 == 0) electricPrimary else electricGold
                    drawCircle(color = col.copy(alpha = vanishAlpha * 0.55f), radius = 3.0.dp.toPx() * (1f - vanishT * 0.4f), center = Offset(sx, sy))
                    drawCircle(color = Color.White.copy(alpha = vanishAlpha), radius = 1.2.dp.toPx(), center = Offset(sx, sy))
                }
            }
        }

        // 1. Twin/Tri-Color Lightning Aura (+ Sovereign Rune / Goddess Celestial Lotus Halo)
        if (animationsEnabled && cursorAnimAlpha > 0.02f) {
            val activeChargePalette = if (skillCharge > 0.01f) shockwavePaletteForCharge(skillCharge, isFormTwo, cursorForm) else null
            val auraPrimary = activeChargePalette?.primary ?: electricPrimary
            val auraSecondary = activeChargePalette?.secondary ?: electricGold
            val auraCore1 = activeChargePalette?.core ?: primaryCore
            val auraCore2 = activeChargePalette?.core ?: paleCore

            val baseAuraRadius = when {
                skillCharge > 0.01f -> 15.5.dp.toPx() + skillCharge.coerceAtMost(3f) * 3.0.dp.toPx()
                isHolding -> if (isFormThree) 21.0.dp.toPx() else 19.0.dp.toPx()
                isHoverInteractive -> when (cursorForm) {
                    3 -> 20.0.dp.toPx()
                    2 -> 18.0.dp.toPx()
                    else -> 16.5.dp.toPx()
                }
                else -> when (cursorForm) {
                    3 -> 18.5.dp.toPx()
                    2 -> 16.5.dp.toPx()
                    else -> 14.5.dp.toPx()
                }
            }
            val dynamicRadius = (baseAuraRadius * auraPulse + (moveEnergy * 3.8.dp.toPx())) * cursorAnimScale
            val auraIntensity = (if (isHolding || skillCharge > 0.01f) 1.0f else if (isHoverInteractive) 0.94f else (0.78f + moveEnergy * 0.22f)) * cursorAnimAlpha

            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isFormThree) listOf(
                        auraPrimary.copy(alpha = 0.32f * auraIntensity),
                        accentEdge.copy(alpha = 0.24f * auraIntensity),
                        auraSecondary.copy(alpha = 0.14f * auraIntensity),
                        Color.Transparent
                    ) else listOf(
                        auraPrimary.copy(alpha = (if (isFormTwo) 0.28f else 0.24f) * auraIntensity),
                        auraSecondary.copy(alpha = 0.19f * auraIntensity),
                        Color.Transparent
                    ),
                    center = auraCenter,
                    radius = (dynamicRadius * (if (isFormThree) 1.72f else 1.56f)).coerceAtLeast(1f)
                ),
                radius = (dynamicRadius * (if (isFormThree) 1.72f else 1.56f)).coerceAtLeast(1f),
                center = auraCenter
            )

            if (isFormThree) {
                // Supreme Form III Spinning Goddess Lotus Halo + Counter-Rune Ring + Outer Eclipse Rim
                drawGoddessLotusCrest(
                    center = auraCenter,
                    radius = dynamicRadius * 1.28f,
                    rotationDeg = auraRotation * 0.68f + cursorAnimTwistDeg,
                    primaryColor = auraPrimary,
                    secondaryColor = accentEdge,
                    goldColor = auraSecondary,
                    alpha = (0.54f + moveEnergy * 0.30f) * cursorAnimAlpha,
                    strokePx = 1.15.dp.toPx()
                )
                drawRuneCircle(
                    center = auraCenter,
                    radius = dynamicRadius * 0.88f,
                    rotationDeg = counterRotation * 0.85f - cursorAnimTwistDeg,
                    primaryColor = accentEdge,
                    secondaryColor = auraSecondary,
                    alpha = (0.34f + moveEnergy * 0.22f) * cursorAnimAlpha,
                    strokePx = 0.90.dp.toPx()
                )
                drawCircle(
                    color = auraSecondary.copy(alpha = (0.28f + moveEnergy * 0.20f) * cursorAnimAlpha),
                    radius = dynamicRadius * 1.12f,
                    center = auraCenter,
                    style = Stroke(width = 0.8.dp.toPx())
                )
            } else if (isFormTwo) {
                // VIP Form II Spinning Sovereign Octagram Rune Halo + Inner Crimson Core Ring
                drawRuneCircle(
                    center = auraCenter,
                    radius = dynamicRadius * 1.14f,
                    rotationDeg = auraRotation * 0.7f + cursorAnimTwistDeg,
                    primaryColor = auraPrimary,
                    secondaryColor = accentEdge,
                    alpha = (0.38f + moveEnergy * 0.26f) * cursorAnimAlpha,
                    strokePx = 0.95.dp.toPx()
                )
                drawCircle(
                    color = accentEdge.copy(alpha = (0.22f + moveEnergy * 0.16f) * cursorAnimAlpha),
                    radius = dynamicRadius * 0.84f,
                    center = auraCenter,
                    style = Stroke(width = 0.85.dp.toPx())
                )
            } else {
                // Form I Upgrade: Spinning Azure-Gold Storm Compass Rune + Inner Ring
                drawRuneCircle(
                    center = auraCenter,
                    radius = dynamicRadius * 1.06f,
                    rotationDeg = auraRotation * 0.55f + cursorAnimTwistDeg,
                    primaryColor = auraPrimary,
                    secondaryColor = auraSecondary,
                    alpha = (0.24f + moveEnergy * 0.20f) * cursorAnimAlpha,
                    strokePx = 0.85.dp.toPx()
                )
                drawCircle(
                    color = auraPrimary.copy(alpha = (0.22f + moveEnergy * 0.16f) * cursorAnimAlpha),
                    radius = dynamicRadius * 0.86f,
                    center = auraCenter,
                    style = Stroke(width = 0.85.dp.toPx())
                )
            }

            val arcCount = when (cursorForm) {
                3 -> 6
                2 -> 4
                else -> 3
            }
            for (b in 0 until arcCount) {
                val arcSeed = boltTick * 19 + b * 137
                val bCol = if (isFormThree && b % 2 == 1) accentEdge else auraPrimary
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = dynamicRadius * (0.94f + (b % 2) * 0.09f),
                    startAngleDeg = auraRotation + b * (360f / arcCount) + cursorAnimTwistDeg,
                    sweepAngleDeg = 64f + moveEnergy * 18f,
                    segments = 7,
                    jitterAmpPx = (2.8f + moveEnergy * 1.8f + skillCharge * 1.1f + if (isHolding) 1.2f else 0f) * density,
                    boltColor = bCol,
                    coreColor = auraCore1,
                    strokePx = (1.35f + moveEnergy * 0.35f + skillCharge * 0.25f) * density,
                    alpha = auraIntensity,
                    seed = arcSeed,
                    addBranch = b == 0 || cursorForm >= 2 || isHoverInteractive || moveEnergy > 0.35f || skillCharge > 0.5f
                )
            }

            for (g in 0 until 3) {
                val arcSeed = boltTick * 23 + g * 193 + 500
                drawJaggedLightningArc(
                    center = auraCenter,
                    radius = dynamicRadius * (1.05f - (g % 2) * 0.07f),
                    startAngleDeg = counterRotation + g * 120f + 42f - cursorAnimTwistDeg,
                    sweepAngleDeg = 58f + moveEnergy * 18f,
                    segments = 7,
                    jitterAmpPx = (2.8f + moveEnergy * 1.8f + skillCharge * 1.1f + if (isHolding) 1.2f else 0f) * density,
                    boltColor = when {
                        isFormThree && g == 2 -> accentEdge
                        isFormTwo && g == 2 -> accentEdge
                        else -> auraSecondary
                    },
                    coreColor = auraCore2,
                    strokePx = (1.30f + moveEnergy * 0.35f + skillCharge * 0.25f) * density,
                    alpha = auraIntensity * 0.96f,
                    seed = arcSeed,
                    addBranch = g == 1 || isHolding || moveEnergy > 0.45f || skillCharge > 0.5f
                )
            }

            val nodeCount = when (cursorForm) {
                3 -> 6
                2 -> 4
                else -> if (isHoverInteractive || moveEnergy > 0.3f) 4 else 2
            }
            val constellationPts = if (isFormThree) ArrayList<Offset>(nodeCount) else null
            for (n in 0 until nodeCount) {
                val angleRad = (auraRotation * 1.5f + cursorAnimTwistDeg + n * (360f / nodeCount)) * PI / 180.0
                val nr = dynamicRadius * (if (isFormThree) 1.14f else 1.04f)
                val nx = auraCenter.x + cos(angleRad).toFloat() * nr
                val ny = auraCenter.y + sin(angleRad).toFloat() * nr
                val pt = Offset(nx, ny)
                constellationPts?.add(pt)
                val nodeColor = if (cursorForm >= 2) {
                    when (n % 3) {
                        0 -> electricPrimary
                        1 -> electricGold
                        else -> accentEdge
                    }
                } else {
                    if (n % 2 == 0) electricPrimary else electricGold
                }
                if (isFormThree) {
                    drawFourPointStar(
                        center = pt,
                        radius = if (n % 2 == 0) 3.9.dp.toPx() else 3.0.dp.toPx(),
                        rotationDeg = counterRotation * 1.8f + n * 30f,
                        color = nodeColor,
                        alpha = 0.96f * cursorAnimAlpha
                    )
                } else {
                    drawCircle(color = nodeColor.copy(alpha = 0.38f * cursorAnimAlpha), radius = 3.4.dp.toPx(), center = pt)
                    drawCircle(color = Color.White.copy(alpha = 0.94f * cursorAnimAlpha), radius = 1.25.dp.toPx(), center = pt)
                }
            }
            // Golden constellation threads weaving Form III's 6 orbiting star gems together
            if (isFormThree && constellationPts != null && constellationPts.size == 6) {
                for (n in 0 until 6) {
                    val pA = constellationPts[n]
                    val pSkip = constellationPts[(n + 2) % 6]
                    drawLine(
                        color = electricGold.copy(alpha = (0.24f + moveEnergy * 0.22f) * cursorAnimAlpha),
                        start = pA,
                        end = pSkip,
                        strokeWidth = 0.75.dp.toPx()
                    )
                }
            }
        }

        // 2. Smooth Tapered Intertwined Lightning Wake behind Cursor Movement
        if (animationsEnabled && wakePoints.size >= 2 && cursorAnimAlpha > 0.05f) {
            val tailAge = ((now - wakePoints.last().bornAtMs).toFloat() / 320f).coerceIn(0f, 1f)
            val wakeAlpha = (1f - tailAge) * 0.92f * cursorAnimAlpha
            if (wakeAlpha > 0.03f) {
                val countMinusOne = (wakePoints.size - 1).coerceAtLeast(1).toFloat()
                var prevB = Offset.Zero
                var prevG = Offset.Zero
                var prevC = Offset.Zero
                for (i in wakePoints.indices) {
                    val pt = wakePoints[i]
                    val prev = wakePoints[(i - 1).coerceAtLeast(0)]
                    val dx = pt.x - prev.x
                    val dy = pt.y - prev.y
                    val segLen = hypot(dx.toDouble(), dy.toDouble()).toFloat().coerceAtLeast(1f)
                    val nx = -dy / segLen
                    val ny = dx / segLen
                    val progress = i.toFloat() / countMinusOne
                    val zigzag = lightningJitter(boltTick * 7 + i * 29) * (2.6f * density * (1f - progress * 0.35f))
                    val wave = sin(i * 1.35f + lightningCycle * 0.45f) * (2.5f * density * progress)

                    val curB = Offset(pt.x + nx * (wave + zigzag), pt.y + ny * (wave + zigzag))
                    val curG = Offset(pt.x - nx * (wave - zigzag * 0.85f), pt.y - ny * (wave - zigzag * 0.85f))
                    val curC = Offset(pt.x, pt.y)
                    if (i > 0) {
                        val segAlpha = wakeAlpha * (0.18f + 0.82f * progress * progress)
                        val wFactor = (0.25f + 0.75f * progress) * (if (isFormThree) 1.22f else 1f)
                        drawLine(electricPrimary.copy(alpha = segAlpha * 0.34f), prevB, curB, strokeWidth = 5.4f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(electricPrimary.copy(alpha = segAlpha * 0.92f), prevB, curB, strokeWidth = 1.75f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(electricGold.copy(alpha = segAlpha * 0.30f), prevG, curG, strokeWidth = 4.8f * density * wFactor, cap = StrokeCap.Round)
                        val secondLineCol = when {
                            isFormThree && i % 2 == 0 -> accentEdge
                            isFormThree -> electricGold
                            isFormTwo -> accentEdge
                            else -> RoyalGold
                        }
                        drawLine(secondLineCol.copy(alpha = segAlpha * 0.88f), prevG, curG, strokeWidth = 1.6f * density * wFactor, cap = StrokeCap.Round)
                        drawLine(Color.White.copy(alpha = segAlpha * 0.74f), prevC, curC, strokeWidth = 0.95f * density * wFactor, cap = StrokeCap.Round)
                        if (isFormThree && i % 5 == 0 && progress > 0.25f) {
                            drawCelestialFeather(
                                center = curC,
                                length = (6.5f + progress * 3.5f) * density,
                                rotationDeg = (atan2(dy.toDouble(), dx.toDouble()) * 180.0 / PI).toFloat() + 145f,
                                primaryColor = if (i % 2 == 0) electricPrimary else accentEdge,
                                secondaryColor = Color.White,
                                alpha = segAlpha * 0.76f
                            )
                        }
                    }
                    prevB = curB
                    prevG = curG
                    prevC = curC
                }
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
            val chargePalette = shockwavePaletteForCharge(skillCharge, isFormTwo, cursorForm)
            val isReady = skillCharge >= 0.995f
            val overchargeFraction = (skillCharge - 1f).coerceIn(0f, 2f)
            val chargeRadius = (26.dp.toPx() - skillCharge.coerceAtMost(1f) * 5.dp.toPx() + overchargeFraction * 3.5.dp.toPx()) * cursorAnimScale
            val spinBoost = lightningCycle * (16f + skillCharge * 18f)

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

            drawArc(
                color = chargePalette.primary.copy(alpha = 0.28f),
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(auraCenter.x - chargeRadius, auraCenter.y - chargeRadius),
                size = Size(chargeRadius * 2f, chargeRadius * 2f),
                style = Stroke(width = 2.4.dp.toPx())
            )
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
                    color = electricGold.copy(alpha = 0.92f * cursorAnimAlpha),
                    radius = chargeR,
                    center = auraCenter,
                    style = Stroke(width = 1.9.dp.toPx())
                )
                drawCircle(
                    color = electricPrimary.copy(alpha = 0.85f * cursorAnimAlpha),
                    radius = chargeR * 0.76f,
                    center = auraCenter,
                    style = Stroke(width = 1.2.dp.toPx())
                )
            } else {
                drawArc(
                    color = electricPrimary.copy(alpha = 0.78f * hoverHaloExpand * cursorAnimAlpha),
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

        // 5. Electric Thunder, Rune Crest & Form III Goddess Lotus Shockwaves on Click
        if (rippleProgress.value < 1f) {
            val p = rippleProgress.value
            val r1 = (4.dp.toPx() + (if (isFormThree) 30.dp.toPx() else 26.dp.toPx()) * p)
            drawCircle(
                color = electricPrimary.copy(alpha = (1f - p) * 0.92f),
                radius = r1,
                center = Offset(xPx, yPx),
                style = Stroke(width = 2.3.dp.toPx() * (1f - p * 0.5f))
            )
            if (animationsEnabled && p > 0.08f) {
                val p2 = ((p - 0.08f) / 0.92f).coerceIn(0f, 1f)
                val r2 = (2.dp.toPx() + 20.dp.toPx() * p2)
                drawCircle(
                    color = electricGold.copy(alpha = (1f - p2) * 0.86f),
                    radius = r2,
                    center = Offset(xPx, yPx),
                    style = Stroke(width = 1.7.dp.toPx())
                )
                if (isFormThree) {
                    drawGoddessLotusCrest(
                        center = Offset(xPx, yPx),
                        radius = r2 * 0.96f,
                        rotationDeg = p2 * 180f,
                        primaryColor = electricPrimary,
                        secondaryColor = accentEdge,
                        goldColor = electricGold,
                        alpha = (1f - p2) * 0.78f,
                        strokePx = 1.1.dp.toPx()
                    )
                } else if (isFormTwo) {
                    drawRuneCircle(
                        center = Offset(xPx, yPx),
                        radius = r2 * 0.88f,
                        rotationDeg = p2 * 150f,
                        primaryColor = electricPrimary,
                        secondaryColor = electricGold,
                        alpha = (1f - p2) * 0.65f,
                        strokePx = 1.0.dp.toPx()
                    )
                }
            }
            if (animationsEnabled) {
                val boltLen = (8.dp.toPx() + 24.dp.toPx() * p)
                val boltAlpha = (1f - p)
                val strikeCount = when (cursorForm) {
                    3 -> 12
                    2 -> 10
                    else -> 8
                }
                for (k in 0 until strikeCount) {
                    val strikeAngle = (k * (360.0 / strikeCount) + rippleToken * 19.0) * PI / 180.0
                    val isPrimaryBolt = k % 2 == 0
                    drawRadialStrikeBolt(
                        origin = Offset(xPx, yPx),
                        angleRad = strikeAngle,
                        length = boltLen,
                        jitterAmpPx = 3.2.dp.toPx(),
                        boltColor = if (isFormThree && k % 3 == 2) accentEdge else if (isPrimaryBolt) electricPrimary else if (isFormTwo && k % 3 == 0) accentEdge else electricGold,
                        coreColor = if (isPrimaryBolt) primaryCore else paleCore,
                        strokePx = 1.35.dp.toPx(),
                        alpha = boltAlpha,
                        seed = boltTick * 13 + k * 71 + rippleToken * 37
                    )
                }
            }
        }

        // 6. Foreground Crystal / Form II Sovereign Spear / Final Form III Goddess Celestial Valkyrie Spear
        if (cursorAnimAlpha > 0.02f) {
            val moveScaleBoost = 1f + moveEnergy * 0.07f
            val scaleFactor = 1.15f * density * hoverScale * moveScaleBoost
            val outlineColor = when {
                isHolding -> electricGold
                isFormThree -> Color(0xFF1A073B)
                isFormTwo -> Color(0xFF14072B)
                else -> Color(0xFF030A18)
            }.copy(alpha = cursorAnimAlpha)
            scale(scale = cursorAnimScale, pivot = Offset(xPx, yPx)) {
                rotate(degrees = cursorAnimTwistDeg, pivot = Offset(xPx, yPx)) {
                    when (shape) {
                        CursorShape.ARROW -> {
                            rotate(degrees = cursorTilt, pivot = Offset(xPx, yPx)) {
                                if (isFormThree) {
                                    // SUPREME FORM III: Astral Valkyrie Halberd-Scepter (4-Tier Iridescent Seraph Wings + Tilted Halo + Orbiting Crown Starlet + Jeweled Lance)
                                    val goddessSpear = Path().apply {
                                        moveTo(xPx, yPx)
                                        lineTo(xPx + 0.35f * scaleFactor, yPx + 23.4f * scaleFactor)
                                        lineTo(xPx + 5.0f * scaleFactor, yPx + 16.4f * scaleFactor)
                                        lineTo(xPx + 9.4f * scaleFactor, yPx + 25.0f * scaleFactor)
                                        lineTo(xPx + 12.6f * scaleFactor, yPx + 23.0f * scaleFactor)
                                        lineTo(xPx + 8.6f * scaleFactor, yPx + 14.4f * scaleFactor)
                                        lineTo(xPx + 17.2f * scaleFactor, yPx + 12.2f * scaleFactor)
                                        close()
                                    }
                                    val wingBreath = 1f + (auraPulse - 1f) * 0.68f + moveEnergy * 0.22f
                                    // 4-Tier Curved Left Seraph Plumes
                                    val leftSeraph1 = Path().apply {
                                        moveTo(xPx - 1.0f * scaleFactor * wingBreath, yPx + 3.8f * scaleFactor)
                                        cubicTo(
                                            xPx - 6.6f * scaleFactor * wingBreath, yPx + 5.0f * scaleFactor,
                                            xPx - 9.0f * scaleFactor * wingBreath, yPx + 8.0f * scaleFactor,
                                            xPx - 7.8f * scaleFactor * wingBreath, yPx + 10.6f * scaleFactor
                                        )
                                        quadraticTo(
                                            xPx - 4.2f * scaleFactor * wingBreath, yPx + 12.6f * scaleFactor,
                                            xPx - 0.9f * scaleFactor * wingBreath, yPx + 14.4f * scaleFactor
                                        )
                                        close()
                                    }
                                    val leftSeraph2 = Path().apply {
                                        moveTo(xPx - 1.3f * scaleFactor * wingBreath, yPx + 10.6f * scaleFactor)
                                        cubicTo(
                                            xPx - 6.2f * scaleFactor * wingBreath, yPx + 11.8f * scaleFactor,
                                            xPx - 7.6f * scaleFactor * wingBreath, yPx + 14.8f * scaleFactor,
                                            xPx - 6.5f * scaleFactor * wingBreath, yPx + 16.6f * scaleFactor
                                        )
                                        quadraticTo(
                                            xPx - 3.4f * scaleFactor * wingBreath, yPx + 17.4f * scaleFactor,
                                            xPx - 1.0f * scaleFactor * wingBreath, yPx + 18.2f * scaleFactor
                                        )
                                        close()
                                    }
                                    val leftSeraph3 = Path().apply {
                                        moveTo(xPx - 1.5f * scaleFactor * wingBreath, yPx + 15.8f * scaleFactor)
                                        cubicTo(
                                            xPx - 5.2f * scaleFactor * wingBreath, yPx + 17.2f * scaleFactor,
                                            xPx - 5.8f * scaleFactor * wingBreath, yPx + 19.6f * scaleFactor,
                                            xPx - 5.0f * scaleFactor * wingBreath, yPx + 20.8f * scaleFactor
                                        )
                                        lineTo(xPx - 1.1f * scaleFactor * wingBreath, yPx + 21.0f * scaleFactor)
                                        close()
                                    }
                                    val leftSeraph4 = Path().apply {
                                        moveTo(xPx - 1.6f * scaleFactor * wingBreath, yPx + 19.8f * scaleFactor)
                                        quadraticTo(
                                            xPx - 4.4f * scaleFactor * wingBreath, yPx + 21.8f * scaleFactor,
                                            xPx - 3.8f * scaleFactor * wingBreath, yPx + 23.8f * scaleFactor
                                        )
                                        lineTo(xPx - 1.0f * scaleFactor * wingBreath, yPx + 23.6f * scaleFactor)
                                        close()
                                    }
                                    // 4-Tier Curved Right Seraph Plumes
                                    val rightSeraph1 = Path().apply {
                                        moveTo(xPx + 6.4f * scaleFactor * wingBreath, yPx + 1.8f * scaleFactor)
                                        cubicTo(
                                            xPx + 13.4f * scaleFactor * wingBreath, yPx + 2.2f * scaleFactor,
                                            xPx + 18.2f * scaleFactor * wingBreath, yPx + 3.8f * scaleFactor,
                                            xPx + 19.4f * scaleFactor * wingBreath, yPx + 5.8f * scaleFactor
                                        )
                                        quadraticTo(
                                            xPx + 15.0f * scaleFactor * wingBreath, yPx + 8.6f * scaleFactor,
                                            xPx + 11.2f * scaleFactor * wingBreath, yPx + 9.6f * scaleFactor
                                        )
                                        close()
                                    }
                                    val rightSeraph2 = Path().apply {
                                        moveTo(xPx + 10.8f * scaleFactor * wingBreath, yPx + 6.5f * scaleFactor)
                                        cubicTo(
                                            xPx + 16.0f * scaleFactor * wingBreath, yPx + 6.9f * scaleFactor,
                                            xPx + 19.2f * scaleFactor * wingBreath, yPx + 8.6f * scaleFactor,
                                            xPx + 19.8f * scaleFactor * wingBreath, yPx + 10.0f * scaleFactor
                                        )
                                        quadraticTo(
                                            xPx + 16.2f * scaleFactor * wingBreath, yPx + 10.9f * scaleFactor,
                                            xPx + 14.0f * scaleFactor * wingBreath, yPx + 11.1f * scaleFactor
                                        )
                                        close()
                                    }
                                    val rightSeraph3 = Path().apply {
                                        moveTo(xPx + 12.2f * scaleFactor * wingBreath, yPx + 9.8f * scaleFactor)
                                        cubicTo(
                                            xPx + 16.8f * scaleFactor * wingBreath, yPx + 10.6f * scaleFactor,
                                            xPx + 18.8f * scaleFactor * wingBreath, yPx + 12.2f * scaleFactor,
                                            xPx + 19.0f * scaleFactor * wingBreath, yPx + 13.4f * scaleFactor
                                        )
                                        lineTo(xPx + 14.4f * scaleFactor * wingBreath, yPx + 13.6f * scaleFactor)
                                        close()
                                    }
                                    val rightSeraph4 = Path().apply {
                                        moveTo(xPx + 13.4f * scaleFactor * wingBreath, yPx + 12.2f * scaleFactor)
                                        quadraticTo(
                                            xPx + 17.0f * scaleFactor * wingBreath, yPx + 13.4f * scaleFactor,
                                            xPx + 18.0f * scaleFactor * wingBreath, yPx + 14.8f * scaleFactor
                                        )
                                        lineTo(xPx + 14.2f * scaleFactor * wingBreath, yPx + 15.0f * scaleFactor)
                                        close()
                                    }

                                    // Tilted Miniature Goddess Halo behind/around Spearhead
                                    if (animationsEnabled) {
                                        rotate(degrees = -26f, pivot = Offset(xPx + 2.8f * scaleFactor, yPx + 2.4f * scaleFactor)) {
                                            drawOval(
                                                brush = Brush.horizontalGradient(listOf(electricPrimary, electricGold, accentEdge)),
                                                topLeft = Offset(xPx - 3.6f * scaleFactor, yPx - 0.6f * scaleFactor),
                                                size = Size(12.8f * scaleFactor, 4.4f * scaleFactor),
                                                style = Stroke(width = 1.25f * scaleFactor)
                                            )
                                        }
                                        drawPath(
                                            goddessSpear,
                                            color = (if (isHolding) electricGold else electricPrimary).copy(alpha = (0.62f + moveEnergy * 0.38f) * cursorAnimAlpha),
                                            style = Stroke(width = 6.2f * scaleFactor, join = StrokeJoin.Round)
                                        )
                                        drawPath(leftSeraph1, color = electricPrimary.copy(alpha = 0.56f * cursorAnimAlpha), style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                        drawPath(rightSeraph1, color = accentEdge.copy(alpha = 0.56f * cursorAnimAlpha), style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                    }
                                    listOf(
                                        leftSeraph1 to Pair(electricPrimary, Color(0xFF4A148C)),
                                        leftSeraph2 to Pair(accentEdge, Color(0xFF6A1B9A)),
                                        leftSeraph3 to Pair(electricGold, accentEdge),
                                        leftSeraph4 to Pair(electricPrimary, electricGold)
                                    ).forEach { (wPath, cols) ->
                                        drawPath(wPath, color = outlineColor, style = Stroke(width = 1.4f * scaleFactor, join = StrokeJoin.Round))
                                        drawPath(
                                            path = wPath,
                                            alpha = cursorAnimAlpha,
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.88f), cols.first, cols.second),
                                                start = Offset(xPx - 9f * scaleFactor, yPx + 4f * scaleFactor),
                                                end = Offset(xPx, yPx + 24f * scaleFactor)
                                            )
                                        )
                                    }
                                    listOf(
                                        rightSeraph1 to Pair(electricGold, accentEdge),
                                        rightSeraph2 to Pair(accentEdge, Color(0xFF6A1B9A)),
                                        rightSeraph3 to Pair(electricPrimary, Color(0xFF4A148C)),
                                        rightSeraph4 to Pair(electricGold, electricPrimary)
                                    ).forEach { (wPath, cols) ->
                                        drawPath(wPath, color = outlineColor, style = Stroke(width = 1.4f * scaleFactor, join = StrokeJoin.Round))
                                        drawPath(
                                            path = wPath,
                                            alpha = cursorAnimAlpha,
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.88f), cols.first, cols.second),
                                                start = Offset(xPx + 6f * scaleFactor, yPx + 2f * scaleFactor),
                                                end = Offset(xPx + 20f * scaleFactor, yPx + 15f * scaleFactor)
                                            )
                                        )
                                    }

                                    // Main Supreme Pearlescent-Amethyst Halberd-Scepter Body
                                    drawPath(goddessSpear, color = outlineColor, style = Stroke(width = 2.8f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = goddessSpear,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.linearGradient(
                                            colors = if (isHolding) {
                                                listOf(paleCore, electricGold, electricPrimary)
                                            } else {
                                                listOf(Color(0xFFFFFFFF), Color(0xFFEBD4FF), Color(0xFF491580), Color(0xFF140530))
                                            },
                                            start = Offset(xPx, yPx),
                                            end = Offset(xPx + 16f * scaleFactor, yPx + 23f * scaleFactor)
                                        )
                                    )
                                    // Champagne Gold & Cyan-Sakura Bevel Spine
                                    val goddessSpine = Path().apply {
                                        moveTo(xPx + 0.9f * scaleFactor, yPx + 2.3f * scaleFactor)
                                        lineTo(xPx + 1.4f * scaleFactor, yPx + 16.8f * scaleFactor)
                                        lineTo(xPx + 4.9f * scaleFactor, yPx + 12.8f * scaleFactor)
                                        lineTo(xPx + 12.4f * scaleFactor, yPx + 10.6f * scaleFactor)
                                        close()
                                    }
                                    drawPath(
                                        path = goddessSpine,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.linearGradient(
                                            colors = listOf(electricGold.copy(alpha = 0.98f), electricPrimary.copy(alpha = 0.82f), accentEdge.copy(alpha = 0.62f)),
                                            start = Offset(xPx, yPx + 2f * scaleFactor),
                                            end = Offset(xPx + 12f * scaleFactor, yPx + 12f * scaleFactor)
                                        )
                                    )
                                    // Double Crescent Hilt Guard + Crown Arc
                                    drawArc(
                                        color = electricGold.copy(alpha = cursorAnimAlpha * 0.96f),
                                        startAngle = 15f,
                                        sweepAngle = 145f,
                                        useCenter = false,
                                        topLeft = Offset(xPx + 4.4f * scaleFactor, yPx + 15.8f * scaleFactor),
                                        size = Size(8.8f * scaleFactor, 6.4f * scaleFactor),
                                        style = Stroke(width = 1.35f * scaleFactor, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.horizontalGradient(listOf(electricPrimary, electricGold, accentEdge)),
                                        startAngle = 210f,
                                        sweepAngle = 138f,
                                        useCenter = false,
                                        topLeft = Offset(xPx - 2.8f * scaleFactor, yPx - 2.6f * scaleFactor),
                                        size = Size(9.6f * scaleFactor, 9.6f * scaleFactor),
                                        style = Stroke(width = 1.20f * scaleFactor, cap = StrokeCap.Round)
                                    )
                                    // Orbiting Crown Starlet hovering above the Spearhead
                                    val orbitAng = (auraRotation * 1.4f) * PI / 180.0
                                    drawFourPointStar(
                                        center = Offset(
                                            xPx + 2.4f * scaleFactor + cos(orbitAng).toFloat() * (2.6f * scaleFactor),
                                            yPx - 3.0f * scaleFactor + sin(orbitAng).toFloat() * (1.2f * scaleFactor)
                                        ),
                                        radius = 2.0f * scaleFactor,
                                        rotationDeg = auraRotation * 0.9f,
                                        color = electricGold,
                                        alpha = cursorAnimAlpha * 0.96f
                                    )
                                    // Sakura-Rose & Cyan Lightning Hilt Core Vein along tail
                                    drawLine(
                                        color = accentEdge.copy(alpha = cursorAnimAlpha * 0.96f),
                                        start = Offset(xPx + 5.8f * scaleFactor, yPx + 15.2f * scaleFactor),
                                        end = Offset(xPx + 10.8f * scaleFactor, yPx + 23.4f * scaleFactor),
                                        strokeWidth = 1.75f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    // Multi-Facet Supreme Empress Star Gem inside Blade
                                    val gemCenter = Offset(xPx + 3.2f * scaleFactor, yPx + 6.6f * scaleFactor)
                                    drawFourPointStar(
                                        center = gemCenter,
                                        radius = 3.25f * scaleFactor,
                                        rotationDeg = auraRotation * 0.5f,
                                        color = electricGold,
                                        alpha = cursorAnimAlpha
                                    )
                                    drawCircle(color = electricPrimary.copy(alpha = cursorAnimAlpha * 0.85f), radius = 1.45f * scaleFactor, center = gemCenter)
                                    drawCircle(color = Color.White.copy(alpha = cursorAnimAlpha), radius = 0.85f * scaleFactor, center = gemCenter)
                                } else if (isFormTwo) {
                                    // VIP Form II Upgraded: Dual-Tier Imperial Winged Lightning Spear (Obsidian-Platinum + Gold-Crimson Spine + Cyber-Winglet Glints)
                                    val spear = Path().apply {
                                        moveTo(xPx, yPx)
                                        lineTo(xPx + 0.6f * scaleFactor, yPx + 20.8f * scaleFactor)
                                        lineTo(xPx + 4.9f * scaleFactor, yPx + 14.8f * scaleFactor)
                                        lineTo(xPx + 8.6f * scaleFactor, yPx + 23.0f * scaleFactor)
                                        lineTo(xPx + 11.4f * scaleFactor, yPx + 21.1f * scaleFactor)
                                        lineTo(xPx + 7.9f * scaleFactor, yPx + 13.5f * scaleFactor)
                                        lineTo(xPx + 15.2f * scaleFactor, yPx + 12.2f * scaleFactor)
                                        close()
                                    }
                                    val wingSpread = (1f + (auraPulse - 1f) * 0.50f + moveEnergy * 0.16f)
                                    val leftWing = Path().apply {
                                        moveTo(xPx - 1.4f * scaleFactor * wingSpread, yPx + 5.8f * scaleFactor)
                                        lineTo(xPx - 4.9f * scaleFactor * wingSpread, yPx + 12.6f * scaleFactor)
                                        lineTo(xPx - 1.2f * scaleFactor * wingSpread, yPx + 15.8f * scaleFactor)
                                        close()
                                    }
                                    val leftLowerWing = Path().apply {
                                        moveTo(xPx - 1.5f * scaleFactor * wingSpread, yPx + 13.6f * scaleFactor)
                                        lineTo(xPx - 4.0f * scaleFactor * wingSpread, yPx + 18.4f * scaleFactor)
                                        lineTo(xPx - 1.0f * scaleFactor * wingSpread, yPx + 19.2f * scaleFactor)
                                        close()
                                    }
                                    val rightWing = Path().apply {
                                        moveTo(xPx + 6.6f * scaleFactor * wingSpread, yPx + 2.9f * scaleFactor)
                                        lineTo(xPx + 15.1f * scaleFactor * wingSpread, yPx + 6.8f * scaleFactor)
                                        lineTo(xPx + 11.8f * scaleFactor * wingSpread, yPx + 9.8f * scaleFactor)
                                        close()
                                    }
                                    val rightLowerWing = Path().apply {
                                        moveTo(xPx + 10.6f * scaleFactor * wingSpread, yPx + 7.8f * scaleFactor)
                                        lineTo(xPx + 15.7f * scaleFactor * wingSpread, yPx + 10.4f * scaleFactor)
                                        lineTo(xPx + 12.2f * scaleFactor * wingSpread, yPx + 11.6f * scaleFactor)
                                        close()
                                    }
                                    if (animationsEnabled) {
                                        drawPath(
                                            spear,
                                            color = (if (isHolding) electricGold else electricPrimary).copy(alpha = (0.52f + moveEnergy * 0.45f) * cursorAnimAlpha),
                                            style = Stroke(width = 5.4f * scaleFactor, join = StrokeJoin.Round)
                                        )
                                        drawPath(leftWing, color = electricPrimary.copy(alpha = 0.50f * cursorAnimAlpha), style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                        drawPath(rightWing, color = accentEdge.copy(alpha = 0.50f * cursorAnimAlpha), style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                    }
                                    listOf(
                                        leftWing to Pair(electricPrimary, Color(0xFF4A148C)),
                                        leftLowerWing to Pair(accentEdge, electricPrimary)
                                    ).forEach { (wPath, cols) ->
                                        drawPath(wPath, color = outlineColor, style = Stroke(width = 1.5f * scaleFactor, join = StrokeJoin.Round))
                                        drawPath(
                                            path = wPath,
                                            alpha = cursorAnimAlpha,
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.72f), cols.first, cols.second),
                                                start = Offset(xPx - 5f * scaleFactor, yPx + 6f * scaleFactor),
                                                end = Offset(xPx, yPx + 19f * scaleFactor)
                                            )
                                        )
                                    }
                                    listOf(
                                        rightWing to Pair(electricGold, accentEdge),
                                        rightLowerWing to Pair(electricPrimary, accentEdge)
                                    ).forEach { (wPath, cols) ->
                                        drawPath(wPath, color = outlineColor, style = Stroke(width = 1.5f * scaleFactor, join = StrokeJoin.Round))
                                        drawPath(
                                            path = wPath,
                                            alpha = cursorAnimAlpha,
                                            brush = Brush.linearGradient(
                                                colors = listOf(Color.White.copy(alpha = 0.72f), cols.first, cols.second),
                                                start = Offset(xPx + 6f * scaleFactor, yPx + 3f * scaleFactor),
                                                end = Offset(xPx + 15f * scaleFactor, yPx + 11f * scaleFactor)
                                            )
                                        )
                                    }

                                    // Main Obsidian-Platinum Spear Body
                                    drawPath(spear, color = outlineColor, style = Stroke(width = 2.8f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = spear,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.linearGradient(
                                            colors = if (isHolding) {
                                                listOf(paleCore, electricGold, electricPrimary)
                                            } else {
                                                listOf(Color.White, Color(0xFF33145B), Color(0xFF100720))
                                            },
                                            start = Offset(xPx, yPx),
                                            end = Offset(xPx + 14f * scaleFactor, yPx + 21f * scaleFactor)
                                        )
                                    )
                                    // Sovereign Gold & Crimson Inner Spine Bevel
                                    val spine = Path().apply {
                                        moveTo(xPx + 1.1f * scaleFactor, yPx + 2.4f * scaleFactor)
                                        lineTo(xPx + 1.6f * scaleFactor, yPx + 14.5f * scaleFactor)
                                        lineTo(xPx + 4.8f * scaleFactor, yPx + 11.4f * scaleFactor)
                                        lineTo(xPx + 10.6f * scaleFactor, yPx + 10.5f * scaleFactor)
                                        close()
                                    }
                                    drawPath(
                                        path = spine,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.linearGradient(
                                            colors = listOf(electricGold.copy(alpha = 0.96f), electricPrimary.copy(alpha = 0.64f), accentEdge.copy(alpha = 0.48f)),
                                            start = Offset(xPx, yPx + 2f * scaleFactor),
                                            end = Offset(xPx + 10f * scaleFactor, yPx + 12f * scaleFactor)
                                        )
                                    )
                                    drawArc(
                                        color = electricGold.copy(alpha = cursorAnimAlpha * 0.85f),
                                        startAngle = 215f,
                                        sweepAngle = 125f,
                                        useCenter = false,
                                        topLeft = Offset(xPx - 2.2f * scaleFactor, yPx - 2.0f * scaleFactor),
                                        size = Size(7.8f * scaleFactor, 7.8f * scaleFactor),
                                        style = Stroke(width = 0.95f * scaleFactor, cap = StrokeCap.Round)
                                    )
                                    // Plasma hilt core strip along tail
                                    drawLine(
                                        color = accentEdge.copy(alpha = cursorAnimAlpha * 0.96f),
                                        start = Offset(xPx + 5.6f * scaleFactor, yPx + 14.0f * scaleFactor),
                                        end = Offset(xPx + 9.8f * scaleFactor, yPx + 21.6f * scaleFactor),
                                        strokeWidth = 1.65f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    // Blazing Spinning 4-point Sovereign Star Gem near spearhead
                                    val gemCenter = Offset(xPx + 3.0f * scaleFactor, yPx + 6.2f * scaleFactor)
                                    drawFourPointStar(
                                        center = gemCenter,
                                        radius = 2.65f * scaleFactor,
                                        rotationDeg = auraRotation * 0.35f,
                                        color = electricGold,
                                        alpha = cursorAnimAlpha
                                    )
                                    drawCircle(color = Color.White.copy(alpha = cursorAnimAlpha), radius = 0.88f * scaleFactor, center = gemCenter)
                                } else {
                                    // Form I VIP Upgrade: Sleek Azure-Gold Winged Lightning Crystal Arrow
                                    val arrow = Path().apply {
                                        moveTo(xPx, yPx)
                                        lineTo(xPx, yPx + 19.2f * scaleFactor)
                                        lineTo(xPx + 4.8f * scaleFactor, yPx + 14.2f * scaleFactor)
                                        lineTo(xPx + 8.4f * scaleFactor, yPx + 21.8f * scaleFactor)
                                        lineTo(xPx + 11.2f * scaleFactor, yPx + 20.0f * scaleFactor)
                                        lineTo(xPx + 7.6f * scaleFactor, yPx + 13.0f * scaleFactor)
                                        lineTo(xPx + 14.2f * scaleFactor, yPx + 12.3f * scaleFactor)
                                        close()
                                    }
                                    val f1Spread = 1f + (auraPulse - 1f) * 0.42f + moveEnergy * 0.12f
                                    val f1LeftFin = Path().apply {
                                        moveTo(xPx - 1.2f * scaleFactor * f1Spread, yPx + 7.2f * scaleFactor)
                                        lineTo(xPx - 3.8f * scaleFactor * f1Spread, yPx + 12.8f * scaleFactor)
                                        lineTo(xPx - 1.1f * scaleFactor * f1Spread, yPx + 15.0f * scaleFactor)
                                        close()
                                    }
                                    val f1RightFin = Path().apply {
                                        moveTo(xPx + 7.0f * scaleFactor * f1Spread, yPx + 4.0f * scaleFactor)
                                        lineTo(xPx + 13.4f * scaleFactor * f1Spread, yPx + 7.6f * scaleFactor)
                                        lineTo(xPx + 10.2f * scaleFactor * f1Spread, yPx + 9.4f * scaleFactor)
                                        close()
                                    }
                                    if (animationsEnabled) {
                                        drawPath(
                                            arrow,
                                            color = (if (isHolding) electricGold else electricPrimary).copy(alpha = (0.46f + moveEnergy * 0.45f) * cursorAnimAlpha),
                                            style = Stroke(width = 5.0f * scaleFactor, join = StrokeJoin.Round)
                                        )
                                    }
                                    drawPath(f1LeftFin, color = outlineColor, style = Stroke(width = 1.45f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = f1LeftFin,
                                        alpha = cursorAnimAlpha * 0.94f,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.72f), electricPrimary, Color(0xFF0A4D8C)),
                                            start = Offset(xPx - 4f * scaleFactor, yPx + 8f * scaleFactor),
                                            end = Offset(xPx, yPx + 15f * scaleFactor)
                                        )
                                    )
                                    drawPath(f1RightFin, color = outlineColor, style = Stroke(width = 1.45f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = f1RightFin,
                                        alpha = cursorAnimAlpha * 0.94f,
                                        brush = Brush.linearGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.72f), electricGold, Color(0xFFD98200)),
                                            start = Offset(xPx + 7f * scaleFactor, yPx + 4f * scaleFactor),
                                            end = Offset(xPx + 13f * scaleFactor, yPx + 9f * scaleFactor)
                                        )
                                    )

                                    drawPath(arrow, color = outlineColor, style = Stroke(width = 2.8f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = arrow,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.linearGradient(
                                            colors = if (isHolding) {
                                                listOf(paleCore, electricGold, PneumaIce)
                                            } else {
                                                listOf(Color.White, PneumaIce, Color(0xFF7FD2FA))
                                            },
                                            start = Offset(xPx, yPx),
                                            end = Offset(xPx + 13f * scaleFactor, yPx + 20f * scaleFactor)
                                        )
                                    )
                                    val facet = Path().apply {
                                        moveTo(xPx + 1.2f * scaleFactor, yPx + 2.4f * scaleFactor)
                                        lineTo(xPx + 1.2f * scaleFactor, yPx + 14.0f * scaleFactor)
                                        lineTo(xPx + 4.4f * scaleFactor, yPx + 11.0f * scaleFactor)
                                        lineTo(xPx + 10.0f * scaleFactor, yPx + 10.5f * scaleFactor)
                                        close()
                                    }
                                    drawPath(
                                        path = facet,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.verticalGradient(
                                            colors = listOf(Color.White.copy(alpha = 0.86f), electricPrimary.copy(alpha = 0.45f)),
                                            startY = yPx,
                                            endY = yPx + 14f * scaleFactor
                                        )
                                    )
                                    drawLine(
                                        color = electricGold.copy(alpha = cursorAnimAlpha * 0.92f),
                                        start = Offset(xPx + 5.4f * scaleFactor, yPx + 13.8f * scaleFactor),
                                        end = Offset(xPx + 9.4f * scaleFactor, yPx + 20.6f * scaleFactor),
                                        strokeWidth = 1.45f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    val f1GemCenter = Offset(xPx + 2.6f * scaleFactor, yPx + 5.2f * scaleFactor)
                                    drawFourPointStar(
                                        center = f1GemCenter,
                                        radius = 2.25f * scaleFactor,
                                        rotationDeg = auraRotation * 0.25f,
                                        color = if (isHolding) electricGold else electricPrimary,
                                        alpha = cursorAnimAlpha
                                    )
                                    drawCircle(
                                        color = (if (isHolding) Color.White else RoyalGold).copy(alpha = cursorAnimAlpha),
                                        radius = 0.88f * scaleFactor,
                                        center = f1GemCenter
                                    )
                                }
                            }
                        }

                        CursorShape.HAND -> {
                            rotate(degrees = cursorTilt * 0.88f, pivot = Offset(xPx, yPx)) {
                                if (isFormThree) {
                                    // Final Form III: Celestial Goddess Electro-Gauntlet + Twin Sacred Wrist-Halos
                                    val gauntlet = Path().apply {
                                        moveTo(xPx, yPx)
                                        lineTo(xPx - 1.9f * scaleFactor, yPx + 1.5f * scaleFactor)
                                        lineTo(xPx - 1.9f * scaleFactor, yPx + 10.2f * scaleFactor)
                                        lineTo(xPx - 5.4f * scaleFactor, yPx + 7.1f * scaleFactor)
                                        lineTo(xPx - 7.3f * scaleFactor, yPx + 9.0f * scaleFactor)
                                        lineTo(xPx - 2.7f * scaleFactor, yPx + 16.4f * scaleFactor)
                                        lineTo(xPx - 0.9f * scaleFactor, yPx + 21.0f * scaleFactor)
                                        lineTo(xPx + 9.1f * scaleFactor, yPx + 21.0f * scaleFactor)
                                        lineTo(xPx + 11.0f * scaleFactor, yPx + 14.8f * scaleFactor)
                                        lineTo(xPx + 11.0f * scaleFactor, yPx + 8.0f * scaleFactor)
                                        lineTo(xPx + 8.0f * scaleFactor, yPx + 7.0f * scaleFactor)
                                        lineTo(xPx + 5.5f * scaleFactor, yPx + 6.3f * scaleFactor)
                                        lineTo(xPx + 2.5f * scaleFactor, yPx + 5.9f * scaleFactor)
                                        lineTo(xPx + 2.5f * scaleFactor, yPx + 1.5f * scaleFactor)
                                        close()
                                    }
                                    if (animationsEnabled) {
                                        drawPath(
                                            gauntlet,
                                            color = (if (moveEnergy > 0.25f) electricGold else electricPrimary).copy(alpha = (0.52f + moveEnergy * 0.40f) * cursorAnimAlpha),
                                            style = Stroke(width = 5.4f * scaleFactor, join = StrokeJoin.Round)
                                        )
                                        // Twin Counter-Angled Celestial Goddess Wrist Halos around gauntlet cuff
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                colors = listOf(electricPrimary, electricGold, accentEdge, electricPrimary),
                                                center = Offset(xPx + 4.1f * scaleFactor, yPx + 19.6f * scaleFactor)
                                            ),
                                            startAngle = 10f,
                                            sweepAngle = 160f,
                                            useCenter = false,
                                            topLeft = Offset(xPx - 3.4f * scaleFactor, yPx + 16.3f * scaleFactor),
                                            size = Size(15.0f * scaleFactor, 6.4f * scaleFactor),
                                            style = Stroke(width = 1.65f * scaleFactor, cap = StrokeCap.Round)
                                        )
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                colors = listOf(accentEdge, electricGold, electricPrimary, accentEdge),
                                                center = Offset(xPx + 4.1f * scaleFactor, yPx + 20.6f * scaleFactor)
                                            ),
                                            startAngle = 195f,
                                            sweepAngle = 150f,
                                            useCenter = false,
                                            topLeft = Offset(xPx - 2.4f * scaleFactor, yPx + 17.6f * scaleFactor),
                                            size = Size(13.0f * scaleFactor, 5.2f * scaleFactor),
                                            style = Stroke(width = 1.25f * scaleFactor, cap = StrokeCap.Round)
                                        )
                                    }
                                    drawPath(gauntlet, color = outlineColor, style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = gauntlet,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.verticalGradient(
                                            colors = if (isHolding) {
                                                listOf(paleCore, electricGold, electricPrimary)
                                            } else {
                                                listOf(Color(0xFFFFFBFF), Color(0xFFD6BCFF), Color(0xFF3A1268), Color(0xFF14072E))
                                            },
                                            startY = yPx,
                                            endY = yPx + 21f * scaleFactor
                                        )
                                    )
                                    // Champagne Gold Knuckle Filigree & Rose-Magenta Wrist Cuff
                                    drawLine(
                                        color = electricGold.copy(alpha = cursorAnimAlpha * 0.94f),
                                        start = Offset(xPx + 0.5f * scaleFactor, yPx + 9.4f * scaleFactor),
                                        end = Offset(xPx + 8.9f * scaleFactor, yPx + 9.8f * scaleFactor),
                                        strokeWidth = 1.65f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = accentEdge.copy(alpha = cursorAnimAlpha * 0.92f),
                                        start = Offset(xPx - 0.2f * scaleFactor, yPx + 18.2f * scaleFactor),
                                        end = Offset(xPx + 8.5f * scaleFactor, yPx + 18.2f * scaleFactor),
                                        strokeWidth = 1.75f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    val tipStarCenter = Offset(xPx + 0.35f * scaleFactor, yPx + 1.5f * scaleFactor)
                                    drawFourPointStar(
                                        center = tipStarCenter,
                                        radius = 2.5f * scaleFactor,
                                        rotationDeg = auraRotation * 0.6f,
                                        color = electricPrimary,
                                        alpha = cursorAnimAlpha
                                    )
                                    drawCircle(color = electricGold.copy(alpha = cursorAnimAlpha), radius = 1.05f * scaleFactor, center = tipStarCenter)
                                } else if (isFormTwo) {
                                    // VIP Form II: Armored Sovereign Electro-Gauntlet + Floating Sovereign Wrist Sigil Ring
                                    val gauntlet = Path().apply {
                                        moveTo(xPx, yPx)
                                        lineTo(xPx - 1.8f * scaleFactor, yPx + 1.4f * scaleFactor)
                                        lineTo(xPx - 1.8f * scaleFactor, yPx + 9.8f * scaleFactor)
                                        lineTo(xPx - 5.2f * scaleFactor, yPx + 6.9f * scaleFactor)
                                        lineTo(xPx - 7.0f * scaleFactor, yPx + 8.8f * scaleFactor)
                                        lineTo(xPx - 2.6f * scaleFactor, yPx + 16.0f * scaleFactor)
                                        lineTo(xPx - 0.8f * scaleFactor, yPx + 20.4f * scaleFactor)
                                        lineTo(xPx + 8.8f * scaleFactor, yPx + 20.4f * scaleFactor)
                                        lineTo(xPx + 10.6f * scaleFactor, yPx + 14.5f * scaleFactor)
                                        lineTo(xPx + 10.6f * scaleFactor, yPx + 7.8f * scaleFactor)
                                        lineTo(xPx + 7.8f * scaleFactor, yPx + 6.8f * scaleFactor)
                                        lineTo(xPx + 5.3f * scaleFactor, yPx + 6.1f * scaleFactor)
                                        lineTo(xPx + 2.4f * scaleFactor, yPx + 5.8f * scaleFactor)
                                        lineTo(xPx + 2.4f * scaleFactor, yPx + 1.4f * scaleFactor)
                                        close()
                                    }
                                    if (animationsEnabled) {
                                        drawPath(
                                            gauntlet,
                                            color = (if (moveEnergy > 0.25f) electricGold else electricPrimary).copy(alpha = (0.48f + moveEnergy * 0.40f) * cursorAnimAlpha),
                                            style = Stroke(width = 5.0f * scaleFactor, join = StrokeJoin.Round)
                                        )
                                        drawArc(
                                            brush = Brush.sweepGradient(
                                                colors = listOf(electricPrimary, electricGold, accentEdge, electricPrimary),
                                                center = Offset(xPx + 4.0f * scaleFactor, yPx + 19.2f * scaleFactor)
                                            ),
                                            startAngle = 15f,
                                            sweepAngle = 150f,
                                            useCenter = false,
                                            topLeft = Offset(xPx - 2.6f * scaleFactor, yPx + 16.4f * scaleFactor),
                                            size = Size(13.2f * scaleFactor, 5.6f * scaleFactor),
                                            style = Stroke(width = 1.45f * scaleFactor, cap = StrokeCap.Round)
                                        )
                                    }
                                    drawPath(gauntlet, color = outlineColor, style = Stroke(width = 2.6f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = gauntlet,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.verticalGradient(
                                            colors = if (isHolding) {
                                                listOf(paleCore, electricGold, electricPrimary)
                                            } else {
                                                listOf(Color.White, Color(0xFF31105A), Color(0xFF130624))
                                            },
                                            startY = yPx,
                                            endY = yPx + 20f * scaleFactor
                                        )
                                    )
                                    // Sovereign Gold knuckle plate & Violet-Crimson energy wrist cuff
                                    drawLine(
                                        color = electricGold.copy(alpha = cursorAnimAlpha * 0.92f),
                                        start = Offset(xPx + 0.5f * scaleFactor, yPx + 9.2f * scaleFactor),
                                        end = Offset(xPx + 8.6f * scaleFactor, yPx + 9.6f * scaleFactor),
                                        strokeWidth = 1.6f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    drawLine(
                                        color = accentEdge.copy(alpha = cursorAnimAlpha * 0.90f),
                                        start = Offset(xPx - 0.2f * scaleFactor, yPx + 17.8f * scaleFactor),
                                        end = Offset(xPx + 8.2f * scaleFactor, yPx + 17.8f * scaleFactor),
                                        strokeWidth = 1.7f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    val tipGem = Offset(xPx + 0.35f * scaleFactor, yPx + 1.4f * scaleFactor)
                                    drawFourPointStar(
                                        center = tipGem,
                                        radius = 2.25f * scaleFactor,
                                        rotationDeg = auraRotation * 0.4f,
                                        color = electricPrimary,
                                        alpha = cursorAnimAlpha
                                    )
                                    drawCircle(color = electricGold.copy(alpha = cursorAnimAlpha), radius = 1.0f * scaleFactor, center = tipGem)
                                } else {
                                    // Form I Upgrade: Azure-Gold Hand Pointer + Wrist Energy Arc & Gold Knuckle Trim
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
                                            color = (if (moveEnergy > 0.25f) electricGold else electricPrimary).copy(alpha = (0.44f + moveEnergy * 0.40f) * cursorAnimAlpha),
                                            style = Stroke(width = 4.6f * scaleFactor, join = StrokeJoin.Round)
                                        )
                                        drawArc(
                                            brush = Brush.horizontalGradient(listOf(electricPrimary, electricGold)),
                                            startAngle = 20f,
                                            sweepAngle = 140f,
                                            useCenter = false,
                                            topLeft = Offset(xPx - 2.0f * scaleFactor, yPx + 15.8f * scaleFactor),
                                            size = Size(12.0f * scaleFactor, 4.8f * scaleFactor),
                                            style = Stroke(width = 1.25f * scaleFactor, cap = StrokeCap.Round)
                                        )
                                    }
                                    drawPath(hand, color = outlineColor, style = Stroke(width = 2.5f * scaleFactor, join = StrokeJoin.Round))
                                    drawPath(
                                        path = hand,
                                        alpha = cursorAnimAlpha,
                                        brush = Brush.verticalGradient(
                                            colors = if (isHolding) {
                                                listOf(paleCore, electricGold, PneumaIce)
                                            } else {
                                                listOf(Color.White, PneumaIce, Color(0xFF93D8FA))
                                            },
                                            startY = yPx,
                                            endY = yPx + 19f * scaleFactor
                                        )
                                    )
                                    drawLine(
                                        color = electricGold.copy(alpha = cursorAnimAlpha * 0.85f),
                                        start = Offset(xPx + 0.6f * scaleFactor, yPx + 16.8f * scaleFactor),
                                        end = Offset(xPx + 7.4f * scaleFactor, yPx + 16.8f * scaleFactor),
                                        strokeWidth = 1.3f * scaleFactor,
                                        cap = StrokeCap.Round
                                    )
                                    val tipF1 = Offset(xPx + 0.35f * scaleFactor, yPx + 1.2f * scaleFactor)
                                    drawFourPointStar(
                                        center = tipF1,
                                        radius = 2.0f * scaleFactor,
                                        rotationDeg = auraRotation * 0.3f,
                                        color = electricPrimary,
                                        alpha = cursorAnimAlpha
                                    )
                                    drawCircle(
                                        color = RoyalGold.copy(alpha = cursorAnimAlpha),
                                        radius = 0.85f * scaleFactor,
                                        center = tipF1
                                    )
                                }
                            }
                        }

                        CursorShape.TEXT -> {
                            val halfH = 9.5f * scaleFactor
                            val serif = 3.8f * scaleFactor
                            drawLine(outlineColor, Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(outlineColor, Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 2.9f * scaleFactor, cap = StrokeCap.Round)
                            drawLine((if (isFormThree) electricGold else Color.White).copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - halfH), Offset(xPx, yPx + halfH), strokeWidth = 1.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine(electricPrimary.copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx - halfH), Offset(xPx + serif, yPx - halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                            drawLine((if (isFormThree) accentEdge else electricGold).copy(alpha = cursorAnimAlpha), Offset(xPx - serif, yPx + halfH), Offset(xPx + serif, yPx + halfH), strokeWidth = 1.4f * scaleFactor, cap = StrokeCap.Round)
                        }

                        CursorShape.MOVE -> {
                            rotate(degrees = cursorTilt * 0.5f, pivot = Offset(xPx, yPx)) {
                                val arm = 8.5f * scaleFactor
                                drawLine(outlineColor, Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(outlineColor, Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 3.4f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(electricPrimary.copy(alpha = cursorAnimAlpha), Offset(xPx - arm, yPx), Offset(xPx + arm, yPx), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                drawLine(electricGold.copy(alpha = cursorAnimAlpha), Offset(xPx, yPx - arm), Offset(xPx, yPx + arm), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                                if (isFormThree) {
                                    drawFourPointStar(
                                        center = Offset(xPx, yPx),
                                        radius = 2.8f * scaleFactor,
                                        rotationDeg = auraRotation * 0.5f,
                                        color = accentEdge,
                                        alpha = cursorAnimAlpha
                                    )
                                } else {
                                    drawCircle((if (isFormTwo) accentEdge else Color.White).copy(alpha = cursorAnimAlpha), radius = 2.1f * scaleFactor, center = Offset(xPx, yPx))
                                }
                            }
                        }

                        CursorShape.RESIZE -> {
                            val d = 7.5f * scaleFactor
                            drawLine(outlineColor, Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 3.6f * scaleFactor, cap = StrokeCap.Round)
                            drawLine((if (isFormThree) accentEdge else electricGold).copy(alpha = cursorAnimAlpha), Offset(xPx - d, yPx - d), Offset(xPx + d, yPx + d), strokeWidth = 1.8f * scaleFactor, cap = StrokeCap.Round)
                            drawCircle(electricPrimary.copy(alpha = cursorAnimAlpha), radius = 2.1f * scaleFactor, center = Offset(xPx - d, yPx - d))
                            drawCircle(electricGold.copy(alpha = cursorAnimAlpha), radius = 2.1f * scaleFactor, center = Offset(xPx + d, yPx + d))
                        }
                    }
                }
            }
        }
    }
}
