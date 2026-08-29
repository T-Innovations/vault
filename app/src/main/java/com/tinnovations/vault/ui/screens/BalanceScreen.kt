package com.tinnovations.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.game.Progress
import com.tinnovations.vault.net.LeaderboardEntry
import com.tinnovations.vault.net.LeaderboardManager
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.components.BackBar
import com.tinnovations.vault.ui.components.SectionLabel
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BalanceScreen(
    progress: Progress,
    leaderboard: LeaderboardManager,
    displayName: String?,
    onBack: () -> Unit,
) {
    val totalOz = progress.totalOz
    val hundreds = totalOz / 100
    val tens = (totalOz % 100) / 10
    val ones = totalOz % 10
    val totalHeists = progress.winsPerLevel.values.sum()
    val levelsCleared = progress.winsPerLevel.count { it.value > 0 }
    val highest = progress.winsPerLevel.filter { it.value > 0 }.keys.maxOrNull() ?: 0

    LaunchedEffect(Unit) {
        leaderboard.submit(totalOz, displayName ?: "Player")
        leaderboard.loadTop(10)
    }

    Column(
        modifier = Modifier.fillMaxSize().background(VaultColors.Bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(top = 12.dp)) {
            BackBar(title = "YOUR TREASURE", onBack = onBack)
        }
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Hero
            Column(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 28.dp, elevation = 6.dp).padding(vertical = 30.dp, horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text("🪙", fontSize = 60.sp)
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("%,d".format(totalOz), style = TextStyle(brush = Brushes.gold(), fontWeight = FontWeight.Black, fontSize = 64.sp, letterSpacing = (-3).sp))
                    Spacer(Modifier.width(8.dp))
                    Text("oz", color = VaultColors.TextSoft, fontSize = 22.sp, fontWeight = FontWeight.Black)
                }
                Text("HARD-EARNED HEIST GOLD", color = VaultColors.TextSoft, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
            }
            // Stats
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile("HEISTS", "$totalHeists", Modifier.weight(1f))
                StatTile("LEVELS", "$levelsCleared/10", Modifier.weight(1f))
                StatTile("BEST", if (highest > 0) "$highest" else "—", Modifier.weight(1f))
            }
            // Stash
            SectionLabel("THE STASH", Modifier.padding(start = 4.dp, top = 6.dp))
            if (totalOz == 0) {
                Column(
                    Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 18.dp, elevation = 4.dp).padding(vertical = 36.dp, horizontal = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("🗝️", fontSize = 46.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("Empty vault", color = VaultColors.TextMuted, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    Text("Crack your first safe to start the stash.", color = VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            } else {
                if (hundreds > 0) DenomRow("LARGE BAR", hundreds, hundreds * 100, Denom.Large)
                if (tens > 0) DenomRow("BAR", tens, tens * 10, Denom.Medium)
                if (ones > 0) DenomRow("COIN", ones, ones, Denom.Coin)
            }
            // Ranking
            RankingSection(leaderboard)
        }
    }
}

@Composable
private fun StatTile(label: String, value: String, modifier: Modifier = Modifier) {
    Column(
        modifier.neumorphic(NeuStyle.Raised, cornerRadius = 14.dp, elevation = 3.dp).padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, color = VaultColors.TextSoft, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
        Text(value, color = VaultColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
    }
}

private enum class Denom { Large, Medium, Coin }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DenomRow(label: String, count: Int, oz: Int, denom: Denom) {
    val maxVisible = when (denom) { Denom.Large -> 10; Denom.Medium -> 12; Denom.Coin -> 9 }
    val visible = count.coerceAtMost(maxVisible)
    val overflow = count - visible
    Column(
        Modifier.fillMaxWidth().neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 5.dp).padding(horizontal = 16.dp, vertical = 14.dp),
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text("%,d".format(count), color = VaultColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
            Spacer(Modifier.width(6.dp))
            Text("× $label${if (count != 1) "S" else ""}", color = VaultColors.TextSoft, fontSize = 11.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text("%,d oz".format(oz), color = VaultColors.AccentDk, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.height(10.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(visible) { Bar(denom) }
            if (overflow > 0) {
                Box(
                    Modifier.neumorphic(NeuStyle.Recessed, cornerRadius = 12.dp, elevation = 1.dp).padding(horizontal = 10.dp, vertical = 4.dp),
                ) { Text("+$overflow", color = VaultColors.TextSoft, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 1.sp) }
            }
        }
    }
}

@Composable
private fun Bar(denom: Denom) {
    when (denom) {
        Denom.Coin -> Box(
            Modifier.neuRaisedShadow(12.dp, 1.dp).size(24.dp).clip(CircleShape).background(Brushes.gold()),
            contentAlignment = Alignment.Center,
        ) { Text("1", color = VaultColors.AccentInk, fontSize = 9.sp, fontWeight = FontWeight.Black) }
        else -> {
            val w: Dp = if (denom == Denom.Large) 64.dp else 42.dp
            val h: Dp = if (denom == Denom.Large) 30.dp else 20.dp
            Box(
                Modifier.neuRaisedShadow(3.dp, 2.dp).size(w, h).clip(RoundedCornerShape(3.dp)).background(Brushes.gold()),
                contentAlignment = Alignment.Center,
            ) { Text(if (denom == Denom.Large) "100" else "10", color = VaultColors.AccentInk, fontSize = (if (denom == Denom.Large) 11 else 9).sp, fontWeight = FontWeight.Black) }
        }
    }
}

// ─── RANKING ──────────────────────────────────────────────────────────────────
@Composable
private fun RankingSection(leaderboard: LeaderboardManager) {
    val top by leaderboard.top.collectAsState()
    val me by leaderboard.me.collectAsState()
    val loading by leaderboard.loading.collectAsState()
    val error by leaderboard.error.collectAsState()

    Row(Modifier.fillMaxWidth().padding(start = 4.dp, top = 14.dp), verticalAlignment = Alignment.CenterVertically) {
        SectionLabel("RANKING · TOP 10")
        Spacer(Modifier.weight(1f))
        if (loading) CircularProgressIndicator(color = VaultColors.AccentDk, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
    }
    when {
        top.isEmpty() && me == null && loading ->
            RankingEmpty("⏳", "Loading ranking…", "Fetching the top crackers.")
        top.isEmpty() && me == null && error != null ->
            RankingEmpty("📶", "Ranking unavailable", "$error\nSign in with Google to appear on the board.")
        top.isEmpty() && me == null ->
            RankingEmpty("🪙", "Be the first on the board", "Crack a vault or win a duel to submit your first score.")
        else -> Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 4.dp)) {
            top.forEach { RankingRow(it) }
            val m = me
            if (m != null && top.none { it.uid == m.uid }) {
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), horizontalArrangement = Arrangement.Center) {
                    Text("· · ·", color = VaultColors.TextSoft)
                }
                RankingRow(m)
            }
            Text("Names shown are your Google account names. See About → Privacy for details.",
                color = VaultColors.TextSoft, fontSize = 10.sp, fontWeight = FontWeight.SemiBold,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp))
        }
    }
}

@Composable
private fun RankingRow(e: LeaderboardEntry) {
    val medal = when (e.rank) { 1 -> "🥇"; 2 -> "🥈"; 3 -> "🥉"; else -> null }
    Row(
        Modifier.fillMaxWidth()
            .then(if (e.isLocalPlayer) Modifier.neumorphic(NeuStyle.Recessed, cornerRadius = 14.dp, elevation = 3.dp) else Modifier.neumorphic(NeuStyle.Raised, cornerRadius = 14.dp, elevation = 4.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.then(if (e.isLocalPlayer) Modifier.neuRaisedShadow(36.dp, 2.dp) else Modifier).size(36.dp).clip(CircleShape)
                .background(if (e.isLocalPlayer) Brushes.goldSoft() else androidx.compose.ui.graphics.SolidColor(VaultColors.Bg)),
            contentAlignment = Alignment.Center,
        ) {
            if (medal != null) Text(medal, fontSize = 18.sp)
            else Text(if (e.rank > 0) "#${e.rank}" else "—", color = if (e.isLocalPlayer) VaultColors.AccentInk else VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.Black)
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(e.name, color = VaultColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Black, maxLines = 1)
                if (e.isLocalPlayer) {
                    Spacer(Modifier.width(5.dp))
                    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Brushes.goldSoft()).padding(horizontal = 6.dp, vertical = 1.dp)) {
                        Text("YOU", color = VaultColors.AccentInk, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text("Google account", color = VaultColors.TextSoft.copy(alpha = 0.7f), fontSize = 10.sp)
        }
        Row(
            Modifier.clip(RoundedCornerShape(20.dp)).background(Brushes.goldSoft()).padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("🪙 ", fontSize = 12.sp)
            Text("%,d".format(e.oz), color = VaultColors.AccentInk, fontSize = 13.sp, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun RankingEmpty(icon: String, title: String, body: String) {
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp).neumorphic(NeuStyle.Recessed, cornerRadius = 18.dp, elevation = 4.dp).padding(vertical = 30.dp, horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(icon, fontSize = 38.sp)
        Spacer(Modifier.height(8.dp))
        Text(title, color = VaultColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Black)
        Text(body, color = VaultColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
    }
}
