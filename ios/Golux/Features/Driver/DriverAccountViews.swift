import SwiftUI

/// 银行账户 (mirrors Android BankAccountsScreen).
struct BankAccountsView: View {
    @Environment(GoluxStore.self) private var store
    @State private var adding = false

    var body: some View {
        ScrollView {
            VStack(spacing: 14) {
                if store.myBankAccounts.isEmpty { EmptyStateView() }
                ForEach(store.myBankAccounts) { a in
                    VStack(alignment: .leading, spacing: 0) {
                        Label(a.bank, systemImage: "building.columns.fill")
                            .font(.headline)
                            .foregroundStyle(G.onPrimary)
                            .labelStyle(GoldIconLabel())
                        Text("••••  ••••  \(a.last4)")
                            .font(.system(size: 22, weight: .bold, design: .monospaced))
                            .foregroundStyle(G.onPrimary)
                            .padding(.top, 28)
                        Text(store.meDriver.name).font(.footnote).foregroundStyle(G.onPrimary.opacity(0.6)).padding(.top, 6)
                    }
                    .card(G.primary, padding: 20)
                }
                Button { adding = true } label: { Label(L("add_bank_card"), systemImage: "plus") }
                    .buttonStyle(.capsule(.secondary))
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("bank_accounts"))
        .toolbar(.hidden, for: .tabBar)
        .toolbar { ToolbarItem(placement: .topBarTrailing) { CircleIconButton(symbol: "plus", size: 34) { adding = true } } }
        .sheet(isPresented: $adding) { AddBankSheet() }
    }
}

private struct GoldIconLabel: LabelStyle {
    func makeBody(configuration: Configuration) -> some View {
        HStack(spacing: 10) {
            configuration.icon.foregroundStyle(G.gold)
            configuration.title
        }
    }
}

struct AddBankSheet: View {
    @Environment(GoluxStore.self) private var store
    @Environment(\.dismiss) private var dismiss
    private let banks = ["Maybank", "CIMB", "Public Bank", "RHB", "Hong Leong", "AmBank"]
    @State private var bank = "Maybank"
    @State private var number = ""
    @State private var showError = false

    var body: some View {
        NavigationStack {
            VStack(alignment: .leading, spacing: 14) {
                Text(L("bank_name")).font(.caption).foregroundStyle(G.secondaryLabel)
                ScrollView(.horizontal, showsIndicators: false) {
                    HStack(spacing: 8) {
                        ForEach(banks, id: \.self) { b in ChoiceChip(text: b, selected: b == bank) { bank = b } }
                    }
                }
                FormField(label: L("account_number"), text: $number, error: showError ? L("err_required") : nil, keyboard: .numberPad)
                Button(L("save")) {
                    guard number.filter(\.isNumber).count >= 8 else { showError = true; return }
                    store.addBankAccount(bank: bank, number: number)
                    dismiss()
                }
                .buttonStyle(.capsule)
                Spacer()
            }
            .padding(G.pagePadding)
            .goluxPage(L("add_bank_card"))
        }
        .presentationDetents([.medium])
    }
}

/// 我的评价 (driver).
struct DriverReviewsView: View {
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let d = store.meDriver
        ScrollView {
            VStack(spacing: 12) {
                VStack(spacing: 6) {
                    Text(String(format: "%.2f", d.rating)).font(.system(size: 44, weight: .bold))
                    StarRating(stars: Int(d.rating.rounded()), size: 18)
                    Text(L("reviews_count", "\(d.ratingCount)")).font(.footnote).foregroundStyle(G.secondaryLabel)
                }
                .frame(maxWidth: .infinity)
                .card()
                let list = store.reviewsFor(d.id)
                if list.isEmpty { EmptyStateView() }
                ForEach(list) { ReviewCard(review: $0) }
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("my_reviews"))
        .toolbar(.hidden, for: .tabBar)
    }
}

struct ReviewCard: View {
    let review: Review
    @Environment(GoluxStore.self) private var store

    var body: some View {
        let name = store.customer(review.customerID)?.name ?? "—"
        VStack(alignment: .leading, spacing: 10) {
            HStack(spacing: 10) {
                Avatar(name: name, size: 36)
                VStack(alignment: .leading, spacing: 2) {
                    Text(name).font(.subheadline.weight(.semibold))
                    Text(Format.short(review.time)).font(.caption2).foregroundStyle(G.secondaryLabel)
                }
                Spacer()
                StarRating(stars: review.stars, size: 12)
            }
            if !review.tags.isEmpty {
                HStack(spacing: 6) { ForEach(review.tags) { Pill(text: L($0.titleKey), color: G.gold) } }
            }
            if !review.comment.isEmpty { Text(review.comment).font(.callout) }
        }
        .card()
    }
}

/// 证件与车辆 (driver).
struct DocumentsView: View {
    @Environment(GoluxStore.self) private var store
    @State private var submitted = false

    var body: some View {
        let d = store.meDriver
        let docs = store.documentsOf(d.id)
        ScrollView {
            VStack(spacing: 14) {
                VStack(alignment: .leading, spacing: 4) {
                    Text(L("vehicle")).font(.footnote).foregroundStyle(G.secondaryLabel)
                    Text(d.vehicle).font(.headline)
                    Text(d.plate).font(.subheadline).foregroundStyle(G.secondaryLabel)
                }
                .card()
                if docs.isEmpty { EmptyStateView() }
                VStack(spacing: 0) {
                    ForEach(docs) { doc in
                        HStack(spacing: 12) {
                            Image(systemName: "doc.text.fill")
                                .frame(width: 40, height: 40)
                                .background(G.background, in: Circle())
                            VStack(alignment: .leading, spacing: 2) {
                                Text(L(doc.type.titleKey)).font(.body.weight(.semibold))
                                Text(doc.number).font(.caption2).foregroundStyle(G.secondaryLabel)
                                Text(L("expires_on", Format.date(doc.expiry))).font(.footnote).foregroundStyle(G.secondaryLabel)
                            }
                            Spacer()
                            VStack(alignment: .trailing, spacing: 6) {
                                status(doc)
                                if !doc.updatePending {
                                    Button(L("update_doc")) {
                                        store.requestDocumentUpdate(d.id, doc.type)
                                        submitted = true
                                    }
                                    .font(.footnote.weight(.semibold))
                                    .foregroundStyle(G.label)
                                    .padding(.horizontal, 14).padding(.vertical, 6)
                                    .background(G.background, in: Capsule())
                                    .overlay(Capsule().strokeBorder(G.separator))
                                    .buttonStyle(.plain)
                                }
                            }
                        }
                        .padding(16)
                        if doc.id != docs.last?.id { Divider().padding(.leading, 68) }
                    }
                }
                .background(G.fill, in: RoundedRectangle(cornerRadius: G.cardRadius, style: .continuous))
            }
            .padding(G.pagePadding)
        }
        .goluxPage(L("documents"))
        .toolbar(.hidden, for: .tabBar)
        .alert(L("doc_update_submitted"), isPresented: $submitted) { Button(L("ok")) {} }
    }

    @ViewBuilder
    private func status(_ doc: DriverDocument) -> some View {
        if doc.updatePending {
            Pill(text: L("review_pending"), color: G.orange)
        } else if doc.expiry.timeIntervalSinceNow < 45 * 86_400 {
            Pill(text: L("doc_expiring"), color: G.orange)
        } else {
            Pill(text: L("doc_valid"), color: G.green)
        }
    }
}
