package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.FolderSpecial
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RateReview
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.util.SubtitleFormatter
import com.example.ui.components.AkBrandLogo
import com.example.ui.components.AkLogoVariant
import com.example.ui.components.EmptyStudioState
import com.example.ui.components.GlowingIconOrb
import com.example.ui.components.SectionHeader
import com.example.ui.components.openOfficialTikTok
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.ForgeAmber
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.StudioBlue
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioTurquoise
import com.example.ui.theme.StudioViolet
import com.example.ui.viewmodel.StudioHubUiState
import kotlin.math.sin

@Composable
fun StudioHubScreen(
    uiState: StudioHubUiState,
    onOpenCreator: () -> Unit,
    onOpenVoiceAi: () -> Unit,
    onOpenTts: () -> Unit,
    onOpenSubtitles: () -> Unit,
    onOpenAudioStudio: () -> Unit,
    onOpenProjectsTab: (Int) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenUpdates: () -> Unit,
    onOpenFeedback: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 780.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // 1. Official Full AK STUDIO CREATORS Brand Header + Settings
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AkBrandLogo(
                        variant = AkLogoVariant.FULL_WORDMARK,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .height(58.dp),
                    )

                    Spacer(Modifier.width(12.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.35f)),
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("studio_settings_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.studio_settings_cd),
                                tint = Color(0xFFE9D5FF),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            // 2. Flagship Hero Studio Card (no duplicate wordmark — crisp, modern app layout)
            item {
                HeroWelcomeCard(
                    onStartCreating = onOpenCreator,
                )
            }

            // 3. Six Large Colorful Tool Cards (2x3 visual grid)
            item {
                SectionHeader(title = stringResource(R.string.studio_quick_tools))
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VisualToolCard(
                            title = stringResource(R.string.card_creator_title),
                            description = stringResource(R.string.card_creator_desc),
                            badge = "TXT",
                            accent = ForgeAmber,
                            gradientEnd = Color(0xFF2B140C),
                            icon = Icons.Rounded.AutoAwesome,
                            imageRes = R.drawable.img_tool_creator_1797625746080,
                            testTag = "hub_creator_card",
                            onClick = onOpenCreator,
                            modifier = Modifier.weight(1f),
                        )
                        VisualToolCard(
                            title = stringResource(R.string.card_voice_title),
                            description = stringResource(R.string.card_voice_desc),
                            badge = "AI",
                            accent = StudioViolet,
                            gradientEnd = Color(0xFF1F1338),
                            icon = Icons.Rounded.Mic,
                            imageRes = R.drawable.img_tool_voice_1797625745917,
                            testTag = "hub_voice_card",
                            onClick = onOpenVoiceAi,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VisualToolCard(
                            title = stringResource(R.string.card_tts_title),
                            description = stringResource(R.string.card_tts_desc),
                            badge = "TTS",
                            accent = StudioBlue,
                            gradientEnd = Color(0xFF0E1D3B),
                            icon = Icons.Rounded.RecordVoiceOver,
                            imageRes = null,
                            customArt = { SpeechBarsArtwork(accent = StudioBlue) },
                            testTag = "hub_tts_card",
                            onClick = onOpenTts,
                            modifier = Modifier.weight(1f),
                        )
                        VisualToolCard(
                            title = stringResource(R.string.card_subtitles_title),
                            description = stringResource(R.string.card_subtitles_desc),
                            badge = "SRT",
                            accent = StudioTurquoise,
                            gradientEnd = Color(0xFF0B2729),
                            icon = Icons.Rounded.Subtitles,
                            imageRes = R.drawable.img_tool_subtitles_1797625746268,
                            testTag = "hub_subtitles_card",
                            onClick = onOpenSubtitles,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        VisualToolCard(
                            title = stringResource(R.string.card_audio_title),
                            description = stringResource(R.string.card_audio_desc),
                            badge = "WAV",
                            accent = StudioCyan,
                            gradientEnd = Color(0xFF09252F),
                            icon = Icons.Rounded.GraphicEq,
                            imageRes = null,
                            customArt = { StudioEqualizerArtwork(accent = StudioCyan) },
                            testTag = "hub_audio_card",
                            onClick = onOpenAudioStudio,
                            modifier = Modifier.weight(1f),
                        )
                        VisualToolCard(
                            title = stringResource(R.string.card_projects_title),
                            description = stringResource(R.string.card_projects_desc),
                            badge = "LIB",
                            accent = StudioGold,
                            gradientEnd = Color(0xFF2B1F0A),
                            icon = Icons.Rounded.FolderSpecial,
                            imageRes = null,
                            customArt = { AssetLayersArtwork(accent = StudioGold) },
                            testTag = "hub_projects_card",
                            onClick = { onOpenProjectsTab(0) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // 5. Exported Assets Shortcut Card (Pro Editors Companion)
            item {
                ExportCompanionBanner(
                    totalExports = uiState.audioCount + uiState.scriptCount + uiState.subtitleCount,
                    onOpenLibrary = { onOpenProjectsTab(0) },
                )
            }

            // 6. Recent Projects
            item {
                SectionHeader(
                    title = stringResource(R.string.studio_recent_activity),
                    actionLabel = stringResource(R.string.studio_see_all),
                    onActionClick = { onOpenProjectsTab(0) },
                )
            }

            item {
                val hasActivity = uiState.recentDocuments.isNotEmpty() ||
                    uiState.recentAudios.isNotEmpty() ||
                    uiState.recentSubtitles.isNotEmpty()

                AnimatedVisibility(visible = !hasActivity, enter = fadeIn()) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        EmptyStudioState(
                            icon = {
                                Icon(
                                    imageVector = Icons.Rounded.LibraryMusic,
                                    contentDescription = null,
                                    tint = ForgeAmber,
                                    modifier = Modifier.size(24.dp),
                                )
                            },
                            title = stringResource(R.string.studio_recent_activity),
                            subtitle = stringResource(R.string.studio_empty_activity),
                            accentColor = ForgeAmber,
                        )
                    }
                }

                AnimatedVisibility(visible = hasActivity, enter = fadeIn()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        uiState.recentDocuments.forEach { doc ->
                            RecentProjectTile(
                                typeLabel = "TXT",
                                title = doc.title,
                                subtitle = doc.mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                accent = ForgeAmber,
                                icon = Icons.Rounded.AutoAwesome,
                                onClick = onOpenCreator,
                            )
                        }
                        uiState.recentAudios.forEach { audio ->
                            RecentProjectTile(
                                typeLabel = if (audio.isWav) "WAV" else "AUDIO",
                                title = audio.title,
                                subtitle = SubtitleFormatter.formatShortDuration(audio.durationMs),
                                accent = StudioViolet,
                                icon = Icons.Rounded.GraphicEq,
                                onClick = onOpenAudioStudio,
                            )
                        }
                        uiState.recentSubtitles.forEach { sub ->
                            RecentProjectTile(
                                typeLabel = "SRT/VTT",
                                title = sub.title,
                                subtitle = "${sub.cues.size} cues",
                                accent = StudioTurquoise,
                                icon = Icons.Rounded.Subtitles,
                                onClick = onOpenSubtitles,
                            )
                        }
                    }
                }
            }

            // 7. Honest Upcoming Roadmap Strip (informational — labeled PRÓXIMAMENTE, zero dead buttons)
            item {
                SectionHeader(title = stringResource(R.string.roadmap_section_title))
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    RoadmapPreviewCard(
                        title = stringResource(R.string.roadmap_sfx_title),
                        description = stringResource(R.string.roadmap_sfx_desc),
                        icon = Icons.Rounded.MusicNote,
                        accent = StudioCyan,
                    )
                    RoadmapPreviewCard(
                        title = stringResource(R.string.roadmap_templates_title),
                        description = stringResource(R.string.roadmap_templates_desc),
                        icon = Icons.Rounded.AutoAwesome,
                        accent = ForgeAmber,
                    )
                    RoadmapPreviewCard(
                        title = stringResource(R.string.roadmap_cloud_title),
                        description = stringResource(R.string.roadmap_cloud_desc),
                        icon = Icons.Rounded.CloudQueue,
                        accent = StudioViolet,
                    )
                }
            }

            // 8. Community, Updates & Feedback Card (all buttons real and wired)
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.34f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = StudioViolet,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = stringResource(R.string.community_section_title),
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = Color.White,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = onOpenUpdates,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_updates_button"),
                            ) {
                                Text(stringResource(R.string.community_updates_btn), maxLines = 1)
                            }
                            OutlinedButton(
                                onClick = onOpenFeedback,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("home_feedback_button"),
                            ) {
                                Icon(Icons.Rounded.RateReview, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.community_feedback_btn), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        OutlinedButton(
                            onClick = { openOfficialTikTok(context) },
                            border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.45f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_tiktok_button"),
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, tint = StudioCyan, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(stringResource(R.string.community_tiktok_btn), color = StudioCyan)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RoadmapPreviewCard(
    title: String,
    description: String,
    icon: ImageVector,
    accent: Color,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = GraphiteSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f)),
        modifier = Modifier.width(200.dp),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlowingIconOrb(
                    icon = icon,
                    accent = accent,
                    size = 34.dp,
                    iconSize = 17.dp,
                )
                Surface(
                    shape = CircleShape,
                    color = accent.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                ) {
                    Text(
                        text = stringResource(R.string.roadmap_badge_soon),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun HeroWelcomeCard(
    onStartCreating: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(26.dp),
        color = GraphiteSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    StudioViolet.copy(alpha = 0.70f),
                    StudioCyan.copy(alpha = 0.32f),
                    ForgeAmber.copy(alpha = 0.45f),
                ),
            ),
        ),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(R.drawable.forge_studio_hero_1797624320906),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                alpha = 0.42f,
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A0D33).copy(alpha = 0.70f),
                                ObsidianBackground.copy(alpha = 0.94f),
                            ),
                        ),
                    ),
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = StudioViolet.copy(alpha = 0.22f),
                        border = BorderStroke(1.dp, StudioViolet.copy(alpha = 0.55f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(7.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFC084FC)),
                            )
                            Text(
                                text = stringResource(R.string.studio_suite_badge),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = Color(0xFFE9D5FF),
                            )
                        }
                    }

                    Surface(
                        shape = CircleShape,
                        color = ObsidianBackground.copy(alpha = 0.70f),
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = stringResource(R.string.studio_export_ready_pill),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = StudioCyan,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        )
                    }
                }

                Text(
                    text = stringResource(R.string.studio_welcome),
                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                )

                Text(
                    text = stringResource(R.string.studio_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.80f),
                )

                // Subtle silver-violet-cyan studio soundwave bar decoration
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(22.dp),
                ) {
                    val count = 32
                    val gap = 4.dp.toPx()
                    val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2.dp.toPx())
                    val brush = Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xFFE2E8F0).copy(alpha = 0.45f),
                            Color(0xFFC084FC).copy(alpha = 0.90f),
                            StudioViolet.copy(alpha = 0.85f),
                            StudioCyan.copy(alpha = 0.75f),
                        ),
                    )
                    for (i in 0 until count) {
                        val wave = (sin(i * 0.55f) * 0.5f + 0.5f) * 0.65f + (sin(i * 1.15f) * 0.5f + 0.5f) * 0.35f
                        val h = size.height * (0.20f + wave * 0.80f)
                        val x = i * (barW + gap)
                        drawRoundRect(
                            brush = brush,
                            topLeft = Offset(x, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                        )
                    }
                }

                // Prominent Metallic Neon-Purple CTA Button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    Color(0xFF9333EA),
                                    Color(0xFF7C3AED),
                                    ForgeAmber,
                                ),
                            ),
                        )
                        .clickable(onClick = onStartCreating)
                        .testTag("home_start_creating_button"),
                    contentAlignment = Alignment.Center,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(R.string.studio_start_creating),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VisualToolCard(
    title: String,
    description: String,
    badge: String,
    accent: Color,
    gradientEnd: Color,
    icon: ImageVector,
    imageRes: Int?,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    customArt: (@Composable () -> Unit)? = null,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 224.dp)
            .testTag(testTag),
        shape = RoundedCornerShape(22.dp),
        color = GraphiteSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.34f)),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.16f),
                            gradientEnd,
                        ),
                    ),
                ),
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                // Top illustrative thumbnail area
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(104.dp)
                        .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)),
                ) {
                    if (imageRes != null) {
                        Image(
                            painter = painterResource(imageRes),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            gradientEnd.copy(alpha = 0.90f),
                                        ),
                                    ),
                                ),
                        )
                    } else if (customArt != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(
                                            accent.copy(alpha = 0.30f),
                                            Color.Transparent,
                                        ),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            customArt()
                        }
                    }

                    // Corner glowing orbital icon badge
                    GlowingIconOrb(
                        icon = icon,
                        accent = accent,
                        size = 36.dp,
                        iconSize = 18.dp,
                        modifier = Modifier
                            .padding(10.dp)
                            .align(Alignment.TopStart),
                    )

                    // Top-right format tag badge
                    Surface(
                        shape = CircleShape,
                        color = ObsidianBackground.copy(alpha = 0.78f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .padding(10.dp)
                            .align(Alignment.TopEnd),
                    ) {
                        Text(
                            text = badge,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }

                // Bottom title, description & subtle chevron affordance
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 12.dp, bottom = 14.dp, top = 4.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.74f),
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.18f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportCompanionBanner(
    totalExports: Int,
    onOpenLibrary: () -> Unit,
) {
    Surface(
        onClick = onOpenLibrary,
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, StudioBlue.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_exports_banner"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            GlowingIconOrb(
                icon = Icons.Rounded.UploadFile,
                accent = StudioCyan,
                size = 48.dp,
                iconSize = 24.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = stringResource(R.string.home_exports_title),
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                    )
                    if (totalExports > 0) {
                        Surface(
                            shape = CircleShape,
                            color = StudioBlue.copy(alpha = 0.20f),
                        ) {
                            Text(
                                text = totalExports.toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = StudioCyan,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.home_exports_desc),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = stringResource(R.string.home_exports_cta),
                tint = StudioCyan,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun RecentProjectTile(
    typeLabel: String,
    title: String,
    subtitle: String,
    accent: Color,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(20.dp),
        color = GraphiteSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    accent.copy(alpha = 0.45f),
                    BorderSubtle,
                ),
            ),
        ),
        modifier = Modifier.width(184.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            accent.copy(alpha = 0.18f),
                            Color.Transparent,
                        ),
                        center = Offset(340f, 30f),
                        radius = 220f,
                    ),
                ),
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = accent.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                    ) {
                        Text(
                            text = typeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                    GlowingIconOrb(
                        icon = icon,
                        accent = accent,
                        size = 32.dp,
                        iconSize = 16.dp,
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color.White,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun SpeechBarsArtwork(accent: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 24.dp),
    ) {
        val count = 14
        val gap = 6.dp.toPx()
        val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(3.dp.toPx())
        for (i in 0 until count) {
            val factor = 0.25f + (sin(i * 0.72f) * 0.5f + 0.5f) * 0.72f
            val h = size.height * factor
            val x = i * (barW + gap)
            val y = (size.height - h) / 2f
            drawRoundRect(
                color = accent.copy(alpha = 0.45f + factor * 0.5f),
                topLeft = Offset(x, y),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@Composable
private fun StudioEqualizerArtwork(accent: Color) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 20.dp),
    ) {
        val midY = size.height / 2f
        val barCount = 18
        val gap = 5.dp.toPx()
        val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2.5.dp.toPx())
        for (i in 0 until barCount) {
            val wave = (sin(i * 0.52f + 0.6f) * 0.5f + 0.5f)
            val h = size.height * (0.18f + wave * 0.78f)
            val x = i * (barW + gap)
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(accent, accent.copy(alpha = 0.22f)),
                    startY = midY - h / 2f,
                    endY = midY + h / 2f,
                ),
                topLeft = Offset(x, midY - h / 2f),
                size = Size(barW, h),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f),
            )
        }
    }
}

@Composable
private fun AssetLayersArtwork(accent: Color) {
    Canvas(
        modifier = Modifier
            .size(width = 110.dp, height = 66.dp),
    ) {
        val r = CornerRadius(10.dp.toPx(), 10.dp.toPx())
        drawRoundRect(
            color = accent.copy(alpha = 0.22f),
            topLeft = Offset(18.dp.toPx(), 4.dp.toPx()),
            size = Size(size.width - 28.dp.toPx(), size.height - 16.dp.toPx()),
            cornerRadius = r,
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.42f),
            topLeft = Offset(10.dp.toPx(), 10.dp.toPx()),
            size = Size(size.width - 28.dp.toPx(), size.height - 16.dp.toPx()),
            cornerRadius = r,
        )
        drawRoundRect(
            color = accent.copy(alpha = 0.85f),
            topLeft = Offset(2.dp.toPx(), 16.dp.toPx()),
            size = Size(size.width - 28.dp.toPx(), size.height - 16.dp.toPx()),
            cornerRadius = r,
        )
        // Mini content lines
        drawRoundRect(
            color = ObsidianBackground.copy(alpha = 0.75f),
            topLeft = Offset(12.dp.toPx(), 28.dp.toPx()),
            size = Size(44.dp.toPx(), 6.dp.toPx()),
            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
        )
        drawRoundRect(
            color = ObsidianBackground.copy(alpha = 0.55f),
            topLeft = Offset(12.dp.toPx(), 40.dp.toPx()),
            size = Size(30.dp.toPx(), 5.dp.toPx()),
            cornerRadius = CornerRadius(2.5.dp.toPx(), 2.5.dp.toPx()),
        )
    }
}
