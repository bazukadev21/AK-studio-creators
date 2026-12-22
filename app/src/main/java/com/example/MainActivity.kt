package com.example

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.ui.Alignment
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.ForgeAppContainer
import com.example.core.configureAppCheck
import com.example.domain.engine.EngineState
import com.example.domain.model.AppLanguage
import com.example.domain.model.UpdateCheckStatus
import com.example.domain.model.UpdateDownloadState
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkFeedbackDialog
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.AkUpdateDialog
import com.example.ui.components.AkUpdatesDialog
import com.example.ui.components.updateErrorMessageRes
import com.example.ui.screens.AkWelcomeScreen
import com.example.ui.screens.CreatorAiScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.screens.SubtitlesAiScreen
import com.example.ui.screens.VoiceAiScreen
import com.example.ui.theme.ForgeCreativeTheme
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.LocalAntiLagMode
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.AudioStudioViewModel
import com.example.ui.viewmodel.CreatorViewModel
import com.example.ui.viewmodel.StudioViewModel
import com.example.ui.viewmodel.SubtitlesViewModel
import com.example.ui.viewmodel.VoiceViewModel

object ForgeRoutes {
    const val STUDIO = "studio"
    const val CREATOR = "creator"
    const val VOICE = "voice"
    const val SUBTITLES = "subtitles"
    const val AUDIO = "audio"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String,
)

private val studioDestinations = listOf(
    NavDestination(ForgeRoutes.STUDIO, R.string.nav_studio, Icons.Rounded.Home, Icons.Outlined.Home, "nav_studio"),
    NavDestination(ForgeRoutes.CREATOR, R.string.nav_creator, Icons.Rounded.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_creator"),
    NavDestination(ForgeRoutes.VOICE, R.string.nav_voice, Icons.Rounded.Mic, Icons.Outlined.Mic, "nav_voice"),
    NavDestination(ForgeRoutes.SUBTITLES, R.string.nav_subtitles, Icons.Rounded.Subtitles, Icons.Outlined.Subtitles, "nav_subtitles"),
    NavDestination(ForgeRoutes.AUDIO, R.string.nav_audio, Icons.Rounded.FolderSpecial, Icons.Outlined.FolderSpecial, "nav_audio"),
)

class MainActivity : ComponentActivity() {
    private lateinit var appContainer: ForgeAppContainer

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        appContainer = ForgeAppContainer(applicationContext)

        setContent {
            ForgeCreativeTheme {
                ForgeCreativeApp(container = appContainer)
            }
        }
    }

    override fun onDestroy() {
        if (::appContainer.isInitialized) {
            appContainer.release()
        }
        super.onDestroy()
    }
}

@Composable
private fun ForgeCreativeApp(container: ForgeAppContainer) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ForgeRoutes.STUDIO

    val factory = remember(container) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T = when {
                modelClass.isAssignableFrom(StudioViewModel::class.java) ->
                    StudioViewModel(container.engine, container.repository, container.updateManager) as T
                modelClass.isAssignableFrom(CreatorViewModel::class.java) ->
                    CreatorViewModel(container.engine, container.repository) as T
                modelClass.isAssignableFrom(VoiceViewModel::class.java) ->
                    VoiceViewModel(container.engine, container.repository, container.fileStorage, container.audioPlayer) as T
                modelClass.isAssignableFrom(SubtitlesViewModel::class.java) ->
                    SubtitlesViewModel(container.engine, container.repository) as T
                modelClass.isAssignableFrom(AudioStudioViewModel::class.java) ->
                    AudioStudioViewModel(container.engine, container.repository, container.fileStorage, container.audioPlayer) as T
                else -> error("Unknown ViewModel class: ${modelClass.name}")
            }
        }
    }

    val studioViewModel: StudioViewModel = viewModel(factory = factory)
    val creatorViewModel: CreatorViewModel = viewModel(factory = factory)
    val voiceViewModel: VoiceViewModel = viewModel(factory = factory)
    val subtitlesViewModel: SubtitlesViewModel = viewModel(factory = factory)
    val audioViewModel: AudioStudioViewModel = viewModel(factory = factory)

    val studioState by studioViewModel.uiState.collectAsStateWithLifecycle()
    val updateState by studioViewModel.updateUiState.collectAsStateWithLifecycle()
    val creatorEngineState by creatorViewModel.engineState.collectAsStateWithLifecycle()
    val voiceEngineState by voiceViewModel.engineState.collectAsStateWithLifecycle()
    val subtitlesEngineState by subtitlesViewModel.engineState.collectAsStateWithLifecycle()
    val appLanguage = studioState.settings.appLanguage

    val latestStudioState by rememberUpdatedState(studioState)
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                studioViewModel.refreshInstallPermissionState()
                val current = latestStudioState
                if (current.isSettingsLoaded && current.settings.hasSeenWelcome) {
                    studioViewModel.maybeAutoCheckForUpdates(current.settings, forceLaunchCheck = false)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var showFeedbackDialog by remember { mutableStateOf(false) }
    var feedbackOpenedManually by remember { mutableStateOf(false) }
    var showUpdatesDialog by remember { mutableStateOf(false) }
    var shownFeedbackThisSession by remember { mutableStateOf(false) }
    var prevCreatorDone by remember { mutableStateOf(false) }
    var prevVoiceDone by remember { mutableStateOf(false) }
    var prevSubtitlesDone by remember { mutableStateOf(false) }

    val creatorDone = creatorEngineState is EngineState.Completed
    val voiceDone = voiceEngineState is EngineState.Completed
    val subtitlesDone = subtitlesEngineState is EngineState.Completed

    LaunchedEffect(creatorDone, voiceDone, subtitlesDone) {
        val newlyCompleted = (creatorDone && !prevCreatorDone) ||
            (voiceDone && !prevVoiceDone) ||
            (subtitlesDone && !prevSubtitlesDone)
        prevCreatorDone = creatorDone
        prevVoiceDone = voiceDone
        prevSubtitlesDone = subtitlesDone

        if (newlyCompleted && studioState.settings.hasSeenWelcome) {
            val shouldShow = studioViewModel.recordGenerationCompletedAndShouldShowFeedback()
            if (shouldShow && !shownFeedbackThisSession && !showFeedbackDialog) {
                delay(650L)
                shownFeedbackThisSession = true
                feedbackOpenedManually = false
                showFeedbackDialog = true
            }
        }
    }
    val baseContext = LocalContext.current
    val baseConfiguration = LocalConfiguration.current
    val systemLocale = remember(baseConfiguration) {
        baseConfiguration.locales.get(0) ?: Locale.getDefault()
    }
    val localizedBundle = remember(baseContext, baseConfiguration, appLanguage, systemLocale) {
        val targetLocale = when (appLanguage) {
            AppLanguage.SPANISH -> Locale.forLanguageTag("es")
            AppLanguage.ENGLISH -> Locale.forLanguageTag("en")
            AppLanguage.SYSTEM -> systemLocale
        }
        Locale.setDefault(targetLocale)
        val config = Configuration(baseConfiguration).apply {
            setLocale(targetLocale)
            setLayoutDirection(targetLocale)
        }
        val configContext = baseContext.createConfigurationContext(config)
        val wrappedContext = LocalizedActivityContextWrapper(baseContext, configContext)
        Triple(wrappedContext, config, configContext.resources)
    }

    var libraryTab by remember { mutableIntStateOf(0) }

    fun navigateTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    val antiLagMode = studioState.settings.antiLagMode

    CompositionLocalProvider(
        LocalContext provides localizedBundle.first,
        LocalConfiguration provides localizedBundle.second,
        LocalResources provides localizedBundle.third,
        LocalAntiLagMode provides antiLagMode,
    ) {
        val startupPhase = when {
            !studioState.isSettingsLoaded -> 0
            !studioState.settings.hasSeenWelcome -> 1
            else -> 2
        }

        LaunchedEffect(startupPhase) {
            if (startupPhase == 2) {
                studioViewModel.maybeAutoCheckForUpdates(studioState.settings, forceLaunchCheck = true)
            }
        }

        val localizedToastContext = LocalContext.current
        LaunchedEffect(updateState.lastManualFeedbackTick) {
            if (updateState.lastManualFeedbackTick == 0) return@LaunchedEffect
            val message = when (updateState.status) {
                UpdateCheckStatus.UP_TO_DATE -> localizedToastContext.getString(R.string.update_toast_up_to_date)
                UpdateCheckStatus.NOT_CONFIGURED -> localizedToastContext.getString(R.string.update_toast_not_configured)
                UpdateCheckStatus.AVAILABLE -> localizedToastContext.getString(
                    R.string.update_toast_available,
                    updateState.availableUpdate?.versionName.orEmpty(),
                )
                UpdateCheckStatus.ERROR -> {
                    val err = updateState.lastManualFeedbackError
                    if (err != null) localizedToastContext.getString(updateErrorMessageRes(err))
                    else localizedToastContext.getString(R.string.update_err_network)
                }
                else -> null
            }
            if (!message.isNullOrBlank()) {
                Toast.makeText(localizedToastContext, message, Toast.LENGTH_SHORT).show()
            }
        }

        Crossfade(
            targetState = startupPhase,
            animationSpec = tween(durationMillis = if (antiLagMode) 0 else 320),
            label = "app_startup_crossfade",
        ) { phase ->
            when (phase) {
                0 -> Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBackground),
                    contentAlignment = Alignment.Center,
                ) {
                    AkBrandLogo(
                        variant = AkLogoVariant.MONOGRAM,
                        isProcessing = true,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.height(52.dp),
                    )
                }
                1 -> AkWelcomeScreen(
                    onEnterStudio = { studioViewModel.completeWelcome() },
                )
                else -> {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp
        val showChrome = currentRoute != ForgeRoutes.SETTINGS

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail && showChrome) {
                    Column {
                        HorizontalDivider(
                            thickness = 1.dp,
                            color = StudioViolet.copy(alpha = 0.24f),
                        )
                        NavigationBar(
                            containerColor = GraphiteSurface,
                            windowInsets = WindowInsets.navigationBars,
                        ) {
                            studioDestinations.forEach { dest ->
                                val selected = currentRoute == dest.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { navigateTab(dest.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = stringResource(dest.labelRes),
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(dest.labelRes),
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 10.sp,
                                            letterSpacing = 0.sp,
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = Color.White,
                                        selectedTextColor = Color(0xFFD8B4FE),
                                        indicatorColor = StudioViolet,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    ),
                                    modifier = Modifier.testTag(dest.testTag),
                                )
                            }
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (useRail && showChrome) {
                    NavigationRail(
                        containerColor = GraphiteSurface,
                        modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars),
                    ) {
                        studioDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTab(dest.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = stringResource(dest.labelRes),
                                    )
                                },
                                label = { Text(stringResource(dest.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = Color.White,
                                    selectedTextColor = Color(0xFFD8B4FE),
                                    indicatorColor = StudioViolet,
                                ),
                                modifier = Modifier.testTag(dest.testTag),
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ForgeRoutes.STUDIO,
                    modifier = Modifier.weight(1f),
                    enterTransition = {
                        if (antiLagMode) EnterTransition.None
                        else fadeIn(tween(220)) + slideInHorizontally(tween(220)) { it / 16 }
                    },
                    exitTransition = {
                        if (antiLagMode) ExitTransition.None
                        else fadeOut(tween(180))
                    },
                    popEnterTransition = {
                        if (antiLagMode) EnterTransition.None
                        else fadeIn(tween(220)) + slideInHorizontally(tween(220)) { -it / 16 }
                    },
                    popExitTransition = {
                        if (antiLagMode) ExitTransition.None
                        else fadeOut(tween(180)) + slideOutHorizontally(tween(180)) { it / 16 }
                    },
                ) {
                    composable(ForgeRoutes.STUDIO) {
                        StudioHubScreen(
                            uiState = studioState,
                            onOpenCreator = { navigateTab(ForgeRoutes.CREATOR) },
                            onOpenVoiceAi = {
                                voiceViewModel.setQuickTtsMode(false)
                                navigateTab(ForgeRoutes.VOICE)
                            },
                            onOpenTts = {
                                voiceViewModel.setQuickTtsMode(true)
                                navigateTab(ForgeRoutes.VOICE)
                            },
                            onOpenSubtitles = { navigateTab(ForgeRoutes.SUBTITLES) },
                            onOpenAudioStudio = {
                                libraryTab = 0
                                navigateTab(ForgeRoutes.AUDIO)
                            },
                            onOpenProjectsTab = { tabIndex ->
                                libraryTab = tabIndex
                                navigateTab(ForgeRoutes.AUDIO)
                            },
                            onOpenSettings = { navController.navigate(ForgeRoutes.SETTINGS) },
                            onOpenUpdates = { showUpdatesDialog = true },
                            onOpenFeedback = {
                                feedbackOpenedManually = true
                                showFeedbackDialog = true
                            },
                        )
                    }
                    composable(ForgeRoutes.CREATOR) {
                        CreatorAiScreen(
                            viewModel = creatorViewModel,
                            fileStorage = container.fileStorage,
                            onSendToVoice = { generatedText ->
                                voiceViewModel.injectTextFromCreator(generatedText)
                                navigateTab(ForgeRoutes.VOICE)
                            },
                        )
                    }
                    composable(ForgeRoutes.VOICE) {
                        VoiceAiScreen(
                            viewModel = voiceViewModel,
                            fileStorage = container.fileStorage,
                            onOpenSettings = { navController.navigate(ForgeRoutes.SETTINGS) },
                        )
                    }
                    composable(ForgeRoutes.SUBTITLES) {
                        SubtitlesAiScreen(
                            viewModel = subtitlesViewModel,
                            fileStorage = container.fileStorage,
                            onSendToCreator = { transcript ->
                                creatorViewModel.setPrompt(transcript)
                                navigateTab(ForgeRoutes.CREATOR)
                            },
                        )
                    }
                    composable(ForgeRoutes.AUDIO) {
                        LibraryScreen(
                            audioViewModel = audioViewModel,
                            creatorViewModel = creatorViewModel,
                            subtitlesViewModel = subtitlesViewModel,
                            fileStorage = container.fileStorage,
                            selectedTab = libraryTab,
                            onTabSelected = { libraryTab = it },
                            onSendAudioToSubtitles = { asset ->
                                subtitlesViewModel.selectLocalAudioFile(asset.filePath, asset.title)
                                navigateTab(ForgeRoutes.SUBTITLES)
                            },
                            onOpenScript = { doc ->
                                creatorViewModel.loadDocument(doc)
                                navigateTab(ForgeRoutes.CREATOR)
                            },
                            onOpenSubtitleProject = { proj ->
                                subtitlesViewModel.loadProject(proj)
                                navigateTab(ForgeRoutes.SUBTITLES)
                            },
                        )
                    }
                    composable(ForgeRoutes.SETTINGS) {
                        SettingsScreen(
                            currentSettings = studioState.settings,
                            onLanguageChange = { lang -> studioViewModel.updateLanguage(lang) },
                            onAntiLagChange = { enabled -> studioViewModel.updateAntiLagMode(enabled) },
                            onReplayWelcome = {
                                navController.popBackStack()
                                studioViewModel.replayWelcome()
                            },
                            onSave = { settings -> studioViewModel.saveSettings(settings) },
                            updateState = updateState,
                            onSaveUpdateManifestUrl = { url -> studioViewModel.saveUpdateManifestUrl(url) },
                            onCheckForUpdates = { url -> studioViewModel.checkForUpdatesManually(url) },
                            onShowAvailableUpdate = { studioViewModel.showAvailableUpdateDialog() },
                            onOpenUpdates = { showUpdatesDialog = true },
                            onOpenFeedback = {
                                feedbackOpenedManually = true
                                showFeedbackDialog = true
                            },
                            onBack = { navController.popBackStack() },
                        )
                    }
                }
            }
        }
        }

        if (showUpdatesDialog) {
            AkUpdatesDialog(
                onOpenFeedback = {
                    feedbackOpenedManually = true
                    showFeedbackDialog = true
                },
                onDismiss = { showUpdatesDialog = false },
            )
        }

        if (showFeedbackDialog) {
            val localizedContext = LocalContext.current
            AkFeedbackDialog(
                onSubmit = { rating, comment ->
                    showFeedbackDialog = false
                    studioViewModel.submitFeedback(rating, comment)
                    Toast.makeText(
                        localizedContext,
                        localizedContext.getString(R.string.feedback_thanks),
                        Toast.LENGTH_SHORT,
                    ).show()
                },
                onDismiss = {
                    showFeedbackDialog = false
                    if (!feedbackOpenedManually) {
                        studioViewModel.dismissFeedbackPrompt()
                    }
                },
            )
        }

        val availableUpdate = updateState.availableUpdate
        if (updateState.showDialog && availableUpdate != null) {
            val localizedContext = LocalContext.current
            AkUpdateDialog(
                updateInfo = availableUpdate,
                downloadState = updateState.downloadState,
                onDownload = {
                    studioViewModel.startUpdateDownload { apkPath ->
                        val launched = container.updateManager.launchApkInstaller(localizedContext, apkPath)
                        if (!launched) {
                            Toast.makeText(
                                localizedContext,
                                localizedContext.getString(R.string.update_err_installer_launch),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onCancelDownload = { studioViewModel.cancelUpdateDownload() },
                onInstallNow = {
                    val ready = updateState.downloadState as? UpdateDownloadState.ReadyToInstall
                    if (ready != null) {
                        val launched = container.updateManager.launchApkInstaller(localizedContext, ready.apkFilePath)
                        if (!launched) {
                            Toast.makeText(
                                localizedContext,
                                localizedContext.getString(R.string.update_err_installer_launch),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    }
                },
                onRequestPermission = {
                    container.updateManager.openInstallPermissionSettings(localizedContext)
                },
                onOpenInBrowser = { url ->
                    val opened = container.updateManager.openDownloadInBrowser(localizedContext, url)
                    if (!opened) {
                        Toast.makeText(
                            localizedContext,
                            localizedContext.getString(R.string.update_err_invalid_url),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onDismiss = { studioViewModel.dismissUpdateDialog() },
            )
        }
                }
            }
        }
    }
}

/**
 * Delegates resources/assets to a localized ConfigurationContext while keeping the original
 * Activity as baseContext so startActivity(...) and system services continue working safely.
 */
private class LocalizedActivityContextWrapper(
    activityBase: Context,
    private val localizedConfigContext: Context,
) : ContextWrapper(activityBase) {
    override fun getResources(): Resources = localizedConfigContext.resources
    override fun getAssets(): AssetManager = localizedConfigContext.assets
}
