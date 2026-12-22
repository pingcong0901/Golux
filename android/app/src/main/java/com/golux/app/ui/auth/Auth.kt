package com.golux.app.ui.auth

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Apartment
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.golux.app.R
import com.golux.app.Session
import com.golux.app.core.GoluxStore
import com.golux.app.core.Role
import com.golux.app.core.Verification
import com.golux.app.ui.LanguageSheet
import com.golux.app.ui.common.DemoNote
import com.golux.app.ui.components.CapsuleButton
import com.golux.app.ui.components.CapsuleStyle
import com.golux.app.ui.components.CircleIconButton
import com.golux.app.ui.components.FitText
import com.golux.app.ui.components.FormField
import com.golux.app.ui.components.IdChip
import com.golux.app.ui.components.Pill
import com.golux.app.ui.components.Segmented
import com.golux.app.ui.components.TopBar
import com.golux.app.ui.theme.G
import kotlinx.coroutines.delay

val Role.icon: ImageVector get() = when (this) {
    Role.CUSTOMER -> Icons.Rounded.Person
    Role.DRIVER -> Icons.Rounded.DirectionsCar
    Role.COMPANY -> Icons.Rounded.Apartment
    Role.ADMIN -> Icons.Rounded.AdminPanelSettings
}

private const val STEP_PHONE = 0
private const val STEP_OTP = 1
private const val STEP_REGISTER = 2

/**
 * Sign-in flow: phone number → verification code → (new number) registration.
 * Demo only: no SMS is sent, the code is [GoluxStore.DEMO_OTP].
 */
@Composable
fun AuthFlow(initialStep: Int = STEP_PHONE, initialPhone: String = "") {
    var step by rememberSaveable { mutableIntStateOf(initialStep) }
    var phone by rememberSaveable { mutableStateOf(initialPhone) }
    BackHandler(enabled = step != STEP_PHONE) { step-- }
    Box(Modifier.fillMaxSize().background(G.background)) {
        when (step) {
            STEP_PHONE -> PhoneStep(phone, { phone = it }) { step = STEP_OTP }
            STEP_OTP -> OtpStep(phone, onBack = { step = STEP_PHONE }) {
                val account = GoluxStore.findAccount(phone)
                if (account != null) Session.signIn(account.role, account.id) else step = STEP_REGISTER
            }
            else -> RegisterStep(phone, onBack = { step = STEP_PHONE })
        }
    }
}

/** Screenshot hooks. */
@Composable fun OtpPreview() = AuthFlow(STEP_OTP, "123456789")
@Composable fun RegisterPreview() = AuthFlow(STEP_REGISTER, "123456789")

@Composable
private fun PhoneStep(phone: String, onPhone: (String) -> Unit, onNext: () -> Unit) {
    var showLanguage by remember { mutableStateOf(false) }
    var showError by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().imePadding()) {
        Box(Modifier.fillMaxWidth().height(48.dp).padding(horizontal = 12.dp)) {
            Text(stringResource(R.string.login_title), style = G.title, modifier = Modifier.align(Alignment.Center))
            CircleIconButton(Icons.Rounded.Language, { showLanguage = true }, Modifier.align(Alignment.CenterEnd), size = 36.dp, iconSize = 18.dp)
        }
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp)) {
            Spacer(Modifier.height(20.dp))
            Image(painterResource(R.drawable.brand_mark), null, Modifier.size(64.dp))
            Spacer(Modifier.height(20.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Golux", fontSize = 38.sp, fontWeight = FontWeight.Bold, color = G.label, letterSpacing = (-1).sp)
                Spacer(Modifier.width(10.dp))
                Pill(stringResource(R.string.demo_badge), G.gold)
            }
            Text(stringResource(R.string.welcome_tagline), style = G.body.copy(color = G.secondaryLabel))
            Spacer(Modifier.height(32.dp))
            FormField(
                stringResource(R.string.phone_number), phone, { onPhone(it.filter { c -> c.isDigit() || c == ' ' || c == '-' }.take(14)); showError = false },
                hint = stringResource(R.string.phone_hint), keyboard = KeyboardType.Phone, prefix = "+60",
                error = if (showError) stringResource(R.string.err_phone) else null,
            )
            Spacer(Modifier.height(16.dp))
            CapsuleButton(stringResource(R.string.get_code), {
                if (GoluxStore.isValidPhone(phone)) onNext() else showError = true
            }, Modifier.fillMaxWidth())
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.terms_note), style = G.caption, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())

            Spacer(Modifier.height(32.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                HorizontalDivider(Modifier.weight(1f), 0.5.dp, G.separator)
                Text(stringResource(R.string.demo_accounts), style = G.footnote, modifier = Modifier.padding(horizontal = 12.dp))
                HorizontalDivider(Modifier.weight(1f), 0.5.dp, G.separator)
            }
            Spacer(Modifier.height(16.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Role.entries.forEach { r -> DemoRoleButton(r) { Session.signIn(r) } }
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.demo_accounts_hint), style = G.caption, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(20.dp))
            DemoNote(stringResource(R.string.demo_notice))
            Spacer(Modifier.height(20.dp))
        }
    }
    if (showLanguage) LanguageSheet { showLanguage = false }
}

@Composable
private fun DemoRoleButton(role: Role, onClick: () -> Unit) {
    Column(
        Modifier.width(76.dp).clip(RoundedCornerShape(16.dp)).clickable(remember { MutableInteractionSource() }, null, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(60.dp).clip(CircleShape).background(G.fill), contentAlignment = Alignment.Center) {
            Icon(role.icon, null, tint = G.label, modifier = Modifier.size(26.dp))
        }
        Spacer(Modifier.height(8.dp))
        FitText(stringResource(role.title), G.footnote.copy(color = G.label, fontWeight = FontWeight.Medium, textAlign = TextAlign.Center))
    }
}

@Composable
private fun OtpStep(phone: String, onBack: () -> Unit, onVerified: () -> Unit) {
    val context = LocalContext.current
    var code by rememberSaveable { mutableStateOf("") }
    var wrong by rememberSaveable { mutableStateOf(false) }
    var seconds by rememberSaveable { mutableIntStateOf(60) }
    val resent = stringResource(R.string.otp_resent)
    val focus = remember { FocusRequester() }
    LaunchedEffect(seconds) { if (seconds > 0) { delay(1000); seconds-- } }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(stringResource(R.string.otp_title), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp)) {
            Text(stringResource(R.string.otp_sent, GoluxStore.displayPhone(phone)), style = G.body.copy(color = G.secondaryLabel))
            Spacer(Modifier.height(24.dp))
            BasicTextField(
                code,
                { v ->
                    code = v.filter { it.isDigit() }.take(6); wrong = false
                    if (code.length == 6) { if (code == GoluxStore.DEMO_OTP) onVerified() else wrong = true }
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.focusRequester(focus),
                decorationBox = {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        (0 until 6).forEach { i ->
                            val active = i == code.length
                            Box(
                                Modifier.weight(1f).aspectRatio(0.82f).clip(RoundedCornerShape(14.dp)).background(G.fill)
                                    .border(if (wrong) 1.dp else if (active) 1.5.dp else 0.dp, if (wrong) G.red else if (active) G.label else Color.Transparent, RoundedCornerShape(14.dp)),
                                contentAlignment = Alignment.Center,
                            ) { Text(code.getOrNull(i)?.toString() ?: "", style = G.number.copy(fontSize = 24.sp)) }
                        }
                    }
                },
            )
            if (wrong) {
                Spacer(Modifier.height(10.dp))
                Text(stringResource(R.string.otp_wrong), style = G.footnote.copy(color = G.red))
            }
            Spacer(Modifier.height(20.dp))
            DemoNote(stringResource(R.string.otp_demo_hint))
            Spacer(Modifier.height(20.dp))
            Text(
                if (seconds > 0) stringResource(R.string.otp_resend_in, "$seconds") else stringResource(R.string.otp_resend),
                style = G.callout.copy(color = if (seconds > 0) G.secondaryLabel else G.label, fontWeight = FontWeight.SemiBold),
                modifier = Modifier.align(Alignment.CenterHorizontally).clip(CircleShape)
                    .clickable(enabled = seconds == 0) { seconds = 60; Toast.makeText(context, resent, Toast.LENGTH_SHORT).show() }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun RegisterStep(phone: String, onBack: () -> Unit) {
    val roles = listOf(Role.CUSTOMER, Role.DRIVER, Role.COMPANY)
    var roleIndex by rememberSaveable { mutableIntStateOf(0) }
    var showErrors by rememberSaveable { mutableStateOf(false) }
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var ic by rememberSaveable { mutableStateOf("") }
    var license by rememberSaveable { mutableStateOf("") }
    var vehicle by rememberSaveable { mutableStateOf("") }
    var plate by rememberSaveable { mutableStateOf("") }
    var companyId by rememberSaveable { mutableStateOf(GoluxStore.companies.firstOrNull { it.verification == Verification.VERIFIED }?.id ?: "") }
    var companyName by rememberSaveable { mutableStateOf("") }
    var ssm by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    val role = roles[roleIndex]
    val required = stringResource(R.string.err_required)
    fun err(v: String) = if (showErrors && v.isBlank()) required else null

    val fields = when (role) {
        Role.DRIVER -> listOf(name, ic, license, vehicle, plate)
        Role.COMPANY -> listOf(companyName, ssm, city, name)
        else -> listOf(name)
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        TopBar(stringResource(R.string.register_title), onBack = onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(stringResource(R.string.register_new_phone, GoluxStore.displayPhone(phone)), style = G.body.copy(color = G.secondaryLabel))
            Text(stringResource(R.string.register_as), style = G.footnote)
            Segmented(roles.map { stringResource(it.title) }, roleIndex, { roleIndex = it; showErrors = false })
            when (role) {
                Role.COMPANY -> {
                    FormField(stringResource(R.string.company_name), companyName, { companyName = it }, error = err(companyName))
                    FormField(stringResource(R.string.ssm_number), ssm, { ssm = it }, error = err(ssm))
                    FormField(stringResource(R.string.city), city, { city = it }, error = err(city))
                    FormField(stringResource(R.string.contact_person), name, { name = it }, error = err(name))
                }
                Role.DRIVER -> {
                    FormField(stringResource(R.string.full_name), name, { name = it }, error = err(name))
                    FormField(stringResource(R.string.ic_number), ic, { ic = it }, error = err(ic))
                    FormField(stringResource(R.string.license_number), license, { license = it }, error = err(license))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FormField(stringResource(R.string.vehicle_model), vehicle, { vehicle = it }, Modifier.weight(1f), hint = "Toyota Alphard", error = err(vehicle))
                        FormField(stringResource(R.string.plate_number), plate, { plate = it }, Modifier.weight(1f), hint = "VAA 1234", error = err(plate))
                    }
                    Text(stringResource(R.string.select_company), style = G.caption)
                    Column(Modifier.clip(G.cardShape).background(G.fill)) {
                        val list = GoluxStore.companies.filter { it.verification == Verification.VERIFIED && !it.suspended }
                        list.forEachIndexed { i, c ->
                            Row(Modifier.fillMaxWidth().clickable { companyId = c.id }.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.name, style = G.body)
                                    Text(c.city, style = G.footnote)
                                }
                                if (c.id == companyId) Icon(Icons.Rounded.Check, null, tint = G.label)
                            }
                            if (i < list.lastIndex) HorizontalDivider(Modifier.padding(start = 16.dp), 0.5.dp, G.separator)
                        }
                    }
                }
                else -> {
                    FormField(stringResource(R.string.full_name), name, { name = it }, error = err(name))
                    FormField(stringResource(R.string.email_optional), email, { email = it }, keyboard = KeyboardType.Email)
                }
            }
            if (role != Role.CUSTOMER) DemoNote(stringResource(R.string.review_desc_pending))
        }
        CapsuleButton(
            stringResource(if (role == Role.CUSTOMER) R.string.register_title else R.string.submit_review),
            {
                if (fields.any { it.isBlank() }) { showErrors = true; return@CapsuleButton }
                when (role) {
                    Role.DRIVER -> Session.signIn(role, GoluxStore.registerDriver(phone, name, ic, license, vehicle, plate, companyId).id)
                    Role.COMPANY -> Session.signIn(role, GoluxStore.registerCompany(phone, companyName, ssm, city, name).id)
                    else -> Session.signIn(role, GoluxStore.registerCustomer(phone, name, email).id)
                }
            },
            Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp),
        )
    }
}

/** Shown to drivers / companies until the platform approves them (and to suspended accounts). */
@Composable
fun ReviewStatusScreen(role: Role, id: String, gate: GoluxStore.Gate) {
    val context = LocalContext.current
    val stillPending = stringResource(R.string.review_title_pending)
    val (icon, color, title, desc) = when (gate) {
        GoluxStore.Gate.REJECTED -> Quad(Icons.Rounded.ErrorOutline, G.red, R.string.review_title_rejected, R.string.review_desc_rejected)
        GoluxStore.Gate.SUSPENDED -> Quad(Icons.Rounded.Block, G.secondaryLabel, R.string.review_title_suspended, R.string.review_desc_suspended)
        else -> Quad(Icons.Rounded.HourglassTop, G.orange, R.string.review_title_pending, R.string.review_desc_pending)
    }
    val name = GoluxStore.nameOf(id) ?: "—"
    Column(Modifier.fillMaxSize().background(G.background)) {
        TopBar(stringResource(role.title))
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(32.dp))
            Box(Modifier.size(96.dp).clip(CircleShape).background(color.copy(alpha = 0.12f)), contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = color, modifier = Modifier.size(44.dp))
            }
            Spacer(Modifier.height(24.dp))
            Text(stringResource(title), style = G.number.copy(fontSize = 24.sp), textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            Text(stringResource(desc), style = G.body.copy(color = G.secondaryLabel), textAlign = TextAlign.Center)
            Spacer(Modifier.height(28.dp))
            Column(Modifier.fillMaxWidth().clip(G.cardShape).background(G.fill).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = G.headline, modifier = Modifier.weight(1f))
                    Pill(stringResource(title), color)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(R.string.my_id), style = G.footnote, modifier = Modifier.weight(1f))
                    IdChip(id)
                }
            }
        }
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 20.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (gate) {
                GoluxStore.Gate.REJECTED -> CapsuleButton(stringResource(R.string.resubmit), { GoluxStore.resubmit(id) }, Modifier.fillMaxWidth())
                GoluxStore.Gate.PENDING -> CapsuleButton(stringResource(R.string.refresh_status), {
                    // Approval happens on the platform side; state is shared, so the screen updates by itself.
                    Toast.makeText(context, stillPending, Toast.LENGTH_SHORT).show()
                }, Modifier.fillMaxWidth(), style = CapsuleStyle.Secondary)
                else -> Unit
            }
            CapsuleButton(stringResource(R.string.sign_out), { Session.signOut() }, Modifier.fillMaxWidth().alpha(1f), style = CapsuleStyle.Destructive)
        }
    }
}

private data class Quad(val icon: ImageVector, val color: Color, val title: Int, val desc: Int)
