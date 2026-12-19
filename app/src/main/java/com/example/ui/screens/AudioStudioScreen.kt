package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.ContentCut
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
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
import com.example.domain.model.AudioAsset
import com.example.domain.model.AudioOrigin
import com.example.domain.util.SubtitleFormatter
import com.example.ui.components.AkProcessingBanner
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeErrorBanner
import com.example.ui.components.InlineAudioPlayerCard
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioCyanContainer
import com.example.ui.viewmodel.AudioStudioViewModel
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun AudioStudioScreen(
    viewModel: AudioStudioViewModel,
    fileStorage: LocalFileStorage,
    onSendToSubtitles: (AudioAsset) -> Unit,
    modifier: Modifier = Modifier,
    showHeader: Boolean = true,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val playback by viewModel.playbackState.collectAsStateWithLifecycle()

    var renamingAsset by remember { mutableStateOf<AudioAsset?>(null) }
    var toolsAsset by remember { mutableStateOf<AudioAsset?>(null) }
    var exportCandidate by remember { mutableStateOf<AudioAsset?>(null) }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importAudio(uri, fileStorage.queryDisplayName(uri))
        }
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/*"),
    ) { uri ->
        val target = exportCandidate
        if (uri != null && target != null) {
            scope.launch {
                fileStorage.copyFileToUri(File(target.filePath), uri)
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
        exportCandidate = null
    }

    LaunchedEffect(uiState.statusMessage) {
        uiState.statusMessage?.let {
            Toast.makeText(context, "${context.getString(R.string.audio_processing_done)}: $it", Toast.LENGTH_SHORT).show()
            viewModel.clearMessages()
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                if (showHeader) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.audio_title),
                                style = MaterialTheme.typography.headlineLarge,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = stringResource(R.string.audio_subtitle),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.testTag("audio_import_button"),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.audio_import))
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(R.string.audio_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f),
                        )
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("audio/*")) },
                            modifier = Modifier.testTag("audio_import_button"),
                        ) {
                            Icon(Icons.Rounded.FileOpen, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.size(6.dp))
                            Text(stringResource(R.string.audio_import))
                        }
                    }
                }
            }

            item {
                AkProcessingBanner(
                    visible = uiState.isProcessing,
                    label = stringResource(R.string.audio_tools_title),
                )
            }

            item {
                ForgeErrorBanner(
                    message = uiState.errorMessage ?: playback.errorMessage,
                    onDismiss = viewModel::clearMessages,
                )
            }

            if (playback.activeAssetId != null) {
                val activeAsset = uiState.assets.firstOrNull { it.id == playback.activeAssetId }
                if (activeAsset != null) {
                    item {
                        InlineAudioPlayerCard(
                            title = activeAsset.title,
                            isPlaying = playback.isPlaying,
                            positionMs = playback.positionMs,
                            durationMs = playback.durationMs.takeIf { it > 0L } ?: activeAsset.durationMs,
                            onTogglePlay = { viewModel.togglePlayback(activeAsset) },
                            onSeek = viewModel::seekTo,
                            volume = playback.volume,
                            onVolumeChange = viewModel::setVolume,
                        )
                    }
                }
            }

            item {
                OutlinedTextField(
                    value = uiState.searchQuery,
                    onValueChange = viewModel::setSearchQuery,
                    placeholder = { Text(stringResource(R.string.audio_search_hint)) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("audio_search_input"),
                )
            }

            item {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = uiState.originFilter == null,
                        onClick = { viewModel.setOriginFilter(null) },
                        label = { Text(stringResource(R.string.audio_filter_all)) },
                    )
                    AudioOrigin.entries.forEach { origin ->
                        FilterChip(
                            selected = uiState.originFilter == origin,
                            onClick = { viewModel.setOriginFilter(origin) },
                            label = { Text(stringResource(originLabelRes(origin))) },
                        )
                    }
                }
            }

            if (uiState.assets.isEmpty()) {
                item {
                    ForgeCard {
                        EmptyStudioState(
                            icon = {
                                Icon(Icons.Rounded.LibraryMusic, contentDescription = null, tint = StatusSuccess, modifier = Modifier.size(24.dp))
                            },
                            title = stringResource(R.string.audio_empty_title),
                            subtitle = stringResource(R.string.audio_empty_desc),
                            accentColor = StatusSuccess,
                        )
                    }
                }
            } else {
                items(uiState.assets, key = { it.id }) { asset ->
                    val isThisPlaying = playback.activeAssetId == asset.id && playback.isPlaying
                    ForgeCard(modifier = Modifier.testTag("audio_asset_card_${asset.id}")) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            IconButton(
                                onClick = { viewModel.togglePlayback(asset) },
                                modifier = Modifier.testTag("audio_play_button_${asset.id}"),
                            ) {
                                Icon(
                                    imageVector = if (isThisPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = stringResource(
                                        if (isThisPlaying) R.string.audio_pause else R.string.audio_play,
                                    ),
                                    tint = if (isThisPlaying) StudioCyan else ForgeAmber,
                                    modifier = Modifier.size(26.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = asset.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(Modifier.height(4.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(
                                        label = asset.collectionTag,
                                        dotColor = if (asset.origin == AudioOrigin.PROCESSED) StatusSuccess else StudioCyan,
                                        containerColor = if (asset.origin == AudioOrigin.PROCESSED) StatusSuccessContainer else StudioCyanContainer,
                                    )
                                    Text(
                                        text = "${SubtitleFormatter.formatShortDuration(asset.durationMs)} · ${SubtitleFormatter.formatFileSize(asset.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.align(Alignment.CenterVertically),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            IconButton(onClick = { renamingAsset = asset }) {
                                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.audio_rename), modifier = Modifier.size(20.dp))
                            }
                            if (asset.isWav) {
                                IconButton(onClick = { toolsAsset = asset }) {
                                    Icon(Icons.Rounded.ContentCut, contentDescription = stringResource(R.string.audio_tools_title), tint = StudioCyan, modifier = Modifier.size(20.dp))
                                }
                            }
                            IconButton(onClick = { onSendToSubtitles(asset) }) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = stringResource(R.string.audio_transcribe), modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    exportCandidate = asset
                                    val ext = File(asset.filePath).extension.ifBlank { "wav" }
                                    exportLauncher.launch("${asset.title.take(24).replace(' ', '_')}.$ext")
                                },
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = stringResource(R.string.audio_export), modifier = Modifier.size(20.dp))
                            }
                            IconButton(
                                onClick = {
                                    runCatching {
                                        context.startActivity(
                                            fileStorage.buildShareIntent(
                                                File(asset.filePath),
                                                asset.mimeType,
                                                context.getString(R.string.audio_share),
                                            ),
                                        )
                                    }.onFailure {
                                        Toast.makeText(context, R.string.no_export_app, Toast.LENGTH_SHORT).show()
                                    }
                                },
                            ) {
                                Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.audio_share), modifier = Modifier.size(20.dp))
                            }
                            IconButton(onClick = { viewModel.deleteAsset(asset) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.audio_delete),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    renamingAsset?.let { asset ->
        var title by remember(asset) { mutableStateOf(asset.title) }
        var tag by remember(asset) { mutableStateOf(asset.collectionTag) }
        AlertDialog(
            onDismissRequest = { renamingAsset = null },
            title = { Text(stringResource(R.string.audio_rename_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text(stringResource(R.string.voice_title_label)) },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = tag,
                        onValueChange = { tag = it },
                        label = { Text(stringResource(R.string.audio_collection_label)) },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    viewModel.renameAsset(asset.id, title, tag)
                    renamingAsset = null
                }) { Text(stringResource(R.string.audio_save)) }
            },
            dismissButton = {
                TextButton(onClick = { renamingAsset = null }) {
                    Text(stringResource(R.string.audio_cancel))
                }
            },
        )
    }

    toolsAsset?.let { asset ->
        var range by remember(asset) { mutableStateOf(0f..1f) }
        AlertDialog(
            onDismissRequest = { toolsAsset = null },
            title = { Text(stringResource(R.string.audio_tools_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = stringResource(R.string.audio_non_wav_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedButton(
                        onClick = {
                            viewModel.normalizeWav(asset)
                            toolsAsset = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.AutoFixHigh, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.audio_normalize))
                    }
                    Text(
                        text = "${stringResource(R.string.audio_trim)}: ${(range.start * 100).toInt()}% → ${(range.endInclusive * 100).toInt()}%",
                        style = MaterialTheme.typography.labelMedium,
                        color = StudioCyan,
                    )
                    RangeSlider(
                        value = range,
                        onValueChange = { range = it },
                        valueRange = 0f..1f,
                    )
                    Button(
                        onClick = {
                            viewModel.trimWav(asset, range.start, range.endInclusive)
                            toolsAsset = null
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Rounded.ContentCut, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(stringResource(R.string.audio_trim))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { toolsAsset = null }) {
                    Text(stringResource(R.string.action_close))
                }
            },
        )
    }
}

private fun originLabelRes(origin: AudioOrigin): Int = when (origin) {
    AudioOrigin.VOICE_AI -> R.string.audio_filter_voice
    AudioOrigin.TTS -> R.string.audio_filter_tts
    AudioOrigin.IMPORTED -> R.string.audio_filter_imported
    AudioOrigin.PROCESSED -> R.string.audio_filter_processed
}
