import SwiftUI

/// Everyone checks in: the code to read aloud, a ticket per person, and the host's lock button.
struct LobbyView: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var busy = Busy()
    let session: Session
    let me: Member

    private var notReady: [Member] { session.members.filter { $0.status != .ready } }
    private var canLock: Bool { session.members.count >= 2 && notReady.isEmpty }
    private var host: Member? { session.members.first { $0.isHost } }
    private var shareText: String { "Join my session \"\(session.name)\" with code \(session.code)" }

    private var rules: String {
        var parts = [
            session.autoReleaseMinutes.map { "Safety release after \(duration(ms: Double($0) * 60_000))" } ?? "No safety release",
            session.emergencyUnlock ? "Emergency unlock allowed" : "No emergency unlock",
        ]
        if let game = session.game { parts.append("Phone stack: the first to unlock \(game.stake)") }
        return parts.joined(separator: " · ")
    }

    var body: some View {
        let numbers = Tickets.numbers(session)
        Screen {
            ScreenTitle(session.name)
            HStack(alignment: .bottom) {
                VStack(alignment: .leading, spacing: 4) {
                    Text("Code to read aloud").font(.subheadline).foregroundStyle(Palette.muted)
                    Text(spacedCode(session.code))
                        .font(.lsCode)
                        .tracking(2)
                        .accessibilityLabel(session.code.map(String.init).joined(separator: " "))
                }
                .accessibilityElement(children: .combine)
                Spacer()
                ShareLink(item: shareText) {
                    Image(systemName: "square.and.arrow.up")
                        .font(.body.weight(.semibold))
                        .foregroundStyle(Palette.cream)
                        .frame(width: 44, height: 44)
                        .background(Palette.tint, in: Circle())
                }
                .accessibilityLabel("Share the code")
            }

            VStack(spacing: 12) {
                ForEach(session.members.sorted { (numbers[$0.id] ?? "") < (numbers[$1.id] ?? "") }) { m in
                    let ready = m.status == .ready
                    Ticket(
                        number: numbers[m.id] ?? "",
                        name: m.id == me.id ? "\(m.name) (you)" : m.name,
                        detail: platformName(m.platform) + (m.appCount.map { " · \($0) apps" } ?? ""),
                        label: ready ? "Ready" : "Setting up",
                        stub: .whole,
                        compact: session.members.count > 3,
                        check: ready
                    )
                }
                if session.members.count < 12 {
                    ShareLink(item: shareText) { TicketSlot(text: "Invite someone, up to 12") }
                        .buttonStyle(.plain)
                }
            }

            Text("Nobody gets their apps back until every ticket is handed back.")
                .font(.callout)
                .foregroundStyle(Palette.muted)
            Text(rules).font(.footnote).foregroundStyle(Palette.muted)
        } footer: {
            if me.isHost {
                Caption(hostNote)
                Button(busy.active ? "Locking…" : "Lock everyone's apps") { busy.run { await model.lockEveryone() } }
                    .buttonStyle(PrimaryButtonStyle())
                    .disabled(!canLock || busy.active)
                QuietButton("Cancel session", color: Palette.muted) { busy.run { await model.leave() } }
            } else {
                Caption("\(host?.name ?? "The host") locks everyone's apps when you're all in. Keep the app open.")
                QuietButton("Leave session", color: Palette.muted) { busy.run { await model.leave() } }
            }
        }
    }

    // iOS only lets the app lock apps while it's open, so iPhones keep it open for the lock.
    private var hostNote: String {
        if session.members.count < 2 { return "Read the code aloud. You need at least one more person." }
        if !notReady.isEmpty { return "Waiting for \(nameList(notReady.map(\.name))) to finish setting up." }
        if session.members.contains(where: { $0.platform == .ios }) {
            return "iPhones lock while the app is open on them. Ask everyone to keep it open now."
        }
        return "Every phone locks at the same moment."
    }
}
