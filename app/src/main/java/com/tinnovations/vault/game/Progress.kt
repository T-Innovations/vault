package com.tinnovations.vault.game

/**
 * Snapshot of everything the app remembers about the player.
 *
 * Persisted on-device only. See [ProgressStore] and `PRIVACY.md`.
 */
data class Progress(
    val maxUnlocked: Int = 1,
    val totalOz: Int = 0,
    val winsPerLevel: Map<Int, Int> = emptyMap(),
) {
    /** First-launch / post-reset default. */
    companion object {
        val Empty = Progress()
    }

    fun reward(codeLength: Int): Int =
        GameLogic.reward(codeLength, winsPerLevel[codeLength] ?: 0)

    fun recordWin(codeLength: Int): Progress {
        val priorWins = winsPerLevel[codeLength] ?: 0
        val gained = GameLogic.reward(codeLength, priorWins)
        return copy(
            totalOz = totalOz + gained,
            winsPerLevel = winsPerLevel + (codeLength to priorWins + 1),
        )
    }

    fun unlock(level: Int): Progress =
        if (level > maxUnlocked) copy(maxUnlocked = level.coerceAtMost(10))
        else this

    // ── Online duel rewards (v1.2) ───────────────────────────────────────────
    // Winner +5 oz, loser −2 oz (floors at 0). Used by both online modes.
    // Mirrors iOS PlayerProfile.awardOnlineWin / awardOnlineLoss.
    fun awardOnlineWin(): Progress = copy(totalOz = totalOz + 5)
    fun awardOnlineLoss(): Progress = copy(totalOz = (totalOz - 2).coerceAtLeast(0))
}

/** Friendly meta describing each level's role in the heist arc. */
object LevelMeta {
    private val table: Map<Int, Pair<String, String>> = mapOf(
        1 to ("PETTY THIEF" to "1 digit · A piggy bank? Easy."),
        2 to ("PICKPOCKET" to "2 digits · Sleight of hand"),
        3 to ("BURGLAR" to "3 digits · A house safe"),
        4 to ("CAT BURGLAR" to "4 digits · The classic vault"),
        5 to ("SAFECRACKER" to "5 digits · Old school skills"),
        6 to ("MASTER THIEF" to "6 digits · Bank-grade"),
        7 to ("GHOST" to "7 digits · Untouchable"),
        8 to ("PHANTOM" to "8 digits · A legend whispered"),
        9 to ("ACE" to "9 digits · The big leagues"),
        10 to ("KINGPIN" to "10 digits · The Federal Reserve"),
    )

    fun label(level: Int): String = table[level]?.first ?: "VAULT"
    fun desc(level: Int): String = table[level]?.second ?: ""
}
