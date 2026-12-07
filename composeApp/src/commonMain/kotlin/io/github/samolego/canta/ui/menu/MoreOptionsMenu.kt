package io.github.samolego.canta.ui.menu

import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import org.jetbrains.compose.resources.stringResource
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_info
import io.github.samolego.canta.generated.resources.devices
import io.github.samolego.canta.generated.resources.install_apks_menu
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.shell_title
import io.github.samolego.canta.generated.resources.tools
import io.github.samolego.canta.generated.resources.tv_cleanup
import io.github.samolego.canta.ui.navigation.Screen

@Composable
fun MoreOptionsMenu(
        showMenu: Boolean,
        showBadgeInfoDialog: () -> Unit,
        onTvCleanup: () -> Unit,
        navigateToPage: (route: String) -> Unit,
        onDismiss: () -> Unit,
        showInstall: Boolean = false,
        showShell: Boolean = false,
        onOpenDevices: (() -> Unit)? = null,
) {

    DropdownMenu(
            expanded = showMenu,
            onDismissRequest = onDismiss,
            modifier = Modifier.width(200.dp)
    ) {
        if (showInstall) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.install_apks_menu)) },
                leadingIcon = { Icon(Icons.Default.InstallMobile, contentDescription = null) },
                onClick = {
                    navigateToPage(Screen.Install.route)
                    onDismiss()
                }
            )
        }

        DropdownMenuItem(
            text = { Text(stringResource(Res.string.devices)) },
            leadingIcon = { Icon(Icons.Default.Devices, contentDescription = null) },
            onClick = {
                onOpenDevices?.invoke()
                onDismiss()
            }
        )

        // Remote, screenshot, device info and shell for the connected device.
        DropdownMenuItem(
            text = { Text(stringResource(Res.string.tools)) },
            leadingIcon = { Icon(Icons.Default.SettingsRemote, contentDescription = null) },
            onClick = {
                navigateToPage(Screen.Tools.route)
                onDismiss()
            }
        )

        if (showShell) {
            DropdownMenuItem(
                text = { Text(stringResource(Res.string.shell_title)) },
                leadingIcon = { Icon(Icons.Default.Terminal, contentDescription = null) },
                onClick = {
                    navigateToPage(Screen.Shell.route)
                    onDismiss()
                }
            )
        }

        // ChistyTV profile for the connected TV.
        DropdownMenuItem(
                text = { Text(stringResource(Res.string.tv_cleanup)) },
                onClick = {
                    onTvCleanup()
                    onDismiss()
                }
        )

        // Badge info dialog
        DropdownMenuItem(
                text = { Text(stringResource(Res.string.badge_info)) },
                onClick = {
                    showBadgeInfoDialog()
                    onDismiss()
                }
        )

        // Logs page
        DropdownMenuItem(
                text = { Text(stringResource(Res.string.logs)) },
                onClick = {
                    navigateToPage(Screen.Logs.route)
                    onDismiss()
                }
        )

        // Settings page
        DropdownMenuItem(
                text = { Text(stringResource(Res.string.settings)) },
                onClick = {
                    navigateToPage(Screen.Settings.route)
                    onDismiss()
                }
        )

        DropdownMenuItem(
            text = { Text(stringResource(Res.string.presets)) },
            onClick = {
                navigateToPage(Screen.Presets.route)
                onDismiss()
            }
        )
    }
}
