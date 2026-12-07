package com.example.lockstep

import android.content.Context
import androidx.core.content.edit
import com.example.lockstep.core.Auth
import com.example.lockstep.core.LockstepJson
import com.example.lockstep.core.Session
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** What this phone remembers between launches, so a lock survives restarts and lost connections. */
class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("lockstep", Context.MODE_PRIVATE)

    var auth: Auth?
        get() = prefs.getString(AUTH, null)?.let { runCatching { LockstepJson.decodeFromString<Auth>(it) }.getOrNull() }
        set(value) = prefs.edit { if (value == null) remove(AUTH) else putString(AUTH, LockstepJson.encodeToString(value)) }

    /** The last snapshot from the server. */
    var session: Session?
        get() = prefs.getString(SESSION, null)?.let { runCatching { LockstepJson.decodeFromString<Session>(it) }.getOrNull() }
        set(value) = prefs.edit { if (value == null) remove(SESSION) else putString(SESSION, LockstepJson.encodeToString(value)) }

    /** Package names this phone locks. */
    var blockedPackages: Set<String>
        get() = prefs.getStringSet(BLOCKED, null)?.toSet() ?: emptySet()
        set(value) = prefs.edit { putStringSet(BLOCKED, value) }

    /** Server time minus phone time. */
    var clockOffsetMillis: Long
        get() = prefs.getLong(CLOCK_OFFSET, 0)
        set(value) = prefs.edit { putLong(CLOCK_OFFSET, value) }

    var yourName: String
        get() = prefs.getString(NAME, null) ?: ""
        set(value) = prefs.edit { putString(NAME, value) }

    fun clearSession() = prefs.edit {
        remove(AUTH)
        remove(SESSION)
    }

    private companion object {
        const val AUTH = "auth"
        const val SESSION = "session"
        const val BLOCKED = "blocked_packages"
        const val CLOCK_OFFSET = "clock_offset"
        const val NAME = "your_name"
    }
}
