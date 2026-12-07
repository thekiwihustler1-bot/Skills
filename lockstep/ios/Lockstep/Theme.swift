import SwiftUI

/// The design's palette. Amber is for actions, blue for people and progress, coral for warnings.
enum Palette {
    static let ground = Color(hex: 0x0E1014)
    static let surface = Color(hex: 0x171A21)
    static let border = Color(hex: 0x262A33)
    static let text = Color(hex: 0xF2EFE9)
    static let muted = Color(hex: 0x9AA0AC)
    static let amber = Color(hex: 0xFFB547)
    static let onAmber = Color(hex: 0x1A1206)
    static let blue = Color(hex: 0x8AB4FF)
    static let blueGround = Color(hex: 0x16233A)
    static let coral = Color(hex: 0xFF9566)
    static let coralGround = Color(hex: 0x2E1A10)
}

extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

// The design uses Space Grotesk for headings and Inter for text; add the font files to use them.
extension Font {
    static let lsTitle = Font.system(size: 30, weight: .semibold)
    static let lsHeading = Font.system(size: 20, weight: .semibold)
    static let lsBody = Font.system(size: 16)
    static let lsSmall = Font.system(size: 14)
    static let lsLabel = Font.system(size: 12, weight: .medium)
    static let lsCode = Font.system(size: 44, weight: .semibold, design: .monospaced)
}

struct PrimaryButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(size: 16, weight: .semibold))
            .frame(maxWidth: .infinity, minHeight: 56)
            .foregroundStyle(isEnabled ? Palette.onAmber : Palette.muted)
            .background(isEnabled ? Palette.amber : Palette.border, in: RoundedRectangle(cornerRadius: 14))
            .opacity(configuration.isPressed ? 0.85 : 1)
    }
}

struct SecondaryButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.system(size: 16, weight: .medium))
            .frame(maxWidth: .infinity, minHeight: 56)
            .foregroundStyle(Palette.text)
            .overlay(RoundedRectangle(cornerRadius: 14).stroke(Palette.border))
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}

enum Tone { case neutral, good, warn, action }

struct Chip: View {
    let text: String
    var tone: Tone = .neutral

    private var colors: (fg: Color, bg: Color) {
        switch tone {
        case .neutral: return (Palette.muted, Palette.border)
        case .good: return (Palette.blue, Palette.blueGround)
        case .warn: return (Palette.coral, Palette.coralGround)
        case .action: return (Palette.onAmber, Palette.amber)
        }
    }

    var body: some View {
        let (fg, bg) = colors
        Text(text)
            .font(.system(size: 13, weight: .medium))
            .foregroundStyle(fg)
            .padding(.horizontal, 10)
            .padding(.vertical, 4)
            .background(bg, in: Capsule())
    }
}

struct Panel<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        VStack(alignment: .leading, spacing: 12) { content }
            .frame(maxWidth: .infinity, alignment: .leading)
            .padding(16)
            .background(Palette.surface, in: RoundedRectangle(cornerRadius: 18))
            .overlay(RoundedRectangle(cornerRadius: 18).stroke(Palette.border))
    }
}

struct Banner: View {
    let text: String
    var tone: Tone = .warn
    var action: String?
    var onAction: () -> Void = {}

    var body: some View {
        let fg = tone == .warn ? Palette.coral : Palette.blue
        VStack(alignment: .leading, spacing: 8) {
            Text(text).font(.system(size: 15))
            if let action {
                Button(action, action: onAction).font(.system(size: 15, weight: .semibold))
            }
        }
        .foregroundStyle(fg)
        .frame(maxWidth: .infinity, alignment: .leading)
        .padding(14)
        .background(tone == .warn ? Palette.coralGround : Palette.blueGround, in: RoundedRectangle(cornerRadius: 14))
    }
}

/// A scrolling screen with its main buttons pinned to the bottom.
struct Screen<Content: View, Footer: View>: View {
    @ViewBuilder var content: Content
    @ViewBuilder var footer: Footer

    var body: some View {
        VStack(spacing: 0) {
            ScrollView {
                VStack(alignment: .leading, spacing: 16) { content }
                    .padding(.horizontal, 24)
                    .padding(.vertical, 20)
                    .frame(maxWidth: .infinity, alignment: .leading)
            }
            VStack(spacing: 8) { footer }
                .padding(.horizontal, 24)
                .padding(.vertical, 16)
        }
        .foregroundStyle(Palette.text)
        .background(Palette.ground.ignoresSafeArea())
    }
}

extension Text {
    func label() -> some View { font(.lsLabel).tracking(0.6).foregroundStyle(Palette.muted) }
    func small() -> some View { font(.lsSmall).foregroundStyle(Palette.muted) }
}

/// "Jordan", "Jordan and Sam", "Jordan, Sam and Chris".
func nameList(_ names: [String]) -> String {
    guard let last = names.last else { return "" }
    return names.count == 1 ? last : names.dropLast().joined(separator: ", ") + " and " + last
}

func duration(ms: Double) -> String {
    let minutes = max(0, Int(ms / 60_000))
    let h = minutes / 60, m = minutes % 60
    if h == 0 { return "\(m)m" }
    return m == 0 ? "\(h)h" : "\(h)h \(m)m"
}

func platformName(_ p: Platform) -> String { p == .ios ? "iPhone" : "Android" }
