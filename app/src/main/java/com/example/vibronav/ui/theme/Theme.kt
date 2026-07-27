package com.example.vibronav.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// VibroNav is intentionally dark-only, so we always use a dark color scheme.
private val VibroNavColorScheme = darkColorScheme(
    primary = ElectricBlue,
    onPrimary = Color.White,
    secondary = VibroGold,
    onSecondary = Color.Black,
    tertiary = TealAccent,
    background = CharcoalBlack,
    onBackground = TextPrimary,
    surface = CardGrey,
    onSurface = TextPrimary,
    surfaceVariant = CardGreyLight,
    onSurfaceVariant = TextSecondary,
)

@Composable
fun VibroNavTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = CharcoalBlack.toArgb()
            window.navigationBarColor = CharcoalBlack.toArgb()
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = false      // light icons on dark bar
            controller.isAppearanceLightNavigationBars = false
        }
    }
    MaterialTheme(
        colorScheme = VibroNavColorScheme,
        typography = VibroNavTypography,
        content = content
    )
}
