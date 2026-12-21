package com.golux.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.GoluxStore
import com.golux.app.core.Order
import com.golux.app.core.OrderStatus
import com.golux.app.core.Role
import com.golux.app.ui.LocalNav
import com.golux.app.ui.LocalRole
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.KeyValue
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.StatusPill
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

@Composable
fun OrderDetailScreen(orderId: String) {
    val nav = LocalNav.current
    val role = LocalRole.current
    val order = GoluxStore.order(orderId) ?: return
    var assigning by remember { mutableStateOf(false) }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.order_detail), onBack = nav::pop)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(order.type.title), style = G.headline, modifier = Modifier.weight(1f))
                    StatusPill(order.status)
                }
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.order_id), style = G.footnote, modifier = Modifier.weight(1f))
                    IdChip(order.id)
                }
                Spacer(Modifier.height(18.dp))
                RouteLine(order.pickup, order.dropoff)
            }
            Card {
                KeyValue(stringResource(R.string.time), dateTime(order.timeMillis))
                KeyValue(stringResource(R.string.vehicle_class), stringResource(order.vehicle.title))
                KeyValue(stringResource(R.string.passengers), "${order.passengers}")
                KeyValue(stringResource(R.string.price), money(order.price))
                order.payment?.let { KeyValue(stringResource(R.string.payment_method), "${stringResource(it.title)} · ${stringResource(R.string.paid_demo)}") }
            }
            PartyCard(stringResource(R.string.role_customer), GoluxStore.customer(order.customerId)?.name, order.customerId)
            val driver = GoluxStore.driver(order.driverId)
            if (driver != null) PartyCard(stringResource(R.string.role_driver), driver.name, driver.id, "${driver.vehicle} · ${driver.plate}")
            else Card { Row { Text(stringResource(R.string.role_driver), style = G.footnote, modifier = Modifier.weight(1f)); Pill(stringResource(R.string.unassigned), G.orange) } }
            if (role == Role.ADMIN) PartyCard(stringResource(R.string.role_company), GoluxStore.company(order.companyId)?.name, order.companyId)
        }
        Actions(order, role, onAssign = { assigning = true })
    }
    if (assigning) AssignSheet(order) { assigning = false }
}

@Composable
private fun PartyCard(label: String, name: String?, id: String, detail: String? = null) {
    Card {
        Text(label, style = G.footnote)
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(name ?: "?", 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(name ?: "—", style = G.body.copy(fontWeight = FontWeight.SemiBold))
                if (detail != null) Text(detail, style = G.footnote)
            }
            IdChip(id)
        }
    }
}

@Composable
private fun Actions(order: Order, role: Role, onAssign: () -> Unit) {
    val nav = LocalNav.current
    val buttons = mutableListOf<@Composable (Modifier) -> Unit>()
    when (role) {
        Role.DRIVER -> when {
            order.status == OrderStatus.PENDING && order.driverId == null -> {
                buttons += { m -> CapsuleButton(stringResource(R.string.decline), { GoluxStore.decline(order.id); nav.pop() }, m, CapsuleStyle.Secondary) }
                buttons += { m -> CapsuleButton(stringResource(R.string.accept), { GoluxStore.accept(order.id) }, m) }
            }
            order.status == OrderStatus.ACCEPTED -> buttons += { m -> CapsuleButton(stringResource(R.string.start_trip), { GoluxStore.startTrip(order.id) }, m) }
            order.status == OrderStatus.ONGOING -> buttons += { m -> CapsuleButton(stringResource(R.string.complete_trip), { GoluxStore.completeTrip(order.id) }, m) }
        }
        Role.COMPANY -> if (order.status == OrderStatus.PENDING) {
            buttons += { m -> CapsuleButton(stringResource(R.string.assign_driver), onAssign, m) }
        }
        Role.CUSTOMER, Role.ADMIN -> if (order.status == OrderStatus.PENDING || order.status == OrderStatus.ACCEPTED) {
            buttons += { m -> CapsuleButton(stringResource(R.string.cancel_order), { GoluxStore.cancel(order.id) }, m, CapsuleStyle.Destructive) }
        }
    }
    if (buttons.isEmpty()) return
    Row(
        Modifier.fillMaxWidth().background(G.background).navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) { buttons.forEach { it(Modifier.weight(1f)) } }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssignSheet(order: Order, onDismiss: () -> Unit) {
    val candidates = GoluxStore.drivers.filter { it.companyId == order.companyId && it.online && !it.onTrip }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(stringResource(R.string.assign_driver), style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            Spacer(Modifier.height(16.dp))
            if (candidates.isEmpty()) com.golux.app.ui.components.EmptyState()
            Card(padding = androidx.compose.foundation.layout.PaddingValues(0.dp)) {
                candidates.forEachIndexed { i, d ->
                    Row(
                        Modifier.fillMaxWidth().clickable { GoluxStore.assign(order.id, d.id); onDismiss() }.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Avatar(d.name, 40.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(d.name, style = G.body.copy(fontWeight = FontWeight.SemiBold))
                            Text("${d.vehicle} · ★ ${d.rating}", style = G.footnote)
                        }
                        Text(d.id, style = G.caption)
                    }
                    if (i < candidates.lastIndex) HorizontalDivider(Modifier.padding(start = 68.dp), 0.5.dp, G.separator)
                }
            }
        }
    }
}
