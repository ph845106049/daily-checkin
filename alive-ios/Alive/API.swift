import Foundation

struct Failure: Error {
    let key: String
    init(_ key: String) { self.key = key }

    static func response(code: String?, status: Int) -> Failure {
        switch code {
        case "AUTH_002": return Failure("error.credentials")
        case "USER_002": return Failure("error.duplicate")
        case "USER_001", "AUTH_401": return Failure("error.expired")
        case "CHECKIN_001": return Failure("error.checked")
        case "GUARDIAN_001": return Failure("error.limit")
        case "GUARDIAN_002", "GUARDIAN_005": return Failure("error.stale")
        case "GUARDIAN_003": return Failure("error.contactExists")
        case "GUARDIAN_004": return Failure("error.self")
        case "I18N_001", "I18N_002": return Failure("error.locale")
        case "COMMON_001": return Failure("error.input")
        default: return Failure(status == 401 ? "error.expired" : "error.server")
        }
    }
}

private struct Envelope<Value: Decodable>: Decodable {
    let code: String
    let data: Value?
}

private struct Empty: Decodable {}

private final class NoRedirects: NSObject, URLSessionTaskDelegate {
    func urlSession(_ session: URLSession, task: URLSessionTask,
                    willPerformHTTPRedirection response: HTTPURLResponse, newRequest request: URLRequest,
                    completionHandler: @escaping (URLRequest?) -> Void) {
        completionHandler(nil)
    }
}

struct API {
    static var defaultOrigin: String {
        let configured = Bundle.main.object(forInfoDictionaryKey: "AliveAPIOrigin") as? String ?? ""
        if !configured.trimmed.isEmpty { return configured.trimmed }
        #if DEBUG && targetEnvironment(simulator)
        return "http://localhost:8080"
        #else
        return ""
        #endif
    }

    static func validatedOrigin(_ input: String) -> URL? {
        guard let parts = URLComponents(string: input.trimmed), let host = parts.host, !host.isEmpty,
              parts.user == nil, parts.password == nil, parts.fragment == nil, parts.query == nil,
              parts.path.isEmpty || parts.path == "/",
              (1...65535).contains(parts.port ?? 443) else { return nil }
        let scheme = parts.scheme?.lowercased()
        #if DEBUG && targetEnvironment(simulator)
        if scheme == "http", ["localhost", "127.0.0.1"].contains(host.lowercased()) { return parts.url }
        #endif
        return scheme == "https" ? parts.url : nil
    }

    private static let session: URLSession = {
        let config = URLSessionConfiguration.ephemeral
        config.timeoutIntervalForRequest = 15
        config.timeoutIntervalForResource = 30
        config.httpShouldSetCookies = false
        config.urlCache = nil
        config.urlCredentialStorage = nil
        return URLSession(configuration: config, delegate: NoRedirects(), delegateQueue: nil)
    }()

    let origin: String
    let token: String?

    func request(_ path: String, method: String = "GET", body: [String: String]? = nil) throws -> URLRequest {
        guard let base = Self.validatedOrigin(origin) else { throw Failure("error.origin") }
        let url = base.appendingPathComponent("api/v1/app").appendingPathComponent(path)
        var request = URLRequest(url: url, cachePolicy: .reloadIgnoringLocalCacheData)
        request.httpMethod = method
        request.setValue("application/json", forHTTPHeaderField: "Accept")
        if let token { request.setValue("Bearer \(token)", forHTTPHeaderField: "Authorization") }
        if let body {
            request.setValue("application/json", forHTTPHeaderField: "Content-Type")
            request.httpBody = try JSONEncoder().encode(body)
        }
        return request
    }

    private func send<T: Decodable>(_ type: T.Type, _ path: String, _ method: String = "GET",
                                   _ body: [String: String]? = nil) async throws -> T? {
        let request = try request(path, method: method, body: body)
        let (data, response) = try await Self.session.data(for: request)
        let status = (response as? HTTPURLResponse)?.statusCode ?? 0
        let result = try? JSONDecoder().decode(Envelope<T>.self, from: data)
        guard (200...299).contains(status), let result, result.code == "0" else {
            throw Failure.response(code: result?.code, status: status)
        }
        return result.data
    }

    private func value<T: Decodable>(_ type: T.Type, _ path: String, _ method: String = "GET",
                                    _ body: [String: String]? = nil) async throws -> T {
        guard let response = try await send(type, path, method, body) else { throw Failure("error.server") }
        return response
    }

    func authenticate(mobile: String, password: String, name: String?, language: Language) async throws -> Identity {
        var body = ["mobile": mobile, "password": password]
        if let name {
            body["displayName"] = name
            body["languageCode"] = language.rawValue
            body["timezone"] = TimeZone.current.identifier
        }
        return try await value(Identity.self, name == nil ? "auth/login/password" : "auth/register", "POST", body)
    }

    func home() async throws -> Home { try await value(Home.self, "home") }

    func checkin(_ message: String) async throws -> Receipt {
        try await value(Receipt.self, "checkins", "POST", message.isEmpty ? [:] : ["messageText": message])
    }

    func createGuardian(name: String, relation: String, mobile: String) async throws -> Guardian {
        try await value(Guardian.self, "guardians", "POST",
                        ["guardianName": name, "relationType": relation, "mobile": mobile])
    }

    func confirm(_ id: Int64) async throws -> Guardian {
        try await value(Guardian.self, "guardians/\(id)/confirm", "POST")
    }

    func delete(_ id: Int64) async throws {
        // ApiResponse<Void> omits the data property on success.
        _ = try await send(Empty.self, "guardians/\(id)", "DELETE")
    }

    func setLanguage(_ language: Language) async throws -> Settings {
        try await value(Settings.self, "settings/language", "PUT", ["languageCode": language.rawValue])
    }
}
