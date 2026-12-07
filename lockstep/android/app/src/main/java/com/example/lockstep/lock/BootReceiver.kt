package com.example.lockstep.lock

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.lockstep.SessionRepository

/** Restarting the phone does not end a session: the lock comes back after boot. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED && SessionRepository.isLockedNow()) {
            LockService.start(context)
        }
    }
}
