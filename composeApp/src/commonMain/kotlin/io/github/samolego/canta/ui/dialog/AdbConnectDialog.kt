package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaDevice
import io.github.samolego.canta.core.DEFAULT_ADB_PORT
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_connect
import io.github.samolego.canta.generated.resources.adb_connect_description
import io.github.samolego.canta.generated.resources.adb_connect_failed
import io.github.samolego.canta.generated.resources.adb_connect_title
import io.github.samolego.canta.generated.resources.adb_connected
import io.github.samolego.canta.generated.resources.adb_connecting
import io.github.samolego.canta.generated.resources.adb_enter_address
import io.github.samolego.canta.generated.resources.adb_host_field
import io.github.samolego.canta.generated.resources.adb_manual_title
import io.github.samolego.canta.generated.resources.adb_nearby_none
import io.github.samolego.canta.generated.resources.adb_nearby_title
import io.github.samolego.canta.generated.resources.adb_no_saved
import io.github.samolego.canta.generated.resources.adb_open_shell
import io.github.samolego.canta.generated.resources.adb_port_field
import io.github.samolego.canta.generated.resources.adb_remove_device
import io.github.samolego.canta.generated.resources.adb_saved_title
import io.github.samolego.canta.generated.resources.adb_search_nearby
import io.github.samolego.canta.generated.resources.adb_searching
import io.github.samolego.canta.generated.resources.adb_tab_manual
import io.github.samolego.canta.generated.resources.adb_tab_nearby
import io.github.samolego.canta.generated.resources.adb_tab_saved
import io.github.samolego.canta.generated.resources.backend_adb
import io.github.samolego.canta.generated.resources.backend_adb_hint
import io.github.samolego.canta.generated.resources.backend_adb_pairing_hint
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.empty_state_title
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

private enum class ConnectionTab { NEARBY, SAVED, MANUAL }

/**
 * Picks a device to reach over ADB: one found on the local network, a saved
 * endpoint, or a manually entered address.
 *
 * @param host initial address, e.g. the last one used.
 * @param port initial port, 5555 by default.
 * @param isConnecting true while [onConnect] is running; inputs are disabled.
 * @param error localized failure text to show, if the last attempt failed.
 * @param isConnected whether Canta is already connected to a device over ADB.
 * @param onOpenShell opens the interactive ADB shell, when connected.
 */
@Composable
fun AdbConnectDialog(
    host: String,
    port: Int,
    isConnecting: Boolean,
    error: String?,
    nearby: List<CantaDevice> = emptyList(),
    isSearching: Boolean = false,
    saved: List<CantaDevice> = emptyList(),
    isConnected: Boolean = false,
    onConnect: (host: String, port: Int) -> Unit,
    onSearch: () -> Unit = {},
    onRemoveSaved: (CantaDevice) -> Unit = {},
    onOpenShell: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var address by rememberSaveable { mutableStateOf(host) }
    var portText by rememberSaveable { mutableStateOf(port.toString()) }
    var tabName by rememberSaveable {
        mutableStateOf(
            if (saved.isNotEmpty()) ConnectionTab.SAVED.name else ConnectionTab.NEARBY.name
        )
    }
    val tab = ConnectionTab.entries.firstOrNull { it.name == tabName } ?: ConnectionTab.NEARBY
    val parsedPort = portText.trim().toIntOrNull()
    val canConnect = !isConnecting && address.isNotBlank() && parsedPort != null && parsedPort in 1..65535
    val currentAddress = "$host:$port"

    fun select(next: ConnectionTab) {
        tabName = next.name
    }

    fun connectTo(target: CantaDevice) {
        val targetHost = target.id.substringBeforeLast(':')
        val targetPort = target.id.substringAfterLast(':').toIntOrNull() ?: DEFAULT_ADB_PORT
        address = targetHost
        portText = targetPort.toString()
        onConnect(targetHost, targetPort)
    }

    CantaDialog(
        onDismissRequest = { if (!isConnecting) onDismiss() },
        title = stringResource(Res.string.adb_connect_title),
        widthFraction = WIDE_DIALOG_WIDTH,
        scrollable = true,
        buttons = {
            TextButton(enabled = !isConnecting, onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
        },
    ) {
        Text(
            text = stringResource(Res.string.adb_connect_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 14.dp),
        )

        ConnectionStatusCard(
            isConnected = isConnected,
            address = if (address.isBlank()) {
                "—"
            } else {
                "${address.trim()}:${portText.trim().ifBlank { port.toString() }}"
            },
            onOpenShell = onOpenShell,
        )

        TabRow(
            selectedTabIndex = tab.ordinal,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp),
        ) {
            ConnectionTab.entries.forEach { entry ->
                Tab(
                    selected = tab == entry,
                    enabled = !isConnecting,
                    onClick = { select(entry) },
                    text = {
                        Text(
                            text = stringResource(
                                when (entry) {
                                    ConnectionTab.NEARBY -> Res.string.adb_tab_nearby
                                    ConnectionTab.SAVED -> Res.string.adb_tab_saved
                                    ConnectionTab.MANUAL -> Res.string.adb_tab_manual
                                }
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }

        if (error != null) {
            Spacer(modifier = Modifier.height(10.dp))
            ErrorCard(error)
        }

        when (tab) {
            ConnectionTab.NEARBY -> NearbyTab(
                nearby = nearby,
                isSearching = isSearching,
                isConnecting = isConnecting,
                isConnected = isConnected,
                currentAddress = currentAddress,
                onSearch = onSearch,
                onConnect = ::connectTo,
            )

            ConnectionTab.SAVED -> SavedTab(
                saved = saved,
                isConnecting = isConnecting,
                isConnected = isConnected,
                currentAddress = currentAddress,
                onConnect = ::connectTo,
                onRemove = onRemoveSaved,
                onSearch = {
                    select(ConnectionTab.NEARBY)
                    onSearch()
                },
                onManual = { select(ConnectionTab.MANUAL) },
            )

            ConnectionTab.MANUAL -> ManualTab(
                address = address,
                onAddressChange = { address = it },
                portText = portText,
                onPortChange = { portText = it },
                parsedPort = parsedPort,
                isConnecting = isConnecting,
                canConnect = canConnect,
                onConnect = { parsedPort?.let { onConnect(address.trim(), it) } },
            )
        }
    }
}

@Composable
private fun NearbyTab(
    nearby: List<CantaDevice>,
    isSearching: Boolean,
    isConnecting: Boolean,
    isConnected: Boolean,
    currentAddress: String,
    onSearch: () -> Unit,
    onConnect: (CantaDevice) -> Unit,
) {
    Spacer(modifier = Modifier.height(12.dp))
    FilledTonalButton(
        onClick = onSearch,
        enabled = !isSearching && !isConnecting,
        modifier = Modifier.fillMaxWidth(),
    ) {
        if (isSearching) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
            )
        } else {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(if (isSearching) Res.string.adb_searching else Res.string.adb_search_nearby))
    }

    SectionTitle(
        title = stringResource(Res.string.adb_nearby_title),
        count = nearby.size.takeIf { it > 0 },
    )

    when {
        nearby.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            nearby.forEach { device ->
                DeviceCard(
                    device = device,
                    enabled = !isConnecting,
                    connected = isConnected && device.id == currentAddress,
                    onConnect = { onConnect(device) },
                )
            }
        }

        isSearching -> SearchingState()

        else -> DialogEmptyState(
            icon = Icons.Default.Wifi,
            title = stringResource(Res.string.empty_state_title),
            text = stringResource(Res.string.adb_nearby_none),
        )
    }
}

@Composable
private fun SavedTab(
    saved: List<CantaDevice>,
    isConnecting: Boolean,
    isConnected: Boolean,
    currentAddress: String,
    onConnect: (CantaDevice) -> Unit,
    onRemove: (CantaDevice) -> Unit,
    onSearch: () -> Unit,
    onManual: () -> Unit,
) {
    SectionTitle(
        title = stringResource(Res.string.adb_saved_title),
        count = saved.size.takeIf { it > 0 },
    )

    if (saved.isEmpty()) {
        DialogEmptyState(
            icon = Icons.Default.Devices,
            title = stringResource(Res.string.adb_no_saved),
            text = stringResource(Res.string.adb_connect_description),
            actions = {
                FilledTonalButton(onClick = onSearch) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(stringResource(Res.string.adb_search_nearby))
                }
                Spacer(modifier = Modifier.height(6.dp))
                TextButton(onClick = onManual) {
                    Text(stringResource(Res.string.adb_enter_address))
                }
            },
        )
        return
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        saved.forEach { device ->
            DeviceCard(
                device = device,
                enabled = !isConnecting,
                connected = isConnected && device.id == currentAddress,
                onConnect = { onConnect(device) },
                onRemove = { onRemove(device) },
            )
        }
    }

    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        TextButton(enabled = !isConnecting, onClick = onSearch) {
            Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(stringResource(Res.string.adb_search_nearby))
        }
        TextButton(enabled = !isConnecting, onClick = onManual) {
            Text(stringResource(Res.string.adb_enter_address))
        }
    }
}

@Composable
private fun ManualTab(
    address: String,
    onAddressChange: (String) -> Unit,
    portText: String,
    onPortChange: (String) -> Unit,
    parsedPort: Int?,
    isConnecting: Boolean,
    canConnect: Boolean,
    onConnect: () -> Unit,
) {
    SectionTitle(title = stringResource(Res.string.adb_manual_title))

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedTextField(
            value = address,
            onValueChange = onAddressChange,
            label = { Text(stringResource(Res.string.adb_host_field)) },
            singleLine = true,
            enabled = !isConnecting,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = portText,
            onValueChange = onPortChange,
            label = { Text(stringResource(Res.string.adb_port_field)) },
            singleLine = true,
            enabled = !isConnecting,
            shape = MaterialTheme.shapes.medium,
            isError = portText.isNotBlank() && parsedPort == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    Button(
        enabled = canConnect,
        onClick = onConnect,
        modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
    ) {
        if (isConnecting) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
                color = MaterialTheme.colorScheme.onPrimary,
            )
            Spacer(modifier = Modifier.width(8.dp))
        }
        Text(
            stringResource(
                if (isConnecting) Res.string.adb_connecting else Res.string.adb_connect
            )
        )
    }

    Column(
        modifier = Modifier.padding(top = 14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = stringResource(Res.string.backend_adb_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = stringResource(Res.string.backend_adb_pairing_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The connection header: green when connected, with a terminal shortcut. */
@Composable
private fun ConnectionStatusCard(
    isConnected: Boolean,
    address: String,
    onOpenShell: (() -> Unit)?,
) {
    val container = if (isConnected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest
    }
    val content = if (isConnected) {
        MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = MaterialTheme.shapes.large, color = container, modifier = Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            Icon(
                imageVector = if (isConnected) Icons.Default.CheckCircle else Icons.Default.Tv,
                contentDescription = null,
                tint = content,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(if (isConnected) Res.string.adb_connected else Res.string.backend_adb),
                    style = MaterialTheme.typography.titleSmall,
                    color = content,
                )
                Text(
                    text = address,
                    style = MaterialTheme.typography.bodySmall,
                    color = content.copy(alpha = 0.75f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (isConnected && onOpenShell != null) {
                FilledTonalButton(onClick = onOpenShell) {
                    Icon(Icons.Default.Terminal, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(Res.string.adb_open_shell))
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(title: String, count: Int? = null) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
        )
        if (count != null) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SearchingState() {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(18.dp),
                strokeWidth = 2.dp,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.adb_searching),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun DialogEmptyState(
    icon: ImageVector,
    title: String,
    text: String,
    actions: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = text,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (actions != null) {
                Spacer(modifier = Modifier.height(12.dp))
                actions()
            }
        }
    }
}

@Composable
private fun ErrorCard(error: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(Res.string.adb_connect_failed, error),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}

/** One device as a tappable card with an icon, name, address and state. */
@Composable
private fun DeviceCard(
    device: CantaDevice,
    enabled: Boolean,
    connected: Boolean,
    onConnect: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Surface(
        onClick = onConnect,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = if (connected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (connected) {
                MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
            },
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                modifier = Modifier.size(38.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = device.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = device.detail ?: device.id,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (connected) {
                    Text(
                        text = stringResource(Res.string.adb_connected),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
            if (onRemove != null) {
                IconButton(enabled = enabled, onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(Res.string.adb_remove_device),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else if (connected) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = stringResource(Res.string.adb_connected),
                    tint = MaterialTheme.colorScheme.primary,
                )
            } else {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
