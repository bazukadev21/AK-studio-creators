package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.StatusSuccess
import com.example.ui.theme.StudioCyan
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletLight

/**
 * Clean modal showing real v1.0 release notes and clearly labeled upcoming roadmap items.
 */
@Composable
fun AkUpdatesDialog(
    onOpenFeedback: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("updates_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = GraphiteSurface,
            border = BorderStroke(
                width = 1.2.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        StudioViolet.copy(alpha = 0.85f),
                        StudioCyan.copy(alpha = 0.40f),
                    ),
                ),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xFF1A0D33).copy(alpha = 0.65f),
                                ObsidianBackground.copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            ) {
                Surface(
                    shape = CircleShape,
                    color = ObsidianBackground.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(10.dp),
                ) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("updates_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.action_close),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AkBrandLogo(
                        variant = AkLogoVariant.MONOGRAM,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.height(30.dp),
                    )
                    Text(
                        text = stringResource(R.string.updates_dialog_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                    )
                    Text(
                        text = stringResource(R.string.updates_dialog_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    Text(
                        text = stringResource(R.string.updates_current_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StatusSuccess,
                    )

                    listOf(
                        R.string.updates_item_voice,
                        R.string.updates_item_volume,
                        R.string.updates_item_subtitles,
                        R.string.updates_item_settings,
                    ).forEach { textRes ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = StatusSuccess,
                                modifier = Modifier.padding(top = 2.dp).size(18.dp),
                            )
                            Text(
                                text = stringResource(textRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.88f),
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }

                    HorizontalDivider(color = BorderSubtle)

                    Text(
                        text = stringResource(R.string.updates_roadmap_label),
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = StudioVioletLight,
                    )

                    listOf(
                        R.string.roadmap_sfx_title to R.string.roadmap_sfx_desc,
                        R.string.roadmap_templates_title to R.string.roadmap_templates_desc,
                        R.string.roadmap_cloud_title to R.string.roadmap_cloud_desc,
                    ).forEach { (titleRes, descRes) ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top,
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.RocketLaunch,
                                contentDescription = null,
                                tint = StudioVioletLight,
                                modifier = Modifier.padding(top = 2.dp).size(18.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(titleRes),
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White,
                                )
                                Text(
                                    text = stringResource(descRes),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Button(
                        onClick = {
                            onDismiss()
                            onOpenFeedback()
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("updates_feedback_button"),
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(8.dp))
                        Text(stringResource(R.string.community_feedback_btn))
                    }

                    OutlinedButton(
                        onClick = { openOfficialTikTok(context) },
                        border = BorderStroke(1.dp, StudioCyan.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("updates_tiktok_button"),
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
