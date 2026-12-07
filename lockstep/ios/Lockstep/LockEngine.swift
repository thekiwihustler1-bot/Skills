import DeviceActivity
import FamilyControls
import Foundation
import ManagedSettings

/// Screen Time: permission, which apps to lock, and putting the shields up and down.
///
/// iOS only lets an app change shields while it is running, so the lock goes on when
/// Lockstep sees the session lock (the host's phone, or a push that opens the app) and
/// comes off when Lockstep next sees it end, or at the safety release time via
/// SafetyReleaseMonitor.
@MainActor
final class LockEngine: ObservableObject {
    @Published var selection: FamilyActivitySelection {
        didSet { saveSelection() }
    }
    @Published private(set) var authorized: Bool

    private let defaults = UserDefaults.standard
    private var scheduledRelease: Date?

    init() {
        if let data = UserDefaults.standard.data(forKey: "selection"),
           let saved = try? JSONDecoder().decode(FamilyActivitySelection.self, from: data) {
            selection = saved
        } else {
            selection = FamilyActivitySelection()
        }
        authorized = AuthorizationCenter.shared.authorizationStatus == .approved
    }

    /// Apps, categories and websites chosen. Picking the Social category counts as one.
    var chosenCount: Int {
        selection.applicationTokens.count + selection.categoryTokens.count + selection.webDomainTokens.count
    }

    func requestAuthorization() async {
        do {
            try await AuthorizationCenter.shared.requestAuthorization(for: .individual)
        } catch {
            // Declined, or Screen Time is restricted on this phone. `authorized` says which way it went.
        }
        refreshAuthorization()
    }

    func refreshAuthorization() {
        authorized = AuthorizationCenter.shared.authorizationStatus == .approved
    }

    /// Puts the shields up until `releaseAt`. Returns whether they are up.
    @discardableResult
    func lock(until releaseAt: Date?) -> Bool {
        refreshAuthorization()
        guard authorized, chosenCount > 0 else { return false }
        Shields.apply(selection)
        if let releaseAt, releaseAt != scheduledRelease { scheduleSafetyRelease(at: releaseAt) }
        return true
    }

    func unlock() {
        Shields.clear()
        DeviceActivityCenter().stopMonitoring([.safetyRelease])
        scheduledRelease = nil
    }

    private func scheduleSafetyRelease(at releaseAt: Date) {
        let calendar = Calendar.current
        let fields: Set<Calendar.Component> = [.year, .month, .day, .hour, .minute, .second]
        let schedule = DeviceActivitySchedule(
            intervalStart: calendar.dateComponents(fields, from: Date()),
            intervalEnd: calendar.dateComponents(fields, from: releaseAt),
            repeats: false
        )
        let center = DeviceActivityCenter()
        center.stopMonitoring([.safetyRelease])
        do {
            try center.startMonitoring(.safetyRelease, during: schedule)
            scheduledRelease = releaseAt
        } catch {
            // iOS refuses intervals under 15 minutes. The app's own check still unlocks
            // the next time Lockstep opens.
        }
    }

    private func saveSelection() {
        if let data = try? JSONEncoder().encode(selection) { defaults.set(data, forKey: "selection") }
    }
}
