import SwiftUI

/// 「我」→ 编辑资料 (mirrors Android EditProfileScreen).
struct EditProfileView: View {
    @Environment(GoluxStore.self) private var store
    @Environment(\.currentRole) private var role
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var email = ""
    @State private var loaded = false
    @State private var showError = false

    private var phone: String {
        switch role {
        case .customer: store.me.phone
        case .driver: store.meDriver.phone
        case .company: store.meCompany.phone
        case .admin: store.admin.phone
        }
    }

    var body: some View {
        ScrollView {
            VStack(spacing: 16) {
                Avatar(name: name.isEmpty ? "?" : name, size: 84, background: G.gold)
                FormField(label: L(role == .company ? "contact_person" : "full_name"), text: $name,
                          error: showError ? L("err_required") : nil)
                if role == .customer {
                    FormField(label: L("email"), text: $email, hint: L("not_set"), keyboard: .emailAddress)
                }
                VStack(spacing: 0) {
                    KeyValueRow(key: L("phone"), value: phone.isEmpty ? L("not_set") : phone)
                    KeyValueRow(key: L("my_id"), value: store.myID(role))
                    if role == .driver {
                        KeyValueRow(key: L("ic_number"), value: store.meDriver.icNo.isEmpty ? "—" : store.meDriver.icNo)
                        KeyValueRow(key: L("license_number"), value: store.meDriver.licenseNo.isEmpty ? "—" : store.meDriver.licenseNo)
                    }
                    if role == .company {
                        KeyValueRow(key: L("company_name"), value: store.meCompany.name)
                        KeyValueRow(key: L("ssm_number"), value: store.meCompany.ssmNo.isEmpty ? "—" : store.meCompany.ssmNo)
                        KeyValueRow(key: L("city"), value: store.meCompany.city)
                    }
                }
                .card()
            }
            .padding(G.pagePadding)
        }
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom) {
            Button(L("save")) {
                guard !name.trimmingCharacters(in: .whitespaces).isEmpty else { showError = true; return }
                store.updateProfile(role, id: store.myID(role), name: name, email: email)
                dismiss()
            }
            .buttonStyle(.capsule)
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
        }
        .goluxPage(L("edit_profile"))
        .toolbar(.hidden, for: .tabBar)
        .onAppear {
            guard !loaded else { return }
            loaded = true
            switch role {
            case .customer: name = store.me.name; email = store.me.email
            case .driver: name = store.meDriver.name
            case .company: name = store.meCompany.contact
            case .admin: name = store.admin.name
            }
        }
    }
}

/// 常用地址 (customer). Home / work replace the previous entry; "other" can be many.
struct SavedPlacesView: View {
    @Environment(GoluxStore.self) private var store
    @State private var adding = false

    var body: some View {
        List {
            if store.myPlaces.isEmpty { EmptyStateView().listRowBackground(Color.clear) }
            ForEach(store.myPlaces) { p in
                HStack(spacing: 12) {
                    Image(systemName: p.kind.symbol)
                        .frame(width: 40, height: 40)
                        .background(G.background, in: Circle())
                    VStack(alignment: .leading, spacing: 2) {
                        Text(p.displayName).font(.body.weight(.semibold))
                        Text(p.address).font(.footnote).foregroundStyle(G.secondaryLabel)
                    }
                }
                .listRowBackground(G.fill)
                .swipeActions {
                    Button(L("remove"), role: .destructive) { store.removePlace(p.id) }
                }
            }
            Section {
                Button { adding = true } label: { Label(L("add_place"), systemImage: "plus") }
                    .buttonStyle(.capsule(.secondary))
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
        }
        .scrollContentBackground(.hidden)
        .goluxPage(L("saved_places"))
        .toolbar(.hidden, for: .tabBar)
        .toolbar {
            ToolbarItem(placement: .topBarTrailing) { CircleIconButton(symbol: "plus", size: 34) { adding = true } }
        }
        .sheet(isPresented: $adding) { AddPlaceSheet() }
    }
}

private struct AddPlaceSheet: View {
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    @State private var kindIndex = 0
    @State private var label = ""
    @State private var address = ""
    @State private var showError = false

    var body: some View {
        NavigationStack {
            VStack(spacing: 14) {
                SegmentedPicker(options: PlaceKind.allCases.map { L($0.titleKey) }, selection: $kindIndex)
                if PlaceKind.allCases[kindIndex] == .other { FormField(label: L("ann_title"), text: $label) }
                FormField(label: L("address"), text: $address, error: showError ? L("err_required") : nil)
                Button(L("save")) {
                    guard !address.trimmingCharacters(in: .whitespaces).isEmpty else { showError = true; return }
                    store.addPlace(PlaceKind.allCases[kindIndex], label: label, address: address)
                    dismiss()
                }
                .buttonStyle(.capsule)
                Spacer()
            }
            .padding(G.pagePadding)
            .goluxPage(L("add_place"))
        }
        .presentationDetents([.medium])
    }
}
