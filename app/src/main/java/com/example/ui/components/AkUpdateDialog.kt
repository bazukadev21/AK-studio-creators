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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.OpenInBrowser
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.AppUpdateLogic
import com.example.domain.model.UpdateDownloadState
import com.example.domain.model.UpdateErrorReason
import com.example.ui.theme.StudioViolet
import com.example.ui.theme.StudioVioletLight
import java.util.Locale

private val UpdateBgTop = Color(0xFF15151A)
private val UpdateBgBottom = Color(0xFF0A0A0D)
private val UpdatePanel = Color(0xFF141418)
private val UpdateBorder = Color(0xFF2B2B33)
private val UpdateTextPrimary = Color(0xFFF5F5F7)
private val UpdateTextSecondary = Color(0xFF9A9AA3)
private val UpdateSuccess = Color(0xFF30D158)
private val UpdateSuccessBg = Color(0xFF102A18)
private val UpdateAmber = Color(0xFFFFD60A)
private val UpdateAmberBg = Color(0xFF2D2508)
private val UpdateError = Color(0xFFFF453A)
private val UpdateErrorBg = Color(0xFF2E1211)
private val UpdateBlue = Color(0xFF0A84FF)

@Composable
fun AkUpdateDialog(
    updateInfo: AppUpdateInfo,
    downloadState: UpdateDownloadState,
    onDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallNow: () -> Unit,
    onRequestPermission: () -> Unit,
    onOpenInBrowser: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val isRequired = AppUpdateLogic.isUpdateRequired(updateInfo, BuildConfig.VERSION_CODE)
    val isDownloading = downloadState is UpdateDownloadState.Downloading
    val canDismiss = !isRequired && !isDownloading

    Dialog(
        onDismissRequest = { if (canDismiss) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss,
        ),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .testTag("app_update_dialog"),
            shape = RoundedCornerShape(26.dp),
            color = UpdateBgBottom,
            border = BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (isRequired) UpdateAmber.copy(alpha = 0.55f) else StudioViolet.copy(alpha = 0.6f),
                        UpdateBorder,
                    ),
                ),
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(UpdateBgTop, UpdateBgBottom),
                        ),
                    ),
            ) {
                if (canDismiss) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF1E1E24),
                        border = BorderStroke(1.dp, UpdateBorder),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp),
                    ) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("app_update_close_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = stringResource(R.string.action_close),
                                tint = UpdateTextPrimary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 22.dp, end = 22.dp, top = 24.dp, bottom = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isRequired) UpdateAmberBg else Color(0xFF1F1633),
                            border = BorderStroke(
                                1.dp,
                                if (isRequired) UpdateAmber.copy(alpha = 0.45f) else StudioViolet.copy(alpha = 0.45f),
                            ),
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Rounded.SystemUpdate,
                                    contentDescription = null,
                                    tint = if (isRequired) UpdateAmber else StudioVioletLight,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                        }
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = if (canDismiss) 36.dp else 0.dp),
                        ) {
                            AkBrandLogo(
                                variant = AkLogoVariant.MONOGRAM,
                                contentDescription = stringResource(R.string.app_name),
                                modifier = Modifier.height(18.dp),
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(
                                    if (isRequired) R.string.update_dialog_title_required
                                    else R.string.update_dialog_title_optional,
                                ),
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = UpdateTextPrimary,
                            )
                        }
                    }

                    // Version transition & badge row
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = UpdatePanel,
                            border = BorderStroke(1.dp, UpdateBorder),
                        ) {
                            Text(
                                text = "v${BuildConfig.VERSION_NAME}  →  v${updateInfo.versionName}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = UpdateTextPrimary,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            )
                        }
                        StatusPill(
                            label = stringResource(
                                if (isRequired) R.string.update_badge_required else R.string.update_badge_optional,
                            ),
                            dotColor = if (isRequired) UpdateAmber else StudioVioletLight,
                            containerColor = if (isRequired) UpdateAmberBg else Color(0xFF1F1633),
                        )
                    }

                    // Changelog notes
                    if (updateInfo.changelog.isNotBlank()) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = UpdatePanel,
                            border = BorderStroke(1.dp, UpdateBorder),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 160.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.update_dialog_whats_new),
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = UpdateTextSecondary,
                                )
                                Text(
                                    text = updateInfo.changelog,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UpdateTextPrimary.copy(alpha = 0.92f),
                                )
                            }
                        }
                    }

                    // Data preservation reassurance
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = UpdateSuccess,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.update_dialog_keeps_data),
                            style = MaterialTheme.typography.bodySmall,
                            color = UpdateTextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }

                    // Dynamic state content
                    when (downloadState) {
                        is UpdateDownloadState.Idle -> Unit

                        is UpdateDownloadState.Downloading -> {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = stringResource(R.string.update_downloading),
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                        color = UpdateTextPrimary,
                                    )
                                    Text(
                                        text = formatDownloadProgress(downloadState),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = StudioVioletLight,
                                    )
                                }
                                if (downloadState.progressPercent != null) {
                                    LinearProgressIndicator(
                                        progress = { (downloadState.progressPercent.coerceIn(0, 100)) / 100f },
                                        color = StudioVioletLight,
                                        trackColor = Color(0xFF23232C),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                    )
                                } else {
                                    LinearProgressIndicator(
                                        color = StudioVioletLight,
                                        trackColor = Color(0xFF23232C),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(7.dp)
                                            .clip(RoundedCornerShape(6.dp)),
                                    )
                                }
                            }
                        }

                        is UpdateDownloadState.ReadyToInstall -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = UpdateSuccessBg,
                                border = BorderStroke(1.dp, UpdateSuccess.copy(alpha = 0.4f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = UpdateSuccess,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stringResource(R.string.update_ready_to_install, downloadState.versionName),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = UpdateTextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        is UpdateDownloadState.NeedsInstallPermission -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = UpdateAmberBg,
                                border = BorderStroke(1.dp, UpdateAmber.copy(alpha = 0.4f)),
                            ) {
                                Text(
                                    text = stringResource(R.string.update_permission_required),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = UpdateTextPrimary,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        is UpdateDownloadState.Error -> {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = UpdateErrorBg,
                                border = BorderStroke(1.dp, UpdateError.copy(alpha = 0.45f)),
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.Top,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.ErrorOutline,
                                        contentDescription = null,
                                        tint = UpdateError,
                                        modifier = Modifier
                                            .padding(top = 1.dp)
                                            .size(18.dp),
                                    )
                                    Text(
                                        text = stringResource(updateErrorMessageRes(downloadState.reason)),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = UpdateTextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }
                    }

                    // Action buttons
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        when (downloadState) {
                            is UpdateDownloadState.Idle -> {
                                Button(
                                    onClick = onDownload,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UpdateTextPrimary,
                                        contentColor = Color.Black,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("app_update_download_button"),
                                ) {
                                    Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.update_action_now),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                if (canDismiss) {
                                    TextButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("app_update_later_button"),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.update_action_later),
                                            color = UpdateTextSecondary,
                                        )
                                    }
                                }
                            }

                            is UpdateDownloadState.Downloading -> {
                                OutlinedButton(
                                    onClick = onCancelDownload,
                                    border = BorderStroke(1.dp, UpdateBorder),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("app_update_cancel_button"),
                                ) {
                                    Text(
                                        text = stringResource(R.string.audio_cancel),
                                        color = UpdateTextPrimary,
                                    )
                                }
                            }

                            is UpdateDownloadState.ReadyToInstall -> {
                                Button(
                                    onClick = onInstallNow,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UpdateSuccess,
                                        contentColor = Color.Black,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("app_update_install_button"),
                                ) {
                                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.update_action_install),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                                if (canDismiss) {
                                    TextButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.update_action_later),
                                            color = UpdateTextSecondary,
                                        )
                                    }
                                }
                            }

                            is UpdateDownloadState.NeedsInstallPermission -> {
                                Button(
                                    onClick = onRequestPermission,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = UpdateAmber,
                                        contentColor = Color.Black,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("app_update_permission_button"),
                                ) {
                                    Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        text = stringResource(R.string.update_action_allow_install),
                                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    )
                                }
                            }

                            is UpdateDownloadState.Error -> {
                                if (downloadState.reason != UpdateErrorReason.NOT_DIRECT_APK) {
                                    Button(
                                        onClick = onDownload,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = UpdateTextPrimary,
                                            contentColor = Color.Black,
                                        ),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(50.dp)
                                            .testTag("app_update_retry_button"),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.update_action_retry),
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                }
                                val fallbackUrl = downloadState.fallbackUrl
                                if (!fallbackUrl.isNullOrBlank()) {
                                    OutlinedButton(
                                        onClick = { onOpenInBrowser(fallbackUrl) },
                                        border = BorderStroke(1.dp, UpdateBlue.copy(alpha = 0.6f)),
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp)
                                            .testTag("app_update_browser_button"),
                                    ) {
                                        Icon(
                                            Icons.Rounded.OpenInBrowser,
                                            contentDescription = null,
                                            tint = UpdateBlue,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Spacer(Modifier.size(8.dp))
                                        Text(
                                            text = stringResource(R.string.update_action_open_browser),
                                            color = UpdateBlue,
                                        )
                                    }
                                }
                                if (canDismiss) {
                                    TextButton(
                                        onClick = onDismiss,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text(
                                            text = stringResource(R.string.update_action_later),
                                            color = UpdateTextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatDownloadProgress(state: UpdateDownloadState.Downloading): String {
    val downloadedMb = state.downloadedBytes / (1024.0 * 1024.0)
    return if (state.progressPercent != null && state.totalBytes > 0L) {
        val totalMb = state.totalBytes / (1024.0 * 1024.0)
        String.format(Locale.US, "%d%% · %.1f / %.1f MB", state.progressPercent, downloadedMb, totalMb)
    } else {
        String.format(Locale.US, "%.1f MB", downloadedMb)
    }
}

fun updateErrorMessageRes(reason: UpdateErrorReason): Int = when (reason) {
    UpdateErrorReason.INVALID_URL -> R.string.update_err_invalid_url
    UpdateErrorReason.NETWORK -> R.string.update_err_network
    UpdateErrorReason.HTTP_ERROR -> R.string.update_err_server
    UpdateErrorReason.INVALID_MANIFEST -> R.string.update_err_manifest
    UpdateErrorReason.NOT_DIRECT_APK -> R.string.update_err_not_direct_apk
    UpdateErrorReason.HASH_MISMATCH -> R.string.update_err_integrity
    UpdateErrorReason.PACKAGE_MISMATCH -> R.string.update_err_package
    UpdateErrorReason.FILE_TOO_SMALL -> R.string.update_err_corrupt
    UpdateErrorReason.DOWNLOAD_FAILED -> R.string.update_err_download
    UpdateErrorReason.CANCELLED -> R.string.update_err_cancelled
}
