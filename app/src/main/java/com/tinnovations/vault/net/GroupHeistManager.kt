package com.tinnovations.vault.net

import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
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
 * Group Heist — 2–4 players race to crack ONE shared code, taking turns in a
 * random order. Host-authority model (1:1 with iOS GroupHeistManager): the
 * player who creates the lobby is the host. The host generates the secret
 * (held only in memory), scores every guess — its own included — by the same
 * code path, advances the turn, and reveals the secret only when someone wins.
 */
class GroupHeistManager(private val auth: AuthManager) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(GroupUiState(stage = GroupStage.Connecting))
    val state: StateFlow<GroupUiState> = _state.asStateFlow()

    private var db: FirebaseFirestore? = null
    private var groupRef: DocumentReference? = null
    private var docReg: ListenerRegistration? = null
    private var guessReg: ListenerRegistration? = null

    private var hostSecret: List<Int>? = null   // host-only, in memory
    private var iCreatedIt = false
    private var codeLength = 4

    // Cached doc state, merged with guess-derived history on every recompute().
    private var gPlayers: List<String> = emptyList()
    private var gNames: Map<String, String> = emptyMap()
    private var gHost: String? = null
    private var gOrder: List<String> = emptyList()
    private var gTurnIndex: Int = 0
    private var gStatus: String? = null
    private var gWinner: String? = null
    private var gSecret: List<Int>? = null
    private var gHistory: List<GroupGuessRow> = emptyList()
    private var gCounts: Map<String, Int> = emptyMap()

    fun start(codeLength: Int) {
        val myUid = auth.uid
        val firestore = firestoreOrNull()
        if (!auth.available || myUid == null || firestore == null) {
            _state.value = GroupUiState(stage = GroupStage.Unavailable, codeLength = codeLength,
                message = "Sign in with Google to play online.")
            return
        }
        db = firestore
        this.codeLength = codeLength
        _state.value = GroupUiState(stage = GroupStage.Connecting, codeLength = codeLength, myUid = myUid,
            message = "Joining a heist…")
        scope.launch { joinOrCreate(myUid) }
    }

    private suspend fun joinOrCreate(myUid: String) {
        val firestore = db ?: return
        val myName = auth.displayName ?: "Player"
        try {
            val open = firestore.collection(Fs.GROUPS)
                .whereEqualTo(Fs.CODE_LENGTH, codeLength)
                .whereEqualTo(Fs.STATUS, "lobby")
                .whereEqualTo(Fs.OPEN, true)
                .limit(8).get().await()
            val candidate = open.documents.firstOrNull {
                val players = (it.get(Fs.PLAYERS) as? List<*>)?.map { p -> p.toString() } ?: emptyList()
                players.size < 4 && !players.contains(myUid)
            }
            if (candidate != null && joinLobby(candidate.id, myUid, myName)) {
                attach(candidate.id); return
            }
            // Create a new lobby — I become host and hold the secret in memory.
            hostSecret = GameLogic.generateSecret(codeLength).toList()
            iCreatedIt = true
            val ref = firestore.collection(Fs.GROUPS).document()
            ref.set(mapOf(
                Fs.CODE_LENGTH to codeLength,
                Fs.STATUS to "lobby",
                Fs.OPEN to true,
                Fs.PLAYERS to listOf(myUid),
                Fs.NAMES to mapOf(myUid to myName),
                Fs.HOST to myUid,
                Fs.ORDER to emptyList<String>(),
                Fs.TURN_INDEX to 0L,
                Fs.WINNER to null,
                Fs.CREATED_AT to FieldValue.serverTimestamp(),
            )).await()
            attach(ref.id)
        } catch (e: Exception) {
            _state.value = _state.value.copy(stage = GroupStage.Error, message = friendly(e))
        }
    }

    private suspend fun joinLobby(id: String, myUid: String, myName: String): Boolean {
        val firestore = db ?: return false
        val ref = firestore.collection(Fs.GROUPS).document(id)
        return try {
            firestore.runTransaction { txn ->
                val s = txn.get(ref)
                @Suppress("UNCHECKED_CAST")
                val players = (s.get(Fs.PLAYERS) as? List<String>) ?: emptyList()
                if (s.getString(Fs.STATUS) != "lobby" || players.size >= 4 || players.contains(myUid)) {
                    return@runTransaction false
                }
                val newPlayers = players + myUid
                txn.update(ref, mapOf(
                    Fs.PLAYERS to newPlayers,
                    "${Fs.NAMES}.$myUid" to myName,
                    Fs.OPEN to (newPlayers.size < 4),
                ))
                true
            }.await()
        } catch (_: Exception) { false }
    }

    private fun attach(id: String) {
        val firestore = db ?: return
        val ref = firestore.collection(Fs.GROUPS).document(id)
        groupRef = ref
        docReg = ref.addSnapshotListener { snap, _ -> if (snap != null && snap.exists()) onGroupDoc(snap) }
        guessReg = ref.collection(Fs.GUESSES).orderBy(Fs.SEQ).addSnapshotListener { qs, _ -> if (qs != null) onGuesses(qs) }
    }

    /** Host only: lock the lobby, randomise turn order, begin play. */
    fun startGame() {
        val ref = groupRef ?: return
        if (auth.uid != gHost) return
        val order = gPlayers.shuffled()
        ref.update(mapOf(
            Fs.STATUS to "playing",
            Fs.ORDER to order,
            Fs.TURN_INDEX to 0L,
            Fs.OPEN to false,
        ))
    }

    fun submitGuess(digits: List<Int>) {
        val myUid = auth.uid ?: return
        val ref = groupRef ?: return
        if (gStatus != "playing" || _state.value.currentTurnUid != myUid) return
        ref.collection(Fs.GUESSES).document().set(mapOf(
            Fs.BY to myUid,
            Fs.DIGITS to digits,
            Fs.EXACT to -1,
            Fs.MISPLACED to -1,
            Fs.SEQ to System.currentTimeMillis(),
        ))
        // Scoring + turn advance is the host's job (see onGuesses).
    }

    @Suppress("UNCHECKED_CAST")
    private fun onGroupDoc(snap: DocumentSnapshot) {
        gPlayers = (snap.get(Fs.PLAYERS) as? List<String>) ?: emptyList()
        gNames = (snap.get(Fs.NAMES) as? Map<String, String>) ?: emptyMap()
        gHost = snap.getString(Fs.HOST)
        gOrder = (snap.get(Fs.ORDER) as? List<String>) ?: emptyList()
        gTurnIndex = (snap.getLong(Fs.TURN_INDEX) ?: 0L).toInt()
        gStatus = snap.getString(Fs.STATUS)
        gWinner = snap.getString(Fs.WINNER)
        gSecret = (snap.get(Fs.SECRET) as? List<*>)?.mapNotNull { (it as? Long)?.toInt() }
        recompute()
    }

    @Suppress("UNCHECKED_CAST")
    private fun onGuesses(qs: QuerySnapshot) {
        val ref = groupRef ?: return
        val docs = qs.documents
        val isHost = auth.uid == gHost
        val secret = hostSecret

        // Host scores every unscored guess against the shared secret and advances.
        if (isHost && secret != null && gStatus == "playing" && gWinner == null) {
            for (d in docs) {
                if ((d.getLong(Fs.EXACT) ?: -1L).toInt() < 0) {
                    val digits = (d.get(Fs.DIGITS) as? List<*>)?.mapNotNull { (it as? Long)?.toInt() } ?: continue
                    val fb = GameLogic.evaluateGuess(secret.toIntArray(), digits.toIntArray())
                    d.reference.update(mapOf(Fs.EXACT to fb.exact, Fs.MISPLACED to fb.misplaced))
                    if (fb.exact == codeLength) {
                        ref.update(mapOf(
                            Fs.WINNER to (d.getString(Fs.BY)),
                            Fs.STATUS to "done",
                            Fs.SECRET to secret,
                        ))
                    } else {
                        ref.update(Fs.TURN_INDEX, (gTurnIndex + 1).toLong())
                    }
                }
            }
        }

        gHistory = docs.mapNotNull { d ->
            val by = d.getString(Fs.BY) ?: return@mapNotNull null
            val exact = (d.getLong(Fs.EXACT) ?: -1L).toInt()
            if (exact < 0) return@mapNotNull null // only show scored rows
            GroupGuessRow(
                byUid = by,
                byName = gNames[by] ?: "Player",
                digits = (d.get(Fs.DIGITS) as? List<*>)?.mapNotNull { (it as? Long)?.toInt() } ?: emptyList(),
                exact = exact,
                misplaced = (d.getLong(Fs.MISPLACED) ?: 0L).toInt(),
            )
        }
        gCounts = docs.groupingBy { it.getString(Fs.BY) ?: "" }.eachCount()
        recompute()
    }

    private fun recompute() {
        val myUid = auth.uid
        val stage = when (gStatus) {
            "lobby" -> GroupStage.Lobby
            "playing" -> GroupStage.Playing
            "done" -> GroupStage.Done
            else -> GroupStage.Connecting
        }
        val currentTurn = if (gStatus == "playing" && gOrder.isNotEmpty())
            gOrder[gTurnIndex % gOrder.size] else null
        _state.value = GroupUiState(
            stage = stage,
            codeLength = codeLength,
            players = gPlayers.map { GroupPlayer(it, gNames[it] ?: "Player", gCounts[it] ?: 0) },
            history = gHistory,
            currentTurnUid = currentTurn,
            myUid = myUid,
            hostUid = gHost,
            winnerUid = gWinner,
            winnerName = gWinner?.let { gNames[it] },
            secret = gSecret,
            message = null,
        )
    }

    fun leave() {
        docReg?.remove(); guessReg?.remove()
        docReg = null; guessReg = null
        // If I created an empty lobby that never started, clean it up.
        val ref = groupRef
        if (ref != null && iCreatedIt && gStatus == "lobby" && gPlayers.size <= 1) {
            scope.launch { try { ref.delete().await() } catch (_: Exception) {} }
        }
        groupRef = null
        hostSecret = null
        iCreatedIt = false
        gPlayers = emptyList(); gNames = emptyMap(); gOrder = emptyList()
        gHistory = emptyList(); gCounts = emptyMap()
        gStatus = null; gWinner = null; gSecret = null
        _state.value = GroupUiState(stage = GroupStage.Connecting)
    }

    private fun firestoreOrNull(): FirebaseFirestore? =
        try { FirebaseFirestore.getInstance() } catch (_: Exception) { null }

    private fun friendly(e: Exception): String =
        e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Online play is temporarily unavailable."
}
