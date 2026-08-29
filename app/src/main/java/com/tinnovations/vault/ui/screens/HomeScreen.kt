package com.tinnovations.vault.ui.screens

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.game.GameLogic
import com.tinnovations.vault.game.LevelMeta
import com.tinnovations.vault.game.Progress
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.components.NeuIconButton
import com.tinnovations.vault.ui.components.SectionLabel
import com.tinnovations.vault.ui.components.VaultWordmark
import com.tinnovations.vault.ui.components.pressable
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

@Composable
fun HomeScreen(
    progress: Progress,
    displayName: String?,
    onStartLevel: (Int) -> Unit,
    onStartDuel: () -> Unit,
    onShowBalance: () -> Unit,
    onShowAbout: () -> Unit,
) {
    Box(Modifier.fillMaxSize().background(VaultColors.Bg)) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(bottom = 50.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(24.dp))
            // Header
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("WELCOME BACK", color = VaultColors.TextSoft, fontSize = 11.sp,
                    letterSpacing = 5.sp, fontWeight = FontWeight.Black)
                Spacer(Modifier.height(4.dp))
                VaultWordmark(fontSize = 42.sp)
                Spacer(Modifier.height(2.dp))
                Text("THE HEIST GAME", color = VaultColors.TextMuted, fontSize = 11.sp,
                    letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
                if (!displayName.isNullOrBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text("@$displayName", color = VaultColors.AccentDk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }

            Column(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Spacer(Modifier.height(0.dp))
                BalanceCard(progress.totalOz, onShowBalance)
                ProgressStrip(progress.maxUnlocked)
                DuelCta(onStartDuel)
                SectionLabel("TARGETS", Modifier.padding(start = 4.dp, top = 6.dp))
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    for (n in 1..progress.maxUnlocked) {
                        LevelCard(
                            level = n,
                            isLatest = n == progress.maxUnlocked && n < 10,
                            reward = progress.reward(n),
                            onClick = { onStartLevel(n) },
                        )
                    }
                    if (progress.maxUnlocked < 10) {
                        LockedLevelCard(level = progress.maxUnlocked + 1, prevLevel = progress.maxUnlocked)
                    }
                    if (progress.maxUnlocked < 9) {
                        val remaining = 10 - progress.maxUnlocked - 1
                        Text(
                            "$remaining more vault${if (remaining != 1) "s" else ""} locked",
                            color = VaultColors.TextSoft.copy(alpha = 0.6f),
                            fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                        )
                    }
                }
            }
        }
        // Info button (top-right overlay)
        Box(Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 18.dp)) {
            NeuIconButton("ⓘ", onClick = onShowAbout)
        }
    }
}

@Composable
private fun BalanceCard(totalOz: Int, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .neumorphic(NeuStyle.Recessed, cornerRadius = 22.dp, elevation = 6.dp)
            .pressable(onClick)
            .padding(horizontal = 22.dp, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text("YOUR BALANCE  ›", color = VaultColors.TextSoft, fontSize = 10.sp,
                letterSpacing = 3.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.height(4.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    "%,d".format(totalOz),
                    style = TextStyle(brush = Brushes.goldDeep(), fontWeight = FontWeight.Black,
                        fontSize = 34.sp, letterSpacing = (-1.5).sp),
                )
                Spacer(Modifier.width(5.dp))
                Text("oz", color = VaultColors.TextSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }
        Box(
            Modifier.neuRaisedShadow(50.dp, 2.dp).size(50.dp).clip(CircleShape).background(Brushes.gold()),
            contentAlignment = Alignment.Center,
        ) { Text("🪙", fontSize = 22.sp) }
    }
}

@Composable
private fun ProgressStrip(maxUnlocked: Int) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .neumorphic(NeuStyle.Raised, cornerRadius = 16.dp, elevation = 4.dp)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text("🔓", fontSize = 13.sp)
        Spacer(Modifier.width(8.dp))
        Text("UNLOCKED", color = VaultColors.TextSoft, fontSize = 11.sp,
            letterSpacing = 2.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.weight(1f))
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            for (n in GameLogic.ALL_LEVELS) {
                val unlocked = n <= maxUnlocked
                Box(
                    Modifier.size(width = 13.dp, height = 6.dp).clip(RoundedCornerShape(3.dp))
                        .background(if (unlocked) Brushes.goldSoft() else SolidColor(VaultColors.BgDark.copy(alpha = 0.5f))),
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text("$maxUnlocked/10", color = VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun DuelCta(onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 5.dp)
            .pressable(onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.neuRaisedShadow(14.dp, 2.dp).size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brushes.green()),
            contentAlignment = Alignment.Center,
        ) { Text("⚔️", fontSize = 22.sp) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Duel mode", color = VaultColors.Text, fontSize = 15.sp,
                    fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
                Spacer(Modifier.width(6.dp))
                Box(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(Brushes.goldSoft())
                        .padding(horizontal = 7.dp, vertical = 2.dp),
                ) {
                    Text("ONLINE", color = VaultColors.AccentInk, fontSize = 9.sp,
                        letterSpacing = 1.sp, fontWeight = FontWeight.Black)
                }
            }
            Text("Vs. Computer · Pass-and-Play · Online duels & Group Heist",
                color = VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Text("›", color = VaultColors.TextSoft, fontSize = 18.sp)
    }
}

@Composable
private fun LevelCard(level: Int, isLatest: Boolean, reward: Int, onClick: () -> Unit) {
    val depleted = reward == 0
    Row(
        modifier = Modifier.fillMaxWidth()
            .neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 5.dp)
            .pressable(onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.neuRaisedShadow(14.dp, 2.dp).size(46.dp).clip(RoundedCornerShape(14.dp)).background(Brushes.goldSoft()),
            contentAlignment = Alignment.Center,
        ) {
            Text(level.toString(), color = VaultColors.AccentInk, fontSize = 20.sp,
                fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("$level digit${if (level > 1) "s" else ""}", color = VaultColors.Text,
                    fontSize = 15.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp)
                if (isLatest) {
                    Spacer(Modifier.width(7.dp))
                    Box(
                        Modifier.clip(RoundedCornerShape(20.dp)).background(Brushes.goldSoft())
                            .padding(horizontal = 7.dp, vertical = 2.dp),
                    ) {
                        Text("NEW", color = VaultColors.AccentInk, fontSize = 9.sp,
                            letterSpacing = 1.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text(LevelMeta.label(level), color = VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Box(
            Modifier.neuRaisedShadow(20.dp, 1.dp).clip(RoundedCornerShape(20.dp))
                .background(if (depleted) SolidColor(VaultColors.Bg) else Brushes.goldSoft())
                .padding(horizontal = 11.dp, vertical = 5.dp),
        ) {
            Text("🪙 ${if (depleted) "—" else reward}",
                color = if (depleted) VaultColors.TextSoft else VaultColors.AccentInk,
                fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun LockedLevelCard(level: Int, prevLevel: Int) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .neumorphic(NeuStyle.Recessed, cornerRadius = 18.dp, elevation = 4.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(46.dp).neumorphic(NeuStyle.Recessed, cornerRadius = 14.dp, elevation = 2.dp),
            contentAlignment = Alignment.Center,
        ) { Text("🔒", fontSize = 20.sp) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text("$level digit${if (level > 1) "s" else ""}", color = VaultColors.TextSoft,
                fontSize = 15.sp, fontWeight = FontWeight.Black)
            Text("Crack $prevLevel digit${if (prevLevel > 1) "s" else ""} to unlock",
                color = VaultColors.TextSoft.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}
