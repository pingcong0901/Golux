import SwiftUI

// MARK: - Signed-in gate

/// Drivers and companies wait for platform approval; suspended accounts are locked out.
struct SignedInView: View {
    let role: Role
    let accountID: String
    let signOut: () -> Void
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let gate = store.gate(role, id: accountID)
        switch gate {
        case .ok: RoleShell(role: role, signOut: signOut)
        case .missing: Color.white.onAppear(perform: signOut)
        default: ReviewStatusView(role: role, id: accountID, gate: gate, signOut: signOut)
        }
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
    @Environment(GoluxStore.self) private var store
    @State private var tab = 0

    var body: some View {
        TabView(selection: $tab) {
            ForEach(Array(tabs.enumerated()), id: \.offset) { index, item in
                NavigationStack {
                    item.content
                        .navigationDestination(for: AppRoute.self) { $0.destination }
                }
                .tabItem { Label(L(item.titleKey), systemImage: item.symbol) }
                .badge(index == 1 ? store.unreadCount(role) : 0)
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
    case editProfile, savedPlaces, bankAccounts, reviews, documents, drivers, revenue, announcement
    case userDetail(String)

    @ViewBuilder var destination: some View {
        switch self {
        case .editProfile: EditProfileView()
        case .savedPlaces: SavedPlacesView()
        case .bankAccounts: BankAccountsView()
        case .reviews: DriverReviewsView()
        case .documents: DocumentsView()
        case .drivers: CompanyDriversView()
        case .revenue: CompanyRevenueView()
        case .announcement: AnnouncementView()
        case .userDetail(let id): UserDetailView(id: id)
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
