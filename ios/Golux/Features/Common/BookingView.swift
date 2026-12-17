import SwiftUI

struct BookingView: View {
    let initialType: ServiceType
    let attractionKey: String?
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    @State private var type: ServiceType = .airport
    @State private var pickup = ""
    @State private var dropoff = ""
    @State private var whenIndex = 0
    @State private var passengers = 2
    @State private var confirmedID: String?
    @State private var didSetup = false

    private let hours: [Double] = [1, 3, 24, 48]
    private var attraction: Attraction? { store.attractions.first { $0.key == attractionKey } }
    private var price: Double {
        (attraction.map { Double($0.priceFrom) } ?? type.basePrice) + Double(passengers - 1) * 20
    }

    var body: some View {
        Group {
            if let id = confirmedID { confirmation(id) } else { form }
        }
        .goluxPage(L(confirmedID == nil ? "book_now" : "booking_confirmed"))
        .toolbar(.hidden, for: .tabBar)
        .onAppear {
            guard !didSetup else { return }
            didSetup = true
            type = initialType
            if let a = attraction { dropoff = L(a.nameKey) }
        }
    }

    private var form: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 18) {
                Text(L("choose_service")).font(.footnote).foregroundStyle(G.secondaryLabel)
                Picker("", selection: $type) {
                    ForEach(ServiceType.allCases) { Text(L($0.titleKey)).tag($0) }
                }
                .pickerStyle(.segmented)

                VStack(alignment: .leading, spacing: 10) {
                    CapsuleField(label: L("pickup"), text: $pickup)
                    CapsuleField(label: L("dropoff"), text: $dropoff)
                }
                .card()

                Text(L("time")).font(.footnote).foregroundStyle(G.secondaryLabel)
                HStack(spacing: 8) {
                    ForEach(hours.indices, id: \.self) { i in
                        let selected = i == whenIndex
                        Button(Format.short(Date().addingTimeInterval(hours[i] * 3600))) { whenIndex = i }
                            .font(.footnote.weight(.medium))
                            .lineLimit(1)
                            .minimumScaleFactor(0.8)
                            .foregroundStyle(selected ? G.onPrimary : G.label)
                            .frame(maxWidth: .infinity, minHeight: 38)
                            .background(selected ? G.primary : G.fill, in: Capsule())
                            .buttonStyle(.plain)
                    }
                }

                HStack {
                    Text(L("passengers"))
                    Spacer()
                    CircleIconButton(symbol: "minus", size: 36, background: G.background) { if passengers > 1 { passengers -= 1 } }
                    Text("\(passengers)").font(.title3.weight(.semibold)).frame(width: 44).contentTransition(.numericText())
                    CircleIconButton(symbol: "plus", size: 36, background: G.background) { if passengers < 12 { passengers += 1 } }
                }
                .card()
            }
            .padding(G.pagePadding)
        }
        .safeAreaInset(edge: .bottom) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(L("price")).font(.footnote).foregroundStyle(G.secondaryLabel)
                    Text(Format.money(price)).font(.title3.weight(.semibold)).contentTransition(.numericText())
                }
                Spacer()
                Button(L("confirm_booking")) {
                    let order = store.book(type, pickup: pickup.isEmpty ? "Kuala Lumpur" : pickup,
                                           dropoff: dropoff.isEmpty ? "Kuala Lumpur" : dropoff,
                                           inHours: hours[whenIndex], passengers: passengers, price: price)
                    withAnimation { confirmedID = order.id }
                }
                .buttonStyle(.capsule)
                .fixedSize()
            }
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
        }
    }

    private func confirmation(_ id: String) -> some View {
        VStack(spacing: 12) {
            Spacer()
            Image(systemName: "checkmark.circle.fill").font(.system(size: 72)).foregroundStyle(G.green)
                .symbolEffect(.bounce, value: id)
            Text(L("booking_confirmed")).font(.title3.weight(.semibold))
            Text(L("order_id")).font(.footnote).foregroundStyle(G.secondaryLabel)
            IDChip(id: id)
            Spacer()
            Button(L("done")) { dismiss() }.buttonStyle(.capsule).padding(G.pagePadding)
        }
    }
}

private struct CapsuleField: View {
    let label: String
    @Binding var text: String

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label).font(.caption2).foregroundStyle(G.secondaryLabel)
            TextField("", text: $text)
                .padding(.horizontal, 16)
                .frame(height: 44)
                .background(G.background, in: Capsule())
        }
    }
}

struct AttractionDetailView: View {
    let key: String
    @Environment(GoluxStore.self) private var store

    var body: some View {
        if let a = store.attractions.first(where: { $0.key == key }) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) {
                    ZStack(alignment: .bottomLeading) {
                        RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous).fill(a.gradient)
                        VStack(alignment: .leading, spacing: 8) {
                            Pill(text: L(a.regionKey), color: .white)
                            Text(L(a.nameKey)).font(.system(size: 28, weight: .bold)).foregroundStyle(.white)
                        }
                        .padding(20)
                    }
                    .aspectRatio(1.3, contentMode: .fit)

                    HStack(spacing: 8) {
                        Image(systemName: "star.fill").foregroundStyle(G.gold)
                        Text(String(format: "%.1f", a.rating)).fontWeight(.semibold)
                        Text("·").foregroundStyle(G.secondaryLabel)
                        Text(L("duration_hours", "\(a.hours)")).foregroundStyle(G.secondaryLabel)
                    }
                    .font(.subheadline)

                    Text(L(a.descriptionKey)).lineSpacing(6)
                }
                .padding(G.pagePadding)
            }
            .safeAreaInset(edge: .bottom) {
                HStack {
                    Text(L("price_from", "\(a.priceFrom)")).font(.title3.weight(.semibold))
                    Spacer()
                    NavigationLink(value: AppRoute.booking(.attraction, attractionKey: a.key)) {
                        Text(L("book_now"))
                    }
                    .buttonStyle(.capsule)
                    .fixedSize()
                }
                .padding(.horizontal, G.pagePadding)
                .padding(.vertical, 12)
                .background(G.background)
            }
            .goluxPage(L(a.nameKey))
            .toolbar(.hidden, for: .tabBar)
        }
    }
}
