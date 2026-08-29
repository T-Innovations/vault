package com.tinnovations.vault.game

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Persistence for [Progress]. Backed by Jetpack DataStore (Preferences).
 *
 * The serialized format is intentionally trivial — three primitives plus a
 * small comma-separated map — so a privacy-conscious user could `dumpsys`
 * the file and verify by eye that nothing else is being stored.
 */
class ProgressStore(private val context: Context) {

    private val Context.ds: DataStore<Preferences> by preferencesDataStore("vault_progress")

    private object Keys {
        val MAX_UNLOCKED = intPreferencesKey("max_unlocked")
        val TOTAL_OZ = intPreferencesKey("total_oz")
        val WINS = stringPreferencesKey("wins_per_level")
    }

    val flow: Flow<Progress> = context.ds.data.map { prefs ->
        Progress(
            maxUnlocked = (prefs[Keys.MAX_UNLOCKED] ?: 1).coerceIn(1, 10),
            totalOz = (prefs[Keys.TOTAL_OZ] ?: 0).coerceAtLeast(0),
            winsPerLevel = decodeWins(prefs[Keys.WINS] ?: ""),
        )
    }

    suspend fun save(progress: Progress) {
        context.ds.edit { prefs ->
            prefs[Keys.MAX_UNLOCKED] = progress.maxUnlocked
            prefs[Keys.TOTAL_OZ] = progress.totalOz
            prefs[Keys.WINS] = encodeWins(progress.winsPerLevel)
        }
    }

    suspend fun reset() {
        context.ds.edit { it.clear() }
    }

    // ── encoding ────────────────────────────────────────────────────────
    // Keep the wire format auditable. Example: "1:3,2:2,4:1".
    private fun encodeWins(map: Map<Int, Int>): String =
        map.entries
            .filter { it.value > 0 }
            .sortedBy { it.key }
            .joinToString(",") { "${it.key}:${it.value}" }

    private fun decodeWins(s: String): Map<Int, Int> {
        if (s.isBlank()) return emptyMap()
        val out = HashMap<Int, Int>()
        for (token in s.split(',')) {
            val parts = token.split(':')
            if (parts.size != 2) continue
            val k = parts[0].toIntOrNull() ?: continue
            val v = parts[1].toIntOrNull() ?: continue
            if (k in 1..10 && v > 0) out[k] = v
        }
        return out
    }
}
