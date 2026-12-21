import SwiftUI

// MARK: 首页

struct DriverHomeView: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let mine = store.driverOrders
        let current = mine.first { $0.status == .ongoing } ?? mine.first { $0.status == .accepted }
        let requests = store.driverOnline ? store.driverRequests : []
        let todayIncome = store.transactions.filter { $0.type != .withdraw && -$0.time.timeIntervalSinceNow < 86_400 }
            .reduce(0) { $0 + $1.amount }
        let todayTrips = mine.filter { $0.status == .completed && -$0.time.timeIntervalSinceNow < 86_400 }.count

        ScrollView {
            LazyVStack(spacing: 16) {
                OnlineCard()
                HStack(spacing: 12) {
                    StatTile(label: L("today_earnings"), value: Format.money(todayIncome))
                    StatTile(label: L("today_trips"), value: "\(todayTrips)").frame(maxWidth: 110)
                    StatTile(label: L("rating"), value: String(format: "%.2f", store.meDriver.rating), accent: G.gold).frame(maxWidth: 110)
                }
                if let current {
                    SectionHeader(title: L("current_trip"))
                    OrderRow(order: current)
                }
                SectionHeader(title: L("new_requests"))
                if requests.isEmpty { EmptyStateView() }
                ForEach(requests) { o in
                    OrderRow(order: o) {
                        HStack(spacing: 10) {
                            Button(L("decline")) { withAnimation { store.decline(o.id) } }.buttonStyle(.capsule(.outline, height: 42))
                            Button(L("accept")) { withAnimation { store.accept(o.id) } }.buttonStyle(.capsule(.primary, height: 42))
                        }
                    }
                }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_home"))
    }
}

/// Big circular go-online button, the signature control of the driver home.
private struct OnlineCard: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let online = store.driverOnline
        HStack {
            VStack(alignment: .leading, spacing: 4) {
                Text(L(online ? "driver_online" : "driver_offline")).font(.title3.weight(.semibold))
                Text("\(store.meDriver.vehicle) · \(store.meDriver.plate)").font(.footnote).opacity(0.6)
            }
            .foregroundStyle(online ? G.onPrimary : G.label)
            Spacer()
            VStack(spacing: 6) {
                Button {
                    withAnimation(.snappy) { store.driverOnline.toggle() }
                } label: {
                    Image(systemName: "power")
                        .font(.system(size: 26, weight: .semibold))
                        .foregroundStyle(G.onPrimary)
                        .frame(width: 64, height: 64)
                        .background(online ? G.gold : G.primary, in: Circle())
                }
                .buttonStyle(.plain)
                .sensoryFeedback(.impact, trigger: online)
                Text(L(online ? "go_offline" : "go_online")).font(.caption2)
                    .foregroundStyle(online ? G.onPrimary.opacity(0.8) : G.secondaryLabel)
            }
        }
        .padding(20)
        .background(online ? G.primary : G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
    }
}

// MARK: 订单

struct DriverOrdersView: View {
    @Environment(GoluxStore.self) private var store
    @State private var segment = 0

    private var list: [Order] {
        let all = store.driverOrders.sorted { $0.time > $1.time }
        switch segment {
        case 0: return all.filter { $0.status.isActive }
        case 1: return all.filter { $0.status == .completed }
        default: return all.filter { $0.status == .cancelled }
        }
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                SegmentedPicker(options: [L("seg_active"), L("status_completed"), L("status_cancelled")], selection: $segment)
                    .padding(.bottom, 4)
                if list.isEmpty { EmptyStateView() }
                ForEach(list) { OrderRow(order: $0) }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_orders"))
    }
}

// MARK: 财务

struct DriverFinanceView: View {
    @Environment(GoluxStore.self) private var store
    @State private var showWithdrawn = false
    @State private var confirmWithdraw = false
    @State private var confirmAmount = 0.0

    var body: some View {
        let tx = store.transactions
        let week = tx.filter { $0.type != .withdraw && -$0.time.timeIntervalSinceNow < 7 * 86_400 }.reduce(0) { $0 + $1.amount }
        let month = tx.filter { $0.type != .withdraw }.reduce(0) { $0 + $1.amount } + 2_140

        ScrollView {
            VStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 6) {
                    Text(L("balance")).font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6))
                    Text(Format.money(store.balance)).font(.system(size: 34, weight: .bold)).tracking(-0.8)
                        .foregroundStyle(G.onPrimary).contentTransition(.numericText())
                    HStack {
                        Text(store.meDriver.id).font(.system(size: 12, design: .monospaced)).foregroundStyle(G.onPrimary.opacity(0.5))
                        Spacer()
                        Button(L("withdraw")) { confirmAmount = store.balance; confirmWithdraw = true }
                        .font(.subheadline.weight(.semibold))
                        .foregroundStyle(G.label)
                        .padding(.horizontal, 22)
                        .padding(.vertical, 10)
                        .background(G.onPrimary, in: Capsule())
                        .buttonStyle(.plain)
                        .disabled(store.balance <= 0)
                    }
                    .padding(.top, 12)
                }
                .card(G.primary, padding: 22)

                HStack(spacing: 12) {
                    StatTile(label: L("this_week"), value: Format.money(week))
                    StatTile(label: L("this_month"), value: Format.money(month))
                }

                SectionHeader(title: L("transactions"))
                VStack(spacing: 0) {
                    ForEach(Array(tx.enumerated()), id: \.element.id) { i, t in
                        HStack(spacing: 12) {
                            Image(systemName: t.type == .withdraw ? "arrow.up" : (t.type == .bonus ? "gift.fill" : "arrow.down"))
                                .font(.system(size: 14, weight: .semibold))
                                .foregroundStyle(t.amount >= 0 ? G.green : G.label)
                                .frame(width: 38, height: 38)
                                .background(G.background, in: Circle())
                            VStack(alignment: .leading, spacing: 2) {
                                Text(L(t.type.titleKey))
                                Text(t.orderID ?? Format.short(t.time)).font(.caption2).foregroundStyle(G.secondaryLabel)
                            }
                            Spacer()
                            Text(Format.money(t.amount, signed: true)).font(.subheadline.weight(.semibold))
                                .foregroundStyle(t.amount >= 0 ? G.green : G.label)
                        }
                        .padding(16)
                        if i < tx.count - 1 { Divider().padding(.leading, 66) }
                    }
                }
                .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_finance"))
        .alert(L("withdraw"), isPresented: $confirmWithdraw) {
            Button(L("confirm")) {
                withAnimation { store.withdraw(confirmAmount) }
                showWithdrawn = true
            }
            Button(L("cancel"), role: .cancel) {}
        } message: {
            Text(L("withdraw_confirm", Format.money(confirmAmount)))
        }
        .alert(L("withdraw_success"), isPresented: $showWithdrawn) {
            Button(L("ok")) {}
        } message: {
            Text(L("withdraw_success_desc", Format.money(confirmAmount)))
        }
    }
}
