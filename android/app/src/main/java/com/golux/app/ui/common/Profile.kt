package com.golux.app.ui.common

import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Place
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Campaign
import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.AppLanguage
import com.golux.app.BuildConfig
import com.golux.app.R
import com.golux.app.Session
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.ui.LanguageSheet
import com.golux.app.ui.LocalNav
import com.golux.app.ui.LocalRole
import com.golux.app.ui.Route
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.Group
import com.golux.app.ui.components.GroupRow
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G

/** Demo content pages under 「我」. */
enum class MePage(val title: Int) {
    NOTIFICATIONS(R.string.me_notifications), PRIVACY(R.string.me_privacy), HELP(R.string.me_help), ABOUT(R.string.me_about)
}

@Composable
fun ProfileScreen() {
    val role = LocalRole.current
    val nav = LocalNav.current
    val context = LocalContext.current
    var showLanguage by remember { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    val deletedMsg = stringResource(R.string.account_deleted)
    val resetDone = stringResource(R.string.reset_demo_done)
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
            Card(color = G.primary, padding = PaddingValues(20.dp)) {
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
                    GroupRow(stringResource(R.string.role_company), Icons.Rounded.Apartment, GoluxStore.company(d.companyId)?.name, showDivider = false)
                }
            }

            Group {
                GroupRow(stringResource(R.string.edit_profile), Icons.Rounded.Edit) { nav.push(Route.EditProfile) }
                when (role) {
                    Role.CUSTOMER -> GroupRow(stringResource(R.string.saved_places), Icons.Rounded.Place, "${GoluxStore.myPlaces.size}", showDivider = false) { nav.push(Route.SavedPlaces) }
                    Role.DRIVER -> {
                        val d = GoluxStore.meDriver
                        GroupRow(stringResource(R.string.my_reviews), Icons.Rounded.Star, "★ %.2f".format(d.rating)) { nav.push(Route.Reviews) }
                        GroupRow(stringResource(R.string.documents), Icons.Rounded.Description) { nav.push(Route.Documents) }
                        GroupRow(stringResource(R.string.bank_accounts), Icons.Rounded.AccountBalance, "${GoluxStore.myBankAccounts.size}", showDivider = false) { nav.push(Route.BankAccounts) }
                    }
                    Role.COMPANY -> {
                        GroupRow(stringResource(R.string.driver_management), Icons.Rounded.Groups, "${GoluxStore.companyDrivers.size}") { nav.push(Route.Drivers) }
                        GroupRow(stringResource(R.string.revenue), Icons.Rounded.BarChart, showDivider = false) { nav.push(Route.Revenue) }
                    }
                    Role.ADMIN -> GroupRow(stringResource(R.string.announcement), Icons.Rounded.Campaign, showDivider = false) { nav.push(Route.Announcement) }
                }
            }

            Group {
                GroupRow(stringResource(R.string.language), Icons.Rounded.Language, AppLanguage.current().label) { showLanguage = true }
                GroupRow(stringResource(R.string.me_notifications), Icons.Rounded.Notifications) { nav.push(Route.InfoPage(MePage.NOTIFICATIONS)) }
                GroupRow(stringResource(R.string.me_privacy), Icons.Rounded.Lock) { nav.push(Route.InfoPage(MePage.PRIVACY)) }
                GroupRow(stringResource(R.string.me_help), Icons.AutoMirrored.Rounded.HelpOutline) { nav.push(Route.InfoPage(MePage.HELP)) }
                GroupRow(stringResource(R.string.me_about), Icons.Rounded.Info, BuildConfig.VERSION_NAME, showDivider = false) {
                    nav.push(Route.InfoPage(MePage.ABOUT))
                }
            }

            Group {
                GroupRow(stringResource(R.string.reset_demo), Icons.Rounded.Restore, showDivider = false) { confirmReset = true }
            }

            CapsuleButton(stringResource(R.string.sign_out), { Session.signOut() }, Modifier.fillMaxWidth(), style = CapsuleStyle.Destructive)
            if (role != Role.ADMIN) {
                Text(
                    stringResource(R.string.delete_account), style = G.footnote,
                    modifier = Modifier.align(Alignment.CenterHorizontally).clip(CircleShape).clickable { confirmDelete = true }.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
    if (showLanguage) LanguageSheet { showLanguage = false }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            containerColor = G.background,
            title = { Text(stringResource(R.string.delete_account), style = G.title) },
            text = { Text(stringResource(R.string.delete_account_confirm), style = G.callout) },
            confirmButton = {
                TextButton({
                    confirmDelete = false
                    GoluxStore.deleteAccount(role, id)
                    Session.signOut()
                    Toast.makeText(context, deletedMsg, Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.delete), color = G.red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton({ confirmDelete = false }) { Text(stringResource(R.string.cancel), color = G.label) } },
        )
    }
    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            containerColor = G.background,
            title = { Text(stringResource(R.string.reset_demo), style = G.title) },
            text = { Text(stringResource(R.string.reset_demo_confirm), style = G.callout) },
            confirmButton = {
                TextButton({
                    confirmReset = false
                    GoluxStore.resetDemo()
                    Toast.makeText(context, resetDone, Toast.LENGTH_SHORT).show()
                }) { Text(stringResource(R.string.reset), color = G.red, fontWeight = FontWeight.SemiBold) }
            },
            dismissButton = { TextButton({ confirmReset = false }) { Text(stringResource(R.string.cancel), color = G.label) } },
        )
    }
}

@Composable
fun MeInfoScreen(page: MePage) {
    val nav = LocalNav.current
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(page.title), onBack = nav::pop)
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (page) {
                MePage.NOTIFICATIONS -> {
                    var orders by rememberSaveable { mutableStateOf(true) }
                    var messages by rememberSaveable { mutableStateOf(true) }
                    var promos by rememberSaveable { mutableStateOf(false) }
                    Group {
                        ToggleRow(stringResource(R.string.notif_orders), orders) { orders = it }
                        HorizontalDivider(Modifier.padding(start = 16.dp), 0.5.dp, G.separator)
                        ToggleRow(stringResource(R.string.notif_messages), messages) { messages = it }
                        HorizontalDivider(Modifier.padding(start = 16.dp), 0.5.dp, G.separator)
                        ToggleRow(stringResource(R.string.notif_promos), promos) { promos = it }
                    }
                    DemoNote(stringResource(R.string.notif_note))
                }
                MePage.PRIVACY -> {
                    InfoBlock(R.string.privacy_t1, R.string.privacy_b1)
                    InfoBlock(R.string.privacy_t2, R.string.privacy_b2)
                    InfoBlock(R.string.privacy_t3, R.string.privacy_b3)
                }
                MePage.HELP -> {
                    InfoBlock(R.string.faq_q1, R.string.faq_a1)
                    InfoBlock(R.string.faq_q2, R.string.faq_a2)
                    InfoBlock(R.string.faq_q3, R.string.faq_a3)
                    InfoBlock(R.string.faq_q4, R.string.faq_a4)
                    InfoBlock(R.string.help_contact, R.string.help_contact_desc)
                }
                MePage.ABOUT -> {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Spacer(Modifier.height(12.dp))
                        Image(painterResource(R.drawable.brand_mark), null, Modifier.size(80.dp))
                        Spacer(Modifier.height(14.dp))
                        Text("Golux", style = G.number.copy(fontSize = 28.sp))
                        Spacer(Modifier.height(6.dp))
                        Pill(stringResource(R.string.demo_badge), G.gold)
                    }
                    Group {
                        GroupRow(stringResource(R.string.version_label), value = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})", showDivider = false)
                    }
                    Text(stringResource(R.string.about_desc), style = G.callout.copy(lineHeight = 22.sp))
                    DemoNote(stringResource(R.string.demo_notice))
                }
            }
        }
    }
}

@Composable
private fun ToggleRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = G.body, modifier = Modifier.weight(1f))
        Switch(
            checked, onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = G.green, checkedThumbColor = G.onPrimary, uncheckedTrackColor = G.fillStrong, uncheckedBorderColor = G.fillStrong, uncheckedThumbColor = G.onPrimary),
        )
    }
}

@Composable
private fun InfoBlock(title: Int, body: Int) {
    Card {
        Text(stringResource(title), style = G.body.copy(fontWeight = FontWeight.SemiBold))
        Spacer(Modifier.height(6.dp))
        Text(stringResource(body), style = G.callout.copy(color = G.secondaryLabel, lineHeight = 21.sp))
    }
}
