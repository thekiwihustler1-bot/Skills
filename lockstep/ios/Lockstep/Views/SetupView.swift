import FamilyControls
import SwiftUI
import UserNotifications

/// Screen Time permission and choosing what to lock. iPhone counterpart of the Android setup screen.
struct SetupView: View {
    @EnvironmentObject private var model: AppModel
    @EnvironmentObject private var lock: LockEngine
    @StateObject private var busy = Busy()
    @State private var picking = false
    @State private var notifications = false
    let session: Session
    let me: Member

    private var ready: Bool { lock.authorized && lock.chosenCount > 0 }

    var body: some View {
        Screen {
            ScreenTitle(session.name)
            VStack(alignment: .leading, spacing: 10) {
                Text("This is your ticket.").font(.callout).foregroundStyle(Palette.muted)
                Ticket(
                    number: Tickets.numbers(session)[me.id] ?? "000",
                    name: "\(me.name) (you)",
                    detail: "iPhone",
                    label: ready ? "Ready" : "Setting up",
                    stub: .whole,
                    compact: true,
                    check: ready
                )
            }
            Headline("Set up this iPhone", "iPhone locks apps through Screen Time. You only do this once.")

            RowGroup {
                ListRow(title: "Screen Time access", detail: "So the lock can work. Apple keeps your app list private, even from us.") {
                    if lock.authorized {
                        Allowed()
                    } else {
                        Button("Turn on") { Task { await lock.requestAuthorization() } }.buttonStyle(TonalButtonStyle())
                    }
                }
                RowDivider()
                ListRow(title: "Notifications", detail: "Hear when someone hands back their ticket") {
                    if notifications {
                        Allowed()
                    } else {
                        Button("Turn on") { Task { notifications = await requestNotifications() } }.buttonStyle(TonalButtonStyle())
                    }
                }
            }

            Text("What to lock")
                .font(.title3.weight(.semibold))
                .accessibilityAddTraits(.isHeader)
            RowGroup {
                ListRow(
                    title: lock.chosenCount == 0 ? "Choose apps" : "\(lock.chosenCount) chosen",
                    detail: "Pick the Social category to lock all social media, or choose apps one by one."
                ) {
                    Button(lock.chosenCount == 0 ? "Choose" : "Change") { picking = true }
                        .buttonStyle(TonalButtonStyle())
                        .disabled(!lock.authorized)
                        .opacity(lock.authorized ? 1 : 0.45)
                }
            }
            Text("Calls, messages, maps and camera keep working.").font(.footnote).foregroundStyle(Palette.muted)
        } footer: {
            Button(busy.active ? "Checking in…" : "Check in") { busy.run { await model.confirmApps() } }
                .buttonStyle(PrimaryButtonStyle())
                .disabled(!ready || busy.active)
            Caption(ready ? "All set. Your lock will hold." : lock.authorized ? "Choose what to lock to check in." : "Turn on Screen Time access to check in.")
            QuietButton("Leave session", color: Palette.muted) { busy.run { await model.leave() } }
        }
        .familyActivityPicker(isPresented: $picking, selection: $lock.selection)
        .task {
            let settings = await UNUserNotificationCenter.current().notificationSettings()
            notifications = settings.authorizationStatus == .authorized
        }
    }
}
