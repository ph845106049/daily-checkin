import Foundation
import UserNotifications

enum ReminderPlan {
    // One-shot dates allow today to be skipped, unlike a repeating calendar trigger.
    static func dates(now: Date, zone: TimeZone, hours: [Int], excluding checkedDay: String?) -> [DateComponents] {
        var calendar = Calendar(identifier: .gregorian)
        calendar.timeZone = zone
        let start = calendar.startOfDay(for: now)
        let unique = Set(hours).filter { (0...23).contains($0) }.sorted()
        var result: [DateComponents] = []
        for offset in 0..<30 {
            guard let day = calendar.date(byAdding: .day, value: offset, to: start) else { continue }
            let date = calendar.dateComponents([.year, .month, .day], from: day)
            let key = String(format: "%04d-%02d-%02d", date.year!, date.month!, date.day!)
            if key == checkedDay { continue }
            for hour in unique {
                var components = date
                components.calendar = calendar
                components.timeZone = zone
                components.hour = hour
                components.minute = 0
                components.second = 0
                guard let instant = calendar.date(from: components), instant > now,
                      calendar.component(.hour, from: instant) == hour else { continue }
                result.append(components)
                if result.count == 60 { return result }
            }
        }
        return result
    }
}

enum Reminders {
    static func cancel() {
        let center = UNUserNotificationCenter.current()
        center.removeAllPendingNotificationRequests()
        center.removeAllDeliveredNotifications()
    }

    static func schedule(for home: Home, language: Language, requestPermission: Bool) async throws {
        let center = UNUserNotificationCenter.current()
        if requestPermission {
            _ = try await center.requestAuthorization(options: [.alert, .sound])
        }
        let settings = await center.notificationSettings()
        let allowed: [UNAuthorizationStatus] = [.authorized, .provisional, .ephemeral]
        guard allowed.contains(settings.authorizationStatus)
        else { throw Failure("error.permission") }

        let dates = ReminderPlan.dates(now: Date(), zone: home.zone, hours: home.hours,
                                       excluding: home.checkedInToday ? home.today : nil)
        guard !dates.isEmpty else { throw Failure("error.reminders") }
        let content = UNMutableNotificationContent()
        content.title = "Alive"
        content.body = language.text("reminder.body")
        content.sound = .default
        cancel()
        for (index, date) in dates.enumerated() {
            let trigger = UNCalendarNotificationTrigger(dateMatching: date, repeats: false)
            let request = UNNotificationRequest(identifier: "alive.reminder.\(index)", content: content, trigger: trigger)
            try await center.add(request)
        }
    }
}
