package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.BuildConfig
import com.example.data.update.AppUpdateManager
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppUpdateLogic
import com.example.domain.model.AppUpdateUiState
import com.example.domain.model.AudioAsset
import com.example.domain.model.CreatorDocument
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderStatus
import com.example.domain.model.SubtitleProject
import com.example.domain.model.UpdateCheckResult
import com.example.domain.model.UpdateCheckStatus
import com.example.domain.model.UpdateDownloadState
import com.example.domain.repository.StudioRepository
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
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
    private val updateManager: AppUpdateManager,
) : ViewModel() {

    private val settingsSavedTick = MutableStateFlow(0)
    private val _updateUiState = MutableStateFlow(AppUpdateUiState())
    val updateUiState: StateFlow<AppUpdateUiState> = _updateUiState.asStateFlow()

    private var downloadJob: Job? = null
    private var hasAttemptedAutoCheckThisSession = false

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

    init {
        viewModelScope.launch {
            updateManager.cleanupStaleApks(BuildConfig.VERSION_CODE)
        }
    }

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

    fun replayWelcome() {
        val current = uiState.value.settings
        saveSettings(current.copy(hasSeenWelcome = false))
    }

    fun updateAntiLagMode(enabled: Boolean) {
        val current = uiState.value.settings
        if (current.antiLagMode == enabled) return
        saveSettings(current.copy(antiLagMode = enabled))
    }

    fun saveUpdateManifestUrl(url: String) {
        val cleaned = url.trim()
        val current = uiState.value.settings
        saveSettings(current.copy(updateManifestUrl = cleaned))
    }

    fun effectiveUpdateManifestUrl(settings: EngineSettings = uiState.value.settings): String {
        return AppUpdateLogic.resolveEffectiveManifestUrl(
            userOverride = settings.updateManifestUrl,
            buildConfigUrl = BuildConfig.UPDATE_MANIFEST_URL,
        )
    }

    fun maybeAutoCheckForUpdates(settings: EngineSettings, forceLaunchCheck: Boolean = false) {
        val currentState = _updateUiState.value
        if (currentState.status == UpdateCheckStatus.CHECKING) return
        if (currentState.downloadState is UpdateDownloadState.Downloading) return
        if (currentState.showDialog) return

        val effectiveUrl = effectiveUpdateManifestUrl(settings)
        if (effectiveUrl.isBlank()) {
            _updateUiState.update { it.copy(status = UpdateCheckStatus.NOT_CONFIGURED) }
            return
        }
        val shouldCheck = if (forceLaunchCheck && !hasAttemptedAutoCheckThisSession) {
            AppUpdateLogic.isValidHttpsUrl(effectiveUrl)
        } else {
            val now = System.currentTimeMillis()
            AppUpdateLogic.shouldRunAutoCheck(settings.lastUpdateCheckAtMs, now, effectiveUrl)
        }
        if (!shouldCheck) return
        hasAttemptedAutoCheckThisSession = true
        runUpdateCheck(manifestUrl = effectiveUrl, manualCheck = false)
    }

    fun checkForUpdatesManually(overrideUrl: String? = null) {
        val url = AppUpdateLogic.resolveEffectiveManifestUrl(
            userOverride = overrideUrl ?: uiState.value.settings.updateManifestUrl,
            buildConfigUrl = BuildConfig.UPDATE_MANIFEST_URL,
        )
        runUpdateCheck(manifestUrl = url, manualCheck = true)
    }

    private fun runUpdateCheck(manifestUrl: String, manualCheck: Boolean) {
        if (_updateUiState.value.status == UpdateCheckStatus.CHECKING) return
        if (manifestUrl.isBlank()) {
            _updateUiState.update {
                it.copy(
                    status = UpdateCheckStatus.NOT_CONFIGURED,
                    errorReason = null,
                    errorDetail = null,
                    lastManualFeedbackTick = if (manualCheck) it.lastManualFeedbackTick + 1 else it.lastManualFeedbackTick,
                    lastManualFeedbackError = null,
                )
            }
            return
        }

        _updateUiState.update { it.copy(status = UpdateCheckStatus.CHECKING, errorReason = null, errorDetail = null) }
        viewModelScope.launch {
            val result = updateManager.checkForUpdate(manifestUrl, BuildConfig.VERSION_CODE)
            val now = System.currentTimeMillis()
            val settings = uiState.value.settings
            when (result) {
                is UpdateCheckResult.NotConfigured -> {
                    _updateUiState.update {
                        it.copy(
                            status = UpdateCheckStatus.NOT_CONFIGURED,
                            lastManualFeedbackTick = if (manualCheck) it.lastManualFeedbackTick + 1 else it.lastManualFeedbackTick,
                            lastManualFeedbackError = null,
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    saveSettings(settings.copy(lastUpdateCheckAtMs = now))
                    _updateUiState.update {
                        it.copy(
                            status = UpdateCheckStatus.UP_TO_DATE,
                            availableUpdate = null,
                            downloadState = UpdateDownloadState.Idle,
                            showDialog = false,
                            errorReason = null,
                            lastManualFeedbackTick = if (manualCheck) it.lastManualFeedbackTick + 1 else it.lastManualFeedbackTick,
                            lastManualFeedbackError = null,
                        )
                    }
                }
                is UpdateCheckResult.Available -> {
                    saveSettings(settings.copy(lastUpdateCheckAtMs = now))
                    val shouldShow = AppUpdateLogic.shouldPromptUser(
                        remote = result.info,
                        currentVersionCode = BuildConfig.VERSION_CODE,
                        dismissedVersionCode = settings.dismissedUpdateVersionCode,
                        dismissedAtMs = settings.dismissedUpdateAtMs,
                        nowMs = now,
                        manualCheck = manualCheck,
                    )
                    val cached = updateManager.findCachedApkForVersion(result.info.versionCode)
                    val initialDownloadState = if (cached != null) {
                        updateManager.resolveInstallState(cached, result.info)
                    } else {
                        UpdateDownloadState.Idle
                    }
                    _updateUiState.update {
                        it.copy(
                            status = UpdateCheckStatus.AVAILABLE,
                            availableUpdate = result.info,
                            downloadState = if (it.downloadState is UpdateDownloadState.Downloading) it.downloadState else initialDownloadState,
                            showDialog = shouldShow,
                            errorReason = null,
                            lastManualFeedbackTick = if (manualCheck) it.lastManualFeedbackTick + 1 else it.lastManualFeedbackTick,
                            lastManualFeedbackError = null,
                        )
                    }
                }
                is UpdateCheckResult.Failed -> {
                    _updateUiState.update {
                        it.copy(
                            status = if (manualCheck) UpdateCheckStatus.ERROR else it.status,
                            errorReason = if (manualCheck) result.reason else it.errorReason,
                            errorDetail = if (manualCheck) result.detail else it.errorDetail,
                            lastManualFeedbackTick = if (manualCheck) it.lastManualFeedbackTick + 1 else it.lastManualFeedbackTick,
                            lastManualFeedbackError = if (manualCheck) result.reason else it.lastManualFeedbackError,
                        )
                    }
                }
            }
        }
    }

    fun showAvailableUpdateDialog() {
        if (_updateUiState.value.availableUpdate != null) {
            _updateUiState.update { it.copy(showDialog = true) }
        }
    }

    fun dismissUpdateDialog() {
        val info = _updateUiState.value.availableUpdate
        if (info != null && AppUpdateLogic.isUpdateRequired(info, BuildConfig.VERSION_CODE)) {
            return
        }
        if (info != null) {
            val current = uiState.value.settings
            saveSettings(
                current.copy(
                    dismissedUpdateVersionCode = info.versionCode,
                    dismissedUpdateAtMs = System.currentTimeMillis(),
                ),
            )
        }
        _updateUiState.update { it.copy(showDialog = false) }
    }

    fun startUpdateDownload(onReadyToAutoInstall: (String) -> Unit) {
        val info = _updateUiState.value.availableUpdate ?: return
        if (downloadJob?.isActive == true) return
        _updateUiState.update {
            it.copy(
                downloadState = UpdateDownloadState.Downloading(
                    progressPercent = null,
                    downloadedBytes = 0L,
                    totalBytes = -1L,
                ),
            )
        }
        downloadJob = viewModelScope.launch {
            val result = updateManager.downloadApk(info) { progress ->
                _updateUiState.update { it.copy(downloadState = progress) }
            }
            _updateUiState.update { it.copy(downloadState = result) }
            if (result is UpdateDownloadState.ReadyToInstall) {
                onReadyToAutoInstall(result.apkFilePath)
            }
        }
    }

    fun cancelUpdateDownload() {
        updateManager.cancelDownload()
        downloadJob?.cancel()
        downloadJob = null
        _updateUiState.update { it.copy(downloadState = UpdateDownloadState.Idle) }
    }

    fun refreshInstallPermissionState() {
        val current = _updateUiState.value
        val downloadState = current.downloadState
        if (downloadState is UpdateDownloadState.NeedsInstallPermission && updateManager.canInstallPackages()) {
            _updateUiState.update {
                it.copy(
                    downloadState = UpdateDownloadState.ReadyToInstall(
                        apkFilePath = downloadState.apkFilePath,
                        versionCode = downloadState.versionCode,
                        versionName = downloadState.versionName,
                    ),
                )
            }
        }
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

    override fun onCleared() {
        updateManager.cancelDownload()
        super.onCleared()
    }

    private companion object {
        const val ONE_DAY_MS = 24L * 60L * 60L * 1_000L
        const val SEVEN_DAYS_MS = 7L * 24L * 60L * 60L * 1_000L
    }
}
