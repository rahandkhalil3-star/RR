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

@MainActor
final class HalabjaIOSVoiceGuide: NSObject, ObservableObject, AVSpeechSynthesizerDelegate {
    @Published var isSpeaking: Bool = false
    @Published var currentText: String? = nil

    private let synthesizer = AVSpeechSynthesizer()

    override init() {
        super.init()
        synthesizer.delegate = self
    }

    func speak(_ text: String) {
        let clean = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !clean.isEmpty else { return }
        if synthesizer.isSpeaking {
            synthesizer.stopSpeaking(at: .immediate)
        }
        let utterance = AVSpeechUtterance(string: clean)
        utterance.voice = AVSpeechSynthesisVoice(language: "ckb-IQ")
            ?? AVSpeechSynthesisVoice(language: "ku")
            ?? AVSpeechSynthesisVoice(language: "ar-IQ")
            ?? AVSpeechSynthesisVoice(language: "fa-IR")
        utterance.rate = 0.46
        currentText = clean
        isSpeaking = true
        synthesizer.speak(utterance)
    }

    func stop() {
        synthesizer.stopSpeaking(at: .immediate)
        isSpeaking = false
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

struct HalabjaIOSRouteInfo {
    let polyline: MKPolyline?
    let distanceKm: Double
    let durationMinutes: Int
    let stepsKu: [String]
}

struct HalabjaMapView: View {
    @EnvironmentObject private var store: TouristStore
    @StateObject private var locationManager = HalabjaIOSLocationManager()
    @StateObject private var voiceGuide = HalabjaIOSVoiceGuide()

    @State private var selectedRegionFilter: TouristRegion? = nil
    @State private var isSatelliteMap: Bool = false
    @State private var activeRoute: HalabjaIOSRouteInfo? = nil
    @State private var isRouteLoading: Bool = false
    @State private var currentStepIndex: Int = 0
    @State private var recenterToken: Int = 0
    @State private var detailPlace: TouristPlace? = nil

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
                    routePolyline: activeRoute?.polyline,
                    isSatellite: isSatelliteMap,
                    showsUserLocation: locationManager.isAuthorized,
                    recenterCoordinate: locationManager.userCoordinate ?? halabjaCenter,
                    recenterToken: recenterToken,
                    onSelectPlace: { place in
                        selectPlaceAndRoute(place)
                    }
                )
                .ignoresSafeArea(edges: .top)

                VStack {
                    regionFilterBar

                    if voiceGuide.isSpeaking, let spoken = voiceGuide.currentText {
                        HStack(spacing: 8) {
                            Image(systemName: "speaker.wave.2.fill")
                                .foregroundColor(HalabjaTheme.gold)
                            Text(spoken)
                                .font(.caption)
                                .foregroundColor(.white)
                                .lineLimit(2)
                            Spacer()
                            Button {
                                voiceGuide.stop()
                            } label: {
                                Image(systemName: "stop.circle.fill")
                                    .foregroundColor(.white)
                            }
                        }
                        .padding(10)
                        .background(HalabjaTheme.emerald.opacity(0.95))
                        .clipShape(RoundedRectangle(cornerRadius: 14))
                        .padding(.horizontal, 12)
                    }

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
                        }
                        .padding(.trailing, 12)
                    }

                    bottomOverlay
                }
            }
            .onAppear {
                locationManager.requestLocation()
                if let focused = store.mapFocusedPlace {
                    selectPlaceAndRoute(focused)
                }
            }
            .onChange(of: store.mapFocusedPlace?.id) { newId in
                if let newId, let matched = store.allPlaces.first(where: { $0.id == newId }) {
                    selectPlaceAndRoute(matched)
                }
            }
            .sheet(item: $detailPlace) { place in
                NavigationStack {
                    DetailView(place: place)
                        .environmentObject(store)
                }
            }
        }
    }

    private var regionFilterBar: some View {
        ScrollView(.horizontal, showsIndicators: false) {
            HStack(spacing: 8) {
                Button {
                    selectedRegionFilter = nil
                } label: {
                    Text("هەموو (\(store.allPlaces.count))")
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
            .padding(.top, 8)
        }
    }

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
                            Text(String(format: "دووری: %.1f کم • %d خولەک", route.distanceKm, route.durationMinutes))
                                .font(.caption)
                                .foregroundColor(HalabjaTheme.emerald)
                        } else {
                            Text(selected.distanceFromCenterKu)
                                .font(.caption)
                                .foregroundColor(.secondary)
                        }
                    }

                    Spacer()

                    Button {
                        store.mapFocusedPlace = nil
                        activeRoute = nil
                        voiceGuide.stop()
                    } label: {
                        Image(systemName: "xmark.circle.fill")
                            .font(.title3)
                            .foregroundColor(.secondary)
                    }
                }

                if isRouteLoading {
                    ProgressView("ڕێگاکە ئامادە دەکرێت...")
                        .font(.caption)
                } else if let route = activeRoute, !route.stepsKu.isEmpty {
                    let safeIdx = min(max(0, currentStepIndex), route.stepsKu.count - 1)
                    VStack(alignment: .leading, spacing: 6) {
                        HStack {
                            Text("هەنگاوی \(safeIdx + 1) لە \(route.stepsKu.count)")
                                .font(.caption.bold())
                                .foregroundColor(HalabjaTheme.emerald)
                            Spacer()
                            Button {
                                if safeIdx > 0 {
                                    currentStepIndex = safeIdx - 1
                                    voiceGuide.speak(route.stepsKu[safeIdx - 1])
                                }
                            } label: {
                                Image(systemName: "chevron.right.circle.fill")
                            }
                            .disabled(safeIdx == 0)

                            Button {
                                if safeIdx < route.stepsKu.count - 1 {
                                    currentStepIndex = safeIdx + 1
                                    voiceGuide.speak(route.stepsKu[safeIdx + 1])
                                }
                            } label: {
                                Image(systemName: "chevron.left.circle.fill")
                            }
                            .disabled(safeIdx >= route.stepsKu.count - 1)
                        }
                        Text(route.stepsKu[safeIdx])
                            .font(.subheadline)
                            .fixedSize(horizontal: false, vertical: true)
                    }
                    .padding(10)
                    .background(HalabjaTheme.emerald.opacity(0.10))
                    .clipShape(RoundedRectangle(cornerRadius: 12))
                }

                HStack(spacing: 8) {
                    Button {
                        if let route = activeRoute, !route.stepsKu.isEmpty {
                            let safeIdx = min(max(0, currentStepIndex), route.stepsKu.count - 1)
                            let intro = String(format: "ڕێنمایی بەرەو %@، دووری %.1f کیلۆمەتر. ", selected.nameKu, route.distanceKm)
                            voiceGuide.speak(intro + route.stepsKu[safeIdx])
                        } else {
                            voiceGuide.speak(selected.guideOverviewKu)
                        }
                    } label: {
                        Label("ڕێنمایی دەنگی کوردی", systemImage: "speaker.wave.2.fill")
                            .font(.caption.bold())
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 10)
                            .background(HalabjaTheme.emerald)
                            .foregroundColor(.white)
                            .clipShape(RoundedRectangle(cornerRadius: 12))
                    }

                    Button {
                        detailPlace = selected
                    } label: {
                        Label("زانیاری", systemImage: "info.circle")
                            .font(.caption.bold())
                            .padding(.horizontal, 14)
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
                            selectPlaceAndRoute(place)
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
                            .frame(width: 190, alignment: .leading)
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

    private func selectPlaceAndRoute(_ place: TouristPlace) {
        store.mapFocusedPlace = place
        currentStepIndex = 0
        isRouteLoading = true
        let start = locationManager.userCoordinate ?? halabjaCenter
        let dest = CLLocationCoordinate2D(latitude: place.latitude, longitude: place.longitude)

        let req = MKDirections.Request()
        req.source = MKMapItem(placemark: MKPlacemark(coordinate: start))
        req.destination = MKMapItem(placemark: MKPlacemark(coordinate: dest))
        req.transportType = .automobile

        MKDirections(request: req).calculate { response, _ in
            Task { @MainActor in
                isRouteLoading = false
                if let route = response?.routes.first {
                    let km = route.distance / 1000.0
                    let mins = max(1, Int(round(route.expectedTravelTime / 60.0)))
                    let stepsKu = route.steps
                        .map { step in
                            let inst = step.instructions.trimmingCharacters(in: .whitespacesAndNewlines)
                            if inst.isEmpty {
                                return "بەردەوام بە بەرەو \(place.nameKu)"
                            }
                            return "\(inst) (\(Int(route.distance > 0 ? step.distance : 0)) مەتر)"
                        }
                    activeRoute = HalabjaIOSRouteInfo(
                        polyline: route.polyline,
                        distanceKm: km,
                        durationMinutes: mins,
                        stepsKu: stepsKu.isEmpty ? ["بەرەو \(place.nameKu) بڕۆ."] : stepsKu
                    )
                } else {
                    let d = CLLocation(latitude: start.latitude, longitude: start.longitude)
                        .distance(from: CLLocation(latitude: dest.latitude, longitude: dest.longitude)) / 1000.0
                    let est = max(2, Int(round((d / 42.0) * 60.0)))
                    activeRoute = HalabjaIOSRouteInfo(
                        polyline: nil,
                        distanceKm: d,
                        durationMinutes: est,
                        stepsKu: ["لە شوێنی ئێستاوە بە دووری \(String(format: "%.1f", d)) کم بەرەو \(place.nameKu) بڕۆ."]
                    )
                }
            }
        }
    }
}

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
    let routePolyline: MKPolyline?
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
            span: MKCoordinateSpan(latitudeDelta: 0.35, longitudeDelta: 0.35)
        )
        map.setRegion(region, animated: false)
        return map
    }

    func updateUIView(_ uiView: MKMapView, context: Context) {
        context.coordinator.onSelectPlace = onSelectPlace
        context.coordinator.selectedPlaceId = selectedPlace?.id
        uiView.mapType = isSatellite ? .hybrid : .standard
        uiView.showsUserLocation = showsUserLocation

        // Update annotations if list changed
        let existingIds = uiView.annotations.compactMap { ($0 as? HalabjaPlaceAnnotation)?.place.id }
        let newIds = places.map { $0.id }
        if existingIds != newIds {
            let toRemove = uiView.annotations.filter { $0 is HalabjaPlaceAnnotation }
            uiView.removeAnnotations(toRemove)
            uiView.addAnnotations(places.map { HalabjaPlaceAnnotation(place: $0) })
        }

        // Update route overlay only when polyline reference changes
        let routeId = routePolyline.map { ObjectIdentifier($0) }
        if context.coordinator.lastRouteId != routeId {
            context.coordinator.lastRouteId = routeId
            uiView.removeOverlays(uiView.overlays)
            if let routePolyline {
                uiView.addOverlay(routePolyline)
                let rect = routePolyline.boundingMapRect
                uiView.setVisibleMapRect(rect, edgePadding: UIEdgeInsets(top: 90, left: 45, bottom: 260, right: 45), animated: true)
            }
        }

        if routePolyline == nil, let selectedPlace, context.coordinator.lastFocusedId != selectedPlace.id {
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
        var selectedPlaceId: String? = nil
        var lastFocusedId: String? = nil
        var lastRouteId: ObjectIdentifier? = nil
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
            if let polyline = overlay as? MKPolyline {
                let renderer = MKPolylineRenderer(polyline: polyline)
                renderer.strokeColor = UIColor(HalabjaTheme.emerald)
                renderer.lineWidth = 6
                return renderer
            }
            return MKOverlayRenderer(overlay: overlay)
        }
    }
}
