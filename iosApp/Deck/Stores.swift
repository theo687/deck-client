import Foundation
import Security
import Shared

/// Einstellungen und Merkwerte in UserDefaults; das Präfix hält die beiden Bereiche getrennt.
final class DefaultsStore: KeyValueStore {
    private let prefix: String
    private let defaults = UserDefaults.standard

    init(prefix: String) { self.prefix = prefix }

    private func value(_ key: String) -> Any? { defaults.object(forKey: prefix + key) }

    func getBoolean(key: String, fallback: Bool) -> Bool { value(key) as? Bool ?? fallback }
    func getInt(key: String, fallback: Int32) -> Int32 { (value(key) as? NSNumber)?.int32Value ?? fallback }
    func getLong(key: String, fallback: Int64) -> Int64 { (value(key) as? NSNumber)?.int64Value ?? fallback }
    func getString(key: String) -> String? { value(key) as? String }
    func putBoolean(key: String, value: Bool) { defaults.set(value, forKey: prefix + key) }
    func putInt(key: String, value: Int32) { defaults.set(NSNumber(value: value), forKey: prefix + key) }
    func putLong(key: String, value: Int64) { defaults.set(NSNumber(value: value), forKey: prefix + key) }
    func putString(key: String, value: String) { defaults.set(value, forKey: prefix + key) }

    func clear() {
        for key in defaults.dictionaryRepresentation().keys where key.hasPrefix(prefix) {
            defaults.removeObject(forKey: key)
        }
    }
}

/// App-Passwort im Schlüsselbund. „AfterFirstUnlock“, damit der Hintergrundabgleich es lesen kann.
final class KeychainCredentials: CredentialStorage {
    private let query: [String: Any]

    init(slot: Int) {
        query = [
            kSecClass as String: kSecClassGenericPassword,
            kSecAttrService as String: "de.theo687.deck",
            // Platz 0 ist der bisherige Eintrag.
            kSecAttrAccount as String: slot == 0 ? "nextcloud" : "nextcloud_\(slot)",
        ]
    }

    func load() -> Credentials? {
        var request = query
        request[kSecReturnData as String] = true
        var result: CFTypeRef?
        guard SecItemCopyMatching(request as CFDictionary, &result) == errSecSuccess,
              let data = result as? Data,
              let fields = try? JSONDecoder().decode([String].self, from: data),
              fields.count == 3
        else { return nil }
        return Credentials(server: fields[0], loginName: fields[1], appPassword: fields[2])
    }

    func save(credentials: Credentials) {
        let fields = [credentials.server, credentials.loginName, credentials.appPassword]
        guard let data = try? JSONEncoder().encode(fields) else { return }
        clear()
        var item = query
        item[kSecValueData as String] = data
        item[kSecAttrAccessible as String] = kSecAttrAccessibleAfterFirstUnlockThisDeviceOnly
        let status = SecItemAdd(item as CFDictionary, nil)
        if status != errSecSuccess { NSLog("Schlüsselbund: Speichern fehlgeschlagen (%d)", status) }
    }

    func clear() {
        SecItemDelete(query as CFDictionary)
    }
}
