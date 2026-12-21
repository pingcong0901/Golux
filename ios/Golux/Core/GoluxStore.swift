import Foundation
import Observation

/// In-memory, observable app state seeded with demo data (mirrors Android GoluxStore.kt).
///
/// Demo rules (GOLUX-DEMO-001):
/// - Everything is fictional and fixed: IDs come from `GoluxID.demo`, phone numbers are
///   obviously fake, so every launch shows the same content (times are relative to launch).
/// - All four roles read the same arrays, so an order booked as a customer shows up for the
///   company (未指派) and the driver (新订单) in the same process.
/// - `resetDemo()` restores the initial state.
///
/// Replace the mutating functions with API calls once the backend is ready.
@Observable
final class GoluxStore {
    static let shared = GoluxStore()

    private static let hour: TimeInterval = 3600
    private static let openingBalance = 1_284.60
    static let autoReplyDelay: TimeInterval = 1.2

    private var now = Date()

    // MARK: Accounts
    let admin = Admin(id: GoluxID.demo(.admin, 1), name: "Golux Admin")
    var companies: [Company] = []
    var customers: [Customer] = []
    var drivers: [Driver] = []
    var orders: [Order] = []
    var transactions: [Transaction] = []
    var chats: [String: [ChatMessage]] = [:]
    /// Bumped by `resetDemo()`; pending auto-replies from before the reset are dropped.
    private(set) var generation = 0
    private var declined = Set<String>()
    private var txSeq = 1000
    private var balanceOffset = 0.0

    var me: Customer { customers[0] }
    var meDriver: Driver { drivers[0] }
    var meCompany: Company { companies[0] }

    private init() { seed() }

    /// Restores the initial demo data (「我」→「重置演示数据」).
    func resetDemo() {
        generation += 1
        seed()
    }

    private func seed() {
        now = Date()
        declined = []
        chats = [:]
        txSeq = 1000
        companies = [
            Company(id: GoluxID.demo(.company, 1), name: "Golux Premium Fleet", city: "Kuala Lumpur", verification: .verified),
            Company(id: GoluxID.demo(.company, 2), name: "Pinang Pearl Limo", city: "George Town", verification: .verified),
            Company(id: GoluxID.demo(.company, 3), name: "Selatan Star Chauffeur", city: "Johor Bahru", verification: .pending),
        ]
        // Fictional people; phone numbers use the 000 block (not real subscribers).
        customers = [
            Customer(id: GoluxID.demo(.customer, 1), name: "Sarah Wong", phone: "+60 12-000 0101"),
            Customer(id: GoluxID.demo(.customer, 2), name: "Daniel Lee", phone: "+60 12-000 0102"),
            Customer(id: GoluxID.demo(.customer, 3), name: "Nur Aisyah", phone: "+60 12-000 0103"),
            Customer(id: GoluxID.demo(.customer, 4), name: "James Carter", phone: "+44 7700 900461"),
        ]
        let c = companies
        var seq = 0
        func d(_ name: String, _ vehicle: String, _ plate: String, _ rating: Double, _ online: Bool, _ onTrip: Bool,
               _ lat: Double, _ lng: Double, _ co: Int, _ v: Verification = .verified) -> Driver {
            seq += 1
            return Driver(id: GoluxID.demo(.driver, seq), name: name, phone: String(format: "+60 12-000 %04d", 200 + seq),
                          companyID: c[co].id, vehicle: vehicle, plate: plate, rating: rating, online: online, onTrip: onTrip,
                          lat: lat, lng: lng, verification: v)
        }
        drivers = [
            d("Ahmad Faiz", "Toyota Alphard", "VAA 8821", 4.96, true, false, 3.1579, 101.7116, 0),
            d("Lim Wei Jie", "Mercedes-Benz V-Class", "WD 3388 G", 4.92, true, true, 3.1390, 101.6869, 0),
            d("Rajesh Kumar", "BMW 7 Series", "VEX 520", 4.88, true, false, 3.1185, 101.6773, 0),
            d("Tan Mei Ling", "Toyota Vellfire", "PKL 6168", 4.97, false, false, 3.1478, 101.6953, 0),
            d("Hafiz Rahman", "Mercedes-Benz S-Class", "PJ 9", 4.99, true, true, 5.4141, 100.3288, 1),
            d("Chong Kai Xiang", "Hyundai Staria", "JQA 2207", 0, false, false, 1.4927, 103.7414, 2, .pending),
        ]
        seedOrders()
    }

    private func seedOrders() {
        var seq = 0
        func o(_ cu: Int, _ dr: Int?, _ t: ServiceType, _ from: String, _ to: String, _ inHours: Double,
               _ pax: Int, _ price: Double, _ s: OrderStatus, _ v: VehicleClass = .sedan, co: Int = 0) -> Order {
            seq += 1
            return Order(id: GoluxID.demo(.order, seq), customerID: customers[cu].id, companyID: companies[co].id,
                         driverID: dr.map { drivers[$0].id }, type: t, pickup: from, dropoff: to,
                         time: now.addingTimeInterval(inHours * Self.hour), passengers: pax, price: price, status: s,
                         vehicle: v, payment: .card)
        }
        orders = [
            o(0, nil, .airport, "KLIA Terminal 1", "Four Seasons Hotel Kuala Lumpur", 1.5, 2, 168, .pending),
            o(1, nil, .charter, "The Ritz-Carlton, Kuala Lumpur", "Genting Highlands", 3, 4, 624, .pending, .mpv),
            o(2, 0, .attraction, "Pavilion Kuala Lumpur", "Batu Caves", 0.5, 3, 230, .accepted, .mpv),
            o(3, 1, .airport, "Mandarin Oriental, Kuala Lumpur", "KLIA Terminal 1", -0.3, 1, 158, .ongoing),
            o(0, 0, .intercity, "Kuala Lumpur", "Melaka", -5, 2, 420, .completed),
            o(1, 0, .airport, "KLIA2", "Pavilion Residences", -50, 2, 148, .completed),
            o(2, 2, .charter, "Mid Valley Megamall", "Putrajaya", -75, 4, 380, .completed, .mpv),
            o(3, nil, .airport, "Sunway Resort", "KLIA Terminal 1", -100, 1, 138, .cancelled),
            o(0, 4, .attraction, "Penang International Airport", "George Town", 48, 2, 260, .accepted, co: 1),
            o(1, 4, .attraction, "Gurney Drive", "Penang Hill", -30, 2, 210, .completed, co: 1),
        ]
        transactions = [
            Transaction(id: nextTx(), type: .income, amount: 336, time: now.addingTimeInterval(-4 * Self.hour), orderID: orders[4].id),
            Transaction(id: nextTx(), type: .bonus, amount: 50, time: now.addingTimeInterval(-30 * Self.hour), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 118.4, time: now.addingTimeInterval(-50 * Self.hour), orderID: orders[5].id),
            Transaction(id: nextTx(), type: .withdraw, amount: -800, time: now.addingTimeInterval(-72 * Self.hour), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 204, time: now.addingTimeInterval(-96 * Self.hour), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 176, time: now.addingTimeInterval(-120 * Self.hour), orderID: nil),
        ]
        balanceOffset = Self.openingBalance - transactions.reduce(0) { $0 + $1.amount }
    }

    private func nextTx() -> String { txSeq += 1; return "TX\(txSeq)" }

    // MARK: Lookup
    func order(_ id: String) -> Order? { orders.first { $0.id == id } }
    func customer(_ id: String) -> Customer? { customers.first { $0.id == id } }
    func driver(_ id: String?) -> Driver? { drivers.first { $0.id == id } }
    func company(_ id: String) -> Company? { companies.first { $0.id == id } }

    private func update(_ id: String, _ change: (inout Order) -> Void) {
        guard let i = orders.firstIndex(where: { $0.id == id }) else { return }
        change(&orders[i])
    }

    private func updateDriver(_ id: String?, _ change: (inout Driver) -> Void) {
        guard let i = drivers.firstIndex(where: { $0.id == id }) else { return }
        change(&drivers[i])
    }

    // MARK: Driver
    /// The signed-in driver's online switch; also drives the company map / assign list.
    var driverOnline: Bool {
        get { meDriver.online }
        set { updateDriver(meDriver.id) { $0.online = newValue } }
    }

    var driverOrders: [Order] { orders.filter { $0.driverID == meDriver.id } }
    var driverRequests: [Order] {
        orders.filter { $0.status == .pending && $0.driverID == nil && $0.companyID == meDriver.companyID && !declined.contains($0.id) }
    }

    func accept(_ id: String) { update(id) { $0.driverID = meDriver.id; $0.status = .accepted } }
    func decline(_ id: String) { declined.insert(id) }

    func startTrip(_ id: String) {
        update(id) { $0.status = .ongoing }
        updateDriver(order(id)?.driverID) { $0.onTrip = true }
    }

    func cancel(_ id: String) {
        guard let o = order(id) else { return }
        update(id) { $0.status = .cancelled }
        if o.status == .ongoing { updateDriver(o.driverID) { $0.onTrip = false } }
    }

    func completeTrip(_ id: String) {
        guard let o = order(id), o.status != .completed else { return }
        update(id) { $0.status = .completed }
        updateDriver(o.driverID) { $0.onTrip = false }
        if o.driverID == meDriver.id {
            transactions.insert(Transaction(id: nextTx(), type: .income, amount: Self.driverShare(o.price), time: Date(), orderID: o.id), at: 0)
        }
    }

    /// Driver keeps 80% of the fare (demo rule).
    static func driverShare(_ price: Double) -> Double { (price * 0.8 * 100).rounded() / 100 }

    // MARK: Finance
    var balance: Double { ((balanceOffset + transactions.reduce(0) { $0 + $1.amount }) * 100).rounded() / 100 }

    func withdraw(_ amount: Double) {
        guard amount > 0 else { return }
        transactions.insert(Transaction(id: nextTx(), type: .withdraw, amount: -amount, time: Date(), orderID: nil), at: 0)
    }

    // MARK: Company
    var companyOrders: [Order] { orders.filter { $0.companyID == meCompany.id } }
    var companyDrivers: [Driver] { drivers.filter { $0.companyID == meCompany.id } }

    func assign(_ orderID: String, to driverID: String) {
        update(orderID) { $0.driverID = driverID; $0.status = .accepted }
    }

    // MARK: Customer
    var customerOrders: [Order] { orders.filter { $0.customerID == me.id } }

    struct Fare {
        let base: Double
        let vehicle: Double
        let passengers: Double
        var total: Double { base + vehicle + passengers }
    }

    /// Base × vehicle multiplier + RM 20 for each passenger beyond two (same as Android).
    func fare(_ type: ServiceType, attraction: Attraction?, vehicle: VehicleClass, passengers: Int) -> Fare {
        let base = attraction.map { Double($0.priceFrom) } ?? type.basePrice
        return Fare(base: base, vehicle: (base * (vehicle.multiplier - 1)).rounded(),
                    passengers: Double(max(0, passengers - 2)) * 20)
    }

    @discardableResult
    func book(_ type: ServiceType, pickup: String, dropoff: String, time: Date, passengers: Int, price: Double,
              vehicle: VehicleClass, payment: PaymentMethod) -> Order {
        let order = Order(id: GoluxID.generate(.order), customerID: me.id, companyID: meCompany.id, driverID: nil, type: type,
                          pickup: pickup.trimmingCharacters(in: .whitespaces), dropoff: dropoff.trimmingCharacters(in: .whitespaces),
                          time: time, passengers: passengers, price: price, status: .pending, vehicle: vehicle, payment: payment)
        orders.insert(order, at: 0)
        return order
    }

    /// Quick-pick places on the booking page (proper nouns, not translated).
    let popularPlaces = [
        "KLIA Terminal 1", "KLIA2", "Four Seasons Hotel Kuala Lumpur", "The Ritz-Carlton, Kuala Lumpur",
        "Mandarin Oriental, Kuala Lumpur", "Genting Highlands", "George Town, Penang", "Melaka",
    ]

    let attractions: [Attraction] = [
        Attraction(key: "petronas", regionKey: "region_kl", priceFrom: 120, hours: 3, rating: 4.8, colors: (0x1C2B4A, 0x5B7DB1)),
        Attraction(key: "batu", regionKey: "region_selangor", priceFrom: 90, hours: 3, rating: 4.7, colors: (0x2E7D5B, 0xE0B84F)),
        Attraction(key: "genting", regionKey: "region_pahang", priceFrom: 260, hours: 8, rating: 4.6, colors: (0x3A4E7A, 0xB5C7E3)),
        Attraction(key: "georgetown", regionKey: "region_penang", priceFrom: 150, hours: 5, rating: 4.8, colors: (0xB5523B, 0xF0C27B)),
        Attraction(key: "skybridge", regionKey: "region_kedah", priceFrom: 180, hours: 4, rating: 4.9, colors: (0x0F5C6E, 0x7FD1C7)),
        Attraction(key: "melaka", regionKey: "region_melaka", priceFrom: 320, hours: 9, rating: 4.7, colors: (0x8E2B2B, 0xE58B6B)),
        Attraction(key: "cameron", regionKey: "region_pahang", priceFrom: 360, hours: 10, rating: 4.7, colors: (0x2F5D34, 0xA9D18E)),
    ]

    // MARK: Admin
    func setVerification(_ id: String, _ v: Verification) {
        if let i = drivers.firstIndex(where: { $0.id == id }) { drivers[i].verification = v }
        if let i = companies.firstIndex(where: { $0.id == id }) { companies[i].verification = v }
    }

    var pendingReviews: Int {
        drivers.filter { $0.verification == .pending }.count + companies.filter { $0.verification == .pending }.count
    }

    // MARK: Messages
    func conversations(for role: Role) -> [Conversation] {
        func sys(_ id: String, _ key: String, _ arg: String? = nil, _ ago: Double, _ unread: Int = 0) -> Conversation {
            Conversation(id: id, personName: nil, personID: nil, previewKey: key, previewArg: arg,
                         time: now.addingTimeInterval(-ago * Self.hour), unread: unread)
        }
        func person(_ id: String, _ name: String, _ pid: String, _ key: String, _ arg: String? = nil, _ ago: Double) -> Conversation {
            Conversation(id: id, personName: name, personID: pid, previewKey: key, previewArg: arg,
                         time: now.addingTimeInterval(-ago * Self.hour), unread: 0)
        }
        switch role {
        case .customer: return [
            person("c1", drivers[0].name, drivers[0].id, "msg_driver_arriving", nil, 0.1),
            sys("c2", "msg_promo", nil, 5, 1),
            sys("c3", "msg_order_update", orders[4].id, 26),
            sys("c4", "msg_welcome", nil, 300),
        ]
        case .driver: return [
            sys("d1", "msg_new_order", nil, 0.2, 2),
            person("d2", customers[2].name, customers[2].id, "msg_on_my_way", nil, 0.6),
            sys("d3", "msg_payout", nil, 72),
            sys("d4", "msg_welcome", nil, 400),
        ]
        case .company: return [
            sys("m1", "msg_new_order", nil, 0.2, 1),
            person("m2", drivers[1].name, drivers[1].id, "msg_on_my_way", nil, 0.4),
            sys("m3", "msg_order_update", orders[3].id, 1),
            sys("m4", "msg_welcome", nil, 500),
        ]
        case .admin: return [
            sys("a1", "msg_review", nil, 0.5, pendingReviews),
            person("a2", companies[0].name, companies[0].id, "msg_order_update", orders[3].id, 2),
            sys("a3", "msg_welcome", nil, 600),
        ]
        }
    }

    private static let personReplies = ["reply_1", "reply_2", "reply_3"]

    /// Sends `text` and, after a short delay, adds a demo reply from the other side.
    func send(_ text: String, in conversationID: String, isSystem: Bool = false) {
        chats[conversationID, default: []].append(ChatMessage(fromMe: true, text: text, time: Date()))
        let sent = chats[conversationID]?.filter(\.fromMe).count ?? 1
        let key = isSystem ? "reply_system" : Self.personReplies[(sent - 1) % Self.personReplies.count]
        let gen = generation
        DispatchQueue.main.asyncAfter(deadline: .now() + Self.autoReplyDelay) { [weak self] in
            guard let self, gen == self.generation else { return }
            self.chats[conversationID, default: []].append(ChatMessage(fromMe: false, text: "", time: Date(), textKey: key))
        }
    }
}
