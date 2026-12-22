package com.golux.app.ui.driver

import android.widget.Toast
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.core.GoluxStore
import com.golux.app.core.Review
import com.golux.app.ui.LocalNav
import com.golux.app.ui.common.shortTime
import com.golux.app.ui.components.Avatar
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.Card
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.EmptyState
import com.golux.app.ui.components.FormField
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.StarRating
import com.golux.app.ui.theme.G
import com.golux.app.ui.components.TopBar

@Composable
fun BankAccountsScreen() {
    val nav = LocalNav.current
    var adding by remember { mutableStateOf(false) }
    val accounts = GoluxStore.myBankAccounts
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.bank_accounts), onBack = nav::pop) {
            CircleIconButton(Icons.Rounded.Add, { adding = true }, size = 36.dp, iconSize = 18.dp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            if (accounts.isEmpty()) EmptyState()
            accounts.forEach { a ->
                Column(Modifier.fillMaxWidth().clip(G.cardShape).background(G.primary).padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.AccountBalance, null, tint = G.gold, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(a.bank, style = G.headline.copy(color = G.onPrimary))
                    }
                    Spacer(Modifier.height(28.dp))
                    Text("••••  ••••  ${a.last4}", style = G.number.copy(color = G.onPrimary, fontSize = 22.sp, letterSpacing = 2.sp))
                    Spacer(Modifier.height(6.dp))
                    Text(GoluxStore.meDriver.name, style = G.footnote.copy(color = G.onPrimary.copy(alpha = 0.6f)))
                }
            }
            CapsuleButton(stringResource(R.string.add_bank_card), { adding = true }, Modifier.fillMaxWidth(), style = CapsuleStyle.Secondary, icon = Icons.Rounded.Add)
        }
    }
    if (adding) AddBankSheet { adding = false }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddBankSheet(onDismiss: () -> Unit) {
    val banks = listOf("Maybank", "CIMB", "Public Bank", "RHB", "Hong Leong", "AmBank")
    var bank by rememberSaveable { mutableStateOf(banks[0]) }
    var number by rememberSaveable { mutableStateOf("") }
    var showError by rememberSaveable { mutableStateOf(false) }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = G.background) {
        Column(Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp).imePadding(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.add_bank_card), style = G.title, modifier = Modifier.align(Alignment.CenterHorizontally))
            Text(stringResource(R.string.bank_name), style = G.caption)
            androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(banks) { b -> com.golux.app.ui.components.ChoiceChip(b, b == bank, { bank = b }) }
            }
            FormField(
                stringResource(R.string.account_number), number, { number = it.filter { c -> c.isDigit() }.take(16); showError = false },
                keyboard = KeyboardType.Number, error = if (showError) stringResource(R.string.err_required) else null,
            )
            CapsuleButton(stringResource(R.string.save), {
                if (number.length < 8) { showError = true; return@CapsuleButton }
                GoluxStore.addBankAccount(bank, number)
                onDismiss()
            }, Modifier.fillMaxWidth())
        }
    }
}

@Composable
fun DriverReviewsScreen() {
    val nav = LocalNav.current
    val d = GoluxStore.meDriver
    val list = GoluxStore.reviewsFor(d.id)
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.my_reviews), onBack = nav::pop)
        LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                Column(Modifier.fillMaxWidth().clip(G.cardShape).background(G.fill).padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("%.2f".format(d.rating), style = G.number.copy(fontSize = 44.sp))
                    StarRating(Math.round(d.rating).toInt(), size = 20.dp)
                    Spacer(Modifier.height(6.dp))
                    Text(stringResource(R.string.reviews_count, "${d.ratingCount}"), style = G.footnote)
                }
            }
            if (list.isEmpty()) item { EmptyState() }
            items(list, key = { it.orderId }) { ReviewCard(it) }
        }
    }
}

@Composable
fun ReviewCard(r: Review) {
    Card {
        Row(verticalAlignment = Alignment.CenterVertically) {
            val name = GoluxStore.customer(r.customerId)?.name ?: "—"
            Avatar(name, 36.dp)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(name, style = G.callout.copy(fontWeight = FontWeight.SemiBold))
                Text(shortTime(r.timeMillis), style = G.caption)
            }
            StarRating(r.stars, size = 14.dp)
        }
        if (r.tags.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) { r.tags.forEach { Pill(stringResource(it.title), G.gold) } }
        }
        if (r.comment.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(r.comment, style = G.callout)
        }
    }
}

@Composable
fun DocumentsScreen() {
    val nav = LocalNav.current
    val context = LocalContext.current
    val submitted = stringResource(R.string.doc_update_submitted)
    val d = GoluxStore.meDriver
    val docs = GoluxStore.documentsOf(d.id)
    val soon = 45 * 86_400_000L
    Column(Modifier.fillMaxSize()) {
        TopBar(stringResource(R.string.documents), onBack = nav::pop)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Card {
                Text(stringResource(R.string.vehicle), style = G.footnote)
                Spacer(Modifier.height(6.dp))
                Text(d.vehicle, style = G.headline)
                Text(d.plate, style = G.callout.copy(color = G.secondaryLabel))
            }
            Column(Modifier.clip(G.cardShape).background(G.fill)) {
                docs.forEachIndexed { i, doc ->
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(40.dp).clip(CircleShape).background(G.background), contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Description, null, tint = G.label, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(doc.type.title), style = G.body.copy(fontWeight = FontWeight.SemiBold))
                            Text(doc.number, style = G.caption)
                            Text(stringResource(R.string.expires_on, dateOnly(doc.expiryMillis)), style = G.footnote)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            when {
                                doc.updatePending -> Pill(stringResource(R.string.review_pending), G.orange)
                                doc.expiryMillis - System.currentTimeMillis() < soon -> Pill(stringResource(R.string.doc_expiring), G.orange)
                                else -> Pill(stringResource(R.string.doc_valid), G.green)
                            }
                            if (!doc.updatePending) {
                                Spacer(Modifier.height(6.dp))
                                CapsuleButton(stringResource(R.string.update_doc), {
                                    GoluxStore.requestDocumentUpdate(d.id, doc.type)
                                    Toast.makeText(context, submitted, Toast.LENGTH_SHORT).show()
                                }, style = CapsuleStyle.Outline, height = 32.dp)
                            }
                        }
                    }
                    if (i < docs.lastIndex) HorizontalDivider(Modifier.padding(start = 68.dp), 0.5.dp, G.separator)
                }
            }
            if (docs.isEmpty()) EmptyState()
        }
    }
}

@Composable
private fun dateOnly(millis: Long): String =
    java.text.DateFormat.getDateInstance(java.text.DateFormat.MEDIUM, com.golux.app.ui.common.locale()).format(java.util.Date(millis))

