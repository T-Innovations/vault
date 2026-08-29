package com.tinnovations.vault

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.zIndex
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.common.api.ApiException
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.game.Progress
import com.tinnovations.vault.game.ProgressStore
import com.tinnovations.vault.net.AuthManager
import com.tinnovations.vault.net.GroupHeistManager
import com.tinnovations.vault.net.LeaderboardManager
import com.tinnovations.vault.net.MultiplayerManager
import com.tinnovations.vault.net.OnlineMode
import com.tinnovations.vault.net.Outcome
import com.tinnovations.vault.ui.components.VaultOpenedCelebration
import com.tinnovations.vault.ui.screens.AboutScreen
import com.tinnovations.vault.ui.screens.BalanceScreen
import com.tinnovations.vault.ui.screens.DuelScreen
import com.tinnovations.vault.ui.screens.GameScreen
import com.tinnovations.vault.ui.screens.GroupHeistScreen
import com.tinnovations.vault.ui.screens.HomeScreen
import com.tinnovations.vault.ui.screens.OnlineDuelScreen
import com.tinnovations.vault.ui.theme.VaultColors
import com.tinnovations.vault.ui.theme.VaultTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // Hand the first-frame icon to the AndroidX SplashScreen API.
        installSplashScreen()
        super.onCreate(savedInstanceState)
        setContent { VaultTheme { VaultApp() } }
    }
}

private sealed interface Screen {
    data object Home : Screen
    data class Game(val level: Int, val gen: Int) : Screen
    data object Duel : Screen
    data class OnlineDuel(val mode: OnlineMode) : Screen
    data object GroupHeist : Screen
    data object Balance : Screen
    data object About : Screen
}

@Composable
private fun VaultApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val store = remember(context) { ProgressStore(context.applicationContext) }
    val sound = remember { SoundEngine() }
    DisposableEffect(Unit) { onDispose { sound.release() } }

    // Online play managers (Firebase). All degrade gracefully when not configured.
    val auth = remember { AuthManager(context.applicationContext) }
    val leaderboard = remember { LeaderboardManager(auth) }
    val multiplayer = remember { MultiplayerManager(auth) }
    val group = remember { GroupHeistManager(auth) }
    LaunchedEffect(Unit) { auth.init() }

    val authState by auth.state.collectAsState()
    val progress: Progress by store.flow.collectAsState(initial = Progress.Empty)

    // Google Sign-In → Firebase Auth.
    val signInLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(result.data).getResult(ApiException::class.java)
            account.idToken?.let { token -> scope.launch { auth.completeSignIn(token) } }
        } catch (_: ApiException) { /* cancelled or failed — remain signed out */ }
    }
    val onSignIn: () -> Unit = { auth.signInIntent(context)?.let { signInLauncher.launch(it) } }

    fun awardOnline(outcome: Outcome) {
        val updated = when (outcome) {
            Outcome.You -> progress.awardOnlineWin()
            Outcome.Opponent -> progress.awardOnlineLoss()
            Outcome.Draw -> progress
        }
        scope.launch {
            store.save(updated)
            leaderboard.submit(updated.totalOz, authState.displayName ?: "Player")
        }
    }

    var screen by remember { mutableStateOf<Screen>(Screen.Home) }
    var pendingUnlock by remember { mutableStateOf<Pair<Int, Int>?>(null) } // (newLevel, ozEarned)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VaultColors.Bg)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        when (val s = screen) {
            Screen.Home -> HomeScreen(
                progress = progress,
                displayName = authState.displayName,
                onStartLevel = { lvl -> screen = Screen.Game(lvl, 0) },
                onStartDuel = { screen = Screen.Duel },
                onShowBalance = { screen = Screen.Balance },
                onShowAbout = { screen = Screen.About },
            )

            is Screen.Game -> key(s.level, s.gen) {
                GameScreen(
                    codeLength = s.level,
                    attemptKey = s.gen,
                    totalOz = progress.totalOz,
                    rewardForLevel = progress.reward(s.level),
                    sound = sound,
                    onHome = { screen = Screen.Home },
                    onWin = { lvl ->
                        val updated = progress.recordWin(lvl)
                        val gained = updated.totalOz - progress.totalOz
                        scope.launch {
                            store.save(updated)
                            leaderboard.submit(updated.totalOz, authState.displayName ?: "Player")
                        }
                        gained
                    },
                    onUnlock = { newLevel, oz ->
                        val updated = progress.unlock(newLevel)
                        scope.launch { store.save(updated) }
                        pendingUnlock = newLevel to oz
                    },
                    onPlayAgain = { lvl -> screen = Screen.Game(lvl, s.gen + 1) },
                    isMaxUnlockedThisLevel = s.level >= progress.maxUnlocked && s.level < 10,
                )
            }

            Screen.Duel -> DuelScreen(
                totalOz = progress.totalOz,
                sound = sound,
                onHome = { screen = Screen.Home },
                onOnlineMode = { mode -> screen = Screen.OnlineDuel(mode) },
                onGroupHeist = { screen = Screen.GroupHeist },
            )

            is Screen.OnlineDuel -> OnlineDuelScreen(
                manager = multiplayer,
                mode = s.mode,
                sound = sound,
                signedIn = authState.signedIn,
                onSignIn = onSignIn,
                onHome = { screen = Screen.Home },
                onResult = { outcome -> awardOnline(outcome) },
            )

            Screen.GroupHeist -> GroupHeistScreen(
                manager = group,
                sound = sound,
                signedIn = authState.signedIn,
                onSignIn = onSignIn,
                onHome = { screen = Screen.Home },
                onResult = { won -> awardOnline(if (won) Outcome.You else Outcome.Opponent) },
            )

            Screen.Balance -> BalanceScreen(
                progress = progress,
                leaderboard = leaderboard,
                displayName = authState.displayName,
                onBack = { screen = Screen.Home },
            )

            Screen.About -> AboutScreen(
                onBack = { screen = Screen.Home },
                onResetProgress = {
                    scope.launch { store.reset() }
                    screen = Screen.Home
                },
                auth = auth,
            )
        }

        // Vault-opened celebration overlay (mirrors iOS ContentView).
        pendingUnlock?.let { (newLevel, oz) ->
            Box(Modifier.fillMaxSize().zIndex(999f)) {
                VaultOpenedCelebration(
                    newLevel = newLevel,
                    ozEarned = oz,
                    sound = sound,
                    onDone = {
                        pendingUnlock = null
                        screen = Screen.Game(newLevel, 0)
                    },
                )
            }
        }
    }
}
