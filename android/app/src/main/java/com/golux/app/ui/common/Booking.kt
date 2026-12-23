package com.golux.app.ui.common

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AirportShuttle
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Commute
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.core.Attraction
import com.golux.app.core.GoluxStore
import com.golux.app.core.PaymentMethod
import com.golux.app.core.ServiceType
import com.golux.app.core.VehicleClass
import com.golux.app.ui.LocalNav
import com.golux.app.ui.Route
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.FitText
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.KeyValue
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.util.Calendar
import java.util.Date

private const val HOUR = 3_600_000L
const val STEP_FORM = 0
const val STEP_PAY = 1
const val STEP_DONE = 2

/** 1 小时后 · 3 小时后 · 明天 09:00 · 自选 */
private fun timeFor(option: Int, custom: Long): Long = when (option) {
    0 -> System.currentTimeMillis() + HOUR
    1 -> System.currentTimeMillis() + 3 * HOUR
    2 -> Calendar.getInstance().apply {
        add(Calendar.DAY_OF_YEAR, 1); set(Calendar.HOUR_OF_DAY, 9); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
    }.timeInMillis
    else -> custom
}

val VehicleClass.icon: ImageVector get() = when (this) {
    VehicleClass.SEDAN -> Icons.Rounded.DirectionsCar
    VehicleClass.MPV -> Icons.Rounded.AirportShuttle
    VehicleClass.VAN -> Icons.Rounded.Commute
}

/**
 * Customer booking: form (service, places, time, vehicle, passengers, fare) →
 * review & simulated payment (demo, never charged) → confirmation with the order ID.
 */
@Composable
fun BookingScreen(serviceIndex: Int, attractionKey: String?, previewStep: Int = STEP_FORM) {
    val nav = LocalNav.current
    val context = LocalContext.current
    val attraction = GoluxStore.attractions.firstOrNull { it.key == attractionKey }
    val attractionName = attraction?.let { stringResource(it.name) }

    // previewStep lets screenshot tests render the payment / confirmation steps directly.
    val preview = previewStep != STEP_FORM
    var step by rememberSaveable { mutableIntStateOf(previewStep) }
    var type by rememberSaveable { mutableIntStateOf(serviceIndex) }
    var pickup by rememberSaveable { mutableStateOf(if (preview) "KLIA Terminal 1" else "") }
    var dropoff by rememberSaveable { mutableStateOf(attractionName ?: if (preview) "Four Seasons Hotel Kuala Lumpur" else "") }
    var activeField by rememberSaveable { mutableIntStateOf(0) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var whenIndex by rememberSaveable { mutableIntStateOf(0) }
    var customMillis by rememberSaveable { mutableLongStateOf(timeFor(2, 0) + HOUR) }
    var vehicleIndex by rememberSaveable { mutableIntStateOf(if (type == ServiceType.CHARTER.ordinal) 1 else 0) }
    var pax by rememberSaveable { mutableIntStateOf(2) }
    var paymentIndex by rememberSaveable { mutableIntStateOf(0) }
    var paying by rememberSaveable { mutableStateOf(false) }
    var confirmedId by rememberSaveable { mutableStateOf(if (previewStep == STEP_DONE) GoluxStore.orders.first().id else null) }

    val service = ServiceType.entries[type]
    val vehicle = VehicleClass.entries[vehicleIndex]
    val fare = GoluxStore.fare(service, attraction, vehicle, pax)
    val pickupError = showErrors && pickup.isBlank()
    val dropoffError = showErrors && dropoff.isBlank()

    LaunchedEffect(paying) {
        if (!paying) return@LaunchedEffect
        delay(900) // simulated payment, no network
        confirmedId = GoluxStore.book(
            service, pickup, dropoff, timeFor(whenIndex, customMillis), pax, fare.total, vehicle,
            PaymentMethod.entries[paymentIndex],
        ).id
        paying = false
        step = STEP_DONE
    }
    BackHandler(enabled = step == STEP_PAY && !paying) { step = STEP_FORM }

    fun pickCustomTime() {
        val cal = Calendar.getInstance().apply { timeInMillis = customMillis }
        DatePickerDialog(context, { _, y, m, d ->
            TimePickerDialog(context, { _, h, min ->
                val picked = Calendar.getInstance().apply { set(y, m, d, h, min, 0) }.timeInMillis
                customMillis = picked.coerceAtLeast(System.currentTimeMillis() + HOUR / 2)
                whenIndex = 3
            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), android.text.format.DateFormat.is24HourFormat(context)).show()
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).apply {
            datePicker.minDate = System.currentTimeMillis() - 1000
        }.show()
    }

    val title = when (step) {
        STEP_FORM -> R.string.book_now
        STEP_PAY -> R.string.review_pay
        else -> R.string.booking_confirmed
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(title), onBack = if (step == STEP_PAY) ({ if (!paying) step = STEP_FORM }) else nav::pop)
        when (step) {
            STEP_DONE -> Confirmation(confirmedId.orEmpty())
            STEP_PAY -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(service.title), style = G.headline, modifier = Modifier.weight(1f))
                            Pill(stringResource(R.string.demo_badge), G.gold)
                        }
                        Spacer(Modifier.height(14.dp))
                        RouteLine(pickup.trim(), dropoff.trim())
                        Spacer(Modifier.height(10.dp))
                        KeyValue(stringResource(R.string.time), dateTime(timeFor(whenIndex, customMillis)))
                        KeyValue(stringResource(R.string.vehicle_class), stringResource(vehicle.title))
                        KeyValue(stringResource(R.string.passengers), "$pax")
                    }
                    FareCard(fare)
                    Text(stringResource(R.string.payment_method), style = G.footnote)
                    Card(padding = PaddingValues(vertical = 4.dp)) {
                        PaymentMethod.entries.forEachIndexed { i, m ->
                            Row(
                                Modifier.fillMaxWidth().clickable { paymentIndex = i }.padding(horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(i == paymentIndex, { paymentIndex = i }, colors = RadioButtonDefaults.colors(selectedColor = G.label))
                                Text(stringResource(m.title), style = G.body)
                            }
                            if (i < PaymentMethod.entries.lastIndex) HorizontalDivider(Modifier.padding(start = 56.dp), 0.5.dp, G.separator)
                        }
                    }
                    DemoNote(stringResource(R.string.demo_payment_note))
                }
                CapsuleButton(
                    stringResource(if (paying) R.string.paying else R.string.pay_confirm, money(fare.total)),
                    { if (!paying) paying = true },
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    enabled = !paying,
                )
            }
            else -> {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    if (attraction == null) {
                        Text(stringResource(R.string.choose_service), style = G.footnote)
                        Segmented(ServiceType.entries.map { stringResource(it.title) }, type, { type = it })
                    }
                    Card {
                        Field(stringResource(R.string.pickup), pickup, stringResource(R.string.pickup_hint),
                            if (pickupError) stringResource(R.string.err_pickup) else null, { activeField = 0 }) { pickup = it }
                        Spacer(Modifier.height(10.dp))
                        Field(stringResource(R.string.dropoff), dropoff, stringResource(R.string.dropoff_hint),
                            if (dropoffError) stringResource(R.string.err_dropoff) else null, { activeField = 1 }) { dropoff = it }
                    }
                    if (GoluxStore.myPlaces.isNotEmpty()) {
                        Text(stringResource(R.string.saved_places), style = G.footnote)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                            items(GoluxStore.myPlaces) { place ->
                                Row(
                                    Modifier.clip(CircleShape).background(G.primary).clickable {
                                        if (activeField == 0) { pickup = place.address; activeField = 1 } else dropoff = place.address
                                    }.padding(horizontal = 14.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(place.kind.icon, null, tint = G.gold, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(place.displayName(), style = G.footnote.copy(color = G.onPrimary), maxLines = 1)
                                }
                            }
                        }
                    }
                    Text(stringResource(R.string.popular_places), style = G.footnote)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(end = 8.dp)) {
                        items(GoluxStore.popularPlaces) { place ->
                            Row(
                                Modifier.clip(CircleShape).background(G.fill).clickable {
                                    if (activeField == 0) { pickup = place; activeField = 1 } else dropoff = place
                                }.padding(horizontal = 14.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(Icons.Rounded.LocationOn, null, tint = G.gold, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(place, style = G.footnote.copy(color = G.label), maxLines = 1)
                            }
                        }
                    }
                    Text(stringResource(R.string.time), style = G.footnote)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val labels = listOf(
                            stringResource(R.string.in_hours, "1"), stringResource(R.string.in_hours, "3"),
                            stringResource(R.string.tomorrow), stringResource(R.string.custom_time),
                        )
                        labels.forEachIndexed { i, label ->
                            val selected = i == whenIndex
                            val sub = if (i == 3 && whenIndex != 3) "…" else timeLabel(timeFor(i, customMillis), i >= 2)
                            Column(
                                Modifier.weight(1f).clip(G.rowShape).background(if (selected) G.primary else G.fill)
                                    .clickable { if (i == 3) pickCustomTime() else whenIndex = i }
                                    .padding(vertical = 9.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                val fg = if (selected) G.onPrimary else G.label
                                FitText(label, TextStyle(color = fg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold), minSize = 9.sp)
                                FitText(sub, TextStyle(color = fg.copy(alpha = 0.65f), fontSize = 11.sp), minSize = 8.sp)
                            }
                        }
                    }
                    Text(stringResource(R.string.vehicle_class), style = G.footnote)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VehicleClass.entries.forEachIndexed { i, v ->
                            val selected = i == vehicleIndex
                            Column(
                                Modifier.weight(1f).height(118.dp).clip(G.rowShape).background(if (selected) G.primary else G.fill)
                                    .clickable { vehicleIndex = i; if (pax > v.seats) pax = v.seats }.padding(10.dp),
                            ) {
                                val fg = if (selected) G.onPrimary else G.label
                                Icon(v.icon, null, tint = if (selected) G.gold else G.label, modifier = Modifier.size(22.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(stringResource(v.title), color = fg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 2, lineHeight = 16.sp)
                                Spacer(Modifier.weight(1f))
                                FitText(stringResource(R.string.up_to_pax, v.seats.toString()), TextStyle(color = fg.copy(alpha = 0.65f), fontSize = 11.sp), minSize = 8.sp)
                                FitText(money(GoluxStore.fare(service, attraction, v, pax.coerceAtMost(v.seats)).total), TextStyle(color = fg, fontSize = 12.sp, fontWeight = FontWeight.Medium), minSize = 9.sp)
                            }
                        }
                    }
                    Card {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.passengers), style = G.body, modifier = Modifier.weight(1f))
                            CircleIconButton(Icons.Rounded.Remove, { if (pax > 1) pax-- }, size = 36.dp, iconSize = 18.dp, background = G.background)
                            Text("$pax", style = G.headline, textAlign = TextAlign.Center, modifier = Modifier.width(44.dp))
                            CircleIconButton(
                                Icons.Rounded.Add, { if (pax < vehicle.seats) pax++ }, size = 36.dp, iconSize = 18.dp, background = G.background,
                                tint = if (pax < vehicle.seats) G.label else G.tertiaryLabel,
                            )
                        }
                    }
                    FareCard(fare)
                }
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.fare_total), style = G.footnote)
                        Text(money(fare.total), style = G.headline)
                    }
                    CapsuleButton(stringResource(R.string.next_step), {
                        showErrors = true
                        if (pickup.isNotBlank() && dropoff.isNotBlank()) step = STEP_PAY
                    })
                }
            }
        }
    }
}

@Composable
private fun timeLabel(millis: Long, withDate: Boolean): String {
    val l = locale()
    val time = DateFormat.getTimeInstance(DateFormat.SHORT, l).format(Date(millis))
    if (!withDate) return time
    val cal = Calendar.getInstance().apply { timeInMillis = millis }
    return "${cal.get(Calendar.DAY_OF_MONTH)}/${cal.get(Calendar.MONTH) + 1} $time"
}

@Composable
private fun FareCard(fare: GoluxStore.Fare) {
    Card {
        Text(stringResource(R.string.fare_breakdown), style = G.footnote)
        Spacer(Modifier.height(6.dp))
        FareRow(stringResource(R.string.fare_base), money(fare.base))
        if (fare.vehicle > 0) FareRow(stringResource(R.string.fare_vehicle), money(fare.vehicle))
        if (fare.passengers > 0) FareRow(stringResource(R.string.fare_pax), money(fare.passengers))
        HorizontalDivider(Modifier.padding(vertical = 8.dp), 0.5.dp, G.separator)
        Row {
            Text(stringResource(R.string.fare_total), style = G.body.copy(fontWeight = FontWeight.SemiBold), modifier = Modifier.weight(1f))
            Text(money(fare.total), style = G.body.copy(fontWeight = FontWeight.SemiBold))
        }
    }
}

@Composable
private fun FareRow(label: String, value: String) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(label, style = G.callout.copy(color = G.secondaryLabel), modifier = Modifier.weight(1f))
        Text(value, style = G.callout)
    }
}

@Composable
fun DemoNote(text: String, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().clip(G.rowShape).background(G.gold.copy(alpha = 0.1f)).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Rounded.Info, null, tint = G.gold, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(10.dp))
        Text(text, style = G.footnote.copy(color = G.label))
    }
}

@Composable
private fun androidx.compose.foundation.layout.ColumnScope.Confirmation(id: String) {
    val nav = LocalNav.current
    Column(
        Modifier.weight(1f).fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Rounded.CheckCircle, null, tint = G.green, modifier = Modifier.size(72.dp))
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.booking_confirmed), style = G.headline)
        Spacer(Modifier.height(12.dp))
        Text(stringResource(R.string.order_id), style = G.footnote)
        Spacer(Modifier.height(6.dp))
        IdChip(id)
        Spacer(Modifier.height(16.dp))
        Text(stringResource(R.string.booking_next_hint), style = G.footnote, textAlign = TextAlign.Center)
    }
    Column(
        Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        CapsuleButton(stringResource(R.string.view_order), { nav.pop(); nav.push(Route.OrderDetail(id)) }, Modifier.fillMaxWidth())
        CapsuleButton(stringResource(R.string.done), nav::pop, Modifier.fillMaxWidth(), CapsuleStyle.Secondary)
    }
}

@Composable
private fun Field(label: String, value: String, hint: String, error: String?, onFocus: () -> Unit, onChange: (String) -> Unit) {
    Column {
        Text(label, style = G.caption)
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(G.background)
                .then(if (error != null) Modifier.border(1.dp, G.red, CircleShape) else Modifier)
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (value.isEmpty()) Text(hint, style = G.callout.copy(color = G.tertiaryLabel), maxLines = 1, overflow = TextOverflow.Ellipsis)
            BasicTextField(
                value, onChange, singleLine = true, textStyle = G.callout,
                modifier = Modifier.fillMaxWidth().onFocusChanged { if (it.isFocused) onFocus() },
            )
        }
        if (error != null) Text(error, style = G.caption.copy(color = G.red), modifier = Modifier.padding(start = 16.dp, top = 4.dp))
    }
}

// ---------------------------------------------------------------------------------------------

fun Attraction.brush() = Brush.linearGradient(listOf(Color(colors.first), Color(colors.second)))

/** Attraction illustration with the gradient as backdrop. */
@Composable
fun AttractionImage(a: Attraction, modifier: Modifier = Modifier) {
    Image(
        painterResource(a.image), null, contentScale = ContentScale.Crop,
        modifier = modifier.background(a.brush()),
    )
}

@Composable
fun AttractionDetailScreen(key: String) {
    val nav = LocalNav.current
    val a = GoluxStore.attractions.firstOrNull { it.key == key } ?: return
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(a.name), onBack = nav::pop)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(G.cardShape), contentAlignment = Alignment.BottomStart) {
                AttractionImage(a, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.55f))))
                Column(Modifier.padding(20.dp)) {
                    Pill(stringResource(a.region), Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(a.name), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold, lineHeight = 32.sp)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Star, null, tint = G.gold, modifier = Modifier.size(18.dp))
                Text("${a.rating}", style = G.callout.copy(fontWeight = FontWeight.SemiBold))
                Text("·", style = G.footnote)
                Text(stringResource(R.string.duration_hours, a.hours.toString()), style = G.footnote)
            }
            Text(stringResource(a.description), style = G.body.copy(lineHeight = 24.sp))
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.price_from, a.priceFrom.toString()), style = G.headline, modifier = Modifier.weight(1f))
            CapsuleButton(stringResource(R.string.book_now), { nav.push(Route.Booking(ServiceType.ATTRACTION.ordinal, a.key)) })
        }
    }
}
