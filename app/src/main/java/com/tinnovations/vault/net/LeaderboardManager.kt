package com.tinnovations.vault.net

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

/**
 * Global oz leaderboard backed by the `leaderboard` Firestore collection
 * (one document per uid). The Android counterpart of the iOS Game Center
 * `vault.totalOz` board. Like iOS, scores ratchet up — a submitted oz value
 * only ever raises a player's stored peak, so online losses don't drop you.
 */
class LeaderboardManager(private val auth: AuthManager) {

    private val _top = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
    val top: StateFlow<List<LeaderboardEntry>> = _top.asStateFlow()

    private val _me = MutableStateFlow<LeaderboardEntry?>(null)
    val me: StateFlow<LeaderboardEntry?> = _me.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private fun db() = try { com.google.firebase.firestore.FirebaseFirestore.getInstance() } catch (_: Exception) { null }

    /** Submit the current oz balance (kept as the player's peak). */
    suspend fun submit(oz: Int, name: String) {
        val uid = auth.uid ?: return
        val firestore = db() ?: return
        val ref = firestore.collection(Fs.LEADERBOARD).document(uid)
        try {
            firestore.runTransaction { txn ->
                val snap = txn.get(ref)
                val existing = (snap.getLong(Fs.OZ) ?: 0L).toInt()
                val peak = maxOf(existing, oz)
                txn.set(
                    ref,
                    mapOf(
                        Fs.NAME to name,
                        Fs.OZ to peak,
                        Fs.UPDATED_AT to FieldValue.serverTimestamp(),
                    ),
                )
                null
            }.await()
        } catch (e: Exception) {
            _error.value = friendly(e)
        }
    }

    /** Load the top [count] entries plus the local player's own row. */
    suspend fun loadTop(count: Int = 10) {
        val firestore = db()
        if (firestore == null || !auth.available) {
            _error.value = "Sign in to appear on the leaderboard."
            return
        }
        _loading.value = true
        _error.value = null
        try {
            val snap = firestore.collection(Fs.LEADERBOARD)
                .orderBy(Fs.OZ, Query.Direction.DESCENDING)
                .limit(count.toLong())
                .get()
                .await()
            val myUid = auth.uid
            val entries = snap.documents.mapIndexed { i, d ->
                LeaderboardEntry(
                    uid = d.id,
                    name = d.getString(Fs.NAME) ?: "Anonymous",
                    oz = (d.getLong(Fs.OZ) ?: 0L).toInt(),
                    rank = i + 1,
                    isLocalPlayer = d.id == myUid,
                )
            }
            _top.value = entries

            // Load "me" if not already in the visible top list.
            if (myUid != null && entries.none { it.uid == myUid }) {
                val mineDoc = firestore.collection(Fs.LEADERBOARD).document(myUid).get().await()
                if (mineDoc.exists()) {
                    _me.value = LeaderboardEntry(
                        uid = myUid,
                        name = mineDoc.getString(Fs.NAME) ?: (auth.displayName ?: "You"),
                        oz = (mineDoc.getLong(Fs.OZ) ?: 0L).toInt(),
                        rank = 0,
                        isLocalPlayer = true,
                    )
                } else _me.value = null
            } else _me.value = null
        } catch (e: Exception) {
            _error.value = friendly(e)
        } finally {
            _loading.value = false
        }
    }

    private fun friendly(e: Exception): String =
        e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Couldn't reach the leaderboard."
}
