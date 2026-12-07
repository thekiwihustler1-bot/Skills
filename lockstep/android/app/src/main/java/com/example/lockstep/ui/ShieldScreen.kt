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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

/** Covers a blocked app (screen 5 of the design). */
@Composable
fun ShieldScreen(
    appName: String,
    sessionName: String?,
    others: List<String>,
    onClose: () -> Unit,
    onRequestRelease: () -> Unit,
) {
    val who = when {
        sessionName == null -> "You're in a Lockstep session."
        others.isEmpty() -> "You're in $sessionName."
        others.size <= 3 -> "You're in $sessionName with ${nameList(others)}."
        else -> "You're in $sessionName with ${nameList(others.take(2) + "${others.size - 2} others")}."
    }
    Column(
        Modifier.fillMaxSize().background(Palette.Ground).systemBarsPadding().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.weight(1f))
        Box(Modifier.size(88.dp).background(Palette.Surface, CircleShape), contentAlignment = Alignment.Center) {
            Icon(Icons.Filled.Lock, contentDescription = null, tint = Palette.Amber, modifier = Modifier.size(40.dp))
        }
        Spacer(Modifier.size(24.dp))
        Text("$appName is locked", style = Type.Title, textAlign = TextAlign.Center)
        Spacer(Modifier.size(12.dp))
        Text(
            "$who It unlocks when everyone's ready to end.",
            style = Type.Body,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.weight(1f))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton("Close $appName", onClose)
            SecondaryButton("Ready to end? Open Lockstep", onRequestRelease)
        }
    }
}
