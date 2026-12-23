package com.golux.app.core

import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.golux.app.R
import com.golux.app.core.GoluxId.Kind
import java.util.Calendar

/**
 * In-memory, observable app state seeded with demo data (mirrors iOS GoluxStore.swift).
 *
 * Demo rules (GOLUX-DEMO-001):
 * - Everything is fictional and fixed: IDs come from [GoluxId.demo], phone numbers are
 *   obviously fake, so every launch shows the same content (times are relative to launch).
 * - All four roles read the same lists, so an order booked as a customer shows up for the
 *   company (未指派) and driver (新订单) in the same process.
 * - [resetDemo] restores the initial state.
 *
 * GOLUX-FE-001 adds accounts (login / register / review / delete), notices, reviews, saved
 * places, bank accounts, documents, driver management and announcements.
 *
 * Replace the bodies of the mutating functions with API calls when the backend is ready;
 * the screens only depend on this object's public surface.
 */
object GoluxStore {
    private const val HOUR = 3_600_000L
    private const val DAY = 24 * HOUR
    private var now = System.currentTimeMillis()

    /** Demo verification code accepted by the login screen (no SMS is sent). */
    const val DEMO_OTP = "123456"

    // ---- Accounts -------------------------------------------------------------------------
    var admin by mutableStateOf(Admin(GoluxId.demo(Kind.ADMIN, 1), "Golux Admin", "+60 12-000 0001"))
        private set

    val companies = mutableStateListOf<Company>()
    val customers = mutableStateListOf<Customer>()
    val drivers = mutableStateListOf<Driver>()
    val orders = mutableStateListOf<Order>()
    val transactions = mutableStateListOf<Transaction>()
    val chats = mutableStateMapOf<String, List<ChatMessage>>()
    val reviews = mutableStateListOf<Review>()
    val places = mutableStateListOf<SavedPlace>()
    val bankAccounts = mutableStateListOf<BankAccount>()
    val documents = mutableStateMapOf<String, List<DriverDocument>>()
    val settlements = mutableStateListOf<Settlement>()
    val notices = mutableStateListOf<Notice>()
    private val readConversations = mutableStateListOf<String>()
    private val declined = mutableStateListOf<String>()

    /** Bumped by [resetDemo]; pending auto-replies from before the reset are dropped. */
    var generation by mutableIntStateOf(0)
        private set

    // The signed-in account for each role. Defaults to the first demo account.
    private var meCustomerId by mutableStateOf("")
    private var meDriverId by mutableStateOf("")
    private var meCompanyId by mutableStateOf("")

    private val placeholderCustomer = Customer("", "—", "")
    val me get() = customers.firstOrNull { it.id == meCustomerId } ?: customers.firstOrNull() ?: placeholderCustomer
    val meDriver get() = drivers.firstOrNull { it.id == meDriverId } ?: drivers.first()
    val meCompany get() = companies.firstOrNull { it.id == meCompanyId } ?: companies.first()

    /** Restores the initial demo data (「我」→「重置演示数据」). */
    fun resetDemo() {
        generation++
        seed()
    }

    private fun seed() {
        now = System.currentTimeMillis()
        admin = Admin(GoluxId.demo(Kind.ADMIN, 1), "Golux Admin", "+60 12-000 0001")
        companies.clear(); customers.clear(); drivers.clear(); orders.clear()
        transactions.clear(); chats.clear(); declined.clear(); reviews.clear(); places.clear()
        bankAccounts.clear(); documents.clear(); settlements.clear(); notices.clear(); readConversations.clear()
        txSeq = 1000; localSeq = 0

        companies += listOf(
            Company(GoluxId.demo(Kind.COMPANY, 1), "Golux Premium Fleet", "Kuala Lumpur", Verification.VERIFIED, "+60 12-000 0301", "Aaron Tan", "202501000001"),
            Company(GoluxId.demo(Kind.COMPANY, 2), "Pinang Pearl Limo", "George Town", Verification.VERIFIED, "+60 12-000 0302", "Mei Chen", "202501000002"),
            Company(GoluxId.demo(Kind.COMPANY, 3), "Selatan Star Chauffeur", "Johor Bahru", Verification.PENDING, "+60 12-000 0303", "Farid Ismail", "202501000003"),
        )
        // Fictional people; phone numbers use the reserved-looking 000 block (not real subscribers).
        customers += listOf(
            Customer(GoluxId.demo(Kind.CUSTOMER, 1), "Sarah Wong", "+60 12-000 0101", "sarah@example.com"),
            Customer(GoluxId.demo(Kind.CUSTOMER, 2), "Daniel Lee", "+60 12-000 0102"),
            Customer(GoluxId.demo(Kind.CUSTOMER, 3), "Nur Aisyah", "+60 12-000 0103"),
            Customer(GoluxId.demo(Kind.CUSTOMER, 4), "James Carter", "+44 7700 900461"),
        )
        var d = 0
        fun driver(
            name: String, vehicle: String, plate: String, rating: Double, online: Boolean, onTrip: Boolean,
            lat: Double, lng: Double, companyIndex: Int, verification: Verification = Verification.VERIFIED,
        ): Driver {
            d++
            return Driver(
                GoluxId.demo(Kind.DRIVER, d), name, "+60 12-000 %04d".format(200 + d),
                companies[companyIndex].id, vehicle, plate, rating, online, onTrip, lat, lng, verification,
                icNo = "900101-14-%04d".format(d), licenseNo = "D%07d".format(d), ratingCount = if (rating > 0) 80 + d * 17 else 0,
            )
        }
        drivers += listOf(
            driver("Ahmad Faiz", "Toyota Alphard", "VAA 8821", 4.96, true, false, 3.1579, 101.7116, 0),
            driver("Lim Wei Jie", "Mercedes-Benz V-Class", "WD 3388 G", 4.92, true, true, 3.1390, 101.6869, 0),
            driver("Rajesh Kumar", "BMW 7 Series", "VEX 520", 4.88, true, false, 3.1185, 101.6773, 0),
            driver("Tan Mei Ling", "Toyota Vellfire", "PKL 6168", 4.97, false, false, 3.1478, 101.6953, 0),
            driver("Hafiz Rahman", "Mercedes-Benz S-Class", "PJ 9", 4.99, true, true, 5.4141, 100.3288, 1),
            driver("Chong Kai Xiang", "Hyundai Staria", "JQA 2207", 0.0, false, false, 1.4927, 103.7414, 2, Verification.PENDING),
        )
        meCustomerId = customers[0].id; meDriverId = drivers[0].id; meCompanyId = companies[0].id

        var n = 0
        fun o(
            c: Int, dr: Int?, t: ServiceType, from: String, to: String, inHours: Double, pax: Int, price: Double,
            s: OrderStatus, v: VehicleClass = VehicleClass.SEDAN, co: Int = 0,
        ) = Order(
            GoluxId.demo(Kind.ORDER, ++n), customers[c].id, companies[co].id, dr?.let { drivers[it].id }, t, from, to,
            now + (inHours * HOUR).toLong(), pax, price, s, v, PaymentMethod.CARD,
        )
        orders += listOf(
            o(0, null, ServiceType.AIRPORT, "KLIA Terminal 1", "Four Seasons Hotel Kuala Lumpur", 1.5, 2, 168.0, OrderStatus.PENDING),
            o(1, null, ServiceType.CHARTER, "The Ritz-Carlton, Kuala Lumpur", "Genting Highlands", 3.0, 4, 624.0, OrderStatus.PENDING, VehicleClass.MPV),
            o(2, 0, ServiceType.ATTRACTION, "Pavilion Kuala Lumpur", "Batu Caves", 0.5, 3, 230.0, OrderStatus.ACCEPTED, VehicleClass.MPV),
            o(3, 1, ServiceType.AIRPORT, "Mandarin Oriental, Kuala Lumpur", "KLIA Terminal 1", -0.3, 1, 158.0, OrderStatus.ONGOING),
            o(0, 0, ServiceType.INTERCITY, "Kuala Lumpur", "Melaka", -5.0, 2, 420.0, OrderStatus.COMPLETED),
            o(1, 0, ServiceType.AIRPORT, "KLIA2", "Pavilion Residences", -50.0, 2, 148.0, OrderStatus.COMPLETED),
            o(2, 2, ServiceType.CHARTER, "Mid Valley Megamall", "Putrajaya", -75.0, 4, 380.0, OrderStatus.COMPLETED, VehicleClass.MPV),
            o(3, null, ServiceType.AIRPORT, "Sunway Resort", "KLIA Terminal 1", -100.0, 1, 138.0, OrderStatus.CANCELLED)
                .copy(cancelReason = CancelReason.PLANS_CHANGED),
            o(0, 4, ServiceType.ATTRACTION, "Penang International Airport", "George Town", 48.0, 2, 260.0, OrderStatus.ACCEPTED, co = 1),
            o(1, 4, ServiceType.ATTRACTION, "Gurney Drive", "Penang Hill", -30.0, 2, 210.0, OrderStatus.COMPLETED, co = 1),
        )

        transactions += listOf(
            Transaction(txId(), TxType.INCOME, 336.0, now - 4 * HOUR, orders[4].id),
            Transaction(txId(), TxType.BONUS, 50.0, now - 30 * HOUR, null),
            Transaction(txId(), TxType.INCOME, 118.4, now - 50 * HOUR, orders[5].id),
            Transaction(txId(), TxType.WITHDRAW, -800.0, now - 72 * HOUR, null, "Maybank •••• 4321"),
            Transaction(txId(), TxType.INCOME, 228.0, now - 76 * HOUR, null),
            Transaction(txId(), TxType.INCOME, 204.0, now - 96 * HOUR, null),
            Transaction(txId(), TxType.INCOME, 176.0, now - 120 * HOUR, null),
            Transaction(txId(), TxType.INCOME, 152.0, now - 146 * HOUR, null),
        )
        balanceOffset = OPENING_BALANCE - transactions.sumOf { it.amount }

        // Past reviews of the demo driver (two belong to the seeded completed orders).
        reviews += listOf(
            Review(orders[4].id, customers[0].id, drivers[0].id, 5, listOf(ReviewTag.PUNCTUAL, ReviewTag.SAFE), "Very smooth ride to Melaka.", now - 4 * HOUR),
            Review(orders[5].id, customers[1].id, drivers[0].id, 5, listOf(ReviewTag.CLEAN, ReviewTag.POLITE), "", now - 49 * HOUR),
            Review(GoluxId.demo(Kind.ORDER, 51), customers[2].id, drivers[0].id, 4, listOf(ReviewTag.POLITE), "Friendly driver.", now - 6 * DAY),
        )
        places += listOf(
            SavedPlace(localId("PL"), customers[0].id, PlaceKind.HOME, "", "Pavilion Residences, Bukit Bintang"),
            SavedPlace(localId("PL"), customers[0].id, PlaceKind.WORK, "", "Menara 3 Petronas, KLCC"),
        )
        bankAccounts += BankAccount(localId("BA"), drivers[0].id, "Maybank", "4321")
        drivers.filter { it.verification == Verification.VERIFIED }.forEach { documents[it.id] = defaultDocuments(it) }
        settlements += (1..4).map { w -> Settlement(52 - w, listOf(1_842.0, 2_310.5, 1_976.0, 2_104.0)[w - 1], now - w * 7 * DAY) }
    }

    private fun defaultDocuments(d: Driver): List<DriverDocument> {
        val year = 365 * DAY
        return listOf(
            DriverDocument(DocType.LICENSE, d.licenseNo, now + 3 * year),
            DriverDocument(DocType.PSV, "PSV-${d.plate.filter { it.isLetterOrDigit() }}", now + year),
            DriverDocument(DocType.INSURANCE, "INS-${d.id.takeLast(5)}", now + 200 * DAY),
            DriverDocument(DocType.ROAD_TAX, "RT-${d.plate.filter { it.isLetterOrDigit() }}", now + 21 * DAY),
        )
    }

    private var localSeq = 0
    private fun localId(prefix: String) = "$prefix${++localSeq}"

    fun order(id: String) = orders.firstOrNull { it.id == id }
    fun customer(id: String) = customers.firstOrNull { it.id == id }
    fun driver(id: String?) = drivers.firstOrNull { it.id == id }
    fun company(id: String) = companies.firstOrNull { it.id == id }

    /** Finds any account or order by its Golux ID (case-insensitive, typo-tolerant). */
    fun lookup(raw: String): Any? {
        val id = GoluxId.normalize(raw)
        return orders.firstOrNull { it.id == id } ?: drivers.firstOrNull { it.id == id }
            ?: companies.firstOrNull { it.id == id } ?: customers.firstOrNull { it.id == id }
            ?: admin.takeIf { it.id == id }
    }

    private fun update(id: String, change: (Order) -> Order) {
        val i = orders.indexOfFirst { it.id == id }
        if (i >= 0) orders[i] = change(orders[i])
    }

    private fun updateDriver(id: String?, change: (Driver) -> Driver) {
        val i = drivers.indexOfFirst { it.id == id }
        if (i >= 0) drivers[i] = change(drivers[i])
    }

    private fun updateCompany(id: String?, change: (Company) -> Company) {
        val i = companies.indexOfFirst { it.id == id }
        if (i >= 0) companies[i] = change(companies[i])
    }

    private fun updateCustomer(id: String?, change: (Customer) -> Customer) {
        val i = customers.indexOfFirst { it.id == id }
        if (i >= 0) customers[i] = change(customers[i])
    }

    // ---- Login / registration -------------------------------------------------------------

    /** Digits only, without the +60 / leading 0, so "+60 12-000 0101" == "0120000101" == "120000101". */
    fun normalizePhone(raw: String): String {
        var digits = raw.filter { it.isDigit() }
        if (digits.startsWith("60") && digits.length >= 11) digits = digits.drop(2)
        return digits.trimStart('0')
    }

    fun isValidPhone(raw: String) = normalizePhone(raw).length in 8..11

    /** Shows a typed number as "+60 12-345 6789". */
    fun displayPhone(raw: String): String {
        val n = normalizePhone(raw)
        return if (n.length >= 9) "+60 ${n.take(2)}-${n.substring(2, n.length - 4)} ${n.takeLast(4)}" else "+60 $n"
    }

    data class Account(val role: Role, val id: String)

    fun findAccount(phone: String): Account? {
        val p = normalizePhone(phone)
        if (p.isEmpty()) return null
        if (normalizePhone(admin.phone) == p) return Account(Role.ADMIN, admin.id)
        customers.firstOrNull { normalizePhone(it.phone) == p }?.let { return Account(Role.CUSTOMER, it.id) }
        drivers.firstOrNull { normalizePhone(it.phone) == p }?.let { return Account(Role.DRIVER, it.id) }
        companies.firstOrNull { normalizePhone(it.phone) == p }?.let { return Account(Role.COMPANY, it.id) }
        return null
    }

    /** The demo account used by the one-tap buttons on the login screen. */
    fun demoAccount(role: Role) = when (role) {
        Role.CUSTOMER -> Account(role, customers.firstOrNull()?.id ?: "")
        Role.DRIVER -> Account(role, drivers.first().id)
        Role.COMPANY -> Account(role, companies.first().id)
        Role.ADMIN -> Account(role, admin.id)
    }

    /** Makes [id] the current account of [role] (called by Session on sign-in). */
    fun activate(role: Role, id: String) {
        when (role) {
            Role.CUSTOMER -> meCustomerId = id
            Role.DRIVER -> meDriverId = id
            Role.COMPANY -> meCompanyId = id
            Role.ADMIN -> Unit
        }
    }

    /** What the signed-in account may do: drivers and companies wait for platform approval. */
    enum class Gate { OK, PENDING, REJECTED, SUSPENDED, MISSING }

    fun gate(role: Role, id: String): Gate = when (role) {
        Role.ADMIN -> if (id == admin.id) Gate.OK else Gate.MISSING
        Role.CUSTOMER -> customer(id)?.let { if (it.suspended) Gate.SUSPENDED else Gate.OK } ?: Gate.MISSING
        Role.DRIVER -> driver(id)?.let { gateOf(it.verification, it.suspended) } ?: Gate.MISSING
        Role.COMPANY -> company(id)?.let { gateOf(it.verification, it.suspended) } ?: Gate.MISSING
    }

    private fun gateOf(v: Verification, suspended: Boolean) = when {
        suspended -> Gate.SUSPENDED
        v == Verification.PENDING -> Gate.PENDING
        v == Verification.REJECTED -> Gate.REJECTED
        else -> Gate.OK
    }

    fun registerCustomer(phone: String, name: String, email: String): Customer {
        val c = Customer(GoluxId.generate(Kind.CUSTOMER), name.trim(), displayPhone(phone), email.trim())
        customers += c
        notify(Role.CUSTOMER, c.id, R.string.msg_welcome)
        return c
    }

    fun registerDriver(phone: String, name: String, ic: String, license: String, vehicle: String, plate: String, companyId: String): Driver {
        val company = company(companyId) ?: companies.first()
        val d = Driver(
            GoluxId.generate(Kind.DRIVER), name.trim(), displayPhone(phone), company.id, vehicle.trim(), plate.trim().uppercase(),
            0.0, false, false, 3.139, 101.6869, Verification.PENDING, ic.trim(), license.trim().uppercase(),
        )
        drivers += d
        notify(Role.ADMIN, null, R.string.msg_new_application, d.name)
        return d
    }

    fun registerCompany(phone: String, name: String, ssm: String, city: String, contact: String): Company {
        val c = Company(GoluxId.generate(Kind.COMPANY), name.trim(), city.trim(), Verification.PENDING, displayPhone(phone), contact.trim(), ssm.trim())
        companies += c
        notify(Role.ADMIN, null, R.string.msg_new_application, c.name)
        return c
    }

    /** A rejected driver / company sends the application again. */
    fun resubmit(id: String) {
        updateDriver(id) { it.copy(verification = Verification.PENDING) }
        updateCompany(id) { it.copy(verification = Verification.PENDING) }
        val name = driver(id)?.name ?: company(id)?.name ?: return
        notify(Role.ADMIN, null, R.string.msg_new_application, name)
    }

    fun updateProfile(role: Role, id: String, name: String, email: String) {
        val n = name.trim().ifEmpty { return }
        when (role) {
            Role.CUSTOMER -> updateCustomer(id) { it.copy(name = n, email = email.trim()) }
            Role.DRIVER -> updateDriver(id) { it.copy(name = n) }
            Role.COMPANY -> updateCompany(id) { it.copy(contact = n) }
            Role.ADMIN -> admin = admin.copy(name = n)
        }
    }

    /** 注销账号: removes the account; its past orders stay for the other parties. */
    fun deleteAccount(role: Role, id: String) {
        when (role) {
            Role.CUSTOMER -> { customers.removeAll { it.id == id }; places.removeAll { it.ownerId == id } }
            Role.DRIVER -> if (drivers.size > 1) { drivers.removeAll { it.id == id }; bankAccounts.removeAll { it.ownerId == id }; documents.remove(id) }
            Role.COMPANY -> if (companies.size > 1) companies.removeAll { it.id == id }
            Role.ADMIN -> Unit // the platform account cannot be deleted from the app
        }
    }

    fun setSuspended(id: String, suspended: Boolean) {
        updateCustomer(id) { it.copy(suspended = suspended) }
        updateDriver(id) { it.copy(suspended = suspended, online = if (suspended) false else it.online) }
        updateCompany(id) { it.copy(suspended = suspended) }
    }

    // ---- Driver ---------------------------------------------------------------------------
    /** The signed-in driver's online switch; also drives the company map / assign list. */
    var driverOnline: Boolean
        get() = meDriver.online
        set(value) = updateDriver(meDriver.id) { it.copy(online = value) }

    val driverRequests get() = orders.filter {
        it.status == OrderStatus.PENDING && it.driverId == null && it.companyId == meDriver.companyId
    }
    val driverOrders get() = orders.filter { it.driverId == meDriver.id }

    fun accept(orderId: String) {
        update(orderId) { it.copy(driverId = meDriver.id, status = OrderStatus.ACCEPTED) }
        order(orderId)?.let { notify(Role.CUSTOMER, it.customerId, R.string.msg_accepted, it.id) }
    }

    fun decline(orderId: String) { declined.add(orderId) }
    val visibleDriverRequests get() = driverRequests.filter { it.id !in declined }

    /** 已到达上车点. */
    fun arrive(orderId: String) {
        update(orderId) { it.copy(status = OrderStatus.ARRIVED) }
        order(orderId)?.let { notify(Role.CUSTOMER, it.customerId, R.string.msg_driver_arrived) }
    }

    fun startTrip(orderId: String) {
        update(orderId) { it.copy(status = OrderStatus.ONGOING) }
        updateDriver(order(orderId)?.driverId) { it.copy(onTrip = true) }
    }

    fun completeTrip(orderId: String) {
        val o = order(orderId) ?: return
        if (o.status == OrderStatus.COMPLETED) return
        update(orderId) { it.copy(status = OrderStatus.COMPLETED) }
        updateDriver(o.driverId) { it.copy(onTrip = false) }
        if (o.driverId == meDriver.id) {
            transactions.add(0, Transaction(txId(), TxType.INCOME, driverShare(o.price), System.currentTimeMillis(), o.id))
        }
        notify(Role.CUSTOMER, o.customerId, R.string.msg_trip_done)
    }

    /** Driver keeps 80% of the fare (demo rule). */
    fun driverShare(price: Double) = Math.round(price * 0.8 * 100) / 100.0

    /** Cancels an order. [byRole] decides who gets told about it. */
    fun cancel(orderId: String, reason: CancelReason? = null, byRole: Role = Role.CUSTOMER) {
        val o = order(orderId) ?: return
        if (!o.status.isActive) return
        update(orderId) { it.copy(status = OrderStatus.CANCELLED, cancelReason = reason) }
        if (o.status == OrderStatus.ONGOING) updateDriver(o.driverId) { it.copy(onTrip = false) }
        if (byRole != Role.CUSTOMER) notify(Role.CUSTOMER, o.customerId, R.string.msg_order_cancelled, o.id)
        if (byRole != Role.COMPANY) notify(Role.COMPANY, o.companyId, R.string.msg_order_cancelled, o.id)
        if (o.driverId != null && byRole != Role.DRIVER) notify(Role.DRIVER, o.driverId, R.string.msg_order_cancelled, o.id)
    }

    fun reviewsFor(driverId: String) = reviews.filter { it.driverId == driverId }.sortedByDescending { it.timeMillis }
    fun reviewOf(orderId: String) = reviews.firstOrNull { it.orderId == orderId }

    fun rate(orderId: String, stars: Int, tags: List<ReviewTag>, comment: String) {
        val o = order(orderId) ?: return
        val driverId = o.driverId ?: return
        if (reviewOf(orderId) != null || o.status != OrderStatus.COMPLETED) return
        val s = stars.coerceIn(1, 5)
        reviews += Review(orderId, o.customerId, driverId, s, tags, comment.trim(), System.currentTimeMillis())
        updateDriver(driverId) {
            val count = it.ratingCount + 1
            it.copy(rating = Math.round((it.rating * it.ratingCount + s) / count * 100) / 100.0, ratingCount = count)
        }
    }

    fun documentsOf(driverId: String) = documents[driverId].orEmpty()

    fun requestDocumentUpdate(driverId: String, type: DocType) {
        documents[driverId] = documentsOf(driverId).map { if (it.type == type) it.copy(updatePending = true) else it }
    }

    // ---- Finance (driver) -------------------------------------------------------------------
    private const val OPENING_BALANCE = 1_284.60
    private var balanceOffset = 0.0
    private var txSeq = 1000
    private fun txId() = "TX${txSeq++}"

    val balance get() = Math.round((balanceOffset + transactions.sumOf { it.amount }) * 100) / 100.0

    fun withdraw(amount: Double, account: BankAccount? = myBankAccounts.firstOrNull()) {
        if (amount <= 0) return
        val note = account?.let { "${it.bank} •••• ${it.last4}" }
        transactions.add(0, Transaction(txId(), TxType.WITHDRAW, -amount, System.currentTimeMillis(), null, note))
    }

    val myBankAccounts get() = bankAccounts.filter { it.ownerId == meDriver.id }

    fun addBankAccount(bank: String, number: String): BankAccount {
        val a = BankAccount(localId("BA"), meDriver.id, bank, number.filter { it.isDigit() }.takeLast(4))
        bankAccounts += a
        return a
    }

    /** Income (trips + bonuses) per day for the last [days] days, oldest first; today is last. */
    fun dailyEarnings(days: Int = 7): List<Double> {
        val start = startOfDay(System.currentTimeMillis()) - (days - 1) * DAY
        return (0 until days).map { i ->
            val from = start + i * DAY
            transactions.filter { it.type != TxType.WITHDRAW && it.timeMillis >= from && it.timeMillis < from + DAY }.sumOf { it.amount }
        }
    }

    // ---- Company --------------------------------------------------------------------------
    val companyOrders get() = orders.filter { it.companyId == meCompany.id }
    val companyDrivers get() = drivers.filter { it.companyId == meCompany.id }

    fun assign(orderId: String, driverId: String) {
        val before = order(orderId) ?: return
        update(orderId) { it.copy(driverId = driverId, status = if (it.status == OrderStatus.PENDING) OrderStatus.ACCEPTED else it.status) }
        notify(Role.DRIVER, driverId, R.string.msg_new_order_id, orderId)
        if (before.driverId == null) notify(Role.CUSTOMER, before.customerId, R.string.msg_accepted, orderId)
    }

    /** Company adds a driver; the platform reviews before they can sign in. */
    fun addDriver(name: String, phone: String, vehicle: String, plate: String): Driver =
        registerDriver(phone, name, "", "", vehicle, plate, meCompany.id)

    /** Platform fee 10%, driver 80%, company keeps 10% (demo rule). */
    const val PLATFORM_FEE = 0.10
    const val COMPANY_SHARE = 0.10

    /**
     * Company revenue per day for the last [days] days (oldest first). Completed orders in the
     * store plus a fixed demo history, so the chart is not empty on a fresh install.
     */
    fun companyDailyRevenue(days: Int = 7): List<Double> {
        val history = listOf(1_320.0, 980.0, 1_510.0, 720.0, 1_240.0, 860.0, 0.0)
        val start = startOfDay(System.currentTimeMillis()) - (days - 1) * DAY
        return (0 until days).map { i ->
            val from = start + i * DAY
            val live = companyOrders.filter { it.status == OrderStatus.COMPLETED && it.timeMillis >= from && it.timeMillis < from + DAY }.sumOf { it.price }
            live + history.getOrElse(i) { 0.0 }
        }
    }

    private fun startOfDay(t: Long) = Calendar.getInstance().apply {
        timeInMillis = t; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    // ---- Customer -------------------------------------------------------------------------
    val customerOrders get() = orders.filter { it.customerId == me.id }

    /** Fare for a booking: base × vehicle multiplier + RM 20 for each passenger beyond two. */
    data class Fare(val base: Double, val vehicle: Double, val passengers: Double) {
        val total get() = base + vehicle + passengers
    }

    fun fare(type: ServiceType, attraction: Attraction?, vehicle: VehicleClass, pax: Int): Fare {
        val base = attraction?.priceFrom?.toDouble() ?: basePrice.getValue(type)
        return Fare(base, Math.round(base * (vehicle.multiplier - 1)).toDouble(), (pax - 2).coerceAtLeast(0) * 20.0)
    }

    private val basePrice = mapOf(
        ServiceType.AIRPORT to 148.0, ServiceType.CHARTER to 480.0,
        ServiceType.ATTRACTION to 220.0, ServiceType.INTERCITY to 360.0,
    )

    fun book(
        type: ServiceType, pickup: String, dropoff: String, timeMillis: Long, pax: Int, price: Double,
        vehicle: VehicleClass, payment: PaymentMethod,
    ): Order {
        val order = Order(
            GoluxId.generate(Kind.ORDER), me.id, meCompany.id, null, type, pickup.trim(), dropoff.trim(),
            timeMillis, pax, price, OrderStatus.PENDING, vehicle, payment,
        )
        orders.add(0, order)
        notify(Role.COMPANY, order.companyId, R.string.msg_new_order_id, order.id)
        drivers.filter { it.companyId == order.companyId && it.verification == Verification.VERIFIED }
            .forEach { notify(Role.DRIVER, it.id, R.string.msg_new_order_id, order.id) }
        return order
    }

    val myPlaces get() = places.filter { it.ownerId == me.id }

    fun addPlace(kind: PlaceKind, label: String, address: String) {
        if (address.isBlank()) return
        if (kind != PlaceKind.OTHER) places.removeAll { it.ownerId == me.id && it.kind == kind }
        places += SavedPlace(localId("PL"), me.id, kind, label.trim(), address.trim())
    }

    fun removePlace(id: String) { places.removeAll { it.id == id } }

    /** Quick-pick places on the booking page (proper nouns, not translated). */
    val popularPlaces = listOf(
        "KLIA Terminal 1", "KLIA2", "Four Seasons Hotel Kuala Lumpur", "The Ritz-Carlton, Kuala Lumpur",
        "Mandarin Oriental, Kuala Lumpur", "Genting Highlands", "George Town, Penang", "Melaka",
    )

    val attractions = listOf(
        Attraction("petronas", R.string.att_petronas, R.string.att_petronas_desc, R.string.region_kl, 120, 3, 4.8, R.drawable.att_petronas, 0xFF1C2B4A to 0xFF5B7DB1),
        Attraction("batu", R.string.att_batu, R.string.att_batu_desc, R.string.region_selangor, 90, 3, 4.7, R.drawable.att_batu, 0xFF2E7D5B to 0xFFE0B84F),
        Attraction("genting", R.string.att_genting, R.string.att_genting_desc, R.string.region_pahang, 260, 8, 4.6, R.drawable.att_genting, 0xFF3A4E7A to 0xFFB5C7E3),
        Attraction("georgetown", R.string.att_georgetown, R.string.att_georgetown_desc, R.string.region_penang, 150, 5, 4.8, R.drawable.att_georgetown, 0xFFB5523B to 0xFFF0C27B),
        Attraction("skybridge", R.string.att_skybridge, R.string.att_skybridge_desc, R.string.region_kedah, 180, 4, 4.9, R.drawable.att_skybridge, 0xFF0F5C6E to 0xFF7FD1C7),
        Attraction("melaka", R.string.att_melaka, R.string.att_melaka_desc, R.string.region_melaka, 320, 9, 4.7, R.drawable.att_melaka, 0xFF8E2B2B to 0xFFE58B6B),
        Attraction("cameron", R.string.att_cameron, R.string.att_cameron_desc, R.string.region_pahang, 360, 10, 4.7, R.drawable.att_cameron, 0xFF2F5D34 to 0xFFA9D18E),
    )

    // ---- Admin ----------------------------------------------------------------------------
    fun setVerification(id: String, v: Verification) {
        val before = driver(id)?.verification ?: company(id)?.verification
        drivers.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let {
            drivers[it] = drivers[it].copy(verification = v)
            if (v == Verification.VERIFIED && documents[id] == null) documents[id] = defaultDocuments(drivers[it])
        }
        companies.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { companies[it] = companies[it].copy(verification = v) }
        if (before != v) {
            val role = if (driver(id) != null) Role.DRIVER else Role.COMPANY
            when (v) {
                Verification.VERIFIED -> notify(role, id, R.string.msg_approved)
                Verification.REJECTED -> notify(role, id, R.string.msg_rejected)
                Verification.PENDING -> Unit
            }
        }
    }

    val pendingReviews get() =
        drivers.count { it.verification == Verification.PENDING } + companies.count { it.verification == Verification.PENDING }

    /** Platform announcement to one role, or to every non-admin role when [audience] is null. */
    fun publish(title: String, body: String, audience: Role?) {
        if (title.isBlank() || body.isBlank()) return
        val roles = audience?.let { listOf(it) } ?: listOf(Role.CUSTOMER, Role.DRIVER, Role.COMPANY)
        val t = System.currentTimeMillis()
        roles.forEach { notices.add(0, Notice(localId("N"), it, null, null, null, title.trim(), body.trim(), t)) }
    }

    /** Orders an account took part in (for user details). */
    fun ordersOf(id: String) = orders.filter { it.customerId == id || it.driverId == id || it.companyId == id }
        .sortedByDescending { it.timeMillis }

    // ---- Messages -------------------------------------------------------------------------
    private fun notify(role: Role, accountId: String?, textRes: Int, arg: String? = null) {
        notices.add(0, Notice(localId("N"), role, accountId, textRes, arg, null, null, System.currentTimeMillis()))
    }

    fun myId(role: Role) = when (role) {
        Role.CUSTOMER -> me.id
        Role.DRIVER -> meDriver.id
        Role.COMPANY -> meCompany.id
        Role.ADMIN -> admin.id
    }

    /** Conversation id for a one-to-one chat with [personId]. */
    fun chatId(personId: String) = "p:$personId"

    fun nameOf(id: String): String? = customer(id)?.name ?: driver(id)?.name ?: company(id)?.name

    fun conversations(role: Role): List<Conversation> {
        val sys = { id: String, preview: Int, arg: String?, ago: Double, unread: Int ->
            Conversation(id, null, R.string.msg_system, null, preview, arg, now - (ago * HOUR).toLong(), unread, true)
        }
        val person = { id: String, name: String, personId: String, preview: Int, arg: String?, ago: Double, unread: Int ->
            Conversation(id, name, null, personId, preview, arg, now - (ago * HOUR).toLong(), unread, false)
        }
        val base = when (role) {
            Role.CUSTOMER -> listOf(
                person("c1", drivers[0].name, drivers[0].id, R.string.msg_driver_arriving, null, 0.1, 1),
                sys("c2", R.string.msg_promo, null, 5.0, 1),
                sys("c3", R.string.msg_order_update, orders[4].id, 26.0, 0),
                sys("c4", R.string.msg_welcome, null, 300.0, 0),
            )
            Role.DRIVER -> listOf(
                sys("d1", R.string.msg_new_order, null, 0.2, 2),
                person("d2", customers[2].name, customers[2].id, R.string.msg_on_my_way, null, 0.6, 0),
                sys("d3", R.string.msg_payout, null, 72.0, 0),
                sys("d4", R.string.msg_welcome, null, 400.0, 0),
            )
            Role.COMPANY -> listOf(
                sys("m1", R.string.msg_new_order, null, 0.2, 1),
                person("m2", drivers[1].name, drivers[1].id, R.string.msg_on_my_way, null, 0.4, 0),
                sys("m3", R.string.msg_order_update, orders[3].id, 1.0, 0),
                sys("m4", R.string.msg_welcome, null, 500.0, 0),
            )
            Role.ADMIN -> listOf(
                sys("a1", R.string.msg_review, null, 0.5, pendingReviews),
                person("a2", companies[0].name, companies[0].id, R.string.msg_order_update, orders[3].id, 2.0, 0),
                sys("a3", R.string.msg_welcome, null, 600.0, 0),
            )
        }
        val mine = myId(role)
        val fromNotices = notices.filter { it.role == role && (it.accountId == null || it.accountId == mine) }.map {
            if (it.title != null) Conversation(it.id, it.title, null, null, R.string.announcement_label, null, it.timeMillis, 1, true, it.body)
            else Conversation(it.id, null, R.string.msg_system, null, it.textRes!!, it.arg, it.timeMillis, 1, true)
        }
        // One-to-one chats started from an order (call / message buttons).
        val known = base.map { it.subtitleId }.toSet()
        val directChats = chats.keys.filter { it.startsWith("p:") }.mapNotNull { key ->
            val pid = key.removePrefix("p:")
            if (pid in known) return@mapNotNull null
            val name = nameOf(pid) ?: return@mapNotNull null
            Conversation(key, name, null, pid, R.string.msg_placeholder, null, chats[key]!!.lastOrNull()?.timeMillis ?: now, 0, false)
        }
        return (fromNotices + directChats + base)
            .map { if (it.id in readConversations) it.copy(unread = 0) else it }
            .sortedByDescending { chats[it.id]?.lastOrNull()?.timeMillis ?: it.timeMillis }
    }

    fun unreadCount(role: Role) = conversations(role).sumOf { it.unread }

    fun markRead(conversationId: String) {
        if (conversationId !in readConversations) readConversations += conversationId
    }

    private val handler by lazy { Handler(Looper.getMainLooper()) }
    private val personReplies = listOf(R.string.reply_1, R.string.reply_2, R.string.reply_3)
    const val AUTO_REPLY_DELAY_MS = 1_200L

    /** Sends [text] and, after a short delay, adds a demo reply from the other side. */
    fun send(conversationId: String, text: String, isSystem: Boolean = false) {
        append(conversationId, ChatMessage(true, text, System.currentTimeMillis()))
        val gen = generation
        val replyRes = if (isSystem) R.string.reply_system
        else personReplies[(chats[conversationId].orEmpty().count { it.fromMe } - 1) % personReplies.size]
        handler.postDelayed({
            if (gen == generation) append(conversationId, ChatMessage(false, "", System.currentTimeMillis(), replyRes))
        }, AUTO_REPLY_DELAY_MS)
    }

    private fun append(conversationId: String, m: ChatMessage) {
        chats[conversationId] = chats[conversationId].orEmpty() + m
    }

    // Must stay last: every property above is initialised before the first seed.
    init { seed() }
}
