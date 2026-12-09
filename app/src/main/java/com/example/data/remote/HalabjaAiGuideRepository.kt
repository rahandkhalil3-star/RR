package com.example.data.remote

import android.util.Log
import com.example.model.TouristPlace
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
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
import java.util.Locale

data class AiMapMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val recommendedPlaceIds: List<String> = emptyList(),
    val isStreaming: Boolean = false
)

sealed interface AiGuideUiState {
    data object Idle : AiGuideUiState
    data object Loading : AiGuideUiState
    data class Streaming(val text: String) : AiGuideUiState
    data class Success(val text: String, val recommendedPlaceIds: List<String>) : AiGuideUiState
    data class Error(val message: String) : AiGuideUiState
}

class HalabjaAiGuideRepository {

    private val systemPrompt = content {
        text(
            """
            تۆ «ڕێبەری زیرەکی نەخشەی هەڵەبجە»یت لە ناو ئەپی فەرمی «ڕێبەری هەڵەبجە».
            یاسای سەرەکی:
            ١. تەنها بە کوردی سۆرانیی ڕەوان و گەرم و دۆستانە وەڵام بدەرەوە.
            ٢. زانیارییەکانت تەنها لەسەر بنەمای لیستی شوێنە گەشتیارییەکانی هەڵەبجە، کۆردینەیت، دووری لە بەکارهێنەر و ڕێگای ئێستا بێت کە لەگەڵ پرسیارەکەدا پێت دەدرێت. هەرگیز ناوی شوێن یان دووری دروستکراو مەنووسە.
            ٣. وەڵامەکان پوخت و گونجاو بن بۆ خوێندنەوەی دەنگی لە کاتی گەشت و شۆفێریدا (٢ تا ٥ ڕستەی ڕوون، مەگەر بەکارهێنەر پلانی گەشتی درێژتر داوا بکات).
            ٤. هەر کاتێک پێشنیاری شوێنێک یان چەند شوێنێکی ناو لیستەکە دەکەیت، لە کۆتایی وەڵامەکەدا کۆدە ڕاستەکەی ناو لیستەکە بەم شێوەیە بنووسە بۆ ئەوەی لەسەر نەخشە پیشان بدرێت: [[PLACE:id]] (تەنها IDـی ڕاستەقینەی ناو لیستەکە).
            """.trimIndent()
        )
    }

    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemPrompt,
            generationConfig = generationConfig {
                maxOutputTokens = 2048
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        // gemini-4-hydrogen requires ThinkingLevel.LOW (MINIMAL throws HTTP 400).
        createModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel) }
    }

    fun streamMapAssistantReply(
        userPrompt: String,
        places: List<TouristPlace>,
        selectedPlace: TouristPlace?,
        userLat: Double?,
        userLng: Double?,
        routeResult: HalabjaRouteResult?,
        chatHistory: List<AiMapMessage>
    ): Flow<AiGuideUiState> = flow {
        emit(AiGuideUiState.Loading)
        try {
            val contextBlock = buildMapContextPrompt(
                places = places,
                selectedPlace = selectedPlace,
                userLat = userLat,
                userLng = userLng,
                routeResult = routeResult
            )
            val fullUserMessage = "$contextBlock\n\nپرسیاری گەشتیار:\n$userPrompt"

            val historyContents: List<Content> = chatHistory.takeLast(6).map { msg ->
                content(role = if (msg.isUser) "user" else "model") {
                    text(msg.text)
                }
            }

            var finalRaw = ""
            runWithFallback { model ->
                val chat = model.startChat(history = historyContents)
                val accumulated = StringBuilder()
                chat.sendMessageStream(fullUserMessage).collect { chunk ->
                    val delta = chunk.text
                    if (!delta.isNullOrEmpty()) {
                        accumulated.append(delta)
                        emit(AiGuideUiState.Streaming(stripPlaceTags(accumulated.toString())))
                    }
                }
                finalRaw = accumulated.toString()
            }

            if (finalRaw.isBlank()) {
                emit(AiGuideUiState.Error("مۆدێلی AI وەڵامی بەتاڵی گەڕاندەوە."))
            } else {
                val validIds = places.map { it.id }.toSet()
                val recommended = extractRecommendedIds(finalRaw, validIds)
                emit(
                    AiGuideUiState.Success(
                        text = stripPlaceTags(finalRaw),
                        recommendedPlaceIds = recommended
                    )
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "AI Map assistant timed out", e)
            emit(AiGuideUiState.Error("کاتی چاوەڕوانیی AI تەواو بوو. تکایە دووبارە هەوڵبدەرەوە."))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Map assistant failed", e)
            emit(AiGuideUiState.Error(e.localizedMessage ?: "کێشە لە پەیوەندیکردن بە AI ڕوویدا."))
        }
    }

    suspend fun generatePlaceVoiceNarration(
        place: TouristPlace,
        distanceKm: Double?,
        durationMinutes: Int?,
        firstRouteStepKu: String?
    ): Result<String> {
        return try {
            val distText = distanceKm?.let {
                String.format(Locale.US, "%.1f کیلۆمەتر", it)
            } ?: place.distanceFromCenterKu
            val etaText = durationMinutes?.let { "$it خولەک" } ?: "کاتی ئاسایی"
            val stepHint = firstRouteStepKu?.let { "یەکەم هەنگاوی ڕێگا: $it" } ?: ""

            val prompt = """
                بۆ گەشتیارێک کە ئەم شوێنەی لەسەر نەخشە هەڵبژاردووە، ڕێنماییەکی دەنگیی زۆر سەرنجڕاکێش و ڕوون بە کوردی سۆرانی لە ٢ بۆ ٣ ڕستەی کورتدا بنووسە کە بۆ خوێندنەوەی دەنگی گونجاو بێت (بەبێ سیمبولی مارکداون و بێ تاگی PLACE):
                - ناوی شوێن: ${place.nameKu} (${place.subtitleKu})
                - دووری و کات: $distText، نزیکەی $etaText بە ئۆتۆمبێل
                - باشترین وەرز: ${place.bestSeasonKu}
                - زانیاری: ${place.guideOverviewKu}
                - ڕێنمایی: ${place.visitorTipsKu}
                $stepHint
            """.trimIndent()

            val narration = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }.trim()

            if (narration.isBlank()) {
                Result.failure(IllegalStateException("وەڵامی دەنگی AI بەتاڵ بوو."))
            } else {
                Result.success(stripPlaceTags(narration))
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice narration timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice narration failed", e)
            Result.failure(e)
        }
    }

    private fun buildMapContextPrompt(
        places: List<TouristPlace>,
        selectedPlace: TouristPlace?,
        userLat: Double?,
        userLng: Double?,
        routeResult: HalabjaRouteResult?
    ): String {
        val sb = StringBuilder()
        if (userLat != null && userLng != null) {
            sb.appendLine("شوێنی ئێستای بەکارهێنەر (GPS): $userLat, $userLng")
        } else {
            sb.appendLine("شوێنی دەستپێکی خەمڵێنراو: ناوەندی شاری هەڵەبجە (35.1785, 45.9868)")
        }
        if (selectedPlace != null) {
            sb.appendLine("شوێنی هەڵبژێردراو لەسەر نەخشە: ${selectedPlace.nameKu} (id=${selectedPlace.id}) - ${selectedPlace.subtitleKu}")
            if (routeResult != null) {
                sb.appendLine(
                    "زانیاریی ڕێگای ئێستا: ${String.format(Locale.US, "%.1f", routeResult.distanceKm)} کم، نزیکەی ${routeResult.durationMinutes} خولەک."
                )
            }
        }
        sb.appendLine("لیستی شوێنە بەردەستەکانی هەڵەبجە:")
        val sortedPlaces = if (userLat != null && userLng != null) {
            places.sortedBy {
                HalabjaRouteService.distanceKmBetween(userLat, userLng, it.latitude, it.longitude)
            }
        } else {
            places
        }
        sortedPlaces.take(26).forEach { p ->
            val km = if (userLat != null && userLng != null) {
                String.format(Locale.US, "%.1f کم لە تۆوە", HalabjaRouteService.distanceKmBetween(userLat, userLng, p.latitude, p.longitude))
            } else {
                p.distanceFromCenterKu
            }
            sb.appendLine("- id=${p.id} | ${p.nameKu} (${p.region.titleKu}, ${p.category.labelKu}) | دووری: $km | وەرز: ${p.bestSeasonKu} | ${p.subtitleKu}")
        }
        return sb.toString()
    }

    private fun extractRecommendedIds(text: String, validIds: Set<String>): List<String> {
        return PLACE_TAG_REGEX.findAll(text)
            .map { it.groupValues[1].trim() }
            .filter { it in validIds }
            .distinct()
            .toList()
    }

    private fun stripPlaceTags(text: String): String =
        text.replace(PLACE_TAG_REGEX, "").replace(Regex("\\s{2,}"), " ").trim()

    private companion object {
        const val TAG = "HalabjaAiGuideRepo"
        const val PRIMARY_TIMEOUT_MS = 25_000L
        const val FALLBACK_TIMEOUT_MS = 35_000L
        val PLACE_TAG_REGEX = Regex("""\[\[PLACE:([a-zA-Z0-9_\-]+)]]""")
        val TRANSIENT_HTTP_STATUS_REGEX = Regex("""\b(?:429|503|504)\b""")
        val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("""\b(?:400|401|403)\b""")
        val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
            "unavailable",
            "overloaded",
            "high demand",
            "resource exhausted",
            "resource_exhausted",
            "quota",
            "rate limit",
            "too many requests",
            "deadline exceeded"
        )
    }
}
