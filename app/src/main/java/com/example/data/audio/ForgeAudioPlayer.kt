package com.example.data.audio

import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.LoudnessEnhancer
import android.os.Build
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt

private const val TAG = "ForgeAudioPlayer"

data class AudioPlaybackState(
    val activeAssetId: String? = null,
    val activeFilePath: String? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val volume: Float = 1.0f, // 0.0f (mute) .. 1.0f (100%) .. 1.5f (+9 dB studio boost)
    val errorMessage: String? = null,
)

class ForgeAudioPlayer {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var mediaPlayer: MediaPlayer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private var progressJob: Job? = null

    private val _state = MutableStateFlow(AudioPlaybackState())
    val state: StateFlow<AudioPlaybackState> = _state.asStateFlow()

    fun togglePlayback(assetId: String, filePath: String, speed: Float = _state.value.playbackSpeed) {
        val current = _state.value
        if (current.activeAssetId == assetId && current.activeFilePath == filePath && mediaPlayer != null) {
            if (current.isPlaying) {
                pause()
            } else {
                resume(speed)
            }
            return
        }
        playFile(assetId, filePath, speed)
    }

    fun playFile(
        assetId: String,
        filePath: String,
        speed: Float = _state.value.playbackSpeed,
        volume: Float = _state.value.volume,
    ) {
        val file = File(filePath)
        if (!file.exists()) {
            _state.update { it.copy(errorMessage = "Audio file not found on device.", isPlaying = false) }
            return
        }
        val clampedVolume = volume.coerceIn(0f, 1.5f)
        releasePlayerOnly()
        try {
            val player = MediaPlayer().apply {
                // CONTENT_TYPE_MUSIC provides full-headroom loudness across Android devices
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                setDataSource(file.absolutePath)
                setOnCompletionListener {
                    progressJob?.cancel()
                    _state.update { st ->
                        st.copy(isPlaying = false, positionMs = st.durationMs)
                    }
                }
                setOnErrorListener { _, what, extra ->
                    Log.e(TAG, "MediaPlayer error what=$what extra=$extra")
                    progressJob?.cancel()
                    _state.update {
                        it.copy(isPlaying = false, errorMessage = "Playback failed (code $what).")
                    }
                    true
                }
                prepare()
                applySpeed(this, speed)
                attachLoudnessEnhancer(this)
                applyVolume(this, clampedVolume)
                start()
            }
            mediaPlayer = player
            _state.value = AudioPlaybackState(
                activeAssetId = assetId,
                activeFilePath = filePath,
                isPlaying = true,
                positionMs = 0L,
                durationMs = player.duration.toLong().coerceAtLeast(0L),
                playbackSpeed = speed,
                volume = clampedVolume,
                errorMessage = null,
            )
            startProgressTicker()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start playback", e)
            releasePlayerOnly()
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = e.localizedMessage ?: "Unable to play audio file.",
                )
            }
        }
    }

    fun pause() {
        runCatching { mediaPlayer?.pause() }
        progressJob?.cancel()
        _state.update {
            it.copy(
                isPlaying = false,
                positionMs = mediaPlayer?.currentPosition?.toLong() ?: it.positionMs,
            )
        }
    }

    private fun resume(speed: Float) {
        val player = mediaPlayer ?: return
        runCatching {
            if (player.currentPosition >= player.duration - 100) {
                player.seekTo(0)
            }
            applySpeed(player, speed)
            applyVolume(player, _state.value.volume)
            player.start()
            _state.update { it.copy(isPlaying = true, playbackSpeed = speed, errorMessage = null) }
            startProgressTicker()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = mediaPlayer ?: return
        val target = positionMs.coerceIn(0L, player.duration.toLong().coerceAtLeast(0L))
        runCatching { player.seekTo(target.toInt()) }
        _state.update { it.copy(positionMs = target) }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        val player = mediaPlayer ?: return
        if (player.isPlaying) {
            applySpeed(player, clamped)
        }
    }

    fun setVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1.5f)
        _state.update { it.copy(volume = clamped) }
        val player = mediaPlayer ?: return
        applyVolume(player, clamped)
    }

    fun stopIfPlaying(assetId: String) {
        if (_state.value.activeAssetId == assetId) {
            stop()
        }
    }

    fun stop() {
        releasePlayerOnly()
        _state.value = AudioPlaybackState(
            playbackSpeed = _state.value.playbackSpeed,
            volume = _state.value.volume,
        )
    }

    private fun applySpeed(player: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                player.playbackParams = PlaybackParams().setSpeed(speed.coerceIn(0.5f, 2.0f))
            }
        }
    }

    private fun attachLoudnessEnhancer(player: MediaPlayer) {
        runCatching {
            loudnessEnhancer?.release()
            loudnessEnhancer = LoudnessEnhancer(player.audioSessionId).apply {
                enabled = true
            }
        }.onFailure { err ->
            Log.w(TAG, "LoudnessEnhancer unavailable on this device: ${err.message}")
            loudnessEnhancer = null
        }
    }

    private fun applyVolume(player: MediaPlayer, volume: Float) {
        val playerGain = volume.coerceIn(0f, 1.0f)
        runCatching {
            player.setVolume(playerGain, playerGain)
        }
        // Above 100%, engage LoudnessEnhancer up to +900 mB (+9 dB) for crisp extra headroom
        val boostFraction = (volume - 1.0f).coerceIn(0f, 0.5f) / 0.5f
        val targetGainMb = (boostFraction * 900f).roundToInt()
        loudnessEnhancer?.let { enhancer ->
            runCatching {
                enhancer.setTargetGain(targetGainMb)
                enhancer.enabled = targetGainMb > 0
            }
        }
    }

    private fun startProgressTicker() {
        progressJob?.cancel()
        progressJob = scope.launch {
            while (isActive) {
                val player = mediaPlayer
                if (player != null && runCatching { player.isPlaying }.getOrDefault(false)) {
                    _state.update {
                        it.copy(
                            positionMs = player.currentPosition.toLong().coerceAtLeast(0L),
                            durationMs = player.duration.toLong().coerceAtLeast(it.durationMs),
                        )
                    }
                }
                delay(120L)
            }
        }
    }

    private fun releasePlayerOnly() {
        progressJob?.cancel()
        progressJob = null
        runCatching { loudnessEnhancer?.release() }
        loudnessEnhancer = null
        mediaPlayer?.let { player ->
            runCatching {
                if (player.isPlaying) player.stop()
                player.release()
            }
        }
        mediaPlayer = null
    }

    fun release() {
        releasePlayerOnly()
    }
}
