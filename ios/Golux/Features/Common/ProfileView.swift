import SwiftUI

struct ProfileView: View {
    @Environment(GoluxStore.self) private var store
    @Environment(Localizer.self) private var localizer
    @Environment(\.currentRole) private var role
    @Environment(\.signOut) private var signOut

    private var identity: (name: String, id: String, subtitle: String) {
        switch role {
        case .customer: (name: store.me.name, id: store.me.id, subtitle: store.me.phone)
        case .driver: (name: store.meDriver.name, id: store.meDriver.id, subtitle: store.meDriver.phone)
        case .company: (name: store.meCompany.name, id: store.meCompany.id, subtitle: store.meCompany.city)
        case .admin: (name: store.admin.name, id: store.admin.id, subtitle: "Golux HQ")
        }
    }

    var body: some View {
        @Bindable var localizer = localizer
        List {
            Section {
                VStack(alignment: .leading, spacing: 16) {
                    HStack(spacing: 14) {
                        Avatar(name: identity.name, size: 60, background: G.gold)
                        VStack(alignment: .leading, spacing: 2) {
                            Text(identity.name).font(.title3.weight(.semibold)).foregroundStyle(G.onPrimary)
                            Text("\(L(role.titleKey)) · \(identity.subtitle)").font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6))
                        }
                    }
                    HStack {
                        Text(L("my_id")).font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6))
                        Spacer()
                        IDChip(id: identity.id, light: true)
                    }
                }
                .padding(20)
                .listRowInsets(EdgeInsets())
                .listRowBackground(G.primary)
            }

            if role == .driver {
                Section {
                    LabeledContent { Text("\(store.meDriver.vehicle) · \(store.meDriver.plate)") } label: { Label(L("vehicle"), systemImage: "car.fill") }
                    LabeledContent { Text(store.company(store.meDriver.companyID)?.name ?? "—") } label: { Label(L("role_company"), systemImage: "building.2.fill") }
                    LabeledContent { Text(String(format: "%.2f", store.meDriver.rating)) } label: { Label(L("rating"), systemImage: "star.fill") }
                }
                .listRowBackground(G.fill)
            }

            Section {
                // Native picker that pushes a selection list.
                Picker(selection: $localizer.language) {
                    ForEach(AppLanguage.allCases) { Text($0.label).tag($0) }
                } label: {
                    Label(L("language"), systemImage: "globe")
                }
                .pickerStyle(.navigationLink)
                NavigationLink { EmptyView().goluxPage(L("me_notifications")) } label: { Label(L("me_notifications"), systemImage: "bell.fill") }
                NavigationLink { EmptyView().goluxPage(L("me_privacy")) } label: { Label(L("me_privacy"), systemImage: "lock.fill") }
                NavigationLink { EmptyView().goluxPage(L("me_help")) } label: { Label(L("me_help"), systemImage: "questionmark.circle.fill") }
                LabeledContent { Text("1.0.0") } label: { Label(L("me_about"), systemImage: "info.circle.fill") }
            }
            .listRowBackground(G.fill)

            Section {
                Button(L("switch_role")) { signOut.run() }
                    .buttonStyle(.capsule(.destructive))
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
        }
        .tint(G.label)
        .scrollContentBackground(.hidden)
        .background(G.background)
        .goluxPage(L("tab_me"))
    }
}
