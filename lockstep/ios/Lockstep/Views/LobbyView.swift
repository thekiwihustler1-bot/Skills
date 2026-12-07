import SwiftUI

struct LobbyView: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var busy = Busy()
    let session: Session
    let me: Member

    private var notReady: [Member] { session.members.filter { $0.status != .ready } }
    private var canLock: Bool { session.members.count >= 2 && notReady.isEmpty }
    private var host: Member? { session.members.first { $0.isHost } }

    var body: some View {
        Screen {
            Text("LOBBY").label()
            Text(session.name).font(.lsTitle)

            Panel {
                Text("JOIN CODE").label()
                Text(spaced(session.code)).font(.lsCode)
                Text("Anyone with an iPhone or Android phone can join.").small()
                ShareLink(item: "Join my Lockstep session \"\(session.name)\" with code \(session.code)") {
                    Text("Share code")
                }
                .buttonStyle(SecondaryButtonStyle())
            }

            Text("People · \(session.members.count) of 12").font(.lsHeading)
            Panel {
                ForEach(session.members) { m in
                    MemberRow(member: m, isMe: m.id == me.id) {
                        if m.status == .ready {
                            Chip(text: "Ready · \(m.appCount ?? 0) apps", tone: .good)
                        } else {
                            Chip(text: "Setting up")
                        }
                    }
                }
            }

            Panel {
                Text(session.autoReleaseMinutes.map { "Safety release after \(duration(ms: Double($0) * 60_000))" } ?? "No safety release")
                Text(session.emergencyUnlock ? "Emergency unlock is on" : "Emergency unlock is off")
                if let game = session.game { Text("Phone stack: the first to unlock \(game.stake)") }
            }
            .font(.lsBody)
        } footer: {
            // iOS only lets Lockstep lock apps while it's open, so everyone keeps it open for the lock.
            if me.isHost {
                if session.members.count < 2 {
                    Text("Share the code. You need at least one more person.").small()
                } else if !notReady.isEmpty {
                    Text("Waiting for \(nameList(notReady.map(\.name))) to finish setting up.").small()
                } else {
                    Text("Keep Lockstep open: iPhones lock while it's open.").small()
                }
                Button(busy.active ? "Locking…" : "Lock everyone's apps") { busy.run { await model.lockEveryone() } }
                    .buttonStyle(PrimaryButtonStyle())
                    .disabled(!canLock || busy.active)
                Button("Cancel session") { busy.run { await model.leave() } }
                    .foregroundStyle(Palette.muted)
            } else {
                Text("Waiting for \(host?.name ?? "the host") to lock everyone's apps. Keep Lockstep open.").small()
                Button("Leave session") { busy.run { await model.leave() } }
                    .foregroundStyle(Palette.muted)
            }
        }
    }

    private func spaced(_ code: String) -> String {
        code.count == 6 ? "\(code.prefix(3)) \(code.suffix(3))" : code
    }
}
