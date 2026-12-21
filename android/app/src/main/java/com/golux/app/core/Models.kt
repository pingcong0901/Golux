package com.golux.app.core

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.golux.app.R

enum class Role(@StringRes val title: Int, @StringRes val subtitle: Int, val idKind: GoluxId.Kind) {
    CUSTOMER(R.string.role_customer, R.string.role_customer_desc, GoluxId.Kind.CUSTOMER),
    DRIVER(R.string.role_driver, R.string.role_driver_desc, GoluxId.Kind.DRIVER),
    COMPANY(R.string.role_company, R.string.role_company_desc, GoluxId.Kind.COMPANY),
    ADMIN(R.string.role_admin, R.string.role_admin_desc, GoluxId.Kind.ADMIN),
}

enum class OrderStatus(@StringRes val title: Int) {
    PENDING(R.string.status_pending),
    ACCEPTED(R.string.status_accepted),
    ONGOING(R.string.status_ongoing),
    COMPLETED(R.string.status_completed),
    CANCELLED(R.string.status_cancelled);

    val isActive get() = this == PENDING || this == ACCEPTED || this == ONGOING
}

enum class ServiceType(@StringRes val title: Int) {
    AIRPORT(R.string.type_airport),
    CHARTER(R.string.type_charter),
    ATTRACTION(R.string.type_attraction),
    INTERCITY(R.string.type_intercity),
}

/** Vehicle classes offered when booking. Price = base fare × [multiplier] + extra-passenger fee. */
enum class VehicleClass(@StringRes val title: Int, val seats: Int, val multiplier: Double, val sample: String) {
    SEDAN(R.string.veh_sedan, 3, 1.0, "Mercedes-Benz S-Class"),
    MPV(R.string.veh_mpv, 6, 1.3, "Toyota Alphard"),
    VAN(R.string.veh_van, 10, 1.6, "Mercedes-Benz V-Class"),
}

/** Simulated payment methods (demo only, never charged). */
enum class PaymentMethod(@StringRes val title: Int) {
    CARD(R.string.pay_card), WALLET(R.string.pay_wallet), CASH(R.string.pay_cash)
}

enum class Verification { PENDING, VERIFIED, REJECTED }

data class Customer(val id: String, val name: String, val phone: String)

data class Admin(val id: String, val name: String)

data class Company(
    val id: String,
    val name: String,
    val city: String,
    val verification: Verification,
)

data class Driver(
    val id: String,
    val name: String,
    val phone: String,
    val companyId: String,
    val vehicle: String,
    val plate: String,
    val rating: Double,
    val online: Boolean,
    val onTrip: Boolean,
    val lat: Double,
    val lng: Double,
    val verification: Verification,
)

data class Order(
    val id: String,
    val customerId: String,
    val companyId: String,
    val driverId: String?,
    val type: ServiceType,
    val pickup: String,
    val dropoff: String,
    val timeMillis: Long,
    val passengers: Int,
    val price: Double,
    val status: OrderStatus,
    val vehicle: VehicleClass = VehicleClass.SEDAN,
    val payment: PaymentMethod? = null,
)

data class Attraction(
    val key: String,
    @StringRes val name: Int,
    @StringRes val description: Int,
    @StringRes val region: Int,
    val priceFrom: Int,
    val hours: Int,
    val rating: Double,
    /** Self-made illustration (see docs/art/README.md). */
    @DrawableRes val image: Int,
    /** Two-stop gradient shown behind the illustration while it loads / as a fallback. */
    val colors: Pair<Long, Long>,
)

enum class TxType(@StringRes val title: Int) {
    INCOME(R.string.tx_income), BONUS(R.string.tx_bonus), WITHDRAW(R.string.withdraw)
}

data class Transaction(
    val id: String,
    val type: TxType,
    val amount: Double,
    val timeMillis: Long,
    val orderId: String?,
)

/** A chat bubble. Demo auto-replies use [textRes] so they follow the current language. */
data class ChatMessage(val fromMe: Boolean, val text: String, val timeMillis: Long, @StringRes val textRes: Int? = null)

/** A conversation in the 讯息 tab. [titleRes]/[previewRes] are used for system notices. */
data class Conversation(
    val id: String,
    val title: String?,
    @StringRes val titleRes: Int?,
    val subtitleId: String?,
    @StringRes val previewRes: Int,
    val previewArg: String?,
    val timeMillis: Long,
    val unread: Int,
    val isSystem: Boolean,
)
