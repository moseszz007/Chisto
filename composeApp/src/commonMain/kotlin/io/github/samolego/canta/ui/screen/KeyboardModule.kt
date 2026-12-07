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
import io.github.samolego.canta.generated.resources.tools_keyboard
import io.github.samolego.canta.generated.resources.tools_keyboard_current
import io.github.samolego.canta.generated.resources.tools_keyboard_desc
import io.github.samolego.canta.generated.resources.tools_keyboard_done
import io.github.samolego.canta.generated.resources.tools_keyboard_failed
import io.github.samolego.canta.generated.resources.tools_keyboard_install
import io.github.samolego.canta.generated.resources.tools_keyboard_installing
import io.github.samolego.canta.generated.resources.tools_keyboard_no_apk
import io.github.samolego.canta.generated.resources.tools_keyboard_restore
import io.github.samolego.canta.generated.resources.tools_keyboard_restore_failed
import io.github.samolego.canta.generated.resources.tools_keyboard_restored
import io.github.samolego.canta.generated.resources.tools_keyboard_set
import io.github.samolego.canta.generated.resources.tools_keyboard_set_done
import io.github.samolego.canta.generated.resources.tools_keyboard_set_failed
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private const val LEANKEY_PKG = "org.liskovsoft.androidtv.rukeyboard"
private const val LEANKEY_RELEASE_API = "https://api.github.com/repos/yuliskov/LeanKeyboard/releases/latest"
private const val KEYBOARD_BACKUP_FILE = "/data/local/tmp/chistytv/keyboard-before.txt"

@Composable
internal fun KeyboardModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var currentIm by remember { mutableStateOf("") }
    var leanKeyInstalled by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        currentIm = handler.runShell("settings get secure default_input_method").orEmpty().trim()
        leanKeyInstalled = handler.runShell("pm list packages $LEANKEY_PKG")
            .orEmpty()
            .contains("package:$LEANKEY_PKG")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(title = stringResource(Res.string.tools_keyboard)) {
            Text(
                text = stringResource(Res.string.tools_keyboard_current, currentIm.ifBlank { "—" }),
                style = MaterialTheme.typography.bodyMedium,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = stringResource(Res.string.tools_keyboard_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(12.dp))

            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(Res.string.tools_keyboard_installing))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val api = TvApkInstaller.download(LEANKEY_RELEASE_API)
                        val json = api?.decodeToString()
                        val url = json?.let {
                            Regex("\"browser_download_url\"\\s*:\\s*\"([^\"]+\\.apk)\"", RegexOption.IGNORE_CASE)
                                .find(it)
                                ?.groupValues
                                ?.get(1)
                        }
                        if (url == null) {
                            platform.showMessage(getString(Res.string.tools_keyboard_no_apk))
                        } else {
                            val apk = TvApkInstaller.download(url)
                            if (apk == null) {
                                platform.showMessage(getString(Res.string.tools_keyboard_failed))
                            } else {
                                val err = TvApkInstaller(handler).install(apk)
                                platform.showMessage(
                                    if (err == null) getString(Res.string.tools_keyboard_done)
                                    else getString(Res.string.tools_keyboard_failed) + ": " + err
                                )
                            }
                        }
                        refreshKey++
                        busy = false
                    }
                },
                enabled = !busy,
            ) {
                Text(stringResource(Res.string.tools_keyboard_install))
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    scope.launch {
                        busy = true
                        val imeId = handler.runShell("ime list -a -s")
                            .orEmpty()
                            .lineSequence()
                            .map { it.trim() }
                            .firstOrNull { it.startsWith("$LEANKEY_PKG/") }
                        if (imeId == null) {
                            platform.showMessage(getString(Res.string.tools_keyboard_set_failed))
                        } else {
                            val before = handler.runShell("settings get secure default_input_method").orEmpty().trim()
                            if (before.isNotBlank() && before != imeId) {
                                handler.runShell("mkdir -p /data/local/tmp/chistytv && echo ${shellQuote(before)} > $KEYBOARD_BACKUP_FILE")
                            }
                            handler.runShell("ime enable ${shellQuote(imeId)}")
                            handler.runShell("ime set ${shellQuote(imeId)}")
                            val now = handler.runShell("settings get secure default_input_method").orEmpty().trim()
                            platform.showMessage(
                                if (now == imeId) getString(Res.string.tools_keyboard_set_done)
                                else getString(Res.string.tools_keyboard_set_failed)
                            )
                        }
                        refreshKey++
                        busy = false
                    }
                },
                enabled = leanKeyInstalled && !busy,
            ) {
                Text(stringResource(Res.string.tools_keyboard_set))
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedButton(
                onClick = {
                    scope.launch {
                        busy = true
                        val before = handler.runShell("cat $KEYBOARD_BACKUP_FILE 2>/dev/null").orEmpty().trim()
                        if (before.isNotBlank()) {
                            handler.runShell("ime enable ${shellQuote(before)}")
                            handler.runShell("ime set ${shellQuote(before)}")
                            val now = handler.runShell("settings get secure default_input_method").orEmpty().trim()
                            platform.showMessage(
                                if (now == before) getString(Res.string.tools_keyboard_restored)
                                else getString(Res.string.tools_keyboard_restore_failed)
                            )
                        } else {
                            platform.showMessage(getString(Res.string.tools_keyboard_restore_failed))
                        }
                        refreshKey++
                        busy = false
                    }
                },
                enabled = !busy,
            ) {
                Text(stringResource(Res.string.tools_keyboard_restore))
            }
        }
    }
}
