package com.example

import com.example.data.providers.ElevenLabsProxyVoiceProvider
import com.example.domain.engine.ForgeError
import com.example.domain.engine.ForgeException
import com.example.domain.model.AudioSynthesisResult
import com.example.domain.model.CreatorMode
import com.example.domain.model.CreatorTone
import com.example.domain.model.EngineSettings
import com.example.domain.model.OutputLanguage
import com.example.domain.model.ProviderId
import com.example.domain.model.ProviderStatus
import com.example.domain.model.SubtitleCue
import com.example.domain.model.TargetPlatform
import com.example.domain.model.TextGenerationRequest
import com.example.domain.model.TextStreamChunk
import com.example.domain.model.TranscriptionResult
import com.example.domain.model.VoiceOption
import com.example.domain.model.VoiceSynthesisRequest
import com.example.domain.providers.AudioProcessor
import com.example.domain.providers.ExtractedAudio
import com.example.domain.providers.MediaExtractorProvider
import com.example.domain.providers.ProcessedAudioInfo
import com.example.domain.providers.TextAIProvider
import com.example.domain.providers.TranscriptionProvider
import com.example.domain.providers.VoiceSynthesisProvider
import com.example.domain.util.SubtitleFormatter
import com.example.domain.util.WavUtils
import com.example.engine.ForgeAIEngine
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.abs

class ForgeCoreUnitTest {

    @Test
    fun srtFormatter_producesValidOrderedSrt() {
        val cues = listOf(
            SubtitleCue("2", 2, 3_500L, 6_250L, "Segunda línea"),
            SubtitleCue("1", 1, 0L, 2_100L, "Hola creadores"),
        )
        val srt = SubtitleFormatter.formatSrt(cues)
        assertTrue(srt.contains("1\n00:00:00,000 --> 00:00:02,100\nHola creadores"))
        assertTrue(srt.contains("2\n00:00:03,500 --> 00:00:06,250\nSegunda línea"))
    }

    @Test
    fun vttFormatter_includesHeaderAndSpeakerTag() {
        val cues = listOf(
            SubtitleCue("1", 1, 1_000L, 1_050L, "Welcome back", speaker = "Host"),
        )
        val vtt = SubtitleFormatter.formatVtt(cues)
        assertTrue(vtt.startsWith("WEBVTT\n\n"))
        assertTrue(vtt.contains("00:00:01.000 --> 00:00:01.200"))
        assertTrue(vtt.contains("<v Host>Welcome back"))
    }

    @Test
    fun wavUtils_wrapParseNormalizeAndTrim() {
        val sampleCount = 2400 // 100ms at 24kHz mono 16-bit
        val pcm = ByteArray(sampleCount * 2)
        val buf = ByteBuffer.wrap(pcm).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until sampleCount) {
            val value = if (i % 2 == 0) 2000 else -2000
            buf.putShort(i * 2, value.toShort())
        }

        val wrapped = WavUtils.wrapPcmAsWav(pcm, sampleRateHz = 24_000, channels = 1, bitsPerSample = 16)
        assertTrue(WavUtils.hasRiffWavHeader(wrapped))

        val parsed = WavUtils.parseWav(wrapped)
        assertNotNull(parsed)
        assertEquals(24_000, parsed!!.sampleRateHz)
        assertEquals(100L, parsed.durationMs)

        val normalized = WavUtils.normalizePeakPcm16(parsed, targetPeakDb = -1.0f)
        val readNorm = ByteBuffer.wrap(normalized.pcmBytes).order(ByteOrder.LITTLE_ENDIAN)
        val peak = (0 until sampleCount).maxOf { abs(readNorm.getShort(it * 2).toInt()) }
        assertTrue("Expected peak boosted near -1dB (~29200), got $peak", peak in 28_000..30_500)

        val trimmed = WavUtils.trimPcm16(parsed, startFraction = 0.25f, endFraction = 0.75f)
        assertEquals(50L, trimmed.durationMs)
    }

    @Test
    fun wavUtils_parseSampleRateFromMime() {
        assertEquals(24_000, WavUtils.parseSampleRateFromMime("audio/L16;codec=pcm;rate=24000"))
        assertEquals(16_000, WavUtils.parseSampleRateFromMime("audio/pcm;rate=16000"))
        assertEquals(24_000, WavUtils.parseSampleRateFromMime("audio/wav"))
    }

    @Test
    fun forgeEngine_rejectsShortPromptValidation() = runTest {
        val engine = buildTestEngine(maxRequestsPerMinute = 10)
        val req = TextGenerationRequest(
            mode = CreatorMode.IDEAS,
            prompt = "hi",
            language = OutputLanguage.AUTO,
            platform = TargetPlatform.YOUTUBE,
            tone = CreatorTone.CINEMATIC,
        )
        val thrown = runCatching { engine.streamCreatorText(req).toList() }.exceptionOrNull()
        assertTrue(thrown is ForgeException)
        assertTrue((thrown as ForgeException).forgeError is ForgeError.ValidationError)
    }

    @Test
    fun forgeEngine_blocksDuplicateConcurrentRequest() = runTest {
        val engine = buildTestEngine(maxRequestsPerMinute = 10, delayMs = 200L)
        val req = TextGenerationRequest(
            mode = CreatorMode.SCRIPT,
            prompt = "Write a 30s studio intro about filmmaking",
            language = OutputLanguage.ENGLISH,
            platform = TargetPlatform.SHORTS_REELS,
            tone = CreatorTone.ENERGETIC,
        )
        val first = async { engine.streamCreatorText(req).toList() }
        delay(30L)
        val secondErr = runCatching { engine.streamCreatorText(req).toList() }.exceptionOrNull()
        assertTrue(secondErr is ForgeException)
        assertTrue((secondErr as ForgeException).forgeError is ForgeError.DuplicateRequest)
        assertEquals(1, first.await().size)
    }

    @Test
    fun forgeEngine_enforcesRateLimit() = runTest {
        val engine = buildTestEngine(maxRequestsPerMinute = 1)
        val req1 = TextGenerationRequest(
            CreatorMode.IDEAS, "Topic alpha one", OutputLanguage.AUTO, TargetPlatform.YOUTUBE, CreatorTone.DIRECT,
        )
        val req2 = TextGenerationRequest(
            CreatorMode.IDEAS, "Topic beta two", OutputLanguage.AUTO, TargetPlatform.YOUTUBE, CreatorTone.DIRECT,
        )
        engine.streamCreatorText(req1).toList()
        val thrown = runCatching { engine.streamCreatorText(req2).toList() }.exceptionOrNull()
        assertTrue(thrown is ForgeException)
        assertTrue((thrown as ForgeException).forgeError is ForgeError.RateLimitExceeded)
    }

    @Test
    fun elevenLabsProvider_reportsNotConfiguredWithoutHttpsProxy() = runTest {
        val provider = ElevenLabsProxyVoiceProvider { EngineSettings(elevenLabsProxyUrl = "") }
        assertFalse(provider.status().isConfigured)
        val engine = buildTestEngine(voiceProviders = mapOf(ProviderId.ELEVENLABS_PROXY to provider))
        val err = runCatching {
            engine.synthesizeVoice(
                VoiceSynthesisRequest("Hola mundo", "voice_id", "es-ES", "", ProviderId.ELEVENLABS_PROXY),
            )
        }.exceptionOrNull()
        assertTrue(err is ForgeException)
        assertTrue((err as ForgeException).forgeError is ForgeError.ProviderNotConfigured)
    }

    @Test
    fun geminiTts_resolvesLanguageAndIsolatesTranscript() {
        val provider = com.example.data.providers.GeminiTtsVoiceProvider()
        assertEquals(30, provider.availableVoices().size)
        assertEquals(30, provider.availableVoices().map { it.id }.distinct().size)
        assertEquals(4, provider.availableVoices().count { it.category == "Loquendo" })

        assertEquals("es-ES", provider.resolveLanguageCode("Hola, bienvenido a mi canal de tecnología", "auto"))
        assertEquals("es-ES", provider.resolveLanguageCode("¿Cómo estás?", "auto"))
        assertEquals("en-US", provider.resolveLanguageCode("Welcome back to my studio channel", "auto"))
        assertEquals("es-ES", provider.resolveLanguageCode("Hello world", "es-ES"))

        // Empty style + normal speed must send ONLY the verbatim text
        val raw = provider.buildTtsPrompt("Hola mundo", "", 1.0f, "es-ES")
        assertEquals("Hola mundo", raw)

        // With style direction, instructions stay strictly above #### TRANSCRIPT in Spanish
        val directedEs = provider.buildTtsPrompt("Hola mundo", "Barítono estilo Loquendo", 1.0f, "es-ES")
        assertTrue(directedEs.contains("NOTAS DE DIRECCIÓN"))
        assertTrue(directedEs.endsWith("#### TRANSCRIPT\nHola mundo"))
    }

    private fun buildTestEngine(
        maxRequestsPerMinute: Int = 10,
        delayMs: Long = 0L,
        voiceProviders: Map<ProviderId, VoiceSynthesisProvider> = emptyMap(),
    ): ForgeAIEngine {
        val text = object : TextAIProvider {
            override val providerId = ProviderId.GEMINI_TEXT
            override val displayName = "Test Gemini"
            override fun status() = ProviderStatus(providerId, displayName, true, "test")
            override fun streamText(request: TextGenerationRequest): Flow<TextStreamChunk> = flow {
                if (delayMs > 0) delay(delayMs)
                emit(TextStreamChunk("Result for ${request.prompt}", "test-model", false))
            }
        }
        val extractor = object : MediaExtractorProvider {
            override suspend fun prepareAudioForTranscription(sourceUriString: String, sourceDisplayName: String) =
                ExtractedAudio(sourceUriString, "audio/wav", 1000L, 1000L, false, false)
        }
        val transcription = object : TranscriptionProvider {
            override val providerId = ProviderId.MEDIA_EXTRACTOR_GEMINI
            override val displayName = "Test Transcription"
            override fun status() = ProviderStatus(providerId, displayName, true, "test")
            override suspend fun transcribe(audioBytes: ByteArray, mimeType: String, languageHint: String) =
                TranscriptionResult("en", emptyList(), "test-model", false)
        }
        val processor = object : AudioProcessor {
            override suspend fun normalizePeak(inputPath: String, outputPath: String, targetPeakDb: Float) =
                ProcessedAudioInfo(outputPath, 1000L, 1000L, 24_000)
            override suspend fun trimRange(inputPath: String, outputPath: String, startFraction: Float, endFraction: Float) =
                ProcessedAudioInfo(outputPath, 500L, 500L, 24_000)
        }
        return ForgeAIEngine(
            textProvider = text,
            voiceProviders = voiceProviders,
            mediaExtractor = extractor,
            transcriptionProvider = transcription,
            audioProcessor = processor,
            maxRequestsPerMinute = maxRequestsPerMinute,
        )
    }
}
