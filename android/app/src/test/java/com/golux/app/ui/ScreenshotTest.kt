package com.golux.app.ui

import com.golux.app.ui.auth.OtpPreview
import com.golux.app.ui.auth.RegisterPreview
import com.golux.app.ui.auth.ReviewStatusScreen
import com.golux.app.ui.common.EditProfileScreen
import com.golux.app.ui.common.SavedPlacesScreen
import com.golux.app.ui.driver.BankAccountsScreen
import com.golux.app.ui.driver.DriverReviewsScreen
import com.golux.app.ui.driver.DocumentsScreen
import com.golux.app.ui.company.CompanyDriversScreen
import com.golux.app.ui.company.CompanyDriverDetailScreen
import com.golux.app.ui.company.CompanyRevenueScreen
import com.golux.app.ui.admin.UserDetailScreen
import com.golux.app.ui.admin.AnnouncementScreen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.golux.app.R
import com.golux.app.core.ChatMessage
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.ui.admin.AdminHome
import com.golux.app.ui.admin.AdminOrders
import com.golux.app.ui.admin.AdminUsers
import com.golux.app.ui.common.AttractionDetailScreen
import com.golux.app.ui.common.BookingScreen
import com.golux.app.ui.common.ChatScreen
import com.golux.app.ui.common.MeInfoScreen
import com.golux.app.ui.common.MePage
import com.golux.app.ui.common.MessagesScreen
import com.golux.app.ui.common.OrderDetailScreen
import com.golux.app.ui.common.ProfileScreen
import com.golux.app.ui.common.STEP_DONE
import com.golux.app.ui.common.STEP_PAY
import com.golux.app.ui.company.CompanyHome
import com.golux.app.ui.company.CompanyLocation
import com.golux.app.ui.company.CompanyOrders
import com.golux.app.ui.customer.CustomerAttractions
import com.golux.app.ui.customer.CustomerHome
import com.golux.app.ui.customer.CustomerTrips
import com.golux.app.ui.driver.DriverFinance
import com.golux.app.ui.driver.DriverHome
import com.golux.app.ui.driver.DriverOrders
import com.golux.app.ui.theme.G
import com.golux.app.ui.theme.GoluxTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.Parameterized

/**
 * Renders the demo screens on the JVM (no emulator needed): ./gradlew :app:recordPaparazziDebug
 * Chinese renders every screen; English and Malay render a representative set, Malay also on a
 * small 360dp-wide phone to catch long-text overflow. Copy results to docs/screenshots/.
 */
abstract class ScreenshotBase(device: DeviceConfig) {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = device, maxPercentDifference = 0.1)

    @Before fun resetData() = GoluxStore.resetDemo()

    protected fun shot(role: Role, name: String, content: @Composable () -> Unit) = paparazzi.snapshot(name) {
        GoluxTheme {
            CompositionLocalProvider(LocalRole provides role, LocalNav provides Navigator()) {
                Box(Modifier.fillMaxSize().background(G.background)) { content() }
            }
        }
    }

    protected fun chatWithReply() {
        GoluxStore.chats["c1"] = listOf(
            ChatMessage(true, "Hi Ahmad, I'm at Door 4.", System.currentTimeMillis()),
            ChatMessage(false, "", System.currentTimeMillis(), R.string.reply_2),
        )
    }
}

class ScreenshotTest : ScreenshotBase(DeviceConfig.PIXEL_6.copy(locale = "zh-rCN")) {
    // GOLUX-FE-001
    @Test fun otp() = paparazzi.snapshot("auth_otp") { GoluxTheme { OtpPreview() } }
    @Test fun register() = paparazzi.snapshot("auth_register") { GoluxTheme { RegisterPreview() } }
    @Test fun reviewPending() {
        val d = GoluxStore.drivers.last()
        paparazzi.snapshot("auth_review_pending") { GoluxTheme { ReviewStatusScreen(Role.DRIVER, d.id, GoluxStore.Gate.PENDING) } }
    }
    @Test fun customerProfile() = shot(Role.CUSTOMER, "customer_profile") { ProfileScreen() }
    @Test fun editProfile() = shot(Role.CUSTOMER, "edit_profile") { EditProfileScreen() }
    @Test fun savedPlaces() = shot(Role.CUSTOMER, "saved_places") { SavedPlacesScreen() }
    @Test fun orderArrived() {
        GoluxStore.arrive(GoluxStore.orders[2].id)
        shot(Role.CUSTOMER, "customer_order_arrived") { OrderDetailScreen(GoluxStore.orders[2].id) }
    }
    @Test fun orderCompletedRated() = shot(Role.CUSTOMER, "customer_order_rated") { OrderDetailScreen(GoluxStore.orders[4].id) }
    @Test fun orderCancelled() = shot(Role.CUSTOMER, "customer_order_cancelled") { OrderDetailScreen(GoluxStore.orders[7].id) }
    @Test fun driverTrip() = shot(Role.DRIVER, "driver_trip_accepted") { OrderDetailScreen(GoluxStore.orders[2].id) }
    @Test fun bankAccounts() = shot(Role.DRIVER, "driver_bank_accounts") { BankAccountsScreen() }
    @Test fun driverReviews() = shot(Role.DRIVER, "driver_reviews") { DriverReviewsScreen() }
    @Test fun documents() = shot(Role.DRIVER, "driver_documents") { DocumentsScreen() }
    @Test fun companyDrivers() = shot(Role.COMPANY, "company_drivers") { CompanyDriversScreen() }
    @Test fun companyDriverDetail() = shot(Role.COMPANY, "company_driver_detail") { CompanyDriverDetailScreen(GoluxStore.drivers[0].id) }
    @Test fun companyRevenue() = shot(Role.COMPANY, "company_revenue") { CompanyRevenueScreen() }
    @Test fun companyProfile() = shot(Role.COMPANY, "company_profile") { ProfileScreen() }
    @Test fun userDetail() = shot(Role.ADMIN, "admin_user_detail") { UserDetailScreen(GoluxStore.drivers.last().id) }
    @Test fun announcement() = shot(Role.ADMIN, "admin_announcement") { AnnouncementScreen() }
    @Test fun messagesWithNotices() {
        GoluxStore.publish("Chinese New Year", "Holiday surcharge applies from 28 Jan.", null)
        shot(Role.CUSTOMER, "customer_messages") { MessagesScreen() }
    }
    @Test fun welcome() = paparazzi.snapshot("welcome") { GoluxTheme { WelcomeScreen() } }
    @Test fun customerShell() = paparazzi.snapshot("customer_shell") { GoluxTheme { RoleShell(Role.CUSTOMER) } }
    @Test fun customerHome() = shot(Role.CUSTOMER, "customer_home") { CustomerHome() }
    @Test fun customerAttractions() = shot(Role.CUSTOMER, "customer_attractions") { CustomerAttractions() }
    @Test fun attractionDetail() = shot(Role.CUSTOMER, "attraction_detail") { AttractionDetailScreen("georgetown") }
    @Test fun booking() = shot(Role.CUSTOMER, "booking") { BookingScreen(0, null) }
    @Test fun bookingPay() = shot(Role.CUSTOMER, "booking_pay") { BookingScreen(0, null, STEP_PAY) }
    @Test fun bookingDone() = shot(Role.CUSTOMER, "booking_done") { BookingScreen(0, null, STEP_DONE) }
    @Test fun customerTrips() = shot(Role.CUSTOMER, "customer_trips") { CustomerTrips() }
    @Test fun customerOrderDetail() = shot(Role.CUSTOMER, "customer_order_detail") { OrderDetailScreen(GoluxStore.orders[0].id) }
    @Test fun chat() { chatWithReply(); shot(Role.CUSTOMER, "chat") { ChatScreen("c1", GoluxStore.drivers[0].name) } }
    @Test fun companyHome() = shot(Role.COMPANY, "company_home") { CompanyHome() }
    @Test fun companyOrders() = shot(Role.COMPANY, "company_orders") { CompanyOrders() }
    @Test fun companyLocation() = shot(Role.COMPANY, "company_location") { CompanyLocation() }
    @Test fun driverHome() = shot(Role.DRIVER, "driver_home") { DriverHome() }
    @Test fun driverOrders() = shot(Role.DRIVER, "driver_orders") { DriverOrders() }
    @Test fun orderDetail() = shot(Role.DRIVER, "order_detail") { OrderDetailScreen(GoluxStore.orders[0].id) }
    @Test fun driverFinance() = shot(Role.DRIVER, "driver_finance") { DriverFinance() }
    @Test fun adminHome() = shot(Role.ADMIN, "admin_home") { AdminHome() }
    @Test fun adminOrders() = shot(Role.ADMIN, "admin_orders") { AdminOrders() }
    @Test fun adminUsers() = shot(Role.ADMIN, "admin_users") { AdminUsers() }
    @Test fun messages() = shot(Role.DRIVER, "messages") { MessagesScreen() }
    @Test fun profile() = shot(Role.DRIVER, "profile") { ProfileScreen() }
    @Test fun meNotifications() = shot(Role.CUSTOMER, "me_notifications") { MeInfoScreen(MePage.NOTIFICATIONS) }
    @Test fun mePrivacy() = shot(Role.CUSTOMER, "me_privacy") { MeInfoScreen(MePage.PRIVACY) }
    @Test fun meHelp() = shot(Role.CUSTOMER, "me_help") { MeInfoScreen(MePage.HELP) }
    @Test fun meAbout() = shot(Role.CUSTOMER, "me_about") { MeInfoScreen(MePage.ABOUT) }
}

/** Representative pages in English and Malay (Malay also on a small phone). */
@RunWith(Parameterized::class)
class LocaleScreenshotTest(private val tag: String, device: DeviceConfig) : ScreenshotBase(device) {
    companion object {
        @JvmStatic
        @Parameterized.Parameters(name = "{0}")
        fun devices() = listOf(
            arrayOf("en", DeviceConfig.PIXEL_6.copy(locale = "en")),
            arrayOf("ms", DeviceConfig.PIXEL_6.copy(locale = "ms")),
            arrayOf("ms_small", DeviceConfig.NEXUS_5.copy(locale = "ms")),
        )
    }

    @Test fun welcome() = paparazzi.snapshot("${tag}_welcome") { GoluxTheme { WelcomeScreen() } }
    @Test fun customerHome() = shot(Role.CUSTOMER, "${tag}_customer_home") { CustomerHome() }
    @Test fun booking() = shot(Role.CUSTOMER, "${tag}_booking") { BookingScreen(0, null) }
    @Test fun bookingPay() = shot(Role.CUSTOMER, "${tag}_booking_pay") { BookingScreen(0, null, STEP_PAY) }
    @Test fun orderDetail() = shot(Role.CUSTOMER, "${tag}_order_detail") { OrderDetailScreen(GoluxStore.orders[0].id) }
    @Test fun chat() { chatWithReply(); shot(Role.CUSTOMER, "${tag}_chat") { ChatScreen("c1", GoluxStore.drivers[0].name) } }
    @Test fun companyLocation() = shot(Role.COMPANY, "${tag}_company_location") { CompanyLocation() }
    @Test fun driverHome() = shot(Role.DRIVER, "${tag}_driver_home") { DriverHome() }
    @Test fun driverFinance() = shot(Role.DRIVER, "${tag}_driver_finance") { DriverFinance() }
    @Test fun adminHome() = shot(Role.ADMIN, "${tag}_admin_home") { AdminHome() }
    @Test fun adminUsers() = shot(Role.ADMIN, "${tag}_admin_users") { AdminUsers() }
    @Test fun profile() = shot(Role.CUSTOMER, "${tag}_profile") { ProfileScreen() }
    @Test fun meHelp() = shot(Role.CUSTOMER, "${tag}_me_help") { MeInfoScreen(MePage.HELP) }
    @Test fun register() = paparazzi.snapshot("${tag}_auth_register") { GoluxTheme { RegisterPreview() } }
    @Test fun otp() = paparazzi.snapshot("${tag}_auth_otp") { GoluxTheme { OtpPreview() } }
    @Test fun driverTrip() = shot(Role.DRIVER, "${tag}_driver_trip") { OrderDetailScreen(GoluxStore.orders[2].id) }
    @Test fun companyRevenue() = shot(Role.COMPANY, "${tag}_company_revenue") { CompanyRevenueScreen() }
    @Test fun documents() = shot(Role.DRIVER, "${tag}_driver_documents") { DocumentsScreen() }
    @Test fun userDetail() = shot(Role.ADMIN, "${tag}_admin_user_detail") { UserDetailScreen(GoluxStore.drivers[0].id) }
}
