import SwiftUI

/// After the session: a cream ticket with what happened, and the stub with everyone's numbers.
struct RecapView: View {
    @EnvironmentObject private var model: AppModel
    @State private var recap: Recap?
    let session: Session
    let me: Member

    private var heading: (title: String, line: String) {
        switch session.endReason {
        case "everyone_released": return ("Your apps are back", "Everyone handed back their ticket.")
        case "auto_release": return ("Time's up", "The safety release unlocked everyone's apps.")
        case "everyone_out": return ("Everyone left early", "Your apps are unlocked.")
        case "cancelled": return ("Session cancelled", "\(me.isHost ? "You" : "The host") cancelled \(session.name) before it locked.")
        default: return ("Session over", "Your apps are unlocked.")
        }
    }

    private var numberRange: String {
        let numbers = Tickets.numbers(session).values.sorted()
        guard let first = numbers.first, let last = numbers.last else { return "" }
        switch numbers.count {
        case 1: return "No. \(first)"
        case 2: return "No. \(first) & \(last)"
        default: return "No. \(first) to \(last)"
        }
    }

    var body: some View {
        Screen {
            VStack(alignment: .leading, spacing: 8) {
                ScreenTitle(heading.title)
                Text(heading.line).font(.body).foregroundStyle(Palette.muted)
            }
            if session.endReason != "cancelled" {
                if let r = recap {
                    recapTicket(r)
                } else {
                    Text("Loading the recap…").font(.footnote).foregroundStyle(Palette.muted)
                }
            }
        } footer: {
            Button("Done") { model.finish() }.buttonStyle(PrimaryButtonStyle())
        }
        .task(id: session.id) {
            if session.endReason != "cancelled" { recap = await model.recap() }
        }
    }

    private func recapTicket(_ r: Recap) -> some View {
        var rows = [
            ("Together, phones down", duration(ms: r.durationMs)),
            ("Lasted to the end", "\(r.lastedToEnd) of \(r.people)"),
            ("Tries to open a locked app", "\(r.blockedOpens)"),
        ]
        if !r.zeroTries.isEmpty { rows.append(("Zero tries all night", nameList(r.zeroTries))) }
        if let top = r.mostTries { rows.append(("Most tries", "\(top.name), \(top.count)")) }

        let headline: String
        let subline: String
        if let st = r.stack {
            headline = st.loserId == me.id ? "You \(stakeForYou(st.stake))" : "\(st.loserName) \(st.stake)"
            subline = "Broke the stack first, at \(model.localDate(st.at).formatted(date: .omitted, time: .shortened))"
        } else {
            headline = session.name
            subline = "\(r.people) people"
        }

        return RecapTicket {
            VStack(alignment: .leading, spacing: 2) {
                Text(headline)
                    .font(.ticket(30, relativeTo: .title))
                    .foregroundStyle(Palette.ink)
                    .accessibilityAddTraits(.isHeader)
                Text(subline).font(.subheadline).foregroundStyle(Palette.ink2)
            }
            VStack(spacing: 0) {
                ForEach(Array(rows.enumerated()), id: \.offset) { i, row in
                    RecapRow(label: row.0, value: row.1, last: i == rows.count - 1)
                }
            }
        } stub: {
            Text(numberRange).font(.ticket(22, relativeTo: .title3)).foregroundStyle(Palette.ink)
            Spacer()
            Text("Code \(spacedCode(session.code))").font(.footnote).foregroundStyle(Palette.ink2)
        }
    }
}
