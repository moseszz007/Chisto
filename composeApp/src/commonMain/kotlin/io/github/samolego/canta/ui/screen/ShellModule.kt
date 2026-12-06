package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform

/** The Shell entry inside the Tools hub. Shares the terminal used by [ShellScreen]. */
@Composable
internal fun ShellModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    ShellTerminal(
        handler = handler,
        platform = platform,
        modifier = modifier.fillMaxSize(),
        connected = handler.supportsTools,
    )
}
