package com.example.core

import android.content.Context
import com.example.data.audio.ForgeAudioPlayer
import com.example.data.local.ForgeDatabase
import com.example.data.local.LocalFileStorage
import com.example.data.local.SettingsDataStore
import com.example.data.update.AppUpdateManager
import com.example.data.providers.AndroidMediaExtractorProvider
import com.example.data.providers.ElevenLabsProxyVoiceProvider
import com.example.data.providers.GeminiTextAIProvider
import com.example.data.providers.GeminiTranscriptionProvider
import com.example.data.providers.GeminiTtsVoiceProvider
import com.example.data.providers.LocalWavAudioProcessor
import com.example.data.repository.LocalStudioRepository
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderId
import com.example.domain.repository.StudioRepository
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class ForgeAppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var cachedSettings: EngineSettings = EngineSettings()

    val fileStorage: LocalFileStorage = LocalFileStorage(appContext)
    private val database: ForgeDatabase = ForgeDatabase.getInstance(appContext)
    private val settingsStore: SettingsDataStore = SettingsDataStore(appContext)

    val repository: StudioRepository = LocalStudioRepository(
        database = database,
        settingsDataStore = settingsStore,
        fileStorage = fileStorage,
        syncDataSource = null, // Ready for future Firestore adapter
    )

    val audioPlayer: ForgeAudioPlayer = ForgeAudioPlayer()
    val updateManager: AppUpdateManager = AppUpdateManager(appContext)
    private val localTtsProvider = com.example.data.providers.LocalAndroidTtsProvider(appContext)

    val engine: ForgeAIEngine = ForgeAIEngine(
        textProvider = GeminiTextAIProvider(),
        voiceProviders = linkedMapOf(
            ProviderId.GEMINI_TTS to GeminiTtsVoiceProvider(),
            ProviderId.LOCAL_ANDROID_TTS to localTtsProvider,
            ProviderId.ELEVENLABS_PROXY to ElevenLabsProxyVoiceProvider(settingsProvider = { cachedSettings }),
        ),
        mediaExtractor = AndroidMediaExtractorProvider(appContext),
        transcriptionProvider = GeminiTranscriptionProvider(),
        audioProcessor = LocalWavAudioProcessor(),
        errorLogger = { message, error -> android.util.Log.e("ForgeAIEngine", message, error) },
    )

    init {
        scope.launch {
            repository.engineSettings.collect { settings ->
                cachedSettings = settings
                engine.updateSettings(settings)
                audioPlayer.setVolume(settings.playbackVolume)
            }
        }
    }

    fun release() {
        audioPlayer.release()
        localTtsProvider.release()
    }
}
