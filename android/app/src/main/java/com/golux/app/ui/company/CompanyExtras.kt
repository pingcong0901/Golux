package com.golux.app.ui.company

import android.widget.Toast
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.Driver
import com.golux.app.core.GoluxStore
import com.golux.app.core.Verification
import com.golux.app.ui.LocalNav
import com.golux.app.ui.Route
import com.golux.app.ui.admin.UserDetailScreen
import com.golux.app.ui.common.DemoNote
import com.golux.app.ui.common.money
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.BarChart
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.FormField
import com.golux.app.ui.components.KeyValue
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.SectionHeader
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.StatTile
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.driver.weekdayLabels
import com.golux.app.ui.theme.G

@Composable
private fun Driver.statusLabel(): Pair<String, Color> = when {
    verification == Verification.PENDING -> stringResource(R.string.review_pending) to G.orange
    verification == Verification.REJECTED -> stringResource(R.string.rejected) to G.red
    suspended -> stringResource(R.string.suspended) to G.secondaryLabel
    !online -> stringResource(R.string.offline) to G.secondaryLabel
    onTrip -> stringResource(R.string.on_trip) to G.gold
    else -> stringResource(R.string.online) to G.green
}

@Composable
fun CompanyDriversScreen() {
    val nav = LocalNav.current
    var seg by rememberSaveable { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    val all = GoluxStore.companyDrivers
    val list = when (seg) {
        0 -> all
        1 -> all.filter { it.online && !it.suspended }
        else -> all.filter { it.suspended || it.verification != Verification.VERIFIED }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.driver_management), onBack = nav::pop) {
            CircleIconButton(Icons.Rounded.PersonAdd, { adding = true }, size = 36.dp, iconSize = 18.dp)
        }
        Segmented(
            listOf(stringResource(R.string.seg_all), stringResource(R.string.online), "${stringResource(R.string.review_pending)} / ${stringResource(R.string.suspended)}"),
            seg, { seg = it }, Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp)) {
            if (list.isEmpty()) item { EmptyState() }
            item {
                Column(Modifier.clip(G.cardShape).background(G.fill)) {
                    list.forEachIndexed { i, d ->
                        val (label, color) = d.statusLabel()
                        Row(
                            Modifier.fillMaxWidth().clickable { nav.push(Route.DriverDetail(d.id)) }.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Avatar(d.name, 44.dp, background = G.background)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(d.name, style = G.body.copy(fontWeight = FontWeight.SemiBold))
                                Text("${d.vehicle} · ${d.plate}", style = G.footnote, maxLines = 1)
                            }
                            Pill(label, color)
                        }
                        if (i < list.lastIndex) HorizontalDivider(Modifier.padding(start = 72.dp), 0.5.dp, G.separator)
                    }
                }
            }
        }
    }
    if (adding) AddDriverSheet { adding = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddDriverSheet(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val submitted = stringResource(R.string.doc_update_submitted)
    var name by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var vehicle by rememberSaveable { mutableStateOf("") }
    var plate by rememberSaveable { mutableStateOf("") }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    val required = stringResource(R.string.err_required)
    fun err(v: String) = if (showErrors && v.isBlank()) required else null
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(R.string.add_driver), style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            FormField(stringResource(R.string.full_name), name, { name = it }, error = err(name))
            FormField(
                stringResource(R.string.phone_number), phone, { phone = it }, prefix = "+60", keyboard = KeyboardType.Phone,
                error = if (showErrors && !GoluxStore.isValidPhone(phone)) stringResource(R.string.err_phone) else null,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FormField(stringResource(R.string.vehicle_model), vehicle, { vehicle = it }, Modifier.weight(1f), error = err(vehicle))
                FormField(stringResource(R.string.plate_number), plate, { plate = it }, Modifier.weight(1f), error = err(plate))
            }
            DemoNote(stringResource(R.string.add_driver_note))
            CapsuleButton(stringResource(R.string.submit_review), {
                if (listOf(name, vehicle, plate).any { it.isBlank() } || !GoluxStore.isValidPhone(phone)) { showErrors = true; return@CapsuleButton }
                GoluxStore.addDriver(name, phone, vehicle, plate)
                Toast.makeText(context, submitted, Toast.LENGTH_SHORT).show()
                onDismiss()
            }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun CompanyDriverDetailScreen(driverId: String) = UserDetailScreen(driverId)

@Composable
fun CompanyRevenueScreen() {
    val nav = LocalNav.current
    val values = GoluxStore.companyDailyRevenue(7)
    val total = values.sum()
    val driverPart = total * 0.8
    val platformPart = total * GoluxStore.PLATFORM_FEE
    val companyPart = total * GoluxStore.COMPANY_SHARE
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.revenue), onBack = nav::pop)
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(G.cardShape).background(G.primary).padding(22.dp)) {
                    Text(stringResource(R.string.revenue_7d), style = G.footnote.copy(color = G.onPrimary.copy(alpha = 0.6f)))
                    Spacer(Modifier.height(6.dp))
                    Text(money(total), style = G.number.copy(color = G.onPrimary))
                    Spacer(Modifier.height(18.dp))
                    BarChartOnDark(values)
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.split_company), money(companyPart), Modifier.weight(1f), accent = G.green)
                    StatTile(stringResource(R.string.split_platform), money(platformPart), Modifier.weight(1f))
                }
            }
            item {
                Card {
                    Text(stringResource(R.string.split_title), style = G.headline)
                    Spacer(Modifier.height(8.dp))
                    KeyValue("${stringResource(R.string.split_driver)} · 80%", money(driverPart))
                    KeyValue("${stringResource(R.string.split_platform)} · 10%", money(platformPart))
                    KeyValue("${stringResource(R.string.split_company)} · 10%", money(companyPart))
                }
            }
            item { SectionHeader(stringResource(R.string.settlements)) }
            item {
                Column(Modifier.clip(G.cardShape).background(G.fill)) {
                    val list = GoluxStore.settlements
                    list.forEachIndexed { i, s ->
                        Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(stringResource(R.string.settlement_week, "${s.week}"), style = G.body)
                                Text(com.golux.app.ui.common.shortTime(s.timeMillis), style = G.caption)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(money(s.amount), style = G.callout.copy(fontWeight = FontWeight.SemiBold))
                                Text(stringResource(R.string.settled), style = G.caption.copy(color = G.green))
                            }
                        }
                        if (i < list.lastIndex) HorizontalDivider(Modifier.padding(start = 16.dp), 0.5.dp, G.separator)
                    }
                }
            }
        }
    }
}

@Composable
private fun BarChartOnDark(values: List<Double>) {
    Box(Modifier.fillMaxWidth().clip(G.rowShape).background(G.background).padding(14.dp)) {
        BarChart(values, weekdayLabels(values.size), height = 120.dp)
    }
}

