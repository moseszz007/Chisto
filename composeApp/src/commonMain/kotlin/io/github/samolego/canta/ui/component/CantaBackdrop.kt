package io.github.samolego.canta.ui.component

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import io.github.samolego.canta.ui.theme.CantaColors
import kotlin.math.PI
import kotlin.math.sin

/**
 * Deep-navy animated backdrop shared by every screen: two slow drifting glow
 * blobs (teal and violet), a cyan wash and a faint field of twinkling stars.
 * Screens keep their Scaffold containers transparent so this stays visible
 * through their dark glass cards.
 */
@Composable
fun CantaBackdrop(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val transition = rememberInfiniteTransition(label = "backdrop")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 14000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "backdropDrift",
    )
    val twinkle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 5200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "backdropTwinkle",
    )

    Box(modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            drawRect(brush = Brush.verticalGradient(listOf(CantaColors.Bg, CantaColors.BgDeep)))

            // Teal glow in the top-right corner.
            val tealCenter = Offset(w * (0.92f - 0.12f * drift), h * (0.02f + 0.06f * drift))
            val tealRadius = w * 0.82f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CantaColors.Teal.copy(alpha = 0.22f), Color.Transparent),
                    center = tealCenter,
                    radius = tealRadius,
                ),
                radius = tealRadius,
                center = tealCenter,
            )

            // Violet glow wandering along the bottom-left.
            val violetCenter = Offset(w * (0.02f + 0.16f * (1f - drift)), h * (0.86f - 0.10f * drift))
            val violetRadius = w * 0.92f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CantaColors.Violet.copy(alpha = 0.18f), Color.Transparent),
                    center = violetCenter,
                    radius = violetRadius,
                ),
                radius = violetRadius,
                center = violetCenter,
            )

            // Faint cyan wash near the middle-left.
            val cyanCenter = Offset(w * (0.10f + 0.05f * drift), h * (0.38f - 0.05f * drift))
            val cyanRadius = w * 0.45f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(CantaColors.Cyan.copy(alpha = 0.06f), Color.Transparent),
                    center = cyanCenter,
                    radius = cyanRadius,
                ),
                radius = cyanRadius,
                center = cyanCenter,
            )

            // Faint, slow twinkling stars.
            val stars = 26
            for (i in 0 until stars) {
                val fx = ((i * 73 + 17) % 100) / 100f
                val fy = ((i * 37 + 11) % 100) / 100f
                val wave = 0.5f + 0.5f * sin((twinkle + i * 0.17f) * PI.toFloat() * 2f)
                val alpha = (0.04f + 0.16f * wave).coerceIn(0f, 0.22f)
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = (0.7f + (i % 3) * 0.4f) * density,
                    center = Offset(w * fx, h * fy),
                )
            }
        }
        content()
    }
}
