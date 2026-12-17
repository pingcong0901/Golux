package com.golux.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.core.Order
import com.golux.app.ui.LocalNav
import com.golux.app.ui.Route
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.StatusPill
import com.golux.app.ui.theme.G

/** Order summary card used by every role's order list. */
@Composable
fun OrderRow(order: Order, modifier: Modifier = Modifier, footer: @Composable (() -> Unit)? = null) {
    val nav = LocalNav.current
    Card(modifier, onClick = { nav.push(Route.OrderDetail(order.id)) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(order.type.title), style = G.callout.copy(fontWeight = FontWeight.SemiBold))
            Spacer(Modifier.width(8.dp))
            Text(order.id, fontFamily = FontFamily.Monospace, fontSize = 11.sp, color = G.secondaryLabel, modifier = Modifier.weight(1f), maxLines = 1)
            StatusPill(order.status)
        }
        Spacer(Modifier.height(14.dp))
        RouteLine(order.pickup, order.dropoff)
        Spacer(Modifier.height(14.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(dateTime(order.timeMillis), style = G.footnote, modifier = Modifier.weight(1f))
            Text(money(order.price), style = G.callout.copy(fontWeight = FontWeight.SemiBold))
        }
        if (footer != null) {
            Spacer(Modifier.height(14.dp))
            footer()
        }
    }
}

/** Pickup → destination with iOS-style connector dots. */
@Composable
fun RouteLine(from: String, to: String) {
    Row {
        Column(Modifier.padding(top = 5.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(G.label))
            Box(Modifier.width(1.5.dp).height(18.dp).background(G.tertiaryLabel))
            Box(Modifier.size(8.dp).clip(RoundedCornerShape(2.dp)).background(G.gold))
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(from, style = G.callout, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.height(8.dp))
            Text(to, style = G.callout, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}
