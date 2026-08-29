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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.game.GameLogic
import com.tinnovations.vault.game.LevelMeta
import com.tinnovations.vault.game.Pad
import com.tinnovations.vault.ui.components.GuessRow
import com.tinnovations.vault.ui.components.HowToPlayContent
import com.tinnovations.vault.ui.components.NeuButton
import com.tinnovations.vault.ui.components.NeuIconButton
import com.tinnovations.vault.ui.components.Numpad
import com.tinnovations.vault.ui.components.OzBadge
import com.tinnovations.vault.ui.components.OzSize
import com.tinnovations.vault.ui.components.VaultIcon
import com.tinnovations.vault.ui.components.VaultProgress
import com.tinnovations.vault.ui.components.VaultWordmark
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.TagColor
import com.tinnovations.vault.ui.theme.VaultColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GameScreen(
    codeLength: Int,
    attemptKey: Int,
    totalOz: Int,
    rewardForLevel: Int,
    sound: SoundEngine,
    onHome: () -> Unit,
    onWin: (Int) -> Int,                  // returns oz earned
    onUnlock: (Int, Int) -> Unit,         // (newLevel, ozEarned) → host shows celebration
    onPlayAgain: (Int) -> Unit,
    isMaxUnlockedThisLevel: Boolean,
) {
    val secret = remember(attemptKey) { GameLogic.generateSecret(codeLength) }
    val guesses = remember(attemptKey) { mutableStateListOf<IntArray>() }
    val feedbacks = remember(attemptKey) { mutableStateListOf<GameLogic.Feedback>() }
    var slots by remember(attemptKey) { mutableStateOf(Pad.empty(codeLength)) }
    var cursor by remember(attemptKey) { mutableIntStateOf(0) }
    var state by remember(attemptKey) { mutableStateOf("playing") } // playing | won | lost
    var tags by remember(attemptKey) { mutableStateOf((0..9).associateWith { TagColor.Yellow }) }
    var earned by remember(attemptKey) { mutableIntStateOf(0) }
    var alarmFlash by remember(attemptKey) { mutableStateOf(false) }
    var showHow by remember { mutableStateOf(false) }

    val maxG = GameLogic.maxGuesses(codeLength)
    val attemptsLeft = maxG - guesses.size
    val warning = attemptsLeft <= 3 && state == "playing"
    val label = LevelMeta.label(codeLength)

    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    LaunchedEffect(guesses.size) {
        if (guesses.isNotEmpty()) listState.animateScrollToItem(guesses.size)
    }

    fun submit() {
        if (state != "playing" || !Pad.isComplete(slots)) return
        val guess = Pad.values(slots).toIntArray()
        val fb = GameLogic.evaluateGuess(secret, guess)
        guesses.add(guess)
        feedbacks.add(fb)
        slots = Pad.empty(codeLength)
        cursor = 0
        when {
            fb.exact == codeLength -> {
                sound.win()
                state = "won"
                earned = onWin(codeLength)
                if (isMaxUnlockedThisLevel && codeLength < 10) {
                    scope.launch { delay(900); onUnlock(codeLength + 1, earned) }
                }
            }
            guesses.size >= maxG -> {
                state = "lost"
                sound.lose()
                sound.siren()
                alarmFlash = true
                scope.launch { delay(2200); alarmFlash = false }
            }
            else -> {
                sound.submit()
                scope.launch {
                    delay(120)
                    when {
                        fb.exact > 0 -> sound.exact(fb.exact)
                        fb.misplaced > 0 -> sound.misplaced()
                        else -> sound.wrong()
                    }
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().background(VaultColors.Bg)) {
        Column(Modifier.fillMaxSize().widthIn(max = 460.dp)) {
            // ── Header ──
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 14.dp, bottom = 10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    NeuIconButton("‹", onClick = onHome)
                    Spacer(Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        VaultWordmark(fontSize = 18.sp)
                        Text(
                            "$codeLength DIGIT${if (codeLength > 1) "S" else ""} · $label · 🪙 ${if (rewardForLevel > 0) "$rewardForLevel" else "—"}",
                            color = VaultColors.TextSoft, fontSize = 9.sp,
                            letterSpacing = 2.sp, fontWeight = FontWeight.Bold,
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    NeuIconButton("?", onClick = { showHow = true })
                }
                Spacer(Modifier.height(8.dp))
                // Status panel
                Row(
                    Modifier.fillMaxWidth()
                        .neumorphic(NeuStyle.Recessed, cornerRadius = 18.dp, elevation = 4.dp)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    VaultIcon(size = 38.dp, opening = state == "won", alarm = state == "lost")
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    when (state) { "won" -> "DEFUSED"; "lost" -> "BUSTED"; else -> "ATTEMPTS" },
                                    color = VaultColors.TextSoft, fontSize = 9.sp,
                                    letterSpacing = 2.sp, fontWeight = FontWeight.Black,
                                )
                                Text(
                                    "${guesses.size} / $maxG",
                                    color = if (warning) VaultColors.Red else VaultColors.Text,
                                    fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.5).sp,
                                )
                            }
                            OzBadge(totalOz, size = OzSize.Small)
                        }
                        Spacer(Modifier.height(5.dp))
                        VaultProgress(
                            fraction = guesses.size.toFloat() / maxG,
                            brush = when {
                                state == "won" -> Brushes.green()
                                state == "lost" || warning -> Brushes.red()
                                else -> Brushes.goldSoft()
                            },
                        )
                    }
                }
                if (state != "playing") {
                    Spacer(Modifier.height(8.dp))
                    Column(
                        Modifier.fillMaxWidth()
                            .neumorphic(NeuStyle.Raised, cornerRadius = 14.dp, elevation = 3.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                    ) {
                        Text(
                            if (state == "won") "Cracked in ${guesses.size}" else "Alarm tripped",
                            color = if (state == "won") VaultColors.Green else VaultColors.Red,
                            fontSize = 14.sp, fontWeight = FontWeight.Black, letterSpacing = (-0.3).sp,
                        )
                        if (state == "lost") {
                            Text(
                                "Combo: ${secret.joinToString(" · ")}",
                                color = VaultColors.TextMuted, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                            )
                        } else {
                            Text(
                                if (earned > 0) "+$earned oz pocketed" else "Already mastered — no oz this time",
                                color = if (earned > 0) VaultColors.AccentDk else VaultColors.TextMuted,
                                fontSize = 11.sp, fontWeight = FontWeight.Black,
                            )
                        }
                    }
                }
            }

            // ── History ──
            LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth().padding(horizontal = 14.dp),
                state = listState,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(guesses.size) { i ->
                    GuessRow(
                        slots = guesses[i].toList(),
                        feedback = feedbacks[i],
                        isCurrent = false,
                        codeLength = codeLength,
                        digitTags = tags,
                    )
                }
                if (state == "playing") {
                    item {
                        GuessRow(
                            slots = slots,
                            feedback = null,
                            isCurrent = true,
                            codeLength = codeLength,
                            digitTags = tags,
                            selectedIndex = cursor,
                            onSelectIndex = { cursor = it },
                        )
                    }
                }
            }

            // ── Bottom panel ──
            Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp).padding(top = 10.dp, bottom = 14.dp)) {
                if (state == "playing") {
                    Numpad(
                        slots = slots,
                        cursor = cursor,
                        digitTags = tags,
                        length = codeLength,
                        submitLabel = "Crack it",
                        sound = sound,
                        onChange = { s, c -> slots = s; cursor = c },
                        onTagChange = { d, t -> tags = tags + (d to t) },
                        onSubmit = { submit() },
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                        LegendDot("HIT", Brushes.green())
                        Spacer(Modifier.width(14.dp))
                        LegendDot("CLOSE", Brushes.goldSoft())
                        Spacer(Modifier.width(14.dp))
                        LegendDot("MISS", null)
                    }
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NeuButton(onClick = { onPlayAgain(codeLength) }, modifier = Modifier.weight(1f)) {
                            Text("↻ Try again", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = VaultColors.Text)
                        }
                        if (state == "won" && codeLength < 10) {
                            NeuButton(onClick = { onPlayAgain(codeLength + 1) }, modifier = Modifier.weight(1f), gold = true) {
                                Text("Next vault →", fontSize = 13.sp, fontWeight = FontWeight.Black, color = VaultColors.AccentInk)
                            }
                        }
                    }
                }
            }
        }

        if (alarmFlash) {
            com.tinnovations.vault.ui.components.AlarmFlashOverlay()
        }
    }

    if (showHow) {
        ModalBottomSheet(
            onDismissRequest = { showHow = false },
            sheetState = rememberModalBottomSheetState(),
            containerColor = VaultColors.Bg,
        ) {
            HowToPlayContent(codeLength = codeLength, onClose = { showHow = false })
        }
    }
}

@Composable
private fun LegendDot(text: String, brush: Brush?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(9.dp).clip(CircleShape)
                .background(brush ?: SolidColor(VaultColors.Bg)),
        )
        Spacer(Modifier.width(4.dp))
        Text(text, color = VaultColors.TextSoft, fontSize = 9.sp, letterSpacing = 1.5.sp, fontWeight = FontWeight.Bold)
    }
}
