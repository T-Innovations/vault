package com.tinnovations.vault.net

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.QuerySnapshot
import com.tinnovations.vault.game.GameLogic
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

/**
 * Online 1-v-1 duels (Round-by-round + Sprint) over Cloud Firestore.
 *
 * Trust model (mirrors iOS): each client owns its secret and scores the
 * opponent's guesses against it. Matchmaking uses an open-ticket queue claimed
 * in a transaction. All Firestore I/O is map-based for predictability.
 */
class MultiplayerManager(private val auth: AuthManager) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(DuelUiState(stage = DuelStage.Connecting))
    val state: StateFlow<DuelUiState> = _state.asStateFlow()

    private val _chat = MutableStateFlow<List<ChatMessage>>(emptyList())
    val chat: StateFlow<List<ChatMessage>> = _chat.asStateFlow()

    private var db: FirebaseFirestore? = null
    private var mode = OnlineMode.TurnBased
    private var codeLength = 4
    private var mySecret: List<Int>? = null
    private var oppUid: String? = null

    private var matchRef: DocumentReference? = null
    private var ticketRef: DocumentReference? = null
    private var docReg: ListenerRegistration? = null
    private var guessReg: ListenerRegistration? = null
    private var chatReg: ListenerRegistration? = null
    private var ticketReg: ListenerRegistration? = null

    fun start(mode: OnlineMode, codeLength: Int) {
        val myUid = auth.uid
        val firestore = firestoreOrNull()
        if (!auth.available || myUid == null || firestore == null) {
            _state.value = DuelUiState(stage = DuelStage.Unavailable, mode = mode, codeLength = codeLength,
                message = "Sign in with Google to play online.")
            return
        }
        db = firestore
        this.mode = mode
        this.codeLength = codeLength
        this.mySecret = null
        _state.value = DuelUiState(stage = DuelStage.Searching, mode = mode, codeLength = codeLength,
            guessCap = if (mode == OnlineMode.Sprint) GameLogic.SPRINT_GUESSES else null,
            message = "Finding an opponent…")
        scope.launch { matchmake(myUid) }
    }

    private suspend fun matchmake(myUid: String) {
        val firestore = db ?: return
        val myName = auth.displayName ?: "Player"
        try {
            val open = firestore.collection(Fs.MATCHMAKING)
                .whereEqualTo(Fs.MODE, mode.wire)
                .whereEqualTo(Fs.CODE_LENGTH, codeLength)
                .whereEqualTo(Fs.OPEN, true)
                .limit(10).get().await()
            val candidate = open.documents.firstOrNull { it.getString("uid") != myUid }
            if (candidate != null) {
                val claimed = tryClaim(candidate.id, myUid, myName)
                if (claimed != null) { attach(claimed); return }
            }
            createTicketAndWait(myUid, myName)
        } catch (e: Exception) {
            _state.value = _state.value.copy(stage = DuelStage.Error, message = friendly(e))
        }
    }

    private suspend fun tryClaim(ticketId: String, myUid: String, myName: String): String? {
        val firestore = db ?: return null
        val ticket = firestore.collection(Fs.MATCHMAKING).document(ticketId)
        val duel = firestore.collection(Fs.DUELS).document()
        return try {
            firestore.runTransaction { txn ->
                val t = txn.get(ticket)
                if (t.getBoolean(Fs.OPEN) != true) return@runTransaction null
                val waiterUid = t.getString("uid") ?: return@runTransaction null
                val waiterName = t.getString(Fs.NAME) ?: "Player"
                val players = listOf(waiterUid, myUid)
                txn.set(duel, mapOf(
                    Fs.MODE to mode.wire,
                    Fs.CODE_LENGTH to codeLength,
                    Fs.PLAYERS to players,
                    Fs.NAMES to mapOf(waiterUid to waiterName, myUid to myName),
                    Fs.STATUS to Fs.ST_SETUP,
                    Fs.READY to mapOf(waiterUid to false, myUid to false),
                    Fs.TURN to players.sorted().first(),
                    Fs.WINNER to null,
                    Fs.CREATED_AT to FieldValue.serverTimestamp(),
                ))
                txn.update(ticket, mapOf(Fs.OPEN to false, Fs.MATCH_ID to duel.id))
                duel.id
            }.await()
        } catch (_: Exception) { null }
    }

    private suspend fun createTicketAndWait(myUid: String, myName: String) {
        val firestore = db ?: return
        val ref = firestore.collection(Fs.MATCHMAKING).document()
        ticketRef = ref
        ref.set(mapOf(
            "uid" to myUid, Fs.NAME to myName,
            Fs.MODE to mode.wire, Fs.CODE_LENGTH to codeLength,
            Fs.OPEN to true, Fs.MATCH_ID to null,
            Fs.CREATED_AT to FieldValue.serverTimestamp(),
        )).await()
        ticketReg = ref.addSnapshotListener { snap, _ ->
            val mid = snap?.getString(Fs.MATCH_ID)
            if (mid != null) {
                ticketReg?.remove(); ticketReg = null
                attach(mid)
            }
        }
    }

    private fun attach(matchId: String) {
        val firestore = db ?: return
        val ref = firestore.collection(Fs.DUELS).document(matchId)
        matchRef = ref
        docReg = ref.addSnapshotListener { snap, _ -> if (snap != null && snap.exists()) onMatchDoc(snap) }
        guessReg = ref.collection(Fs.GUESSES).orderBy(Fs.SEQ).addSnapshotListener { qs, _ -> if (qs != null) onGuesses(qs) }
        chatReg = ref.collection(Fs.CHAT).orderBy(Fs.SEQ).addSnapshotListener { qs, _ -> if (qs != null) onChat(qs) }
    }

    @Suppress("UNCHECKED_CAST")
    private fun onMatchDoc(snap: DocumentSnapshot) {
        val myUid = auth.uid ?: return
        val ref = matchRef ?: return
        val players = (snap.get(Fs.PLAYERS) as? List<String>) ?: return
        oppUid = players.firstOrNull { it != myUid }
        val names = snap.get(Fs.NAMES) as? Map<String, String>
        val status = snap.getString(Fs.STATUS)
        val winner = snap.getString(Fs.WINNER)
        val turn = snap.getString(Fs.TURN)
        val ready = snap.get(Fs.READY) as? Map<String, Boolean>

        // Promote setup → playing once both have locked a secret.
        if (status == Fs.ST_SETUP && ready?.get(players[0]) == true && ready[players[1]] == true) {
            ref.update(Fs.STATUS, Fs.ST_PLAYING)
        }

        val stage = when {
            winner != null || status == Fs.ST_DONE -> DuelStage.Done
            status == Fs.ST_PLAYING -> DuelStage.Playing
            mySecret != null -> DuelStage.WaitingForOpponent
            else -> DuelStage.Setup
        }
        val outcome = when (winner) {
            null -> null
            myUid -> Outcome.You
            Fs.WINNER_DRAW -> Outcome.Draw
            else -> Outcome.Opponent
        }
        val reveal = snap.get(Fs.REVEAL) as? Map<String, List<*>>
        val oppSecret = (reveal?.get(oppUid))?.mapNotNull { (it as? Long)?.toInt() }

        _state.value = _state.value.copy(
            stage = stage,
            mode = OnlineMode.from(snap.getString(Fs.MODE)),
            codeLength = (snap.getLong(Fs.CODE_LENGTH) ?: codeLength.toLong()).toInt(),
            opponentName = names?.get(oppUid),
            myTurn = if (mode == OnlineMode.Sprint) true else (turn == myUid),
            outcome = outcome,
            opponentSecret = oppSecret,
            message = null,
        )
    }

    @Suppress("UNCHECKED_CAST")
    private fun onGuesses(qs: QuerySnapshot) {
        val myUid = auth.uid ?: return
        val ref = matchRef ?: return
        val secret = mySecret
        val docs = qs.documents

        // Score the opponent's unscored guesses against my secret.
        if (secret != null) {
            for (d in docs) {
                if (d.getString(Fs.BY) == oppUid && (d.getLong(Fs.EXACT) ?: -1L).toInt() < 0) {
                    val digits = (d.get(Fs.DIGITS) as? List<*>)?.mapNotNull { (it as? Long)?.toInt() } ?: continue
                    val fb = GameLogic.evaluateGuess(secret.toIntArray(), digits.toIntArray())
                    d.reference.update(mapOf(Fs.EXACT to fb.exact, Fs.MISPLACED to fb.misplaced))
                    if (fb.exact == codeLength) {
                        ref.update(mapOf(
                            Fs.WINNER to oppUid,
                            Fs.STATUS to Fs.ST_DONE,
                            "${Fs.REVEAL}.$myUid" to secret,
                        ))
                    }
                }
            }
        }

        val mine = docs.filter { it.getString(Fs.BY) == myUid }.map {
            GuessResult(
                digits = (it.get(Fs.DIGITS) as? List<*>)?.mapNotNull { v -> (v as? Long)?.toInt() } ?: emptyList(),
                exact = (it.getLong(Fs.EXACT) ?: -1L).toInt(),
                misplaced = (it.getLong(Fs.MISPLACED) ?: -1L).toInt(),
            )
        }
        val oppCount = docs.count { it.getString(Fs.BY) == oppUid }
        val oppSolvedMyCode = secret != null && docs.any {
            it.getString(Fs.BY) == oppUid && (it.getLong(Fs.EXACT) ?: -1L).toInt() == codeLength
        }

        // Sprint draw: both used all 10 guesses without cracking.
        if (mode == OnlineMode.Sprint && _state.value.outcome == null &&
            mine.size >= GameLogic.SPRINT_GUESSES && oppCount >= GameLogic.SPRINT_GUESSES
        ) {
            ref.update(mapOf(Fs.WINNER to Fs.WINNER_DRAW, Fs.STATUS to Fs.ST_DONE))
        }

        _state.value = _state.value.copy(
            myGuesses = mine,
            opponentGuessCount = oppCount,
            opponentSolved = oppSolvedMyCode,
        )
    }

    private fun onChat(qs: QuerySnapshot) {
        val myUid = auth.uid
        _chat.value = qs.documents.map {
            ChatMessage(
                id = it.id,
                fromUid = it.getString(Fs.FROM) ?: "",
                fromName = it.getString(Fs.FROM_NAME) ?: "Player",
                text = it.getString(Fs.TEXT) ?: "",
                mine = it.getString(Fs.FROM) == myUid,
            )
        }
    }

    fun submitSecret(secret: List<Int>) {
        val myUid = auth.uid ?: return
        val ref = matchRef ?: return
        mySecret = secret
        ref.update(mapOf("${Fs.READY}.$myUid" to true))
        _state.value = _state.value.copy(stage = DuelStage.WaitingForOpponent)
    }

    fun submitGuess(digits: List<Int>) {
        val myUid = auth.uid ?: return
        val ref = matchRef ?: return
        if (mode == OnlineMode.TurnBased && !_state.value.myTurn) return
        ref.collection(Fs.GUESSES).document().set(mapOf(
            Fs.BY to myUid,
            Fs.DIGITS to digits,
            Fs.EXACT to -1,
            Fs.MISPLACED to -1,
            Fs.SEQ to System.currentTimeMillis(),
        ))
        if (mode == OnlineMode.TurnBased) ref.update(Fs.TURN, oppUid)
    }

    fun sendChat(text: String) {
        val myUid = auth.uid ?: return
        val ref = matchRef ?: return
        val clean = text.trim().take(200)
        if (clean.isEmpty()) return
        ref.collection(Fs.CHAT).document().set(mapOf(
            Fs.FROM to myUid,
            Fs.FROM_NAME to (auth.displayName ?: "Player"),
            Fs.TEXT to clean,
            Fs.SEQ to System.currentTimeMillis(),
        ))
    }

    fun forfeit() {
        val ref = matchRef
        val opp = oppUid
        val myUid = auth.uid
        if (ref != null && opp != null && _state.value.outcome == null) {
            val updates = mutableMapOf<String, Any?>(Fs.WINNER to opp, Fs.STATUS to Fs.ST_DONE)
            mySecret?.let { if (myUid != null) updates["${Fs.REVEAL}.$myUid"] = it }
            ref.update(updates)
        }
    }

    /** Tear down listeners and remove a dangling matchmaking ticket. */
    fun leave() {
        docReg?.remove(); guessReg?.remove(); chatReg?.remove(); ticketReg?.remove()
        docReg = null; guessReg = null; chatReg = null; ticketReg = null
        // If we never matched, remove our open ticket so we don't sit in the queue.
        ticketRef?.let { tr ->
            scope.launch { try { tr.delete().await() } catch (_: Exception) {} }
        }
        ticketRef = null
        matchRef = null
        mySecret = null
        oppUid = null
        _chat.value = emptyList()
        _state.value = DuelUiState(stage = DuelStage.Connecting)
    }

    private fun firestoreOrNull(): FirebaseFirestore? =
        try { FirebaseFirestore.getInstance() } catch (_: Exception) { null }

    private fun friendly(e: Exception): String =
        e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Online play is temporarily unavailable."
}
