import Foundation

enum Role: String, CaseIterable, Identifiable {
    case customer, driver, company, admin
    var id: String { rawValue }

    var titleKey: String { "role_\(rawValue)" }
    var subtitleKey: String { "role_\(rawValue)_desc" }

    var symbol: String {
        switch self {
        case .customer: "person.fill"
        case .driver: "steeringwheel"
        case .company: "building.2.fill"
        case .admin: "checkmark.shield.fill"
        }
    }
}

enum OrderStatus: String, CaseIterable {
    case pending, accepted, ongoing, completed, cancelled
    var titleKey: String { "status_\(rawValue)" }
    var isActive: Bool { self == .pending || self == .accepted || self == .ongoing }
}

enum ServiceType: String, CaseIterable, Identifiable {
    case airport, charter, attraction, intercity
    var id: String { rawValue }
    var titleKey: String { "type_\(rawValue)" }

    var symbol: String {
        switch self {
        case .airport: "airplane"
        case .charter: "car.fill"
        case .attraction: "mountain.2.fill"
        case .intercity: "point.topleft.down.to.point.bottomright.curvepath.fill"
        }
    }

    var basePrice: Double {
        switch self {
        case .airport: 148
        case .charter: 480
        case .attraction: 220
        case .intercity: 360
        }
    }
}

/// Vehicle classes offered when booking (mirrors Android VehicleClass).
/// Price = base fare × multiplier + RM 20 for each passenger beyond two.
enum VehicleClass: String, CaseIterable, Identifiable {
    case sedan, mpv, van
    var id: String { rawValue }
    var titleKey: String { "veh_\(rawValue)" }

    var seats: Int {
        switch self {
        case .sedan: 3
        case .mpv: 6
        case .van: 10
        }
    }

    var multiplier: Double {
        switch self {
        case .sedan: 1.0
        case .mpv: 1.3
        case .van: 1.6
        }
    }

    var symbol: String {
        switch self {
        case .sedan: "car.fill"
        case .mpv: "car.side.fill"
        case .van: "bus.fill"
        }
    }
}

/// Simulated payment methods (demo only, never charged).
enum PaymentMethod: String, CaseIterable, Identifiable {
    case card, wallet, cash
    var id: String { rawValue }
    var titleKey: String { "pay_\(rawValue)" }
}

enum Verification { case pending, verified, rejected }

struct Customer: Identifiable, Hashable { let id: String; var name: String; var phone: String }
struct Admin: Identifiable, Hashable { let id: String; var name: String }

struct Company: Identifiable, Hashable {
    let id: String
    var name: String
    var city: String
    var verification: Verification
}

struct Driver: Identifiable, Hashable {
    let id: String
    var name: String
    var phone: String
    var companyID: String
    var vehicle: String
    var plate: String
    var rating: Double
    var online: Bool
    var onTrip: Bool
    var lat: Double
    var lng: Double
    var verification: Verification
}

struct Order: Identifiable, Hashable {
    let id: String
    var customerID: String
    var companyID: String
    var driverID: String?
    var type: ServiceType
    var pickup: String
    var dropoff: String
    var time: Date
    var passengers: Int
    var price: Double
    var status: OrderStatus
    var vehicle: VehicleClass = .sedan
    var payment: PaymentMethod? = nil
}

struct Attraction: Identifiable, Hashable {
    let key: String
    var id: String { key }
    var nameKey: String { "att_\(key)" }
    var descriptionKey: String { "att_\(key)_desc" }
    let regionKey: String
    let priceFrom: Int
    let hours: Int
    let rating: Double
    /// Self-made illustration in Assets.xcassets (see design/art/README.md).
    var imageName: String { "att_\(key)" }
    /// Two-stop gradient shown behind the illustration.
    let colors: (UInt32, UInt32)

    static func == (a: Attraction, b: Attraction) -> Bool { a.key == b.key }
    func hash(into h: inout Hasher) { h.combine(key) }
}

enum TxType {
    case income, bonus, withdraw
    var titleKey: String {
        switch self {
        case .income: "tx_income"
        case .bonus: "tx_bonus"
        case .withdraw: "withdraw"
        }
    }
}

struct Transaction: Identifiable {
    let id: String
    let type: TxType
    let amount: Double
    let time: Date
    let orderID: String?
}

struct ChatMessage: Identifiable {
    let id = UUID()
    let fromMe: Bool
    let text: String
    let time: Date
    /// Demo auto-replies store a string key so they follow the current language.
    var textKey: String? = nil

    var displayText: String { textKey.map { L($0) } ?? text }
}

/// A conversation in the 讯息 tab. System notices have no person behind them.
struct Conversation: Identifiable, Hashable {
    let id: String
    let personName: String?
    let personID: String?
    let previewKey: String
    let previewArg: String?
    let time: Date
    let unread: Int

    var isSystem: Bool { personName == nil }
    var title: String { personName ?? L("msg_system") }
    var preview: String { previewArg.map { L(previewKey, $0) } ?? L(previewKey) }
}
