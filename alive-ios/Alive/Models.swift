import Foundation

enum Language: String, CaseIterable, Identifiable {
    case chinese = "zh-CN"
    case japanese = "ja-JP"
    case english = "en-US"

    var id: String { rawValue }
    var locale: Locale { Locale(identifier: rawValue) }

    var label: String {
        switch self {
        case .chinese: return "简体中文"
        case .japanese: return "日本語"
        case .english: return "English"
        }
    }

    var resource: String {
        switch self {
        case .chinese: return "zh-Hans"
        case .japanese: return "ja"
        case .english: return "en"
        }
    }

    static func preferred(_ identifiers: [String] = Locale.preferredLanguages) -> Language {
        for identifier in identifiers {
            switch identifier.lowercased().prefix(2) {
            case "zh": return .chinese
            case "ja": return .japanese
            case "en": return .english
            default: continue
            }
        }
        return .english
    }

    // Resolve the selected account language even when the system UI uses another language.
    func text(_ key: String, _ values: CVarArg...) -> String {
        let bundle = Bundle.main.path(forResource: resource, ofType: "lproj")
            .flatMap { Bundle(path: $0) } ?? .main
        let value = bundle.localizedString(forKey: key, value: nil, table: nil)
        return values.isEmpty ? value : String(format: value, locale: locale, arguments: values)
    }
}

struct Identity: Decodable {
    let userId: Int64
    let accessToken: String
    let languageCode: String
}

struct Settings: Decodable {
    let languageCode: String
}

struct Checkin: Decodable, Identifiable {
    let id: Int64
    let checkinDate: String
    let checkinTime: String
    let messageText: String?

    // LocalDateTime is wall time in the account zone, not a UTC instant.
    var time: String { String(checkinTime.dropFirst(11).prefix(5)) }
}

struct Receipt: Decodable {
    let checkinId: Int64
    let checkinDate: String
    let checkinTime: String
    let closedActiveEvent: Bool
}

struct Guardian: Decodable, Identifiable {
    let id: Int64
    let guardianName: String
    var relationType: String
    let mobileMasked: String
    var status: String
    var bound: Bool { status == "BOUND" }
}

struct Home: Decodable {
    let userId: Int64
    let displayName: String
    var languageCode: String
    let timezone: String
    var today: String
    var checkedInToday: Bool
    var activeEventStatus: String?
    var guardians: [Guardian]
    var recentCheckins: [Checkin]
    let reminderHours: [Int]?
    let missedDaysThreshold: Int?
    let guardianLimit: Int?

    var hours: [Int] { Set(reminderHours ?? [10, 20]).filter { (0..<24).contains($0) }.sorted() }
    var limit: Int { guardianLimit ?? 3 }
    var threshold: Int { missedDaysThreshold ?? 3 }
    var guardianCount: Int { guardians.filter(\.bound).count }
    var zone: TimeZone { TimeZone(identifier: timezone) ?? .current }
    var hourLabels: String { hours.map { String(format: "%02d:00", $0) }.joined(separator: "  ·  ") }

    mutating func apply(_ receipt: Receipt, message: String?) {
        today = receipt.checkinDate
        checkedInToday = true
        if receipt.closedActiveEvent { activeEventStatus = nil }
        recentCheckins.removeAll { $0.checkinDate == receipt.checkinDate }
        recentCheckins.insert(Checkin(id: receipt.checkinId, checkinDate: today,
                                      checkinTime: receipt.checkinTime, messageText: message), at: 0)
        recentCheckins = Array(recentCheckins.prefix(30))
    }

    var lastWeek: [String] {
        guard let date = Day.parse(today) else { return [] }
        return (-6...0).compactMap { delta in
            Day.calendar.date(byAdding: .day, value: delta, to: date).map(Day.key)
        }
    }
}

enum Day {
    // Date-only strings use a fixed calendar, without shifting them to the phone's time zone.
    static let calendar: Calendar = {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = TimeZone(secondsFromGMT: 0)!
        return calendar
    }()

    static func parse(_ value: String) -> Date? {
        let parts = value.split(separator: "-").compactMap { Int($0) }
        guard parts.count == 3 else { return nil }
        return calendar.date(from: DateComponents(year: parts[0], month: parts[1], day: parts[2]))
    }

    static func key(_ date: Date) -> String {
        let components = calendar.dateComponents([.year, .month, .day], from: date)
        return String(format: "%04d-%02d-%02d", components.year!, components.month!, components.day!)
    }

    static func label(_ value: String, language: Language, template: String = "MMMEd") -> String {
        guard let date = parse(value) else { return value }
        let formatter = DateFormatter()
        formatter.locale = language.locale
        formatter.calendar = calendar
        formatter.timeZone = calendar.timeZone
        formatter.setLocalizedDateFormatFromTemplate(template)
        return formatter.string(from: date)
    }
}

enum Input {
    static func mobile(_ value: String) -> Bool {
        value.range(of: #"^\+?[0-9]{8,15}$"#, options: .regularExpression) != nil
    }

    static func password(_ value: String) -> Bool {
        !value.trimmed.isEmpty && (6...32).contains(value.utf16.count) && value.utf8.count <= 72
    }
}

extension String {
    var trimmed: String { trimmingCharacters(in: .whitespacesAndNewlines) }
}
