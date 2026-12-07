import SwiftUI

/// The locked session: who's ready, release, take back, nudge, not yet, emergency unlock.
struct SessionView: View {
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var lock: LockEngine
    @StateObject private var busy = Busy()
    @State private var confirmUnlock = false
    let session: Session
    let me: Member

    private var inSession: [Member] { session.members.filter { $0.status != .out } }
    private var released: [Member] { inSession.filter { $0.status == .released } }
    private var othersReleased: [Member] { released.filter { $0.id != me.id } }
    private var waitingOn: [Member] { inSession.filter { $0.status == .locked } }
    private var stake: String? { session.game?.stake }
    private var brokenBy: Member? { session.game?.brokenBy.flatMap { session.member($0) } }

    var body: some View {
        // Redraws each minute so the elapsed time stays current.
        TimelineView(.periodic(from: .now, by: 60)) { _ in
            Screen {
                Text("LOCKED · \(duration(ms: model.nowMs - (session.lockedAt ?? model.nowMs)))").label()
                Text(session.name).font(.lsTitle)
                banners
                status
                Text("Everyone · \(released.count) of \(inSession.count) ready to end").font(.lsHeading)
                Panel {
                    ForEach(session.members) { m in
                        MemberRow(member: m, isMe: m.id == me.id) { chip(for: m) }
                    }
                }
                if let releaseAt = session.autoReleaseAt {
                    Text("Safety release: everyone unlocks at \(model.localDate(releaseAt).formatted(date: .omitted, time: .shortened)) no matter what.").small()
                }
            } footer: {
                actions
            }
        }
        .confirmationDialog("Unlock your apps now?", isPresented: $confirmUnlock, titleVisibility: .visible) {
            Button("Unlock now", role: .destructive) { busy.run { await model.emergencyUnlock() } }
            Button("Stay locked", role: .cancel) {}
        } message: {
            if let stake, brokenBy == nil {
                Text("Your apps unlock right away and you leave the session. Everyone sees that you left early.\n\nYou'll lose the phone stack: you'll be the one who \(stake).")
            } else {
                Text("Your apps unlock right away and you leave the session. Everyone sees that you left early.")
            }
        }
    }

    @ViewBuilder private var banners: some View {
        if let brokenBy, let stake {
            Banner(text: brokenBy.id == me.id
                ? "You broke the stack. You're the one who \(stake)."
                : "\(brokenBy.name) broke the stack, so \(brokenBy.name) \(stake).")
        } else if let stake {
            Banner(text: "Phone stack is on: the first to unlock \(stake).", tone: .good)
        }
        if me.status != .out && me.lock == .off {
            Banner(
                text: lock.authorized
                    ? "Your lock is off. Open Lockstep's setup to choose apps again. Everyone in the session can see this."
                    : "Your lock is off: Screen Time access was turned off. Everyone in the session can see this.",
                action: lock.authorized ? nil : "Turn it back on",
                onAction: { Task { await lock.requestAuthorization(); model.syncLock() } }
            )
        }
        ForEach(session.members.filter { $0.id != me.id && $0.status != .out && $0.lock == .off }) { m in
            Banner(text: "\(m.name)'s lock is off. Their apps aren't locked right now.")
        }
    }

    @ViewBuilder private var status: some View {
        switch me.status {
        case .locked:
            if othersReleased.isEmpty {
                Text("Everyone stays locked until all \(inSession.count) of you are ready to end.").font(.lsBody)
            } else {
                Banner(text: "\(nameList(othersReleased.map(\.name))) \(othersReleased.count == 1 ? "is" : "are") ready to end.", tone: .good)
            }
        case .released:
            Text("You're ready to end. Waiting on \(nameList(waitingOn.map(\.name))).").font(.lsBody)
        case .out:
            Text("You unlocked early. The session goes on for the others, and you'll see the recap when it ends.").font(.lsBody)
        default:
            EmptyView()
        }
    }

    @ViewBuilder private var actions: some View {
        switch me.status {
        case .locked where !othersReleased.isEmpty:
            Button("I'm ready too") { busy.run { await model.release() } }.buttonStyle(PrimaryButtonStyle()).disabled(busy.active)
            Button("Not yet · 30 more minutes") { busy.run { await model.notYet(minutes: 30) } }.buttonStyle(SecondaryButtonStyle()).disabled(busy.active)
        case .locked:
            Button("I'm ready to end") { busy.run { await model.release() } }.buttonStyle(PrimaryButtonStyle()).disabled(busy.active)
        case .released:
            Button("Nudge them") { busy.run { await model.nudge() } }.buttonStyle(PrimaryButtonStyle()).disabled(busy.active)
            Button("Take it back") { busy.run { await model.takeBack() } }.buttonStyle(SecondaryButtonStyle()).disabled(busy.active)
        default:
            EmptyView()
        }
        if session.emergencyUnlock && me.status != .out {
            Button("Emergency unlock") { confirmUnlock = true }
                .foregroundStyle(Palette.coral)
                .padding(.top, 4)
        }
    }

    @ViewBuilder private func chip(for m: Member) -> some View {
        if m.status == .out {
            Chip(text: "Left early", tone: .warn)
        } else if m.lock == .off {
            Chip(text: "Lock off", tone: .warn)
        } else if m.status == .released {
            Chip(text: "Ready to end", tone: .good)
        } else if m.lock == .pending && m.platform == .ios {
            Chip(text: "Opening Lockstep…")
        } else {
            Chip(text: "Locked")
        }
    }
}
