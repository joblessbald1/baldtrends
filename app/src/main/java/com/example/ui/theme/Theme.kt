package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class AppThemeMode(val label: String, val subtitle: String) {
    OLED_BLACK("OLED Black", "True #000000 AMOLED canvas"),
    REGULAR_DARK("Regular Dark", "Deep charcoal, softer contrast"),
    LIGHT("Light", "Crisp white and slate surfaces"),
    SYSTEM("System Default", "Follow device appearance")
}

private val OledBlackColorScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = Color(0xFF00201C),
    primaryContainer = Color(0xFF0D2E2B),
    onPrimaryContainer = Color(0xFF7CF4E2),
    secondary = SignalIndigo,
    onSecondary = Color(0xFF10133C),
    secondaryContainer = Color(0xFF1F234A),
    onSecondaryContainer = Color(0xFFC8CDFF),
    tertiary = PulseAmber,
    onTertiary = Color(0xFF2B1800),
    tertiaryContainer = Color(0xFF33230B),
    onTertiaryContainer = Color(0xFFFCD34D),
    error = SignalCoral,
    onError = Color(0xFF3C0714),
    errorContainer = Color(0xFF3B121D),
    onErrorContainer = Color(0xFFFDA4AF),
    background = OledBackground,
    onBackground = OledOnSurface,
    surface = OledSurface,
    onSurface = OledOnSurface,
    surfaceVariant = OledSurfaceContainer,
    onSurfaceVariant = OledOnSurfaceVariant,
    surfaceContainerLowest = OledBackground,
    surfaceContainerLow = OledSurfaceContainerLow,
    surfaceContainer = OledSurfaceContainer,
    surfaceContainerHigh = OledSurfaceContainerHigh,
    surfaceContainerHighest = OledSurfaceContainerHighest,
    outline = OledOutline,
    outlineVariant = OledOutlineVariant
)

private val RegularDarkColorScheme = darkColorScheme(
    primary = ElectricMint,
    onPrimary = Color(0xFF00201C),
    primaryContainer = Color(0xFF133936),
    onPrimaryContainer = Color(0xFF8EF7E7),
    secondary = SignalIndigo,
    onSecondary = Color(0xFF11153F),
    secondaryContainer = Color(0xFF262B54),
    onSecondaryContainer = Color(0xFFD2D6FF),
    tertiary = PulseAmber,
    onTertiary = Color(0xFF2B1800),
    tertiaryContainer = Color(0xFF3E2D13),
    onTertiaryContainer = Color(0xFFFDE68A),
    error = SignalCoral,
    onError = Color(0xFF3C0714),
    errorContainer = Color(0xFF471B26),
    onErrorContainer = Color(0xFFFECDD3),
    background = DarkBackground,
    onBackground = DarkOnSurface,
    surface = DarkSurface,
    onSurface = DarkOnSurface,
    surfaceVariant = DarkSurfaceContainer,
    onSurfaceVariant = DarkOnSurfaceVariant,
    surfaceContainerLowest = DarkBackground,
    surfaceContainerLow = DarkSurfaceContainerLow,
    surfaceContainer = DarkSurfaceContainer,
    surfaceContainerHigh = DarkSurfaceContainerHigh,
    surfaceContainerHighest = DarkSurfaceContainerHighest,
    outline = DarkOutline,
    outlineVariant = DarkOutlineVariant
)

private val LightColorScheme = lightColorScheme(
    primary = DeepMint,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFCCFBF1),
    onPrimaryContainer = Color(0xFF042F2E),
    secondary = DeepIndigo,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE0E7FF),
    onSecondaryContainer = Color(0xFF1E1B4B),
    tertiary = DeepAmber,
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    error = Color(0xFFBE123C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF4C0519),
    background = LightBackground,
    onBackground = LightOnSurface,
    surface = LightSurface,
    onSurface = LightOnSurface,
    surfaceVariant = LightSurfaceContainer,
    onSurfaceVariant = LightOnSurfaceVariant,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = LightSurfaceContainerLow,
    surfaceContainer = LightSurfaceContainer,
    surfaceContainerHigh = LightSurfaceContainerHigh,
    surfaceContainerHighest = LightSurfaceContainerHighest,
    outline = LightOutline,
    outlineVariant = LightOutlineVariant
)

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

data class BaldTrendsExtras(
    val isDark: Boolean,
    val isOled: Boolean,
    val verifiedColor: Color,
    val inferredColor: Color,
    val unavailableColor: Color
)

val LocalBaldTrendsExtras = staticCompositionLocalOf {
    BaldTrendsExtras(
        isDark = true,
        isOled = true,
        verifiedColor = VerifiedGreen,
        inferredColor = PulseAmber,
        unavailableColor = SignalCoral
    )
}

@Composable
fun BaldTrendsTheme(
    themeMode: AppThemeMode = AppThemeMode.OLED_BLACK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val effectiveDark = when (themeMode) {
        AppThemeMode.OLED_BLACK -> true
        AppThemeMode.REGULAR_DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> systemDark
    }
    val isOled = themeMode == AppThemeMode.OLED_BLACK
    val colorScheme = when {
        isOled -> OledBlackColorScheme
        effectiveDark -> RegularDarkColorScheme
        else -> LightColorScheme
    }
    val extras = BaldTrendsExtras(
        isDark = effectiveDark,
        isOled = isOled,
        verifiedColor = if (effectiveDark) VerifiedGreen else DeepVerifiedGreen,
        inferredColor = if (effectiveDark) PulseAmber else DeepAmber,
        unavailableColor = if (effectiveDark) SignalCoral else Color(0xFFBE123C)
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !effectiveDark
                controller.isAppearanceLightNavigationBars = !effectiveDark
            }
        }
    }

    CompositionLocalProvider(LocalBaldTrendsExtras provides extras) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
