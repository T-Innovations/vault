package com.tinnovations.vault.game

/** Result of a cursor-model mutation: the new slots and where the cursor lands. */
data class PadState(val slots: List<Int?>, val cursor: Int)

/**
 * Keypad input model (cursor-based entry) — a 1:1 port of iOS `Pad`.
 *
 * Guesses and secrets are entered into a fixed-length array of optional slots.
 * This lets the player tap any position to move a cursor and edit that slot
 * directly, instead of only filling strictly left-to-right. Digits stay unique.
 * All the keypad math lives here so every screen behaves identically.
 */
object Pad {

    /** An empty slot list of the given length. */
    fun empty(length: Int): List<Int?> = List(length) { null }

    /** True when there is at least one slot and every slot is filled. */
    fun isComplete(slots: List<Int?>): Boolean =
        slots.isNotEmpty() && slots.none { it == null }

    /** The compact list of entered digits (drops empty slots). */
    fun values(slots: List<Int?>): List<Int> = slots.filterNotNull()

    /** Whether [digit] is already placed somewhere in [slots]. */
    fun contains(slots: List<Int?>, digit: Int): Boolean = slots.contains(digit)

    /**
     * Place [digit] at the cursor (no-op if the digit is already used or the
     * cursor is out of range), then advance the cursor to the next empty slot
     * to the right — wrapping to the first empty slot if there's none to the
     * right. If every slot is now full, the cursor stays put.
     */
    fun place(slots: List<Int?>, cursor: Int, digit: Int): PadState {
        val len = slots.size
        if (len == 0 || cursor < 0 || cursor >= len) return PadState(slots, cursor)
        if (slots.contains(digit)) return PadState(slots, cursor)   // digits are unique
        val out = slots.toMutableList()
        out[cursor] = digit
        val next = ((cursor + 1) until len).firstOrNull { out[it] == null }
            ?: (0 until len).firstOrNull { out[it] == null }
        return PadState(out, next ?: cursor)
    }

    /**
     * Backspace: clear the slot at the cursor if it's filled; otherwise step
     * one slot left and clear that one. The cursor ends on the cleared slot.
     */
    fun delete(slots: List<Int?>, cursor: Int): PadState {
        val len = slots.size
        if (len == 0) return PadState(slots, cursor)
        val c = cursor.coerceIn(0, len - 1)
        val out = slots.toMutableList()
        return if (out[c] != null) {
            out[c] = null
            PadState(out, c)
        } else {
            val prev = maxOf(0, c - 1)
            out[prev] = null
            PadState(out, prev)
        }
    }
}
