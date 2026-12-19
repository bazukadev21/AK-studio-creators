package com.example.domain.providers

import com.example.domain.model.AudioSynthesisResult
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.TextGenerationRequest
import com.example.domain.model.TextStreamChunk
import com.example.domain.model.TranscriptionResult
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import kotlinx.coroutines.flow.Flow

/**
 * Pure provider contracts designed to stay UI- and Android-independent
 * so future Windows/KMP clients can swap implementations cleanly.
 */
interface TextAIProvider {
    val providerId: ProviderId
    val displayName: String
    fun status(): ProviderStatus
    fun streamText(request: TextGenerationRequest): Flow<TextStreamChunk>
}

interface VoiceSynthesisProvider {
    val providerId: ProviderId
    val displayName: String
    fun status(): ProviderStatus
    fun availableVoices(): List<VoiceOption>
    suspend fun synthesize(request: VoiceSynthesisRequest): AudioSynthesisResult
}

data class ExtractedAudio(
    val filePath: String,
    val mimeType: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val wasExtractedFromVideo: Boolean,
    val isTemporary: Boolean,
)

interface MediaExtractorProvider {
    suspend fun prepareAudioForTranscription(
        sourceUriString: String,
        sourceDisplayName: String,
    ): ExtractedAudio
}

interface TranscriptionProvider {
    val providerId: ProviderId
    val displayName: String
    fun status(): ProviderStatus
    suspend fun transcribe(
        audioBytes: ByteArray,
        mimeType: String,
        languageHint: String,
    ): TranscriptionResult
}

interface AudioProcessor {
    suspend fun normalizePeak(
        inputPath: String,
        outputPath: String,
        targetPeakDb: Float = -1.0f,
    ): ProcessedAudioInfo

    suspend fun trimRange(
        inputPath: String,
        outputPath: String,
        startFraction: Float,
        endFraction: Float,
    ): ProcessedAudioInfo
}

data class ProcessedAudioInfo(
    val filePath: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sampleRateHz: Int,
)
