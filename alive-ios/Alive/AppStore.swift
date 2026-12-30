import Foundation
import Combine

@MainActor
final class AppStore: ObservableObject {
    @Published private(set) var language: Language
    @Published private(set) var origin: String
    @Published private(set) var home: Home? = nil
    @Published private(set) var busy = false
    @Published private(set) var reminders = false
    @Published private(set) var token: String? = nil
    @Published var problem: String? = nil

    private let defaults = UserDefaults.standard
    private var api: API { API(origin: origin, token: token) }

    #if DEBUG
    private var demo: DemoSession?
    var isDemo: Bool { demo != nil }

    func startDemo() {
        guard !busy, token == nil, home == nil else { return }
        let session = DemoSession(language: language)
        demo = session
        problem = nil
        home = session.home
    }

    @discardableResult
    private func editDemo(_ action: (DemoSession) throws -> Void) -> Bool {
        guard let demo else { return false }
        do {
            try action(demo)
            problem = nil
            home = demo.home
            return true
        } catch {
            problem = (error as? Failure)?.key ?? "error.input"
            return false
        }
    }
    #endif

    init() {
        language = Language(rawValue: UserDefaults.standard.string(forKey: "language") ?? "") ?? .preferred()
        origin = UserDefaults.standard.string(forKey: "origin") ?? API.defaultOrigin
        do {
            token = try SessionVault.read(origin: origin)
        } catch {
            problem = "error.keychain"
        }
        if token == nil { Reminders.cancel() }
    }

    func setOrigin(_ value: String) {
        guard token == nil, home == nil, !busy, let valid = API.validatedOrigin(value) else { return }
        origin = valid.absoluteString
        defaults.set(origin, forKey: "origin")
    }

    private func remember(_ language: Language) {
        self.language = language
        defaults.set(language.rawValue, forKey: "language")
    }

    private func endSession() {
        SessionVault.clear()
        Reminders.cancel()
        defaults.removeObject(forKey: "reminders")
        reminders = false
        token = nil
        home = nil
    }

    func logout() {
        guard !busy else { return }
        #if DEBUG
        if let session = demo {
            demo = nil
            home = nil
            problem = nil
            language = session.initialLanguage
            return
        }
        #endif
        endSession()
        problem = nil
    }

    // All account operations are serialized, including reminder updates and foreground refreshes.
    @discardableResult
    private func perform(_ action: () async throws -> Void) async -> Bool {
        #if DEBUG
        guard !isDemo else { return false }
        #endif
        guard !busy else { return false }
        busy = true
        problem = nil
        defer { busy = false }
        do {
            try await action()
            return true
        } catch {
            if Task.isCancelled || (error as? URLError)?.code == .cancelled { return false }
            let key = (error as? Failure)?.key ?? "error.network"
            if key == "error.expired" { endSession() }
            if key == "error.checked" || key == "error.stale" || key == "error.limit" {
                if key == "error.checked" { Reminders.cancel() }
                do {
                    try await reload()
                } catch let failure as Failure where failure.key == "error.expired" {
                    endSession()
                    problem = failure.key
                    return false
                } catch {
                    problem = "error.refresh"
                    return false
                }
            }
            problem = key
            return false
        }
    }

    func authenticate(mobile: String, password: String, name: String?) async {
        guard token == nil, home == nil else { return }
        await perform {
            let result = try await api.authenticate(mobile: mobile, password: password, name: name, language: language)
            guard !result.accessToken.isEmpty else { throw Failure("error.server") }
            try SessionVault.save(result.accessToken, origin: origin)
            token = result.accessToken
            remember(Language(rawValue: result.languageCode) ?? language)
            try await reload()
        }
    }

    func refresh() async {
        #if DEBUG
        if isDemo {
            editDemo { $0.refresh() }
            return
        }
        #endif
        guard token != nil else { return }
        await perform { try await reload() }
    }

    private func reload() async throws {
        let data = try await api.home()
        home = data
        remember(Language(rawValue: data.languageCode) ?? language)
        reminders = defaults.bool(forKey: "reminders")
        if reminders { await schedule() }
    }

    func checkin(_ message: String) async -> Bool {
        #if DEBUG
        if isDemo { return editDemo { try $0.checkin(message) } }
        #endif
        guard token != nil else { return false }
        return await perform {
            let receipt = try await api.checkin(message)
            home?.apply(receipt, message: message.isEmpty ? nil : message)
            if reminders { await schedule() }
        }
    }

    func add(name: String, relation: String, mobile: String) async -> Bool {
        #if DEBUG
        if isDemo { return editDemo { try $0.add(name: name, relation: relation, mobile: mobile) } }
        #endif
        guard token != nil else { return false }
        return await perform {
            let guardian = try await api.createGuardian(name: name, relation: relation, mobile: mobile)
            home?.guardians.insert(guardian, at: 0)
        }
    }

    func confirm(_ guardian: Guardian) async {
        #if DEBUG
        if isDemo {
            editDemo { try $0.confirm(guardian.id) }
            return
        }
        #endif
        guard token != nil else { return }
        await perform {
            let result = try await api.confirm(guardian.id)
            if let index = home?.guardians.firstIndex(where: { $0.id == result.id }) {
                home?.guardians[index] = result
            }
        }
    }

    func delete(_ guardian: Guardian) async {
        #if DEBUG
        if isDemo {
            editDemo { $0.delete(guardian.id) }
            return
        }
        #endif
        guard token != nil else { return }
        await perform {
            try await api.delete(guardian.id)
            home?.guardians.removeAll { $0.id == guardian.id }
        }
    }

    func select(_ value: Language) async {
        guard value != language else { return }
        #if DEBUG
        if isDemo {
            editDemo { $0.select(value) }
            language = value
            return
        }
        #endif
        await perform {
            if token == nil {
                remember(value)
            } else {
                let settings = try await api.setLanguage(value)
                guard let updated = Language(rawValue: settings.languageCode) else { throw Failure("error.locale") }
                home?.languageCode = updated.rawValue
                remember(updated)
                if reminders { await schedule() }
            }
        }
    }

    func toggleReminders(_ enabled: Bool) async {
        guard token != nil else { return }
        await perform {
            if enabled {
                await schedule(requestPermission: true)
            } else {
                Reminders.cancel()
                reminders = false
                defaults.set(false, forKey: "reminders")
            }
        }
    }

    private func schedule(requestPermission: Bool = false) async {
        guard let home else { return }
        do {
            try await Reminders.schedule(for: home, language: language, requestPermission: requestPermission)
            reminders = true
        } catch {
            Reminders.cancel()
            reminders = false
            problem = (error as? Failure)?.key ?? "error.reminders"
        }
        defaults.set(reminders, forKey: "reminders")
    }
}
