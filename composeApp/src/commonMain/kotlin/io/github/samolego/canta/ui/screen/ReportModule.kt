package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_report
import io.github.samolego.canta.generated.resources.tools_report_copied
import io.github.samolego.canta.generated.resources.tools_report_copy
import io.github.samolego.canta.generated.resources.tools_report_desc
import io.github.samolego.canta.generated.resources.tools_report_loading
import io.github.samolego.canta.generated.resources.tools_report_refresh
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ReportModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var report by remember { mutableStateOf<String?>(null) }
    var loading by remember { mutableStateOf(false) }
    var refreshKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(refreshKey) {
        loading = true
        report = buildReport(handler)
        loading = false
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(
            title = stringResource(Res.string.tools_report),
            action = {
                Button(onClick = { refreshKey++ }, enabled = !loading) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(Res.string.tools_report_refresh))
                }
            },
        ) {
            Text(
                text = stringResource(Res.string.tools_report_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))

            if (loading && report == null) {
                CircularProgressIndicator()
                Spacer(modifier = Modifier.height(8.dp))
                Text(stringResource(Res.string.tools_report_loading))
            } else {
                val text = report.orEmpty()
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    SelectionContainer {
                        Text(
                            text = text,
                            modifier = Modifier.padding(12.dp),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.sp,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(
                    onClick = {
                        scope.launch {
                            platform.copyToClipboard(text)
                            platform.showMessage(getString(Res.string.tools_report_copied))
                        }
                    },
                    enabled = text.isNotBlank(),
                ) {
                    Text(stringResource(Res.string.tools_report_copy))
                }
            }
        }
    }
}

private suspend fun buildReport(handler: CantaHandler): String {
    val props = runCatching { handler.deviceProperties() }.getOrDefault(emptyMap())
    val installed = parsePackages(handler.runShell("pm list packages"))
    val disabled = parsePackages(handler.runShell("pm list packages -d"))
    val system = parsePackages(handler.runShell("pm list packages -s"))
    val third = parsePackages(handler.runShell("pm list packages -3"))
    val dnsMode = handler.runShell("settings get global private_dns_mode").orEmpty().trim()
        .takeUnless { it == "null" || it.isBlank() } ?: "off/auto"
    val dnsSpec = handler.runShell("settings get global private_dns_specifier").orEmpty().trim()
        .takeUnless { it == "null" || it.isBlank() }.orEmpty()
    val launcher = handler.runShell(
        "cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME"
    ).orEmpty().lineSequence().map { it.trim() }.lastOrNull { it.contains("/") }.orEmpty()

    val sb = StringBuilder()
    sb.appendLine("# TV report")
    sb.appendLine()
    sb.appendLine("- Brand: ${props["brand"].orEmpty()}")
    sb.appendLine("- Model: ${props["model"].orEmpty()}")
    sb.appendLine("- Device: ${props["device"].orEmpty()}")
    sb.appendLine("- Manufacturer: ${props["manufacturer"].orEmpty()}")
    sb.appendLine("- SDK: ${props["sdk"].orEmpty()}")
    sb.appendLine("- Fingerprint: ${props["fingerprint"].orEmpty()}")
    sb.appendLine()
    sb.appendLine("## Packages")
    sb.appendLine("- Installed: ${installed.size}")
    sb.appendLine("- System: ${system.size}")
    sb.appendLine("- Third-party: ${third.size}")
    sb.appendLine("- Disabled: ${disabled.size}")
    sb.appendLine()
    sb.appendLine("## Network / UI")
    sb.appendLine("- Private DNS mode: $dnsMode")
    if (dnsSpec.isNotBlank()) sb.appendLine("- Private DNS specifier: $dnsSpec")
    sb.appendLine("- Home: ${launcher.ifBlank { "(unknown)" }}")
    sb.appendLine()
    sb.appendLine("## Disabled packages (${disabled.size})")
    if (disabled.isEmpty()) {
        sb.appendLine("- (none)")
    } else {
        disabled.take(100).forEach { sb.appendLine("- $it") }
        if (disabled.size > 100) sb.appendLine("- ... and ${disabled.size - 100} more")
    }
    return sb.toString().trimEnd()
}

private fun parsePackages(raw: String?): List<String> {
    return raw.orEmpty()
        .lineSequence()
        .map { it.trim().removePrefix("package:").trim() }
        .filter { it.isNotBlank() && !it.contains(' ') && !it.contains(':') }
        .distinct()
        .sorted()
        .toList()
}
