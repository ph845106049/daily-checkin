import SwiftUI

struct LoginView: View {
    @EnvironmentObject private var store: AppStore
    @State private var registering = false
    @State private var editingOrigin = false
    @State private var name = ""
    @State private var mobile = ""
    @State private var password = ""
    @FocusState private var focus: Field?
    private enum Field: Hashable { case name, mobile, password }

    private var lang: Language { store.language }
    private var valid: Bool {
        Input.mobile(mobile.trimmed) && Input.password(password) &&
            (!registering || (1...64).contains(name.trimmed.utf16.count))
    }

    var body: some View {
        Page {
            HStack { Brand(); Spacer(); LanguageMenu() }
            Whale(morning: false, title: lang.text("welcome"), subtitle: lang.text("tagline"))
            Picker(lang.text("account"), selection: $registering) {
                Text(lang.text("login")).tag(false)
                Text(lang.text("register")).tag(true)
            }
            .pickerStyle(.segmented)
            VStack(spacing: 12) {
                if registering {
                    TextField(lang.text("name"), text: $name)
                        .textContentType(.nickname)
                        .focused($focus, equals: .name)
                        .submitLabel(.next)
                        .onSubmit { focus = .mobile }
                        .field("person", label: lang.text("name"))
                }
                TextField(lang.text("mobile"), text: $mobile)
                    .textContentType(.telephoneNumber)
                    .keyboardType(.phonePad)
                    .focused($focus, equals: .mobile)
                    .field("phone", label: lang.text("mobile"))
                SecureField(lang.text("password"), text: $password)
                    .textContentType(registering ? .newPassword : .password)
                    .focused($focus, equals: .password)
                    .submitLabel(.go)
                    .onSubmit { submit() }
                    .field("lock", label: lang.text("password"))
                if registering || (!mobile.isEmpty && !Input.mobile(mobile.trimmed)) ||
                    (!password.isEmpty && !Input.password(password)) {
                    Text(lang.text("requirements")).font(.footnote).foregroundStyle(Sky.muted)
                        .frame(maxWidth: .infinity, alignment: .leading)
                }
            }
            Button(action: submit) {
                if store.busy { ProgressView().tint(Sky.night) }
                else { Text(lang.text(registering ? "register" : "login")) }
            }
            .buttonStyle(Primary())
            .disabled(!valid || store.busy)
            #if DEBUG
            Button {
                password = ""
                mobile = ""
                name = ""
                focus = nil
                store.startDemo()
            } label: {
                Label(lang.text("demo.start"), systemImage: "sparkles")
                    .font(.headline)
                    .foregroundStyle(Sky.gold)
                    .frame(maxWidth: .infinity, minHeight: 48)
                    .background(Sky.gold.opacity(0.09), in: RoundedRectangle(cornerRadius: 16))
            }
            .accessibilityIdentifier("start-demo")
            #endif
            Button { editingOrigin = true } label: {
                Label(store.origin.isEmpty ? lang.text("configure") : store.origin, systemImage: "server.rack")
                    .font(.footnote).lineLimit(2).foregroundStyle(store.origin.isEmpty ? Sky.gold : Sky.muted)
                    .frame(maxWidth: .infinity).padding(.vertical, 8)
            }
        }
        .disabled(store.busy)
        .onChange(of: registering) { _, _ in store.problem = nil }
        .sheet(isPresented: $editingOrigin) { ServerView(initial: store.origin) }
    }

    private func submit() {
        guard valid && !store.busy else { return }
        guard API.validatedOrigin(store.origin) != nil else { editingOrigin = true; return }
        focus = nil
        Task {
            await store.authenticate(mobile: mobile.trimmed, password: password,
                                     name: registering ? name.trimmed : nil)
        }
    }
}

private struct ServerView: View {
    @EnvironmentObject private var store: AppStore
    @Environment(\.dismiss) private var dismiss
    @State private var origin: String
    private var lang: Language { store.language }

    init(initial: String) { _origin = State(initialValue: initial) }

    var body: some View {
        Page {
            HStack {
                Text(lang.text("configure")).font(.title2.bold())
                Spacer()
                Button(lang.text("cancel")) { dismiss() }
            }
            Text(lang.text("serverHelp")).foregroundStyle(Sky.muted)
            TextField("https://api.example.com", text: $origin)
                .keyboardType(.URL).textInputAutocapitalization(.never).autocorrectionDisabled()
                .field("globe", label: lang.text("configure"))
            Button(lang.text("save")) {
                store.setOrigin(origin)
                store.problem = nil
                dismiss()
            }
            .buttonStyle(Primary()).disabled(API.validatedOrigin(origin) == nil)
            if !API.defaultOrigin.isEmpty {
                Button(lang.text("reset")) { origin = API.defaultOrigin }
            }
        }
        .presentationDetents([.medium, .large])
        .presentationDragIndicator(.visible)
    }
}
