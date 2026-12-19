package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlaybackState
import com.example.data.audio.ForgeAudioPlayer
import com.example.data.local.LocalFileStorage
import com.example.domain.engine.EngineModule
import com.example.domain.engine.EngineState
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioAsset
import com.example.domain.model.AudioOrigin
import com.example.domain.model.EngineSettings
import com.example.domain.model.OutputLanguage
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import com.example.domain.repository.StudioRepository
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class VoiceUiState(
    val isQuickTtsMode: Boolean = false,
    val selectedProviderId: ProviderId = ProviderId.GEMINI_TTS,
    val selectedVoiceId: String = "Rasalgethi",
    val language: OutputLanguage = OutputLanguage.AUTO,
    val styleDirection: String = "",
    val trackTitle: String = "",
    val text: String = "",
    val playbackSpeed: Float = 1.0f,
    val pitch: Float = 1.0f,
    val volume: Float = 1.0f, // 0.0f..1.5f (100%..150% with LoudnessEnhancer boost)
    val favoriteVoiceIds: Set<String> = emptySet(),
    val availableVoices: List<VoiceOption> = emptyList(),
    val providerStatuses: Map<ProviderId, ProviderStatus> = emptyMap(),
    val latestAsset: AudioAsset? = null,
    val engineSettings: EngineSettings = EngineSettings(),
)

class VoiceViewModel(
    private val engine: ForgeAIEngine,
    private val repository: StudioRepository,
    private val fileStorage: LocalFileStorage,
    val audioPlayer: ForgeAudioPlayer,
) : ViewModel() {

    private val _uiState = MutableStateFlow(buildInitialState())
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    private val _engineState = MutableStateFlow<EngineState<AudioAsset>>(EngineState.Idle)
    val engineState: StateFlow<EngineState<AudioAsset>> = _engineState.asStateFlow()

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state

    private var activeJob: Job? = null
    private var hasHydratedSettings = false

    init {
        viewModelScope.launch {
            repository.engineSettings.collect { settings ->
                engine.updateSettings(settings)
                val statusMap = engine.providerStatuses().associateBy { it.id }
                _uiState.update { current ->
                    if (!hasHydratedSettings) {
                        hasHydratedSettings = true
                        val restoredProvider = settings.defaultVoiceProviderId
                        val providerVoices = engine.voicesFor(restoredProvider)
                        val restoredVoiceId = settings.lastVoiceId
                            .takeIf { id -> providerVoices.any { it.id == id } }
                            ?: providerVoices.firstOrNull()?.id
                            ?: current.selectedVoiceId
                        val restoredLang = OutputLanguage.entries.firstOrNull { it.code == settings.voiceLanguageCode }
                            ?: OutputLanguage.AUTO
                        audioPlayer.setPlaybackSpeed(settings.playbackSpeed)
                        audioPlayer.setVolume(settings.playbackVolume)
                        current.copy(
                            engineSettings = settings,
                            providerStatuses = statusMap,
                            selectedProviderId = restoredProvider,
                            availableVoices = providerVoices,
                            selectedVoiceId = restoredVoiceId,
                            language = restoredLang,
                            playbackSpeed = settings.playbackSpeed,
                            pitch = settings.voicePitch,
                            volume = settings.playbackVolume,
                            favoriteVoiceIds = settings.favoriteVoiceIds,
                        )
                    } else {
                        current.copy(
                            engineSettings = settings,
                            providerStatuses = statusMap,
                            availableVoices = engine.voicesFor(current.selectedProviderId),
                            favoriteVoiceIds = settings.favoriteVoiceIds,
                            volume = settings.playbackVolume,
                        )
                    }
                }
                audioPlayer.setVolume(settings.playbackVolume)
            }
        }
    }

    private fun persistSettings(transform: (EngineSettings) -> EngineSettings) {
        val updated = transform(_uiState.value.engineSettings)
        _uiState.update { it.copy(engineSettings = updated) }
        viewModelScope.launch {
            repository.updateEngineSettings(updated)
        }
    }

    private fun buildInitialState(): VoiceUiState {
        val defaultProvider = ProviderId.GEMINI_TTS
        val voices = engine.voicesFor(defaultProvider)
        return VoiceUiState(
            selectedProviderId = defaultProvider,
            selectedVoiceId = voices.firstOrNull()?.id ?: "Rasalgethi",
            availableVoices = voices,
            providerStatuses = engine.providerStatuses().associateBy { it.id },
        )
    }

    fun setQuickTtsMode(quick: Boolean) {
        _uiState.update { it.copy(isQuickTtsMode = quick) }
    }

    fun selectProvider(providerId: ProviderId) {
        val voices = engine.voicesFor(providerId)
        val newVoiceId = voices.firstOrNull()?.id.orEmpty()
        _uiState.update {
            it.copy(
                selectedProviderId = providerId,
                availableVoices = voices,
                selectedVoiceId = newVoiceId,
            )
        }
        _engineState.value = EngineState.Idle
        persistSettings {
            it.copy(
                defaultVoiceProviderId = providerId,
                lastVoiceId = newVoiceId,
            )
        }
    }

    fun selectVoice(voiceId: String) {
        val option = _uiState.value.availableVoices.firstOrNull { it.id == voiceId }
        if (option != null) {
            selectVoiceOption(option, isSpanish = true)
        } else {
            _uiState.update { it.copy(selectedVoiceId = voiceId) }
            persistSettings { it.copy(lastVoiceId = voiceId) }
        }
    }

    fun selectVoiceOption(option: VoiceOption, isSpanish: Boolean) {
        var savedLangCode = _uiState.value.language.code
        _uiState.update { current ->
            val previousOption = current.availableVoices.firstOrNull { it.id == current.selectedVoiceId }
            val newDefaultStyle = if (isSpanish) option.defaultStyleEs else option.defaultStyleEn
            val prevStyles = listOfNotNull(
                previousOption?.defaultStyleEs?.takeIf { it.isNotBlank() },
                previousOption?.defaultStyleEn?.takeIf { it.isNotBlank() },
            )
            val shouldClearPrevAutoStyle = newDefaultStyle.isBlank() &&
                current.styleDirection.isNotBlank() &&
                prevStyles.contains(current.styleDirection)

            val updatedStyle = when {
                newDefaultStyle.isNotBlank() -> newDefaultStyle
                shouldClearPrevAutoStyle -> ""
                else -> current.styleDirection
            }
            val updatedLang = when (option.defaultLanguageCode) {
                "es-ES" -> OutputLanguage.SPANISH
                "en-US" -> OutputLanguage.ENGLISH
                else -> current.language
            }
            savedLangCode = updatedLang.code
            current.copy(
                selectedVoiceId = option.id,
                styleDirection = updatedStyle,
                language = updatedLang,
                isQuickTtsMode = if (newDefaultStyle.isNotBlank()) false else current.isQuickTtsMode,
            )
        }
        persistSettings {
            it.copy(
                lastVoiceId = option.id,
                voiceLanguageCode = savedLangCode,
            )
        }
    }

    fun toggleFavoriteVoice(voiceId: String) {
        val updated = _uiState.value.engineSettings.favoriteVoiceIds.toMutableSet().apply {
            if (!add(voiceId)) remove(voiceId)
        }.toSet()
        _uiState.update { it.copy(favoriteVoiceIds = updated) }
        persistSettings { it.copy(favoriteVoiceIds = updated) }
    }

    fun setLanguage(language: OutputLanguage) {
        _uiState.update { it.copy(language = language) }
        persistSettings { it.copy(voiceLanguageCode = language.code) }
    }

    fun setStyleDirection(style: String) {
        _uiState.update { it.copy(styleDirection = style) }
    }

    fun setTrackTitle(title: String) {
        _uiState.update { it.copy(trackTitle = title) }
    }

    fun setText(text: String) {
        _uiState.update { it.copy(text = text) }
    }

    fun injectTextFromCreator(text: String) {
        _uiState.update {
            it.copy(
                text = text.take(4000),
                isQuickTtsMode = false,
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.6f, 1.8f)
        _uiState.update { it.copy(playbackSpeed = clamped) }
        audioPlayer.setPlaybackSpeed(clamped)
        persistSettings { it.copy(playbackSpeed = clamped) }
    }

    fun setPitch(pitch: Float) {
        val clamped = pitch.coerceIn(0.6f, 1.6f)
        _uiState.update { it.copy(pitch = clamped) }
        persistSettings { it.copy(voicePitch = clamped) }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1.5f)
        audioPlayer.setVolume(clamped)
        _uiState.update { it.copy(volume = clamped) }
        persistSettings { it.copy(playbackVolume = clamped) }
    }

    fun clearError() {
        if (_engineState.value is EngineState.Failed) {
            _engineState.value = EngineState.Idle
        }
    }

    fun synthesize() {
        if (activeJob?.isActive == true) return
        val state = _uiState.value
        val selectedOption = state.availableVoices.firstOrNull { it.id == state.selectedVoiceId }
        val request = VoiceSynthesisRequest(
            text = state.text,
            voiceId = state.selectedVoiceId,
            languageCode = state.language.code,
            styleDirection = if (state.isQuickTtsMode) "" else state.styleDirection,
            providerId = state.selectedProviderId,
            speed = state.playbackSpeed,
            pitch = state.pitch,
        )

        activeJob = viewModelScope.launch {
            _engineState.value = EngineState.Running(
                module = EngineModule.VOICE_AI,
                providerName = state.selectedProviderId.displayName,
                phase = "synthesizing",
            )
            try {
                val result = engine.synthesizeVoice(request)
                val title = state.trackTitle.trim()
                    .ifBlank {
                        state.text.trim().lineSequence().firstOrNull()?.take(42) ?: "AK Voice"
                    }
                val savedFile = fileStorage.saveAudioBytes(
                    bytes = result.audioBytes,
                    fileExtension = result.fileExtension,
                    prefix = when (state.selectedProviderId) {
                        ProviderId.LOCAL_ANDROID_TTS -> "local"
                        else -> if (state.isQuickTtsMode) "tts" else "voice"
                    },
                )
                val asset = AudioAsset(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    filePath = savedFile.absolutePath,
                    mimeType = result.mimeType,
                    origin = if (state.isQuickTtsMode) AudioOrigin.TTS else AudioOrigin.VOICE_AI,
                    providerName = result.providerId.displayName,
                    voiceName = selectedOption?.displayName ?: result.voiceUsed,
                    languageCode = state.language.code,
                    collectionTag = when (state.selectedProviderId) {
                        ProviderId.LOCAL_ANDROID_TTS -> "AK Local"
                        else -> if (state.isQuickTtsMode) "TTS" else (selectedOption?.category ?: "AK Voice")
                    },
                    durationMs = result.durationMs,
                    sizeBytes = savedFile.length(),
                    sampleRateHz = result.sampleRateHz,
                    sourceText = state.text.trim(),
                    createdAtMs = System.currentTimeMillis(),
                )
                repository.saveAudioAsset(asset)
                _uiState.update { it.copy(latestAsset = asset) }
                _engineState.value = EngineState.Completed(
                    data = asset,
                    modelUsed = result.modelUsed,
                    usedFallback = result.modelUsed.contains("lite", ignoreCase = true),
                )
                // Auto-play immediately at the user's configured volume (default 100%, normalized -0.8 dB WAV)
                audioPlayer.playFile(asset.id, asset.filePath, state.playbackSpeed, state.volume)
            } catch (e: CancellationException) {
                _engineState.value = EngineState.Idle
                throw e
            } catch (e: ForgeException) {
                _engineState.value = EngineState.Failed(e.forgeError)
            } catch (e: Exception) {
                _engineState.value = EngineState.Failed(
                    ForgeError.RemoteServiceError(detail = e.localizedMessage ?: "Synthesis failed."),
                )
            }
        }
    }

    fun toggleLatestPlayback() {
        val asset = _uiState.value.latestAsset ?: return
        audioPlayer.togglePlayback(asset.id, asset.filePath, _uiState.value.playbackSpeed)
    }

    fun seekPlayback(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }
}
