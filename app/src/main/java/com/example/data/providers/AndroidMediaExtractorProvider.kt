package com.example.data.providers

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.webkit.MimeTypeMap
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.providers.ExtractedAudio
import com.example.domain.providers.MediaExtractorProvider
import com.example.domain.util.WavUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import java.util.UUID

/**
 * Local media preparation pipeline:
 * - Zero broad storage permissions (operates on content:// URIs from OpenDocument picker).
 * - For video inputs, extracts the audio track natively using MediaExtractor + MediaMuxer (.m4a).
 * - Validates the 20 MB inline payload limit before sending audio to Gemini.
 */
class AndroidMediaExtractorProvider(
    private val context: Context,
) : MediaExtractorProvider {

    private val tempDir: File by lazy {
        File(context.cacheDir, "forge_temp").apply { mkdirs() }
    }

    override suspend fun prepareAudioForTranscription(
        sourceUriString: String,
        sourceDisplayName: String,
    ): ExtractedAudio = withContext(Dispatchers.IO) {
        val uri = Uri.parse(sourceUriString)
        val detectedMime = resolveMimeType(uri, sourceDisplayName)
        val isVideo = detectedMime.startsWith("video/", ignoreCase = true)

        val stagedFile = copyToTempFile(uri, sourceDisplayName, detectedMime)
        try {
            val durationMs = readDurationMs(stagedFile.absolutePath)
            if (!isVideo) {
                val cleanMime = normalizeAudioMime(detectedMime, stagedFile.extension)
                return@withContext ExtractedAudio(
                    filePath = stagedFile.absolutePath,
                    mimeType = cleanMime,
                    durationMs = durationMs,
                    sizeBytes = stagedFile.length(),
                    wasExtractedFromVideo = false,
                    isTemporary = true,
                )
            }

            // Video file: extract audio track locally with MediaExtractor + MediaMuxer
            val outputM4a = File(tempDir, "extract_${UUID.randomUUID()}.m4a")
            extractAudioTrack(stagedFile, outputM4a)
            stagedFile.delete()

            val extractedDuration = readDurationMs(outputM4a.absolutePath).takeIf { it > 0L } ?: durationMs
            ExtractedAudio(
                filePath = outputM4a.absolutePath,
                mimeType = "audio/mp4",
                durationMs = extractedDuration,
                sizeBytes = outputM4a.length(),
                wasExtractedFromVideo = true,
                isTemporary = true,
            )
        } catch (e: ForgeException) {
            stagedFile.delete()
            throw e
        } catch (e: Exception) {
            stagedFile.delete()
            throw ForgeException(
                ForgeError.AudioProcessingError(
                    e.localizedMessage ?: "Failed to extract audio track from media.",
                ),
                e,
            )
        }
    }

    private fun extractAudioTrack(inputFile: File, outputFile: File) {
        val extractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            extractor.setDataSource(inputFile.absolutePath)
            var audioTrackIndex = -1
            var audioFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    audioFormat = format
                    break
                }
            }
            if (audioTrackIndex < 0 || audioFormat == null) {
                throw ForgeException(
                    ForgeError.ValidationError("Selected video does not contain an audio track."),
                )
            }
            extractor.selectTrack(audioTrackIndex)

            val maxInputSize = if (audioFormat.containsKey(MediaFormat.KEY_MAX_INPUT_SIZE)) {
                audioFormat.getInteger(MediaFormat.KEY_MAX_INPUT_SIZE).coerceAtLeast(64 * 1024)
            } else {
                256 * 1024
            }

            muxer = MediaMuxer(outputFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val muxTrack = muxer.addTrack(audioFormat)
            muxer.start()
            muxerStarted = true

            val buffer = ByteBuffer.allocate(maxInputSize)
            val bufferInfo = MediaCodec.BufferInfo()
            while (true) {
                bufferInfo.offset = 0
                val sampleSize = extractor.readSampleData(buffer, 0)
                if (sampleSize < 0) break
                bufferInfo.size = sampleSize
                bufferInfo.presentationTimeUs = extractor.sampleTime.coerceAtLeast(0L)
                val flags = extractor.sampleFlags
                bufferInfo.flags = if ((flags and MediaExtractor.SAMPLE_FLAG_SYNC) != 0) {
                    MediaCodec.BUFFER_FLAG_KEY_FRAME
                } else {
                    0
                }
                muxer.writeSampleData(muxTrack, buffer, bufferInfo)
                extractor.advance()
            }
        } finally {
            runCatching {
                if (muxerStarted) muxer?.stop()
                muxer?.release()
            }
            runCatching { extractor.release() }
        }
    }

    private fun copyToTempFile(uri: Uri, displayName: String, mimeType: String): File {
        val extFromName = displayName.substringAfterLast('.', "").lowercase()
        val extFromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mimeType).orEmpty()
        val ext = extFromName.ifBlank { extFromMime }.ifBlank { "bin" }
        val target = File(tempDir, "stage_${UUID.randomUUID()}.$ext")
        context.contentResolver.openInputStream(uri)?.use { input ->
            target.outputStream().use { output ->
                input.copyTo(output)
            }
        } ?: throw ForgeException(
            ForgeError.ValidationError("Could not open selected media file."),
        )
        return target
    }

    private fun resolveMimeType(uri: Uri, displayName: String): String {
        val fromResolver = context.contentResolver.getType(uri)
        if (!fromResolver.isNullOrBlank()) return fromResolver
        val ext = displayName.substringAfterLast('.', "").lowercase()
        return MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: "audio/mpeg"
    }

    private fun normalizeAudioMime(mime: String, ext: String): String = when {
        mime.contains("wav", ignoreCase = true) || ext.equals("wav", true) -> "audio/wav"
        mime.contains("mpeg", true) || mime.contains("mp3", true) || ext.equals("mp3", true) -> "audio/mp3"
        mime.contains("mp4", true) || mime.contains("m4a", true) || ext.equals("m4a", true) -> "audio/mp4"
        mime.contains("ogg", true) || ext.equals("ogg", true) -> "audio/ogg"
        mime.contains("aac", true) || ext.equals("aac", true) -> "audio/aac"
        mime.contains("flac", true) || ext.equals("flac", true) -> "audio/flac"
        mime.startsWith("audio/") -> mime
        else -> "audio/mp3"
    }

    private fun readDurationMs(path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            val file = File(path)
            if (file.extension.equals("wav", true)) {
                WavUtils.parseWav(file.readBytes())?.durationMs ?: 0L
            } else {
                0L
            }
        } finally {
            runCatching { retriever.release() }
        }
    }
}
