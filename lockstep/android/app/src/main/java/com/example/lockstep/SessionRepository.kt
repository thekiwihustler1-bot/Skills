package com.example.lockstep

import android.content.Context
import com.example.lockstep.core.Auth
import com.example.lockstep.core.CreateRequest
import com.example.lockstep.core.GameSettings
import com.example.lockstep.core.JoinedResponse
import com.example.lockstep.core.LockPolicy
import com.example.lockstep.core.LockstepApi
import com.example.lockstep.core.LockstepException
import com.example.lockstep.core.Recap
import com.example.lockstep.core.Session
import com.example.lockstep.core.SessionResponse
import com.example.lockstep.core.SessionStatus
import com.example.lockstep.core.You
import com.example.lockstep.lock.LockService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import okhttp3.WebSocket
import java.io.IOException

/**
 * The one place that knows the current session. The screens and the lock service
 * both read [session]; every change from the server comes through [accept].
 */
object SessionRepository {
    private lateinit var app: Context
    private lateinit var prefs: Prefs
    private lateinit var api: LockstepApi
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _session = MutableStateFlow<Session?>(null)
    val session: StateFlow<Session?> = _session.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private var socket: WebSocket? = null
    private var wantLive = false

    val auth: Auth? get() = prefs.auth
    val clockOffsetMillis: Long get() = prefs.clockOffsetMillis
    val blockedPackages: Set<String> get() = prefs.blockedPackages

    /** The name this person used last time, to fill in the next form. */
    val savedName: String get() = prefs.yourName

    fun init(context: Context) {
        app = context.applicationContext
        prefs = Prefs(app)
        api = LockstepApi(BuildConfig.LOCKSTEP_SERVER_URL)
        _session.value = prefs.session
    }

    fun isLockedNow(): Boolean {
        val me = auth ?: return false
        return LockPolicy.isLocked(_session.value, me.memberId, System.currentTimeMillis(), clockOffsetMillis)
    }

    private fun accept(s: Session) {
        val current = _session.value
        if (current != null && current.id == s.id && s.version < current.version) return // an older snapshot
        if (s.serverTime > 0) prefs.clockOffsetMillis = s.serverTime - System.currentTimeMillis()
        prefs.session = s
        _session.value = s
        if (isLockedNow()) LockService.start(app)
    }

    /** Keeps a live connection open while there is a session; reconnects after drops. */
    fun connectLive() {
        val me = auth ?: return
        if (socket != null || _session.value?.status == SessionStatus.ENDED) return
        wantLive = true
        socket = api.live(
            me,
            onMessage = { message -> scope.launch { accept(message.session) } },
            onClosed = {
                scope.launch {
                    socket = null
                    if (wantLive) {
                        delay(RECONNECT_MS)
                        quietRefresh()
                        connectLive()
                    }
                }
            },
        )
    }

    private fun disconnect() {
        wantLive = false
        socket?.close(1000, null)
        socket = null
    }

    /**
     * The server no longer knows this session or this phone, for example after it
     * restarted. Nothing can end the session any more, so forget it here too.
     */
    private fun isGone(e: LockstepException) = auth != null && (e.status == 401 || e.status == 404)

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (e: LockstepException) {
        if (isGone(e)) {
            finish()
            _error.value = "That session has ended on the server."
        } else {
            _error.value = e.message
        }
        null
    } catch (e: IOException) {
        _error.value = "Can't reach the Lockstep server. Check your connection and try again."
        null
    }

    /** Catches up after a dropped connection, without showing errors for being offline. */
    private suspend fun quietRefresh() {
        val me = auth ?: return
        try {
            accept(api.session(me))
        } catch (e: LockstepException) {
            if (isGone(e)) finish()
        } catch (e: IOException) {
            // Still offline. The lock carries on from the last snapshot.
        }
    }

    private fun start(joined: JoinedResponse) {
        prefs.auth = Auth(joined.session.id, joined.you.id, joined.token)
        accept(joined.session)
        connectLive()
    }

    suspend fun create(
        sessionName: String,
        yourName: String,
        autoReleaseMinutes: Int,
        emergencyUnlock: Boolean,
        stake: String?,
    ) = attempt {
        prefs.yourName = yourName.trim()
        val request = CreateRequest(
            name = sessionName.trim(),
            you = You(yourName.trim()),
            game = stake?.trim()?.ifEmpty { null }?.let(::GameSettings),
            autoReleaseMinutes = autoReleaseMinutes,
            emergencyUnlock = emergencyUnlock,
        )
        start(api.create(request))
    }

    suspend fun join(code: String, yourName: String) = attempt {
        prefs.yourName = yourName.trim()
        start(api.join(code.filter(Char::isDigit), You(yourName.trim())))
    }

    private suspend fun act(block: suspend (Auth) -> SessionResponse): Unit? = attempt {
        val me = auth ?: return@attempt
        accept(block(me).session)
    }

    suspend fun confirmApps(packages: Set<String>) {
        prefs.blockedPackages = packages
        act { api.confirmApps(it, packages.size) }
    }

    suspend fun lock() = act { api.lock(it) }
    suspend fun release() = act { api.release(it) }
    suspend fun takeBack() = act { api.takeBack(it) }
    suspend fun emergencyUnlock() = act { api.emergencyUnlock(it) }
    suspend fun nudge() = act { api.nudge(it) }
    suspend fun notYet(minutes: Int?) = act { api.notYet(it, minutes) }

    /** Leave from the lobby. Locked sessions end through release or emergency unlock instead. */
    suspend fun leave() {
        if (act { api.leave(it) } != null) finish()
    }

    suspend fun recap(): Recap? = attempt { auth?.let { api.recap(it) } }

    /** Called by the lock service. Returns false if the server could not be told; it tries again later. */
    suspend fun reportLock(on: Boolean): Boolean = try {
        auth?.let { accept(api.reportLock(it, on).session) }
        true
    } catch (e: LockstepException) {
        if (isGone(e)) finish()
        false
    } catch (e: IOException) {
        false
    }

    suspend fun blockedOpen() {
        try {
            auth?.let { api.blockedOpen(it) }
        } catch (e: LockstepException) {
            // Only the recap's count misses this one.
        } catch (e: IOException) {
            // Same: offline, so this try goes uncounted.
        }
    }

    /** Forget the session on this phone, after the recap or after leaving. */
    fun finish() {
        disconnect()
        prefs.clearSession()
        _session.value = null
    }

    fun clearError() {
        _error.value = null
    }

    private const val RECONNECT_MS = 5_000L
}
