import ManagedSettings
import UserNotifications

/// The buttons on the shield. "Close" leaves the blocked app. A shield can't open another
/// app, so "Open Lockstep" posts a notification that does it when tapped.
final class ShieldActionExtension: ShieldActionDelegate {
    override func handle(action: ShieldAction, for application: ApplicationToken, completionHandler: @escaping (ShieldActionResponse) -> Void) {
        respond(to: action, completionHandler)
    }

    override func handle(action: ShieldAction, for webDomain: WebDomainToken, completionHandler: @escaping (ShieldActionResponse) -> Void) {
        respond(to: action, completionHandler)
    }

    override func handle(action: ShieldAction, for category: ActivityCategoryToken, completionHandler: @escaping (ShieldActionResponse) -> Void) {
        respond(to: action, completionHandler)
    }

    private func respond(to action: ShieldAction, _ completionHandler: @escaping (ShieldActionResponse) -> Void) {
        switch action {
        case .primaryButtonPressed:
            completionHandler(.close)
        case .secondaryButtonPressed:
            let content = UNMutableNotificationContent()
            content.title = "Lockstep"
            content.body = "Tap to open your session."
            let request = UNNotificationRequest(identifier: "open-lockstep", content: content, trigger: nil)
            UNUserNotificationCenter.current().add(request) { _ in completionHandler(.close) }
        @unknown default:
            completionHandler(.close)
        }
    }
}
