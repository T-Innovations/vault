package com.tinnovations.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.tinnovations.vault.net.AuthManager
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.ui.NeuStyle
import com.tinnovations.vault.ui.components.BackBar
import com.tinnovations.vault.ui.components.VaultWordmark
import com.tinnovations.vault.ui.components.pressable
import com.tinnovations.vault.ui.neumorphic
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

private const val APP_VERSION = "1.2.0"
private const val EFFECTIVE_DATE = "14 June 2026"
private const val CONTACT_EMAIL = "t-innovations@outlook.com"

@Composable
fun AboutScreen(onBack: () -> Unit, onResetProgress: () -> Unit, auth: AuthManager) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authState by auth.state.collectAsState()
    var open by remember { mutableStateOf<String?>(null) }
    var confirmReset by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf(false) }
    var deleteMsg by remember { mutableStateOf<String?>(null) }

    if (confirmReset) {
        ConfirmDialog(
            title = "Reset everything?",
            body = "This permanently deletes your oz balance, unlocked levels, and win history. This cannot be undone.",
            confirmLabel = "Reset",
            onConfirm = { confirmReset = false; onResetProgress() },
            onCancel = { confirmReset = false },
        )
    }

    if (confirmDelete) {
        ConfirmDialog(
            title = "Delete your online data?",
            body = "This removes your leaderboard entry and deletes your Google sign-in account from Vault's servers. Your single-player progress on this device is not affected. This cannot be undone.",
            confirmLabel = "Delete",
            onConfirm = {
                confirmDelete = false
                deleting = true
                deleteMsg = null
                scope.launch {
                    val r = auth.deleteOnlineData(context)
                    deleting = false
                    deleteMsg = if (r.isSuccess) "Your online data and account were deleted."
                    else (r.exceptionOrNull()?.message ?: "Couldn't complete deletion.")
                }
            },
            onCancel = { confirmDelete = false },
        )
    }

    Column(
        Modifier.fillMaxSize().background(VaultColors.Bg).verticalScroll(rememberScrollState()).padding(bottom = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(top = 12.dp)) {
            BackBar(title = "ABOUT", onBack = onBack)
        }
        Column(Modifier.widthIn(max = 460.dp).fillMaxWidth().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Brand
            Column(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Raised, cornerRadius = 24.dp, elevation = 5.dp).padding(vertical = 24.dp, horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                VaultWordmark(fontSize = 38.sp)
                Spacer(Modifier.height(4.dp))
                Text("THE HEIST GAME", color = VaultColors.TextMuted, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(12.dp))
                Box(Modifier.neumorphic(NeuStyle.Recessed, cornerRadius = 20.dp, elevation = 2.dp).padding(horizontal = 12.dp, vertical = 4.dp)) {
                    Text("VERSION $APP_VERSION", color = VaultColors.TextSoft, fontSize = 11.sp, letterSpacing = 1.sp, fontWeight = FontWeight.Black)
                }
            }

            Section("about", "About this game", "🔐", open, { open = it }) {
                Para("VAULT is a code-cracking puzzle game. Take the role of a master thief and race to crack increasingly difficult vault combinations across 10 single-player levels — or face a real opponent in online Duel mode.")
                Heading("How to play")
                Bullet("Each vault has a hidden combination of unique digits 0–9.")
                Bullet("Bigger vaults give more attempts (10 for 1–5 digits, up to 15 for 10).")
                Bullet("Green dots = right number, right slot.")
                Bullet("Gold dots = right number, wrong slot.")
                Bullet("Empty dots = number not in the combo.")
                Heading("Online modes")
                Para("Real-time modes matched through Firebase:")
                Bullet("Round-by-round — two players alternate turns with no guess limit. First to crack the opponent's secret wins.")
                Bullet("Sprint — two players guess at the same time, 10 guesses each. First to crack wins; if both run out, it's a draw.")
                Bullet("Group Heist — 2–4 players race to crack one shared code, taking turns in a random order. Every guess and its feedback is shown to all players.")
                Para("Stakes are +5 oz to the winner and −2 oz from each other player (your balance never drops below zero). Duels include optional text chat.")
                Heading("Ranking")
                Para("Your total oz balance is submitted to a global leaderboard so you can see how you stack up. The Ranking section on Your Balance shows the top players plus your own row. Names shown there are your Google account name.")
                Heading("Rewards")
                Para("Single-player: cracking a vault earns oz — the bigger the vault, the bigger the reward. Each replay of a level pays one less oz, dropping to zero once mastered.")
            }

            Section("privacy", "Privacy Policy", "🛡", open, { open = it }) {
                Para("EFFECTIVE: $EFFECTIVE_DATE", small = true)
                Para("VAULT respects your privacy. This policy explains how the app handles information across single-player AND online multiplayer play.")
                Heading("Single-player data")
                Para("In single-player, VAULT does not collect, transmit, or share any personal information. The following is stored locally on your device only:")
                Bullet("Highest single-player level you have unlocked")
                Bullet("Your oz balance")
                Bullet("Number of wins per level")
                Para("You can clear this at any time using Reset Progress below, or by uninstalling the app.")
                Heading("Online multiplayer data")
                Para("When you sign in for online play, the following is processed:")
                Bullet("Google account identity. Sign-in is handled by Google / Firebase Authentication. Your Google display name and an account identifier are processed under the Google Privacy Policy. We do not receive your password.")
                Bullet("Display name. Your Google account name is shown to the players you're matched with, alongside your chat messages and results.")
                Bullet("Gameplay moves. Your guesses, hit/close/miss feedback, and your secret (only once a duel ends) are synced through Cloud Firestore to your opponent's device.")
                Bullet("Chat messages. Text you send in a duel is delivered through Firestore for the duration of the match.")
                Para("VAULT uses Google Firebase (Authentication + Cloud Firestore) for online play. There are no advertising SDKs or third-party trackers.")
                Heading("Leaderboard")
                Para("Your total oz balance (peak) is stored with your Google account name on a global leaderboard so players can compare ranks. To opt out, simply don't sign in — single-player progress is unaffected.")
                Heading("In-duel chat and player safety")
                Para("Chat is for taunting, congratulating, or coordinating. Do not send harassing, hateful, sexually explicit, discriminatory, threatening, or illegal content. We do not pre-moderate chat. Tap Forfeit to leave a duel immediately, and report serious abuse to $CONTACT_EMAIL.")
                Heading("Children's privacy")
                Para("Online Duel mode and chat are intended for players aged 13 and over. Single-player gameplay is suitable for all ages and collects no personal information. The app complies with applicable children's-privacy laws including COPPA (US) and GDPR-K (EU).")
                Heading("Data sharing")
                Para("Online features rely on Google Firebase under Google's privacy terms. We do not sell or share data with other third parties.")
                Heading("Contact")
                Para("Questions? Email $CONTACT_EMAIL.")
            }

            Section("terms", "Terms of Use", "📜", open, { open = it }) {
                Para("EFFECTIVE: $EFFECTIVE_DATE", small = true)
                Para("By installing or using VAULT (the \"App\"), you agree to these Terms of Use.")
                Heading("License")
                Para("T-Innovations grants you a personal, non-commercial, non-transferable, revocable license to use the App, subject to these Terms and the rules of the platform from which you obtained the App (Google Play).")
                Heading("Virtual items (oz)")
                Para("The \"oz\" currency is a virtual item with no real-world monetary value. It cannot be redeemed for or exchanged for real money, goods, or services, and cannot be transferred between accounts or devices. The +5 / −2 oz stakes on online duels are likewise virtual.")
                Heading("Online duels — eligibility & conduct")
                Para("Online Duel mode is available only to players who are at least 13 years old and signed in with a Google account. You agree not to: send harassing, hateful, explicit, or illegal chat; impersonate others; cheat, exploit bugs, or automate guessing. Disconnecting mid-match may award your opponent the win and the −2 oz penalty.")
                Heading("Leaderboard — fair play")
                Para("You agree not to tamper with local storage, the device clock, or the app to inflate your oz balance, and not to farm wins with sock-puppet accounts. We may remove offending scores and revoke online access for repeated abuse.")
                Heading("Chat content responsibility")
                Para("You are solely responsible for messages you send in chat. T-Innovations is not liable for messages exchanged between players.")
                Heading("Third-party services")
                Para("Online Duel relies on Google Firebase (Authentication + Cloud Firestore) for sign-in, matchmaking, and real-time data. Your use is also governed by Google's terms and privacy policy. If Firebase is unavailable, online play is temporarily unavailable.")
                Heading("Disclaimer of warranties")
                Para("THE APP IS PROVIDED \"AS IS\" AND \"AS AVAILABLE\" WITHOUT WARRANTIES OF ANY KIND, EXPRESS OR IMPLIED.")
                Heading("Limitation of liability")
                Para("TO THE MAXIMUM EXTENT PERMITTED BY LAW, T-INNOVATIONS WILL NOT BE LIABLE FOR ANY INDIRECT, INCIDENTAL, SPECIAL, CONSEQUENTIAL, OR PUNITIVE DAMAGES ARISING FROM YOUR USE OF THE APP, INCLUDING INTERACTIONS WITH OTHER PLAYERS.")
                Heading("Google Play")
                Para("If you obtained VAULT from Google Play, you acknowledge that Google is not responsible for the App or its content.")
                Heading("Changes")
                Para("We may update these Terms from time to time. Continued use after changes are posted constitutes acceptance.")
                Heading("Contact")
                Para("Questions about these Terms? Email $CONTACT_EMAIL.")
            }

            Section("ack", "Acknowledgments", "🧩", open, { open = it }) {
                Para("VAULT is built with the following components, used in accordance with their respective licenses:")
                Bullet("Jetpack Compose & AndroidX — © Google LLC (Apache License 2.0)")
                Bullet("Kotlin standard library — © JetBrains s.r.o. and contributors (Apache License 2.0)")
                Bullet("Firebase Authentication & Cloud Firestore + Google Sign-In — © Google LLC")
                Bullet("Android platform fonts (Roboto / system sans) — © Google LLC (Apache License 2.0)")
                Para("Special thanks to the open-source community.", italic = true)
            }

            Section("contact", "Contact & Support", "✉️", open, { open = it }) {
                Para("We'd love to hear from you. Bugs, ideas, abuse reports, or questions:")
                Bullet("Email: $CONTACT_EMAIL")
                Bullet("Developer: T-Innovations")
                Para("We typically respond within 5 business days.")
            }

            // Reset progress
            Column(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 3.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text("Reset progress", color = VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Text("Permanently delete your oz balance, unlocked levels, and win history. This cannot be undone.",
                    color = VaultColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().height(40.dp).neumorphic(NeuStyle.Raised, cornerRadius = 12.dp, elevation = 3.dp).pressable { confirmReset = true },
                    contentAlignment = Alignment.Center,
                ) { Text("Reset all progress", color = VaultColors.Red, fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp) }
            }

            // Delete online data (Google Play account-deletion requirement)
            Column(
                Modifier.fillMaxWidth().neumorphic(NeuStyle.Raised, cornerRadius = 18.dp, elevation = 3.dp).padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text("Delete my online data", color = VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Black)
                Text(
                    if (authState.signedIn)
                        "Remove your leaderboard entry and delete your Google sign-in account from Vault's servers. Doesn't affect single-player progress on this device."
                    else
                        "Sign in from Duel mode to manage or delete your online account and leaderboard data.",
                    color = VaultColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.height(10.dp))
                Box(
                    Modifier.fillMaxWidth().height(40.dp).neumorphic(NeuStyle.Raised, cornerRadius = 12.dp, elevation = 3.dp)
                        .pressable { if (authState.signedIn && !deleting) confirmDelete = true },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        if (deleting) "Deleting…" else "Delete my online data",
                        color = if (authState.signedIn) VaultColors.Red else VaultColors.TextSoft,
                        fontSize = 13.sp, fontWeight = FontWeight.Black, letterSpacing = 0.3.sp,
                    )
                }
                deleteMsg?.let {
                    Spacer(Modifier.height(8.dp))
                    Text(it, color = VaultColors.TextMuted, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                "© 2026 T-Innovations. All rights reserved.\nThe \"oz\" currency is virtual and has no real-world monetary value.",
                color = VaultColors.TextSoft.copy(alpha = 0.8f), fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.5.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

@Composable
private fun Section(id: String, label: String, icon: String, open: String?, setOpen: (String?) -> Unit, content: @Composable () -> Unit) {
    val isOpen = open == id
    Column(
        Modifier.fillMaxWidth().neumorphic(if (isOpen) NeuStyle.Recessed else NeuStyle.Raised, cornerRadius = 18.dp, elevation = 4.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().pressable { setOpen(if (isOpen) null else id) }.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(Modifier.size(36.dp).clip(RoundedCornerShape(11.dp)).background(Brushes.goldSoft()), contentAlignment = Alignment.Center) { Text(icon, fontSize = 16.sp) }
            Spacer(Modifier.size(12.dp))
            Text(label, color = VaultColors.Text, fontSize = 14.sp, fontWeight = FontWeight.Black)
            Spacer(Modifier.weight(1f))
            Text(if (isOpen) "˅" else "›", color = VaultColors.TextSoft, fontSize = 14.sp, fontWeight = FontWeight.Bold)
        }
        if (isOpen) {
            Column(Modifier.padding(horizontal = 16.dp).padding(bottom = 14.dp)) { content() }
        }
    }
}

@Composable
private fun Heading(text: String) {
    Spacer(Modifier.height(10.dp))
    Text(text.uppercase(), color = VaultColors.TextSoft, fontSize = 11.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Black)
    Spacer(Modifier.height(4.dp))
}

@Composable
private fun Para(text: String, small: Boolean = false, italic: Boolean = false) {
    Text(
        text = text,
        color = if (small) VaultColors.TextSoft else VaultColors.TextMuted,
        fontSize = if (small) 10.sp else 12.5.sp,
        fontWeight = FontWeight.Medium,
        fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else androidx.compose.ui.text.font.FontStyle.Normal,
        modifier = Modifier.padding(vertical = 2.dp),
    )
}

@Composable
private fun Bullet(text: String) {
    Row(Modifier.padding(vertical = 2.dp)) {
        Text("• ", color = VaultColors.AccentDk, fontWeight = FontWeight.Black)
        Text(text, color = VaultColors.TextMuted, fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
    }
}
