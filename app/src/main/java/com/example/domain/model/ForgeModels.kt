package com.example.domain.model

enum class CreatorMode(val promptRole: String) {
    IDEAS("senior viral video strategist: deliver 5 standout ideas, each with Title, 3-second Hook, Visual Concept, Retention Twist, and CTA"),
    SCRIPT("professional video scriptwriter: write a shoot-ready script with timestamped beats ([0:00-0:03 HOOK]), brief [VISUAL] cues, punchy spoken dialogue, and strong closing CTA"),
    NARRATION("elite voiceover writer: write pure spoken-word narration with natural rhythm, varied sentence length, and subtle breathing pauses (...)—no stage directions or labels, ready to paste directly into Voice AI"),
    TITLES("YouTube/social CTR specialist: deliver 5 curiosity-driven titles, 3 short thumbnail text options (max 4 words), an SEO-rich description, and 8 relevant tags"),
    PLATFORM_ADAPT("cross-platform content strategist: rewrite the text natively for the target platform's pacing, hook style, line breaks, and closing CTA"),
    IMPROVE("senior creative editor: rewrite the text to maximize clarity, rhythm, and audience retention, followed by 3 concise bullets explaining what you improved"),
    INTROS("retention hook specialist: deliver 3 distinct high-retention opening hooks (Curiosity Gap, Bold Claim, Mini-Story) plus 2 matching outro CTAs"),
    PLAN("content producer: build a clear, actionable content plan with numbered slots, format, core hook, key takeaway, and production deliverable"),
}

enum class OutputLanguage(val code: String, val displayLabel: String) {
    AUTO("auto", "Auto"),
    SPANISH("es-ES", "Español"),
    ENGLISH("en-US", "English"),
}

enum class TargetPlatform(val label: String) {
    YOUTUBE("YouTube"),
    SHORTS_REELS("Shorts / Reels"),
    TIKTOK("TikTok"),
    PODCAST("Podcast"),
    DOCUMENTARY("Documentary"),
}

enum class CreatorTone(val label: String) {
    CINEMATIC("Cinematic"),
    EDUCATIONAL("Educational"),
    ENERGETIC("Energetic"),
    CALM("Calm & Warm"),
    DIRECT("Direct"),
}

enum class ProviderId(val displayName: String) {
    GEMINI_TEXT("Google Gemini"),
    LOCAL_ANDROID_TTS("AK Local (Android TTS)"),
    GEMINI_TTS("Gemini 3.8 Flash TTS"),
    ELEVENLABS_PROXY("ElevenLabs Proxy"),
    MEDIA_EXTRACTOR_GEMINI("MediaExtractor + Gemini"),
}

enum class AudioOrigin {
    VOICE_AI,
    TTS,
    IMPORTED,
    PROCESSED,
}

data class ProviderStatus(
    val id: ProviderId,
    val name: String,
    val isConfigured: Boolean,
    val modelInfo: String,
    val supportsSpeedControl: Boolean = false,
    val supportsPitchControl: Boolean = false,
    val missingRequirement: String? = null,
)

data class VoiceOption(
    val id: String,
    val displayName: String,
    val characterHint: String,
    val providerId: ProviderId,
    val category: String = "All",
    val isFeatured: Boolean = false,
    val hintEs: String = characterHint,
    val defaultStyleEs: String = "",
    val defaultStyleEn: String = "",
    val defaultLanguageCode: String? = null,
)

data class TextGenerationRequest(
    val mode: CreatorMode,
    val prompt: String,
    val language: OutputLanguage,
    val platform: TargetPlatform,
    val tone: CreatorTone,
)

data class TextStreamChunk(
    val accumulatedText: String,
    val modelUsed: String,
    val usedFallback: Boolean,
)

data class VoiceSynthesisRequest(
    val text: String,
    val voiceId: String,
    val languageCode: String,
    val styleDirection: String,
    val providerId: ProviderId,
    val speed: Float = 1.0f,
    val pitch: Float = 1.0f,
)

data class AudioSynthesisResult(
    val audioBytes: ByteArray,
    val mimeType: String,
    val fileExtension: String,
    val providerId: ProviderId,
    val modelUsed: String,
    val voiceUsed: String,
    val durationMs: Long,
    val sampleRateHz: Int,
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is AudioSynthesisResult) return false
        return audioBytes.contentEquals(other.audioBytes) &&
            mimeType == other.mimeType &&
            fileExtension == other.fileExtension &&
            providerId == other.providerId &&
            modelUsed == other.modelUsed &&
            voiceUsed == other.voiceUsed &&
            durationMs == other.durationMs &&
            sampleRateHz == other.sampleRateHz
    }

    override fun hashCode(): Int {
        var result = audioBytes.contentHashCode()
        result = 31 * result + mimeType.hashCode()
        result = 31 * result + fileExtension.hashCode()
        result = 31 * result + providerId.hashCode()
        result = 31 * result + modelUsed.hashCode()
        result = 31 * result + voiceUsed.hashCode()
        result = 31 * result + durationMs.hashCode()
        result = 31 * result + sampleRateHz
        return result
    }
}

data class SubtitleCue(
    val id: String,
    val index: Int,
    val startMs: Long,
    val endMs: Long,
    val text: String,
    val speaker: String? = null,
)

data class TranscriptionResult(
    val languageCode: String,
    val cues: List<SubtitleCue>,
    val modelUsed: String,
    val usedFallback: Boolean,
)

data class CreatorDocument(
    val id: String,
    val title: String,
    val mode: CreatorMode,
    val language: OutputLanguage,
    val platform: TargetPlatform,
    val prompt: String,
    val content: String,
    val modelUsed: String,
    val createdAtMs: Long,
)

data class AudioAsset(
    val id: String,
    val title: String,
    val filePath: String,
    val mimeType: String,
    val origin: AudioOrigin,
    val providerName: String,
    val voiceName: String?,
    val languageCode: String?,
    val collectionTag: String,
    val durationMs: Long,
    val sizeBytes: Long,
    val sampleRateHz: Int,
    val sourceText: String?,
    val createdAtMs: Long,
) {
    val isWav: Boolean
        get() = mimeType.contains("wav", ignoreCase = true) ||
            filePath.endsWith(".wav", ignoreCase = true)
}

data class SubtitleProject(
    val id: String,
    val title: String,
    val sourceFileName: String,
    val languageCode: String,
    val durationMs: Long,
    val cues: List<SubtitleCue>,
    val modelUsed: String,
    val createdAtMs: Long,
    val updatedAtMs: Long,
)

enum class AppLanguage(val code: String) {
    SYSTEM("system"),
    SPANISH("es"),
    ENGLISH("en"),
}

data class EngineSettings(
    val defaultVoiceProviderId: ProviderId = ProviderId.GEMINI_TTS,
    val elevenLabsProxyUrl: String = "",
    val elevenLabsVoiceId: String = "",
    val appLanguage: AppLanguage = AppLanguage.SYSTEM,
    val favoriteVoiceIds: Set<String> = emptySet(),
    val playbackVolume: Float = 1.0f,
    val playbackSpeed: Float = 1.0f,
    val voicePitch: Float = 1.0f,
    val lastVoiceId: String = "",
    val voiceLanguageCode: String = OutputLanguage.AUTO.code,
    val creatorModeName: String = CreatorMode.SCRIPT.name,
    val creatorPlatformName: String = TargetPlatform.YOUTUBE.name,
    val creatorToneName: String = CreatorTone.CINEMATIC.name,
    val creatorLanguageCode: String = OutputLanguage.AUTO.code,
    val subtitlesLanguageCode: String = OutputLanguage.AUTO.code,
    val hasShownFeedbackPrompt: Boolean = false,
    val completedGenerationCount: Int = 0,
    val lastFeedbackPromptAtMs: Long = 0L,
    val feedbackSubmitted: Boolean = false,
    val feedbackRating: Int = 0,
    val feedbackText: String = "",
    val feedbackTimestampMs: Long = 0L,
    val hasSeenWelcome: Boolean = false,
    val updateManifestUrl: String = "",
    val lastUpdateCheckAtMs: Long = 0L,
    val dismissedUpdateVersionCode: Int = 0,
    val dismissedUpdateAtMs: Long = 0L,
    val antiLagMode: Boolean = false,
) {
    val isElevenLabsConfigured: Boolean
        get() = elevenLabsProxyUrl.trim().startsWith("https://", ignoreCase = true) &&
            elevenLabsProxyUrl.trim().length > 10
}
