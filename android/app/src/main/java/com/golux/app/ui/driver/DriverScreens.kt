package com.golux.app.ui.driver

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.TextButton
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.core.GoluxStore
import com.golux.app.core.OrderStatus
import com.golux.app.core.TxType
import com.golux.app.ui.common.OrderRow
import com.golux.app.ui.common.money
import com.golux.app.ui.common.shortTime
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.SectionHeader
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.StatTile
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

// 首页 ------------------------------------------------------------------------------------------

@Composable
fun DriverHome() {
    val online = GoluxStore.driverOnline
    val mine = GoluxStore.driverOrders
    val current = mine.firstOrNull { it.status == OrderStatus.ONGOING } ?: mine.firstOrNull { it.status == OrderStatus.ACCEPTED }
    val requests = if (online) GoluxStore.visibleDriverRequests else emptyList()
    val todayIncome = GoluxStore.transactions.filter { it.type != TxType.WITHDRAW && System.currentTimeMillis() - it.timeMillis < 86_400_000 }.sumOf { it.amount }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_home))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item { OnlineSwitch(online) { GoluxStore.driverOnline = !online } }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.today_earnings), money(todayIncome), Modifier.weight(1f))
                    StatTile(stringResource(R.string.today_trips), "${mine.count { it.status == OrderStatus.COMPLETED && System.currentTimeMillis() - it.timeMillis < 86_400_000 }}", Modifier.weight(0.6f))
                    StatTile(stringResource(R.string.rating), "${GoluxStore.meDriver.rating}", Modifier.weight(0.6f), accent = G.gold)
                }
            }
            if (current != null) {
                item { SectionHeader(stringResource(R.string.current_trip)) }
                item { OrderRow(current) }
            }
            item { SectionHeader(stringResource(R.string.new_requests)) }
            if (requests.isEmpty()) item { EmptyState() }
            items(requests, key = { it.id }) { o ->
                OrderRow(o) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CapsuleButton(stringResource(R.string.decline), { GoluxStore.decline(o.id) }, Modifier.weight(1f), CapsuleStyle.Outline, height = 42.dp)
                        CapsuleButton(stringResource(R.string.accept), { GoluxStore.accept(o.id) }, Modifier.weight(1f), height = 42.dp)
                    }
                }
            }
        }
    }
}

/** Big circular go-online button, the signature control of the driver home. */
@Composable
private fun OnlineSwitch(online: Boolean, onToggle: () -> Unit) {
    val bg by animateColorAsState(if (online) G.primary else G.fill, label = "online")
    Row(
        Modifier.fillMaxWidth().clip(G.cardShape).background(bg).padding(20.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(if (online) R.string.driver_online else R.string.driver_offline),
                color = if (online) G.onPrimary else G.label, fontSize = 20.sp, fontWeight = FontWeight.SemiBold,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "${GoluxStore.meDriver.vehicle} · ${GoluxStore.meDriver.plate}",
                color = if (online) G.onPrimary.copy(alpha = 0.6f) else G.secondaryLabel, fontSize = 13.sp,
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                Modifier.size(64.dp).clip(CircleShape).background(if (online) G.gold else G.primary)
                    .clickable(onClick = onToggle),
                contentAlignment = Alignment.Center,
            ) { Icon(Icons.Rounded.PowerSettingsNew, null, tint = G.onPrimary, modifier = Modifier.size(28.dp)) }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(if (online) R.string.go_offline else R.string.go_online),
                color = if (online) G.onPrimary.copy(alpha = 0.8f) else G.secondaryLabel, fontSize = 11.sp,
            )
        }
    }
}

// 订单 ------------------------------------------------------------------------------------------

@Composable
fun DriverOrders() {
    var seg by rememberSaveable { mutableIntStateOf(0) }
    val all = GoluxStore.driverOrders
    val list = when (seg) {
        0 -> all.filter { it.status.isActive }
        1 -> all.filter { it.status == OrderStatus.COMPLETED }
        else -> all.filter { it.status == OrderStatus.CANCELLED }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_orders))
        Segmented(
            listOf(stringResource(R.string.seg_active), stringResource(R.string.status_completed), stringResource(R.string.status_cancelled)),
            seg, { seg = it }, Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { EmptyState() }
            items(list.sortedByDescending { it.timeMillis }, key = { it.id }) { OrderRow(it) }
        }
    }
}

// 财务 ------------------------------------------------------------------------------------------

@Composable
fun DriverFinance() {
    var confirmAmount by remember { mutableStateOf<Double?>(null) }
    var withdrawn by remember { mutableStateOf<Double?>(null) }
    val balance = GoluxStore.balance
    val tx = GoluxStore.transactions
    val week = tx.filter { it.type != TxType.WITHDRAW && System.currentTimeMillis() - it.timeMillis < 7 * 86_400_000L }.sumOf { it.amount }
    val month = tx.filter { it.type != TxType.WITHDRAW }.sumOf { it.amount } + 2_140.0

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_finance))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(G.cardShape).background(G.primary).padding(22.dp)) {
                    Text(stringResource(R.string.balance), color = G.onPrimary.copy(alpha = 0.6f), fontSize = 13.sp)
                    Spacer(Modifier.height(6.dp))
                    Text(money(balance), color = G.onPrimary, fontSize = 34.sp, fontWeight = FontWeight.Bold, letterSpacing = (-0.8).sp)
                    Spacer(Modifier.height(18.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(GoluxStore.meDriver.id, color = G.onPrimary.copy(alpha = 0.5f), fontSize = 12.sp, modifier = Modifier.weight(1f))
                        Text(
                            stringResource(R.string.withdraw), color = G.label, fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.clip(CircleShape).background(G.onPrimary)
                                .clickable(enabled = balance > 0) { confirmAmount = balance }
                                .padding(horizontal = 22.dp, vertical = 10.dp),
                        )
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.this_week), money(week), Modifier.weight(1f))
                    StatTile(stringResource(R.string.this_month), money(month), Modifier.weight(1f))
                }
            }
            item { SectionHeader(stringResource(R.string.transactions)) }
            item {
                Column(Modifier.clip(G.cardShape).background(G.fill)) {
                    tx.forEachIndexed { i, t ->
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            val icon = when (t.type) {
                                TxType.INCOME -> Icons.Rounded.ArrowDownward
                                TxType.BONUS -> Icons.Rounded.CardGiftcard
                                TxType.WITHDRAW -> Icons.Rounded.ArrowUpward
                            }
                            Box(Modifier.size(38.dp).clip(CircleShape).background(G.background), contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = if (t.amount >= 0) G.green else G.label, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(t.type.title), style = G.body)
                                Text(t.orderId ?: shortTime(t.timeMillis), style = G.caption)
                            }
                            Text(
                                money(t.amount, signed = true), fontSize = 15.sp, fontWeight = FontWeight.SemiBold,
                                color = if (t.amount >= 0) G.green else G.label,
                            )
                        }
                        if (i < tx.lastIndex) HorizontalDivider(Modifier.padding(start = 66.dp), 0.5.dp, G.separator)
                    }
                }
            }
        }
    }
    confirmAmount?.let { amount ->
        AlertDialog(
            onDismissRequest = { confirmAmount = null },
            containerColor = G.background,
            title = { Text(stringResource(R.string.withdraw), style = G.title) },
            text = { Text(stringResource(R.string.withdraw_confirm, money(amount)), style = G.callout) },
            confirmButton = {
                TextButton({
                    GoluxStore.withdraw(amount)
                    confirmAmount = null
                    withdrawn = amount
                }) { Text(stringResource(R.string.confirm), color = G.label, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton({ confirmAmount = null }) { Text(stringResource(R.string.cancel), color = G.secondaryLabel) } },
        )
    }
    withdrawn?.let { amount ->
        AlertDialog(
            onDismissRequest = { withdrawn = null },
            containerColor = G.background,
            icon = { Icon(Icons.Rounded.CheckCircle, null, tint = G.green, modifier = Modifier.size(48.dp)) },
            title = { Text(stringResource(R.string.withdraw_success), style = G.title) },
            text = { Text(stringResource(R.string.withdraw_success_desc, money(amount)), style = G.callout) },
            confirmButton = { TextButton({ withdrawn = null }) { Text(stringResource(R.string.ok), color = G.label, fontWeight = FontWeight.SemiBold) } },
        )
    }
}
