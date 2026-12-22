package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_switch_backend_action
import io.github.samolego.canta.generated.resources.adb_switch_backend_description
import io.github.samolego.canta.generated.resources.adb_switch_backend_title
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.viewmodel.MainDialog
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import org.jetbrains.compose.resources.stringResource

/**
 * Hosts every app-level dialog above the navigation graph, so settings and
 * other screens can open the same dialogs as the main screen.
 */
@Composable
fun AppDialogs(
    handler: CantaHandler,
    platform: CantaPlatform,
    mainViewModel: MainViewModel,
    settingsViewModel: SettingsViewModel,
    closeApp: () -> Unit,
    onOpenShell: (() -> Unit)? = null,
) {
    val showRiskDialog by settingsViewModel.showRiskDialog.collectAsStateWithLifecycle()

    if (showRiskDialog) {
        NoWarrantyDialog(onProceed = settingsViewModel::acceptRiskDialog, onCancel = closeApp)
    }

    when (val dialog = mainViewModel.dialog) {
        null -> {}
        is MainDialog.ConfirmUninstall -> UninstallAppsDialog(
            appCount = dialog.appCount,
            canResetToFactory = dialog.canResetToFactory,
            disable = dialog.disable,
            onDismiss = mainViewModel::dismissDialog,
            onAgree = mainViewModel::onUninstallConfirmed,
        )
        is MainDialog.Success -> SuccessDialog(
            count = dialog.count,
            action = dialog.action,
            canUndo = dialog.canUndo,
            onUndo = mainViewModel::undoLastAction,
            onDismissRequest = mainViewModel::dismissDialog,
        )
        MainDialog.PrivilegeSetup -> PrivilegeSetupDialog(
            onClose = mainViewModel::onPrivilegeSetupClosed,
            handler = handler,
            platform = platform,
        )
        MainDialog.ExplainBadges -> ExplainBadgesDialog(onDismissRequest = mainViewModel::dismissDialog)
        MainDialog.SwitchToAdb -> SwitchToAdbDialog(
            onDismiss = mainViewModel::dismissDialog,
            onSwitch = mainViewModel::switchToAdb,
        )
        is MainDialog.AdbConnect -> AdbConnectDialog(
            host = dialog.host,
            port = dialog.port,
            isConnecting = dialog.isConnecting,
            error = dialog.error,
            nearby = dialog.nearby,
            isSearching = dialog.isSearching,
            saved = dialog.saved,
            isConnected = handler.backend == PrivilegeBackend.ADB && handler.isAuthorized,
            onConnect = mainViewModel::connectAdb,
            onSearch = mainViewModel::discoverNearby,
            onRemoveSaved = mainViewModel::removeSavedDevice,
            onOpenShell = onOpenShell,
            onDismiss = mainViewModel::dismissDialog,
        )
        is MainDialog.TvProfilePicker -> TvProfilePickerDialog(
            profiles = dialog.profiles,
            detected = dialog.detected,
            catalogError = dialog.catalogError,
            brandHint = dialog.brandHint,
            onSelect = mainViewModel::selectTvProfile,
            onRetry = mainViewModel::openTvProfilePicker,
            onDismiss = mainViewModel::dismissDialog,
        )
        is MainDialog.TvClean -> TvCleanDialog(
            plan = dialog.plan,
            onApply = { ids, uninstall -> mainViewModel.applyTvClean(ids, uninstall) },
            onOpenProfile = mainViewModel::openTvPlan,
            onDismiss = mainViewModel::dismissDialog,
        )
        is MainDialog.TvPlan -> TvPlanDialog(
            plan = dialog,
            onApply = mainViewModel::applyTvPlan,
            onChooseProfile = mainViewModel::openTvProfilePicker,
            onDismiss = mainViewModel::dismissDialog,
        )
        is MainDialog.DeviceChooser -> DeviceChooserDialog(
            devices = dialog.devices,
            isLoading = dialog.isLoading,
            discovery = handler.deviceDiscovery,
            connectionSupported = handler.connectionSupported,
            onRefresh = mainViewModel::refreshDevices,
            onSystemPick = mainViewModel::pickSystemDevice,
            onSelect = mainViewModel::selectDevice,
            onDismiss = mainViewModel::dismissDialog,
        )
    }
}

/** Offers to switch to the ADB backend, the only one that reaches other devices. */
@Composable
private fun SwitchToAdbDialog(onDismiss: () -> Unit, onSwitch: () -> Unit) {
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.adb_switch_backend_title),
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
            Button(onClick = onSwitch) {
                Icon(Icons.Default.WifiTethering, contentDescription = null)
                Text(
                    text = stringResource(Res.string.adb_switch_backend_action),
                    modifier = Modifier.padding(start = 8.dp),
                )
            }
        },
    ) {
        Text(
            text = stringResource(Res.string.adb_switch_backend_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
