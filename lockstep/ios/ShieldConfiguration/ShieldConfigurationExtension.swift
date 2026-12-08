import ManagedSettings
import ManagedSettingsUI
import UIKit

/// "Instagram is checked in" (screen 5 of the design). iOS draws the shield from a fixed template
/// (icon, title, subtitle, two buttons, colours), so the ticket is the icon. Only this extension
/// can see the app's name: the main app and the server get opaque tokens.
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
            backgroundColor: Self.ground,
            icon: Self.ticketIcon(number: SharedState.ticketNumber),
            title: .init(text: "\(appName) is checked in", color: Self.cream),
            subtitle: .init(text: SharedState.handBackLine(), color: Self.muted),
            primaryButtonLabel: .init(text: "OK", color: Self.ink),
            primaryButtonBackgroundColor: Self.cream,
            secondaryButtonLabel: .init(text: "Hand back my ticket", color: Self.cream)
        )
    }

    /// Your torn-off stub, tilted, with your number: the same ticket the app shows.
    private static func ticketIcon(number: String?) -> UIImage {
        UIGraphicsImageRenderer(size: CGSize(width: 88, height: 88)).image { context in
            let cg = context.cgContext
            cg.translateBy(x: 44, y: 44)
            cg.rotate(by: -8 * .pi / 180)
            cg.translateBy(x: -44, y: -44)

            // Body with rounded corners and a half-circle notch top and bottom at the perforation.
            let ticket = UIBezierPath()
            ticket.move(to: CGPoint(x: 8, y: 22))
            ticket.addLine(to: CGPoint(x: 58, y: 22))
            ticket.addArc(withCenter: CGPoint(x: 64, y: 22), radius: 6, startAngle: .pi, endAngle: 0, clockwise: false)
            ticket.addLine(to: CGPoint(x: 78, y: 22))
            ticket.addArc(withCenter: CGPoint(x: 78, y: 24), radius: 2, startAngle: -.pi / 2, endAngle: 0, clockwise: true)
            ticket.addLine(to: CGPoint(x: 80, y: 64))
            ticket.addArc(withCenter: CGPoint(x: 78, y: 64), radius: 2, startAngle: 0, endAngle: .pi / 2, clockwise: true)
            ticket.addLine(to: CGPoint(x: 70, y: 66))
            ticket.addArc(withCenter: CGPoint(x: 64, y: 66), radius: 6, startAngle: 0, endAngle: .pi, clockwise: false)
            ticket.addLine(to: CGPoint(x: 8, y: 66))
            ticket.addArc(withCenter: CGPoint(x: 8, y: 64), radius: 2, startAngle: .pi / 2, endAngle: .pi, clockwise: true)
            ticket.addLine(to: CGPoint(x: 6, y: 24))
            ticket.addArc(withCenter: CGPoint(x: 8, y: 24), radius: 2, startAngle: .pi, endAngle: .pi * 1.5, clockwise: true)
            ticket.close()
            coral.setFill()
            ticket.fill()

            let perforation = UIBezierPath()
            perforation.move(to: CGPoint(x: 64, y: 31))
            perforation.addLine(to: CGPoint(x: 64, y: 57))
            perforation.lineWidth = 2
            perforation.setLineDash([2, 3], count: 2, phase: 0)
            ground.setStroke()
            perforation.stroke()

            let font = UIFont(name: "SofiaSansExtraCondensed-ExtraBold", size: 24) ?? .systemFont(ofSize: 22, weight: .heavy)
            let text = (number ?? "No.") as NSString
            let attributes: [NSAttributedString.Key: Any] = [.font: font, .foregroundColor: ink]
            let size = text.size(withAttributes: attributes)
            text.draw(at: CGPoint(x: 32 - size.width / 2, y: 44 - size.height / 2), withAttributes: attributes)
        }
    }

    // The app's palette (Lockstep/Theme.swift); the extension can't share SwiftUI colours.
    private static let ground = UIColor(red: 0x1B / 255, green: 0x17 / 255, blue: 0x15 / 255, alpha: 1)
    private static let cream = UIColor(red: 0xF4 / 255, green: 0xEA / 255, blue: 0xDB / 255, alpha: 1)
    private static let muted = UIColor(red: 0xBB / 255, green: 0xAA / 255, blue: 0x95 / 255, alpha: 1)
    private static let coral = UIColor(red: 0xEE / 255, green: 0x5A / 255, blue: 0x43 / 255, alpha: 1)
    private static let ink = UIColor(red: 0x1A / 255, green: 0x11 / 255, blue: 0x0E / 255, alpha: 1)
}
