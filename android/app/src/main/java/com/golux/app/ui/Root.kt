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
import com.golux.app.core.Role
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
        if (r == null) WelcomeScreen() else RoleShell(r)
    }
}

// ---------------------------------------------------------------------------------------------
// Welcome / role selection
// ---------------------------------------------------------------------------------------------

private val Role.icon: ImageVector get() = when (this) {
    Role.CUSTOMER -> Icons.Rounded.Person
    Role.DRIVER -> Icons.Rounded.DirectionsCar
    Role.COMPANY -> Icons.Rounded.Apartment
    Role.ADMIN -> Icons.Rounded.AdminPanelSettings
}

@Composable
fun WelcomeScreen() {
    var selected by rememberSaveable { mutableStateOf(Role.CUSTOMER) }
    var showLanguage by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(G.background).statusBarsPadding().navigationBarsPadding()) {
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp)) {
            Text("Golux", style = G.title, modifier = Modifier.align(Alignment.Center))
            CircleIconButton(Icons.Rounded.Language, { showLanguage = true }, Modifier.align(Alignment.CenterEnd), size = 36.dp, iconSize = 18.dp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(24.dp))
            Image(painterResource(R.drawable.brand_mark), null, Modifier.size(72.dp))
            Spacer(Modifier.height(24.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Golux", fontSize = 40.sp, fontWeight = FontWeight.Bold, color = G.label, letterSpacing = (-1).sp)
                Spacer(Modifier.width(10.dp))
                Pill(stringResource(R.string.demo_badge), G.gold)
            }
            Text(stringResource(R.string.welcome_tagline), style = G.body.copy(color = G.secondaryLabel))
            Spacer(Modifier.height(14.dp))
            DemoNote(stringResource(R.string.demo_notice))
            Spacer(Modifier.height(28.dp))
            Text(stringResource(R.string.choose_role), style = G.footnote)
            Spacer(Modifier.height(10.dp))
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Role.entries.forEach { r -> RoleOption(r, r == selected) { selected = r } }
            }
            Spacer(Modifier.height(24.dp))
        }
        CapsuleButton(
            stringResource(R.string.continue_btn), { Session.signIn(selected) },
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        )
    }
    if (showLanguage) LanguageSheet { showLanguage = false }
}

@Composable
private fun RoleOption(role: Role, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(G.cardShape)
            .background(if (selected) G.primary else G.fill)
            .clickable(remember { MutableInteractionSource() }, null, onClick = onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val fg = if (selected) G.onPrimary else G.label
        Box(
            Modifier.size(44.dp).clip(CircleShape).background(if (selected) G.onPrimary.copy(alpha = 0.12f) else G.background),
            contentAlignment = Alignment.Center,
        ) { Icon(role.icon, null, tint = if (selected) G.gold else G.label, modifier = Modifier.size(22.dp)) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(stringResource(role.title), color = fg, fontSize = 17.sp, fontWeight = FontWeight.SemiBold)
            Text(stringResource(role.subtitle), color = if (selected) fg.copy(alpha = 0.7f) else G.secondaryLabel, fontSize = 13.sp)
        }
        if (selected) Icon(Icons.Rounded.Check, null, tint = G.gold)
    }
}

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
                TabBar(tabs, tab) { tab = it }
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
}

@Composable
private fun TabBar(tabs: List<Tab>, selected: Int, onSelect: (Int) -> Unit) {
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
                    Icon(t.icon, null, tint = color, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(stringResource(t.title), color = color, fontSize = 10.sp, fontWeight = FontWeight.Medium, maxLines = 1)
                }
            }
        }
    }
}
