import SwiftUI

/// Lets the user type an ID without the dash or in lower case.
private func matchesID(_ id: String, _ query: String) -> Bool {
    let q = GoluxID.normalize(query).replacingOccurrences(of: "-", with: "")
    return q.isEmpty || id.replacingOccurrences(of: "-", with: "").contains(q)
}

private struct ReviewItem: Identifiable {
    let id: String
    let name: String
    let detail: String
    let verification: Verification?
    var suspended = false
}

// MARK: 首页

struct AdminHomeView: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let orders = store.orders
        let pendingDrivers: [ReviewItem] = store.drivers.filter { $0.verification == .pending }
            .map { ReviewItem(id: $0.id, name: $0.name, detail: "\($0.vehicle) · \($0.plate)", verification: $0.verification) }
        let pendingCompanies: [ReviewItem] = store.companies.filter { $0.verification == .pending }
            .map { ReviewItem(id: $0.id, name: $0.name, detail: $0.city, verification: $0.verification) }
        let pending = pendingDrivers + pendingCompanies

        ScrollView {
            LazyVStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(L("gmv_today")).font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6))
                    Text(Format.money(orders.filter { $0.status != .cancelled }.reduce(0) { $0 + $1.price }))
                        .font(.system(size: 34, weight: .bold)).tracking(-0.8).foregroundStyle(G.onPrimary)
                    Text(L("platform_overview")).font(.footnote).foregroundStyle(G.gold).padding(.top, 6)
                }
                .card(G.primary, padding: 22)

                Grid(horizontalSpacing: 12, verticalSpacing: 12) {
                    GridRow {
                        StatTile(label: L("total_customers"), value: "\(store.customers.count)")
                        StatTile(label: L("total_drivers"), value: "\(store.drivers.count)")
                    }
                    GridRow {
                        StatTile(label: L("total_companies"), value: "\(store.companies.count)")
                        StatTile(label: L("pending_reviews"), value: "\(store.pendingReviews)", accent: G.orange)
                    }
                    GridRow {
                        StatTile(label: L("seg_active"), value: "\(orders.filter { $0.status.isActive }.count)", accent: G.blue)
                        StatTile(label: L("status_completed"), value: "\(orders.filter { $0.status == .completed }.count)", accent: G.green)
                    }
                }

                SectionHeader(title: L("pending_reviews"))
                if pending.isEmpty { EmptyStateView() }
                ForEach(pending) { UserCard(item: $0) }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_home"))
    }
}

// MARK: 订单

struct AdminOrdersView: View {
    @Environment(GoluxStore.self) private var store
    @State private var query = ""
    @State private var segment = 0

    private var list: [Order] {
        store.orders
            .filter { o in matchesID(o.id, query) || matchesID(o.customerID, query) || (o.driverID.map { matchesID($0, query) } ?? false) }
            .filter { o in
                switch segment {
                case 1: return o.status.isActive
                case 2: return o.status == .completed
                case 3: return o.status == .cancelled
                default: return true
                }
            }
            .sorted { $0.time > $1.time }
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                SegmentedPicker(options: [L("seg_all"), L("seg_active"), L("status_completed"), L("status_cancelled")], selection: $segment)
                    .padding(.bottom, 4)
                if list.isEmpty { EmptyStateView() }
                ForEach(list) { OrderRow(order: $0) }
            }
            .padding(G.pagePadding)
        }
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: L("search_id"))
        .textInputAutocapitalization(.characters)
        .goluxPage(L("tab_orders"))
    }
}

// MARK: 用户

struct AdminUsersView: View {
    @Environment(GoluxStore.self) private var store
    @State private var query = ""
    @State private var segment = 0

    private var list: [ReviewItem] {
        let items: [ReviewItem]
        switch segment {
        case 0: items = store.customers.map { ReviewItem(id: $0.id, name: $0.name, detail: $0.phone, verification: nil, suspended: $0.suspended) }
        case 1: items = store.drivers.map { ReviewItem(id: $0.id, name: $0.name, detail: "\($0.vehicle) · \($0.plate)", verification: $0.verification, suspended: $0.suspended) }
        default: items = store.companies.map { ReviewItem(id: $0.id, name: $0.name, detail: $0.city, verification: $0.verification, suspended: $0.suspended) }
        }
        return items.filter { query.isEmpty || matchesID($0.id, query) || $0.name.localizedCaseInsensitiveContains(query) }
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                SegmentedPicker(options: [L("total_customers"), L("total_drivers"), L("total_companies")], selection: $segment)
                    .padding(.bottom, 4)
                if list.isEmpty { EmptyStateView() }
                ForEach(list) { UserCard(item: $0) }
            }
            .padding(G.pagePadding)
        }
        .searchable(text: $query, placement: .navigationBarDrawer(displayMode: .always), prompt: L("search_id"))
        .goluxPage(L("tab_users"))
    }
}

private struct UserCard: View {
    let item: ReviewItem
    @Environment(GoluxStore.self) private var store

    var body: some View {
        VStack(alignment: .leading, spacing: 12) {
            NavigationLink(value: AppRoute.userDetail(item.id)) {
                HStack(spacing: 12) {
                    Avatar(name: item.name, background: G.background)
                    VStack(alignment: .leading, spacing: 2) {
                        Text(item.name).font(.body.weight(.semibold)).lineLimit(1)
                        Text(item.detail).font(.footnote).foregroundStyle(G.secondaryLabel).lineLimit(1)
                    }
                    Spacer()
                    if item.suspended {
                        Pill(text: L("suspended"), color: G.secondaryLabel)
                    } else if let v = item.verification {
                        VerificationPill(verification: v)
                    }
                    Image(systemName: "chevron.right").font(.footnote.weight(.semibold)).foregroundStyle(G.tertiaryLabel)
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            IDChip(id: item.id)
            if item.verification == .pending {
                HStack(spacing: 10) {
                    Button(L("reject")) { withAnimation { store.setVerification(item.id, .rejected) } }
                        .buttonStyle(.capsule(.destructive, height: 42))
                    Button(L("approve")) { withAnimation { store.setVerification(item.id, .verified) } }
                        .buttonStyle(.capsule(.primary, height: 42))
                }
                .padding(.top, 2)
            }
        }
        .card()
    }
}
