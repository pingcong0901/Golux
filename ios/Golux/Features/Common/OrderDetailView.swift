import SwiftUI

struct OrderDetailView: View {
    let orderID: String
    @Environment(GoluxStore.self) private var store
    @Environment(\.currentRole) private var role
    @Environment(\.dismiss) private var dismiss
    @State private var assigning = false

    var body: some View {
        if let order = store.order(orderID) {
            ScrollView {
                VStack(spacing: 16) {
                    VStack(alignment: .leading, spacing: 12) {
                        HStack {
                            Text(L(order.type.titleKey)).font(.title3.weight(.semibold))
                            Spacer()
                            StatusPill(status: order.status)
                        }
                        HStack {
                            Text(L("order_id")).font(.footnote).foregroundStyle(G.secondaryLabel)
                            Spacer()
                            IDChip(id: order.id)
                        }
                        RouteLine(from: order.pickup, to: order.dropoff).padding(.top, 6)
                    }
                    .card()

                    VStack(spacing: 0) {
                        KeyValueRow(key: L("time"), value: Format.dateTime(order.time))
                        KeyValueRow(key: L("vehicle_class"), value: L(order.vehicle.titleKey))
                        KeyValueRow(key: L("passengers"), value: "\(order.passengers)")
                        KeyValueRow(key: L("price"), value: Format.money(order.price))
                        if let p = order.payment {
                            KeyValueRow(key: L("payment_method"), value: "\(L(p.titleKey)) · \(L("paid_demo"))")
                        }
                    }
                    .card()

                    PartyCard(label: L("role_customer"), name: store.customer(order.customerID)?.name, id: order.customerID)
                    if let d = store.driver(order.driverID) {
                        PartyCard(label: L("role_driver"), name: d.name, id: d.id, detail: "\(d.vehicle) · \(d.plate)")
                    } else {
                        HStack {
                            Text(L("role_driver")).font(.footnote).foregroundStyle(G.secondaryLabel)
                            Spacer()
                            Pill(text: L("unassigned"), color: G.orange)
                        }
                        .card()
                    }
                    if role == .admin {
                        PartyCard(label: L("role_company"), name: store.company(order.companyID)?.name, id: order.companyID)
                    }
                }
                .padding(G.pagePadding)
            }
            .safeAreaInset(edge: .bottom) { actions(order) }
            .goluxPage(L("order_detail"))
            .toolbar(.hidden, for: .tabBar)
            .sheet(isPresented: $assigning) { AssignDriverSheet(order: order) }
        }
    }

    @ViewBuilder
    private func actions(_ order: Order) -> some View {
        let buttons = HStack(spacing: 12) {
            switch role {
            case .driver:
                if order.status == .pending && order.driverID == nil {
                    Button(L("decline")) { store.decline(order.id); dismiss() }.buttonStyle(.capsule(.secondary))
                    Button(L("accept")) { store.accept(order.id) }.buttonStyle(.capsule)
                } else if order.status == .accepted {
                    Button(L("start_trip")) { store.startTrip(order.id) }.buttonStyle(.capsule)
                } else if order.status == .ongoing {
                    Button(L("complete_trip")) { store.completeTrip(order.id) }.buttonStyle(.capsule)
                }
            case .company:
                if order.status == .pending {
                    Button(L("assign_driver")) { assigning = true }.buttonStyle(.capsule)
                }
            case .customer, .admin:
                if order.status == .pending || order.status == .accepted {
                    Button(L("cancel_order")) { store.cancel(order.id) }.buttonStyle(.capsule(.destructive))
                }
            }
        }
        buttons
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
    }
}

private struct PartyCard: View {
    let label: String
    let name: String?
    let id: String
    var detail: String? = nil

    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            Text(label).font(.footnote).foregroundStyle(G.secondaryLabel)
            HStack(spacing: 12) {
                Avatar(name: name ?? "?")
                VStack(alignment: .leading, spacing: 2) {
                    Text(name ?? "—").font(.body.weight(.semibold))
                    if let detail { Text(detail).font(.footnote).foregroundStyle(G.secondaryLabel) }
                }
                Spacer()
                IDChip(id: id)
            }
        }
        .card()
    }
}

private struct AssignDriverSheet: View {
    let order: Order
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    var body: some View {
        let candidates = store.drivers.filter { $0.companyID == order.companyID && $0.online && !$0.onTrip }
        NavigationStack {
            List {
                if candidates.isEmpty { EmptyStateView().listRowBackground(Color.clear) }
                ForEach(candidates) { d in
                    Button {
                        store.assign(order.id, to: d.id)
                        dismiss()
                    } label: {
                        HStack(spacing: 12) {
                            Avatar(name: d.name, size: 40)
                            VStack(alignment: .leading, spacing: 2) {
                                Text(d.name).font(.body.weight(.semibold))
                                Text("\(d.vehicle) · ★ \(String(format: "%.2f", d.rating))").font(.footnote).foregroundStyle(G.secondaryLabel)
                            }
                            Spacer()
                            Text(d.id).font(.system(size: 10, design: .monospaced)).foregroundStyle(G.secondaryLabel)
                        }
                    }
                    .foregroundStyle(G.label)
                    .listRowBackground(G.fill)
                }
            }
            .scrollContentBackground(.hidden)
            .goluxPage(L("assign_driver"))
        }
        .presentationDetents([.medium, .large])
    }
}
