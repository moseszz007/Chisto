package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaDevice
import io.github.samolego.canta.core.DEFAULT_ADB_PORT
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_connect
import io.github.samolego.canta.generated.resources.adb_connect_description
import io.github.samolego.canta.generated.resources.adb_connect_failed
import io.github.samolego.canta.generated.resources.adb_connect_title
import io.github.samolego.canta.generated.resources.adb_connecting
import io.github.samolego.canta.generated.resources.adb_host_field
import io.github.samolego.canta.generated.resources.adb_nearby_hint
import io.github.samolego.canta.generated.resources.adb_nearby_none
import io.github.samolego.canta.generated.resources.adb_port_field
import io.github.samolego.canta.generated.resources.adb_remove_device
import io.github.samolego.canta.generated.resources.adb_saved_hint
import io.github.samolego.canta.generated.resources.adb_search_nearby
import io.github.samolego.canta.generated.resources.adb_searching
import io.github.samolego.canta.generated.resources.backend_adb_hint
import io.github.samolego.canta.generated.resources.backend_adb_pairing_hint
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

/**
 * Asks for the address of a device to reach over ADB, then connects.
 *
 * @param host initial address, e.g. the last one used.
 * @param port initial port, 5555 by default.
 * @param isConnecting true while [onConnect] is running; inputs are disabled.
 * @param error localized failure text to show, if the last attempt failed.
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
    onConnect: (host: String, port: Int) -> Unit,
    onSearch: () -> Unit = {},
    onRemoveSaved: (CantaDevice) -> Unit = {},
    onDismiss: () -> Unit,
) {
    var address by remember(host) { mutableStateOf(host) }
    var portText by remember(port) { mutableStateOf(port.toString()) }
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
            TextButton(enabled = !isSearching && !isConnecting, onClick = onSearch) {
                Text(stringResource(if (isSearching) Res.string.adb_searching else Res.string.adb_search_nearby))
            }
            TextButton(
                enabled = canConnect,
                onClick = { parsedPort?.let { onConnect(address.trim(), it) } },
            ) {
                Text(
                    stringResource(
                        if (isConnecting) Res.string.adb_connecting else Res.string.adb_connect
                    )
                )
            }
        },
    ) {
        Text(
            text = stringResource(Res.string.adb_connect_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        if (saved.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.adb_saved_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            saved.forEach { device ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(
                        enabled = !isConnecting,
                        onClick = { connectTo(device) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = device.detail?.let { "${device.displayName} ($it)" } ?: device.displayName,
                        )
                    }
                    IconButton(enabled = !isConnecting, onClick = { onRemoveSaved(device) }) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = stringResource(Res.string.adb_remove_device),
                        )
                    }
                }
            }
        }

        if (nearby.isNotEmpty()) {
            Text(
                text = stringResource(Res.string.adb_nearby_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
            nearby.forEach { device ->
                TextButton(
                    enabled = !isConnecting,
                    onClick = { connectTo(device) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = device.detail?.let { "${device.displayName} ($it)" } ?: device.displayName,
                    )
                }
            }
        } else if (!isSearching) {
            Text(
                text = stringResource(Res.string.adb_nearby_none),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }

        OutlinedTextField(
            value = address,
            onValueChange = { address = it },
            label = { Text(stringResource(Res.string.adb_host_field)) },
            singleLine = true,
            enabled = !isConnecting,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = portText,
            onValueChange = { portText = it },
            label = { Text(stringResource(Res.string.adb_port_field)) },
            singleLine = true,
            enabled = !isConnecting,
            isError = portText.isNotBlank() && parsedPort == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        )

        if (isConnecting) {
            CircularProgressIndicator(
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 12.dp).size(26.dp),
                strokeWidth = 3.dp,
            )
        }

        if (error != null) {
            Text(
                text = stringResource(Res.string.adb_connect_failed, error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(top = 12.dp),
            )
        }

        Column(
            modifier = Modifier.padding(top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
