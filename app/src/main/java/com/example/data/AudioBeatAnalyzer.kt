package com.example.data

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import com.example.model.AudioBeatFrame
import com.example.model.AudioBeatTimeline
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import java.io.File
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * Extracts high-precision 25ms frequency-band energy (Bass, Mid, Treble) and dynamic
 * kick/snare beat transients directly from audio files via MediaExtractor + MediaCodec.
 * Preserves quiet-vs-loud dynamic contrast so soft parts glide gently while heavy drops hit hard.
 */
object AudioBeatAnalyzer {

    private const val FRAME_INTERVAL_MS = 16

    suspend fun analyzeTrackProgressive(
        filePath: String,
        onTimelineUpdate: (AudioBeatTimeline) -> Unit
    ) {
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) {
            onTimelineUpdate(AudioBeatTimeline(trackPath = filePath, frameIntervalMs = FRAME_INTERVAL_MS))
            return
        }

        val extractor = MediaExtractor()
        var codec: MediaCodec? = null

        try {
            extractor.setDataSource(filePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val fmt = extractor.getTrackFormat(i)
                val mime = fmt.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = fmt
                    break
                }
            }

            if (audioTrackIndex < 0 || audioFormat == null) {
                onTimelineUpdate(AudioBeatTimeline(trackPath = filePath, frameIntervalMs = FRAME_INTERVAL_MS))
                return
            }

            val mime = audioFormat.getString(MediaFormat.KEY_MIME) ?: return
            extractor.selectTrack(audioTrackIndex)

            var sampleRate = if (audioFormat.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                audioFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
            } else 44100
            var channelCount = if (audioFormat.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                audioFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
            } else 2
            var pcmEncoding = AudioFormat.ENCODING_PCM_16BIT

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                audioFormat.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
            }

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEOS = false
            var sawOutputEOS = false

            // 25ms frame accumulators
            var currentBucketIdx = -1
            var bucketSampleCount = 0
            var sumBassSq = 0.0
            var sumMidSq = 0.0
            var sumTrebleSq = 0.0
            var sumOverallSq = 0.0
            var peakSample = 0f

            // Crossover filters tuned for kick sub-bass (145Hz) + vocals/snare (1800Hz) + treble
            var lpBass = 0f
            var lpMid = 0f
            var alphaBass = computeAlpha(145f, sampleRate)
            var alphaMid = computeAlpha(1800f, sampleRate)

            // Dual-speed dynamic loudness + spectral flux transient trackers
            val rawFrames = ArrayList<AudioBeatFrame>(6144)
            var slowTrackPeak = 0.22f
            var rollingBassFluxAvg = 0.04f
            var rollingMidFluxAvg = 0.04f
            var prevRawBass = 0f
            var prevRawMid = 0f
            var prevRawOverall = 0f
            var lastPublishCount = 0

            fun flushBucket(targetIdx: Int) {
                if (currentBucketIdx < 0 || bucketSampleCount <= 0) {
                    currentBucketIdx = targetIdx
                    return
                }
                val n = bucketSampleCount.toDouble()
                val rawBass = sqrt(sumBassSq / n).toFloat()
                val rawMid = sqrt(sumMidSq / n).toFloat()
                val rawTreble = sqrt(sumTrebleSq / n).toFloat()
                val rawOverall = (sqrt(sumOverallSq / n).toFloat() * 0.62f) + (peakSample * 0.38f)

                // Slow ceiling preserves quiet-verse vs heavy-chorus contrast instead of compressing everything flat
                slowTrackPeak = (slowTrackPeak * 0.9996f).coerceAtLeast(rawOverall).coerceIn(0.16f, 1.0f)
                val gain = (0.92f / slowTrackPeak).coerceIn(0.85f, 2.05f)

                // Dynamic contrast shaping (higher exponent keeps sustained parts calm & makes kicks jump out)
                val bassLinear = (rawBass * gain * 1.46f).coerceIn(0f, 1.25f)
                val midLinear = (rawMid * gain * 1.38f).coerceIn(0f, 1.2f)
                val trebleLinear = (rawTreble * gain * 1.82f).coerceIn(0f, 1.25f)
                val overallLinear = (rawOverall * gain).coerceIn(0f, 1.2f)

                val bassNorm = bassLinear.coerceAtMost(1f).pow(1.52f).coerceIn(0f, 1f)
                val midNorm = midLinear.coerceAtMost(1f).pow(1.28f).coerceIn(0f, 1f)
                val trebleNorm = trebleLinear.coerceAtMost(1f).pow(1.22f).coerceIn(0f, 1f)
                val overallNorm = overallLinear.coerceAtMost(1f).pow(1.38f).coerceIn(0f, 1f)

                // Spectral flux transient onset detection on sub-bass kick and snare/clap hits
                val bassJump = (rawBass - prevRawBass * 0.92f).coerceAtLeast(0f)
                val midJump = (rawMid - prevRawMid * 0.93f).coerceAtLeast(0f)
                val overallJump = (rawOverall - prevRawOverall * 0.92f).coerceAtLeast(0f)

                rollingBassFluxAvg = rollingBassFluxAvg * 0.88f + rawBass * 0.12f
                rollingMidFluxAvg = rollingMidFluxAvg * 0.88f + rawMid * 0.12f

                val kickImpulse = ((rawBass - rollingBassFluxAvg * 1.04f).coerceAtLeast(0f) * gain * 3.2f) +
                    (bassJump * gain * 4.4f)
                val snareImpulse = ((rawMid - rollingMidFluxAvg * 1.10f).coerceAtLeast(0f) * gain * 2.2f) +
                    (midJump * gain * 2.8f)
                val loudnessGate = (overallNorm * 1.25f).coerceIn(0.10f, 1.0f)

                val rawBeatHit = ((kickImpulse * 0.76f + snareImpulse * 0.32f + overallJump * gain * 1.8f) * loudnessGate) +
                    (if (bassNorm > 0.74f) (bassNorm - 0.74f) * 1.15f else 0f)
                val beatHit = rawBeatHit.coerceIn(0f, 1f)

                prevRawBass = rawBass
                prevRawMid = rawMid
                prevRawOverall = rawOverall

                while (rawFrames.size < currentBucketIdx) {
                    rawFrames.add(AudioBeatFrame())
                }
                val frame = AudioBeatFrame(
                    bass = bassNorm,
                    mid = midNorm,
                    treble = trebleNorm,
                    overall = overallNorm,
                    beatHit = beatHit
                )
                if (currentBucketIdx == rawFrames.size) {
                    rawFrames.add(frame)
                } else if (currentBucketIdx in rawFrames.indices) {
                    rawFrames[currentBucketIdx] = frame
                }

                // Reset accumulators
                bucketSampleCount = 0
                sumBassSq = 0.0
                sumMidSq = 0.0
                sumTrebleSq = 0.0
                sumOverallSq = 0.0
                peakSample = 0f
                currentBucketIdx = targetIdx
            }

            while (!sawOutputEOS && currentCoroutineContext().isActive) {
                if (!sawInputEOS) {
                    val inIdx = codec.dequeueInputBuffer(8000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val sampleSize = extractor.readSampleData(inBuf, 0)
                            if (sampleSize < 0) {
                                codec.queueInputBuffer(
                                    inIdx,
                                    0,
                                    0,
                                    0L,
                                    MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                )
                                sawInputEOS = true
                            } else {
                                val ptsUs = extractor.sampleTime.coerceAtLeast(0L)
                                codec.queueInputBuffer(inIdx, 0, sampleSize, ptsUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(bufferInfo, 8000L)
                when {
                    outIdx >= 0 -> {
                        val outBuf = codec.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            val ordered = outBuf.order(ByteOrder.LITTLE_ENDIAN)
                            val baseTimeUs = bufferInfo.presentationTimeUs.coerceAtLeast(0L)
                            val bucketUs = FRAME_INTERVAL_MS * 1000L
                            val frameStride = if (sampleRate >= 44100) 2 else 1

                            if (pcmEncoding == AudioFormat.ENCODING_PCM_FLOAT) {
                                val floatBuf = ordered.asFloatBuffer()
                                val totalFramesInBuf = floatBuf.remaining() / channelCount
                                var frameIdx = 0
                                while (frameIdx < totalFramesInBuf) {
                                    val samplePos = frameIdx * channelCount
                                    var mono = 0f
                                    for (c in 0 until channelCount) {
                                        mono += floatBuf.get(samplePos + c).coerceIn(-1f, 1f)
                                    }
                                    mono /= channelCount.toFloat()

                                    val ptsUs = baseTimeUs + (frameIdx.toLong() * 1_000_000L) / sampleRate.toLong()
                                    val bucketIdx = (ptsUs / bucketUs).toInt().coerceAtLeast(0)
                                    if (currentBucketIdx < 0) currentBucketIdx = bucketIdx
                                    if (bucketIdx > currentBucketIdx) {
                                        flushBucket(bucketIdx)
                                    }

                                    lpBass += alphaBass * (mono - lpBass)
                                    lpMid += alphaMid * (mono - lpMid)
                                    val bass = lpBass
                                    val mid = lpMid - lpBass
                                    val treble = mono - lpMid

                                    val absMono = abs(mono)
                                    if (absMono > peakSample) peakSample = absMono
                                    sumBassSq += (bass * bass).toDouble()
                                    sumMidSq += (mid * mid).toDouble()
                                    sumTrebleSq += (treble * treble).toDouble()
                                    sumOverallSq += (mono * mono).toDouble()
                                    bucketSampleCount++

                                    frameIdx += frameStride
                                }
                            } else {
                                val shortBuf = ordered.asShortBuffer()
                                val totalFramesInBuf = shortBuf.remaining() / channelCount
                                var frameIdx = 0
                                while (frameIdx < totalFramesInBuf) {
                                    val samplePos = frameIdx * channelCount
                                    var mono = 0f
                                    for (c in 0 until channelCount) {
                                        mono += shortBuf.get(samplePos + c).toFloat() / 32768f
                                    }
                                    mono /= channelCount.toFloat()

                                    val ptsUs = baseTimeUs + (frameIdx.toLong() * 1_000_000L) / sampleRate.toLong()
                                    val bucketIdx = (ptsUs / bucketUs).toInt().coerceAtLeast(0)
                                    if (currentBucketIdx < 0) currentBucketIdx = bucketIdx
                                    if (bucketIdx > currentBucketIdx) {
                                        flushBucket(bucketIdx)
                                    }

                                    lpBass += alphaBass * (mono - lpBass)
                                    lpMid += alphaMid * (mono - lpMid)
                                    val bass = lpBass
                                    val mid = lpMid - lpBass
                                    val treble = mono - lpMid

                                    val absMono = abs(mono)
                                    if (absMono > peakSample) peakSample = absMono
                                    sumBassSq += (bass * bass).toDouble()
                                    sumMidSq += (mid * mid).toDouble()
                                    sumTrebleSq += (treble * treble).toDouble()
                                    sumOverallSq += (mono * mono).toDouble()
                                    bucketSampleCount++

                                    frameIdx += frameStride
                                }
                            }
                        }
                        codec.releaseOutputBuffer(outIdx, false)

                        val publishStep = if (rawFrames.size < 120) 10 else 36
                        if (rawFrames.size - lastPublishCount >= publishStep) {
                            lastPublishCount = rawFrames.size
                            onTimelineUpdate(
                                AudioBeatTimeline(
                                    trackPath = filePath,
                                    frameIntervalMs = FRAME_INTERVAL_MS,
                                    frames = rawFrames.toList()
                                )
                            )
                        }

                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            sawOutputEOS = true
                        }
                    }

                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFmt = codec.outputFormat
                        if (outFmt.containsKey(MediaFormat.KEY_SAMPLE_RATE)) {
                            sampleRate = outFmt.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceIn(8000, 192000)
                            alphaBass = computeAlpha(145f, sampleRate)
                            alphaMid = computeAlpha(1800f, sampleRate)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N &&
                            outFmt.containsKey(MediaFormat.KEY_PCM_ENCODING)
                        ) {
                            pcmEncoding = outFmt.getInteger(MediaFormat.KEY_PCM_ENCODING)
                        }
                    }
                }
            }

            flushBucket(currentBucketIdx + 1)
            onTimelineUpdate(
                AudioBeatTimeline(
                    trackPath = filePath,
                    frameIntervalMs = FRAME_INTERVAL_MS,
                    frames = rawFrames.toList()
                )
            )
        } catch (_: Throwable) {
            // Gracefully fall back if a device lacks a decoder for an exotic format
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }

    private fun computeAlpha(cutoffHz: Float, sampleRate: Int): Float {
        val rc = 1.0f / (2.0f * PI.toFloat() * cutoffHz)
        val dt = 1.0f / sampleRate.toFloat()
        return (dt / (rc + dt)).coerceIn(0.005f, 0.9f)
    }
}
