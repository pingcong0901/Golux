import SwiftUI

/// Order summary card used by every role's order list. Taps push the order detail.
struct OrderRow<Footer: View>: View {
    let order: Order
    @ViewBuilder var footer: () -> Footer

    var body: some View {
        VStack(alignment: .leading, spacing: 14) {
            NavigationLink(value: AppRoute.order(order.id)) {
                VStack(alignment: .leading, spacing: 14) {
                    HStack(spacing: 8) {
                        Text(L(order.type.titleKey)).font(.subheadline.weight(.semibold))
                        Text(order.id).font(.system(size: 11, design: .monospaced)).foregroundStyle(G.secondaryLabel).lineLimit(1)
                        Spacer(minLength: 4)
                        StatusPill(status: order.status)
                    }
                    RouteLine(from: order.pickup, to: order.dropoff)
                    HStack {
                        Text(Format.dateTime(order.time)).font(.footnote).foregroundStyle(G.secondaryLabel)
                        Spacer()
                        Text(Format.money(order.price)).font(.subheadline.weight(.semibold))
                    }
                }
                .contentShape(Rectangle())
            }
            .buttonStyle(.plain)
            footer()
        }
        .foregroundStyle(G.label)
        .card()
    }
}

extension OrderRow where Footer == EmptyView {
    init(order: Order) { self.init(order: order, footer: { EmptyView() }) }
}

/// Pickup → destination with iOS-style connector dots.
struct RouteLine: View {
    let from: String
    let to: String

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            VStack(spacing: 0) {
                Circle().fill(G.label).frame(width: 8, height: 8)
                Rectangle().fill(G.tertiaryLabel).frame(width: 1.5, height: 18)
                RoundedRectangle(cornerRadius: 2).fill(G.gold).frame(width: 8, height: 8)
            }
            .padding(.top, 5)
            VStack(alignment: .leading, spacing: 8) {
                Text(from).lineLimit(1)
                Text(to).lineLimit(1)
            }
            .font(.subheadline)
        }
    }
}
