package com.example.domain.model

import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.net.URI

@JsonClass(generateAdapter = true)
data class AppUpdateInfo(
    val versionCode: Int,
    val versionName: String,
    val mandatory: Boolean = false,
    val apkUrl: String = "",
    val changelog: String = "",
    val sha256: String = "",
    val minSupportedVersionCode: Int = 0,
)

enum class UpdateErrorReason {
    INVALID_URL,
    NETWORK,
    HTTP_ERROR,
    INVALID_MANIFEST,
    NOT_DIRECT_APK,
    HASH_MISMATCH,
    PACKAGE_MISMATCH,
    FILE_TOO_SMALL,
    DOWNLOAD_FAILED,
    CANCELLED,
}

sealed interface UpdateCheckResult {
    data object NotConfigured : UpdateCheckResult
    data object UpToDate : UpdateCheckResult
    data class Available(val info: AppUpdateInfo) : UpdateCheckResult
    data class Failed(val reason: UpdateErrorReason, val detail: String? = null) : UpdateCheckResult
}

sealed interface UpdateDownloadState {
    data object Idle : UpdateDownloadState
    data class Downloading(
        val progressPercent: Int?,
        val downloadedBytes: Long,
        val totalBytes: Long,
    ) : UpdateDownloadState

    data class ReadyToInstall(
        val apkFilePath: String,
        val versionCode: Int,
        val versionName: String,
    ) : UpdateDownloadState

    data class NeedsInstallPermission(
        val apkFilePath: String,
        val versionCode: Int,
        val versionName: String,
    ) : UpdateDownloadState

    data class Error(
        val reason: UpdateErrorReason,
        val fallbackUrl: String? = null,
        val detail: String? = null,
    ) : UpdateDownloadState
}

enum class UpdateCheckStatus {
    IDLE,
    CHECKING,
    UP_TO_DATE,
    AVAILABLE,
    NOT_CONFIGURED,
    ERROR,
}

data class AppUpdateUiState(
    val status: UpdateCheckStatus = UpdateCheckStatus.IDLE,
    val availableUpdate: AppUpdateInfo? = null,
    val downloadState: UpdateDownloadState = UpdateDownloadState.Idle,
    val showDialog: Boolean = false,
    val errorReason: UpdateErrorReason? = null,
    val errorDetail: String? = null,
    val lastManualFeedbackTick: Int = 0,
    val lastManualFeedbackError: UpdateErrorReason? = null,
)

/**
 * Pure Kotlin update rules kept Android-free for fast JVM unit testing.
 */
object AppUpdateLogic {
    const val AUTO_CHECK_INTERVAL_MS = 2L * 60L * 1_000L // 2 minutes on resume; cold launch checks immediately
    const val DISMISS_SNOOZE_MS = 24L * 60L * 60L * 1_000L // 24 hours
    const val MIN_APK_BYTES = 16L * 1024L

    fun appendCacheBuster(url: String, timestampMs: Long): String {
        val separator = if (url.contains('?')) '&' else '?'
        return "$url${separator}_t=$timestampMs"
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .addLast(KotlinJsonAdapterFactory())
            .build()
    }

    private val updateAdapter by lazy {
        moshi.adapter(AppUpdateInfo::class.java)
    }

    fun isValidHttpsUrl(rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.length < 10) return false
        return try {
            val uri = URI(trimmed)
            uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank()
        } catch (_: Exception) {
            false
        }
    }

    fun resolveEffectiveManifestUrl(userOverride: String, buildConfigUrl: String): String {
        val overrideTrimmed = userOverride.trim()
        if (overrideTrimmed.isNotEmpty()) return overrideTrimmed
        return buildConfigUrl.trim()
    }

    fun parseManifestJson(json: String): AppUpdateInfo? {
        val trimmed = json.trim()
        if (!trimmed.startsWith("{")) return null
        return try {
            val parsed = updateAdapter.fromJson(trimmed) ?: return null
            if (parsed.versionCode <= 0 || parsed.versionName.isBlank()) return null
            parsed.copy(
                versionName = parsed.versionName.trim().take(32),
                apkUrl = parsed.apkUrl.trim(),
                changelog = parsed.changelog.trim().take(2000),
                sha256 = parsed.sha256.trim().lowercase(),
            )
        } catch (_: Exception) {
            null
        }
    }

    fun isUpdateRequired(remote: AppUpdateInfo, currentVersionCode: Int): Boolean {
        return remote.mandatory || (remote.minSupportedVersionCode > 0 && currentVersionCode < remote.minSupportedVersionCode)
    }

    fun shouldRunAutoCheck(
        lastCheckAtMs: Long,
        nowMs: Long,
        effectiveManifestUrl: String,
    ): Boolean {
        if (!isValidHttpsUrl(effectiveManifestUrl)) return false
        if (lastCheckAtMs <= 0L) return true
        return (nowMs - lastCheckAtMs).coerceAtLeast(0L) >= AUTO_CHECK_INTERVAL_MS
    }

    fun shouldPromptUser(
        remote: AppUpdateInfo,
        currentVersionCode: Int,
        dismissedVersionCode: Int,
        dismissedAtMs: Long,
        nowMs: Long,
        manualCheck: Boolean,
    ): Boolean {
        if (remote.versionCode <= currentVersionCode) return false
        if (manualCheck) return true
        if (isUpdateRequired(remote, currentVersionCode)) return true
        if (dismissedVersionCode == remote.versionCode && dismissedAtMs > 0L) {
            val elapsed = (nowMs - dismissedAtMs).coerceAtLeast(0L)
            if (elapsed < DISMISS_SNOOZE_MS) return false
        }
        return true
    }

    fun isDirectApkMagic(header: ByteArray, length: Int = header.size): Boolean {
        if (length < 4 || header.size < 4) return false
        // Standard ZIP / APK local file header: PK\x03\x04
        return header[0] == 0x50.toByte() &&
            header[1] == 0x4B.toByte() &&
            header[2] == 0x03.toByte() &&
            header[3] == 0x04.toByte()
    }

    fun isValidSha256Hex(hash: String): Boolean {
        val trimmed = hash.trim()
        if (trimmed.length != 64) return false
        return trimmed.all { it in '0'..'9' || it in 'a'..'f' || it in 'A'..'F' }
    }
}
