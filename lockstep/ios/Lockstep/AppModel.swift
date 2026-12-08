import Foundation
import SwiftUI

/// The one place that knows the current session. Every change from the server comes
/// through `accept`, which also brings the shields in line with it.
@MainActor
final class AppModel: ObservableObject {
    @Published private(set) var session: Session?
    @Published var error: String?

    let lock = LockEngine()
    private(set) var auth: Auth?
    private let api: LockstepAPI
    private var liveTask: Task<Void, Never>?
    private var pushToken: String?
    private var reportingLock = false

    /// Server time minus phone time, in milliseconds.
    private(set) var offsetMs: Double = 0

    init() {
        api = LockstepAPI(baseURL: Self.serverURL)
        auth = Keychain.loadAuth()
        if auth != nil, let data = UserDefaults.standard.data(forKey: "session") {
            session = try? JSONDecoder().decode(Session.self, from: data)
        }
    }

    private static var serverURL: URL {
        let configured = Bundle.main.object(forInfoDictionaryKey: "LockstepServerURL") as? String
        return URL(string: configured ?? "") ?? URL(string: "http://localhost:8787")!
    }

    var me: Member? {
        guard let auth else { return nil }
        return session?.member(auth.memberId)
    }

    var savedName: String { UserDefaults.standard.string(forKey: "yourName") ?? "" }

    var nowMs: Double { Date().timeIntervalSince1970 * 1000 + offsetMs }

    /// A server time as a date on this phone's clock.
    func localDate(_ serverMs: Double) -> Date {
        Date(timeIntervalSince1970: (serverMs - offsetMs) / 1000)
    }

    // MARK: - Session state

    private func accept(_ s: Session) {
        if let current = session, current.id == s.id, s.version < current.version { return } // an older snapshot
        if let serverTime = s.serverTime { offsetMs = serverTime - Date().timeIntervalSince1970 * 1000 }
        session = s
        if let data = try? JSONEncoder().encode(s) { UserDefaults.standard.set(data, forKey: "session") }
        if let auth {
            SharedState.sessionName = s.name
            SharedState.others = s.members.filter { $0.id != auth.memberId && $0.status != .out }.map(\.name)
            SharedState.ticketNumber = Tickets.numbers(s)[auth.memberId]
        }
        syncLock()
    }

    /// Puts the shields up or down to match the session, and tells the others if they couldn't go up.
    func syncLock() {
        guard let auth, let me else {
            lock.unlock()
            return
        }
        let shouldLock = LockPolicy.isLocked(session, memberId: auth.memberId, nowMs: Date().timeIntervalSince1970 * 1000, offsetMs: offsetMs)
        guard shouldLock else {
            lock.unlock()
            return
        }
        let on = lock.lock(until: session?.autoReleaseAt.map { localDate($0) })
        if me.lock != (on ? .on : .off) && !reportingLock {
            reportingLock = true
            Task {
                await quietly { try await self.api.action(auth, "lock-state", ["state": on ? "on" : "off"]) }
                reportingLock = false
            }
        }
    }

    /// Call when the app comes to the front: catch up, reconnect and report.
    func becameActive() {
        lock.refreshAuthorization()
        syncLock()
        guard auth != nil else { return }
        Task {
            await refreshQuietly()
            await flushBlockedOpens()
        }
        connectLive()
    }

    private func connectLive() {
        guard liveTask == nil, let auth, session?.status != .ended else { return }
        liveTask = Task {
            while !Task.isCancelled {
                do {
                    for try await message in api.live(auth) { accept(message.session) }
                } catch {
                    // Dropped. Fall through, catch up and reconnect.
                }
                try? await Task.sleep(nanoseconds: 5_000_000_000)
                await refreshQuietly()
                if self.auth != auth || session?.status == .ended { break }
            }
            liveTask = nil
        }
    }

    private func refreshQuietly() async {
        guard let auth else { return }
        await quietly { try await self.api.session(auth) }
    }

    private func flushBlockedOpens() async {
        guard let auth, session?.status == .locked else { return }
        let count = min(SharedState.takeBlockedOpens(), 50)
        for _ in 0..<count { await quietly { try await self.api.action(auth, "blocked-open") } }
    }

    /// For background calls: no error message for being offline, but a session the server has
    /// forgotten is forgotten here too.
    private func quietly(_ call: () async throws -> Session) async {
        do {
            accept(try await call())
        } catch let e as LockstepError where e.status == 401 || e.status == 404 {
            finish()
        } catch {
            // Offline. The lock carries on from the last snapshot.
        }
    }

    // MARK: - Actions

    private func attempt(_ call: () async throws -> Void) async {
        do {
            try await call()
        } catch let e as LockstepError {
            if auth != nil && (e.status == 401 || e.status == 404) {
                finish()
                error = "That session has ended on the server."
            } else {
                error = e.message
            }
        } catch {
            self.error = "Can't reach the Lockstep server. Check your connection and try again."
        }
    }

    private func start(_ joined: JoinedResponse) {
        auth = Auth(sessionId: joined.session.id, memberId: joined.you.id, token: joined.token)
        Keychain.save(auth)
        accept(joined.session)
        connectLive()
    }

    func create(name: String, yourName: String, autoReleaseMinutes: Int, emergencyUnlock: Bool, stake: String?) async {
        UserDefaults.standard.set(yourName, forKey: "yourName")
        let trimmedStake = stake?.trimmingCharacters(in: .whitespaces)
        let request = CreateRequest(
            name: name.trimmingCharacters(in: .whitespaces),
            you: You(name: yourName.trimmingCharacters(in: .whitespaces), pushToken: pushToken),
            game: trimmedStake.flatMap { $0.isEmpty ? nil : GameSettings(stake: $0) },
            autoReleaseMinutes: autoReleaseMinutes,
            emergencyUnlock: emergencyUnlock
        )
        await attempt { start(try await api.create(request)) }
    }

    func join(code: String, yourName: String) async {
        UserDefaults.standard.set(yourName, forKey: "yourName")
        let you = You(name: yourName.trimmingCharacters(in: .whitespaces), pushToken: pushToken)
        await attempt { start(try await api.join(code: code.filter(\.isNumber), you: you)) }
    }

    private func act(_ name: String, _ body: [String: Any] = [:]) async {
        guard let auth else { return }
        await attempt { accept(try await api.action(auth, name, body)) }
    }

    func confirmApps() async { await act("apps", ["appCount": lock.chosenCount]) }
    func lockEveryone() async { await act("lock") }
    func release() async { await act("release") }
    func takeBack() async { await act("take-back") }
    func emergencyUnlock() async { await act("emergency-unlock") }
    func nudge() async { await act("nudge") }
    func notYet(minutes: Int) async { await act("not-yet", ["minutes": minutes]) }

    /// Leave from the lobby. A locked session ends through release or emergency unlock.
    func leave() async {
        guard let auth else { return }
        var left = false
        await attempt {
            accept(try await api.action(auth, "leave"))
            left = true
        }
        if left { finish() }
    }

    func recap() async -> Recap? {
        guard let auth else { return nil }
        var result: Recap?
        await attempt { result = try await api.recap(auth) }
        return result
    }

    func setPushToken(_ token: String) {
        pushToken = token
        guard let auth else { return }
        Task { await quietly { try await self.api.action(auth, "push-token", ["pushToken": token]) } }
    }

    /// Forget the session on this phone, after the recap or after leaving.
    func finish() {
        liveTask?.cancel()
        liveTask = nil
        auth = nil
        Keychain.save(nil)
        session = nil
        UserDefaults.standard.removeObject(forKey: "session")
        SharedState.sessionName = nil
        SharedState.others = []
        SharedState.ticketNumber = nil
        lock.unlock()
    }
}
