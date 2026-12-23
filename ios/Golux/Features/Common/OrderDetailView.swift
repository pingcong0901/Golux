import SwiftUI

/// Order detail for all four roles (mirrors Android OrderDetail.kt): progress, contact,
/// navigation, arrival step, cancel reasons, rating and (re)assignment.
struct OrderDetailView: View {
    let orderID: String
    @Environment(GoluxStore.self) private var store
    @Environment(\.currentRole) private var role
    @Environment(\.dismiss) private var dismiss
    @Environment(\.openURL) private var openURL
    @State private var sheet: Sheet?

    enum Sheet: String, Identifiable { case assign, cancel, rate; var id: String { rawValue } }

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

                    if order.status != .cancelled {
                        ProgressCard(status: order.status)
                    } else if let reason = order.cancelReason {
                        KeyValueRow(key: L("cancel_reason_title"), value: L(reason.titleKey)).card()
                    }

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

                    if let review = store.review(of: order.id) { ReviewSummary(review: review) }
                    parties(order)
                }
                .padding(G.pagePadding)
            }
            .safeAreaInset(edge: .bottom) { actions(order) }
            .goluxPage(L("order_detail"))
            .toolbar(.hidden, for: .tabBar)
            .sheet(item: $sheet) { s in
                switch s {
                case .assign: AssignDriverSheet(order: order)
                case .cancel: CancelSheet(order: order)
                case .rate: RateSheet(order: order)
                }
            }
        }
    }

    @ViewBuilder
    private func parties(_ order: Order) -> some View {
        let customer = store.customer(order.customerID)
        let driver = store.driver(order.driverID)
        let live = order.status.hasDriverEnRoute
        if role != .customer {
            PartyCard(label: L("role_customer"), name: customer?.name, id: order.customerID,
                      phone: live && role == .driver ? customer?.phone : nil,
                      chatWith: live && role == .driver ? customer?.id : nil)
        }
        if let d = driver {
            PartyCard(label: L("role_driver"), name: d.name, id: d.id,
                      detail: "\(d.vehicle) · \(d.plate) · ★ \(String(format: "%.2f", d.rating))",
                      phone: live && role != .driver ? d.phone : nil,
                      chatWith: live && role != .driver ? d.id : nil)
        } else if order.status != .cancelled {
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

    private func navigate(_ order: Order) {
        let target = order.status == .ongoing ? order.dropoff : order.pickup
        let q = target.addingPercentEncoding(withAllowedCharacters: .urlQueryAllowed) ?? ""
        if let url = URL(string: "http://maps.apple.com/?daddr=\(q)") { openURL(url) }
    }

    @ViewBuilder
    private func actions(_ order: Order) -> some View {
        let rated = store.review(of: order.id) != nil
        let buttons = HStack(spacing: 12) {
            switch role {
            case .driver:
                if order.status == .pending && order.driverID == nil {
                    Button(L("decline")) { store.decline(order.id); dismiss() }.buttonStyle(.capsule(.secondary))
                    Button(L("accept")) { store.accept(order.id) }.buttonStyle(.capsule)
                } else if order.status == .accepted || order.status == .arrived || order.status == .ongoing {
                    Button { navigate(order) } label: { Label(L("navigate"), systemImage: "location.north.fill") }
                        .buttonStyle(.capsule(.secondary))
                    if order.status == .accepted {
                        Button(L("arrived_pickup")) { store.arrive(order.id) }.buttonStyle(.capsule)
                    } else if order.status == .arrived {
                        Button(L("start_trip")) { store.startTrip(order.id) }.buttonStyle(.capsule)
                    } else {
                        Button(L("complete_trip")) { store.completeTrip(order.id) }.buttonStyle(.capsule)
                    }
                }
            case .company:
                if order.status == .pending {
                    Button(L("assign_driver")) { sheet = .assign }.buttonStyle(.capsule)
                } else if order.status == .accepted {
                    Button(L("reassign_driver")) { sheet = .assign }.buttonStyle(.capsule(.secondary))
                }
            case .customer, .admin:
                if order.status == .pending || order.status == .accepted || order.status == .arrived {
                    Button(L("cancel_order")) { sheet = .cancel }.buttonStyle(.capsule(.destructive))
                }
                if role == .customer && order.status == .completed && !rated && order.driverID != nil {
                    Button(L("rate_trip")) { sheet = .rate }.buttonStyle(.capsule)
                }
            }
        }
        buttons
            .padding(.horizontal, G.pagePadding)
            .padding(.vertical, 12)
            .background(G.background)
            .sensoryFeedback(.success, trigger: order.status)
    }
}

/// 待接单 → 已接单 → 司机已到达 → 进行中 → 已完成
private struct ProgressCard: View {
    let status: OrderStatus
    private let steps: [OrderStatus] = [.pending, .accepted, .arrived, .ongoing, .completed]

    var body: some View {
        let current = steps.firstIndex(of: status) ?? 0
        VStack(alignment: .leading, spacing: 12) {
            Text(L("order_progress")).font(.footnote).foregroundStyle(G.secondaryLabel)
            HStack(spacing: 0) {
                ForEach(steps.indices, id: \.self) { i in
                    ZStack {
                        Circle().fill(i <= current ? G.primary : G.fillStrong)
                            .frame(width: i == current ? 22 : 16, height: i == current ? 22 : 16)
                        if i < current {
                            Image(systemName: "checkmark").font(.system(size: 8, weight: .bold)).foregroundStyle(G.onPrimary)
                        } else if i == current {
                            Circle().fill(G.gold).frame(width: 8, height: 8)
                        }
                    }
                    if i < steps.count - 1 {
                        Rectangle().fill(i < current ? G.primary : G.fillStrong).frame(height: 2)
                    }
                }
            }
            Text(L(status.titleKey)).font(.body.weight(.semibold))
        }
        .card()
        .animation(.snappy, value: status)
    }
}

private struct ReviewSummary: View {
    let review: Review
    var body: some View {
        VStack(alignment: .leading, spacing: 10) {
            HStack {
                Text(L("your_rating")).font(.footnote).foregroundStyle(G.secondaryLabel)
                Spacer()
                StarRating(stars: review.stars, size: 14)
            }
            if !review.tags.isEmpty {
                HStack(spacing: 6) { ForEach(review.tags) { Pill(text: L($0.titleKey), color: G.gold) } }
            }
            if !review.comment.isEmpty { Text(review.comment).font(.callout) }
        }
        .card()
    }
}

private struct PartyCard: View {
    let label: String
    let name: String?
    let id: String
    var detail: String? = nil
    var phone: String? = nil
    var chatWith: String? = nil
    @Environment(\.openURL) private var openURL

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
            if phone != nil || chatWith != nil {
                HStack(spacing: 10) {
                    if let phone {
                        Button {
                            let digits = phone.filter { $0.isNumber || $0 == "+" }
                            if let url = URL(string: "tel:\(digits)") { openURL(url) }
                        } label: { Label(L("call"), systemImage: "phone.fill") }
                            .buttonStyle(.capsule(.outline, height: 42))
                    }
                    if let chatWith {
                        NavigationLink(value: AppRoute.chat(Conversation(
                            id: GoluxStore.chatID(chatWith), personName: name ?? "", personID: chatWith,
                            previewKey: "msg_placeholder", previewArg: nil, time: Date(), unread: 0))) {
                            Label(L("message"), systemImage: "bubble.left.fill")
                        }
                        .buttonStyle(.capsule(.outline, height: 42))
                    }
                }
                .padding(.top, 4)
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
        let candidates = store.drivers.filter {
            $0.companyID == order.companyID && $0.online && !$0.onTrip && !$0.suspended && $0.id != order.driverID
        }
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
            .goluxPage(L(order.driverID == nil ? "assign_driver" : "reassign_driver"))
        }
        .presentationDetents([.medium, .large])
    }
}

private struct CancelSheet: View {
    let order: Order
    @Environment(GoluxStore.self) private var store
    @Environment(\.currentRole) private var role
    @Environment(\.dismiss) private var dismiss
    @State private var reason: CancelReason?

    var body: some View {
        NavigationStack {
            VStack(spacing: 16) {
                VStack(spacing: 0) {
                    ForEach(CancelReason.allCases) { r in
                        Button { reason = r } label: {
                            HStack {
                                Text(L(r.titleKey)).foregroundStyle(G.label)
                                Spacer()
                                if reason == r { Image(systemName: "checkmark").fontWeight(.semibold) }
                            }
                            .padding(16)
                            .contentShape(Rectangle())
                        }
                        .buttonStyle(.plain)
                        if r != CancelReason.allCases.last { Divider().padding(.leading, 16) }
                    }
                }
                .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
                Button(L("cancel_confirm")) {
                    store.cancel(order.id, reason: reason, by: role)
                    dismiss()
                }
                .buttonStyle(.capsule(.destructive))
                .disabled(reason == nil)
                .opacity(reason == nil ? 0.4 : 1)
                Spacer()
            }
            .padding(G.pagePadding)
            .goluxPage(L("cancel_reason_title"))
        }
        .presentationDetents([.medium])
    }
}

private struct RateSheet: View {
    let order: Order
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    @State private var stars = 5
    @State private var tags: Set<ReviewTag> = []
    @State private var comment = ""

    var body: some View {
        NavigationStack {
            ScrollView {
                VStack(spacing: 16) {
                    if let d = store.driver(order.driverID) {
                        Avatar(name: d.name, size: 64, background: G.gold)
                        Text(d.name).font(.headline)
                    }
                    StarRating(stars: stars, size: 34) { stars = $0 }
                    LazyVGrid(columns: [GridItem(.flexible()), GridItem(.flexible())], spacing: 8) {
                        ForEach(ReviewTag.allCases) { t in
                            ChoiceChip(text: L(t.titleKey), selected: tags.contains(t)) {
                                if tags.contains(t) { tags.remove(t) } else { tags.insert(t) }
                            }
                        }
                    }
                    FormField(label: "", text: $comment, hint: L("rate_comment_hint"), lines: 3)
                    Button(L("submit")) {
                        store.rate(order.id, stars: stars, tags: ReviewTag.allCases.filter { tags.contains($0) }, comment: comment)
                        dismiss()
                    }
                    .buttonStyle(.capsule)
                }
                .padding(G.pagePadding)
            }
            .goluxPage(L("rate_title"))
        }
        .presentationDetents([.large])
    }
}
