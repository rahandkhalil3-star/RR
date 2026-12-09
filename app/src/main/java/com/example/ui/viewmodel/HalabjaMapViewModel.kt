package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AiGuideUiState
import com.example.data.remote.AiMapMessage
import com.example.data.remote.HalabjaAiGuideRepository
import com.example.data.remote.HalabjaRouteResult
import com.example.data.remote.HalabjaRouteService
import com.example.model.MapGuideLanguage
import com.example.model.TouristPlace
import com.example.model.TouristRegion
import com.example.util.KurdishVoiceSpeaker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import java.util.UUID

data class HalabjaMapUiState(
    val selectedPlace: TouristPlace? = null,
    val regionFilter: TouristRegion? = null,
    val searchQuery: String = "",
    val isTerrainMap: Boolean = false,
    val selectedLanguage: MapGuideLanguage = MapGuideLanguage.KURDISH,
    val userLat: Double? = null,
    val userLng: Double? = null,
    val hasLocationPermission: Boolean = false,
    val activeRoute: HalabjaRouteResult? = null,
    val isRouteLoading: Boolean = false,
    val currentStepIndex: Int = 0,
    val isVoiceNavigationActive: Boolean = false,
    val isRecordingVoiceCommand: Boolean = false,
    val isProcessingVoiceCommand: Boolean = false,
    val lastSpokenTranscript: String? = null,
    val isAiNarrationLoading: Boolean = false,
    val aiNarrationText: String? = null,
    val aiErrorMessage: String? = null,
    val aiState: AiGuideUiState = AiGuideUiState.Idle,
    val aiMessages: List<AiMapMessage> = listOf(
        AiMapMessage(
            id = "welcome",
            isUser = false,
            text = welcomeMessageFor(MapGuideLanguage.KURDISH)
        )
    )
)

private fun welcomeMessageFor(language: MapGuideLanguage): String = when (language) {
    MapGuideLanguage.KURDISH ->
        "سڵاو! من ڕێبەری زیرەکی نەخشەی هەڵەبجەم. دەتوانیت بنووسیت یان بە دەنگ پێم بڵێیت «ئەچم بۆ ئەحمەدئاوا» یان «بمبە بۆ نەوڕۆڵی» تا خۆم شوێنەکە دیاری بکەم و هێڵی ڕێگاکەت بۆ بکێشم!"
    MapGuideLanguage.ENGLISH ->
        "Hello! I am the Halabja Smart Map AI Guide. Type or tap the microphone and say where you want to go (e.g. \"Take me to Ahmad Awa\" or \"Tawela\") and I will draw the road route and guide you!"
    MapGuideLanguage.ARABIC ->
        "مرحباً! أنا المرشد الذكي لخريطة حلبجة. يمكنك الكتابة أو التحدث عبر الميكروفون وقول «أريد الذهاب إلى أحمد آوا» أو «سيروان» لأحدد لك المكان وأرسم مسار الطريق!"
}

class HalabjaMapViewModel(
    private val aiRepository: HalabjaAiGuideRepository = HalabjaAiGuideRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HalabjaMapUiState())
    val uiState: StateFlow<HalabjaMapUiState> = _uiState.asStateFlow()

    private var routeJob: Job? = null
    private var aiChatJob: Job? = null
    private var aiNarrationJob: Job? = null
    private var voiceCommandJob: Job? = null

    fun setLocationPermission(granted: Boolean) {
        _uiState.update { it.copy(hasLocationPermission = granted) }
    }

    fun updateUserLocation(lat: Double, lng: Double) {
        _uiState.update { it.copy(userLat = lat, userLng = lng) }
    }

    fun setRegionFilter(region: TouristRegion?) {
        _uiState.update { it.copy(regionFilter = region) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun toggleMapStyle() {
        _uiState.update { it.copy(isTerrainMap = !it.isTerrainMap) }
    }

    fun setLanguage(language: MapGuideLanguage, voiceSpeaker: KurdishVoiceSpeaker? = null) {
        if (_uiState.value.selectedLanguage == language) return
        voiceSpeaker?.stop()
        _uiState.update { current ->
            val updatedMessages = if (current.aiMessages.size == 1 && current.aiMessages.first().id == "welcome") {
                listOf(AiMapMessage(id = "welcome", isUser = false, text = welcomeMessageFor(language)))
            } else {
                current.aiMessages
            }
            current.copy(
                selectedLanguage = language,
                aiNarrationText = null,
                aiErrorMessage = null,
                aiMessages = updatedMessages
            )
        }
        _uiState.value.selectedPlace?.let { selected ->
            fetchRouteTo(selected, autoSpeakFirstStep = false, voiceSpeaker = voiceSpeaker)
        }
    }

    fun setRecordingVoiceCommand(recording: Boolean) {
        _uiState.update {
            it.copy(
                isRecordingVoiceCommand = recording,
                aiErrorMessage = if (recording) null else it.aiErrorMessage
            )
        }
    }

    fun selectPlace(
        place: TouristPlace,
        buildRouteImmediately: Boolean = true,
        autoSpeakStep: Boolean = false,
        voiceSpeaker: KurdishVoiceSpeaker? = null
    ) {
        _uiState.update {
            it.copy(
                selectedPlace = place,
                currentStepIndex = 0,
                aiNarrationText = null,
                aiErrorMessage = null
            )
        }
        if (buildRouteImmediately) {
            fetchRouteTo(place, autoSpeakStep, voiceSpeaker)
        }
    }

    fun clearSelection() {
        routeJob?.cancel()
        _uiState.update {
            it.copy(
                selectedPlace = null,
                activeRoute = null,
                isRouteLoading = false,
                currentStepIndex = 0,
                isVoiceNavigationActive = false,
                aiNarrationText = null,
                lastSpokenTranscript = null
            )
        }
    }

    fun fetchRouteTo(
        place: TouristPlace,
        autoSpeakFirstStep: Boolean = false,
        voiceSpeaker: KurdishVoiceSpeaker? = null
    ) {
        routeJob?.cancel()
        val lang = _uiState.value.selectedLanguage
        routeJob = viewModelScope.launch {
            _uiState.update { it.copy(isRouteLoading = true, selectedPlace = place) }
            val startLat = _uiState.value.userLat ?: HALABJA_CENTER_LAT
            val startLng = _uiState.value.userLng ?: HALABJA_CENTER_LNG
            val route = HalabjaRouteService.fetchDrivingRoute(
                startLat = startLat,
                startLng = startLng,
                endLat = place.latitude,
                endLng = place.longitude,
                destinationName = place.nameKu,
                language = lang
            )
            _uiState.update {
                it.copy(
                    activeRoute = route,
                    isRouteLoading = false,
                    currentStepIndex = 0,
                    isVoiceNavigationActive = autoSpeakFirstStep
                )
            }
            if (autoSpeakFirstStep && voiceSpeaker != null) {
                val mins = route.durationMinutes
                val kmStr = String.format(Locale.US, "%.1f", route.distanceKm)
                val firstStep = route.steps.firstOrNull()?.instructionKu.orEmpty()
                val intro = when (lang) {
                    MapGuideLanguage.KURDISH ->
                        "ڕێنمایی بەرەو ${place.nameKu} دەستی پێ کرد. دووری $kmStr کیلۆمەترە و نزیکەی $mins خولەک دەخایەنێت. $firstStep"
                    MapGuideLanguage.ENGLISH ->
                        "Starting route to ${place.nameKu}. Distance is $kmStr km, about $mins minutes. $firstStep"
                    MapGuideLanguage.ARABIC ->
                        "بدء التوجيه إلى ${place.nameKu}. المسافة $kmStr كم، حوالي $mins دقيقة. $firstStep"
                }
                voiceSpeaker.speak(intro, language = lang)
            }
        }
    }

    fun startVoiceRouteGuidance(voiceSpeaker: KurdishVoiceSpeaker) {
        val state = _uiState.value
        val place = state.selectedPlace ?: return
        val lang = state.selectedLanguage
        val route = state.activeRoute
        if (route == null) {
            fetchRouteTo(place, autoSpeakFirstStep = true, voiceSpeaker = voiceSpeaker)
            return
        }
        _uiState.update { it.copy(isVoiceNavigationActive = true) }
        val step = route.steps.getOrNull(state.currentStepIndex)
        val kmStr = String.format(Locale.US, "%.1f", route.distanceKm)
        val text = if (state.currentStepIndex == 0 && step != null) {
            when (lang) {
                MapGuideLanguage.KURDISH ->
                    "ڕێنمایی بەرەو ${place.nameKu}، دووری $kmStr کیلۆمەتر و نزیکەی ${route.durationMinutes} خولەک. ${step.instructionKu}"
                MapGuideLanguage.ENGLISH ->
                    "Route to ${place.nameKu}, $kmStr km and about ${route.durationMinutes} minutes. ${step.instructionKu}"
                MapGuideLanguage.ARABIC ->
                    "التوجيه نحو ${place.nameKu}، المسافة $kmStr كم وحوالي ${route.durationMinutes} دقيقة. ${step.instructionKu}"
            }
        } else {
            step?.instructionKu ?: place.nameKu
        }
        voiceSpeaker.speak(text, language = lang)
    }

    fun stepForward(voiceSpeaker: KurdishVoiceSpeaker) {
        val state = _uiState.value
        val route = state.activeRoute ?: return
        val nextIdx = (state.currentStepIndex + 1).coerceAtMost(route.steps.lastIndex)
        _uiState.update { it.copy(currentStepIndex = nextIdx, isVoiceNavigationActive = true) }
        route.steps.getOrNull(nextIdx)?.let {
            voiceSpeaker.speak(it.instructionKu, language = state.selectedLanguage)
        }
    }

    fun stepBackward(voiceSpeaker: KurdishVoiceSpeaker) {
        val state = _uiState.value
        val route = state.activeRoute ?: return
        val prevIdx = (state.currentStepIndex - 1).coerceAtLeast(0)
        _uiState.update { it.copy(currentStepIndex = prevIdx, isVoiceNavigationActive = true) }
        route.steps.getOrNull(prevIdx)?.let {
            voiceSpeaker.speak(it.instructionKu, language = state.selectedLanguage)
        }
    }

    fun speakAiBriefingForPlace(place: TouristPlace, voiceSpeaker: KurdishVoiceSpeaker) {
        aiNarrationJob?.cancel()
        val lang = _uiState.value.selectedLanguage
        aiNarrationJob = viewModelScope.launch {
            _uiState.update { it.copy(isAiNarrationLoading = true, aiErrorMessage = null) }
            val state = _uiState.value
            val route = state.activeRoute?.takeIf { state.selectedPlace?.id == place.id }
            val distKm = route?.distanceKm ?: state.userLat?.let { uLat ->
                state.userLng?.let { uLng ->
                    HalabjaRouteService.distanceKmBetween(uLat, uLng, place.latitude, place.longitude)
                }
            }
            val result = aiRepository.generatePlaceVoiceNarration(
                place = place,
                language = lang,
                distanceKm = distKm,
                durationMinutes = route?.durationMinutes,
                firstRouteStep = route?.steps?.firstOrNull()?.instructionKu
            )
            result.fold(
                onSuccess = { narration ->
                    _uiState.update {
                        it.copy(
                            isAiNarrationLoading = false,
                            aiNarrationText = narration,
                            aiErrorMessage = null
                        )
                    }
                    voiceSpeaker.speak(narration, language = lang)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAiNarrationLoading = false,
                            aiErrorMessage = err.localizedMessage ?: localizedAiError(lang)
                        )
                    }
                }
            )
        }
    }

    fun processSpokenAudioCommand(
        audioBytes: ByteArray?,
        allPlaces: List<TouristPlace>,
        voiceSpeaker: KurdishVoiceSpeaker,
        onNoSinglePlaceMatched: () -> Unit = {}
    ) {
        val lang = _uiState.value.selectedLanguage
        _uiState.update { it.copy(isRecordingVoiceCommand = false) }
        if (audioBytes == null || audioBytes.size < 256) {
            _uiState.update {
                it.copy(
                    aiErrorMessage = when (lang) {
                        MapGuideLanguage.KURDISH -> "دەنگ تۆمار نەکرا؛ تکایە دوگمەی مایکرۆفۆن بگرە و ناوی شوێنێک بڵێ."
                        MapGuideLanguage.ENGLISH -> "No voice detected. Tap the mic and say a destination."
                        MapGuideLanguage.ARABIC -> "لم يتم تسجيل الصوت. اضغط على الميكروفون وقل اسم الوجهة."
                    }
                )
            }
            return
        }

        voiceCommandJob?.cancel()
        voiceCommandJob = viewModelScope.launch {
            _uiState.update { it.copy(isProcessingVoiceCommand = true, aiErrorMessage = null) }
            val snapshot = _uiState.value
            val result = aiRepository.interpretVoiceDestination(
                audioBytes = audioBytes,
                language = lang,
                places = allPlaces,
                userLat = snapshot.userLat,
                userLng = snapshot.userLng
            )
            result.fold(
                onSuccess = { parsed ->
                    val matched = parsed.matchedPlaceId?.let { id ->
                        allPlaces.firstOrNull { it.id == id }
                    }
                    if (matched != null) {
                        _uiState.update {
                            it.copy(
                                isProcessingVoiceCommand = false,
                                lastSpokenTranscript = parsed.transcript.ifBlank { matched.nameKu },
                                aiNarrationText = parsed.reply.ifBlank { null },
                                aiMessages = it.aiMessages + listOfNotNull(
                                    parsed.transcript.takeIf { t -> t.isNotBlank() }?.let { t ->
                                        AiMapMessage(UUID.randomUUID().toString(), isUser = true, text = t)
                                    },
                                    AiMapMessage(
                                        id = UUID.randomUUID().toString(),
                                        isUser = false,
                                        text = parsed.reply.ifBlank { matched.nameKu },
                                        recommendedPlaceIds = listOf(matched.id)
                                    )
                                )
                            )
                        }
                        selectPlace(
                            place = matched,
                            buildRouteImmediately = true,
                            autoSpeakStep = true,
                            voiceSpeaker = voiceSpeaker
                        )
                    } else {
                        val userLine = parsed.transcript.ifBlank {
                            when (lang) {
                                MapGuideLanguage.KURDISH -> "داواکاریی دەنگی"
                                MapGuideLanguage.ENGLISH -> "Voice request"
                                MapGuideLanguage.ARABIC -> "طلب صوتي"
                            }
                        }
                        val replyLine = parsed.reply.ifBlank { localizedNoMatchFallback(lang) }
                        _uiState.update {
                            it.copy(
                                isProcessingVoiceCommand = false,
                                lastSpokenTranscript = parsed.transcript,
                                aiMessages = it.aiMessages + listOf(
                                    AiMapMessage(UUID.randomUUID().toString(), isUser = true, text = userLine),
                                    AiMapMessage(UUID.randomUUID().toString(), isUser = false, text = replyLine)
                                )
                            )
                        }
                        voiceSpeaker.speak(replyLine, language = lang)
                        onNoSinglePlaceMatched()
                    }
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isProcessingVoiceCommand = false,
                            aiErrorMessage = err.localizedMessage ?: localizedAiError(lang)
                        )
                    }
                }
            )
        }
    }

    fun askAiAssistant(
        prompt: String,
        allPlaces: List<TouristPlace>,
        voiceSpeaker: KurdishVoiceSpeaker,
        speakReplyAloud: Boolean = false
    ) {
        val clean = prompt.trim()
        if (clean.isEmpty()) return

        aiChatJob?.cancel()
        val lang = _uiState.value.selectedLanguage
        val userMsg = AiMapMessage(
            id = UUID.randomUUID().toString(),
            isUser = true,
            text = clean
        )
        val assistantMsgId = UUID.randomUUID().toString()
        val historySnapshot = _uiState.value.aiMessages
        _uiState.update {
            it.copy(
                aiErrorMessage = null,
                aiState = AiGuideUiState.Loading,
                aiMessages = it.aiMessages + userMsg + AiMapMessage(
                    id = assistantMsgId,
                    isUser = false,
                    text = "",
                    isStreaming = true
                )
            )
        }

        aiChatJob = viewModelScope.launch {
            try {
                val snapshot = _uiState.value
                aiRepository.streamMapAssistantReply(
                    userPrompt = clean,
                    language = lang,
                    places = allPlaces,
                    selectedPlace = snapshot.selectedPlace,
                    userLat = snapshot.userLat,
                    userLng = snapshot.userLng,
                    routeResult = snapshot.activeRoute,
                    chatHistory = historySnapshot
                ).collect { state ->
                    when (state) {
                        is AiGuideUiState.Idle -> Unit
                        is AiGuideUiState.Loading -> {
                            _uiState.update { it.copy(aiState = state) }
                        }
                        is AiGuideUiState.Streaming -> {
                            _uiState.update { current ->
                                current.copy(
                                    aiState = state,
                                    aiMessages = current.aiMessages.map { msg ->
                                        if (msg.id == assistantMsgId) {
                                            msg.copy(text = state.text, isStreaming = true)
                                        } else {
                                            msg
                                        }
                                    }
                                )
                            }
                        }
                        is AiGuideUiState.Success -> {
                            _uiState.update { current ->
                                current.copy(
                                    aiState = state,
                                    aiMessages = current.aiMessages.map { msg ->
                                        if (msg.id == assistantMsgId) {
                                            msg.copy(
                                                text = state.text,
                                                recommendedPlaceIds = state.recommendedPlaceIds,
                                                isStreaming = false
                                            )
                                        } else {
                                            msg
                                        }
                                    }
                                )
                            }
                            if (speakReplyAloud) {
                                voiceSpeaker.speak(state.text, language = lang)
                            }
                        }
                        is AiGuideUiState.Error -> {
                            _uiState.update { current ->
                                current.copy(
                                    aiState = state,
                                    aiErrorMessage = state.message,
                                    aiMessages = current.aiMessages.filterNot { it.id == assistantMsgId }
                                )
                            }
                        }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            }
        }
    }

    fun clearAiError() {
        _uiState.update { it.copy(aiErrorMessage = null) }
    }

    private fun localizedAiError(lang: MapGuideLanguage): String = when (lang) {
        MapGuideLanguage.KURDISH -> "نەتوانرا پەیوەندی بە AI بکرێت."
        MapGuideLanguage.ENGLISH -> "Could not connect to AI assistant."
        MapGuideLanguage.ARABIC -> "تعذر الاتصال بالمساعد الذكي."
    }

    private fun localizedNoMatchFallback(lang: MapGuideLanguage): String = when (lang) {
        MapGuideLanguage.KURDISH -> "نەمتوانی شوێنێکی دیاریکراو بدۆزمەوە؛ تکایە ناوی شوێنێک وەک ئەحمەدئاوا، تەوێڵە یان نەوڕۆڵی بڵێ."
        MapGuideLanguage.ENGLISH -> "I couldn't match a specific destination. Try saying a place like Ahmad Awa, Tawela, or Nawroli."
        MapGuideLanguage.ARABIC -> "لم أتمكن من تحديد وجهة معينة. جرّب قول مكان مثل أحمد آوا أو تويلة أو نورولي."
    }

    companion object {
        const val HALABJA_CENTER_LAT = 35.1785
        const val HALABJA_CENTER_LNG = 45.9868
    }
}

