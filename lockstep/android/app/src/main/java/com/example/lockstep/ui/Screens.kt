package com.example.lockstep.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.lockstep.SessionRepository
import com.example.lockstep.core.LockState
import com.example.lockstep.core.Member
import com.example.lockstep.core.MemberStatus
import com.example.lockstep.core.Platform
import com.example.lockstep.core.Recap
import com.example.lockstep.core.Session
import com.example.lockstep.core.SessionStatus
import com.example.lockstep.core.SocialApps
import com.example.lockstep.lock.Permissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** Picks the screen from the session's state. There is no other navigation. */
@Composable
fun LockstepApp() {
    val session by SessionRepository.session.collectAsStateWithLifecycle()
    val error by SessionRepository.error.collectAsStateWithLifecycle()
    val s = session
    val myId = SessionRepository.auth?.memberId
    val me = if (s != null && myId != null) s.member(myId) else null

    Box(Modifier.fillMaxSize().background(Palette.Ground)) {
        when {
            s == null || me == null -> StartFlow()
            s.status == SessionStatus.ENDED -> RecapScreen(s, me)
            s.status == SessionStatus.LOBBY && me.status == MemberStatus.JOINED -> SetupScreen(s)
            s.status == SessionStatus.LOBBY -> LobbyScreen(s, me)
            else -> SessionScreen(s, me)
        }
    }

    // A saved session that no longer lists this phone: forget it.
    if (s != null && myId != null && me == null) LaunchedEffect(s.id) { SessionRepository.finish() }

    error?.let { message ->
        AlertDialog(
            onDismissRequest = SessionRepository::clearError,
            confirmButton = { TextButton(onClick = SessionRepository::clearError) { Text("OK") } },
            text = { Text(message) },
            containerColor = Palette.Surface,
        )
    }
}

// ---------- Shared layout ----------

@Composable
private fun Screen(
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 24.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
        if (footer != null) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                content = footer,
            )
        }
    }
}

/** Runs one server call at a time and says when one is in flight, so buttons can't be double-tapped. */
private class Busy(private val scope: CoroutineScope) {
    var active by mutableStateOf(false)
        private set

    fun run(block: suspend () -> Unit) {
        if (active) return
        scope.launch {
            active = true
            try {
                block()
            } finally {
                active = false
            }
        }
    }
}

@Composable
private fun rememberBusy(): Busy {
    val scope = rememberCoroutineScope()
    return remember { Busy(scope) }
}

/** Server time, ticking, so durations agree across phones whose clocks differ. */
@Composable
private fun serverNow(everyMillis: Long = 30_000): Long {
    val now by produceState(System.currentTimeMillis() + SessionRepository.clockOffsetMillis) {
        while (true) {
            delay(everyMillis)
            value = System.currentTimeMillis() + SessionRepository.clockOffsetMillis
        }
    }
    return now
}

/** Increments each time the screen comes back, e.g. from Settings, so permission checks re-run. */
@Composable
private fun resumeCount(): Int {
    var count by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { count++ }
    return count
}

@Composable
private fun Field(label: String, value: String, onChange: (String) -> Unit, numbers: Boolean = false) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = if (numbers) KeyboardType.Number else KeyboardType.Text),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = Type.Body)
            Text(detail, style = Type.Small)
        }
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.Amber, checkedThumbColor = Palette.OnAmber),
        )
    }
}

@Composable
private fun Choices(options: List<Pair<Int, String>>, selected: Int, onSelect: (Int) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { (value, label) ->
            Box(Modifier.clickable { onSelect(value) }) {
                Chip(label, if (value == selected) Tone.Action else Tone.Neutral)
            }
        }
    }
}

private fun platformName(p: Platform) = if (p == Platform.IOS) "iPhone" else "Android"

/** "Jordan", "Jordan and Sam", "Jordan, Sam and Chris". */
fun nameList(names: List<String>): String = when (names.size) {
    0 -> ""
    1 -> names[0]
    else -> names.dropLast(1).joinToString(", ") + " and " + names.last()
}

fun duration(ms: Long): String {
    val minutes = (ms / 60_000).coerceAtLeast(0)
    val h = minutes / 60
    val m = minutes % 60
    return when {
        h == 0L -> "${m}m"
        m == 0L -> "${h}h"
        else -> "${h}h ${m}m"
    }
}

private fun localTime(serverMillis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(serverMillis - SessionRepository.clockOffsetMillis))

@Composable
private fun MemberRow(member: Member, isMe: Boolean, chip: @Composable () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(if (isMe) "${member.name} (you)" else member.name, style = Type.Body)
            Text(platformName(member.platform) + if (member.isHost) " · host" else "", style = Type.Small)
        }
        chip()
    }
}

// ---------- Start: Main, Create, Join ----------

private enum class Start { Home, Create, Join }

@Composable
private fun StartFlow() {
    var step by rememberSaveable { mutableStateOf(Start.Home) }
    BackHandler(enabled = step != Start.Home) { step = Start.Home }
    when (step) {
        Start.Home -> HomeScreen(onCreate = { step = Start.Create }, onJoin = { step = Start.Join })
        Start.Create -> CreateScreen()
        Start.Join -> JoinScreen()
    }
}

@Composable
private fun HomeScreen(onCreate: () -> Unit, onJoin: () -> Unit) {
    Screen(footer = {
        PrimaryButton("Start a session", onCreate)
        SecondaryButton("Join with a code", onJoin)
    }) {
        Spacer(Modifier.height(32.dp))
        Text("Lockstep", style = Type.Title)
        Text("Lock your social apps together. Nobody unlocks until everyone's ready.", style = Type.Body)
        Spacer(Modifier.height(8.dp))
        Panel {
            Step("1", "Everyone joins with a code", "iPhone and Android, up to 12 people.")
            Step("2", "Lock together", "Social apps lock on every phone at once.")
            Step("3", "Release together", "Apps unlock when the last person is ready to end.")
        }
    }
}

@Composable
private fun Step(number: String, title: String, detail: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Chip(number, Tone.Good)
        Column {
            Text(title, style = Type.Body)
            Text(detail, style = Type.Small)
        }
    }
}

private val SafetyOptions = listOf(120 to "2h", 240 to "4h", 360 to "6h", 720 to "12h")
private val Occasions = listOf("Date night", "Dinner", "Family time", "Study")

@Composable
private fun CreateScreen() {
    var name by rememberSaveable { mutableStateOf("Date night") }
    var yourName by rememberSaveable { mutableStateOf(SessionRepository.savedName) }
    var safety by rememberSaveable { mutableIntStateOf(360) }
    var emergency by rememberSaveable { mutableStateOf(true) }
    var game by rememberSaveable { mutableStateOf(false) }
    var stake by rememberSaveable { mutableStateOf("pays the bill") }
    val busy = rememberBusy()

    Screen(footer = {
        PrimaryButton(
            if (busy.active) "Creating…" else "Create session",
            onClick = { busy.run { SessionRepository.create(name, yourName, safety, emergency, if (game) stake else null) } },
            enabled = name.isNotBlank() && yourName.isNotBlank() && !busy.active,
        )
    }) {
        Text("New session", style = Type.Title)
        Field("What's the occasion?", name, { name = it.take(60) })
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Occasions.forEach { o -> Box(Modifier.clickable { name = o }) { Chip(o, if (o == name) Tone.Action else Tone.Neutral) } }
        }
        Field("Your name", yourName, { yourName = it.take(30) })

        Text("SAFETY RELEASE", style = Type.Label)
        Choices(SafetyOptions, safety) { safety = it }
        Text("Everyone's apps unlock after this long, no matter what.", style = Type.Small)

        HorizontalDivider(color = Palette.Border)
        SwitchRow("Emergency unlock", "Anyone can leave early. Everyone sees who did.", emergency) { emergency = it }
        SwitchRow("Phone stack game", "The first to unlock loses.", game) { game = it }
        if (game) Field("The first to unlock…", stake, { stake = it.take(40) })
    }
}

@Composable
private fun JoinScreen() {
    var code by rememberSaveable { mutableStateOf("") }
    var yourName by rememberSaveable { mutableStateOf(SessionRepository.savedName) }
    val busy = rememberBusy()

    Screen(footer = {
        PrimaryButton(
            if (busy.active) "Joining…" else "Join",
            onClick = { busy.run { SessionRepository.join(code, yourName) } },
            enabled = code.length == 6 && yourName.isNotBlank() && !busy.active,
        )
    }) {
        Text("Join a session", style = Type.Title)
        Text("Ask the host for the 6-digit code on their screen. It works between iPhone and Android.", style = Type.Body)
        Field("Code", code, { code = it.filter(Char::isDigit).take(6) }, numbers = true)
        Field("Your name", yourName, { yourName = it.take(30) })
    }
}

// ---------- Android setup ----------

@Composable
private fun SetupScreen(s: Session) {
    val context = LocalContext.current
    val resumes = resumeCount()
    val usage = remember(resumes) { Permissions.hasUsageAccess(context) }
    val overlay = remember(resumes) { Permissions.canDrawOverlays(context) }
    val battery = remember(resumes) { Permissions.ignoresBatteryOptimizations(context) }
    var notifications by remember(resumes) { mutableStateOf(hasNotificationPermission(context)) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifications = it }

    val installed = remember { Permissions.installedSocialApps(context) }
    var chosen by rememberSaveable { mutableStateOf(installed.map { it.packageName }) }
    val busy = rememberBusy()

    Screen(footer = {
        PrimaryButton(
            "I'm ready",
            onClick = {
                // With none of the apps installed, lock the whole list in case one is installed during the session.
                val packages = if (installed.isEmpty()) SocialApps.known.map { it.packageName }.toSet() else chosen.toSet()
                busy.run { SessionRepository.confirmApps(packages) }
            },
            enabled = usage && overlay && (installed.isEmpty() || chosen.isNotEmpty()) && !busy.active,
        )
        QuietButton("Leave session", { busy.run { SessionRepository.leave() } })
    }) {
        Text(s.name.uppercase(), style = Type.Label)
        Text("Set up the lock", style = Type.Title)
        Text("Android needs these before Lockstep can lock your apps. You only do this once.", style = Type.Body)

        Panel {
            Permission("Usage access", "So Lockstep can see when a locked app opens.", usage) {
                context.startActivity(Permissions.usageAccessIntent())
            }
            Permission("Display over other apps", "So Lockstep can cover a locked app.", overlay) {
                context.startActivity(Permissions.overlayIntent(context))
            }
            Permission(
                "Battery: Unrestricted",
                "Recommended. Stops Samsung and other phones from switching the lock off. Open Battery, then Unrestricted.",
                battery,
            ) { context.startActivity(Permissions.batteryIntent(context)) }
            if (Build.VERSION.SDK_INT >= 33) {
                Permission("Notifications", "So you hear when someone's ready to end.", notifications) {
                    askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }

        if (installed.isEmpty()) {
            Banner("None of the usual social apps are on this phone. Lockstep will lock them all if one gets installed.", Tone.Good)
        } else {
            Text("Your ${installed.size} apps · all social media", style = Type.Heading)
            Panel {
                installed.forEach { app ->
                    val on = app.packageName in chosen
                    Row(
                        Modifier.fillMaxWidth().clickable {
                            chosen = if (on) chosen - app.packageName else chosen + app.packageName
                        },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(app.label, style = Type.Body, modifier = Modifier.weight(1f))
                        Checkbox(
                            checked = on,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = Palette.Amber, checkmarkColor = Palette.OnAmber),
                        )
                    }
                }
            }
            Text("Messages and calls keep working.", style = Type.Small)
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

@Composable
private fun Permission(title: String, detail: String, granted: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = Type.Body)
            Text(detail, style = Type.Small)
        }
        if (granted) {
            Chip("Done", Tone.Good)
        } else {
            Box(Modifier.clickable(onClick = onFix)) { Chip("Turn on", Tone.Action) }
        }
    }
}

// ---------- Lobby ----------

@Composable
private fun LobbyScreen(s: Session, me: Member) {
    val context = LocalContext.current
    val busy = rememberBusy()
    val host = s.members.firstOrNull { it.isHost }
    val notReady = s.members.filter { it.status != MemberStatus.READY }
    val canLock = s.members.size >= 2 && notReady.isEmpty()

    Screen(footer = {
        if (me.isHost) {
            when {
                s.members.size < 2 -> Text("Share the code. You need at least one more person.", style = Type.Small)
                notReady.isNotEmpty() -> Text("Waiting for ${nameList(notReady.map { it.name })} to finish setting up.", style = Type.Small)
                s.members.any { it.platform == Platform.IOS } ->
                    Text("iPhones lock when Lockstep is open on them, so ask everyone to keep it open now.", style = Type.Small)
            }
            PrimaryButton(if (busy.active) "Locking…" else "Lock everyone's apps", { busy.run { SessionRepository.lock() } }, enabled = canLock && !busy.active)
            QuietButton("Cancel session", { busy.run { SessionRepository.leave() } })
        } else {
            Text("Waiting for ${host?.name ?: "the host"} to lock everyone's apps. Keep Lockstep open.", style = Type.Small)
            QuietButton("Leave session", { busy.run { SessionRepository.leave() } })
        }
    }) {
        Text("LOBBY", style = Type.Label)
        Text(s.name, style = Type.Title)

        Panel {
            Text("JOIN CODE", style = Type.Label)
            Text(s.code.chunked(3).joinToString(" "), style = Type.Code)
            Text("Anyone with an iPhone or Android phone can join.", style = Type.Small)
            SecondaryButton("Share code", {
                val text = "Join my Lockstep session \"${s.name}\" with code ${s.code}"
                context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
            })
        }

        Text("People · ${s.members.size} of 12", style = Type.Heading)
        Panel {
            s.members.forEach { m ->
                MemberRow(m, m.id == me.id) {
                    if (m.status == MemberStatus.READY) Chip("Ready · ${m.appCount ?: 0} apps", Tone.Good) else Chip("Setting up")
                }
            }
        }

        Panel {
            Text(s.autoReleaseMinutes?.let { "Safety release after ${duration(it * 60_000L)}" } ?: "No safety release", style = Type.Body)
            Text(if (s.emergencyUnlock) "Emergency unlock is on" else "Emergency unlock is off", style = Type.Body)
            s.game?.let { Text("Phone stack: the first to unlock ${it.stake}", style = Type.Body) }
        }
    }
}

// ---------- Locked session ----------

@Composable
private fun SessionScreen(s: Session, me: Member) {
    val context = LocalContext.current
    val busy = rememberBusy()
    val now = serverNow()
    val resumes = resumeCount()
    val lockWorks = remember(resumes) { Permissions.canLock(context) }
    var confirmUnlock by remember { mutableStateOf(false) }

    val inSession = s.members.filter { it.status != MemberStatus.OUT }
    val released = inSession.filter { it.status == MemberStatus.RELEASED }
    val waitingOn = inSession.filter { it.status == MemberStatus.LOCKED }
    val othersReleased = released.filter { it.id != me.id }
    val stake = s.game?.stake
    val brokenBy = s.game?.brokenBy?.let { s.member(it) }

    Screen(footer = {
        when (me.status) {
            MemberStatus.LOCKED -> {
                if (othersReleased.isNotEmpty()) {
                    PrimaryButton("I'm ready too", { busy.run { SessionRepository.release() } }, enabled = !busy.active)
                    SecondaryButton("Not yet · 30 more minutes", { busy.run { SessionRepository.notYet(30) } }, enabled = !busy.active)
                } else {
                    PrimaryButton("I'm ready to end", { busy.run { SessionRepository.release() } }, enabled = !busy.active)
                }
            }
            MemberStatus.RELEASED -> {
                PrimaryButton("Nudge them", { busy.run { SessionRepository.nudge() } }, enabled = !busy.active)
                SecondaryButton("Take it back", { busy.run { SessionRepository.takeBack() } }, enabled = !busy.active)
            }
            else -> Unit
        }
        if (s.emergencyUnlock && me.status != MemberStatus.OUT) {
            QuietButton("Emergency unlock", { confirmUnlock = true }, color = Palette.Coral)
        }
    }) {
        Text("LOCKED · ${duration(now - (s.lockedAt ?: now))}", style = Type.Label)
        Text(s.name, style = Type.Title)

        if (brokenBy != null && stake != null) {
            val who = if (brokenBy.id == me.id) "You broke the stack. You're the one who $stake." else "${brokenBy.name} broke the stack, so ${brokenBy.name} $stake."
            Banner(who)
        } else if (stake != null) {
            Banner("Phone stack is on: the first to unlock $stake.", Tone.Good)
        }

        if (!lockWorks && me.status != MemberStatus.OUT) {
            Banner(
                "Your lock is off: Lockstep lost a permission. Everyone in the session can see this.",
                action = "Turn it back on",
                onAction = {
                    val intent = if (!Permissions.hasUsageAccess(context)) Permissions.usageAccessIntent() else Permissions.overlayIntent(context)
                    context.startActivity(intent)
                },
            )
        }
        s.members.filter { it.id != me.id && it.status != MemberStatus.OUT && it.lock == LockState.OFF }.forEach {
            Banner("${it.name}'s lock is off. Their apps aren't locked right now.")
        }

        when (me.status) {
            MemberStatus.LOCKED -> if (othersReleased.isNotEmpty()) {
                val verb = if (othersReleased.size == 1) "is" else "are"
                Banner("${nameList(othersReleased.map { it.name })} $verb ready to end.", Tone.Good)
            } else {
                Text("Everyone stays locked until all ${inSession.size} of you are ready to end.", style = Type.Body)
            }
            MemberStatus.RELEASED -> {
                val others = waitingOn.map { it.name }
                Text("You're ready to end. Waiting on ${nameList(others)}.", style = Type.Body)
            }
            MemberStatus.OUT -> Text("You unlocked early. The session goes on for the others, and you'll see the recap when it ends.", style = Type.Body)
            else -> Unit
        }

        Text("Everyone · ${released.size} of ${inSession.size} ready to end", style = Type.Heading)
        Panel {
            s.members.forEach { m ->
                MemberRow(m, m.id == me.id) {
                    when {
                        m.status == MemberStatus.OUT -> Chip("Left early", Tone.Warn)
                        m.lock == LockState.OFF -> Chip("Lock off", Tone.Warn)
                        m.status == MemberStatus.RELEASED -> Chip("Ready to end", Tone.Good)
                        m.lock == LockState.PENDING && m.platform == Platform.IOS -> Chip("Opening Lockstep…")
                        else -> Chip("Locked")
                    }
                }
            }
        }

        s.autoReleaseAt?.let {
            Text("Safety release: everyone unlocks at ${localTime(it)} no matter what.", style = Type.Small)
        }
    }

    if (confirmUnlock) {
        val warning = if (stake != null && brokenBy == null) "\n\nYou'll lose the phone stack: you'll be the one who $stake." else ""
        AlertDialog(
            onDismissRequest = { confirmUnlock = false },
            title = { Text("Unlock your apps now?") },
            text = { Text("Your apps unlock right away and you leave the session. Everyone sees that you left early.$warning") },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnlock = false
                    busy.run { SessionRepository.emergencyUnlock() }
                }) { Text("Unlock now", color = Palette.Coral) }
            },
            dismissButton = { TextButton(onClick = { confirmUnlock = false }) { Text("Stay locked") } },
            containerColor = Palette.Surface,
        )
    }
}

// ---------- Recap ----------

@Composable
private fun RecapScreen(s: Session, me: Member) {
    val recap by produceState<Recap?>(null, s.id) {
        if (s.endReason != "cancelled") value = SessionRepository.recap()
    }

    Screen(footer = { PrimaryButton("Done", SessionRepository::finish) }) {
        val (label, title) = when (s.endReason) {
            "everyone_released" -> "COMPLETE" to "You did it"
            "auto_release" -> "SAFETY RELEASE" to "Time's up"
            "everyone_out" -> "ENDED" to "Everyone left early"
            "cancelled" -> "CANCELLED" to "Session cancelled"
            else -> "ENDED" to "Session over"
        }
        Text(label, style = Type.Label)
        Text(title, style = Type.Title)
        Text("Your apps are unlocked.", style = Type.Body)

        val r = recap
        if (s.endReason == "cancelled") {
            Text("${if (me.isHost) "You" else "The host"} cancelled ${s.name} before it locked.", style = Type.Body)
        } else if (r == null) {
            Text("Loading the recap…", style = Type.Small)
        } else {
            val st = r.stack
            if (st != null) {
                val text = if (st.loserId == me.id) "You broke the stack. You're the one who ${st.stake}." else "${st.loserName} broke the stack: ${st.loserName} ${st.stake}."
                Banner(text)
            } else if (s.game != null) {
                Banner("Nobody broke the stack.", Tone.Good)
            }
            Panel {
                Stat(duration(r.durationMs), "locked together")
                Stat("${r.lastedToEnd} of ${r.people}", "lasted to the end")
                Stat("${r.blockedOpens}", if (r.blockedOpens == 1) "try to open a locked app" else "tries to open a locked app")
            }
            r.mostTries?.let { Text("Most tries: ${it.name} (${it.count})", style = Type.Body) }
            if (r.zeroTries.isNotEmpty()) Text("Didn't even try: ${nameList(r.zeroTries)}", style = Type.Body)
        }
    }
}

@Composable
private fun Stat(value: String, label: String) {
    Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(value, style = Type.Heading)
        Text(label, style = Type.Small, modifier = Modifier.padding(bottom = 2.dp))
    }
}
