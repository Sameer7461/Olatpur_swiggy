package com.example.data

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

private const val TAG = "AiMealSwapService"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
    "unavailable", "overloaded", "high demand", "resource exhausted",
    "resource_exhausted", "quota", "rate limit", "too many requests", "deadline exceeded"
)

class AiMealSwapService {
    private val swapSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short appetizing Odisha student meal name"),
            "odiaHint" to Schema.string(description = "Short Odia or regional tag (e.g. Bhata & Anda)"),
            "estimatedCostInr" to Schema.integer(description = "Realistic cost in INR for 1 student serving in Odisha"),
            "proteinGrams" to Schema.integer(description = "Estimated protein in grams"),
            "calories" to Schema.integer(description = "Estimated kcal for the serving"),
            "prepMinutes" to Schema.integer(description = "Cooking time in minutes on basic stove or induction"),
            "ingredients" to Schema.array(
                items = Schema.string(),
                description = "Ingredient list with quantities and approximate rupee cost"
            ),
            "steps" to Schema.array(
                items = Schema.string(),
                description = "Concise step-by-step student cooking instructions"
            )
        )
    )

    private val systemPrompt = content {
        text(
            "You are a practical Odisha student nutritionist and budget cook based in Bhubaneswar. " +
                "Suggest strictly affordable, healthy, balanced single-serving meals using common Odisha market staples " +
                "(usuna rice, chuda, musura/mooga dal, soya badi, kala chana, saaga, pumpkin, brinjal, eggs, broiler chicken, rohu fish). " +
                "Keep cooking simple for a hostel/PG induction or single gas stove."
        )
    }

    private fun buildConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = swapSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = buildConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt
        )
    }

    private val fallbackModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = buildConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt
        )
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(block: suspend (GenerativeModel) -> T): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out; failing over to gemini-3.5-flash-lite", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientFailure(e)) throw e
            Log.w(TAG, "Primary model transient failure; failing over to gemini-3.5-flash-lite", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    suspend fun suggestBudgetSwap(
        slot: MealSlot,
        dietType: DietType,
        maxBudgetInr: Int,
        pantryHint: String,
        avoidDishTitle: String,
        nutritionGoal: NutritionGoal = NutritionGoal.MAINTAIN,
        targetMealCalories: Int = 600,
        targetMealProteinGrams: Int = 22
    ): Result<AiSwapSuggestion> {
        val prompt = buildString {
            append("Suggest 1 healthy, balanced ${dietType.name.replace('_', '-')} ${slot.label} ")
            append("for a college student at SVNIRTAR Olatpur, Odisha. ")
            append("Strict target cost: under ₹${maxBudgetInr.coerceIn(20, 200)} for 1 filling serving. ")
            append("Student nutrition goal: ${nutritionGoal.label} (${nutritionGoal.subtitle}). ")
            append("Aim around $targetMealCalories kcal and at least ${targetMealProteinGrams}g protein for this meal. ")
            append("Avoid repeating: '$avoidDishTitle'. ")
            if (pantryHint.isNotBlank()) {
                append("Prioritize these ingredients on hand: ${pantryHint.trim()}. ")
            }
            append("Include realistic Odisha local market prices in the ingredient lines and 3-5 short steps.")
        }

        return try {
            val jsonText = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("AI returned an empty suggestion. Please try again."))
            }

            val json = JSONObject(jsonText)
            val ingArray = json.getJSONArray("ingredients")
            val stepArray = json.getJSONArray("steps")
            val suggestion = AiSwapSuggestion(
                title = json.getString("title").trim(),
                odiaHint = json.optString("odiaHint", "Odisha Smart Swap").trim(),
                estimatedCostInr = json.optInt("estimatedCostInr", maxBudgetInr).coerceIn(5, 500),
                proteinGrams = json.optInt("proteinGrams", 18).coerceIn(0, 150),
                calories = json.optInt("calories", 520).coerceIn(50, 2500),
                prepMinutes = json.optInt("prepMinutes", 20).coerceIn(1, 180),
                ingredients = (0 until ingArray.length()).map { ingArray.getString(it) },
                steps = (0 until stepArray.length()).map { stepArray.getString(it) },
                dietType = dietType
            )
            Result.success(suggestion)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI meal swap timed out after fallback", e)
            Result.failure(Exception("Smart swap timed out. Please check your connection and try again."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI meal swap failed", e)
            Result.failure(e)
        }
    }
}
