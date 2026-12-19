package com.example.data.local

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class LocalFileStorage(private val context: Context) {

    val studioDir: File by lazy {
        File(context.filesDir, "forge_studio").apply { mkdirs() }
    }

    val audioDir: File by lazy {
        File(studioDir, "audio").apply { mkdirs() }
    }

    val exportDir: File by lazy {
        File(studioDir, "exports").apply { mkdirs() }
    }

    suspend fun saveAudioBytes(bytes: ByteArray, fileExtension: String, prefix: String = "forge"): File =
        withContext(Dispatchers.IO) {
            val safeExt = fileExtension.trimStart('.').lowercase().ifBlank { "wav" }
            val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "forge" }
            val file = File(audioDir, "${safePrefix}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$safeExt")
            file.writeBytes(bytes)
            file
        }

    suspend fun importUriToAudioDir(uri: Uri, displayName: String): File =
        withContext(Dispatchers.IO) {
            val ext = displayName.substringAfterLast('.', "").lowercase().ifBlank { "mp3" }
            val file = File(audioDir, "import_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
            context.contentResolver.openInputStream(uri)?.use { input ->
                file.outputStream().use { output ->
                    input.copyTo(output)
                }
            } ?: error("Unable to open selected audio URI.")
            file
        }

    fun newProcessedWavPath(prefix: String): String {
        val safePrefix = prefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(24).ifBlank { "proc" }
        return File(audioDir, "${safePrefix}_${System.currentTimeMillis()}.wav").absolutePath
    }

    suspend fun writeExportText(fileName: String, content: String): File =
        withContext(Dispatchers.IO) {
            val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
            val file = File(exportDir, safeName)
            file.writeText(content, Charsets.UTF_8)
            file
        }

    suspend fun copyFileToUri(sourceFile: File, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { output ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(output)
                    }
                } ?: error("Could not open export destination.")
                Unit
            }
        }

    suspend fun writeTextToUri(text: String, targetUri: Uri): Result<Unit> =
        withContext(Dispatchers.IO) {
            runCatching {
                context.contentResolver.openOutputStream(targetUri)?.use { output ->
                    output.write(text.toByteArray(Charsets.UTF_8))
                } ?: error("Could not open export destination.")
                Unit
            }
        }

    fun buildShareIntent(file: File, mimeType: String, chooserTitle: String): Intent {
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, chooserTitle).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    fun queryDisplayName(uri: Uri): String {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                } ?: uri.lastPathSegment ?: "media_file"
        } catch (_: Exception) {
            uri.lastPathSegment ?: "media_file"
        }
    }

    fun deleteFileQuietly(path: String) {
        runCatching { File(path).delete() }
    }
}
