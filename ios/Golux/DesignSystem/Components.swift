import SwiftUI
import UIKit

// MARK: - Buttons: capsule wherever possible, circle for icon-only actions.

struct CapsuleButtonStyle: ButtonStyle {
    enum Kind { case primary, secondary, destructive, outline }
    var kind: Kind = .primary
    var height: CGFloat = 52

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(size: height < 44 ? 15 : 17, weight: .semibold))
            .lineLimit(1)
            .foregroundStyle(foreground)
            .padding(.horizontal, 22)
            .frame(height: height)
            .frame(maxWidth: .infinity)
            .background(background, in: Capsule())
            .overlay { if kind == .outline { Capsule().strokeBorder(G.separator) } }
            .scaleEffect(configuration.isPressed ? 0.97 : 1)
            .animation(.spring(response: 0.25, dampingFraction: 0.7), value: configuration.isPressed)
    }

    private var foreground: Color {
        switch kind {
        case .primary: G.onPrimary
        case .secondary, .outline: G.label
        case .destructive: G.red
        }
    }

    private var background: Color {
        switch kind {
        case .primary: G.primary
        case .secondary: G.fill
        case .destructive: G.red.opacity(0.1)
        case .outline: G.background
        }
    }
}

extension ButtonStyle where Self == CapsuleButtonStyle {
    static var capsule: CapsuleButtonStyle { .init() }
    static func capsule(_ kind: CapsuleButtonStyle.Kind, height: CGFloat = 52) -> CapsuleButtonStyle {
        .init(kind: kind, height: height)
    }
}

struct CircleIconButton: View {
    let symbol: String
    var size: CGFloat = 44
    var background: Color = G.fill
    var tint: Color = G.label
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            Image(systemName: symbol)
                .font(.system(size: size * 0.4, weight: .semibold))
                .foregroundStyle(tint)
                .frame(width: size, height: size)
                .background(background, in: Circle())
        }
        .buttonStyle(.plain)
    }
}

/// Symbol in a circle with a caption (service shortcuts).
struct CircleAction: View {
    let symbol: String
    let title: String
    let action: () -> Void

    var body: some View {
        Button(action: action) {
            VStack(spacing: 8) {
                Image(systemName: symbol)
                    .font(.system(size: 22, weight: .medium))
                    .foregroundStyle(G.label)
                    .frame(width: 60, height: 60)
                    .background(G.fill, in: Circle())
                Text(title).font(.footnote).foregroundStyle(G.label).lineLimit(1)
            }
            .frame(maxWidth: .infinity)
        }
        .buttonStyle(.plain)
    }
}

// MARK: - Surfaces

struct CardModifier: ViewModifier {
    var color: Color = G.fill
    var padding: CGFloat = 18

    func body(content: Content) -> some View {
        content
            .padding(padding)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(color, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
    }
}

extension View {
    func card(_ color: Color = G.fill, padding: CGFloat = 18) -> some View {
        modifier(CardModifier(color: color, padding: padding))
    }

    /// Standard page chrome: title pinned at the very top, centered (inline navigation bar), white bar.
    func goluxPage(_ title: String) -> some View {
        self
            .navigationTitle(title)
            .navigationBarTitleDisplayMode(.inline)
            .toolbarBackground(G.background, for: .navigationBar)
            .toolbarBackground(.visible, for: .navigationBar)
            .background(G.background)
    }
}

struct SectionHeader: View {
    let title: String
    var body: some View {
        Text(title)
            .font(.system(size: 20, weight: .semibold))
            .tracking(-0.3)
            .foregroundStyle(G.label)
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(.top, 8)
    }
}

// MARK: - Small pieces

struct Pill: View {
    let text: String
    let color: Color
    var body: some View {
        Text(text)
            .font(.system(size: 12, weight: .semibold))
            .lineLimit(1)
            .foregroundStyle(color)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(color.opacity(0.12), in: Capsule())
    }
}

struct StatusPill: View {
    let status: OrderStatus
    var body: some View { Pill(text: L(status.titleKey), color: status.color) }
}

struct VerificationPill: View {
    let verification: Verification
    var body: some View {
        switch verification {
        case .pending: Pill(text: L("pending_reviews"), color: G.orange)
        case .verified: Pill(text: L("verified"), color: G.green)
        case .rejected: Pill(text: L("rejected"), color: G.red)
        }
    }
}

/// Monospaced Golux ID with tap-to-copy.
struct IDChip: View {
    let id: String
    var light = false
    @State private var copied = false

    var body: some View {
        Button {
            UIPasteboard.general.string = id
            copied = true
            DispatchQueue.main.asyncAfter(deadline: .now() + 1.5) { copied = false }
        } label: {
            HStack(spacing: 6) {
                Text(copied ? L("copied") : id).font(.system(size: 12, design: .monospaced))
                Image(systemName: copied ? "checkmark" : "doc.on.doc").font(.system(size: 10, weight: .semibold))
                    .opacity(0.7)
            }
            .foregroundStyle(light ? Color.white : G.label)
            .padding(.horizontal, 10)
            .padding(.vertical, 5)
            .background(light ? Color.white.opacity(0.15) : G.fill, in: Capsule())
        }
        .buttonStyle(.plain)
        .sensoryFeedback(.success, trigger: copied) { _, new in new }
    }
}

struct Avatar: View {
    let name: String
    var size: CGFloat = 44
    var background: Color = G.fillStrong

    var body: some View {
        let initials = name.split(separator: " ").prefix(2).compactMap { $0.first.map { String($0).uppercased() } }.joined()
        Text(initials)
            .font(.system(size: size * 0.36, weight: .semibold))
            .foregroundStyle(G.label)
            .frame(width: size, height: size)
            .background(background, in: Circle())
    }
}

struct StatTile: View {
    let label: String
    let value: String
    var accent: Color = G.label

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(label).font(.footnote).foregroundStyle(G.secondaryLabel).lineLimit(1)
            Text(value).font(.system(size: 22, weight: .bold)).tracking(-0.4).foregroundStyle(accent)
                .lineLimit(1).minimumScaleFactor(0.6)
        }
        .padding(16)
        .frame(maxWidth: .infinity, alignment: .leading)
        .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
    }
}

struct EmptyStateView: View {
    var body: some View {
        Text(L("no_data")).font(.footnote).foregroundStyle(G.secondaryLabel)
            .frame(maxWidth: .infinity).padding(.vertical, 48)
    }
}

struct KeyValueRow: View {
    let key: String
    let value: String
    var body: some View {
        HStack(alignment: .top) {
            Text(key).foregroundStyle(G.secondaryLabel)
            Spacer(minLength: 16)
            Text(value).multilineTextAlignment(.trailing).foregroundStyle(G.label)
        }
        .font(.subheadline)
        .padding(.vertical, 6)
    }
}

/// Native segmented control with localized titles.
struct SegmentedPicker: View {
    let options: [String]
    @Binding var selection: Int

    var body: some View {
        Picker("", selection: $selection) {
            ForEach(options.indices, id: \.self) { Text(options[$0]).tag($0) }
        }
        .pickerStyle(.segmented)
    }
}
