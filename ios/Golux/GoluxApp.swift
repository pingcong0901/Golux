import SwiftUI

@main
struct GoluxApp: App {
    @State private var store = GoluxStore.shared
    @State private var localizer = Localizer.shared
    /// Signed-in account: role + Golux ID. Demo data lives in memory, so after a relaunch an
    /// account registered in the previous run no longer exists and the app returns to login.
    @AppStorage("golux.role") private var roleRaw: String = ""
    @AppStorage("golux.account") private var accountID: String = ""

    init() {
        let defaults = UserDefaults.standard
        if let role = Role(rawValue: defaults.string(forKey: "golux.role") ?? "") {
            let id = defaults.string(forKey: "golux.account") ?? ""
            GoluxStore.shared.activate(role, id: id.isEmpty ? GoluxStore.shared.demoAccount(role).id : id)
        }
    }

    var body: some Scene {
        WindowGroup {
            Group {
                if let role = Role(rawValue: roleRaw) {
                    SignedInView(role: role, accountID: accountID.isEmpty ? store.demoAccount(role).id : accountID, signOut: signOut)
                } else {
                    AuthFlowView(signIn: signIn)
                }
            }
            .animation(.easeInOut, value: roleRaw)
            .environment(store)
            .environment(localizer)
            .environment(\.locale, localizer.language.locale)
            .id(localizer.language)          // rebuild every view when the language changes
            .preferredColorScheme(.light)    // 浅色 = 白色
            .tint(G.label)
        }
    }

    private func signIn(_ role: Role, _ id: String) {
        store.activate(role, id: id)
        accountID = id
        roleRaw = role.rawValue
    }

    private func signOut() {
        roleRaw = ""
        accountID = ""
    }
}
