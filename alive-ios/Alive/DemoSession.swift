#if DEBUG
import Foundation

// In-memory only. No API client, token, notification scheduler or persistence.
final class DemoSession {
    let initialLanguage: Language
    private(set) var home: Home
    private let now: () -> Date
    private let formatter: DateFormatter
    private var nextID: Int64 = 100
    private var numbers: [Int64: String] = [1: "12025550121"]

    init(language: Language, zone: TimeZone = .current, now: @escaping () -> Date = { Date() }) {
        self.initialLanguage = language
        self.now = now
        let clock = DateFormatter()
        clock.locale = Locale(identifier: "en_US_POSIX")
        clock.calendar = Calendar(identifier: .gregorian)
        clock.timeZone = zone
        clock.dateFormat = "yyyy-MM-dd'T'HH:mm:ss"
        formatter = clock
        let today = String(clock.string(from: now()).prefix(10))
        let alex = Guardian(id: 1, guardianName: "Alex", relationType: language.text("demo.friend"),
                            mobileMasked: "+12****0121", status: "BOUND")
        var snapshot = Home(userId: -1, displayName: "Mika", languageCode: language.rawValue,
                            timezone: zone.identifier, today: today, checkedInToday: false,
                            activeEventStatus: nil, guardians: [alex], recentCheckins: [],
                            reminderHours: [10, 20], missedDaysThreshold: 3, guardianLimit: 3)
        for (index, date) in snapshot.lastWeek.enumerated() where index != 3 && index != 6 {
            let time = date + String(format: "T%02d:%02d:00", 8 + index, 14 + index * 5)
            let item = Checkin(id: Int64(index + 1), checkinDate: date, checkinTime: time, messageText: nil)
            snapshot.recentCheckins.insert(item, at: 0)
        }
        home = snapshot
    }

    func refresh() {
        let day = String(formatter.string(from: now()).prefix(10))
        home.today = day
        home.checkedInToday = home.recentCheckins.contains { $0.checkinDate == day }
    }

    func checkin(_ message: String) throws {
        refresh()
        guard !home.checkedInToday else { throw Failure("error.checked") }
        guard message.utf16.count <= 500 else { throw Failure("error.input") }
        let receipt = Receipt(checkinId: nextID, checkinDate: home.today, checkinTime: formatter.string(from: now()),
                              closedActiveEvent: false)
        nextID += 1
        home.apply(receipt, message: message.isEmpty ? nil : message)
    }

    func add(name: String, relation: String, mobile: String) throws {
        guard Input.mobile(mobile), !name.isEmpty, !relation.isEmpty else { throw Failure("error.input") }
        let phone = mobile.replacingOccurrences(of: "+", with: "")
        guard !numbers.values.contains(phone) else { throw Failure("error.contactExists") }
        guard home.guardians.count < home.limit else { throw Failure("error.limit") }
        let mask = String(mobile.prefix(3)) + "****" + String(mobile.suffix(4))
        let guardian = Guardian(id: nextID, guardianName: name, relationType: relation,
                                mobileMasked: mask, status: "PENDING")
        numbers[nextID] = phone
        nextID += 1
        home.guardians.insert(guardian, at: 0)
    }

    func confirm(_ id: Int64) throws {
        guard let index = home.guardians.firstIndex(where: { $0.id == id }) else { throw Failure("error.stale") }
        home.guardians[index].status = "BOUND"
    }

    func delete(_ id: Int64) {
        numbers[id] = nil
        home.guardians.removeAll { $0.id == id }
    }

    func select(_ language: Language) {
        home.languageCode = language.rawValue
        if let index = home.guardians.firstIndex(where: { $0.id == 1 }) {
            home.guardians[index].relationType = language.text("demo.friend")
        }
    }
}
#endif
