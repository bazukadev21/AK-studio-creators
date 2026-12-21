package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.audio.ForgeVoiceRecorder
import com.example.data.local.LocalFileStorage
import com.example.domain.engine.EngineState
import com.example.domain.model.OutputLanguage
import com.example.domain.util.SubtitleFormatter
import com.example.ui.components.AkProcessingBanner
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.CapsuleTabItem
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeErrorBanner
import com.example.ui.components.GlowCapsuleTabBar
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.toUserMessage
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.StatusError
import com.example.ui.theme.StatusErrorContainer
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioTurquoise
import com.example.ui.theme.StudioTurquoiseContainer
import com.example.ui.viewmodel.SubtitlesViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SubtitlesAiScreen(
    viewModel: SubtitlesViewModel,
    fileStorage: LocalFileStorage,
    modifier: Modifier = Modifier,
    onSendToCreator: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val savedProjects by viewModel.savedProjects.collectAsStateWithLifecycle()

    val isRunning = engineState is EngineState.Running
    val runningPhase = (engineState as? EngineState.Running)?.phase
    val errorMessage = (engineState as? EngineState.Failed)?.error?.toUserMessage(context)

    val voiceRecorder = remember(context.applicationContext) { ForgeVoiceRecorder(context.applicationContext) }
    var isRecording by remember { mutableStateOf(false) }
    var recordingElapsedMs by remember { mutableLongStateOf(0L) }

    DisposableEffect(voiceRecorder) {
        onDispose {
            if (voiceRecorder.isRecording) {
                voiceRecorder.cancelRecording()
            }
        }
    }

    LaunchedEffect(isRecording) {
        if (isRecording) {
            recordingElapsedMs = 0L
            while (isRecording) {
                delay(250L)
                recordingElapsedMs += 250L
            }
        }
    }

    fun beginRecording() {
        voiceRecorder.startRecording()
            .onSuccess { isRecording = true }
            .onFailure { err ->
                isRecording = false
                Toast.makeText(
                    context,
                    context.getString(R.string.subtitles_recording_error, err.localizedMessage.orEmpty()),
                    Toast.LENGTH_LONG,
                ).show()
            }
    }

    fun finishRecording() {
        voiceRecorder.stopRecording()
            .onSuccess { (file, _) ->
                isRecording = false
                val stamp = SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date())
                viewModel.selectLocalAudioFile(file.absolutePath, "Voice Rec $stamp")
                Toast.makeText(context, R.string.subtitles_recording_saved, Toast.LENGTH_SHORT).show()
            }
            .onFailure { err ->
                isRecording = false
                Toast.makeText(
                    context,
                    context.getString(R.string.subtitles_recording_error, err.localizedMessage.orEmpty()),
                    Toast.LENGTH_LONG,
                ).show()
            }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            beginRecording()
        } else {
            Toast.makeText(context, R.string.subtitles_mic_permission_denied, Toast.LENGTH_LONG).show()
        }
    }

    val plainTranscript = remember(uiState.cues) {
        uiState.cues.joinToString("\n") { it.text.trim() }.trim()
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val mime = context.contentResolver.getType(uri).orEmpty()
            if (mime.isNotBlank() && !mime.startsWith("audio/") && !mime.startsWith("video/")) {
                Toast.makeText(context, R.string.subtitles_unsupported_format, Toast.LENGTH_LONG).show()
                return@rememberLauncherForActivityResult
            }
            val name = fileStorage.queryDisplayName(uri)
            viewModel.selectMediaUri(uri.toString(), name)
        }
    }

    val exportSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                fileStorage.writeTextToUri(uiState.srtPreview, uri)
                    .onSuccess { Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show() }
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

    val exportVttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vtt"),
    ) { uri ->
        if (uri != null) {
            scope.launch {
                fileStorage.writeTextToUri(uiState.vttPreview, uri)
                    .onSuccess { Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show() }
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

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        if (uri != null && plainTranscript.isNotBlank()) {
            scope.launch {
                fileStorage.writeTextToUri(plainTranscript, uri)
                    .onSuccess { Toast.makeText(context, R.string.export_success, Toast.LENGTH_SHORT).show() }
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
                    icon = Icons.Rounded.Subtitles,
                    title = stringResource(R.string.subtitles_title),
                    subtitle = stringResource(R.string.subtitles_subtitle),
                    accent = StudioTurquoise,
                    badgeLabel = "SRT · VTT",
                    isProcessing = isRunning,
                )
            }

            item {
                ForgeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = { mediaPicker.launch(arrayOf("audio/*", "video/*")) },
                                enabled = !isRecording && !isRunning,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("subtitles_import_button"),
                            ) {
                                Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(17.dp))
                                Spacer(Modifier.size(5.dp))
                                Text(
                                    text = stringResource(R.string.subtitles_import_btn),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }

                            Button(
                                onClick = {
                                    if (isRecording) {
                                        finishRecording()
                                    } else {
                                        val hasMic = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO,
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasMic) {
                                            beginRecording()
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !isRunning,
                                contentPadding = PaddingValues(horizontal = 10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRecording) StatusError else StudioTurquoise.copy(alpha = 0.20f),
                                    contentColor = if (isRecording) Color.White else StudioTurquoise,
                                ),
                                border = BorderStroke(
                                    1.dp,
                                    if (isRecording) StatusError else StudioTurquoise.copy(alpha = 0.55f),
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("subtitles_record_button"),
                            ) {
                                Icon(
                                    imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(17.dp),
                                )
                                Spacer(Modifier.size(5.dp))
                                Text(
                                    text = stringResource(
                                        if (isRecording) R.string.subtitles_stop_record else R.string.subtitles_record_btn,
                                    ),
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        AnimatedVisibility(visible = isRecording) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = StatusErrorContainer,
                                border = BorderStroke(1.dp, StatusError.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(StatusError),
                                        )
                                        Text(
                                            text = stringResource(
                                                R.string.subtitles_recording_live,
                                                SubtitleFormatter.formatShortDuration(recordingElapsedMs),
                                            ),
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = Color.White,
                                        )
                                    }
                                    AnimatedWaveformBars(
                                        isActive = true,
                                        accentColor = StatusError,
                                        barCount = 28,
                                    )
                                }
                            }
                        }

                        Text(
                            text = stringResource(R.string.subtitles_import_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )

                        AnimatedVisibility(visible = uiState.selectedDisplayName.isNotBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                StatusPill(
                                    label = stringResource(R.string.subtitles_selected_file),
                                    dotColor = StudioTurquoise,
                                    containerColor = StudioTurquoiseContainer,
                                )
                                Text(
                                    text = uiState.selectedDisplayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.subtitles_language_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                softWrap = false,
                            )
                            OutputLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = uiState.language == lang,
                                    onClick = { viewModel.setLanguage(lang) },
                                    label = {
                                        Text(
                                            text = stringResource(languageLabelRes(lang)),
                                            maxLines = 1,
                                            softWrap = false,
                                        )
                                    },
                                )
                            }
                        }

                        Button(
                            onClick = viewModel::transcribe,
                            enabled = !isRunning && uiState.selectedDisplayName.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(containerColor = StudioTurquoise),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("subtitles_transcribe_button"),
                        ) {
                            if (isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onTertiary,
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(
                                    stringResource(
                                        if (runningPhase == "extracting") {
                                            R.string.subtitles_extracting
                                        } else {
                                            R.string.subtitles_transcribing
                                        },
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Icon(Icons.Rounded.Subtitles, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.subtitles_transcribe_btn))
                            }
                        }
                        if (!isRunning && uiState.selectedDisplayName.isBlank()) {
                            Text(
                                text = stringResource(R.string.subtitles_need_media_hint),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.testTag("subtitles_need_media_hint"),
                            )
                        }
                    }
                }
            }

            item {
                AkProcessingBanner(
                    visible = isRunning,
                    label = stringResource(
                        if (runningPhase == "extracting") {
                            R.string.subtitles_extracting
                        } else {
                            R.string.subtitles_transcribing
                        },
                    ),
                )
            }

            item {
                ForgeErrorBanner(
                    message = errorMessage,
                    onDismiss = viewModel::clearError,
                    onRetry = viewModel::transcribe,
                )
            }

            if (uiState.cues.isEmpty()) {
                item {
                    ForgeCard {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.subtitles_steps_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = StudioTurquoise,
                            )
                            listOf(
                                R.string.subtitles_step_1,
                                R.string.subtitles_step_2,
                                R.string.subtitles_step_3,
                            ).forEach { stepRes ->
                                Text(
                                    text = stringResource(stepRes),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                                )
                            }
                        }
                    }
                }
            } else {
                item {
                    GlowCapsuleTabBar(
                        items = listOf(
                            CapsuleTabItem(
                                label = stringResource(R.string.subtitles_preview_tab),
                                icon = Icons.Rounded.EditNote,
                                accent = StudioTurquoise,
                                testTag = "subtitles_tab_editor",
                            ),
                            CapsuleTabItem(
                                label = stringResource(R.string.subtitles_raw_tab),
                                icon = Icons.Rounded.Code,
                                accent = StudioCyan,
                                testTag = "subtitles_tab_raw",
                            ),
                        ),
                        selectedIndex = if (uiState.showRawPreview) 1 else 0,
                        onSelect = { viewModel.setShowRawPreview(it == 1) },
                    )
                }

                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("AK studio creators", plainTranscript))
                                Toast.makeText(context, R.string.subtitles_transcript_copied, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.testTag("subtitles_copy_transcript_button"),
                        ) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_copy_transcript))
                        }
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_TEXT, plainTranscript)
                                }
                                runCatching {
                                    context.startActivity(
                                        Intent.createChooser(shareIntent, context.getString(R.string.subtitles_share_transcript)),
                                    )
                                }.onFailure {
                                    Toast.makeText(context, R.string.no_export_app, Toast.LENGTH_SHORT).show()
                                }
                            },
                            modifier = Modifier.testTag("subtitles_share_transcript_button"),
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_share_transcript))
                        }
                        OutlinedButton(
                            onClick = {
                                exportTxtLauncher.launch("${uiState.projectTitle.ifBlank { "ak_transcript" }}.txt")
                            },
                            modifier = Modifier.testTag("subtitles_export_txt_button"),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_export_txt))
                        }
                        if (onSendToCreator != null) {
                            OutlinedButton(
                                onClick = { onSendToCreator(plainTranscript) },
                                modifier = Modifier.testTag("subtitles_send_to_creator_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(stringResource(R.string.subtitles_send_to_creator))
                            }
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = {
                                exportSrtLauncher.launch("${uiState.projectTitle.ifBlank { "forge_subs" }}.srt")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitles_export_srt_button"),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_export_srt))
                        }
                        OutlinedButton(
                            onClick = {
                                exportVttLauncher.launch("${uiState.projectTitle.ifBlank { "forge_subs" }}.vtt")
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitles_export_vtt_button"),
                        ) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_export_vtt))
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = viewModel::addCue,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitles_add_cue_button"),
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_add_cue))
                        }
                        Button(
                            onClick = {
                                viewModel.saveCurrentProject()
                                Toast.makeText(context, R.string.subtitles_saved, Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("subtitles_save_button"),
                        ) {
                            Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(4.dp))
                            Text(stringResource(R.string.subtitles_save))
                        }
                    }
                }

                if (uiState.showRawPreview) {
                    item {
                        ForgeCard {
                            Text(
                                text = "SRT",
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioCyan,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = uiState.srtPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                    item {
                        ForgeCard {
                            Text(
                                text = "WebVTT",
                                style = MaterialTheme.typography.labelLarge,
                                color = StudioTurquoise,
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = uiState.vttPreview,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                } else {
                    items(uiState.cues, key = { it.id }) { cue ->
                        ForgeCard {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusPill(
                                    label = "#${cue.index}  ${SubtitleFormatter.formatTimestamp(cue.startMs, false)}",
                                    dotColor = StudioTurquoise,
                                    containerColor = StudioTurquoiseContainer,
                                )
                                IconButton(
                                    onClick = { viewModel.deleteCue(cue.id) },
                                    modifier = Modifier.testTag("subtitle_delete_cue_${cue.id}"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteOutline,
                                        contentDescription = stringResource(R.string.subtitles_delete_cue),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedTextField(
                                    value = cue.startMs.toString(),
                                    onValueChange = { raw ->
                                        raw.toLongOrNull()?.let { viewModel.updateCueTimes(cue.id, it, cue.endMs) }
                                    },
                                    label = { Text(stringResource(R.string.subtitles_start_ms)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                                OutlinedTextField(
                                    value = cue.endMs.toString(),
                                    onValueChange = { raw ->
                                        raw.toLongOrNull()?.let { viewModel.updateCueTimes(cue.id, cue.startMs, it) }
                                    },
                                    label = { Text(stringResource(R.string.subtitles_end_ms)) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f),
                                )
                            }
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(
                                value = cue.text,
                                onValueChange = { viewModel.updateCueText(cue.id, it) },
                                label = { Text(stringResource(R.string.subtitles_cue_text)) },
                                maxLines = 4,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            if (savedProjects.isNotEmpty()) {
                item {
                    SectionHeader(title = stringResource(R.string.subtitles_saved_projects))
                }
                items(savedProjects, key = { it.id }) { proj ->
                    ForgeCard(onClick = { viewModel.loadProject(proj) }) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = proj.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${proj.cues.size} cues · ${proj.languageCode} · ${SubtitleFormatter.formatShortDuration(proj.durationMs)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            IconButton(
                                onClick = { viewModel.deleteProject(proj.id) },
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
