package com.soft.koyar.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

enum class AppTheme(val id: String, val displayName: String) {
    DARK_SMOKED("dark_smoked", "Dark Smoked Frosted Glass"),
    DARK_CINNAMON("dark_cinnamon", "Dark Cinnamon Accent"),
    TRON("tron", "Tron Cyan Accent");

    companion object {
        fun fromId(id: String): AppTheme {
            return when (id) {
                "dark_pitch_black", "dark_smoked", "light", "light_cinnamon" -> DARK_SMOKED
                else -> entries.find { it.id == id } ?: DARK_SMOKED
            }
        }
    }
}

data class KoyarColors(
    val background: Color,
    val surface: Color,
    val cardBackground: Color,
    val cardBorder: Color,
    val primary: Color,
    val onPrimary: Color,
    val secondary: Color,
    val onSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val buttonBackground: Color,
    val buttonBorder: Color,
    val buttonText: Color,
    val isLight: Boolean
)

val DarkSmokedFrostedColors = KoyarColors(
    background = Color(0xFF0D0D10),
    surface = Color(0xFF161622),
    cardBackground = Color(0xEE121216),
    cardBorder = Color(0x66FFFFFF),
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF0D0D10),
    secondary = Color(0xCCFFFFFF),
    onSecondary = Color(0xFF0D0D10),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = Color(0xCCFFFFFF),
    buttonBackground = Color(0xEE161622),
    buttonBorder = Color(0x66FFFFFF),
    buttonText = Color(0xFFFFFFFF),
    isLight = false
)

val DarkCinnamonColors = KoyarColors(
    background = Color(0xFF0D0D10),
    surface = Color(0xFF161622),
    cardBackground = Color(0xEE121216),
    cardBorder = CinnamonLime,
    primary = CinnamonLime,
    onPrimary = Color(0xFF0D0D10),
    secondary = CinnamonLime,
    onSecondary = Color(0xFF0D0D10),
    textPrimary = Color(0xFFFFFFFF),
    textSecondary = CinnamonLime.copy(alpha = 0.8f),
    buttonBackground = Color(0xEE161622),
    buttonBorder = CinnamonLime,
    buttonText = CinnamonLime,
    isLight = false
)

val TronColors = KoyarColors(
    background = Color(0xFF0D0D10),
    surface = Color(0xFF161622),
    cardBackground = Color(0xEE121216),
    cardBorder = TronCyan,
    primary = TronCyan,
    onPrimary = Color(0xFF0D0D10),
    secondary = TronOrange,
    onSecondary = Color(0xFF0D0D10),
    textPrimary = TronCyan,
    textSecondary = TronOrange,
    buttonBackground = Color(0xEE161622),
    buttonBorder = TronCyan,
    buttonText = TronCyan,
    isLight = false
)

val LocalKoyarColors = staticCompositionLocalOf { DarkSmokedFrostedColors }

@Composable
fun KoyarTheme(
    appTheme: AppTheme = AppTheme.DARK_SMOKED,
    content: @Composable () -> Unit
) {
    val colors = when (appTheme) {
        AppTheme.DARK_SMOKED -> DarkSmokedFrostedColors
        AppTheme.DARK_CINNAMON -> DarkCinnamonColors
        AppTheme.TRON -> TronColors
    }

    val materialColorScheme = darkColorScheme(
        primary = colors.primary,
        onPrimary = colors.onPrimary,
        secondary = colors.secondary,
        onSecondary = colors.onSecondary,
        background = colors.background,
        onBackground = colors.textPrimary,
        surface = colors.surface,
        onSurface = colors.textPrimary,
        outline = colors.cardBorder
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context as? Activity
            activity?.window?.let { window ->
                window.statusBarColor = colors.background.toArgb()
                window.navigationBarColor = colors.background.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = false
            }
        }
    }

    CompositionLocalProvider(
        LocalKoyarColors provides colors
    ) {
        MaterialTheme(
            colorScheme = materialColorScheme,
            typography = Typography,
            content = content
        )
    }
}
