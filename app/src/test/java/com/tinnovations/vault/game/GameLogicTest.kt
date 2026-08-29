package com.tinnovations.vault.game

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * JVM unit tests for the pure-Kotlin game logic. These double as a parity
 * check against the iOS rules (GameConst.maxGuesses, generateSecret,
 * evaluateGuess, reward, and the Pad cursor model).
 *
 * Run with: ./gradlew :app:testDebugUnitTest
 */
class GameLogicTest {

    // ── maxGuesses: 10 for 1–5 digits, then +1 per extra digit (6→11 … 10→15) ──
    @Test fun maxGuesses_matchesIosBudget() {
        assertEquals(10, GameLogic.maxGuesses(1))
        assertEquals(10, GameLogic.maxGuesses(2))
        assertEquals(10, GameLogic.maxGuesses(3))
        assertEquals(10, GameLogic.maxGuesses(4))
        assertEquals(10, GameLogic.maxGuesses(5))
        assertEquals(11, GameLogic.maxGuesses(6))
        assertEquals(12, GameLogic.maxGuesses(7))
        assertEquals(13, GameLogic.maxGuesses(8))
        assertEquals(14, GameLogic.maxGuesses(9))
        assertEquals(15, GameLogic.maxGuesses(10))
    }

    @Test fun sprintCap_isTen() {
        assertEquals(10, GameLogic.SPRINT_GUESSES)
    }

    // ── generateSecret: right length, unique digits, all within 0–9 ──
    @Test fun generateSecret_isUniqueAndInRange() {
        val rng = Random(12345)
        for (len in 1..10) {
            repeat(50) {
                val s = GameLogic.generateSecret(len, rng)
                assertEquals("length $len", len, s.size)
                assertEquals("uniqueness $len", len, s.toSet().size)
                assertTrue("range $len", s.all { it in 0..9 })
            }
        }
    }

    // ── evaluateGuess: exact = right digit+slot, misplaced = right digit/wrong slot ──
    @Test fun evaluateGuess_allExact() {
        val fb = GameLogic.evaluateGuess(intArrayOf(1, 2, 3, 4), intArrayOf(1, 2, 3, 4))
        assertEquals(4, fb.exact); assertEquals(0, fb.misplaced)
    }

    @Test fun evaluateGuess_allMisplaced() {
        val fb = GameLogic.evaluateGuess(intArrayOf(1, 2, 3, 4), intArrayOf(4, 3, 2, 1))
        assertEquals(0, fb.exact); assertEquals(4, fb.misplaced)
    }

    @Test fun evaluateGuess_mixed() {
        // secret 0 1 2 · guess 2 1 5 → '1' exact (slot 1); '2' present wrong slot; '5' absent.
        val fb = GameLogic.evaluateGuess(intArrayOf(0, 1, 2), intArrayOf(2, 1, 5))
        assertEquals(1, fb.exact); assertEquals(1, fb.misplaced)
    }

    @Test fun evaluateGuess_noMatches() {
        val fb = GameLogic.evaluateGuess(intArrayOf(1, 2, 3, 4), intArrayOf(5, 6, 7, 8))
        assertEquals(0, fb.exact); assertEquals(0, fb.misplaced)
    }

    // ── reward: diminishing, floored at 0 ──
    @Test fun reward_diminishesAndFloors() {
        assertEquals(4, GameLogic.reward(4, 0))
        assertEquals(3, GameLogic.reward(4, 1))
        assertEquals(1, GameLogic.reward(4, 3))
        assertEquals(0, GameLogic.reward(4, 4))
        assertEquals(0, GameLogic.reward(4, 9))
    }

    // ── Pad: cursor-based entry, uniqueness, advance/wrap, backspace ──
    @Test fun pad_emptyAndComplete() {
        val empty = Pad.empty(4)
        assertEquals(4, empty.size)
        assertFalse(Pad.isComplete(empty))
        assertTrue(Pad.isComplete(listOf(1, 2, 3, 4)))
        assertEquals(listOf(1, 2, 3), Pad.values(listOf(1, null, 2, 3)))
    }

    @Test fun pad_placeAdvancesCursorAndRejectsDuplicates() {
        var state = Pad.place(Pad.empty(3), 0, 7)
        assertEquals(listOf(7, null, null), state.slots)
        assertEquals(1, state.cursor)
        // Duplicate digit is ignored, cursor unchanged.
        val dup = Pad.place(state.slots, state.cursor, 7)
        assertEquals(state.slots, dup.slots)
        assertEquals(1, dup.cursor)
        // Fill the rest.
        state = Pad.place(state.slots, state.cursor, 8)
        state = Pad.place(state.slots, state.cursor, 9)
        assertEquals(listOf(7, 8, 9), state.slots)
        assertTrue(Pad.isComplete(state.slots))
    }

    @Test fun pad_placeWrapsToFirstEmpty() {
        // Cursor at last slot, place → wraps to the first empty slot (index 0).
        val slots = listOf<Int?>(null, 2, 3)
        val state = Pad.place(slots, 2, 5)   // index 2 already filled? no: place writes at cursor
        // cursor 2 holds 3; placing 5 overwrites slot 2 then wraps to slot 0.
        assertEquals(5, state.slots[2])
        assertEquals(0, state.cursor)
    }

    @Test fun pad_deleteClearsThenStepsLeft() {
        // Filled slot at cursor → cleared in place.
        var state = Pad.delete(listOf(1, 2, 3), 1)
        assertEquals(listOf<Int?>(1, null, 3), state.slots)
        assertEquals(1, state.cursor)
        // Empty slot at cursor → step left and clear that one.
        state = Pad.delete(listOf<Int?>(1, null, 3), 1)
        assertEquals(listOf<Int?>(null, null, 3), state.slots)
        assertEquals(0, state.cursor)
    }

    // ── Progress: win recording, unlocks, online rewards ──
    @Test fun progress_recordWinAddsRewardOnce() {
        val p0 = Progress(maxUnlocked = 4, totalOz = 0)
        val p1 = p0.recordWin(4)
        assertEquals(4, p1.totalOz)
        assertEquals(1, p1.winsPerLevel[4])
        val p2 = p1.recordWin(4)            // second win pays 3
        assertEquals(7, p2.totalOz)
        assertEquals(2, p2.winsPerLevel[4])
    }

    @Test fun progress_unlockOnlyRaises() {
        val p = Progress(maxUnlocked = 3)
        assertEquals(4, p.unlock(4).maxUnlocked)
        assertEquals(3, p.unlock(2).maxUnlocked)   // never lowers
        assertEquals(10, p.unlock(99).maxUnlocked) // capped at 10
    }

    @Test fun progress_onlineRewardsFloorAtZero() {
        assertEquals(5, Progress(totalOz = 0).awardOnlineWin().totalOz)
        assertEquals(0, Progress(totalOz = 1).awardOnlineLoss().totalOz) // 1 - 2 floors to 0
        assertEquals(8, Progress(totalOz = 10).awardOnlineLoss().totalOz)
    }
}
