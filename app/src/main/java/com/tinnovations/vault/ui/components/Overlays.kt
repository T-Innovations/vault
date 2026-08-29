package com.tinnovations.vault.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.game.GameLogic
import com.tinnovations.vault.game.LevelMeta
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

// ─── ALARM FLASH OVERLAY ──────────────────────────────────────────────────────
// Full-screen red pulse shown when the player trips the alarm (runs out of
// attempts). The parent removes it after a couple of seconds. iOS AlarmFlashOverlay.
@Composable
fun AlarmFlashOverlay() {
    val t = rememberInfiniteTransition(label = "alarm")
    val on by t.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(260, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse",
    )
    Box(
        Modifier.fillMaxSize().background(VaultColors.Red.copy(alpha = 0.40f * on)),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("🚨", fontSize = 64.sp, modifier = Modifier.scale(0.9f + 0.22f * on))
            Spacer(Modifier.height(10.dp))
            Text(
                "ALARM TRIPPED",
                color = VaultColors.White.copy(alpha = 0.55f + 0.45f * on),
                fontSize = 16.sp, letterSpacing = 4.sp, fontWeight = FontWeight.Black,
            )
        }
    }
}

// ─── VAULT OPENED CELEBRATION ─────────────────────────────────────────────────
@Composable
fun VaultOpenedCelebration(
    newLevel: Int?,
    ozEarned: Int,
    sound: SoundEngine,
    onDone: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visible = true
        sound.unlock()
    }
    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.7f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "celebrate-scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = tween(250),
        label = "celebrate-alpha",
    )

    Box(
        Modifier.fillMaxSize().background(VaultColors.Bg.copy(alpha = 0.95f)),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.scale(scale).alpha(alpha).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            Text(
                "VAULT OPENED",
                color = VaultColors.TextSoft, fontSize = 11.sp,
                letterSpacing = 5.sp, fontWeight = FontWeight.Black,
            )
            Row(
                modifier = Modifier
                    .neuRaisedShadow(24.dp, 6.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Brushes.gold(), RoundedCornerShape(24.dp))
                    .padding(horizontal = 38.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text("🪙", fontSize = 36.sp)
                Text(
                    "+$ozEarned oz",
                    color = VaultColors.AccentInk, fontSize = 32.sp,
                    fontWeight = FontWeight.Black, letterSpacing = (-1).sp,
                )
            }
            if (newLevel != null) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        "NEW LEVEL UNLOCKED",
                        color = VaultColors.TextSoft, fontSize = 11.sp,
                        letterSpacing = 4.sp, fontWeight = FontWeight.Black,
                    )
                    Text(
                        "Level $newLevel — ${LevelMeta.label(newLevel)}",
                        color = VaultColors.Text, fontSize = 22.sp,
                        fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp,
                    )
                    Text(
                        "$newLevel digits · $newLevel oz per heist",
                        color = VaultColors.TextMuted, fontSize = 13.sp,
                    )
                }
            }
            Box(
                Modifier
                    .neuRaisedShadow(18.dp, 3.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Brushes.goldSoft(), RoundedCornerShape(18.dp))
                    .pressable(onDone)
                    .padding(horizontal = 32.dp, vertical = 14.dp),
            ) {
                Text(
                    if (newLevel != null) "Crack next vault →" else "Collect loot",
                    color = VaultColors.AccentInk, fontSize = 14.sp,
                    letterSpacing = 1.sp, fontWeight = FontWeight.Black,
                )
            }
        }
    }
}

// ─── HOW TO PLAY (sheet content) ──────────────────────────────────────────────
@Composable
fun HowToPlayContent(codeLength: Int, onClose: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(VaultColors.Bg)
            .padding(22.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("HEIST PROTOCOL", color = VaultColors.TextSoft, fontSize = 11.sp,
            letterSpacing = 4.sp, fontWeight = FontWeight.Black)
        Text("How to crack it", color = VaultColors.Text, fontSize = 22.sp,
            fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
        Text(
            "Crack the $codeLength-digit safe combination. Each digit (0–9) appears at most once.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
        )
        Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
            LegendRow(Brushes.green(), "Right number, right slot")
            LegendRow(Brushes.goldSoft(), "Right number, wrong slot")
            LegendRow(null, "Number not in the combo")
        }
        Text(
            "${GameLogic.maxGuesses(codeLength)} attempts. Crack it and pocket up to $codeLength oz.",
            color = VaultColors.TextSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        )
        Text(
            "💡 Tip: press and hold a digit to tag it green / red / grey — useful for tracking what's a hit, miss, or doubt.",
            color = VaultColors.TextSoft, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
        )
        Box(
            Modifier
                .fillMaxWidth()
                .neuRaisedShadow(14.dp, 3.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Brushes.goldSoft(), RoundedCornerShape(14.dp))
                .pressable(onClose)
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Got it", color = VaultColors.AccentInk, fontSize = 14.sp,
                fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
        }
    }
}

@Composable
private fun LegendRow(brush: Brush?, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        if (brush != null) {
            Box(Modifier.size(14.dp).clip(CircleShape).background(brush))
        } else {
            Box(Modifier.size(14.dp).neumorphic(NeuStyle.Recessed, cornerRadius = 7.dp, elevation = 1.dp))
        }
        Text(label, color = VaultColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
    }
}
