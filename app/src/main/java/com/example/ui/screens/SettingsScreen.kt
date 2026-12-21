package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SystemUpdate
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import com.example.domain.model.ProviderStatus
import com.example.domain.model.UpdateCheckStatus
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.StatusPill
import com.example.ui.components.openOfficialTikTok
import com.example.ui.components.updateErrorMessageRes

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
    providers: List<ProviderStatus>,
    onLanguageChange: (AppLanguage) -> Unit,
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
    var defaultProvider by remember(currentSettings.defaultVoiceProviderId) { mutableStateOf(currentSettings.defaultVoiceProviderId) }
    var proxyUrl by remember(currentSettings.elevenLabsProxyUrl) { mutableStateOf(currentSettings.elevenLabsProxyUrl) }
    var voiceId by remember(currentSettings.elevenLabsVoiceId) { mutableStateOf(currentSettings.elevenLabsVoiceId) }
    var updateManifestUrl by remember(currentSettings.updateManifestUrl) { mutableStateOf(currentSettings.updateManifestUrl) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp),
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

            // Language switcher (instant English / Spanish / System)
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

            // Active AI Providers (grouped iOS list look)
            item {
                IosSettingsCard {
                    Text(
                        text = stringResource(R.string.settings_providers_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IosTextPrimary,
                    )
                    Spacer(Modifier.height(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        providers.forEachIndexed { index, status ->
                            val descRes = when (status.id) {
                                ProviderId.GEMINI_TEXT -> R.string.provider_gemini_desc
                                ProviderId.LOCAL_ANDROID_TTS -> R.string.provider_local_tts_desc
                                ProviderId.GEMINI_TTS -> R.string.provider_tts_desc
                                ProviderId.ELEVENLABS_PROXY -> R.string.provider_elevenlabs_desc
                                ProviderId.MEDIA_EXTRACTOR_GEMINI -> R.string.provider_transcription_desc
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                                    Text(
                                        text = status.name,
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = IosTextPrimary,
                                    )
                                    Text(
                                        text = stringResource(descRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = IosTextSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                StatusPill(
                                    label = stringResource(
                                        if (status.isConfigured) R.string.provider_ready else R.string.provider_not_configured,
                                    ),
                                    dotColor = if (status.isConfigured) IosAccentGreen else IosAccentAmber,
                                    containerColor = if (status.isConfigured) IosAccentGreenBg else IosAccentAmberBg,
                                )
                            }
                            if (index < providers.lastIndex) {
                                HorizontalDivider(thickness = 0.8.dp, color = IosHairline)
                            }
                        }
                    }
                }
            }

            // Security Architecture
            item {
                IosSettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = IosAccentGreen)
                        Text(
                            text = stringResource(R.string.settings_security_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IosTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_security_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    StatusPill(
                        label = "Firebase AI Logic + App Check",
                        dotColor = IosAccentGreen,
                        containerColor = IosAccentGreenBg,
                    )
                }
            }

            // Default Voice Provider
            item {
                IosSettingsCard {
                    Text(
                        text = stringResource(R.string.settings_default_voice_provider),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IosTextPrimary,
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            ProviderId.GEMINI_TTS to "Gemini",
                            ProviderId.LOCAL_ANDROID_TTS to "Local TTS",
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

            // ElevenLabs Backend Proxy
            item {
                IosSettingsCard {
                    Text(
                        text = stringResource(R.string.settings_elevenlabs_section),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = IosTextPrimary,
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_elevenlabs_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )
                    Spacer(Modifier.height(12.dp))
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
                    Spacer(Modifier.height(10.dp))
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
                    Spacer(Modifier.height(14.dp))
                    Button(
                        onClick = {
                            onSave(
                                currentSettings.copy(
                                    defaultVoiceProviderId = defaultProvider,
                                    elevenLabsProxyUrl = proxyUrl.trim(),
                                    elevenLabsVoiceId = voiceId.trim(),
                                ),
                            )
                            Toast.makeText(context, R.string.settings_saved, Toast.LENGTH_SHORT).show()
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IosTextPrimary,
                            contentColor = IosOledBlack,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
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

            // Cloud Sync Ready
            item {
                IosSettingsCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = IosAccentBlue)
                        Text(
                            text = stringResource(R.string.settings_cloud_ready_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = IosTextPrimary,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_cloud_ready_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = IosTextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    StatusPill(
                        label = "Room + LocalFileStorage",
                        dotColor = IosAccentBlue,
                        containerColor = IosAccentBlueBg,
                    )
                }
            }

            // App Updates (direct APK OTA check & manifest override)
            item {
                IosSettingsCard {
                    val statusLabel = when (updateState.status) {
                        UpdateCheckStatus.CHECKING -> stringResource(R.string.update_status_checking)
                        UpdateCheckStatus.UP_TO_DATE -> stringResource(R.string.update_status_up_to_date)
                        UpdateCheckStatus.AVAILABLE -> stringResource(
                            R.string.update_status_available,
                            updateState.availableUpdate?.versionName.orEmpty(),
                        )
                        UpdateCheckStatus.NOT_CONFIGURED -> stringResource(R.string.update_status_not_configured)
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
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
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
                    val updateFieldColors = OutlinedTextFieldDefaults.colors(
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
                    OutlinedTextField(
                        value = updateManifestUrl,
                        onValueChange = { updateManifestUrl = it },
                        label = { Text(stringResource(R.string.settings_updates_url_label)) },
                        placeholder = { Text(stringResource(R.string.settings_updates_url_hint)) },
                        singleLine = true,
                        colors = updateFieldColors,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("settings_update_url_input"),
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                onSaveUpdateManifestUrl(updateManifestUrl.trim())
                                Toast.makeText(context, R.string.settings_update_url_saved, Toast.LENGTH_SHORT).show()
                            },
                            border = BorderStroke(1.dp, IosHairline),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_save_update_url_button"),
                        ) {
                            Text(
                                text = stringResource(R.string.settings_updates_save_url),
                                color = IosTextPrimary,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            onClick = {
                                val cleaned = updateManifestUrl.trim()
                                onSaveUpdateManifestUrl(cleaned)
                                onCheckForUpdates(cleaned)
                            },
                            enabled = updateState.status != UpdateCheckStatus.CHECKING,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = IosTextPrimary,
                                contentColor = IosOledBlack,
                                disabledContainerColor = Color(0xFF2C2C30),
                                disabledContentColor = IosTextSecondary,
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_check_updates_button"),
                        ) {
                            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(
                                text = stringResource(
                                    if (updateState.status == UpdateCheckStatus.CHECKING) R.string.update_status_checking
                                    else R.string.settings_updates_check_btn,
                                ),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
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

            // Community & Updates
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
