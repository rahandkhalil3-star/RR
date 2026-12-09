import SwiftUI

struct AdminRegionsTabView: View {
    @EnvironmentObject private var store: TouristStore
    @State private var editingRegion: EditableRegion? = nil

    var body: some View {
        List {
            ForEach(store.staffRegions) { item in
                let countInRegion = store.adminAllPlaces.filter { $0.region == item.region }.count
                HStack(spacing: 12) {
                    Circle()
                        .fill(item.region.accentColor)
                        .frame(width: 14, height: 14)

                    VStack(alignment: .leading, spacing: 4) {
                        Text(item.titleKu)
                            .font(.headline)
                        Text("\(countInRegion) شوێن • ڕیزبەندی: \(item.sortOrder)")
                            .font(.caption)
                            .foregroundColor(.secondary)
                    }

                    Spacer()

                    Button {
                        var updated = item
                        updated.published.toggle()
                        store.saveRegion(updated) {}
                    } label: {
                        Image(systemName: item.published ? "eye.fill" : "eye.slash.fill")
                            .foregroundColor(item.published ? HalabjaTheme.emerald : .red)
                    }
                    .buttonStyle(.borderless)
                    .disabled(store.isMutating)
                }
                .contentShape(Rectangle())
                .onTapGesture {
                    editingRegion = item
                }
            }
        }
        .listStyle(.plain)
        .refreshable {
            await store.refreshFromFirebase()
        }
        .sheet(item: $editingRegion) { reg in
            AdminRegionEditorSheet(regionItem: reg)
                .environmentObject(store)
        }
    }
}

private struct AdminRegionEditorSheet: View {
    @EnvironmentObject private var store: TouristStore
    @Environment(\.dismiss) private var dismiss

    let regionItem: EditableRegion

    @State private var titleKu: String = ""
    @State private var sortOrderText: String = "1"
    @State private var published: Bool = true
    @State private var validationError: String? = nil

    var body: some View {
        NavigationStack {
            Form {
                if let validationError {
                    Text(validationError)
                        .font(.caption)
                        .foregroundColor(.red)
                }

                Section("زانیاری بەش") {
                    Text("کۆدی بنەڕەتی: \(regionItem.id)")
                        .font(.caption)
                        .foregroundColor(.secondary)
                    TextField("ناوی بەش بە کوردی *", text: $titleKu)
                    TextField("ڕیزبەندی (ژمارە)", text: $sortOrderText)
                        .keyboardType(.numberPad)
                    Toggle("پیشاندان لە ئەپدا", isOn: $published)
                }

                Section {
                    Button {
                        let clean = titleKu.trimmingCharacters(in: .whitespacesAndNewlines)
                        guard !clean.isEmpty else {
                            validationError = "تکایە ناوی بەش بنووسە"
                            return
                        }
                        let updated = EditableRegion(
                            region: regionItem.region,
                            titleKu: clean,
                            published: published,
                            sortOrder: Int(sortOrderText) ?? regionItem.sortOrder
                        )
                        store.saveRegion(updated) {
                            dismiss()
                        }
                    } label: {
                        HStack {
                            Spacer()
                            Text(store.isMutating ? "پاشەکەوت دەکرێت..." : "پاشەکەوتکردنی بەش")
                                .font(.headline)
                                .foregroundColor(.white)
                            Spacer()
                        }
                        .padding(.vertical, 6)
                    }
                    .listRowBackground(HalabjaTheme.emerald)
                    .disabled(store.isMutating)
                }
            }
            .navigationTitle("دەستکاری بەش")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("داخستن") { dismiss() }
                }
            }
            .onAppear {
                titleKu = regionItem.titleKu
                sortOrderText = String(regionItem.sortOrder)
                published = regionItem.published
            }
        }
    }
}

struct AdminUsersTabView: View {
    @EnvironmentObject private var store: TouristStore
    @State private var searchText: String = ""
    @State private var showAssignEmailSheet = false

    private var filteredAccounts: [UserAccountRecord] {
        let q = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        if q.isEmpty { return store.userAccounts }
        return store.userAccounts.filter {
            $0.email.localizedCaseInsensitiveContains(q) ||
            $0.displayName.localizedCaseInsensitiveContains(q) ||
            $0.role.labelKu.localizedCaseInsensitiveContains(q)
        }
    }

    private var pendingInvites: [EmailRoleInvite] {
        let existingEmails = Set(store.userAccounts.map { $0.email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased() })
        let q = searchText.trimmingCharacters(in: .whitespacesAndNewlines)
        return store.emailRoleInvites.filter { invite in
            !existingEmails.contains(invite.email.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()) &&
            (q.isEmpty || invite.email.localizedCaseInsensitiveContains(q) || invite.role.labelKu.localizedCaseInsensitiveContains(q))
        }
    }

    var body: some View {
        VStack(spacing: 0) {
            HStack(spacing: 8) {
                summaryChip(
                    title: "ئەکاونتەکان",
                    value: "\(store.userAccounts.count)",
                    color: HalabjaTheme.emerald
                )
                summaryChip(
                    title: "دەستکاریکەر",
                    value: "\(store.userAccounts.filter { $0.role == .helper }.count)",
                    color: HalabjaTheme.gold
                )
                summaryChip(
                    title: "ئەدمین",
                    value: "\(store.userAccounts.filter { $0.role == .admin }.count)",
                    color: HalabjaTheme.crimson
                )
            }
            .padding(.horizontal, 16)
            .padding(.top, 10)

            Button {
                showAssignEmailSheet = true
            } label: {
                Label("پێدانی ڕۆڵ بە جیمەیڵێک", systemImage: "person.badge.plus")
                    .font(.subheadline.bold())
                    .frame(maxWidth: .infinity)
                    .padding(.vertical, 10)
                    .background(HalabjaTheme.crimson)
                    .foregroundColor(.white)
                    .clipShape(RoundedRectangle(cornerRadius: 12))
            }
            .padding(.horizontal, 16)
            .padding(.top, 8)
            .disabled(store.isMutating)

            HStack {
                Image(systemName: "magnifyingglass")
                    .foregroundColor(.secondary)
                TextField("گەڕان بە جیمەیڵ، ناو یان ڕۆڵ...", text: $searchText)
                    .textFieldStyle(.plain)
            }
            .padding(10)
            .background(Color(.secondarySystemGroupedBackground))
            .clipShape(RoundedRectangle(cornerRadius: 12))
            .padding(.horizontal, 16)
            .padding(.vertical, 8)

            if filteredAccounts.isEmpty && pendingInvites.isEmpty {
                Spacer()
                Text("هێشتا هیچ ئەکاونتێک تۆمار نەکراوە.")
                    .font(.subheadline)
                    .foregroundColor(.secondary)
                Spacer()
            } else {
                List {
                    if !pendingInvites.isEmpty {
                        Section("جیمەیڵە چاوەڕوانکراوەکان (ڕۆڵی پێشوەختە)") {
                            ForEach(pendingInvites) { invite in
                                HStack {
                                    VStack(alignment: .leading, spacing: 3) {
                                        Text(invite.email)
                                            .font(.subheadline.bold())
                                        Text("ڕۆڵی دیاریکراو: \(invite.role.labelKu) • چاوەڕێی چوونەژوورەوەیە")
                                            .font(.caption)
                                            .foregroundColor(.secondary)
                                    }
                                    Spacer()
                                    Button(role: .destructive) {
                                        store.removeEmailRoleInvite(invite.email)
                                    } label: {
                                        Image(systemName: "trash")
                                            .foregroundColor(.red)
                                    }
                                    .buttonStyle(.borderless)
                                    .disabled(store.isMutating)
                                }
                            }
                        }
                    }

                    ForEach(filteredAccounts) { account in
                        let isPrimaryAdmin = FirebaseConfig.isBootstrappedAdminEmail(account.email)
                        VStack(alignment: .leading, spacing: 8) {
                            HStack(spacing: 12) {
                                Circle()
                                    .fill(roleColor(account.role).opacity(0.16))
                                    .frame(width: 42, height: 42)
                                    .overlay(
                                        Text(initials(for: account))
                                            .font(.subheadline.bold())
                                            .foregroundColor(roleColor(account.role))
                                    )

                                VStack(alignment: .leading, spacing: 3) {
                                    Text(account.displayName.isEmpty ? account.email : account.displayName)
                                        .font(.subheadline.bold())
                                        .lineLimit(1)
                                    Text(account.email.isEmpty ? account.uid : account.email)
                                        .font(.caption)
                                        .foregroundColor(.secondary)
                                        .lineLimit(1)

                                    HStack(spacing: 6) {
                                        Text(isPrimaryAdmin ? "ئەدمینی سەرەکی" : account.role.labelKu)
                                            .font(.caption2.bold())
                                            .padding(.horizontal, 8)
                                            .padding(.vertical, 2)
                                            .background(roleColor(account.role).opacity(0.16))
                                            .foregroundColor(roleColor(account.role))
                                            .clipShape(Capsule())

                                        Text(account.provider.uppercased())
                                            .font(.caption2)
                                            .foregroundColor(.secondary)
                                    }
                                }
                                Spacer()
                            }

                            if !isPrimaryAdmin {
                                Picker(
                                    "ڕۆڵ",
                                    selection: Binding(
                                        get: { account.role },
                                        set: { newRole in
                                            if newRole != account.role {
                                                store.setUserRole(account, newRole: newRole)
                                            }
                                        }
                                    )
                                ) {
                                    Text("مێمبەر").tag(StaffRole.member)
                                    Text("دەستکاریکەر").tag(StaffRole.helper)
                                    Text("ئەدمین").tag(StaffRole.admin)
                                }
                                .pickerStyle(.segmented)
                                .disabled(store.isMutating)
                            }
                        }
                        .padding(.vertical, 4)
                    }
                }
                .listStyle(.plain)
                .refreshable {
                    await store.refreshFromFirebase()
                }
            }
        }
        .sheet(isPresented: $showAssignEmailSheet) {
            AssignRoleByEmailSheet()
                .environmentObject(store)
        }
    }

    private func summaryChip(title: String, value: String, color: Color) -> some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
                .font(.caption)
                .foregroundColor(.secondary)
            Text(value)
                .font(.headline.bold())
                .foregroundColor(color)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(10)
        .background(Color(.secondarySystemGroupedBackground))
        .clipShape(RoundedRectangle(cornerRadius: 12))
    }

    private func roleColor(_ role: StaffRole) -> Color {
        switch role {
        case .admin: return HalabjaTheme.crimson
        case .helper: return HalabjaTheme.emerald
        case .member: return .secondary
        }
    }

    private func initials(for account: UserAccountRecord) -> String {
        let base = account.displayName.isEmpty ? account.email : account.displayName
        return String(base.prefix(1)).uppercased()
    }
}

private struct AssignRoleByEmailSheet: View {
    @EnvironmentObject private var store: TouristStore
    @Environment(\.dismiss) private var dismiss

    @State private var emailInput: String = ""
    @State private var selectedRole: StaffRole = .helper
    @State private var validationError: String? = nil

    var body: some View {
        NavigationStack {
            Form {
                if let validationError {
                    Text(validationError)
                        .font(.caption)
                        .foregroundColor(.red)
                }

                Section("زانیاری ئەکاونت") {
                    Text("ئیمەیڵی گووگڵ بنووسە و ڕۆڵەکەی دیاری بکە؛ ئەگەر هێشتا نەچووبێتە ژوورەوەش، لە یەکەم چوونەژوورەوەدا ڕۆڵەکەی چالاک دەبێت.")
                        .font(.caption)
                        .foregroundColor(.secondary)

                    TextField("جیمەیڵ (نموونە: name@gmail.com)", text: $emailInput)
                        .keyboardType(.emailAddress)
                        .autocorrectionDisabled()
                        .textInputAutocapitalization(.never)

                    Picker("ڕۆڵ", selection: $selectedRole) {
                        Text("دەستکاریکەر (هێڵپەر)").tag(StaffRole.helper)
                        Text("ئەدمین").tag(StaffRole.admin)
                    }
                    .pickerStyle(.segmented)
                }

                Section {
                    Button {
                        let clean = emailInput.trimmingCharacters(in: .whitespacesAndNewlines).lowercased()
                        guard clean.count >= 5 && clean.contains("@") && clean.contains(".") else {
                            validationError = "تکایە ناونیشانی جیمەیڵێکی دروست بنووسە"
                            return
                        }
                        validationError = nil
                        store.assignRoleByEmail(clean, role: selectedRole) {
                            dismiss()
                        }
                    } label: {
                        HStack {
                            Spacer()
                            Text(store.isMutating ? "پاشەکەوت دەکرێت..." : "پێدانی ڕۆڵ")
                                .font(.headline)
                                .foregroundColor(.white)
                            Spacer()
                        }
                        .padding(.vertical, 6)
                    }
                    .listRowBackground(HalabjaTheme.crimson)
                    .disabled(store.isMutating)
                }
            }
            .navigationTitle("پێدانی ڕۆڵ بە جیمەیڵ")
            .navigationBarTitleDisplayMode(.inline)
            .toolbar {
                ToolbarItem(placement: .cancellationAction) {
                    Button("داخستن") { dismiss() }
                }
            }
        }
    }
}
