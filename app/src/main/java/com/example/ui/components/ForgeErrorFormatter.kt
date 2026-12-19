package com.example.ui.components

import android.content.Context
import com.example.R
import com.example.domain.engine.ForgeError
import com.example.domain.util.SubtitleFormatter

fun ForgeError.toUserMessage(context: Context): String = when (this) {
    is ForgeError.DuplicateRequest ->
        context.getString(R.string.error_duplicate)
    is ForgeError.RateLimitExceeded ->
        context.getString(R.string.error_rate_limit, ((retryAfterMs + 999L) / 1000L).coerceAtLeast(1L))
    is ForgeError.Timeout ->
        context.getString(R.string.error_timeout)
    is ForgeError.NetworkUnavailable ->
        context.getString(R.string.error_network)
    is ForgeError.MediaTooLarge ->
        context.getString(R.string.error_media_too_large, SubtitleFormatter.formatFileSize(sizeBytes))
    is ForgeError.ProviderNotConfigured ->
        context.getString(R.string.error_provider_not_configured, providerName, missingRequirement)
    is ForgeError.ValidationError ->
        detail.ifBlank { context.getString(R.string.error_validation) }
    is ForgeError.AppCheckError ->
        detail
    is ForgeError.RemoteServiceError ->
        detail
    is ForgeError.AudioProcessingError ->
        detail
}
