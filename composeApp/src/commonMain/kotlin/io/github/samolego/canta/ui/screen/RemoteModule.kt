package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_back
import io.github.samolego.canta.generated.resources.tools_down
import io.github.samolego.canta.generated.resources.tools_home
import io.github.samolego.canta.generated.resources.tools_left
import io.github.samolego.canta.generated.resources.tools_menu
import io.github.samolego.canta.generated.resources.tools_mute
import io.github.samolego.canta.generated.resources.tools_next
import io.github.samolego.canta.generated.resources.tools_ok
import io.github.samolego.canta.generated.resources.tools_play_pause
import io.github.samolego.canta.generated.resources.tools_power
import io.github.samolego.canta.generated.resources.tools_previous
import io.github.samolego.canta.generated.resources.tools_remote
import io.github.samolego.canta.generated.resources.tools_right
import io.github.samolego.canta.generated.resources.tools_send
import io.github.samolego.canta.generated.resources.tools_send_failed
import io.github.samolego.canta.generated.resources.tools_sent
import io.github.samolego.canta.generated.resources.tools_text
import io.github.samolego.canta.generated.resources.tools_text_hint
import io.github.samolego.canta.generated.resources.tools_up
import io.github.samolego.canta.generated.resources.tools_volume_down
import io.github.samolego.canta.generated.resources.tools_volume_up
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

internal object RemoteKeys {
    const val HOME = 3
    const val BACK = 4
    const val UP = 19
    const val DOWN = 20
    const val LEFT = 21
    const val RIGHT = 22
    const val CENTER = 23
    const val VOLUME_UP = 24
    const val VOLUME_DOWN = 25
    const val POWER = 26
    const val MENU = 82
    const val PLAY_PAUSE = 85
    const val NEXT = 87
    const val PREVIOUS = 88
    const val MUTE = 164
}

@Composable
internal fun RemoteModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }
    val textSent = stringResource(Res.string.tools_sent)
    val textFailed = stringResource(Res.string.tools_send_failed)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(title = stringResource(Res.string.tools_remote)) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                RemoteIconButton(Icons.Default.KeyboardArrowUp, stringResource(Res.string.tools_up)) {
                    scope.launch { handler.sendKey(RemoteKeys.UP) }
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    RemoteIconButton(Icons.AutoMirrored.Filled.KeyboardArrowLeft, stringResource(Res.string.tools_left)) {
                        scope.launch { handler.sendKey(RemoteKeys.LEFT) }
                    }
                    Button(
                        onClick = { scope.launch { handler.sendKey(RemoteKeys.CENTER) } },
                        modifier = Modifier.size(64.dp),
                        shape = CircleShape,
                        contentPadding = PaddingValues(0.dp),
                    ) {
                        Text(stringResource(Res.string.tools_ok), style = MaterialTheme.typography.titleSmall)
                    }
                    RemoteIconButton(Icons.AutoMirrored.Filled.KeyboardArrowRight, stringResource(Res.string.tools_right)) {
                        scope.launch { handler.sendKey(RemoteKeys.RIGHT) }
                    }
                }
                RemoteIconButton(Icons.Default.KeyboardArrowDown, stringResource(Res.string.tools_down)) {
                    scope.launch { handler.sendKey(RemoteKeys.DOWN) }
                }

                HorizontalDivider(
                    modifier = Modifier.padding(vertical = 4.dp),
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteIconButton(Icons.AutoMirrored.Filled.ArrowBack, stringResource(Res.string.tools_back)) {
                        scope.launch { handler.sendKey(RemoteKeys.BACK) }
                    }
                    RemoteIconButton(Icons.Default.Home, stringResource(Res.string.tools_home)) {
                        scope.launch { handler.sendKey(RemoteKeys.HOME) }
                    }
                    RemoteIconButton(Icons.Default.Menu, stringResource(Res.string.tools_menu)) {
                        scope.launch { handler.sendKey(RemoteKeys.MENU) }
                    }
                    RemoteIconButton(Icons.Default.PowerSettingsNew, stringResource(Res.string.tools_power)) {
                        scope.launch { handler.sendKey(RemoteKeys.POWER) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteIconButton(Icons.Default.VolumeDown, stringResource(Res.string.tools_volume_down)) {
                        scope.launch { handler.sendKey(RemoteKeys.VOLUME_DOWN) }
                    }
                    RemoteIconButton(Icons.Default.VolumeUp, stringResource(Res.string.tools_volume_up)) {
                        scope.launch { handler.sendKey(RemoteKeys.VOLUME_UP) }
                    }
                    RemoteIconButton(Icons.Default.VolumeOff, stringResource(Res.string.tools_mute)) {
                        scope.launch { handler.sendKey(RemoteKeys.MUTE) }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    RemoteIconButton(Icons.Default.SkipPrevious, stringResource(Res.string.tools_previous)) {
                        scope.launch { handler.sendKey(RemoteKeys.PREVIOUS) }
                    }
                    RemoteIconButton(Icons.Default.PlayArrow, stringResource(Res.string.tools_play_pause)) {
                        scope.launch { handler.sendKey(RemoteKeys.PLAY_PAUSE) }
                    }
                    RemoteIconButton(Icons.Default.SkipNext, stringResource(Res.string.tools_next)) {
                        scope.launch { handler.sendKey(RemoteKeys.NEXT) }
                    }
                }
            }
        }

        ToolCard(title = stringResource(Res.string.tools_text)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    placeholder = { Text(stringResource(Res.string.tools_text_hint)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalButton(
                    enabled = text.isNotBlank(),
                    onClick = {
                        val value = text
                        scope.launch {
                            val ok = handler.sendText(value)
                            platform.showMessage(if (ok) textSent else textFailed)
                        }
                    },
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.tools_send))
                }
            }
        }
    }
}

@Composable
internal fun RemoteIconButton(
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = Modifier.size(52.dp),
        shape = CircleShape,
        contentPadding = PaddingValues(0.dp),
    ) {
        Icon(icon, contentDescription = description, modifier = Modifier.size(24.dp))
    }
}
