package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.remote.AiGuideUiState
import com.example.data.remote.AiMapMessage
import com.example.data.remote.HalabjaAiGuideRepository
import com.example.data.remote.HalabjaRouteResult
import com.example.data.remote.HalabjaRouteService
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
import java.util.UUID

data class HalabjaMapUiState(
    val selectedPlace: TouristPlace? = null,
    val regionFilter: TouristRegion? = null,
    val searchQuery: String = "",
    val isTerrainMap: Boolean = false,
    val userLat: Double? = null,
    val userLng: Double? = null,
    val hasLocationPermission: Boolean = false,
    val activeRoute: HalabjaRouteResult? = null,
    val isRouteLoading: Boolean = false,
    val currentStepIndex: Int = 0,
    val isVoiceNavigationActive: Boolean = false,
    val isAiNarrationLoading: Boolean = false,
    val aiNarrationText: String? = null,
    val aiErrorMessage: String? = null,
    val aiState: AiGuideUiState = AiGuideUiState.Idle,
    val aiMessages: List<AiMapMessage> = listOf(
        AiMapMessage(
            id = "welcome",
            isUser = false,
            text = "سڵاو! من ڕێبەری زیرەکی نەخشەی هەڵەبجەم. پرسیارم لێ بکە دەربارەی نزیکترین شوێن، پلانی گەشت بۆ هەورامان و ئەحمەدئاوا، یان ڕێگای هەر شوێنێک!"
        )
    )
)

class HalabjaMapViewModel(
    private val aiRepository: HalabjaAiGuideRepository = HalabjaAiGuideRepository()
) : ViewModel() {

    private val _uiState = MutableStateFlow(HalabjaMapUiState())
    val uiState: StateFlow<HalabjaMapUiState> = _uiState.asStateFlow()

    private var routeJob: Job? = null
    private var aiChatJob: Job? = null
    private var aiNarrationJob: Job? = null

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
                aiNarrationText = null
            )
        }
    }

    fun fetchRouteTo(
        place: TouristPlace,
        autoSpeakFirstStep: Boolean = false,
        voiceSpeaker: KurdishVoiceSpeaker? = null
    ) {
        routeJob?.cancel()
        routeJob = viewModelScope.launch {
            _uiState.update { it.copy(isRouteLoading = true, selectedPlace = place) }
            val startLat = _uiState.value.userLat ?: HALABJA_CENTER_LAT
            val startLng = _uiState.value.userLng ?: HALABJA_CENTER_LNG
            val route = HalabjaRouteService.fetchDrivingRoute(
                startLat = startLat,
                startLng = startLng,
                endLat = place.latitude,
                endLng = place.longitude,
                destinationNameKu = place.nameKu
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
                val kmStr = String.format(java.util.Locale.US, "%.1f", route.distanceKm)
                val firstStep = route.steps.firstOrNull()?.instructionKu.orEmpty()
                voiceSpeaker.speak(
                    "ڕێنمایی بەرەو ${place.nameKu} دەستی پێ کرد. دووری $kmStr کیلۆمەترە و نزیکەی $mins خولەک دەخایەنێت. $firstStep"
                )
            }
        }
    }

    fun startVoiceRouteGuidance(voiceSpeaker: KurdishVoiceSpeaker) {
        val state = _uiState.value
        val place = state.selectedPlace ?: return
        val route = state.activeRoute
        if (route == null) {
            fetchRouteTo(place, autoSpeakFirstStep = true, voiceSpeaker = voiceSpeaker)
            return
        }
        _uiState.update { it.copy(isVoiceNavigationActive = true) }
        val step = route.steps.getOrNull(state.currentStepIndex)
        val kmStr = String.format(java.util.Locale.US, "%.1f", route.distanceKm)
        val text = if (state.currentStepIndex == 0 && step != null) {
            "ڕێنمایی بەرەو ${place.nameKu}، دووری $kmStr کیلۆمەتر و نزیکەی ${route.durationMinutes} خولەک. ${step.instructionKu}"
        } else {
            step?.instructionKu ?: "ڕێنمایی بەرەو ${place.nameKu}"
        }
        voiceSpeaker.speak(text)
    }

    fun stepForward(voiceSpeaker: KurdishVoiceSpeaker) {
        val route = _uiState.value.activeRoute ?: return
        val nextIdx = (_uiState.value.currentStepIndex + 1).coerceAtMost(route.steps.lastIndex)
        _uiState.update { it.copy(currentStepIndex = nextIdx, isVoiceNavigationActive = true) }
        route.steps.getOrNull(nextIdx)?.let { voiceSpeaker.speak(it.instructionKu) }
    }

    fun stepBackward(voiceSpeaker: KurdishVoiceSpeaker) {
        val route = _uiState.value.activeRoute ?: return
        val prevIdx = (_uiState.value.currentStepIndex - 1).coerceAtLeast(0)
        _uiState.update { it.copy(currentStepIndex = prevIdx, isVoiceNavigationActive = true) }
        route.steps.getOrNull(prevIdx)?.let { voiceSpeaker.speak(it.instructionKu) }
    }

    fun speakAiBriefingForPlace(place: TouristPlace, voiceSpeaker: KurdishVoiceSpeaker) {
        aiNarrationJob?.cancel()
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
                distanceKm = distKm,
                durationMinutes = route?.durationMinutes,
                firstRouteStepKu = route?.steps?.firstOrNull()?.instructionKu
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
                    voiceSpeaker.speak(narration)
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            isAiNarrationLoading = false,
                            aiErrorMessage = err.localizedMessage ?: "نەتوانرا ڕێنمایی AI دروست بکرێت."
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
                                voiceSpeaker.speak(state.text)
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

    companion object {
        const val HALABJA_CENTER_LAT = 35.1785
        const val HALABJA_CENTER_LNG = 45.9868
    }
}
