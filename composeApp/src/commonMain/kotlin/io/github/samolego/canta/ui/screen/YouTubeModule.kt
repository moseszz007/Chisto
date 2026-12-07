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
import androidx.compose.material3.OutlinedTextField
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
import io.github.samolego.canta.generated.resources.tools_youtube
import io.github.samolego.canta.generated.resources.tools_youtube_bad_url
import io.github.samolego.canta.generated.resources.tools_youtube_desc
import io.github.samolego.canta.generated.resources.tools_youtube_done
import io.github.samolego.canta.generated.resources.tools_youtube_downloading
import io.github.samolego.canta.generated.resources.tools_youtube_failed
import io.github.samolego.canta.generated.resources.tools_youtube_happ
import io.github.samolego.canta.generated.resources.tools_youtube_install
import io.github.samolego.canta.generated.resources.tools_youtube_installed
import io.github.samolego.canta.generated.resources.tools_youtube_not_installed
import io.github.samolego.canta.generated.resources.tools_youtube_note
import io.github.samolego.canta.generated.resources.tools_youtube_send
import io.github.samolego.canta.generated.resources.tools_youtube_send_failed
import io.github.samolego.canta.generated.resources.tools_youtube_sent
import io.github.samolego.canta.generated.resources.tools_youtube_smarttube
import io.github.samolego.canta.generated.resources.tools_youtube_subscription
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

private const val SMARTTUBE_PKG = "org.smarttube.stable"
private const val HAPP_PKG = "su.happ.proxyutility"

@Composable
internal fun YouTubeModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var smartTubeInstalled by remember { mutableStateOf(false) }
    var happInstalled by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var subscription by remember { mutableStateOf("") }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        smartTubeInstalled = handler.runShell("pm list packages $SMARTTUBE_PKG")
            .orEmpty().contains("package:$SMARTTUBE_PKG")
        happInstalled = handler.runShell("pm list packages $HAPP_PKG")
            .orEmpty().contains("package:$HAPP_PKG")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = stringResource(Res.string.tools_youtube_desc),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        ToolCard(title = stringResource(Res.string.tools_youtube_smarttube)) {
            Text(
                text = stringResource(
                    if (smartTubeInstalled) Res.string.tools_youtube_installed else Res.string.tools_youtube_not_installed
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (smartTubeInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (busy) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(stringResource(Res.string.tools_youtube_downloading))
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val abi = handler.runShell("getprop ro.product.cpu.abilist").orEmpty()
                        val asset = when {
                            abi.contains("armeabi-v7a") -> "smarttube_stable_armeabi-v7a.apk"
                            abi.contains("arm64-v8a") -> "smarttube_stable_arm64-v8a.apk"
                            abi.contains("x86") -> "smarttube_stable_x86.apk"
                            else -> "smarttube_stable.apk"
                        }
                        val url = "https://github.com/yuliskov/SmartTube/releases/download/latest/$asset"
                        val apk = TvApkInstaller.download(url)
                        if (apk == null) {
                            platform.showMessage(getString(Res.string.tools_youtube_failed, "SmartTube"))
                        } else {
                            val err = TvApkInstaller(handler).install(apk)
                            platform.showMessage(
                                if (err == null) getString(Res.string.tools_youtube_done, "SmartTube")
                                else getString(Res.string.tools_youtube_failed, "SmartTube") + ": " + err
                            )
                        }
                        refreshKey++
                        busy = false
                    }
                },
                enabled = !busy,
            ) {
                Text(stringResource(Res.string.tools_youtube_install))
            }
        }

        ToolCard(title = stringResource(Res.string.tools_youtube_happ)) {
            Text(
                text = stringResource(
                    if (happInstalled) Res.string.tools_youtube_installed else Res.string.tools_youtube_not_installed
                ),
                style = MaterialTheme.typography.bodySmall,
                color = if (happInstalled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val apk = TvApkInstaller.download("https://github.com/Happ-proxy/happ-android/releases/latest/download/Happ.apk")
                        if (apk == null) {
                            platform.showMessage(getString(Res.string.tools_youtube_failed, "Happ"))
                        } else {
                            val err = TvApkInstaller(handler).install(apk)
                            platform.showMessage(
                                if (err == null) getString(Res.string.tools_youtube_done, "Happ")
                                else getString(Res.string.tools_youtube_failed, "Happ") + ": " + err
                            )
                        }
                        refreshKey++
                        busy = false
                    }
                },
                enabled = !busy,
            ) {
                Text(stringResource(Res.string.tools_youtube_install))
            }

            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = subscription,
                onValueChange = { subscription = it },
                label = { Text(stringResource(Res.string.tools_youtube_subscription)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    scope.launch {
                        val trimmed = subscription.trim()
                        if (!trimmed.matches(Regex("^https?://.+", RegexOption.IGNORE_CASE))) {
                            platform.showMessage(getString(Res.string.tools_youtube_bad_url))
                            return@launch
                        }
                        val cmd = "am start -a android.intent.action.VIEW -p $HAPP_PKG -d " +
                            shellQuote("happ://add/$trimmed")
                        val out = handler.runShell(cmd).orEmpty()
                        val ok = !out.contains("Error", ignoreCase = true) &&
                            !out.contains("Exception", ignoreCase = true) &&
                            !out.contains("unable to resolve", ignoreCase = true)
                        platform.showMessage(
                            if (ok) getString(Res.string.tools_youtube_sent)
                            else getString(Res.string.tools_youtube_send_failed)
                        )
                    }
                },
                enabled = subscription.trim().matches(Regex("^https?://.+", RegexOption.IGNORE_CASE)) && !busy,
            ) {
                Text(stringResource(Res.string.tools_youtube_send))
            }
        }

        Text(
            text = stringResource(Res.string.tools_youtube_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
