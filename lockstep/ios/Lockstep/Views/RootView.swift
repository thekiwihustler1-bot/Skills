import SwiftUI

/// Picks the screen from the session's state. There is no other navigation.
struct RootView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        Group {
            if let session = model.session, let me = model.me {
                switch session.status {
                case .ended: RecapView(session: session, me: me)
                case .lobby where me.status == .joined: SetupView(session: session)
                case .lobby: LobbyView(session: session, me: me)
                case .locked: SessionView(session: session, me: me)
                }
            } else {
                StartView()
            }
        }
        .alert(
            "Lockstep",
            isPresented: Binding(get: { model.error != nil }, set: { if !$0 { model.error = nil } }),
            actions: { Button("OK") { model.error = nil } },
            message: { Text(model.error ?? "") }
        )
    }
}

/// Runs one server call at a time, so buttons can't be double-tapped.
@MainActor
final class Busy: ObservableObject {
    @Published private(set) var active = false

    func run(_ work: @escaping () async -> Void) {
        guard !active else { return }
        active = true
        Task {
            await work()
            active = false
        }
    }
}

// MARK: - Main, Create, Join

private enum StartStep { case home, create, join }

struct StartView: View {
    @State private var step = StartStep.home

    var body: some View {
        switch step {
        case .home: HomeView(onCreate: { step = .create }, onJoin: { step = .join })
        case .create: CreateView(onBack: { step = .home })
        case .join: JoinView(onBack: { step = .home })
        }
    }
}

private struct HomeView: View {
    let onCreate: () -> Void
    let onJoin: () -> Void

    var body: some View {
        Screen {
            Spacer(minLength: 32)
            Text("Lockstep").font(.lsTitle)
            Text("Lock your social apps together. Nobody unlocks until everyone's ready.").font(.lsBody)
            Panel {
                step("1", "Everyone joins with a code", "iPhone and Android, up to 12 people.")
                step("2", "Lock together", "Social apps lock on every phone at once.")
                step("3", "Release together", "Apps unlock when the last person is ready to end.")
            }
        } footer: {
            Button("Start a session", action: onCreate).buttonStyle(PrimaryButtonStyle())
            Button("Join with a code", action: onJoin).buttonStyle(SecondaryButtonStyle())
        }
    }

    private func step(_ number: String, _ title: String, _ detail: String) -> some View {
        HStack(alignment: .top, spacing: 12) {
            Chip(text: number, tone: .good)
            VStack(alignment: .leading, spacing: 2) {
                Text(title).font(.lsBody)
                Text(detail).small()
            }
        }
    }
}

private struct SafetyOption: Hashable {
    let minutes: Int
    let label: String
}

private let safetyOptions = [SafetyOption(minutes: 120, label: "2h"), SafetyOption(minutes: 240, label: "4h"),
                             SafetyOption(minutes: 360, label: "6h"), SafetyOption(minutes: 720, label: "12h")]
private let occasions = ["Date night", "Dinner", "Family time", "Study"]

private struct CreateView: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var busy = Busy()
    let onBack: () -> Void

    @State private var name = "Date night"
    @State private var yourName = ""
    @State private var safety = 360
    @State private var emergency = true
    @State private var game = false
    @State private var stake = "pays the bill"

    var body: some View {
        Screen {
            backButton(onBack)
            Text("New session").font(.lsTitle)
            field("What's the occasion?", $name)
            ScrollView(.horizontal, showsIndicators: false) {
                HStack(spacing: 8) {
                    ForEach(occasions, id: \.self) { o in
                        Button { name = o } label: { Chip(text: o, tone: o == name ? .action : .neutral) }
                    }
                }
            }
            field("Your name", $yourName)

            Text("SAFETY RELEASE").label()
            HStack(spacing: 8) {
                ForEach(safetyOptions, id: \.self) { option in
                    Button { safety = option.minutes } label: { Chip(text: option.label, tone: option.minutes == safety ? .action : .neutral) }
                }
            }
            Text("Everyone's apps unlock after this long, no matter what.").small()

            Divider().overlay(Palette.border)
            toggle("Emergency unlock", "Anyone can leave early. Everyone sees who did.", $emergency)
            toggle("Phone stack game", "The first to unlock loses.", $game)
            if game { field("The first to unlock…", $stake) }
        } footer: {
            Button(busy.active ? "Creating…" : "Create session") {
                busy.run { await model.create(name: name, yourName: yourName, autoReleaseMinutes: safety, emergencyUnlock: emergency, stake: game ? stake : nil) }
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(name.trimmingCharacters(in: .whitespaces).isEmpty || yourName.trimmingCharacters(in: .whitespaces).isEmpty || busy.active)
        }
        .onAppear { if yourName.isEmpty { yourName = model.savedName } }
    }
}

private struct JoinView: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var busy = Busy()
    let onBack: () -> Void

    @State private var code = ""
    @State private var yourName = ""

    var body: some View {
        Screen {
            backButton(onBack)
            Text("Join a session").font(.lsTitle)
            Text("Ask the host for the 6-digit code on their screen. It works between iPhone and Android.").font(.lsBody)
            field("Code", $code)
                .keyboardType(.numberPad)
                .onChange(of: code) { value in
                    let digits = String(value.filter(\.isNumber).prefix(6))
                    if digits != value { code = digits }
                }
            field("Your name", $yourName)
        } footer: {
            Button(busy.active ? "Joining…" : "Join") {
                busy.run { await model.join(code: code, yourName: yourName) }
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(code.count != 6 || yourName.trimmingCharacters(in: .whitespaces).isEmpty || busy.active)
        }
        .onAppear { if yourName.isEmpty { yourName = model.savedName } }
    }
}

// MARK: - Shared pieces

func backButton(_ action: @escaping () -> Void) -> some View {
    Button(action: action) { Label("Back", systemImage: "chevron.left").font(.lsBody) }
        .foregroundStyle(Palette.muted)
}

func field(_ title: String, _ text: Binding<String>) -> some View {
    VStack(alignment: .leading, spacing: 6) {
        Text(title).small()
        TextField("", text: text)
            .font(.lsBody)
            .padding(14)
            .background(Palette.surface, in: RoundedRectangle(cornerRadius: 12))
            .overlay(RoundedRectangle(cornerRadius: 12).stroke(Palette.border))
    }
}

func toggle(_ title: String, _ detail: String, _ isOn: Binding<Bool>) -> some View {
    Toggle(isOn: isOn) {
        VStack(alignment: .leading, spacing: 2) {
            Text(title).font(.lsBody)
            Text(detail).small()
        }
    }
    .tint(Palette.amber)
}

struct MemberRow<Trailing: View>: View {
    let member: Member
    let isMe: Bool
    @ViewBuilder var trailing: Trailing

    var body: some View {
        HStack {
            VStack(alignment: .leading, spacing: 2) {
                Text(isMe ? "\(member.name) (you)" : member.name).font(.lsBody)
                Text(platformName(member.platform) + (member.isHost ? " · host" : "")).small()
            }
            Spacer()
            trailing
        }
    }
}
