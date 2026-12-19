package com.example.data.providers

import android.util.Log
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

const val GEMINI_PRIMARY_MODEL = "gemini-4-hydrogen"
const val GEMINI_FALLBACK_MODEL = "gemini-3.5-flash-lite"
const val GEMINI_TTS_PRIMARY_MODEL = "gemini-3.8-flash-tts"
const val GEMINI_TTS_FALLBACK_MODEL = "gemini-3.8-flash-lite-tts"

private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L
private const val TAG = "GeminiFailover"

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
    "temporarily",
    "internal error",
    "try again",
)

data class FailoverResult<T>(
    val value: T,
    val modelUsed: String,
    val usedFallback: Boolean,
)

fun isTransientGeminiFailure(error: Exception): Boolean {
    if (error is RequestTimeoutException ||
        error is QuotaExceededException ||
        error is java.net.SocketTimeoutException
    ) {
        return true
    }
    if (error is ServerException) {
        val message = error.message.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
            TRANSIENT_PHRASES.any { it in message }
    }
    val msg = error.message.orEmpty().lowercase()
    return TRANSIENT_PHRASES.any { it in msg } && !NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)
}

suspend fun <T> runGeminiWithFallback(
    primary: GenerativeModel,
    fallback: GenerativeModel,
    primaryName: String,
    fallbackName: String,
    primaryTimeoutMs: Long = PRIMARY_TIMEOUT_MS,
    fallbackTimeoutMs: Long = FALLBACK_TIMEOUT_MS,
    block: suspend (model: GenerativeModel, modelName: String, usedFallback: Boolean) -> T,
): FailoverResult<T> {
    try {
        val result = withTimeout(primaryTimeoutMs) {
            block(primary, primaryName, false)
        }
        return FailoverResult(result, primaryName, false)
    } catch (e: TimeoutCancellationException) {
        currentCoroutineContext().ensureActive()
        Log.w(TAG, "Primary model $primaryName timed out after ${primaryTimeoutMs}ms; switching to $fallbackName", e)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (!isTransientGeminiFailure(e)) {
            throw e
        }
        Log.w(TAG, "Primary model $primaryName hit transient error; switching to $fallbackName", e)
    }

    val fallbackResult = withTimeout(fallbackTimeoutMs) {
        block(fallback, fallbackName, true)
    }
    return FailoverResult(fallbackResult, fallbackName, true)
}
