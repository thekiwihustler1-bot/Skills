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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
import com.example.lockstep.core.Tickets
import com.example.lockstep.lock.Permissions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

/** A list of rows for [Group]. */
private typealias Rows = List<@Composable () -> Unit>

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
            s.status == SessionStatus.LOBBY && me.status == MemberStatus.JOINED -> SetupScreen(s, me)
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
        )
    }
}

// ---------- Shared layout ----------

@Composable
private fun Screen(
    topBar: (@Composable () -> Unit)? = null,
    footer: (@Composable ColumnScope.() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
        topBar?.invoke()
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, top = if (topBar == null) 24.dp else 4.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
            content = content,
        )
        if (footer != null) {
            Column(
                Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = footer,
            )
        }
    }
}

/** Material's small top app bar. [Screen] already pads for the status bar, so the bar takes no insets. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TopBar(title: String, onBack: (() -> Unit)? = null) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
            if (onBack != null) {
                IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back") }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = Palette.Ground,
            titleContentColor = Palette.Cream,
            navigationIconContentColor = Palette.Cream,
        ),
        windowInsets = WindowInsets(0, 0, 0, 0),
    )
}

@Composable
private fun Title(text: String) {
    Text(text, style = Type.Display, modifier = Modifier.semantics { heading() })
}

@Composable
private fun Headline(title: String, detail: String? = null) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, style = Type.Headline, modifier = Modifier.semantics { heading() })
        if (detail != null) Text(detail, style = Type.Muted)
    }
}

@Composable
private fun Caption(text: String) {
    Text(text, style = Type.Caption, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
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
private fun Field(label: String, value: String, onChange: (String) -> Unit, numbers: Boolean = false, style: TextStyle = Type.Body) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        textStyle = style,
        keyboardOptions = KeyboardOptions(keyboardType = if (numbers) KeyboardType.Number else KeyboardType.Text),
        colors = OutlinedTextFieldDefaults.colors(cursorColor = Palette.Ticket),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun SwitchRow(title: String, detail: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListRow(title, detail, onClick = { onChange(!checked) }) {
        Switch(
            checked = checked,
            onCheckedChange = onChange,
            colors = SwitchDefaults.colors(checkedTrackColor = Palette.Ticket, checkedThumbColor = Palette.Ink),
        )
    }
}

/** Material's single-choice segmented buttons, in the ticket tint. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> Segmented(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit) {
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        options.forEachIndexed { i, (value, label) ->
            SegmentedButton(
                selected = value == selected,
                onClick = { onSelect(value) },
                shape = SegmentedButtonDefaults.itemShape(index = i, count = options.size),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = Palette.TicketTint,
                    activeContentColor = Palette.Cream,
                    activeBorderColor = Palette.Outline,
                    inactiveContainerColor = Palette.Ground,
                    inactiveContentColor = Palette.Muted,
                    inactiveBorderColor = Palette.Outline,
                ),
                label = { Text(label, fontSize = 14.sp, maxLines = 1) },
            )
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

/** A stake written to follow a name ("pays the bill") rewritten to follow "you" ("pay the bill"). */
fun stakeForYou(stake: String): String {
    val first = stake.substringBefore(' ')
    val rest = stake.removePrefix(first)
    val verb = when {
        first == "does" -> "do"
        first == "has" -> "have"
        first == "is" -> "are"
        listOf("shes", "ches", "xes", "sses", "zes").any { first.endsWith(it) } -> first.dropLast(2)
        first.endsWith("s") -> first.dropLast(1)
        else -> first
    }
    return verb + rest
}

private fun localTime(serverMillis: Long): String =
    DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(serverMillis - SessionRepository.clockOffsetMillis))

private fun shareCode(context: Context, s: Session) {
    val text = "Join my session \"${s.name}\" with code ${s.code}"
    context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))
}

private fun String.capitalized() = replaceFirstChar { it.uppercase() }

// ---------- Start: Home, Create, Join ----------

private enum class Start { Home, Create, Join }

private val Occasions = listOf(
    "Date night" to "2 people",
    "Dinner with friends" to "Up to 12",
    "Family time" to "At home",
    "Study hall" to "Heads down",
)

@Composable
private fun StartFlow() {
    var step by rememberSaveable { mutableStateOf(Start.Home) }
    var occasion by rememberSaveable { mutableStateOf("Date night") }
    BackHandler(enabled = step != Start.Home) { step = Start.Home }
    when (step) {
        Start.Home -> HomeScreen(
            onCreate = {
                occasion = it
                step = Start.Create
            },
            onJoin = { step = Start.Join },
        )
        Start.Create -> CreateScreen(occasion, onBack = { step = Start.Home })
        Start.Join -> JoinScreen(onBack = { step = Start.Home })
    }
}

@Composable
private fun HomeScreen(onCreate: (String) -> Unit, onJoin: () -> Unit) {
    Screen(footer = {
        PrimaryButton("Start a session", { onCreate("Date night") })
        SecondaryButton("Join with a code", onJoin)
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Title("Phones down")
            Text(
                "Lock the social apps on every phone at the table. They come back only when everyone says so.",
                style = Type.Muted.copy(fontSize = 16.sp, lineHeight = 24.sp),
            )
        }
        Text("Start from", style = Type.Headline, modifier = Modifier.padding(top = 8.dp).semantics { heading() })
        val rows: Rows = Occasions.map { (name, detail) ->
            @Composable { ListRow(name, onClick = { onCreate(name) }) { Text(detail, style = Type.Small) } }
        }
        Group(rows)
    }
}

private val SafetyOptions = listOf(120 to "2 h", 240 to "4 h", 360 to "6 h", 720 to "12 h")
private val Stakes = listOf("pays the bill" to "Pays the bill", "buys dessert" to "Buys dessert", "washes up" to "Washes up")

@Composable
private fun CreateScreen(occasion: String, onBack: () -> Unit) {
    var name by rememberSaveable { mutableStateOf(occasion) }
    var yourName by rememberSaveable { mutableStateOf(SessionRepository.savedName) }
    var safety by rememberSaveable { mutableIntStateOf(360) }
    var emergency by rememberSaveable { mutableStateOf(true) }
    var game by rememberSaveable { mutableStateOf(false) }
    var stake by rememberSaveable { mutableStateOf("pays the bill") }
    val busy = rememberBusy()

    Screen(
        topBar = { TopBar("New session", onBack) },
        footer = {
            PrimaryButton(
                if (busy.active) "Creating…" else "Create and invite",
                onClick = { busy.run { SessionRepository.create(name, yourName, safety, emergency, if (game) stake else null) } },
                enabled = name.isNotBlank() && yourName.isNotBlank() && !busy.active,
            )
        },
    ) {
        Field("Session name", name, { name = it.take(60) })
        Field("Your name", yourName, { yourName = it.take(30) })

        Text("How it ends", style = Type.Small)
        val ends = listOf<@Composable () -> Unit>(
            { ListRow("Everyone hands back their ticket", "Can't be changed once phones lock") },
            {
                ListRow("Safety release", "Everyone's apps unlock after this long, no matter what.", below = {
                    Spacer(Modifier.height(8.dp))
                    Segmented(SafetyOptions, safety) { safety = it }
                })
            },
            {
                val detail = if (emergency) "Allowed. Everyone gets alerted." else "Off. Nobody can leave early."
                SwitchRow("Emergency unlock", detail, emergency) { emergency = it }
            },
        )
        Group(ends)

        Text("Optional", style = Type.Small)
        val optional = mutableListOf<@Composable () -> Unit>(
            { SwitchRow("Phone stack game", "First person to unlock loses", game) { game = it } },
        )
        if (game) {
            optional += {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("The loser…", style = Type.Small)
                    Segmented(Stakes, stake) { stake = it }
                    Text("Emergency unlocks and turning the lock off both count. Trying to open a locked app doesn't.", style = Type.Caption)
                }
            }
        }
        Group(optional)
    }
}

@Composable
private fun JoinScreen(onBack: () -> Unit) {
    var code by rememberSaveable { mutableStateOf("") }
    var yourName by rememberSaveable { mutableStateOf(SessionRepository.savedName) }
    val busy = rememberBusy()

    Screen(
        topBar = { TopBar("Join a session", onBack) },
        footer = {
            PrimaryButton(
                if (busy.active) "Joining…" else "Join",
                onClick = { busy.run { SessionRepository.join(code, yourName) } },
                enabled = code.length == 6 && yourName.isNotBlank() && !busy.active,
            )
        },
    ) {
        Text("Ask for the 6-digit code on their screen. iPhones and Android phones can share a session.", style = Type.Muted)
        Field("Code", code, { code = it.filter(Char::isDigit).take(6) }, numbers = true, style = Type.Code)
        Field("Your name", yourName, { yourName = it.take(30) })
    }
}

// ---------- Android setup ----------

@Composable
private fun SetupScreen(s: Session, me: Member) {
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
    val number = Tickets.numbers(s)[me.id] ?: "000"
    val ready = usage && overlay && (installed.isEmpty() || chosen.isNotEmpty())

    Screen(
        topBar = { TopBar("Join ${s.name}") },
        footer = {
            PrimaryButton(
                if (busy.active) "Checking in…" else "Check in",
                onClick = {
                    // With none of the apps installed, lock the whole list in case one is installed during the session.
                    val packages = if (installed.isEmpty()) SocialApps.known.map { it.packageName }.toSet() else chosen.toSet()
                    busy.run { SessionRepository.confirmApps(packages) }
                },
                enabled = ready && !busy.active,
            )
            Caption(if (ready) "All set. Your lock will hold." else "Allow the first two to check in.")
            QuietButton("Leave session", { busy.run { SessionRepository.leave() } }, color = Palette.Muted)
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("This is your ticket.", style = Type.Muted)
            Ticket(number, "${me.name} (you)", "Android", if (ready) "Ready" else "Setting up", Stub.Whole, compact = true, check = ready)
        }
        Headline("Set up this phone", "Android needs these so the lock can work. You only do this once.")

        val rows = mutableListOf<@Composable () -> Unit>(
            { PermissionRow("Usage access", "See which app is open", usage) { context.startActivity(Permissions.usageAccessIntent()) } },
            { PermissionRow("Display over other apps", "Show the lock screen", overlay) { context.startActivity(Permissions.overlayIntent(context)) } },
            {
                PermissionRow(
                    "Battery: Unrestricted",
                    "Recommended. Samsung's battery saver and others can switch the lock off.",
                    battery,
                    actionBelow = "Open battery settings",
                ) { context.startActivity(Permissions.batteryIntent(context)) }
            },
        )
        if (Build.VERSION.SDK_INT >= 33) {
            rows += {
                PermissionRow("Notifications", "Hear when someone hands back their ticket", notifications) {
                    askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        Group(rows)

        if (installed.isEmpty()) {
            Text("None of the usual social apps are on this phone. If one gets installed during the session, it's locked too.", style = Type.Muted)
        } else {
            Text("Your ${installed.size} apps", style = Type.Headline, modifier = Modifier.semantics { heading() })
            val apps: Rows = installed.map { app ->
                @Composable {
                    val on = app.packageName in chosen
                    ListRow(app.label, onClick = { chosen = if (on) chosen - app.packageName else chosen + app.packageName }) {
                        Checkbox(
                            checked = on,
                            onCheckedChange = null,
                            colors = CheckboxDefaults.colors(checkedColor = Palette.Ticket, checkmarkColor = Palette.Ink, uncheckedColor = Palette.Outline),
                        )
                    }
                }
            }
            Group(apps)
            Text("Calls, messages, maps and camera keep working.", style = Type.Caption)
        }
    }
}

private fun hasNotificationPermission(context: Context): Boolean =
    Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

@Composable
private fun PermissionRow(title: String, detail: String, granted: Boolean, actionBelow: String? = null, onFix: () -> Unit) {
    when {
        granted -> ListRow(title, detail) { Allowed() }
        actionBelow != null -> ListRow(title, detail, below = {
            Spacer(Modifier.height(8.dp))
            TonalButton(actionBelow, onFix)
        })
        else -> ListRow(title, detail) { TonalButton("Turn on", onFix) }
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
    val numbers = Tickets.numbers(s)

    Screen(footer = {
        if (me.isHost) {
            Caption(
                when {
                    s.members.size < 2 -> "Read the code aloud. You need at least one more person."
                    notReady.isNotEmpty() -> "Waiting for ${nameList(notReady.map { it.name })} to finish setting up."
                    s.members.any { it.platform == Platform.IOS } -> "iPhones lock while the app is open on them. Ask everyone to keep it open now."
                    else -> "Every phone locks at the same moment."
                },
            )
            PrimaryButton(if (busy.active) "Locking…" else "Lock everyone's apps", { busy.run { SessionRepository.lock() } }, enabled = canLock && !busy.active)
            QuietButton("Cancel session", { busy.run { SessionRepository.leave() } }, color = Palette.Muted)
        } else {
            Caption("${host?.name ?: "The host"} locks everyone's apps when you're all in. Keep the app open.")
            QuietButton("Leave session", { busy.run { SessionRepository.leave() } }, color = Palette.Muted)
        }
    }) {
        Title(s.name)
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("Code to read aloud", style = Type.Muted)
                Text(s.code.chunked(3).joinToString(" "), style = Type.Code)
            }
            IconButton(onClick = { shareCode(context, s) }, modifier = Modifier.background(Palette.Tint, CircleShape)) {
                Icon(Icons.Filled.Share, contentDescription = "Share the code", tint = Palette.Cream)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            s.members.sortedBy { numbers[it.id] }.forEach { m ->
                val ready = m.status == MemberStatus.READY
                Ticket(
                    number = numbers[m.id] ?: "",
                    name = if (m.id == me.id) "${m.name} (you)" else m.name,
                    detail = platformName(m.platform) + (m.appCount?.let { " · $it apps" } ?: ""),
                    label = if (ready) "Ready" else "Setting up",
                    stub = Stub.Whole,
                    check = ready,
                    compact = s.members.size > 3,
                )
            }
            if (s.members.size < 12) TicketSlot("Invite someone, up to 12") { shareCode(context, s) }
        }

        Text("Nobody gets their apps back until every ticket is handed back.", style = Type.Muted)
        val rules = listOfNotNull(
            s.autoReleaseMinutes?.let { "Safety release after ${duration(it * 60_000L)}" } ?: "No safety release",
            if (s.emergencyUnlock) "Emergency unlock allowed" else "No emergency unlock",
            s.game?.let { "Phone stack: the first to unlock ${it.stake}" },
        )
        Text(rules.joinToString(" · "), style = Type.Caption)
    }
}

// ---------- Locked session ----------

@Composable
private fun SessionScreen(s: Session, me: Member) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val busy = rememberBusy()
    val now = serverNow()
    val resumes = resumeCount()
    val lockWorks = remember(resumes) { Permissions.canLock(context) }
    var confirmUnlock by remember { mutableStateOf(false) }
    val numbers = Tickets.numbers(s)

    val inSession = s.members.filter { it.status != MemberStatus.OUT }
    val waitingOn = inSession.filter { it.status == MemberStatus.LOCKED }
    val othersReleased = inSession.filter { it.status == MemberStatus.RELEASED && it.id != me.id }
    val stake = s.game?.stake
    val brokenBy = s.game?.brokenBy?.let { s.member(it) }
    val playing = stake != null && brokenBy == null
    // Arriving within a few seconds of the lock: the stubs tear off as the screen appears.
    val justLocked = remember(s.id) { now - (s.lockedAt ?: 0L) < 10_000 }
    LaunchedEffect(s.id) {
        if (justLocked) {
            delay(450)
            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        }
    }

    Screen(footer = {
        when (me.status) {
            MemberStatus.LOCKED -> if (othersReleased.isNotEmpty()) {
                PrimaryButton("Hand back my ticket", { busy.run { SessionRepository.release() } }, enabled = !busy.active)
                SecondaryButton("Not yet, 30 more minutes", { busy.run { SessionRepository.notYet(30) } }, enabled = !busy.active)
            } else {
                SecondaryButton("Hand back my ticket", { busy.run { SessionRepository.release() } }, enabled = !busy.active)
                val others = inSession.filter { it.id != me.id }.map { it.name }
                if (others.isNotEmpty()) {
                    Caption("Nothing unlocks until ${nameList(others)} ${if (others.size == 1) "hands theirs" else "hand theirs"} back too.")
                }
            }
            MemberStatus.RELEASED -> {
                PrimaryButton("Nudge ${nameList(waitingOn.map { it.name })}", { busy.run { SessionRepository.nudge() } }, enabled = !busy.active, icon = Icons.Filled.Notifications)
                SecondaryButton("Take my ticket back", { busy.run { SessionRepository.takeBack() } }, enabled = !busy.active)
            }
            else -> Unit
        }
        if (s.emergencyUnlock && me.status != MemberStatus.OUT) {
            QuietButton("Emergency unlock", { confirmUnlock = true })
        }
    }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Title(s.name)
            Text("Locked together for ${duration(now - (s.lockedAt ?: now))}", style = Type.Muted.copy(fontSize = 16.sp))
        }

        if (!lockWorks && me.status != MemberStatus.OUT) {
            Notice(
                "Your lock is off",
                "The app lost a permission, so your apps aren't locked. Everyone in the session can see this.",
                action = "Turn it back on",
            ) {
                val intent = if (!Permissions.hasUsageAccess(context)) Permissions.usageAccessIntent() else Permissions.overlayIntent(context)
                context.startActivity(intent)
            }
        }
        s.members.filter { it.id != me.id && it.status != MemberStatus.OUT && it.lock == LockState.OFF }.forEach {
            Notice("${it.name}'s lock was turned off", "Their apps aren't locked right now. Yours still are.")
        }
        if (brokenBy != null && stake != null) {
            if (brokenBy.id == me.id) {
                Headline("You broke the stack", "You unlocked first, so you ${stakeForYou(stake)}. Everyone else is still locked.")
            } else {
                Headline("${brokenBy.name} broke the stack", "${brokenBy.name} unlocked first, so ${brokenBy.name} $stake. Everyone else is still locked.")
            }
        }

        when (me.status) {
            MemberStatus.LOCKED -> if (othersReleased.isNotEmpty()) {
                Headline(
                    "${nameList(othersReleased.map { it.name })} ${if (othersReleased.size == 1) "is" else "are"} ready to wrap up",
                    if (waitingOn.size == 1) "If you hand yours back too, the session ends and your apps unlock right away." else null,
                )
            }
            MemberStatus.RELEASED -> Headline(
                "Waiting on ${if (waitingOn.size <= 2) nameList(waitingOn.map { it.name }) else "${waitingOn.size} of ${inSession.size}"}",
                "You handed back your ticket${me.releasedAt?.let { " at ${localTime(it)}" } ?: ""}. Nothing unlocks until everyone hands theirs back.",
            )
            MemberStatus.OUT -> Headline("You unlocked early", "The session goes on for the others. You'll see the recap when it ends.")
            else -> Unit
        }

        val group = s.members.size > 3
        val order = if (group) {
            s.members.sortedWith(compareBy({ statusRank(it) }, { numbers[it.id] }))
        } else {
            s.members.sortedBy { numbers[it.id] }
        }
        Column(verticalArrangement = Arrangement.spacedBy(if (group) 8.dp else 14.dp)) {
            order.forEach { m ->
                val isMe = m.id == me.id
                val name = if (isMe) "${m.name} (you)" else m.name
                val number = numbers[m.id] ?: ""
                val detail = platformName(m.platform)
                when {
                    m.status == MemberStatus.OUT -> Ticket(
                        number, name, detail, "Unlocked", Stub.Left, compact = group,
                        time = m.outAt?.let(::localTime),
                        stamp = if (brokenBy?.id == m.id && stake != null) stake.capitalized() else "Left early",
                    )
                    m.lock == LockState.OFF -> Ticket(number, name, detail, "Off", Stub.Off, compact = group, stamp = "Lock off")
                    m.status == MemberStatus.RELEASED -> Ticket(
                        number, name, detail, "Handed back", Stub.HandedBack, compact = group,
                        time = m.releasedAt?.let(::localTime),
                    )
                    else -> {
                        val label = when {
                            m.lock == LockState.PENDING && m.platform == Platform.IOS -> "Opening"
                            isMe && othersReleased.isNotEmpty() -> "Your call"
                            me.status == MemberStatus.RELEASED -> "Holding"
                            else -> "Locked"
                        }
                        Ticket(number, name, detail, label, Stub.Torn, compact = group, tearIn = justLocked)
                    }
                }
            }
        }

        if (playing) Text("Phone stack is still standing. The first to unlock $stake.", style = Type.Muted)
        Text("Calls, messages, maps and camera still work.", style = Type.Caption)
        s.autoReleaseAt?.let { Text("Safety release: everyone unlocks at ${localTime(it)} no matter what.", style = Type.Caption) }
    }

    if (confirmUnlock) {
        AlertDialog(
            onDismissRequest = { confirmUnlock = false },
            icon = { Icon(Icons.Filled.Warning, contentDescription = null, tint = Palette.Brass) },
            title = {
                Text(if (playing && stake != null) "Unlock now and ${stakeForYou(stake)}?" else "Unlock your apps now?", textAlign = TextAlign.Center)
            },
            text = {
                val game = if (playing) "You're playing phone stack and nobody has unlocked yet. If you do, you ${stakeForYou(stake ?: "")}, and the whole table sees it.\n\n" else ""
                Text("${game}Your apps unlock right away and you leave the session. Calls and messages already work without unlocking.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmUnlock = false
                    busy.run { SessionRepository.emergencyUnlock() }
                }) { Text("Unlock now") }
            },
            dismissButton = { TextButton(onClick = { confirmUnlock = false }) { Text("Stay locked") } },
        )
    }
}

/** Who we're waiting on comes first: still holding, then lock off, then handed back, then left. */
private fun statusRank(m: Member) = when {
    m.status == MemberStatus.OUT -> 3
    m.status == MemberStatus.RELEASED -> 2
    m.lock == LockState.OFF -> 1
    else -> 0
}

// ---------- Recap ----------

@Composable
private fun RecapScreen(s: Session, me: Member) {
    val recap by produceState<Recap?>(null, s.id) {
        if (s.endReason != "cancelled") value = SessionRepository.recap()
    }
    val numbers = Tickets.numbers(s).values.sorted()
    val (title, line) = when (s.endReason) {
        "everyone_released" -> "Your apps are back" to "Everyone handed back their ticket."
        "auto_release" -> "Time's up" to "The safety release unlocked everyone's apps."
        "everyone_out" -> "Everyone left early" to "Your apps are unlocked."
        "cancelled" -> "Session cancelled" to "${if (me.isHost) "You" else "The host"} cancelled ${s.name} before it locked."
        else -> "Session over" to "Your apps are unlocked."
    }

    Screen(footer = { PrimaryButton("Done", SessionRepository::finish) }) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Title(title)
            Text(line, style = Type.Muted.copy(fontSize = 16.sp))
        }
        val r = recap
        if (s.endReason != "cancelled" && r == null) {
            Text("Loading the recap…", style = Type.Caption)
        } else if (r != null) {
            RecapTicket(stub = {
                Text(
                    when {
                        numbers.size == 2 -> "No. ${numbers[0]} & ${numbers[1]}"
                        numbers.size > 2 -> "No. ${numbers.first()} to ${numbers.last()}"
                        else -> "No. ${numbers.firstOrNull() ?: ""}"
                    },
                    fontFamily = TicketFont, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, color = Palette.Ink,
                )
                Text("Code ${s.code.chunked(3).joinToString(" ")}", fontSize = 13.sp, color = Palette.Ink2)
            }) {
                val st = r.stack
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    val headline = when {
                        st == null -> s.name
                        st.loserId == me.id -> "You ${stakeForYou(st.stake)}"
                        else -> "${st.loserName} ${st.stake}"
                    }
                    Text(headline, fontFamily = TicketFont, fontWeight = FontWeight.ExtraBold, fontSize = 30.sp, lineHeight = 30.sp, color = Palette.Ink)
                    Text(if (st != null) "Broke the stack first, at ${localTime(st.at)}" else "${r.people} people", fontSize = 14.sp, color = Palette.Ink2)
                }
                val rows = mutableListOf(
                    "Together, phones down" to duration(r.durationMs),
                    "Lasted to the end" to "${r.lastedToEnd} of ${r.people}",
                    "Tries to open a locked app" to "${r.blockedOpens}",
                )
                if (r.zeroTries.isNotEmpty()) rows += "Zero tries all night" to nameList(r.zeroTries)
                r.mostTries?.let { rows += "Most tries" to "${it.name}, ${it.count}" }
                Column { rows.forEachIndexed { i, (label, value) -> RecapRow(label, value, last = i == rows.lastIndex) } }
            }
        }
    }
}
