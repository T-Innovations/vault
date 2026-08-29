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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import com.tinnovations.vault.net.DuelStage
import com.tinnovations.vault.net.MultiplayerManager
import com.tinnovations.vault.net.OnlineMode
import com.tinnovations.vault.net.Outcome
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.components.BackBar
import com.tinnovations.vault.ui.components.GuessRow
import com.tinnovations.vault.ui.components.NeuButton
import com.tinnovations.vault.ui.components.Numpad
import com.tinnovations.vault.ui.components.pressable
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.TagColor
import com.tinnovations.vault.ui.theme.VaultColors

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnlineDuelScreen(
    manager: MultiplayerManager,
    mode: OnlineMode,
    sound: SoundEngine,
    signedIn: Boolean,
    onSignIn: () -> Unit,
    onHome: () -> Unit,
    onResult: (Outcome) -> Unit,
) {
    val state by manager.state.collectAsState()
    val chat by manager.chat.collectAsState()

    LaunchedEffect(mode) { manager.start(mode, 4) }
    DisposableEffect(Unit) { onDispose { manager.leave() } }

    var awarded by remember { mutableStateOf(false) }
    LaunchedEffect(state.stage, state.outcome) {
        val o = state.outcome
        if (state.stage == DuelStage.Done && o != null && !awarded) {
            awarded = true
            if (o == Outcome.You) sound.win() else sound.lose()
            onResult(o)
        }
    }

    val len = state.codeLength
    var slots by remember(state.stage, len) { mutableStateOf(Pad.empty(len)) }
    var cursor by remember(state.stage, len) { mutableIntStateOf(0) }
    var tags by remember { mutableStateOf((0..9).associateWith { TagColor.Yellow }) }
    var confirmForfeit by remember { mutableStateOf(false) }
    var showChat by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().background(VaultColors.Bg)) {
        Column(Modifier.fillMaxSize().widthIn(max = 460.dp)) {
            BackBar(
                title = mode.title,
                subtitle = "ONLINE DUEL",
                onBack = { if (state.stage == DuelStage.Playing) confirmForfeit = true else onHome() },
                backLabel = if (state.stage == DuelStage.Playing) "‹ Forfeit" else "‹ Back",
                trailing = {
                    if (state.stage == DuelStage.Playing) {
                        Box(Modifier.clip(RoundedCornerShape(12.dp)).background(Brushes.goldSoft())
                            .pressable { showChat = true }.padding(horizontal = 12.dp, vertical = 7.dp)) {
                            Text("💬", fontSize = 14.sp)
                        }
                    }
                },
            )

            when (state.stage) {
                DuelStage.Unavailable -> UnavailablePane(signedIn, state.message, onSignIn)
                DuelStage.Connecting, DuelStage.Searching ->
                    SearchingPane(state.message ?: "Connecting…", onCancel = onHome)
                DuelStage.Setup -> SecretEntryPane(
                    codeLength = len, slots = slots, cursor = cursor, tags = tags, sound = sound,
                    onChange = { s, c -> slots = s; cursor = c },
                    onTagChange = { d, t -> tags = tags + (d to t) },
                    onSubmit = { manager.submitSecret(Pad.values(slots)); slots = Pad.empty(len); cursor = 0 },
                )
                DuelStage.WaitingForOpponent -> SearchingPane("Waiting for your opponent to lock in their secret…", onCancel = { confirmForfeit = true })
                DuelStage.Playing -> PlayingPane(
                    mode = mode,
                    codeLength = len,
                    opponentName = state.opponentName ?: "Opponent",
                    myGuesses = state.myGuesses,
                    opponentGuessCount = state.opponentGuessCount,
                    myTurn = state.myTurn,
                    guessCap = state.guessCap,
                    slots = slots, cursor = cursor, tags = tags, sound = sound,
                    onChange = { s, c -> slots = s; cursor = c },
                    onTagChange = { d, t -> tags = tags + (d to t) },
                    onSubmit = { manager.submitGuess(Pad.values(slots)); slots = Pad.empty(len); cursor = 0 },
                )
                DuelStage.Done -> DonePane(
                    outcome = state.outcome,
                    opponentName = state.opponentName ?: "Opponent",
                    opponentSecret = state.opponentSecret,
                    onNew = { awarded = false; manager.start(mode, 4) },
                    onHome = onHome,
                )
                DuelStage.Error -> UnavailablePane(signedIn, state.message ?: "Something went wrong.", onSignIn)
            }
        }
    }

    if (confirmForfeit) {
        ConfirmDialog(
            title = "Forfeit the duel?",
            body = "You'll lose 2 oz and your opponent is awarded the win.",
            confirmLabel = "Forfeit",
            onConfirm = { confirmForfeit = false; manager.forfeit() },
            onCancel = { confirmForfeit = false },
        )
    }

    if (showChat) {
        ModalBottomSheet(onDismissRequest = { showChat = false }, sheetState = rememberModalBottomSheetState(), containerColor = VaultColors.Bg) {
            ChatPanel(messages = chat, onSend = { manager.sendChat(it) }, sound = sound)
        }
    }
}

@Composable
private fun UnavailablePane(signedIn: Boolean, message: String?, onSignIn: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Text("📶", fontSize = 46.sp)
        Spacer(Modifier.height(12.dp))
        Text("Online play unavailable", color = VaultColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(8.dp))
        Text(
            message ?: if (!signedIn) "Sign in with Google to duel other players and join the leaderboard."
            else "Add your Firebase google-services.json to enable online play.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center,
        )
        if (!signedIn) {
            Spacer(Modifier.height(18.dp))
            NeuButton(onClick = onSignIn, gold = true, modifier = Modifier.padding(horizontal = 30.dp)) {
                Text("Sign in with Google", color = VaultColors.AccentInk, fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
    }
}

@Composable
private fun SearchingPane(message: String, onCancel: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(28.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        CircularProgressIndicator(color = VaultColors.AccentDk)
        Spacer(Modifier.height(18.dp))
        Text(message, color = VaultColors.TextMuted, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(22.dp))
        NeuButton(onClick = onCancel, modifier = Modifier.padding(horizontal = 60.dp)) {
            Text("Cancel", color = VaultColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun SecretEntryPane(
    codeLength: Int, slots: List<Int?>, cursor: Int, tags: Map<Int, TagColor>, sound: SoundEngine,
    onChange: (List<Int?>, Int) -> Unit, onTagChange: (Int, TagColor) -> Unit, onSubmit: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text("LOCK IN YOUR SECRET", color = VaultColors.TextSoft, fontSize = 11.sp,
            letterSpacing = 3.sp, fontWeight = FontWeight.Black, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("Pick a $codeLength-digit combination for your opponent to crack. Each digit 0–9, no repeats.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        GuessRow(slots = slots, feedback = null, isCurrent = true, codeLength = codeLength, digitTags = tags,
            selectedIndex = cursor, onSelectIndex = { onChange(slots, it) })
        Spacer(Modifier.weight(1f))
        Numpad(slots = slots, cursor = cursor, digitTags = tags, length = codeLength,
            submitLabel = "Lock secret", sound = sound, onChange = onChange, onTagChange = onTagChange, onSubmit = onSubmit)
    }
}

@Composable
private fun PlayingPane(
    mode: OnlineMode, codeLength: Int, opponentName: String,
    myGuesses: List<com.tinnovations.vault.net.GuessResult>, opponentGuessCount: Int,
    myTurn: Boolean, guessCap: Int?,
    slots: List<Int?>, cursor: Int, tags: Map<Int, TagColor>, sound: SoundEngine,
    onChange: (List<Int?>, Int) -> Unit, onTagChange: (Int, TagColor) -> Unit, onSubmit: () -> Unit,
) {
    val canGuess = if (mode == OnlineMode.Sprint) (guessCap == null || myGuesses.size < guessCap) else myTurn
    Column(Modifier.fillMaxSize()) {
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 16.dp, elevation = 3.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("YOU", color = VaultColors.TextSoft, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
                    Text("${myGuesses.size}${if (guessCap != null) "/$guessCap" else ""}", color = VaultColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
                Text("vs", color = VaultColors.TextSoft, fontSize = 18.sp, fontWeight = FontWeight.Black)
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(opponentName.uppercase().take(10), color = VaultColors.TextSoft, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
                    Text("$opponentGuessCount${if (guessCap != null) "/$guessCap" else ""}", color = VaultColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
                }
            }
            Text(
                if (mode == OnlineMode.Sprint) "⚡️ Sprint — both crack at once"
                else if (myTurn) "↓ YOUR TURN ↓" else "Opponent's turn — hang tight",
                color = VaultColors.AccentDk, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth(),
            )
        }
        LazyColumn(Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            item {
                Text("YOU → $opponentName's SECRET", color = VaultColors.TextSoft, fontSize = 10.sp,
                    letterSpacing = 2.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 8.dp))
            }
            items(myGuesses.size) { i ->
                val g = myGuesses[i]
                GuessRow(
                    slots = g.digits,
                    feedback = if (g.scored) GameLogic.Feedback(g.exact, g.misplaced) else null,
                    isCurrent = false, codeLength = codeLength, digitTags = tags,
                )
            }
            if (canGuess) {
                item {
                    GuessRow(slots = slots, feedback = null, isCurrent = true, codeLength = codeLength,
                        digitTags = tags, selectedIndex = cursor, onSelectIndex = { onChange(slots, it) })
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp)) {
            Numpad(slots = slots, cursor = cursor, digitTags = tags, length = codeLength,
                submitLabel = "Crack it", sound = sound, enabled = canGuess,
                onChange = onChange, onTagChange = onTagChange, onSubmit = onSubmit)
        }
    }
}

@Composable
private fun DonePane(outcome: Outcome?, opponentName: String, opponentSecret: List<Int>?, onNew: () -> Unit, onHome: () -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        val (emoji, title, delta, color) = when (outcome) {
            Outcome.You -> Quad("🏆", "You won!", "+5 oz", VaultColors.Green)
            Outcome.Opponent -> Quad("💀", "$opponentName cracked it first", "−2 oz", VaultColors.Red)
            else -> Quad("🤝", "Draw", "0 oz", VaultColors.TextMuted)
        }
        Text(emoji, fontSize = 56.sp)
        Spacer(Modifier.height(10.dp))
        Text(title, color = color, fontSize = 20.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text(delta, color = VaultColors.AccentDk, fontSize = 16.sp, fontWeight = FontWeight.Black)
        if (opponentSecret != null) {
            Spacer(Modifier.height(10.dp))
            Text("Their secret was: ${opponentSecret.joinToString(" · ")}",
                color = VaultColors.TextMuted, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Spacer(Modifier.height(24.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            NeuButton(onClick = onNew, modifier = Modifier.weight(1f)) {
                Text("↻ New match", color = VaultColors.Text, fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
            NeuButton(onClick = onHome, gold = true, modifier = Modifier.weight(1f)) {
                Text("Home →", color = VaultColors.AccentInk, fontWeight = FontWeight.Black, fontSize = 13.sp)
            }
        }
    }
}

private data class Quad(val emoji: String, val title: String, val delta: String, val color: androidx.compose.ui.graphics.Color)
