import SwiftUI

/// Golux palette (light only — background is pure white). Mirrors Android ui/theme/Theme.kt.
enum G {
    static let background = Color.white
    static let fill = Color(hex: 0xF5F5F7)
    static let fillStrong = Color(hex: 0xE9E9EE)
    static let separator = Color(hex: 0xE5E5EA)
    static let label = Color(hex: 0x111111)
    static let secondaryLabel = Color(hex: 0x8E8E93)
    static let tertiaryLabel = Color(hex: 0xC7C7CC)
    static let primary = Color(hex: 0x111111)
    static let onPrimary = Color.white
    static let gold = Color(hex: 0xB8935A)
    static let green = Color(hex: 0x34C759)
    static let orange = Color(hex: 0xFF9500)
    static let red = Color(hex: 0xFF3B30)
    static let blue = Color(hex: 0x007AFF)
    static let purple = Color(hex: 0xAF52DE)

    static let cardRadius: CGFloat = 22
    static let pagePadding: CGFloat = 20
}

extension Color {
    init(hex: UInt32, opacity: Double = 1) {
        self.init(.sRGB,
                  red: Double((hex >> 16) & 0xFF) / 255,
                  green: Double((hex >> 8) & 0xFF) / 255,
                  blue: Double(hex & 0xFF) / 255,
                  opacity: opacity)
    }
}

extension OrderStatus {
    var color: Color {
        switch self {
        case .pending: G.orange
        case .accepted: G.blue
        case .arrived: G.purple
        case .ongoing: G.gold
        case .completed: G.green
        case .cancelled: G.secondaryLabel
        }
    }
}

extension Attraction {
    var gradient: LinearGradient {
        LinearGradient(colors: [Color(hex: colors.0), Color(hex: colors.1)], startPoint: .topLeading, endPoint: .bottomTrailing)
    }
}

enum Format {
    static func money(_ amount: Double, signed: Bool = false) -> String {
        let f = NumberFormatter()
        f.locale = Locale(identifier: "en_US")
        f.numberStyle = .decimal
        f.minimumFractionDigits = 2
        f.maximumFractionDigits = 2
        let body = f.string(from: NSNumber(value: abs(amount))) ?? "0.00"
        let sign = !signed ? "" : (amount >= 0 ? "+" : "−")
        return "\(sign)RM \(body)"
    }

    static func dateTime(_ date: Date) -> String {
        date.formatted(Date.FormatStyle(date: .abbreviated, time: .shortened).locale(Localizer.shared.language.locale))
    }

    /// Booking time chips: "17:45" or "22/12 09:00".
    static func timeLabel(_ date: Date, withDate: Bool) -> String {
        let locale = Localizer.shared.language.locale
        let time = date.formatted(Date.FormatStyle(date: .omitted, time: .shortened).locale(locale))
        guard withDate else { return time }
        let c = Calendar.current.dateComponents([.day, .month], from: date)
        return "\(c.day ?? 0)/\(c.month ?? 0) \(time)"
    }

    static func date(_ date: Date) -> String {
        date.formatted(Date.FormatStyle(date: .abbreviated, time: .omitted).locale(Localizer.shared.language.locale))
    }

    /// Short weekday names for the last `days` days, today last.
    static func weekdays(_ days: Int) -> [String] {
        let style = Date.FormatStyle().weekday(.abbreviated).locale(Localizer.shared.language.locale)
        return (0..<days).reversed().map { Date().addingTimeInterval(-Double($0) * 86_400).formatted(style) }
    }

    static func short(_ date: Date) -> String {
        let style: Date.FormatStyle = abs(date.timeIntervalSinceNow) < 86_400
            ? Date.FormatStyle(date: .omitted, time: .shortened)
            : Date.FormatStyle(date: .numeric, time: .omitted)
        return date.formatted(style.locale(Localizer.shared.language.locale))
    }
}
