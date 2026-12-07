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

    /// "You're in Date night with Jordan and Sam."
    static func whoLine() -> String {
        guard let name = sessionName else { return "You're in a Lockstep session." }
        let others = others
        switch others.count {
        case 0: return "You're in \(name)."
        case 1: return "You're in \(name) with \(others[0])."
        case 2, 3: return "You're in \(name) with \(others.dropLast().joined(separator: ", ")) and \(others.last!)."
        default: return "You're in \(name) with \(others[0]), \(others[1]) and \(others.count - 2) others."
        }
    }
}
