package com.example.data.providers

import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.SubtitleCue
import com.example.domain.model.TranscriptionResult
import com.example.domain.providers.TranscriptionProvider
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import org.json.JSONObject
import java.util.UUID

class GeminiTranscriptionProvider : TranscriptionProvider {
    override val providerId: ProviderId = ProviderId.MEDIA_EXTRACTOR_GEMINI
    override val displayName: String = "MediaExtractor + Gemini"

    private val subtitleSchema = Schema.obj(
        properties = mapOf(
            "languageCode" to Schema.string(description = "Detected BCP-47 language code, e.g. es or en"),
            "cues" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "startMs" to Schema.integer(description = "Start timestamp in milliseconds"),
                        "endMs" to Schema.integer(description = "End timestamp in milliseconds"),
                        "text" to Schema.string(description = "Verbatim subtitle text for this cue"),
                        "speaker" to Schema.string(description = "Optional speaker label", nullable = true),
                    ),
                    optionalProperties = listOf("speaker"),
                ),
                description = "Ordered list of concise subtitle cues with accurate timestamps",
            ),
        ),
    )

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = subtitleSchema
                maxOutputTokens = 8192
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
        )

    private val primaryModel by lazy {
        createModel(GEMINI_PRIMARY_MODEL, ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(GEMINI_FALLBACK_MODEL, ThinkingLevel.MINIMAL)
    }

    override fun status(): ProviderStatus = ProviderStatus(
        id = providerId,
        name = displayName,
        isConfigured = true,
        modelInfo = "$GEMINI_PRIMARY_MODEL (audio inline JSON)",
    )

    override suspend fun transcribe(
        audioBytes: ByteArray,
        mimeType: String,
        languageHint: String,
    ): TranscriptionResult {
        val hintText = when (languageHint) {
            "auto", "" -> "Detect the spoken language automatically (Spanish or English)."
            else -> "Expected spoken language: $languageHint."
        }
        val prompt = content {
            inlineData(audioBytes, mimeType)
            text(
                "Transcribe this audio accurately verbatim with crisp punctuation (including ¿? and ¡! in Spanish), " +
                    "accurate accents, proper capitalization, and natural formatting of numbers/brands. " +
                    "Do NOT invent or hallucinate words during silence or background music. " +
                    "Break into broadcast-ready subtitle cues with realistic millisecond timestamps (startMs, endMs). " +
                    "Target comfortable reading speed (~15-17 chars/sec), keeping each cue concise (1-2 short lines, " +
                    "max ~42 characters per line, roughly 1.2-5 seconds), ordered chronologically without overlaps. " +
                    "Label distinct speakers (e.g. Speaker 1, Speaker 2) only when more than one voice is heard. " +
                    hintText,
            )
        }

        val outcome = runGeminiWithFallback(
            primary = primaryModel,
            fallback = fallbackModel,
            primaryName = GEMINI_PRIMARY_MODEL,
            fallbackName = GEMINI_FALLBACK_MODEL,
            primaryTimeoutMs = 35_000L,
            fallbackTimeoutMs = 45_000L,
        ) { model, _, _ ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val cleanedJson = stripJsonCodeFences(outcome.value)
        if (cleanedJson.isEmpty()) {
            throw ForgeException(ForgeError.RemoteServiceError(detail = "Empty transcription response."))
        }

        val json = runCatching { JSONObject(cleanedJson) }.getOrElse { parseErr ->
            throw ForgeException(
                ForgeError.RemoteServiceError(
                    detail = "Could not parse subtitle JSON: ${parseErr.localizedMessage.orEmpty()}",
                ),
                parseErr,
            )
        }
        val detectedLang = json.optString("languageCode", languageHint.ifBlank { "auto" })
            .ifBlank { languageHint.ifBlank { "auto" } }
        val cuesArray = json.optJSONArray("cues")
            ?: throw ForgeException(ForgeError.RemoteServiceError(detail = "Missing cues array in transcription."))

        val rawCues = buildList {
            for (i in 0 until cuesArray.length()) {
                val obj = cuesArray.optJSONObject(i) ?: continue
                val startMs = obj.optLong("startMs", 0L).coerceAtLeast(0L)
                val endMs = obj.optLong("endMs", startMs + 2000L).coerceAtLeast(startMs + 400L)
                val text = obj.optString("text", "").replace(Regex("\\s+"), " ").trim()
                val speaker = if (obj.isNull("speaker")) null else obj.optString("speaker").trim().takeIf { it.isNotBlank() }
                if (text.isNotEmpty()) {
                    add(Triple(startMs, endMs, text to speaker))
                }
            }
        }.sortedBy { it.first }

        var previousEndMs = 0L
        val cues = rawCues.mapIndexed { idx, (rawStart, rawEnd, textAndSpeaker) ->
            val alignedStart = if (idx == 0) rawStart else maxOf(rawStart, previousEndMs + 40L)
            val alignedEnd = maxOf(rawEnd, alignedStart + 400L)
            previousEndMs = alignedEnd
            SubtitleCue(
                id = UUID.randomUUID().toString(),
                index = idx + 1,
                startMs = alignedStart,
                endMs = alignedEnd,
                text = textAndSpeaker.first,
                speaker = textAndSpeaker.second,
            )
        }

        if (cues.isEmpty()) {
            throw ForgeException(
                ForgeError.RemoteServiceError(detail = "No spoken dialogue was detected in the audio."),
            )
        }

        return TranscriptionResult(
            languageCode = detectedLang,
            cues = cues,
            modelUsed = outcome.modelUsed,
            usedFallback = outcome.usedFallback,
        )
    }

    private fun stripJsonCodeFences(raw: String): String {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("```")) return trimmed
        val firstNewline = trimmed.indexOf('\n')
        val withoutOpen = if (firstNewline >= 0) trimmed.substring(firstNewline + 1) else trimmed.removePrefix("```")
        return withoutOpen.substringBeforeLast("```").trim()
    }
}
