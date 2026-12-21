package com.golux.app.ui.customer

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirportShuttle
import androidx.compose.material.icons.rounded.Flight
import androidx.compose.material.icons.rounded.Landscape
import androidx.compose.material.icons.rounded.Route
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.core.Attraction
import com.golux.app.core.GoluxStore
import com.golux.app.core.OrderStatus
import com.golux.app.core.ServiceType
import com.golux.app.ui.LocalNav
import com.golux.app.ui.Route
import com.golux.app.ui.common.OrderRow
import com.golux.app.ui.common.AttractionImage
import com.golux.app.ui.components.CircleAction
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.SectionHeader
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

private val ServiceType.icon get() = when (this) {
    ServiceType.AIRPORT -> Icons.Rounded.Flight
    ServiceType.CHARTER -> Icons.Rounded.AirportShuttle
    ServiceType.ATTRACTION -> Icons.Rounded.Landscape
    ServiceType.INTERCITY -> Icons.Rounded.Route
}

// 首页 ------------------------------------------------------------------------------------------

@Composable
fun CustomerHome() {
    val nav = LocalNav.current
    val upcoming = GoluxStore.customerOrders.filter { it.status.isActive }.minByOrNull { it.timeMillis }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_home))
        LazyColumn(contentPadding = PaddingValues(vertical = 20.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text(stringResource(R.string.greeting, GoluxStore.me.name.substringBefore(" ")), style = G.number.copy(fontSize = 28.sp))
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth().height(52.dp).clip(CircleShape).background(G.fill)
                            .clickable { nav.push(Route.Booking(ServiceType.AIRPORT.ordinal)) }.padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Rounded.Search, null, tint = G.label)
                        Spacer(Modifier.width(10.dp))
                        Text(stringResource(R.string.where_to), style = G.body.copy(fontWeight = FontWeight.Medium))
                    }
                }
            }
            item {
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                    ServiceType.entries.forEach { t ->
                        CircleAction(t.icon, stringResource(t.title), { nav.push(Route.Booking(t.ordinal)) }, Modifier.weight(1f))
                    }
                }
            }
            if (upcoming != null) {
                item { Box(Modifier.padding(horizontal = 20.dp)) { SectionHeader(stringResource(R.string.upcoming)) } }
                item { OrderRow(upcoming, Modifier.padding(horizontal = 20.dp)) }
            }
            item { Box(Modifier.padding(horizontal = 20.dp)) { SectionHeader(stringResource(R.string.featured)) } }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(GoluxStore.attractions.take(5), key = { it.key }) { a ->
                        AttractionCard(a, Modifier.width(220.dp)) { nav.push(Route.AttractionDetail(a.key)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun AttractionCard(a: Attraction, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clickable(onClick = onClick)) {
        Box(Modifier.fillMaxWidth().aspectRatio(0.85f).clip(G.cardShape)) {
            AttractionImage(a, Modifier.matchParentSize())
            Pill(stringResource(a.region), Color.White, Modifier.align(Alignment.TopStart).padding(12.dp))
            Row(
                Modifier.align(Alignment.TopEnd).padding(12.dp).clip(CircleShape).background(Color.Black.copy(alpha = 0.3f))
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Rounded.Star, null, tint = Color.White, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(3.dp))
                Text("${a.rating}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(a.name), style = G.body.copy(fontWeight = FontWeight.SemiBold), maxLines = 1)
        Text(stringResource(R.string.price_from, a.priceFrom.toString()), style = G.footnote)
    }
}

// 景点 ------------------------------------------------------------------------------------------

@Composable
fun CustomerAttractions() {
    val nav = LocalNav.current
    val regions = GoluxStore.attractions.map { it.region }.distinct()
    var region by rememberSaveable { mutableStateOf<Int?>(null) }
    val list = GoluxStore.attractions.filter { region == null || it.region == region }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_attractions))
        LazyRow(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item { RegionChip(stringResource(R.string.seg_all), region == null) { region = null } }
            items(regions) { r -> RegionChip(stringResource(r), region == r) { region = r } }
        }
        LazyVerticalGrid(
            GridCells.Fixed(2), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (list.isEmpty()) item(span = { GridItemSpan(2) }) { EmptyState() }
            items(list, key = { it.key }) { a -> AttractionCard(a) { nav.push(Route.AttractionDetail(a.key)) } }
        }
    }
}

@Composable
private fun RegionChip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, color = if (selected) G.onPrimary else G.label, fontSize = 14.sp, fontWeight = FontWeight.Medium,
        modifier = Modifier.clip(CircleShape).background(if (selected) G.primary else G.fill).clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
    )
}

// 行程 ------------------------------------------------------------------------------------------

@Composable
fun CustomerTrips() {
    var seg by rememberSaveable { mutableIntStateOf(0) }
    val all = GoluxStore.customerOrders
    val list = if (seg == 0) all.filter { it.status.isActive }.sortedBy { it.timeMillis }
    else all.filter { !it.status.isActive }.sortedByDescending { it.timeMillis }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_trips))
        Segmented(
            listOf(stringResource(R.string.upcoming), stringResource(R.string.past)), seg, { seg = it },
            Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { EmptyState() }
            items(list, key = { it.id }) { OrderRow(it) }
        }
    }
}
