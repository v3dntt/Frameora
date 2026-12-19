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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "FrameoraSceneAi"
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

data class NormalizedRect(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
) {
    val width: Float get() = (right - left).coerceAtLeast(0.05f)
    val height: Float get() = (bottom - top).coerceAtLeast(0.05f)
    val centerX: Float get() = (left + right) * 0.5f
    val centerY: Float get() = (top + bottom) * 0.5f

    fun clamped(minSize: Float = 0.16f): NormalizedRect {
        val l = left.coerceIn(0f, 1f - minSize)
        val t = top.coerceIn(0f, 1f - minSize)
        val r = right.coerceIn(l + minSize, 1f)
        val b = bottom.coerceIn(t + minSize, 1f)
        return NormalizedRect(l, t, r, b)
    }
}

data class AiSceneRecommendation(
    val sceneType: String,
    val primarySubject: String,
    val foregroundElements: String,
    val backgroundElements: String,
    val whatToPhotograph: String,
    val compositionReason: String,
    val positioningAdvice: String,
    val compositionRule: String,
    val cameraAngle: String,
    val distanceAdvice: String,
    val lightingNote: String,
    val recommendedZoom: Float,
    val suggestedFilterId: String,
    val targetFrame: NormalizedRect,
    val detectedSubjectBox: NormalizedRect,
    val analyzedAtMs: Long = System.currentTimeMillis()
)

sealed interface AiSceneUiState {
    data object Idle : AiSceneUiState
    data object Analyzing : AiSceneUiState
    data class Active(val recommendation: AiSceneRecommendation) : AiSceneUiState
    data class Error(val message: String) : AiSceneUiState
}

/**
 * FRAMEORA one-shot multimodal scene interpreter using Firebase AI Logic + App Check.
 * Analyzes a single live frame to identify real subjects, foreground/background layers,
 * and a stronger alternative composition — never sending continuous video streams.
 */
class SceneCompositionAiRepository {

    private val sceneSchema = Schema.obj(
        properties = mapOf(
            "sceneType" to Schema.string(
                description = "Category: Mountains, Landscape, Architecture, Buildings, Trees, Flowers, Portrait, Street, Sunset, Reflection, Still Life, or Scene"
            ),
            "primarySubject" to Schema.string(
                description = "Short 2-5 word label of the single most visually interesting subject actually visible"
            ),
            "foregroundElements" to Schema.string(
                description = "Brief note on foreground elements that add depth, or 'Clean foreground'"
            ),
            "backgroundElements" to Schema.string(
                description = "Brief note on background context, sky, architecture, or negative space"
            ),
            "whatToPhotograph" to Schema.string(
                description = "Clear one-sentence instruction on what to emphasize in the photograph"
            ),
            "compositionReason" to Schema.string(
                description = "One concise sentence explaining why this alternative framing improves the shot"
            ),
            "positioningAdvice" to Schema.string(
                description = "Exact visual placement guidance, e.g. place the peak on the upper-right third line"
            ),
            "compositionRule" to Schema.string(
                description = "One of: Rule of Thirds, Leading Lines, Symmetry, Negative Space, Golden Ratio, Center Framing"
            ),
            "cameraAngle" to Schema.string(
                description = "Angle recommendation focusing solely on perspective, e.g. Slightly low angle, Level horizon, Eye level"
            ),
            "distanceAdvice" to Schema.string(
                description = "Short distance suggestion: Move closer, Move farther back, or Hold current distance"
            ),
            "lightingNote" to Schema.string(
                description = "Concise observation on light direction, highlights, and shadows"
            ),
            "recommendedZoom" to Schema.double(
                description = "Recommended optical/crop zoom multiplier between 1.0 and 2.5"
            ),
            "suggestedFilterId" to Schema.enumeration(
                values = listOf(
                    "cinematic_warm",
                    "cinematic_cool",
                    "moody_cinema",
                    "teal_and_orange",
                    "golden_cinema",
                    "classic_film",
                    "warm_analog",
                    "soft_film",
                    "golden_hour",
                    "clean_minimal",
                    "urban_contrast",
                    "noir",
                    "monochrome",
                    "night_city",
                    "natural_warmth",
                    "soft_green",
                    "natural_portrait"
                ),
                description = "Best matching FRAMEORA preset ID for this exact scene"
            ),
            "subjectLeft" to Schema.double(description = "Normalized left edge 0.0..1.0 where the primary subject currently sits"),
            "subjectTop" to Schema.double(description = "Normalized top edge 0.0..1.0 where the primary subject currently sits"),
            "subjectRight" to Schema.double(description = "Normalized right edge 0.0..1.0 where the primary subject currently sits"),
            "subjectBottom" to Schema.double(description = "Normalized bottom edge 0.0..1.0 where the primary subject currently sits"),
            "targetLeft" to Schema.double(description = "Normalized left edge 0.0..1.0 of the improved alternative composition rectangle"),
            "targetTop" to Schema.double(description = "Normalized top edge 0.0..1.0 of the improved alternative composition rectangle"),
            "targetRight" to Schema.double(description = "Normalized right edge 0.0..1.0 of the improved alternative composition rectangle"),
            "targetBottom" to Schema.double(description = "Normalized bottom edge 0.0..1.0 of the improved alternative composition rectangle")
        )
    )

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = sceneSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW)
        )
    }

    private val fallbackModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL)
        )
    }

    suspend fun analyzeFrame(frameBitmap: Bitmap): AiSceneRecommendation {
        val scaled = withContext(Dispatchers.Default) {
            downscaleForAnalysis(frameBitmap, maxEdgePx = 768)
        }
        try {
            val prompt = content {
                image(scaled)
                text(
                    "You are the composition director inside FRAMEORA, a minimalist photography app. " +
                        "Never mention phone models, hardware specs, or device names — focus strictly on photography, scenery, light, and composition.\n" +
                        "Inspect this real scene carefully:\n" +
                        "1. Identify the scene type (mountains, landscape, architecture, buildings, trees, flowers, person, street, object, etc.), the most visually interesting primary subject, foreground layers, and background elements.\n" +
                        "2. Calculate a genuinely improved ALTERNATIVE composition target rectangle (targetLeft/Top/Right/Bottom). Do NOT return the full frame (0,0,1,1) and do NOT simply copy the subject box. Crop out clutter, place the peak/subject on a strong Rule-of-Thirds or Symmetry axis, preserve leading lines or negative space, and keep target width/height between 0.38 and 0.78.\n" +
                        "3. Return subjectLeft/Top/Right/Bottom tightly around where the primary subject currently appears.\n" +
                        "4. Explain briefly why the recommended framing improves the photograph, plus ideal angle, zoom (1.0–2.5), distance advice, and lighting note."
                )
            }

            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    val text = chunk.text
                    if (!text.isNullOrEmpty()) {
                        buffer.append(text)
                    }
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                throw IllegalStateException("Scene analysis returned an empty response.")
            }

            return parseRecommendationJson(jsonText)
        } finally {
            if (scaled !== frameBitmap) {
                scaled.recycle()
            }
        }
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

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    private fun downscaleForAnalysis(source: Bitmap, maxEdgePx: Int): Bitmap {
        val largest = max(source.width, source.height)
        if (largest <= maxEdgePx) return source
        val scale = maxEdgePx.toFloat() / largest.toFloat()
        val w = (source.width * scale).roundToInt().coerceAtLeast(1)
        val h = (source.height * scale).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(source, w, h, true)
    }

    companion object {
        fun parseRecommendationJson(jsonText: String): AiSceneRecommendation {
            val obj = JSONObject(jsonText)
            val subjectBox = NormalizedRect(
                left = obj.optDouble("subjectLeft", 0.25).toFloat(),
                top = obj.optDouble("subjectTop", 0.25).toFloat(),
                right = obj.optDouble("subjectRight", 0.75).toFloat(),
                bottom = obj.optDouble("subjectBottom", 0.75).toFloat()
            ).clamped(minSize = 0.14f)

            var targetBox = NormalizedRect(
                left = obj.optDouble("targetLeft", 0.16).toFloat(),
                top = obj.optDouble("targetTop", 0.16).toFloat(),
                right = obj.optDouble("targetRight", 0.84).toFloat(),
                bottom = obj.optDouble("targetBottom", 0.84).toFloat()
            ).clamped(minSize = 0.26f)

            // Guard against degenerate near-full-frame box so the user always sees a meaningful composition guide
            if (targetBox.width > 0.94f && targetBox.height > 0.94f) {
                targetBox = NormalizedRect(0.12f, 0.14f, 0.88f, 0.82f)
            }

            return AiSceneRecommendation(
                sceneType = obj.optString("sceneType", "Scene").ifBlank { "Scene" },
                primarySubject = obj.optString("primarySubject", "Main Subject").ifBlank { "Main Subject" },
                foregroundElements = obj.optString("foregroundElements", "Clean foreground"),
                backgroundElements = obj.optString("backgroundElements", "Open background"),
                whatToPhotograph = obj.optString("whatToPhotograph", "Isolate your main subject inside the target frame."),
                compositionReason = obj.optString("compositionReason", "Balances visual weight and reduces edge distraction."),
                positioningAdvice = obj.optString("positioningAdvice", "Align the primary subject inside the frame brackets."),
                compositionRule = obj.optString("compositionRule", "Rule of Thirds"),
                cameraAngle = obj.optString("cameraAngle", "Level eye-height perspective"),
                distanceAdvice = obj.optString("distanceAdvice", "Hold current distance"),
                lightingNote = obj.optString("lightingNote", "Balanced natural light."),
                recommendedZoom = obj.optDouble("recommendedZoom", 1.0).toFloat().coerceIn(1.0f, 2.5f),
                suggestedFilterId = obj.optString("suggestedFilterId", "natural_warmth"),
                targetFrame = targetBox,
                detectedSubjectBox = subjectBox
            )
        }
    }
}
