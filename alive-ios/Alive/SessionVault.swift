import Foundation
import Security

enum SessionVault {
    private static var key: [String: Any] {
        [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: Bundle.main.bundleIdentifier ?? "app.alive.ios",
            kSecAttrAccount as String: "active-session"
        ]
    }

    static func save(_ token: String, origin: String) throws {
        let data = try JSONEncoder().encode(["token": token, "origin": origin])
        let fields: [String: Any] = [
            kSecValueData as String: data,
            kSecAttrAccessible as String: kSecAttrAccessibleWhenUnlockedThisDeviceOnly
        ]
        var status = SecItemUpdate(key as CFDictionary, fields as CFDictionary)
        if status == errSecItemNotFound {
            let item = key.merging(fields) { _, value in value }
            status = SecItemAdd(item as CFDictionary, nil)
        }
        guard status == errSecSuccess else { throw Failure("error.keychain") }
        UserDefaults.standard.set(true, forKey: "signedIn")
    }

    static func read(origin: String) throws -> String? {
        // Do not restore a leftover Keychain item after logout or a fresh install.
        guard UserDefaults.standard.bool(forKey: "signedIn") else { return nil }
        var query = key
        query[kSecReturnData as String] = true
        query[kSecMatchLimit as String] = kSecMatchLimitOne
        var item: CFTypeRef?
        let status = SecItemCopyMatching(query as CFDictionary, &item)
        if status == errSecItemNotFound { return nil }
        guard status == errSecSuccess, let data = item as? Data,
              let credentials = try? JSONDecoder().decode([String: String].self, from: data)
        else { throw Failure("error.keychain") }
        guard credentials["origin"] == origin else { return nil }
        return credentials["token"]
    }

    static func clear() {
        UserDefaults.standard.removeObject(forKey: "signedIn")
        SecItemDelete(key as CFDictionary)
    }
}
