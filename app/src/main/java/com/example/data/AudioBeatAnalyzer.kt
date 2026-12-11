package com.example.data

import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import com.example.model.AudioBeatFrame
import com.example.model.AudioBeatTimeline
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import java.io.File
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Extracts real-time frequency-band energy (Bass, Mid, Treble) and transient beat kicks
 * directly from the audio track via MediaExtractor + MediaCodec without requiring
 * microphone permissions. Streams incremental timeline snapshots as decoding progresses.
 */
object AudioBeatAnalyzer {

    private const val FRAME_INTERVAL_MS = 40

    suspend fun analyzeTrackProgressive(
        filePath: String,
        onTimelineUpdate: (AudioBeatTimeline) -> Unit
    ) {
        val file = File(filePath)
        if (!file.exists() || !file.canRead()) {
            onTimelineUpdate(AudioBeatTimeline(trackPath = filePath))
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
                onTimelineUpdate(AudioBeatTimeline(trackPath = filePath))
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

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(audioFormat, null, null, 0)
                start()
            }

            val bufferInfo = MediaCodec.BufferInfo()
            var sawInputEOS = false
            var sawOutputEOS = false

            // Bucket accumulators for 40ms frames
            var currentBucketIdx = -1
            var bucketSampleCount = 0
            var sumBassSq = 0.0
            var sumMidSq = 0.0
            var sumTrebleSq = 0.0
            var sumOverallSq = 0.0
            var peakSample = 0f

            // Simple 1st-order IIR crossover filters
            var lpBass = 0f
            var lpMid = 0f
            var alphaBass = computeAlpha(175f, sampleRate)
            var alphaMid = computeAlpha(2200f, sampleRate)

            // Adaptive beat & loudness trackers
            val rawFrames = ArrayList<AudioBeatFrame>(4096)
            var rollingBassAvg = 0.05f
            var rollingOverallPeak = 0.18f
            var lastPublishCount = 0

            fun flushBucket(targetIdx: Int) {
                if (currentBucketIdx < 0 || bucketSampleCount <= 0) return
                val n = bucketSampleCount.toDouble()
                val rawBass = sqrt(sumBassSq / n).toFloat()
                val rawMid = sqrt(sumMidSq / n).toFloat()
                val rawTreble = sqrt(sumTrebleSq / n).toFloat()
                val rawOverall = (sqrt(sumOverallSq / n).toFloat() * 0.65f) + (peakSample * 0.35f)

                // Adaptive auto-gain so both soft songs and loud EDM tracks animate crisply
                rollingOverallPeak = (rollingOverallPeak * 0.992f).coerceAtLeast(rawOverall).coerceIn(0.10f, 1.0f)
                val gain = (0.78f / rollingOverallPeak).coerceIn(0.85f, 3.2f)

                val bassNorm = (rawBass * gain * 1.45f).coerceIn(0f, 1f)
                val midNorm = (rawMid * gain * 1.35f).coerceIn(0f, 1f)
                val trebleNorm = (rawTreble * gain * 1.85f).coerceIn(0f, 1f)
                val overallNorm = (rawOverall * gain).coerceIn(0f, 1f)

                // Onset kick detector: spikes sharply when bass beats hit above local energy average
                val bassDelta = (bassNorm - rollingBassAvg * 1.18f).coerceAtLeast(0f)
                val beatHit = ((bassDelta * 2.8f) + (if (bassNorm > 0.72f) (bassNorm - 0.72f) * 1.6f else 0f))
                    .coerceIn(0f, 1f)
                rollingBassAvg = rollingBassAvg * 0.88f + bassNorm * 0.12f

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
                            val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                            val totalShorts = shortBuf.remaining()
                            val totalFramesInBuf = totalShorts / channelCount

                            val baseTimeUs = bufferInfo.presentationTimeUs.coerceAtLeast(0L)
                            val bucketUs = FRAME_INTERVAL_MS * 1000L

                            // Step by 2 frames when dense to keep CPU super light while preserving low/mid/high energy
                            val frameStride = if (sampleRate >= 44100) 2 else 1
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
                        codec.releaseOutputBuffer(outIdx, false)

                        if (rawFrames.size - lastPublishCount >= 18) {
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
                            alphaBass = computeAlpha(175f, sampleRate)
                            alphaMid = computeAlpha(2200f, sampleRate)
                        }
                        if (outFmt.containsKey(MediaFormat.KEY_CHANNEL_COUNT)) {
                            channelCount = outFmt.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceIn(1, 8)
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
