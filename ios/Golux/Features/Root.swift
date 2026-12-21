import SwiftUI

// MARK: - Welcome / role selection

struct WelcomeView: View {
    let onContinue: (Role) -> Void
    @State private var selected: Role = .customer

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 0) {
                    Image("BrandMark")
                        .resizable()
                        .frame(width: 72, height: 72)
                        .padding(.top, 24)
                    HStack(spacing: 10) {
                        Text("Golux").font(.system(size: 40, weight: .bold)).tracking(-1)
                        Pill(text: L("demo_badge"), color: G.gold)
                    }
                    .padding(.top, 24)
                    Text(L("welcome_tagline")).foregroundStyle(G.secondaryLabel)
                    DemoNote(text: L("demo_notice")).padding(.top, 14)
                    Text(L("choose_role")).font(.footnote).foregroundStyle(G.secondaryLabel).padding(.top, 28)
                    VStack(spacing: 10) {
                        ForEach(Role.allCases) { role in
                            RoleOption(role: role, selected: role == selected) { selected = role }
                        }
                    }
                    .padding(.top, 10)
                }
                .padding(.horizontal, 24)
            }
            .safeAreaInset(edge: .bottom) {
                Button(L("continue_btn")) { onContinue(selected) }
                    .buttonStyle(.capsule)
                    .padding(.horizontal, 24)
                    .padding(.vertical, 12)
                    .background(G.background)
            }
            .goluxPage("Golux")
            .toolbar {
                ToolbarItem(placement: .topBarTrailing) { LanguageMenu() }
            }
        }
    }
}

private struct RoleOption: View {
    let role: Role
    let selected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 14) {
                Image(systemName: role.symbol)
                    .font(.system(size: 18, weight: .semibold))
                    .foregroundStyle(selected ? G.gold : G.label)
                    .frame(width: 44, height: 44)
                    .background(selected ? Color.white.opacity(0.12) : G.background, in: Circle())
                VStack(alignment: .leading, spacing: 2) {
                    Text(L(role.titleKey)).font(.system(size: 17, weight: .semibold))
                    Text(L(role.subtitleKey)).font(.footnote).opacity(selected ? 0.7 : 1)
                        .foregroundStyle(selected ? G.onPrimary : G.secondaryLabel)
                }
                Spacer()
                if selected { Image(systemName: "checkmark").foregroundStyle(G.gold).fontWeight(.semibold) }
            }
            .foregroundStyle(selected ? G.onPrimary : G.label)
            .padding(16)
            .background(selected ? G.primary : G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
        }
        .buttonStyle(.plain)
        .animation(.snappy, value: selected)
    }
}

/// Globe button with a native menu of the three supported languages.
struct LanguageMenu: View {
    @Environment(Localizer.self) private var localizer

    var body: some View {
        Menu {
            ForEach(AppLanguage.allCases) { lang in
                Button {
                    localizer.language = lang
                } label: {
                    if lang == localizer.language { Label(lang.label, systemImage: "checkmark") } else { Text(lang.label) }
                }
            }
        } label: {
            Image(systemName: "globe")
                .font(.system(size: 15, weight: .semibold))
                .foregroundStyle(G.label)
                .frame(width: 34, height: 34)
                .background(G.fill, in: Circle())
        }
    }
}

// MARK: - Five-tab shell per role

struct RoleShell: View {
    let role: Role
    let signOut: () -> Void
    @State private var tab = 0

    var body: some View {
        TabView(selection: $tab) {
            ForEach(Array(tabs.enumerated()), id: \.offset) { index, item in
                NavigationStack {
                    item.content
                        .navigationDestination(for: AppRoute.self) { $0.destination }
                }
                .tabItem { Label(L(item.titleKey), systemImage: item.symbol) }
                .tag(index)
            }
        }
        .environment(\.currentRole, role)
        .environment(\.signOut, SignOutAction(run: signOut))
    }

    private struct TabItem {
        let titleKey: String
        let symbol: String
        let content: AnyView
    }

    private var tabs: [TabItem] {
        let messages = TabItem(titleKey: "tab_messages", symbol: "bubble.left.and.bubble.right.fill", content: AnyView(MessagesView()))
        let me = TabItem(titleKey: "tab_me", symbol: "person.crop.circle.fill", content: AnyView(ProfileView()))
        switch role {
        case .driver: return [
            TabItem(titleKey: "tab_home", symbol: "house.fill", content: AnyView(DriverHomeView())), messages,
            TabItem(titleKey: "tab_orders", symbol: "list.bullet.rectangle.fill", content: AnyView(DriverOrdersView())),
            TabItem(titleKey: "tab_finance", symbol: "creditcard.fill", content: AnyView(DriverFinanceView())), me,
        ]
        case .company: return [
            TabItem(titleKey: "tab_home", symbol: "house.fill", content: AnyView(CompanyHomeView())), messages,
            TabItem(titleKey: "tab_orders", symbol: "list.bullet.rectangle.fill", content: AnyView(CompanyOrdersView())),
            TabItem(titleKey: "tab_location", symbol: "location.fill", content: AnyView(CompanyLocationView())), me,
        ]
        case .customer: return [
            TabItem(titleKey: "tab_home", symbol: "house.fill", content: AnyView(CustomerHomeView())), messages,
            TabItem(titleKey: "tab_attractions", symbol: "safari.fill", content: AnyView(AttractionsView())),
            TabItem(titleKey: "tab_trips", symbol: "suitcase.fill", content: AnyView(TripsView())), me,
        ]
        case .admin: return [
            TabItem(titleKey: "tab_home", symbol: "house.fill", content: AnyView(AdminHomeView())), messages,
            TabItem(titleKey: "tab_orders", symbol: "list.bullet.rectangle.fill", content: AnyView(AdminOrdersView())),
            TabItem(titleKey: "tab_users", symbol: "person.2.fill", content: AnyView(AdminUsersView())), me,
        ]
        }
    }
}

// MARK: - Navigation routes

enum AppRoute: Hashable {
    case order(String)
    case chat(Conversation)
    case attraction(String)
    case booking(ServiceType, attractionKey: String?)

    @ViewBuilder var destination: some View {
        switch self {
        case .order(let id): OrderDetailView(orderID: id)
        case .chat(let c): ChatView(conversation: c)
        case .attraction(let key): AttractionDetailView(key: key)
        case .booking(let type, let key): BookingView(initialType: type, attractionKey: key)
        }
    }
}

// MARK: - Environment

struct SignOutAction { var run: () -> Void = {} }

private struct CurrentRoleKey: EnvironmentKey { static let defaultValue: Role = .customer }
private struct SignOutKey: EnvironmentKey { static let defaultValue = SignOutAction() }

extension EnvironmentValues {
    var currentRole: Role {
        get { self[CurrentRoleKey.self] }
        set { self[CurrentRoleKey.self] = newValue }
    }
    var signOut: SignOutAction {
        get { self[SignOutKey.self] }
        set { self[SignOutKey.self] = newValue }
    }
}
