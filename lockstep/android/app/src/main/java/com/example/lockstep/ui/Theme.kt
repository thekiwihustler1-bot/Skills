package com.example.lockstep.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.lockstep.R

/**
 * The coat-check palette. Coral is ticket stock and the tint; cream is text and the main button;
 * brass only marks something that needs attention. See DESIGN.md.
 */
object Palette {
    val Ground = Color(0xFF1B1715)
    val Surface = Color(0xFF26201D)
    val Surface2 = Color(0xFF312925)
    val Hairline = Color(0xFF3A302B)
    val Outline = Color(0xFF6B5B50)
    val Cream = Color(0xFFF4EADB)
    val Muted = Color(0xFFBBAA95)
    val Ticket = Color(0xFFEE5A43)
    val Ink = Color(0xFF1A110E)
    val Ink2 = Color(0xFF341A14)
    val Brass = Color(0xFFD6A548)
    val Tint = Color(0x1AF4EADB)
    val TicketTint = Color(0x2EEE5A43)
}

/** Sofia Sans Extra Condensed, for ticket numbers and screen titles only. Everything else is Roboto. */
val TicketFont = FontFamily(
    Font(R.font.sofia_sans_extra_condensed_extrabold, FontWeight.ExtraBold),
    Font(R.font.sofia_sans_extra_condensed_bold, FontWeight.Bold),
)

/** Numerals that line up in columns and don't shift as a clock ticks. */
val TabularNumbers = TextStyle(fontFeatureSettings = "tnum")

object Type {
    val Display = TextStyle(fontFamily = TicketFont, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 40.sp, color = Palette.Cream)
    val Code = TextStyle(fontFamily = TicketFont, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 40.sp, letterSpacing = 2.sp, fontFeatureSettings = "tnum", color = Palette.Cream)
    val Headline = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.Medium, color = Palette.Cream)
    val Body = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, color = Palette.Cream)
    val Muted = TextStyle(fontSize = 15.sp, lineHeight = 22.sp, color = Palette.Muted)
    val Small = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, color = Palette.Muted)
    val Caption = TextStyle(fontSize = 13.sp, lineHeight = 18.sp, color = Palette.Muted)
}

@Composable
fun LockstepTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Palette.Ticket,
            onPrimary = Palette.Ink,
            primaryContainer = Palette.TicketTint,
            onPrimaryContainer = Palette.Ticket,
            secondary = Palette.Cream,
            onSecondary = Palette.Ink,
            tertiary = Palette.Brass,
            onTertiary = Palette.Ink,
            background = Palette.Ground,
            onBackground = Palette.Cream,
            surface = Palette.Ground,
            onSurface = Palette.Cream,
            surfaceVariant = Palette.Surface,
            onSurfaceVariant = Palette.Muted,
            surfaceContainerLowest = Palette.Ground,
            surfaceContainerLow = Palette.Surface,
            surfaceContainer = Palette.Surface,
            surfaceContainerHigh = Palette.Surface2,
            surfaceContainerHighest = Palette.Surface2,
            outline = Palette.Outline,
            outlineVariant = Palette.Hairline,
            error = Palette.Brass,
            onError = Palette.Ink,
        ),
        typography = Typography(),
        content = content,
    )
}

// ---------- Buttons ----------

private val ButtonPadding = PaddingValues(horizontal = 24.dp, vertical = 16.dp)

@Composable
fun PrimaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = ButtonPadding,
        colors = ButtonDefaults.buttonColors(
            containerColor = Palette.Cream,
            contentColor = Palette.Ink,
            disabledContainerColor = Palette.Cream.copy(alpha = 0.12f),
            disabledContentColor = Palette.Cream.copy(alpha = 0.45f),
        ),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) { ButtonLabel(text, icon) }
}

@Composable
fun SecondaryButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, icon: ImageVector? = null) {
    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        contentPadding = ButtonPadding,
        border = BorderStroke(1.dp, Palette.Outline),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = Palette.Cream),
        modifier = modifier.fillMaxWidth().heightIn(min = 56.dp),
    ) { ButtonLabel(text, icon) }
}

@Composable
private fun RowScope.ButtonLabel(text: String, icon: ImageVector?) {
    if (icon != null) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
        Box(Modifier.width(8.dp))
    }
    Text(text, fontWeight = FontWeight.Medium, fontSize = 16.sp)
}

/** A small coral-tinted action inside a row, like "Turn on". */
@Composable
fun TonalButton(text: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Palette.TicketTint, contentColor = Palette.Ticket),
        modifier = Modifier.heightIn(min = 40.dp),
    ) { Text(text, fontWeight = FontWeight.Medium, fontSize = 14.sp) }
}

/** A quiet action, such as the emergency unlock, that should not compete with the main one. */
@Composable
fun QuietButton(text: String, onClick: () -> Unit, color: Color = Palette.Ticket) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
        Text(text, color = color, fontSize = 15.sp, fontWeight = FontWeight.Medium)
    }
}

// ---------- Lists and notices ----------

/** A group of rows on the raised surface, separated by hairlines. */
@Composable
fun Group(rows: List<@Composable () -> Unit>) {
    Column(Modifier.fillMaxWidth().background(Palette.Surface, RoundedCornerShape(16.dp))) {
        rows.forEachIndexed { i, row ->
            if (i > 0) HorizontalDivider(color = Palette.Hairline, modifier = Modifier.padding(start = 16.dp))
            row()
        }
    }
}

@Composable
fun ListRow(
    title: String,
    detail: String? = null,
    onClick: (() -> Unit)? = null,
    below: (@Composable ColumnScope.() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        Modifier.fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .heightIn(min = 56.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = Type.Body)
            if (detail != null) Text(detail, style = Type.Small)
            below?.invoke(this)
        }
        trailing?.invoke()
    }
}

/** "Allowed", with a check, for a permission that is on. */
@Composable
fun Allowed() {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(Icons.Filled.Check, contentDescription = null, tint = Palette.Ticket, modifier = Modifier.size(18.dp))
        Text("Allowed", color = Palette.Ticket, fontSize = 14.sp, fontWeight = FontWeight.Medium)
    }
}

/** Something that needs attention: a brass warning sign, a headline and what to do about it. */
@Composable
fun Notice(title: String, detail: String? = null, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(Icons.Filled.Warning, contentDescription = null, tint = Palette.Brass, modifier = Modifier.padding(top = 3.dp).size(22.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(title, style = Type.Headline.copy(fontSize = 18.sp, lineHeight = 24.sp))
            if (detail != null) Text(detail, style = Type.Muted)
            if (action != null) {
                TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 0.dp, vertical = 8.dp)) {
                    Text(action, color = Palette.Ticket, fontWeight = FontWeight.Medium, fontSize = 15.sp)
                }
            }
        }
    }
}

// ---------- The ticket ----------

/** What the stub of a person's ticket shows. */
enum class Stub {
    /** Checked in; the stub is still attached. */
    Whole,

    /** Locked: the stub has torn off and the person is holding it. */
    Torn,

    /** Released: the stub is back at the counter, so its place is empty. */
    HandedBack,

    /** Their lock stopped working. Dim ticket, brass stamp. */
    Off,

    /** Left with an emergency unlock. Dim ticket, empty stub. */
    Left,
}

private val TearEasing = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

/**
 * One person's coat-check ticket: number, name, phone, and a stub that tells their state.
 * With [tearIn], a torn stub starts attached and tears off as the screen appears: the lock moment.
 */
@Composable
fun Ticket(
    number: String,
    name: String,
    detail: String?,
    label: String,
    stub: Stub,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    time: String? = null,
    stamp: String? = null,
    check: Boolean = false,
    tearIn: Boolean = false,
) {
    val height = if (compact) 56.dp else 88.dp
    val notch = if (compact) 5.dp else 6.dp
    val dim = stub == Stub.Off || stub == Stub.Left
    val target = if (stub == Stub.Torn || stub == Stub.Off) 1f else 0f
    val tear = remember { Animatable(if (tearIn) 0f else target) }
    LaunchedEffect(target) { tear.animateTo(target, tween(900, delayMillis = if (tearIn) 300 else 0, easing = TearEasing)) }

    BoxWithConstraints(
        modifier.fillMaxWidth().height(height).clearAndSetSemantics {
            contentDescription = listOfNotNull("Ticket $number", name, detail, label, time, stamp).joinToString(", ")
        },
    ) {
        val bodyWidth = maxWidth * 0.72f
        val stubWidth = maxWidth - bodyWidth
        val bodyShape = TicketBodyShape(notch)
        val stubShape = TicketStubShape(notch)
        val fill = if (dim) Palette.Surface else Palette.Ticket
        val ink = if (dim) Palette.Muted else Palette.Ink

        // Body: number, name and phone.
        Box(
            Modifier.width(bodyWidth).fillMaxHeight()
                .graphicsLayer { translationX = -4.dp.toPx() * tear.value }
                .background(fill, bodyShape)
                .then(if (dim) Modifier.border(1.dp, Palette.Hairline, bodyShape) else Modifier),
        ) {
            Row(
                Modifier.fillMaxSize().padding(start = if (compact) 14.dp else 16.dp, end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (compact) 12.dp else 14.dp),
            ) {
                Column {
                    Text("No.", fontFamily = TicketFont, fontWeight = FontWeight.Bold, fontSize = if (compact) 11.sp else 13.sp, lineHeight = 13.sp, color = ink)
                    Text(
                        number,
                        fontFamily = TicketFont,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = if (compact) 30.sp else 44.sp,
                        lineHeight = if (compact) 26.sp else 38.sp,
                        style = TabularNumbers,
                        color = ink,
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        name,
                        fontSize = if (compact) 16.sp else 17.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (dim) Palette.Cream else Palette.Ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (detail != null) {
                        Text(
                            detail,
                            fontSize = if (compact) 12.sp else 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (dim) Palette.Muted else Palette.Ink2,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (stamp != null) {
                Text(
                    stamp.uppercase(),
                    fontFamily = TicketFont,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = if (compact) 13.sp else 15.sp,
                    letterSpacing = 0.8.sp,
                    color = Palette.Ink,
                    modifier = Modifier.align(Alignment.TopEnd)
                        .padding(top = if (compact) 5.dp else 8.dp, end = 8.dp)
                        .rotate(-5f)
                        .background(Palette.Brass, RoundedCornerShape(3.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp),
                )
            }
        }

        // Stub: attached, torn off, or an empty dashed place where it was.
        val stubModifier = Modifier.offset(x = bodyWidth).width(stubWidth).fillMaxHeight()
        if (stub == Stub.HandedBack || stub == Stub.Left) {
            Column(
                stubModifier.drawBehind {
                    drawPath(
                        stubShape.path(size, this),
                        color = Palette.Cream.copy(alpha = 0.32f),
                        style = Stroke(width = 1.25.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
                    )
                }.padding(start = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                val color = if (stub == Stub.HandedBack) Palette.Cream else Palette.Muted
                StubLabel(label, color, check = stub == Stub.HandedBack, compact = compact)
                if (time != null) Text(time, fontSize = if (compact) 11.sp else 12.sp, color = Palette.Muted, style = TabularNumbers)
            }
        } else {
            Box(
                stubModifier
                    .graphicsLayer {
                        transformOrigin = TransformOrigin(0f, 1f)
                        translationX = 6.dp.toPx() * tear.value
                        translationY = 2.dp.toPx() * tear.value
                        rotationZ = 2f * tear.value
                    }
                    .background(fill, stubShape)
                    .then(if (dim) Modifier.border(1.dp, Palette.Hairline, stubShape) else Modifier)
                    .padding(start = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                StubLabel(label, if (stub == Stub.Off) Palette.Brass else Palette.Ink, check = check, compact = compact)
            }
        }
    }
}

@Composable
private fun StubLabel(label: String, color: Color, check: Boolean, compact: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (check) Icon(Icons.Filled.Check, contentDescription = null, tint = color, modifier = Modifier.size(if (compact) 14.dp else 16.dp))
        Text(label, fontFamily = TicketFont, fontWeight = FontWeight.Bold, fontSize = if (compact) 16.sp else 18.sp, lineHeight = 18.sp, color = color, maxLines = 1)
    }
}

/** An empty dashed ticket: a place for someone who hasn't joined yet. */
@Composable
fun TicketSlot(text: String, onClick: () -> Unit) {
    Box(
        Modifier.fillMaxWidth().height(60.dp)
            .drawBehind {
                drawRoundRect(
                    color = Palette.Cream.copy(alpha = 0.32f),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()),
                    style = Stroke(width = 1.25.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx()))),
                )
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Palette.Cream, modifier = Modifier.size(20.dp))
            Text(text, style = Type.Body, fontWeight = FontWeight.Medium)
        }
    }
}

/**
 * The back of a cream ticket, for the recap: [content] on top, a perforation, then [stub].
 */
@Composable
fun RecapTicket(stub: @Composable RowScope.() -> Unit, content: @Composable ColumnScope.() -> Unit) {
    val stubHeight = 64.dp
    Column(
        Modifier.fillMaxWidth()
            .background(Palette.Cream, RecapShape(stubHeight, 8.dp))
            .drawBehind {
                val y = size.height - stubHeight.toPx()
                drawLine(
                    color = Palette.Ink.copy(alpha = 0.35f),
                    start = Offset(12.dp.toPx(), y),
                    end = Offset(size.width - 12.dp.toPx(), y),
                    strokeWidth = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(3.dp.toPx(), 4.dp.toPx())),
                )
            },
    ) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
        Row(
            Modifier.fillMaxWidth().height(stubHeight).padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            content = stub,
        )
    }
}

@Composable
fun RecapRow(label: String, value: String, last: Boolean = false) {
    Column {
        Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.Bottom) {
            Text(label, fontSize = 15.sp, color = Palette.Ink2, modifier = Modifier.weight(1f))
            Text(value, fontFamily = TicketFont, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 24.sp, color = Palette.Ink, style = TabularNumbers)
        }
        if (!last) HorizontalDivider(color = Palette.Ink.copy(alpha = 0.14f))
    }
}

// ---------- Shapes ----------

/** The part of a ticket left of the perforation: notched at top and bottom, holes down the right edge. */
class TicketBodyShape(private val notch: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(path(size, density))

    fun path(size: Size, density: Density): Path = with(density) {
        val w = size.width
        val h = size.height
        val n = notch.toPx()
        val r = 4.dp.toPx()
        val s = 2.5.dp.toPx()
        val holes = ((h - 2 * n) / 8.dp.toPx()).toInt().coerceAtLeast(1)
        val pitch = (h - 2 * n) / holes
        Path().apply {
            moveTo(r, 0f)
            lineTo(w - n, 0f)
            arcTo(Rect(Offset(w, 0f), n), 180f, -90f, false)
            var y = n
            repeat(holes) {
                val top = y + pitch / 2 - s
                lineTo(w, top)
                arcTo(Rect(Offset(w, top + s), s), -90f, -180f, false)
                y += pitch
            }
            lineTo(w, h - n)
            arcTo(Rect(Offset(w, h), n), -90f, -90f, false)
            lineTo(r, h)
            arcTo(Rect(Offset(r, h - r), r), 90f, 90f, false)
            lineTo(0f, r)
            arcTo(Rect(Offset(r, r), r), 180f, 90f, false)
            close()
        }
    }
}

/** The stub right of the perforation: the mirror of [TicketBodyShape]. */
class TicketStubShape(private val notch: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density) =
        Outline.Generic(path(size, density))

    fun path(size: Size, density: Density): Path = with(density) {
        val w = size.width
        val h = size.height
        val n = notch.toPx()
        val r = 4.dp.toPx()
        val s = 2.5.dp.toPx()
        val holes = ((h - 2 * n) / 8.dp.toPx()).toInt().coerceAtLeast(1)
        val pitch = (h - 2 * n) / holes
        Path().apply {
            moveTo(n, 0f)
            lineTo(w - r, 0f)
            arcTo(Rect(Offset(w - r, r), r), -90f, 90f, false)
            lineTo(w, h - r)
            arcTo(Rect(Offset(w - r, h - r), r), 0f, 90f, false)
            lineTo(n, h)
            arcTo(Rect(Offset(0f, h), n), 0f, -90f, false)
            var y = h - n
            repeat(holes) {
                val bottom = y - pitch / 2 + s
                lineTo(0f, bottom)
                arcTo(Rect(Offset(0f, bottom - s), s), 90f, -180f, false)
                y -= pitch
            }
            lineTo(0f, n)
            arcTo(Rect(Offset(0f, 0f), n), 90f, -90f, false)
            close()
        }
    }
}

/** A tall ticket with half-circle notches on both sides at the perforation, [stubHeight] from the bottom. */
private class RecapShape(private val stubHeight: Dp, private val notch: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline = with(density) {
        val w = size.width
        val h = size.height
        val y = h - stubHeight.toPx()
        val n = notch.toPx()
        val r = 4.dp.toPx()
        Outline.Generic(
            Path().apply {
                moveTo(r, 0f)
                lineTo(w - r, 0f)
                arcTo(Rect(Offset(w - r, r), r), -90f, 90f, false)
                lineTo(w, y - n)
                arcTo(Rect(Offset(w, y), n), -90f, -180f, false)
                lineTo(w, h - r)
                arcTo(Rect(Offset(w - r, h - r), r), 0f, 90f, false)
                lineTo(r, h)
                arcTo(Rect(Offset(r, h - r), r), 90f, 90f, false)
                lineTo(0f, y + n)
                arcTo(Rect(Offset(0f, y), n), 90f, -180f, false)
                lineTo(0f, r)
                arcTo(Rect(Offset(r, r), r), 180f, 90f, false)
                close()
            },
        )
    }
}
