package com.example.data.providers

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice as AndroidVoice
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioSynthesisResult
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import com.example.domain.providers.VoiceSynthesisProvider
import com.example.domain.util.WavUtils
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Independent offline TTS engine powered by Android's native TextToSpeech service.
 * Zero internet, zero API keys, and zero Gemini dependency. Supports real hardware
 * speech rate and pitch controls and automatically peak-normalizes rendered WAV
 * output to -0.8 dB for loud, clear playback.
 *
 * Transparency: Voices reported here belong to the user's installed Android system
 * TTS engine (e.g., Google Speech Services, Samsung TTS, etc.) and are labeled honestly.
 */
class LocalAndroidTtsProvider(
    context: Context,
) : VoiceSynthesisProvider {

    private val appContext = context.applicationContext
    override val providerId: ProviderId = ProviderId.LOCAL_ANDROID_TTS
    override val displayName: String = "AK Local (Android TTS)"

    private val initMutex = Mutex()
    private val synthMutex = Mutex()
    @Volatile
    private var tts: TextToSpeech? = null
    @Volatile
    private var isInitialized: Boolean = false
    @Volatile
    private var cachedVoices: List<VoiceOption> = defaultPlaceholderVoices()

    init {
        // Warm up lazily on a background-safe attempt without blocking app startup
        tryStartInitAsync()
    }

    private fun tryStartInitAsync() {
        runCatching {
            val engineRef = arrayOfNulls<TextToSpeech>(1)
            engineRef[0] = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val ready = engineRef[0]
                    tts = ready
                    isInitialized = true
                    cachedVoices = buildInstalledVoiceList(ready)
                } else {
                    isInitialized = false
                }
            }
        }
    }

    private suspend fun ensureInitialized(): TextToSpeech = initMutex.withLock {
        val current = tts
        if (isInitialized && current != null) return current

        val ready = CompletableDeferred<Boolean>()
        val created = withContext(Dispatchers.Main) {
            TextToSpeech(appContext) { status ->
                ready.complete(status == TextToSpeech.SUCCESS)
            }
        }
        val ok = runCatching { withTimeout(8_000L) { ready.await() } }.getOrDefault(false)
        if (!ok) {
            runCatching { created.shutdown() }
            throw ForgeException(
                ForgeError.ProviderNotConfigured(
                    providerName = displayName,
                    missingRequirement = "Android System TTS engine unavailable on this device",
                ),
            )
        }
        tts = created
        isInitialized = true
        cachedVoices = buildInstalledVoiceList(created)
        created
    }

    private fun buildInstalledVoiceList(engine: TextToSpeech?): List<VoiceOption> {
        val rawVoices: Set<AndroidVoice> = runCatching { engine?.voices }.getOrNull().orEmpty()
        if (rawVoices.isEmpty()) return defaultPlaceholderVoices()

        val sorted = rawVoices
            .filter { !it.isNetworkConnectionRequired || it.locale.language in setOf("es", "en") }
            .sortedWith(
                compareBy<AndroidVoice>(
                    {
                        when (it.locale.language) {
                            "es" -> 0
                            "en" -> 1
                            else -> 2
                        }
                    },
                    { it.isNetworkConnectionRequired },
                    { -it.quality },
                    { it.name },
                ),
            )
            .take(24)

        if (sorted.isEmpty()) return defaultPlaceholderVoices()

        val mapped = sorted.mapIndexed { idx, voice ->
            val langCode = voice.locale.language.lowercase(Locale.ROOT)
            val region = voice.locale.country.uppercase(Locale.ROOT)
            val localeLabel = if (region.isNotBlank()) "${voice.locale.displayLanguage} ($region)" else voice.locale.displayLanguage
            val offlineTag = if (!voice.isNetworkConnectionRequired) "Offline" else "Online"
            val category = when (langCode) {
                "es" -> "Spanish"
                "en" -> "English"
                else -> "Other"
            }
            val friendlyName = when (langCode) {
                "es" -> "Sistema ES ${idx + 1}"
                "en" -> "System EN ${idx + 1}"
                else -> "${voice.locale.displayLanguage.replaceFirstChar { it.uppercase() }} ${idx + 1}"
            }
            VoiceOption(
                id = voice.name,
                displayName = friendlyName,
                characterHint = "$localeLabel · $offlineTag",
                providerId = providerId,
                category = category,
                isFeatured = !voice.isNetworkConnectionRequired && langCode == "es" && idx < 2,
                hintEs = "$localeLabel · ${if (!voice.isNetworkConnectionRequired) "Sin internet" else "Red"}",
                defaultLanguageCode = "${langCode}-${region.ifBlank { if (langCode == "es") "ES" else "US" }}",
            )
        }
        return mapped
    }

    private fun defaultPlaceholderVoices(): List<VoiceOption> = listOf(
        VoiceOption(
            id = "local_es_default",
            displayName = "Sistema Español",
            characterHint = "Device TTS · Offline",
            providerId = providerId,
            category = "Spanish",
            isFeatured = true,
            hintEs = "Voz del dispositivo · Sin internet",
            defaultLanguageCode = "es-ES",
        ),
        VoiceOption(
            id = "local_en_default",
            displayName = "System English",
            characterHint = "Device TTS · Offline",
            providerId = providerId,
            category = "English",
            hintEs = "Voz del dispositivo · Inglés",
            defaultLanguageCode = "en-US",
        ),
    )

    override fun status(): ProviderStatus = ProviderStatus(
        id = providerId,
        name = displayName,
        isConfigured = true,
        modelInfo = if (isInitialized) {
            "On-device Android TTS (${cachedVoices.size} voices)"
        } else {
            "On-device Android TTS (offline, initializes on demand)"
        },
        supportsSpeedControl = true,
        supportsPitchControl = true,
    )

    override fun availableVoices(): List<VoiceOption> = cachedVoices

    override suspend fun synthesize(request: VoiceSynthesisRequest): AudioSynthesisResult = synthMutex.withLock {
        val engine = ensureInitialized()
        val tempFile = File(appContext.cacheDir, "ak_local_tts_${UUID.randomUUID()}.wav")
        try {
            val utteranceId = UUID.randomUUID().toString()
            val completion = CompletableDeferred<Boolean>()

            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) = Unit
                override fun onDone(id: String?) {
                    if (id == utteranceId) completion.complete(true)
                }

                @Deprecated("Deprecated in Java")
                override fun onError(id: String?) {
                    if (id == utteranceId) completion.complete(false)
                }

                override fun onError(id: String?, errorCode: Int) {
                    if (id == utteranceId) completion.complete(false)
                }
            })

            // Select matching voice or fallback locale
            val targetLocale = when {
                request.languageCode.startsWith("es", ignoreCase = true) -> Locale("es", "ES")
                request.languageCode.startsWith("en", ignoreCase = true) -> Locale.US
                else -> Locale.getDefault()
            }

            val requestedVoice = runCatching {
                engine.voices?.firstOrNull { it.name == request.voiceId }
            }.getOrNull()

            if (requestedVoice != null) {
                engine.voice = requestedVoice
            } else {
                val langResult = engine.setLanguage(targetLocale)
                if (langResult == TextToSpeech.LANG_MISSING_DATA || langResult == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.getDefault()
                }
            }

            engine.setSpeechRate(request.speed.coerceIn(0.5f, 2.0f))
            engine.setPitch(request.pitch.coerceIn(0.5f, 2.0f))

            val enqueueCode = engine.synthesizeToFile(request.text, Bundle(), tempFile, utteranceId)
            if (enqueueCode != TextToSpeech.SUCCESS) {
                throw ForgeException(
                    ForgeError.RemoteServiceError(
                        detail = "Local TTS engine could not synthesize this text (code $enqueueCode).",
                    ),
                )
            }

            val succeeded = withTimeout(45_000L) { completion.await() }
            if (!succeeded || !tempFile.exists() || tempFile.length() == 0L) {
                throw ForgeException(
                    ForgeError.RemoteServiceError(
                        detail = "Local TTS produced empty audio. Check installed voice packs in Android Settings.",
                    ),
                )
            }

            val rawBytes = withContext(Dispatchers.IO) { tempFile.readBytes() }
            val wavContainer = WavUtils.ensureWavContainer(rawBytes, sampleRateHz = 22_050, channels = 1, bitsPerSample = 16)
            val parsed = WavUtils.parseWav(wavContainer)
            // Peak-normalize local TTS to -0.8 dB so output is loud and crisp
            val finalWavBytes = if (parsed != null) {
                val loud = WavUtils.normalizePeakPcm16(parsed, targetPeakDb = -0.8f)
                WavUtils.wrapPcmAsWav(loud.pcmBytes, loud.sampleRateHz, loud.channels, loud.bitsPerSample)
            } else {
                wavContainer
            }
            val finalMeta = WavUtils.parseWav(finalWavBytes)

            AudioSynthesisResult(
                audioBytes = finalWavBytes,
                mimeType = "audio/wav",
                fileExtension = "wav",
                providerId = providerId,
                modelUsed = "android-system-tts",
                voiceUsed = requestedVoice?.name ?: request.voiceId.ifBlank { "system" },
                durationMs = finalMeta?.durationMs ?: 0L,
                sampleRateHz = finalMeta?.sampleRateHz ?: 22_050,
            )
        } finally {
            runCatching { tempFile.delete() }
        }
    }

    fun release() {
        runCatching { tts?.shutdown() }
        tts = null
        isInitialized = false
    }
}
