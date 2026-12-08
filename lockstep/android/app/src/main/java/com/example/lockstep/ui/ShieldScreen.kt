package com.example.lockstep.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Covers a blocked app (screen 5 of the design): your torn ticket, and the way out. */
@Composable
fun ShieldScreen(
    appName: String,
    sessionName: String?,
    others: List<String>,
    ticketNumber: String?,
    yourName: String?,
    onClose: () -> Unit,
    onHandBack: () -> Unit,
) {
    val comesBack = when {
        others.isEmpty() -> "It comes back when everyone hands back their ticket."
        others.size == 1 -> "It comes back when you and ${others[0]} both hand back your tickets."
        others.size <= 3 -> "It comes back when ${nameList(listOf("you") + others)} all hand back your tickets."
        else -> "It comes back when all ${others.size + 1} of you hand back your tickets."
    }
    Column(
        Modifier.fillMaxSize().background(Palette.Ground).systemBarsPadding().padding(horizontal = 16.dp, vertical = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        if (ticketNumber != null) {
            Box(Modifier.padding(horizontal = 24.dp)) {
                Ticket(ticketNumber, yourName ?: "You", sessionName, "Locked", Stub.Torn)
            }
            Spacer(Modifier.size(32.dp))
        }
        Text(
            "$appName is checked in",
            style = Type.Display.copy(fontSize = 34.sp, lineHeight = 36.sp),
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.size(12.dp))
        Text(
            comesBack,
            style = Type.Muted.copy(fontSize = Type.Body.fontSize, lineHeight = Type.Body.lineHeight),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            PrimaryButton("Close $appName", onClose)
            SecondaryButton("Hand back my ticket", onHandBack)
        }
    }
}
