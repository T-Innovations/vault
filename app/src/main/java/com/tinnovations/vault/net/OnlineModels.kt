package com.tinnovations.vault.net

/**
 * Shared online-play model types + Firestore schema constants.
 *
 * Online play is backed by Cloud Firestore. Each client is authoritative for
 * its OWN secret (mirroring the iOS Game Center trust model): when an opponent
 * submits a guess against your code, *your* device scores it and writes back
 * the hit/close feedback. Secrets live only in client memory and are revealed
 * in the match document only once the duel ends.
 */

enum class OnlineMode(val wire: String, val title: String) {
    TurnBased("turnBased", "Round-by-round"),
    Sprint("sprint", "Sprint");

    companion object {
        fun from(wire: String?): OnlineMode = entries.firstOrNull { it.wire == wire } ?: TurnBased
    }
}

/** One scored guess (digits + feedback). exact/misplaced are -1 until scored. */
data class GuessResult(
    val digits: List<Int>,
    val exact: Int = -1,
    val misplaced: Int = -1,
) {
    val scored: Boolean get() = exact >= 0
}

/** A single in-duel chat line. */
data class ChatMessage(
    val id: String,
    val fromUid: String,
    val fromName: String,
    val text: String,
    val mine: Boolean,
)

/** High-level stage of an online 1-v-1 duel, surfaced to the UI. */
enum class DuelStage { Unavailable, Connecting, Searching, Setup, WaitingForOpponent, Playing, Done, Error }

data class DuelUiState(
    val stage: DuelStage = DuelStage.Connecting,
    val mode: OnlineMode = OnlineMode.TurnBased,
    val codeLength: Int = 4,
    val opponentName: String? = null,
    val myGuesses: List<GuessResult> = emptyList(),
    val opponentGuessCount: Int = 0,
    val opponentSolved: Boolean = false,
    val myTurn: Boolean = true,
    val guessCap: Int? = null,           // Sprint = 10; turn-based = null (unlimited)
    val outcome: Outcome? = null,        // set when stage == Done
    val opponentSecret: List<Int>? = null,
    val message: String? = null,         // status / error line
)

enum class Outcome { You, Opponent, Draw }

/** High-level stage of a Group Heist (2–4 players, one shared code). */
enum class GroupStage { Unavailable, Connecting, Lobby, Playing, Done, Error }

data class GroupPlayer(val uid: String, val name: String, val guesses: Int)

data class GroupGuessRow(
    val byUid: String,
    val byName: String,
    val digits: List<Int>,
    val exact: Int,
    val misplaced: Int,
)

data class GroupUiState(
    val stage: GroupStage = GroupStage.Connecting,
    val codeLength: Int = 4,
    val players: List<GroupPlayer> = emptyList(),
    val history: List<GroupGuessRow> = emptyList(),
    val currentTurnUid: String? = null,
    val myUid: String? = null,
    val hostUid: String? = null,
    val winnerUid: String? = null,
    val winnerName: String? = null,
    val secret: List<Int>? = null,       // revealed at the end
    val message: String? = null,
) {
    val isHost: Boolean get() = myUid != null && myUid == hostUid
    val isMyTurn: Boolean get() = myUid != null && myUid == currentTurnUid
    val canStart: Boolean get() = stage == GroupStage.Lobby && isHost && players.size >= 2
}

/** A leaderboard row (Top-10 + me) read from the `leaderboard` collection. */
data class LeaderboardEntry(
    val uid: String,
    val name: String,
    val oz: Int,
    val rank: Int,
    val isLocalPlayer: Boolean,
)

/** Firestore collection / field names — kept in one place. */
object Fs {
    const val LEADERBOARD = "leaderboard"
    const val DUELS = "duels"
    const val GROUPS = "groupHeists"
    const val MATCHMAKING = "matchmaking"
    const val GUESSES = "guesses"
    const val CHAT = "chat"

    // leaderboard fields
    const val NAME = "name"
    const val OZ = "oz"
    const val UPDATED_AT = "updatedAt"

    // match / matchmaking fields
    const val MODE = "mode"
    const val CODE_LENGTH = "codeLength"
    const val PLAYERS = "players"
    const val NAMES = "names"
    const val STATUS = "status"
    const val TURN = "turn"
    const val WINNER = "winner"
    const val READY = "ready"
    const val REVEAL = "reveal"
    const val OPEN = "open"
    const val MATCH_ID = "matchId"
    const val CREATED_AT = "createdAt"
    const val HOST = "host"
    const val SECRET = "secret"
    const val ORDER = "order"
    const val TURN_INDEX = "turnIndex"

    // guess fields
    const val BY = "by"
    const val DIGITS = "digits"
    const val EXACT = "exact"
    const val MISPLACED = "misplaced"
    const val SEQ = "seq"

    // chat fields
    const val TEXT = "text"
    const val FROM = "from"
    const val FROM_NAME = "fromName"

    // status values
    const val ST_SETUP = "setup"
    const val ST_PLAYING = "playing"
    const val ST_DONE = "done"
    const val WINNER_DRAW = "draw"
}
