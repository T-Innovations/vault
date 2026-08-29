package com.tinnovations.vault.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tinnovations.vault.audio.SoundEngine
import com.tinnovations.vault.net.ChatMessage
import com.tinnovations.vault.ui.components.pressable
import com.tinnovations.vault.ui.theme.Brushes
import com.tinnovations.vault.ui.theme.VaultColors

/**
 * Sheet-based in-duel chat. Messages travel between players over Firestore —
 * the Android counterpart of iOS ChatPanel. The host of this composable supplies
 * the live [messages] list and a [onSend] sink.
 */
@Composable
fun ChatPanel(
    messages: List<ChatMessage>,
    onSend: (String) -> Unit,
    sound: SoundEngine,
) {
    var draft by remember { mutableStateOf("") }
    val listState = rememberLazyListState()

    // Soft blip + autoscroll whenever a new message arrives from the opponent.
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            if (!messages.last().mine) sound.chat()
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(Modifier.fillMaxWidth().background(VaultColors.Bg).padding(16.dp)) {
        Text("CHAT", color = VaultColors.TextSoft, fontSize = 11.sp,
            letterSpacing = 4.sp, fontWeight = FontWeight.Black)
        Spacer(Modifier.padding(top = 6.dp))
        if (messages.isEmpty()) {
            Text("Say hi, taunt, or coordinate. Messages live only on the two devices during the duel.",
                color = VaultColors.TextSoft, fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.padding(vertical = 18.dp))
        } else {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp, max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(messages.size) { i -> Bubble(messages[i]) }
            }
        }
        Spacer(Modifier.padding(top = 10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextField(
                value = draft,
                onValueChange = { draft = it.take(200) },
                modifier = Modifier.weight(1f),
                placeholder = { Text("Message…", color = VaultColors.TextSoft) },
                singleLine = true,
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = VaultColors.BgLight,
                    unfocusedContainerColor = VaultColors.BgLight,
                    focusedTextColor = VaultColors.Text,
                    unfocusedTextColor = VaultColors.Text,
                    cursorColor = VaultColors.AccentDk,
                    focusedIndicatorColor = VaultColors.AccentDk,
                    unfocusedIndicatorColor = VaultColors.BgDark,
                ),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.clip(RoundedCornerShape(12.dp)).background(Brushes.goldSoft())
                    .pressable {
                        val t = draft.trim()
                        if (t.isNotEmpty()) { onSend(t); draft = "" }
                    }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                Text("Send", color = VaultColors.AccentInk, fontWeight = FontWeight.Black, fontSize = 13.sp)
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
        Column(
            Modifier.clip(RoundedCornerShape(14.dp))
                .background(if (m.mine) VaultColors.AccentLt else VaultColors.BgLight)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            if (!m.mine) {
                Text(m.fromName, color = VaultColors.AccentDk, fontSize = 10.sp, fontWeight = FontWeight.Black)
            }
            Text(m.text, color = VaultColors.Text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}
