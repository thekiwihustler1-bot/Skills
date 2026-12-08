import SwiftUI
import UIKit

/// The locked session: everyone's torn tickets, hand back, take back, nudge, not yet, emergency unlock.
struct SessionView: View {
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var lock: LockEngine
    @StateObject private var busy = Busy()
    @State private var confirmUnlock = false
    @State private var justLocked: Bool
    let session: Session
    let me: Member

    init(session: Session, me: Member, lockedRecently: Bool) {
        self.session = session
        self.me = me
        _justLocked = State(initialValue: lockedRecently)
    }

    private var inSession: [Member] { session.members.filter { $0.status != .out } }
    private var waitingOn: [Member] { inSession.filter { $0.status == .locked } }
    private var othersReleased: [Member] { inSession.filter { $0.status == .released && $0.id != me.id } }
    private var stake: String? { session.game?.stake }
    private var brokenBy: Member? { session.game?.brokenBy.flatMap { session.member($0) } }
    private var playing: Bool { stake != nil && brokenBy == nil }

    private func localTime(_ serverMs: Double) -> String {
        model.localDate(serverMs).formatted(date: .omitted, time: .shortened)
    }

    var body: some View {
        // Redraws every half minute so the time together stays current.
        TimelineView(.periodic(from: .now, by: 30)) { _ in
            Screen {
                VStack(alignment: .leading, spacing: 8) {
                    ScreenTitle(session.name)
                    Text("Locked together for \(duration(ms: model.nowMs - (session.lockedAt ?? model.nowMs)))")
                        .font(.body)
                        .foregroundStyle(Palette.muted)
                }
                notices
                status
                tickets
                if playing, let stake {
                    Text("Phone stack is still standing. The first to unlock \(stake).").font(.callout).foregroundStyle(Palette.muted)
                }
                Text("Calls, messages, maps and camera still work.").font(.footnote).foregroundStyle(Palette.muted)
                if let releaseAt = session.autoReleaseAt {
                    Text("Safety release: everyone unlocks at \(localTime(releaseAt)) no matter what.")
                        .font(.footnote)
                        .foregroundStyle(Palette.muted)
                }
            } footer: {
                actions
            }
        }
        .task(id: session.id) {
            guard justLocked else { return }
            // The tear lands about half a second in; the phone thuds with it.
            try? await Task.sleep(nanoseconds: 450_000_000)
            UIImpactFeedbackGenerator(style: .heavy).impactOccurred()
        }
        .alert(alertTitle, isPresented: $confirmUnlock) {
            Button("Unlock now", role: .destructive) { busy.run { await model.emergencyUnlock() } }
            Button("Stay locked", role: .cancel) {}
        } message: {
            Text(alertMessage)
        }
    }

    private var alertTitle: String {
        if playing, let stake { return "Unlock now and \(stakeForYou(stake))?" }
        return "Unlock your apps now?"
    }

    private var alertMessage: String {
        let game = playing && stake != nil
            ? "You're playing phone stack and nobody has unlocked yet. If you do, you \(stakeForYou(stake ?? "")), and the whole table sees it.\n\n"
            : ""
        return game + "Your apps unlock right away and you leave the session. Calls and messages already work without unlocking."
    }

    @ViewBuilder private var notices: some View {
        if me.status != .out && me.lock == .off {
            Notice(
                title: "Your lock is off",
                detail: lock.authorized
                    ? "Open setup to choose apps again. Everyone in the session can see this."
                    : "Screen Time access was turned off, so your apps aren't locked. Everyone in the session can see this.",
                action: lock.authorized ? nil : "Turn it back on",
                onAction: { Task { await lock.requestAuthorization(); model.syncLock() } }
            )
        }
        ForEach(session.members.filter { $0.id != me.id && $0.status != .out && $0.lock == .off }) { m in
            Notice(title: "\(m.name)'s lock was turned off", detail: "Their apps aren't locked right now. Yours still are.")
        }
        if let brokenBy, let stake {
            if brokenBy.id == me.id {
                Headline("You broke the stack", "You unlocked first, so you \(stakeForYou(stake)). Everyone else is still locked.")
            } else {
                Headline("\(brokenBy.name) broke the stack", "\(brokenBy.name) unlocked first, so \(brokenBy.name) \(stake). Everyone else is still locked.")
            }
        }
    }

    @ViewBuilder private var status: some View {
        switch me.status {
        case .locked where !othersReleased.isEmpty:
            Headline(
                "\(nameList(othersReleased.map(\.name))) \(othersReleased.count == 1 ? "is" : "are") ready to wrap up",
                waitingOn.count == 1 ? "If you hand yours back too, the session ends and your apps unlock right away." : nil
            )
        case .released:
            let names = waitingOn.count <= 2 ? nameList(waitingOn.map(\.name)) : "\(waitingOn.count) of \(inSession.count)"
            let when = me.releasedAt.map { " at \(localTime($0))" } ?? ""
            Headline("Waiting on \(names)", "You handed back your ticket\(when). Nothing unlocks until everyone hands theirs back.")
        case .out:
            Headline("You unlocked early", "The session goes on for the others. You'll see the recap when it ends.")
        default:
            EmptyView()
        }
    }

    private var tickets: some View {
        let numbers = Tickets.numbers(session)
        let group = session.members.count > 3
        let order = session.members.sorted { a, b in
            let ra = group ? statusRank(a) : 0, rb = group ? statusRank(b) : 0
            return ra != rb ? ra < rb : (numbers[a.id] ?? "") < (numbers[b.id] ?? "")
        }
        return VStack(spacing: group ? 8 : 14) {
            ForEach(order) { m in
                ticket(for: m, number: numbers[m.id] ?? "", compact: group)
            }
        }
    }

    private func ticket(for m: Member, number: String, compact: Bool) -> Ticket {
        let isMe = m.id == me.id
        let name = isMe ? "\(m.name) (you)" : m.name
        let detail = platformName(m.platform)
        if m.status == .out {
            var stamp = "Left early"
            if brokenBy?.id == m.id, let stake { stamp = stake.prefix(1).uppercased() + stake.dropFirst() }
            return Ticket(number: number, name: name, detail: detail, label: "Unlocked", stub: .left, compact: compact,
                          time: m.outAt.map(localTime), stamp: stamp)
        }
        if m.lock == .off {
            return Ticket(number: number, name: name, detail: detail, label: "Off", stub: .off, compact: compact, stamp: "Lock off")
        }
        if m.status == .released {
            return Ticket(number: number, name: name, detail: detail, label: "Handed back", stub: .handedBack, compact: compact,
                          time: m.releasedAt.map(localTime))
        }
        let label: String
        if m.lock == .pending && m.platform == .ios {
            label = "Opening"
        } else if isMe && !othersReleased.isEmpty {
            label = "Your call"
        } else if me.status == .released {
            label = "Holding"
        } else {
            label = "Locked"
        }
        return Ticket(number: number, name: name, detail: detail, label: label, stub: .torn, compact: compact, tearIn: justLocked)
    }

    @ViewBuilder private var actions: some View {
        switch me.status {
        case .locked where !othersReleased.isEmpty:
            Button("Hand back my ticket") { busy.run { await model.release() } }
                .buttonStyle(PrimaryButtonStyle()).disabled(busy.active)
            Button("Not yet, 30 more minutes") { busy.run { await model.notYet(minutes: 30) } }
                .buttonStyle(SecondaryButtonStyle()).disabled(busy.active)
        case .locked:
            Button("Hand back my ticket") { busy.run { await model.release() } }
                .buttonStyle(SecondaryButtonStyle()).disabled(busy.active)
            let others = inSession.filter { $0.id != me.id }.map(\.name)
            if !others.isEmpty {
                Caption("Nothing unlocks until \(nameList(others)) \(others.count == 1 ? "hands theirs" : "hand theirs") back too.")
            }
        case .released:
            Button { busy.run { await model.nudge() } } label: {
                Label("Nudge \(nameList(waitingOn.map(\.name)))", systemImage: "bell")
            }
            .buttonStyle(PrimaryButtonStyle()).disabled(busy.active)
            Button("Take my ticket back") { busy.run { await model.takeBack() } }
                .buttonStyle(SecondaryButtonStyle()).disabled(busy.active)
        default:
            EmptyView()
        }
        if session.emergencyUnlock && me.status != .out {
            QuietButton("Emergency unlock") { confirmUnlock = true }
        }
    }
}

/// Who we're waiting on comes first: still holding, then lock off, then handed back, then left.
private func statusRank(_ m: Member) -> Int {
    if m.status == .out { return 3 }
    if m.status == .released { return 2 }
    if m.lock == .off { return 1 }
    return 0
}
