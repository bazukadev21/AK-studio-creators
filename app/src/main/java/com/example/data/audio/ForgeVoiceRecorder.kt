package com.example.data.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import java.io.File

/**
 * Lightweight, real microphone recorder producing mono AAC .m4a files suitable
 * for direct inline multimodal transcription via Gemini in Subtitles AI.
 */
class ForgeVoiceRecorder(private val context: Context) {
    private var recorder: MediaRecorder? = null
    private var outputFile: File? = null
    private var startTimeMs: Long = 0L

    val isRecording: Boolean
        get() = recorder != null

    fun startRecording(): Result<File> = runCatching {
        stopRecordingQuietly()
        val file = File(context.cacheDir, "ak_voice_rec_${System.currentTimeMillis()}.m4a")
        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
        mediaRecorder.apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setAudioChannels(1)
            setAudioSamplingRate(44_100)
            setAudioEncodingBitRate(96_000)
            setOutputFile(file.absolutePath)
            prepare()
            start()
        }
        recorder = mediaRecorder
        outputFile = file
        startTimeMs = System.currentTimeMillis()
        file
    }.onFailure {
        stopRecordingQuietly()
    }

    fun stopRecording(): Result<Pair<File, Long>> = runCatching {
        val active = recorder ?: error("No active recording.")
        val file = outputFile ?: error("Missing output recording file.")
        val elapsedMs = (System.currentTimeMillis() - startTimeMs).coerceAtLeast(0L)
        try {
            active.stop()
        } finally {
            active.release()
            recorder = null
            outputFile = null
        }
        check(file.exists() && file.length() > 0L) { "Recorded audio file is empty." }
        file to elapsedMs
    }

    fun cancelRecording() {
        val file = outputFile
        stopRecordingQuietly()
        runCatching { file?.delete() }
    }

    private fun stopRecordingQuietly() {
        val active = recorder ?: return
        runCatching { active.stop() }
        runCatching { active.release() }
        recorder = null
        outputFile = null
    }
}
