import SwiftUI

@main
struct GoluxApp: App {
    @State private var store = GoluxStore.shared
    @State private var localizer = Localizer.shared
    @AppStorage("golux.role") private var roleRaw: String = ""

    var body: some Scene {
        WindowGroup {
            Group {
                if let role = Role(rawValue: roleRaw) {
                    RoleShell(role: role, signOut: { roleRaw = "" })
                } else {
                    WelcomeView { roleRaw = $0.rawValue }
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
}
