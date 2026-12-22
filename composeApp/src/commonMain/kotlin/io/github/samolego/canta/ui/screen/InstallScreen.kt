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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samolego.canta.data.install.ApkEntry
import io.github.samolego.canta.data.install.ApkInstallResult
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.app_size
import io.github.samolego.canta.generated.resources.cancel
import io.github.samolego.canta.generated.resources.delete
import io.github.samolego.canta.generated.resources.install_apks_add
import io.github.samolego.canta.generated.resources.install_apks_clear
import io.github.samolego.canta.generated.resources.install_apks_create
import io.github.samolego.canta.generated.resources.install_apks_default_set
import io.github.samolego.canta.generated.resources.install_apks_delete_set
import io.github.samolego.canta.generated.resources.install_apks_delete_set_question
import io.github.samolego.canta.generated.resources.install_apks_downgrade
import io.github.samolego.canta.generated.resources.install_apks_empty
import io.github.samolego.canta.generated.resources.install_apks_grant
import io.github.samolego.canta.generated.resources.install_apks_hint
import io.github.samolego.canta.generated.resources.install_apks_install
import io.github.samolego.canta.generated.resources.install_apks_installing
import io.github.samolego.canta.generated.resources.install_apks_new_set
import io.github.samolego.canta.generated.resources.install_apks_options
import io.github.samolego.canta.generated.resources.install_apks_remove
import io.github.samolego.canta.generated.resources.install_apks_rename_set
import io.github.samolego.canta.generated.resources.install_apks_replace
import io.github.samolego.canta.generated.resources.install_apks_requires_adb
import io.github.samolego.canta.generated.resources.install_apks_result_fail
import io.github.samolego.canta.generated.resources.install_apks_result_ok
import io.github.samolego.canta.generated.resources.install_apks_set_name
import io.github.samolego.canta.generated.resources.install_apks_set_name_hint
import io.github.samolego.canta.generated.resources.install_apks_set_summary
import io.github.samolego.canta.generated.resources.install_apks_summary
import io.github.samolego.canta.generated.resources.install_apks_title
import io.github.samolego.canta.generated.resources.save
import io.github.samolego.canta.ui.component.CheckboxRow
import io.github.samolego.canta.ui.component.ExpandIcon
import io.github.samolego.canta.ui.component.ScreenTopBar
import io.github.samolego.canta.ui.component.SettingsItem
import io.github.samolego.canta.ui.viewmodel.InstallViewModel
import io.github.samolego.canta.util.formatFileSize
import org.jetbrains.compose.resources.stringResource

/** Named APK sets, installed on the connected TV/box with one tap. */
@Composable
fun InstallScreen(
    viewModel: InstallViewModel,
    onNavigateBack: () -> Unit,
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val active = state.active
    val entries = active?.entries.orEmpty()
    val installing = viewModel.installing
    val results = viewModel.results
    val supportsInstall = viewModel.canInstall

    val defaultSetName = stringResource(Res.string.install_apks_default_set)
    val activeName = active?.name?.takeIf { it.isNotBlank() } ?: defaultSetName
    val totalSize = entries.sumOf { it.size }

    var menuOpen by remember { mutableStateOf(false) }
    var nameDialog by remember { mutableStateOf<SetNameDialog?>(null) }
    var deleteDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            ScreenTopBar(
                onNavigateBack = onNavigateBack,
                title = { Text(stringResource(Res.string.install_apks_title)) },
            )
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Text(
                    text = stringResource(Res.string.install_apks_hint),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }

            item {
                Box {
                    Card(modifier = Modifier.fillMaxWidth()) {
                        SettingsItem(
                            title = activeName,
                            description = stringResource(
                                Res.string.install_apks_set_summary,
                                entries.size,
                                formatFileSize(totalSize),
                            ),
                            icon = Icons.Default.Inventory2,
                            onClick = { menuOpen = true },
                            trailing = { ExpandIcon(menuOpen) },
                        )
                    }
                    DropdownMenu(
                        expanded = menuOpen,
                        onDismissRequest = { menuOpen = false },
                        modifier = Modifier.widthIn(min = 220.dp),
                    ) {
                        state.sets.forEach { set ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = set.name.ifBlank { defaultSetName },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                                leadingIcon = {
                                    if (set.id == active?.id) {
                                        Icon(Icons.Default.Check, contentDescription = null)
                                    } else {
                                        Spacer(Modifier.size(24.dp))
                                    }
                                },
                                onClick = {
                                    viewModel.selectSet(set.id)
                                    menuOpen = false
                                },
                            )
                        }
                        if (state.sets.isNotEmpty()) HorizontalDivider()
                        DropdownMenuItem(
                            text = { Text(stringResource(Res.string.install_apks_new_set)) },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                            onClick = {
                                nameDialog = SetNameDialog(renaming = false, initial = "")
                                menuOpen = false
                            },
                        )
                        if (active != null) {
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.install_apks_rename_set)) },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    nameDialog = SetNameDialog(renaming = true, initial = active.name)
                                    menuOpen = false
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(Res.string.install_apks_delete_set)) },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null) },
                                onClick = {
                                    deleteDialog = true
                                    menuOpen = false
                                },
                            )
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = viewModel::pickApks, enabled = !installing) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(stringResource(Res.string.install_apks_add))
                    }
                    OutlinedButton(
                        onClick = viewModel::clearActive,
                        enabled = entries.isNotEmpty() && !installing,
                    ) {
                        Text(stringResource(Res.string.install_apks_clear))
                    }
                }
            }

            if (!supportsInstall) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(Res.string.install_apks_requires_adb),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }

            if (entries.isEmpty()) {
                item {
                    Text(
                        text = stringResource(Res.string.install_apks_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                items(entries, key = { it.id }) { entry ->
                    ApkEntryCard(
                        entry = entry,
                        enabled = !installing,
                        onRemove = { viewModel.remove(entry) },
                    )
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(Res.string.install_apks_options),
                            style = MaterialTheme.typography.titleSmall,
                        )
                        CheckboxRow(
                            checked = viewModel.options.replace,
                            onCheckedChange = viewModel::setReplace,
                            label = stringResource(Res.string.install_apks_replace),
                            enabled = !installing,
                        )
                        CheckboxRow(
                            checked = viewModel.options.grantPermissions,
                            onCheckedChange = viewModel::setGrantPermissions,
                            label = stringResource(Res.string.install_apks_grant),
                            enabled = !installing,
                        )
                        CheckboxRow(
                            checked = viewModel.options.allowDowngrade,
                            onCheckedChange = viewModel::setAllowDowngrade,
                            label = stringResource(Res.string.install_apks_downgrade),
                            enabled = !installing,
                        )
                    }
                }

                item {
                    Button(
                        onClick = viewModel::installAll,
                        enabled = supportsInstall && !installing,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        if (installing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Default.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (installing) {
                                stringResource(Res.string.install_apks_installing)
                            } else {
                                stringResource(Res.string.install_apks_install, entries.size)
                            }
                        )
                    }
                }
            }

            if (results.isNotEmpty()) {
                item {
                    val installed = results.count { it.success }
                    Text(
                        text = stringResource(
                            Res.string.install_apks_summary,
                            installed,
                            results.size - installed,
                        ),
                        style = MaterialTheme.typography.titleMedium,
                    )
                }
                items(results, key = { "result-${it.entry.id}" }) { result ->
                    InstallResultRow(result)
                }
            }
        }
    }

    nameDialog?.let { dialog ->
        SetNameDialogContent(
            renaming = dialog.renaming,
            initial = dialog.initial,
            onDismiss = { nameDialog = null },
            onConfirm = { name ->
                if (dialog.renaming) viewModel.renameActive(name) else viewModel.createSet(name)
                nameDialog = null
            },
        )
    }

    if (deleteDialog) {
        AlertDialog(
            onDismissRequest = { deleteDialog = false },
            title = { Text(stringResource(Res.string.install_apks_delete_set)) },
            text = { Text(stringResource(Res.string.install_apks_delete_set_question)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteActive()
                    deleteDialog = false
                }) {
                    Text(stringResource(Res.string.delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteDialog = false }) {
                    Text(stringResource(Res.string.cancel))
                }
            },
        )
    }
}

private data class SetNameDialog(val renaming: Boolean, val initial: String)

@Composable
private fun SetNameDialogContent(
    renaming: Boolean,
    initial: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var value by remember(initial) { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (renaming) Res.string.install_apks_rename_set
                    else Res.string.install_apks_new_set
                )
            )
        },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                singleLine = true,
                label = { Text(stringResource(Res.string.install_apks_set_name)) },
                placeholder = { Text(stringResource(Res.string.install_apks_set_name_hint)) },
                modifier = Modifier.fillMaxWidth(),
            )
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(value.trim()) },
                enabled = value.isNotBlank(),
            ) {
                Text(
                    stringResource(
                        if (renaming) Res.string.save else Res.string.install_apks_create
                    )
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.cancel))
            }
        },
    )
}

@Composable
private fun ApkEntryCard(
    entry: ApkEntry,
    enabled: Boolean,
    onRemove: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                Icons.Default.InstallMobile,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.bodyLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(Res.string.app_size, formatFileSize(entry.size)),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onRemove, enabled = enabled) {
                Icon(
                    Icons.Default.Delete,
                    contentDescription = stringResource(Res.string.install_apks_remove),
                )
            }
        }
    }
}

@Composable
private fun InstallResultRow(result: ApkInstallResult) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = if (result.success) Icons.Default.CheckCircle else Icons.Default.Error,
            contentDescription = null,
            tint = if (result.success) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = result.entry.name,
                style = MaterialTheme.typography.bodyMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = if (result.success) {
                    stringResource(Res.string.install_apks_result_ok)
                } else {
                    result.message.ifBlank { stringResource(Res.string.install_apks_result_fail) }
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (result.success) {
                    MaterialTheme.colorScheme.onSurfaceVariant
                } else {
                    MaterialTheme.colorScheme.error
                },
            )
        }
    }
}
