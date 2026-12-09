import SwiftUI
import UIKit

struct DetailView: View {
    @EnvironmentObject private var store: TouristStore
    let place: TouristPlace

    @State private var noteText: String = ""
    @State private var showSavedToast = false
    @State private var selectedPhotoIndex: Int = 0

    private var photoUrls: [String] {
        var result: [String] = []
        if let custom = place.customImageUrl?.trimmingCharacters(in: .whitespacesAndNewlines),
           custom.hasPrefix("https://") {
            result.append(custom)
        }
        for url in place.galleryUrls where url.hasPrefix("https://") && !result.contains(url) {
            result.append(url)
        }
        return result
    }

    var body: some View {
        let userState = store.state(for: place.id)

        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                headerBanner(isFavorite: userState.isFavorite)

                if photoUrls.count > 1 {
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(Array(photoUrls.enumerated()), id: \.offset) { idx, url in
                                Button {
                                    withAnimation {
                                        selectedPhotoIndex = idx
                                    }
                                } label: {
                                    BundleImageView(
                                        imageName: place.bannerName,
                                        customImageBase64: nil,
                                        customImageUrl: url
                                    )
                                    .frame(width: 84, height: 58)
                                    .clipShape(RoundedRectangle(cornerRadius: 10))
                                    .overlay(
                                        RoundedRectangle(cornerRadius: 10)
                                            .stroke(
                                                selectedPhotoIndex == idx ? HalabjaTheme.gold : Color.clear,
                                                lineWidth: 2
                                            )
                                    )
                                }
                                .buttonStyle(.plain)
                            }
                        }
                        .padding(.horizontal, 16)
                    }
                }

                VStack(alignment: .leading, spacing: 16) {
                    HStack(spacing: 8) {
                        StatBadgeCard(icon: "sun.max.fill", label: "باشترین کات", value: place.bestSeasonKu)
                        StatBadgeCard(icon: "mappin.and.ellipse", label: "دووری لە ناوشار", value: place.distanceFromCenterKu)
                        StatBadgeCard(icon: "tag.fill", label: "جۆر", value: place.category.labelKu)
                    }

                    // Halabja Guide Overview Card
                    HStack(alignment: .top, spacing: 12) {
                        ZStack {
                            Circle()
                                .fill(HalabjaTheme.emerald)
                                .frame(width: 44, height: 44)
                            Image(systemName: "safari.fill")
                                .foregroundColor(HalabjaTheme.gold)
                        }
                        VStack(alignment: .leading, spacing: 4) {
                            Text("ڕێبەری هەڵەبجە")
                                .font(.headline)
                                .foregroundColor(HalabjaTheme.emerald)
                            Text(place.guideOverviewKu)
                                .font(.body)
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(HalabjaTheme.emerald.opacity(0.10))
                    .clipShape(RoundedRectangle(cornerRadius: 16))

                    Text(place.descriptionKu)
                        .font(.body)

                    // Highlights
                    VStack(alignment: .leading, spacing: 8) {
                        Text("دیارترین تایبەتمەندییەکان")
                            .font(.headline)
                            .foregroundColor(HalabjaTheme.emerald)
                        ForEach(place.highlightsKu, id: \.self) { item in
                            HStack(alignment: .top, spacing: 6) {
                                Text("•")
                                    .fontWeight(.bold)
                                    .foregroundColor(HalabjaTheme.gold)
                                Text(item)
                                    .font(.subheadline)
                            }
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(Color(.secondarySystemGroupedBackground))
                    .clipShape(RoundedRectangle(cornerRadius: 16))

                    // Visitor Tips
                    HStack(alignment: .top, spacing: 10) {
                        Image(systemName: "lightbulb.fill")
                            .foregroundColor(HalabjaTheme.gold)
                        VStack(alignment: .leading, spacing: 4) {
                            Text("ڕێنمایی گەشتیار")
                                .font(.headline)
                            Text(place.visitorTipsKu)
                                .font(.subheadline)
                                .foregroundColor(.secondary)
                        }
                    }
                    .padding(14)
                    .frame(maxWidth: .infinity, alignment: .leading)
                    .background(HalabjaTheme.gold.opacity(0.14))
                    .clipShape(RoundedRectangle(cornerRadius: 16))

                    // Map & Visited Actions
                    HStack(spacing: 8) {
                        Button {
                            store.mapFocusedPlace = place
                        } label: {
                            Label("پیشاندان لە نەخشەی ئەپ", systemImage: "map.fill")
                                .font(.subheadline.bold())
                                .frame(maxWidth: .infinity)
                                .padding(.vertical, 13)
                                .background(HalabjaTheme.emerald)
                                .foregroundColor(.white)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        }

                        Button {
                            openInAppleMaps()
                        } label: {
                            Image(systemName: "arrow.triangle.turn.up.right.diamond.fill")
                                .font(.headline)
                                .padding(13)
                                .background(HalabjaTheme.gold.opacity(0.22))
                                .foregroundColor(HalabjaTheme.emerald)
                                .clipShape(RoundedRectangle(cornerRadius: 14))
                        }
                        .accessibilityLabel("Apple Maps")

                        Button {
                            store.toggleVisited(place.id)
                        } label: {
                            Label(
                                userState.isVisited ? "سەردانم کردووە ✓" : "تۆماری سەردان",
                                systemImage: "checkmark.circle.fill"
                            )
                            .font(.subheadline.bold())
                            .frame(maxWidth: .infinity)
                            .padding(.vertical, 13)
                            .background(userState.isVisited ? HalabjaTheme.emerald.opacity(0.18) : Color(.secondarySystemGroupedBackground))
                            .foregroundColor(HalabjaTheme.emerald)
                            .clipShape(RoundedRectangle(cornerRadius: 14))
                            .overlay(
                                RoundedRectangle(cornerRadius: 14)
                                    .stroke(HalabjaTheme.emerald, lineWidth: 1)
                            )
                        }
                    }

                    // Personal Note
                    VStack(alignment: .leading, spacing: 8) {
                        Label("یادداشتی گەشتەکەت لێرە", systemImage: "note.text")
                            .font(.headline)
                            .foregroundColor(HalabjaTheme.emerald)

                        TextEditor(text: $noteText)
                            .frame(minHeight: 75)
                            .padding(8)
                            .background(Color(.systemBackground))
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                            .overlay(
                                RoundedRectangle(cornerRadius: 10)
                                    .stroke(Color.secondary.opacity(0.25), lineWidth: 1)
                            )

                        HStack {
                            if showSavedToast {
                                Text("یادداشت پاشەکەوت کرا ✓")
                                    .font(.caption)
                                    .foregroundColor(HalabjaTheme.emerald)
                            }
                            Spacer()
                            Button("پاشەکەوتکردنی یادداشت") {
                                store.saveNote(noteText, for: place.id)
                                showSavedToast = true
                            }
                            .font(.subheadline.bold())
                            .padding(.horizontal, 14)
                            .padding(.vertical, 8)
                            .background(HalabjaTheme.emerald.opacity(0.12))
                            .foregroundColor(HalabjaTheme.emerald)
                            .clipShape(RoundedRectangle(cornerRadius: 10))
                        }
                    }
                    .padding(14)
                    .background(Color(.secondarySystemGroupedBackground))
                    .clipShape(RoundedRectangle(cornerRadius: 16))
                }
                .padding(.horizontal, 16)
            }
            .padding(.bottom, 28)
        }
        .background(Color(.systemGroupedBackground))
        .navigationTitle(place.nameKu)
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            noteText = store.state(for: place.id).personalNote
        }
    }

    private func headerBanner(isFavorite: Bool) -> some View {
        let urls = photoUrls
        let count = max(1, urls.count)

        return ZStack(alignment: .bottomLeading) {
            TabView(selection: $selectedPhotoIndex) {
                ForEach(0..<count, id: \.self) { idx in
                    BundleImageView(
                        imageName: place.bannerName,
                        customImageBase64: idx == 0 ? place.customImageBase64 : nil,
                        customImageUrl: idx < urls.count ? urls[idx] : place.customImageUrl
                    )
                    .frame(height: 255)
                    .clipped()
                    .tag(idx)
                }
            }
            .frame(height: 255)
            .tabViewStyle(.page(indexDisplayMode: .never))

            LinearGradient(
                colors: [.black.opacity(0.25), .clear, .black.opacity(0.86)],
                startPoint: .top,
                endPoint: .bottom
            )
            .allowsHitTesting(false)

            VStack(alignment: .leading, spacing: 6) {
                Text(store.regionTitle(place.region))
                    .font(.caption.bold())
                    .padding(.horizontal, 10)
                    .padding(.vertical, 4)
                    .background(place.region.accentColor)
                    .foregroundColor(.white)
                    .clipShape(RoundedRectangle(cornerRadius: 8))

                Text(place.nameKu)
                    .font(.title2.bold())
                    .foregroundColor(.white)

                Text(place.subtitleKu)
                    .font(.subheadline)
                    .foregroundColor(.white.opacity(0.9))
            }
            .padding(16)
            .allowsHitTesting(false)
        }
        .overlay(alignment: .topTrailing) {
            HStack(spacing: 8) {
                if count > 1 {
                    Text("\(selectedPhotoIndex + 1) / \(count)")
                        .font(.caption2.bold())
                        .foregroundColor(.white)
                        .padding(.horizontal, 9)
                        .padding(.vertical, 5)
                        .background(Color.black.opacity(0.5))
                        .clipShape(Capsule())
                }
                Button {
                    store.toggleFavorite(place.id)
                } label: {
                    Image(systemName: isFavorite ? "heart.fill" : "heart")
                        .font(.title3)
                        .foregroundColor(isFavorite ? HalabjaTheme.crimson : .white)
                        .padding(10)
                        .background(Color.black.opacity(0.45))
                        .clipShape(Circle())
                }
            }
            .padding(14)
        }
    }

    private func openInAppleMaps() {
        let encoded = place.nameKu.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? "Halabja"
        if let url = URL(string: "http://maps.apple.com/?ll=\(place.latitude),\(place.longitude)&q=\(encoded)") {
            UIApplication.shared.open(url)
        }
    }
}

private struct StatBadgeCard: View {
    let icon: String
    let label: String
    let value: String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Image(systemName: icon)
                .font(.subheadline)
                .foregroundColor(HalabjaTheme.emerald)
            Text(label)
                .font(.caption2)
                .foregroundColor(.secondary)
            Text(value)
                .font(.caption.bold())
                .lineLimit(2)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(10)
        .background(Color(.secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }
}
