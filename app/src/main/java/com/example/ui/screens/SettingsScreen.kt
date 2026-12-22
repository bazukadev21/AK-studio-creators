package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.AppUpdateUiState
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderId
import com.example.domain.model.UpdateCheckStatus
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.StatusPill
import com.example.ui.components.openOfficialTikTok
import com.example.ui.components.openOfficialWebsite
import com.example.ui.components.updateErrorMessageRes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale

// Premium iPhone / iOS dark-mode OLED black & space-gray palette scoped cleanly to Settings
private val IosOledBlack = Color(0xFF000000)
private val IosDeepSlate = Color(0xFF09090B)
private val IosCardGray = Color(0xFF141416)
private val IosControlGray = Color(0xFF1C1C1F)
private val IosHairline = Color(0xFF2A2A2E)
private val IosTextPrimary = Color(0xFFF5F5F7)
private val IosTextSecondary = Color(0xFF8E8E93)
private val IosAccentGreen = Color(0xFF30D158)
private val IosAccentGreenBg = Color(0xFF102A18)
private val IosAccentAmber = Color(0xFFFFD60A)
private val IosAccentAmberBg = Color(0xFF2E260A)
private val IosAccentBlue = Color(0xFF0A84FF)
private val IosAccentBlueBg = Color(0xFF0E233C)

@Composable
fun SettingsScreen(
    currentSettings: EngineSettings,
    onLanguageChange: (AppLanguage) -> Unit,
    onAntiLagChange: (Boolean) -> Unit,
    onReplayWelcome: () -> Unit,
    onSave: (EngineSettings) -> Unit,
    updateState: AppUpdateUiState,
    onSaveUpdateManifestUrl: (String) -> Unit,
    onCheckForUpdates: (String) -> Unit,
    onShowAvailableUpdate: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenFeedback: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var defaultProvider by remember(currentSettings.defaultVoiceProviderId) { mutableStateOf(currentSettings.defaultVoiceProviderId) }
    var proxyUrl by remember(currentSettings.elevenLabsProxyUrl) { mutableStateOf(currentSettings.elevenLabsProxyUrl) }
    var voiceId by remember(currentSettings.elevenLabsVoiceId) { mutableStateOf(currentSettings.elevenLabsVoiceId) }
    var updateManifestUrl by remember(currentSettings.updateManifestUrl) { mutableStateOf(currentSettings.updateManifestUrl) }
    var showAdvanced by remember { mutableStateOf(false) }
    var tempCacheBytes by remember { mutableLongStateOf(0L) }
    var isClearingCache by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        tempCacheBytes = withContext(Dispatchers.IO) { computeTempCacheBytes(context) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(IosDeepSlate, IosOledBlack, IosOledBlack),
                ),
            ),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Minimalist iOS-style navigation header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = IosCardGray,
                        border = BorderStroke(1.dp, IosHairline),
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("settings_back_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.action_close),
                                tint = IosTextPrimary,
                            )
                        }
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                        color = IosTextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    AkBrandLogo(
                        variant = AkLogoVariant.MONOGRAM,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.height(22.dp),
                    )
                }
            }

            // 1. Language switcher
            item {
                IosSettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = IosAccentBlue)
                        Text(
                            text = stringResource(R.string.settings_language_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IosTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.settings_language_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        val options = listOf(
                            AppLanguage.SYSTEM to R.string.settings_language_system,
                            AppLanguage.SPANISH to R.string.settings_language_es,
                            AppLanguage.ENGLISH to R.string.settings_language_en,
                        )
                        options.forEachIndexed { index, (lang, labelRes) ->
                            SegmentedButton(
                                selected = currentSettings.appLanguage == lang,
                                onClick = { onLanguageChange(lang) },
                                shape = SegmentedButtonDefaults.itemShape(index, options.size),
                                colors = SegmentedButtonDefaults.colors(
                                    activeContainerColor = Color(0xFF2C2C30),
                                    activeContentColor = IosTextPrimary,
                                    inactiveContainerColor = IosControlGray,
                                    inactiveContentColor = IosTextSecondary,
                                    activeBorderColor = Color(0xFF48484E),
                                    inactiveBorderColor = IosHairline,
                                ),
                                modifier = Modifier.testTag("settings_language_${lang.code}"),
                            ) {
                                Text(stringResource(labelRes), maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }
            }

            // 2. Anti-Lag / Lightweight Mode for low-end devices
            item {
                IosSettingsCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 10.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (currentSettings.antiLagMode) IosAccentGreenBg else IosControlGray,
                                border = BorderStroke(
                                    1.dp,
                                    if (currentSettings.antiLagMode) IosAccentGreen.copy(alpha = 0.45f) else IosHairline,
                                ),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Speed,
                                        contentDescription = null,
                                        tint = if (currentSettings.antiLagMode) IosAccentGreen else IosTextSecondary,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.settings_antilag_title),
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = IosTextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    StatusPill(
                                        label = stringResource(
                                            if (currentSettings.antiLagMode) R.string.settings_antilag_on
                                            else R.string.settings_antilag_off,
                                        ),
                                        dotColor = if (currentSettings.antiLagMode) IosAccentGreen else IosTextSecondary,
                                        containerColor = if (currentSettings.antiLagMode) IosAccentGreenBg else IosControlGray,
                                    )
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = stringResource(R.string.settings_antilag_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IosTextSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = currentSettings.antiLagMode,
                            onCheckedChange = { enabled ->
                                onAntiLagChange(enabled)
                                Toast.makeText(
                                    context,
                                    if (enabled) R.string.settings_antilag_enabled_toast
                                    else R.string.settings_antilag_disabled_toast,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = IosAccentGreen,
                                uncheckedThumbColor = IosTextSecondary,
                                uncheckedTrackColor = IosControlGray,
                                uncheckedBorderColor = IosHairline,
                            ),
                            modifier = Modifier.testTag("settings_antilag_switch"),
                        )
                    }
                }
            }

            // 3. Default Voice Mode (clean, no clutter)
            item {
                IosSettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = IosAccentBlue)
                        Text(
                            text = stringResource(R.string.settings_default_voice_provider),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IosTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf(
                            ProviderId.GEMINI_TTS to "Gemini",
                            ProviderId.LOCAL_ANDROID_TTS to "Local",
                            ProviderId.ELEVENLABS_PROXY to "ElevenLabs",
                        ).forEach { (id, label) ->
                            FilterChip(
                                selected = defaultProvider == id,
                                onClick = {
                                    defaultProvider = id
                                    onSave(currentSettings.copy(defaultVoiceProviderId = id))
                                },
                                label = { Text(label, maxLines = 1, softWrap = false) },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = IosControlGray,
                                    labelColor = IosTextSecondary,
                                    selectedContainerColor = Color(0xFF2C2C30),
                                    selectedLabelColor = IosTextPrimary,
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = defaultProvider == id,
                                    borderColor = IosHairline,
                                    selectedBorderColor = Color(0xFF5A5A60),
                                ),
                            )
                        }
                    }
                }
            }

            // 4. Clean App Updates card (raw URL neatly inside Advanced below)
            item {
                IosSettingsCard {
                    val statusLabel = when (updateState.status) {
                        UpdateCheckStatus.CHECKING -> stringResource(R.string.update_status_checking)
                        UpdateCheckStatus.UP_TO_DATE -> stringResource(R.string.update_status_up_to_date)
                        UpdateCheckStatus.AVAILABLE -> stringResource(
                            R.string.update_status_available,
                            updateState.availableUpdate?.versionName.orEmpty(),
                        )
                        UpdateCheckStatus.NOT_CONFIGURED -> stringResource(
                            R.string.update_current_version_pill,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        )
                        UpdateCheckStatus.ERROR -> stringResource(R.string.update_status_error)
                        UpdateCheckStatus.IDLE -> stringResource(
                            R.string.update_current_version_pill,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        )
                    }
                    val (dotColor, bgColor) = when (updateState.status) {
                        UpdateCheckStatus.UP_TO_DATE -> IosAccentGreen to IosAccentGreenBg
                        UpdateCheckStatus.AVAILABLE -> IosAccentAmber to IosAccentAmberBg
                        UpdateCheckStatus.CHECKING -> IosAccentBlue to IosAccentBlueBg
                        UpdateCheckStatus.ERROR -> Color(0xFFFF453A) to Color(0xFF2E1211)
                        UpdateCheckStatus.NOT_CONFIGURED, UpdateCheckStatus.IDLE -> IosTextSecondary to IosControlGray
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 8.dp),
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, tint = IosAccentBlue)
                            Text(
                                text = stringResource(R.string.settings_updates_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = IosTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        StatusPill(label = statusLabel, dotColor = dotColor, containerColor = bgColor)
                    }

                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.settings_updates_desc,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE,
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )

                    if (updateState.status == UpdateCheckStatus.ERROR && updateState.errorReason != null) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = stringResource(updateErrorMessageRes(updateState.errorReason)),
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFFF6961),
                        )
                    }

                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { onCheckForUpdates(updateManifestUrl.trim()) },
                        enabled = updateState.status != UpdateCheckStatus.CHECKING,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IosTextPrimary,
                            contentColor = IosOledBlack,
                            disabledContainerColor = Color(0xFF2C2C30),
                            disabledContentColor = IosTextSecondary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_check_updates_button"),
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(
                                if (updateState.status == UpdateCheckStatus.CHECKING) R.string.update_status_checking
                                else R.string.settings_updates_check_btn,
                            ),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }

                    if (updateState.availableUpdate != null) {
                        Spacer(Modifier.height(8.dp))
                        Button(
                            onClick = onShowAvailableUpdate,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IosAccentAmber,
                                contentColor = IosOledBlack,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("settings_open_available_update_button"),
                        ) {
                            Text(
                                text = stringResource(
                                    R.string.settings_updates_view_available,
                                    updateState.availableUpdate.versionName,
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            )
                        }
                    }
                }
            }

            // 5. Practical Utilities: Temporary Cache Cleaner & Replay Welcome
            item {
                IosSettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = IosAccentGreen)
                        Text(
                            text = stringResource(R.string.settings_utilities_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IosTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(
                            R.string.settings_cache_desc,
                            formatByteSize(tempCacheBytes),
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        enabled = !isClearingCache,
                        onClick = {
                            isClearingCache = true
                            scope.launch {
                                val freed = withContext(Dispatchers.IO) { clearTempCache(context) }
                                tempCacheBytes = withContext(Dispatchers.IO) { computeTempCacheBytes(context) }
                                isClearingCache = false
                                val msg = context.getString(
                                    R.string.settings_cache_cleared_toast,
                                    formatByteSize(freed),
                                )
                                Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                            }
                        },
                        border = BorderStroke(1.dp, IosHairline),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_clear_cache_button"),
                    ) {
                        Icon(Icons.Rounded.CleaningServices, contentDescription = null, tint = IosTextPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.settings_clear_cache_btn),
                            color = IosTextPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    HorizontalDivider(thickness = 0.8.dp, color = IosHairline)
                    Spacer(Modifier.height(10.dp))
                    OutlinedButton(
                        onClick = onReplayWelcome,
                        border = BorderStroke(1.dp, IosHairline),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_replay_welcome_button"),
                    ) {
                        Icon(Icons.Rounded.Visibility, contentDescription = null, tint = IosTextSecondary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.settings_replay_welcome_btn),
                            color = IosTextPrimary,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }

            // 6. Official Website, Updates & Community
            item {
                IosSettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = IosTextPrimary)
                        Text(
                            text = stringResource(R.string.community_section_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IosTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.community_settings_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = { openOfficialWebsite(context) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IosAccentBlueBg,
                            contentColor = IosAccentBlue,
                        ),
                        border = BorderStroke(1.dp, IosAccentBlue.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_website_button"),
                    ) {
                        Icon(Icons.Rounded.OpenInBrowser, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(
                            text = stringResource(R.string.settings_official_website_btn),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenUpdates,
                            border = BorderStroke(1.dp, IosHairline),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_updates_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.community_updates_btn),
                                color = IosTextPrimary,
                                maxLines = 1,
                                softWrap = false,
                            )
                        }
                        Button(
                            onClick = onOpenFeedback,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2C2C30),
                                contentColor = IosTextPrimary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_feedback_button"),
                        ) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(R.string.community_feedback_btn),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { openOfficialTikTok(context) },
                        border = BorderStroke(1.dp, IosHairline),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_tiktok_button"),
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = IosAccentBlue, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.community_tiktok_btn), color = IosAccentBlue)
                    }
                }
            }

            // 7. Collapsible Advanced section (keeps optional proxy & OTA manifest override intact without clutter)
            item {
                IosSettingsCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAdvanced = !showAdvanced }
                            .padding(vertical = 2.dp)
                            .testTag("settings_advanced_toggle"),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Rounded.Tune, contentDescription = null, tint = IosTextSecondary, modifier = Modifier.size(20.dp))
                            Column {
                                Text(
                                    text = stringResource(R.string.settings_advanced_title),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = IosTextPrimary,
                                )
                                Text(
                                    text = stringResource(R.string.settings_advanced_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = IosTextSecondary,
                                )
                            }
                        }
                        Icon(
                            imageVector = if (showAdvanced) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = IosTextSecondary,
                        )
                    }

                    AnimatedVisibility(visible = showAdvanced) {
                        val fieldColors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = IosAccentBlue,
                            unfocusedBorderColor = IosHairline,
                            focusedContainerColor = IosControlGray,
                            unfocusedContainerColor = IosControlGray,
                            focusedTextColor = IosTextPrimary,
                            unfocusedTextColor = IosTextPrimary,
                            focusedLabelColor = IosAccentBlue,
                            unfocusedLabelColor = IosTextSecondary,
                            cursorColor = IosAccentBlue,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            HorizontalDivider(thickness = 0.8.dp, color = IosHairline)
                            Text(
                                text = stringResource(R.string.settings_elevenlabs_section),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = IosTextPrimary,
                            )
                            Text(
                                text = stringResource(R.string.settings_elevenlabs_note),
                                style = MaterialTheme.typography.bodySmall,
                                color = IosTextSecondary,
                            )
                            OutlinedTextField(
                                value = proxyUrl,
                                onValueChange = { proxyUrl = it },
                                label = { Text(stringResource(R.string.settings_elevenlabs_url_label)) },
                                placeholder = { Text(stringResource(R.string.settings_elevenlabs_url_hint)) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_elevenlabs_url_input"),
                            )
                            OutlinedTextField(
                                value = voiceId,
                                onValueChange = { voiceId = it },
                                label = { Text(stringResource(R.string.settings_elevenlabs_voice_label)) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_elevenlabs_voice_input"),
                            )
                            HorizontalDivider(thickness = 0.8.dp, color = IosHairline)
                            OutlinedTextField(
                                value = updateManifestUrl,
                                onValueChange = { updateManifestUrl = it },
                                label = { Text(stringResource(R.string.settings_updates_url_label)) },
                                placeholder = { Text(stringResource(R.string.settings_updates_url_hint)) },
                                singleLine = true,
                                colors = fieldColors,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("settings_update_url_input"),
                            )
                            Button(
                                onClick = {
                                    onSave(
                                        currentSettings.copy(
                                            defaultVoiceProviderId = defaultProvider,
                                            elevenLabsProxyUrl = proxyUrl.trim(),
                                            elevenLabsVoiceId = voiceId.trim(),
                                            updateManifestUrl = updateManifestUrl.trim(),
                                        ),
                                    )
                                    onSaveUpdateManifestUrl(updateManifestUrl.trim())
                                    Toast.makeText(context, R.string.settings_saved, Toast.LENGTH_SHORT).show()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = IosTextPrimary,
                                    contentColor = IosOledBlack,
                                ),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("settings_save_button"),
                            ) {
                                Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    text = stringResource(R.string.settings_save),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun IosSettingsCard(
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = IosCardGray,
        border = BorderStroke(0.9.dp, IosHairline),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            content = content,
        )
    }
}

private fun tempCacheDirs(context: Context): List<File> = listOf(
    File(context.cacheDir, "forge_temp"),
    File(context.cacheDir, "ak_updates"),
)

private fun computeTempCacheBytes(context: Context): Long {
    var total = 0L
    tempCacheDirs(context).forEach { dir ->
        if (dir.exists()) {
            dir.walkBottomUp().forEach { f ->
                if (f.isFile) total += f.length()
            }
        }
    }
    return total
}

private fun clearTempCache(context: Context): Long {
    var freed = 0L
    tempCacheDirs(context).forEach { dir ->
        if (dir.exists()) {
            dir.walkBottomUp().forEach { f ->
                if (f != dir) {
                    val len = if (f.isFile) f.length() else 0L
                    if (f.delete()) freed += len
                }
            }
        }
    }
    return freed
}

private fun formatByteSize(bytes: Long): String = when {
    bytes <= 0L -> "0 KB"
    bytes < 1024L * 1024L -> "${(bytes / 1024L).coerceAtLeast(1L)} KB"
    else -> String.format(Locale.US, "%.1f MB", bytes / (1024.0 * 1024.0))
}
