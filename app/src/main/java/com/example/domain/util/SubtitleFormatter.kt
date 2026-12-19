package com.example.domain.util

import com.example.domain.model.SubtitleCue
import java.util.Locale

object SubtitleFormatter {

    fun formatSrt(cues: List<SubtitleCue>): String {
        val sorted = cues.sortedWith(compareBy({ it.startMs }, { it.endMs }))
        return sorted.mapIndexed { idx, cue ->
            val start = formatTimestamp(cue.startMs, commaSeparator = true)
            val end = formatTimestamp(maxOf(cue.endMs, cue.startMs + 200L), commaSeparator = true)
            val body = cue.text.trim().ifBlank { "…" }
            "${idx + 1}\n$start --> $end\n$body"
        }.joinToString(separator = "\n\n", postfix = if (sorted.isNotEmpty()) "\n" else "")
    }

    fun formatVtt(cues: List<SubtitleCue>): String {
        val sorted = cues.sortedWith(compareBy({ it.startMs }, { it.endMs }))
        val header = "WEBVTT\n\n"
        if (sorted.isEmpty()) return header
        val body = sorted.mapIndexed { idx, cue ->
            val start = formatTimestamp(cue.startMs, commaSeparator = false)
            val end = formatTimestamp(maxOf(cue.endMs, cue.startMs + 200L), commaSeparator = false)
            val text = if (!cue.speaker.isNullOrBlank()) {
                "<v ${cue.speaker.trim()}>${cue.text.trim().ifBlank { "…" }}"
            } else {
                cue.text.trim().ifBlank { "…" }
            }
            "${idx + 1}\n$start --> $end\n$text"
        }.joinToString(separator = "\n\n")
        return "$header$body\n"
    }

    fun formatTimestamp(ms: Long, commaSeparator: Boolean): String {
        val clamped = ms.coerceAtLeast(0L)
        val hours = clamped / 3_600_000L
        val minutes = (clamped % 3_600_000L) / 60_000L
        val seconds = (clamped % 60_000L) / 1_000L
        val millis = clamped % 1_000L
        val sep = if (commaSeparator) ',' else '.'
        return String.format(Locale.US, "%02d:%02d:%02d%c%03d", hours, minutes, seconds, sep, millis)
    }

    fun formatShortDuration(ms: Long): String {
        val clamped = ms.coerceAtLeast(0L)
        val totalSeconds = clamped / 1_000L
        val hours = totalSeconds / 3_600L
        val minutes = (totalSeconds % 3_600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun formatFileSize(bytes: Long): String {
        return when {
            bytes >= 1_048_576L -> String.format(Locale.US, "%.1f MB", bytes / 1_048_576.0)
            bytes >= 1_024L -> String.format(Locale.US, "%.0f KB", bytes / 1_024.0)
            else -> "$bytes B"
        }
    }
}
