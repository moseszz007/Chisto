package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_live_hint
import io.github.samolego.canta.generated.resources.tools_live_start
import io.github.samolego.canta.generated.resources.tools_live_stop
import io.github.samolego.canta.generated.resources.tools_mirror
import io.github.samolego.canta.generated.resources.tools_screenshot
import io.github.samolego.canta.generated.resources.tools_screenshot_failed
import io.github.samolego.canta.generated.resources.tools_screenshot_save
import io.github.samolego.canta.generated.resources.tools_screenshot_saved
import io.github.samolego.canta.generated.resources.tools_screenshot_take
import io.github.samolego.canta.ui.component.MirrorView
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.decodeToImageBitmap
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ScreenModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var mirroring by remember { mutableStateOf(true) }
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
            MirrorView(
                handler = handler,
                running = mirroring,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f),
                onError = { message -> platform.showMessage(message) },
            )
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
