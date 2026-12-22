package com.golux.app.ui.common

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.CancelReason
import com.golux.app.core.GoluxStore
import com.golux.app.core.Order
import com.golux.app.core.OrderStatus
import com.golux.app.core.ReviewTag
import com.golux.app.core.Role
import com.golux.app.ui.LocalNav
import com.golux.app.ui.LocalRole
import com.golux.app.ui.Route
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.ChoiceChip
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.FormField
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.KeyValue
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.StarRating
import com.golux.app.ui.components.StatusPill
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

/** Opens the phone dialer (no call is placed without the user's tap in the dialer). */
fun dial(context: android.content.Context, phone: String) {
    runCatching { context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone.filter { it.isDigit() || it == '+' }))) }
}

/** Opens the system maps app with directions to [place]. */
fun navigateTo(context: android.content.Context, place: String, noApp: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("google.navigation:q=" + Uri.encode(place)))
    val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=" + Uri.encode(place)))
    runCatching { context.startActivity(intent) }.recoverCatching { context.startActivity(fallback) }
        .onFailure { Toast.makeText(context, noApp, Toast.LENGTH_SHORT).show() }
}

private enum class Sheet { NONE, ASSIGN, CANCEL, RATE }

/** Screenshot hooks for the bottom sheets. */
const val SHEET_CANCEL = 2
const val SHEET_RATE = 3

@Composable
fun OrderDetailScreen(orderId: String, previewSheet: Int = 0) {
    val nav = LocalNav.current
    val role = LocalRole.current
    val order = GoluxStore.order(orderId) ?: return
    var sheet by remember { mutableStateOf(Sheet.entries[previewSheet]) }
    val review = GoluxStore.reviewOf(order.id)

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
            if (order.status != OrderStatus.CANCELLED) Progress(order.status)
            else order.cancelReason?.let { reason ->
                Card { KeyValue(stringResource(R.string.cancel_reason_title), stringResource(reason.title)) }
            }
            Card {
                KeyValue(stringResource(R.string.time), dateTime(order.timeMillis))
                KeyValue(stringResource(R.string.vehicle_class), stringResource(order.vehicle.title))
                KeyValue(stringResource(R.string.passengers), "${order.passengers}")
                KeyValue(stringResource(R.string.price), money(order.price))
                order.payment?.let { KeyValue(stringResource(R.string.payment_method), "${stringResource(it.title)} · ${stringResource(R.string.paid_demo)}") }
            }
            if (review != null) {
                Card {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.your_rating), style = G.footnote, modifier = Modifier.weight(1f))
                        StarRating(review.stars, size = 16.dp)
                    }
                    if (review.tags.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { review.tags.forEach { Pill(stringResource(it.title), G.gold) } }
                    }
                    if (review.comment.isNotBlank()) { Spacer(Modifier.height(8.dp)); Text(review.comment, style = G.callout) }
                }
            }

            val customer = GoluxStore.customer(order.customerId)
            val driver = GoluxStore.driver(order.driverId)
            val live = order.status.hasDriverEnRoute
            if (role != Role.CUSTOMER) PartyCard(
                stringResource(R.string.role_customer), customer?.name, order.customerId,
                phone = customer?.phone?.takeIf { live && role == Role.DRIVER },
                chatWith = customer?.id?.takeIf { live && role == Role.DRIVER },
            )
            if (driver != null) PartyCard(
                stringResource(R.string.role_driver), driver.name, driver.id, "${driver.vehicle} · ${driver.plate} · ★ ${driver.rating}",
                phone = driver.phone.takeIf { live && role != Role.DRIVER },
                chatWith = driver.id.takeIf { live && role != Role.DRIVER },
            )
            else if (order.status != OrderStatus.CANCELLED) Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.role_driver), style = G.footnote, modifier = Modifier.weight(1f))
                    Pill(stringResource(R.string.unassigned), G.orange)
                }
            }
            if (role == Role.ADMIN) PartyCard(stringResource(R.string.role_company), GoluxStore.company(order.companyId)?.name, order.companyId)
        }
        Actions(order, role, review != null) { sheet = it }
    }
    when (sheet) {
        Sheet.ASSIGN -> AssignSheet(order) { sheet = Sheet.NONE }
        Sheet.CANCEL -> CancelSheet(order, role) { sheet = Sheet.NONE }
        Sheet.RATE -> RateSheet(order) { sheet = Sheet.NONE }
        Sheet.NONE -> Unit
    }
}

/** 待接单 → 已接单 → 司机已到达 → 进行中 → 已完成 */
@Composable
private fun Progress(status: OrderStatus) {
    val steps = listOf(OrderStatus.PENDING, OrderStatus.ACCEPTED, OrderStatus.ARRIVED, OrderStatus.ONGOING, OrderStatus.COMPLETED)
    val current = steps.indexOf(status)
    Card {
        Text(stringResource(R.string.order_progress), style = G.footnote)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            steps.forEachIndexed { i, _ ->
                val done = i <= current
                Box(
                    Modifier.size(if (i == current) 22.dp else 16.dp).clip(CircleShape).background(if (done) G.primary else G.fillStrong),
                    contentAlignment = Alignment.Center,
                ) {
                    if (i < current) Icon(Icons.Rounded.Check, null, tint = G.onPrimary, modifier = Modifier.size(10.dp))
                    else if (i == current) Box(Modifier.size(8.dp).clip(CircleShape).background(G.gold))
                }
                if (i < steps.lastIndex) Box(Modifier.weight(1f).height(2.dp).background(if (i < current) G.primary else G.fillStrong))
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(status.title), style = G.body.copy(fontWeight = FontWeight.SemiBold))
    }
}

@Composable
private fun PartyCard(label: String, name: String?, id: String, detail: String? = null, phone: String? = null, chatWith: String? = null) {
    val context = LocalContext.current
    val nav = LocalNav.current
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
        if (phone != null || chatWith != null) {
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (phone != null) CapsuleButton(stringResource(R.string.call), { dial(context, phone) }, Modifier.weight(1f), CapsuleStyle.Outline, Icons.Rounded.Phone, height = 42.dp)
                if (chatWith != null) CapsuleButton(stringResource(R.string.message), {
                    nav.push(Route.Chat(GoluxStore.chatId(chatWith), name ?: ""))
                }, Modifier.weight(1f), CapsuleStyle.Outline, Icons.AutoMirrored.Rounded.Chat, height = 42.dp)
            }
        }
    }
}

@Composable
private fun Actions(order: Order, role: Role, rated: Boolean, open: (Sheet) -> Unit) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val noApp = stringResource(R.string.no_map_app)
    val buttons = mutableListOf<@Composable (Modifier) -> Unit>()
    val navigate: @Composable (Modifier) -> Unit = { m ->
        val target = if (order.status == OrderStatus.ONGOING) order.dropoff else order.pickup
        CapsuleButton(stringResource(R.string.navigate), { navigateTo(context, target, noApp) }, m, CapsuleStyle.Secondary, Icons.Rounded.Navigation)
    }
    when (role) {
        Role.DRIVER -> when {
            order.status == OrderStatus.PENDING && order.driverId == null -> {
                buttons += { m -> CapsuleButton(stringResource(R.string.decline), { GoluxStore.decline(order.id); nav.pop() }, m, CapsuleStyle.Secondary) }
                buttons += { m -> CapsuleButton(stringResource(R.string.accept), { GoluxStore.accept(order.id) }, m) }
            }
            order.status == OrderStatus.ACCEPTED -> {
                buttons += navigate
                buttons += { m -> CapsuleButton(stringResource(R.string.arrived_pickup), { GoluxStore.arrive(order.id) }, m) }
            }
            order.status == OrderStatus.ARRIVED -> {
                buttons += navigate
                buttons += { m -> CapsuleButton(stringResource(R.string.start_trip), { GoluxStore.startTrip(order.id) }, m) }
            }
            order.status == OrderStatus.ONGOING -> {
                buttons += navigate
                buttons += { m -> CapsuleButton(stringResource(R.string.complete_trip), { GoluxStore.completeTrip(order.id) }, m) }
            }
        }
        Role.COMPANY -> when (order.status) {
            OrderStatus.PENDING -> buttons += { m -> CapsuleButton(stringResource(R.string.assign_driver), { open(Sheet.ASSIGN) }, m) }
            OrderStatus.ACCEPTED -> buttons += { m -> CapsuleButton(stringResource(R.string.reassign_driver), { open(Sheet.ASSIGN) }, m, CapsuleStyle.Secondary) }
            else -> Unit
        }
        Role.CUSTOMER, Role.ADMIN -> {
            if (order.status == OrderStatus.PENDING || order.status == OrderStatus.ACCEPTED || order.status == OrderStatus.ARRIVED) {
                buttons += { m -> CapsuleButton(stringResource(R.string.cancel_order), { open(Sheet.CANCEL) }, m, CapsuleStyle.Destructive) }
            }
            if (role == Role.CUSTOMER && order.status == OrderStatus.COMPLETED && !rated && order.driverId != null) {
                buttons += { m -> CapsuleButton(stringResource(R.string.rate_trip), { open(Sheet.RATE) }, m) }
            }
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
    val candidates = GoluxStore.drivers.filter {
        it.companyId == order.companyId && it.online && !it.onTrip && !it.suspended && it.id != order.driverId
    }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text(
                stringResource(if (order.driverId == null) R.string.assign_driver else R.string.reassign_driver),
                style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            Spacer(Modifier.height(16.dp))
            if (candidates.isEmpty()) EmptyState()
            else Card(padding = PaddingValues(0.dp)) {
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CancelSheet(order: Order, role: Role, onDismiss: () -> Unit) {
    var reason by rememberSaveable { mutableIntStateOf(-1) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.cancel_reason_title), style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            Column(Modifier.clip(G.cardShape).background(G.fill)) {
                CancelReason.entries.forEachIndexed { i, r ->
                    Row(Modifier.fillMaxWidth().clickable { reason = i }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(r.title), style = G.body, modifier = Modifier.weight(1f))
                        if (i == reason) Icon(Icons.Rounded.Check, null, tint = G.label)
                    }
                    if (i < CancelReason.entries.lastIndex) HorizontalDivider(Modifier.padding(start = 16.dp), 0.5.dp, G.separator)
                }
            }
            CapsuleButton(stringResource(R.string.cancel_confirm), {
                GoluxStore.cancel(order.id, CancelReason.entries[reason], role)
                onDismiss()
            }, Modifier.fillMaxWidth(), style = CapsuleStyle.Destructive, enabled = reason >= 0)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RateSheet(order: Order, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val thanks = stringResource(R.string.rating_thanks)
    var stars by rememberSaveable { mutableIntStateOf(5) }
    val tags = remember { mutableStateListOf<ReviewTag>() }
    var comment by rememberSaveable { mutableStateOf("") }
    val driver = GoluxStore.driver(order.driverId)
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(
            Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp), horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(stringResource(R.string.rate_title), style = G.title)
            if (driver != null) {
                Avatar(driver.name, 64.dp, background = G.gold)
                Text(driver.name, style = G.headline)
            }
            StarRating(stars, size = 38.dp) { stars = it }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReviewTag.entries.forEach { t ->
                    ChoiceChip(stringResource(t.title), t in tags, { if (t in tags) tags.remove(t) else tags.add(t) })
                }
            }
            FormField("", comment, { comment = it }, hint = stringResource(R.string.rate_comment_hint), lines = 3)
            CapsuleButton(stringResource(R.string.submit), {
                GoluxStore.rate(order.id, stars, tags.toList(), comment)
                Toast.makeText(context, thanks, Toast.LENGTH_SHORT).show()
                onDismiss()
            }, Modifier.fillMaxWidth())
        }
    }
}
