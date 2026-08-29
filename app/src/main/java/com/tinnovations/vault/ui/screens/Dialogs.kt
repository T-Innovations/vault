package com.tinnovations.vault.ui.screens

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontWeight
import com.tinnovations.vault.ui.theme.VaultColors

/** Small reusable confirm dialog themed to the Vault palette. */
@Composable
fun ConfirmDialog(
    title: String,
    body: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(title, fontWeight = FontWeight.Black, color = VaultColors.Text) },
        text = { Text(body, color = VaultColors.TextMuted) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = VaultColors.Red, fontWeight = FontWeight.Black)
            }
        },
        dismissButton = {
            TextButton(onClick = onCancel) { Text("Cancel", color = VaultColors.TextSoft) }
        },
        containerColor = VaultColors.Bg,
    )
}
