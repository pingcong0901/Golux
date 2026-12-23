package com.golux.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Luggage
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.AppLanguage
import com.golux.app.R
import com.golux.app.Session
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.ui.auth.AuthFlow
import com.golux.app.ui.auth.ReviewStatusScreen
import com.golux.app.ui.admin.AnnouncementScreen
import com.golux.app.ui.admin.UserDetailScreen
import com.golux.app.ui.common.EditProfileScreen
import com.golux.app.ui.common.SavedPlacesScreen
import com.golux.app.ui.company.CompanyDriverDetailScreen
import com.golux.app.ui.company.CompanyDriversScreen
import com.golux.app.ui.company.CompanyRevenueScreen
import com.golux.app.ui.driver.BankAccountsScreen
import com.golux.app.ui.driver.DocumentsScreen
import com.golux.app.ui.driver.DriverReviewsScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.widthIn
import com.golux.app.ui.admin.AdminHome
import com.golux.app.ui.admin.AdminOrders
import com.golux.app.ui.admin.AdminUsers
import com.golux.app.ui.common.AttractionDetailScreen
import com.golux.app.ui.common.BookingScreen
import com.golux.app.ui.common.ChatScreen
import com.golux.app.ui.common.MessagesScreen
import com.golux.app.ui.common.OrderDetailScreen
import com.golux.app.ui.common.MeInfoScreen
import com.golux.app.ui.common.MePage
import com.golux.app.ui.common.ProfileScreen
import com.golux.app.ui.company.CompanyHome
import com.golux.app.ui.company.CompanyLocation
import com.golux.app.ui.company.CompanyOrders
import com.golux.app.ui.common.DemoNote
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.customer.CustomerAttractions
import com.golux.app.ui.customer.CustomerHome
import com.golux.app.ui.customer.CustomerTrips
import com.golux.app.ui.driver.DriverFinance
import com.golux.app.ui.driver.DriverHome
import com.golux.app.ui.driver.DriverOrders
import com.golux.app.ui.theme.G

// ---------------------------------------------------------------------------------------------
// Navigation: a tiny push/pop stack on top of the tab bar (like UINavigationController).
// ---------------------------------------------------------------------------------------------

sealed interface Route {
    data class OrderDetail(val orderId: String) : Route
    data class Chat(val conversationId: String, val title: String) : Route
    data class AttractionDetail(val key: String) : Route
    data class Booking(val serviceIndex: Int, val attractionKey: String? = null) : Route
    /** 「我」页的演示内容页：通知 / 隐私 / 帮助 / 关于。 */
    data class InfoPage(val page: MePage) : Route
    data object EditProfile : Route
    data object SavedPlaces : Route
    data object BankAccounts : Route
    data object Reviews : Route
    data object Documents : Route
    data object Drivers : Route
    data class DriverDetail(val driverId: String) : Route
    data object Revenue : Route
    data class UserDetail(val id: String) : Route
    data object Announcement : Route
}

class Navigator {
    val stack = mutableStateListOf<Route>()
    fun push(r: Route) { stack.add(r) }
    fun pop() { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
}

val LocalNav = staticCompositionLocalOf { Navigator() }
val LocalRole = staticCompositionLocalOf { Role.CUSTOMER }

@Composable
fun RootScreen() {
    val role = Session.role
    AnimatedContent(role, transitionSpec = { fadeIn() togetherWith fadeOut() }, label = "root") { r ->
        if (r == null) WelcomeScreen() else SignedIn(r)
    }
}

@Composable
private fun SignedIn(role: Role) {
    val id = Session.accountId ?: GoluxStore.demoAccount(role).id
    when (val gate = GoluxStore.gate(role, id)) {
        GoluxStore.Gate.OK -> RoleShell(role)
        GoluxStore.Gate.MISSING -> LaunchedEffect(id) { Session.signOut() }
        else -> ReviewStatusScreen(role, id, gate)
    }
}

// ---------------------------------------------------------------------------------------------
// Welcome / role selection
// ---------------------------------------------------------------------------------------------

/** Entry point when signed out: phone login (with one-tap demo accounts). */
@Composable
fun WelcomeScreen() = AuthFlow()

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LanguageSheet(onDismiss: () -> Unit) {
    val current = AppLanguage.current()
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.language), style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(16.dp))
            Column(Modifier.clip(G.cardShape).background(G.fill)) {
                AppLanguage.entries.forEachIndexed { i, lang ->
                    Row(
                        Modifier.fillMaxWidth().clickable { onDismiss(); AppLanguage.set(lang) }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(lang.label, style = G.body, modifier = Modifier.weight(1f))
                        if (lang == current) Icon(Icons.Rounded.Check, null, tint = G.label)
                    }
                    if (i < AppLanguage.entries.lastIndex) HorizontalDivider(Modifier.padding(start = 16.dp), 0.5.dp, G.separator)
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------------------------
// Five-tab shell per role
// ---------------------------------------------------------------------------------------------

private data class Tab(val title: Int, val icon: ImageVector, val content: @Composable () -> Unit)

private fun tabsFor(role: Role): List<Tab> {
    val messages = Tab(R.string.tab_messages, Icons.Rounded.ChatBubble) { MessagesScreen() }
    val me = Tab(R.string.tab_me, Icons.Rounded.Badge) { ProfileScreen() }
    return when (role) {
        Role.DRIVER -> listOf(
            Tab(R.string.tab_home, Icons.Rounded.Home) { DriverHome() }, messages,
            Tab(R.string.tab_orders, Icons.Rounded.ReceiptLong) { DriverOrders() },
            Tab(R.string.tab_finance, Icons.Rounded.AccountBalanceWallet) { DriverFinance() }, me,
        )
        Role.COMPANY -> listOf(
            Tab(R.string.tab_home, Icons.Rounded.Home) { CompanyHome() }, messages,
            Tab(R.string.tab_orders, Icons.Rounded.ReceiptLong) { CompanyOrders() },
            Tab(R.string.tab_location, Icons.Rounded.LocationOn) { CompanyLocation() }, me,
        )
        Role.CUSTOMER -> listOf(
            Tab(R.string.tab_home, Icons.Rounded.Home) { CustomerHome() }, messages,
            Tab(R.string.tab_attractions, Icons.Rounded.Explore) { CustomerAttractions() },
            Tab(R.string.tab_trips, Icons.Rounded.Luggage) { CustomerTrips() }, me,
        )
        Role.ADMIN -> listOf(
            Tab(R.string.tab_home, Icons.Rounded.Home) { AdminHome() }, messages,
            Tab(R.string.tab_orders, Icons.Rounded.ReceiptLong) { AdminOrders() },
            Tab(R.string.tab_users, Icons.Rounded.People) { AdminUsers() }, me,
        )
    }
}

@Composable
fun RoleShell(role: Role) {
    val nav = remember(role) { Navigator() }
    var tab by rememberSaveable(role) { mutableStateOf(0) }
    val tabs = remember(role) { tabsFor(role) }
    BackHandler(enabled = nav.stack.isNotEmpty()) { nav.pop() }
    BackHandler(enabled = nav.stack.isEmpty() && tab != 0) { tab = 0 }

    CompositionLocalProvider(LocalNav provides nav, LocalRole provides role) {
        Box(Modifier.fillMaxSize().background(G.background)) {
            Column(Modifier.fillMaxSize()) {
                Box(Modifier.weight(1f)) { tabs[tab].content() }
                TabBar(tabs, tab, badgeIndex = 1, badge = GoluxStore.unreadCount(role)) { tab = it }
            }
            AnimatedContent(
                targetState = nav.stack.lastOrNull() to nav.stack.size,
                transitionSpec = {
                    if (targetState.second > initialState.second) slideInHorizontally { it } togetherWith fadeOut()
                    else fadeIn() togetherWith slideOutHorizontally { it }
                },
                contentKey = { it.second },
                label = "nav",
            ) { (route, _) ->
                if (route != null) Box(Modifier.fillMaxSize().background(G.background)) { RouteContent(route) }
            }
        }
    }
}

@Composable
private fun RouteContent(route: Route) = when (route) {
    is Route.OrderDetail -> OrderDetailScreen(route.orderId)
    is Route.Chat -> ChatScreen(route.conversationId, route.title)
    is Route.AttractionDetail -> AttractionDetailScreen(route.key)
    is Route.Booking -> BookingScreen(route.serviceIndex, route.attractionKey)
    is Route.InfoPage -> MeInfoScreen(route.page)
    Route.EditProfile -> EditProfileScreen()
    Route.SavedPlaces -> SavedPlacesScreen()
    Route.BankAccounts -> BankAccountsScreen()
    Route.Reviews -> DriverReviewsScreen()
    Route.Documents -> DocumentsScreen()
    Route.Drivers -> CompanyDriversScreen()
    is Route.DriverDetail -> CompanyDriverDetailScreen(route.driverId)
    Route.Revenue -> CompanyRevenueScreen()
    is Route.UserDetail -> UserDetailScreen(route.id)
    Route.Announcement -> AnnouncementScreen()
}

@Composable
private fun TabBar(tabs: List<Tab>, selected: Int, badgeIndex: Int, badge: Int, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().background(G.background).navigationBarsPadding()) {
        HorizontalDivider(thickness = 0.5.dp, color = G.separator)
        Row(Modifier.fillMaxWidth().height(56.dp)) {
            tabs.forEachIndexed { i, t ->
                val color = if (i == selected) G.label else G.secondaryLabel.copy(alpha = 0.75f)
                Column(
                    Modifier.weight(1f).fillMaxSize()
                        .clickable(remember { MutableInteractionSource() }, null) { onSelect(i) },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box {
                        Icon(t.icon, null, tint = color, modifier = Modifier.size(24.dp))
                        if (i == badgeIndex && badge > 0) {
                            Box(
                                Modifier.align(Alignment.TopEnd).offset(x = 10.dp, y = (-4).dp).height(16.dp).widthIn(min = 16.dp)
                                    .clip(CircleShape).background(G.red).padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(if (badge > 99) "99+" else "$badge", color = G.onPrimary, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, maxLines = 1) }
                        }
                    }
                    Spacer(Modifier.height(3.dp))
                    Text(stringResource(t.title), color = color, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}
