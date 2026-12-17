package com.golux.app.core

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.golux.app.R
import com.golux.app.core.GoluxId.Kind

/**
 * In-memory, observable app state seeded with demo data.
 * Replace the bodies of the mutating functions with API calls when the backend is ready;
 * the screens only depend on this object's public surface.
 */
object GoluxStore {
    private const val HOUR = 3_600_000L
    private val now = System.currentTimeMillis()

    // ---- Accounts -------------------------------------------------------------------------
    val admin = Admin(GoluxId.generate(Kind.ADMIN), "Golux Admin")

    val companies = mutableStateListOf(
        Company(GoluxId.generate(Kind.COMPANY), "Golux Premium Fleet", "Kuala Lumpur", Verification.VERIFIED),
        Company(GoluxId.generate(Kind.COMPANY), "Penang Elite Transport", "George Town", Verification.VERIFIED),
        Company(GoluxId.generate(Kind.COMPANY), "Skyline Chauffeur", "Johor Bahru", Verification.PENDING),
    )

    val customers = mutableStateListOf(
        Customer(GoluxId.generate(Kind.CUSTOMER), "Sarah Wong", "+60 12-388 1024"),
        Customer(GoluxId.generate(Kind.CUSTOMER), "Daniel Lee", "+60 16-772 5310"),
        Customer(GoluxId.generate(Kind.CUSTOMER), "Nur Aisyah", "+60 13-204 8876"),
        Customer(GoluxId.generate(Kind.CUSTOMER), "James Carter", "+44 7700 900461"),
    )

    val drivers = mutableStateListOf(
        driver("Ahmad Faiz", "Toyota Alphard", "VAA 8821", 4.96, true, false, 3.1579, 101.7116, 0),
        driver("Lim Wei Jie", "Mercedes-Benz V-Class", "WD 3388 G", 4.92, true, true, 3.1390, 101.6869, 0),
        driver("Rajesh Kumar", "BMW 5 Series", "VEX 520", 4.88, true, false, 3.1185, 101.6773, 0),
        driver("Tan Mei Ling", "Toyota Vellfire", "PKL 6168", 4.97, false, false, 3.1478, 101.6953, 0),
        driver("Hafiz Rahman", "Mercedes-Benz S-Class", "PJ 9", 4.99, true, true, 5.4141, 100.3288, 1),
        driver("Chong Kai Xiang", "Hyundai Staria", "JQA 2207", 0.0, false, false, 1.4927, 103.7414, 2, Verification.PENDING),
    )

    private fun driver(
        name: String, vehicle: String, plate: String, rating: Double, online: Boolean, onTrip: Boolean,
        lat: Double, lng: Double, companyIndex: Int, verification: Verification = Verification.VERIFIED,
    ) = Driver(
        GoluxId.generate(Kind.DRIVER), name, "+60 1${(10_000_000..99_999_999).random()}",
        companies[companyIndex].id, vehicle, plate, rating, online, onTrip, lat, lng, verification,
    )

    // The signed-in account for each role (demo).
    val me get() = customers[0]
    val meDriver get() = drivers[0]
    val meCompany get() = companies[0]

    // ---- Orders ---------------------------------------------------------------------------
    val orders = mutableStateListOf<Order>().apply {
        fun o(c: Int, d: Int?, t: ServiceType, from: String, to: String, inHours: Double, pax: Int, price: Double, s: OrderStatus, co: Int = 0) =
            Order(GoluxId.generate(Kind.ORDER), customers[c].id, companies[co].id, d?.let { drivers[it].id }, t, from, to,
                now + (inHours * HOUR).toLong(), pax, price, s)
        add(o(0, null, ServiceType.AIRPORT, "KLIA Terminal 1", "Four Seasons Hotel KL", 1.5, 2, 168.0, OrderStatus.PENDING))
        add(o(1, null, ServiceType.CHARTER, "The Ritz-Carlton KL", "Genting Highlands", 3.0, 4, 520.0, OrderStatus.PENDING))
        add(o(2, 0, ServiceType.ATTRACTION, "Bukit Bintang", "Batu Caves", 0.5, 3, 230.0, OrderStatus.ACCEPTED))
        add(o(3, 1, ServiceType.AIRPORT, "Mandarin Oriental KL", "KLIA Terminal 1", -0.3, 1, 158.0, OrderStatus.ONGOING))
        add(o(0, 0, ServiceType.INTERCITY, "Kuala Lumpur", "Melaka", -5.0, 2, 420.0, OrderStatus.COMPLETED))
        add(o(1, 0, ServiceType.AIRPORT, "KLIA2", "Pavilion Residences", -50.0, 2, 148.0, OrderStatus.COMPLETED))
        add(o(2, 2, ServiceType.CHARTER, "Mid Valley", "Putrajaya", -75.0, 4, 380.0, OrderStatus.COMPLETED))
        add(o(3, null, ServiceType.AIRPORT, "Sunway Pyramid", "KLIA Terminal 1", -100.0, 1, 138.0, OrderStatus.CANCELLED))
        add(o(0, 4, ServiceType.ATTRACTION, "Penang Airport", "George Town", 48.0, 2, 260.0, OrderStatus.ACCEPTED, co = 1))
        add(o(1, 4, ServiceType.ATTRACTION, "Gurney Drive", "Penang Hill", -30.0, 2, 210.0, OrderStatus.COMPLETED, co = 1))
    }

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

    // ---- Driver ---------------------------------------------------------------------------
    var driverOnline by mutableStateOf(true)

    val driverRequests get() = orders.filter {
        it.status == OrderStatus.PENDING && it.driverId == null && it.companyId == meDriver.companyId
    }
    val driverOrders get() = orders.filter { it.driverId == meDriver.id }

    fun accept(orderId: String) = update(orderId) { it.copy(driverId = meDriver.id, status = OrderStatus.ACCEPTED) }
    fun decline(orderId: String) { declined.add(orderId) }
    private val declined = mutableStateListOf<String>()
    val visibleDriverRequests get() = driverRequests.filter { it.id !in declined }

    fun startTrip(orderId: String) = update(orderId) { it.copy(status = OrderStatus.ONGOING) }

    fun completeTrip(orderId: String) {
        update(orderId) { it.copy(status = OrderStatus.COMPLETED) }
        order(orderId)?.let {
            transactions.add(0, Transaction(txId(), TxType.INCOME, it.price * 0.8, System.currentTimeMillis(), it.id))
        }
    }

    fun cancel(orderId: String) = update(orderId) { it.copy(status = OrderStatus.CANCELLED) }

    // ---- Finance (driver) -------------------------------------------------------------------
    private var txSeq = 1000
    private fun txId() = "TX${txSeq++}"

    val transactions = mutableStateListOf(
        Transaction(txId(), TxType.INCOME, 336.0, now - 4 * HOUR, orders[4].id),
        Transaction(txId(), TxType.BONUS, 50.0, now - 30 * HOUR, null),
        Transaction(txId(), TxType.INCOME, 118.4, now - 50 * HOUR, orders[5].id),
        Transaction(txId(), TxType.WITHDRAW, -800.0, now - 72 * HOUR, null),
        Transaction(txId(), TxType.INCOME, 204.0, now - 96 * HOUR, null),
        Transaction(txId(), TxType.INCOME, 176.0, now - 120 * HOUR, null),
    )
    val balance get() = 1_284.60 + transactions.take(transactions.size - 6).sumOf { it.amount }

    fun withdraw(amount: Double) {
        transactions.add(0, Transaction(txId(), TxType.WITHDRAW, -amount, System.currentTimeMillis(), null))
    }

    // ---- Company --------------------------------------------------------------------------
    val companyOrders get() = orders.filter { it.companyId == meCompany.id }
    val companyDrivers get() = drivers.filter { it.companyId == meCompany.id }

    fun assign(orderId: String, driverId: String) =
        update(orderId) { it.copy(driverId = driverId, status = OrderStatus.ACCEPTED) }

    // ---- Customer -------------------------------------------------------------------------
    val customerOrders get() = orders.filter { it.customerId == me.id }

    fun book(type: ServiceType, pickup: String, dropoff: String, inHours: Double, pax: Int, price: Double): Order {
        val order = Order(
            GoluxId.generate(Kind.ORDER), me.id, meCompany.id, null, type, pickup, dropoff,
            System.currentTimeMillis() + (inHours * HOUR).toLong(), pax, price, OrderStatus.PENDING,
        )
        orders.add(0, order)
        return order
    }

    val attractions = listOf(
        Attraction("petronas", R.string.att_petronas, R.string.att_petronas_desc, R.string.region_kl, 120, 3, 4.8, 0xFF1C2B4A to 0xFF5B7DB1),
        Attraction("batu", R.string.att_batu, R.string.att_batu_desc, R.string.region_selangor, 90, 3, 4.7, 0xFF2E7D5B to 0xFFE0B84F),
        Attraction("genting", R.string.att_genting, R.string.att_genting_desc, R.string.region_pahang, 260, 8, 4.6, 0xFF3A4E7A to 0xFFB5C7E3),
        Attraction("georgetown", R.string.att_georgetown, R.string.att_georgetown_desc, R.string.region_penang, 150, 5, 4.8, 0xFFB5523B to 0xFFF0C27B),
        Attraction("skybridge", R.string.att_skybridge, R.string.att_skybridge_desc, R.string.region_kedah, 180, 4, 4.9, 0xFF0F5C6E to 0xFF7FD1C7),
        Attraction("melaka", R.string.att_melaka, R.string.att_melaka_desc, R.string.region_melaka, 320, 9, 4.7, 0xFF8E2B2B to 0xFFE58B6B),
        Attraction("cameron", R.string.att_cameron, R.string.att_cameron_desc, R.string.region_pahang, 360, 10, 4.7, 0xFF2F5D34 to 0xFFA9D18E),
    )

    // ---- Admin ----------------------------------------------------------------------------
    fun setVerification(id: String, v: Verification) {
        drivers.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { drivers[it] = drivers[it].copy(verification = v) }
        companies.indexOfFirst { it.id == id }.takeIf { it >= 0 }?.let { companies[it] = companies[it].copy(verification = v) }
    }

    val pendingReviews get() =
        drivers.count { it.verification == Verification.PENDING } + companies.count { it.verification == Verification.PENDING }

    // ---- Messages -------------------------------------------------------------------------
    fun conversations(role: Role): List<Conversation> {
        val sys = { id: String, preview: Int, arg: String?, ago: Double, unread: Int ->
            Conversation(id, null, R.string.msg_system, null, preview, arg, now - (ago * HOUR).toLong(), unread, true)
        }
        val person = { id: String, name: String, personId: String, preview: Int, arg: String?, ago: Double, unread: Int ->
            Conversation(id, name, null, personId, preview, arg, now - (ago * HOUR).toLong(), unread, false)
        }
        return when (role) {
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
    }

    val chats = mutableStateMapOf<String, List<ChatMessage>>()

    fun send(conversationId: String, text: String) {
        chats[conversationId] = chats[conversationId].orEmpty() + ChatMessage(true, text, System.currentTimeMillis())
    }
}
