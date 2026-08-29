package com.tinnovations.vault.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.game.GameLogic
import com.tinnovations.vault.game.Pad
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.TagColor
import com.tinnovations.vault.ui.theme.VaultColors

// ─── FEEDBACK DOTS ────────────────────────────────────────────────────────────
@Composable
fun FeedbackDots(exact: Int, misplaced: Int, total: Int) {
    val cols = when {
        total <= 2 -> total
        total <= 4 -> 2
        total <= 6 -> 3
        total <= 9 -> 4
        else -> 5
    }
    val rows = (total + cols - 1) / cols
    Column(verticalArrangement = Arrangement.spacedBy(3.dp), horizontalAlignment = Alignment.End) {
        for (r in 0 until rows) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                for (c in 0 until cols) {
                    val i = r * cols + c
                    if (i >= total) break
                    val brush = when {
                        i < exact -> Brushes.green()
                        i < exact + misplaced -> Brushes.goldSoft()
                        else -> SolidColor(VaultColors.Bg)
                    }
                    val empty = i >= exact + misplaced
                    Box(
                        Modifier
                            .size(11.dp)
                            .clip(androidx.compose.foundation.shape.CircleShape)
                            .background(brush)
                            .then(if (empty) Modifier.border(1.dp, VaultColors.BgDark, androidx.compose.foundation.shape.CircleShape) else Modifier),
                    )
                }
            }
        }
    }
}

// ─── GUESS ROW ────────────────────────────────────────────────────────────────
@Composable
fun GuessRow(
    slots: List<Int?>,
    feedback: GameLogic.Feedback?,
    isCurrent: Boolean,
    codeLength: Int,
    digitTags: Map<Int, TagColor>,
    selectedIndex: Int? = null,
    onSelectIndex: ((Int) -> Unit)? = null,
) {
    val pegSize: Dp = when {
        codeLength == 1 -> 32.dp
        codeLength <= 3 -> 28.dp
        codeLength <= 5 -> 24.dp
        codeLength <= 7 -> 20.dp
        codeLength <= 9 -> 17.dp
        else -> 15.dp
    }
    val gap = if (codeLength > 7) 2.dp else if (codeLength > 5) 3.dp else 4.dp

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neumorphic(NeuStyle.Recessed, cornerRadius = 14.dp, elevation = 4.dp)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(gap)) {
            for (i in 0 until codeLength) {
                val d = slots.getOrNull(i)
                val selected = isCurrent && selectedIndex == i
                Box(contentAlignment = Alignment.Center) {
                    if (selected) {
                        Box(
                            Modifier
                                .size(pegSize + 6.dp)
                                .border(2.5.dp, VaultColors.AccentDk, androidx.compose.foundation.shape.CircleShape),
                        )
                    }
                    val pegMod = if (isCurrent && onSelectIndex != null) {
                        Modifier.pressable { onSelectIndex(i) }
                    } else Modifier
                    Box(pegMod) { DigitPeg(d, pegSize, digitTags) }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        if (feedback != null) {
            FeedbackDots(feedback.exact, feedback.misplaced, codeLength)
        } else {
            Spacer(Modifier.width(24.dp))
        }
    }
}

@Composable
private fun DigitPeg(d: Int?, pegSize: Dp, digitTags: Map<Int, TagColor>) {
    val shape = androidx.compose.foundation.shape.CircleShape
    if (d != null) {
        val tag = digitTags[d] ?: TagColor.Yellow
        Box(
            Modifier
                .neuRaisedShadow(cornerRadius = pegSize, elevation = 2.dp)
                .size(pegSize)
                .clip(shape)
                .background(tag.gradient(), shape),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                d.toString(),
                color = tag.ink,
                fontWeight = FontWeight.Black,
                fontSize = (pegSize.value * 0.45f).sp,
            )
        }
    } else {
        Box(
            Modifier
                .size(pegSize)
                .neumorphic(NeuStyle.Recessed, cornerRadius = pegSize, elevation = 1.5.dp),
        )
    }
}

// ─── DIGIT BUTTON (numpad key) ────────────────────────────────────────────────
@Composable
fun DigitButton(
    digit: Int,
    used: Boolean,
    tag: TagColor,
    onTap: () -> Unit,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var pressed by remember { mutableStateOf(false) }
    var suppressNextTap by remember { mutableStateOf(false) }
    val shape = androidx.compose.foundation.shape.CircleShape

    Box(
        modifier = modifier
            .size(52.dp)
            .scale(if (pressed) 0.94f else 1f)
            .alpha(if (used) 0.45f else 1f)
            .then(if (used) Modifier else Modifier.neuRaisedShadow(cornerRadius = 52.dp, elevation = 2.dp))
            .clip(shape)
            .background(if (used) SolidColor(VaultColors.Bg) else tag.gradient(), shape)
            .pointerInput(used, digit) {
                detectTapGestures(
                    onPress = {
                        if (!used) {
                            pressed = true
                            try { tryAwaitRelease() } finally { pressed = false }
                        }
                    },
                    onTap = {
                        if (suppressNextTap) { suppressNextTap = false; return@detectTapGestures }
                        if (!used) onTap()
                    },
                    onLongPress = {
                        if (!used) {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            suppressNextTap = true
                            onLongPress()
                        }
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            digit.toString(),
            color = if (used) VaultColors.TextSoft else tag.ink,
            fontWeight = FontWeight.Black,
            fontSize = 20.sp,
        )
    }
}

// ─── DIGIT COLOR PICKER ───────────────────────────────────────────────────────
private object DownTriangle : Shape {
    override fun createOutline(
        size: androidx.compose.ui.geometry.Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = Outline.Generic(Path().apply {
        moveTo(size.width / 2f, size.height)
        lineTo(0f, 0f)
        lineTo(size.width, 0f)
        close()
    })
}

@Composable
fun DigitColorPicker(
    digit: Int,
    selected: TagColor,
    onPick: (TagColor) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Column(
            modifier = Modifier
                .width(176.dp)
                .neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 8.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                "TAG DIGIT $digit",
                color = VaultColors.TextSoft, fontSize = 9.sp,
                letterSpacing = 2.sp, fontWeight = FontWeight.Black,
            )
            TagColor.entries.forEach { t ->
                SwatchRow(t, selected) {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onPick(t)
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(VaultColors.BgDark.copy(alpha = 0.4f)))
            Box(
                Modifier.fillMaxWidth().height(26.dp).pressable(onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text("Cancel", color = VaultColors.TextSoft, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        // Little tail pointing down toward the keypad.
        Box(
            Modifier
                .offset(y = (-1).dp)
                .size(width = 16.dp, height = 9.dp)
                .background(VaultColors.Bg, DownTriangle),
        )
    }
}

@Composable
private fun SwatchRow(tag: TagColor, selected: TagColor, onClick: () -> Unit) {
    val (title, hint) = swatchLabel(tag)
    val isSel = tag == selected
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
            .background(if (isSel) VaultColors.BgLight.copy(alpha = 0.6f) else Color.Transparent)
            .pressable(onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier
                .neuRaisedShadow(cornerRadius = 28.dp, elevation = 1.dp)
                .size(28.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .background(tag.gradient(), androidx.compose.foundation.shape.CircleShape)
                .then(if (isSel) Modifier.border(2.5.dp, VaultColors.Text, androidx.compose.foundation.shape.CircleShape) else Modifier),
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(title, color = VaultColors.Text, fontSize = 12.sp, fontWeight = FontWeight.Black)
            Text(hint, color = VaultColors.TextSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
        }
        if (isSel) {
            Text("✓", color = VaultColors.AccentDk, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

private fun swatchLabel(t: TagColor): Pair<String, String> = when (t) {
    TagColor.Yellow -> "Unknown" to "Default · no guess yet"
    TagColor.Red -> "Out" to "Definitely not in the code"
    TagColor.Green -> "In" to "Likely in the code"
    TagColor.Grey -> "Probably out" to "Leaning no — not sure"
}

// ─── NUMPAD ───────────────────────────────────────────────────────────────────
// Two rows of five large keys (0–4 / 5–9) + delete & submit. Owns the floating
// color-tag picker, which hovers directly above the keypad (never over a key),
// exactly like iOS. State is hoisted: the caller owns slots/cursor/tags.
@Composable
fun Numpad(
    slots: List<Int?>,
    cursor: Int,
    digitTags: Map<Int, TagColor>,
    length: Int,
    submitLabel: String,
    sound: SoundEngine,
    onChange: (List<Int?>, Int) -> Unit,
    onTagChange: (Int, TagColor) -> Unit,
    onSubmit: () -> Unit,
    enabled: Boolean = true,
) {
    var pickerDigit by remember { mutableStateOf<Int?>(null) }
    var pickerHeightPx by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current
    val complete = Pad.isComplete(slots)
    val isEmpty = Pad.values(slots).isEmpty()

    fun handleTap(d: Int) {
        if (!enabled) return
        // If a picker is open, the first tap just dismisses it (matches iOS).
        if (pickerDigit != null) { pickerDigit = null; return }
        sound.digit()
        val s = Pad.place(slots, cursor, d)
        onChange(s.slots, s.cursor)
    }

    Box {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .neumorphic(NeuStyle.Recessed, cornerRadius = 18.dp, elevation = 4.dp)
                .alpha(if (enabled) 1f else 0.55f)
                .padding(horizontal = 10.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            DigitRow(0..4, slots, digitTags, enabled, onTap = { handleTap(it) }, onLongPress = { pickerDigit = it })
            DigitRow(5..9, slots, digitTags, enabled, onTap = { handleTap(it) }, onLongPress = { pickerDigit = it })
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                // Delete
                Box(
                    Modifier
                        .weight(1f)
                        .height(44.dp)
                        .neumorphic(NeuStyle.Raised, cornerRadius = 14.dp, elevation = 2.dp)
                        .alpha(if (isEmpty) 0.4f else 1f)
                        .pressable {
                            if (enabled && !isEmpty) {
                                sound.delete()
                                val s = Pad.delete(slots, cursor); onChange(s.slots, s.cursor)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) { Text("⌫", fontSize = 18.sp, color = VaultColors.TextSoft, fontWeight = FontWeight.Bold) }
                // Submit
                val shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp)
                Box(
                    Modifier
                        .weight(3f)
                        .height(44.dp)
                        .then(if (complete) Modifier.neuRaisedShadow(14.dp, 2.dp) else Modifier)
                        .clip(shape)
                        .background(if (complete) Brushes.goldSoft() else SolidColor(VaultColors.Bg), shape)
                        .alpha(if (complete) 1f else 0.5f)
                        .pressable { if (enabled && complete) onSubmit() },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        submitLabel,
                        color = if (complete) VaultColors.AccentInk else VaultColors.TextSoft,
                        fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp,
                    )
                }
            }
        }

        // Floating color-tag picker, measured and offset fully above the keypad.
        val pd = pickerDigit
        if (pd != null) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .zIndex(100f)
                    .offset { IntOffset(0, -(pickerHeightPx + with(density) { 12.dp.roundToPx() })) }
                    .onSizeChanged { pickerHeightPx = it.height },
            ) {
                DigitColorPicker(
                    digit = pd,
                    selected = digitTags[pd] ?: TagColor.Yellow,
                    onPick = { newTag -> onTagChange(pd, newTag); pickerDigit = null },
                    onDismiss = { pickerDigit = null },
                )
            }
        }
    }
}

@Composable
private fun DigitRow(
    range: IntRange,
    slots: List<Int?>,
    digitTags: Map<Int, TagColor>,
    enabled: Boolean,
    onTap: (Int) -> Unit,
    onLongPress: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (d in range) {
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                DigitButton(
                    digit = d,
                    used = Pad.contains(slots, d) || !enabled,
                    tag = digitTags[d] ?: TagColor.Yellow,
                    onTap = { onTap(d) },
                    onLongPress = { onLongPress(d) },
                )
            }
        }
    }
}
