package com.tinnovations.vault.game

import kotlin.random.Random

/**
 * Duel-mode "vs. Computer" bot.
 *
 * Matches iOS 1:1 (`DuelView.aiGenerateGuess`): the bot is intentionally
 * memoryless — each turn it just plays a fresh shuffle of [codeLength] unique
 * digits. It does not learn from feedback, so it feels like a casual,
 * beatable rival rather than a perfect solver.
 */
class DuelAi(
    private val codeLength: Int,
    private val random: Random = Random.Default,
) {
    /** A random guess of [codeLength] unique digits drawn from 0–9. */
    fun nextGuess(): IntArray =
        (0..9).shuffled(random).take(codeLength).toIntArray()

    /** No-op: the iOS bot ignores feedback. Kept for call-site symmetry. */
    @Suppress("UNUSED_PARAMETER")
    fun observe(guess: IntArray, feedback: GameLogic.Feedback) { /* memoryless */ }
}
