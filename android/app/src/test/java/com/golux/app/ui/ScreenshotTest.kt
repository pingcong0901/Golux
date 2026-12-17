package com.golux.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.ui.admin.AdminHome
import com.golux.app.ui.admin.AdminUsers
import com.golux.app.ui.common.BookingScreen
import com.golux.app.ui.common.MessagesScreen
import com.golux.app.ui.common.OrderDetailScreen
import com.golux.app.ui.common.ProfileScreen
import com.golux.app.ui.company.CompanyHome
import com.golux.app.ui.customer.CustomerAttractions
import com.golux.app.ui.customer.CustomerHome
import com.golux.app.ui.customer.CustomerTrips
import com.golux.app.ui.driver.DriverFinance
import com.golux.app.ui.driver.DriverHome
import com.golux.app.ui.driver.DriverOrders
import com.golux.app.ui.theme.G
import com.golux.app.ui.theme.GoluxTheme
import org.junit.Rule
import org.junit.Test

/** Renders key screens on the JVM (no emulator needed): ./gradlew :app:recordPaparazziDebug */
class ScreenshotTest {
    @get:Rule
    val paparazzi = Paparazzi(deviceConfig = DeviceConfig.PIXEL_6.copy(locale = "zh-rCN"), maxPercentDifference = 0.1)

    private fun shot(role: Role, name: String, content: @Composable () -> Unit) = paparazzi.snapshot(name) {
        GoluxTheme {
            CompositionLocalProvider(LocalRole provides role, LocalNav provides Navigator()) {
                Box(Modifier.fillMaxSize().background(G.background)) { content() }
            }
        }
    }

    @Test fun welcome() = paparazzi.snapshot("welcome") { GoluxTheme { WelcomeScreen() } }
    @Test fun customerShell() = paparazzi.snapshot("customer_shell") { GoluxTheme { RoleShell(Role.CUSTOMER) } }
    @Test fun driverHome() = shot(Role.DRIVER, "driver_home") { DriverHome() }
    @Test fun driverOrders() = shot(Role.DRIVER, "driver_orders") { DriverOrders() }
    @Test fun driverFinance() = shot(Role.DRIVER, "driver_finance") { DriverFinance() }
    @Test fun companyHome() = shot(Role.COMPANY, "company_home") { CompanyHome() }
    @Test fun customerHome() = shot(Role.CUSTOMER, "customer_home") { CustomerHome() }
    @Test fun customerAttractions() = shot(Role.CUSTOMER, "customer_attractions") { CustomerAttractions() }
    @Test fun customerTrips() = shot(Role.CUSTOMER, "customer_trips") { CustomerTrips() }
    @Test fun booking() = shot(Role.CUSTOMER, "booking") { BookingScreen(0, null) }
    @Test fun adminHome() = shot(Role.ADMIN, "admin_home") { AdminHome() }
    @Test fun adminUsers() = shot(Role.ADMIN, "admin_users") { AdminUsers() }
    @Test fun messages() = shot(Role.DRIVER, "messages") { MessagesScreen() }
    @Test fun profile() = shot(Role.DRIVER, "profile") { ProfileScreen() }
    @Test fun orderDetail() = shot(Role.DRIVER, "order_detail") { OrderDetailScreen(GoluxStore.orders[0].id) }
}
