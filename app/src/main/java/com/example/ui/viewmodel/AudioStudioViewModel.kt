package com.example.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.audio.AudioPlaybackState
import com.example.data.audio.ForgeAudioPlayer
import com.example.data.local.LocalFileStorage
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioAsset
import com.example.domain.model.AudioOrigin
import com.example.domain.model.EngineSettings
import com.example.domain.repository.StudioRepository
import com.example.domain.util.WavUtils
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

data class AudioStudioUiState(
    val assets: List<AudioAsset> = emptyList(),
    val searchQuery: String = "",
    val originFilter: AudioOrigin? = null,
    val statusMessage: String? = null,
    val errorMessage: String? = null,
    val isProcessing: Boolean = false,
)

class AudioStudioViewModel(
    private val engine: ForgeAIEngine,
    private val repository: StudioRepository,
    private val fileStorage: LocalFileStorage,
    val audioPlayer: ForgeAudioPlayer,
) : ViewModel() {

    private val searchQuery = MutableStateFlow("")
    private val originFilter = MutableStateFlow<AudioOrigin?>(null)
    private val transientStatus = MutableStateFlow<String?>(null)
    private val transientError = MutableStateFlow<String?>(null)
    private val isProcessing = MutableStateFlow(false)

    val playbackState: StateFlow<AudioPlaybackState> = audioPlayer.state

    val uiState: StateFlow<AudioStudioUiState> = combine(
        repository.audioAssets,
        searchQuery,
        originFilter,
        transientStatus,
        combine(transientError, isProcessing) { err, proc -> err to proc },
    ) { allAssets, query, filter, status, errProc ->
        val filtered = allAssets.filter { asset ->
            val matchesOrigin = filter == null || asset.origin == filter
            val q = query.trim().lowercase()
            val matchesQuery = q.isEmpty() ||
                asset.title.lowercase().contains(q) ||
                asset.collectionTag.lowercase().contains(q) ||
                asset.voiceName.orEmpty().lowercase().contains(q)
            matchesOrigin && matchesQuery
        }
        AudioStudioUiState(
            assets = filtered,
            searchQuery = query,
            originFilter = filter,
            statusMessage = status,
            errorMessage = errProc.first,
            isProcessing = errProc.second,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AudioStudioUiState())

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun setOriginFilter(origin: AudioOrigin?) {
        originFilter.value = origin
    }

    fun clearMessages() {
        transientStatus.value = null
        transientError.value = null
    }

    fun togglePlayback(asset: AudioAsset) {
        audioPlayer.togglePlayback(asset.id, asset.filePath)
    }

    private var latestSettings: EngineSettings = EngineSettings()

    init {
        viewModelScope.launch {
            repository.engineSettings.collect { settings ->
                latestSettings = settings
            }
        }
    }

    fun seekTo(positionMs: Long) {
        audioPlayer.seekTo(positionMs)
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1.5f)
        audioPlayer.setVolume(clamped)
        val updated = latestSettings.copy(playbackVolume = clamped)
        latestSettings = updated
        viewModelScope.launch {
            repository.updateEngineSettings(updated)
        }
    }

    fun importAudio(uri: Uri, displayName: String) {
        viewModelScope.launch {
            isProcessing.value = true
            try {
                val importedFile = fileStorage.importUriToAudioDir(uri, displayName)
                val isWav = importedFile.extension.equals("wav", true)
                val wavMeta = if (isWav) {
                    withContext(Dispatchers.IO) { WavUtils.parseWav(importedFile.readBytes()) }
                } else {
                    null
                }
                val asset = AudioAsset(
                    id = UUID.randomUUID().toString(),
                    title = displayName.substringBeforeLast('.').ifBlank { displayName },
                    filePath = importedFile.absolutePath,
                    mimeType = if (isWav) "audio/wav" else "audio/${importedFile.extension.lowercase()}",
                    origin = AudioOrigin.IMPORTED,
                    providerName = "Imported",
                    voiceName = null,
                    languageCode = null,
                    collectionTag = "Imported",
                    durationMs = wavMeta?.durationMs ?: 0L,
                    sizeBytes = importedFile.length(),
                    sampleRateHz = wavMeta?.sampleRateHz ?: 44_100,
                    sourceText = null,
                    createdAtMs = System.currentTimeMillis(),
                )
                repository.saveAudioAsset(asset)
                transientStatus.value = asset.title
            } catch (e: Exception) {
                transientError.value = e.localizedMessage ?: "Import failed."
            } finally {
                isProcessing.value = false
            }
        }
    }

    fun renameAsset(id: String, newTitle: String, newTag: String) {
        if (newTitle.isBlank()) return
        viewModelScope.launch {
            repository.updateAudioAssetMeta(id, newTitle.trim(), newTag.trim().ifBlank { "General" })
        }
    }

    fun deleteAsset(asset: AudioAsset) {
        audioPlayer.stopIfPlaying(asset.id)
        viewModelScope.launch {
            repository.deleteAudioAsset(asset.id)
        }
    }

    fun normalizeWav(asset: AudioAsset) {
        viewModelScope.launch {
            isProcessing.value = true
            transientError.value = null
            try {
                val outputPath = fileStorage.newProcessedWavPath("norm")
                val info = engine.normalizeWav(asset.filePath, outputPath, targetPeakDb = -1.0f)
                val copy = asset.copy(
                    id = UUID.randomUUID().toString(),
                    title = "${asset.title} (Normalized)",
                    filePath = info.filePath,
                    mimeType = "audio/wav",
                    origin = AudioOrigin.PROCESSED,
                    collectionTag = "Processed",
                    durationMs = info.durationMs,
                    sizeBytes = info.sizeBytes,
                    sampleRateHz = info.sampleRateHz,
                    createdAtMs = System.currentTimeMillis(),
                )
                repository.saveAudioAsset(copy)
                transientStatus.value = copy.title
            } catch (e: ForgeException) {
                transientError.value = e.forgeError.detail
            } catch (e: Exception) {
                transientError.value = e.localizedMessage ?: "Normalization failed."
            } finally {
                isProcessing.value = false
            }
        }
    }

    fun trimWav(asset: AudioAsset, startFraction: Float, endFraction: Float) {
        viewModelScope.launch {
            isProcessing.value = true
            transientError.value = null
            try {
                val outputPath = fileStorage.newProcessedWavPath("trim")
                val info = engine.trimWav(asset.filePath, outputPath, startFraction, endFraction)
                val copy = asset.copy(
                    id = UUID.randomUUID().toString(),
                    title = "${asset.title} (Trimmed)",
                    filePath = info.filePath,
                    mimeType = "audio/wav",
                    origin = AudioOrigin.PROCESSED,
                    collectionTag = "Processed",
                    durationMs = info.durationMs,
                    sizeBytes = info.sizeBytes,
                    sampleRateHz = info.sampleRateHz,
                    createdAtMs = System.currentTimeMillis(),
                )
                repository.saveAudioAsset(copy)
                transientStatus.value = copy.title
            } catch (e: ForgeException) {
                transientError.value = e.forgeError.detail
            } catch (e: Exception) {
                transientError.value = e.localizedMessage ?: "Trim failed."
            } finally {
                isProcessing.value = false
            }
        }
    }
}
