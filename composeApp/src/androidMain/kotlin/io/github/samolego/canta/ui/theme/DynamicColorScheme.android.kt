package io.github.samolego.canta.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable

/**
 * Chisto uses its own palette on every Android version. The brand identity
 * (green/mint) stays the same instead of following the wallpaper.
 */
@Composable
actual fun dynamicColorScheme(darkTheme: Boolean): ColorScheme =
    if (darkTheme) StaticDarkColorScheme else StaticLightColorScheme
