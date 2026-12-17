import SwiftUI

/// In-app language switching (中文 / English / Bahasa Melayu) on top of the native
/// `Localizable.strings` files generated from shared/strings.json.
enum AppLanguage: String, CaseIterable, Identifiable {
    case zh = "zh-Hans", en = "en", ms = "ms"

    var id: String { rawValue }

    var label: String {
        switch self {
        case .zh: "中文"
        case .en: "English"
        case .ms: "Bahasa Melayu"
        }
    }

    var locale: Locale { Locale(identifier: rawValue) }

    static var systemDefault: AppLanguage {
        let preferred = Locale.preferredLanguages.first ?? "en"
        if preferred.hasPrefix("zh") { return .zh }
        if preferred.hasPrefix("ms") { return .ms }
        return .en
    }
}

@Observable
final class Localizer {
    static let shared = Localizer()

    var language: AppLanguage {
        didSet {
            UserDefaults.standard.set(language.rawValue, forKey: "golux.language")
            bundle = Self.bundle(for: language)
        }
    }

    private(set) var bundle: Bundle

    private init() {
        let saved = UserDefaults.standard.string(forKey: "golux.language").flatMap(AppLanguage.init(rawValue:))
        let lang = saved ?? .systemDefault
        language = lang
        bundle = Self.bundle(for: lang)
    }

    private static func bundle(for lang: AppLanguage) -> Bundle {
        Bundle.main.path(forResource: lang.rawValue, ofType: "lproj").flatMap(Bundle.init(path:)) ?? .main
    }

    func string(_ key: String, _ args: [CVarArg]) -> String {
        let format = bundle.localizedString(forKey: key, value: key, table: nil)
        return args.isEmpty ? format : String(format: format, locale: language.locale, arguments: args)
    }
}

/// Localized string for the current in-app language. `L("greeting", name)`.
func L(_ key: String, _ args: CVarArg...) -> String {
    Localizer.shared.string(key, args)
}
