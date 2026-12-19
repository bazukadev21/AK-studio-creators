package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.model.AppLanguage
import com.example.domain.model.AudioAsset
import com.example.domain.model.CreatorDocument
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderStatus
import com.example.domain.model.SubtitleProject
import com.example.domain.repository.StudioRepository
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class StudioHubUiState(
    val scriptCount: Int = 0,
    val audioCount: Int = 0,
    val subtitleCount: Int = 0,
    val recentDocuments: List<CreatorDocument> = emptyList(),
    val recentAudios: List<AudioAsset> = emptyList(),
    val recentSubtitles: List<SubtitleProject> = emptyList(),
    val providers: List<ProviderStatus> = emptyList(),
    val settings: EngineSettings = EngineSettings(),
    val settingsSavedTick: Int = 0,
    val isSettingsLoaded: Boolean = false,
)

class StudioViewModel(
    private val engine: ForgeAIEngine,
    private val repository: StudioRepository,
) : ViewModel() {

    private val settingsSavedTick = MutableStateFlow(0)

    val uiState: StateFlow<StudioHubUiState> = combine(
        repository.creatorDocuments,
        repository.audioAssets,
        repository.subtitleProjects,
        repository.engineSettings,
        settingsSavedTick,
    ) { docs, audios, subs, settings, tick ->
        engine.updateSettings(settings)
        StudioHubUiState(
            scriptCount = docs.size,
            audioCount = audios.size,
            subtitleCount = subs.size,
            recentDocuments = docs.take(3),
            recentAudios = audios.take(3),
            recentSubtitles = subs.take(3),
            providers = engine.providerStatuses(),
            settings = settings,
            settingsSavedTick = tick,
            isSettingsLoaded = true,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StudioHubUiState(providers = engine.providerStatuses()),
    )

    fun saveSettings(settings: EngineSettings) {
        viewModelScope.launch {
            repository.updateEngineSettings(settings)
            engine.updateSettings(settings)
            settingsSavedTick.value += 1
        }
    }

    fun updateLanguage(language: AppLanguage) {
        val current = uiState.value.settings
        if (current.appLanguage == language) return
        saveSettings(current.copy(appLanguage = language))
    }

    fun completeWelcome() {
        val current = uiState.value.settings
        if (current.hasSeenWelcome) return
        saveSettings(current.copy(hasSeenWelcome = true))
    }

    fun recordGenerationCompletedAndShouldShowFeedback(): Boolean {
        val current = uiState.value.settings
        val newCount = current.completedGenerationCount + 1
        val now = System.currentTimeMillis()
        saveSettings(current.copy(completedGenerationCount = newCount))

        // 1st generation: welcome feedback prompt
        if (current.lastFeedbackPromptAtMs == 0L && !current.hasShownFeedbackPrompt) {
            return true
        }
        val elapsedMs = (now - current.lastFeedbackPromptAtMs).coerceAtLeast(0L)
        return if (current.feedbackSubmitted) {
            // If user already submitted feedback, wait at least 7 days AND every 15 generations
            elapsedMs >= SEVEN_DAYS_MS && newCount % 15 == 0
        } else {
            // If user dismissed with X, wait at least 24 hours AND every 5 generations
            elapsedMs >= ONE_DAY_MS && newCount % 5 == 0
        }
    }

    fun dismissFeedbackPrompt() {
        val current = uiState.value.settings
        saveSettings(
            current.copy(
                hasShownFeedbackPrompt = true,
                lastFeedbackPromptAtMs = System.currentTimeMillis(),
            ),
        )
    }

    fun submitFeedback(rating: Int, comment: String) {
        val current = uiState.value.settings
        val now = System.currentTimeMillis()
        saveSettings(
            current.copy(
                hasShownFeedbackPrompt = true,
                feedbackSubmitted = true,
                lastFeedbackPromptAtMs = now,
                feedbackRating = rating.coerceIn(0, 5),
                feedbackText = comment.trim().take(1000),
                feedbackTimestampMs = now,
            ),
        )
    }

    private companion object {
        const val ONE_DAY_MS = 24L * 60L * 60L * 1_000L
        const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1_000L
    }
}
