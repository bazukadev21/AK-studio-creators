package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.engine.EngineModule
import com.example.domain.engine.EngineState
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.CreatorDocument
import com.example.domain.model.CreatorMode
import com.example.domain.model.CreatorTone
import com.example.domain.model.EngineSettings
import com.example.domain.model.OutputLanguage
import com.example.domain.model.TargetPlatform
import com.example.domain.model.TextGenerationRequest
import com.example.domain.repository.StudioRepository
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID

data class CreatorFormState(
    val mode: CreatorMode = CreatorMode.SCRIPT,
    val language: OutputLanguage = OutputLanguage.AUTO,
    val platform: TargetPlatform = TargetPlatform.YOUTUBE,
    val tone: CreatorTone = CreatorTone.CINEMATIC,
    val prompt: String = "",
    val outputText: String = "",
    val modelUsed: String = "",
    val usedFallback: Boolean = false,
)

class CreatorViewModel(
    private val engine: ForgeAIEngine,
    private val repository: StudioRepository,
) : ViewModel() {

    private val _form = MutableStateFlow(CreatorFormState())
    val form: StateFlow<CreatorFormState> = _form.asStateFlow()

    private val _engineState = MutableStateFlow<EngineState<String>>(EngineState.Idle)
    val engineState: StateFlow<EngineState<String>> = _engineState.asStateFlow()

    val history: StateFlow<List<CreatorDocument>> = repository.creatorDocuments
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private var activeJob: Job? = null
    private var hasHydratedSettings = false
    private var latestSettings: EngineSettings = EngineSettings()

    init {
        viewModelScope.launch {
            repository.engineSettings.collect { settings ->
                latestSettings = settings
                if (!hasHydratedSettings) {
                    hasHydratedSettings = true
                    _form.update { current ->
                        current.copy(
                            mode = CreatorMode.entries.firstOrNull { it.name == settings.creatorModeName } ?: current.mode,
                            language = OutputLanguage.entries.firstOrNull { it.code == settings.creatorLanguageCode } ?: current.language,
                            platform = TargetPlatform.entries.firstOrNull { it.name == settings.creatorPlatformName } ?: current.platform,
                            tone = CreatorTone.entries.firstOrNull { it.name == settings.creatorToneName } ?: current.tone,
                        )
                    }
                }
            }
        }
    }

    private fun persistSettings(transform: (EngineSettings) -> EngineSettings) {
        val updated = transform(latestSettings)
        latestSettings = updated
        viewModelScope.launch {
            repository.updateEngineSettings(updated)
        }
    }

    fun setMode(mode: CreatorMode) {
        _form.update { it.copy(mode = mode) }
        persistSettings { it.copy(creatorModeName = mode.name) }
    }

    fun setLanguage(language: OutputLanguage) {
        _form.update { it.copy(language = language) }
        persistSettings { it.copy(creatorLanguageCode = language.code) }
    }

    fun setPlatform(platform: TargetPlatform) {
        _form.update { it.copy(platform = platform) }
        persistSettings { it.copy(creatorPlatformName = platform.name) }
    }

    fun setTone(tone: CreatorTone) {
        _form.update { it.copy(tone = tone) }
        persistSettings { it.copy(creatorToneName = tone.name) }
    }

    fun setPrompt(prompt: String) {
        _form.update { it.copy(prompt = prompt) }
    }

    fun applyTemplate(
        mode: CreatorMode,
        platform: TargetPlatform,
        tone: CreatorTone,
        prompt: String,
    ) {
        _form.update {
            it.copy(
                mode = mode,
                platform = platform,
                tone = tone,
                prompt = prompt,
            )
        }
        persistSettings {
            it.copy(
                creatorModeName = mode.name,
                creatorPlatformName = platform.name,
                creatorToneName = tone.name,
            )
        }
    }

    fun clearError() {
        if (_engineState.value is EngineState.Failed) {
            _engineState.value = EngineState.Idle
        }
    }

    fun generate() {
        if (activeJob?.isActive == true) return
        val snapshot = _form.value
        val request = TextGenerationRequest(
            mode = snapshot.mode,
            prompt = snapshot.prompt,
            language = snapshot.language,
            platform = snapshot.platform,
            tone = snapshot.tone,
        )

        activeJob = viewModelScope.launch {
            _engineState.value = EngineState.Validating
            var lastText = ""
            var lastModel = ""
            var usedFallback = false
            try {
                _engineState.value = EngineState.Running(
                    module = EngineModule.CREATOR_AI,
                    providerName = "Google Gemini",
                    phase = "streaming",
                )
                engine.streamCreatorText(request).collect { chunk ->
                    lastText = chunk.accumulatedText
                    lastModel = chunk.modelUsed
                    usedFallback = chunk.usedFallback
                    _form.update {
                        it.copy(
                            outputText = lastText,
                            modelUsed = lastModel,
                            usedFallback = usedFallback,
                        )
                    }
                    _engineState.value = EngineState.Streaming(
                        module = EngineModule.CREATOR_AI,
                        partialText = lastText,
                        modelUsed = lastModel,
                        usedFallback = usedFallback,
                    )
                }

                if (lastText.isBlank()) {
                    _engineState.value = EngineState.Failed(
                        ForgeError.RemoteServiceError(detail = "Empty response from Gemini."),
                    )
                } else {
                    _engineState.value = EngineState.Completed(
                        data = lastText,
                        modelUsed = lastModel,
                        usedFallback = usedFallback,
                    )
                }
            } catch (e: CancellationException) {
                if (lastText.isNotBlank()) {
                    _engineState.value = EngineState.Completed(lastText, lastModel, usedFallback)
                } else {
                    _engineState.value = EngineState.Idle
                }
                throw e
            } catch (e: ForgeException) {
                _engineState.value = EngineState.Failed(e.forgeError)
            } catch (e: Exception) {
                _engineState.value = EngineState.Failed(
                    ForgeError.RemoteServiceError(detail = e.localizedMessage ?: "Generation failed."),
                )
            }
        }
    }

    fun cancelGeneration() {
        activeJob?.cancel()
        activeJob = null
    }

    fun saveCurrentToHistory() {
        val snapshot = _form.value
        if (snapshot.outputText.isBlank()) return
        val title = snapshot.prompt.trim()
            .lineSequence()
            .firstOrNull()
            ?.take(48)
            ?.ifBlank { snapshot.mode.name }
            ?: snapshot.mode.name
        viewModelScope.launch {
            repository.saveCreatorDocument(
                CreatorDocument(
                    id = UUID.randomUUID().toString(),
                    title = title,
                    mode = snapshot.mode,
                    language = snapshot.language,
                    platform = snapshot.platform,
                    prompt = snapshot.prompt.trim(),
                    content = snapshot.outputText,
                    modelUsed = snapshot.modelUsed.ifBlank { "gemini-4-hydrogen" },
                    createdAtMs = System.currentTimeMillis(),
                ),
            )
        }
    }

    fun loadDocument(document: CreatorDocument) {
        _form.value = CreatorFormState(
            mode = document.mode,
            language = document.language,
            platform = document.platform,
            tone = _form.value.tone,
            prompt = document.prompt,
            outputText = document.content,
            modelUsed = document.modelUsed,
            usedFallback = false,
        )
        _engineState.value = EngineState.Completed(document.content, document.modelUsed, false)
    }

    fun deleteDocument(id: String) {
        viewModelScope.launch {
            repository.deleteCreatorDocument(id)
        }
    }
}
