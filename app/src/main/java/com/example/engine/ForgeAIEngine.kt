package com.example.engine

import com.example.domain.engine.EngineModule
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioSynthesisResult
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.TextGenerationRequest
import com.example.domain.model.TextStreamChunk
import com.example.domain.model.TranscriptionResult
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import com.example.domain.providers.AudioProcessor
import com.example.domain.providers.ExtractedAudio
import com.example.domain.providers.MediaExtractorProvider
import com.example.domain.providers.ProcessedAudioInfo
import com.example.domain.providers.TextAIProvider
import com.example.domain.providers.TranscriptionProvider
import com.example.domain.providers.VoiceSynthesisProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.net.UnknownHostException
import java.security.MessageDigest
import java.util.ArrayDeque
import java.util.concurrent.ConcurrentHashMap

class ForgeAIEngine(
    private val textProvider: TextAIProvider,
    private val voiceProviders: Map<ProviderId, VoiceSynthesisProvider>,
    private val mediaExtractor: MediaExtractorProvider,
    private val transcriptionProvider: TranscriptionProvider,
    private val audioProcessor: AudioProcessor,
    private val maxRequestsPerMinute: Int = 18,
    private val maxTextInputChars: Int = 12_000,
    private val maxVoiceInputChars: Int = 4_000,
    private val maxInlineMediaBytes: Long = 20L * 1024L * 1024L,
    private val errorLogger: (String, Throwable?) -> Unit = { _, _ -> },
) {
    private val inFlightKeys = ConcurrentHashMap.newKeySet<String>()
    private val rateMutex = Mutex()
    private val requestTimestamps = ArrayDeque<Long>()

    @Volatile
    private var currentSettings: EngineSettings = EngineSettings()

    fun updateSettings(settings: EngineSettings) {
        currentSettings = settings
    }

    fun providerStatuses(): List<ProviderStatus> {
        val list = mutableListOf<ProviderStatus>()
        list.add(textProvider.status())
        voiceProviders.values.forEach { list.add(it.status()) }
        list.add(transcriptionProvider.status())
        return list
    }

    fun availableVoiceProviders(): List<VoiceSynthesisProvider> = voiceProviders.values.toList()

    fun voicesFor(providerId: ProviderId): List<VoiceOption> =
        voiceProviders[providerId]?.availableVoices().orEmpty()

    fun streamCreatorText(request: TextGenerationRequest): Flow<TextStreamChunk> = flow {
        val trimmed = request.prompt.trim()
        if (trimmed.length < 3) {
            throw ForgeException(ForgeError.ValidationError("Input must be at least 3 characters."))
        }
        if (trimmed.length > maxTextInputChars) {
            throw ForgeException(
                ForgeError.ValidationError("Input exceeds $maxTextInputChars characters."),
            )
        }

        val fingerprint = buildFingerprint(
            EngineModule.CREATOR_AI,
            "${request.mode.name}|${request.language.code}|${request.platform.name}|${request.tone.name}|$trimmed",
        )
        acquireSlotOrThrow(fingerprint)
        try {
            textProvider.streamText(request.copy(prompt = trimmed)).collect { chunk ->
                emit(chunk)
            }
        } finally {
            inFlightKeys.remove(fingerprint)
        }
    }.catch { error ->
        if (error is CancellationException && error !is TimeoutCancellationException) {
            throw error
        }
        val mapped = mapThrowable(error)
        errorLogger("Creator AI failed: ${mapped.detail}", error)
        throw ForgeException(mapped, error)
    }.onCompletion {
        // Flow finality already handled in try/finally
    }

    suspend fun synthesizeVoice(request: VoiceSynthesisRequest): AudioSynthesisResult {
        val trimmed = request.text.trim()
        if (trimmed.isEmpty()) {
            throw ForgeException(ForgeError.ValidationError("Please enter text to synthesize."))
        }
        if (trimmed.length > maxVoiceInputChars) {
            throw ForgeException(
                ForgeError.ValidationError("Voice text exceeds $maxVoiceInputChars characters."),
            )
        }

        val provider = voiceProviders[request.providerId]
            ?: throw ForgeException(
                ForgeError.ProviderNotConfigured(
                    providerName = request.providerId.displayName,
                    missingRequirement = "Registered voice provider",
                ),
            )

        val status = provider.status()
        if (!status.isConfigured) {
            throw ForgeException(
                ForgeError.ProviderNotConfigured(
                    providerName = provider.displayName,
                    missingRequirement = status.missingRequirement ?: "Backend configuration",
                ),
            )
        }

        val fingerprint = buildFingerprint(
            EngineModule.VOICE_AI,
            "${request.providerId.name}|${request.voiceId}|${request.languageCode}|${request.styleDirection}|${request.speed}|${request.pitch}|$trimmed",
        )
        acquireSlotOrThrow(fingerprint)
        return try {
            provider.synthesize(request.copy(text = trimmed))
        } catch (e: TimeoutCancellationException) {
            val mapped = ForgeError.Timeout()
            errorLogger("Voice synthesis timed out", e)
            throw ForgeException(mapped, e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mapped = mapThrowable(e)
            errorLogger("Voice synthesis failed: ${mapped.detail}", e)
            throw ForgeException(mapped, e)
        } finally {
            inFlightKeys.remove(fingerprint)
        }
    }

    suspend fun extractAudio(
        sourceUriString: String,
        sourceDisplayName: String,
    ): ExtractedAudio {
        if (sourceUriString.isBlank()) {
            throw ForgeException(ForgeError.ValidationError("No media file selected."))
        }
        return try {
            mediaExtractor.prepareAudioForTranscription(sourceUriString, sourceDisplayName)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mapped = mapThrowable(e)
            errorLogger("Audio extraction failed: ${mapped.detail}", e)
            throw ForgeException(mapped, e)
        }
    }

    suspend fun transcribePreparedAudio(
        extracted: ExtractedAudio,
        languageHint: String,
    ): TranscriptionResult {
        val file = File(extracted.filePath)
        if (!file.exists() || !file.canRead()) {
            throw ForgeException(ForgeError.ValidationError("Prepared audio file could not be read."))
        }
        val size = file.length()
        if (size <= 0L) {
            throw ForgeException(ForgeError.ValidationError("Audio file is empty."))
        }
        if (size > maxInlineMediaBytes) {
            throw ForgeException(
                ForgeError.MediaTooLarge(
                    sizeBytes = size,
                    limitBytes = maxInlineMediaBytes,
                    detail = "Audio size $size exceeds inline limit $maxInlineMediaBytes",
                ),
            )
        }

        val fingerprint = buildFingerprint(
            EngineModule.SUBTITLES_AI,
            "${file.absolutePath}|$size|$languageHint",
        )
        acquireSlotOrThrow(fingerprint)
        return try {
            val bytes = withContext(Dispatchers.IO) { file.readBytes() }
            transcriptionProvider.transcribe(bytes, extracted.mimeType, languageHint)
        } catch (e: TimeoutCancellationException) {
            throw ForgeException(ForgeError.Timeout(), e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            val mapped = mapThrowable(e)
            errorLogger("Transcription failed: ${mapped.detail}", e)
            throw ForgeException(mapped, e)
        } finally {
            inFlightKeys.remove(fingerprint)
        }
    }

    suspend fun normalizeWav(
        inputPath: String,
        outputPath: String,
        targetPeakDb: Float = -1.0f,
    ): ProcessedAudioInfo = try {
        audioProcessor.normalizePeak(inputPath, outputPath, targetPeakDb)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ForgeException(mapThrowable(e), e)
    }

    suspend fun trimWav(
        inputPath: String,
        outputPath: String,
        startFraction: Float,
        endFraction: Float,
    ): ProcessedAudioInfo = try {
        audioProcessor.trimRange(inputPath, outputPath, startFraction, endFraction)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw ForgeException(mapThrowable(e), e)
    }

    private suspend fun acquireSlotOrThrow(fingerprint: String) {
        if (!inFlightKeys.add(fingerprint)) {
            throw ForgeException(ForgeError.DuplicateRequest())
        }
        try {
            val now = System.currentTimeMillis()
            val windowMs = 60_000L
            rateMutex.withLock {
                while (requestTimestamps.isNotEmpty() && now - requestTimestamps.first() > windowMs) {
                    requestTimestamps.removeFirst()
                }
                if (requestTimestamps.size >= maxRequestsPerMinute) {
                    val oldest = requestTimestamps.first()
                    val retryAfter = (windowMs - (now - oldest)).coerceAtLeast(1_000L)
                    throw ForgeException(ForgeError.RateLimitExceeded(retryAfterMs = retryAfter))
                }
                requestTimestamps.addLast(now)
            }
        } catch (e: Throwable) {
            inFlightKeys.remove(fingerprint)
            throw e
        }
    }

    private fun buildFingerprint(module: EngineModule, payload: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${module.name}:$payload".toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun mapThrowable(error: Throwable): ForgeError {
        if (error is ForgeException) return error.forgeError
        if (error is TimeoutCancellationException) return ForgeError.Timeout()
        if (error is UnknownHostException || error is IOException) {
            return ForgeError.NetworkUnavailable(error.localizedMessage ?: "Network unavailable")
        }
        val msg = error.localizedMessage.orEmpty()
        val lower = msg.lowercase()
        return when {
            "app check" in lower || "403" in lower ->
                ForgeError.AppCheckError(msg.ifBlank { "App Check attestation failed (HTTP 403)." })
            "timeout" in lower || "deadline exceeded" in lower ->
                ForgeError.Timeout(msg.ifBlank { "Request timed out." })
            "quota" in lower || "429" in lower || "rate limit" in lower ->
                ForgeError.RemoteServiceError(code = 429, detail = msg.ifBlank { "Quota exceeded." })
            "503" in lower || "overloaded" in lower || "unavailable" in lower ->
                ForgeError.RemoteServiceError(code = 503, detail = msg.ifBlank { "Service temporarily unavailable." })
            else ->
                ForgeError.RemoteServiceError(detail = msg.ifBlank { "Unexpected AI service error." })
        }
    }
}
