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
/// GOLUX-FE-001 adds accounts (login / register / review / delete), notices, reviews, saved
/// places, bank accounts, documents, driver management and announcements.
///
/// Replace the mutating functions with API calls once the backend is ready.
@Observable
final class GoluxStore {
    static let shared = GoluxStore()

    private static let hour: TimeInterval = 3600
    private static let day: TimeInterval = 86_400
    private static let openingBalance = 1_284.60
    static let autoReplyDelay: TimeInterval = 1.2
    /// Demo verification code accepted by the login screen (no SMS is sent).
    static let demoOTP = "123456"
    /// Platform fee 10%, driver 80%, company keeps 10% (demo rule).
    static let platformFee = 0.10
    static let companyShare = 0.10

    private var now = Date()

    // MARK: Accounts
    private(set) var admin = Admin(id: GoluxID.demo(.admin, 1), name: "Golux Admin", phone: "+60 12-000 0001")
    var companies: [Company] = []
    var customers: [Customer] = []
    var drivers: [Driver] = []
    var orders: [Order] = []
    var transactions: [Transaction] = []
    var chats: [String: [ChatMessage]] = [:]
    var reviews: [Review] = []
    var places: [SavedPlace] = []
    var bankAccounts: [BankAccount] = []
    var documents: [String: [DriverDocument]] = [:]
    var settlements: [Settlement] = []
    var notices: [Notice] = []
    private var readConversations = Set<String>()
    /// Bumped by `resetDemo()`; pending auto-replies from before the reset are dropped.
    private(set) var generation = 0
    private var declined = Set<String>()
    private var txSeq = 1000
    private var localSeq = 0
    private var balanceOffset = 0.0

    // The signed-in account for each role. Defaults to the first demo account.
    private var meCustomerID = ""
    private var meDriverID = ""
    private var meCompanyID = ""

    var me: Customer {
        customers.first { $0.id == meCustomerID } ?? customers.first ?? Customer(id: "", name: "—", phone: "")
    }
    var meDriver: Driver { drivers.first { $0.id == meDriverID } ?? drivers[0] }
    var meCompany: Company { companies.first { $0.id == meCompanyID } ?? companies[0] }

    private init() { seed() }

    /// Restores the initial demo data (「我」→「重置演示数据」).
    func resetDemo() {
        generation += 1
        seed()
    }

    private func seed() {
        now = Date()
        admin = Admin(id: GoluxID.demo(.admin, 1), name: "Golux Admin", phone: "+60 12-000 0001")
        declined = []
        chats = [:]
        reviews = []; places = []; bankAccounts = []; documents = [:]; settlements = []; notices = []; readConversations = []
        txSeq = 1000
        localSeq = 0
        companies = [
            Company(id: GoluxID.demo(.company, 1), name: "Golux Premium Fleet", city: "Kuala Lumpur", verification: .verified,
                    phone: "+60 12-000 0301", contact: "Aaron Tan", ssmNo: "202501000001"),
            Company(id: GoluxID.demo(.company, 2), name: "Pinang Pearl Limo", city: "George Town", verification: .verified,
                    phone: "+60 12-000 0302", contact: "Mei Chen", ssmNo: "202501000002"),
            Company(id: GoluxID.demo(.company, 3), name: "Selatan Star Chauffeur", city: "Johor Bahru", verification: .pending,
                    phone: "+60 12-000 0303", contact: "Farid Ismail", ssmNo: "202501000003"),
        ]
        // Fictional people; phone numbers use the 000 block (not real subscribers).
        customers = [
            Customer(id: GoluxID.demo(.customer, 1), name: "Sarah Wong", phone: "+60 12-000 0101", email: "sarah@example.com"),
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
                          lat: lat, lng: lng, verification: v,
                          icNo: String(format: "900101-14-%04d", seq), licenseNo: String(format: "D%07d", seq),
                          ratingCount: rating > 0 ? 80 + seq * 17 : 0)
        }
        drivers = [
            d("Ahmad Faiz", "Toyota Alphard", "VAA 8821", 4.96, true, false, 3.1579, 101.7116, 0),
            d("Lim Wei Jie", "Mercedes-Benz V-Class", "WD 3388 G", 4.92, true, true, 3.1390, 101.6869, 0),
            d("Rajesh Kumar", "BMW 7 Series", "VEX 520", 4.88, true, false, 3.1185, 101.6773, 0),
            d("Tan Mei Ling", "Toyota Vellfire", "PKL 6168", 4.97, false, false, 3.1478, 101.6953, 0),
            d("Hafiz Rahman", "Mercedes-Benz S-Class", "PJ 9", 4.99, true, true, 5.4141, 100.3288, 1),
            d("Chong Kai Xiang", "Hyundai Staria", "JQA 2207", 0, false, false, 1.4927, 103.7414, 2, .pending),
        ]
        meCustomerID = customers[0].id; meDriverID = drivers[0].id; meCompanyID = companies[0].id
        seedOrders()
        seedExtras()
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
        orders[7].cancelReason = .plansChanged
        func ago(_ h: Double) -> Date { now.addingTimeInterval(-h * Self.hour) }
        transactions = [
            Transaction(id: nextTx(), type: .income, amount: 336, time: ago(4), orderID: orders[4].id),
            Transaction(id: nextTx(), type: .bonus, amount: 50, time: ago(30), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 118.4, time: ago(50), orderID: orders[5].id),
            Transaction(id: nextTx(), type: .withdraw, amount: -800, time: ago(72), orderID: nil, note: "Maybank •••• 4321"),
            Transaction(id: nextTx(), type: .income, amount: 228, time: ago(76), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 204, time: ago(96), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 176, time: ago(120), orderID: nil),
            Transaction(id: nextTx(), type: .income, amount: 152, time: ago(146), orderID: nil),
        ]
        balanceOffset = Self.openingBalance - transactions.reduce(0) { $0 + $1.amount }
    }

    private func seedExtras() {
        func ago(_ h: Double) -> Date { now.addingTimeInterval(-h * Self.hour) }
        // Past reviews of the demo driver (two belong to the seeded completed orders).
        reviews = [
            Review(orderID: orders[4].id, customerID: customers[0].id, driverID: drivers[0].id, stars: 5,
                   tags: [.punctual, .safe], comment: "Very smooth ride to Melaka.", time: ago(4)),
            Review(orderID: orders[5].id, customerID: customers[1].id, driverID: drivers[0].id, stars: 5,
                   tags: [.clean, .polite], comment: "", time: ago(49)),
            Review(orderID: GoluxID.demo(.order, 51), customerID: customers[2].id, driverID: drivers[0].id, stars: 4,
                   tags: [.polite], comment: "Friendly driver.", time: ago(6 * 24)),
        ]
        places = [
            SavedPlace(id: localID("PL"), ownerID: customers[0].id, kind: .home, label: "", address: "Pavilion Residences, Bukit Bintang"),
            SavedPlace(id: localID("PL"), ownerID: customers[0].id, kind: .work, label: "", address: "Menara 3 Petronas, KLCC"),
        ]
        bankAccounts = [BankAccount(id: localID("BA"), ownerID: drivers[0].id, bank: "Maybank", last4: "4321")]
        for d in drivers where d.verification == .verified { documents[d.id] = defaultDocuments(d) }
        let amounts = [1_842.0, 2_310.5, 1_976.0, 2_104.0]
        settlements = (1...4).map { w in
            Settlement(week: 52 - w, amount: amounts[w - 1], time: now.addingTimeInterval(-Double(w) * 7 * Self.day))
        }
    }

    private func defaultDocuments(_ d: Driver) -> [DriverDocument] {
        let plate = String(d.plate.filter { $0.isLetter || $0.isNumber })
        let year = 365 * Self.day
        return [
            DriverDocument(type: .license, number: d.licenseNo, expiry: now.addingTimeInterval(3 * year)),
            DriverDocument(type: .psv, number: "PSV-\(plate)", expiry: now.addingTimeInterval(year)),
            DriverDocument(type: .insurance, number: "INS-\(d.id.suffix(5))", expiry: now.addingTimeInterval(200 * Self.day)),
            DriverDocument(type: .roadtax, number: "RT-\(plate)", expiry: now.addingTimeInterval(21 * Self.day)),
        ]
    }

    private func nextTx() -> String { txSeq += 1; return "TX\(txSeq)" }
    private func localID(_ prefix: String) -> String { localSeq += 1; return "\(prefix)\(localSeq)" }

    // MARK: Lookup
    func order(_ id: String) -> Order? { orders.first { $0.id == id } }
    func customer(_ id: String) -> Customer? { customers.first { $0.id == id } }
    func driver(_ id: String?) -> Driver? { drivers.first { $0.id == id } }
    func company(_ id: String) -> Company? { companies.first { $0.id == id } }
    func nameOf(_ id: String) -> String? { customer(id)?.name ?? driver(id)?.name ?? company(id)?.name }

    private func update(_ id: String, _ change: (inout Order) -> Void) {
        guard let i = orders.firstIndex(where: { $0.id == id }) else { return }
        change(&orders[i])
    }

    private func updateDriver(_ id: String?, _ change: (inout Driver) -> Void) {
        guard let i = drivers.firstIndex(where: { $0.id == id }) else { return }
        change(&drivers[i])
    }

    private func updateCompany(_ id: String?, _ change: (inout Company) -> Void) {
        guard let i = companies.firstIndex(where: { $0.id == id }) else { return }
        change(&companies[i])
    }

    private func updateCustomer(_ id: String?, _ change: (inout Customer) -> Void) {
        guard let i = customers.firstIndex(where: { $0.id == id }) else { return }
        change(&customers[i])
    }

    // MARK: Login / registration

    /// Digits only, without the +60 / leading 0, so "+60 12-000 0101" == "0120000101" == "120000101".
    static func normalizePhone(_ raw: String) -> String {
        var digits = String(raw.filter(\.isNumber))
        if digits.hasPrefix("60") && digits.count >= 11 { digits.removeFirst(2) }
        while digits.hasPrefix("0") { digits.removeFirst() }
        return digits
    }

    static func isValidPhone(_ raw: String) -> Bool { (8...11).contains(normalizePhone(raw).count) }

    /// Shows a typed number as "+60 12-345 6789".
    static func displayPhone(_ raw: String) -> String {
        let n = Array(normalizePhone(raw))
        guard n.count >= 9 else { return "+60 \(String(n))" }
        return "+60 \(String(n[0..<2]))-\(String(n[2..<(n.count - 4)])) \(String(n[(n.count - 4)...]))"
    }

    struct Account: Equatable { let role: Role; let id: String }

    func findAccount(phone: String) -> Account? {
        let p = Self.normalizePhone(phone)
        guard !p.isEmpty else { return nil }
        if Self.normalizePhone(admin.phone) == p { return Account(role: .admin, id: admin.id) }
        if let c = customers.first(where: { Self.normalizePhone($0.phone) == p }) { return Account(role: .customer, id: c.id) }
        if let d = drivers.first(where: { Self.normalizePhone($0.phone) == p }) { return Account(role: .driver, id: d.id) }
        if let c = companies.first(where: { Self.normalizePhone($0.phone) == p }) { return Account(role: .company, id: c.id) }
        return nil
    }

    /// The demo account used by the one-tap buttons on the login screen.
    func demoAccount(_ role: Role) -> Account {
        switch role {
        case .customer: Account(role: role, id: customers.first?.id ?? "")
        case .driver: Account(role: role, id: drivers[0].id)
        case .company: Account(role: role, id: companies[0].id)
        case .admin: Account(role: role, id: admin.id)
        }
    }

    /// Makes `id` the current account of `role` (called by Session on sign-in).
    func activate(_ role: Role, id: String) {
        switch role {
        case .customer: meCustomerID = id
        case .driver: meDriverID = id
        case .company: meCompanyID = id
        case .admin: break
        }
    }

    /// What the signed-in account may do: drivers and companies wait for platform approval.
    enum Gate { case ok, pending, rejected, suspended, missing }

    func gate(_ role: Role, id: String) -> Gate {
        switch role {
        case .admin: return id == admin.id ? .ok : .missing
        case .customer: return customer(id).map { $0.suspended ? Gate.suspended : Gate.ok } ?? .missing
        case .driver: return driver(id).map { Self.gateOf($0.verification, $0.suspended) } ?? .missing
        case .company: return company(id).map { Self.gateOf($0.verification, $0.suspended) } ?? .missing
        }
    }

    private static func gateOf(_ v: Verification, _ suspended: Bool) -> Gate {
        if suspended { return .suspended }
        switch v {
        case .pending: return .pending
        case .rejected: return .rejected
        case .verified: return .ok
        }
    }

    private static func trim(_ s: String) -> String { s.trimmingCharacters(in: .whitespacesAndNewlines) }

    @discardableResult
    func registerCustomer(phone: String, name: String, email: String) -> Customer {
        let c = Customer(id: GoluxID.generate(.customer), name: Self.trim(name), phone: Self.displayPhone(phone), email: Self.trim(email))
        customers.append(c)
        notify(.customer, c.id, "msg_welcome")
        return c
    }

    @discardableResult
    func registerDriver(phone: String, name: String, ic: String, license: String, vehicle: String, plate: String, companyID: String) -> Driver {
        let co = company(companyID) ?? companies[0]
        let d = Driver(id: GoluxID.generate(.driver), name: Self.trim(name), phone: Self.displayPhone(phone), companyID: co.id,
                       vehicle: Self.trim(vehicle), plate: Self.trim(plate).uppercased(), rating: 0, online: false, onTrip: false,
                       lat: 3.139, lng: 101.6869, verification: .pending, icNo: Self.trim(ic), licenseNo: Self.trim(license).uppercased())
        drivers.append(d)
        notify(.admin, nil, "msg_new_application", d.name)
        return d
    }

    @discardableResult
    func registerCompany(phone: String, name: String, ssm: String, city: String, contact: String) -> Company {
        let c = Company(id: GoluxID.generate(.company), name: Self.trim(name), city: Self.trim(city), verification: .pending,
                        phone: Self.displayPhone(phone), contact: Self.trim(contact), ssmNo: Self.trim(ssm))
        companies.append(c)
        notify(.admin, nil, "msg_new_application", c.name)
        return c
    }

    /// A rejected driver / company sends the application again.
    func resubmit(_ id: String) {
        updateDriver(id) { $0.verification = .pending }
        updateCompany(id) { $0.verification = .pending }
        guard let name = driver(id)?.name ?? company(id)?.name else { return }
        notify(.admin, nil, "msg_new_application", name)
    }

    func updateProfile(_ role: Role, id: String, name: String, email: String) {
        let n = Self.trim(name)
        guard !n.isEmpty else { return }
        switch role {
        case .customer: updateCustomer(id) { $0.name = n; $0.email = Self.trim(email) }
        case .driver: updateDriver(id) { $0.name = n }
        case .company: updateCompany(id) { $0.contact = n }
        case .admin: admin.name = n
        }
    }

    /// 注销账号: removes the account; its past orders stay for the other parties.
    func deleteAccount(_ role: Role, id: String) {
        switch role {
        case .customer:
            customers.removeAll { $0.id == id }
            places.removeAll { $0.ownerID == id }
        case .driver where drivers.count > 1:
            drivers.removeAll { $0.id == id }
            bankAccounts.removeAll { $0.ownerID == id }
            documents[id] = nil
        case .company where companies.count > 1:
            companies.removeAll { $0.id == id }
        default: break // the platform account cannot be deleted from the app
        }
    }

    func setSuspended(_ id: String, _ suspended: Bool) {
        updateCustomer(id) { $0.suspended = suspended }
        updateDriver(id) { $0.suspended = suspended; if suspended { $0.online = false } }
        updateCompany(id) { $0.suspended = suspended }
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

    func accept(_ id: String) {
        update(id) { $0.driverID = meDriver.id; $0.status = .accepted }
        if let o = order(id) { notify(.customer, o.customerID, "msg_accepted", o.id) }
    }

    func decline(_ id: String) { declined.insert(id) }

    /// 已到达上车点.
    func arrive(_ id: String) {
        update(id) { $0.status = .arrived }
        if let o = order(id) { notify(.customer, o.customerID, "msg_driver_arrived") }
    }

    func startTrip(_ id: String) {
        update(id) { $0.status = .ongoing }
        updateDriver(order(id)?.driverID) { $0.onTrip = true }
    }

    /// Cancels an order. `by` decides who gets told about it.
    func cancel(_ id: String, reason: CancelReason? = nil, by role: Role = .customer) {
        guard let o = order(id), o.status.isActive else { return }
        update(id) { $0.status = .cancelled; $0.cancelReason = reason }
        if o.status == .ongoing { updateDriver(o.driverID) { $0.onTrip = false } }
        if role != .customer { notify(.customer, o.customerID, "msg_order_cancelled", o.id) }
        if role != .company { notify(.company, o.companyID, "msg_order_cancelled", o.id) }
        if let d = o.driverID, role != .driver { notify(.driver, d, "msg_order_cancelled", o.id) }
    }

    func completeTrip(_ id: String) {
        guard let o = order(id), o.status != .completed else { return }
        update(id) { $0.status = .completed }
        updateDriver(o.driverID) { $0.onTrip = false }
        if o.driverID == meDriver.id {
            transactions.insert(Transaction(id: nextTx(), type: .income, amount: Self.driverShare(o.price), time: Date(), orderID: o.id), at: 0)
        }
        notify(.customer, o.customerID, "msg_trip_done")
    }

    /// Driver keeps 80% of the fare (demo rule).
    static func driverShare(_ price: Double) -> Double { (price * 0.8 * 100).rounded() / 100 }

    func reviewsFor(_ driverID: String) -> [Review] { reviews.filter { $0.driverID == driverID }.sorted { $0.time > $1.time } }
    func review(of orderID: String) -> Review? { reviews.first { $0.orderID == orderID } }

    func rate(_ orderID: String, stars: Int, tags: [ReviewTag], comment: String) {
        guard let o = order(orderID), let driverID = o.driverID, review(of: orderID) == nil, o.status == .completed else { return }
        let s = min(max(stars, 1), 5)
        reviews.append(Review(orderID: orderID, customerID: o.customerID, driverID: driverID, stars: s, tags: tags,
                              comment: Self.trim(comment), time: Date()))
        updateDriver(driverID) {
            let count = $0.ratingCount + 1
            $0.rating = (($0.rating * Double($0.ratingCount) + Double(s)) / Double(count) * 100).rounded() / 100
            $0.ratingCount = count
        }
    }

    func documentsOf(_ driverID: String) -> [DriverDocument] { documents[driverID] ?? [] }

    func requestDocumentUpdate(_ driverID: String, _ type: DocType) {
        documents[driverID] = documentsOf(driverID).map { doc in
            var d = doc
            if d.type == type { d.updatePending = true }
            return d
        }
    }

    // MARK: Finance
    var balance: Double { ((balanceOffset + transactions.reduce(0) { $0 + $1.amount }) * 100).rounded() / 100 }

    var myBankAccounts: [BankAccount] { bankAccounts.filter { $0.ownerID == meDriver.id } }

    func withdraw(_ amount: Double, to account: BankAccount? = nil) {
        guard amount > 0 else { return }
        let acct = account ?? myBankAccounts.first
        transactions.insert(Transaction(id: nextTx(), type: .withdraw, amount: -amount, time: Date(), orderID: nil, note: acct?.display), at: 0)
    }

    @discardableResult
    func addBankAccount(bank: String, number: String) -> BankAccount {
        let a = BankAccount(id: localID("BA"), ownerID: meDriver.id, bank: bank, last4: String(number.filter(\.isNumber).suffix(4)))
        bankAccounts.append(a)
        return a
    }

    private static func startOfDay(_ d: Date) -> Date { Calendar.current.startOfDay(for: d) }

    /// Income (trips + bonuses) per day for the last `days` days, oldest first; today is last.
    func dailyEarnings(_ days: Int = 7) -> [Double] {
        let start = Self.startOfDay(Date()).addingTimeInterval(-Double(days - 1) * Self.day)
        return (0..<days).map { i in
            let from = start.addingTimeInterval(Double(i) * Self.day)
            let to = from.addingTimeInterval(Self.day)
            return transactions.filter { $0.type != .withdraw && $0.time >= from && $0.time < to }.reduce(0) { $0 + $1.amount }
        }
    }

    // MARK: Company
    var companyOrders: [Order] { orders.filter { $0.companyID == meCompany.id } }
    var companyDrivers: [Driver] { drivers.filter { $0.companyID == meCompany.id } }

    func assign(_ orderID: String, to driverID: String) {
        guard let before = order(orderID) else { return }
        update(orderID) { o in
            o.driverID = driverID
            if o.status == .pending { o.status = .accepted }
        }
        notify(.driver, driverID, "msg_new_order_id", orderID)
        if before.driverID == nil { notify(.customer, before.customerID, "msg_accepted", orderID) }
    }

    /// Company adds a driver; the platform reviews before they can sign in.
    @discardableResult
    func addDriver(name: String, phone: String, vehicle: String, plate: String) -> Driver {
        registerDriver(phone: phone, name: name, ic: "", license: "", vehicle: vehicle, plate: plate, companyID: meCompany.id)
    }

    /// Company revenue per day for the last `days` days (oldest first): completed orders plus a
    /// fixed demo history so the chart is not empty on a fresh install.
    func companyDailyRevenue(_ days: Int = 7) -> [Double] {
        let history: [Double] = [1_320, 980, 1_510, 720, 1_240, 860, 0]
        let start = Self.startOfDay(Date()).addingTimeInterval(-Double(days - 1) * Self.day)
        return (0..<days).map { i in
            let from = start.addingTimeInterval(Double(i) * Self.day)
            let to = from.addingTimeInterval(Self.day)
            let live = companyOrders.filter { $0.status == .completed && $0.time >= from && $0.time < to }.reduce(0) { $0 + $1.price }
            return live + (i < history.count ? history[i] : 0)
        }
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
        notify(.company, order.companyID, "msg_new_order_id", order.id)
        for d in drivers where d.companyID == order.companyID && d.verification == .verified {
            notify(.driver, d.id, "msg_new_order_id", order.id)
        }
        return order
    }

    var myPlaces: [SavedPlace] { places.filter { $0.ownerID == me.id } }

    func addPlace(_ kind: PlaceKind, label: String, address: String) {
        let a = Self.trim(address)
        guard !a.isEmpty else { return }
        let owner = me.id
        if kind != .other { places.removeAll { $0.ownerID == owner && $0.kind == kind } }
        places.append(SavedPlace(id: localID("PL"), ownerID: owner, kind: kind, label: Self.trim(label), address: a))
    }

    func removePlace(_ id: String) { places.removeAll { $0.id == id } }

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
        let before = driver(id)?.verification ?? company(id)?.verification
        if let i = drivers.firstIndex(where: { $0.id == id }) {
            drivers[i].verification = v
            if v == .verified && documents[id] == nil { documents[id] = defaultDocuments(drivers[i]) }
        }
        if let i = companies.firstIndex(where: { $0.id == id }) { companies[i].verification = v }
        guard before != v else { return }
        let role: Role = driver(id) != nil ? .driver : .company
        switch v {
        case .verified: notify(role, id, "msg_approved")
        case .rejected: notify(role, id, "msg_rejected")
        case .pending: break
        }
    }

    var pendingReviews: Int {
        drivers.filter { $0.verification == .pending }.count + companies.filter { $0.verification == .pending }.count
    }

    /// Platform announcement to one role, or to every non-admin role when `audience` is nil.
    func publish(title: String, body: String, audience: Role?) {
        let t = Self.trim(title)
        let b = Self.trim(body)
        guard !t.isEmpty, !b.isEmpty else { return }
        let roles: [Role] = audience.map { [$0] } ?? [.customer, .driver, .company]
        let time = Date()
        for r in roles {
            notices.insert(Notice(id: localID("N"), role: r, accountID: nil, textKey: nil, arg: nil, title: t, body: b, time: time), at: 0)
        }
    }

    /// Orders an account took part in (for user details).
    func ordersOf(_ id: String) -> [Order] {
        orders.filter { $0.customerID == id || $0.driverID == id || $0.companyID == id }.sorted { $0.time > $1.time }
    }

    // MARK: Messages
    private func notify(_ role: Role, _ accountID: String?, _ key: String, _ arg: String? = nil) {
        notices.insert(Notice(id: localID("N"), role: role, accountID: accountID, textKey: key, arg: arg, title: nil, body: nil, time: Date()), at: 0)
    }

    func myID(_ role: Role) -> String {
        switch role {
        case .customer: me.id
        case .driver: meDriver.id
        case .company: meCompany.id
        case .admin: admin.id
        }
    }

    /// Conversation id for a one-to-one chat with `personID`.
    static func chatID(_ personID: String) -> String { "p:\(personID)" }

    func conversations(for role: Role) -> [Conversation] {
        func sys(_ id: String, _ key: String, _ arg: String? = nil, _ ago: Double, _ unread: Int = 0) -> Conversation {
            Conversation(id: id, personName: nil, personID: nil, previewKey: key, previewArg: arg,
                         time: now.addingTimeInterval(-ago * Self.hour), unread: unread)
        }
        func person(_ id: String, _ name: String, _ pid: String, _ key: String, _ arg: String? = nil, _ ago: Double, _ unread: Int = 0) -> Conversation {
            Conversation(id: id, personName: name, personID: pid, previewKey: key, previewArg: arg,
                         time: now.addingTimeInterval(-ago * Self.hour), unread: unread)
        }
        let base: [Conversation]
        switch role {
        case .customer: base = [
            person("c1", drivers[0].name, drivers[0].id, "msg_driver_arriving", nil, 0.1, 1),
            sys("c2", "msg_promo", nil, 5, 1),
            sys("c3", "msg_order_update", orders[4].id, 26),
            sys("c4", "msg_welcome", nil, 300),
        ]
        case .driver: base = [
            sys("d1", "msg_new_order", nil, 0.2, 2),
            person("d2", customers[2].name, customers[2].id, "msg_on_my_way", nil, 0.6),
            sys("d3", "msg_payout", nil, 72),
            sys("d4", "msg_welcome", nil, 400),
        ]
        case .company: base = [
            sys("m1", "msg_new_order", nil, 0.2, 1),
            person("m2", drivers[1].name, drivers[1].id, "msg_on_my_way", nil, 0.4),
            sys("m3", "msg_order_update", orders[3].id, 1),
            sys("m4", "msg_welcome", nil, 500),
        ]
        case .admin: base = [
            sys("a1", "msg_review", nil, 0.5, pendingReviews),
            person("a2", companies[0].name, companies[0].id, "msg_order_update", orders[3].id, 2),
            sys("a3", "msg_welcome", nil, 600),
        ]
        }
        let mine = myID(role)
        let mineNotices = notices.filter { $0.role == role && ($0.accountID == nil || $0.accountID == mine) }
        let fromNotices: [Conversation] = mineNotices.map { n in
            if let title = n.title {
                return Conversation(id: n.id, personName: nil, personID: nil, previewKey: "announcement_label", previewArg: nil,
                                    time: n.time, unread: 1, customTitle: title, previewText: n.body)
            }
            return Conversation(id: n.id, personName: nil, personID: nil, previewKey: n.textKey ?? "msg_system", previewArg: n.arg,
                                time: n.time, unread: 1)
        }
        // One-to-one chats started from an order (call / message buttons).
        let known = Set(base.compactMap(\.personID))
        let direct: [Conversation] = chats.keys.filter { $0.hasPrefix("p:") }.compactMap { key in
            let pid = String(key.dropFirst(2))
            guard !known.contains(pid), let name = nameOf(pid) else { return nil }
            return Conversation(id: key, personName: name, personID: pid, previewKey: "msg_placeholder", previewArg: nil,
                                time: chats[key]?.last?.time ?? now, unread: 0)
        }
        let all = (fromNotices + direct + base).map { c -> Conversation in
            var c = c
            if readConversations.contains(c.id) { c.unread = 0 }
            return c
        }
        return all.sorted { (chats[$0.id]?.last?.time ?? $0.time) > (chats[$1.id]?.last?.time ?? $1.time) }
    }

    func unreadCount(_ role: Role) -> Int { conversations(for: role).reduce(0) { $0 + $1.unread } }

    func markRead(_ conversationID: String) { readConversations.insert(conversationID) }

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
