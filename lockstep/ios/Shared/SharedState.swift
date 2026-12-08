import Foundation

/// What the app shares with its extensions through the app group.
/// The extensions run in their own processes and can't reach the network,
/// so the app writes here whatever they need to show.
enum SharedState {
    /// Change this with the identifiers in project.yml.
    static let appGroup = "group.com.example.lockstep"

    private static var defaults: UserDefaults { UserDefaults(suiteName: appGroup) ?? .standard }

    /// The session name, for "You're in Date night with Jordan".
    static var sessionName: String? {
        get { defaults.string(forKey: "sessionName") }
        set { defaults.set(newValue, forKey: "sessionName") }
    }

    /// This phone's ticket number, for the shield's ticket: "041".
    static var ticketNumber: String? {
        get { defaults.string(forKey: "ticketNumber") }
        set { defaults.set(newValue, forKey: "ticketNumber") }
    }

    /// The other people still in the session.
    static var others: [String] {
        get { defaults.stringArray(forKey: "others") ?? [] }
        set { defaults.set(newValue, forKey: "others") }
    }

    /// Times a locked app was opened since the app last reported them. iOS may reuse a shield
    /// without asking for it again, so on iPhone this count is a lower bound.
    static var pendingBlockedOpens: Int {
        get { defaults.integer(forKey: "pendingBlockedOpens") }
        set { defaults.set(newValue, forKey: "pendingBlockedOpens") }
    }

    static func recordBlockedOpen() {
        pendingBlockedOpens += 1
    }

    static func takeBlockedOpens() -> Int {
        let count = pendingBlockedOpens
        pendingBlockedOpens = 0
        return count
    }

    /// "It comes back when you and Jordan both hand back your tickets."
    static func handBackLine() -> String {
        let others = others
        switch others.count {
        case 0: return "It comes back when everyone hands back their ticket."
        case 1: return "It comes back when you and \(others[0]) both hand back your tickets."
        case 2, 3: return "It comes back when you, \(others.dropLast().joined(separator: ", ")) and \(others.last!) all hand back your tickets."
        default: return "It comes back when all \(others.count + 1) of you hand back your tickets."
        }
    }
}
