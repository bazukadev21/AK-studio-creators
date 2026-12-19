package com.example.data.providers

import com.example.domain.model.OutputLanguage
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.TextGenerationRequest
import com.example.domain.model.TextStreamChunk
import com.example.domain.providers.TextAIProvider
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout

class GeminiTextAIProvider : TextAIProvider {
    override val providerId: ProviderId = ProviderId.GEMINI_TEXT
    override val displayName: String = "Google Gemini"

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                temperature = 0.8f
                topP = 0.92f
                maxOutputTokens = 6144
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            },
            systemInstruction = content {
                text(
                    "You are AK studio creators, a world-class creative director, viral scriptwriter, " +
                        "and audio producer. Master both Spanish and English natively with authentic, " +
                        "modern phrasing—never stiff literal translations. Produce sharp, memorable, " +
                        "immediately recordable deliverables with concrete imagery, strong first-3-second hooks, " +
                        "natural spoken cadence, and clean scannable formatting. Avoid generic AI clichés " +
                        "(e.g. 'en el mundo de hoy', 'in today's fast-paced world', 'unlock the power'). " +
                        "Skip filler intros or meta-commentary; deliver the asset directly. " +
                        "Never invent fake metrics or claim external actions were performed.",
                )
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
        modelInfo = "$GEMINI_PRIMARY_MODEL → $GEMINI_FALLBACK_MODEL",
    )

    override fun streamText(request: TextGenerationRequest): Flow<TextStreamChunk> = flow {
        val fullPrompt = buildPrompt(request)
        var emittedFromPrimary = false

        try {
            withTimeout(25_000L) {
                val acc = StringBuilder()
                primaryModel.generateContentStream(fullPrompt).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        emittedFromPrimary = true
                        acc.append(delta)
                        emit(TextStreamChunk(acc.toString(), GEMINI_PRIMARY_MODEL, false))
                    }
                }
            }
            if (emittedFromPrimary) return@flow
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            if (emittedFromPrimary) throw e
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (emittedFromPrimary || !isTransientGeminiFailure(e)) throw e
        }

        withTimeout(35_000L) {
            val acc = StringBuilder()
            fallbackModel.generateContentStream(fullPrompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    acc.append(delta)
                    emit(TextStreamChunk(acc.toString(), GEMINI_FALLBACK_MODEL, true))
                }
            }
        }
    }

    private fun buildPrompt(request: TextGenerationRequest): String {
        val languageDirective = when (request.language) {
            OutputLanguage.AUTO ->
                "Reply in the exact same language as the user's request (natural Spanish or English)."
            OutputLanguage.SPANISH ->
                "Write the entire response in natural, engaging, contemporary Spanish."
            OutputLanguage.ENGLISH ->
                "Write the entire response in natural, engaging, contemporary English."
        }
        val platformGuide = when (request.platform) {
            com.example.domain.model.TargetPlatform.SHORTS_REELS ->
                "Vertical 9:16 short (<60s, crisp ~110-150 spoken words, instant hook on word 1, rapid visual beat shifts)."
            com.example.domain.model.TargetPlatform.TIKTOK ->
                "Punchy TikTok pacing (immediate pattern-interrupt hook, conversational energy, strong loop or comment CTA)."
            com.example.domain.model.TargetPlatform.YOUTUBE ->
                "YouTube retention structure (strong hook + open loop, escalating value beats, payoff, smooth end-screen CTA)."
            com.example.domain.model.TargetPlatform.PODCAST ->
                "Audio-first conversational cadence with warm transitions, natural questions, and memorable takeaways."
            com.example.domain.model.TargetPlatform.DOCUMENTARY ->
                "Cinematic documentary tone with vivid sensory detail, deliberate tension, and crisp chapter rhythm."
        }
        return buildString {
            appendLine("ROLE & DELIVERABLE: ${request.mode.promptRole}")
            appendLine("TARGET PLATFORM: ${request.platform.label} — $platformGuide")
            appendLine("TONE: ${request.tone.label}")
            appendLine("LANGUAGE: $languageDirective")
            appendLine()
            appendLine("CREATOR REQUEST:")
            appendLine(request.prompt)
        }
    }
}
