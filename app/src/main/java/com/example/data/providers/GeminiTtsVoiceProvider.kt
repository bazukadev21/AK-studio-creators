package com.example.data.providers

import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioSynthesisResult
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import com.example.domain.providers.VoiceSynthesisProvider
import com.example.domain.util.WavUtils
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.InlineDataPart
import com.google.firebase.ai.type.PublicPreviewAPI
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.SpeechConfig
import com.google.firebase.ai.type.Voice
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import java.util.Locale

/**
 * Real AI speech synthesis via Firebase AI Logic using production
 * gemini-3.8-flash-tts (with transient failover to gemini-3.8-flash-lite-tts).
 * Zero API keys are embedded in the Android client.
 *
 * All 30 official Gemini TTS prebuilt voice IDs are preserved under clear,
 * organized human studio names, including a dedicated Loquendo-inspired
 * Spanish announcer category tuned via acoustic style notes isolated above
 * Google's official `#### TRANSCRIPT` delimiter so instructions are never read aloud.
 */
@OptIn(PublicPreviewAPI::class)
class GeminiTtsVoiceProvider : VoiceSynthesisProvider {
    override val providerId: ProviderId = ProviderId.GEMINI_TTS
    override val displayName: String = "Gemini 3.8 Flash TTS"

    private val voices = listOf(
        // Loquendo / TTS Director style (real Gemini TTS baritone/crisp voices tuned for Spanish)
        VoiceOption(
            id = "Rasalgethi",
            displayName = "Jorge · Clásico",
            characterHint = "Classic Loquendo baritone · Crisp",
            providerId = providerId,
            category = "Loquendo",
            isFeatured = true,
            hintEs = "Barítono clásico estilo Loquendo",
            defaultStyleEs = "Voz de barítono medio-grave en español latino neutro inspirada en el clásico narrador Loquendo / TTS Director: ritmo constante y metronómico, consonantes s, t y p muy nítidas, entonación plana y firme, pausas cortas y secas sin exagerar emociones",
            defaultStyleEn = "Medium-low baritone announcer inspired by classic TTS Director / Loquendo cadence: steady metronomic pacing, ultra-crisp s/t/p consonants, flat confident intonation, short deadpan pauses",
            defaultLanguageCode = "es-ES",
        ),
        VoiceOption(
            id = "Alnilam",
            displayName = "Carlos · Irónico",
            characterHint = "Deadpan ironic · Meme TTS",
            providerId = providerId,
            category = "Loquendo",
            isFeatured = true,
            hintEs = "Seco, irónico · Memes y críticas",
            defaultStyleEs = "Narrador masculino en español latino neutro con estilo clásico Loquendo irónico y seco: tono serio sin reírse, dicción robóticamente precisa, pausas cómicas abruptas en cada coma y punto",
            defaultStyleEn = "Dry, deadpan, slightly ironic male narrator inspired by classic meme TTS: serious straight delivery, razor-crisp diction, abrupt comedic pauses",
            defaultLanguageCode = "es-ES",
        ),
        VoiceOption(
            id = "Charon",
            displayName = "Eduardo · Misterio",
            characterHint = "Suspense · Late-night stories",
            providerId = providerId,
            category = "Loquendo",
            isFeatured = true,
            hintEs = "Suspenso, misterios y relatos",
            defaultStyleEs = "Narrador masculino grave y sereno de misterios en español latino neutro, cadencia pausada estilo documental Loquendo nocturno, pausas tensas y pronunciación cristalina",
            defaultStyleEn = "Calm low suspenseful mystery narrator: measured deliberate pacing, tense pauses, crisp storytelling diction",
            defaultLanguageCode = "es-ES",
        ),
        VoiceOption(
            id = "Algenib",
            displayName = "Mateo · Tráiler",
            characterHint = "Deep gravelly · Epic trailer",
            providerId = providerId,
            category = "Loquendo",
            isFeatured = true,
            hintEs = "Grave y épico · Tráiler de cine",
            defaultStyleEs = "Locutor grave y poderoso de tráiler épico en español neutro, resonancia profunda en el pecho, dicción muy marcada y pausas dramáticas antes del remate",
            defaultStyleEn = "Deep gravelly cinematic movie-trailer voiceover: strong chest resonance, slow epic buildup, crisp dramatic pauses",
            defaultLanguageCode = "es-ES",
        ),

        // Narrador / Estudio
        VoiceOption(
            id = "Kore",
            displayName = "Valeria",
            characterHint = "Firm · Studio narrator",
            providerId = providerId,
            category = "Narrator",
            isFeatured = true,
            hintEs = "Firme · Narradora de estudio",
        ),
        VoiceOption(
            id = "Orus",
            displayName = "Marcos",
            characterHint = "Crisp · Tech & explainers",
            providerId = providerId,
            category = "Narrator",
            hintEs = "Nítido · Tecnología y tutoriales",
        ),
        VoiceOption(
            id = "Iapetus",
            displayName = "Tomás",
            characterHint = "Clear · Clean voiceover",
            providerId = providerId,
            category = "Narrator",
            hintEs = "Claro · Locución profesional",
        ),
        VoiceOption(
            id = "Schedar",
            displayName = "Bruno",
            characterHint = "Even · Steady host",
            providerId = providerId,
            category = "Narrator",
            hintEs = "Equilibrado · Presentador formal",
        ),
        VoiceOption(
            id = "Erinome",
            displayName = "Elena",
            characterHint = "Articulate · News & edu",
            providerId = providerId,
            category = "Narrator",
            hintEs = "Articulada · Noticias y educación",
        ),

        // Viral / Creador / Energía
        VoiceOption(
            id = "Puck",
            displayName = "Lucas",
            characterHint = "Upbeat · Creator energy",
            providerId = providerId,
            category = "Viral",
            isFeatured = true,
            hintEs = "Dinámico · Energía de creador",
        ),
        VoiceOption(
            id = "Fenrir",
            displayName = "Diego",
            characterHint = "Passionate · High energy",
            providerId = providerId,
            category = "Viral",
            isFeatured = true,
            hintEs = "Intenso · Alta energía",
        ),
        VoiceOption(
            id = "Leda",
            displayName = "Lucía",
            characterHint = "Youthful · Expressive promo",
            providerId = providerId,
            category = "Viral",
            hintEs = "Juvenil · Promo expresiva",
        ),
        VoiceOption(
            id = "Zephyr",
            displayName = "Camilo",
            characterHint = "Bright · Modern host",
            providerId = providerId,
            category = "Viral",
            hintEs = "Fresco · Presentador moderno",
        ),
        VoiceOption(
            id = "Laomedeia",
            displayName = "Daniela",
            characterHint = "Positive · Viral Reels",
            providerId = providerId,
            category = "Viral",
            hintEs = "Positiva · Reels y TikTok",
        ),
        VoiceOption(
            id = "Autonoe",
            displayName = "Valentina",
            characterHint = "Bright · Cheerful vibe",
            providerId = providerId,
            category = "Viral",
            hintEs = "Alegre · Vibrante y cercana",
        ),
        VoiceOption(
            id = "Sadachbia",
            displayName = "Nicolás",
            characterHint = "Lively · Fast pacing",
            providerId = providerId,
            category = "Viral",
            hintEs = "Ágil · Ritmo rápido",
        ),
        VoiceOption(
            id = "Pulcherrima",
            displayName = "Paula",
            characterHint = "Forward · Bold hook",
            providerId = providerId,
            category = "Viral",
            hintEs = "Directa · Ganchos potentes",
        ),

        // Cálida / Historias / Comercial
        VoiceOption(
            id = "Aoede",
            displayName = "Sofía",
            characterHint = "Breezy · Storytelling",
            providerId = providerId,
            category = "Warm",
            isFeatured = true,
            hintEs = "Natural · Relatos e historias",
        ),
        VoiceOption(
            id = "Achernar",
            displayName = "Isabella",
            characterHint = "Soft · Warm & intimate",
            providerId = providerId,
            category = "Warm",
            hintEs = "Suave · Cálida e íntima",
        ),
        VoiceOption(
            id = "Despina",
            displayName = "Martina",
            characterHint = "Smooth · Gentle tone",
            providerId = providerId,
            category = "Warm",
            hintEs = "Fluida · Tono amable",
        ),
        VoiceOption(
            id = "Algieba",
            displayName = "Gabriel",
            characterHint = "Smooth · Flowing read",
            providerId = providerId,
            category = "Warm",
            hintEs = "Sereno · Lectura fluida",
        ),
        VoiceOption(
            id = "Enceladus",
            displayName = "Simón",
            characterHint = "Soft · Breathy & calm",
            providerId = providerId,
            category = "Warm",
            hintEs = "Pausado · Calma y reflexión",
        ),
        VoiceOption(
            id = "Vindemiatrix",
            displayName = "Clara",
            characterHint = "Gentle · Reflective",
            providerId = providerId,
            category = "Warm",
            hintEs = "Delicada · Audiolibros",
        ),
        VoiceOption(
            id = "Sulafat",
            displayName = "Julieta",
            characterHint = "Warm · Commercial",
            providerId = providerId,
            category = "Warm",
            hintEs = "Cálida · Comercial y marca",
        ),

        // Profunda / Autoridad
        VoiceOption(
            id = "Gacrux",
            displayName = "Héctor",
            characterHint = "Mature · Authoritative",
            providerId = providerId,
            category = "Deep",
            hintEs = "Maduro · Voz con autoridad",
        ),
        VoiceOption(
            id = "Zubenelgenubi",
            displayName = "Ramiro",
            characterHint = "Casual · Deep baritone",
            providerId = providerId,
            category = "Deep",
            hintEs = "Grave · Relajado y natural",
        ),

        // Podcast / Conversacional
        VoiceOption(
            id = "Callirrhoe",
            displayName = "Ana",
            characterHint = "Friendly · Easy-going",
            providerId = providerId,
            category = "Podcast",
            hintEs = "Amigable · Conversación natural",
        ),
        VoiceOption(
            id = "Umbriel",
            displayName = "Julián",
            characterHint = "Relaxed · Conversational",
            providerId = providerId,
            category = "Podcast",
            hintEs = "Relajado · Charla de podcast",
        ),
        VoiceOption(
            id = "Achird",
            displayName = "Laura",
            characterHint = "Friendly · Approachable",
            providerId = providerId,
            category = "Podcast",
            hintEs = "Cercana · Entrevistas",
        ),
        VoiceOption(
            id = "Sadaltager",
            displayName = "Fernando",
            characterHint = "Knowledgeable · Host",
            providerId = providerId,
            category = "Podcast",
            hintEs = "Experto · Anfitrión de podcast",
        ),
    )

    override fun status(): ProviderStatus = ProviderStatus(
        id = providerId,
        name = displayName,
        isConfigured = true,
        modelInfo = "$GEMINI_TTS_PRIMARY_MODEL → $GEMINI_TTS_FALLBACK_MODEL (${voices.size} voices)",
        supportsSpeedControl = true,
        supportsPitchControl = false,
    )

    override fun availableVoices(): List<VoiceOption> = voices

    private fun createTtsModel(
        modelName: String,
        voiceName: String,
        languageCode: String,
    ): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.AUDIO)
                speechConfig = SpeechConfig(
                    voice = Voice(voiceName),
                    languageCode = languageCode,
                )
            },
        )

    internal fun resolveLanguageCode(text: String, requested: String): String {
        val clean = requested.trim()
        if (clean.isNotEmpty() && !clean.equals("auto", ignoreCase = true)) {
            return clean
        }
        val lower = text.lowercase(Locale.ROOT)
        // Strong Spanish signal: diacritics or inverted punctuation
        if (SPANISH_CHARS_REGEX.containsMatchIn(text)) {
            return "es-ES"
        }
        val esHits = SPANISH_STOPWORDS_REGEX.findAll(lower).count()
        val enHits = ENGLISH_STOPWORDS_REGEX.findAll(lower).count()
        return when {
            esHits > enHits -> "es-ES"
            enHits > esHits -> "en-US"
            Locale.getDefault().language.startsWith("es", ignoreCase = true) -> "es-ES"
            else -> "en-US"
        }
    }

    internal fun buildTtsPrompt(
        text: String,
        styleDirection: String,
        speed: Float,
        languageCode: String,
    ): String {
        val cleanScript = text
            .trim()
            .replace(LEADING_TRANSCRIPT_MARKER_REGEX, "")
            .trim()
        val style = styleDirection.trim()
        val hasCustomPace = speed <= 0.85f || speed >= 1.25f

        // Fast path: when no style or custom pacing is requested, send ONLY the verbatim text
        // so it is mathematically impossible for Gemini TTS to read instructions aloud.
        if (style.isEmpty() && !hasCustomPace) {
            return cleanScript
        }

        val isSpanish = languageCode.startsWith("es", ignoreCase = true)
        val paceClause = when {
            speed <= 0.85f -> if (isSpanish) "Ritmo pausado y lento." else "Slow, measured pace."
            speed >= 1.25f -> if (isSpanish) "Ritmo ágil y enérgico." else "Brisk, energetic pace."
            else -> ""
        }
        val notes = listOf(style, paceClause)
            .filter { it.isNotBlank() }
            .joinToString(". ")

        return if (isSpanish) {
            "NOTAS DE DIRECCIÓN (no leer en voz alta): $notes\n#### TRANSCRIPT\n$cleanScript"
        } else {
            "DIRECTOR NOTES (do not read aloud): $notes\n#### TRANSCRIPT\n$cleanScript"
        }
    }

    override suspend fun synthesize(request: VoiceSynthesisRequest): AudioSynthesisResult {
        val selectedVoice = request.voiceId.ifBlank { "Rasalgethi" }
        val resolvedLang = resolveLanguageCode(request.text, request.languageCode)
        val primary = createTtsModel(GEMINI_TTS_PRIMARY_MODEL, selectedVoice, resolvedLang)
        val fallback = createTtsModel(GEMINI_TTS_FALLBACK_MODEL, selectedVoice, resolvedLang)

        val directedPrompt = buildTtsPrompt(
            text = request.text,
            styleDirection = request.styleDirection,
            speed = request.speed,
            languageCode = resolvedLang,
        )

        val outcome = runGeminiWithFallback(
            primary = primary,
            fallback = fallback,
            primaryName = GEMINI_TTS_PRIMARY_MODEL,
            fallbackName = GEMINI_TTS_FALLBACK_MODEL,
            primaryTimeoutMs = 35_000L,
            fallbackTimeoutMs = 40_000L,
        ) { model, _, _ ->
            val response = model.generateContent(content { text(directedPrompt) })
            val audioPart = response.candidates
                .firstOrNull()
                ?.content
                ?.parts
                ?.filterIsInstance<InlineDataPart>()
                ?.firstOrNull { it.mimeType.startsWith("audio/", ignoreCase = true) }
                ?: response.candidates
                    .firstOrNull()
                    ?.content
                    ?.parts
                    ?.filterIsInstance<InlineDataPart>()
                    ?.firstOrNull()
            audioPart
                ?: throw ForgeException(
                    ForgeError.RemoteServiceError(
                        detail = "Gemini TTS did not return an audio payload.",
                    ),
                )
        }

        val rawBytes = outcome.value.inlineData
        if (rawBytes.isEmpty()) {
            throw ForgeException(
                ForgeError.RemoteServiceError(detail = "Synthesized audio payload was empty."),
            )
        }
        val sampleRate = WavUtils.parseSampleRateFromMime(outcome.value.mimeType, defaultRate = 24_000)
        val rawWavBytes = WavUtils.ensureWavContainer(
            bytes = rawBytes,
            sampleRateHz = sampleRate,
            channels = 1,
            bitsPerSample = 16,
        )
        val rawParsed = WavUtils.parseWav(rawWavBytes)
        // Auto peak-normalize to -0.8 dB so voices sound loud, clear, and broadcast-ready
        val wavBytes = if (rawParsed != null) {
            val normalized = WavUtils.normalizePeakPcm16(rawParsed, targetPeakDb = -0.8f)
            WavUtils.wrapPcmAsWav(
                pcmBytes = normalized.pcmBytes,
                sampleRateHz = normalized.sampleRateHz,
                channels = normalized.channels,
                bitsPerSample = normalized.bitsPerSample,
            )
        } else {
            rawWavBytes
        }
        val parsed = WavUtils.parseWav(wavBytes)
        val durationMs = parsed?.durationMs ?: 0L

        return AudioSynthesisResult(
            audioBytes = wavBytes,
            mimeType = "audio/wav",
            fileExtension = "wav",
            providerId = providerId,
            modelUsed = outcome.modelUsed,
            voiceUsed = selectedVoice,
            durationMs = durationMs,
            sampleRateHz = parsed?.sampleRateHz ?: sampleRate,
        )
    }

    private companion object {
        val SPANISH_CHARS_REGEX = Regex("[áéíóúüñÁÉÍÓÚÜÑ¿¡]")
        val SPANISH_STOPWORDS_REGEX = Regex(
            "\\b(el|la|los|las|un|una|unos|unas|de|del|en|es|son|por|para|con|que|hola|bienvenido|bienvenidos|gracias|quiero|como|pero|todo|todos|esta|este|estos|estas|muy|mas|aqui|sobre|cuando|donde|sus|tu|tus|mi|mis|no|si|ya|hoy|ahora|vamos|hacer|tiene|puede|puedes)\\b",
        )
        val ENGLISH_STOPWORDS_REGEX = Regex(
            "\\b(the|and|for|with|that|this|from|have|your|you|are|was|were|will|hello|welcome|thanks|want|how|but|all|very|more|here|about|when|where|their|our|can|could|should|into|just|now|today|make|like|what|who)\\b",
        )
        val LEADING_TRANSCRIPT_MARKER_REGEX = Regex("^####\\s*TRANSCRIPT\\s*", RegexOption.IGNORE_CASE)
    }
}
