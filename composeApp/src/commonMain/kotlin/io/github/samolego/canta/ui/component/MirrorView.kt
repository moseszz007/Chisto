package io.github.samolego.canta.ui.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.samolego.canta.core.CantaHandler

/**
 * Renders the connected device's H.264 screen stream. Android decodes it with
 * MediaCodec into a SurfaceView; other targets show a short hint.
 */
@Composable
expect fun MirrorView(
    handler: CantaHandler,
    running: Boolean,
    modifier: Modifier = Modifier,
    onError: (String) -> Unit = {},
)
