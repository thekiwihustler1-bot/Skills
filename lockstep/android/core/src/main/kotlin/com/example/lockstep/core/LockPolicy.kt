package com.example.lockstep.core

data class SocialApp(val packageName: String, val label: String)

object SocialApps {
    /**
     * Apps "All social media" locks on Android. Messaging apps are left out on purpose:
     * messages keep working during a session.
     *
     * Keep this list in step with the <queries> block in the app's AndroidManifest.xml,
     * or Android 11+ will hide these apps from Lockstep.
     */
    val known = listOf(
        SocialApp("com.instagram.android", "Instagram"),
        SocialApp("com.zhiliaoapp.musically", "TikTok"),
        SocialApp("com.ss.android.ugc.trill", "TikTok"),
        SocialApp("com.snapchat.android", "Snapchat"),
        SocialApp("com.twitter.android", "X"),
        SocialApp("com.facebook.katana", "Facebook"),
        SocialApp("com.facebook.lite", "Facebook Lite"),
        SocialApp("com.instagram.barcelona", "Threads"),
        SocialApp("com.google.android.youtube", "YouTube"),
        SocialApp("com.reddit.frontpage", "Reddit"),
        SocialApp("com.pinterest", "Pinterest"),
        SocialApp("com.tumblr", "Tumblr"),
        SocialApp("com.bereal.ft", "BeReal"),
        SocialApp("com.linkedin.android", "LinkedIn"),
    )

    fun label(packageName: String): String? = known.firstOrNull { it.packageName == packageName }?.label
}

object LockPolicy {
    /**
     * Whether this phone should be locking apps right now.
     *
     * The safety auto-release is checked here as well as on the server, so a phone
     * that has lost its connection still unlocks on time. [clockOffsetMillis] is
     * server time minus phone time.
     */
    fun isLocked(session: Session?, memberId: String, nowMillis: Long, clockOffsetMillis: Long = 0): Boolean {
        if (session == null || session.status != SessionStatus.LOCKED) return false
        val me = session.member(memberId) ?: return false
        if (me.status != MemberStatus.LOCKED && me.status != MemberStatus.RELEASED) return false
        val deadline = session.autoReleaseAt ?: return true
        return nowMillis + clockOffsetMillis < deadline
    }

    fun shouldShield(foregroundPackage: String?, blocked: Set<String>, ownPackage: String): Boolean =
        foregroundPackage != null && foregroundPackage != ownPackage && foregroundPackage in blocked

    /** The names of the other people still in the session, for "You're in Date night with Jordan". */
    fun othersInSession(session: Session, memberId: String): List<String> =
        session.members.filter { it.id != memberId && it.status != MemberStatus.OUT }.map { it.name }
}

/**
 * Works out which app is in front from the phone's usage events, fed in oldest first.
 * Feeding the same events twice is harmless, so callers can overlap their time windows.
 */
class ForegroundTracker {
    var current: String? = null
        private set

    fun onResumed(packageName: String) {
        current = packageName
    }

    fun onPaused(packageName: String) {
        if (current == packageName) current = null
    }
}
