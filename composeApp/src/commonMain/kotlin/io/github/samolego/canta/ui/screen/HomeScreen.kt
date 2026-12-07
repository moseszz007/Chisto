package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_connected
import io.github.samolego.canta.generated.resources.app_subtitle
import io.github.samolego.canta.generated.resources.backend_adb
import io.github.samolego.canta.generated.resources.backend_root
import io.github.samolego.canta.generated.resources.backend_shizuku
import io.github.samolego.canta.generated.resources.devices
import io.github.samolego.canta.generated.resources.home_apps
import io.github.samolego.canta.generated.resources.home_apps_subtitle
import io.github.samolego.canta.generated.resources.home_change
import io.github.samolego.canta.generated.resources.home_connect
import io.github.samolego.canta.generated.resources.home_connection_subtitle
import io.github.samolego.canta.generated.resources.home_install_subtitle
import io.github.samolego.canta.generated.resources.home_logs_subtitle
import io.github.samolego.canta.generated.resources.home_need_connection
import io.github.samolego.canta.generated.resources.home_not_connected
import io.github.samolego.canta.generated.resources.home_presets_subtitle
import io.github.samolego.canta.generated.resources.home_section_main
import io.github.samolego.canta.generated.resources.home_section_more
import io.github.samolego.canta.generated.resources.home_settings_subtitle
import io.github.samolego.canta.generated.resources.home_terminal_subtitle
import io.github.samolego.canta.generated.resources.home_tools_subtitle
import io.github.samolego.canta.generated.resources.home_tv_subtitle
import io.github.samolego.canta.generated.resources.install_apks_menu
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.shell_title
import io.github.samolego.canta.generated.resources.tools
import io.github.samolego.canta.generated.resources.tv_cleanup
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    handler: CantaHandler,
    appCount: Int,
    onOpenApps: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenTvCleanup: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenShell: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
) {
    var connected by remember { mutableStateOf(handler.isAuthorized) }
    var deviceProps by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(Unit) {
        while (true) {
            connected = handler.isAuthorized
            delay(1500)
        }
    }
    LaunchedEffect(connected) {
        deviceProps = if (connected) {
            runCatching { handler.deviceProperties() }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
    }

    val backendLabel = when (handler.backend) {
        PrivilegeBackend.SHIZUKU -> stringResource(Res.string.backend_shizuku)
        PrivilegeBackend.ROOT -> stringResource(Res.string.backend_root)
        PrivilegeBackend.ADB -> stringResource(Res.string.backend_adb)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = MaterialTheme.shapes.small,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            modifier = Modifier.size(38.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Eco,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = APP_NAME,
                                style = MaterialTheme.typography.titleLarge,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(Res.string.app_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 140.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ConnectionCard(
                    connected = connected,
                    backendLabel = backendLabel,
                    deviceProps = deviceProps,
                    showChange = handler.backend == PrivilegeBackend.ADB,
                    onOpenDevices = onOpenDevices,
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(Res.string.home_section_main))
            }

            item {
                HomeTile(
                    title = stringResource(Res.string.home_apps),
                    subtitle = stringResource(Res.string.home_apps_subtitle, appCount),
                    icon = Icons.Default.Apps,
                    onClick = onOpenApps,
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.tv_cleanup),
                    subtitle = stringResource(Res.string.home_tv_subtitle),
                    icon = Icons.Default.CleaningServices,
                    badge = if (connected) null else stringResource(Res.string.home_need_connection),
                    onClick = { if (connected) onOpenTvCleanup() else onOpenDevices() },
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.devices),
                    subtitle = stringResource(Res.string.home_connection_subtitle),
                    icon = Icons.Default.Devices,
                    onClick = onOpenDevices,
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.tools),
                    subtitle = stringResource(Res.string.home_tools_subtitle),
                    icon = Icons.Default.SettingsRemote,
                    badge = if (connected) null else stringResource(Res.string.home_need_connection),
                    onClick = { if (connected) onOpenTools() else onOpenDevices() },
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.shell_title),
                    subtitle = stringResource(Res.string.home_terminal_subtitle),
                    icon = Icons.Default.Terminal,
                    badge = if (connected) null else stringResource(Res.string.home_need_connection),
                    onClick = { if (connected) onOpenShell() else onOpenDevices() },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(Res.string.home_section_more))
            }

            item {
                HomeTile(
                    title = stringResource(Res.string.presets),
                    subtitle = stringResource(Res.string.home_presets_subtitle),
                    icon = Icons.Default.Bookmarks,
                    onClick = onOpenPresets,
                )
            }
            if (handler.supportsApkInstall) {
                item {
                    HomeTile(
                        title = stringResource(Res.string.install_apks_menu),
                        subtitle = stringResource(Res.string.home_install_subtitle),
                        icon = Icons.Default.InstallMobile,
                        onClick = onOpenInstall,
                    )
                }
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.settings),
                    subtitle = stringResource(Res.string.home_settings_subtitle),
                    icon = Icons.Default.Settings,
                    onClick = onOpenSettings,
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.logs),
                    subtitle = stringResource(Res.string.home_logs_subtitle),
                    icon = Icons.Default.Article,
                    onClick = onOpenLogs,
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
            }
        }
    }
}

@Composable
private fun ConnectionCard(
    connected: Boolean,
    backendLabel: String,
    deviceProps: Map<String, String>,
    showChange: Boolean,
    onOpenDevices: () -> Unit,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = if (connected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (connected) stringResource(Res.string.adb_connected) else stringResource(Res.string.home_not_connected),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (connected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = backendLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (connected) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (connected) {
                        val details = buildDeviceDetails(deviceProps)
                        if (details != null) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = details,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                if (connected && showChange) {
                    TextButton(onClick = onOpenDevices) {
                        Text(stringResource(Res.string.home_change))
                    }
                } else if (!connected) {
                    Button(onClick = onOpenDevices) {
                        Text(stringResource(Res.string.home_connect))
                    }
                }
            }
        }
    }
}

private fun buildDeviceDetails(properties: Map<String, String>): String? {
    if (properties.isEmpty()) return null
    val brand = properties["brand"].orEmpty().trim()
    val model = properties["model"].orEmpty().trim()
    val device = properties["device"].orEmpty().trim()
    val sdk = properties["sdk"].orEmpty().trim()
    val name = when {
        model.isEmpty() -> brand
        brand.isEmpty() || model.startsWith(brand, ignoreCase = true) -> model
        else -> "$brand $model"
    }.trim()
    val parts = buildList {
        if (name.isNotBlank()) add(name)
        if (device.isNotBlank() && !device.equals(model, ignoreCase = true)) add(device)
        if (sdk.isNotBlank()) add("SDK $sdk")
    }
    return parts.joinToString(" · ").ifBlank { null }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
    )
}

@Composable
private fun HomeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
    enabled: Boolean = true,
) {
    var focused by remember { mutableStateOf(false) }
    val shape = MaterialTheme.shapes.large
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .onFocusChanged { focused = it.isFocused }
            .then(
                if (focused) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier
            ),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Box(modifier = Modifier.size(44.dp), contentAlignment = Alignment.Center) {
                    Icon(imageVector = icon, contentDescription = null, modifier = Modifier.size(22.dp))
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                Spacer(modifier = Modifier.height(8.dp))
                StatusBadge(text = badge)
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
