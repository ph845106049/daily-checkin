import SwiftUI
import UIKit

struct SettingsView: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.openURL) private var openURL
    @State private var signingOut = false
    let home: Home
    private var lang: Language { store.language }

    private var reminderHelp: String {
        #if DEBUG
        if store.isDemo { return lang.text("demo.reminders") }
        #endif
        return lang.text("reminderHelp")
    }

    private var logoutHelp: String {
        #if DEBUG
        if store.isDemo { return lang.text("demo.badge") }
        #endif
        return lang.text("logoutHelp")
    }

    var body: some View {
        Page {
            Text(lang.text("settings")).font(.largeTitle.bold())
            VStack(alignment: .leading, spacing: 14) {
                Label(home.displayName, systemImage: "person.crop.circle").font(.headline)
                LabeledContent(lang.text("zone"), value: home.timezone)
                    .font(.subheadline).foregroundStyle(Sky.muted)
                Divider()
                HStack {
                    Text(lang.text("language"))
                    Spacer()
                    LanguageMenu()
                }
            }
            .panel()
            VStack(alignment: .leading, spacing: 14) {
                Toggle(isOn: Binding(get: { store.reminders }, set: { enabled in
                    Task { await store.toggleReminders(enabled) }
                })) {
                    Text(lang.text("reminders")).font(.headline)
                }
                .disabled(store.busy || home.hours.isEmpty || store.token == nil)
                .tint(Sky.violet)
                if !home.hours.isEmpty {
                    Text(home.hourLabels).font(.title3.monospacedDigit().bold()).foregroundStyle(Sky.gold)
                }
                Text(reminderHelp).foregroundStyle(Sky.muted).font(.footnote)
                if store.problem == "error.permission" {
                    Button(lang.text("permissions")) {
                        if let url = URL(string: UIApplication.openSettingsURLString) { openURL(url) }
                    }
                }
            }
            .panel()
            VStack(alignment: .leading, spacing: 12) {
                Label(lang.text("about"), systemImage: "info.circle").font(.headline)
                Text(lang.text("rules", home.threshold, home.limit))
                Text(lang.text("disclaimer")).foregroundStyle(Sky.gold)
            }
            .font(.subheadline)
            .panel()
            Button(lang.text("logout"), role: .destructive) { signingOut = true }
                .font(.headline).frame(maxWidth: .infinity).padding(.vertical, 12)
                .disabled(store.busy)
        }
        .refreshable { await store.refresh() }
        .alert(lang.text("logoutTitle"), isPresented: $signingOut) {
            Button(lang.text("cancel"), role: .cancel) {}
            Button(lang.text("logout"), role: .destructive) { store.logout() }
        } message: {
            Text(logoutHelp)
        }
    }
}
