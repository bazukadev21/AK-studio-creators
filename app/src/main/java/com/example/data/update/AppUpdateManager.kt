package com.example.data.update

import android.content.Context
import android.content.Intent
import android.content.pm.PackageInfo
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.net.toUri
import com.example.domain.model.AppUpdateInfo
import com.example.domain.model.AppUpdateLogic
import com.example.domain.model.UpdateCheckResult
import com.example.domain.model.UpdateDownloadState
import com.example.domain.model.UpdateErrorReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.TimeUnit
import kotlin.coroutines.coroutineContext

/**
 * Handles remote update.json checks, direct HTTPS APK downloads with real byte progress,
 * integrity validation, unknown-sources permission handoff, and safe FileProvider installation.
 */
class AppUpdateManager(
    context: Context,
) {
    private val appContext = context.applicationContext
    private val updatesDir = File(appContext.cacheDir, "ak_updates")

    private val manifestClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val downloadClient = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    @Volatile
    private var activeDownloadCall: Call? = null

    fun cleanupStaleApks(currentVersionCode: Int) {
        if (!updatesDir.exists()) return
        updatesDir.listFiles()?.forEach { file ->
            when {
                file.name.endsWith(".part") -> file.delete()
                file.name.startsWith(APK_PREFIX) && file.name.endsWith(".apk") -> {
                    val code = file.name
                        .removePrefix(APK_PREFIX)
                        .removeSuffix(".apk")
                        .toIntOrNull()
                    if (code == null || code <= currentVersionCode) {
                        file.delete()
                    }
                }
            }
        }
    }

    fun findCachedApkForVersion(versionCode: Int): File? {
        val candidate = File(updatesDir, "${APK_PREFIX}${versionCode}.apk")
        return if (candidate.exists() && candidate.length() >= AppUpdateLogic.MIN_APK_BYTES) {
            candidate
        } else {
            null
        }
    }

    suspend fun checkForUpdate(
        manifestUrl: String,
        currentVersionCode: Int,
    ): UpdateCheckResult = withContext(Dispatchers.IO) {
        val trimmed = manifestUrl.trim()
        if (trimmed.isEmpty()) return@withContext UpdateCheckResult.NotConfigured
        if (!AppUpdateLogic.isValidHttpsUrl(trimmed)) {
            return@withContext UpdateCheckResult.Failed(UpdateErrorReason.INVALID_URL)
        }

        val freshUrl = AppUpdateLogic.appendCacheBuster(trimmed, System.currentTimeMillis())
        val request = Request.Builder()
            .url(freshUrl)
            .header("Accept", "application/json")
            .header("Cache-Control", "no-cache, no-store")
            .header("Pragma", "no-cache")
            .build()

        try {
            manifestClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateCheckResult.Failed(
                        reason = UpdateErrorReason.HTTP_ERROR,
                        detail = "HTTP ${response.code}",
                    )
                }
                val body = response.body
                    ?: return@withContext UpdateCheckResult.Failed(UpdateErrorReason.INVALID_MANIFEST)
                if (body.contentLength() > MAX_MANIFEST_BYTES) {
                    return@withContext UpdateCheckResult.Failed(UpdateErrorReason.INVALID_MANIFEST)
                }
                val rawJson = body.string()
                if (rawJson.length > MAX_MANIFEST_BYTES) {
                    return@withContext UpdateCheckResult.Failed(UpdateErrorReason.INVALID_MANIFEST)
                }
                val info = AppUpdateLogic.parseManifestJson(rawJson)
                    ?: return@withContext UpdateCheckResult.Failed(UpdateErrorReason.INVALID_MANIFEST)

                if (!AppUpdateLogic.isValidHttpsUrl(info.apkUrl)) {
                    return@withContext UpdateCheckResult.Failed(UpdateErrorReason.INVALID_URL)
                }

                if (info.versionCode > currentVersionCode) {
                    UpdateCheckResult.Available(info)
                } else {
                    UpdateCheckResult.UpToDate
                }
            }
        } catch (_: IOException) {
            UpdateCheckResult.Failed(UpdateErrorReason.NETWORK)
        } catch (_: Exception) {
            UpdateCheckResult.Failed(UpdateErrorReason.INVALID_MANIFEST)
        }
    }

    suspend fun downloadApk(
        info: AppUpdateInfo,
        onProgress: (UpdateDownloadState.Downloading) -> Unit,
    ): UpdateDownloadState = withContext(Dispatchers.IO) {
        if (!AppUpdateLogic.isValidHttpsUrl(info.apkUrl)) {
            return@withContext UpdateDownloadState.Error(
                reason = UpdateErrorReason.INVALID_URL,
                fallbackUrl = null,
            )
        }

        if (!updatesDir.exists()) updatesDir.mkdirs()

        // Reuse already downloaded verified APK if present
        val targetFile = File(updatesDir, "${APK_PREFIX}${info.versionCode}.apk")
        if (targetFile.exists() && isValidDownloadedApk(targetFile, info) == null) {
            return@withContext resolveInstallState(targetFile, info)
        }

        val partFile = File(updatesDir, "${APK_PREFIX}${info.versionCode}.apk.part")
        if (partFile.exists()) partFile.delete()

        val request = Request.Builder()
            .url(info.apkUrl)
            .header("Accept", "application/vnd.android.package-archive, application/octet-stream, */*")
            .build()

        val call = downloadClient.newCall(request)
        activeDownloadCall = call

        try {
            call.execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext UpdateDownloadState.Error(
                        reason = UpdateErrorReason.HTTP_ERROR,
                        fallbackUrl = info.apkUrl,
                        detail = "HTTP ${response.code}",
                    )
                }

                val contentType = response.header("Content-Type").orEmpty().lowercase()
                if (contentType.contains("text/html")) {
                    return@withContext UpdateDownloadState.Error(
                        reason = UpdateErrorReason.NOT_DIRECT_APK,
                        fallbackUrl = info.apkUrl,
                    )
                }

                val body = response.body
                    ?: return@withContext UpdateDownloadState.Error(
                        reason = UpdateErrorReason.DOWNLOAD_FAILED,
                        fallbackUrl = info.apkUrl,
                    )

                val totalBytes = body.contentLength()
                var downloadedBytes = 0L
                var lastEmitAt = 0L
                val buffer = ByteArray(16 * 1024)
                val digest = MessageDigest.getInstance("SHA-256")
                val headerBytes = ByteArray(4)
                var headerRead = 0

                body.byteStream().use { input ->
                    FileOutputStream(partFile).use { output ->
                        while (true) {
                            coroutineContext.ensureActive()
                            val read = input.read(buffer)
                            if (read == -1) break

                            if (headerRead < 4) {
                                val toCopy = minOf(read, 4 - headerRead)
                                System.arraycopy(buffer, 0, headerBytes, headerRead, toCopy)
                                headerRead += toCopy
                            }

                            output.write(buffer, 0, read)
                            digest.update(buffer, 0, read)
                            downloadedBytes += read

                            val now = System.currentTimeMillis()
                            if (now - lastEmitAt >= 120L || (totalBytes > 0L && downloadedBytes >= totalBytes)) {
                                lastEmitAt = now
                                val percent = if (totalBytes > 0L) {
                                    ((downloadedBytes * 100L) / totalBytes).toInt().coerceIn(0, 100)
                                } else {
                                    null
                                }
                                onProgress(
                                    UpdateDownloadState.Downloading(
                                        progressPercent = percent,
                                        downloadedBytes = downloadedBytes,
                                        totalBytes = totalBytes,
                                    ),
                                )
                            }
                        }
                        output.flush()
                    }
                }

                if (!AppUpdateLogic.isDirectApkMagic(headerBytes, headerRead)) {
                    partFile.delete()
                    return@withContext UpdateDownloadState.Error(
                        reason = UpdateErrorReason.NOT_DIRECT_APK,
                        fallbackUrl = info.apkUrl,
                    )
                }

                if (downloadedBytes < AppUpdateLogic.MIN_APK_BYTES) {
                    partFile.delete()
                    return@withContext UpdateDownloadState.Error(
                        reason = UpdateErrorReason.FILE_TOO_SMALL,
                        fallbackUrl = info.apkUrl,
                    )
                }

                if (info.sha256.isNotBlank() && AppUpdateLogic.isValidSha256Hex(info.sha256)) {
                    val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
                    if (!actualHash.equals(info.sha256, ignoreCase = true)) {
                        partFile.delete()
                        return@withContext UpdateDownloadState.Error(
                            reason = UpdateErrorReason.HASH_MISMATCH,
                            fallbackUrl = info.apkUrl,
                        )
                    }
                }

                val packageError = verifyArchiveMatchesApp(partFile)
                if (packageError != null) {
                    partFile.delete()
                    return@withContext UpdateDownloadState.Error(
                        reason = packageError,
                        fallbackUrl = info.apkUrl,
                    )
                }

                if (targetFile.exists()) targetFile.delete()
                if (!partFile.renameTo(targetFile)) {
                    partFile.copyTo(targetFile, overwrite = true)
                    partFile.delete()
                }

                resolveInstallState(targetFile, info)
            }
        } catch (e: kotlinx.coroutines.CancellationException) {
            partFile.delete()
            throw e
        } catch (_: IOException) {
            partFile.delete()
            if (call.isCanceled()) {
                UpdateDownloadState.Idle
            } else {
                UpdateDownloadState.Error(
                    reason = UpdateErrorReason.NETWORK,
                    fallbackUrl = info.apkUrl,
                )
            }
        } catch (_: Exception) {
            partFile.delete()
            UpdateDownloadState.Error(
                reason = UpdateErrorReason.DOWNLOAD_FAILED,
                fallbackUrl = info.apkUrl,
            )
        } finally {
            activeDownloadCall = null
        }
    }

    fun cancelDownload() {
        activeDownloadCall?.cancel()
        activeDownloadCall = null
    }

    fun canInstallPackages(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            appContext.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun resolveInstallState(file: File, info: AppUpdateInfo): UpdateDownloadState {
        return if (canInstallPackages()) {
            UpdateDownloadState.ReadyToInstall(
                apkFilePath = file.absolutePath,
                versionCode = info.versionCode,
                versionName = info.versionName,
            )
        } else {
            UpdateDownloadState.NeedsInstallPermission(
                apkFilePath = file.absolutePath,
                versionCode = info.versionCode,
                versionName = info.versionName,
            )
        }
    }

    fun openInstallPermissionSettings(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return true
        return runCatching {
            val intent = Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse("package:${context.packageName}"),
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun launchApkInstaller(context: Context, apkFilePath: String): Boolean {
        val file = File(apkFilePath)
        if (!file.exists() || !file.canonicalPath.startsWith(updatesDir.canonicalPath)) {
            return false
        }
        return runCatching {
            val uri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file,
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, APK_MIME_TYPE)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun openDownloadInBrowser(context: Context, rawUrl: String): Boolean {
        if (!AppUpdateLogic.isValidHttpsUrl(rawUrl)) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_VIEW, rawUrl.trim().toUri()).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    private fun isValidDownloadedApk(file: File, info: AppUpdateInfo): UpdateErrorReason? {
        if (file.length() < AppUpdateLogic.MIN_APK_BYTES) return UpdateErrorReason.FILE_TOO_SMALL
        val header = ByteArray(4)
        val read = runCatching {
            file.inputStream().use { it.read(header) }
        }.getOrDefault(0)
        if (!AppUpdateLogic.isDirectApkMagic(header, read)) return UpdateErrorReason.NOT_DIRECT_APK
        if (info.sha256.isNotBlank() && AppUpdateLogic.isValidSha256Hex(info.sha256)) {
            val digest = MessageDigest.getInstance("SHA-256")
            file.inputStream().use { input ->
                val buf = ByteArray(16 * 1024)
                while (true) {
                    val n = input.read(buf)
                    if (n == -1) break
                    digest.update(buf, 0, n)
                }
            }
            val actualHash = digest.digest().joinToString("") { "%02x".format(it) }
            if (!actualHash.equals(info.sha256, ignoreCase = true)) return UpdateErrorReason.HASH_MISMATCH
        }
        return verifyArchiveMatchesApp(file)
    }

    @Suppress("DEPRECATION")
    private fun verifyArchiveMatchesApp(file: File): UpdateErrorReason? {
        val archiveInfo: PackageInfo = appContext.packageManager
            .getPackageArchiveInfo(file.absolutePath, 0)
            ?: return null
        return if (archiveInfo.packageName != appContext.packageName) {
            UpdateErrorReason.PACKAGE_MISMATCH
        } else {
            null
        }
    }

    private companion object {
        const val APK_PREFIX = "ak-studio-update-"
        const val APK_MIME_TYPE = "application/vnd.android.package-archive"
        const val MAX_MANIFEST_BYTES = 64 * 1024
    }
}
