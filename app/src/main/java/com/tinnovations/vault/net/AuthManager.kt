package com.tinnovations.vault.net

import android.content.Context
import android.content.Intent
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.tasks.await

data class AuthState(
    val available: Boolean = false,   // Firebase configured (real google-services.json)
    val signedIn: Boolean = false,
    val uid: String? = null,
    val displayName: String? = null,
)

/**
 * Wraps Firebase Authentication + Google Sign-In. The online display name is
 * the player's Google account name — the Android analogue of the iOS Game
 * Center alias (so there is no in-app name picker).
 *
 * Everything is defensive: with the placeholder google-services.json (or none),
 * [AuthState.available] stays false and the UI shows a "configure Firebase /
 * sign in unavailable" state — exactly the way iOS degrades when Game Center
 * isn't signed in.
 */
class AuthManager(private val appContext: Context) {

    private val _state = MutableStateFlow(AuthState())
    val state: StateFlow<AuthState> = _state.asStateFlow()

    val uid: String? get() = _state.value.uid
    val displayName: String? get() = _state.value.displayName
    val available: Boolean get() = _state.value.available

    private val webClientId: String? by lazy { resolveWebClientId() }
    private var auth: FirebaseAuth? = null

    fun init() {
        val configured = try {
            FirebaseApp.getInstance(); webClientId != null
        } catch (_: Exception) { false }
        if (!configured) { _state.value = AuthState(available = false); return }

        val a = try { FirebaseAuth.getInstance() } catch (_: Exception) { null }
        auth = a
        if (a == null) { _state.value = AuthState(available = false); return }

        a.addAuthStateListener { fb ->
            val u = fb.currentUser
            _state.value = AuthState(
                available = true,
                signedIn = u != null,
                uid = u?.uid,
                displayName = u?.displayName?.takeIf { it.isNotBlank() }
                    ?: u?.email?.substringBefore("@"),
            )
        }
        val u = a.currentUser
        _state.value = AuthState(true, u != null, u?.uid, u?.displayName ?: u?.email?.substringBefore("@"))
    }

    fun signInIntent(context: Context): Intent? = googleSignInClient(context)?.signInIntent

    private fun googleSignInClient(context: Context): GoogleSignInClient? {
        val id = webClientId ?: return null
        val opts = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestIdToken(id)
            .requestEmail()
            .build()
        return GoogleSignIn.getClient(context, opts)
    }

    /** Exchange the Google ID token for a Firebase credential and sign in. */
    suspend fun completeSignIn(idToken: String): Result<Unit> {
        val a = auth ?: return Result.failure(IllegalStateException("Firebase not configured"))
        return try {
            a.signInWithCredential(GoogleAuthProvider.getCredential(idToken, null)).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun signOut(context: Context) {
        try { auth?.signOut() } catch (_: Exception) {}
        try { googleSignInClient(context)?.signOut() } catch (_: Exception) {}
    }

    /**
     * Deletes the player's online data: removes their leaderboard row from
     * Firestore and deletes their Firebase Auth account, then signs out of
     * Google. Satisfies the Google Play "account/data deletion" requirement.
     * Does NOT touch local single-player progress (that's Reset progress).
     */
    suspend fun deleteOnlineData(context: Context): Result<Unit> {
        val a = auth ?: return Result.failure(IllegalStateException("Online play isn't configured."))
        val user = a.currentUser ?: return Result.failure(IllegalStateException("You're not signed in."))
        val uid = user.uid
        return try {
            // Best-effort removal of the durable per-user record (name + score).
            try {
                FirebaseFirestore.getInstance().collection(Fs.LEADERBOARD).document(uid).delete().await()
            } catch (_: Exception) { /* continue to account deletion regardless */ }
            // Delete the authentication account itself.
            user.delete().await()
            try { googleSignInClient(context)?.signOut() } catch (_: Exception) {}
            Result.success(Unit)
        } catch (e: Exception) {
            val msg = if (e is com.google.firebase.auth.FirebaseAuthRecentLoginRequiredException)
                "For security, deleting your account needs a fresh sign-in. Sign in again from Duel mode, then retry."
            else (e.localizedMessage ?: "Couldn't complete deletion. Check your connection and retry.")
            Result.failure(Exception(msg))
        }
    }

    // The web client id resource is emitted by the google-services plugin from
    // the oauth_client (client_type 3) in google-services.json. Resolved by name
    // so a missing resource is a graceful null rather than a compile error.
    private fun resolveWebClientId(): String? = try {
        val resId = appContext.resources.getIdentifier("default_web_client_id", "string", appContext.packageName)
        if (resId == 0) null
        else appContext.getString(resId).takeUnless { it.isBlank() || it.contains("replaceme", ignoreCase = true) }
    } catch (_: Exception) { null }
}
