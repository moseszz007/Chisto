package io.github.samolego.canta.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

// Chisto "midnight teal" palette: deep navy surfaces, a bright teal accent and a
// violet secondary for feature highlights. The app is dark by default on every
// platform, like the TVCleanzer-style look it is modelled on.

private val NavyBg = Color(0xFF0B1120)
private val NavySurface = Color(0xFF0D1526)
private val NavyCard = Color(0xFF111827)
private val NavyCardHigh = Color(0xFF182540)
private val NavyBorder = Color(0xFF26334D)
private val TealAccent = Color(0xFF00CFA8)
private val TealSoft = Color(0xFF8CF8E1)
private val TealContainer = Color(0xFF0D3B36)
private val VioletAccent = Color(0xFFA78BFA)
private val VioletContainer = Color(0xFF2A1F5C)
private val AmberAccent = Color(0xFFFBBF24)
private val AmberContainer = Color(0xFF4A3307)
private val Ink = Color(0xFFE2E8F0)
private val InkMuted = Color(0xFF94A3B8)
private val OutlineMuted = Color(0xFF718096)

internal val StaticDarkColorScheme = darkColorScheme(
    primary = TealAccent,
    onPrimary = Color(0xFF04211C),
    primaryContainer = TealContainer,
    onPrimaryContainer = TealSoft,
    secondary = VioletAccent,
    onSecondary = Color(0xFF1B1047),
    secondaryContainer = VioletContainer,
    onSecondaryContainer = Color(0xFFE4DBFF),
    tertiary = AmberAccent,
    onTertiary = Color(0xFF3A2600),
    tertiaryContainer = AmberContainer,
    onTertiaryContainer = Color(0xFFFFE2A8),
    background = NavyBg,
    onBackground = Ink,
    surface = NavySurface,
    onSurface = Ink,
    surfaceVariant = Color(0xFF1A2438),
    onSurfaceVariant = InkMuted,
    surfaceTint = TealAccent,
    surfaceContainerLowest = Color(0xFF070D19),
    surfaceContainerLow = NavyCard,
    surfaceContainer = Color(0xFF141E33),
    surfaceContainerHigh = NavyCardHigh,
    surfaceContainerHighest = Color(0xFF1E2D4D),
    outline = OutlineMuted,
    outlineVariant = NavyBorder,
    inverseSurface = Ink,
    inverseOnSurface = NavyCard,
    inversePrimary = Color(0xFF00695C),
    error = Color(0xFFFF9A9A),
    onError = Color(0xFF3B0A0A),
    errorContainer = Color(0xFF4A1518),
    onErrorContainer = Color(0xFFFFDAD6),
    scrim = Color(0xFF030711),
)

// Kept for platforms that explicitly ask for the light scheme; the default
// CantaTheme is dark everywhere.
internal val StaticLightColorScheme = lightColorScheme(
    primary = Color(0xFF007F70),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFB5F5E8),
    onPrimaryContainer = Color(0xFF00251F),
    secondary = Color(0xFF5B43B5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE7DEFF),
    onSecondaryContainer = Color(0xFF190A4D),
    tertiary = Color(0xFF9A6700),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE08A),
    onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFF3F6FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFF3F6FB),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFE2E8F0),
    onSurfaceVariant = Color(0xFF475569),
    surfaceTint = Color(0xFF007F70),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFC),
    surfaceContainer = Color(0xFFEEF2F8),
    surfaceContainerHigh = Color(0xFFE7EDF6),
    surfaceContainerHighest = Color(0xFFDDE5F0),
    outline = Color(0xFF64748B),
    outlineVariant = Color(0xFFCBD5E1),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFF3F6FB),
    inversePrimary = Color(0xFF00CFA8),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
)
