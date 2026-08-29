package com.tinnovations.vault.ui.theme

import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

/**
 * Warm cream/sand neumorphic palette — same hex values as the JS build.
 * Naming mirrors `vault.jsx`'s `C` constant so the two stay diff-friendly.
 */
object VaultColors {
    val Bg = Color(0xFFE6E0D4)
    val BgDark = Color(0xFFC4BFB4)
    val BgLight = Color(0xFFFFF8E8)
    val Text = Color(0xFF5A4A36)
    val TextSoft = Color(0xFFA89878)
    val TextMuted = Color(0xFF7A6A52)
    val Accent = Color(0xFFD4AF37)        // gold
    val AccentLt = Color(0xFFFBE17B)
    val AccentDk = Color(0xFFA08038)
    val AccentInk = Color(0xFF3A2C00)
    val Red = Color(0xFFCC4444)
    val RedLt = Color(0xFFFF8A8A)
    val RedDk = Color(0xFF7A1A1A)
    val Green = Color(0xFF5A9D3A)
    val GreenLt = Color(0xFFA8D97E)
    val GreenDk = Color(0xFF2D7A30)
    val Grey = Color(0xFF9C907A)
    val GreyLt = Color(0xFFCFC8B9)
    val GreyDk = Color(0xFF6A5E48)
    val White = Color(0xFFFFFFFF)
}

/** Color tags for the numpad. Behaviour-only — never affects scoring. */
enum class TagColor(
    val light: Color,
    val mid: Color,
    val dark: Color,
    val ink: Color,
) {
    Yellow(VaultColors.AccentLt, VaultColors.Accent, VaultColors.AccentDk, VaultColors.AccentInk),
    Red(VaultColors.RedLt, VaultColors.Red, VaultColors.RedDk, VaultColors.White),
    Green(VaultColors.GreenLt, VaultColors.Green, VaultColors.GreenDk, VaultColors.White),
    Grey(VaultColors.GreyLt, VaultColors.Grey, VaultColors.GreyDk, VaultColors.White);

    fun gradient(): Brush = Brush.linearGradient(listOf(light, mid))
}

object Brushes {
    // goldGradient — three-stop diagonal gold (iOS Theme.goldGradient).
    fun gold(): Brush = Brush.linearGradient(
        listOf(VaultColors.AccentLt, VaultColors.Accent, VaultColors.AccentDk)
    )

    // goldGradientShort — two-stop diagonal gold (iOS Theme.goldGradientShort).
    fun goldSoft(): Brush = Brush.linearGradient(
        listOf(VaultColors.AccentLt, VaultColors.Accent)
    )

    fun green(): Brush = Brush.linearGradient(
        listOf(VaultColors.GreenLt, VaultColors.Green)
    )

    fun red(): Brush = Brush.linearGradient(
        listOf(VaultColors.RedLt, VaultColors.Red)
    )

    // titleGradient — vertical text→accentDk, used by the VAULT wordmark
    // (iOS Theme.titleGradient).
    fun title(): Brush = Brush.verticalGradient(
        listOf(VaultColors.Text, VaultColors.AccentDk)
    )

    // Deep vertical gold for big balance numerals (iOS uses accent→accentDk).
    fun goldDeep(): Brush = Brush.verticalGradient(
        listOf(VaultColors.Accent, VaultColors.AccentDk)
    )
}
