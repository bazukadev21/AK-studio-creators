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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.GraphiteSurface
import com.example.ui.theme.ObsidianBackground
import com.example.ui.theme.StudioGold
import com.example.ui.theme.StudioViolet

/**
 * One-time feedback dialog shown after the user's first completed generation.
 * Displays the official AK logo, a top-right X close button, 1-5 star rating,
 * and a comment box. Permanently dismissed after either submit or X.
 */
@Composable
fun AkFeedbackDialog(
    onSubmit: (rating: Int, comment: String) -> Unit,
    onDismiss: () -> Unit,
) {
    var rating by remember { mutableIntStateOf(0) }
    var comment by remember { mutableStateOf("") }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            dismissOnClickOutside = false,
            dismissOnBackPress = true,
            usePlatformDefaultWidth = false,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .testTag("feedback_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = GraphiteSurface,
            border = BorderStroke(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    colors = listOf(
                        StudioViolet.copy(alpha = 0.85f),
                        Color(0xFFC084FC).copy(alpha = 0.45f),
                        StudioViolet.copy(alpha = 0.60f),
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
                                Color(0xFF1A0D33).copy(alpha = 0.72f),
                                ObsidianBackground.copy(alpha = 0.96f),
                            ),
                        ),
                    ),
            ) {
                // Top-right X close button (48.dp touch target)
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
                        modifier = Modifier.testTag("feedback_close_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = stringResource(R.string.feedback_close_cd),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 20.dp, end = 20.dp, top = 28.dp, bottom = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Official AK logo (unmodified proportions)
                    AkBrandLogo(
                        variant = AkLogoVariant.FULL_WORDMARK,
                        contentDescription = stringResource(R.string.app_name),
                        modifier = Modifier.height(50.dp),
                    )

                    Spacer(Modifier.height(2.dp))

                    Text(
                        text = stringResource(R.string.feedback_title),
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        textAlign = TextAlign.Center,
                    )

                    Text(
                        text = stringResource(R.string.feedback_subtitle),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )

                    // 1-5 Star Rating Row (48.dp touch target per star)
                    Row(
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        for (star in 1..5) {
                            val selected = star <= rating
                            IconButton(
                                onClick = { rating = star },
                                modifier = Modifier.testTag("feedback_star_$star"),
                            ) {
                                Icon(
                                    imageVector = if (selected) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                    contentDescription = stringResource(R.string.feedback_star_cd, star),
                                    tint = if (selected) StudioGold else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(34.dp),
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = comment,
                        onValueChange = { if (it.length <= 1000) comment = it },
                        placeholder = { Text(stringResource(R.string.feedback_comment_hint)) },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("feedback_comment_input"),
                    )

                    Button(
                        onClick = { onSubmit(rating, comment) },
                        enabled = rating > 0 || comment.isNotBlank(),
                        colors = ButtonDefaults.buttonColors(containerColor = StudioViolet),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("feedback_submit_button"),
                    ) {
                        Text(
                            text = stringResource(R.string.feedback_submit),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        }
    }
}
