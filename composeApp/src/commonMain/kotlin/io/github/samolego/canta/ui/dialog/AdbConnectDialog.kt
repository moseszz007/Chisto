package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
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
import io.github.samolego.canta.generated.resources.adb_host_field
import io.github.samolego.canta.generated.resources.adb_manual_title
import io.github.samolego.canta.generated.resources.adb_nearby_none
import io.github.samolego.canta.generated.resources.adb_nearby_title
import io.github.samolego.canta.generated.resources.adb_no_saved
import io.github.samolego.canta.generated.resources.adb_port_field
import io.github.samolego.canta.generated.resources.adb_remove_device
import io.github.samolego.canta.generated.resources.adb_saved_title
import io.github.samolego.canta.generated.resources.adb_search_nearby
import io.github.samolego.canta.generated.resources.adb_searching
import io.github.samolego.canta.generated.resources.backend_adb
import io.github.samolego.canta.generated.resources.backend_adb_hint
import io.github.samolego.canta.generated.resources.backend_adb_pairing_hint
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

/**
 * Picks a device to reach over ADB: a saved endpoint, one found on the local
 * network, or a manually entered address.
 *
 * @param host initial address, e.g. the last one used.
 * @param port initial port, 5555 by default.
 * @param isConnecting true while [onConnect] is running; inputs are disabled.
 * @param error localized failure text to show, if the last attempt failed.
 * @param isConnected whether Canta is already connected to a device over ADB.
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
    onDismiss: () -> Unit,
) {
    var address by rememberSaveable { mutableStateOf(host) }
    var portText by rememberSaveable { mutableStateOf(port.toString()) }
    var savedExpanded by rememberSaveable { mutableStateOf(false) }
    val parsedPort = portText.trim().toIntOrNull()
    val canConnect = !isConnecting && address.isNotBlank() && parsedPort != null && parsedPort in 1..65535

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
        )

        Spacer(modifier = Modifier.height(14.dp))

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

        // Manual address first: the saved/nearby lists below can grow while
        // discovery finishes, and must not move the field being typed into.
        DialogSectionTitle(stringResource(Res.string.adb_manual_title))
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text(stringResource(Res.string.adb_host_field)) },
                singleLine = true,
                enabled = !isConnecting,
                shape = MaterialTheme.shapes.medium,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = portText,
                onValueChange = { portText = it },
                label = { Text(stringResource(Res.string.adb_port_field)) },
                singleLine = true,
                enabled = !isConnecting,
                shape = MaterialTheme.shapes.medium,
                isError = portText.isNotBlank() && parsedPort == null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { savedExpanded = !savedExpanded }
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = stringResource(Res.string.adb_saved_title),
                style = MaterialTheme.typography.titleSmall,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = saved.size.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 6.dp),
            )
            ExpandIcon(savedExpanded)
        }

        if (savedExpanded) {
            if (saved.isEmpty()) {
                Text(
                    text = stringResource(Res.string.adb_no_saved),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 4.dp),
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    saved.forEach { device ->
                        DeviceCard(
                            device = device,
                            enabled = !isConnecting,
                            onConnect = { connectTo(device) },
                            onRemove = { onRemoveSaved(device) },
                        )
                    }
                }
            }
        }

        DialogSectionTitle(stringResource(Res.string.adb_nearby_title))
        when {
            nearby.isNotEmpty() -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                nearby.forEach { device ->
                    DeviceCard(
                        device = device,
                        enabled = !isConnecting,
                        onConnect = { connectTo(device) },
                    )
                }
            }

            isSearching -> Text(
                text = stringResource(Res.string.adb_searching),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            else -> Text(
                text = stringResource(Res.string.adb_nearby_none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (error != null) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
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

        Button(
            enabled = canConnect,
            onClick = { parsedPort?.let { onConnect(address.trim(), it) } },
            modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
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
            modifier = Modifier.padding(top = 16.dp),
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
}

/** The connection header: green when connected, neutral otherwise. */
@Composable
private fun ConnectionStatusCard(isConnected: Boolean, address: String) {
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
        }
    }
}

@Composable
private fun DialogSectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(top = 16.dp, bottom = 8.dp),
    )
}

/** One device as a tappable card with an icon, name and address. */
@Composable
private fun DeviceCard(
    device: CantaDevice,
    enabled: Boolean,
    onConnect: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    Surface(
        onClick = onConnect,
        enabled = enabled,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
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
            }
            if (onRemove != null) {
                IconButton(enabled = enabled, onClick = onRemove) {
                    Icon(
                        imageVector = Icons.Default.DeleteOutline,
                        contentDescription = stringResource(Res.string.adb_remove_device),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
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
