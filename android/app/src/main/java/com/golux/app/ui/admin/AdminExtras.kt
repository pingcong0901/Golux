package com.golux.app.ui.admin

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.GoluxStore
import com.golux.app.core.OrderStatus
import com.golux.app.core.Role
import com.golux.app.core.Verification
import com.golux.app.ui.LocalNav
import com.golux.app.ui.LocalRole
import com.golux.app.ui.common.DemoNote
import com.golux.app.ui.common.OrderRow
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
import com.golux.app.ui.components.SectionHeader
import com.golux.app.ui.components.StatTile
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.components.VerificationPill
import com.golux.app.ui.driver.ReviewCard
import com.golux.app.ui.theme.G

/**
 * Account details for the platform (any customer / driver / company) and for a company
 * (its own drivers). The platform can approve, reject and suspend; a company can suspend its drivers.
 */
@Composable
fun UserDetailScreen(id: String) {
    val nav = LocalNav.current
    val viewer = LocalRole.current
    val customer = GoluxStore.customer(id)
    val driver = GoluxStore.driver(id)
    val company = GoluxStore.company(id)
    val name = customer?.name ?: driver?.name ?: company?.name
    if (name == null) { Column(Modifier.fillMaxSize()) { TopBar(stringResource(R.string.user_detail), onBack = nav::pop); EmptyState() }; return }
    val kind = when { customer != null -> Role.CUSTOMER; driver != null -> Role.DRIVER; else -> Role.COMPANY }
    val verification = driver?.verification ?: company?.verification
    val suspended = customer?.suspended ?: driver?.suspended ?: company?.suspended ?: false
    val orders = GoluxStore.ordersOf(id)

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(if (viewer == Role.COMPANY) R.string.role_driver else R.string.user_detail), onBack = nav::pop)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(name, 56.dp, background = G.background)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, style = G.headline)
                        Text(stringResource(kind.title), style = G.footnote)
                    }
                    when {
                        suspended -> Pill(stringResource(R.string.suspended), G.secondaryLabel)
                        verification != null -> VerificationPill(verification)
                    }
                }
                Spacer(Modifier.height(14.dp))
                IdChip(id)
            }
            if (driver != null) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.rating), if (driver.ratingCount > 0) "%.2f".format(driver.rating) else "—", Modifier.weight(1f), accent = G.gold)
                    StatTile(stringResource(R.string.completed_trips), "${orders.count { it.status == OrderStatus.COMPLETED }}", Modifier.weight(1f))
                    val status = stringResource(
                        when { suspended -> R.string.suspended; !driver.online -> R.string.offline; driver.onTrip -> R.string.on_trip; else -> R.string.online },
                    )
                    StatTile(stringResource(R.string.status_label), status, Modifier.weight(1f), accent = if (driver.online && !suspended) G.green else G.label)
                }
            }
            Card {
                Text(stringResource(R.string.account_info), style = G.footnote)
                Spacer(Modifier.height(6.dp))
                when {
                    customer != null -> {
                        KeyValue(stringResource(R.string.phone), customer.phone)
                        KeyValue(stringResource(R.string.email), customer.email.ifBlank { "—" })
                    }
                    driver != null -> {
                        KeyValue(stringResource(R.string.phone), driver.phone)
                        KeyValue(stringResource(R.string.vehicle), "${driver.vehicle} · ${driver.plate}")
                        KeyValue(stringResource(R.string.ic_number), driver.icNo.ifBlank { "—" })
                        KeyValue(stringResource(R.string.license_number), driver.licenseNo.ifBlank { "—" })
                        KeyValue(stringResource(R.string.role_company), GoluxStore.company(driver.companyId)?.name ?: "—")
                    }
                    company != null -> {
                        KeyValue(stringResource(R.string.ssm_number), company.ssmNo.ifBlank { "—" })
                        KeyValue(stringResource(R.string.city), company.city)
                        KeyValue(stringResource(R.string.contact_person), company.contact.ifBlank { "—" })
                        KeyValue(stringResource(R.string.phone), company.phone.ifBlank { "—" })
                        KeyValue(stringResource(R.string.fleet), "${GoluxStore.drivers.count { it.companyId == company.id }}")
                    }
                }
            }
            if (driver != null) {
                val reviews = GoluxStore.reviewsFor(driver.id)
                if (reviews.isNotEmpty()) {
                    SectionHeader(stringResource(R.string.reviews))
                    reviews.take(3).forEach { ReviewCard(it) }
                }
            }
            SectionHeader(stringResource(R.string.related_orders))
            if (orders.isEmpty()) EmptyState()
            orders.take(5).forEach { OrderRow(it) }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (viewer == Role.ADMIN && verification == Verification.PENDING) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    CapsuleButton(stringResource(R.string.reject), { GoluxStore.setVerification(id, Verification.REJECTED) }, Modifier.weight(1f), CapsuleStyle.Destructive)
                    CapsuleButton(stringResource(R.string.approve), { GoluxStore.setVerification(id, Verification.VERIFIED) }, Modifier.weight(1f))
                }
            } else if (viewer == Role.ADMIN || (viewer == Role.COMPANY && driver != null)) {
                CapsuleButton(
                    stringResource(if (suspended) R.string.reactivate else R.string.suspend),
                    { GoluxStore.setSuspended(id, !suspended) },
                    Modifier.fillMaxWidth(), style = if (suspended) CapsuleStyle.Primary else CapsuleStyle.Destructive,
                )
            }
        }
    }
}

@Composable
fun AnnouncementScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val published = stringResource(R.string.published)
    var title by rememberSaveable { mutableStateOf("") }
    var body by rememberSaveable { mutableStateOf("") }
    var audience by rememberSaveable { mutableIntStateOf(0) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val required = stringResource(R.string.err_required)
    val audiences = listOf(null, Role.CUSTOMER, Role.DRIVER, Role.COMPANY)

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(stringResource(R.string.announcement), onBack = nav::pop)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Text(stringResource(R.string.audience), style = G.caption)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                audiences.forEachIndexed { i, r ->
                    ChoiceChip(stringResource(r?.title ?: R.string.audience_all), i == audience, { audience = i })
                }
            }
            FormField(stringResource(R.string.ann_title), title, { title = it }, error = if (showErrors && title.isBlank()) required else null)
            FormField(stringResource(R.string.ann_body), body, { body = it }, lines = 5, error = if (showErrors && body.isBlank()) required else null)
            if (title.isNotBlank() || body.isNotBlank()) {
                Text(stringResource(R.string.announcement_label), style = G.caption)
                Card {
                    Text(title.ifBlank { "—" }, style = G.body.copy(fontWeight = FontWeight.SemiBold))
                    Spacer(Modifier.height(4.dp))
                    Text(body.ifBlank { "—" }, style = G.callout.copy(color = G.secondaryLabel))
                }
            }
            DemoNote(stringResource(R.string.notif_note))
        }
        CapsuleButton(stringResource(R.string.publish), {
            if (title.isBlank() || body.isBlank()) { showErrors = true; return@CapsuleButton }
            GoluxStore.publish(title, body, audiences[audience])
            Toast.makeText(context, published, Toast.LENGTH_SHORT).show()
            nav.pop()
        }, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp))
    }
}
