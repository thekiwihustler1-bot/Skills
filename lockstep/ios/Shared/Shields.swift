import DeviceActivity
import FamilyControls
import ManagedSettings

/// The shields Lockstep puts up, in a store of its own so clearing them never touches
/// Screen Time limits the person set elsewhere.
enum Shields {
    static let store = ManagedSettingsStore(named: ManagedSettingsStore.Name("lockstep"))

    static func apply(_ selection: FamilyActivitySelection) {
        let apps = selection.applicationTokens
        let categories = selection.categoryTokens
        let domains = selection.webDomainTokens
        store.shield.applications = apps.isEmpty ? nil : apps
        store.shield.applicationCategories = categories.isEmpty ? nil : .specific(categories, except: [])
        store.shield.webDomains = domains.isEmpty ? nil : domains
        store.shield.webDomainCategories = categories.isEmpty ? nil : .specific(categories, except: [])
    }

    static func clear() {
        store.clearAllSettings()
    }
}

extension DeviceActivityName {
    /// Runs from lock time to the safety release time; when it ends, the shields come down.
    static let safetyRelease = Self("lockstep.safety-release")
}
