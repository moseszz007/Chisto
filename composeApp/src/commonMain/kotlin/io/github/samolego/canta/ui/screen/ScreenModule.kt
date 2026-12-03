package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.VolumeDown
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_controls
import io.github.samolego.canta.generated.resources.tools_live_hint
import io.github.samolego.canta.generated.resources.tools_live_start
import io.github.samolego.canta.generated.resources.tools_live_stop
import io.github.samolego.canta.generated.resources.tools_loading
import io.github.samolego.canta.generated.resources.tools_mirror
import io.github.samolego.canta.generated.resources.tools_mirror_fallback
import io.github.samolego.canta.generated.resources.tools_mirror_retry
import io.github.samolego.canta.generated.resources.tools_screenshot
import io.github.samolego.canta.generated.resources.tools_screenshot_failed
import io.github.samolego.canta.generated.resources.tools_screenshot_save
import io.github.samolego.canta.generated.resources.tools_screenshot_saved
import io.github.samolego.canta.generated.resources.tools_screenshot_take
import io.github.samolego.canta.ui.component.MirrorView
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ScreenModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var mirroring by remember { mutableStateOf(true) }
    var fallback by remember { mutableStateOf(false) }
    var screenshotBytes by remember { mutableStateOf<ByteArray?>(null) }
    var screenshotBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    var isCapturing by remember { mutableStateOf(false) }
    val failed = stringResource(Res.string.tools_screenshot_failed)
    val saved = stringResource(Res.string.tools_screenshot_saved)

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(
            title = stringResource(Res.string.tools_mirror),
            action = {
                Button(onClick = { mirroring = !mirroring }) {
                    Text(
                        stringResource(
                            if (mirroring) Res.string.tools_live_stop else Res.string.tools_live_start
                        )
                    )
                }
            },
        ) {
            if (fallback) {
                ScreenshotLiveView(
                    handler = handler,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                )
                Text(
                    text = stringResource(Res.string.tools_mirror_fallback),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.padding(top = 8.dp),
                )
                OutlinedButton(
                    onClick = {
                        fallback = false
                        mirroring = true
                    },
                    modifier = Modifier.padding(top = 6.dp),
                ) {
                    Text(stringResource(Res.string.tools_mirror_retry))
                }
            } else {
                MirrorView(
                    handler = handler,
                    running = mirroring,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f),
                    onError = { message ->
                        fallback = true
                        mirroring = false
                        platform.showMessage(message)
                    },
                )
            }

            Text(
                text = stringResource(Res.string.tools_controls),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 12.dp),
            )
            MirrorControls(handler)
            Text(
                text = stringResource(Res.string.tools_live_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
            )
        }

        ToolCard(title = stringResource(Res.string.tools_screenshot)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    enabled = !isCapturing,
                    onClick = {
                        scope.launch {
                            isCapturing = true
                            val bytes = handler.takeScreenshot()
                            isCapturing = false
                            if (bytes == null) {
                                platform.showMessage(failed)
                            } else {
                                screenshotBytes = bytes
                                screenshotBitmap = runCatching { bytes.decodeToImageBitmap() }.getOrNull()
                                if (screenshotBitmap == null) platform.showMessage(failed)
                            }
                        }
                    },
                ) {
                    Text(stringResource(Res.string.tools_screenshot_take))
                }
                if (screenshotBytes != null) {
                    OutlinedButton(
                        onClick = {
                            val data = screenshotBytes ?: return@OutlinedButton
                            val ok = platform.saveImage(
                                data,
                                "chisto-screen-${currentTimeMillis()}.png",
                            )
                            platform.showMessage(if (ok) saved else failed)
                        },
                    ) {
                        Text(stringResource(Res.string.tools_screenshot_save))
                    }
                }
            }
            val bitmap = screenshotBitmap
            if (bitmap != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                ) {
                    Image(
                        bitmap = bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .padding(4.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MirrorControls(handler: CantaHandler) {
    val scope = rememberCoroutineScope()
    val controls = listOf(
        Triple(RemoteKeys.UP, Icons.Default.KeyboardArrowUp, "Up"),
        Triple(RemoteKeys.DOWN, Icons.Default.KeyboardArrowDown, "Down"),
        Triple(RemoteKeys.LEFT, Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Left"),
        Triple(RemoteKeys.RIGHT, Icons.AutoMirrored.Filled.KeyboardArrowRight, "Right"),
        Triple(RemoteKeys.CENTER, Icons.Default.Check, "OK"),
        Triple(RemoteKeys.BACK, Icons.AutoMirrored.Filled.ArrowBack, "Back"),
        Triple(RemoteKeys.HOME, Icons.Default.Home, "Home"),
        Triple(RemoteKeys.VOLUME_UP, Icons.Default.VolumeUp, "Volume up"),
        Triple(RemoteKeys.VOLUME_DOWN, Icons.Default.VolumeDown, "Volume down"),
        Triple(RemoteKeys.POWER, Icons.Default.PowerSettingsNew, "Power"),
    )
    FlowRow(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        controls.forEach { (key, icon, description) ->
            RemoteIconButton(icon = icon, description = description) {
                scope.launch { handler.sendKey(key) }
            }
        }
    }
}

@Composable
private fun ScreenshotLiveView(
    handler: CantaHandler,
    modifier: Modifier = Modifier,
) {
    var bitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    val loading = stringResource(Res.string.tools_loading)

    LaunchedEffect(Unit) {
        while (true) {
            val bytes = handler.takeScreenshot()
            if (bytes != null) {
                bitmap = runCatching { bytes.decodeToImageBitmap() }.getOrNull()
            }
            delay(1_200)
        }
    }

    val current = bitmap
    if (current != null) {
        Image(
            bitmap = current,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    } else {
        Box(modifier = modifier, contentAlignment = Alignment.Center) {
            Text(
                text = loading,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
