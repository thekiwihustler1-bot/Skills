import ManagedSettings
import ManagedSettingsUI
import UIKit

/// "Instagram is locked" (screen 5 of the design). Only this extension can see the app's
/// name: the main app and the server get opaque tokens.
final class ShieldConfigurationExtension: ShieldConfigurationDataSource {
    override func configuration(shielding application: Application) -> ShieldConfiguration {
        shield(for: application.localizedDisplayName)
    }

    override func configuration(shielding application: Application, in category: ActivityCategory) -> ShieldConfiguration {
        shield(for: application.localizedDisplayName)
    }

    override func configuration(shielding webDomain: WebDomain) -> ShieldConfiguration {
        shield(for: webDomain.domain)
    }

    override func configuration(shielding webDomain: WebDomain, in category: ActivityCategory) -> ShieldConfiguration {
        shield(for: webDomain.domain)
    }

    private func shield(for name: String?) -> ShieldConfiguration {
        SharedState.recordBlockedOpen()
        let appName = name ?? "This app"
        return ShieldConfiguration(
            backgroundBlurStyle: .systemUltraThinMaterialDark,
            backgroundColor: UIColor(red: 0x0E / 255, green: 0x10 / 255, blue: 0x14 / 255, alpha: 1),
            icon: UIImage(systemName: "lock.fill"),
            title: .init(text: "\(appName) is locked", color: Self.text),
            subtitle: .init(text: "\(SharedState.whoLine()) It unlocks when everyone's ready to end.", color: Self.muted),
            primaryButtonLabel: .init(text: "Close \(appName)", color: Self.onAmber),
            primaryButtonBackgroundColor: Self.amber,
            secondaryButtonLabel: .init(text: "Ready to end? Open Lockstep", color: Self.text)
        )
    }

    private static let text = UIColor(red: 0xF2 / 255, green: 0xEF / 255, blue: 0xE9 / 255, alpha: 1)
    private static let muted = UIColor(red: 0x9A / 255, green: 0xA0 / 255, blue: 0xAC / 255, alpha: 1)
    private static let amber = UIColor(red: 0xFF / 255, green: 0xB5 / 255, blue: 0x47 / 255, alpha: 1)
    private static let onAmber = UIColor(red: 0x1A / 255, green: 0x12 / 255, blue: 0x06 / 255, alpha: 1)
}
