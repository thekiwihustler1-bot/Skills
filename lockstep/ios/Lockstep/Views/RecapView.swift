import SwiftUI

struct RecapView: View {
    @EnvironmentObject private var model: AppModel
    @State private var recap: Recap?
    let session: Session
    let me: Member

    private var heading: (label: String, title: String) {
        switch session.endReason {
        case "everyone_released": return ("COMPLETE", "You did it")
        case "auto_release": return ("SAFETY RELEASE", "Time's up")
        case "everyone_out": return ("ENDED", "Everyone left early")
        case "cancelled": return ("CANCELLED", "Session cancelled")
        default: return ("ENDED", "Session over")
        }
    }

    var body: some View {
        Screen {
            Text(heading.label).label()
            Text(heading.title).font(.lsTitle)
            Text("Your apps are unlocked.").font(.lsBody)

            if session.endReason == "cancelled" {
                Text("\(me.isHost ? "You" : "The host") cancelled \(session.name) before it locked.").font(.lsBody)
            } else if let r = recap {
                if let st = r.stack {
                    Banner(text: st.loserId == me.id
                        ? "You broke the stack. You're the one who \(st.stake)."
                        : "\(st.loserName) broke the stack: \(st.loserName) \(st.stake).")
                } else if session.game != nil {
                    Banner(text: "Nobody broke the stack.", tone: .good)
                }
                Panel {
                    stat(duration(ms: r.durationMs), "locked together")
                    stat("\(r.lastedToEnd) of \(r.people)", "lasted to the end")
                    stat("\(r.blockedOpens)", r.blockedOpens == 1 ? "try to open a locked app" : "tries to open a locked app")
                }
                if let top = r.mostTries { Text("Most tries: \(top.name) (\(top.count))").font(.lsBody) }
                if !r.zeroTries.isEmpty { Text("Didn't even try: \(nameList(r.zeroTries))").font(.lsBody) }
            } else {
                Text("Loading the recap…").small()
            }
        } footer: {
            Button("Done") { model.finish() }.buttonStyle(PrimaryButtonStyle())
        }
        .task(id: session.id) {
            if session.endReason != "cancelled" { recap = await model.recap() }
        }
    }

    private func stat(_ value: String, _ label: String) -> some View {
        HStack(alignment: .firstTextBaseline, spacing: 10) {
            Text(value).font(.lsHeading)
            Text(label).small()
        }
    }
}
