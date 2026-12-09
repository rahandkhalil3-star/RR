import Foundation
import MapKit
import CoreLocation
import AVFoundation

// MARK: - Google Maps Style Dual-Layer Polylines

final class HalabjaRouteBorderPolyline: MKPolyline {}
final class HalabjaRouteCorePolyline: MKPolyline {}

struct HalabjaIOSRouteInfo {
    let routeKey: String
    let coordinates: [CLLocationCoordinate2D]
    let distanceKm: Double
    let durationMinutes: Int
    let steps: [String]
    let isRoadRoute: Bool

    func makeOverlays() -> [MKPolyline] {
        guard coordinates.count >= 2 else { return [] }
        let border = HalabjaRouteBorderPolyline(coordinates: coordinates, count: coordinates.count)
        let core = HalabjaRouteCorePolyline(coordinates: coordinates, count: coordinates.count)
        return [border, core]
    }
}

struct HalabjaVoiceRouteInterpretation {
    let transcript: String
    let matchedPlaceId: String?
    let reply: String
}

struct HalabjaIOSAiMessage: Identifiable, Equatable {
    let id: String
    let isUser: Bool
    let text: String
    let recommendedPlaceIds: [String]

    init(
        id: String = UUID().uuidString,
        isUser: Bool,
        text: String,
        recommendedPlaceIds: [String] = []
    ) {
        self.id = id
        self.isUser = isUser
        self.text = text
        self.recommendedPlaceIds = recommendedPlaceIds
    }
}

// MARK: - Localized Route Formatting & OSRM Service

enum HalabjaIOSRouteService {

    static func fetchRoute(
        from start: CLLocationCoordinate2D,
        to place: TouristPlace,
        language: MapGuideLanguage
    ) async -> HalabjaIOSRouteInfo {
        let dest = CLLocationCoordinate2D(latitude: place.latitude, longitude: place.longitude)

        // 1. Try OSRM driving route first (accurate across Halabja, Hawraman, Sirwan, Nawroli, Balambo)
        if let osrm = await fetchOsrmRoute(from: start, to: dest, place: place, language: language) {
            return osrm
        }

        // 2. Fallback to Apple MKDirections
        if let apple = await fetchAppleDirections(from: start, to: dest, place: place, language: language) {
            return apple
        }

        // 3. Always draw a clean directional trail line so Google Maps style route never disappears
        return buildFallbackRoute(from: start, to: dest, place: place, language: language)
    }

    private static func fetchOsrmRoute(
        from start: CLLocationCoordinate2D,
        to dest: CLLocationCoordinate2D,
        place: TouristPlace,
        language: MapGuideLanguage
    ) async -> HalabjaIOSRouteInfo? {
        let urlString = String(
            format: "https://router.project-osrm.org/route/v1/driving/%.6f,%.6f;%.6f,%.6f?overview=full&geometries=geojson&steps=true",
            locale: Locale(identifier: "en_US_POSIX"),
            start.longitude, start.latitude, dest.longitude, dest.latitude
        )
        guard let url = URL(string: urlString) else { return nil }

        var request = URLRequest(url: url)
        request.timeoutInterval = 12
        request.setValue("HalabjaGuide-iOS/1.0", forHTTPHeaderField: "User-Agent")

        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode),
                  let json = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  (json["code"] as? String) == "Ok",
                  let routes = json["routes"] as? [[String: Any]],
                  let firstRoute = routes.first,
                  let geometry = firstRoute["geometry"] as? [String: Any],
                  let rawCoords = geometry["coordinates"] as? [[Double]] else {
                return nil
            }

            var coords: [CLLocationCoordinate2D] = rawCoords.compactMap { pair -> CLLocationCoordinate2D? in
                guard pair.count >= 2 else { return nil }
                return CLLocationCoordinate2D(latitude: pair[1], longitude: pair[0])
            }
            if coords.count < 2 {
                coords = [start, dest]
            }

            let distanceMeters = (firstRoute["distance"] as? Double) ?? 0
            let durationSeconds = (firstRoute["duration"] as? Double) ?? 0
            let legs = firstRoute["legs"] as? [[String: Any]] ?? []
            var steps: [String] = []

            if let firstLeg = legs.first, let rawSteps = firstLeg["steps"] as? [[String: Any]] {
                for step in rawSteps {
                    let stepDist = (step["distance"] as? Double) ?? 0
                    let name = ((step["name"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
                    let maneuver: [String: Any] = (step["maneuver"] as? [String: Any]) ?? [:]
                    let mType: String = (maneuver["type"] as? String) ?? ""
                    let modifier: String = (maneuver["modifier"] as? String) ?? ""
                    if mType != "arrive" && stepDist < 15 && steps.isEmpty == false { continue }
                    let formatted = formatStep(
                        type: mType,
                        modifier: modifier,
                        roadName: name,
                        distanceMeters: stepDist,
                        destinationName: place.nameKu,
                        language: language
                    )
                    if !formatted.isEmpty {
                        steps.append(formatted)
                    }
                }
            }

            if steps.isEmpty {
                let km = max(0.1, distanceMeters / 1000.0)
                steps = [defaultDirectionStep(distanceKm: km, bearingLabel: localizedBearing(from: start, to: dest, language: language), destinationName: place.nameKu, language: language)]
            }

            let km = max(0.1, distanceMeters / 1000.0)
            let mins = max(1, Int(round(durationSeconds / 60.0)))
            return HalabjaIOSRouteInfo(
                routeKey: "\(place.id)_\(language.rawValue)_\(coords.count)_\(Int(distanceMeters))",
                coordinates: coords,
                distanceKm: km,
                durationMinutes: mins,
                steps: steps,
                isRoadRoute: true
            )
        } catch {
            return nil
        }
    }

    private static func fetchAppleDirections(
        from start: CLLocationCoordinate2D,
        to dest: CLLocationCoordinate2D,
        place: TouristPlace,
        language: MapGuideLanguage
    ) async -> HalabjaIOSRouteInfo? {
        let req = MKDirections.Request()
        req.source = MKMapItem(placemark: MKPlacemark(coordinate: start))
        req.destination = MKMapItem(placemark: MKPlacemark(coordinate: dest))
        req.transportType = .automobile

        return await withCheckedContinuation { continuation in
            MKDirections(request: req).calculate { response, _ in
                guard let route = response?.routes.first else {
                    continuation.resume(returning: nil)
                    return
                }
                let pointCount = route.polyline.pointCount
                var coords = [CLLocationCoordinate2D](repeating: CLLocationCoordinate2D(), count: pointCount)
                route.polyline.getCoordinates(&coords, range: NSRange(location: 0, length: pointCount))

                let km = max(0.1, route.distance / 1000.0)
                let mins = max(1, Int(round(route.expectedTravelTime / 60.0)))
                let steps = route.steps.compactMap { step -> String? in
                    let inst = step.instructions.trimmingCharacters(in: .whitespacesAndNewlines)
                    if inst.isEmpty { return nil }
                    return "\(inst) (\(formatDistance(step.distance, language: language)))"
                }

                let finalSteps = steps.isEmpty
                    ? [defaultDirectionStep(distanceKm: km, bearingLabel: localizedBearing(from: start, to: dest, language: language), destinationName: place.nameKu, language: language)]
                    : steps

                continuation.resume(returning: HalabjaIOSRouteInfo(
                    routeKey: "\(place.id)_apple_\(coords.count)_\(Int(route.distance))",
                    coordinates: coords.count >= 2 ? coords : [start, dest],
                    distanceKm: km,
                    durationMinutes: mins,
                    steps: finalSteps,
                    isRoadRoute: true
                ))
            }
        }
    }

    private static func buildFallbackRoute(
        from start: CLLocationCoordinate2D,
        to dest: CLLocationCoordinate2D,
        place: TouristPlace,
        language: MapGuideLanguage
    ) -> HalabjaIOSRouteInfo {
        let meters = CLLocation(latitude: start.latitude, longitude: start.longitude)
            .distance(from: CLLocation(latitude: dest.latitude, longitude: dest.longitude))
        let km = max(0.1, meters / 1000.0)
        let mins = max(2, Int(round((km / 40.0) * 60.0)))
        let step = defaultDirectionStep(
            distanceKm: km,
            bearingLabel: localizedBearing(from: start, to: dest, language: language),
            destinationName: place.nameKu,
            language: language
        )
        return HalabjaIOSRouteInfo(
            routeKey: "\(place.id)_direct_\(language.rawValue)_\(Int(meters))",
            coordinates: [start, dest],
            distanceKm: km,
            durationMinutes: mins,
            steps: [step],
            isRoadRoute: false
        )
    }

    static func formatDistance(_ meters: Double, language: MapGuideLanguage) -> String {
        switch language {
        case .kurdish:
            return meters >= 1000
                ? String(format: "%.1f کیلۆمەتر", meters / 1000.0)
                : "\(max(10, Int(round(meters)))) مەتر"
        case .english:
            return meters >= 1000
                ? String(format: "%.1f km", meters / 1000.0)
                : "\(max(10, Int(round(meters)))) m"
        case .arabic:
            return meters >= 1000
                ? String(format: "%.1f كم", meters / 1000.0)
                : "\(max(10, Int(round(meters)))) م"
        }
    }

    private static func defaultDirectionStep(
        distanceKm: Double,
        bearingLabel: String,
        destinationName: String,
        language: MapGuideLanguage
    ) -> String {
        switch language {
        case .kurdish:
            return String(format: "بەرەو %@ بە دووری %.1f کیلۆمەتر بەرەو «%@» بڕۆ.", bearingLabel, distanceKm, destinationName)
        case .english:
            return String(format: "Head %@ for %.1f km toward %@.", bearingLabel, distanceKm, destinationName)
        case .arabic:
            return String(format: "اتجه %@ لمسافة %.1f كم نحو %@.", bearingLabel, distanceKm, destinationName)
        }
    }

    private static func formatStep(
        type: String,
        modifier: String,
        roadName: String,
        distanceMeters: Double,
        destinationName: String,
        language: MapGuideLanguage
    ) -> String {
        let distText = formatDistance(distanceMeters, language: language)
        switch language {
        case .english:
            let turnText: String = {
                switch modifier {
                case "left": return "Turn left"
                case "slight left": return "Bear slightly left"
                case "sharp left": return "Turn sharp left"
                case "right": return "Turn right"
                case "slight right": return "Bear slightly right"
                case "sharp right": return "Turn sharp right"
                case "uturn": return "Make a U-turn"
                default: return "Continue straight"
                }
            }()
            switch type {
            case "depart":
                return roadName.isEmpty ? "Start driving for \(distText)" : "Start on \(roadName) for \(distText)"
            case "arrive":
                return "Arrive at \(destinationName)"
            case "roundabout", "rotary":
                return roadName.isEmpty ? "At the roundabout, take the exit for \(distText)" : "At the roundabout, exit onto \(roadName) for \(distText)"
            default:
                return roadName.isEmpty ? "\(turnText) for \(distText)" : "\(turnText) onto \(roadName) for \(distText)"
            }
        case .arabic:
            let turnText: String = {
                switch modifier {
                case "left": return "انعطف يسارًا"
                case "slight left": return "اتجه قليلًا نحو اليسار"
                case "sharp left": return "انعطف يسارًا بحدة"
                case "right": return "انعطف يمينًا"
                case "slight right": return "اتجه قليلًا نحو اليمين"
                case "sharp right": return "انعطف يمينًا بحدة"
                case "uturn": return "استدر للخلف"
                default: return "تابع السير للأمام"
                }
            }()
            switch type {
            case "depart":
                return roadName.isEmpty ? "انطلق لمسافة \(distText)" : "انطلق عبر \(roadName) لمسافة \(distText)"
            case "arrive":
                return "لقد وصلت إلى \(destinationName)"
            case "roundabout", "rotary":
                return roadName.isEmpty ? "عند الدوار، اسلك المخرج لمسافة \(distText)" : "عند الدوار، اتجه نحو \(roadName) لمسافة \(distText)"
            default:
                return roadName.isEmpty ? "\(turnText) لمسافة \(distText)" : "\(turnText) نحو \(roadName) لمسافة \(distText)"
            }
        case .kurdish:
            let turnText: String = {
                switch modifier {
                case "left": return "بەرەو چەپ پێچ بکەرەوە"
                case "slight left": return "کەمێک بەرەو چەپ لادە"
                case "sharp left": return "بە تەواوی بەرەو چەپ پێچ بکەرەوە"
                case "right": return "بەرەو ڕاست پێچ بکەرەوە"
                case "slight right": return "کەمێک بەرەو ڕاست لادە"
                case "sharp right": return "بە تەواوی بەرەو ڕاست پێچ بکەرەوە"
                case "uturn": return "بگەڕێرەوە دواوە"
                default: return "ڕاستەوخۆ بەردەوام بە"
                }
            }()
            switch type {
            case "depart":
                return roadName.isEmpty ? "گەشتەکە دەست پێ بکە بۆ ماوەی \(distText)" : "بە شەقامی \(roadName)دا دەست پێ بکە بۆ ماوەی \(distText)"
            case "arrive":
                return "دەگەیتە شوێنی مەبەست: \(destinationName)"
            case "roundabout", "rotary":
                return roadName.isEmpty ? "لە بازنەکەدا بچۆ دەرەوە بۆ ماوەی \(distText)" : "لە بازنەکەدا بەرەو \(roadName) بچۆ دەرەوە بۆ ماوەی \(distText)"
            default:
                return roadName.isEmpty ? "\(turnText) بۆ ماوەی \(distText)" : "\(turnText) بەرەو \(roadName) بۆ ماوەی \(distText)"
            }
        }
    }

    private static func localizedBearing(
        from start: CLLocationCoordinate2D,
        to dest: CLLocationCoordinate2D,
        language: MapGuideLanguage
    ) -> String {
        let lat1 = start.latitude * .pi / 180.0
        let lat2 = dest.latitude * .pi / 180.0
        let dLng = (dest.longitude - start.longitude) * .pi / 180.0
        let y = sin(dLng) * cos(lat2)
        let x = cos(lat1) * sin(lat2) - sin(lat1) * cos(lat2) * cos(dLng)
        let deg = ((atan2(y, x) * 180.0 / .pi) + 360.0).truncatingRemainder(dividingBy: 360.0)
        switch language {
        case .kurdish:
            switch deg {
            case 22.5..<67.5: return "باکووری ڕۆژهەڵات"
            case 67.5..<112.5: return "ڕۆژهەڵات"
            case 112.5..<157.5: return "باشووری ڕۆژهەڵات"
            case 157.5..<202.5: return "باشوور"
            case 202.5..<247.5: return "باشووری ڕۆژئاوا"
            case 247.5..<292.5: return "ڕۆژئاوا"
            case 292.5..<337.5: return "باکووری ڕۆژئاوا"
            default: return "باکوور"
            }
        case .english:
            switch deg {
            case 22.5..<67.5: return "northeast"
            case 67.5..<112.5: return "east"
            case 112.5..<157.5: return "southeast"
            case 157.5..<202.5: return "south"
            case 202.5..<247.5: return "southwest"
            case 247.5..<292.5: return "west"
            case 292.5..<337.5: return "northwest"
            default: return "north"
            }
        case .arabic:
            switch deg {
            case 22.5..<67.5: return "الشمال الشرقي"
            case 67.5..<112.5: return "الشرق"
            case 112.5..<157.5: return "الجنوب الشرقي"
            case 157.5..<202.5: return "الجنوب"
            case 202.5..<247.5: return "الجنوب الغربي"
            case 247.5..<292.5: return "الغرب"
            case 292.5..<337.5: return "الشمال الغربي"
            default: return "الشمال"
            }
        }
    }
}

// MARK: - Voice Command Recorder (M4A AAC 16kHz)

@MainActor
final class HalabjaIOSVoiceRecorder: NSObject, ObservableObject, AVAudioRecorderDelegate {
    @Published var isRecording: Bool = false

    private var recorder: AVAudioRecorder?
    private var outputURL: URL?
    private var maxDurationTask: Task<Void, Never>?

    func requestPermissionAndStart(onAutoStop: @escaping (Data?) -> Void) {
        let session = AVAudioSession.sharedInstance()
        switch session.recordPermission {
        case .granted:
            startRecording(onAutoStop: onAutoStop)
        case .undetermined:
            session.requestRecordPermission { [weak self] granted in
                Task { @MainActor in
                    if granted {
                        self?.startRecording(onAutoStop: onAutoStop)
                    } else {
                        onAutoStop(nil)
                    }
                }
            }
        default:
            onAutoStop(nil)
        }
    }

    private func startRecording(onAutoStop: @escaping (Data?) -> Void) {
        cancel()
        let session = AVAudioSession.sharedInstance()
        do {
            try session.setCategory(.playAndRecord, mode: .default, options: [.defaultToSpeaker, .allowBluetooth])
            try session.setActive(true)
        } catch {
            isRecording = false
            onAutoStop(nil)
            return
        }

        let fileUrl = FileManager.default.temporaryDirectory
            .appendingPathComponent("halabja_voice_cmd_\(Int(Date().timeIntervalSince1970)).m4a")
        let settings: [String: Any] = [
            AVFormatIDKey: Int(kAudioFormatMPEG4AAC),
            AVSampleRateKey: 16000,
            AVNumberOfChannelsKey: 1,
            AVEncoderBitRateKey: 32000,
            AVEncoderAudioQualityKey: AVAudioQuality.medium.rawValue
        ]

        do {
            let rec = try AVAudioRecorder(url: fileUrl, settings: settings)
            rec.delegate = self
            rec.record()
            recorder = rec
            outputURL = fileUrl
            isRecording = true

            maxDurationTask = Task { [weak self] in
                try? await Task.sleep(nanoseconds: 11_000_000_000)
                guard let self, self.isRecording else { return }
                let data = self.stopAndReadData()
                onAutoStop(data)
            }
        } catch {
            isRecording = false
            onAutoStop(nil)
        }
    }

    func stopAndReadData() -> Data? {
        maxDurationTask?.cancel()
        maxDurationTask = nil
        recorder?.stop()
        recorder = nil
        isRecording = false

        try? AVAudioSession.sharedInstance().setCategory(.playback, mode: .default, options: [.duckOthers])
        try? AVAudioSession.sharedInstance().setActive(true)

        guard let url = outputURL else { return nil }
        let data = try? Data(contentsOf: url)
        try? FileManager.default.removeItem(at: url)
        outputURL = nil
        return data
    }

    func cancel() {
        maxDurationTask?.cancel()
        maxDurationTask = nil
        recorder?.stop()
        recorder = nil
        isRecording = false
        if let url = outputURL {
            try? FileManager.default.removeItem(at: url)
            outputURL = nil
        }
    }
}

// MARK: - Gemini TTS + Localized Fallback Voice Player

@MainActor
final class HalabjaIOSVoicePlayer: NSObject, ObservableObject, AVAudioPlayerDelegate, AVSpeechSynthesizerDelegate {
    @Published var isSpeaking: Bool = false
    @Published var isPreparing: Bool = false
    @Published var currentText: String? = nil

    private let synthesizer = AVSpeechSynthesizer()
    private var audioPlayer: AVAudioPlayer?
    private var synthesisTask: Task<Void, Never>?

    override init() {
        super.init()
        synthesizer.delegate = self
    }

    func speak(_ rawText: String, language: MapGuideLanguage) {
        let clean = stripMarkdown(rawText)
        guard !clean.isEmpty else { return }

        stop()
        currentText = clean
        isPreparing = true

        synthesisTask = Task { [weak self] in
            guard let self else { return }
            if let wavData = await self.fetchGeminiTtsWav(text: clean, language: language) {
                guard !Task.isCancelled else { return }
                if self.playWavData(wavData) {
                    self.isPreparing = false
                    self.isSpeaking = true
                    return
                }
            }

            guard !Task.isCancelled else { return }
            self.isPreparing = false
            self.speakWithSystemTts(clean, language: language)
        }
    }

    func stop() {
        synthesisTask?.cancel()
        synthesisTask = nil
        audioPlayer?.stop()
        audioPlayer = nil
        if synthesizer.isSpeaking {
            synthesizer.stopSpeaking(at: .immediate)
        }
        isPreparing = false
        isSpeaking = false
    }

    private func playWavData(_ wavData: Data) -> Bool {
        do {
            let session = AVAudioSession.sharedInstance()
            try session.setCategory(.playback, mode: .spokenAudio, options: [.duckOthers])
            try session.setActive(true)
            let player = try AVAudioPlayer(data: wavData)
            player.delegate = self
            player.prepareToPlay()
            audioPlayer = player
            return player.play()
        } catch {
            return false
        }
    }

    private func speakWithSystemTts(_ text: String, language: MapGuideLanguage) {
        let prepared: String
        let voiceLang: String
        switch language {
        case .english:
            prepared = text
            voiceLang = "en-US"
        case .arabic:
            prepared = text
            voiceLang = "ar-SA"
        case .kurdish:
            // Normalize Sorani-specific letters cleanly for offline iOS speech fallback
            prepared = text
                .replacingOccurrences(of: "ێ", with: "ي")
                .replacingOccurrences(of: "ۆ", with: "و")
                .replacingOccurrences(of: "ڵ", with: "ل")
                .replacingOccurrences(of: "ڕ", with: "ر")
                .replacingOccurrences(of: "پ", with: "ب")
                .replacingOccurrences(of: "ڤ", with: "ف")
                .replacingOccurrences(of: "چ", with: "تش")
                .replacingOccurrences(of: "ژ", with: "ج")
                .replacingOccurrences(of: "گ", with: "ك")
            voiceLang = AVSpeechSynthesisVoice(language: "ckb-IQ") != nil ? "ckb-IQ" : "ar-SA"
        }

        let utterance = AVSpeechUtterance(string: prepared)
        utterance.voice = AVSpeechSynthesisVoice(language: voiceLang) ?? AVSpeechSynthesisVoice(language: "ar-SA")
        utterance.rate = 0.48
        isSpeaking = true
        synthesizer.speak(utterance)
    }

    private func fetchGeminiTtsWav(text: String, language: MapGuideLanguage) async -> Data? {
        let apiKey = FirebaseConfig.apiKey
        guard !apiKey.isEmpty,
              let url = URL(string: "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash-preview-tts:generateContent?key=\(apiKey)") else {
            return nil
        }

        let promptPrefix: String = {
            switch language {
            case .kurdish: return "Read aloud warmly and clearly in Central Kurdish (Sorani):"
            case .english: return "Read aloud warmly and clearly in natural English:"
            case .arabic: return "اقرأ النص التالي بصوت دافئ وواضح باللغة العربية:"
            }
        }()

        let body: [String: Any] = [
            "contents": [
                [
                    "parts": [
                        ["text": "\(promptPrefix)\n\(text)"]
                    ]
                ]
            ],
            "generationConfig": [
                "responseModalities": ["AUDIO"],
                "speechConfig": [
                    "voiceConfig": [
                        "prebuiltVoiceConfig": [
                            "voiceName": "Kore"
                        ]
                    ]
                ]
            ]
        ]

        guard let httpBody = try? JSONSerialization.data(withJSONObject: body) else { return nil }

        var request = URLRequest(url: url)
        request.httpMethod = "POST"
        request.timeoutInterval = 18
        request.setValue("application/json", forHTTPHeaderField: "Content-Type")
        request.httpBody = httpBody

        do {
            let (data, response) = try await URLSession.shared.data(for: request)
            guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode),
                  let json = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                  let candidates = json["candidates"] as? [[String: Any]],
                  let content = candidates.first?["content"] as? [String: Any],
                  let parts = content["parts"] as? [[String: Any]] else {
                return nil
            }

            for part in parts {
                if let inlineData = part["inlineData"] as? [String: Any],
                   let b64 = inlineData["data"] as? String,
                   let pcmData = Data(base64Encoded: b64),
                   !pcmData.isEmpty {
                    let mime = ((inlineData["mimeType"] as? String) ?? "").lowercased()
                    if mime.contains("wav") {
                        return pcmData
                    }
                    return wrapPcmAsWav(pcmData, sampleRate: 24000, channels: 1, bitsPerSample: 16)
                }
            }
        } catch {
            return nil
        }
        return nil
    }

    private func wrapPcmAsWav(_ pcm: Data, sampleRate: UInt32, channels: UInt16, bitsPerSample: UInt16) -> Data {
        var header = Data()
        let byteRate = sampleRate * UInt32(channels) * UInt32(bitsPerSample / 8)
        let blockAlign = channels * (bitsPerSample / 8)
        let dataSize = UInt32(pcm.count)
        let riffSize = UInt32(36) + dataSize

        header.append("RIFF".data(using: .ascii)!)
        header.append(littleEndianBytes(riffSize))
        header.append("WAVE".data(using: .ascii)!)
        header.append("fmt ".data(using: .ascii)!)
        header.append(littleEndianBytes(UInt32(16)))
        header.append(littleEndianBytes(UInt16(1))) // PCM
        header.append(littleEndianBytes(channels))
        header.append(littleEndianBytes(sampleRate))
        header.append(littleEndianBytes(byteRate))
        header.append(littleEndianBytes(blockAlign))
        header.append(littleEndianBytes(bitsPerSample))
        header.append("data".data(using: .ascii)!)
        header.append(littleEndianBytes(dataSize))
        header.append(pcm)
        return header
    }

    private func littleEndianBytes<T: FixedWidthInteger>(_ value: T) -> Data {
        var le = value.littleEndian
        return Data(bytes: &le, count: MemoryLayout<T>.size)
    }

    private func stripMarkdown(_ text: String) -> String {
        text
            .replacingOccurrences(of: #"\[\[PLACE:[^\]]+\]\]"#, with: "", options: .regularExpression)
            .replacingOccurrences(of: "**", with: "")
            .replacingOccurrences(of: "__", with: "")
            .replacingOccurrences(of: "`", with: "")
            .replacingOccurrences(of: "#", with: "")
            .trimmingCharacters(in: .whitespacesAndNewlines)
    }

    nonisolated func audioPlayerDidFinishPlaying(_ player: AVAudioPlayer, successfully flag: Bool) {
        Task { @MainActor [weak self] in
            self?.isSpeaking = false
        }
    }

    nonisolated func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didFinish utterance: AVSpeechUtterance) {
        Task { @MainActor [weak self] in
            self?.isSpeaking = false
        }
    }

    nonisolated func speechSynthesizer(_ synthesizer: AVSpeechSynthesizer, didCancel utterance: AVSpeechUtterance) {
        Task { @MainActor [weak self] in
            self?.isSpeaking = false
        }
    }
}

// MARK: - Gemini REST AI Service (Chat, Narration & Spoken Voice Routing)

enum HalabjaIOSAiService {

    private static let models = ["gemini-2.5-flash", "gemini-2.5-flash-lite"]

    static func askAssistant(
        prompt: String,
        language: MapGuideLanguage,
        places: [TouristPlace],
        selectedPlace: TouristPlace?,
        userCoord: CLLocationCoordinate2D?,
        routeInfo: HalabjaIOSRouteInfo?,
        history: [HalabjaIOSAiMessage]
    ) async -> (text: String, recommendedIds: [String]) {
        let contextText = buildContextPrompt(
            places: places,
            selectedPlace: selectedPlace,
            userCoord: userCoord,
            routeInfo: routeInfo
        )
        let langPrompt = languageInstruction(language)
        let fullMessage = "\(langPrompt)\n\n\(contextText)\n\nTraveler question:\n\(prompt)"

        var contents: [[String: Any]] = history.suffix(6).map { msg -> [String: Any] in
            [
                "role": msg.isUser ? "user" : "model",
                "parts": [["text": msg.text]]
            ]
        }
        contents.append([
            "role": "user",
            "parts": [["text": fullMessage]]
        ])

        let systemText = """
        تۆ «ڕێبەری زیرەکی نەخشەی هەڵەبجە»یت لە ئەپی «ڕێبەری هەڵەبجە».
        ١. تەنها بەو زمانە وەڵام بدەرەوە کە داوا کراوە (کوردی سۆرانی، English، یان العربية).
        ٢. تەنها لەسەر بنەمای لیستی شوێنە گەشتیارییەکانی هەڵەبجە، کۆردینەیت و ڕێگای ئێستا وەڵام بدەرەوە.
        ٣. وەڵامەکان پوخت و گونجاو بن بۆ خوێندنەوەی دەنگی (٢ تا ٥ ڕستە، بەبێ * و #).
        ٤. هەر کات پێشنیاری شوێنێکی ناو لیستەکە دەکەیت، لە کۆتاییدا کۆدەکەی بنووسە بەم شێوەیە: [[PLACE:id]].
        """

        let payload: [String: Any] = [
            "systemInstruction": [
                "parts": [["text": systemText]]
            ],
            "contents": contents,
            "generationConfig": [
                "maxOutputTokens": 1024,
                "temperature": 0.4
            ]
        ]

        if let raw = await callGeminiText(payload: payload), !raw.isEmpty {
            let validIds = Set(places.map { $0.id })
            let recs = extractPlaceIds(from: raw, validIds: validIds)
            return (stripPlaceTags(raw), recs)
        }

        // Clean local smart fallback if offline
        let matched = matchPlacesByKeywords(text: prompt, places: places)
        if let first = matched.first {
            let reply: String = {
                switch language {
                case .kurdish:
                    return "\(first.nameKu): \(first.guideOverviewKu)"
                case .english:
                    return "\(first.nameKu) is located around \(first.distanceFromCenterKu). Tap the chip below to draw the driving route."
                case .arabic:
                    return "\(first.nameKu) — \(first.subtitleKu). اضغط أدناه لعرض المسار على الخريطة."
                }
            }()
            return (reply, matched.prefix(3).map { $0.id })
        }

        let offlineMsg: String = {
            switch language {
            case .kurdish: return "ببورە، لە ئێستادا پەیوەندی بە AI بەردەست نییە. تکایە ناوی شوێنێک بنووسە وەک ئەحمەدئاوا، زەڵم، نەوڕۆڵی، باڵامبۆ یان تەوێڵە."
            case .english: return "AI connection is temporarily unavailable. Try tapping a place pin or naming Ahmad Awa, Zalm, Tawela, Nawroli, or Balambo."
            case .arabic: return "الذكاء الاصطناعي غير متاح حاليًا. جرب البحث عن أحمدآوا، زلم، نورولي، بالامبو أو تويلة."
            }
        }()
        return (offlineMsg, [])
    }

    static func generatePlaceNarration(
        place: TouristPlace,
        language: MapGuideLanguage,
        distanceKm: Double?,
        durationMinutes: Int?,
        firstStep: String?
    ) async -> String {
        let distText = distanceKm.map { HalabjaIOSRouteService.formatDistance($0 * 1000.0, language: language) } ?? place.distanceFromCenterKu
        let etaText: String = {
            guard let m = durationMinutes else { return "" }
            switch language {
            case .kurdish: return "\(m) خولەک"
            case .english: return "\(m) min"
            case .arabic: return "\(m) دقيقة"
            }
        }()

        let prompt = """
        \(languageInstruction(language))
        Write a warm 2-to-3 sentence voice guide for a tourist navigating to this Halabja destination:
        Name: \(place.nameKu)
        Subtitle: \(place.subtitleKu)
        Best Season: \(place.bestSeasonKu)
        Overview: \(place.guideOverviewKu)
        Tip: \(place.visitorTipsKu)
        Distance: \(distText) \(etaText.isEmpty ? "" : "• ETA: \(etaText)")
        \(firstStep.map { "Route start: \($0)" } ?? "")
        No markdown symbols (*, #). Keep it natural for spoken audio.
        """

        let payload: [String: Any] = [
            "contents": [["parts": [["text": prompt]]]],
            "generationConfig": ["maxOutputTokens": 400, "temperature": 0.4]
        ]

        if let raw = await callGeminiText(payload: payload), !raw.isEmpty {
            return stripPlaceTags(raw)
        }

        switch language {
        case .kurdish:
            return "ڕێنمایی بەرەو \(place.nameKu)، دووری \(distText). \(place.guideOverviewKu)"
        case .english:
            return "Navigating to \(place.nameKu), about \(distText) away. \(firstStep ?? "")"
        case .arabic:
            return "التوجه نحو \(place.nameKu) على بُعد \(distText). \(firstStep ?? "")"
        }
    }

    static func interpretVoiceDestination(
        audioData: Data,
        language: MapGuideLanguage,
        places: [TouristPlace],
        userCoord: CLLocationCoordinate2D?
    ) async -> HalabjaVoiceRouteInterpretation {
        let catalogLines = places.map { p in
            "- id=\(p.id) | name=\(p.nameKu) | subtitle=\(p.subtitleKu) | region=\(p.region.titleKu)"
        }.joined(separator: "\n")

        let prompt = """
        \(languageInstruction(language))
        Listen carefully to the traveler's voice recording. They may speak Sorani Kurdish (for example: "ئەچم بۆ ئەحمەدئاوا", "بمبە بۆ تەوێڵە", "دەمەوێ بچمە نەوڕۆڵی", "شاخی باڵامبۆ"), English, or Arabic.
        Match what they said against this Halabja tourist catalog:
        \(catalogLines)

        \(userCoord.map { String(format: "Traveler GPS: %.4f, %.4f", $0.latitude, $0.longitude) } ?? "")

        Return strict JSON with keys:
        - "transcript": exact short summary of what the user said
        - "matchedPlaceId": exact matching place id from the catalog, or "" if they asked a general question instead of one destination
        - "reply": short warm 1-2 sentence spoken response in the requested language without markdown.
        """

        let payload: [String: Any] = [
            "contents": [
                [
                    "parts": [
                        ["text": prompt],
                        [
                            "inlineData": [
                                "mimeType": "audio/mp4",
                                "data": audioData.base64EncodedString()
                            ]
                        ]
                    ]
                ]
            ],
            "generationConfig": [
                "responseMimeType": "application/json",
                "responseSchema": [
                    "type": "OBJECT",
                    "properties": [
                        "transcript": ["type": "STRING"],
                        "matchedPlaceId": ["type": "STRING"],
                        "reply": ["type": "STRING"]
                    ]
                ],
                "maxOutputTokens": 600,
                "temperature": 0.2
            ]
        ]

        if let rawJson = await callGeminiText(payload: payload),
           let data = rawJson.data(using: .utf8),
           let obj = try? JSONSerialization.jsonObject(with: data) as? [String: Any] {
            let transcript = ((obj["transcript"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            var matchedId = ((obj["matchedPlaceId"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            let validIds = Set(places.map { $0.id })
            if matchedId.isEmpty || !validIds.contains(matchedId) {
                matchedId = matchPlacesByKeywords(text: transcript, places: places).first?.id ?? ""
            }
            let reply = ((obj["reply"] as? String) ?? "").trimmingCharacters(in: .whitespacesAndNewlines)
            return HalabjaVoiceRouteInterpretation(
                transcript: transcript,
                matchedPlaceId: matchedId.isEmpty ? nil : matchedId,
                reply: reply
            )
        }

        let fallbackReply: String = {
            switch language {
            case .kurdish: return "نەتوانرا دەنگەکە بخوێنرێتەوە. تکایە دووبارە بە ڕوونی ناوی شوێنەکە بڵێ."
            case .english: return "Could not understand the voice command. Please try speaking the destination name clearly."
            case .arabic: return "تعذر فهم الأمر الصوتي. يرجى المحاولة مرة أخرى بوضوح."
            }
        }()
        return HalabjaVoiceRouteInterpretation(transcript: "", matchedPlaceId: nil, reply: fallbackReply)
    }

    // MARK: - Helpers

    private static func callGeminiText(payload: [String: Any]) async -> String? {
        let apiKey = FirebaseConfig.apiKey
        guard !apiKey.isEmpty,
              let bodyData = try? JSONSerialization.data(withJSONObject: payload) else {
            return nil
        }

        for model in models {
            guard let url = URL(string: "https://generativelanguage.googleapis.com/v1beta/models/\(model):generateContent?key=\(apiKey)") else {
                continue
            }
            var request = URLRequest(url: url)
            request.httpMethod = "POST"
            request.timeoutInterval = 18
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = bodyData

            do {
                let (data, response) = try await URLSession.shared.data(for: request)
                guard let http = response as? HTTPURLResponse, (200...299).contains(http.statusCode),
                      let json = try JSONSerialization.jsonObject(with: data) as? [String: Any],
                      let candidates = json["candidates"] as? [[String: Any]],
                      let content = candidates.first?["content"] as? [String: Any],
                      let parts = content["parts"] as? [[String: Any]] else {
                    continue
                }
                let text = parts.compactMap { $0["text"] as? String }.joined()
                if !text.trimmingCharacters(in: .whitespacesAndNewlines).isEmpty {
                    return text
                }
            } catch {
                continue
            }
        }
        return nil
    }

    private static func languageInstruction(_ language: MapGuideLanguage) -> String {
        switch language {
        case .kurdish:
            return "زمانی داواکراو: کوردی سۆرانی (Kurdish Sorani). تەنها بە کوردی سۆرانی وەڵام بدەرەوە."
        case .english:
            return "Required response language: Natural, warm English only. Translate place names smoothly."
        case .arabic:
            return "اللغة المطلوبة للإجابة: اللغة العربية الواضحة فقط."
        }
    }

    private static func buildContextPrompt(
        places: [TouristPlace],
        selectedPlace: TouristPlace?,
        userCoord: CLLocationCoordinate2D?,
        routeInfo: HalabjaIOSRouteInfo?
    ) -> String {
        var lines: [String] = []
        if let u = userCoord {
            lines.append(String(format: "User location: %.4f, %.4f", u.latitude, u.longitude))
        } else {
            lines.append("User location: Halabja city center (35.1785, 45.9868)")
        }
        if let sel = selectedPlace {
            var line = "Selected place: id=\(sel.id), name=\(sel.nameKu)"
            if let r = routeInfo {
                line += String(format: ", routeDistance=%.1fkm, eta=%dmin", r.distanceKm, r.durationMinutes)
            }
            lines.append(line)
        }
        lines.append("Verified Halabja locations:")
        for p in places {
            lines.append(String(format: "- id=%@ | %@ | region=%@ | %.4f,%.4f | %@", p.id, p.nameKu, p.region.titleKu, p.latitude, p.longitude, p.bestSeasonKu))
        }
        return lines.joined(separator: "\n")
    }

    private static func extractPlaceIds(from text: String, validIds: Set<String>) -> [String] {
        guard let regex = try? NSRegularExpression(pattern: #"\[\[PLACE:([a-zA-Z0-9_-]+)\]\]"#) else {
            return []
        }
        let matches = regex.matches(in: text, range: NSRange(text.startIndex..., in: text))
        var result: [String] = []
        for m in matches {
            if m.numberOfRanges >= 2, let range = Range(m.range(at: 1), in: text) {
                let pid = String(text[range])
                if validIds.contains(pid) && !result.contains(pid) {
                    result.append(pid)
                }
            }
        }
        return result
    }

    private static func stripPlaceTags(_ text: String) -> String {
        text.replacingOccurrences(of: #"\[\[PLACE:[^\]]+\]\]"#, with: "", options: .regularExpression)
            .trimmingCharacters(in: .whitespacesAndNewlines)
    }

    private static func matchPlacesByKeywords(text: String, places: [TouristPlace]) -> [TouristPlace] {
        let lower = text.lowercased()
        guard !lower.isEmpty else { return [] }
        let keywordAliases: [String: [String]] = [
            "ahmad_awa_waterfall": ["ئەحمەدئاوا", "احمداوا", "ahmad awa", "ahmadawa"],
            "zalm_waterfall": ["زەڵم", "زلم", "zalm"],
            "nawroli_village": ["نەوڕۆڵی", "نەورۆڵی", "نورولي", "nawroli"],
            "mount_balambo": ["باڵامبۆ", "بالامبو", "balambo"],
            "tawela_town": ["تەوێڵە", "تويلة", "tawela"],
            "biyara_town": ["بیارە", "بيارة", "biyara"],
            "khurmal_town": ["خورماڵ", "خورمال", "khurmal"],
            "halabja_monument": ["مۆنۆمێنت", "مونومنت", "monument", "memorial"],
            "sirwan_river_basin": ["سیروان", "سيروان", "sirwan"],
            "shnrwe_mountain": ["شنروێ", "شنروي", "shnrwe"],
            "sazan_village": ["سازان", "sazan"],
            "anab_village": ["عەنەب", "عنب", "anab"],
            "ababeyli_village": ["عەبابەیلێ", "عبابيلي", "ababeyli"],
            "darashish_village": ["دەرەشیش", "درشيش", "darashish"],
            "zamaqi_tapakura": ["زەمەقی", "تەپەکوڕە", "زمقي", "zamaqi", "tapakura"]
        ]
        var matched: [TouristPlace] = []
        for (placeId, aliases) in keywordAliases {
            if aliases.contains(where: { lower.contains($0) }),
               let p = places.first(where: { $0.id == placeId }) {
                matched.append(p)
            }
        }
        for p in places where !matched.contains(where: { $0.id == p.id }) {
            if lower.contains(p.nameKu.lowercased()) {
                matched.append(p)
            }
        }
        return matched
    }
}
