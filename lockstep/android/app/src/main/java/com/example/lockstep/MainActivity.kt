package com.example.lockstep

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.lockstep.lock.LockService
import com.example.lockstep.ui.LockstepApp
import com.example.lockstep.ui.LockstepTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent { LockstepTheme { LockstepApp() } }
    }

    override fun onResume() {
        super.onResume()
        SessionRepository.connectLive()
        if (SessionRepository.isLockedNow()) LockService.start(this)
    }
}
