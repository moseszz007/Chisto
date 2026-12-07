package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.DeviceStats
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_android
import io.github.samolego.canta.generated.resources.tools_apply
import io.github.samolego.canta.generated.resources.tools_battery
import io.github.samolego.canta.generated.resources.tools_device_info
import io.github.samolego.canta.generated.resources.tools_dns
import io.github.samolego.canta.generated.resources.tools_dns_adguard
import io.github.samolego.canta.generated.resources.tools_dns_adguard_checking
import io.github.samolego.canta.generated.resources.tools_dns_adguard_failed
import io.github.samolego.canta.generated.resources.tools_dns_adguard_on
import io.github.samolego.canta.generated.resources.tools_dns_apply
import io.github.samolego.canta.generated.resources.tools_dns_auto
import io.github.samolego.canta.generated.resources.tools_dns_custom
import io.github.samolego.canta.generated.resources.tools_dns_host
import io.github.samolego.canta.generated.resources.tools_dns_off
import io.github.samolego.canta.generated.resources.tools_dns_restore
import io.github.samolego.canta.generated.resources.tools_ip
import io.github.samolego.canta.generated.resources.tools_launcher
import io.github.samolego.canta.generated.resources.tools_launcher_current
import io.github.samolego.canta.generated.resources.tools_launcher_set
import io.github.samolego.canta.generated.resources.tools_memory
import io.github.samolego.canta.generated.resources.tools_minutes
import io.github.samolego.canta.generated.resources.tools_model
import io.github.samolego.canta.generated.resources.tools_off
import io.github.samolego.canta.generated.resources.tools_on
import io.github.samolego.canta.generated.resources.tools_refresh
import io.github.samolego.canta.generated.resources.tools_screensaver
import io.github.samolego.canta.generated.resources.tools_screensaver_disable
import io.github.samolego.canta.generated.resources.tools_screensaver_enable
import io.github.samolego.canta.generated.resources.tools_sleep_timeout
import io.github.samolego.canta.generated.resources.tools_storage
import io.github.samolego.canta.generated.resources.tools_system
import io.github.samolego.canta.generated.resources.tools_unknown
import io.github.samolego.canta.generated.resources.tools_uptime
import io.github.samolego.canta.generated.resources.tools_volume
import io.github.samolego.canta.generated.resources.tools_stream_alarm
import io.github.samolego.canta.generated.resources.tools_stream_music
import io.github.samolego.canta.generated.resources.tools_stream_ring
import io.github.samolego.canta.generated.resources.tools_intents
import io.github.samolego.canta.generated.resources.tools_intent_action
import io.github.samolego.canta.generated.resources.tools_intent_component
import io.github.samolego.canta.generated.resources.tools_intent_data
import io.github.samolego.canta.generated.resources.tools_intent_failed
import io.github.samolego.canta.generated.resources.tools_intent_sent
import io.github.samolego.canta.generated.resources.tools_send_broadcast
import io.github.samolego.canta.generated.resources.tools_start_activity
import io.github.samolego.canta.generated.resources.tools_start_service
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SystemModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var refreshKey by remember { mutableIntStateOf(0) }
    var stats by remember { mutableStateOf<DeviceStats?>(null) }
    var dnsMode by remember { mutableStateOf("") }
    var dnsHost by remember { mutableStateOf("") }
    var dnsInput by remember { mutableStateOf("") }
    var launcher by remember { mutableStateOf("") }
    var launchers by remember { mutableStateOf<List<String>>(emptyList()) }
    var screensaver by remember { mutableStateOf<Boolean?>(null) }
    var timeoutMs by remember { mutableStateOf<Int?>(null) }
    var volumes by remember { mutableStateOf<Map<Int, Pair<Int, Int>>>(emptyMap()) }
    var intentAction by remember { mutableStateOf("") }
    var intentData by remember { mutableStateOf("") }
    var intentComponent by remember { mutableStateOf("") }
    val minutesLabel = stringResource(Res.string.tools_minutes)
    val onLabel = stringResource(Res.string.tools_on)
    val offLabel = stringResource(Res.string.tools_off)
    val unknown = stringResource(Res.string.tools_unknown)
    val intentSent = stringResource(Res.string.tools_intent_sent)
    val intentFailed = stringResource(Res.string.tools_intent_failed)

    fun refresh() {
        refreshKey += 1
    }

    LaunchedEffect(refreshKey) {
        stats = handler.deviceStats()
        dnsMode = handler.runShell("settings get global private_dns_mode").orEmpty()
            .trim().takeUnless { it == "null" }.orEmpty()
        dnsHost = handler.runShell("settings get global private_dns_specifier").orEmpty()
            .trim().takeUnless { it == "null" }.orEmpty()
        if (dnsInput.isBlank()) dnsInput = dnsHost
        launcher = handler.runShell(
            "cmd package resolve-activity --brief -a android.intent.action.MAIN " +
                "-c android.intent.category.HOME"
        ).orEmpty()
            .lineSequence().map { it.trim() }.lastOrNull { it.contains("/") }
            .orEmpty()
        launchers = handler.runShell(
            "cmd package query-activities --brief -a android.intent.action.MAIN " +
                "-c android.intent.category.HOME"
        ).orEmpty()
            .lineSequence().map { it.trim() }
            .filter { it.contains("/") && !it.startsWith("priority=") }
            .distinct().toList()
        screensaver = handler.runShell("settings get secure screensaver_enabled")
            .orEmpty().trim() == "1"
        timeoutMs = handler.runShell("settings get system screen_off_timeout")
            .orEmpty().trim().toIntOrNull()
        volumes = listOf(3, 2, 4).mapNotNull { stream ->
            val raw = handler.runShell("media volume --stream $stream --get").orEmpty()
            val match = Regex("volume is (\\d+) in range \\[(\\d+)\\.\\.(\\d+)]").find(raw)
                ?: return@mapNotNull null
            stream to (match.groupValues[1].toInt() to match.groupValues[3].toInt())
        }.toMap()
    }

    fun setDns(mode: String, host: String = "") {
        scope.launch {
            handler.runShell("settings put global private_dns_mode $mode")
            if (mode == "hostname" && host.isNotBlank()) {
                handler.runShell("settings put global private_dns_specifier ${shellQuote(host.trim())}")
            }
            platform.showMessage("DNS: $mode${if (host.isNotBlank()) " · $host" else ""}")
            refresh()
        }
    }

    fun setScreensaver(enabled: Boolean) {
        scope.launch {
            handler.runShell("settings put secure screensaver_enabled ${if (enabled) 1 else 0}")
            refresh()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(
            title = stringResource(Res.string.tools_system),
            action = {
                Button(onClick = { refresh() }) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(Res.string.tools_refresh))
                }
            },
        ) {
            val value = stats
            if (value != null) {
                ToolInfoRow(stringResource(Res.string.tools_model), value.model)
                ToolInfoRow(
                    stringResource(Res.string.tools_android),
                    listOf(value.androidVersion, value.sdk.takeIf { it.isNotBlank() }?.let { "SDK $it" })
                        .filterNotNull().filter { it.isNotBlank() }.joinToString(" · "),
                )
                if (value.ipAddress.isNotBlank()) ToolInfoRow(stringResource(Res.string.tools_ip), value.ipAddress)
                if (value.battery.isNotBlank()) ToolInfoRow(stringResource(Res.string.tools_battery), value.battery)
                if (value.storage.isNotBlank()) ToolInfoRow(stringResource(Res.string.tools_storage), value.storage)
                if (value.memory.isNotBlank()) ToolInfoRow(stringResource(Res.string.tools_memory), value.memory)
                if (value.uptime.isNotBlank()) ToolInfoRow(stringResource(Res.string.tools_uptime), value.uptime)
            }
        }

        ToolCard(title = stringResource(Res.string.tools_volume)) {
            val streams = listOf(
                3 to stringResource(Res.string.tools_stream_music),
                2 to stringResource(Res.string.tools_stream_ring),
                4 to stringResource(Res.string.tools_stream_alarm),
            )
            streams.forEach { (stream, label) ->
                val value = volumes[stream] ?: return@forEach
                Row(
                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val next = (value.first - 1).coerceAtLeast(0)
                            scope.launch {
                                handler.runShell("media volume --stream $stream --set $next")
                                refresh()
                            }
                        },
                    ) {
                        Text("−")
                    }
                    Text(
                        text = "${value.first}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(horizontal = 10.dp),
                    )
                    OutlinedButton(
                        onClick = {
                            val next = (value.first + 1).coerceAtMost(value.second)
                            scope.launch {
                                handler.runShell("media volume --stream $stream --set $next")
                                refresh()
                            }
                        },
                    ) {
                        Text("+")
                    }
                }
            }
        }

        ToolCard(title = stringResource(Res.string.tools_dns)) {
            Text(
                text = "${stringResource(Res.string.tools_dns)}: " +
                    (dnsMode.ifBlank { unknown }) +
                    if (dnsHost.isNotBlank()) " · $dnsHost" else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(onClick = { setDns("off") }) {
                    Text(stringResource(Res.string.tools_dns_off))
                }
                OutlinedButton(onClick = { setDns("opportunistic") }) {
                    Text(stringResource(Res.string.tools_dns_auto))
                }
                OutlinedButton(onClick = { setDns("hostname", dnsInput.ifBlank { dnsHost }) }) {
                    Text(stringResource(Res.string.tools_dns_custom))
                }
                OutlinedButton(onClick = {
                    scope.launch {
                        val beforeMode = handler.runShell("settings get global private_dns_mode").orEmpty().trim()
                        val beforeSpec = handler.runShell("settings get global private_dns_specifier").orEmpty().trim()
                        handler.runShell("settings put global private_dns_specifier dns.adguard-dns.com")
                        handler.runShell("settings put global private_dns_mode hostname")
                        platform.showMessage(getString(Res.string.tools_dns_adguard_checking))
                        delay(2500)
                        val ping = handler.runShell("ping -c 1 -W 2 connectivitycheck.gstatic.com 2>&1").orEmpty()
                        val ok = ping.contains("PING", ignoreCase = true) || ping.contains("bytes from", ignoreCase = true)
                        if (ok) {
                            platform.showMessage(getString(Res.string.tools_dns_adguard_on))
                        } else {
                            if (beforeMode.isBlank() || beforeMode == "null") {
                                handler.runShell("settings delete global private_dns_mode")
                            } else {
                                handler.runShell("settings put global private_dns_mode $beforeMode")
                            }
                            if (beforeSpec.isBlank() || beforeSpec == "null") {
                                handler.runShell("settings delete global private_dns_specifier")
                            } else {
                                handler.runShell("settings put global private_dns_specifier ${shellQuote(beforeSpec)}")
                            }
                            platform.showMessage(getString(Res.string.tools_dns_adguard_failed))
                        }
                        refresh()
                    }
                }) {
                    Text(stringResource(Res.string.tools_dns_adguard))
                }
            }
            Row(
                modifier = Modifier.padding(top = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = dnsInput,
                    onValueChange = { dnsInput = it },
                    placeholder = { Text(stringResource(Res.string.tools_dns_host)) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Button(onClick = { setDns("hostname", dnsInput) }) {
                    Text(stringResource(Res.string.tools_dns_apply))
                }
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        handler.runShell("settings delete global private_dns_mode")
                        handler.runShell("settings delete global private_dns_specifier")
                        refresh()
                    }
                },
                modifier = Modifier.padding(top = 8.dp),
            ) {
                Text(stringResource(Res.string.tools_dns_restore))
            }
        }

        ToolCard(title = stringResource(Res.string.tools_launcher)) {
            Text(
                text = "${stringResource(Res.string.tools_launcher_current)}: " +
                    launcher.ifBlank { unknown },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            launchers.take(10).forEach { component ->
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = component,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    TextButton(
                        onClick = {
                            scope.launch {
                                handler.runShell(
                                    "cmd package set-home-activity --user 0 ${shellQuote(component)}"
                                )
                                refresh()
                            }
                        },
                    ) {
                        Text(stringResource(Res.string.tools_launcher_set))
                    }
                }
            }
        }

        ToolCard(title = stringResource(Res.string.tools_intents)) {
            OutlinedTextField(
                value = intentAction,
                onValueChange = { intentAction = it },
                placeholder = { Text(stringResource(Res.string.tools_intent_action)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = intentData,
                onValueChange = { intentData = it },
                placeholder = { Text(stringResource(Res.string.tools_intent_data)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            OutlinedTextField(
                value = intentComponent,
                onValueChange = { intentComponent = it },
                placeholder = { Text(stringResource(Res.string.tools_intent_component)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(
                    "am start" to Res.string.tools_start_activity,
                    "am broadcast" to Res.string.tools_send_broadcast,
                    "am startservice" to Res.string.tools_start_service,
                ).forEach { (prefix, label) ->
                    OutlinedButton(
                        enabled = intentAction.isNotBlank(),
                        onClick = {
                            scope.launch {
                                val command = buildString {
                                    append(prefix)
                                    append(" -a ").append(shellQuote(intentAction.trim()))
                                    if (intentData.isNotBlank()) {
                                        append(" -d ").append(shellQuote(intentData.trim()))
                                    }
                                    if (intentComponent.isNotBlank()) {
                                        append(" -n ").append(shellQuote(intentComponent.trim()))
                                    }
                                }
                                val result = handler.runShell(command).orEmpty()
                                val ok = result.isBlank() ||
                                    (!result.contains("Error") && !result.contains("Exception"))
                                platform.showMessage(if (ok) intentSent else intentFailed)
                            }
                        },
                    ) {
                        Text(stringResource(label))
                    }
                }
            }
        }

        ToolCard(title = stringResource(Res.string.tools_screensaver)) {
            Text(
                text = "${stringResource(Res.string.tools_screensaver)}: " +
                    when (screensaver) {
                        true -> onLabel
                        false -> offLabel
                        null -> unknown
                    },
                style = MaterialTheme.typography.bodyMedium,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                OutlinedButton(onClick = { setScreensaver(true) }) {
                    Text(stringResource(Res.string.tools_screensaver_enable))
                }
                OutlinedButton(onClick = { setScreensaver(false) }) {
                    Text(stringResource(Res.string.tools_screensaver_disable))
                }
            }
            Text(
                text = "${stringResource(Res.string.tools_sleep_timeout)}: " +
                    (timeoutMs?.let { "${it / 60_000} $minutesLabel" } ?: unknown),
                style = MaterialTheme.typography.bodyMedium,
                modifier = Modifier.padding(top = 8.dp),
            )
            Row(
                modifier = Modifier.padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                listOf(5, 10, 30).forEach { minutes ->
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                handler.runShell(
                                    "settings put system screen_off_timeout ${minutes * 60_000}"
                                )
                                refresh()
                            }
                        },
                    ) {
                        Text("$minutes $minutesLabel")
                    }
                }
            }
        }
    }
}
