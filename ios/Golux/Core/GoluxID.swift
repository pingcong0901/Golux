import Foundation
import Security

/// Golux unique ID — identical algorithm on Android (GoluxId.kt). See docs/ID-SPEC.md.
///
///     PREFIX-TTTTTTTRRRC     e.g. DRV-0B7KQ2M9XAF
///
/// - PREFIX: CUS customer · DRV driver · COM company · ADM platform admin · ORD order
/// - T (7): seconds since 2025-01-01T00:00:00Z, Crockford Base32
/// - R (3): secure random, Crockford Base32 (32,768 values per second per prefix)
/// - C (1): check character over PREFIX + body (catches typos when searching)
///
/// The backend's PRIMARY KEY / UNIQUE constraint is the source of truth; the in-memory
/// registry below only prevents collisions within one app session.
enum GoluxID {
    enum Kind: String, CaseIterable {
        case customer = "CUS", driver = "DRV", company = "COM", admin = "ADM", order = "ORD"
    }

    private static let alphabet = Array("0123456789ABCDEFGHJKMNPQRSTVWXYZ")
    private static let epochSeconds: Int64 = 1_735_689_600
    private static var issued = Set<String>()
    private static let lock = NSLock()

    static func generate(_ kind: Kind, now: Date = Date()) -> String {
        lock.lock(); defer { lock.unlock() }
        while true {
            let seconds = max(0, Int64(now.timeIntervalSince1970) - epochSeconds)
            let body = encode(seconds, length: 7) + encode(Int64(secureRandom(below: 32 * 32 * 32)), length: 3)
            let id = "\(kind.rawValue)-\(body)\(checkChar(kind.rawValue + body))"
            if issued.insert(id).inserted { return id }
        }
    }

    /// Fixed, reproducible ID for built-in demo data (same as Android `GoluxId.demo`).
    /// Same format and check character as `generate`; the time part is pinned to
    /// 2026-01-01T00:00:00Z and the random part is replaced by `seq`, so demo accounts and
    /// orders keep the same IDs on every launch and after "Reset demo data".
    static func demo(_ kind: Kind, _ seq: Int) -> String {
        let body = encode(demoSeconds, length: 7) + encode(Int64(seq & 0x7FFF), length: 3)
        return "\(kind.rawValue)-\(body)\(checkChar(kind.rawValue + body))"
    }

    private static let demoSeconds: Int64 = 31_536_000 // 2026-01-01T00:00:00Z - epochSeconds

    static func isValid(_ raw: String) -> Bool {
        let parts = normalize(raw).split(separator: "-", omittingEmptySubsequences: false).map(String.init)
        guard parts.count == 2, Kind(rawValue: parts[0]) != nil else { return false }
        let rest = Array(parts[1])
        guard rest.count == 11, rest.allSatisfy({ alphabet.contains($0) }) else { return false }
        return checkChar(parts[0] + String(rest.dropLast())) == rest.last
    }

    static func kind(of id: String) -> Kind? {
        Kind.allCases.first { normalize(id).hasPrefix($0.rawValue + "-") }
    }

    /// Upper-cases and maps commonly mistyped characters (O→0, I/L→1) after the prefix.
    static func normalize(_ raw: String) -> String {
        let up = raw.trimmingCharacters(in: .whitespaces).uppercased()
        guard let dash = up.firstIndex(of: "-") else { return up }
        let body = up[up.index(after: dash)...].map { c -> Character in
            switch c { case "O": return "0"; case "I", "L": return "1"; default: return c }
        }
        return String(up[...dash]) + String(body)
    }

    private static func encode(_ value: Int64, length: Int) -> String {
        var v = value
        var chars = [Character](repeating: "0", count: length)
        for i in stride(from: length - 1, through: 0, by: -1) {
            chars[i] = alphabet[Int(v % 32)]
            v /= 32
        }
        return String(chars)
    }

    private static func checkChar(_ payload: String) -> Character {
        var sum = 0
        for (i, c) in payload.enumerated() {
            let v = alphabet.firstIndex(of: c) ?? Int(c.unicodeScalars.first!.value % 32)
            sum += v * (i + 1)
        }
        return alphabet[sum % 32]
    }

    private static func secureRandom(below upper: UInt32) -> UInt32 {
        var r: UInt32 = 0
        _ = SecRandomCopyBytes(kSecRandomDefault, MemoryLayout<UInt32>.size, &r)
        return r % upper
    }
}
