package com.golux.app.ui.common

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.golux.app.R
import com.golux.app.core.GoluxStore
import com.golux.app.core.PlaceKind
import com.golux.app.core.Role
import com.golux.app.core.SavedPlace
import com.golux.app.ui.LocalNav
import com.golux.app.ui.LocalRole
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.FormField
import com.golux.app.ui.components.KeyValue
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

@Composable
fun EditProfileScreen() {
    val role = LocalRole.current
    val nav = LocalNav.current
    val context = LocalContext.current
    val savedMsg = stringResource(R.string.saved)
    val id = GoluxStore.myId(role)
    val (initialName, initialEmail, phone) = when (role) {
        Role.CUSTOMER -> GoluxStore.me.let { Triple(it.name, it.email, it.phone) }
        Role.DRIVER -> GoluxStore.meDriver.let { Triple(it.name, "", it.phone) }
        Role.COMPANY -> GoluxStore.meCompany.let { Triple(it.contact, "", it.phone) }
        Role.ADMIN -> GoluxStore.admin.let { Triple(it.name, "", it.phone) }
    }
    var name by rememberSaveable { mutableStateOf(initialName) }
    var email by rememberSaveable { mutableStateOf(initialEmail) }
    var showError by rememberSaveable { mutableStateOf(false) }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(stringResource(R.string.edit_profile), onBack = nav::pop)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { Avatar(name.ifBlank { "?" }, 84.dp, background = G.gold) }
            FormField(
                stringResource(if (role == Role.COMPANY) R.string.contact_person else R.string.full_name), name, { name = it; showError = false },
                error = if (showError) stringResource(R.string.err_required) else null,
            )
            if (role == Role.CUSTOMER) FormField(stringResource(R.string.email), email, { email = it }, hint = stringResource(R.string.not_set), keyboard = KeyboardType.Email)
            Card {
                KeyValue(stringResource(R.string.phone), phone.ifBlank { stringResource(R.string.not_set) })
                KeyValue(stringResource(R.string.my_id), id, mono = true)
                when (role) {
                    Role.DRIVER -> GoluxStore.meDriver.let {
                        KeyValue(stringResource(R.string.ic_number), it.icNo.ifBlank { "—" })
                        KeyValue(stringResource(R.string.license_number), it.licenseNo.ifBlank { "—" })
                    }
                    Role.COMPANY -> GoluxStore.meCompany.let {
                        KeyValue(stringResource(R.string.company_name), it.name)
                        KeyValue(stringResource(R.string.ssm_number), it.ssmNo.ifBlank { "—" })
                        KeyValue(stringResource(R.string.city), it.city)
                    }
                    else -> Unit
                }
            }
        }
        CapsuleButton(stringResource(R.string.save), {
            if (name.isBlank()) { showError = true; return@CapsuleButton }
            GoluxStore.updateProfile(role, id, name, email)
            Toast.makeText(context, savedMsg, Toast.LENGTH_SHORT).show()
            nav.pop()
        }, Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp))
    }
}

val PlaceKind.icon: ImageVector get() = when (this) {
    PlaceKind.HOME -> Icons.Rounded.Home
    PlaceKind.WORK -> Icons.Rounded.Work
    PlaceKind.OTHER -> Icons.Rounded.Place
}

@Composable
fun SavedPlace.displayName() = label.ifBlank { stringResource(kind.title) }

@Composable
fun SavedPlacesScreen() {
    val nav = LocalNav.current
    var adding by remember { mutableStateOf(false) }
    val places = GoluxStore.myPlaces
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.saved_places), onBack = nav::pop) {
            CircleIconButton(Icons.Rounded.Add, { adding = true }, size = 36.dp, iconSize = 18.dp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            if (places.isEmpty()) EmptyState()
            else Column(Modifier.clip(G.cardShape).background(G.fill)) {
                places.forEachIndexed { i, p ->
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(G.background), contentAlignment = Alignment.Center) {
                            Icon(p.kind.icon, null, tint = G.label, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.displayName(), style = G.body.copy(fontWeight = FontWeight.SemiBold))
                            Text(p.address, style = G.footnote)
                        }
                        CircleIconButton(Icons.Rounded.Close, { GoluxStore.removePlace(p.id) }, size = 32.dp, iconSize = 14.dp)
                    }
                    if (i < places.lastIndex) HorizontalDivider(Modifier.padding(start = 68.dp), 0.5.dp, G.separator)
                }
            }
            CapsuleButton(stringResource(R.string.add_place), { adding = true }, Modifier.fillMaxWidth(), style = com.golux.app.ui.components.CapsuleStyle.Secondary, icon = Icons.Rounded.Add)
        }
    }
    if (adding) AddPlaceSheet { adding = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddPlaceSheet(onDismiss: () -> Unit) {
    var kind by rememberSaveable { mutableIntStateOf(0) }
    var label by rememberSaveable { mutableStateOf("") }
    var address by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.add_place), style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            Segmented(PlaceKind.entries.map { stringResource(it.title) }, kind, { kind = it })
            if (PlaceKind.entries[kind] == PlaceKind.OTHER) FormField(stringResource(R.string.ann_title), label, { label = it })
            FormField(stringResource(R.string.address), address, { address = it; showError = false }, error = if (showError) stringResource(R.string.err_required) else null)
            CapsuleButton(stringResource(R.string.save), {
                if (address.isBlank()) { showError = true; return@CapsuleButton }
                GoluxStore.addPlace(PlaceKind.entries[kind], label, address)
                onDismiss()
            }, Modifier.fillMaxWidth())
        }
    }
}
