import SwiftUI

/// Customer booking: form (service, places, time, vehicle, passengers, fare) →
/// review & simulated payment (demo, never charged) → confirmation with the order ID.
/// Mirrors Android ui/common/Booking.kt.
struct BookingView: View {
    let initialType: ServiceType
    let attractionKey: String?
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss

    private enum Step { case form, pay, done }
    private enum FieldKind: Hashable { case pickup, dropoff }
    /// 1 小时后 · 3 小时后 · 明天 09:00 · 自选
    private enum TimeOption: Int, CaseIterable { case inOne, inThree, tomorrow, custom }

    @State private var step: Step = .form
    @State private var type: ServiceType = .airport
    @State private var pickup = ""
    @State private var dropoff = ""
    @State private var activeField: FieldKind = .pickup
    @FocusState private var focus: FieldKind?
    @State private var showErrors = false
    @State private var timeOption: TimeOption = .inOne
    @State private var customDate = Date().addingTimeInterval(26 * 3600)
    @State private var vehicle: VehicleClass = .sedan
    @State private var passengers = 2
    @State private var payment: PaymentMethod = .card
    @State private var paying = false
    @State private var confirmedID: String?
    @State private var didSetup = false

    private var attraction: Attraction? { store.attractions.first { $0.key == attractionKey } }
    private var fare: GoluxStore.Fare { store.fare(type, attraction: attraction, vehicle: vehicle, passengers: passengers) }

    private func date(for option: TimeOption) -> Date {
        switch option {
        case .inOne: return Date().addingTimeInterval(3600)
        case .inThree: return Date().addingTimeInterval(3 * 3600)
        case .tomorrow:
            let tomorrow = Calendar.current.date(byAdding: .day, value: 1, to: Date()) ?? Date()
            return Calendar.current.date(bySettingHour: 9, minute: 0, second: 0, of: tomorrow) ?? tomorrow
        case .custom: return customDate
        }
    }

    private var title: String {
        switch step {
        case .form: L("book_now")
        case .pay: L("review_pay")
        case .done: L("booking_confirmed")
        }
    }

    var body: some View {
        Group {
            switch step {
            case .form: form
            case .pay: review
            case .done: confirmation(confirmedID ?? "")
            }
        }
        .goluxPage(title)
        .toolbar(.hidden, for: .tabBar)
        .navigationBarBackButtonHidden(step == .pay)
        .toolbar {
            if step == .pay {
                ToolbarItem(placement: .topBarLeading) {
                    Button { if !paying { withAnimation { step = .form } } } label: { Image(systemName: "chevron.left").fontWeight(.semibold) }
                }
            }
        }
        .onAppear {
            guard !didSetup else { return }
            didSetup = true
            type = initialType
            if type == .charter { vehicle = .mpv }
            if let a = attraction { dropoff = L(a.nameKey) }
        }
        .onChange(of: focus) { _, f in if let f { activeField = f } }
    }

    // MARK: Step 1 — form

    private var form: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                if attraction == nil {
                    Text(L("choose_service")).font(.footnote).foregroundStyle(G.secondaryLabel)
                    Picker("", selection: $type) {
                        ForEach(ServiceType.allCases) { Text(L($0.titleKey)).tag($0) }
                    }
                    .pickerStyle(.segmented)
                }

                VStack(alignment: .leading, spacing: 10) {
                    CapsuleField(label: L("pickup"), hint: L("pickup_hint"), text: $pickup,
                                 error: showErrors && pickup.trimmingCharacters(in: .whitespaces).isEmpty ? L("err_pickup") : nil)
                        .focused($focus, equals: .pickup)
                    CapsuleField(label: L("dropoff"), hint: L("dropoff_hint"), text: $dropoff,
                                 error: showErrors && dropoff.trimmingCharacters(in: .whitespaces).isEmpty ? L("err_dropoff") : nil)
                        .focused($focus, equals: .dropoff)
                }
                .card()

                if !store.myPlaces.isEmpty {
                    Text(L("saved_places")).font(.footnote).foregroundStyle(G.secondaryLabel)
                    ScrollView(.horizontal, showsIndicators: false) {
                        HStack(spacing: 8) {
                            ForEach(store.myPlaces) { place in
                                Button {
                                    if activeField == .pickup { pickup = place.address; activeField = .dropoff } else { dropoff = place.address }
                                } label: {
                                    Label(place.displayName, systemImage: place.kind.symbol)
                                        .font(.footnote)
                                        .foregroundStyle(G.onPrimary)
                                        .padding(.horizontal, 12)
                                        .padding(.vertical, 8)
                                        .background(G.primary, in: Capsule())
                                }
                                .buttonStyle(.plain)
                            }
                        }
                    }
                }
                Text(L("popular_places")).font(.footnote).foregroundStyle(G.secondaryLabel)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(store.popularPlaces, id: \.self) { place in
                            Button {
                                if activeField == .pickup { pickup = place; activeField = .dropoff } else { dropoff = place }
                            } label: {
                                Label(place, systemImage: "mappin.circle.fill")
                                    .font(.footnote)
                                    .foregroundStyle(G.label)
                                    .padding(.horizontal, 12)
                                    .padding(.vertical, 8)
                                    .background(G.fill, in: Capsule())
                            }
                            .buttonStyle(.plain)
                        }
                    }
                }

                Text(L("time")).font(.footnote).foregroundStyle(G.secondaryLabel)
                HStack(spacing: 8) {
                    ForEach(TimeOption.allCases, id: \.self) { option in
                        let selected = option == timeOption
                        Button { withAnimation(.snappy) { timeOption = option } } label: {
                            VStack(spacing: 2) {
                                Text(timeTitle(option)).font(.caption.weight(.semibold))
                                Text(option == .custom && !selected ? "…" : Format.timeLabel(date(for: option), withDate: option.rawValue >= 2))
                                    .font(.caption2).opacity(0.65)
                            }
                            .lineLimit(1)
                            .minimumScaleFactor(0.7)
                            .foregroundStyle(selected ? G.onPrimary : G.label)
                            .frame(maxWidth: .infinity, minHeight: 48)
                            .padding(.horizontal, 4)
                            .background(selected ? G.primary : G.fill, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        }
                        .buttonStyle(.plain)
                    }
                }
                if timeOption == .custom {
                    DatePicker(L("time"), selection: $customDate, in: Date().addingTimeInterval(1800)..., displayedComponents: [.date, .hourAndMinute])
                        .environment(\.locale, Localizer.shared.language.locale)
                        .card()
                }

                Text(L("vehicle_class")).font(.footnote).foregroundStyle(G.secondaryLabel)
                HStack(spacing: 8) {
                    ForEach(VehicleClass.allCases) { v in
                        let selected = v == vehicle
                        Button {
                            withAnimation(.snappy) { vehicle = v; passengers = min(passengers, v.seats) }
                        } label: {
                            VStack(alignment: .leading, spacing: 4) {
                                Image(systemName: v.symbol).font(.system(size: 18, weight: .semibold))
                                    .foregroundStyle(selected ? G.gold : G.label)
                                Text(L(v.titleKey)).font(.footnote.weight(.semibold)).lineLimit(2).minimumScaleFactor(0.8)
                                Spacer(minLength: 0)
                                Text(L("up_to_pax", "\(v.seats)")).font(.caption2).opacity(0.65).lineLimit(1).minimumScaleFactor(0.7)
                                Text(Format.money(store.fare(type, attraction: attraction, vehicle: v, passengers: min(passengers, v.seats)).total))
                                    .font(.caption.weight(.medium)).lineLimit(1).minimumScaleFactor(0.7)
                            }
                            .foregroundStyle(selected ? G.onPrimary : G.label)
                            .padding(10)
                            .frame(maxWidth: .infinity, minHeight: 118, alignment: .topLeading)
                            .background(selected ? G.primary : G.fill, in: RoundedRectangle(cornerRadius: 16, style: .continuous))
                        }
                        .buttonStyle(.plain)
                    }
                }

                HStack {
                    Text(L("passengers"))
                    Spacer()
                    CircleIconButton(symbol: "minus", size: 36, background: G.background) { if passengers > 1 { passengers -= 1 } }
                    Text("\(passengers)").font(.title3.weight(.semibold)).frame(width: 44).contentTransition(.numericText())
                    CircleIconButton(symbol: "plus", size: 36, background: G.background,
                                     tint: passengers < vehicle.seats ? G.label : G.tertiaryLabel) {
                        if passengers < vehicle.seats { passengers += 1 }
                    }
                }
                .card()

                FareCard(fare: fare)
            }
            .padding(G.pagePadding)
        }
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom) {
            HStack {
                VStack(alignment: .leading, spacing: 2) {
                    Text(L("fare_total")).font(.footnote).foregroundStyle(G.secondaryLabel)
                    Text(Format.money(fare.total)).font(.title3.weight(.semibold)).contentTransition(.numericText())
                }
                Spacer()
                Button(L("next_step")) {
                    showErrors = true
                    let ok = !pickup.trimmingCharacters(in: .whitespaces).isEmpty && !dropoff.trimmingCharacters(in: .whitespaces).isEmpty
                    if ok { focus = nil; withAnimation { step = .pay } }
                }
                .buttonStyle(.capsule)
                .fixedSize()
            }
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
        }
    }

    private func timeTitle(_ option: TimeOption) -> String {
        switch option {
        case .inOne: L("in_hours", "1")
        case .inThree: L("in_hours", "3")
        case .tomorrow: L("tomorrow")
        case .custom: L("custom_time")
        }
    }

    // MARK: Step 2 — review & simulated payment

    private var review: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 16) {
                VStack(alignment: .leading, spacing: 12) {
                    HStack {
                        Text(L(type.titleKey)).font(.title3.weight(.semibold))
                        Spacer()
                        Pill(text: L("demo_badge"), color: G.gold)
                    }
                    RouteLine(from: pickup.trimmingCharacters(in: .whitespaces), to: dropoff.trimmingCharacters(in: .whitespaces))
                    VStack(spacing: 0) {
                        KeyValueRow(key: L("time"), value: Format.dateTime(date(for: timeOption)))
                        KeyValueRow(key: L("vehicle_class"), value: L(vehicle.titleKey))
                        KeyValueRow(key: L("passengers"), value: "\(passengers)")
                    }
                }
                .card()

                FareCard(fare: fare)

                Text(L("payment_method")).font(.footnote).foregroundStyle(G.secondaryLabel)
                VStack(spacing: 0) {
                    ForEach(Array(PaymentMethod.allCases.enumerated()), id: \.element) { i, m in
                        Button { payment = m } label: {
                            HStack {
                                Image(systemName: payment == m ? "largecircle.fill.circle" : "circle")
                                    .foregroundStyle(payment == m ? G.label : G.tertiaryLabel)
                                Text(L(m.titleKey)).foregroundStyle(G.label)
                                Spacer()
                            }
                            .padding(16)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        if i < PaymentMethod.allCases.count - 1 { Divider().padding(.leading, 48) }
                    }
                }
                .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))

                DemoNote(text: L("demo_payment_note"))
            }
            .padding(G.pagePadding)
        }
        .safeAreaInset(edge: .bottom) {
            Button {
                pay()
            } label: {
                if paying { HStack(spacing: 8) { ProgressView().tint(G.onPrimary); Text(L("paying")) } }
                else { Text(L("pay_confirm", Format.money(fare.total))) }
            }
            .buttonStyle(.capsule)
            .disabled(paying)
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
        }
    }

    private func pay() {
        guard !paying else { return }
        paying = true
        Task { @MainActor in
            try? await Task.sleep(for: .milliseconds(900)) // simulated payment, no network
            let order = store.book(type, pickup: pickup, dropoff: dropoff, time: date(for: timeOption),
                                   passengers: passengers, price: fare.total, vehicle: vehicle, payment: payment)
            confirmedID = order.id
            paying = false
            withAnimation { step = .done }
        }
    }

    // MARK: Step 3 — confirmation

    private func confirmation(_ id: String) -> some View {
        VStack(spacing: 12) {
            Spacer()
            Image(systemName: "checkmark.circle.fill").font(.system(size: 72)).foregroundStyle(G.green)
                .symbolEffect(.bounce, value: id)
            Text(L("booking_confirmed")).font(.title3.weight(.semibold))
            Text(L("order_id")).font(.footnote).foregroundStyle(G.secondaryLabel)
            IDChip(id: id)
            Text(L("booking_next_hint")).font(.footnote).foregroundStyle(G.secondaryLabel)
                .multilineTextAlignment(.center).padding(.horizontal, 32).padding(.top, 4)
            Spacer()
            VStack(spacing: 10) {
                NavigationLink(value: AppRoute.order(id)) { Text(L("view_order")) }.buttonStyle(.capsule)
                Button(L("done")) { dismiss() }.buttonStyle(.capsule(.secondary))
            }
            .padding(G.pagePadding)
        }
    }
}

private struct FareCard: View {
    let fare: GoluxStore.Fare

    var body: some View {
        VStack(alignment: .leading, spacing: 8) {
            Text(L("fare_breakdown")).font(.footnote).foregroundStyle(G.secondaryLabel)
            row(L("fare_base"), fare.base)
            if fare.vehicle > 0 { row(L("fare_vehicle"), fare.vehicle) }
            if fare.passengers > 0 { row(L("fare_pax"), fare.passengers) }
            Divider()
            HStack {
                Text(L("fare_total")).fontWeight(.semibold)
                Spacer()
                Text(Format.money(fare.total)).fontWeight(.semibold).contentTransition(.numericText())
            }
        }
        .card()
    }

    private func row(_ label: String, _ value: Double) -> some View {
        HStack {
            Text(label).foregroundStyle(G.secondaryLabel)
            Spacer()
            Text(Format.money(value))
        }
        .font(.subheadline)
    }
}

/// Gold-tinted info banner used for demo disclaimers.
struct DemoNote: View {
    let text: String

    var body: some View {
        HStack(alignment: .top, spacing: 10) {
            Image(systemName: "info.circle.fill").foregroundStyle(G.gold)
            Text(text).font(.footnote).foregroundStyle(G.label)
            Spacer(minLength: 0)
        }
        .padding(14)
        .background(G.gold.opacity(0.1), in: RoundedRectangle(cornerRadius: 16, style: .continuous))
    }
}

private struct CapsuleField: View {
    let label: String
    let hint: String
    @Binding var text: String
    var error: String?

    var body: some View {
        VStack(alignment: .leading, spacing: 4) {
            Text(label).font(.caption2).foregroundStyle(G.secondaryLabel)
            TextField(hint, text: $text)
                .padding(.horizontal, 16)
                .frame(height: 44)
                .background(G.background, in: Capsule())
                .overlay { if error != nil { Capsule().strokeBorder(G.red) } }
            if let error {
                Text(error).font(.caption2).foregroundStyle(G.red).padding(.leading, 16)
            }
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
                    AttractionArt(attraction: a)
                        .aspectRatio(1.3, contentMode: .fit)
                        .overlay {
                            LinearGradient(stops: [.init(color: .clear, location: 0.5), .init(color: .black.opacity(0.55), location: 1)],
                                           startPoint: .top, endPoint: .bottom)
                        }
                        .overlay(alignment: .bottomLeading) {
                            VStack(alignment: .leading, spacing: 8) {
                                Pill(text: L(a.regionKey), color: .white)
                                Text(L(a.nameKey)).font(.system(size: 28, weight: .bold)).foregroundStyle(.white)
                            }
                            .padding(20)
                        }
                        .clipShape(RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))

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

/// Self-made attraction illustration over its gradient, cropped to fill the given frame.
struct AttractionArt: View {
    let attraction: Attraction

    var body: some View {
        Rectangle()
            .fill(attraction.gradient)
            .overlay { Image(attraction.imageName).resizable().scaledToFill() }
            .clipped()
    }
}
