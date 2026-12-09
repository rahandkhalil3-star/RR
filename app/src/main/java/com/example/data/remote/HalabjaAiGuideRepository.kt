package com.example.data.remote

import android.util.Log
import com.example.model.MapGuideLanguage
import com.example.model.TouristPlace
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.Locale

data class AiMapMessage(
    val id: String,
    val isUser: Boolean,
    val text: String,
    val recommendedPlaceIds: List<String> = emptyList(),
    val isStreaming: Boolean = false
)

data class VoiceRouteInterpretation(
    val transcript: String,
    val matchedPlaceId: String?,
    val reply: String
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
            ١. بە تەواوی پابەند بە بەو زمانەی لە پرسیارەکەدا دیاری کراوە (کوردی سۆرانی، English، یان العربية).
            ٢. زانیارییەکانت تەنها لەسەر بنەمای لیستی شوێنە گەشتیارییەکانی هەڵەبجە، کۆردینەیت، دووری لە بەکارهێنەر و ڕێگای ئێستا بێت کە لەگەڵ پرسیارەکەدا پێت دەدرێت. هەرگیز ناوی شوێن یان دووری دروستکراو مەنووسە.
            ٣. وەڵامەکان پوخت و گونجاو بن بۆ خوێندنەوەی دەنگی لە کاتی گەشت و شۆفێریدا (٢ تا ٥ ڕستەی ڕوون، بەبێ مارکداونی * یان #).
            ٤. هەر کاتێک پێشنیاری شوێنێک یان چەند شوێنێکی ناو لیستەکە دەکەیت، لە کۆتایی وەڵامەکەدا کۆدە ڕاستەکەی ناو لیستەکە بەم شێوەیە بنووسە بۆ ئەوەی لەسەر نەخشە پیشان بدرێت: [[PLACE:id]].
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

    private val voiceRouteSchema = Schema.obj(
        properties = mapOf(
            "transcript" to Schema.string(description = "What the traveler said in Kurdish, English, or Arabic"),
            "matchedPlaceId" to Schema.string(description = "Exact matching place id from the Halabja list, or empty string if none"),
            "reply" to Schema.string(description = "Short warm spoken reply in the requested language without markdown")
        )
    )

    private fun createVoiceRouteModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = voiceRouteSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryVoiceRouteModel by lazy {
        createVoiceRouteModel(modelName = "gemini-4-hydrogen", level = ThinkingLevel.LOW)
    }

    private val fallbackVoiceRouteModel by lazy {
        createVoiceRouteModel(modelName = "gemini-3.5-flash-lite", level = ThinkingLevel.MINIMAL)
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
        primary: GenerativeModel = primaryModel,
        fallback: GenerativeModel = fallbackModel,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary Gemini model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary Gemini model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private fun languageInstruction(language: MapGuideLanguage): String = when (language) {
        MapGuideLanguage.KURDISH -> "زمانی داواکراو: کوردی سۆرانی (Kurdish Sorani). تەنها بە کوردی سۆرانی وەڵام بدەرەوە."
        MapGuideLanguage.ENGLISH -> "Required response language: Natural, warm English only. Translate any Halabja place names or tips smoothly into English."
        MapGuideLanguage.ARABIC -> "اللغة المطلوبة للإجابة: اللغة العربية الفصحى الدافئة والواضحة فقط. اذكر أسماء الأماكن بوضوح بالعربية."
    }

    fun streamMapAssistantReply(
        userPrompt: String,
        language: MapGuideLanguage,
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
            val fullUserMessage = "${languageInstruction(language)}\n\n$contextBlock\n\nTraveler question:\n$userPrompt"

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
                emit(
                    AiGuideUiState.Error(
                        when (language) {
                            MapGuideLanguage.ENGLISH -> "AI returned an empty response."
                            MapGuideLanguage.ARABIC -> "أعاد الذكاء الاصطناعي استجابة فارغة."
                            MapGuideLanguage.KURDISH -> "مۆدێلی AI وەڵامی بەتاڵی گەڕاندەوە."
                        }
                    )
                )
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
            emit(
                AiGuideUiState.Error(
                    when (language) {
                        MapGuideLanguage.ENGLISH -> "AI timed out. Please try again."
                        MapGuideLanguage.ARABIC -> "انتهت مهلة الذكاء الاصطناعي. يرجى المحاولة مرة أخرى."
                        MapGuideLanguage.KURDISH -> "کاتی چاوەڕوانیی AI تەواو بوو. تکایە دووبارە هەوڵبدەرەوە."
                    }
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "AI Map assistant failed", e)
            emit(AiGuideUiState.Error(e.localizedMessage ?: "AI connection error."))
        }
    }

    suspend fun generatePlaceVoiceNarration(
        place: TouristPlace,
        language: MapGuideLanguage,
        distanceKm: Double?,
        durationMinutes: Int?,
        firstRouteStep: String?
    ): Result<String> {
        return try {
            val distText = distanceKm?.let {
                when (language) {
                    MapGuideLanguage.KURDISH -> String.format(Locale.US, "%.1f کیلۆمەتر", it)
                    MapGuideLanguage.ENGLISH -> String.format(Locale.US, "%.1f km", it)
                    MapGuideLanguage.ARABIC -> String.format(Locale.US, "%.1f كم", it)
                }
            } ?: place.distanceFromCenterKu

            val etaText = durationMinutes?.let { mins ->
                when (language) {
                    MapGuideLanguage.KURDISH -> "$mins خولەک"
                    MapGuideLanguage.ENGLISH -> "$mins min"
                    MapGuideLanguage.ARABIC -> "$mins دقيقة"
                }
            } ?: ""

            val prompt = """
                ${languageInstruction(language)}
                Write 2 to 3 concise, warm spoken guide sentences suitable for audio narration (no markdown symbols like * or #, and no [[PLACE:...]] tags) for a traveler heading to this place in Halabja:
                - Place name: ${place.nameKu} (${place.subtitleKu})
                - Distance & ETA: $distText ${if (etaText.isNotEmpty()) "($etaText by car)" else ""}
                - Best season: ${place.bestSeasonKu}
                - Overview: ${place.guideOverviewKu}
                - Tips: ${place.visitorTipsKu}
                ${firstRouteStep?.let { "- First route direction: $it" } ?: ""}
            """.trimIndent()

            val narration = runWithFallback { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }.trim()

            if (narration.isBlank()) {
                Result.failure(IllegalStateException("Empty AI voice narration"))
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

    suspend fun interpretVoiceDestination(
        audioBytes: ByteArray,
        language: MapGuideLanguage,
        places: List<TouristPlace>,
        userLat: Double?,
        userLng: Double?
    ): Result<VoiceRouteInterpretation> {
        return try {
            val catalogLines = buildString {
                places.forEach { p ->
                    val dist = if (userLat != null && userLng != null) {
                        String.format(
                            Locale.US,
                            "%.1f km",
                            HalabjaRouteService.distanceKmBetween(userLat, userLng, p.latitude, p.longitude)
                        )
                    } else {
                        p.distanceFromCenterKu
                    }
                    appendLine("id=${p.id} | ${p.nameKu} | ${p.subtitleKu} | distance=$dist")
                }
            }

            val promptContent = content {
                inlineData(audioBytes, "audio/mp4")
                text(
                    """
                    ${languageInstruction(language)}
                    Listen carefully to the traveler's voice audio (they may speak Kurdish Sorani like "ئەچم بۆ ئەحمەدئاوا" or "بمبە بۆ تەوێڵە", English, or Arabic).
                    Catalog of Halabja & surrounding places:
                    $catalogLines

                    Return strict JSON with:
                    - transcript: exact or clean transcription of what the user said.
                    - matchedPlaceId: the single best matching `id` from the catalog above if the user named a destination (e.g., Ahmad Awa, Zalm, Khurmal, Tawela, Biyara, Anab, Ababeyli, Sirwan, Balambo, Nawroli, Shnroy, Monument, Bazaar, Chawg, Sazan, Darashish, Zamaqi, etc.), or "" if they asked a general question without a single destination.
                    - reply: a friendly 1-2 sentence spoken response in the requested language confirming the route or answering their question.
                    """.trimIndent()
                )
            }

            val jsonText = runWithFallback(
                primary = primaryVoiceRouteModel,
                fallback = fallbackVoiceRouteModel
            ) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(promptContent).collect { chunk ->
                    chunk.text?.let { buffer.append(it) }
                }
                buffer.toString()
            }.trim()

            if (jsonText.isBlank()) {
                return Result.failure(IllegalStateException("Empty voice route response"))
            }

            val obj = JSONObject(jsonText)
            val transcript = obj.optString("transcript", "").trim()
            val rawId = obj.optString("matchedPlaceId", "").trim()
            val validIds = places.map { it.id }.toSet()
            val matchedId = rawId.takeIf { it in validIds }
            val reply = stripPlaceTags(obj.optString("reply", "").trim())

            Result.success(
                VoiceRouteInterpretation(
                    transcript = transcript,
                    matchedPlaceId = matchedId,
                    reply = reply
                )
            )
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Voice destination recognition timed out", e)
            Result.failure(e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Voice destination recognition failed", e)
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
            sb.appendLine("User GPS location: $userLat, $userLng")
        } else {
            sb.appendLine("Estimated starting point: Halabja city center (35.1785, 45.9868)")
        }
        if (selectedPlace != null) {
            sb.appendLine("Currently selected place on map: ${selectedPlace.nameKu} (id=${selectedPlace.id}) - ${selectedPlace.subtitleKu}")
            if (routeResult != null) {
                sb.appendLine(
                    "Active route info: ${String.format(Locale.US, "%.1f", routeResult.distanceKm)} km, ~${routeResult.durationMinutes} min."
                )
            }
        }
        sb.appendLine("Available places across Halabja Governorate:")
        val sortedPlaces = if (userLat != null && userLng != null) {
            places.sortedBy {
                HalabjaRouteService.distanceKmBetween(userLat, userLng, it.latitude, it.longitude)
            }
        } else {
            places
        }
        sortedPlaces.forEach { p ->
            val km = if (userLat != null && userLng != null) {
                String.format(Locale.US, "%.1f km from user", HalabjaRouteService.distanceKmBetween(userLat, userLng, p.latitude, p.longitude))
            } else {
                p.distanceFromCenterKu
            }
            sb.appendLine("- id=${p.id} | ${p.nameKu} (${p.region.titleKu}, ${p.category.labelKu}) | dist: $km | season: ${p.bestSeasonKu} | ${p.subtitleKu}")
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
        text.replace(PLACE_TAG_REGEX, "")
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim()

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

