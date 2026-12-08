import Foundation

// These mirror the server's JSON (server/src/session.ts). Times are milliseconds since 1970, in server time.

enum Platform: String, Codable { case ios, android }
enum SessionStatus: String, Codable { case lobby, locked, ended }
enum MemberStatus: String, Codable { case joined, ready, locked, released, out }
enum LockState: String, Codable { case pending, on, off }

struct Member: Codable, Identifiable, Equatable {
    let id: String
    let name: String
    let platform: Platform
    let isHost: Bool
    let status: MemberStatus
    var appCount: Int?
    var lock: LockState?
    var releasedAt: Double?
    var outAt: Double?
    var blockedOpens: Int
    var joinedAt: Double
}

struct StackGame: Codable, Equatable {
    /// What the loser does, written to follow a name: "pays the bill".
    let stake: String
    var brokenBy: String?
    var brokenAt: Double?
    var brokenHow: String?
}

struct Session: Codable, Equatable {
    let id: String
    let code: String
    let name: String
    var mode: String
    var autoReleaseMinutes: Int?
    var emergencyUnlock: Bool
    var game: StackGame?
    let status: SessionStatus
    let members: [Member]
    let createdAt: Double
    var lockedAt: Double?
    var endedAt: Double?
    var endReason: String?
    let version: Int
    /// When the safety release ends the session.
    var autoReleaseAt: Double?
    /// The server's clock when it sent this, to correct for a phone clock that is off.
    var serverTime: Double?

    func member(_ id: String) -> Member? { members.first { $0.id == id } }
}

struct SessionEvent: Codable {
    let type: String
    var memberId: String?
    var reason: String?
    var targetIds: [String]?
    var minutes: Int?
}

struct SessionResponse: Codable {
    let session: Session
    var events: [SessionEvent]?
}

struct JoinedResponse: Codable {
    let session: Session
    let you: Member
    let token: String
}

struct LiveMessage: Codable {
    let type: String
    let session: Session
}

struct Recap: Codable {
    struct TopTrier: Codable { let id: String; let name: String; let count: Int }
    struct StackResult: Codable { let stake: String; let loserId: String; let loserName: String; let at: Double; let how: String }

    let name: String
    let durationMs: Double
    let people: Int
    let lastedToEnd: Int
    let blockedOpens: Int
    var endReason: String?
    var mostTries: TopTrier?
    let zeroTries: [String]
    var stack: StackResult?
}

struct RecapResponse: Codable { let recap: Recap }

struct ErrorResponse: Codable {
    struct Body: Codable { let code: String; let message: String }
    let error: Body
}

struct You: Codable {
    let name: String
    var platform: Platform = .ios
    var pushToken: String?
}

struct GameSettings: Codable { let stake: String }

struct CreateRequest: Codable {
    let name: String
    let you: You
    var game: GameSettings?
    var mode = "social"
    var autoReleaseMinutes = 360
    var emergencyUnlock = true
}

struct JoinRequest: Codable {
    let code: String
    let you: You
}

/// Who this phone is in a session. The token acts for this member, so it lives in the Keychain.
struct Auth: Codable, Equatable {
    let sessionId: String
    let memberId: String
    let token: String
}

enum LockPolicy {
    /// Whether this phone should be locked. Checks the safety release here too, so a phone
    /// that lost its connection still unlocks on time. `offsetMs` is server time minus phone time.
    static func isLocked(_ session: Session?, memberId: String, nowMs: Double, offsetMs: Double) -> Bool {
        guard let session, session.status == .locked, let me = session.member(memberId) else { return false }
        guard me.status == .locked || me.status == .released else { return false }
        guard let deadline = session.autoReleaseAt else { return true }
        return nowMs + offsetMs < deadline
    }
}

/// Coat-check numbers: the last three digits of the session code, counting up in the order
/// people joined. Every phone works them out the same way, so they match across iPhone and Android.
enum Tickets {
    static func number(code: String, joinIndex: Int) -> String {
        let base = Int(code.suffix(3)) ?? 0
        return String(format: "%03d", (base + joinIndex) % 1000)
    }

    static func numbers(_ session: Session) -> [String: String] {
        let order = session.members.enumerated().sorted { a, b in
            a.element.joinedAt != b.element.joinedAt ? a.element.joinedAt < b.element.joinedAt : a.offset < b.offset
        }
        var result: [String: String] = [:]
        for (i, entry) in order.enumerated() {
            result[entry.element.id] = number(code: session.code, joinIndex: i)
        }
        return result
    }
}
