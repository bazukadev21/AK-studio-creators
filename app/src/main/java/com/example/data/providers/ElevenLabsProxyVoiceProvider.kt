package com.example.data.providers

import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioSynthesisResult
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import com.example.domain.providers.VoiceSynthesisProvider
import com.example.domain.util.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * Production-ready adapter for ElevenLabs via a secure HTTPS backend proxy.
 * SECURITY: No ELEVENLABS_API_KEY is ever stored in or sent from Android.
 * Your proxy must verify authentication/rate-limits server-side and accept:
 *   POST { "text": "...", "voiceId": "...", "languageCode": "...", "speed": 1.0 }
 * returning audio/mpeg or audio/wav bytes.
 */
class ElevenLabsProxyVoiceProvider(
    private val settingsProvider: () -> EngineSettings,
) : VoiceSynthesisProvider {

    override val providerId: ProviderId = ProviderId.ELEVENLABS_PROXY
    override val displayName: String = "ElevenLabs Proxy"

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val defaultVoices = listOf(
        VoiceOption("21m00Tcm4TlvDq8ikWAM", "Rachel (Proxy)", "Expressive · Default", providerId),
        VoiceOption("EXAVITQu4vr4xnSDxMaL", "Bella (Proxy)", "Warm · Narrative", providerId),
        VoiceOption("ErXwobaYiN019PkySvjV", "Antoni (Proxy)", "Balanced · Studio", providerId),
        VoiceOption("TxGEqnHWrfWFTfGW9XjX", "Josh (Proxy)", "Deep · Creator", providerId),
    )

    override fun status(): ProviderStatus {
        val settings = settingsProvider()
        val configured = settings.isElevenLabsConfigured
        return ProviderStatus(
            id = providerId,
            name = displayName,
            isConfigured = configured,
            modelInfo = if (configured) "HTTPS Backend Proxy" else "Awaiting proxy URL",
            supportsSpeedControl = true,
            supportsPitchControl = true,
            missingRequirement = if (configured) null else "HTTPS Backend Proxy URL (holding ELEVENLABS_API_KEY server-side)",
        )
    }

    override fun availableVoices(): List<VoiceOption> {
        val customId = settingsProvider().elevenLabsVoiceId.trim()
        return if (customId.isNotEmpty()) {
            listOf(
                VoiceOption(customId, "Custom (${customId.take(8)}…)", "Configured Voice ID", providerId),
            ) + defaultVoices
        } else {
            defaultVoices
        }
    }

    override suspend fun synthesize(request: VoiceSynthesisRequest): AudioSynthesisResult {
        val settings = settingsProvider()
        val endpoint = settings.elevenLabsProxyUrl.trim()
        if (!settings.isElevenLabsConfigured) {
            throw ForgeException(
                ForgeError.ProviderNotConfigured(
                    providerName = displayName,
                    missingRequirement = "HTTPS Backend Proxy URL (holding ELEVENLABS_API_KEY server-side)",
                ),
            )
        }

        val voiceId = request.voiceId.ifBlank {
            settings.elevenLabsVoiceId.trim().ifBlank { "21m00Tcm4TlvDq8ikWAM" }
        }
        val payload = JSONObject().apply {
            put("text", request.text)
            put("voiceId", voiceId)
            put("languageCode", request.languageCode)
            put("speed", request.speed.toDouble())
            if (request.styleDirection.isNotBlank()) {
                put("styleDirection", request.styleDirection)
            }
        }.toString()

        val httpRequest = Request.Builder()
            .url(endpoint)
            .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
            .header("Accept", "audio/mpeg, audio/wav")
            .build()

        return withContext(Dispatchers.IO) {
            client.newCall(httpRequest).execute().use { response ->
                if (!response.isSuccessful) {
                    val bodyPreview = response.body?.string()?.take(200).orEmpty()
                    throw ForgeException(
                        ForgeError.RemoteServiceError(
                            code = response.code,
                            detail = "Proxy returned HTTP ${response.code}${if (bodyPreview.isNotBlank()) ": $bodyPreview" else ""}",
                        ),
                    )
                }
                val contentType = response.header("Content-Type").orEmpty().lowercase()
                val rawBytes = response.body?.bytes()
                    ?: throw ForgeException(
                        ForgeError.RemoteServiceError(detail = "Proxy returned empty audio body."),
                    )
                if (rawBytes.isEmpty()) {
                    throw ForgeException(
                        ForgeError.RemoteServiceError(detail = "Proxy returned zero audio bytes."),
                    )
                }

                val isWav = contentType.contains("wav") || WavUtils.hasRiffWavHeader(rawBytes)
                val finalBytes = rawBytes
                val mimeType = if (isWav) "audio/wav" else "audio/mpeg"
                val ext = if (isWav) "wav" else "mp3"
                val parsedWav = if (isWav) WavUtils.parseWav(finalBytes) else null

                AudioSynthesisResult(
                    audioBytes = finalBytes,
                    mimeType = mimeType,
                    fileExtension = ext,
                    providerId = providerId,
                    modelUsed = "elevenlabs-proxy",
                    voiceUsed = voiceId,
                    durationMs = parsedWav?.durationMs ?: 0L,
                    sampleRateHz = parsedWav?.sampleRateHz ?: 44_100,
                )
            }
        }
    }
}
