package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.BugReport
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools
import io.github.samolego.canta.generated.resources.tools_files
import io.github.samolego.canta.generated.resources.tools_files_desc
import io.github.samolego.canta.generated.resources.tools_keyboard
import io.github.samolego.canta.generated.resources.tools_keyboard_desc
import io.github.samolego.canta.generated.resources.tools_launcher
import io.github.samolego.canta.generated.resources.tools_launcher_desc
import io.github.samolego.canta.generated.resources.tools_processes
import io.github.samolego.canta.generated.resources.tools_processes_desc
import io.github.samolego.canta.generated.resources.tools_remote
import io.github.samolego.canta.generated.resources.tools_remote_desc
import io.github.samolego.canta.generated.resources.tools_report
import io.github.samolego.canta.generated.resources.tools_report_desc
import io.github.samolego.canta.generated.resources.tools_restore
import io.github.samolego.canta.generated.resources.tools_restore_desc
import io.github.samolego.canta.generated.resources.tools_screen
import io.github.samolego.canta.generated.resources.tools_screen_desc
import io.github.samolego.canta.generated.resources.tools_shell
import io.github.samolego.canta.generated.resources.tools_shell_desc
import io.github.samolego.canta.generated.resources.tools_system
import io.github.samolego.canta.generated.resources.tools_system_desc
import io.github.samolego.canta.generated.resources.tools_unavailable
import io.github.samolego.canta.generated.resources.tools_youtube
import io.github.samolego.canta.generated.resources.tools_youtube_desc
import io.github.samolego.canta.ui.component.ScreenTopBar
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

internal enum class ToolModule(
    val icon: ImageVector,
    val title: StringResource,
    val subtitle: StringResource,
) {
    REMOTE(Icons.Default.SettingsRemote, Res.string.tools_remote, Res.string.tools_remote_desc),
    SCREEN(Icons.Default.Tv, Res.string.tools_screen, Res.string.tools_screen_desc),
    FILES(Icons.Default.Folder, Res.string.tools_files, Res.string.tools_files_desc),
    PROCESSES(Icons.Default.Memory, Res.string.tools_processes, Res.string.tools_processes_desc),
    SYSTEM(Icons.Default.Settings, Res.string.tools_system, Res.string.tools_system_desc),
    REPORT(Icons.Default.BugReport, Res.string.tools_report, Res.string.tools_report_desc),
    RESTORE(Icons.Default.Replay, Res.string.tools_restore, Res.string.tools_restore_desc),
    LAUNCHER(Icons.Default.Home, Res.string.tools_launcher, Res.string.tools_launcher_desc),
    KEYBOARD(Icons.Default.Keyboard, Res.string.tools_keyboard, Res.string.tools_keyboard_desc),
    YOUTUBE(Icons.Default.SmartDisplay, Res.string.tools_youtube, Res.string.tools_youtube_desc),
    SHELL(Icons.Default.Terminal, Res.string.tools_shell, Res.string.tools_shell_desc),
}

@Composable
fun ToolsScreen(
    handler: CantaHandler,
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
    onDataChanged: () -> Unit = {},
) {
    var moduleName by rememberSaveable { mutableStateOf<String?>(null) }
    val module = moduleName?.let { name -> ToolModule.entries.firstOrNull { it.name == name } }

    Scaffold(
        topBar = {
            ScreenTopBar(
                onNavigateBack = {
                    if (module == null) onNavigateBack() else moduleName = null
                },
                title = {
                    Text(stringResource(module?.title ?: Res.string.tools))
                },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { padding ->
        if (!handler.supportsTools) {
            Box(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp)) {
                ToolCard {
                    Text(
                        text = stringResource(Res.string.tools_unavailable),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            return@Scaffold
        }

        when (module) {
            null -> ToolsHome(
                modifier = Modifier.padding(padding),
                handler = handler,
                onOpen = { moduleName = it.name },
            )
            ToolModule.REMOTE -> RemoteModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.SCREEN -> ScreenModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.FILES -> FilesModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.PROCESSES -> ProcessesModule(
                modifier = Modifier.padding(padding),
                handler = handler,
            )
            ToolModule.SYSTEM -> SystemModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.REPORT -> ReportModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.RESTORE -> RestoreModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
                onDataChanged = onDataChanged,
            )
            ToolModule.LAUNCHER -> LauncherModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.KEYBOARD -> KeyboardModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.YOUTUBE -> YouTubeModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
            ToolModule.SHELL -> ShellModule(
                modifier = Modifier.padding(padding),
                handler = handler,
                platform = platform,
            )
        }
    }
}

@Composable
private fun ToolsHome(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    onOpen: (ToolModule) -> Unit,
) {
    var stats by remember { mutableStateOf<io.github.samolego.canta.core.DeviceStats?>(null) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        stats = handler.deviceStats()
    }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 280.dp),
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(span = { androidx.compose.foundation.lazy.grid.GridItemSpan(maxLineSpan) }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.SettingsRemote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stats?.model?.ifBlank { "Android" } ?: "Android",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = listOf(stats?.ipAddress.orEmpty(), stats?.battery.orEmpty())
                                .filter { it.isNotBlank() }
                                .joinToString(" · ")
                                .ifBlank { "ADB" },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = "ADB",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }

        items(ToolModule.entries) { module ->
            Surface(
                onClick = { onOpen(module) },
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(48.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = module.icon,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(module.title),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            text = stringResource(module.subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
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
