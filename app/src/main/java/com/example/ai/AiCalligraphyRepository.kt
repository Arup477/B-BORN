package com.example.ai

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "AiCalligraphyRepo"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class AiCalligraphySuggestion(
    val banglaText: String,
    val subtitleText: String,
    val moodBangla: String,
    val presetId: String,
    val inkColorHex: String,
    val accentColorHex: String,
)

class AiCalligraphyRepository {

    private val suggestionItemSchema = Schema.obj(
        properties = mapOf(
            "banglaText" to Schema.string(description = "Short expressive Bengali calligraphy text (2 to 6 words, use \\n for line break if poetic)"),
            "subtitleText" to Schema.string(description = "Short Bengali or West Bengal cultural tag or subtitle (2 to 4 words)"),
            "moodBangla" to Schema.string(description = "Mood label in Bengali (e.g. উৎসব, ভালোবাসা, বোল্ড, সাহিত্য)"),
            "presetId" to Schema.enumeration(
                values = listOf(
                    "dp_sindoor_sticker",
                    "dp_puja_3d",
                    "dp_alkatra_gold",
                    "dp_italic_brush",
                    "dp_kolkata_retro",
                    "dp_long_shadow_poster",
                    "dp_brush_ribbon",
                    "dp_hollow_minimal",
                    "dp_sindoor_fire",
                    "dp_neon_kajol",
                    "dp_rabindra_classic",
                    "dp_haldi_pop",
                ),
                description = "Recommended design preset ID matching the mood",
            ),
            "inkColorHex" to Schema.string(description = "Hex color like #9E2220 or #FDF8F0"),
            "accentColorHex" to Schema.string(description = "Contrasting hex color like #F4C552 or #1A1412"),
        ),
    )

    private val responseSchema = Schema.obj(
        properties = mapOf(
            "suggestions" to Schema.array(
                items = suggestionItemSchema,
                description = "4 distinct Bengali calligraphy design suggestions",
            ),
        ),
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = this@AiCalligraphyRepository.responseSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val systemPrompt = content {
        text(
            "You are a master Bengali calligraphy and West Bengal typography designer for B BORNO. " +
                "Always write authentic, poetic, culturally rich Bengali Unicode script (বাংলা লিপি) suitable for " +
                "posters, greeting cards, Durga Puja, Poila Boishakh, Kolkata street art, and social media stickers. " +
                "Keep banglaText concise (2-6 words, max 2 lines with \\n) so it looks dramatic in bold calligraphy.",
        )
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model transient error; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun generateCalligraphyIdeas(topic: String): List<AiCalligraphySuggestion> {
        val promptText = "Generate 4 distinct Bengali calligraphy text + typography design ideas for the topic: \"$topic\". " +
            "Vary the styles across bold poster, calligraphic brush, literary serif, and sticker styles."

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseSuggestionsJson(jsonText)
    }

    suspend fun polishBanglaText(rawText: String): List<AiCalligraphySuggestion> {
        val promptText = "Transform and elevate this user input (may be Banglish or rough Bangla) into 4 expressive, " +
            "calligraphy-ready Bengali Unicode lines with matching style presets: \"$rawText\"."

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptText).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseSuggestionsJson(jsonText)
    }

    suspend fun analyzePhotoForCalligraphy(bitmap: Bitmap): List<AiCalligraphySuggestion> {
        val scaled = scaleBitmapForAi(bitmap, maxDim = 1024)
        val promptContent = content {
            image(scaled)
            text(
                "Look at this photo carefully (its colors, mood, lighting, and subject). " +
                    "Suggest 4 Bengali calligraphy quotes or titles that look stunning overlaid on this photo, " +
                    "choosing inkColorHex and accentColorHex with high contrast against the photo.",
            )
        }

        val jsonText = runWithFallback { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        return parseSuggestionsJson(jsonText)
    }

    private fun parseSuggestionsJson(rawJson: String): List<AiCalligraphySuggestion> {
        if (rawJson.isBlank()) {
            error("Model returned an empty response.")
        }
        val root = JSONObject(rawJson)
        val arr = root.getJSONArray("suggestions")
        return (0 until arr.length()).map { idx ->
            val obj = arr.getJSONObject(idx)
            AiCalligraphySuggestion(
                banglaText = obj.getString("banglaText").replace("\\n", "\n"),
                subtitleText = obj.optString("subtitleText", ""),
                moodBangla = obj.optString("moodBangla", "ক্যালিগ্রাফি"),
                presetId = obj.optString("presetId", "dp_sindoor_sticker"),
                inkColorHex = obj.optString("inkColorHex", "#9E2220"),
                accentColorHex = obj.optString("accentColorHex", "#FDF7EE"),
            )
        }
    }

    private fun scaleBitmapForAi(source: Bitmap, maxDim: Int): Bitmap {
        val w = source.width
        val h = source.height
        if (w <= maxDim && h <= maxDim) return source
        val ratio = maxDim.toFloat() / maxOf(w, h).toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (w * ratio).toInt().coerceAtLeast(1),
            (h * ratio).toInt().coerceAtLeast(1),
            true,
        )
    }
}
