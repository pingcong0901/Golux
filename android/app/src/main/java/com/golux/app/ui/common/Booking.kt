package com.golux.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.core.Attraction
import com.golux.app.core.GoluxStore
import com.golux.app.core.ServiceType
import com.golux.app.ui.LocalNav
import com.golux.app.ui.Route
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

private val basePrice = mapOf(
    ServiceType.AIRPORT to 148.0, ServiceType.CHARTER to 480.0,
    ServiceType.ATTRACTION to 220.0, ServiceType.INTERCITY to 360.0,
)

@Composable
fun BookingScreen(serviceIndex: Int, attractionKey: String?) {
    val nav = LocalNav.current
    val attraction = GoluxStore.attractions.firstOrNull { it.key == attractionKey }
    var type by rememberSaveable { mutableIntStateOf(serviceIndex) }
    val attractionName = attraction?.let { stringResource(it.name) }
    var pickup by rememberSaveable { mutableStateOf("") }
    var dropoff by rememberSaveable { mutableStateOf(attractionName ?: "") }
    var whenIndex by rememberSaveable { mutableIntStateOf(0) }
    var pax by rememberSaveable { mutableIntStateOf(2) }
    var confirmedId by rememberSaveable { mutableStateOf<String?>(null) }
    val hours = listOf(1.0, 3.0, 24.0, 48.0)
    val service = ServiceType.entries[type]
    val price = (attraction?.priceFrom?.toDouble() ?: basePrice.getValue(service)) + (pax - 1) * 20

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(if (confirmedId == null) R.string.book_now else R.string.booking_confirmed), onBack = nav::pop)
        if (confirmedId != null) {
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
                IdChip(confirmedId!!)
            }
            CapsuleButton(
                stringResource(R.string.done), { nav.pop(); nav.push(Route.OrderDetail(confirmedId!!)) },
                Modifier.fillMaxWidth().navigationBarsPadding().padding(20.dp),
            )
            return@Column
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            Text(stringResource(R.string.choose_service), style = G.footnote)
            Segmented(ServiceType.entries.map { stringResource(it.title) }, type, { type = it })
            Card {
                Field(stringResource(R.string.pickup), pickup) { pickup = it }
                Spacer(Modifier.height(10.dp))
                Field(stringResource(R.string.dropoff), dropoff) { dropoff = it }
            }
            Text(stringResource(R.string.time), style = G.footnote)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                hours.forEachIndexed { i, h ->
                    val selected = i == whenIndex
                    Text(
                        shortTime(System.currentTimeMillis() + (h * 3_600_000).toLong()),
                        color = if (selected) G.onPrimary else G.label, fontSize = 13.sp, fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center, maxLines = 1,
                        modifier = Modifier.weight(1f).clip(CircleShape).background(if (selected) G.primary else G.fill)
                            .clickable { whenIndex = i }.padding(vertical = 10.dp),
                    )
                }
            }
            Card {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.passengers), style = G.body, modifier = Modifier.weight(1f))
                    CircleIconButton(Icons.Rounded.Remove, { if (pax > 1) pax-- }, size = 36.dp, iconSize = 18.dp, background = G.background)
                    Text("$pax", style = G.headline, textAlign = TextAlign.Center, modifier = Modifier.width(44.dp))
                    CircleIconButton(Icons.Rounded.Add, { if (pax < 12) pax++ }, size = 36.dp, iconSize = 18.dp, background = G.background)
                }
            }
        }
        Row(
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.price), style = G.footnote)
                Text(money(price), style = G.headline)
            }
            CapsuleButton(
                stringResource(R.string.confirm_booking),
                {
                    confirmedId = GoluxStore.book(
                        service, pickup.ifBlank { "Kuala Lumpur" }, dropoff.ifBlank { "Kuala Lumpur" },
                        hours[whenIndex], pax, price,
                    ).id
                },
            )
        }
    }
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit) {
    Column {
        Text(label, style = G.caption)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(G.background).padding(horizontal = 16.dp), contentAlignment = Alignment.CenterStart) {
            BasicTextField(value, onChange, singleLine = true, textStyle = G.callout, modifier = Modifier.fillMaxWidth())
        }
    }
}

// ---------------------------------------------------------------------------------------------

fun Attraction.brush() = Brush.linearGradient(listOf(Color(colors.first), Color(colors.second)))

@Composable
fun AttractionDetailScreen(key: String) {
    val nav = LocalNav.current
    val a = GoluxStore.attractions.firstOrNull { it.key == key } ?: return
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(a.name), onBack = nav::pop)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth().aspectRatio(1.3f).clip(G.cardShape).background(a.brush()), contentAlignment = Alignment.BottomStart) {
                Column(Modifier.padding(20.dp)) {
                    Pill(stringResource(a.region), Color.White)
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(a.name), color = Color.White, fontSize = 28.sp, fontWeight = FontWeight.Bold)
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
