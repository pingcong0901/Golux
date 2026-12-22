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
    case pending, accepted, arrived, ongoing, completed, cancelled
    var titleKey: String { "status_\(rawValue)" }
    var isActive: Bool { self == .pending || self == .accepted || self == .arrived || self == .ongoing }
    /// Driver is assigned and the trip has not finished (customer can contact the driver).
    var hasDriverEnRoute: Bool { self == .accepted || self == .arrived || self == .ongoing }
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

struct Customer: Identifiable, Hashable {
    let id: String
    var name: String
    var phone: String
    var email: String = ""
    var suspended = false
}

struct Admin: Identifiable, Hashable { let id: String; var name: String; var phone: String }

struct Company: Identifiable, Hashable {
    let id: String
    var name: String
    var city: String
    var verification: Verification
    var phone = ""
    var contact = ""
    var ssmNo = ""
    var suspended = false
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
    var icNo = ""
    var licenseNo = ""
    var ratingCount = 0
    var suspended = false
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
    var cancelReason: CancelReason? = nil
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
    /// e.g. the bank account a withdrawal went to.
    var note: String? = nil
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
    var unread: Int
    /// Platform announcements carry free text: title in `customTitle`, body in `previewText`.
    var customTitle: String? = nil
    var previewText: String? = nil

    var isSystem: Bool { personName == nil }
    var title: String { personName ?? customTitle ?? L("msg_system") }
    var preview: String { previewText ?? previewArg.map { L(previewKey, $0) } ?? L(previewKey) }
}

enum CancelReason: String, CaseIterable, Identifiable {
    case plansChanged, waitedTooLong, wrongDetails, other
    var id: String { rawValue }
    var titleKey: String {
        switch self {
        case .plansChanged: "cancel_r1"
        case .waitedTooLong: "cancel_r2"
        case .wrongDetails: "cancel_r3"
        case .other: "cancel_r4"
        }
    }
}

enum ReviewTag: String, CaseIterable, Identifiable {
    case clean, punctual, polite, safe
    var id: String { rawValue }
    var titleKey: String { "tag_\(rawValue)" }
}

/// A customer's rating of a finished trip; visible to the driver (我的评价) and in the order.
struct Review: Identifiable {
    var id: String { orderID }
    let orderID: String
    let customerID: String
    let driverID: String
    let stars: Int
    let tags: [ReviewTag]
    let comment: String
    let time: Date
}

enum PlaceKind: String, CaseIterable, Identifiable {
    case home, work, other
    var id: String { rawValue }
    var titleKey: String { "place_\(rawValue)" }
    var symbol: String {
        switch self {
        case .home: "house.fill"
        case .work: "briefcase.fill"
        case .other: "mappin"
        }
    }
}

struct SavedPlace: Identifiable, Hashable {
    let id: String
    let ownerID: String
    let kind: PlaceKind
    let label: String
    let address: String
    var displayName: String { label.isEmpty ? L(kind.titleKey) : label }
}

struct BankAccount: Identifiable, Hashable {
    let id: String
    let ownerID: String
    let bank: String
    let last4: String
    var display: String { "\(bank) •••• \(last4)" }
}

enum DocType: String, CaseIterable {
    case license, psv, insurance, roadtax
    var titleKey: String { "doc_\(rawValue)" }
}

struct DriverDocument: Identifiable {
    var id: String { type.rawValue }
    let type: DocType
    let number: String
    let expiry: Date
    var updatePending = false
}

/// A settled payout to the company (demo history).
struct Settlement: Identifiable {
    var id: Int { week }
    let week: Int
    let amount: Double
    let time: Date
}

/// A system notice in the 讯息 tab, for a role and optionally one account of that role.
/// Event notices use string keys; platform announcements carry free text.
struct Notice: Identifiable {
    let id: String
    let role: Role
    let accountID: String?
    let textKey: String?
    let arg: String?
    let title: String?
    let body: String?
    let time: Date
}
