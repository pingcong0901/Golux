import SwiftUI

struct MessagesView: View {
    @Environment(GoluxStore.self) private var store
    @Environment(\.currentRole) private var role

    var body: some View {
        List(store.conversations(for: role)) { c in
            NavigationLink(value: AppRoute.chat(c)) { ConversationRow(conversation: c, last: store.chats[c.id]?.last) }
                .listRowInsets(EdgeInsets(top: 10, leading: 20, bottom: 10, trailing: 16))
                .listRowBackground(G.background)
        }
        .listStyle(.plain)
        .goluxPage(L("tab_messages"))
    }
}

private struct ConversationRow: View {
    let conversation: Conversation
    let last: ChatMessage?

    var body: some View {
        HStack(spacing: 14) {
            if conversation.isSystem {
                Image(systemName: "bell.fill")
                    .foregroundStyle(G.gold)
                    .frame(width: 48, height: 48)
                    .background(G.primary, in: Circle())
            } else {
                Avatar(name: conversation.title, size: 48)
            }
            VStack(alignment: .leading, spacing: 3) {
                HStack {
                    Text(conversation.title).font(.body.weight(.semibold)).lineLimit(1)
                    Spacer()
                    Text(Format.short(last?.time ?? conversation.time)).font(.caption2).foregroundStyle(G.secondaryLabel)
                }
                HStack {
                    Text(last?.displayText ?? conversation.preview).font(.footnote).foregroundStyle(G.secondaryLabel).lineLimit(1)
                    Spacer()
                    if conversation.unread > 0 && last == nil {
                        Text("\(conversation.unread)")
                            .font(.caption2.bold()).foregroundStyle(.white)
                            .frame(minWidth: 20, minHeight: 20)
                            .background(G.red, in: Circle())
                    }
                }
                if let pid = conversation.personID {
                    Text(pid).font(.system(size: 10, design: .monospaced)).foregroundStyle(G.tertiaryLabel)
                }
            }
        }
    }
}

struct ChatView: View {
    let conversation: Conversation
    @Environment(GoluxStore.self) private var store
    @State private var text = ""
    @FocusState private var focused: Bool

    private var messages: [ChatMessage] { store.chats[conversation.id] ?? [] }

    var body: some View {
        ScrollViewReader { proxy in
            ScrollView {
                LazyVStack(spacing: 8) {
                    // Direct chats opened from an order start empty; everything else opens with its notice text.
                    if conversation.previewKey != "msg_placeholder" || conversation.previewText != nil {
                        Bubble(text: conversation.preview, fromMe: false, time: conversation.time)
                    }
                    ForEach(messages) { m in Bubble(text: m.displayText, fromMe: m.fromMe, time: m.time).id(m.id) }
                }
                .padding(16)
            }
            .onChange(of: messages.count) {
                if let last = messages.last { withAnimation { proxy.scrollTo(last.id, anchor: .bottom) } }
            }
        }
        .safeAreaInset(edge: .bottom) {
            HStack(spacing: 8) {
                TextField(L("msg_placeholder"), text: $text)
                    .focused($focused)
                    .submitLabel(.send)
                    .onSubmit(send)
                    .padding(.horizontal, 16)
                    .frame(height: 44)
                    .background(G.fill, in: Capsule())
                CircleIconButton(symbol: "arrow.up", background: text.isEmpty ? G.fill : G.primary,
                                 tint: text.isEmpty ? G.tertiaryLabel : G.onPrimary, action: send)
            }
            .padding(.horizontal, 12)
            .padding(.vertical, 8)
            .background(G.background)
        }
        .goluxPage(conversation.title)
        .toolbar(.hidden, for: .tabBar)
        .onAppear { store.markRead(conversation.id) }
    }

    private func send() {
        let t = text.trimmingCharacters(in: .whitespacesAndNewlines)
        guard !t.isEmpty else { return }
        store.send(t, in: conversation.id, isSystem: conversation.isSystem)
        text = ""
    }
}

private struct Bubble: View {
    let text: String
    let fromMe: Bool
    let time: Date

    var body: some View {
        VStack(alignment: fromMe ? .trailing : .leading, spacing: 2) {
            Text(text)
                .font(.subheadline)
                .foregroundStyle(fromMe ? G.onPrimary : G.label)
                .padding(.horizontal, 14)
                .padding(.vertical, 10)
                .background(fromMe ? G.primary : G.fill, in: RoundedRectangle(cornerRadius: 20, style: .continuous))
                .frame(maxWidth: 280, alignment: fromMe ? .trailing : .leading)
            Text(Format.short(time)).font(.caption2).foregroundStyle(G.secondaryLabel).padding(.horizontal, 6)
        }
        .frame(maxWidth: .infinity, alignment: fromMe ? .trailing : .leading)
    }
}
