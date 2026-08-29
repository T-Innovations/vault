package com.tinnovations.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.game.DuelAi
import com.tinnovations.vault.game.GameLogic
import com.tinnovations.vault.game.Pad
import com.tinnovations.vault.net.OnlineMode
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.components.BackBar
import com.tinnovations.vault.ui.components.GuessRow
import com.tinnovations.vault.ui.components.NeuButton
import com.tinnovations.vault.ui.components.NeuIconButton
import com.tinnovations.vault.ui.components.Numpad
import com.tinnovations.vault.ui.components.pressable
import com.tinnovations.vault.ui.neuRaisedShadow
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.TagColor
import com.tinnovations.vault.ui.theme.VaultColors
import kotlinx.coroutines.delay
import kotlin.random.Random

private enum class Phase { PickMode, PickLength, P1Secret, Handoff, P2Secret, Race }
private enum class Mode { Ai, Local }
private enum class Win { None, You, Rival, Draw }

@Composable
fun DuelScreen(
    totalOz: Int,
    sound: SoundEngine,
    onHome: () -> Unit,
    onOnlineMode: (OnlineMode) -> Unit,
    onGroupHeist: () -> Unit,
) {
    var phase by remember { mutableStateOf(Phase.PickMode) }
    var mode by remember { mutableStateOf(Mode.Ai) }
    var codeLength by remember { mutableIntStateOf(4) }

    var p1Secret by remember { mutableStateOf(IntArray(0)) }
    var p2Secret by remember { mutableStateOf(IntArray(0)) }
    var setupSlots by remember { mutableStateOf(Pad.empty(4)) }
    var setupCursor by remember { mutableIntStateOf(0) }
    var hideSecret by remember { mutableStateOf(false) }

    val yourGuesses = remember { mutableStateListOf<IntArray>() }
    val yourFeedbacks = remember { mutableStateListOf<GameLogic.Feedback>() }
    var yourSlots by remember { mutableStateOf(Pad.empty(4)) }
    var yourCursor by remember { mutableIntStateOf(0) }
    val rivalGuesses = remember { mutableStateListOf<IntArray>() }
    val rivalFeedbacks = remember { mutableStateListOf<GameLogic.Feedback>() }
    var rivalSlots by remember { mutableStateOf(Pad.empty(4)) }
    var rivalCursor by remember { mutableIntStateOf(0) }
    var rivalGuessCount by remember { mutableIntStateOf(0) }
    var aiLastGuess by remember { mutableStateOf<IntArray?>(null) }
    var aiLastFeedback by remember { mutableStateOf<GameLogic.Feedback?>(null) }
    var winner by remember { mutableStateOf(Win.None) }
    var localTurn by remember { mutableStateOf("you") }
    var tags by remember { mutableStateOf((0..9).associateWith { TagColor.Yellow }) }
    var ai by remember { mutableStateOf<DuelAi?>(null) }

    fun resetSetup() { setupSlots = Pad.empty(codeLength); setupCursor = 0 }

    fun startRace() {
        yourGuesses.clear(); yourFeedbacks.clear()
        yourSlots = Pad.empty(codeLength); yourCursor = 0
        rivalGuesses.clear(); rivalFeedbacks.clear()
        rivalSlots = Pad.empty(codeLength); rivalCursor = 0
        rivalGuessCount = 0
        aiLastGuess = null; aiLastFeedback = null
        winner = Win.None
        localTurn = "you"
        ai = if (mode == Mode.Ai) DuelAi(codeLength) else null
        phase = Phase.Race
    }

    val cap = GameLogic.maxGuesses(codeLength)

    // Bot turns (vs. Computer). Re-arms after each AI move via the key on count.
    LaunchedEffect(phase, winner, rivalGuessCount, mode) {
        if (phase != Phase.Race || winner != Win.None || mode != Mode.Ai) return@LaunchedEffect
        if (rivalGuessCount >= cap) return@LaunchedEffect
        delay((2500L + Random.nextLong(2000)))
        val solver = ai ?: return@LaunchedEffect
        val guess = solver.nextGuess()
        val fb = GameLogic.evaluateGuess(p1Secret, guess)
        rivalGuessCount += 1
        aiLastGuess = guess
        aiLastFeedback = fb
        if (fb.exact == codeLength) { sound.lose(); winner = Win.Rival }
        else if (rivalGuessCount >= cap && yourGuesses.size >= cap) winner = Win.Draw
    }

    fun submitYou() {
        if (winner != Win.None || !Pad.isComplete(yourSlots)) return
        if (mode == Mode.Local && localTurn != "you") return
        val guess = Pad.values(yourSlots).toIntArray()
        val fb = GameLogic.evaluateGuess(p2Secret, guess)
        yourGuesses.add(guess); yourFeedbacks.add(fb)
        yourSlots = Pad.empty(codeLength); yourCursor = 0
        val rivalCount = if (mode == Mode.Ai) rivalGuessCount else rivalGuesses.size
        when {
            fb.exact == codeLength -> { sound.win(); winner = Win.You }
            yourGuesses.size >= cap && rivalCount >= cap -> { sound.lose(); winner = Win.Draw }
            else -> { sound.submit(); if (mode == Mode.Local) localTurn = "rival" }
        }
    }

    fun submitRivalLocal() {
        if (winner != Win.None || !Pad.isComplete(rivalSlots) || mode != Mode.Local || localTurn != "rival") return
        val guess = Pad.values(rivalSlots).toIntArray()
        val fb = GameLogic.evaluateGuess(p1Secret, guess)
        rivalGuesses.add(guess); rivalFeedbacks.add(fb)
        rivalSlots = Pad.empty(codeLength); rivalCursor = 0
        when {
            fb.exact == codeLength -> { sound.lose(); winner = Win.Rival }
            yourGuesses.size >= cap && rivalGuesses.size >= cap -> winner = Win.Draw
            else -> { sound.submit(); localTurn = "you" }
        }
    }

    Box(Modifier.fillMaxSize().background(VaultColors.Bg)) {
        Column(Modifier.fillMaxSize().widthIn(max = 460.dp)) {
            if (phase != Phase.Race) {
                BackBar(title = subtitleFor(phase, mode, codeLength), subtitle = "DUEL MODE", onBack = onHome)
            }
            when (phase) {
                Phase.PickMode -> PickModePhase(
                    onOnlineMode = onOnlineMode,
                    onGroupHeist = onGroupHeist,
                    onVsComputer = { mode = Mode.Ai; phase = Phase.PickLength },
                    onPassPlay = { mode = Mode.Local; phase = Phase.PickLength },
                )
                Phase.PickLength -> PickLengthPhase(
                    length = codeLength,
                    onChange = { codeLength = it },
                    onContinue = { resetSetup(); phase = Phase.P1Secret },
                )
                Phase.P1Secret -> SecretPhase(
                    playerLabel = if (mode == Mode.Local) "PLAYER 1" else "YOU",
                    hint = if (mode == Mode.Local) "Player 2 will try to crack this." else "The bot will try to crack this.",
                    confirmLabel = if (mode == Mode.Local) "Pass to Player 2" else "Start race",
                    codeLength = codeLength, slots = setupSlots, cursor = setupCursor,
                    hideSecret = hideSecret, onToggleHide = { hideSecret = !hideSecret },
                    tags = tags, sound = sound,
                    onChange = { s, c -> setupSlots = s; setupCursor = c },
                    onTagChange = { d, t -> tags = tags + (d to t) },
                    onConfirm = {
                        sound.submit()
                        p1Secret = Pad.values(setupSlots).toIntArray()
                        resetSetup()
                        if (mode == Mode.Ai) { p2Secret = GameLogic.generateSecret(codeLength); startRace() }
                        else phase = Phase.Handoff
                    },
                )
                Phase.Handoff -> HandoffPhase(onContinue = { resetSetup(); phase = Phase.P2Secret })
                Phase.P2Secret -> SecretPhase(
                    playerLabel = "PLAYER 2",
                    hint = "Player 1 will try to crack this.",
                    confirmLabel = "Start the race!",
                    codeLength = codeLength, slots = setupSlots, cursor = setupCursor,
                    hideSecret = hideSecret, onToggleHide = { hideSecret = !hideSecret },
                    tags = tags, sound = sound,
                    onChange = { s, c -> setupSlots = s; setupCursor = c },
                    onTagChange = { d, t -> tags = tags + (d to t) },
                    onConfirm = {
                        sound.submit()
                        p2Secret = Pad.values(setupSlots).toIntArray()
                        resetSetup()
                        startRace()
                    },
                )
                Phase.Race -> RacePhase(
                    mode = mode, codeLength = codeLength, totalOz = totalOz,
                    yourGuesses = yourGuesses, yourFeedbacks = yourFeedbacks,
                    yourSlots = yourSlots, yourCursor = yourCursor,
                    rivalGuesses = rivalGuesses, rivalFeedbacks = rivalFeedbacks,
                    rivalSlots = rivalSlots, rivalCursor = rivalCursor,
                    rivalGuessCount = rivalGuessCount,
                    aiLastGuess = aiLastGuess, aiLastFeedback = aiLastFeedback,
                    localTurn = localTurn, winner = winner,
                    p1Secret = p1Secret, p2Secret = p2Secret, tags = tags, sound = sound,
                    onYourChange = { s, c -> yourSlots = s; yourCursor = c },
                    onRivalChange = { s, c -> rivalSlots = s; rivalCursor = c },
                    onTagChange = { d, t -> tags = tags + (d to t) },
                    onYourSubmit = { submitYou() },
                    onRivalSubmit = { submitRivalLocal() },
                    onHome = onHome,
                    onNewDuel = { phase = Phase.PickMode },
                )
            }
        }
    }
}

private fun subtitleFor(phase: Phase, mode: Mode, len: Int): String = when (phase) {
    Phase.PickMode -> "Choose opponent"
    Phase.PickLength -> if (mode == Mode.Ai) "vs. Computer" else "Pass & play"
    Phase.P1Secret -> if (mode == Mode.Local) "Player 1's secret" else "Your secret"
    Phase.Handoff -> "Handoff"
    Phase.P2Secret -> "Player 2's secret"
    Phase.Race -> "$len digits"
}

// ── Phase: pick mode (hub) ────────────────────────────────────────────────────
@Composable
private fun PickModePhase(
    onOnlineMode: (OnlineMode) -> Unit,
    onGroupHeist: () -> Unit,
    onVsComputer: () -> Unit,
    onPassPlay: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp).padding(top = 12.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            "Race to crack a code. Play online for oz, or offline just for fun.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        DuelSectionHeader("ONLINE · Winner +5 oz · Loser −2 oz")
        OpponentCard("🎯", "Round-by-round", "Alternate turns · Unlimited guesses · Most precise wins", "LIVE", Brushes.green()) { onOnlineMode(OnlineMode.TurnBased) }
        OpponentCard("⚡️", "Sprint", "Both play at once · 10 guesses each · Fastest wins", "LIVE", Brushes.green()) { onOnlineMode(OnlineMode.Sprint) }
        OpponentCard("🦹", "Group Heist", "2–4 players · One shared code · First to crack it wins", "NEW", Brushes.green(), onGroupHeist)
        DuelSectionHeader("OFFLINE · No oz on the line")
        OpponentCard("🤖", "vs. Computer", "Race a bot rival in real time", null, Brushes.goldSoft(), onVsComputer)
        OpponentCard("👥", "Pass & play", "Two players, one device, take turns", null, Brushes.goldSoft(), onPassPlay)
    }
}

@Composable
private fun DuelSectionHeader(text: String) {
    Text(text, color = VaultColors.TextSoft, fontSize = 11.sp, letterSpacing = 2.sp,
        fontWeight = FontWeight.Black, modifier = Modifier.padding(top = 8.dp, start = 4.dp))
}

@Composable
private fun OpponentCard(emoji: String, title: String, desc: String, stakes: String?, gradient: Brush, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 5.dp)
            .pressable(onClick)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.neuRaisedShadow(14.dp, 2.dp).size(50.dp).clip(RoundedCornerShape(14.dp)).background(gradient),
            contentAlignment = Alignment.Center) { Text(emoji, fontSize = 26.sp) }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(title, color = VaultColors.Text, fontSize = 16.sp, fontWeight = FontWeight.Black)
                if (stakes != null) {
                    Spacer(Modifier.width(6.dp))
                    Box(Modifier.clip(RoundedCornerShape(20.dp)).background(Brushes.goldSoft()).padding(horizontal = 7.dp, vertical = 2.dp)) {
                        Text(stakes, color = VaultColors.AccentInk, fontSize = 9.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Black)
                    }
                }
            }
            Text(desc, color = VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Text("›", color = VaultColors.TextSoft, fontSize = 18.sp)
    }
}

// ── Phase: pick length ──────────────────────────────────────────────────────
@Composable
private fun PickLengthPhase(length: Int, onChange: (Int) -> Unit, onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.height(24.dp))
        Text("HOW MANY DIGITS?", color = VaultColors.TextSoft, fontSize = 11.sp,
            letterSpacing = 3.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 22.dp, elevation = 5.dp).padding(22.dp),
            horizontalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeuIconButton("−", onClick = { if (length > 3) onChange(length - 1) })
            Box(Modifier.neuRaisedShadow(24.dp, 4.dp).size(90.dp).clip(RoundedCornerShape(24.dp)).background(Brushes.goldSoft()),
                contentAlignment = Alignment.Center) {
                Text("$length", color = VaultColors.AccentInk, fontSize = 46.sp, fontWeight = FontWeight.Black, letterSpacing = (-2).sp)
            }
            NeuIconButton("+", onClick = { if (length < 8) onChange(length + 1) })
        }
        Spacer(Modifier.height(16.dp))
        Text("Both players pick a $length-digit secret. Each digit 0–9, no repeats.",
            color = VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.weight(1f))
        NeuButton(onClick = onContinue, gold = true, modifier = Modifier.padding(bottom = 22.dp)) {
            Text("Continue →", color = VaultColors.AccentInk, fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
        }
    }
}

// ── Phase: secret entry ───────────────────────────────────────────────────────
@Composable
private fun SecretPhase(
    playerLabel: String, hint: String, confirmLabel: String,
    codeLength: Int, slots: List<Int?>, cursor: Int,
    hideSecret: Boolean, onToggleHide: () -> Unit,
    tags: Map<Int, TagColor>, sound: SoundEngine,
    onChange: (List<Int?>, Int) -> Unit,
    onTagChange: (Int, TagColor) -> Unit,
    onConfirm: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 14.dp)) {
        Text(playerLabel, color = VaultColors.TextSoft, fontSize = 11.sp,
            letterSpacing = 3.sp, fontWeight = FontWeight.Black, modifier = Modifier.fillMaxWidth(), textAlign = TextAlign.Center)
        Spacer(Modifier.height(6.dp))
        Text("Pick a $codeLength-digit secret combination.\n$hint",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 18.dp, elevation = 5.dp).padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            NeuIconButton(if (hideSecret) "👁" else "🙈", onClick = onToggleHide)
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (i in 0 until codeLength) {
                    val d = slots.getOrNull(i)
                    val selected = cursor == i
                    Box(contentAlignment = Alignment.Center) {
                        if (selected) Box(Modifier.size(40.dp).border(2.5.dp, VaultColors.AccentDk, CircleShape))
                        Box(
                            Modifier.size(34.dp).clip(CircleShape)
                                .then(if (d != null && !hideSecret) Modifier.neuRaisedShadow(34.dp, 1.dp) else Modifier)
                                .background(if (d != null && !hideSecret) Brushes.goldSoft() else androidx.compose.ui.graphics.SolidColor(VaultColors.Bg))
                                .then(if (d == null || hideSecret) Modifier.neumorphic(NeuStyle.Recessed, cornerRadius = 17.dp, elevation = 1.dp) else Modifier)
                                .pressable { onChange(slots, i) },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (d != null && !hideSecret) Text("$d", color = VaultColors.AccentInk, fontSize = 16.sp, fontWeight = FontWeight.Black)
                            else if (hideSecret && d != null) Text("•", color = VaultColors.TextSoft)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.weight(1f))
        Numpad(
            slots = slots, cursor = cursor, digitTags = tags, length = codeLength,
            submitLabel = confirmLabel, sound = sound,
            onChange = onChange, onTagChange = onTagChange, onSubmit = onConfirm,
        )
    }
}

// ── Phase: handoff ────────────────────────────────────────────────────────────
@Composable
private fun HandoffPhase(onContinue: () -> Unit) {
    Column(
        Modifier.fillMaxSize().padding(horizontal = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("🤝", fontSize = 60.sp)
        Spacer(Modifier.height(18.dp))
        Text("Pass to Player 2", color = VaultColors.Text, fontSize = 22.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp)
        Spacer(Modifier.height(12.dp))
        Text("Hand the device to your opponent. They'll pick their own secret, then you'll race to crack each other's combos.",
            color = VaultColors.TextMuted, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        NeuButton(onClick = onContinue, gold = true, modifier = Modifier.padding(horizontal = 40.dp)) {
            Text("I'm Player 2, ready →", color = VaultColors.AccentInk, fontSize = 14.sp, fontWeight = FontWeight.Black)
        }
    }
}

// ── Phase: race ───────────────────────────────────────────────────────────────
@Composable
private fun RacePhase(
    mode: Mode, codeLength: Int, totalOz: Int,
    yourGuesses: List<IntArray>, yourFeedbacks: List<GameLogic.Feedback>,
    yourSlots: List<Int?>, yourCursor: Int,
    rivalGuesses: List<IntArray>, rivalFeedbacks: List<GameLogic.Feedback>,
    rivalSlots: List<Int?>, rivalCursor: Int,
    rivalGuessCount: Int,
    aiLastGuess: IntArray?, aiLastFeedback: GameLogic.Feedback?,
    localTurn: String, winner: Win,
    p1Secret: IntArray, p2Secret: IntArray, tags: Map<Int, TagColor>, sound: SoundEngine,
    onYourChange: (List<Int?>, Int) -> Unit,
    onRivalChange: (List<Int?>, Int) -> Unit,
    onTagChange: (Int, TagColor) -> Unit,
    onYourSubmit: () -> Unit,
    onRivalSubmit: () -> Unit,
    onHome: () -> Unit,
    onNewDuel: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        // Header
        BackBar(
            title = "$codeLength digits · ${if (mode == Mode.Ai) "vs. 🤖 Bot" else "vs. 👥 P2"}",
            subtitle = "DUEL", onBack = onHome, backLabel = "‹ Forfeit",
            trailing = {
                Box(Modifier.clip(RoundedCornerShape(14.dp)).background(Brushes.goldSoft()).padding(horizontal = 10.dp, vertical = 5.dp)) {
                    Text("🪙 $totalOz", color = VaultColors.AccentInk, fontSize = 11.sp, fontWeight = FontWeight.Black)
                }
            },
        )
        Column(Modifier.padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            // Score panel
            Row(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 16.dp, elevation = 3.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ScoreCol(if (mode == Mode.Local) "PLAYER 1" else "YOU", yourGuesses.size, winner == Win.You, VaultColors.Green, Modifier.weight(1f))
                Text("vs", color = VaultColors.TextSoft, fontSize = 18.sp, fontWeight = FontWeight.Black)
                ScoreCol(if (mode == Mode.Ai) "BOT" else "PLAYER 2", if (mode == Mode.Ai) rivalGuessCount else rivalGuesses.size, winner == Win.Rival, VaultColors.Red, Modifier.weight(1f))
            }
            if (mode == Mode.Local && winner == Win.None) {
                Text(if (localTurn == "you") "↓ PLAYER 1's TURN ↓" else "↓ PLAYER 2's TURN ↓",
                    color = VaultColors.AccentDk, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black,
                    textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
            if (mode == Mode.Ai && aiLastFeedback != null && winner == Win.None) {
                Row(
                    Modifier.fillMaxWidth().neumorphic(NeuStyle.Recessed, cornerRadius = 10.dp, elevation = 2.dp).padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("🤖 Last guess: ${aiLastGuess?.joinToString(" ")}", color = VaultColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    Spacer(Modifier.weight(1f))
                    Text("●${aiLastFeedback.exact}", color = VaultColors.Green, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(6.dp))
                    Text("○${aiLastFeedback.misplaced}", color = VaultColors.AccentDk, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
            if (winner != Win.None) {
                Column(
                    Modifier.fillMaxWidth().neumorphic(NeuStyle.Raised, cornerRadius = 14.dp, elevation = 3.dp).padding(horizontal = 14.dp, vertical = 10.dp),
                ) {
                    Text(
                        when (winner) {
                            Win.You -> "🏆 You won!"
                            Win.Rival -> "💀 ${if (mode == Mode.Ai) "Bot" else "Player 2"} cracked it first"
                            else -> "🤝 Draw"
                        },
                        color = when (winner) { Win.You -> VaultColors.Green; Win.Rival -> VaultColors.Red; else -> VaultColors.TextMuted },
                        fontSize = 14.sp, fontWeight = FontWeight.Black,
                    )
                    Text("Their secret was: ${p2Secret.joinToString(" · ")}", color = VaultColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    if (winner != Win.You) {
                        Text("Your secret was: ${p1Secret.joinToString(" · ")}", color = VaultColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // Guess history
        val showRivalView = mode == Mode.Local && localTurn == "rival" && winner == Win.None
        LazyColumn(
            Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            item {
                Text(
                    if (showRivalView) "PLAYER 2 → PLAYER 1's SECRET"
                    else if (mode == Mode.Local) "PLAYER 1 → PLAYER 2's SECRET" else "YOU → BOT's SECRET",
                    color = VaultColors.TextSoft, fontSize = 10.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black,
                    modifier = Modifier.padding(horizontal = 8.dp),
                )
            }
            if (showRivalView) {
                items(rivalGuesses.size) { i ->
                    GuessRow(rivalGuesses[i].toList(), rivalFeedbacks[i], false, codeLength, tags)
                }
                item { GuessRow(rivalSlots, null, true, codeLength, tags, selectedIndex = rivalCursor, onSelectIndex = { onRivalChange(rivalSlots, it) }) }
            } else {
                items(yourGuesses.size) { i ->
                    GuessRow(yourGuesses[i].toList(), yourFeedbacks[i], false, codeLength, tags)
                }
                if (winner == Win.None) {
                    item { GuessRow(yourSlots, null, true, codeLength, tags, selectedIndex = yourCursor, onSelectIndex = { onYourChange(yourSlots, it) }) }
                }
            }
        }

        // Bottom panel
        Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(bottom = 14.dp)) {
            if (winner == Win.None) {
                val isRival = mode == Mode.Local && localTurn == "rival"
                Numpad(
                    slots = if (isRival) rivalSlots else yourSlots,
                    cursor = if (isRival) rivalCursor else yourCursor,
                    digitTags = tags, length = codeLength, submitLabel = "Crack it", sound = sound,
                    onChange = if (isRival) onRivalChange else onYourChange,
                    onTagChange = onTagChange,
                    onSubmit = if (isRival) onRivalSubmit else onYourSubmit,
                )
            } else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    NeuButton(onClick = onNewDuel, modifier = Modifier.weight(1f)) {
                        Text("↻ New duel", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = VaultColors.Text)
                    }
                    NeuButton(onClick = onHome, gold = true, modifier = Modifier.weight(1f)) {
                        Text("Back to home →", fontSize = 13.sp, fontWeight = FontWeight.Black, color = VaultColors.AccentInk)
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreCol(label: String, count: Int, win: Boolean, winColor: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, color = VaultColors.TextSoft, fontSize = 9.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
        Text("$count", color = if (win) winColor else VaultColors.Text, fontSize = 18.sp, fontWeight = FontWeight.Black)
    }
}
