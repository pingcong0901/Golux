import SwiftUI

/// Account details for the platform (any customer / driver / company) and for a company
/// (its own drivers). The platform approves, rejects and suspends; a company suspends its drivers.
struct UserDetailView: View {
    let id: String
    @Environment(GoluxStore.self) private var store
    @Environment(\.currentRole) private var viewer

    var body: some View {
        let customer = store.customer(id)
        let driver = store.driver(id)
        let company = store.company(id)
        let name = customer?.name ?? driver?.name ?? company?.name
        let kind: Role = customer != nil ? .customer : (driver != nil ? .driver : .company)
        let verification = driver?.verification ?? company?.verification
        let suspended = customer?.suspended ?? driver?.suspended ?? company?.suspended ?? false
        let orders = store.ordersOf(id)

        ScrollView {
            if let name {
                VStack(spacing: 16) {
                    VStack(alignment: .leading, spacing: 14) {
                        HStack(spacing: 14) {
                            Avatar(name: name, size: 56, background: G.background)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(name).font(.headline)
                                Text(L(kind.titleKey)).font(.footnote).foregroundStyle(G.secondaryLabel)
                            }
                            Spacer()
                            if suspended {
                                Pill(text: L("suspended"), color: G.secondaryLabel)
                            } else if let verification {
                                VerificationPill(verification: verification)
                            }
                        }
                        IDChip(id: id)
                    }
                    .card()

                    if let driver {
                        HStack(spacing: 12) {
                            StatTile(label: L("rating"), value: driver.ratingCount > 0 ? String(format: "%.2f", driver.rating) : "—", accent: G.gold)
                            StatTile(label: L("completed_trips"), value: "\(orders.filter { $0.status == .completed }.count)")
                            StatTile(label: L("status_label"), value: L(statusKey(driver, suspended)),
                                     accent: driver.online && !suspended ? G.green : G.label)
                        }
                    }

                    VStack(alignment: .leading, spacing: 0) {
                        Text(L("account_info")).font(.footnote).foregroundStyle(G.secondaryLabel).padding(.bottom, 6)
                        if let customer {
                            KeyValueRow(key: L("phone"), value: customer.phone)
                            KeyValueRow(key: L("email"), value: customer.email.isEmpty ? "—" : customer.email)
                        } else if let driver {
                            KeyValueRow(key: L("phone"), value: driver.phone)
                            KeyValueRow(key: L("vehicle"), value: "\(driver.vehicle) · \(driver.plate)")
                            KeyValueRow(key: L("ic_number"), value: driver.icNo.isEmpty ? "—" : driver.icNo)
                            KeyValueRow(key: L("license_number"), value: driver.licenseNo.isEmpty ? "—" : driver.licenseNo)
                            KeyValueRow(key: L("role_company"), value: store.company(driver.companyID)?.name ?? "—")
                        } else if let company {
                            KeyValueRow(key: L("ssm_number"), value: company.ssmNo.isEmpty ? "—" : company.ssmNo)
                            KeyValueRow(key: L("city"), value: company.city)
                            KeyValueRow(key: L("contact_person"), value: company.contact.isEmpty ? "—" : company.contact)
                            KeyValueRow(key: L("phone"), value: company.phone.isEmpty ? "—" : company.phone)
                            KeyValueRow(key: L("fleet"), value: "\(store.drivers.filter { $0.companyID == company.id }.count)")
                        }
                    }
                    .card()

                    if let driver {
                        let reviews = store.reviewsFor(driver.id)
                        if !reviews.isEmpty {
                            SectionHeader(title: L("reviews"))
                            ForEach(reviews.prefix(3)) { ReviewCard(review: $0) }
                        }
                    }
                    SectionHeader(title: L("related_orders"))
                    if orders.isEmpty { EmptyStateView() }
                    ForEach(orders.prefix(5)) { o in
                        OrderRow(order: o)
                    }
                }
                .padding(G.pagePadding)
            } else {
                EmptyStateView()
            }
        }
        .safeAreaInset(edge: .bottom) {
            if name != nil {
                Group {
                    if viewer == .admin && verification == .pending {
                        HStack(spacing: 12) {
                            Button(L("reject")) { withAnimation { store.setVerification(id, .rejected) } }.buttonStyle(.capsule(.destructive))
                            Button(L("approve")) { withAnimation { store.setVerification(id, .verified) } }.buttonStyle(.capsule)
                        }
                    } else if viewer == .admin || (viewer == .company && driver != nil) {
                        Button(L(suspended ? "reactivate" : "suspend")) { withAnimation { store.setSuspended(id, !suspended) } }
                            .buttonStyle(.capsule(suspended ? .primary : .destructive))
                    }
                }
                .padding(.horizontal, G.pagePadding)
                .padding(.vertical, 12)
                .background(G.background)
            }
        }
        .goluxPage(L(viewer == .company ? "role_driver" : "user_detail"))
        .toolbar(.hidden, for: .tabBar)
    }

    private func statusKey(_ d: Driver, _ suspended: Bool) -> String {
        if suspended { return "suspended" }
        if !d.online { return "offline" }
        return d.onTrip ? "on_trip" : "online"
    }
}

/// 发布公告 (platform) — appears in the 讯息 tab of the chosen audience.
struct AnnouncementView: View {
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    @State private var title = ""
    @State private var message = ""
    @State private var audience = 0
    @State private var showErrors = false
    private let audiences: [Role?] = [nil, .customer, .driver, .company]

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                Text(L("audience")).font(.caption).foregroundStyle(G.secondaryLabel)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(audiences.indices, id: \.self) { i in
                            ChoiceChip(text: L(audiences[i]?.titleKey ?? "audience_all"), selected: i == audience) { audience = i }
                        }
                    }
                }
                FormField(label: L("ann_title"), text: $title, error: showErrors && title.isEmpty ? L("err_required") : nil)
                FormField(label: L("ann_body"), text: $message, error: showErrors && message.isEmpty ? L("err_required") : nil, lines: 5)
                if !title.isEmpty || !message.isEmpty {
                    Text(L("announcement_label")).font(.caption).foregroundStyle(G.secondaryLabel)
                    VStack(alignment: .leading, spacing: 4) {
                        Text(title.isEmpty ? "—" : title).font(.body.weight(.semibold))
                        Text(message.isEmpty ? "—" : message).font(.callout).foregroundStyle(G.secondaryLabel)
                    }
                    .card()
                }
                DemoNote(text: L("notif_note"))
            }
            .padding(G.pagePadding)
        }
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom) {
            Button(L("publish")) {
                let t = title.trimmingCharacters(in: .whitespacesAndNewlines)
                let b = message.trimmingCharacters(in: .whitespacesAndNewlines)
                guard !t.isEmpty, !b.isEmpty else { showErrors = true; return }
                store.publish(title: t, body: b, audience: audiences[audience])
                dismiss()
            }
            .buttonStyle(.capsule)
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
        }
        .goluxPage(L("announcement"))
        .toolbar(.hidden, for: .tabBar)
    }
}

// MARK: - Company

/// 司机管理 (company).
struct CompanyDriversView: View {
    @Environment(GoluxStore.self) private var store
    @State private var segment = 0
    @State private var adding = false

    var body: some View {
        let all = store.companyDrivers
        let list: [Driver] = segment == 0 ? all
            : (segment == 1 ? all.filter { $0.online && !$0.suspended } : all.filter { $0.suspended || $0.verification != .verified })
        List {
            Section {
                SegmentedPicker(options: [L("seg_all"), L("online"), "\(L("review_pending")) / \(L("suspended"))"], selection: $segment)
                    .listRowInsets(EdgeInsets())
                    .listRowBackground(Color.clear)
            }
            Section {
                if list.isEmpty { EmptyStateView().listRowBackground(Color.clear) }
                ForEach(list) { d in
                    NavigationLink(value: AppRoute.userDetail(d.id)) {
                        HStack(spacing: 12) {
                            Avatar(name: d.name, background: G.background)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(d.name).font(.body.weight(.semibold))
                                Text("\(d.vehicle) · \(d.plate)").font(.footnote).foregroundStyle(G.secondaryLabel).lineLimit(1)
                            }
                            Spacer()
                            let s = Self.status(d)
                            Pill(text: L(s.key), color: s.color)
                        }
                    }
                    .listRowBackground(G.fill)
                }
            }
        }
        .scrollContentBackground(.hidden)
        .goluxPage(L("driver_management"))
        .toolbar(.hidden, for: .tabBar)
        .toolbar { ToolbarItem(placement: .topBarTrailing) { CircleIconButton(symbol: "person.badge.plus", size: 34) { adding = true } } }
        .sheet(isPresented: $adding) { AddDriverSheet() }
    }

    static func status(_ d: Driver) -> (key: String, color: Color) {
        if d.verification == .pending { return ("review_pending", G.orange) }
        if d.verification == .rejected { return ("rejected", G.red) }
        if d.suspended { return ("suspended", G.secondaryLabel) }
        if !d.online { return ("offline", G.secondaryLabel) }
        return d.onTrip ? ("on_trip", G.gold) : ("online", G.green)
    }
}

private struct AddDriverSheet: View {
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var phone = ""
    @State private var vehicle = ""
    @State private var plate = ""
    @State private var showErrors = false

    private func err(_ v: String) -> String? { showErrors && v.trimmingCharacters(in: .whitespaces).isEmpty ? L("err_required") : nil }

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(alignment: .leading, spacing: 12) {
                    FormField(label: L("full_name"), text: $name, error: err(name))
                    FormField(label: L("phone_number"), text: $phone,
                              error: showErrors && !GoluxStore.isValidPhone(phone) ? L("err_phone") : nil, keyboard: .phonePad, prefix: "+60")
                    HStack(alignment: .top, spacing: 10) {
                        FormField(label: L("vehicle_model"), text: $vehicle, error: err(vehicle))
                        FormField(label: L("plate_number"), text: $plate, error: err(plate))
                    }
                    DemoNote(text: L("add_driver_note"))
                    Button(L("submit_review")) {
                        let ok = [name, vehicle, plate].allSatisfy { !$0.trimmingCharacters(in: .whitespaces).isEmpty }
                        guard ok, GoluxStore.isValidPhone(phone) else { showErrors = true; return }
                        store.addDriver(name: name, phone: phone, vehicle: vehicle, plate: plate)
                        dismiss()
                    }
                    .buttonStyle(.capsule)
                }
                .padding(G.pagePadding)
            }
            .goluxPage(L("add_driver"))
        }
        .presentationDetents([.large])
    }
}

/// 营收 (company): 7-day chart, revenue split, settlements.
struct CompanyRevenueView: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let values = store.companyDailyRevenue(7)
        let total = values.reduce(0, +)
        let driverPart = total * 0.8
        let platformPart = total * GoluxStore.platformFee
        let companyPart = total * GoluxStore.companyShare
        ScrollView {
            VStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(L("revenue_7d")).font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6))
                    Text(Format.money(total)).font(.system(size: 30, weight: .bold)).foregroundStyle(G.onPrimary)
                    BarChart(values: values, labels: Format.weekdays(7), height: 120)
                        .padding(14)
                        .background(G.background, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        .padding(.top, 12)
                }
                .card(G.primary, padding: 22)

                HStack(spacing: 12) {
                    StatTile(label: L("split_company"), value: Format.money(companyPart), accent: G.green)
                    StatTile(label: L("split_platform"), value: Format.money(platformPart))
                }

                VStack(alignment: .leading, spacing: 0) {
                    Text(L("split_title")).font(.headline).padding(.bottom, 8)
                    KeyValueRow(key: "\(L("split_driver")) · 80%", value: Format.money(driverPart))
                    KeyValueRow(key: "\(L("split_platform")) · 10%", value: Format.money(platformPart))
                    KeyValueRow(key: "\(L("split_company")) · 10%", value: Format.money(companyPart))
                }
                .card()

                SectionHeader(title: L("settlements"))
                VStack(spacing: 0) {
                    ForEach(store.settlements) { s in
                        HStack {
                            VStack(alignment: .leading, spacing: 2) {
                                Text(L("settlement_week", "\(s.week)"))
                                Text(Format.short(s.time)).font(.caption2).foregroundStyle(G.secondaryLabel)
                            }
                            Spacer()
                            VStack(alignment: .trailing, spacing: 2) {
                                Text(Format.money(s.amount)).font(.subheadline.weight(.semibold))
                                Text(L("settled")).font(.caption2).foregroundStyle(G.green)
                            }
                        }
                        .padding(16)
                        if s.id != store.settlements.last?.id { Divider().padding(.leading, 16) }
                    }
                }
                .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("revenue"))
        .toolbar(.hidden, for: .tabBar)
    }
}
