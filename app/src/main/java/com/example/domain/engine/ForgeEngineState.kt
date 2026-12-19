package com.example.domain.engine

sealed interface ForgeError {
    val detail: String

    data class DuplicateRequest(
        override val detail: String = "Duplicate request already in progress",
    ) : ForgeError

    data class RateLimitExceeded(
        val retryAfterMs: Long,
        override val detail: String = "Rate limit active",
    ) : ForgeError

    data class ValidationError(
        override val detail: String,
    ) : ForgeError

    data class MediaTooLarge(
        val sizeBytes: Long,
        val limitBytes: Long,
        override val detail: String,
    ) : ForgeError

    data class Timeout(
        override val detail: String = "Request timed out",
    ) : ForgeError

    data class NetworkUnavailable(
        override val detail: String = "Network unavailable",
    ) : ForgeError

    data class ProviderNotConfigured(
        val providerName: String,
        val missingRequirement: String,
        override val detail: String = "$providerName missing $missingRequirement",
    ) : ForgeError

    data class AppCheckError(
        override val detail: String,
    ) : ForgeError

    data class RemoteServiceError(
        val code: Int? = null,
        override val detail: String,
    ) : ForgeError

    data class AudioProcessingError(
        override val detail: String,
    ) : ForgeError
}

class ForgeException(val forgeError: ForgeError, cause: Throwable? = null) :
    Exception(forgeError.detail, cause)

enum class EngineModule {
    CREATOR_AI,
    VOICE_AI,
    SUBTITLES_AI,
    AUDIO_STUDIO,
}

sealed interface EngineState<out T> {
    data object Idle : EngineState<Nothing>
    data object Validating : EngineState<Nothing>
    data class Running(
        val module: EngineModule,
        val providerName: String,
        val phase: String,
        val usedFallback: Boolean = false,
    ) : EngineState<Nothing>

    data class Streaming(
        val module: EngineModule,
        val partialText: String,
        val modelUsed: String,
        val usedFallback: Boolean = false,
    ) : EngineState<Nothing>

    data class Completed<T>(
        val data: T,
        val modelUsed: String,
        val usedFallback: Boolean = false,
    ) : EngineState<T>

    data class Failed(
        val error: ForgeError,
    ) : EngineState<Nothing>
}
