package com.golux.app.ui.company

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material3.Icon
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import com.golux.app.BuildConfig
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.Driver
import com.golux.app.core.GoluxStore
import com.golux.app.core.OrderStatus
import com.golux.app.ui.LocalNav
import com.golux.app.ui.Route
import com.golux.app.ui.common.OrderRow
import com.golux.app.ui.common.money
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.SectionHeader
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.StatTile
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.launch

// 首页 ------------------------------------------------------------------------------------------

@Composable
fun CompanyHome() {
    val nav = LocalNav.current
    val orders = GoluxStore.companyOrders
    val drivers = GoluxStore.companyDrivers
    val unassigned = orders.filter { it.status == OrderStatus.PENDING }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_home))
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(G.cardShape).background(G.primary).padding(22.dp)) {
                    Text(GoluxStore.meCompany.name, color = G.onPrimary, style = G.headline.copy(color = G.onPrimary))
                    Spacer(Modifier.height(8.dp))
                    IdChip(GoluxStore.meCompany.id, light = true)
                    Spacer(Modifier.height(18.dp))
                    Text(stringResource(R.string.today_revenue), color = G.onPrimary.copy(alpha = 0.6f), style = G.footnote)
                    Text(money(orders.filter { it.status != OrderStatus.CANCELLED }.sumOf { it.price }), style = G.number.copy(color = G.onPrimary))
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatTile(stringResource(R.string.fleet), "${drivers.size}", Modifier.weight(1f))
                    StatTile(stringResource(R.string.online_drivers), "${drivers.count { it.online }}", Modifier.weight(1f), accent = G.green)
                    StatTile(stringResource(R.string.today_orders), "${orders.size}", Modifier.weight(1f))
                }
            }
            if (unassigned.isNotEmpty()) {
                item { SectionHeader(stringResource(R.string.unassigned)) }
                items(unassigned, key = { "u" + it.id }) { o ->
                    OrderRow(o) {
                        CapsuleButton(stringResource(R.string.assign_driver), { nav.push(Route.OrderDetail(o.id)) }, Modifier.fillMaxWidth(), height = 42.dp)
                    }
                }
            }
            item { SectionHeader(stringResource(R.string.recent_orders)) }
            items(orders.filter { it.status != OrderStatus.PENDING }.take(4), key = { it.id }) { OrderRow(it) }
        }
    }
}

// 订单 ------------------------------------------------------------------------------------------

@Composable
fun CompanyOrders() {
    var seg by rememberSaveable { mutableIntStateOf(0) }
    val all = GoluxStore.companyOrders.sortedByDescending { it.timeMillis }
    val list = when (seg) {
        0 -> all
        1 -> all.filter { it.status == OrderStatus.PENDING }
        2 -> all.filter { it.status == OrderStatus.ACCEPTED || it.status == OrderStatus.ONGOING }
        else -> all.filter { it.status == OrderStatus.COMPLETED || it.status == OrderStatus.CANCELLED }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_orders))
        Segmented(
            listOf(
                stringResource(R.string.seg_all), stringResource(R.string.status_pending),
                stringResource(R.string.seg_active), stringResource(R.string.status_completed),
            ),
            seg, { seg = it }, Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
        )
        LazyColumn(contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (list.isEmpty()) item { EmptyState() }
            items(list, key = { it.id }) { OrderRow(it) }
        }
    }
}

// 定位 ------------------------------------------------------------------------------------------

private fun Driver.statusColor() = when {
    !online -> G.secondaryLabel
    onTrip -> G.gold
    else -> G.green
}

@Composable
fun CompanyLocation() {
    val drivers = GoluxStore.companyDrivers
    var selected by rememberSaveable { mutableStateOf(drivers.firstOrNull()?.id) }
    val center = drivers.firstOrNull()?.let { LatLng(it.lat, it.lng) } ?: LatLng(3.139, 101.6869)
    val camera = rememberCameraPositionState { position = CameraPosition.fromLatLngZoom(center, 12f) }
    val scope = rememberCoroutineScope()

    val hasMap = BuildConfig.HAS_MAPS_KEY

    fun focus(d: Driver) {
        selected = d.id
        if (hasMap) scope.launch { camera.animate(CameraUpdateFactory.newLatLngZoom(LatLng(d.lat, d.lng), 14f)) }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_location))
        Box(Modifier.weight(1f)) {
            // Native Google Map when MAPS_API_KEY is set in local.properties; otherwise a local schematic
            // map so the demo never shows a blank page.
            if (!hasMap) {
                SchematicMap(drivers, selected) { focus(it) }
            } else GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = camera,
                properties = MapProperties(),
                uiSettings = MapUiSettings(zoomControlsEnabled = false, mapToolbarEnabled = false),
            ) {
                drivers.forEach { d ->
                    Marker(
                        state = MarkerState(LatLng(d.lat, d.lng)),
                        title = d.name, snippet = "${d.plate} · ${d.id}",
                        icon = BitmapDescriptorFactory.defaultMarker(
                            when { !d.online -> BitmapDescriptorFactory.HUE_VIOLET; d.onTrip -> BitmapDescriptorFactory.HUE_ORANGE; else -> BitmapDescriptorFactory.HUE_GREEN },
                        ),
                        onClick = { focus(d); false },
                    )
                }
            }
            if (hasMap) CircleIconButton(
                Icons.Rounded.MyLocation, { scope.launch { camera.animate(CameraUpdateFactory.newLatLngZoom(center, 12f)) } },
                Modifier.align(Alignment.TopEnd).padding(16.dp), background = G.background,
            )
            LazyRow(
                Modifier.align(Alignment.BottomCenter).padding(bottom = 16.dp),
                contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(drivers, key = { it.id }) { d -> DriverChip(d, d.id == selected) { focus(d) } }
            }
        }
    }
}

@Composable
private fun DriverChip(d: Driver, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.clip(CircleShape).background(if (selected) G.primary else G.background).clickable(onClick = onClick)
            .padding(start = 6.dp, end = 16.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box {
            Avatar(d.name, 40.dp)
            Box(Modifier.align(Alignment.BottomEnd).size(12.dp).clip(CircleShape).background(Color.White).padding(2.dp).clip(CircleShape).background(d.statusColor()))
        }
        Spacer(Modifier.width(10.dp))
        Column {
            Text(d.name, color = if (selected) G.onPrimary else G.label, style = G.callout.copy(fontWeight = FontWeight.SemiBold))
            val status = stringResource(when { !d.online -> R.string.offline; d.onTrip -> R.string.on_trip; else -> R.string.online })
            Text("$status · ${d.plate}", color = if (selected) G.onPrimary.copy(alpha = 0.7f) else G.secondaryLabel, style = G.caption)
        }
    }
}

/**
 * Offline stand-in for Google Maps: a stylised city grid with each driver plotted from their
 * lat/lng (relative positions are real, the background is illustrative).
 */
@Composable
private fun SchematicMap(drivers: List<Driver>, selected: String?, onSelect: (Driver) -> Unit) {
    val measurer = rememberTextMeasurer()
    val label = G.caption.copy(color = G.label, fontWeight = FontWeight.SemiBold)
    val minLat = drivers.minOfOrNull { it.lat } ?: 0.0
    val maxLat = drivers.maxOfOrNull { it.lat } ?: 1.0
    val minLng = drivers.minOfOrNull { it.lng } ?: 0.0
    val maxLng = drivers.maxOfOrNull { it.lng } ?: 1.0
    Box(Modifier.fillMaxSize().background(Color(0xFFF2EFE9))) {
        Canvas(
            Modifier.fillMaxSize().pointerInput(drivers) {
                detectTapGestures { tap ->
                    drivers.minByOrNull { d -> (position(d, size.width.toFloat(), size.height.toFloat(), minLat, maxLat, minLng, maxLng) - tap).getDistance() }
                        ?.let(onSelect)
                }
            },
        ) {
            val w = size.width
            val h = size.height
            // park + river + roads
            drawRoundRect(Color(0xFFDDEBD3), Offset(w * 0.08f, h * 0.12f), Size(w * 0.28f, h * 0.18f), CornerRadius(24f))
            drawRoundRect(Color(0xFFDDEBD3), Offset(w * 0.62f, h * 0.55f), Size(w * 0.26f, h * 0.14f), CornerRadius(24f))
            val river = Path().apply {
                moveTo(-20f, h * 0.35f)
                cubicTo(w * 0.3f, h * 0.25f, w * 0.45f, h * 0.65f, w + 20f, h * 0.5f)
            }
            drawPath(river, Color(0xFFBFD9EA), style = Stroke(width = 28f, cap = StrokeCap.Round))
            for (i in 1..5) {
                val y = h * i / 6f
                drawLine(Color.White, Offset(0f, y), Offset(w, y + (i % 2) * 30f), strokeWidth = if (i == 3) 14f else 7f)
            }
            for (i in 1..4) {
                val x = w * i / 5f
                drawLine(Color.White, Offset(x, 0f), Offset(x - (i % 2) * 40f, h), strokeWidth = if (i == 2) 14f else 7f)
            }
            drawLine(Color(0xFFF6D58E), Offset(0f, h * 0.85f), Offset(w, h * 0.1f), strokeWidth = 12f)
            drivers.forEach { d ->
                val p = position(d, w, h, minLat, maxLat, minLng, maxLng)
                val sel = d.id == selected
                drawCircle(Color.Black.copy(alpha = 0.12f), radius = if (sel) 26f else 20f, center = p + Offset(0f, 4f))
                drawCircle(Color.White, radius = if (sel) 26f else 20f, center = p)
                drawCircle(d.statusColor(), radius = if (sel) 20f else 15f, center = p)
                val text = measurer.measure(d.name.substringBefore(" "), label)
                drawText(text, topLeft = p + Offset(-text.size.width / 2f, 30f))
            }
        }
        Row(
            Modifier.align(Alignment.TopStart).padding(16.dp).clip(CircleShape).background(G.background)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Map, null, tint = G.gold, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.map_offline_note), style = G.caption.copy(color = G.label))
        }
    }
}

/** Projects a driver into the canvas, keeping a margin so dots never touch the edges or the chips. */
private fun position(d: Driver, w: Float, h: Float, minLat: Double, maxLat: Double, minLng: Double, maxLng: Double): Offset {
    val fx = if (maxLng > minLng) ((d.lng - minLng) / (maxLng - minLng)).toFloat() else 0.5f
    val fy = if (maxLat > minLat) ((maxLat - d.lat) / (maxLat - minLat)).toFloat() else 0.5f
    return Offset(w * (0.15f + 0.7f * fx), h * (0.18f + 0.5f * fy))
}
