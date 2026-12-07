package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.tv.TvApkInstaller
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_launcher
import io.github.samolego.canta.generated.resources.tools_launcher_current
import io.github.samolego.canta.generated.resources.tools_launcher_desc
import io.github.samolego.canta.generated.resources.tools_launcher_done
import io.github.samolego.canta.generated.resources.tools_launcher_failed
import io.github.samolego.canta.generated.resources.tools_launcher_install
import io.github.samolego.canta.generated.resources.tools_launcher_installed
import io.github.samolego.canta.generated.resources.tools_launcher_no_activity
import io.github.samolego.canta.generated.resources.tools_launcher_not_installed
import io.github.samolego.canta.generated.resources.tools_launcher_note
import io.github.samolego.canta.generated.resources.tools_launcher_set_done
import io.github.samolego.canta.generated.resources.tools_launcher_set_failed
import io.github.samolego.canta.generated.resources.tools_launcher_set_home
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private const val LAUNCHER_PKG = "com.gathin.tvhome"

@Composable
internal fun LauncherModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var currentHome by remember { mutableStateOf("") }
    var installed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        currentHome = handler.runShell(
            "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME"
        ).orEmpty()
            .lineSequence()
            .map { it.trim() }
            .lastOrNull { it.contains("/") }
            .orEmpty()
        installed = handler.runShell("pm list packages $LAUNCHER_PKG")
            .orEmpty()
            .contains("package:$LAUNCHER_PKG")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(title = stringResource(Res.string.tools_launcher)) {
            Text(
                text = stringResource(Res.string.tools_launcher_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "${stringResource(Res.string.tools_launcher_current)}: ${currentHome.ifBlank { "—" }}",
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = if (installed) stringResource(Res.string.tools_launcher_installed)
                else stringResource(Res.string.tools_launcher_not_installed),
                style = MaterialTheme.typography.bodySmall,
                color = if (installed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.tools_launcher_note),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(Res.string.tools_launcher_install))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = {
                        scope.launch {
                            busy = true
                            val bytes = Res.readBytes("files/cleanyourtv-launcher.apk")
                            val err = TvApkInstaller(handler).install(bytes)
                            platform.showMessage(
                                if (err == null) getString(Res.string.tools_launcher_done)
                                else getString(Res.string.tools_launcher_failed) + ": " + err
                            )
                            refreshKey++
                            busy = false
                        }
                    },
                    enabled = !busy,
                ) {
                    Text(stringResource(Res.string.tools_launcher_install))
                }

                OutlinedButton(
                    onClick = {
                        scope.launch {
                            busy = true
                            val component = handler.runShell(
                                "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME -p $LAUNCHER_PKG"
                            ).orEmpty()
                                .lineSequence()
                                .map { it.trim() }
                                .lastOrNull { it.contains("/") }
                            if (component == null) {
                                platform.showMessage(getString(Res.string.tools_launcher_no_activity))
                            } else {
                                handler.runShell("cmd package set-home-activity $component")
                                handler.runShell("input keyevent KEYCODE_HOME")
                                delay(2500)
                                val focused = handler.runShell("dumpsys activity activities").orEmpty()
                                val ok = focused.contains(LAUNCHER_PKG)
                                platform.showMessage(
                                    if (ok) getString(Res.string.tools_launcher_set_done)
                                    else getString(Res.string.tools_launcher_set_failed)
                                )
                            }
                            refreshKey++
                            busy = false
                        }
                    },
                    enabled = installed && !busy,
                ) {
                    Text(stringResource(Res.string.tools_launcher_set_home))
                }
            }
        }
    }
}
