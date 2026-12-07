package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.example.data.ThemePreference

private val ObsidianDarkColorScheme = darkColorScheme(
    primary = CyanArc,
    onPrimary = Color(0xFF002026),
    primaryContainer = CyanContainerDark,
    onPrimaryContainer = OnCyanContainerDark,
    secondary = AmberAlert,
    onSecondary = Color(0xFF2B1800),
    secondaryContainer = AmberContainerDark,
    onSecondaryContainer = OnAmberContainerDark,
    tertiary = EmeraldOffline,
    onTertiary = Color(0xFF002117),
    tertiaryContainer = EmeraldContainerDark,
    onTertiaryContainer = Color(0xFFA7F3D0),
    background = ObsidianBg,
    onBackground = TextDarkPrimary,
    surface = ObsidianSurface,
    onSurface = TextDarkPrimary,
    surfaceVariant = ObsidianSurfaceHigh,
    onSurfaceVariant = TextDarkSecondary,
    surfaceContainerLow = ObsidianSurface,
    surfaceContainer = ObsidianSurfaceHigh,
    surfaceContainerHigh = Color(0xFF1D2C46),
    outline = ObsidianOutline,
    outlineVariant = Color(0xFF1A283E),
    error = ErrorRedDark,
    onError = Color(0xFF330000)
)

private val AmoledDarkColorScheme = ObsidianDarkColorScheme.copy(
    background = AmoledBg,
    surface = AmoledSurface,
    surfaceVariant = AmoledSurfaceHigh,
    surfaceContainerLow = AmoledBg,
    surfaceContainer = AmoledSurface,
    surfaceContainerHigh = AmoledSurfaceHigh,
    outline = AmoledOutline,
    outlineVariant = Color(0xFF141E2D)
)

private val DaylightLightColorScheme = lightColorScheme(
    primary = TealPrimaryLight,
    onPrimary = Color.White,
    primaryContainer = TealContainerLight,
    onPrimaryContainer = OnTealContainerLight,
    secondary = SaffronSecondaryLight,
    onSecondary = Color.White,
    secondaryContainer = SaffronContainerLight,
    onSecondaryContainer = OnSaffronContainerLight,
    tertiary = Color(0xFF047857),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFD1FAE5),
    onTertiaryContainer = Color(0xFF022C22),
    background = IceBgLight,
    onBackground = TextLightPrimary,
    surface = IceSurfaceLight,
    onSurface = TextLightPrimary,
    surfaceVariant = IceSurfaceVariantLight,
    onSurfaceVariant = TextLightSecondary,
    surfaceContainerLow = Color(0xFFF9FBFD),
    surfaceContainer = IceSurfaceLight,
    surfaceContainerHigh = IceSurfaceVariantLight,
    outline = IceOutlineLight,
    outlineVariant = Color(0xFFDCE5F0),
    error = ErrorRedLight,
    onError = Color.White
)

@Composable
fun NotifyProTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val useDark = when (themePreference) {
        ThemePreference.DARK, ThemePreference.AMOLED -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> systemDark
    }

    val colorScheme = when {
        themePreference == ThemePreference.AMOLED -> AmoledDarkColorScheme
        useDark -> ObsidianDarkColorScheme
        else -> DaylightLightColorScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDark
            insetsController.isAppearanceLightNavigationBars = !useDark
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}
