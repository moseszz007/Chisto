package io.github.samolego.canta.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Chisto brand palette: deep pine green, mint and warm sand. It is used on
// every platform so the app keeps one identity instead of picking up the
// wallpaper colours on Android 12+.

// Light
private val ChistoGreen40 = Color(0xFF00695C)
private val ChistoGreen90 = Color(0xFFB2DFDB)
private val ChistoOnGreen10 = Color(0xFF00251F)
private val ChistoSlate40 = Color(0xFF4A635D)
private val ChistoSlate90 = Color(0xFFCCE8E1)
private val ChistoOnSlate10 = Color(0xFF06201B)
private val ChistoSand40 = Color(0xFF7A5900)
private val ChistoSand90 = Color(0xFFFFE08A)
private val ChistoOnSand10 = Color(0xFF261A00)
private val ChistoLightSurface = Color(0xFFF7FAF8)
private val ChistoLightOnSurface = Color(0xFF191C1B)
private val ChistoLightVariant = Color(0xFFDAE5E1)
private val ChistoLightOnVariant = Color(0xFF3F4946)
private val ChistoLightOutline = Color(0xFF6F7976)

// Dark
private val ChistoGreen80 = Color(0xFF6FDDC8)
private val ChistoOnGreen20 = Color(0xFF00382F)
private val ChistoGreenContainer30 = Color(0xFF005046)
private val ChistoOnGreenContainer90 = Color(0xFF8CF8E1)
private val ChistoSlate80 = Color(0xFFB1CCC5)
private val ChistoOnSlate20 = Color(0xFF1C3530)
private val ChistoSlateContainer30 = Color(0xFF334B46)
private val ChistoSand80 = Color(0xFFE7C349)
private val ChistoOnSand20 = Color(0xFF3F2E00)
private val ChistoSandContainer30 = Color(0xFF5B4300)
private val ChistoDarkSurface = Color(0xFF0F1513)
private val ChistoDarkOnSurface = Color(0xFFDEE4E1)
private val ChistoDarkVariant = Color(0xFF3F4946)
private val ChistoDarkOnVariant = Color(0xFFBEC9C5)
private val ChistoDarkOutline = Color(0xFF899390)

internal val StaticDarkColorScheme = darkColorScheme(
    primary = ChistoGreen80,
    onPrimary = ChistoOnGreen20,
    primaryContainer = ChistoGreenContainer30,
    onPrimaryContainer = ChistoOnGreenContainer90,
    secondary = ChistoSlate80,
    onSecondary = ChistoOnSlate20,
    secondaryContainer = ChistoSlateContainer30,
    onSecondaryContainer = ChistoSlate90,
    tertiary = ChistoSand80,
    onTertiary = ChistoOnSand20,
    tertiaryContainer = ChistoSandContainer30,
    onTertiaryContainer = ChistoSand90,
    background = ChistoDarkSurface,
    onBackground = ChistoDarkOnSurface,
    surface = ChistoDarkSurface,
    onSurface = ChistoDarkOnSurface,
    surfaceVariant = ChistoDarkVariant,
    onSurfaceVariant = ChistoDarkOnVariant,
    surfaceTint = ChistoGreen80,
    surfaceContainerLowest = Color(0xFF0A0F0D),
    surfaceContainerLow = Color(0xFF151B19),
    surfaceContainer = Color(0xFF1A211F),
    surfaceContainerHigh = Color(0xFF242C29),
    surfaceContainerHighest = Color(0xFF2F3734),
    outline = ChistoDarkOutline,
    outlineVariant = Color(0xFF3F4946),
    inverseSurface = ChistoDarkOnSurface,
    inverseOnSurface = Color(0xFF2B3130),
    inversePrimary = ChistoGreen40,
    error = Color(0xFFFFB4AB),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
)

internal val StaticLightColorScheme = lightColorScheme(
    primary = ChistoGreen40,
    onPrimary = Color.White,
    primaryContainer = ChistoGreen90,
    onPrimaryContainer = ChistoOnGreen10,
    secondary = ChistoSlate40,
    onSecondary = Color.White,
    secondaryContainer = ChistoSlate90,
    onSecondaryContainer = ChistoOnSlate10,
    tertiary = ChistoSand40,
    onTertiary = Color.White,
    tertiaryContainer = ChistoSand90,
    onTertiaryContainer = ChistoOnSand10,
    background = Color(0xFFF4F8F6),
    onBackground = ChistoLightOnSurface,
    surface = ChistoLightSurface,
    onSurface = ChistoLightOnSurface,
    surfaceVariant = ChistoLightVariant,
    onSurfaceVariant = ChistoLightOnVariant,
    surfaceTint = ChistoGreen40,
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF2F6F4),
    surfaceContainer = Color(0xFFECF2EF),
    surfaceContainerHigh = Color(0xFFE6EDEA),
    surfaceContainerHighest = Color(0xFFDFE7E3),
    outline = ChistoLightOutline,
    outlineVariant = Color(0xFFC3CFCA),
    inverseSurface = Color(0xFF2E3130),
    inverseOnSurface = Color(0xFFEFF1EF),
    inversePrimary = ChistoGreen80,
    error = Color(0xFFBA1A1A),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)
