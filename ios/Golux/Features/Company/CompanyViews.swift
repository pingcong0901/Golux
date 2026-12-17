import MapKit
import SwiftUI

// MARK: 首页

struct CompanyHomeView: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let orders = store.companyOrders
        let drivers = store.companyDrivers
        let unassigned = orders.filter { $0.status == .pending }

        ScrollView {
            LazyVStack(spacing: 16) {
                VStack(alignment: .leading, spacing: 8) {
                    Text(store.meCompany.name).font(.title3.weight(.semibold)).foregroundStyle(G.onPrimary)
                    IDChip(id: store.meCompany.id, light: true)
                    Text(L("today_revenue")).font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6)).padding(.top, 10)
                    Text(Format.money(orders.filter { $0.status != .cancelled }.reduce(0) { $0 + $1.price }))
                        .font(.system(size: 34, weight: .bold)).tracking(-0.8).foregroundStyle(G.onPrimary)
                }
                .card(G.primary, padding: 22)

                HStack(spacing: 12) {
                    StatTile(label: L("fleet"), value: "\(drivers.count)")
                    StatTile(label: L("online_drivers"), value: "\(drivers.filter(\.online).count)", accent: G.green)
                    StatTile(label: L("today_orders"), value: "\(orders.count)")
                }

                if !unassigned.isEmpty {
                    SectionHeader(title: L("unassigned"))
                    ForEach(unassigned) { o in
                        OrderRow(order: o) {
                            NavigationLink(value: AppRoute.order(o.id)) { Text(L("assign_driver")) }
                                .buttonStyle(.capsule(.primary, height: 42))
                        }
                    }
                }
                SectionHeader(title: L("recent_orders"))
                ForEach(orders.filter { $0.status != .pending }.prefix(4)) { OrderRow(order: $0) }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_home"))
    }
}

// MARK: 订单

struct CompanyOrdersView: View {
    @Environment(GoluxStore.self) private var store
    @State private var segment = 0

    private var list: [Order] {
        let all = store.companyOrders.sorted { $0.time > $1.time }
        switch segment {
        case 1: return all.filter { $0.status == .pending }
        case 2: return all.filter { $0.status == .accepted || $0.status == .ongoing }
        case 3: return all.filter { $0.status == .completed || $0.status == .cancelled }
        default: return all
        }
    }

    var body: some View {
        ScrollView {
            LazyVStack(spacing: 12) {
                SegmentedPicker(options: [L("seg_all"), L("status_pending"), L("seg_active"), L("status_completed")], selection: $segment)
                    .padding(.bottom, 4)
                if list.isEmpty { EmptyStateView() }
                ForEach(list) { OrderRow(order: $0) }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_orders"))
    }
}

// MARK: 定位 (native MapKit)

private extension Driver {
    var statusColor: Color { !online ? G.secondaryLabel : (onTrip ? G.gold : G.green) }
    var statusKey: String { !online ? "offline" : (onTrip ? "on_trip" : "online") }
    var coordinate: CLLocationCoordinate2D { .init(latitude: lat, longitude: lng) }
}

struct CompanyLocationView: View {
    @Environment(GoluxStore.self) private var store
    @State private var position: MapCameraPosition = .automatic
    @State private var selected: String?

    var body: some View {
        let drivers = store.companyDrivers
        Map(position: $position, selection: $selected) {
            ForEach(drivers) { d in
                Annotation(d.name, coordinate: d.coordinate) {
                    Image(systemName: "car.fill")
                        .font(.system(size: 13, weight: .bold))
                        .foregroundStyle(.white)
                        .frame(width: 32, height: 32)
                        .background(d.statusColor, in: Circle())
                        .overlay(Circle().stroke(.white, lineWidth: 2))
                        .shadow(color: .black.opacity(0.15), radius: 4, y: 2)
                        .scaleEffect(selected == d.id ? 1.2 : 1)
                }
                .tag(d.id)
            }
        }
        .mapStyle(.standard(pointsOfInterest: .excludingAll))
        .mapControls { MapUserLocationButton(); MapCompass() }
        .safeAreaInset(edge: .bottom) {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 10) {
                    ForEach(drivers) { d in
                        DriverChip(driver: d, selected: selected == d.id) { focus(d) }
                    }
                }
                .padding(.horizontal, 16)
                .padding(.vertical, 12)
            }
        }
        .onChange(of: selected) { _, id in
            if let d = drivers.first(where: { $0.id == id }) { focus(d) }
        }
        .goluxPage(L("tab_location"))
    }

    private func focus(_ d: Driver) {
        selected = d.id
        withAnimation(.smooth) {
            position = .camera(MapCamera(centerCoordinate: d.coordinate, distance: 4000))
        }
    }
}

private struct DriverChip: View {
    let driver: Driver
    let selected: Bool
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            HStack(spacing: 10) {
                Avatar(name: driver.name, size: 40)
                    .overlay(alignment: .bottomTrailing) {
                        Circle().fill(driver.statusColor).frame(width: 10, height: 10)
                            .overlay(Circle().stroke(.white, lineWidth: 2))
                    }
                VStack(alignment: .leading, spacing: 1) {
                    Text(driver.name).font(.subheadline.weight(.semibold))
                    Text("\(L(driver.statusKey)) · \(driver.plate)").font(.caption2).opacity(0.7)
                }
            }
            .foregroundStyle(selected ? G.onPrimary : G.label)
            .padding(.leading, 6)
            .padding(.trailing, 16)
            .padding(.vertical, 6)
            .background(selected ? G.primary : G.background, in: Capsule())
            .shadow(color: .black.opacity(0.08), radius: 8, y: 2)
        }
        .buttonStyle(.plain)
    }
}
