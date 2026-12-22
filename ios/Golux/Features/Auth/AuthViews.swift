import SwiftUI

/// Sign-in flow: phone number → verification code → (new number) registration.
/// Demo only: no SMS is sent, the code is `GoluxStore.demoOTP`. Mirrors Android ui/auth/Auth.kt.
struct AuthFlowView: View {
    let signIn: (Role, String) -> Void
    @Environment(GoluxStore.self) private var store
    @State private var path: [Step] = []
    @State private var phone = ""

    enum Step: Hashable { case otp, register }

    var body: some View {
        NavigationStack(path: $path) {
            PhoneStepView(phone: $phone) { path.append(.otp) } demo: { role in
                signIn(role, store.demoAccount(role).id)
            }
            .navigationDestination(for: Step.self) { step in
                switch step {
                case .otp:
                    OTPStepView(phone: phone) {
                        if let account = store.findAccount(phone: phone) {
                            signIn(account.role, account.id)
                        } else {
                            path.append(.register)
                        }
                    }
                case .register:
                    RegisterStepView(phone: phone, signIn: signIn)
                }
            }
        }
    }
}

private struct PhoneStepView: View {
    @Binding var phone: String
    let next: () -> Void
    let demo: (Role) -> Void
    @State private var showError = false

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 0) {
                Image("BrandMark").resizable().frame(width: 64, height: 64).padding(.top, 20)
                HStack(spacing: 10) {
                    Text("Golux").font(.system(size: 38, weight: .bold)).tracking(-1)
                    Pill(text: L("demo_badge"), color: G.gold)
                }
                .padding(.top, 20)
                Text(L("welcome_tagline")).foregroundStyle(G.secondaryLabel)

                FormField(label: L("phone_number"), text: $phone, hint: L("phone_hint"),
                          error: showError ? L("err_phone") : nil, keyboard: .phonePad, prefix: "+60")
                    .padding(.top, 32)
                    .onChange(of: phone) { showError = false }
                Button(L("get_code")) {
                    if GoluxStore.isValidPhone(phone) { next() } else { showError = true }
                }
                .buttonStyle(.capsule)
                .padding(.top, 16)
                Text(L("terms_note")).font(.caption2).foregroundStyle(G.secondaryLabel)
                    .multilineTextAlignment(.center).frame(maxWidth: .infinity).padding(.top, 12)

                HStack(spacing: 12) {
                    Rectangle().fill(G.separator).frame(height: 0.5)
                    Text(L("demo_accounts")).font(.footnote).foregroundStyle(G.secondaryLabel).fixedSize()
                    Rectangle().fill(G.separator).frame(height: 0.5)
                }
                .padding(.top, 32)
                HStack {
                    ForEach(Role.allCases) { role in
                        Button { demo(role) } label: {
                            VStack(spacing: 8) {
                                Image(systemName: role.symbol)
                                    .font(.system(size: 22, weight: .medium))
                                    .foregroundStyle(G.label)
                                    .frame(width: 60, height: 60)
                                    .background(G.fill, in: Circle())
                                Text(L(role.titleKey)).font(.footnote.weight(.medium)).foregroundStyle(G.label)
                                    .lineLimit(1).minimumScaleFactor(0.7)
                            }
                            .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.top, 16)
                Text(L("demo_accounts_hint")).font(.caption2).foregroundStyle(G.secondaryLabel)
                    .frame(maxWidth: .infinity).padding(.top, 10)
                DemoNote(text: L("demo_notice")).padding(.vertical, 20)
            }
            .padding(.horizontal, 24)
        }
        .scrollDismissesKeyboard(.interactively)
        .goluxPage(L("login_title"))
        .toolbar { ToolbarItem(placement: .topBarTrailing) { LanguageMenu() } }
    }
}

private struct OTPStepView: View {
    let phone: String
    let verified: () -> Void
    @State private var code = ""
    @State private var wrong = false
    @State private var seconds = 60
    @State private var resent = false
    @FocusState private var focused: Bool
    private let timer = Timer.publish(every: 1, on: .main, in: .common).autoconnect()

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) {
                Text(L("otp_sent", GoluxStore.displayPhone(phone))).foregroundStyle(G.secondaryLabel)
                ZStack {
                    // Native one-time-code field; the boxes below only display it.
                    TextField("", text: $code)
                        .keyboardType(.numberPad)
                        .textContentType(.oneTimeCode)
                        .focused($focused)
                        .opacity(0.01)
                        .onChange(of: code) { _, new in
                            let digits = String(new.filter(\.isNumber).prefix(6))
                            if digits != new { code = digits; return }
                            wrong = false
                            if digits.count == 6 {
                                if digits == GoluxStore.demoOTP { verified() } else { wrong = true }
                            }
                        }
                    HStack(spacing: 10) {
                        ForEach(0..<6, id: \.self) { i in
                            let chars = Array(code)
                            let active = i == chars.count
                            Text(i < chars.count ? String(chars[i]) : "")
                                .font(.system(size: 24, weight: .bold))
                                .frame(maxWidth: .infinity)
                                .aspectRatio(0.82, contentMode: .fit)
                                .background(G.fill, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
                                .overlay {
                                    RoundedRectangle(cornerRadius: 14, style: .continuous)
                                        .strokeBorder(wrong ? G.red : (active ? G.label : .clear), lineWidth: active ? 1.5 : 1)
                                }
                        }
                    }
                    .contentShape(Rectangle())
                    .onTapGesture { focused = true }
                }
                if wrong { Text(L("otp_wrong")).font(.footnote).foregroundStyle(G.red) }
                DemoNote(text: L("otp_demo_hint"))
                Button {
                    seconds = 60
                    resent = true
                } label: {
                    Text(seconds > 0 ? L("otp_resend_in", "\(seconds)") : L("otp_resend"))
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(seconds > 0 ? G.secondaryLabel : G.label)
                        .padding(.horizontal, 16).padding(.vertical, 10)
                }
                .buttonStyle(.plain)
                .disabled(seconds > 0)
                .frame(maxWidth: .infinity)
            }
            .padding(24)
        }
        .goluxPage(L("otp_title"))
        .onAppear { focused = true }
        .onReceive(timer) { _ in if seconds > 0 { seconds -= 1 } }
        .alert(L("otp_resent"), isPresented: $resent) { Button(L("ok")) {} }
    }
}

private struct RegisterStepView: View {
    let phone: String
    let signIn: (Role, String) -> Void
    @Environment(GoluxStore.self) private var store
    private let roles: [Role] = [.customer, .driver, .company]
    @State private var roleIndex = 0
    @State private var showErrors = false
    @State private var name = ""
    @State private var email = ""
    @State private var ic = ""
    @State private var license = ""
    @State private var vehicle = ""
    @State private var plate = ""
    @State private var companyID = ""
    @State private var companyName = ""
    @State private var ssm = ""
    @State private var city = ""

    private var role: Role { roles[roleIndex] }
    private func err(_ v: String) -> String? { showErrors && v.trimmingCharacters(in: .whitespaces).isEmpty ? L("err_required") : nil }

    private var required: [String] {
        switch role {
        case .driver: [name, ic, license, vehicle, plate]
        case .company: [companyName, ssm, city, name]
        default: [name]
        }
    }

    var body: some View {
        let companies = store.companies.filter { $0.verification == .verified && !$0.suspended }
        ScrollView {
            VStack(alignment: .leading, spacing: 14) {
                Text(L("register_new_phone", GoluxStore.displayPhone(phone))).foregroundStyle(G.secondaryLabel)
                Text(L("register_as")).font(.footnote).foregroundStyle(G.secondaryLabel)
                SegmentedPicker(options: roles.map { L($0.titleKey) }, selection: $roleIndex)
                    .onChange(of: roleIndex) { showErrors = false }
                switch role {
                case .company:
                    FormField(label: L("company_name"), text: $companyName, error: err(companyName))
                    FormField(label: L("ssm_number"), text: $ssm, error: err(ssm))
                    FormField(label: L("city"), text: $city, error: err(city))
                    FormField(label: L("contact_person"), text: $name, error: err(name))
                case .driver:
                    FormField(label: L("full_name"), text: $name, error: err(name))
                    FormField(label: L("ic_number"), text: $ic, error: err(ic))
                    FormField(label: L("license_number"), text: $license, error: err(license))
                    HStack(alignment: .top, spacing: 10) {
                        FormField(label: L("vehicle_model"), text: $vehicle, hint: "Toyota Alphard", error: err(vehicle))
                        FormField(label: L("plate_number"), text: $plate, hint: "VAA 1234", error: err(plate))
                    }
                    Text(L("select_company")).font(.caption).foregroundStyle(G.secondaryLabel)
                    VStack(spacing: 0) {
                        ForEach(companies) { c in
                            Button { companyID = c.id } label: {
                                HStack {
                                    VStack(alignment: .leading, spacing: 2) {
                                        Text(c.name).foregroundStyle(G.label)
                                        Text(c.city).font(.footnote).foregroundStyle(G.secondaryLabel)
                                    }
                                    Spacer()
                                    if c.id == (companyID.isEmpty ? companies.first?.id : companyID) {
                                        Image(systemName: "checkmark").fontWeight(.semibold)
                                    }
                                }
                                .padding(16)
                                .contentShape(Rectangle())
                            }
                            .buttonStyle(.plain)
                            if c.id != companies.last?.id { Divider().padding(.leading, 16) }
                        }
                    }
                    .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
                default:
                    FormField(label: L("full_name"), text: $name, error: err(name))
                    FormField(label: L("email_optional"), text: $email, keyboard: .emailAddress)
                }
                if role != .customer { DemoNote(text: L("review_desc_pending")) }
            }
            .padding(G.pagePadding)
        }
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom) {
            Button(L(role == .customer ? "register_title" : "submit_review")) { submit(companies) }
                .buttonStyle(.capsule)
                .padding(.horizontal, G.pagePadding)
                .padding(.vertical, 12)
                .background(G.background)
        }
        .goluxPage(L("register_title"))
    }

    private func submit(_ companies: [Company]) {
        guard required.allSatisfy({ !$0.trimmingCharacters(in: .whitespaces).isEmpty }) else { showErrors = true; return }
        switch role {
        case .driver:
            let d = store.registerDriver(phone: phone, name: name, ic: ic, license: license, vehicle: vehicle, plate: plate,
                                         companyID: companyID.isEmpty ? (companies.first?.id ?? "") : companyID)
            signIn(.driver, d.id)
        case .company:
            signIn(.company, store.registerCompany(phone: phone, name: companyName, ssm: ssm, city: city, contact: name).id)
        default:
            signIn(.customer, store.registerCustomer(phone: phone, name: name, email: email).id)
        }
    }
}

/// Shown to drivers / companies until the platform approves them (and to suspended accounts).
struct ReviewStatusView: View {
    let role: Role
    let id: String
    let gate: GoluxStore.Gate
    let signOut: () -> Void
    @Environment(GoluxStore.self) private var store
    @State private var stillPending = false

    private var look: (symbol: String, color: Color, title: String, desc: String) {
        switch gate {
        case .rejected: ("exclamationmark.circle.fill", G.red, "review_title_rejected", "review_desc_rejected")
        case .suspended: ("nosign", G.secondaryLabel, "review_title_suspended", "review_desc_suspended")
        default: ("hourglass", G.orange, "review_title_pending", "review_desc_pending")
        }
    }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 10) {
                    Image(systemName: look.symbol)
                        .font(.system(size: 40, weight: .semibold))
                        .foregroundStyle(look.color)
                        .frame(width: 96, height: 96)
                        .background(look.color.opacity(0.12), in: Circle())
                        .padding(.top, 32)
                        .padding(.bottom, 14)
                    Text(L(look.title)).font(.system(size: 24, weight: .bold))
                    Text(L(look.desc)).foregroundStyle(G.secondaryLabel).multilineTextAlignment(.center)
                    VStack(spacing: 12) {
                        HStack {
                            Text(store.nameOf(id) ?? "—").font(.headline)
                            Spacer()
                            Pill(text: L(look.title), color: look.color)
                        }
                        HStack {
                            Text(L("my_id")).font(.footnote).foregroundStyle(G.secondaryLabel)
                            Spacer()
                            IDChip(id: id)
                        }
                    }
                    .card()
                    .padding(.top, 18)
                }
                .padding(24)
            }
            .safeAreaInset(edge: .bottom) {
                VStack(spacing: 10) {
                    if gate == .rejected {
                        Button(L("resubmit")) { store.resubmit(id) }.buttonStyle(.capsule)
                    } else if gate == .pending {
                        // Approval happens on the platform side; state is shared, so this view updates by itself.
                        Button(L("refresh_status")) { stillPending = true }.buttonStyle(.capsule(.secondary))
                    }
                    Button(L("sign_out"), action: signOut).buttonStyle(.capsule(.destructive))
                }
                .padding(.horizontal, G.pagePadding)
                .padding(.vertical, 12)
                .background(G.background)
            }
            .goluxPage(L(role.titleKey))
            .alert(L("review_title_pending"), isPresented: $stillPending) { Button(L("ok")) {} }
        }
    }
}
