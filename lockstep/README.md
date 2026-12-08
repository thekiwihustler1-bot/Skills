# Lockstep

Lock your social apps together. Everyone in a session (a date night, a group dinner) joins with a code, the host locks every phone at once, and nobody's apps unlock until everyone is ready to end. It works across iPhone and Android, for 2 to 12 people.

Design: [Lockstep design canvas](https://claude.ai/artifact/P1Vf6Fb3WYghDnZGxgwzU3) (16 screens). Screen names in the code ("screen 5", "Shield") refer to it. The look is a coat-check ticket: every person holds a numbered ticket, and locking tears every stub off at once. `DESIGN.md` has the colours, type and components; `PRODUCT.md` says who it's for. Ticket numbers and titles use Sofia Sans Extra Condensed (SIL Open Font License, in `licenses/`); everything else uses the system font.

## What's here

| Folder | What it is | Status |
| --- | --- | --- |
| `server/` | The shared session server: sessions, codes, the release rules, live updates. Node 22 + TypeScript. | Built and tested: 26 tests pass. |
| `android/core/` | Android's server client, data models, lock rules and ticket numbers, in plain Kotlin. | Built and tested on the JVM: 12 tests pass. |
| `android/app/` | The Android app: screens, the lock service and the "app is checked in" screen. Jetpack Compose. | Written, **not yet compiled for Android**: the Android SDK couldn't be downloaded where this was built. The screens type-check against Compose for desktop. |
| `ios/` | The iPhone app and its three Screen Time extensions. SwiftUI, iOS 16+. | Written, **not yet compiled**: needs a Mac with Xcode. The Swift files pass a syntax check. |

Expect a round of compile fixes the first time you open `android/` in Android Studio and `ios/` in Xcode.

## How a session works

1. The host creates a session and gets a 6-digit code. Others join with it from either kind of phone.
2. Each person sets up their own phone and chooses what to lock. Phones never share app names: iPhones can't, so the server only knows how many apps each phone locks.
3. Once everyone is ready, the host locks. Every phone puts up its lock and reports it: `pending`, `on` or `off`. Everyone sees if someone's lock is off.
4. To end, each person releases. Apps unlock only when the last person still in the session releases. A release can be taken back. Released people can nudge the rest; a locked person can answer "not yet".
5. Ways out, all visible to everyone:
   - **Safety release**: every phone unlocks at a set time (6 hours by default) even with no connection.
   - **Emergency unlock** (the host can turn it off): that person's apps unlock and they're out of the session.
6. **Phone stack game** (optional): the first person to use an emergency unlock, or to turn their lock off after it was on, loses and does the stake ("pays the bill").
7. Everyone gets a recap: how long, who lasted, how often locked apps were opened.

The rules live in one file, `server/src/session.ts`. The apps only show what the server says, plus one local check: each phone unlocks on its own at the safety release time.

## Running the server

```sh
cd server
npm install
npm run dev     # http://localhost:8787, restarts on changes
npm test        # 26 tests
npm run build && npm start   # production build
```

Settings: `PORT` (default 8787). Set `TRUST_PROXY=1` behind a load balancer, so the join rate limit (20 tries a minute per address) sees the real address.

Sessions are kept in memory, so restarting the server ends them all. The apps notice and forget the session.

### API

Every call except create, join and health needs `Authorization: Bearer <token>`. The token comes back from create or join and acts for that one person. Errors come back as `{ "error": { "code", "message" } }`.

| Call | Body | Notes |
| --- | --- | --- |
| `POST /sessions` | `name`, `you {name, platform, pushToken?}`, `autoReleaseMinutes?` (15–1440), `emergencyUnlock?`, `game? {stake?}` | Returns `{session, you, token}` |
| `POST /sessions/join` | `code`, `you` | Rate limited |
| `GET /sessions/:id` | | `{session}` |
| `GET /sessions/:id/recap` | | After the session ends |
| `POST /sessions/:id/apps` | `appCount` | "I'm ready" in the lobby |
| `POST /sessions/:id/lock` | | Host only; 2+ people, all ready |
| `POST /sessions/:id/release`, `/take-back`, `/emergency-unlock`, `/leave` | | |
| `POST /sessions/:id/lock-state` | `state: on \| off` | Each phone reports its own lock |
| `POST /sessions/:id/blocked-open` | | Counts for the recap |
| `POST /sessions/:id/nudge` | `memberIds?` | Defaults to everyone still locked |
| `POST /sessions/:id/not-yet` | `minutes?` | |
| `POST /sessions/:id/push-token` | `pushToken` | |
| `GET /sessions/:id/live` | | WebSocket; sends a snapshot on every change |

## Android

Open `android/` in Android Studio (Ladybug or newer) and run the `app` configuration on an emulator or phone with Android 10 or later.

- The emulator reaches your computer's server at `http://10.0.2.2:8787`, the default. For a phone: `./gradlew installDebug -PlockstepServerUrl=https://your-server`.
- Core tests: `./gradlew :core:test`.

How the lock works: a foreground service checks which app is in front twice a second (Usage access) and covers locked apps with Lockstep's own screen (Display over other apps). Setup asks for both, plus the battery exemption Samsung needs to keep the service alive. If a permission is taken away during a session, the phone reports its lock as off. The lock restarts after the phone reboots.

## iPhone

Needs a Mac with Xcode 15 or later, [XcodeGen](https://github.com/yonaskolb/XcodeGen), and a real iPhone: Screen Time doesn't work in the Simulator.

```sh
cd ios
xcodegen generate
open Lockstep.xcodeproj
```

Set your team and your own bundle and app group IDs in `project.yml` and `Shared/SharedState.swift`. Set the server address with the `LOCKSTEP_SERVER_URL` build setting.

The pieces:

| Target | Does |
| --- | --- |
| `Lockstep` | The app. Asks for Screen Time access, lets the person choose apps (the Social category locks all social media), and puts the shields up and down. |
| `ShieldConfiguration` | Draws "Instagram is checked in" over a blocked app. The only part that sees app names. |
| `ShieldAction` | The shield's buttons: close the app, or post a notification that opens Lockstep. |
| `SafetyReleaseMonitor` | Takes the shields down at the safety release time, even if Lockstep isn't running. |

## Limits to know about

- **iPhone locks only while Lockstep is open.** Apple lets an app change its shields only while it runs. Everyone should have Lockstep open when the host locks; anyone who doesn't gets a push ("Open Lockstep to lock your apps") and shows as "Opening Lockstep…" until they do.
- **iPhone unlocking needs a tap.** When everyone releases, iPhones get "Tap to unlock your apps." The safety release unlocks without a tap.
- **App Store:** Apple must approve the Family Controls entitlement before release. Development builds work without it.
- **Google Play** reviews apps that use Usage access and Display over other apps. Explain the shared-lock purpose in the listing and the permissions form.
- **Android 12+** can stop the lock service from starting while Lockstep is in the background. It starts again when Lockstep opens or the phone restarts.
- The iPhone count of tries to open a locked app is a lower bound: iOS can reuse a shield without asking Lockstep again.

## Not built yet

- Sending pushes. The server decides who gets which message (`server/src/push.ts`) but only logs them. It needs an APNs key and a Firebase project, behind the `PushSender` interface. Android also needs Firebase added to get a push token.
- Storage that survives a server restart (a database or Redis behind `SessionStore`).
- App icons, store listings, and real bundle IDs instead of `com.example.lockstep`.
