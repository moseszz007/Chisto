package io.github.samolego.canta.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

/** Soft, rounded corners everywhere; one shape scale for every component. */
private val CantaShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun CantaTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        // Chisto always uses its own midnight-teal palette, even when the
        // system asks for a light theme or Material You colours.
        colorScheme = dynamicColorScheme(darkTheme = darkTheme),
        typography = cantaTypography(),
        shapes = CantaShapes,
        content = content
    )
}
