package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.tools_cpu
import io.github.samolego.canta.generated.resources.tools_kill
import io.github.samolego.canta.generated.resources.tools_kill_confirm
import io.github.samolego.canta.generated.resources.tools_loading
import io.github.samolego.canta.generated.resources.tools_no_entries
import io.github.samolego.canta.generated.resources.tools_pid
import io.github.samolego.canta.generated.resources.tools_processes
import io.github.samolego.canta.generated.resources.tools_refresh
import io.github.samolego.canta.ui.component.CantaDialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private data class ProcessEntry(
    val pid: String,
    val name: String,
    val cpu: Float,
)

@Composable
internal fun ProcessesModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
) {
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf<List<ProcessEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var killTarget by remember { mutableStateOf<ProcessEntry?>(null) }
    val loading = stringResource(Res.string.tools_loading)
    val empty = stringResource(Res.string.tools_no_entries)

    LaunchedEffect(refreshKey) {
        isLoading = true
        val raw = handler.runShell("dumpsys cpuinfo").orEmpty()
        val regex = Regex("(?m)^\\s*([\\d.]+)%\\s+(\\d+)/([^:\\s]+)")
        entries = regex.findAll(raw)
            .map {
                ProcessEntry(
                    pid = it.groupValues[2],
                    name = it.groupValues[3],
                    cpu = it.groupValues[1].toFloatOrNull() ?: 0f,
                )
            }
            .distinctBy { it.pid }
            .sortedByDescending { it.cpu }
            .take(40)
            .toList()
        isLoading = false
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ToolCard(
            title = stringResource(Res.string.tools_processes),
            action = {
                Button(onClick = { refreshKey += 1 }) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(Res.string.tools_refresh))
                }
            },
        ) {
            Text(
                text = if (isLoading) loading else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        when {
            isLoading -> Unit
            entries.isEmpty() -> Text(
                text = empty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(entries, key = { it.pid }) { process ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = process.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = "${stringResource(Res.string.tools_pid)} ${process.pid} · " +
                                        "${stringResource(Res.string.tools_cpu)} ${process.cpu}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            TextButton(onClick = { killTarget = process }) {
                                Text(stringResource(Res.string.tools_kill))
                            }
                        }
                    }
                }
            }
        }
    }

    val target = killTarget
    if (target != null) {
        CantaDialog(
            onDismissRequest = { killTarget = null },
            title = stringResource(Res.string.tools_kill_confirm, target.name),
            buttons = {
                TextButton(onClick = { killTarget = null }) {
                    Text(stringResource(Res.string.close))
                }
                Button(
                    onClick = {
                        scope.launch {
                            handler.runShell("am force-stop ${shellQuote(target.name)}")
                            killTarget = null
                            refreshKey += 1
                        }
                    }
                ) {
                    Text(stringResource(Res.string.tools_kill))
                }
            },
        ) {}
    }
}
