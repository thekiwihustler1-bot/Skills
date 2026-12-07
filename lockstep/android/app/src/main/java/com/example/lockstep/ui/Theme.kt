package com.example.lockstep.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** The design's palette. Amber is for actions, blue for people and progress, coral for warnings. */
object Palette {
    val Ground = Color(0xFF0E1014)
    val Surface = Color(0xFF171A21)
    val Border = Color(0xFF262A33)
    val Text = Color(0xFFF2EFE9)
    val Muted = Color(0xFF9AA0AC)
    val Amber = Color(0xFFFFB547)
    val OnAmber = Color(0xFF1A1206)
    val Blue = Color(0xFF8AB4FF)
    val BlueGround = Color(0xFF16233A)
    val Coral = Color(0xFFFF9566)
    val CoralGround = Color(0xFF2E1A10)
}

/** Text styles. The design uses Space Grotesk for headings and Inter for text; add the font files to use them. */
object Type {
    val Title = TextStyle(fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold, color = Palette.Text)
    val Heading = TextStyle(fontSize = 20.sp, lineHeight = 26.sp, fontWeight = FontWeight.SemiBold, color = Palette.Text)
    val Body = TextStyle(fontSize = 16.sp, lineHeight = 23.sp, color = Palette.Text)
    val Small = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = Palette.Muted)
    val Label = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.6.sp, color = Palette.Muted)
    val Code = TextStyle(fontSize = 44.sp, lineHeight = 50.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 8.sp, color = Palette.Text)
}

@Composable
fun LockstepTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Amber,
            onPrimary = Palette.OnAmber,
            secondary = Palette.Blue,
            background = Palette.Ground,
            onBackground = Palette.Text,
            surface = Palette.Surface,
            onSurface = Palette.Text,
            surfaceVariant = Palette.Surface,
            onSurfaceVariant = Palette.Muted,
            outline = Palette.Border,
            error = Palette.Coral,
        ),
        content = content,
    )
}

private val ButtonShape = RoundedCornerShape(14.dp)
private val ButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 16.dp)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = ButtonShape,
        contentPadding = ButtonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Amber,
            contentColor = Palette.OnAmber,
            disabledContainerColor = Palette.Border,
            disabledContentColor = Palette.Muted,
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) { Text(text, fontWeight = FontWeight.SemiBold, fontSize = 16.sp) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = ButtonShape,
        contentPadding = ButtonPadding,
        border = BorderStroke(1.dp, Palette.Border),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Text),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) { Text(text, fontWeight = FontWeight.Medium, fontSize = 16.sp) }
}

/** A quiet action, such as the emergency unlock, that should not compete with the main one. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, color: Color = Palette.Muted) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) { Text(text, color = color, fontSize = 15.sp) }
}

@Composable
fun Panel(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(Palette.Surface, RoundedCornerShape(18.dp))
            .border(1.dp, Palette.Border, RoundedCornerShape(18.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        content = content,
    )
}

enum class Tone { Neutral, Good, Warn, Action }

@Composable
fun Chip(text: String, tone: Tone = Tone.Neutral) {
    val (fg, bg) = when (tone) {
        Tone.Neutral -> Palette.Muted to Palette.Border
        Tone.Good -> Palette.Blue to Palette.BlueGround
        Tone.Warn -> Palette.Coral to Palette.CoralGround
        Tone.Action -> Palette.OnAmber to Palette.Amber
    }
    Box(Modifier.background(bg, RoundedCornerShape(50)).padding(horizontal = 10.dp, vertical = 4.dp)) {
        Text(text, color = fg, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

/** A coral or blue strip across the screen for things that need attention. */
@Composable
fun Banner(text: String, tone: Tone = Tone.Warn, action: String? = null, onAction: () -> Unit = {}) {
    val (fg, bg) = if (tone == Tone.Warn) Palette.Coral to Palette.CoralGround else Palette.Blue to Palette.BlueGround
    Column(
        Modifier.fillMaxWidth().background(bg, RoundedCornerShape(14.dp)).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(text, color = fg, fontSize = 15.sp, lineHeight = 21.sp)
        if (action != null) {
            Text(
                action,
                color = fg,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                modifier = Modifier.clickable(onClick = onAction).padding(vertical = 6.dp),
            )
        }
    }
}
