package com.tinnovations.vault.game

import kotlin.random.Random

/**
 * Pure-Kotlin game logic — no Android, no I/O. Mirrors the helpers in the iOS
 * `GameLogic.swift` / original `vault.jsx` so all three codebases stay
 * behaviorally identical.
 */
object GameLogic {

    val ALL_LEVELS: IntRange = 1..10
    val DIGITS: IntRange = 0..9

    /**
     * Single-player & offline-duel attempt budget. Larger vaults get more
     * breathing room: 10 attempts for 1–5 digits, then +1 for each extra
     * digit — 6→11, 7→12, 8→13, 9→14, 10→15. (Matches iOS
     * `GameConst.maxGuesses(for:)`.)
     */
    fun maxGuesses(codeLength: Int): Int =
        if (codeLength <= 5) 10 else 10 + (codeLength - 5)

    /**
     * Fixed guess cap for the online **Sprint** mode. Kept at 10 by design so
     * the "10-guess sprint" rule stays consistent regardless of code length.
     */
    const val SPRINT_GUESSES: Int = 10

    /**
     * Generate a secret of [length] unique digits drawn from 0..9.
     * Throws if the caller asks for more digits than the alphabet permits.
     */
    fun generateSecret(length: Int, random: Random = Random.Default): IntArray {
        require(length in 1..10) { "Vault length must be 1..10" }
        val pool = (0..9).toMutableList()
        val out = IntArray(length)
        for (i in 0 until length) {
            val idx = random.nextInt(pool.size)
            out[i] = pool.removeAt(idx)
        }
        return out
    }

    data class Feedback(val exact: Int, val misplaced: Int)

    /**
     * Score a [guess] against a [secret]. Returns "exact" pegs (right digit,
     * right slot) and "misplaced" pegs (right digit, wrong slot). Mirrors the
     * iOS / JS implementation byte-for-byte.
     */
    fun evaluateGuess(secret: IntArray, guess: IntArray): Feedback {
        require(secret.size == guess.size) { "Guess and secret must be the same length" }
        val len = secret.size
        var exact = 0
        var misplaced = 0
        val sUsed = BooleanArray(len)
        val gUsed = BooleanArray(len)

        for (i in 0 until len) {
            if (guess[i] == secret[i]) {
                exact++
                sUsed[i] = true
                gUsed[i] = true
            }
        }
        for (i in 0 until len) {
            if (gUsed[i]) continue
            for (j in 0 until len) {
                if (sUsed[j]) continue
                if (guess[i] == secret[j]) {
                    misplaced++
                    sUsed[j] = true
                    break
                }
            }
        }
        return Feedback(exact, misplaced)
    }

    /**
     * Diminishing reward. First crack of an N-digit vault pays N oz, the
     * second pays N-1, and so on, floored at 0. Intentionally deflationary —
     * no top-up loop, no IAP, just heists.
     */
    fun reward(codeLength: Int, priorWins: Int): Int =
        (codeLength - priorWins).coerceAtLeast(0)
}
