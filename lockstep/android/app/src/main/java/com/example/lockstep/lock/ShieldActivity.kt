package com.example.lockstep.lock

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.lockstep.MainActivity
import com.example.lockstep.SessionRepository
import com.example.lockstep.core.LockPolicy
import com.example.lockstep.core.SocialApps
import com.example.lockstep.core.Tickets
import com.example.lockstep.ui.LockstepTheme
import com.example.lockstep.ui.ShieldScreen

/** "Instagram is checked in": shown over a blocked app (screen 5 of the design). */
class ShieldActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        onBackPressedDispatcher.addCallback(this) { goHome() }
        render()
    }

    override fun onResume() {
        super.onResume()
        // The session may have ended while this screen was in the background.
        if (!SessionRepository.isLockedNow()) finish()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        render()
    }

    private fun render() {
        val appName = intent.getStringExtra(EXTRA_APP_NAME) ?: "This app"
        val session = SessionRepository.session.value
        val me = SessionRepository.auth?.memberId
        val others = if (session != null && me != null) LockPolicy.othersInSession(session, me) else emptyList()
        val number = if (session != null && me != null) Tickets.numbers(session)[me] else null
        val yourName = if (session != null && me != null) session.member(me)?.name else null
        setContent {
            LockstepTheme {
                ShieldScreen(
                    appName = appName,
                    sessionName = session?.name,
                    others = others,
                    ticketNumber = number,
                    yourName = yourName,
                    onClose = ::goHome,
                    onHandBack = {
                        startActivity(Intent(this@ShieldActivity, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                        finish()
                    },
                )
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        private const val EXTRA_APP_NAME = "app_name"

        fun show(context: Context, packageName: String) {
            val pm = context.packageManager
            val name = SocialApps.label(packageName)
                ?: runCatching { pm.getApplicationLabel(pm.getApplicationInfo(packageName, 0)).toString() }.getOrNull()
            context.startActivity(
                Intent(context, ShieldActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                    .putExtra(EXTRA_APP_NAME, name),
            )
        }
    }
}
