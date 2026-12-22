import SwiftUI

struct ProfileView: View {
    @Environment(GoluxStore.self) private var store
    @Environment(Localizer.self) private var localizer
    @Environment(\.currentRole) private var role
    @Environment(\.signOut) private var signOut
    @State private var confirmReset = false
    @State private var resetDone = false
    @State private var confirmDelete = false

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
                }
                .listRowBackground(G.fill)
            }

            Section {
                NavigationLink(value: AppRoute.editProfile) { Label(L("edit_profile"), systemImage: "pencil") }
                switch role {
                case .customer:
                    NavigationLink(value: AppRoute.savedPlaces) {
                        LabeledContent { Text("\(store.myPlaces.count)") } label: { Label(L("saved_places"), systemImage: "mappin.and.ellipse") }
                    }
                case .driver:
                    NavigationLink(value: AppRoute.reviews) {
                        LabeledContent { Text("★ " + String(format: "%.2f", store.meDriver.rating)) } label: { Label(L("my_reviews"), systemImage: "star.fill") }
                    }
                    NavigationLink(value: AppRoute.documents) { Label(L("documents"), systemImage: "doc.text.fill") }
                    NavigationLink(value: AppRoute.bankAccounts) {
                        LabeledContent { Text("\(store.myBankAccounts.count)") } label: { Label(L("bank_accounts"), systemImage: "building.columns.fill") }
                    }
                case .company:
                    NavigationLink(value: AppRoute.drivers) {
                        LabeledContent { Text("\(store.companyDrivers.count)") } label: { Label(L("driver_management"), systemImage: "person.3.fill") }
                    }
                    NavigationLink(value: AppRoute.revenue) { Label(L("revenue"), systemImage: "chart.bar.fill") }
                case .admin:
                    NavigationLink(value: AppRoute.announcement) { Label(L("announcement"), systemImage: "megaphone.fill") }
                }
            }
            .listRowBackground(G.fill)

            Section {
                // Native picker that pushes a selection list.
                Picker(selection: $localizer.language) {
                    ForEach(AppLanguage.allCases) { Text($0.label).tag($0) }
                } label: {
                    Label(L("language"), systemImage: "globe")
                }
                .pickerStyle(.navigationLink)
                NavigationLink { MeInfoView(page: .notifications) } label: { Label(L("me_notifications"), systemImage: "bell.fill") }
                NavigationLink { MeInfoView(page: .privacy) } label: { Label(L("me_privacy"), systemImage: "lock.fill") }
                NavigationLink { MeInfoView(page: .help) } label: { Label(L("me_help"), systemImage: "questionmark.circle.fill") }
                NavigationLink { MeInfoView(page: .about) } label: {
                    LabeledContent { Text(AppInfo.version) } label: { Label(L("me_about"), systemImage: "info.circle.fill") }
                }
            }
            .listRowBackground(G.fill)

            Section {
                Button { confirmReset = true } label: {
                    Label(L("reset_demo"), systemImage: "arrow.counterclockwise.circle.fill").foregroundStyle(G.label)
                }
            }
            .listRowBackground(G.fill)

            Section {
                Button(L("sign_out")) { signOut.run() }
                    .buttonStyle(.capsule(.destructive))
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
                if role != .admin {
                    Button(L("delete_account")) { confirmDelete = true }
                        .font(.footnote)
                        .foregroundStyle(G.secondaryLabel)
                        .frame(maxWidth: .infinity)
                        .listRowBackground(Color.clear)
                }
            }
        }
        .tint(G.label)
        .scrollContentBackground(.hidden)
        .background(G.background)
        .goluxPage(L("tab_me"))
        .alert(L("reset_demo"), isPresented: $confirmReset) {
            Button(L("reset"), role: .destructive) {
                store.resetDemo()
                resetDone = true
            }
            Button(L("cancel"), role: .cancel) {}
        } message: {
            Text(L("reset_demo_confirm"))
        }
        .alert(L("reset_demo_done"), isPresented: $resetDone) { Button(L("ok")) {} }
        .alert(L("delete_account"), isPresented: $confirmDelete) {
            Button(L("delete"), role: .destructive) {
                store.deleteAccount(role, id: identity.id)
                signOut.run()
            }
            Button(L("cancel"), role: .cancel) {}
        } message: {
            Text(L("delete_account_confirm"))
        }
    }
}

enum AppInfo {
    static var version: String { Bundle.main.object(forInfoDictionaryKey: "CFBundleShortVersionString") as? String ?? "1.0.0" }
    static var build: String { Bundle.main.object(forInfoDictionaryKey: "CFBundleVersion") as? String ?? "1" }
}

/// Demo content pages under 「我」 (mirrors Android MeInfoScreen).
struct MeInfoView: View {
    enum Page { case notifications, privacy, help, about }
    let page: Page

    @State private var orders = true
    @State private var messages = true
    @State private var promos = false

    private var title: String {
        switch page {
        case .notifications: L("me_notifications")
        case .privacy: L("me_privacy")
        case .help: L("me_help")
        case .about: L("me_about")
        }
    }

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                switch page {
                case .notifications:
                    VStack(spacing: 0) {
                        Toggle(L("notif_orders"), isOn: $orders).padding(.vertical, 10)
                        Divider()
                        Toggle(L("notif_messages"), isOn: $messages).padding(.vertical, 10)
                        Divider()
                        Toggle(L("notif_promos"), isOn: $promos).padding(.vertical, 10)
                    }
                    .tint(G.green)
                    .padding(.horizontal, 16)
                    .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
                    DemoNote(text: L("notif_note"))
                case .privacy:
                    InfoBlock(title: L("privacy_t1"), text: L("privacy_b1"))
                    InfoBlock(title: L("privacy_t2"), text: L("privacy_b2"))
                    InfoBlock(title: L("privacy_t3"), text: L("privacy_b3"))
                case .help:
                    InfoBlock(title: L("faq_q1"), text: L("faq_a1"))
                    InfoBlock(title: L("faq_q2"), text: L("faq_a2"))
                    InfoBlock(title: L("faq_q3"), text: L("faq_a3"))
                    InfoBlock(title: L("faq_q4"), text: L("faq_a4"))
                    InfoBlock(title: L("help_contact"), text: L("help_contact_desc"))
                case .about:
                    VStack(spacing: 8) {
                        Image("BrandMark").resizable().frame(width: 80, height: 80)
                        Text("Golux").font(.system(size: 28, weight: .bold))
                        Pill(text: L("demo_badge"), color: G.gold)
                    }
                    .frame(maxWidth: .infinity)
                    .padding(.top, 12)
                    KeyValueRow(key: L("version_label"), value: "\(AppInfo.version) (\(AppInfo.build))").card()
                    Text(L("about_desc")).font(.callout).lineSpacing(4)
                    DemoNote(text: L("demo_notice"))
                }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(title)
        .toolbar(.hidden, for: .tabBar)
    }
}

private struct InfoBlock: View {
    let title: String
    let text: String

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title).font(.body.weight(.semibold))
            Text(text).font(.callout).foregroundStyle(G.secondaryLabel).lineSpacing(3)
        }
        .card()
    }
}
