package com.example.data.local

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.model.AppLanguage
import com.example.domain.model.CreatorMode
import com.example.domain.model.CreatorTone
import com.example.domain.model.EngineSettings
import com.example.domain.model.OutputLanguage
import com.example.domain.model.ProviderId
import com.example.domain.model.TargetPlatform
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.forgePrefsDataStore by preferencesDataStore(name = "forge_engine_settings")

class SettingsDataStore(private val context: Context) {
    private object Keys {
        val DEFAULT_VOICE_PROVIDER = stringPreferencesKey("default_voice_provider")
        val ELEVENLABS_PROXY_URL = stringPreferencesKey("elevenlabs_proxy_url")
        val ELEVENLABS_VOICE_ID = stringPreferencesKey("elevenlabs_voice_id")
        val APP_LANGUAGE = stringPreferencesKey("app_language")
        val FAVORITE_VOICE_IDS = stringSetPreferencesKey("favorite_voice_ids")
        val PLAYBACK_VOLUME = floatPreferencesKey("playback_volume")
        val PLAYBACK_SPEED = floatPreferencesKey("playback_speed")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val LAST_VOICE_ID = stringPreferencesKey("last_voice_id")
        val VOICE_LANGUAGE = stringPreferencesKey("voice_language_code")
        val CREATOR_MODE = stringPreferencesKey("creator_mode")
        val CREATOR_PLATFORM = stringPreferencesKey("creator_platform")
        val CREATOR_TONE = stringPreferencesKey("creator_tone")
        val CREATOR_LANGUAGE = stringPreferencesKey("creator_language_code")
        val SUBTITLES_LANGUAGE = stringPreferencesKey("subtitles_language_code")
        val HAS_SHOWN_FEEDBACK = booleanPreferencesKey("has_shown_feedback_prompt")
        val COMPLETED_GENERATION_COUNT = intPreferencesKey("completed_generation_count")
        val LAST_FEEDBACK_PROMPT_AT_MS = longPreferencesKey("last_feedback_prompt_at_ms")
        val FEEDBACK_SUBMITTED = booleanPreferencesKey("feedback_submitted")
        val FEEDBACK_RATING = intPreferencesKey("feedback_rating")
        val FEEDBACK_TEXT = stringPreferencesKey("feedback_text")
        val FEEDBACK_TIMESTAMP_MS = longPreferencesKey("feedback_timestamp_ms")
        val HAS_SEEN_WELCOME = booleanPreferencesKey("has_seen_welcome")
        val UPDATE_MANIFEST_URL = stringPreferencesKey("update_manifest_url")
        val LAST_UPDATE_CHECK_AT_MS = longPreferencesKey("last_update_check_at_ms")
        val DISMISSED_UPDATE_VERSION_CODE = intPreferencesKey("dismissed_update_version_code")
        val DISMISSED_UPDATE_AT_MS = longPreferencesKey("dismissed_update_at_ms")
        val ANTI_LAG_MODE = booleanPreferencesKey("anti_lag_mode")
    }

    val settingsFlow: Flow<EngineSettings> = context.forgePrefsDataStore.data.map { prefs ->
        val providerName = prefs[Keys.DEFAULT_VOICE_PROVIDER]
        val providerId = ProviderId.entries.firstOrNull { it.name == providerName }
            ?: ProviderId.GEMINI_TTS
        val langCode = prefs[Keys.APP_LANGUAGE]
        val appLanguage = AppLanguage.entries.firstOrNull { it.code == langCode }
            ?: AppLanguage.SYSTEM
        val volume = (prefs[Keys.PLAYBACK_VOLUME] ?: 1.0f).coerceIn(0f, 1.5f)
        val speed = (prefs[Keys.PLAYBACK_SPEED] ?: 1.0f).coerceIn(0.6f, 1.8f)
        val pitch = (prefs[Keys.VOICE_PITCH] ?: 1.0f).coerceIn(0.6f, 1.6f)
        EngineSettings(
            defaultVoiceProviderId = providerId,
            elevenLabsProxyUrl = prefs[Keys.ELEVENLABS_PROXY_URL].orEmpty(),
            elevenLabsVoiceId = prefs[Keys.ELEVENLABS_VOICE_ID].orEmpty(),
            appLanguage = appLanguage,
            favoriteVoiceIds = prefs[Keys.FAVORITE_VOICE_IDS].orEmpty(),
            playbackVolume = volume,
            playbackSpeed = speed,
            voicePitch = pitch,
            lastVoiceId = prefs[Keys.LAST_VOICE_ID].orEmpty(),
            voiceLanguageCode = prefs[Keys.VOICE_LANGUAGE] ?: OutputLanguage.AUTO.code,
            creatorModeName = prefs[Keys.CREATOR_MODE] ?: CreatorMode.SCRIPT.name,
            creatorPlatformName = prefs[Keys.CREATOR_PLATFORM] ?: TargetPlatform.YOUTUBE.name,
            creatorToneName = prefs[Keys.CREATOR_TONE] ?: CreatorTone.CINEMATIC.name,
            creatorLanguageCode = prefs[Keys.CREATOR_LANGUAGE] ?: OutputLanguage.AUTO.code,
            subtitlesLanguageCode = prefs[Keys.SUBTITLES_LANGUAGE] ?: OutputLanguage.AUTO.code,
            hasShownFeedbackPrompt = prefs[Keys.HAS_SHOWN_FEEDBACK] ?: false,
            completedGenerationCount = (prefs[Keys.COMPLETED_GENERATION_COUNT] ?: 0).coerceAtLeast(0),
            lastFeedbackPromptAtMs = prefs[Keys.LAST_FEEDBACK_PROMPT_AT_MS] ?: 0L,
            feedbackSubmitted = prefs[Keys.FEEDBACK_SUBMITTED] ?: false,
            feedbackRating = (prefs[Keys.FEEDBACK_RATING] ?: 0).coerceIn(0, 5),
            feedbackText = prefs[Keys.FEEDBACK_TEXT].orEmpty(),
            feedbackTimestampMs = prefs[Keys.FEEDBACK_TIMESTAMP_MS] ?: 0L,
            hasSeenWelcome = prefs[Keys.HAS_SEEN_WELCOME] ?: false,
            updateManifestUrl = prefs[Keys.UPDATE_MANIFEST_URL].orEmpty(),
            lastUpdateCheckAtMs = prefs[Keys.LAST_UPDATE_CHECK_AT_MS] ?: 0L,
            dismissedUpdateVersionCode = (prefs[Keys.DISMISSED_UPDATE_VERSION_CODE] ?: 0).coerceAtLeast(0),
            dismissedUpdateAtMs = prefs[Keys.DISMISSED_UPDATE_AT_MS] ?: 0L,
            antiLagMode = prefs[Keys.ANTI_LAG_MODE] ?: false,
        )
    }

    suspend fun save(settings: EngineSettings) {
        context.forgePrefsDataStore.edit { prefs ->
            prefs[Keys.DEFAULT_VOICE_PROVIDER] = settings.defaultVoiceProviderId.name
            prefs[Keys.ELEVENLABS_PROXY_URL] = settings.elevenLabsProxyUrl.trim()
            prefs[Keys.ELEVENLABS_VOICE_ID] = settings.elevenLabsVoiceId.trim()
            prefs[Keys.APP_LANGUAGE] = settings.appLanguage.code
            prefs[Keys.FAVORITE_VOICE_IDS] = settings.favoriteVoiceIds
            prefs[Keys.PLAYBACK_VOLUME] = settings.playbackVolume.coerceIn(0f, 1.5f)
            prefs[Keys.PLAYBACK_SPEED] = settings.playbackSpeed.coerceIn(0.6f, 1.8f)
            prefs[Keys.VOICE_PITCH] = settings.voicePitch.coerceIn(0.6f, 1.6f)
            prefs[Keys.LAST_VOICE_ID] = settings.lastVoiceId
            prefs[Keys.VOICE_LANGUAGE] = settings.voiceLanguageCode
            prefs[Keys.CREATOR_MODE] = settings.creatorModeName
            prefs[Keys.CREATOR_PLATFORM] = settings.creatorPlatformName
            prefs[Keys.CREATOR_TONE] = settings.creatorToneName
            prefs[Keys.CREATOR_LANGUAGE] = settings.creatorLanguageCode
            prefs[Keys.SUBTITLES_LANGUAGE] = settings.subtitlesLanguageCode
            prefs[Keys.HAS_SHOWN_FEEDBACK] = settings.hasShownFeedbackPrompt
            prefs[Keys.COMPLETED_GENERATION_COUNT] = settings.completedGenerationCount.coerceAtLeast(0)
            prefs[Keys.LAST_FEEDBACK_PROMPT_AT_MS] = settings.lastFeedbackPromptAtMs
            prefs[Keys.FEEDBACK_SUBMITTED] = settings.feedbackSubmitted
            prefs[Keys.FEEDBACK_RATING] = settings.feedbackRating.coerceIn(0, 5)
            prefs[Keys.FEEDBACK_TEXT] = settings.feedbackText.trim()
            prefs[Keys.FEEDBACK_TIMESTAMP_MS] = settings.feedbackTimestampMs
            prefs[Keys.HAS_SEEN_WELCOME] = settings.hasSeenWelcome
            prefs[Keys.UPDATE_MANIFEST_URL] = settings.updateManifestUrl.trim()
            prefs[Keys.LAST_UPDATE_CHECK_AT_MS] = settings.lastUpdateCheckAtMs
            prefs[Keys.DISMISSED_UPDATE_VERSION_CODE] = settings.dismissedUpdateVersionCode.coerceAtLeast(0)
            prefs[Keys.DISMISSED_UPDATE_AT_MS] = settings.dismissedUpdateAtMs
            prefs[Keys.ANTI_LAG_MODE] = settings.antiLagMode
        }
    }
}
