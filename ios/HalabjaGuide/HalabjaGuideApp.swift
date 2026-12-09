import SwiftUI

@main
struct HalabjaGuideApp: App {
    @StateObject private var store = TouristStore()
    @Environment(\.scenePhase) private var scenePhase
    @State private var selectedTab: Int = 0

    var body: some Scene {
        WindowGroup {
            Group {
                if store.session == nil && !store.isGuestMode {
                    AuthView()
                } else {
                    TabView(selection: $selectedTab) {
                        ExploreView(
                            onOpenGuide: { selectedTab = 2 },
                            onOpenMap: { selectedTab = 1 }
                        )
                            .tabItem {
                                Label("شوێنەکان", systemImage: "safari.fill")
                            }
                            .tag(0)

                        HalabjaMapView()
                            .tabItem {
                                Label("نەخشە", systemImage: "map.fill")
                            }
                            .tag(1)

                        SavedPlacesView()
                            .tabItem {
                                Label("دڵخوازەکان", systemImage: "heart.fill")
                            }
                            .tag(2)

                        HalabjaGuideInfoView(totalPlaces: store.allPlaces.count)
                            .tabItem {
                                Label("ڕێبەری هەڵەبجە", systemImage: "info.circle.fill")
                            }
                            .tag(3)

                        if store.isStaff {
                            InAppAdminView()
                                .tabItem {
                                    Label(store.isAdmin ? "ئەدمین" : "بەڕێوەبردن", systemImage: "slider.horizontal.3")
                                }
                                .tag(4)
                        }
                    }
                    .onChange(of: store.mapFocusedPlace?.id) { newId in
                        if newId != nil {
                            selectedTab = 1
                        }
                    }
                    .tint(HalabjaTheme.emerald)
                }
            }
            .environmentObject(store)
            .environment(\.layoutDirection, .rightToLeft)
            .onChange(of: scenePhase) { phase in
                if phase == .active && store.session != nil {
                    Task { await store.refreshFromFirebase() }
                }
            }
        }
    }
}
