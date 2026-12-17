package com.golux.app.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.AppLanguage
import com.golux.app.R
import com.golux.app.Session
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.ui.LanguageSheet
import com.golux.app.ui.LocalRole
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.Group
import com.golux.app.ui.components.GroupRow
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

@Composable
fun ProfileScreen() {
    val role = LocalRole.current
    var showLanguage by remember { mutableStateOf(false) }
    val (name, id, subtitle) = when (role) {
        Role.CUSTOMER -> GoluxStore.me.let { Triple(it.name, it.id, it.phone) }
        Role.DRIVER -> GoluxStore.meDriver.let { Triple(it.name, it.id, it.phone) }
        Role.COMPANY -> GoluxStore.meCompany.let { Triple(it.name, it.id, it.city) }
        Role.ADMIN -> GoluxStore.admin.let { Triple(it.name, it.id, "Golux HQ") }
    }

    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.tab_me))
        Column(
            Modifier.verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Card(color = G.primary, padding = androidx.compose.foundation.layout.PaddingValues(20.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Avatar(name, 60.dp, background = G.gold)
                    Spacer(Modifier.width(14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = G.onPrimary, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                        Text("${stringResource(role.title)} · $subtitle", color = G.onPrimary.copy(alpha = 0.6f), fontSize = 13.sp)
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.my_id), color = G.onPrimary.copy(alpha = 0.6f), fontSize = 13.sp, modifier = Modifier.weight(1f))
                    IdChip(id, light = true)
                }
            }

            if (role == Role.DRIVER) {
                val d = GoluxStore.meDriver
                Group {
                    GroupRow(stringResource(R.string.vehicle), Icons.Rounded.DirectionsCar, "${d.vehicle} · ${d.plate}")
                    GroupRow(stringResource(R.string.role_company), Icons.Rounded.Apartment, GoluxStore.company(d.companyId)?.name)
                    GroupRow(stringResource(R.string.rating), Icons.Rounded.Star, "%.2f".format(d.rating), showDivider = false)
                }
            }

            Group {
                GroupRow(stringResource(R.string.language), Icons.Rounded.Language, AppLanguage.current().label) { showLanguage = true }
                GroupRow(stringResource(R.string.me_notifications), Icons.Rounded.Notifications) {}
                GroupRow(stringResource(R.string.me_privacy), Icons.Rounded.Lock) {}
                GroupRow(stringResource(R.string.me_help), Icons.Rounded.HelpOutline) {}
                GroupRow(stringResource(R.string.me_about), Icons.Rounded.Info, "1.0.0", showDivider = false) {}
            }

            CapsuleButton(stringResource(R.string.switch_role), { Session.signOut() }, Modifier.fillMaxWidth(), style = CapsuleStyle.Destructive)
            Spacer(Modifier.height(8.dp))
        }
    }
    if (showLanguage) LanguageSheet { showLanguage = false }
}
