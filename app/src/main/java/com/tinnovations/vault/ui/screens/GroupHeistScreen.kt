package com.tinnovations.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.game.GameLogic
import com.tinnovations.vault.game.Pad
import com.tinnovations.vault.net.GroupStage
import com.tinnovations.vault.net.GroupHeistManager
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.components.BackBar
import com.tinnovations.vault.ui.components.FeedbackDots
import com.tinnovations.vault.ui.components.GuessRow
import com.tinnovations.vault.ui.components.NeuButton
import com.tinnovations.vault.ui.components.Numpad
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.TagColor
import com.tinnovations.vault.ui.theme.VaultColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GroupHeistScreen(
    manager: GroupHeistManager,
    sound: SoundEngine,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    onHome: () -> Unit,
    onResult: (Boolean) -> Unit,
) {
    val state by manager.state.collectAsState()
    LaunchedEffect(Unit) { manager.start(4) }
    DisposableEffect(Unit) { onDispose { manager.leave() } }

    var awarded by remember { mutableStateOf(false) }
    LaunchedEffect(state.stage) {
        if (state.stage == GroupStage.Done && !awarded) {
            awarded = true
            val won = state.winnerUid != null && state.winnerUid == state.myUid
            if (won) sound.win() else sound.lose()
            onResult(won)
        }
    }

    val len = state.codeLength
    var slots by remember(state.stage, len) { mutableStateOf(Pad.empty(len)) }
    var cursor by remember(state.stage, len) { mutableIntStateOf(0) }
    var tags by remember { mutableStateOf((0..9).associateWith { TagColor.Yellow }) }

    Box(Modifier.fillMaxSize().background(VaultColors.Bg)) {
        Column(Modifier.fillMaxSize().widthIn(max = 460.dp)) {
            BackBar(title = "Group Heist", subtitle = "ONLINE", onBack = onHome)
            when (state.stage) {
                GroupStage.Unavailable, GroupStage.Error -> GroupUnavailable(signedIn, state.message, onSignIn)
                GroupStage.Connecting -> GroupSpinner(state.message ?: "Joining a heist…", onHome)
                GroupStage.Lobby -> LobbyPane(state.players.map { it.name }, state.canStart, state.isHost, onStart = { manager.startGame() })
                GroupStage.Playing -> GroupPlaying(
                    codeLength = len,
                    state = state,
                    slots = slots, cursor = cursor, tags = tags, sound = sound,
                    onChange = { s, c -> slots = s; cursor = c },
                    onTagChange = { d, t -> tags = tags + (d to t) },
                    onSubmit = { manager.submitGuess(Pad.values(slots)); slots = Pad.empty(len); cursor = 0 },
                )
                GroupStage.Done -> GroupDone(
                    won = state.winnerUid == state.myUid,
                    winnerName = state.winnerName ?: "Someone",
                    secret = state.secret,
                    onHome = onHome,
                )
            }
        }
    }
}

@Composable
private fun GroupUnavailable(signedIn: Boolean, message: String?, onSignIn: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("📶", fontSize = 46.sp)
        Spacer(Modifier.height(12.dp))
        Text("Online play unavailable", color = VaultColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(message ?: if (!signedIn) "Sign in with Google to join a Group Heist." else "Add your Firebase google-services.json to enable online play.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        if (!signedIn) {
            Spacer(Modifier.height(18.dp))
            NeuButton(onClick = onSignIn, gold = true, modifier = Modifier.padding(horizontal = 30.dp)) {
                Text("Sign in with Google", color = VaultColors.AccentInk, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun GroupSpinner(message: String, onCancel: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator(color = VaultColors.AccentDk)
        Spacer(Modifier.height(18.dp))
        Text(message, color = VaultColors.TextMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        Spacer(Modifier.height(22.dp))
        NeuButton(onClick = onCancel, modifier = Modifier.padding(horizontal = 60.dp)) {
            Text("Cancel", color = VaultColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LobbyPane(playerNames: List<String>, canStart: Boolean, isHost: Boolean, onStart: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Spacer(Modifier.height(12.dp))
        Text("🦹", fontSize = 50.sp)
        Spacer(Modifier.height(10.dp))
        Text("Group Heist lobby", color = VaultColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(6.dp))
        Text("2–4 players race to crack one shared code. The host starts when everyone's in.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(20.dp))
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            playerNames.forEach { PlayerChip(it, current = false) }
        }
        Spacer(Modifier.weight(1f))
        if (isHost) {
            NeuButton(onClick = onStart, gold = true, enabled = canStart, modifier = Modifier.padding(horizontal = 20.dp)) {
                Text(if (canStart) "Start heist →" else "Waiting for players…", color = VaultColors.AccentInk, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        } else {
            Text("Waiting for the host to start…", color = VaultColors.TextSoft, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun PlayerChip(name: String, current: Boolean) {
    Box(
        Modifier.neuRaisedShadow(20.dp, 2.dp).clip(RoundedCornerShape(20.dp))
            .background(if (current) Brushes.goldSoft() else androidx.compose.ui.graphics.SolidColor(VaultColors.Bg))
            .padding(horizontal = 14.dp, vertical = 8.dp),
    ) {
        Text(name, color = if (current) VaultColors.AccentInk else VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Black)
    }
}

@Composable
private fun GroupPlaying(
    codeLength: Int,
    state: com.tinnovations.vault.net.GroupUiState,
    slots: List<Int?>, cursor: Int, tags: Map<Int, TagColor>, sound: SoundEngine,
    onChange: (List<Int?>, Int) -> Unit, onTagChange: (Int, TagColor) -> Unit, onSubmit: () -> Unit,
) {
    val myTurn = state.isMyTurn
    val currentName = state.players.firstOrNull { it.uid == state.currentTurnUid }?.name ?: "…"
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Player score chips
            Row(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 14.dp, elevation = 3.dp).padding(horizontal = 10.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                state.players.forEach { p ->
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            p.name.take(8) + if (p.uid == state.currentTurnUid) " ▸" else "",
                            color = if (p.uid == state.currentTurnUid) VaultColors.AccentDk else VaultColors.TextSoft,
                            fontSize = 10.sp, fontWeight = FontWeight.Black, maxLines = 1,
                        )
                        Text("${p.guesses}", color = VaultColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text(
                if (myTurn) "↓ YOUR TURN ↓" else "$currentName is guessing…",
                color = VaultColors.AccentDk, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Text("SHARED CODE · ALL GUESSES", color = VaultColors.TextSoft, fontSize = 10.sp,
                    letterSpacing = 2.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 8.dp))
            }
            items(state.history.size) { i ->
                val row = state.history[i]
                Column {
                    Text(row.byName, color = VaultColors.TextSoft, fontSize = 10.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(start = 6.dp, bottom = 2.dp))
                    GroupHistoryRow(row.digits, row.exact, row.misplaced, codeLength)
                }
            }
            if (myTurn) {
                item {
                    GuessRow(slots = slots, feedback = null, isCurrent = true, codeLength = codeLength, digitTags = tags,
                        selectedIndex = cursor, onSelectIndex = { onChange(slots, it) })
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp)) {
            Numpad(slots = slots, cursor = cursor, digitTags = tags, length = codeLength,
                submitLabel = "Crack it", sound = sound, enabled = myTurn,
                onChange = onChange, onTagChange = onTagChange, onSubmit = onSubmit)
        }
    }
}

@Composable
private fun GroupHistoryRow(digits: List<Int>, exact: Int, misplaced: Int, codeLength: Int) {
    Row(
        Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 14.dp, elevation = 4.dp).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(digits.joinToString(" "), color = VaultColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.weight(1f))
        FeedbackDots(exact, misplaced, codeLength)
    }
}

@Composable
private fun GroupDone(won: Boolean, winnerName: String, secret: List<Int>?, onHome: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text(if (won) "🏆" else "🦹", fontSize = 56.sp)
        Spacer(Modifier.height(10.dp))
        Text(if (won) "You cracked it first!" else "$winnerName cracked it first",
            color = if (won) VaultColors.Green else VaultColors.Text, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(if (won) "+5 oz" else "−2 oz", color = VaultColors.AccentDk, fontSize = 16.sp, fontWeight = FontWeight.Black)
        if (secret != null) {
            Spacer(Modifier.height(10.dp))
            Text("The code was: ${secret.joinToString(" · ")}", color = VaultColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
        NeuButton(onClick = onHome, gold = true, modifier = Modifier.padding(horizontal = 40.dp)) {
            Text("Back to home →", color = VaultColors.AccentInk, fontWeight = FontWeight.Black, fontSize = 14.sp)
        }
    }
}
