package com.example.lockstep

import android.app.Application
import com.example.lockstep.lock.LockService

class LockstepApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SessionRepository.init(this)
        if (SessionRepository.isLockedNow()) LockService.start(this)
    }
}
