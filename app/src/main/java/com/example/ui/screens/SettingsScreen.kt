package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.EngineSettings
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.ForgeCard
import com.example.ui.components.StatusPill
import com.example.ui.components.openOfficialTikTok
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.theme.StudioViolet

@Composable
fun SettingsScreen(
    currentSettings: EngineSettings,
    providers: List<ProviderStatus>,
    onLanguageChange: (AppLanguage) -> Unit,
    onSave: (EngineSettings) -> Unit,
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

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("settings_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.action_close),
                        )
                    }
                    Text(
                        text = stringResource(R.string.settings_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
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
                ForgeCard(borderColor = StudioBlue.copy(alpha = 0.30f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Language, contentDescription = null, tint = StudioBlue)
                        Text(
                            text = stringResource(R.string.settings_language_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_language_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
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
                                    activeContainerColor = StudioBlue.copy(alpha = 0.22f),
                                    activeContentColor = StudioBlue,
                                ),
                                modifier = Modifier.testTag("settings_language_${lang.code}"),
                            ) {
                                Text(stringResource(labelRes), maxLines = 1)
                            }
                        }
                    }
                }
            }

            // Moved technical provider health list cleanly out of Home into Settings
            item {
                ForgeCard {
                    Text(
                        text = stringResource(R.string.settings_providers_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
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
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = stringResource(descRes),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                StatusPill(
                                    label = stringResource(
                                        if (status.isConfigured) R.string.provider_ready else R.string.provider_not_configured,
                                    ),
                                    dotColor = if (status.isConfigured) StatusSuccess else StatusWarning,
                                    containerColor = if (status.isConfigured) StatusSuccessContainer else StatusWarningContainer,
                                )
                            }
                            if (index < providers.lastIndex) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.dp)
                                        .background(MaterialTheme.colorScheme.outlineVariant),
                                )
                            }
                        }
                    }
                }
            }

            item {
                ForgeCard(borderColor = StatusSuccess.copy(alpha = 0.3f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = StatusSuccess)
                        Text(
                            text = stringResource(R.string.settings_security_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_security_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusPill(
                        label = "Firebase AI Logic + App Check",
                        dotColor = StatusSuccess,
                        containerColor = StatusSuccessContainer,
                    )
                }
            }

            item {
                ForgeCard {
                    Text(
                        text = stringResource(R.string.settings_default_voice_provider),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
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
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            item {
                ForgeCard {
                    Text(
                        text = stringResource(R.string.settings_elevenlabs_section),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.settings_elevenlabs_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = proxyUrl,
                        onValueChange = { proxyUrl = it },
                        label = { Text(stringResource(R.string.settings_elevenlabs_url_label)) },
                        placeholder = { Text(stringResource(R.string.settings_elevenlabs_url_hint)) },
                        singleLine = true,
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
                        colors = ButtonDefaults.buttonColors(containerColor = ForgeAmber),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("settings_save_button"),
                    ) {
                        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.settings_save))
                    }
                }
            }

            item {
                ForgeCard {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = StudioCyan)
                        Text(
                            text = stringResource(R.string.settings_cloud_ready_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.settings_cloud_ready_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(8.dp))
                    StatusPill(
                        label = "Room + LocalFileStorage",
                        dotColor = StudioCyan,
                        containerColor = StudioCyanContainer,
                    )
                }
            }

            item {
                ForgeCard(borderColor = StudioViolet.copy(alpha = 0.35f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = StudioViolet)
                        Text(
                            text = stringResource(R.string.community_section_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.community_settings_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = onOpenUpdates,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_updates_button"),
                        ) {
                            Text(stringResource(R.string.community_updates_btn), maxLines = 1)
                        }
                        Button(
                            onClick = onOpenFeedback,
                            colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("settings_feedback_button"),
                        ) {
                            Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.community_feedback_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(
                        onClick = { openOfficialTikTok(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_tiktok_button"),
                    ) {
                        Icon(Icons.Rounded.Public, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.community_tiktok_btn), color = StudioCyan)
                    }
                }
            }
        }
    }
}
