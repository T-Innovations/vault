package com.tinnovations.vault.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val LightColors = lightColorScheme(
    primary = VaultColors.Accent,
    onPrimary = VaultColors.AccentInk,
    primaryContainer = VaultColors.AccentLt,
    onPrimaryContainer = VaultColors.AccentInk,
    secondary = VaultColors.Green,
    onSecondary = VaultColors.White,
    background = VaultColors.Bg,
    onBackground = VaultColors.Text,
    surface = VaultColors.Bg,
    onSurface = VaultColors.Text,
    surfaceVariant = VaultColors.Bg,
    onSurfaceVariant = VaultColors.TextMuted,
    error = VaultColors.Red,
    onError = VaultColors.White,
)

@Composable
fun VaultTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? android.app.Activity)?.window ?: return@SideEffect
            window.statusBarColor = VaultColors.Bg.toArgb()
            window.navigationBarColor = VaultColors.Bg.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
        }
    }
    MaterialTheme(
        colorScheme = LightColors,
        typography = VaultTypography,
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .background(VaultColors.Bg),
            color = VaultColors.Bg,
        ) {
            content()
        }
    }
}
