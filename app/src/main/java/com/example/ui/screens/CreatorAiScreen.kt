package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LocalFileStorage
import com.example.domain.engine.EngineState
import com.example.domain.model.CreatorMode
import com.example.domain.model.CreatorTone
import com.example.domain.model.OutputLanguage
import com.example.domain.model.TargetPlatform
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeErrorBanner
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.toUserMessage
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.viewmodel.CreatorViewModel
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun CreatorAiScreen(
    viewModel: CreatorViewModel,
    fileStorage: LocalFileStorage,
    onSendToVoice: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val form by viewModel.form.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()

    val isBusy = engineState is EngineState.Validating ||
        engineState is EngineState.Running ||
        engineState is EngineState.Streaming

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null && form.outputText.isNotBlank()) {
            scope.launch {
                fileStorage.writeTextToUri(form.outputText, uri)
                    .onSuccess {
                        Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show()
                    }
                    .onFailure { err ->
                        Toast.makeText(
                            context,
                            context.getString(R.string.error_export_failed, err.localizedMessage.orEmpty()),
                            Toast.LENGTH_LONG,
                        ).show()
                    }
            }
        }
    }

    val errorMessage = (engineState as? EngineState.Failed)?.error?.toUserMessage(context)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ModuleHeaderBanner(
                    icon = Icons.Rounded.AutoAwesome,
                    title = stringResource(R.string.creator_title),
                    subtitle = stringResource(R.string.creator_subtitle),
                    accent = ForgeAmber,
                    badgeLabel = "TXT",
                    isProcessing = isBusy,
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    CreatorMode.entries.forEach { mode ->
                        FilterChip(
                            selected = form.mode == mode,
                            onClick = { viewModel.setMode(mode) },
                            label = { Text(stringResource(modeLabelRes(mode))) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ForgeAmber,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier.testTag("creator_mode_${mode.name.lowercase()}"),
                        )
                    }
                }
            }

            item {
                ForgeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text(
                            text = stringResource(R.string.creator_platform_label),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TargetPlatform.entries.forEach { platform ->
                                FilterChip(
                                    selected = form.platform == platform,
                                    onClick = { viewModel.setPlatform(platform) },
                                    label = { Text(platform.label) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.creator_language_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            OutputLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = form.language == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = { Text(stringResource(languageLabelRes(lang))) },
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CreatorTone.entries.forEach { tone ->
                                FilterChip(
                                    selected = form.tone == tone,
                                    onClick = { viewModel.setTone(tone) },
                                    label = { Text(tone.label) },
                                )
                            }
                        }

                        OutlinedTextField(
                            value = form.prompt,
                            onValueChange = viewModel::setPrompt,
                            placeholder = { Text(stringResource(R.string.creator_prompt_hint)) },
                            minLines = 4,
                            maxLines = 8,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("creator_prompt_input"),
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = stringResource(R.string.creator_starters_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val starters = listOf(
                                    stringResource(R.string.creator_starter_viral),
                                    stringResource(R.string.creator_starter_doc),
                                    stringResource(R.string.creator_starter_tutorial),
                                    stringResource(R.string.creator_starter_promo),
                                )
                                starters.forEach { starter ->
                                    FilterChip(
                                        selected = form.prompt == starter,
                                        onClick = { viewModel.setPrompt(starter) },
                                        label = { Text(starter, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                                    )
                                }
                            }
                            Text(
                                text = stringResource(R.string.creator_templates_label),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val templates = listOf(
                                    Triple(
                                        stringResource(R.string.creator_tpl_tiktok_name),
                                        Triple(CreatorMode.SCRIPT, TargetPlatform.TIKTOK, CreatorTone.ENERGETIC),
                                        stringResource(R.string.creator_tpl_tiktok_prompt),
                                    ),
                                    Triple(
                                        stringResource(R.string.creator_tpl_youtube_name),
                                        Triple(CreatorMode.SCRIPT, TargetPlatform.YOUTUBE, CreatorTone.CINEMATIC),
                                        stringResource(R.string.creator_tpl_youtube_prompt),
                                    ),
                                    Triple(
                                        stringResource(R.string.creator_tpl_shorts_name),
                                        Triple(CreatorMode.SCRIPT, TargetPlatform.SHORTS_REELS, CreatorTone.DIRECT),
                                        stringResource(R.string.creator_tpl_shorts_prompt),
                                    ),
                                    Triple(
                                        stringResource(R.string.creator_tpl_podcast_name),
                                        Triple(CreatorMode.NARRATION, TargetPlatform.PODCAST, CreatorTone.CALM),
                                        stringResource(R.string.creator_tpl_podcast_prompt),
                                    ),
                                )
                                templates.forEach { (name, config, tplPrompt) ->
                                    FilterChip(
                                        selected = form.prompt.startsWith(tplPrompt.trim()),
                                        onClick = {
                                            viewModel.applyTemplate(
                                                mode = config.first,
                                                platform = config.second,
                                                tone = config.third,
                                                prompt = tplPrompt,
                                            )
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.creator_template_applied, name),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        },
                                        label = { Text(name, maxLines = 1) },
                                        modifier = Modifier.testTag("creator_template_${config.second.name.lowercase()}"),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (isBusy) viewModel.cancelGeneration() else viewModel.generate()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isBusy) MaterialTheme.colorScheme.error else ForgeAmber,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("creator_generate_button"),
                            ) {
                                if (isBusy) {
                                    Icon(Icons.Rounded.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(stringResource(R.string.creator_cancel))
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(stringResource(R.string.creator_generate))
                                }
                            }
                        }
                    }
                }
            }

            item {
                ForgeErrorBanner(
                    message = errorMessage,
                    onDismiss = viewModel::clearError,
                    onRetry = viewModel::generate,
                )
            }

            item {
                AnimatedVisibility(visible = isBusy || form.outputText.isNotBlank()) {
                    ForgeCard(
                        borderColor = if (isBusy) ForgeAmber.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant,
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (isBusy) {
                                        AkBrandLogo(
                                            variant = AkLogoVariant.MONOGRAM,
                                            isProcessing = true,
                                            contentDescription = null,
                                            modifier = Modifier.height(18.dp),
                                        )
                                    }
                                    Text(
                                        text = when {
                                            engineState is EngineState.Validating -> stringResource(R.string.creator_phase_validating)
                                            isBusy -> stringResource(R.string.creator_streaming)
                                            else -> form.modelUsed.ifBlank { "Google Gemini" }
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = if (isBusy) ForgeAmber else StudioCyan,
                                    )
                                }
                                val outWords = form.outputText.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                                val outSeconds = (outWords / 2.42f).roundToInt().coerceAtLeast(1)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (!isBusy && outWords > 0) {
                                        StatusPill(
                                            label = stringResource(R.string.creator_stats_badge, outWords, outSeconds),
                                            dotColor = StudioCyan,
                                            containerColor = StudioCyanContainer,
                                        )
                                    }
                                    if (form.usedFallback) {
                                        StatusPill(
                                            label = stringResource(R.string.creator_fallback_notice),
                                            dotColor = StatusWarning,
                                            containerColor = StatusWarningContainer,
                                        )
                                    }
                                }
                            }

                            if (form.outputText.isNotBlank()) {
                                Text(
                                    text = form.outputText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.testTag("creator_output_text"),
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            copyToClipboard(context, form.outputText)
                                            Toast.makeText(context, R.string.creator_copied, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("creator_copy_button"),
                                    ) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(stringResource(R.string.creator_copy))
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            viewModel.saveCurrentToHistory()
                                            Toast.makeText(context, R.string.creator_saved, Toast.LENGTH_SHORT).show()
                                        },
                                        modifier = Modifier.testTag("creator_save_button"),
                                    ) {
                                        Icon(Icons.Rounded.BookmarkAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(stringResource(R.string.creator_save))
                                    }
                                    OutlinedButton(
                                        onClick = { onSendToVoice(form.outputText) },
                                        modifier = Modifier.testTag("creator_send_to_voice_button"),
                                    ) {
                                        Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(stringResource(R.string.creator_send_to_voice))
                                    }
                                    OutlinedButton(
                                        onClick = { exportLauncher.launch("forge_script_${System.currentTimeMillis()}.txt") },
                                        modifier = Modifier.testTag("creator_export_button"),
                                    ) {
                                        Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.size(6.dp))
                                        Text(stringResource(R.string.creator_export))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                SectionHeader(title = stringResource(R.string.creator_history))
            }

            if (history.isEmpty()) {
                item {
                    ForgeCard {
                        EmptyStudioState(
                            icon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(24.dp))
                            },
                            title = stringResource(R.string.creator_history),
                            subtitle = stringResource(R.string.creator_empty_history),
                            accentColor = ForgeAmber,
                        )
                    }
                }
            } else {
                items(history, key = { it.id }) { doc ->
                    ForgeCard(
                        onClick = { viewModel.loadDocument(doc) },
                        modifier = Modifier.testTag("creator_history_card_${doc.id}"),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                StatusPill(
                                    label = doc.mode.name,
                                    dotColor = StudioCyan,
                                    containerColor = StudioCyanContainer,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = doc.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = doc.content,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteDocument(doc.id) },
                                modifier = Modifier.testTag("creator_delete_doc_${doc.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.audio_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun copyToClipboard(context: Context, text: String) {
    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
    clipboard.setPrimaryClip(ClipData.newPlainText("AK studio creators", text))
}

private fun modeLabelRes(mode: CreatorMode): Int = when (mode) {
    CreatorMode.IDEAS -> R.string.creator_mode_ideas
    CreatorMode.SCRIPT -> R.string.creator_mode_script
    CreatorMode.NARRATION -> R.string.creator_mode_narration
    CreatorMode.TITLES -> R.string.creator_mode_titles
    CreatorMode.PLATFORM_ADAPT -> R.string.creator_mode_adapt
    CreatorMode.IMPROVE -> R.string.creator_mode_improve
    CreatorMode.INTROS -> R.string.creator_mode_intros
    CreatorMode.PLAN -> R.string.creator_mode_plan
}

fun languageLabelRes(lang: OutputLanguage): Int = when (lang) {
    OutputLanguage.AUTO -> R.string.lang_auto
    OutputLanguage.SPANISH -> R.string.lang_es
    OutputLanguage.ENGLISH -> R.string.lang_en
}
