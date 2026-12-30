import XCTest
@testable import Alive

final class AliveTests: XCTestCase {
    #if DEBUG
    func testOfflineDemoStartsFreshAndHandlesLocalMidnight() throws {
        let zone = try XCTUnwrap(TimeZone(identifier: "Asia/Tokyo"))
        var instant = try XCTUnwrap(ISO8601DateFormatter().date(from: "2026-12-31T14:59:00Z"))
        let demo = DemoSession(language: .japanese, zone: zone, now: { instant })
        XCTAssertEqual(demo.home.displayName, "Mika")
        XCTAssertEqual(demo.home.recentCheckins.count, 5)
        XCTAssertEqual(demo.home.guardianCount, 1)
        XCTAssertEqual(demo.home.guardians.first?.guardianName, "Alex")
        XCTAssertFalse(demo.home.checkedInToday)
        try demo.checkin("Hello")
        XCTAssertThrowsError(try demo.checkin("Duplicate"))
        XCTAssertEqual(demo.home.recentCheckins.count, 6)
        XCTAssertEqual(demo.home.recentCheckins.first?.messageText, "Hello")
        instant = instant.addingTimeInterval(120)
        demo.refresh()
        XCTAssertEqual(demo.home.today, "2027-01-01")
        XCTAssertFalse(demo.home.checkedInToday)
        let fresh = DemoSession(language: .japanese, zone: zone, now: { instant })
        XCTAssertEqual(fresh.home.recentCheckins.count, 5)
        XCTAssertTrue(fresh.home.recentCheckins.allSatisfy { $0.messageText == nil })
    }

    func testOfflineGuardianLifecycleAndLanguage() throws {
        let demo = DemoSession(language: .chinese)
        try demo.add(name: "Sam", relation: "Friend", mobile: "12025550123")
        XCTAssertThrowsError(try demo.add(name: "Sam", relation: "Friend", mobile: "+12025550123"))
        let sam = try XCTUnwrap(demo.home.guardians.first)
        XCTAssertEqual(sam.mobileMasked, "120****0123")
        XCTAssertFalse(sam.bound)
        try demo.confirm(sam.id)
        XCTAssertEqual(demo.home.guardianCount, 2)
        demo.delete(sam.id)
        XCTAssertEqual(demo.home.guardianCount, 1)
        XCTAssertThrowsError(try demo.confirm(sam.id))
        demo.select(.english)
        XCTAssertEqual(demo.home.languageCode, "en-US")
        XCTAssertEqual(demo.home.guardians.first?.relationType, "Friend")
        XCTAssertEqual(demo.initialLanguage, .chinese)
    }
    #endif

    private let fixture = """
        {
          "userId": 418, "displayName": "晓", "languageCode": "ja-JP",
          "timezone": "Asia/Tokyo", "today": "2024-03-02", "checkedInToday": false,
          "guardians": [
            {"id": 1, "guardianName": "S", "mobileMasked": "139****5555", "relationType": "家人", "status": "BOUND"},
            {"id": 2, "guardianName": "K", "mobileMasked": "139****7777", "relationType": "友人", "status": "PENDING"}
          ],
          "recentCheckins": [
            {"id": 7, "checkinDate": "2024-02-29", "checkinTime": "2024-02-29T20:15:01.190241"}
          ]
        }
        """

    func testOlderHomeDefaultsAndLeapDay() throws {
        let home = try JSONDecoder().decode(Home.self, from: Data(fixture.utf8))
        XCTAssertEqual(home.hours, [10, 20])
        XCTAssertEqual(home.limit, 3)
        XCTAssertEqual(home.threshold, 3)
        XCTAssertEqual(home.guardianCount, 1)
        XCTAssertEqual(home.recentCheckins.first?.time, "20:15")
        XCTAssertNil(home.recentCheckins.first?.messageText)
        XCTAssertEqual(home.lastWeek, ["2024-02-25", "2024-02-26", "2024-02-27", "2024-02-28",
                                       "2024-02-29", "2024-03-01", "2024-03-02"])
    }

    func testServerSettingsAndCheckinReceipt() throws {
        let response = fixture.replacingOccurrences(of: "\"userId\": 418,",
            with: #""userId": 418, "reminderHours":[19,8,19,32], "guardianLimit":4, "missedDaysThreshold":5,"#)
        var home = try JSONDecoder().decode(Home.self, from: Data(response.utf8))
        XCTAssertEqual(home.hours, [8, 19])
        XCTAssertEqual(home.limit, 4)
        XCTAssertEqual(home.threshold, 5)
        home.activeEventStatus = "UNREACHABLE"
        let receipt = Receipt(checkinId: 8, checkinDate: "2024-03-03", checkinTime: "2024-03-03T00:01:02",
                              closedActiveEvent: true)
        home.apply(receipt, message: "元気です")
        home.apply(receipt, message: "元気です")
        XCTAssertEqual(home.today, "2024-03-03")
        XCTAssertTrue(home.checkedInToday)
        XCTAssertNil(home.activeEventStatus)
        XCTAssertEqual(home.recentCheckins.count, 2)
        XCTAssertEqual(home.recentCheckins.first?.messageText, "元気です")
    }

    func testLanguageSelectionAndResources() {
        XCTAssertEqual(Language.preferred(["zh-Hans-CN"]), .chinese)
        XCTAssertEqual(Language.preferred(["ja-JP", "zh"]), .japanese)
        XCTAssertEqual(Language.preferred(["fr-FR", "en-GB"]), .english)
        XCTAssertEqual(Language.preferred([]), .english)
        XCTAssertEqual(Language.chinese.text("today"), "今天")
        XCTAssertEqual(Language.japanese.text("today"), "今日")
        XCTAssertEqual(Language.english.text("today"), "Today")
    }

    func testMobileAndPasswordConstraints() {
        XCTAssertTrue(Input.mobile("+819012345678"))
        XCTAssertTrue(Input.mobile("12345678"))
        XCTAssertFalse(Input.mobile("0123456"))
        XCTAssertFalse(Input.mobile("1234567890123456"))
        XCTAssertFalse(Input.mobile("+12 345 678"))
        XCTAssertTrue(Input.password("Galaxy-12"))
        XCTAssertFalse(Input.password("abc"))
        XCTAssertFalse(Input.password(String(repeating: "月", count: 25)))
    }

    func testRequestUsesOnlyTrustedOriginAndBearerHeader() throws {
        XCTAssertNil(API.validatedOrigin("http://service.example"))
        XCTAssertNil(API.validatedOrigin("https://user:secret@service.example"))
        XCTAssertNil(API.validatedOrigin("https://service.example?token=secret"))
        XCTAssertNil(API.validatedOrigin("https://service.example/api"))
        let api = API(origin: "https://service.example/", token: "test-token")
        let request = try api.request("settings/language", method: "PUT", body: ["languageCode": "ja-JP"])
        XCTAssertEqual(request.url?.absoluteString, "https://service.example/api/v1/app/settings/language")
        XCTAssertEqual(request.httpMethod, "PUT")
        XCTAssertEqual(request.value(forHTTPHeaderField: "Authorization"), "Bearer test-token")
        let body = try JSONDecoder().decode([String: String].self, from: XCTUnwrap(request.httpBody))
        XCTAssertEqual(body["languageCode"], "ja-JP")
        let guest = API(origin: api.origin, token: nil)
        XCTAssertNil(try guest.request("auth/register", method: "POST").value(forHTTPHeaderField: "Authorization"))
    }

    func testErrorResponses() {
        XCTAssertEqual(Failure.response(code: "AUTH_002", status: 401).key, "error.credentials")
        XCTAssertEqual(Failure.response(code: nil, status: 401).key, "error.expired")
        XCTAssertEqual(Failure.response(code: "CHECKIN_001", status: 409).key, "error.checked")
        XCTAssertEqual(Failure.response(code: "GUARDIAN_004", status: 400).key, "error.self")
    }

    func testReminderPlanUsesAccountDayAndSkipsTodayAfterCheckin() throws {
        let zone = try XCTUnwrap(TimeZone(identifier: "Asia/Tokyo"))
        let now = try XCTUnwrap(ISO8601DateFormatter().date(from: "2026-12-31T09:30:00Z"))
        let pending = ReminderPlan.dates(now: now, zone: zone, hours: [20, 10, 20], excluding: nil)
        XCTAssertEqual(pending.first?.day, 31)
        XCTAssertEqual(pending.first?.hour, 20)
        let checked = ReminderPlan.dates(now: now, zone: zone, hours: [20, 10], excluding: "2026-12-31")
        XCTAssertEqual(checked.first?.year, 2027)
        XCTAssertEqual(checked.first?.day, 1)
        XCTAssertEqual(checked.first?.hour, 10)
        XCTAssertEqual(checked.first?.timeZone, zone)
        XCTAssertEqual(checked.count, 58)
        XCTAssertEqual(ReminderPlan.dates(now: now, zone: zone, hours: Array(0...23), excluding: nil).count, 60)
    }

    func testReminderPlanDoesNotMoveNonexistentDSTHours() throws {
        let zone = try XCTUnwrap(TimeZone(identifier: "America/New_York"))
        let now = try XCTUnwrap(ISO8601DateFormatter().date(from: "2025-03-09T05:00:00Z"))
        let dates = ReminderPlan.dates(now: now, zone: zone, hours: [2, 3], excluding: nil)
        XCTAssertEqual(dates.first?.hour, 3)
        XCTAssertEqual(dates.first?.day, 9)
        XCTAssertFalse(dates.contains { $0.month == 3 && $0.day == 9 && $0.hour == 2 })
    }
}
