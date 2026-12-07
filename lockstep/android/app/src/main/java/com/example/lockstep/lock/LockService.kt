package com.example.lockstep.lock

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.example.lockstep.MainActivity
import com.example.lockstep.SessionRepository
import com.example.lockstep.core.ForegroundTracker
import com.example.lockstep.core.LockPolicy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Runs while this phone is locked. Twice a second it checks which app is in front
 * and covers blocked apps with [ShieldActivity]. It stops itself when the session
 * ends for this phone, including at the safety auto-release time with no connection.
 */
class LockService : Service() {
    private val handler = Handler(Looper.getMainLooper())
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val tracker = ForegroundTracker()
    private lateinit var usage: UsageStatsManager

    private var lastQueryAt = 0L
    private var shieldedPackage: String? = null
    private var lastShownAt = 0L
    private var reportedOn: Boolean? = null
    private var lastReportAt = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        usage = getSystemService(UsageStatsManager::class.java)
        lastQueryAt = System.currentTimeMillis() - OVERLAP_MS
        goForeground()
        SessionRepository.connectLive()
        handler.post(check)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        handler.removeCallbacks(check)
        scope.cancel()
        super.onDestroy()
    }

    private val check = object : Runnable {
        override fun run() {
            if (!SessionRepository.isLockedNow()) {
                stopSelf()
                return
            }
            enforce()
            handler.postDelayed(this, POLL_MS)
        }
    }

    private fun enforce() {
        val now = System.currentTimeMillis()
        val canLock = Permissions.canLock(this)
        if (canLock != reportedOn && now - lastReportAt > REPORT_RETRY_MS) {
            lastReportAt = now
            scope.launch { if (SessionRepository.reportLock(canLock)) reportedOn = canLock }
        }
        if (!canLock) return

        // Overlapping windows are fine: the tracker ends up on the latest event either way.
        val events = usage.queryEvents(lastQueryAt - OVERLAP_MS, now)
        lastQueryAt = now
        val event = UsageEvents.Event()
        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            when (event.eventType) {
                UsageEvents.Event.ACTIVITY_RESUMED -> tracker.onResumed(event.packageName)
                UsageEvents.Event.ACTIVITY_PAUSED -> tracker.onPaused(event.packageName)
            }
        }

        val front = tracker.current
        if (front != null && LockPolicy.shouldShield(front, SessionRepository.blockedPackages, packageName)) {
            val newAttempt = front != shieldedPackage
            if (newAttempt || now - lastShownAt > RESHOW_MS) {
                ShieldActivity.show(this, front)
                lastShownAt = now
            }
            if (newAttempt) {
                shieldedPackage = front
                scope.launch { SessionRepository.blockedOpen() }
            }
        } else if (front != null && front != packageName) {
            shieldedPackage = null
        }
    }

    private fun goForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Session lock", NotificationManager.IMPORTANCE_LOW),
        )
        val open = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        val name = SessionRepository.session.value?.name ?: "Your session"
        val notification = Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_lock_lock)
            .setContentTitle("$name is on")
            .setContentText("Your social apps stay locked until everyone releases.")
            .setContentIntent(open)
            .setOngoing(true)
            .build()
        val type = if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE else 0
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    companion object {
        private const val POLL_MS = 500L
        private const val OVERLAP_MS = 2_000L
        private const val RESHOW_MS = 1_500L
        private const val REPORT_RETRY_MS = 10_000L
        private const val CHANNEL_ID = "session"
        private const val NOTIFICATION_ID = 1

        fun start(context: Context) {
            try {
                ContextCompat.startForegroundService(context, Intent(context, LockService::class.java))
            } catch (e: IllegalStateException) {
                // Android 12+ can refuse this while Lockstep is in the background. It starts
                // again the next time Lockstep opens, or when the phone restarts.
                Log.w("Lockstep", "Could not start the lock service from the background", e)
            }
        }
    }
}
