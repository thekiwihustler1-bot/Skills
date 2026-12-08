import SwiftUI

/// Picks the screen from the session's state. There is no other navigation.
struct RootView: View {
    @EnvironmentObject private var model: AppModel

    var body: some View {
        Group {
            if let session = model.session, let me = model.me {
                switch session.status {
                case .ended: RecapView(session: session, me: me)
                case .lobby where me.status == .joined: SetupView(session: session, me: me)
                case .lobby: LobbyView(session: session, me: me)
                case .locked:
                    // Arriving within a few seconds of the lock: the stubs tear off as the screen appears.
                    SessionView(session: session, me: me, lockedRecently: model.nowMs - (session.lockedAt ?? 0) < 10_000)
                }
            } else {
                StartView()
            }
        }
        .tint(Palette.ticket)
        .alert(
            "Something went wrong",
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

// MARK: - Home, Create, Join

private enum StartRoute: Hashable {
    case create(occasion: String)
    case join
}

private let occasions: [(name: String, detail: String)] = [
    ("Date night", "2 people"),
    ("Dinner with friends", "Up to 12"),
    ("Family time", "At home"),
    ("Study hall", "Heads down"),
]

struct StartView: View {
    @State private var path: [StartRoute] = []

    var body: some View {
        NavigationStack(path: $path) {
            HomeView(onCreate: { path.append(.create(occasion: $0)) }, onJoin: { path.append(.join) })
                .navigationTitle("Home")
                .toolbar(.hidden, for: .navigationBar)
                .navigationDestination(for: StartRoute.self) { route in
                    switch route {
                    case .create(let occasion): CreateView(occasion: occasion)
                    case .join: JoinView()
                    }
                }
        }
    }
}

private struct HomeView: View {
    let onCreate: (String) -> Void
    let onJoin: () -> Void

    var body: some View {
        Screen {
            VStack(alignment: .leading, spacing: 10) {
                ScreenTitle("Phones down")
                Text("Lock the social apps on every phone at the table. They come back only when everyone says so.")
                    .font(.body)
                    .foregroundStyle(Palette.muted)
                    .fixedSize(horizontal: false, vertical: true)
            }
            .padding(.top, 24)

            Text("Start from")
                .font(.title3.weight(.semibold))
                .accessibilityAddTraits(.isHeader)
                .padding(.top, 8)
            RowGroup {
                ForEach(Array(occasions.enumerated()), id: \.offset) { i, occasion in
                    if i > 0 { RowDivider() }
                    Button { onCreate(occasion.name) } label: {
                        ListRow(title: occasion.name) {
                            HStack(spacing: 8) {
                                Text(occasion.detail).font(.subheadline).foregroundStyle(Palette.muted)
                                Image(systemName: "chevron.right")
                                    .font(.footnote.weight(.semibold))
                                    .foregroundStyle(Palette.outline)
                                    .accessibilityHidden(true)
                            }
                        }
                    }
                    .buttonStyle(RowButtonStyle())
                }
            }
        } footer: {
            Button("Start a session") { onCreate("Date night") }.buttonStyle(PrimaryButtonStyle())
            Button("Join with a code", action: onJoin).buttonStyle(SecondaryButtonStyle())
        }
    }
}

private let safetyOptions = [(minutes: 120, label: "2 hours"), (minutes: 240, label: "4 hours"),
                             (minutes: 360, label: "6 hours"), (minutes: 720, label: "12 hours")]
private let stakes = ["pays the bill", "buys dessert", "washes up"]

/// A native grouped form on the ground colour.
private struct LockstepForm<Content: View, Footer: View>: View {
    @ViewBuilder var content: Content
    @ViewBuilder var footer: Footer

    var body: some View {
        Form { content }
            .scrollContentBackground(.hidden)
            .scrollDismissesKeyboard(.interactively)
            .background(Palette.ground.ignoresSafeArea())
            .foregroundStyle(Palette.cream)
            .safeAreaInset(edge: .bottom, spacing: 0) {
                VStack(spacing: 10) { footer }
                    .padding(.horizontal, 20)
                    .padding(.vertical, 12)
                    .background(Palette.ground)
            }
    }
}

private struct FormSection<Content: View>: View {
    let title: String
    var note: String?
    @ViewBuilder var content: Content

    var body: some View {
        Section {
            Group { content }
                .listRowBackground(Palette.surface)
                .listRowSeparatorTint(Palette.hairline)
        } header: {
            Text(title).textCase(nil).font(.footnote).foregroundStyle(Palette.muted)
        } footer: {
            if let note { Text(note).font(.footnote).foregroundStyle(Palette.muted) }
        }
    }
}

/// A form row's title with a line of explanation under it.
private struct FormLabel: View {
    let title: String
    let detail: String

    var body: some View {
        VStack(alignment: .leading, spacing: 2) {
            Text(title)
            Text(detail).font(.subheadline).foregroundStyle(Palette.muted)
        }
        .padding(.vertical, 2)
    }
}

private struct CreateView: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var busy = Busy()

    @State private var name: String
    @State private var yourName = ""
    @State private var safety = 360
    @State private var emergency = true
    @State private var game = false
    @State private var stake = stakes[0]

    init(occasion: String) {
        _name = State(initialValue: occasion)
    }

    private var canCreate: Bool {
        !name.trimmingCharacters(in: .whitespaces).isEmpty && !yourName.trimmingCharacters(in: .whitespaces).isEmpty && !busy.active
    }

    var body: some View {
        LockstepForm {
            FormSection(title: "Session name") {
                TextField("Date night", text: $name).textInputAutocapitalization(.words)
            }
            FormSection(title: "Your name", note: "The others see this on your ticket.") {
                TextField("Your name", text: $yourName)
                    .textContentType(.givenName)
                    .textInputAutocapitalization(.words)
            }
            FormSection(title: "How it ends", note: "Can't be changed once phones lock.") {
                FormLabel(title: "Everyone hands back their ticket", detail: "Nobody unlocks until the last one is back")
                Picker(selection: $safety) {
                    ForEach(safetyOptions, id: \.minutes) { Text($0.label).tag($0.minutes) }
                } label: {
                    FormLabel(title: "Safety release", detail: "Everyone's apps unlock after this long, no matter what.")
                }
                .pickerStyle(.navigationLink)
                Toggle(isOn: $emergency) {
                    FormLabel(title: "Emergency unlock", detail: emergency ? "Allowed. Everyone gets alerted." : "Off. Nobody can leave early.")
                }
                .tint(Palette.ticket)
            }
            FormSection(
                title: "Optional",
                note: game ? "Emergency unlocks and turning the lock off both count. Trying to open a locked app doesn't." : nil
            ) {
                Toggle(isOn: $game) {
                    FormLabel(title: "Phone stack game", detail: "The first person to unlock loses")
                }
                .tint(Palette.ticket)
                if game {
                    Picker("The loser", selection: $stake) {
                        ForEach(stakes, id: \.self) { Text($0.prefix(1).uppercased() + $0.dropFirst()).tag($0) }
                    }
                    .pickerStyle(.menu)
                }
            }
        } footer: {
            Button(busy.active ? "Creating…" : "Create and invite") {
                busy.run {
                    await model.create(name: name, yourName: yourName, autoReleaseMinutes: safety, emergencyUnlock: emergency, stake: game ? stake : nil)
                }
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(!canCreate)
        }
        .navigationTitle("New session")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear { if yourName.isEmpty { yourName = model.savedName } }
    }
}

private struct JoinView: View {
    @EnvironmentObject private var model: AppModel
    @StateObject private var busy = Busy()
    @State private var code = ""
    @State private var yourName = ""
    @FocusState private var codeFocused: Bool

    var body: some View {
        LockstepForm {
            FormSection(title: "Code", note: "Ask for the 6-digit code on their screen. iPhones and Android phones can share a session.") {
                TextField("000 000", text: $code)
                    .font(.lsCode)
                    .tracking(2)
                    .keyboardType(.numberPad)
                    .focused($codeFocused)
                    .onChange(of: code) { value in
                        let digits = String(value.filter(\.isNumber).prefix(6))
                        if digits != value { code = digits }
                    }
            }
            FormSection(title: "Your name", note: "The others see this on your ticket.") {
                TextField("Your name", text: $yourName)
                    .textContentType(.givenName)
                    .textInputAutocapitalization(.words)
            }
        } footer: {
            Button(busy.active ? "Joining…" : "Join") {
                busy.run { await model.join(code: code, yourName: yourName) }
            }
            .buttonStyle(PrimaryButtonStyle())
            .disabled(code.count != 6 || yourName.trimmingCharacters(in: .whitespaces).isEmpty || busy.active)
        }
        .navigationTitle("Join a session")
        .navigationBarTitleDisplayMode(.inline)
        .onAppear {
            if yourName.isEmpty { yourName = model.savedName }
            codeFocused = true
        }
    }
}
