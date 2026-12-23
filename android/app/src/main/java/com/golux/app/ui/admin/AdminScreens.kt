package com.golux.app.ui.admin

import com.golux.app.ui.components.Pill
import com.golux.app.ui.Route
import com.golux.app.ui.LocalNav
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.GoluxId
import com.golux.app.core.GoluxStore
import com.golux.app.core.OrderStatus
import com.golux.app.core.Verification
import com.golux.app.ui.common.OrderRow
import com.golux.app.ui.common.money
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.SearchField
import com.golux.app.ui.components.SectionHeader
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.StatTile
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.components.VerificationPill
import com.golux.app.ui.theme.G

/** Lets the user type an ID without the dash or in lower case. */
private fun matchesId(id: String, query: String): Boolean {
    val q = GoluxId.normalize(query).replace("-", "")
    return q.isEmpty() || id.replace("-", "").contains(q)
}

// 首页 ------------------------------------------------------------------------------------------

@Composable
fun AdminHome() {
    val orders = GoluxStore.orders
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_home))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Card(color = G.primary, padding = PaddingValues(22.dp)) {
                    Text(stringResource(R.string.gmv_today), style = G.footnote.copy(color = G.onPrimary.copy(alpha = 0.6f)))
                    Text(money(orders.filter { it.status != OrderStatus.CANCELLED }.sumOf { it.price }), style = G.number.copy(color = G.onPrimary))
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.platform_overview), style = G.footnote.copy(color = G.gold))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.total_customers), "${GoluxStore.customers.size}", Modifier.weight(1f))
                    StatTile(stringResource(R.string.total_drivers), "${GoluxStore.drivers.size}", Modifier.weight(1f))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.total_companies), "${GoluxStore.companies.size}", Modifier.weight(1f))
                    StatTile(stringResource(R.string.pending_reviews), "${GoluxStore.pendingReviews}", Modifier.weight(1f), accent = G.orange)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.seg_active), "${orders.count { it.status.isActive }}", Modifier.weight(1f), accent = G.blue)
                    StatTile(stringResource(R.string.status_completed), "${orders.count { it.status == OrderStatus.COMPLETED }}", Modifier.weight(1f), accent = G.green)
                }
            }
            item { SectionHeader(stringResource(R.string.pending_reviews)) }
            val pending = reviewItems().filter { it.verification == Verification.PENDING }
            if (pending.isEmpty()) item { EmptyState() }
            items(pending, key = { it.id }) { ReviewCard(it) }
        }
    }
}

// 订单 ------------------------------------------------------------------------------------------

@Composable
fun AdminOrders() {
    var query by rememberSaveable { mutableStateOf("") }
    var seg by rememberSaveable { mutableIntStateOf(0) }
    val list = GoluxStore.orders
        .filter { matchesId(it.id, query) || matchesId(it.customerId, query) || (it.driverId?.let { d -> matchesId(d, query) } ?: false) }
        .filter {
            when (seg) {
                1 -> it.status.isActive
                2 -> it.status == OrderStatus.COMPLETED
                3 -> it.status == OrderStatus.CANCELLED
                else -> true
            }
        }
        .sortedByDescending { it.timeMillis }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_orders))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            SearchField(query, { query = it }, stringResource(R.string.search_id))
            Spacer(Modifier.height(10.dp))
            Segmented(
                listOf(
                    stringResource(R.string.seg_all), stringResource(R.string.seg_active),
                    stringResource(R.string.status_completed), stringResource(R.string.status_cancelled),
                ),
                seg, { seg = it },
            )
        }
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { EmptyState() }
            items(list, key = { it.id }) { OrderRow(it) }
        }
    }
}

// 用户 ------------------------------------------------------------------------------------------

private data class ReviewItem(val id: String, val name: String, val detail: String, val verification: Verification?, val suspended: Boolean = false)

private fun reviewItems() =
    GoluxStore.drivers.map { ReviewItem(it.id, it.name, "${it.vehicle} · ${it.plate}", it.verification) } +
        GoluxStore.companies.map { ReviewItem(it.id, it.name, it.city, it.verification) }

@Composable
fun AdminUsers() {
    var query by rememberSaveable { mutableStateOf("") }
    var seg by rememberSaveable { mutableIntStateOf(0) }
    val items = when (seg) {
        0 -> GoluxStore.customers.map { ReviewItem(it.id, it.name, it.phone, null, it.suspended) }
        1 -> GoluxStore.drivers.map { ReviewItem(it.id, it.name, "${it.vehicle} · ${it.plate}", it.verification, it.suspended) }
        else -> GoluxStore.companies.map { ReviewItem(it.id, it.name, it.city, it.verification, it.suspended) }
    }.filter { matchesId(it.id, query) || it.name.contains(query, ignoreCase = true) }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_users))
        Column(Modifier.padding(horizontal = 20.dp, vertical = 12.dp)) {
            SearchField(query, { query = it }, stringResource(R.string.search_id))
            Spacer(Modifier.height(10.dp))
            Segmented(
                listOf(stringResource(R.string.total_customers), stringResource(R.string.total_drivers), stringResource(R.string.total_companies)),
                seg, { seg = it },
            )
        }
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (items.isEmpty()) item { EmptyState() }
            items(items, key = { it.id }) { ReviewCard(it) }
        }
    }
}

@Composable
private fun ReviewCard(item: ReviewItem) {
    val nav = LocalNav.current
    Card(onClick = { nav.push(Route.UserDetail(item.id)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Avatar(item.name, 44.dp, background = G.background)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = G.body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
                Text(item.detail, style = G.footnote, maxLines = 1)
            }
            if (item.suspended) Pill(stringResource(R.string.suspended), G.secondaryLabel)
            else if (item.verification != null) VerificationPill(item.verification)
        }
        Spacer(Modifier.height(12.dp))
        IdChip(item.id)
        if (item.verification == Verification.PENDING) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                CapsuleButton(stringResource(R.string.reject), { GoluxStore.setVerification(item.id, Verification.REJECTED) }, Modifier.weight(1f), CapsuleStyle.Destructive, height = 42.dp)
                CapsuleButton(stringResource(R.string.approve), { GoluxStore.setVerification(item.id, Verification.VERIFIED) }, Modifier.weight(1f), height = 42.dp)
            }
        }
    }
}
