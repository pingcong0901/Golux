import SwiftUI

// MARK: 首页

struct CustomerHomeView: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let upcoming = store.customerOrders.filter { $0.status.isActive }.min { $0.time < $1.time }
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                Text(L("greeting", String(store.me.name.split(separator: " ").first ?? "")))
                    .font(.system(size: 28, weight: .bold)).tracking(-0.6)
                    .padding(.horizontal, G.pagePadding)

                NavigationLink(value: AppRoute.booking(.airport, attractionKey: nil)) {
                    HStack(spacing: 10) {
                        Image(systemName: "magnifyingglass").fontWeight(.semibold)
                        Text(L("where_to")).fontWeight(.medium)
                        Spacer()
                    }
                    .foregroundStyle(G.label)
                    .padding(.horizontal, 18)
                    .frame(height: 52)
                    .background(G.fill, in: Capsule())
                }
                .buttonStyle(.plain)
                .padding(.horizontal, G.pagePadding)

                HStack {
                    ForEach(ServiceType.allCases) { t in
                        NavigationLink(value: AppRoute.booking(t, attractionKey: nil)) {
                            VStack(spacing: 8) {
                                Image(systemName: t.symbol)
                                    .font(.system(size: 22, weight: .medium))
                                    .frame(width: 60, height: 60)
                                    .background(G.fill, in: Circle())
                                Text(L(t.titleKey)).font(.footnote).lineLimit(1)
                            }
                            .foregroundStyle(G.label)
                            .frame(maxWidth: .infinity)
                        }
                        .buttonStyle(.plain)
                    }
                }
                .padding(.horizontal, 12)

                if let upcoming {
                    SectionHeader(title: L("upcoming")).padding(.horizontal, G.pagePadding)
                    OrderRow(order: upcoming).padding(.horizontal, G.pagePadding)
                }

                SectionHeader(title: L("featured")).padding(.horizontal, G.pagePadding)
                ScrollView(.horizontal, showsIndicators: false) {
                    LazyHStack(spacing: 12) {
                        ForEach(store.attractions.prefix(5)) { a in
                            AttractionCard(attraction: a).frame(width: 220)
                        }
                    }
                    .padding(.horizontal, G.pagePadding)
                    .scrollTargetLayout()
                }
                .scrollTargetBehavior(.viewAligned)
            }
            .padding(.vertical, G.pagePadding)
        }
        .goluxPage(L("tab_home"))
    }
}

struct AttractionCard: View {
    let attraction: Attraction

    var body: some View {
        NavigationLink(value: AppRoute.attraction(attraction.key)) {
            VStack(alignment: .leading, spacing: 2) {
                AttractionArt(attraction: attraction)
                    .aspectRatio(0.85, contentMode: .fit)
                    .clipShape(RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
                    .overlay(alignment: .topLeading) { Pill(text: L(attraction.regionKey), color: .white).padding(12) }
                    .overlay(alignment: .topTrailing) {
                        Label(String(format: "%.1f", attraction.rating), systemImage: "star.fill")
                            .font(.caption.weight(.semibold))
                            .foregroundStyle(.white)
                            .padding(.horizontal, 8).padding(.vertical, 4)
                            .background(.black.opacity(0.3), in: Capsule())
                            .padding(12)
                    }
                    .padding(.bottom, 8)
                Text(L(attraction.nameKey)).font(.body.weight(.semibold)).lineLimit(1)
                Text(L("price_from", "\(attraction.priceFrom)")).font(.footnote).foregroundStyle(G.secondaryLabel)
            }
            .foregroundStyle(G.label)
        }
        .buttonStyle(.plain)
    }
}

// MARK: 景点

struct AttractionsView: View {
    @Environment(GoluxStore.self) private var store
    @State private var region: String?

    var body: some View {
        let regions = store.attractions.map(\.regionKey).reduce(into: [String]()) { if !$0.contains($1) { $0.append($1) } }
        let list = store.attractions.filter { region == nil || $0.regionKey == region }
        ScrollView {
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    RegionChip(title: L("seg_all"), selected: region == nil) { region = nil }
                    ForEach(regions, id: \.self) { r in
                        RegionChip(title: L(r), selected: region == r) { region = r }
                    }
                }
                .padding(.horizontal, G.pagePadding)
            }
            .padding(.vertical, 12)
            LazyVGrid(columns: [GridItem(.flexible(), spacing: 12), GridItem(.flexible(), spacing: 12)], spacing: 18) {
                ForEach(list) { AttractionCard(attraction: $0) }
            }
            .padding(.horizontal, G.pagePadding)
            .padding(.bottom, G.pagePadding)
            .animation(.snappy, value: region)
        }
        .goluxPage(L("tab_attractions"))
    }
}

private struct RegionChip: View {
    let title: String
    let selected: Bool
    let action: () -> Void

    var body: some View {
        Button(title, action: action)
            .font(.subheadline.weight(.medium))
            .foregroundStyle(selected ? G.onPrimary : G.label)
            .padding(.horizontal, 16)
            .padding(.vertical, 8)
            .background(selected ? G.primary : G.fill, in: Capsule())
            .buttonStyle(.plain)
    }
}

// MARK: 行程

struct TripsView: View {
    @Environment(GoluxStore.self) private var store
    @State private var segment = 0

    var body: some View {
        let all = store.customerOrders
        let list = segment == 0
            ? all.filter { $0.status.isActive }.sorted { $0.time < $1.time }
            : all.filter { !$0.status.isActive }.sorted { $0.time > $1.time }
        ScrollView {
            LazyVStack(spacing: 12) {
                SegmentedPicker(options: [L("upcoming"), L("past")], selection: $segment).padding(.bottom, 4)
                if list.isEmpty { EmptyStateView() }
                ForEach(list) { OrderRow(order: $0) }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("tab_trips"))
    }
}
