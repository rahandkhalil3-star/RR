import SwiftUI
import MapKit
import CoreLocation
import AVFoundation

@MainActor
final class HalabjaIOSLocationManager: NSObject, ObservableObject, CLLocationManagerDelegate {
    @Published var userCoordinate: CLLocationCoordinate2D? = nil
    @Published var isAuthorized: Bool = false

    private let manager = CLLocationManager()

    override init() {
        super.init()
        manager.delegate = self
        manager.desiredAccuracy = kCLLocationAccuracyHundredMeters
    }

    func requestLocation() {
        let status = manager.authorizationStatus
        if status == .notDetermined {
            manager.requestWhenInUseAuthorization()
        } else if status == .authorizedWhenInUse || status == .authorizedAlways {
            isAuthorized = true
            manager.requestLocation()
        }
    }

    nonisolated func locationManagerDidChangeAuthorization(_ manager: CLLocationManager) {
        let status = manager.authorizationStatus
        Task { @MainActor [weak self] in
            guard let self else { return }
            if status == .authorizedWhenInUse || status == .authorizedAlways {
                self.isAuthorized = true
                manager.requestLocation()
            } else {
                self.isAuthorized = false
            }
        }
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didUpdateLocations locations: [CLLocation]) {
        guard let coord = locations.last?.coordinate else { return }
        Task { @MainActor [weak self] in
            self?.userCoordinate = coord
        }
    }

    nonisolated func locationManager(_ manager: CLLocationManager, didFailWithError error: Error) {
        // Fallback smoothly to Halabja center when GPS is unavailable
    }
}

struct HalabjaMapView: View {
    @EnvironmentObject private var store: TouristStore
    @StateObject private var locationManager = HalabjaIOSLocationManager()
    @StateObject private var voicePlayer = HalabjaIOSVoicePlayer()
    @StateObject private var voiceRecorder = HalabjaIOSVoiceRecorder()

    @State private var selectedLanguage: MapGuideLanguage = .kurdish
    @State private var selectedRegionFilter: TouristRegion? = nil
    @State private var isSatelliteMap: Bool = false
    @State private var activeRoute: HalabjaIOSRouteInfo? = nil
    @State private var isRouteLoading: Bool = false
    @State private var currentStepIndex: Int = 0
    @State private var recenterToken: Int = 0
    @State private var detailPlace: TouristPlace? = nil

    // AI Sheet & Voice Command States
    @State private var showAiSheet: Bool = false
    @State private var isProcessingVoiceCmd: Bool = false
    @State private var isGeneratingNarration: Bool = false
    @State private var voiceCommandError: String? = nil
    @State private var aiMessages: [HalabjaIOSAiMessage] = []
    @State private var isAiChatLoading: Bool = false

    @State private var routeTask: Task<Void, Never>? = nil

    private let halabjaCenter = CLLocationCoordinate2D(latitude: 35.1785, longitude: 45.9868)

    private var filteredPlaces: [TouristPlace] {
        let base = selectedRegionFilter == nil
            ? store.allPlaces
            : store.allPlaces.filter { $0.region == selectedRegionFilter }
        guard let userLoc = locationManager.userCoordinate else { return base }
        let userCL = CLLocation(latitude: userLoc.latitude, longitude: userLoc.longitude)
        return base.sorted { a, b in
            let d1 = userCL.distance(from: CLLocation(latitude: a.latitude, longitude: a.longitude))
            let d2 = userCL.distance(from: CLLocation(latitude: b.latitude, longitude: b.longitude))
            return d1 < d2
        }
    }

    var body: some View {
        NavigationStack {
            ZStack {
                HalabjaMKMapRepresentable(
                    places: filteredPlaces,
                    selectedPlace: store.mapFocusedPlace,
                    routeInfo: activeRoute,
                    isSatellite: isSatelliteMap,
                    showsUserLocation: locationManager.isAuthorized,
                    recenterCoordinate: locationManager.userCoordinate ?? halabjaCenter,
                    recenterToken: recenterToken,
                    onSelectPlace: { place in
                        selectPlaceAndRoute(place, speakAfterRoute: false)
                    }
                )
                .ignoresSafeArea(edges: .top)

                // Anchored top controls + non-shifting status pill overlay
                VStack(spacing: 0) {
                    VStack(spacing: 6) {
                        languageSelectorBar
                        regionFilterBar
                    }
                    .padding(.top, 6)

                    // Status banner sits inside its own stable space without pushing map FABs
                    ZStack {
                        if voiceRecorder.isRecording || isProcessingVoiceCmd || isGeneratingNarration || voicePlayer.isPreparing || voicePlayer.isSpeaking || voiceCommandError != nil {
                            topStatusBanner
                                .padding(.horizontal, 12)
                                .padding(.top, 6)
                                .transition(.opacity)
                        }
                    }

                    Spacer()

                    bottomOverlay
                }
                .animation(.easeInOut(duration: 0.2), value: store.mapFocusedPlace?.id)
                .animation(.easeInOut(duration: 0.2), value: voiceRecorder.isRecording)
                .animation(.easeInOut(duration: 0.2), value: voicePlayer.isSpeaking)

                // Right-side floating controls anchored cleanly at vertical center-bottom so banner never shifts them
                VStack {
                    Spacer()
                    HStack {
                        Spacer()
                        VStack(spacing: 10) {
                            Button {
                                isSatelliteMap.toggle()
                            } label: {
                                Image(systemName: isSatelliteMap ? "map.fill" : "globe.asia.australia.fill")
                                    .font(.headline)
                                    .frame(width: 44, height: 44)
                                    .background(.ultraThickMaterial)
                                    .foregroundColor(HalabjaTheme.emerald)
                                    .clipShape(Circle())
                                    .shadow(radius: 3)
                            }
                            .accessibilityLabel("Map style")

                            Button {
                                locationManager.requestLocation()
                                recenterToken += 1
                            } label: {
                                Image(systemName: "location.fill")
                                    .font(.headline)
                                    .frame(width: 44, height: 44)
                                    .background(.ultraThickMaterial)
                                    .foregroundColor(HalabjaTheme.emerald)
                                    .clipShape(Circle())
                                    .shadow(radius: 3)
                            }
                            .accessibilityLabel("My location")

                            Button {
                                toggleVoiceDestinationCommand()
                            } label: {
                                HStack(spacing: 6) {
                                    Image(systemName: voiceRecorder.isRecording ? "stop.fill" : "mic.fill")
                                        .font(.subheadline.bold())
                                    Text(micButtonLabel)
                                        .font(.caption.bold())
                                }
                                .padding(.horizontal, 12)
                                .frame(height: 44)
                                .background(voiceRecorder.isRecording ? HalabjaTheme.crimson : HalabjaTheme.gold)
                                .foregroundColor(voiceRecorder.isRecording ? .white : Color.black.opacity(0.88))
                                .clipShape(Capsule())
                                .shadow(radius: 4)
                            }
                            .disabled(isProcessingVoiceCmd)

                            Button {
                                showAiSheet = true
                            } label: {
                                HStack(spacing: 6) {
                                    Image(systemName: "sparkles")
                                        .font(.subheadline.bold())
                                    Text(aiButtonLabel)
                                        .font(.caption.bold())
                                }
                                .padding(.horizontal, 14)
                                .frame(height: 44)
                                .background(HalabjaTheme.emerald)
                                .foregroundColor(.white)
                                .clipShape(Capsule())
                                .shadow(radius: 4)
                            }
                        }
                        .padding(.trailing, 12)
                        .padding(.bottom, store.mapFocusedPlace != nil ? 265 : 108)
                    }
                }
            }
            .onAppear {
                locationManager.requestLocation()
                if let focused = store.mapFocusedPlace {
                    selectPlaceAndRoute(focused, speakAfterRoute: false)
                }
            }
            .onChange(of: store.mapFocusedPlace?.id) { newId in
                if let newId, let matched = store.allPlaces.first(where: { $0.id == newId }) {
                    if activeRoute?.routeKey.hasPrefix("\(matched.id)_") != true {
                        selectPlaceAndRoute(matched, speakAfterRoute: false)
                    }
                }
            }
            .sheet(item: $detailPlace) { place in
                NavigationStack {
                    DetailView(place: place)
                        .environmentObject(store)
                }
            }
            .sheet(isPresented: $showAiSheet) {
                HalabjaIOSAiSheet(
                    selectedLanguage: $selectedLanguage,
                    places: store.allPlaces,
                    selectedPlace: store.mapFocusedPlace,
                    messages: $aiMessages,
                    isLoading: $isAiChatLoading,
                    isRecordingVoice: voiceRecorder.isRecording,
                    isProcessingVoice: isProcessingVoiceCmd,
                    voicePlayer: voicePlayer,
                    onSelectLanguage: { switchLanguage($0) },
                    onSendPrompt: { sendAiChatPrompt($0) },
                    onToggleMic: { toggleVoiceDestinationCommand() },
                    onSelectPlace: { place in
                        showAiSheet = false
                        selectPlaceAndRoute(place, speakAfterRoute: true)
                    }
                )
            }
        }
    }

    // MARK: - Top Language & Filter Bars

    private var languageSelectorBar: some View {
        HStack(spacing: 6) {
            ForEach(MapGuideLanguage.allCases) { lang in
                let isSelected = selectedLanguage == lang
                Button {
                    switchLanguage(lang)
                } label: {
                    Text(lang.nativeLabel)
                        .font(.caption.bold())
                        .padding(.horizontal, 12)
                        .padding(.vertical, 6)
                        .background(isSelected ? HalabjaTheme.emerald : Color(.systemBackground).opacity(0.92))
                        .foregroundColor(isSelected ? .white : .primary)
                        .clipShape(Capsule())
                }
            }
        }
        .padding(4)
        .background(.ultraThinMaterial)
        .clipShape(Capsule())
        .shadow(color: .black.opacity(0.12), radius: 4, y: 2)
    }

    private var regionFilterBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                Button {
                    selectedRegionFilter = nil
                } label: {
                    Text(allChipLabel)
                        .font(.caption.bold())
                        .padding(.horizontal, 12)
                        .padding(.vertical, 7)
                        .background(selectedRegionFilter == nil ? HalabjaTheme.emerald : Color(.systemBackground).opacity(0.92))
                        .foregroundColor(selectedRegionFilter == nil ? .white : .primary)
                        .clipShape(Capsule())
                }
                ForEach(store.publishedRegions) { reg in
                    Button {
                        selectedRegionFilter = reg.region
                    } label: {
                        Text(reg.titleKu)
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 7)
                            .background(selectedRegionFilter == reg.region ? reg.region.accentColor : Color(.systemBackground).opacity(0.92))
                            .foregroundColor(selectedRegionFilter == reg.region ? .white : .primary)
                            .clipShape(Capsule())
                    }
                }
            }
            .padding(.horizontal, 12)
        }
    }

    @ViewBuilder
    private var topStatusBanner: some View {
        if voiceRecorder.isRecording {
            HStack(spacing: 8) {
                Image(systemName: "mic.circle.fill")
                    .foregroundColor(.white)
                Text(listeningStatusLabel)
                    .font(.caption.bold())
                    .foregroundColor(.white)
                    .lineLimit(2)
                Spacer()
                Button {
                    stopAndProcessVoiceCommand()
                } label: {
                    Image(systemName: "stop.circle.fill")
                        .font(.title3)
                        .foregroundColor(.white)
                }
            }
            .padding(10)
            .background(HalabjaTheme.crimson.opacity(0.95))
            .clipShape(RoundedRectangle(cornerRadius: 14))
        } else if isProcessingVoiceCmd || isGeneratingNarration || voicePlayer.isPreparing {
            HStack(spacing: 8) {
                ProgressView()
                    .tint(HalabjaTheme.gold)
                Text(preparingStatusLabel)
                    .font(.caption.bold())
                    .foregroundColor(.white)
                Spacer()
            }
            .padding(10)
            .background(HalabjaTheme.emerald.opacity(0.95))
            .clipShape(RoundedRectangle(cornerRadius: 14))
        } else if voicePlayer.isSpeaking, let spoken = voicePlayer.currentText {
            HStack(spacing: 8) {
                Image(systemName: "speaker.wave.2.fill")
                    .foregroundColor(HalabjaTheme.gold)
                Text(spoken)
                    .font(.caption)
                    .foregroundColor(.white)
                    .lineLimit(2)
                Spacer()
                Button {
                    voicePlayer.stop()
                } label: {
                    Image(systemName: "stop.circle.fill")
                        .font(.title3)
                        .foregroundColor(.white)
                }
            }
            .padding(10)
            .background(HalabjaTheme.emerald.opacity(0.95))
            .clipShape(RoundedRectangle(cornerRadius: 14))
        } else if let err = voiceCommandError {
            HStack(spacing: 8) {
                Image(systemName: "exclamationmark.triangle.fill")
                    .foregroundColor(HalabjaTheme.gold)
                Text(err)
                    .font(.caption)
                    .foregroundColor(.white)
                    .lineLimit(2)
                Spacer()
                Button {
                    voiceCommandError = nil
                } label: {
                    Image(systemName: "xmark.circle.fill")
                        .foregroundColor(.white)
                }
            }
            .padding(10)
            .background(Color.black.opacity(0.84))
            .clipShape(RoundedRectangle(cornerRadius: 14))
        }
    }

    // MARK: - Bottom Overlay (Selected Place Card OR Quick Carousel)

    @ViewBuilder
    private var bottomOverlay: some View {
        if let selected = store.mapFocusedPlace {
            VStack(alignment: .leading, spacing: 10) {
                HStack(spacing: 10) {
                    BundleImageView(
                        imageName: selected.bannerName,
                        customImageBase64: selected.customImageBase64,
                        customImageUrl: selected.customImageUrl
                    )
                    .frame(width: 58, height: 58)
                    .clipShape(RoundedRectangle(cornerRadius: 12))

                    VStack(alignment: .leading, spacing: 3) {
                        Text(store.regionTitle(selected.region))
                            .font(.caption2.bold())
                            .foregroundColor(selected.region.accentColor)
                        Text(selected.nameKu)
                            .font(.headline)
                            .lineLimit(1)
                        if let route = activeRoute {
                            Text(localizedDistanceEta(km: route.distanceKm, mins: route.durationMinutes))
                                .font(.caption.bold())
                                .foregroundColor(Color(red: 0.10, green: 0.45, blue: 0.91))
                        } else {
                            Text(selected.distanceFromCenterKu)
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    }

                    Spacer()

                    Button {
                        routeTask?.cancel()
                        store.mapFocusedPlace = nil
                        activeRoute = nil
                        voicePlayer.stop()
                    } label: {
                        Image(systemName: "xmark.circle.fill")
                            .font(.title3)
                            .foregroundColor(.secondary)
                    }
                }

                if isRouteLoading {
                    HStack(spacing: 8) {
                        ProgressView()
                        Text(routeLoadingLabel)
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }
                } else if let route = activeRoute, !route.steps.isEmpty {
                    let safeIdx = min(max(0, currentStepIndex), route.steps.count - 1)
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text(localizedStepCounter(current: safeIdx + 1, total: route.steps.count))
                                .font(.caption.bold())
                                .foregroundColor(HalabjaTheme.emerald)
                            Spacer()
                            Button {
                                if safeIdx > 0 {
                                    currentStepIndex = safeIdx - 1
                                    voicePlayer.speak(route.steps[safeIdx - 1], language: selectedLanguage)
                                }
                            } label: {
                                Image(systemName: "chevron.right.circle.fill")
                            }
                            .disabled(safeIdx == 0)

                            Button {
                                if safeIdx < route.steps.count - 1 {
                                    currentStepIndex = safeIdx + 1
                                    voicePlayer.speak(route.steps[safeIdx + 1], language: selectedLanguage)
                                }
                            } label: {
                                Image(systemName: "chevron.left.circle.fill")
                            }
                            .disabled(safeIdx >= route.steps.count - 1)
                        }
                        Text(route.steps[safeIdx])
                            .font(.subheadline)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(10)
                    .background(Color(red: 0.10, green: 0.45, blue: 0.91).opacity(0.09))
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                }

                HStack(spacing: 8) {
                    Button {
                        speakSelectedPlaceGuide(selected)
                    } label: {
                        Label(voiceGuideButtonLabel, systemImage: "speaker.wave.2.fill")
                            .font(.caption.bold())
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(HalabjaTheme.emerald)
                            .foregroundColor(.white)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                    .disabled(isGeneratingNarration)

                    Button {
                        showAiSheet = true
                    } label: {
                        Label("AI", systemImage: "sparkles")
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 10)
                            .background(HalabjaTheme.gold.opacity(0.24))
                            .foregroundColor(HalabjaTheme.emerald)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }

                    Button {
                        detailPlace = selected
                    } label: {
                        Label(detailsButtonLabel, systemImage: "info.circle")
                            .font(.caption.bold())
                            .padding(.horizontal, 12)
                            .padding(.vertical, 10)
                            .background(Color(.secondarySystemGroupedBackground))
                            .foregroundColor(HalabjaTheme.emerald)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }
                }
            }
            .padding(14)
            .background(Color(.systemBackground).opacity(0.97))
            .clipShape(RoundedRectangle(cornerRadius: 20))
            .shadow(radius: 8)
            .padding(12)
        } else {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    ForEach(filteredPlaces) { place in
                        Button {
                            selectPlaceAndRoute(place, speakAfterRoute: false)
                        } label: {
                            HStack(spacing: 8) {
                                BundleImageView(
                                    imageName: place.bannerName,
                                    customImageBase64: place.customImageBase64,
                                    customImageUrl: place.customImageUrl
                                )
                                .frame(width: 48, height: 48)
                                .clipShape(RoundedRectangle(cornerRadius: 10))

                                VStack(alignment: .leading, spacing: 2) {
                                    Text(place.nameKu)
                                        .font(.caption.bold())
                                        .foregroundColor(.primary)
                                        .lineLimit(1)
                                    Text(place.category.labelKu)
                                        .font(.caption2)
                                        .foregroundColor(place.region.accentColor)
                                        .lineLimit(1)
                                }
                            }
                            .padding(8)
                            .frame(width: 195, alignment: .leading)
                            .background(Color(.systemBackground).opacity(0.95))
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                            .shadow(radius: 3)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 12)
                .padding(.bottom, 10)
            }
        }
    }

    // MARK: - Actions

    private func switchLanguage(_ newLang: MapGuideLanguage) {
        guard selectedLanguage != newLang else { return }
        selectedLanguage = newLang
        voicePlayer.stop()
        if let selected = store.mapFocusedPlace {
            selectPlaceAndRoute(selected, speakAfterRoute: false)
        }
    }

    private func selectPlaceAndRoute(_ place: TouristPlace, speakAfterRoute: Bool) {
        store.mapFocusedPlace = place
        currentStepIndex = 0
        isRouteLoading = true
        voiceCommandError = nil
        routeTask?.cancel()

        let start = locationManager.userCoordinate ?? halabjaCenter
        let lang = selectedLanguage

        routeTask = Task {
            let route = await HalabjaIOSRouteService.fetchRoute(from: start, to: place, language: lang)
            guard !Task.isCancelled else { return }
            isRouteLoading = false
            activeRoute = route

            if speakAfterRoute {
                speakSelectedPlaceGuide(place)
            }
        }
    }

    private func speakSelectedPlaceGuide(_ place: TouristPlace) {
        voicePlayer.stop()
        isGeneratingNarration = true
        let route = activeRoute
        let lang = selectedLanguage
        Task {
            let narration = await HalabjaIOSAiService.generatePlaceNarration(
                place: place,
                language: lang,
                distanceKm: route?.distanceKm,
                durationMinutes: route?.durationMinutes,
                firstStep: route?.steps.first
            )
            isGeneratingNarration = false
            voicePlayer.speak(narration, language: lang)
        }
    }

    private func toggleVoiceDestinationCommand() {
        voiceCommandError = nil
        if voiceRecorder.isRecording {
            stopAndProcessVoiceCommand()
            return
        }
        voicePlayer.stop()
        voiceRecorder.requestPermissionAndStart { autoData in
            if let autoData {
                processRecordedVoiceCommand(autoData)
            } else if !voiceRecorder.isRecording {
                voiceCommandError = micPermissionErrorLabel
            }
        }
    }

    private func stopAndProcessVoiceCommand() {
        if let data = voiceRecorder.stopAndReadData() {
            processRecordedVoiceCommand(data)
        }
    }

    private func processRecordedVoiceCommand(_ data: Data) {
        guard !data.isEmpty else { return }
        isProcessingVoiceCmd = true
        let lang = selectedLanguage
        let places = store.allPlaces
        let coord = locationManager.userCoordinate

        Task {
            let result = await HalabjaIOSAiService.interpretVoiceDestination(
                audioData: data,
                language: lang,
                places: places,
                userCoord: coord
            )
            isProcessingVoiceCmd = false

            if let matchId = result.matchedPlaceId,
               let matchedPlace = places.first(where: { $0.id == matchId }) {
                showAiSheet = false
                selectPlaceAndRoute(matchedPlace, speakAfterRoute: false)
                let replyText = result.reply.isEmpty ? matchedPlace.guideOverviewKu : result.reply
                voicePlayer.speak(replyText, language: lang)
            } else {
                if !result.transcript.isEmpty {
                    aiMessages.append(HalabjaIOSAiMessage(isUser: true, text: result.transcript))
                }
                if !result.reply.isEmpty {
                    aiMessages.append(HalabjaIOSAiMessage(isUser: false, text: result.reply))
                    voicePlayer.speak(result.reply, language: lang)
                }
                showAiSheet = true
            }
        }
    }

    private func sendAiChatPrompt(_ prompt: String) {
        let trimmed = prompt.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !trimmed.isEmpty, !isAiChatLoading else { return }
        aiMessages.append(HalabjaIOSAiMessage(isUser: true, text: trimmed))
        isAiChatLoading = true

        let lang = selectedLanguage
        let places = store.allPlaces
        let selected = store.mapFocusedPlace
        let coord = locationManager.userCoordinate
        let route = activeRoute
        let history = aiMessages

        Task {
            let reply = await HalabjaIOSAiService.askAssistant(
                prompt: trimmed,
                language: lang,
                places: places,
                selectedPlace: selected,
                userCoord: coord,
                routeInfo: route,
                history: history
            )
            isAiChatLoading = false
            aiMessages.append(
                HalabjaIOSAiMessage(
                    isUser: false,
                    text: reply.text,
                    recommendedPlaceIds: reply.recommendedIds
                )
            )
            voicePlayer.speak(reply.text, language: lang)
        }
    }

    // MARK: - Localized Labels

    private var allChipLabel: String {
        switch selectedLanguage {
        case .kurdish: return "هەموو (\(store.allPlaces.count))"
        case .english: return "All (\(store.allPlaces.count))"
        case .arabic: return "الكل (\(store.allPlaces.count))"
        }
    }

    private var micButtonLabel: String {
        if voiceRecorder.isRecording {
            switch selectedLanguage {
            case .kurdish: return "وەستان"
            case .english: return "Stop"
            case .arabic: return "إيقاف"
            }
        }
        switch selectedLanguage {
        case .kurdish: return "بڵێ ئەچم بۆ کوێ؟"
        case .english: return "Speak Route"
        case .arabic: return "قل وجهتك"
        }
    }

    private var aiButtonLabel: String {
        switch selectedLanguage {
        case .kurdish: return "ڕێبەری AI"
        case .english: return "AI Guide"
        case .arabic: return "مرشد AI"
        }
    }

    private var listeningStatusLabel: String {
        switch selectedLanguage {
        case .kurdish: return "گوێ دەگرم... بڵێ ئەچم بۆ کوێ (نموونە: ئەحمەدئاوا یان نەوڕۆڵی)"
        case .english: return "Listening... Say where you are going (e.g. Ahmad Awa or Tawela)"
        case .arabic: return "جاري الاستماع... قل وجهتك (مثلاً: أحمدآوا أو نورولي)"
        }
    }

    private var preparingStatusLabel: String {
        switch selectedLanguage {
        case .kurdish: return "خەریکە ڕێنمایی و ڕێگاکەت ئامادە دەکات..."
        case .english: return "Preparing your AI route and voice guide..."
        case .arabic: return "جاري تجهيز المسار والدليل الصوتي..."
        }
    }

    private var micPermissionErrorLabel: String {
        switch selectedLanguage {
        case .kurdish: return "مۆڵەتی مایکرۆفۆن پێویستە بۆ قسەکردن لەگەڵ ڕێبەر."
        case .english: return "Microphone permission is required for voice commands."
        case .arabic: return "إذن الميكروفون مطلوب للأوامر الصوتية."
        }
    }

    private var routeLoadingLabel: String {
        switch selectedLanguage {
        case .kurdish: return "هێڵی ڕێگاکە ئامادە دەکرێت..."
        case .english: return "Calculating driving route..."
        case .arabic: return "جاري رسم المسار..."
        }
    }

    private var voiceGuideButtonLabel: String {
        switch selectedLanguage {
        case .kurdish: return "ڕێنمایی دەنگی"
        case .english: return "Voice Guide"
        case .arabic: return "دليل صوتي"
        }
    }

    private var detailsButtonLabel: String {
        switch selectedLanguage {
        case .kurdish: return "زانیاری"
        case .english: return "Details"
        case .arabic: return "التفاصيل"
        }
    }

    private func localizedDistanceEta(km: Double, mins: Int) -> String {
        switch selectedLanguage {
        case .kurdish: return String(format: "دووری: %.1f کم • %d خولەک", km, mins)
        case .english: return String(format: "Distance: %.1f km • %d min", km, mins)
        case .arabic: return String(format: "المسافة: %.1f كم • %d دقيقة", km, mins)
        }
    }

    private func localizedStepCounter(current: Int, total: Int) -> String {
        switch selectedLanguage {
        case .kurdish: return "هەنگاوی \(current) لە \(total)"
        case .english: return "Step \(current) of \(total)"
        case .arabic: return "الخطوة \(current) من \(total)"
        }
    }
}

// MARK: - iOS AI Assistant Sheet

private struct HalabjaIOSAiSheet: View {
    @Binding var selectedLanguage: MapGuideLanguage
    let places: [TouristPlace]
    let selectedPlace: TouristPlace?
    @Binding var messages: [HalabjaIOSAiMessage]
    @Binding var isLoading: Bool
    let isRecordingVoice: Bool
    let isProcessingVoice: Bool
    @ObservedObject var voicePlayer: HalabjaIOSVoicePlayer
    let onSelectLanguage: (MapGuideLanguage) -> Void
    let onSendPrompt: (String) -> Void
    let onToggleMic: () -> Void
    let onSelectPlace: (TouristPlace) -> Void

    @Environment(\.dismiss) private var dismiss
    @State private var inputText: String = ""

    private var quickPrompts: [String] {
        switch selectedLanguage {
        case .kurdish:
            return [
                "ئەچم بۆ تاڤگەی ئەحمەدئاوا، ڕێگاکە چۆنە؟",
                "باشترین شوێنەکانی نەوڕۆڵی و باڵامبۆ کامانەن؟",
                "پێشنیاری گەشتێکی یەک ڕۆژە لە هەڵەبجە و هەورامان"
            ]
        case .english:
            return [
                "Take me to Ahmad Awa waterfall",
                "Best places near Nawroli and Mount Balambo",
                "Plan a 1-day Halabja & Hawraman trip"
            ]
        case .arabic:
            return [
                "أريد الذهاب إلى شلال أحمدآوا",
                "ما هي أجمل الأماكن في نورولي وبالامبو؟",
                "اقترح لي رحلة ليوم واحد في حلبجة وأورامان"
            ]
        }
    }

    var body: some View {
        NavigationStack {
            VStack(spacing: 0) {
                HStack(spacing: 8) {
                    ForEach(MapGuideLanguage.allCases) { lang in
                        let selected = selectedLanguage == lang
                        Button {
                            onSelectLanguage(lang)
                        } label: {
                            Text(lang.nativeLabel)
                                .font(.caption.bold())
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 8)
                                .background(selected ? HalabjaTheme.emerald : Color(.secondarySystemGroupedBackground))
                                .foregroundColor(selected ? .white : .primary)
                                .clipShape(RoundedRectangle(cornerRadius: 10))
                        }
                    }
                }
                .padding(.horizontal, 14)
                .padding(.vertical, 10)

                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(quickPrompts, id: \.self) { q in
                            Button {
                                onSendPrompt(q)
                            } label: {
                                Text(q)
                                    .font(.caption)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 8)
                                    .background(HalabjaTheme.gold.opacity(0.18))
                                    .foregroundColor(.primary)
                                    .clipShape(Capsule())
                            }
                        }
                    }
                    .padding(.horizontal, 14)
                    .padding(.bottom, 8)
                }

                Divider()

                ScrollView {
                    LazyVStack(alignment: .leading, spacing: 12) {
                        if messages.isEmpty {
                            Text(emptyStateText)
                                .font(.subheadline)
                                .foregroundColor(.secondary)
                                .padding()
                                .frame(maxWidth: .infinity, alignment: .leading)
                                .background(Color(.secondarySystemGroupedBackground))
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        }

                        ForEach(messages) { msg in
                            VStack(alignment: msg.isUser ? .trailing : .leading, spacing: 6) {
                                Text(msg.text)
                                    .font(.subheadline)
                                    .foregroundColor(msg.isUser ? .white : .primary)
                                    .padding(12)
                                    .background(msg.isUser ? HalabjaTheme.emerald : Color(.secondarySystemGroupedBackground))
                                    .clipShape(RoundedRectangle(cornerRadius: 14))
                                    .frame(maxWidth: .infinity, alignment: msg.isUser ? .trailing : .leading)

                                if !msg.isUser {
                                    HStack(spacing: 8) {
                                        Button {
                                            voicePlayer.speak(msg.text, language: selectedLanguage)
                                        } label: {
                                            Label(listenLabel, systemImage: "speaker.wave.2.fill")
                                                .font(.caption.bold())
                                                .padding(.horizontal, 10)
                                                .padding(.vertical, 6)
                                                .background(HalabjaTheme.emerald.opacity(0.12))
                                                .foregroundColor(HalabjaTheme.emerald)
                                                .clipShape(Capsule())
                                        }

                                        ForEach(msg.recommendedPlaceIds, id: \.self) { pid in
                                            if let place = places.first(where: { $0.id == pid }) {
                                                Button {
                                                    onSelectPlace(place)
                                                } label: {
                                                    Label(place.nameKu, systemImage: "map.fill")
                                                        .font(.caption.bold())
                                                        .padding(.horizontal, 10)
                                                        .padding(.vertical, 6)
                                                        .background(HalabjaTheme.gold.opacity(0.24))
                                                        .foregroundColor(.primary)
                                                        .clipShape(Capsule())
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if isLoading || isProcessingVoice {
                            HStack(spacing: 8) {
                                ProgressView()
                                Text(thinkingLabel)
                                    .font(.caption)
                                    .foregroundColor(.secondary)
                            }
                            .padding(.top, 4)
                        }
                    }
                    .padding(14)
                }

                Divider()

                HStack(spacing: 8) {
                    Button {
                        onToggleMic()
                    } label: {
                        Image(systemName: isRecordingVoice ? "stop.fill" : "mic.fill")
                            .font(.headline)
                            .frame(width: 42, height: 42)
                            .background(isRecordingVoice ? HalabjaTheme.crimson : HalabjaTheme.gold)
                            .foregroundColor(isRecordingVoice ? .white : .black)
                            .clipShape(Circle())
                    }

                    TextField(inputPlaceholder, text: $inputText)
                        .textFieldStyle(.roundedBorder)

                    Button {
                        let text = inputText
                        inputText = ""
                        onSendPrompt(text)
                    } label: {
                        Image(systemName: "paperplane.fill")
                            .font(.headline)
                            .frame(width: 42, height: 42)
                            .background(HalabjaTheme.emerald)
                            .foregroundColor(.white)
                            .clipShape(Circle())
                    }
                    .disabled(inputText.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty || isLoading)
                }
                .padding(12)
            }
            .navigationTitle(sheetTitle)
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) {
                    Button(closeLabel) { dismiss() }
                }
            }
        }
    }

    private var sheetTitle: String {
        switch selectedLanguage {
        case .kurdish: return "ڕێبەری زیرەکی هەڵەبجە"
        case .english: return "Halabja AI Map Guide"
        case .arabic: return "المرشد الذكي لحلبجة"
        }
    }

    private var emptyStateText: String {
        switch selectedLanguage {
        case .kurdish: return "پرسیار بکە یان مایکرۆفۆن داگرە و بڵێ «ئەچم بۆ ئەحمەدئاوا» یان هەر شوێنێکی هەڵەبجە و هەورامان تا هێڵی ڕێگاکەت بۆ دیاری بکەم."
        case .english: return "Ask a question or tap the mic and say where you want to go in Halabja and Hawraman."
        case .arabic: return "اسأل أي سؤال أو اضغط الميكروفون وقل وجهتك في حلبجة أو أورامان لرسم المسار."
        }
    }

    private var inputPlaceholder: String {
        switch selectedLanguage {
        case .kurdish: return "پرسیار یان ناوی شوێن بنووسە..."
        case .english: return "Ask or type a destination..."
        case .arabic: return "اكتب سؤالك أو اسم المكان..."
        }
    }

    private var listenLabel: String {
        switch selectedLanguage {
        case .kurdish: return "گوێبگرە"
        case .english: return "Listen"
        case .arabic: return "استماع"
        }
    }

    private var thinkingLabel: String {
        switch selectedLanguage {
        case .kurdish: return "ڕێبەری AI بیر دەکاتەوە..."
        case .english: return "AI Guide is thinking..."
        case .arabic: return "المرشد الذكي يفكر..."
        }
    }

    private var closeLabel: String {
        switch selectedLanguage {
        case .kurdish: return "داخستن"
        case .english: return "Close"
        case .arabic: return "إغلاق"
        }
    }
}

// MARK: - MKMapView Representable with Google Maps Style Route

private final class HalabjaPlaceAnnotation: NSObject, MKAnnotation {
    let place: TouristPlace
    var coordinate: CLLocationCoordinate2D
    var title: String?
    var subtitle: String?

    init(place: TouristPlace) {
        self.place = place
        self.coordinate = CLLocationCoordinate2D(latitude: place.latitude, longitude: place.longitude)
        self.title = place.nameKu
        self.subtitle = place.category.labelKu
    }
}

private struct HalabjaMKMapRepresentable: UIViewRepresentable {
    let places: [TouristPlace]
    let selectedPlace: TouristPlace?
    let routeInfo: HalabjaIOSRouteInfo?
    let isSatellite: Bool
    let showsUserLocation: Bool
    let recenterCoordinate: CLLocationCoordinate2D
    let recenterToken: Int
    let onSelectPlace: (TouristPlace) -> Void

    func makeCoordinator() -> Coordinator {
        Coordinator(onSelectPlace: onSelectPlace)
    }

    func makeUIView(context: Context) -> MKMapView {
        let map = MKMapView(frame: .zero)
        map.delegate = context.coordinator
        map.showsCompass = true
        map.showsUserLocation = showsUserLocation
        let region = MKCoordinateRegion(
            center: CLLocationCoordinate2D(latitude: 35.1785, longitude: 45.9868),
            span: MKCoordinateSpan(latitudeDelta: 0.36, longitudeDelta: 0.36)
        )
        map.setRegion(region, animated: false)
        return map
    }

    func updateUIView(_ uiView: MKMapView, context: Context) {
        context.coordinator.onSelectPlace = onSelectPlace
        uiView.mapType = isSatellite ? .hybrid : .standard
        uiView.showsUserLocation = showsUserLocation

        // Update annotations only when list IDs change
        let existingIds = uiView.annotations.compactMap { ($0 as? HalabjaPlaceAnnotation)?.place.id }
        let newIds = places.map { $0.id }
        if existingIds != newIds {
            let toRemove = uiView.annotations.filter { $0 is HalabjaPlaceAnnotation }
            uiView.removeAnnotations(toRemove)
            uiView.addAnnotations(places.map { HalabjaPlaceAnnotation(place: $0) })
        }

        // Draw Google Maps-style blue polyline and fit camera once per unique route key
        let newRouteKey = routeInfo?.routeKey
        if context.coordinator.lastRouteKey != newRouteKey {
            context.coordinator.lastRouteKey = newRouteKey
            uiView.removeOverlays(uiView.overlays)
            if let routeInfo {
                let overlays = routeInfo.makeOverlays()
                if let border = overlays.first, let core = overlays.last {
                    uiView.addOverlay(border)
                    uiView.addOverlay(core)
                    let rect = core.boundingMapRect
                    uiView.setVisibleMapRect(
                        rect,
                        edgePadding: UIEdgeInsets(top: 135, left: 52, bottom: 290, right: 52),
                        animated: true
                    )
                    context.coordinator.lastFocusedId = selectedPlace?.id
                }
            }
        }

        if routeInfo == nil, let selectedPlace, context.coordinator.lastFocusedId != selectedPlace.id {
            context.coordinator.lastFocusedId = selectedPlace.id
            let reg = MKCoordinateRegion(
                center: CLLocationCoordinate2D(latitude: selectedPlace.latitude, longitude: selectedPlace.longitude),
                span: MKCoordinateSpan(latitudeDelta: 0.08, longitudeDelta: 0.08)
            )
            uiView.setRegion(reg, animated: true)
        } else if selectedPlace == nil && context.coordinator.lastFocusedId != nil {
            context.coordinator.lastFocusedId = nil
        }

        if context.coordinator.lastRecenterToken != recenterToken {
            context.coordinator.lastRecenterToken = recenterToken
            let reg = MKCoordinateRegion(
                center: recenterCoordinate,
                span: MKCoordinateSpan(latitudeDelta: 0.14, longitudeDelta: 0.14)
            )
            uiView.setRegion(reg, animated: true)
        }
    }

    final class Coordinator: NSObject, MKMapViewDelegate {
        var onSelectPlace: (TouristPlace) -> Void
        var lastFocusedId: String? = nil
        var lastRouteKey: String? = nil
        var lastRecenterToken: Int = 0

        init(onSelectPlace: @escaping (TouristPlace) -> Void) {
            self.onSelectPlace = onSelectPlace
        }

        func mapView(_ mapView: MKMapView, viewFor annotation: MKAnnotation) -> MKAnnotationView? {
            guard let custom = annotation as? HalabjaPlaceAnnotation else { return nil }
            let id = "HalabjaPin"
            let view = (mapView.dequeueReusableAnnotationView(withIdentifier: id) as? MKMarkerAnnotationView)
                ?? MKMarkerAnnotationView(annotation: annotation, reuseIdentifier: id)
            view.annotation = annotation
            view.markerTintColor = UIColor(custom.place.region.accentColor)
            view.glyphImage = UIImage(systemName: "mappin.and.ellipse")
            view.canShowCallout = false
            return view
        }

        func mapView(_ mapView: MKMapView, didSelect view: MKAnnotationView) {
            if let custom = view.annotation as? HalabjaPlaceAnnotation {
                onSelectPlace(custom.place)
                mapView.deselectAnnotation(custom, animated: false)
            }
        }

        func mapView(_ mapView: MKMapView, rendererFor overlay: MKOverlay) -> MKOverlayRenderer {
            if let border = overlay as? HalabjaRouteBorderPolyline {
                let renderer = MKPolylineRenderer(polyline: border)
                renderer.strokeColor = UIColor(red: 0.090, green: 0.306, blue: 0.651, alpha: 0.96) // #174EA6
                renderer.lineWidth = 10
                renderer.lineCap = .round
                renderer.lineJoin = .round
                return renderer
            }
            if let core = overlay as? HalabjaRouteCorePolyline {
                let renderer = MKPolylineRenderer(polyline: core)
                renderer.strokeColor = UIColor(red: 0.102, green: 0.451, blue: 0.910, alpha: 1.0) // #1A73E8 Google Maps Blue
                renderer.lineWidth = 6
                renderer.lineCap = .round
                renderer.lineJoin = .round
                return renderer
            }
            if let polyline = overlay as? MKPolyline {
                let renderer = MKPolylineRenderer(polyline: polyline)
                renderer.strokeColor = UIColor(red: 0.102, green: 0.451, blue: 0.910, alpha: 1.0)
                renderer.lineWidth = 6
                return renderer
            }
            return MKOverlayRenderer(overlay: overlay)
        }
    }
}
