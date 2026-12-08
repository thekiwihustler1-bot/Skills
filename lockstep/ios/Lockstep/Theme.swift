import SwiftUI
import UIKit

/// The coat-check palette. Coral is ticket stock and the tint; cream is text and the main button;
/// brass only marks something that needs attention. See DESIGN.md.
enum Palette {
    static let ground = Color(hex: 0x1B1715)
    static let surface = Color(hex: 0x26201D)
    static let surface2 = Color(hex: 0x312925)
    static let hairline = Color(hex: 0x3A302B)
    static let outline = Color(hex: 0x6B5B50)
    static let cream = Color(hex: 0xF4EADB)
    static let muted = Color(hex: 0xBBAA95)
    static let ticket = Color(hex: 0xEE5A43)
    static let ink = Color(hex: 0x1A110E)
    static let ink2 = Color(hex: 0x341A14)
    static let brass = Color(hex: 0xD6A548)
    static let tint = cream.opacity(0.10)
    static let ticketTint = ticket.opacity(0.18)
}

extension Color {
    init(hex: UInt32) {
        self.init(red: Double((hex >> 16) & 0xFF) / 255, green: Double((hex >> 8) & 0xFF) / 255, blue: Double(hex & 0xFF) / 255)
    }
}

extension Font {
    /// Sofia Sans Extra Condensed, for ticket numbers and screen titles only; everything else is
    /// the system font. Scales with Dynamic Type alongside `style`.
    static func ticket(_ size: CGFloat, bold: Bool = false, relativeTo style: Font.TextStyle = .largeTitle) -> Font {
        .custom(bold ? "SofiaSansExtraCondensed-Bold" : "SofiaSansExtraCondensed-ExtraBold", size: size, relativeTo: style)
    }

    static let lsDisplay = Font.ticket(40)
    static let lsCode = Font.ticket(40).monospacedDigit()
}

/// Navigation bars on the ground colour with cream titles. Call once at launch.
func applyNavigationBarAppearance() {
    let bar = UINavigationBarAppearance()
    bar.configureWithOpaqueBackground()
    bar.backgroundColor = UIColor(Palette.ground)
    bar.shadowColor = .clear
    bar.titleTextAttributes = [.foregroundColor: UIColor(Palette.cream)]
    UINavigationBar.appearance().standardAppearance = bar
    UINavigationBar.appearance().scrollEdgeAppearance = bar
    UINavigationBar.appearance().compactAppearance = bar
}

// MARK: - Buttons

struct PrimaryButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.body.weight(.semibold))
            .multilineTextAlignment(.center)
            .padding(.horizontal, 16)
            .frame(maxWidth: .infinity, minHeight: 52)
            .foregroundStyle(isEnabled ? Palette.ink : Palette.cream.opacity(0.45))
            .background(isEnabled ? Palette.cream : Palette.cream.opacity(0.12), in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .opacity(configuration.isPressed ? 0.8 : 1)
    }
}

struct SecondaryButtonStyle: ButtonStyle {
    @Environment(\.isEnabled) private var isEnabled

    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.body.weight(.semibold))
            .multilineTextAlignment(.center)
            .padding(.horizontal, 16)
            .frame(maxWidth: .infinity, minHeight: 52)
            .foregroundStyle(Palette.cream.opacity(isEnabled ? 1 : 0.45))
            .background(Palette.surface2, in: RoundedRectangle(cornerRadius: 14, style: .continuous))
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}

/// A small coral-tinted action inside a row, like "Turn on". The hit area stays 44 points tall.
struct TonalButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(Palette.ticket)
            .padding(.horizontal, 14)
            .frame(minHeight: 34)
            .background(Palette.ticketTint, in: Capsule())
            .frame(minHeight: 44)
            .contentShape(Rectangle())
            .opacity(configuration.isPressed ? 0.7 : 1)
    }
}

/// A quiet action, such as the emergency unlock, that should not compete with the main one.
struct QuietButton: View {
    let title: String
    var color: Color = Palette.ticket
    let action: () -> Void

    init(_ title: String, color: Color = Palette.ticket, action: @escaping () -> Void) {
        self.title = title
        self.color = color
        self.action = action
    }

    var body: some View {
        Button(action: action) {
            Text(title)
                .font(.subheadline.weight(.semibold))
                .foregroundStyle(color)
                .frame(maxWidth: .infinity, minHeight: 44)
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }
}

/// A tappable row inside a `RowGroup`: highlights while pressed, like a table cell.
struct RowButtonStyle: ButtonStyle {
    func makeBody(configuration: Configuration) -> some View {
        configuration.label
            .contentShape(Rectangle())
            .background(configuration.isPressed ? Palette.surface2 : .clear)
    }
}

// MARK: - Layout

/// A scrolling screen with its main buttons pinned to the bottom, within thumb reach.
struct Screen<Content: View, Footer: View>: View {
    @ViewBuilder var content: Content
    @ViewBuilder var footer: Footer

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 20) { content }
                .padding(.horizontal, 20)
                .padding(.top, 16)
                .padding(.bottom, 24)
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .scrollDismissesKeyboard(.interactively)
        .safeAreaInset(edge: .bottom, spacing: 0) {
            VStack(spacing: 10) { footer }
                .padding(.horizontal, 20)
                .padding(.vertical, 12)
                .background(Palette.ground)
        }
        .foregroundStyle(Palette.cream)
        .background(Palette.ground.ignoresSafeArea())
    }
}

struct ScreenTitle: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text)
            .font(.lsDisplay)
            .foregroundStyle(Palette.cream)
            .fixedSize(horizontal: false, vertical: true)
            .accessibilityAddTraits(.isHeader)
    }
}

struct Headline: View {
    let title: String
    var detail: String?

    init(_ title: String, _ detail: String? = nil) {
        self.title = title
        self.detail = detail
    }

    var body: some View {
        VStack(alignment: .leading, spacing: 6) {
            Text(title)
                .font(.title2.weight(.semibold))
                .foregroundStyle(Palette.cream)
                .accessibilityAddTraits(.isHeader)
            if let detail {
                Text(detail).font(.callout).foregroundStyle(Palette.muted)
            }
        }
        .fixedSize(horizontal: false, vertical: true)
    }
}

struct Caption: View {
    let text: String
    init(_ text: String) { self.text = text }

    var body: some View {
        Text(text)
            .font(.footnote)
            .foregroundStyle(Palette.muted)
            .multilineTextAlignment(.center)
            .frame(maxWidth: .infinity)
    }
}

/// Rows on the raised surface. Put a `RowDivider` between rows.
struct RowGroup<Content: View>: View {
    @ViewBuilder var content: Content

    var body: some View {
        VStack(spacing: 0) { content }
            .background(Palette.surface, in: RoundedRectangle(cornerRadius: 12, style: .continuous))
            .clipShape(RoundedRectangle(cornerRadius: 12, style: .continuous))
    }
}

struct RowDivider: View {
    var body: some View {
        Rectangle().fill(Palette.hairline).frame(height: 0.5).padding(.leading, 16)
    }
}

struct ListRow<Trailing: View>: View {
    let title: String
    var detail: String?
    @ViewBuilder var trailing: Trailing

    var body: some View {
        HStack(spacing: 16) {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.body).foregroundStyle(Palette.cream)
                if let detail {
                    Text(detail).font(.subheadline).foregroundStyle(Palette.muted)
                }
            }
            .frame(maxWidth: .infinity, alignment: .leading)
            .fixedSize(horizontal: false, vertical: true)
            trailing
        }
        .padding(.horizontal, 16)
        .padding(.vertical, 11)
        .frame(minHeight: 52)
    }
}

extension ListRow where Trailing == EmptyView {
    init(title: String, detail: String? = nil) {
        self.init(title: title, detail: detail) { EmptyView() }
    }
}

/// "Allowed", with a check, for a permission that is on.
struct Allowed: View {
    var body: some View {
        Label("Allowed", systemImage: "checkmark")
            .labelStyle(.titleAndIcon)
            .font(.subheadline.weight(.semibold))
            .foregroundStyle(Palette.ticket)
    }
}

/// Something that needs attention: a brass warning sign, a headline and what to do about it.
struct Notice: View {
    let title: String
    var detail: String?
    var action: String?
    var onAction: () -> Void = {}

    var body: some View {
        HStack(alignment: .top, spacing: 12) {
            Image(systemName: "exclamationmark.triangle.fill")
                .font(.body)
                .foregroundStyle(Palette.brass)
                .padding(.top, 2)
                .accessibilityHidden(true)
            VStack(alignment: .leading, spacing: 4) {
                Text(title).font(.headline).foregroundStyle(Palette.cream)
                if let detail {
                    Text(detail).font(.subheadline).foregroundStyle(Palette.muted)
                }
                if let action {
                    Button(action: onAction) {
                        Text(action)
                            .font(.subheadline.weight(.semibold))
                            .foregroundStyle(Palette.ticket)
                            .frame(minHeight: 44)
                            .contentShape(Rectangle())
                    }
                    .buttonStyle(.plain)
                }
            }
            .fixedSize(horizontal: false, vertical: true)
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

// MARK: - The ticket

/// What the stub of a person's ticket shows.
enum Stub {
    /// Checked in; the stub is still attached.
    case whole
    /// Locked: the stub has torn off and the person is holding it.
    case torn
    /// Released: the stub is back at the counter, so its place is empty.
    case handedBack
    /// Their lock stopped working. Dim ticket, brass stamp.
    case off
    /// Left with an emergency unlock. Dim ticket, empty stub.
    case left
}

/// One person's coat-check ticket: number, name, phone, and a stub that tells their state.
/// With `tearIn`, a torn stub starts attached and tears off as the screen appears: the lock moment.
struct Ticket: View {
    let number: String
    let name: String
    var detail: String?
    let label: String
    let stub: Stub
    var compact = false
    var time: String?
    var stamp: String?
    var check = false
    var tearIn = false

    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @ScaledMetric(relativeTo: .body) private var fullHeight: CGFloat = 88
    @ScaledMetric(relativeTo: .body) private var compactHeight: CGFloat = 56
    @State private var tear: CGFloat?

    private var dim: Bool { stub == .off || stub == .left }
    private var target: CGFloat { stub == .torn || stub == .off ? 1 : 0 }
    private var fill: Color { dim ? Palette.surface : Palette.ticket }
    private var ink: Color { dim ? Palette.muted : Palette.ink }
    private var notch: CGFloat { compact ? 5 : 6 }

    private var spokenDescription: String {
        let parts: [String?] = ["Ticket \(number)", name, detail, label, time, stamp]
        return parts.compactMap { $0 }.joined(separator: ", ")
    }

    var body: some View {
        let progress = tear ?? (tearIn ? 0 : target)
        GeometryReader { geo in
            let bodyWidth = geo.size.width * 0.72
            ZStack(alignment: .topLeading) {
                ticketBody
                    .frame(width: bodyWidth, height: geo.size.height)
                    .offset(x: -4 * progress)
                stubView
                    .frame(width: geo.size.width - bodyWidth, height: geo.size.height)
                    .rotationEffect(.degrees(2 * progress), anchor: .bottomLeading)
                    .offset(x: bodyWidth + 6 * progress, y: 2 * progress)
            }
        }
        .frame(height: compact ? compactHeight : fullHeight)
        .dynamicTypeSize(...DynamicTypeSize.accessibility2)
        .accessibilityElement(children: .ignore)
        .accessibilityLabel(spokenDescription)
        .onAppear { settle(animated: tearIn) }
        .onChange(of: stub) { _ in settle(animated: true) }
    }

    private func settle(animated: Bool) {
        guard animated, !reduceMotion else {
            tear = target
            return
        }
        withAnimation(.timingCurve(0.16, 1, 0.3, 1, duration: 0.9).delay(tearIn ? 0.3 : 0)) { tear = target }
    }

    private var ticketBody: some View {
        let shape = TicketBodyShape(notch: notch)
        return HStack(spacing: compact ? 12 : 14) {
            VStack(alignment: .leading, spacing: compact ? -3 : -6) {
                Text("No.").font(.ticket(compact ? 11 : 13, bold: true, relativeTo: .caption2))
                Text(number).font(.ticket(compact ? 30 : 44).monospacedDigit())
            }
            .foregroundStyle(ink)
            VStack(alignment: .leading, spacing: 1) {
                Text(name)
                    .font(compact ? .callout.weight(.semibold) : .body.weight(.semibold))
                    .foregroundStyle(dim ? Palette.cream : Palette.ink)
                if let detail {
                    Text(detail)
                        .font(compact ? .caption.weight(.medium) : .footnote.weight(.medium))
                        .foregroundStyle(dim ? Palette.muted : Palette.ink2)
                }
            }
            .lineLimit(1)
            .frame(maxWidth: .infinity, alignment: .leading)
        }
        .padding(.leading, compact ? 14 : 16)
        .padding(.trailing, 12)
        .frame(maxWidth: .infinity, maxHeight: .infinity)
        .background(shape.fill(fill))
        .overlay(shape.stroke(dim ? Palette.hairline : .clear, lineWidth: 1))
        .overlay(alignment: .topTrailing) {
            if let stamp {
                Text(stamp.uppercased())
                    .font(.ticket(compact ? 13 : 15, relativeTo: .caption))
                    .tracking(0.8)
                    .foregroundStyle(Palette.ink)
                    .padding(.horizontal, 8)
                    .padding(.vertical, 2)
                    .background(Palette.brass, in: RoundedRectangle(cornerRadius: 3))
                    .rotationEffect(.degrees(-5))
                    .padding(.top, compact ? 5 : 8)
                    .padding(.trailing, 8)
            }
        }
    }

    @ViewBuilder private var stubView: some View {
        let shape = TicketStubShape(notch: notch)
        if stub == .handedBack || stub == .left {
            // The stub is gone: a dashed outline marks where it was.
            VStack(spacing: 2) {
                stubLabel(color: stub == .handedBack ? Palette.cream : Palette.muted, check: stub == .handedBack)
                if let time {
                    Text(time).font(.caption2.monospacedDigit()).foregroundStyle(Palette.muted)
                }
            }
            .padding(.leading, 4)
            .frame(maxWidth: .infinity, maxHeight: .infinity)
            .background(shape.stroke(Palette.cream.opacity(0.32), style: StrokeStyle(lineWidth: 1.25, dash: [4, 4])))
        } else {
            stubLabel(color: stub == .off ? Palette.brass : Palette.ink, check: check)
                .padding(.leading, 4)
                .frame(maxWidth: .infinity, maxHeight: .infinity)
                .background(shape.fill(fill))
                .overlay(shape.stroke(dim ? Palette.hairline : .clear, lineWidth: 1))
        }
    }

    private func stubLabel(color: Color, check: Bool) -> some View {
        HStack(spacing: 4) {
            if check {
                Image(systemName: "checkmark").font((compact ? Font.caption2 : .caption).weight(.bold))
            }
            Text(label)
                .font(.ticket(compact ? 16 : 18, bold: true, relativeTo: .headline))
                .lineLimit(1)
                .minimumScaleFactor(0.7)
        }
        .foregroundStyle(color)
        .padding(.horizontal, 4)
    }
}

/// An empty dashed ticket: a place for someone who hasn't joined yet.
struct TicketSlot: View {
    let text: String

    var body: some View {
        Label(text, systemImage: "plus")
            .font(.body.weight(.medium))
            .foregroundStyle(Palette.cream)
            .frame(maxWidth: .infinity, minHeight: 60)
            .background(
                RoundedRectangle(cornerRadius: 4)
                    .stroke(Palette.cream.opacity(0.32), style: StrokeStyle(lineWidth: 1.25, dash: [4, 4]))
            )
            .contentShape(Rectangle())
    }
}

/// The back of a cream ticket, for the recap: `content` on top, a perforation, then `stub`.
struct RecapTicket<Content: View, StubContent: View>: View {
    @ViewBuilder var content: Content
    @ViewBuilder var stub: StubContent
    @ScaledMetric(relativeTo: .body) private var stubHeight: CGFloat = 64

    var body: some View {
        VStack(spacing: 0) {
            VStack(alignment: .leading, spacing: 12) { content }
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(20)
            HorizontalLine()
                .stroke(Palette.ink.opacity(0.35), style: StrokeStyle(lineWidth: 1.5, dash: [3, 4]))
                .frame(height: 1.5)
                .padding(.horizontal, 12)
            HStack(alignment: .firstTextBaseline) { stub }
                .frame(maxWidth: .infinity, alignment: .leading)
                .frame(height: stubHeight)
                .padding(.horizontal, 20)
        }
        .background(RecapShape(stubHeight: stubHeight, notch: 8).fill(Palette.cream))
    }
}

struct RecapRow: View {
    let label: String
    let value: String
    var last = false

    var body: some View {
        VStack(spacing: 0) {
            HStack(alignment: .lastTextBaseline, spacing: 12) {
                Text(label).font(.subheadline).foregroundStyle(Palette.ink2)
                Spacer(minLength: 0)
                Text(value)
                    .font(.ticket(24, relativeTo: .title2).monospacedDigit())
                    .foregroundStyle(Palette.ink)
                    .multilineTextAlignment(.trailing)
            }
            .padding(.vertical, 7)
            if !last {
                Rectangle().fill(Palette.ink.opacity(0.14)).frame(height: 1)
            }
        }
        .accessibilityElement(children: .combine)
    }
}

// MARK: - Shapes

/// The part of a ticket left of the perforation: notched at top and bottom, holes down the right edge.
struct TicketBodyShape: Shape {
    var notch: CGFloat

    func path(in rect: CGRect) -> Path {
        let w = rect.width, h = rect.height, n = notch
        let r: CGFloat = 4, s: CGFloat = 2.5
        let holes = max(1, Int((h - 2 * n) / 8))
        let pitch = (h - 2 * n) / CGFloat(holes)
        var p = Path()
        p.move(to: CGPoint(x: r, y: 0))
        p.addLine(to: CGPoint(x: w - n, y: 0))
        p.addRelativeArc(center: CGPoint(x: w, y: 0), radius: n, startAngle: .degrees(180), delta: .degrees(-90))
        var y = n
        for _ in 0..<holes {
            let top = y + pitch / 2 - s
            p.addLine(to: CGPoint(x: w, y: top))
            p.addRelativeArc(center: CGPoint(x: w, y: top + s), radius: s, startAngle: .degrees(-90), delta: .degrees(-180))
            y += pitch
        }
        p.addLine(to: CGPoint(x: w, y: h - n))
        p.addRelativeArc(center: CGPoint(x: w, y: h), radius: n, startAngle: .degrees(-90), delta: .degrees(-90))
        p.addLine(to: CGPoint(x: r, y: h))
        p.addRelativeArc(center: CGPoint(x: r, y: h - r), radius: r, startAngle: .degrees(90), delta: .degrees(90))
        p.addLine(to: CGPoint(x: 0, y: r))
        p.addRelativeArc(center: CGPoint(x: r, y: r), radius: r, startAngle: .degrees(180), delta: .degrees(90))
        p.closeSubpath()
        return p.offsetBy(dx: rect.minX, dy: rect.minY)
    }
}

/// The stub right of the perforation: the mirror of `TicketBodyShape`.
struct TicketStubShape: Shape {
    var notch: CGFloat

    func path(in rect: CGRect) -> Path {
        let w = rect.width, h = rect.height, n = notch
        let r: CGFloat = 4, s: CGFloat = 2.5
        let holes = max(1, Int((h - 2 * n) / 8))
        let pitch = (h - 2 * n) / CGFloat(holes)
        var p = Path()
        p.move(to: CGPoint(x: n, y: 0))
        p.addLine(to: CGPoint(x: w - r, y: 0))
        p.addRelativeArc(center: CGPoint(x: w - r, y: r), radius: r, startAngle: .degrees(-90), delta: .degrees(90))
        p.addLine(to: CGPoint(x: w, y: h - r))
        p.addRelativeArc(center: CGPoint(x: w - r, y: h - r), radius: r, startAngle: .degrees(0), delta: .degrees(90))
        p.addLine(to: CGPoint(x: n, y: h))
        p.addRelativeArc(center: CGPoint(x: 0, y: h), radius: n, startAngle: .degrees(0), delta: .degrees(-90))
        var y = h - n
        for _ in 0..<holes {
            let bottom = y - pitch / 2 + s
            p.addLine(to: CGPoint(x: 0, y: bottom))
            p.addRelativeArc(center: CGPoint(x: 0, y: bottom - s), radius: s, startAngle: .degrees(90), delta: .degrees(-180))
            y -= pitch
        }
        p.addLine(to: CGPoint(x: 0, y: n))
        p.addRelativeArc(center: CGPoint(x: 0, y: 0), radius: n, startAngle: .degrees(90), delta: .degrees(-90))
        p.closeSubpath()
        return p.offsetBy(dx: rect.minX, dy: rect.minY)
    }
}

/// A tall ticket with half-circle notches on both sides at the perforation, `stubHeight` from the bottom.
struct RecapShape: Shape {
    var stubHeight: CGFloat
    var notch: CGFloat

    func path(in rect: CGRect) -> Path {
        let w = rect.width, h = rect.height, n = notch, r: CGFloat = 4
        let y = h - stubHeight
        var p = Path()
        p.move(to: CGPoint(x: r, y: 0))
        p.addLine(to: CGPoint(x: w - r, y: 0))
        p.addRelativeArc(center: CGPoint(x: w - r, y: r), radius: r, startAngle: .degrees(-90), delta: .degrees(90))
        p.addLine(to: CGPoint(x: w, y: y - n))
        p.addRelativeArc(center: CGPoint(x: w, y: y), radius: n, startAngle: .degrees(-90), delta: .degrees(-180))
        p.addLine(to: CGPoint(x: w, y: h - r))
        p.addRelativeArc(center: CGPoint(x: w - r, y: h - r), radius: r, startAngle: .degrees(0), delta: .degrees(90))
        p.addLine(to: CGPoint(x: r, y: h))
        p.addRelativeArc(center: CGPoint(x: r, y: h - r), radius: r, startAngle: .degrees(90), delta: .degrees(90))
        p.addLine(to: CGPoint(x: 0, y: y + n))
        p.addRelativeArc(center: CGPoint(x: 0, y: y), radius: n, startAngle: .degrees(90), delta: .degrees(-180))
        p.addLine(to: CGPoint(x: 0, y: r))
        p.addRelativeArc(center: CGPoint(x: r, y: r), radius: r, startAngle: .degrees(180), delta: .degrees(90))
        p.closeSubpath()
        return p.offsetBy(dx: rect.minX, dy: rect.minY)
    }
}

struct HorizontalLine: Shape {
    func path(in rect: CGRect) -> Path {
        var p = Path()
        p.move(to: CGPoint(x: rect.minX, y: rect.midY))
        p.addLine(to: CGPoint(x: rect.maxX, y: rect.midY))
        return p
    }
}

// MARK: - Text helpers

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

/// A stake written to follow a name ("pays the bill") rewritten to follow "you" ("pay the bill").
func stakeForYou(_ stake: String) -> String {
    let first = stake.split(separator: " ", maxSplits: 1).first.map(String.init) ?? stake
    let rest = String(stake.dropFirst(first.count))
    let verb: String
    switch first {
    case "does": verb = "do"
    case "has": verb = "have"
    case "is": verb = "are"
    case _ where ["shes", "ches", "xes", "sses", "zes"].contains(where: { first.hasSuffix($0) }): verb = String(first.dropLast(2))
    case _ where first.hasSuffix("s"): verb = String(first.dropLast())
    default: verb = first
    }
    return verb + rest
}

/// "520 041", for reading a code aloud.
func spacedCode(_ code: String) -> String {
    code.count == 6 ? "\(code.prefix(3)) \(code.suffix(3))" : code
}
