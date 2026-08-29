package com.tinnovations.vault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

// ─── VAULT WORDMARK ───────────────────────────────────────────────────────────
// Stylised "VAULT" with a vertical text→gold-dark gradient (iOS VaultWordmark).
@Composable
fun VaultWordmark(fontSize: TextUnit = 42.sp, modifier: Modifier = Modifier) {
    Text(
        text = "VAULT",
        modifier = modifier,
        style = TextStyle(
            brush = Brushes.title(),
            fontWeight = FontWeight.Black,
            fontSize = fontSize,
            letterSpacing = (-fontSize.value * 0.05f).sp,
        ),
    )
}

// ─── OZ BADGE ─────────────────────────────────────────────────────────────────
enum class OzSize { Small, Normal, Big }

@Composable
fun OzBadge(amount: Int, size: OzSize = OzSize.Normal) {
    val fs = when (size) { OzSize.Big -> 22f; OzSize.Small -> 12f; else -> 15f }
    val padH = when (size) { OzSize.Big -> 22.dp; OzSize.Small -> 10.dp; else -> 14.dp }
    val padV = when (size) { OzSize.Big -> 10.dp; OzSize.Small -> 4.dp; else -> 6.dp }
    Row(
        modifier = Modifier
            .neuRaisedShadow(cornerRadius = 100.dp, elevation = 3.dp)
            .clip(CircleShape)
            .background(Brushes.gold(), CircleShape)
            .padding(horizontal = padH, vertical = padV),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🪙", fontSize = (fs * 0.95f).sp)
        Spacer(Modifier.width(7.dp))
        Text(
            "%,d".format(amount),
            color = VaultColors.AccentInk,
            fontWeight = FontWeight.Black,
            fontSize = fs.sp,
        )
        Spacer(Modifier.width(3.dp))
        Text(
            "oz",
            color = VaultColors.AccentInk.copy(alpha = 0.7f),
            fontWeight = FontWeight.SemiBold,
            fontSize = (fs * 0.7f).sp,
        )
    }
}

// ─── BACK BAR ─────────────────────────────────────────────────────────────────
// "‹ Back" pill on the left, centered (sub)title, optional trailing control on
// the right (e.g. a Forfeit button). Matches iOS BackBar.
@Composable
fun BackBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    backLabel: String = "‹ Back",
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .neuRaisedShadow(cornerRadius = 11.dp, elevation = 2.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(VaultColors.Bg, RoundedCornerShape(11.dp))
                .pressable(onBack)
                .padding(horizontal = 13.dp, vertical = 7.dp),
        ) {
            Text(backLabel, color = VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.weight(1f))
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (subtitle != null) {
                Text(
                    subtitle, color = VaultColors.TextSoft, fontSize = 11.sp,
                    letterSpacing = 4.sp, fontWeight = FontWeight.Black,
                )
            }
            Text(
                title, color = VaultColors.Text, fontSize = 14.sp,
                fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp,
            )
        }
        Spacer(Modifier.weight(1f))
        Box(Modifier.widthIn(min = 62.dp), contentAlignment = Alignment.CenterEnd) {
            trailing?.invoke()
        }
    }
}

// ─── NEU BUTTON (raised, press-animated) ──────────────────────────────────────
@Composable
fun NeuButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    gold: Boolean = false,
    enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit,
) {
    var pressed by remember { mutableStateOf(false) }
    val elev = if (pressed) 2.dp else 6.dp
    val shape = RoundedCornerShape(14.dp)
    val base = modifier
        .fillMaxWidth()
        .scale(if (pressed) 0.99f else 1f)
    val styled = if (gold) {
        base.neuRaisedShadow(14.dp, elev).clip(shape).background(Brushes.goldSoft(), shape)
    } else {
        base.neumorphic(NeuStyle.Raised, cornerRadius = 14.dp, elevation = elev)
    }
    Row(
        modifier = styled
            .pressableTracked(enabled = enabled, onClick = onClick) { pressed = it }
            .padding(vertical = 12.dp, horizontal = 18.dp)
            .then(if (enabled) Modifier else Modifier),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

// ─── NEU ICON BUTTON (toolbar) ────────────────────────────────────────────────
@Composable
fun NeuIconButton(label: String, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val elev = if (pressed) 2.dp else 5.dp
    Box(
        modifier = Modifier
            .size(34.dp)
            .neumorphic(NeuStyle.Raised, cornerRadius = 12.dp, elevation = elev)
            .pressableTracked(enabled = true, onClick = onClick) { pressed = it },
        contentAlignment = Alignment.Center,
    ) {
        Text(label, color = VaultColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Black)
    }
}

// ─── SOFT BUTTON (compact raised) ─────────────────────────────────────────────
@Composable
fun SoftButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    var pressed by remember { mutableStateOf(false) }
    val elev = if (pressed) 2.dp else 4.dp
    Box(
        modifier = modifier
            .neumorphic(NeuStyle.Raised, cornerRadius = 11.dp, elevation = elev)
            .pressableTracked(enabled = true, onClick = onClick) { pressed = it }
            .padding(horizontal = 13.dp, vertical = 7.dp),
    ) {
        Text(text, color = VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Bold)
    }
}

// ─── GOLD PILL BUTTON ─────────────────────────────────────────────────────────
@Composable
fun GoldButton(text: String, enabled: Boolean = true, modifier: Modifier = Modifier, onClick: () -> Unit) {
    val shape = RoundedCornerShape(14.dp)
    Box(
        modifier = modifier
            .height(48.dp)
            .then(if (enabled) Modifier.neuRaisedShadow(14.dp, 3.dp) else Modifier)
            .clip(shape)
            .background(if (enabled) Brushes.goldSoft() else Brush.linearGradient(listOf(VaultColors.Bg, VaultColors.Bg)), shape)
            .pressable(if (enabled) onClick else ({}))
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            color = if (enabled) VaultColors.AccentInk else VaultColors.TextSoft,
            fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 0.5.sp,
        )
    }
}

// ─── SECTION LABEL ────────────────────────────────────────────────────────────
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text, color = VaultColors.TextSoft, fontSize = 11.sp,
        letterSpacing = 3.sp, fontWeight = FontWeight.Black,
        modifier = modifier, textAlign = TextAlign.Start,
    )
}

// ─── VAULT PROGRESS BAR ───────────────────────────────────────────────────────
// Recessed neumorphic track with a gradient fill (iOS VaultProgressStyle).
@Composable
fun VaultProgress(fraction: Float, brush: Brush, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(8.dp)
            .neumorphic(NeuStyle.Recessed, cornerRadius = 5.dp, elevation = 1.dp)
            .padding(1.5.dp),
        contentAlignment = Alignment.CenterStart,
    ) {
        Box(
            Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(brush),
        )
    }
}

// ─── PRESS HELPERS ────────────────────────────────────────────────────────────
// Tap with no press-state feedback.
fun Modifier.pressable(onClick: () -> Unit): Modifier =
    this.pointerInput(onClick) { detectTapGestures(onTap = { onClick() }) }

// Tap that reports pressed-state so the caller can animate elevation/scale.
fun Modifier.pressableTracked(
    enabled: Boolean,
    onClick: () -> Unit,
    onPressedChange: (Boolean) -> Unit,
): Modifier = this.pointerInput(enabled, onClick) {
    if (!enabled) return@pointerInput
    detectTapGestures(
        onPress = {
            onPressedChange(true)
            try {
                tryAwaitRelease()
            } finally {
                onPressedChange(false)
            }
        },
        onTap = { onClick() },
    )
}
