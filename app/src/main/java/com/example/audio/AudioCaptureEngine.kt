package com.example.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.sqrt

class AudioCaptureEngine {

    private val sampleRate = 16000
    private val channelConfig = AudioFormat.CHANNEL_IN_MONO
    private val audioFormat = AudioFormat.ENCODING_PCM_16BIT

    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _amplitude = MutableStateFlow(0f)
    val amplitude: StateFlow<Float> = _amplitude.asStateFlow()

    private val _spectrumBars = MutableStateFlow(List(24) { 0.08f })
    val spectrumBars: StateFlow<List<Float>> = _spectrumBars.asStateFlow()

    private val _elapsedSeconds = MutableStateFlow(0f)
    val elapsedSeconds: StateFlow<Float> = _elapsedSeconds.asStateFlow()

    @Volatile
    private var stopRequested = false

    fun requestStop() {
        stopRequested = true
    }

    @SuppressLint("MissingPermission")
    suspend fun captureWavSample(maxDurationMs: Long = 9_000L): ByteArray = withContext(Dispatchers.IO) {
        stopRequested = false
        val minBuf = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
            .coerceAtLeast(4096)
        val bufferSize = minBuf * 2

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            sampleRate,
            channelConfig,
            audioFormat,
            bufferSize
        )

        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("Microphone AudioRecord failed to initialize.")
        }

        val pcmOut = ByteArrayOutputStream()
        val shortBuffer = ShortArray(minBuf / 2)
        val byteBuffer = ByteArray(shortBuffer.size * 2)

        try {
            recorder.startRecording()
            _isRecording.value = true
            val startTime = System.currentTimeMillis()

            while (isActive && !stopRequested) {
                val elapsed = System.currentTimeMillis() - startTime
                _elapsedSeconds.value = elapsed / 1000f
                if (elapsed >= maxDurationMs) break

                val readCount = recorder.read(shortBuffer, 0, shortBuffer.size)
                if (readCount > 0) {
                    var sumSquares = 0.0
                    val barCount = 24
                    val chunk = (readCount / barCount).coerceAtLeast(1)
                    val bars = MutableList(barCount) { 0.08f }

                    for (b in 0 until barCount) {
                        var localPeak = 0
                        val startIdx = b * chunk
                        val endIdx = ((b + 1) * chunk).coerceAtMost(readCount)
                        for (i in startIdx until endIdx) {
                            val absSample = abs(shortBuffer[i].toInt())
                            if (absSample > localPeak) localPeak = absSample
                        }
                        bars[b] = (localPeak / 16000f).coerceIn(0.08f, 1.0f)
                    }

                    for (i in 0 until readCount) {
                        val s = shortBuffer[i].toDouble()
                        sumSquares += s * s
                    }
                    val rms = sqrt(sumSquares / readCount) / 14000.0
                    _amplitude.value = rms.toFloat().coerceIn(0.05f, 1.0f)
                    _spectrumBars.value = bars

                    ByteBuffer.wrap(byteBuffer, 0, readCount * 2)
                        .order(ByteOrder.LITTLE_ENDIAN)
                        .asShortBuffer()
                        .put(shortBuffer, 0, readCount)
                    pcmOut.write(byteBuffer, 0, readCount * 2)
                }
            }
        } finally {
            try {
                recorder.stop()
            } catch (_: Exception) {
            }
            recorder.release()
            _isRecording.value = false
            _amplitude.value = 0f
            _spectrumBars.value = List(24) { 0.08f }
            _elapsedSeconds.value = 0f
        }

        val pcmData = pcmOut.toByteArray()
        if (pcmData.isEmpty()) {
            throw IllegalStateException("No audio samples were captured.")
        }
        buildWavBytes(pcmData, sampleRate, 1, 16)
    }

    private fun buildWavBytes(
        pcmData: ByteArray,
        sampleRate: Int,
        channels: Int,
        bitsPerSample: Int
    ): ByteArray {
        val totalDataLen = pcmData.size + 36
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(totalDataLen)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1.toShort())
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort((channels * bitsPerSample / 8).toShort())
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(pcmData.size)
        }.array()

        return header + pcmData
    }
}
