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

    var body: some View {
        Screen {
            Text(session.name.uppercased()).label()
            Text("Set up the lock").font(.lsTitle)
            Text("iPhone locks apps through Screen Time. You only do this once.").font(.lsBody)

            Panel {
                row("Screen Time access", "So Lockstep can lock apps. Apple keeps your app list private, even from Lockstep.", done: lock.authorized) {
                    Task { await lock.requestAuthorization() }
                }
                row("Notifications", "So you hear when the session locks or someone's ready to end.", done: notifications) {
                    Task { notifications = await requestNotifications() }
                }
            }

            Text("What to lock").font(.lsHeading)
            Panel {
                Text("Choose the Social category to lock all social media, or pick apps one by one. Messages and calls keep working.").small()
                Button(lock.chosenCount == 0 ? "Choose apps" : "\(lock.chosenCount) chosen · change") { picking = true }
                    .buttonStyle(SecondaryButtonStyle())
                    .disabled(!lock.authorized)
            }
        } footer: {
            Button("I'm ready") { busy.run { await model.confirmApps() } }
                .buttonStyle(PrimaryButtonStyle())
                .disabled(!lock.authorized || lock.chosenCount == 0 || busy.active)
            Button("Leave session") { busy.run { await model.leave() } }
                .foregroundStyle(Palette.muted)
        }
        .familyActivityPicker(isPresented: $picking, selection: $lock.selection)
        .task {
            let settings = await UNUserNotificationCenter.current().notificationSettings()
            notifications = settings.authorizationStatus == .authorized
        }
    }

    private func row(_ title: String, _ detail: String, done: Bool, fix: @escaping () -> Void) -> some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.lsBody)
                Text(detail).small()
            }
            Spacer(minLength: 12)
            if done {
                Chip(text: "Done", tone: .good)
            } else {
                Button(action: fix) { Chip(text: "Turn on", tone: .action) }
            }
        }
    }
}
