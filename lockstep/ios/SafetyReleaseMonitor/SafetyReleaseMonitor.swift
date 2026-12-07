import DeviceActivity
import ManagedSettings

/// iOS calls this when the safety release interval ends, whether or not Lockstep is
/// running or online, so a phone never stays locked past the time everyone agreed.
final class SafetyReleaseMonitor: DeviceActivityMonitor {
    override func intervalDidEnd(for activity: DeviceActivityName) {
        super.intervalDidEnd(for: activity)
        guard activity == .safetyRelease else { return }
        Shields.clear()
    }
}
