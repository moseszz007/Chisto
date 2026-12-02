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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.InsertDriveFile
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.tools_delete
import io.github.samolego.canta.generated.resources.tools_delete_confirm
import io.github.samolego.canta.generated.resources.tools_download
import io.github.samolego.canta.generated.resources.tools_file_failed
import io.github.samolego.canta.generated.resources.tools_file_saved
import io.github.samolego.canta.generated.resources.tools_files
import io.github.samolego.canta.generated.resources.tools_loading
import io.github.samolego.canta.generated.resources.tools_no_entries
import io.github.samolego.canta.generated.resources.tools_path
import io.github.samolego.canta.generated.resources.tools_refresh
import io.github.samolego.canta.generated.resources.tools_up_dir
import io.github.samolego.canta.ui.component.CantaDialog
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

private data class RemoteEntry(val name: String, val isDir: Boolean)

@Composable
internal fun FilesModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
) {
    val scope = rememberCoroutineScope()
    var path by rememberSaveable { mutableStateOf("/sdcard/Download") }
    var entries by remember { mutableStateOf<List<RemoteEntry>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var refreshKey by remember { mutableIntStateOf(0) }
    var selected by remember { mutableStateOf<RemoteEntry?>(null) }

    val savedMessage = stringResource(Res.string.tools_file_saved)
    val failedMessage = stringResource(Res.string.tools_file_failed)
    val loading = stringResource(Res.string.tools_loading)
    val empty = stringResource(Res.string.tools_no_entries)

    LaunchedEffect(path, refreshKey) {
        isLoading = true
        val raw = handler.runShell("ls -1p ${shellQuote(path)} 2>/dev/null").orEmpty()
        entries = raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && it != "./" && it != "../" }
            .map { RemoteEntry(name = it.removeSuffix("/"), isDir = it.endsWith("/")) }
            .sortedWith(compareByDescending<RemoteEntry> { it.isDir }.thenBy { it.name.lowercase() })
            .toList()
        isLoading = false
    }

    Column(
        modifier = modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        ToolCard(title = stringResource(Res.string.tools_files)) {
            Text(
                text = "${stringResource(Res.string.tools_path)}: $path",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Row(
                modifier = Modifier.padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(onClick = { path = parentPath(path) }) {
                    Icon(Icons.Default.ArrowUpward, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(Res.string.tools_up_dir))
                }
                Button(onClick = { refreshKey += 1 }) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(stringResource(Res.string.tools_refresh))
                }
            }
        }

        when {
            isLoading -> Text(
                text = loading,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            entries.isEmpty() -> Text(
                text = empty,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(entries, key = { it.name + it.isDir }) { entry ->
                    Surface(
                        onClick = {
                            if (entry.isDir) {
                                path = joinPath(path, entry.name)
                            } else {
                                selected = entry
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (entry.isDir) {
                                    Icons.Default.Folder
                                } else {
                                    Icons.Default.InsertDriveFile
                                },
                                contentDescription = null,
                                tint = if (entry.isDir) {
                                    MaterialTheme.colorScheme.tertiary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(modifier = Modifier.size(10.dp))
                            Text(
                                text = entry.name,
                                style = MaterialTheme.typography.bodyLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            if (entry.isDir) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    val target = selected
    if (target != null) {
        val fullPath = joinPath(path, target.name)
        CantaDialog(
            onDismissRequest = { selected = null },
            title = target.name,
            buttons = {
                TextButton(onClick = { selected = null }) {
                    Text(stringResource(Res.string.close))
                }
                TextButton(
                    onClick = {
                        scope.launch {
                            handler.runShell("rm -rf ${shellQuote(fullPath)}")
                            selected = null
                            refreshKey += 1
                        }
                    }
                ) {
                    Text(stringResource(Res.string.tools_delete))
                }
                Button(
                    onClick = {
                        scope.launch {
                            val bytes = handler.readFile(fullPath)
                            val ok = bytes != null && platform.saveFile(
                                bytes,
                                target.name,
                                mimeTypeOf(target.name),
                            )
                            platform.showMessage(if (ok) savedMessage else failedMessage)
                            selected = null
                        }
                    }
                ) {
                    Text(stringResource(Res.string.tools_download))
                }
            },
        ) {
            Text(
                text = fullPath,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun mimeTypeOf(name: String): String = when (name.substringAfterLast('.', "").lowercase()) {
    "apk" -> "application/vnd.android.package-archive"
    "png" -> "image/png"
    "jpg", "jpeg" -> "image/jpeg"
    "webp" -> "image/webp"
    "txt", "log" -> "text/plain"
    "zip" -> "application/zip"
    else -> "application/octet-stream"
}
