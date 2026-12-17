import Foundation
import Observation

/// In-memory, observable app state seeded with demo data (mirrors Android GoluxStore.kt).
/// Replace the mutating functions with API calls once the backend is ready.
@Observable
final class GoluxStore {
    static let shared = GoluxStore()

    private static let hour: TimeInterval = 3600
    private let now = Date()

    // MARK: Accounts
    let admin = Admin(id: GoluxID.generate(.admin), name: "Golux Admin")
    var companies: [Company]
    var customers: [Customer]
    var drivers: [Driver]
    var orders: [Order] = []
    var transactions: [Transaction] = []
    var driverOnline = true
    var chats: [String: [ChatMessage]] = [:]
    private var declined = Set<String>()
    private var txSeq = 1000

    var me: Customer { customers[0] }
    var meDriver: Driver { drivers[0] }
    var meCompany: Company { companies[0] }

    private init() {
        companies = [
            Company(id: GoluxID.generate(.company), name: "Golux Premium Fleet", city: "Kuala Lumpur", verification: .verified),
            Company(id: GoluxID.generate(.company), name: "Penang Elite Transport", city: "George Town", verification: .verified),
            Company(id: GoluxID.generate(.company), name: "Skyline Chauffeur", city: "Johor Bahru", verification: .pending),
        ]
        customers = [
            Customer(id: GoluxID.generate(.customer), name: "Sarah Wong", phone: "+60 12-388 1024"),
            Customer(id: GoluxID.generate(.customer), name: "Daniel Lee", phone: "+60 16-772 5310"),
            Customer(id: GoluxID.generate(.customer), name: "Nur Aisyah", phone: "+60 13-204 8876"),
            Customer(id: GoluxID.generate(.customer), name: "James Carter", phone: "+44 7700 900461"),
        ]
        let c = companies
        func d(_ name: String, _ vehicle: String, _ plate: String, _ rating: Double, _ online: Bool, _ onTrip: Bool,
               _ lat: Double, _ lng: Double, _ co: Int, _ v: Verification = .verified) -> Driver {
            Driver(id: GoluxID.generate(.driver), name: name, phone: "+60 1\(Int.random(in: 10_000_000...99_999_999))",
                   companyID: c[co].id, vehicle: vehicle, plate: plate, rating: rating, online: online, onTrip: onTrip,
                   lat: lat, lng: lng, verification: v)
        }
        drivers = [
            d("Ahmad Faiz", "Toyota Alphard", "VAA 8821", 4.96, true, false, 3.1579, 101.7116, 0),
            d("Lim Wei Jie", "Mercedes-Benz V-Class", "WD 3388 G", 4.92, true, true, 3.1390, 101.6869, 0),
            d("Rajesh Kumar", "BMW 5 Series", "VEX 520", 4.88, true, false, 3.1185, 101.6773, 0),
            d("Tan Mei Ling", "Toyota Vellfire", "PKL 6168", 4.97, false, false, 3.1478, 101.6953, 0),
            d("Hafiz Rahman", "Mercedes-Benz S-Class", "PJ 9", 4.99, true, true, 5.4141, 100.3288, 1),
            d("Chong Kai Xiang", "Hyundai Staria", "JQA 2207", 0, false, false, 1.4927, 103.7414, 2, .pending),
        ]
        seedOrders()
    }

    private func seedOrders() {
        func o(_ cu: Int, _ dr: Int?, _ t: ServiceType, _ from: String, _ to: String, _ inHours: Double,
               _ pax: Int, _ price: Double, _ s: OrderStatus, co: Int = 0) -> Order {
            Order(id: GoluxID.generate(.order), customerID: customers[cu].id, companyID: companies[co].id,
                  driverID: dr.map { drivers[$0].id }, type: t, pickup: from, dropoff: to,
                  time: now.addingTimeInterval(inHours * Self.hour), passengers: pax, price: price, status: s)
        }
        orders = [
            o(0, nil, .airport, "KLIA Terminal 1", "Four Seasons Hotel KL", 1.5, 2, 168, .pending),
            o(1, nil, .charter, "The Ritz-Carlton KL", "Genting Highlands", 3, 4, 520, .pending),
            o(2, 0, .attraction, "Bukit Bintang", "Batu Caves", 0.5, 3, 230, .accepted),
            o(3, 1, .airport, "Mandarin Oriental KL", "KLIA Terminal 1", -0.3, 1, 158, .ongoing),
            o(0, 0, .intercity, "Kuala Lumpur", "Melaka", -5, 2, 420, .completed),
            o(1, 0, .airport, "KLIA2", "Pavilion Residences", -50, 2, 148, .completed),
            o(2, 2, .charter, "Mid Valley", "Putrajaya", -75, 4, 380, .completed),
            o(3, nil, .airport, "Sunway Pyramid", "KLIA Terminal 1", -100, 1, 138, .cancelled),
            o(0, 4, .attraction, "Penang Airport", "George Town", 48, 2, 260, .accepted, co: 1),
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

    // MARK: Driver
    var driverOrders: [Order] { orders.filter { $0.driverID == meDriver.id } }
    var driverRequests: [Order] {
        orders.filter { $0.status == .pending && $0.driverID == nil && $0.companyID == meDriver.companyID && !declined.contains($0.id) }
    }

    func accept(_ id: String) { update(id) { $0.driverID = meDriver.id; $0.status = .accepted } }
    func decline(_ id: String) { declined.insert(id) }
    func startTrip(_ id: String) { update(id) { $0.status = .ongoing } }
    func cancel(_ id: String) { update(id) { $0.status = .cancelled } }

    func completeTrip(_ id: String) {
        update(id) { $0.status = .completed }
        if let o = order(id) {
            transactions.insert(Transaction(id: nextTx(), type: .income, amount: o.price * 0.8, time: Date(), orderID: o.id), at: 0)
        }
    }

    // MARK: Finance
    var balance: Double { 1_284.60 + transactions.prefix(transactions.count - 6).reduce(0) { $0 + $1.amount } }

    func withdraw(_ amount: Double) {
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

    @discardableResult
    func book(_ type: ServiceType, pickup: String, dropoff: String, inHours: Double, passengers: Int, price: Double) -> Order {
        let order = Order(id: GoluxID.generate(.order), customerID: me.id, companyID: meCompany.id, driverID: nil, type: type,
                          pickup: pickup, dropoff: dropoff, time: Date().addingTimeInterval(inHours * Self.hour),
                          passengers: passengers, price: price, status: .pending)
        orders.insert(order, at: 0)
        return order
    }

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

    func send(_ text: String, in conversationID: String) {
        chats[conversationID, default: []].append(ChatMessage(fromMe: true, text: text, time: Date()))
    }
}
