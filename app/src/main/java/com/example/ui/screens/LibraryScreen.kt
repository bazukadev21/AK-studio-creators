package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LocalFileStorage
import com.example.domain.model.AudioAsset
import com.example.domain.model.CreatorDocument
import com.example.domain.model.SubtitleProject
import com.example.domain.util.SubtitleFormatter
import com.example.ui.components.CapsuleTabItem
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.ForgeCard
import com.example.ui.components.GlowCapsuleTabBar
import com.example.ui.components.GlowingIconOrb
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.StatusPill
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioTurquoise
import com.example.ui.theme.StudioTurquoiseContainer
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.AudioStudioViewModel
import com.example.ui.viewmodel.CreatorViewModel
import com.example.ui.viewmodel.SubtitlesViewModel
import kotlinx.coroutines.launch

/**
 * Unified "My Projects" / Library destination combining:
 *  - Audios (full AudioStudioScreen with WAV trim, normalize, import, playback, export)
 *  - Scripts (saved Creator AI outputs with TXT export & open-in-Creator)
 *  - Subtitles (saved Subtitles AI projects with SRT/VTT export & open-in-Editor)
 */
@Composable
fun LibraryScreen(
    audioViewModel: AudioStudioViewModel,
    creatorViewModel: CreatorViewModel,
    subtitlesViewModel: SubtitlesViewModel,
    fileStorage: LocalFileStorage,
    selectedTab: Int,
    onTabSelected: (Int) -> Unit,
    onSendAudioToSubtitles: (AudioAsset) -> Unit,
    onOpenScript: (CreatorDocument) -> Unit,
    onOpenSubtitleProject: (SubtitleProject) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 6.dp),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 780.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ModuleHeaderBanner(
                    icon = Icons.Rounded.FolderSpecial,
                    title = stringResource(R.string.library_title),
                    subtitle = stringResource(R.string.library_subtitle),
                    accent = StudioGold,
                    badgeLabel = "WAV · SRT · TXT",
                )

                GlowCapsuleTabBar(
                    items = listOf(
                        CapsuleTabItem(
                            label = stringResource(R.string.library_tab_audios),
                            accent = StudioViolet,
                            testTag = "library_tab_audios",
                        ),
                        CapsuleTabItem(
                            label = stringResource(R.string.library_tab_scripts),
                            accent = ForgeAmber,
                            testTag = "library_tab_scripts",
                        ),
                        CapsuleTabItem(
                            label = stringResource(R.string.library_tab_subtitles),
                            accent = StudioTurquoise,
                            testTag = "library_tab_subtitles",
                        ),
                    ),
                    selectedIndex = selectedTab,
                    onSelect = onTabSelected,
                )
            }
        }

        when (selectedTab) {
            0 -> AudioStudioScreen(
                viewModel = audioViewModel,
                fileStorage = fileStorage,
                onSendToSubtitles = onSendAudioToSubtitles,
                showHeader = false,
                modifier = Modifier.weight(1f),
            )
            1 -> SavedScriptsTab(
                creatorViewModel = creatorViewModel,
                fileStorage = fileStorage,
                onOpenScript = onOpenScript,
                modifier = Modifier.weight(1f),
            )
            else -> SavedSubtitlesTab(
                subtitlesViewModel = subtitlesViewModel,
                fileStorage = fileStorage,
                onOpenProject = onOpenSubtitleProject,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun SavedScriptsTab(
    creatorViewModel: CreatorViewModel,
    fileStorage: LocalFileStorage,
    onOpenScript: (CreatorDocument) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val docs by creatorViewModel.history.collectAsStateWithLifecycle()
    var exportDoc by remember { mutableStateOf<CreatorDocument?>(null) }

    val exportTxtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain"),
    ) { uri ->
        val doc = exportDoc
        if (uri != null && doc != null) {
            scope.launch {
                fileStorage.writeTextToUri(doc.content, uri)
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
        exportDoc = null
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (docs.isEmpty()) {
                item {
                    ForgeCard {
                        EmptyStudioState(
                            icon = {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = ForgeAmber, modifier = Modifier.size(24.dp))
                            },
                            title = stringResource(R.string.library_tab_scripts),
                            subtitle = stringResource(R.string.library_empty_scripts),
                            accentColor = ForgeAmber,
                        )
                    }
                }
            } else {
                items(docs, key = { it.id }) { doc ->
                    ForgeCard(borderColor = ForgeAmber.copy(alpha = 0.28f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlowingIconOrb(
                                    icon = Icons.Rounded.AutoAwesome,
                                    accent = ForgeAmber,
                                    size = 34.dp,
                                    iconSize = 17.dp,
                                )
                                StatusPill(
                                    label = "${doc.mode.name} · TXT",
                                    dotColor = ForgeAmber,
                                    containerColor = ForgeAmber.copy(alpha = 0.14f),
                                )
                            }
                            IconButton(onClick = { creatorViewModel.deleteDocument(doc.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.audio_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = doc.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = doc.content,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenScript(doc) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.library_open))
                            }
                            OutlinedButton(
                                onClick = {
                                    exportDoc = doc
                                    exportTxtLauncher.launch("${doc.title.take(24).replace(' ', '_')}.txt")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(6.dp))
                                Text(stringResource(R.string.library_export_txt))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedSubtitlesTab(
    subtitlesViewModel: SubtitlesViewModel,
    fileStorage: LocalFileStorage,
    onOpenProject: (SubtitleProject) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val projects by subtitlesViewModel.savedProjects.collectAsStateWithLifecycle()
    var exportProject by remember { mutableStateOf<SubtitleProject?>(null) }

    val exportSrtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/x-subrip"),
    ) { uri ->
        val project = exportProject
        if (uri != null && project != null) {
            scope.launch {
                fileStorage.writeTextToUri(SubtitleFormatter.formatSrt(project.cues), uri)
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
        exportProject = null
    }

    val exportVttLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/vtt"),
    ) { uri ->
        val project = exportProject
        if (uri != null && project != null) {
            scope.launch {
                fileStorage.writeTextToUri(SubtitleFormatter.formatVtt(project.cues), uri)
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
        exportProject = null
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (projects.isEmpty()) {
                item {
                    ForgeCard {
                        EmptyStudioState(
                            icon = {
                                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = StudioTurquoise, modifier = Modifier.size(24.dp))
                            },
                            title = stringResource(R.string.library_tab_subtitles),
                            subtitle = stringResource(R.string.library_empty_subtitles),
                            accentColor = StudioTurquoise,
                        )
                    }
                }
            } else {
                items(projects, key = { it.id }) { proj ->
                    ForgeCard(borderColor = StudioTurquoise.copy(alpha = 0.28f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                GlowingIconOrb(
                                    icon = Icons.Rounded.Subtitles,
                                    accent = StudioTurquoise,
                                    size = 34.dp,
                                    iconSize = 17.dp,
                                )
                                StatusPill(
                                    label = "${proj.cues.size} cues · ${proj.languageCode.uppercase()}",
                                    dotColor = StudioTurquoise,
                                    containerColor = StudioTurquoiseContainer,
                                )
                            }
                            IconButton(onClick = { subtitlesViewModel.deleteProject(proj.id) }) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = stringResource(R.string.audio_delete),
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = proj.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${proj.sourceFileName} · ${SubtitleFormatter.formatShortDuration(proj.durationMs)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { onOpenProject(proj) },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(stringResource(R.string.library_open))
                            }
                            OutlinedButton(
                                onClick = {
                                    exportProject = proj
                                    exportSrtLauncher.launch("${proj.title.take(24).replace(' ', '_')}.srt")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("SRT")
                            }
                            OutlinedButton(
                                onClick = {
                                    exportProject = proj
                                    exportVttLauncher.launch("${proj.title.take(24).replace(' ', '_')}.vtt")
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("VTT")
                            }
                        }
                    }
                }
            }
        }
    }
}
