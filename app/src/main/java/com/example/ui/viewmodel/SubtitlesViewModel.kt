package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.domain.engine.EngineModule
import com.example.domain.engine.EngineState
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.EngineSettings
import com.example.domain.model.OutputLanguage
import com.example.domain.model.SubtitleCue
import com.example.domain.model.SubtitleProject
import com.example.domain.providers.ExtractedAudio
import com.example.domain.repository.StudioRepository
import com.example.domain.util.SubtitleFormatter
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
import java.io.File
import java.util.UUID

data class SubtitlesUiState(
    val selectedUriString: String? = null,
    val selectedLocalPath: String? = null,
    val selectedDisplayName: String = "",
    val language: OutputLanguage = OutputLanguage.AUTO,
    val projectTitle: String = "",
    val detectedLanguage: String = "",
    val durationMs: Long = 0L,
    val modelUsed: String = "",
    val cues: List<SubtitleCue> = emptyList(),
    val showRawPreview: Boolean = false,
    val activeProjectId: String? = null,
    val lastExtractedWasVideo: Boolean = false,
) {
    val srtPreview: String get() = SubtitleFormatter.formatSrt(cues)
    val vttPreview: String get() = SubtitleFormatter.formatVtt(cues)
}

class SubtitlesViewModel(
    private val engine: ForgeAIEngine,
    private val repository: StudioRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(SubtitlesUiState())
    val uiState: StateFlow<SubtitlesUiState> = _uiState.asStateFlow()

    private val _engineState = MutableStateFlow<EngineState<SubtitleProject>>(EngineState.Idle)
    val engineState: StateFlow<EngineState<SubtitleProject>> = _engineState.asStateFlow()

    val savedProjects: StateFlow<List<SubtitleProject>> = repository.subtitleProjects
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
                    val restoredLang = OutputLanguage.entries.firstOrNull { it.code == settings.subtitlesLanguageCode }
                    if (restoredLang != null) {
                        _uiState.update { it.copy(language = restoredLang) }
                    }
                }
            }
        }
    }

    fun selectMediaUri(uriString: String, displayName: String) {
        _uiState.update {
            it.copy(
                selectedUriString = uriString,
                selectedLocalPath = null,
                selectedDisplayName = displayName,
                projectTitle = displayName.substringBeforeLast('.').ifBlank { displayName },
            )
        }
        _engineState.value = EngineState.Idle
    }

    fun selectLocalAudioFile(filePath: String, title: String) {
        _uiState.update {
            it.copy(
                selectedUriString = null,
                selectedLocalPath = filePath,
                selectedDisplayName = File(filePath).name,
                projectTitle = title,
            )
        }
        _engineState.value = EngineState.Idle
    }

    fun setLanguage(language: OutputLanguage) {
        _uiState.update { it.copy(language = language) }
        val updated = latestSettings.copy(subtitlesLanguageCode = language.code)
        latestSettings = updated
        viewModelScope.launch {
            repository.updateEngineSettings(updated)
        }
    }

    fun setShowRawPreview(raw: Boolean) {
        _uiState.update { it.copy(showRawPreview = raw) }
    }

    fun setProjectTitle(title: String) {
        _uiState.update { it.copy(projectTitle = title) }
    }

    fun clearError() {
        if (_engineState.value is EngineState.Failed) {
            _engineState.value = EngineState.Idle
        }
    }

    fun transcribe() {
        if (activeJob?.isActive == true) return
        val snapshot = _uiState.value
        if (snapshot.selectedUriString.isNullOrBlank() && snapshot.selectedLocalPath.isNullOrBlank()) {
            _engineState.value = EngineState.Failed(
                ForgeError.ValidationError("Please import an audio or video file first."),
            )
            return
        }

        activeJob = viewModelScope.launch {
            var tempExtracted: ExtractedAudio? = null
            try {
                val prepared: ExtractedAudio = if (!snapshot.selectedLocalPath.isNullOrBlank()) {
                    val file = File(snapshot.selectedLocalPath)
                    val mime = when (file.extension.lowercase()) {
                        "wav" -> "audio/wav"
                        "m4a", "mp4" -> "audio/mp4"
                        "ogg" -> "audio/ogg"
                        else -> "audio/mp3"
                    }
                    ExtractedAudio(
                        filePath = file.absolutePath,
                        mimeType = mime,
                        durationMs = 0L,
                        sizeBytes = file.length(),
                        wasExtractedFromVideo = false,
                        isTemporary = false,
                    )
                } else {
                    _engineState.value = EngineState.Running(
                        module = EngineModule.SUBTITLES_AI,
                        providerName = "MediaExtractor",
                        phase = "extracting",
                    )
                    engine.extractAudio(
                        sourceUriString = snapshot.selectedUriString.orEmpty(),
                        sourceDisplayName = snapshot.selectedDisplayName,
                    ).also { tempExtracted = it }
                }

                _uiState.update {
                    it.copy(
                        lastExtractedWasVideo = prepared.wasExtractedFromVideo,
                        durationMs = prepared.durationMs,
                    )
                }

                _engineState.value = EngineState.Running(
                    module = EngineModule.SUBTITLES_AI,
                    providerName = "Google Gemini",
                    phase = "transcribing",
                )
                val result = engine.transcribePreparedAudio(prepared, snapshot.language.code)
                val projectId = UUID.randomUUID().toString()
                val now = System.currentTimeMillis()
                val title = snapshot.projectTitle.trim()
                    .ifBlank { snapshot.selectedDisplayName.substringBeforeLast('.') }
                    .ifBlank { "Forge Subtitles" }
                val duration = prepared.durationMs.takeIf { it > 0L }
                    ?: (result.cues.maxOfOrNull { it.endMs } ?: 0L)

                val project = SubtitleProject(
                    id = projectId,
                    title = title,
                    sourceFileName = snapshot.selectedDisplayName,
                    languageCode = result.languageCode,
                    durationMs = duration,
                    cues = result.cues,
                    modelUsed = result.modelUsed,
                    createdAtMs = now,
                    updatedAtMs = now,
                )

                _uiState.update {
                    it.copy(
                        cues = result.cues,
                        detectedLanguage = result.languageCode,
                        durationMs = duration,
                        modelUsed = result.modelUsed,
                        activeProjectId = projectId,
                    )
                }
                repository.saveSubtitleProject(project)
                _engineState.value = EngineState.Completed(
                    data = project,
                    modelUsed = result.modelUsed,
                    usedFallback = result.usedFallback,
                )
            } catch (e: CancellationException) {
                _engineState.value = EngineState.Idle
                throw e
            } catch (e: ForgeException) {
                _engineState.value = EngineState.Failed(e.forgeError)
            } catch (e: Exception) {
                _engineState.value = EngineState.Failed(
                    ForgeError.RemoteServiceError(detail = e.localizedMessage ?: "Transcription failed."),
                )
            } finally {
                val cleanup = tempExtracted
                if (cleanup != null && cleanup.isTemporary) {
                    runCatching { File(cleanup.filePath).delete() }
                }
            }
        }
    }

    fun updateCueText(cueId: String, newText: String) {
        _uiState.update { state ->
            state.copy(
                cues = state.cues.map { cue ->
                    if (cue.id == cueId) cue.copy(text = newText) else cue
                },
            )
        }
    }

    fun updateCueTimes(cueId: String, startMs: Long, endMs: Long) {
        val safeStart = startMs.coerceAtLeast(0L)
        val safeEnd = maxOf(endMs, safeStart + 200L)
        _uiState.update { state ->
            state.copy(
                cues = state.cues.map { cue ->
                    if (cue.id == cueId) cue.copy(startMs = safeStart, endMs = safeEnd) else cue
                },
            )
        }
    }

    fun addCue() {
        _uiState.update { state ->
            val lastEnd = state.cues.maxOfOrNull { it.endMs } ?: 0L
            val newCue = SubtitleCue(
                id = UUID.randomUUID().toString(),
                index = state.cues.size + 1,
                startMs = lastEnd + 200L,
                endMs = lastEnd + 3_200L,
                text = "",
            )
            state.copy(cues = state.cues + newCue)
        }
    }

    fun deleteCue(cueId: String) {
        _uiState.update { state ->
            val remaining = state.cues.filterNot { it.id == cueId }
                .mapIndexed { idx, cue -> cue.copy(index = idx + 1) }
            state.copy(cues = remaining)
        }
    }

    fun saveCurrentProject() {
        val state = _uiState.value
        if (state.cues.isEmpty()) return
        val now = System.currentTimeMillis()
        val id = state.activeProjectId ?: UUID.randomUUID().toString()
        val project = SubtitleProject(
            id = id,
            title = state.projectTitle.trim().ifBlank { "Forge Subtitles" },
            sourceFileName = state.selectedDisplayName.ifBlank { "manual" },
            languageCode = state.detectedLanguage.ifBlank { state.language.code },
            durationMs = state.cues.maxOfOrNull { it.endMs } ?: state.durationMs,
            cues = state.cues.sortedBy { it.startMs }.mapIndexed { idx, c -> c.copy(index = idx + 1) },
            modelUsed = state.modelUsed.ifBlank { "manual" },
            createdAtMs = now,
            updatedAtMs = now,
        )
        viewModelScope.launch {
            repository.saveSubtitleProject(project)
            _uiState.update { it.copy(activeProjectId = id) }
        }
    }

    fun loadProject(project: SubtitleProject) {
        _uiState.update {
            SubtitlesUiState(
                selectedDisplayName = project.sourceFileName,
                projectTitle = project.title,
                detectedLanguage = project.languageCode,
                durationMs = project.durationMs,
                modelUsed = project.modelUsed,
                cues = project.cues,
                activeProjectId = project.id,
            )
        }
        _engineState.value = EngineState.Completed(project, project.modelUsed, false)
    }

    fun deleteProject(id: String) {
        viewModelScope.launch {
            repository.deleteSubtitleProject(id)
            if (_uiState.value.activeProjectId == id) {
                _uiState.update { it.copy(activeProjectId = null) }
            }
        }
    }
}
