package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Update
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samolego.canta.BuildInfo
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.DeviceUser
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.data.restore.RestoreAction
import io.github.samolego.canta.data.restore.RestorePoint
import io.github.samolego.canta.ui.theme.CantaColors
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_switch_device
import io.github.samolego.canta.generated.resources.adb_switch_device_description
import io.github.samolego.canta.generated.resources.advanced_settings
import io.github.samolego.canta.generated.resources.allow_unsafe_selections
import io.github.samolego.canta.generated.resources.allow_unsafe_uninstalls_description
import io.github.samolego.canta.generated.resources.app_version
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.auto_update_bloat_list
import io.github.samolego.canta.generated.resources.auto_update_bloat_list_description
import io.github.samolego.canta.generated.resources.backend_adb
import io.github.samolego.canta.generated.resources.backend_root
import io.github.samolego.canta.generated.resources.backend_restart_notice
import io.github.samolego.canta.generated.resources.backend_shizuku
import io.github.samolego.canta.generated.resources.bloat_list_url
import io.github.samolego.canta.generated.resources.bloat_list_url_description
import io.github.samolego.canta.generated.resources.click_to_expand
import io.github.samolego.canta.generated.resources.commits_url
import io.github.samolego.canta.generated.resources.commits_url_description
import io.github.samolego.canta.generated.resources.confirm_uninstall
import io.github.samolego.canta.generated.resources.confirm_uninstall_description
import io.github.samolego.canta.generated.resources.device_connection_current
import io.github.samolego.canta.generated.resources.device_user
import io.github.samolego.canta.generated.resources.device_user_description
import io.github.samolego.canta.generated.resources.devices
import io.github.samolego.canta.generated.resources.hide_success_dialog
import io.github.samolego.canta.generated.resources.hide_success_dialog_description
import io.github.samolego.canta.generated.resources.privilege_backend
import io.github.samolego.canta.generated.resources.privilege_backend_description
import io.github.samolego.canta.generated.resources.require_auth_setting
import io.github.samolego.canta.generated.resources.require_auth_setting_desc
import io.github.samolego.canta.generated.resources.restore_point
import io.github.samolego.canta.generated.resources.restore_point_disabled
import io.github.samolego.canta.generated.resources.restore_point_uninstalled
import io.github.samolego.canta.generated.resources.section_apps
import io.github.samolego.canta.generated.resources.section_connection
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.undo
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.IconClickButton
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.component.SettingsTextItem
import io.github.samolego.canta.ui.component.SwitchSettingsItem
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

@Composable
fun SettingsScreen(
    platform: CantaPlatform,
    onNavigateBack: () -> Unit,
    settingsViewModel: SettingsViewModel,
    onVersionTap: () -> Unit,
    deviceUsers: List<DeviceUser> = emptyList(),
    selectedUserId: Int? = null,
    onUserSelected: (Int) -> Unit = {},
    restorePoint: RestorePoint? = null,
    onUndoLastAction: () -> Unit = {},
    onOpenDevicePanel: (() -> Unit)? = null,
) {
    val autoUpdateBloatList by settingsViewModel.autoUpdateBloatList.collectAsStateWithLifecycle()
    val confirmBeforeUninstall by settingsViewModel.confirmBeforeUninstall.collectAsStateWithLifecycle()
    val allowUnsafe by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()
    val hideSuccessDialog by settingsViewModel.hideSuccessDialog.collectAsStateWithLifecycle()
    val authEnabled by settingsViewModel.authEnabled.collectAsStateWithLifecycle()
    val bloatListUrl by settingsViewModel.bloatListUrl.collectAsStateWithLifecycle()
    val commitsUrl by settingsViewModel.commitsUrl.collectAsStateWithLifecycle()
    val backend by settingsViewModel.backend.collectAsStateWithLifecycle()
    val adbHost by settingsViewModel.adbHost.collectAsStateWithLifecycle()
    val adbPort by settingsViewModel.adbPort.collectAsStateWithLifecycle()
    var advancedSettingsExpanded by rememberSaveable { mutableStateOf(false) }
    val authRequiredTitle = stringResource(Res.string.auth_required)
    val authRequiredSubtitle = stringResource(Res.string.auth_required_description)
    val backendRestartNotice = stringResource(Res.string.backend_restart_notice)
    val scope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            ScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = { Text(stringResource(Res.string.settings)) },
                actions = {
                    if (onOpenDevicePanel != null) {
                        IconClickButton(
                            onClick = onOpenDevicePanel,
                            icon = Icons.Default.Devices,
                            contentDescription = stringResource(Res.string.devices),
                        )
                    }
                },
            )
        },
        containerColor = Color.Transparent,
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = 24.dp)
        ) {
            if (platform.supportsBackendSelection) {
                SectionHeader(stringResource(Res.string.section_connection))
                SettingsCard {
                    BackendItem(
                        backend = backend,
                        onSelected = { newBackend ->
                            if (newBackend != backend) {
                                platform.showMessage(backendRestartNotice)
                                scope.launch {
                                    settingsViewModel.commitBackend(newBackend)
                                    platform.restartApp()
                                }
                            }
                        },
                    )
                    if (onOpenDevicePanel != null) {
                        ItemDivider()
                        SettingsItem(
                            title = stringResource(Res.string.adb_switch_device),
                            description = if (backend == PrivilegeBackend.ADB && adbHost.isNotBlank()) {
                                "${stringResource(Res.string.device_connection_current)}: ${adbHost.trim()}:${adbPort}"
                            } else {
                                stringResource(Res.string.adb_switch_device_description)
                            },
                            icon = Icons.Default.Devices,
                            onClick = onOpenDevicePanel,
                            trailing = {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            },
                        )
                    }
                    if (deviceUsers.size > 1) {
                        ItemDivider()
                        DeviceUserItem(deviceUsers, selectedUserId, onUserSelected)
                    }
                }
            }

            SectionHeader(stringResource(Res.string.section_apps))
            SettingsCard {
                SwitchSettingsItem(
                    title = stringResource(Res.string.auto_update_bloat_list),
                    description = stringResource(Res.string.auto_update_bloat_list_description),
                    icon = Icons.Default.Update,
                    checked = autoUpdateBloatList,
                    onCheckedChange = settingsViewModel::saveAutoUpdateBloatList,
                )
                ItemDivider()
                SwitchSettingsItem(
                    title = stringResource(Res.string.confirm_uninstall),
                    description = stringResource(Res.string.confirm_uninstall_description),
                    icon = Icons.Default.Delete,
                    checked = confirmBeforeUninstall,
                    onCheckedChange = settingsViewModel::saveConfirmBeforeUninstall,
                )
                if (restorePoint != null) {
                    ItemDivider()
                    SettingsItem(
                        title = stringResource(Res.string.restore_point),
                        description = when (restorePoint.action) {
                            RestoreAction.DISABLE -> stringResource(
                                Res.string.restore_point_disabled,
                                restorePoint.packageNames.size,
                            )
                            RestoreAction.UNINSTALL -> stringResource(
                                Res.string.restore_point_uninstalled,
                                restorePoint.packageNames.size,
                            )
                        },
                        icon = Icons.AutoMirrored.Filled.Undo,
                        trailing = {
                            TextButton(onClick = onUndoLastAction) {
                                Text(stringResource(Res.string.undo))
                            }
                        },
                    )
                }
                ItemDivider()
                SwitchSettingsItem(
                    title = stringResource(Res.string.hide_success_dialog),
                    description = stringResource(Res.string.hide_success_dialog_description),
                    icon = Icons.AutoMirrored.Default.Message,
                    checked = hideSuccessDialog,
                    onCheckedChange = settingsViewModel::saveHideSuccessDialog,
                )
                ItemDivider()
                SwitchSettingsItem(
                    title = stringResource(Res.string.require_auth_setting),
                    description = stringResource(Res.string.require_auth_setting_desc),
                    icon = Icons.Default.Lock,
                    checked = authEnabled,
                    onCheckedChange = { enabled ->
                        platform.requireBiometric(title = authRequiredTitle, subtitle = authRequiredSubtitle) {
                            settingsViewModel.saveAuthEnabled(enabled)
                        }
                    },
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            SettingsCard {
                SettingsItem(
                    title = stringResource(Res.string.advanced_settings),
                    description = stringResource(Res.string.click_to_expand),
                    icon = Icons.Default.Settings,
                    onClick = { advancedSettingsExpanded = !advancedSettingsExpanded },
                    trailing = { ExpandIcon(advancedSettingsExpanded) },
                )

                AnimatedVisibility(
                    visible = advancedSettingsExpanded,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    Column {
                        ItemDivider()
                        SwitchSettingsItem(
                            title = stringResource(Res.string.allow_unsafe_selections),
                            description = stringResource(Res.string.allow_unsafe_uninstalls_description),
                            icon = Icons.Default.Close,
                            checked = allowUnsafe,
                            onCheckedChange = settingsViewModel::saveAllowUnsafeUninstalls,
                        )
                        ItemDivider()
                        SettingsTextItem(
                            title = stringResource(Res.string.bloat_list_url),
                            description = stringResource(Res.string.bloat_list_url_description),
                            icon = Icons.Default.Link,
                            keyboardType = KeyboardType.Uri,
                            storedValue = bloatListUrl,
                            onCommit = settingsViewModel::saveBloatListUrl,
                        )
                        ItemDivider()
                        SettingsTextItem(
                            title = stringResource(Res.string.commits_url),
                            description = stringResource(Res.string.commits_url_description),
                            icon = Icons.Default.Link,
                            keyboardType = KeyboardType.Uri,
                            storedValue = commitsUrl,
                            onCommit = settingsViewModel::saveCommitsUrl,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = stringResource(Res.string.app_version, BuildInfo.VERSION_NAME),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.clickable(onClick = onVersionTap)
                )
            }
        }
    }
}

/** A small section label that keeps the settings list scannable. */
@Composable
private fun SectionHeader(text: String) {
    Row(
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .background(CantaColors.Teal, RoundedCornerShape(2.dp)),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 1.4.sp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** A rounded, bordered group of settings rows. */
@Composable
private fun SettingsCard(content: @Composable ColumnScope.() -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
        shape = MaterialTheme.shapes.large,
        color = CantaColors.Card.copy(alpha = 0.86f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, CantaColors.CardBorder),
        tonalElevation = 0.dp,
    ) {
        Column(content = content)
    }
}

/** A subtle divider aligned with row text, not with the row icon. */
@Composable
private fun ItemDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 56.dp, end = 16.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
    )
}

/** The "privilege backend" row: the current backend, with a dropdown to switch. */
@Composable
private fun BackendItem(backend: PrivilegeBackend, onSelected: (PrivilegeBackend) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    SettingsItem(
        title = stringResource(Res.string.privilege_backend),
        description = stringResource(Res.string.privilege_backend_description),
        icon = Icons.Default.Security,
        onClick = { expanded = true },
        trailing = {
            Text(
                text = backendLabel(backend),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 140.dp),
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                PrivilegeBackend.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(backendLabel(option)) },
                        onClick = {
                            expanded = false
                            onSelected(option)
                        },
                    )
                }
            }
        },
    )
}

/** The display name of a [PrivilegeBackend]. */
@Composable
private fun backendLabel(backend: PrivilegeBackend): String = stringResource(
    when (backend) {
        PrivilegeBackend.SHIZUKU -> Res.string.backend_shizuku
        PrivilegeBackend.ROOT -> Res.string.backend_root
        PrivilegeBackend.ADB -> Res.string.backend_adb
    }
)

/** The "device user" row: the selected user, with a dropdown to switch to another one. */
@Composable
private fun DeviceUserItem(users: List<DeviceUser>, selectedId: Int?, onSelected: (Int) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    SettingsItem(
        title = stringResource(Res.string.device_user),
        description = stringResource(Res.string.device_user_description),
        icon = Icons.Default.AccountCircle,
        onClick = { expanded = true },
        trailing = {
            Text(
                text = users.firstOrNull { it.id == selectedId }?.label().orEmpty(),
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.widthIn(max = 160.dp),
            )
            DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                users.forEach { user ->
                    DropdownMenuItem(
                        text = { Text(user.label()) },
                        onClick = {
                            expanded = false
                            if (user.id != selectedId) onSelected(user.id)
                        },
                    )
                }
            }
        },
    )
}

/** "Name (id)", or just the id when the user has no name. */
private fun DeviceUser.label() = if (name.isBlank()) "$id" else "$name ($id)"
