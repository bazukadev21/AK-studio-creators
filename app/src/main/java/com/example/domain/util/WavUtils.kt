package com.example.domain.util

import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

data class WavData(
    val sampleRateHz: Int,
    val channels: Int,
    val bitsPerSample: Int,
    val pcmBytes: ByteArray,
) {
    val bytesPerSample: Int get() = (bitsPerSample / 8).coerceAtLeast(1)
    val bytesPerFrame: Int get() = bytesPerSample * channels.coerceAtLeast(1)
    val durationMs: Long
        get() {
            val frames = pcmBytes.size / bytesPerFrame.coerceAtLeast(1)
            return if (sampleRateHz > 0) (frames * 1000L) / sampleRateHz else 0L
        }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is WavData) return false
        return sampleRateHz == other.sampleRateHz &&
            channels == other.channels &&
            bitsPerSample == other.bitsPerSample &&
            pcmBytes.contentEquals(other.pcmBytes)
    }

    override fun hashCode(): Int {
        var result = sampleRateHz
        result = 31 * result + channels
        result = 31 * result + bitsPerSample
        result = 31 * result + pcmBytes.contentHashCode()
        return result
    }
}

/**
 * Pure Kotlin RIFF/WAV utilities for wrapping raw PCM returned by TTS models,
 * parsing WAV chunks safely, peak-normalizing, and trimming ranges.
 */
object WavUtils {
    private const val RIFF_HEADER_SIZE = 44

    fun hasRiffWavHeader(bytes: ByteArray): Boolean {
        if (bytes.size < 12) return false
        return bytes[0] == 'R'.code.toByte() &&
            bytes[1] == 'I'.code.toByte() &&
            bytes[2] == 'F'.code.toByte() &&
            bytes[3] == 'F'.code.toByte() &&
            bytes[8] == 'W'.code.toByte() &&
            bytes[9] == 'A'.code.toByte() &&
            bytes[10] == 'V'.code.toByte() &&
            bytes[11] == 'E'.code.toByte()
    }

    fun ensureWavContainer(
        bytes: ByteArray,
        sampleRateHz: Int = 24_000,
        channels: Int = 1,
        bitsPerSample: Int = 16,
    ): ByteArray {
        if (hasRiffWavHeader(bytes)) return bytes
        return wrapPcmAsWav(bytes, sampleRateHz, channels, bitsPerSample)
    }

    fun wrapPcmAsWav(
        pcmBytes: ByteArray,
        sampleRateHz: Int = 24_000,
        channels: Int = 1,
        bitsPerSample: Int = 16,
    ): ByteArray {
        val byteRate = sampleRateHz * channels * bitsPerSample / 8
        val blockAlign = channels * bitsPerSample / 8
        val totalDataLen = pcmBytes.size + 36
        val buffer = ByteBuffer.allocate(RIFF_HEADER_SIZE + pcmBytes.size)
            .order(ByteOrder.LITTLE_ENDIAN)

        buffer.put('R'.code.toByte())
        buffer.put('I'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.put('F'.code.toByte())
        buffer.putInt(totalDataLen)
        buffer.put('W'.code.toByte())
        buffer.put('A'.code.toByte())
        buffer.put('V'.code.toByte())
        buffer.put('E'.code.toByte())

        buffer.put('f'.code.toByte())
        buffer.put('m'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put(' '.code.toByte())
        buffer.putInt(16) // PCM subchunk size
        buffer.putShort(1.toShort()) // AudioFormat = PCM
        buffer.putShort(channels.toShort())
        buffer.putInt(sampleRateHz)
        buffer.putInt(byteRate)
        buffer.putShort(blockAlign.toShort())
        buffer.putShort(bitsPerSample.toShort())

        buffer.put('d'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.put('t'.code.toByte())
        buffer.put('a'.code.toByte())
        buffer.putInt(pcmBytes.size)
        buffer.put(pcmBytes)

        return buffer.array()
    }

    fun parseWav(bytes: ByteArray): WavData? {
        if (!hasRiffWavHeader(bytes) || bytes.size < RIFF_HEADER_SIZE) return null
        val buffer = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        var offset = 12
        var sampleRate = 24_000
        var channels = 1
        var bitsPerSample = 16
        var audioFormat = 1
        var dataOffset = -1
        var dataSize = 0

        while (offset + 8 <= bytes.size) {
            val chunkId = String(bytes, offset, 4, Charsets.US_ASCII)
            val chunkSize = buffer.getInt(offset + 4)
            if (chunkSize < 0) return null
            val payloadStart = offset + 8
            if (payloadStart + chunkSize > bytes.size && chunkId != "data") break

            when (chunkId) {
                "fmt " -> {
                    if (chunkSize >= 16) {
                        audioFormat = buffer.getShort(payloadStart).toInt() and 0xFFFF
                        channels = buffer.getShort(payloadStart + 2).toInt() and 0xFFFF
                        sampleRate = buffer.getInt(payloadStart + 4)
                        bitsPerSample = buffer.getShort(payloadStart + 14).toInt() and 0xFFFF
                    }
                }
                "data" -> {
                    dataOffset = payloadStart
                    dataSize = min(chunkSize, bytes.size - payloadStart)
                    break
                }
            }
            val padded = if (chunkSize % 2 == 1) chunkSize + 1 else chunkSize
            offset = payloadStart + padded
        }

        if (audioFormat != 1 || dataOffset < 0 || dataSize <= 0 || bitsPerSample != 16) {
            return null
        }

        val pcm = bytes.copyOfRange(dataOffset, dataOffset + dataSize)
        return WavData(sampleRate, channels, bitsPerSample, pcm)
    }

    fun normalizePeakPcm16(wav: WavData, targetPeakDb: Float = -1.0f): WavData {
        val sampleCount = wav.pcmBytes.size / 2
        if (sampleCount == 0) return wav
        val readBuf = ByteBuffer.wrap(wav.pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        var maxAmp = 0
        for (i in 0 until sampleCount) {
            val sample = abs(readBuf.getShort(i * 2).toInt())
            if (sample > maxAmp) maxAmp = sample
        }
        if (maxAmp == 0) return wav

        val targetAmp = (32767.0 * 10.0.pow(targetPeakDb / 20.0)).coerceIn(1.0, 32767.0)
        val gain = targetAmp / maxAmp.toDouble()

        val outBytes = ByteArray(wav.pcmBytes.size)
        val writeBuf = ByteBuffer.wrap(outBytes).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            val sample = readBuf.getShort(i * 2).toInt()
            val scaled = (sample * gain).roundToInt().coerceIn(-32768, 32767)
            writeBuf.putShort(i * 2, scaled.toShort())
        }
        return wav.copy(pcmBytes = outBytes)
    }

    fun trimPcm16(wav: WavData, startFraction: Float, endFraction: Float): WavData {
        val safeStart = startFraction.coerceIn(0f, 0.98f)
        val safeEnd = max(safeStart + 0.02f, endFraction.coerceIn(0.02f, 1f))
        val frameSize = wav.bytesPerFrame.coerceAtLeast(2)
        val totalFrames = wav.pcmBytes.size / frameSize
        val startFrame = (totalFrames * safeStart).toInt().coerceIn(0, totalFrames)
        val endFrame = (totalFrames * safeEnd).toInt().coerceIn(startFrame, totalFrames)
        val startByte = startFrame * frameSize
        val endByte = min(wav.pcmBytes.size, endFrame * frameSize)
        if (endByte <= startByte) return wav
        return wav.copy(pcmBytes = wav.pcmBytes.copyOfRange(startByte, endByte))
    }

    fun parseSampleRateFromMime(mimeType: String, defaultRate: Int = 24_000): Int {
        val regex = Regex("rate=(\\d+)", RegexOption.IGNORE_CASE)
        return regex.find(mimeType)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: defaultRate
    }
}
