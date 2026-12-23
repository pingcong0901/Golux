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
    ARRIVED(R.string.status_arrived),
    ONGOING(R.string.status_ongoing),
    COMPLETED(R.string.status_completed),
    CANCELLED(R.string.status_cancelled);

    val isActive get() = this == PENDING || this == ACCEPTED || this == ARRIVED || this == ONGOING

    /** Driver is assigned and the trip has not finished (customer can contact the driver). */
    val hasDriverEnRoute get() = this == ACCEPTED || this == ARRIVED || this == ONGOING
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

data class Customer(val id: String, val name: String, val phone: String, val email: String = "", val suspended: Boolean = false)

data class Admin(val id: String, val name: String, val phone: String)

data class Company(
    val id: String,
    val name: String,
    val city: String,
    val verification: Verification,
    val phone: String = "",
    val contact: String = "",
    val ssmNo: String = "",
    val suspended: Boolean = false,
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
    val icNo: String = "",
    val licenseNo: String = "",
    val ratingCount: Int = 0,
    val suspended: Boolean = false,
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
    /** Index into [CancelReason] when the order was cancelled with a reason. */
    val cancelReason: CancelReason? = null,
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
    /** e.g. the bank account a withdrawal went to. */
    val note: String? = null,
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
    /** Free-text preview (platform announcements); takes precedence over [previewRes]. */
    val previewText: String? = null,
)

enum class CancelReason(@StringRes val title: Int) {
    PLANS_CHANGED(R.string.cancel_r1), WAITED_TOO_LONG(R.string.cancel_r2),
    WRONG_DETAILS(R.string.cancel_r3), OTHER(R.string.cancel_r4),
}

enum class ReviewTag(@StringRes val title: Int) {
    CLEAN(R.string.tag_clean), PUNCTUAL(R.string.tag_punctual), POLITE(R.string.tag_polite), SAFE(R.string.tag_safe),
}

/** A customer's rating of a finished trip; visible to the driver (我的评价) and in the order. */
data class Review(
    val orderId: String,
    val customerId: String,
    val driverId: String,
    val stars: Int,
    val tags: List<ReviewTag>,
    val comment: String,
    val timeMillis: Long,
)

enum class PlaceKind(@StringRes val title: Int) { HOME(R.string.place_home), WORK(R.string.place_work), OTHER(R.string.place_other) }

data class SavedPlace(val id: String, val ownerId: String, val kind: PlaceKind, val label: String, val address: String)

data class BankAccount(val id: String, val ownerId: String, val bank: String, val last4: String)

enum class DocType(@StringRes val title: Int) {
    LICENSE(R.string.doc_license), PSV(R.string.doc_psv), INSURANCE(R.string.doc_insurance), ROAD_TAX(R.string.doc_roadtax),
}

data class DriverDocument(val type: DocType, val number: String, val expiryMillis: Long, val updatePending: Boolean = false)

/** A settled payout to the company (demo history). */
data class Settlement(val week: Int, val amount: Double, val timeMillis: Long)

/**
 * A system notice in the 讯息 tab. Targets a role, and optionally one account of that role.
 * Event notices use string resources; platform announcements carry free text.
 */
data class Notice(
    val id: String,
    val role: Role,
    val accountId: String?,
    @StringRes val textRes: Int?,
    val arg: String?,
    val title: String?,
    val body: String?,
    val timeMillis: Long,
)
