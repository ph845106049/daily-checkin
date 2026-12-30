import SwiftUI

struct GuardianView: View {
    @EnvironmentObject private var store: AppStore
    let home: Home
    @State private var adding = false
    @State private var selected: Guardian?
    @State private var deleting = false
    @State private var confirming = false
    private var lang: Language { store.language }

    var body: some View {
        Page {
            HStack(alignment: .firstTextBaseline) {
                Text(lang.text("guardians")).font(.largeTitle.bold())
                Spacer()
                Text("\(home.guardians.count) / \(home.limit)").foregroundStyle(Sky.gold)
            }
            Text(lang.text("guardianHint", home.threshold))
                .font(.subheadline).foregroundStyle(Sky.muted)
            if home.guardians.isEmpty {
                Label(lang.text("noGuardians"), systemImage: "person.2.badge.plus")
                    .foregroundStyle(Sky.blue).panel()
            }
            ForEach(home.guardians) { guardian in
                VStack(alignment: .leading, spacing: 14) {
                    HStack(alignment: .top, spacing: 12) {
                        Image(systemName: guardian.bound ? "person.crop.circle.badge.checkmark" : "person.crop.circle")
                            .font(.title).foregroundStyle(Sky.violet).accessibilityHidden(true)
                        VStack(alignment: .leading, spacing: 4) {
                            Text(guardian.guardianName).font(.headline)
                            Text(guardian.relationType).font(.subheadline).foregroundStyle(Sky.muted)
                            Text(guardian.mobileMasked).monospacedDigit().foregroundStyle(Sky.muted)
                        }
                        Spacer(minLength: 0)
                        Text(lang.text(guardian.bound ? "bound" : "pending"))
                            .font(.caption.bold()).foregroundStyle(guardian.bound ? Sky.blue : Sky.gold)
                    }
                    Divider()
                    HStack {
                        if guardian.status == "PENDING" {
                            Button(lang.text("simulate")) {
                                selected = guardian
                                confirming = true
                            }
                        }
                        Spacer()
                        Button(lang.text("remove"), role: .destructive) {
                            selected = guardian
                            deleting = true
                        }
                    }
                    .font(.subheadline.weight(.semibold))
                    .disabled(store.busy)
                }
                .panel()
            }
            Button {
                store.problem = nil
                adding = true
            } label: {
                Label(lang.text("add"), systemImage: "plus")
            }
            .buttonStyle(Primary())
            .disabled(store.busy || home.guardians.count >= home.limit)
            if home.guardians.count >= home.limit {
                Text(lang.text("error.limit")).font(.footnote).foregroundStyle(Sky.gold)
            }
            Text(lang.text("simulationHelp")).font(.footnote).foregroundStyle(Sky.muted)
        }
        .refreshable { await store.refresh() }
        .sheet(isPresented: $adding) { GuardianForm() }
        .alert(lang.text("simulate"), isPresented: $confirming, presenting: selected) { guardian in
            Button(lang.text("cancel"), role: .cancel) {}
            Button(lang.text("simulate")) { Task { await store.confirm(guardian) } }
        } message: { guardian in
            Text(lang.text("confirmHelp", guardian.guardianName))
        }
        .alert(lang.text("removeTitle"), isPresented: $deleting, presenting: selected) { guardian in
            Button(lang.text("cancel"), role: .cancel) {}
            Button(lang.text("remove"), role: .destructive) { Task { await store.delete(guardian) } }
        } message: { guardian in
            Text(lang.text("removeHelp", guardian.guardianName))
        }
    }
}

private struct GuardianForm: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var name = ""
    @State private var mobile = ""
    @State private var relation = ""
    private var lang: Language { store.language }
    private var valid: Bool {
        (1...64).contains(name.trimmed.utf16.count) && (1...32).contains(relation.trimmed.utf16.count) &&
            Input.mobile(mobile.trimmed)
    }

    var body: some View {
        Page {
            HStack {
                Text(lang.text("add")).font(.title2.bold())
                Spacer()
                Button(lang.text("cancel")) { dismiss() }
            }
            TextField(lang.text("guardianName"), text: $name)
                .field("person", label: lang.text("guardianName"))
            TextField(lang.text("relation"), text: $relation)
                .field("heart", label: lang.text("relation"))
            TextField(lang.text("mobile"), text: $mobile)
                .keyboardType(.phonePad)
                .field("phone", label: lang.text("mobile"))
            Text(lang.text("contactRules")).font(.footnote).foregroundStyle(Sky.muted)
            if let error = store.problem {
                Text(lang.text(error)).foregroundStyle(Sky.gold)
            }
            Button {
                Task {
                    if await store.add(name: name.trimmed, relation: relation.trimmed, mobile: mobile.trimmed) {
                        dismiss()
                    }
                }
            } label: {
                if store.busy { ProgressView().tint(Sky.night) }
                else { Text(lang.text("save")) }
            }
            .buttonStyle(Primary()).disabled(!valid)
        }
        .disabled(store.busy)
        .interactiveDismissDisabled(store.busy)
        .presentationDragIndicator(.visible)
    }
}
