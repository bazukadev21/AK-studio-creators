package com.example.data.providers

import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.providers.AudioProcessor
import com.example.domain.providers.ProcessedAudioInfo
import com.example.domain.util.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class LocalWavAudioProcessor : AudioProcessor {

    override suspend fun normalizePeak(
        inputPath: String,
        outputPath: String,
        targetPeakDb: Float,
    ): ProcessedAudioInfo = withContext(Dispatchers.IO) {
        val wav = loadWavOrThrow(inputPath)
        val normalized = WavUtils.normalizePeakPcm16(wav, targetPeakDb)
        writeWav(normalized, outputPath)
    }

    override suspend fun trimRange(
        inputPath: String,
        outputPath: String,
        startFraction: Float,
        endFraction: Float,
    ): ProcessedAudioInfo = withContext(Dispatchers.IO) {
        val wav = loadWavOrThrow(inputPath)
        val trimmed = WavUtils.trimPcm16(wav, startFraction, endFraction)
        writeWav(trimmed, outputPath)
    }

    private fun loadWavOrThrow(path: String) =
        File(path).takeIf { it.exists() }?.let { file ->
            WavUtils.parseWav(file.readBytes())
                ?: throw ForgeException(
                    ForgeError.AudioProcessingError(
                        "Only uncompressed 16-bit PCM WAV files support local processing.",
                    ),
                )
        } ?: throw ForgeException(
            ForgeError.AudioProcessingError("Source audio file not found."),
        )

    private fun writeWav(wav: com.example.domain.util.WavData, outputPath: String): ProcessedAudioInfo {
        val outFile = File(outputPath)
        outFile.parentFile?.mkdirs()
        val encoded = WavUtils.wrapPcmAsWav(
            pcmBytes = wav.pcmBytes,
            sampleRateHz = wav.sampleRateHz,
            channels = wav.channels,
            bitsPerSample = wav.bitsPerSample,
        )
        outFile.writeBytes(encoded)
        return ProcessedAudioInfo(
            filePath = outFile.absolutePath,
            durationMs = wav.durationMs,
            sizeBytes = outFile.length(),
            sampleRateHz = wav.sampleRateHz,
        )
    }
}
