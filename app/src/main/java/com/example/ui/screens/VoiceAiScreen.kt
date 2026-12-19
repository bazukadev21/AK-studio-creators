package com.example.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.local.LocalFileStorage
import com.example.domain.engine.EngineState
import com.example.domain.model.OutputLanguage
import com.example.domain.model.ProviderId
import com.example.domain.model.VoiceOption
import com.example.ui.components.AkProcessingBanner
import com.example.ui.components.AnimatedWaveformBars
import com.example.ui.components.CapsuleTabItem
import com.example.ui.components.ForgeCard
import com.example.ui.components.ForgeErrorBanner
import com.example.ui.components.GlowCapsuleTabBar
import com.example.ui.components.GlowingIconOrb
import com.example.ui.components.InlineAudioPlayerCard
import com.example.ui.components.ModuleHeaderBanner
import com.example.ui.components.StatusPill
import com.example.ui.components.toUserMessage
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StatusSuccessContainer
import com.example.ui.theme.StatusWarning
import com.example.ui.theme.StatusWarningContainer
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.VoiceViewModel
import kotlinx.coroutines.launch
import java.io.File
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun VoiceAiScreen(
    viewModel: VoiceViewModel,
    fileStorage: LocalFileStorage,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val isSpanish = remember(configuration) {
        val locale = if (configuration.locales.size() > 0) configuration.locales[0] else Locale.getDefault()
        locale.language.startsWith("es", ignoreCase = true)
    }
    val scope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val engineState by viewModel.engineState.collectAsStateWithLifecycle()
    val playbackState by viewModel.playbackState.collectAsStateWithLifecycle()

    var controlsExpanded by remember { mutableStateOf(false) }

    val isSynthesizing = engineState is EngineState.Running
    val errorMessage = (engineState as? EngineState.Failed)?.error?.toUserMessage(context)
    val selectedStatus = uiState.providerStatuses[uiState.selectedProviderId]
    val needsProxy = uiState.selectedProviderId == ProviderId.ELEVENLABS_PROXY &&
        selectedStatus?.isConfigured == false
    val isLocalEngine = uiState.selectedProviderId == ProviderId.LOCAL_ANDROID_TTS

    val exportWavLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(uiState.latestAsset?.mimeType ?: "audio/wav"),
    ) { uri ->
        val asset = uiState.latestAsset
        if (uri != null && asset != null) {
            scope.launch {
                fileStorage.copyFileToUri(File(asset.filePath), uri)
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

    val engineAccent = when (uiState.selectedProviderId) {
        ProviderId.LOCAL_ANDROID_TTS -> StudioBlue
        ProviderId.ELEVENLABS_PROXY -> StudioCyan
        else -> StudioViolet
    }

    val engineOrder = listOf(
        ProviderId.GEMINI_TTS,
        ProviderId.LOCAL_ANDROID_TTS,
        ProviderId.ELEVENLABS_PROXY,
    )
    val selectedEngineIndex = engineOrder.indexOf(uiState.selectedProviderId).coerceAtLeast(0)

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Clean AK VOICE Header with animated AK logo when synthesizing
            item {
                ModuleHeaderBanner(
                    icon = if (isLocalEngine) Icons.Rounded.RecordVoiceOver else Icons.Rounded.Mic,
                    title = stringResource(R.string.voice_title),
                    subtitle = stringResource(R.string.voice_subtitle),
                    accent = engineAccent,
                    badgeLabel = if (isLocalEngine) "LOCAL" else "WAV",
                    isProcessing = isSynthesizing,
                )
            }

            // 2. Modular Engine Switcher: Gemini | Local | ElevenLabs
            item {
                GlowCapsuleTabBar(
                    items = listOf(
                        CapsuleTabItem(
                            label = stringResource(R.string.voice_engine_gemini),
                            accent = StudioViolet,
                            testTag = "voice_provider_gemini_tts",
                        ),
                        CapsuleTabItem(
                            label = stringResource(R.string.voice_engine_local),
                            accent = StudioBlue,
                            testTag = "voice_provider_local_android_tts",
                        ),
                        CapsuleTabItem(
                            label = stringResource(R.string.voice_engine_elevenlabs),
                            accent = StudioCyan,
                            testTag = "voice_provider_elevenlabs_proxy",
                        ),
                    ),
                    selectedIndex = selectedEngineIndex,
                    onSelect = { idx -> viewModel.selectProvider(engineOrder[idx]) },
                )
            }

            // Proxy notice only when ElevenLabs isn't configured yet
            item {
                AnimatedVisibility(visible = needsProxy) {
                    ForgeCard(
                        containerColor = StatusWarningContainer,
                        borderColor = StatusWarning.copy(alpha = 0.4f),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.voice_elevenlabs_banner),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            TextButton(
                                onClick = onOpenSettings,
                                modifier = Modifier.testTag("voice_configure_proxy_button"),
                            ) {
                                Icon(Icons.Rounded.Settings, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.size(4.dp))
                                Text(stringResource(R.string.voice_open_settings), color = StatusWarning)
                            }
                        }
                    }
                }
            }

            // 3. Streamlined Voice Picker Card
            item {
                var selectedCategory by remember(uiState.selectedProviderId) { mutableStateOf("All") }
                val filteredVoices = remember(uiState.availableVoices, selectedCategory, uiState.favoriteVoiceIds) {
                    when (selectedCategory) {
                        "Favorites" -> uiState.availableVoices.filter { uiState.favoriteVoiceIds.contains(it.id) }
                        "All" -> uiState.availableVoices
                        "Featured" -> uiState.availableVoices.filter { it.isFeatured }
                        else -> uiState.availableVoices.filter { it.category == selectedCategory }
                    }
                }
                val activeVoice = remember(uiState.availableVoices, uiState.selectedVoiceId) {
                    uiState.availableVoices.firstOrNull { it.id == uiState.selectedVoiceId }
                        ?: uiState.availableVoices.firstOrNull()
                }
                val categories = remember(uiState.selectedProviderId) {
                    when (uiState.selectedProviderId) {
                        ProviderId.GEMINI_TTS -> listOf(
                            "Favorites" to R.string.voice_cat_favorites,
                            "All" to R.string.voice_cat_all,
                            "Loquendo" to R.string.voice_cat_loquendo,
                            "Featured" to R.string.voice_cat_featured,
                            "Narrator" to R.string.voice_cat_narrator,
                            "Viral" to R.string.voice_cat_viral,
                            "Warm" to R.string.voice_cat_warm,
                            "Deep" to R.string.voice_cat_deep,
                            "Podcast" to R.string.voice_cat_podcast,
                        )
                        ProviderId.LOCAL_ANDROID_TTS -> listOf(
                            "Favorites" to R.string.voice_cat_favorites,
                            "All" to R.string.voice_cat_all,
                            "Spanish" to R.string.voice_cat_spanish,
                            "English" to R.string.voice_cat_english,
                            "Other" to R.string.voice_cat_other,
                        )
                        else -> listOf(
                            "Favorites" to R.string.voice_cat_favorites,
                            "All" to R.string.voice_cat_all,
                        )
                    }
                }

                ForgeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (activeVoice != null) {
                            val isFav = uiState.favoriteVoiceIds.contains(activeVoice.id)
                            val spotAccent = when {
                                activeVoice.category == "Loquendo" -> ForgeAmber
                                activeVoice.isFeatured -> StudioGold
                                else -> engineAccent
                            }
                            VoiceSpotlightCard(
                                voice = activeVoice,
                                accent = spotAccent,
                                isSynthesizing = isSynthesizing,
                                isSpanish = isSpanish,
                                isFavorite = isFav,
                                sourceLabel = stringResource(voiceSourceLabelRes(activeVoice.providerId)),
                                onToggleFavorite = { viewModel.toggleFavoriteVoice(activeVoice.id) },
                            )
                        }

                        // Compact Category Filter Chips
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            categories.forEach { (key, labelRes) ->
                                val chipAccent = when (key) {
                                    "Favorites" -> Color(0xFFF472B6)
                                    "Loquendo" -> ForgeAmber
                                    "Featured" -> StudioGold
                                    else -> engineAccent
                                }
                                FilterChip(
                                    selected = selectedCategory == key,
                                    onClick = { selectedCategory = key },
                                    leadingIcon = when (key) {
                                        "Favorites" -> {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Favorite,
                                                    contentDescription = null,
                                                    tint = Color(0xFFF472B6),
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        "Loquendo" -> {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.RecordVoiceOver,
                                                    contentDescription = null,
                                                    tint = ForgeAmber,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        "Featured" -> {
                                            {
                                                Icon(
                                                    imageVector = Icons.Rounded.Star,
                                                    contentDescription = null,
                                                    tint = StudioGold,
                                                    modifier = Modifier.size(14.dp),
                                                )
                                            }
                                        }
                                        else -> null
                                    },
                                    label = { Text(stringResource(labelRes), maxLines = 1) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = chipAccent.copy(alpha = 0.22f),
                                        selectedLabelColor = chipAccent,
                                    ),
                                    modifier = Modifier.testTag("voice_cat_${key.lowercase()}"),
                                )
                            }
                        }

                        // Compact Horizontal Voice List
                        if (filteredVoices.isEmpty()) {
                            Text(
                                text = stringResource(R.string.voice_favorites_empty),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(vertical = 8.dp),
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                filteredVoices.forEach { voice ->
                                    val isSelected = uiState.selectedVoiceId == voice.id
                                    val isFav = uiState.favoriteVoiceIds.contains(voice.id)
                                    val isLoquendo = voice.category == "Loquendo"
                                    val cardAccent = when {
                                        isLoquendo -> ForgeAmber
                                        voice.isFeatured -> StudioGold
                                        else -> engineAccent
                                    }
                                    Surface(
                                        onClick = {
                                            viewModel.selectVoiceOption(voice, isSpanish = isSpanish)
                                            if (isLoquendo) {
                                                Toast.makeText(
                                                    context,
                                                    context.getString(R.string.voice_loquendo_applied, voice.displayName),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) cardAccent.copy(alpha = 0.20f) else GraphiteSurface,
                                        border = BorderStroke(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = if (isSelected) cardAccent else BorderSubtle,
                                        ),
                                        modifier = Modifier
                                            .width(156.dp)
                                            .testTag("voice_chip_${voice.id.lowercase()}"),
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalArrangement = Arrangement.spacedBy(3.dp),
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    text = voice.displayName,
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (isFav) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.Favorite,
                                                        contentDescription = null,
                                                        tint = Color(0xFFF472B6),
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                } else if (isLoquendo) {
                                                    Icon(
                                                        imageVector = Icons.Rounded.RecordVoiceOver,
                                                        contentDescription = null,
                                                        tint = ForgeAmber,
                                                        modifier = Modifier.size(13.dp),
                                                    )
                                                }
                                            }
                                            Text(
                                                text = if (isSpanish) voice.hintEs else voice.characterHint,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (isSelected) cardAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. Clean Script Box + Collapsible Audio Controls + Generate Button
            item {
                val wordCount = uiState.text.trim().split(Regex("\\s+")).count { it.isNotBlank() }
                val estSeconds = if (wordCount == 0) 0 else {
                    ((wordCount / 2.42f) / uiState.playbackSpeed.coerceAtLeast(0.5f)).roundToInt().coerceAtLeast(1)
                }
                val sampleText = stringResource(R.string.voice_test_sample_text)
                val volPercent = (uiState.volume * 100f).toInt().coerceIn(0, 150)

                ForgeCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = stringResource(R.string.voice_text_label),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            TextButton(
                                onClick = { viewModel.setText(sampleText) },
                                modifier = Modifier.testTag("voice_sample_text_button"),
                            ) {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp), tint = engineAccent)
                                Spacer(Modifier.size(5.dp))
                                Text(stringResource(R.string.voice_test_sample_btn), color = engineAccent)
                            }
                        }

                        OutlinedTextField(
                            value = uiState.text,
                            onValueChange = viewModel::setText,
                            placeholder = { Text(stringResource(R.string.voice_text_hint)) },
                            minLines = 4,
                            maxLines = 8,
                            supportingText = {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = stringResource(R.string.voice_chars_counter, uiState.text.length, 4000),
                                        style = MaterialTheme.typography.labelSmall,
                                    )
                                    if (estSeconds > 0) {
                                        Text(
                                            text = stringResource(R.string.voice_est_duration, estSeconds),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StudioCyan,
                                        )
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("voice_text_input"),
                        )

                        // Collapsible Audio Controls Bar (keeps the screen calm and uncluttered!)
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBackground.copy(alpha = 0.65f),
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { controlsExpanded = !controlsExpanded }
                                .testTag("voice_controls_toggle"),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Rounded.Tune, contentDescription = null, tint = engineAccent, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = stringResource(R.string.voice_controls_title),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = Color.White,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Text(
                                        text = "${String.format(Locale.US, "%.1fx", uiState.playbackSpeed)} · $volPercent%",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = StudioCyan,
                                    )
                                    Icon(
                                        imageVector = if (controlsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }

                        AnimatedVisibility(visible = controlsExpanded) {
                            Column(
                                modifier = Modifier.padding(top = 4.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                // Volume Boost (0% - 150%)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
                                                contentDescription = null,
                                                tint = if (volPercent > 100) StudioViolet else StudioCyan,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = stringResource(R.string.audio_volume_label),
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                        }
                                        Text(
                                            text = "$volPercent%",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (volPercent > 100) StudioViolet else StudioCyan,
                                        )
                                    }
                                    Slider(
                                        value = uiState.volume,
                                        onValueChange = viewModel::setVolume,
                                        valueRange = 0f..1.5f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = if (volPercent > 100) StudioViolet else StudioCyan,
                                            activeTrackColor = if (volPercent > 100) StudioViolet else StudioCyan,
                                        ),
                                        modifier = Modifier.testTag("voice_volume_slider"),
                                    )
                                }

                                // Speed
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.voice_speed_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2fx", uiState.playbackSpeed),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = StudioCyan,
                                        )
                                    }
                                    Slider(
                                        value = uiState.playbackSpeed,
                                        onValueChange = viewModel::setPlaybackSpeed,
                                        valueRange = 0.6f..1.8f,
                                        colors = SliderDefaults.colors(
                                            thumbColor = StudioCyan,
                                            activeTrackColor = StudioCyan,
                                        ),
                                        modifier = Modifier.testTag("voice_speed_slider"),
                                    )
                                }

                                // Pitch (hardware active on Local Android TTS)
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = stringResource(R.string.voice_pitch_label),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Text(
                                            text = String.format(Locale.US, "%.2f", uiState.pitch),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (isLocalEngine) StudioBlue else MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    Slider(
                                        value = uiState.pitch,
                                        onValueChange = viewModel::setPitch,
                                        valueRange = 0.6f..1.6f,
                                        enabled = isLocalEngine,
                                        colors = SliderDefaults.colors(
                                            thumbColor = StudioBlue,
                                            activeTrackColor = StudioBlue,
                                        ),
                                        modifier = Modifier.testTag("voice_pitch_slider"),
                                    )
                                    if (!isLocalEngine) {
                                        Text(
                                            text = stringResource(R.string.voice_pitch_local_only),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }

                                // Language
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.voice_select_language),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    OutputLanguage.entries.forEach { lang ->
                                        FilterChip(
                                            selected = uiState.language == lang,
                                            onClick = { viewModel.setLanguage(lang) },
                                            label = { Text(stringResource(languageLabelRes(lang))) },
                                        )
                                    }
                                }

                                OutlinedTextField(
                                    value = uiState.trackTitle,
                                    onValueChange = viewModel::setTrackTitle,
                                    label = { Text(stringResource(R.string.voice_title_label)) },
                                    placeholder = { Text(stringResource(R.string.voice_title_hint)) },
                                    singleLine = true,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("voice_title_input"),
                                )

                                // Style direction + presets only on Gemini TTS
                                if (uiState.selectedProviderId == ProviderId.GEMINI_TTS && !uiState.isQuickTtsMode) {
                                    OutlinedTextField(
                                        value = uiState.styleDirection,
                                        onValueChange = viewModel::setStyleDirection,
                                        label = { Text(stringResource(R.string.voice_style_label)) },
                                        placeholder = { Text(stringResource(R.string.voice_style_hint)) },
                                        supportingText = {
                                            Text(
                                                text = stringResource(R.string.voice_style_helper),
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        },
                                        maxLines = 2,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("voice_style_input"),
                                    )
                                    Row(
                                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        val presets = listOf(
                                            R.string.voice_preset_doc to stringResource(R.string.voice_preset_doc_prompt),
                                            R.string.voice_preset_viral to stringResource(R.string.voice_preset_viral_prompt),
                                            R.string.voice_preset_calm to stringResource(R.string.voice_preset_calm_prompt),
                                            R.string.voice_preset_epic to stringResource(R.string.voice_preset_epic_prompt),
                                            R.string.voice_preset_podcast to stringResource(R.string.voice_preset_podcast_prompt),
                                            R.string.voice_preset_promo to stringResource(R.string.voice_preset_promo_prompt),
                                        )
                                        presets.forEach { (labelRes, direction) ->
                                            FilterChip(
                                                selected = uiState.styleDirection == direction,
                                                onClick = { viewModel.setStyleDirection(direction) },
                                                label = { Text(stringResource(labelRes)) },
                                                colors = FilterChipDefaults.filterChipColors(
                                                    selectedContainerColor = StudioViolet.copy(alpha = 0.28f),
                                                    selectedLabelColor = StudioViolet,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Button(
                            onClick = viewModel::synthesize,
                            enabled = !isSynthesizing,
                            colors = ButtonDefaults.buttonColors(containerColor = engineAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("voice_generate_button"),
                        ) {
                            if (isSynthesizing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.voice_generating))
                            } else {
                                Icon(Icons.Rounded.GraphicEq, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.size(8.dp))
                                Text(stringResource(R.string.voice_generate_and_play))
                            }
                        }
                    }
                }
            }

            item {
                AkProcessingBanner(
                    visible = isSynthesizing,
                    label = stringResource(R.string.voice_generating),
                )
            }

            item {
                ForgeErrorBanner(
                    message = errorMessage,
                    onDismiss = viewModel::clearError,
                    onRetry = viewModel::synthesize,
                )
            }

            // 5. Generated Player Card with Live Volume Boost Slider (0-150%)
            item {
                val asset = uiState.latestAsset
                AnimatedVisibility(visible = asset != null) {
                    if (asset != null) {
                        val isThisPlaying = playbackState.activeAssetId == asset.id && playbackState.isPlaying
                        val pos = if (playbackState.activeAssetId == asset.id) playbackState.positionMs else 0L
                        val dur = if (playbackState.activeAssetId == asset.id && playbackState.durationMs > 0L) {
                            playbackState.durationMs
                        } else {
                            asset.durationMs
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                StatusPill(
                                    label = stringResource(R.string.voice_saved_badge),
                                    dotColor = StatusSuccess,
                                    containerColor = StatusSuccessContainer,
                                )
                                Text(
                                    text = "${asset.voiceName.orEmpty()} · ${asset.sampleRateHz / 1000} kHz",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            InlineAudioPlayerCard(
                                title = asset.title,
                                isPlaying = isThisPlaying,
                                positionMs = pos,
                                durationMs = dur,
                                onTogglePlay = viewModel::toggleLatestPlayback,
                                onSeek = viewModel::seekPlayback,
                                volume = uiState.volume,
                                onVolumeChange = viewModel::setVolume,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val ext = File(asset.filePath).extension.ifBlank { "wav" }
                                        exportWavLauncher.launch("${asset.title.take(24).replace(' ', '_')}.$ext")
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_export_wav_button"),
                                ) {
                                    Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(stringResource(R.string.voice_export_wav))
                                }
                                OutlinedButton(
                                    onClick = {
                                        runCatching {
                                            context.startActivity(
                                                fileStorage.buildShareIntent(
                                                    File(asset.filePath),
                                                    asset.mimeType,
                                                    context.getString(R.string.voice_share),
                                                ),
                                            )
                                        }.onFailure {
                                            Toast.makeText(context, R.string.no_export_app, Toast.LENGTH_SHORT).show()
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("voice_share_button"),
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text(stringResource(R.string.voice_share))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VoiceSpotlightCard(
    voice: VoiceOption,
    accent: Color,
    isSynthesizing: Boolean,
    isSpanish: Boolean,
    isFavorite: Boolean,
    sourceLabel: String,
    onToggleFavorite: () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_spotlight_card"),
        shape = RoundedCornerShape(20.dp),
        color = GraphiteSurface,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(accent.copy(alpha = 0.72f), StudioViolet.copy(alpha = 0.30f)),
            ),
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f), ObsidianBackground.copy(alpha = 0.35f)),
                        center = Offset(120f, 50f),
                        radius = 380f,
                    ),
                )
                .padding(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    GlowingIconOrb(
                        icon = if (voice.category == "Loquendo") Icons.Rounded.RecordVoiceOver else Icons.Rounded.GraphicEq,
                        accent = accent,
                        size = 44.dp,
                        iconSize = 22.dp,
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = voice.displayName,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${if (isSpanish) voice.hintEs else voice.characterHint} · $sourceLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = accent,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onToggleFavorite,
                        modifier = Modifier.testTag("voice_spotlight_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                            contentDescription = stringResource(
                                if (isFavorite) R.string.voice_favorite_remove else R.string.voice_favorite_add,
                            ),
                            tint = if (isFavorite) Color(0xFFF472B6) else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                AnimatedWaveformBars(
                    isActive = isSynthesizing,
                    accentColor = accent,
                    barCount = 28,
                )
            }
        }
    }
}

private fun voiceSourceLabelRes(providerId: ProviderId): Int = when (providerId) {
    ProviderId.LOCAL_ANDROID_TTS -> R.string.voice_source_local
    ProviderId.ELEVENLABS_PROXY -> R.string.voice_source_elevenlabs
    else -> R.string.voice_source_gemini
}
