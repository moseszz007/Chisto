package io.github.samolego.canta.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.app.Filter
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.clear_selected_apps
import io.github.samolego.canta.generated.resources.deselect_all
import io.github.samolego.canta.generated.resources.filter_any
import io.github.samolego.canta.generated.resources.filter_expert
import io.github.samolego.canta.generated.resources.filter_recommended
import io.github.samolego.canta.generated.resources.loading_apps
import io.github.samolego.canta.generated.resources.loading_badges
import io.github.samolego.canta.generated.resources.no_apps_found
import io.github.samolego.canta.generated.resources.num_selected_apps
import io.github.samolego.canta.generated.resources.select_all
import io.github.samolego.canta.generated.resources.selected_apps
import io.github.samolego.canta.generated.resources.uninstall
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.ui.dialog.AppInfoDialog
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel

/** Space below the last row so the FAB never covers it. */
private val FAB_CLEARANCE = 96.dp

/** Narrowest app tile; wider windows get more columns. */
private val MIN_TILE_WIDTH = 360.dp

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppList(
    appType: AppsType = AppsType.INSTALLED,
    appListModel: AppListViewModel,
    settingsViewModel: SettingsViewModel,
    platform: CantaPlatform,
    handler: CantaHandler,
    enableSelectAll: Boolean = false,
    onUninstallSelected: () -> Unit = {},
) {
    val density = LocalDensity.current
    val windowWidth = with(density) { LocalWindowInfo.current.containerSize.width.toDp() }
    val isAndroidTV = platform.isTv || windowWidth > 1000.dp
    
    var showAppDialog by remember { mutableStateOf<AppInfo?>(null) }

    val appList by remember { derivedStateOf { appListModel.appList.filter(appType::matches) } }
    val selectedAppList by remember { derivedStateOf { appListModel.selectedAppsSorted.filter(appType::matches) } }
    val allowUnsafeUninstalls by settingsViewModel.allowUnsafeUninstalls.collectAsStateWithLifecycle()

    val firstTileFocus = remember { FocusRequester() }
    var hasRequestedInitialFocus by remember { mutableStateOf(false) }
    LaunchedEffect(appList.isNotEmpty()) {
        if (appList.isNotEmpty() && !hasRequestedInitialFocus) {
            hasRequestedInitialFocus = true
            runCatching { firstTileFocus.requestFocus() }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(),
    ) {
        if (showAppDialog != null) {
            AppInfoDialog(
                appInfo = showAppDialog!!,
                platform = platform,
                handler = handler,
                onDismiss = { showAppDialog = null },
            )
        }

        if (appListModel.isLoading) {
            LoadingAppsInfo()
        } else {
            if (appListModel.isLoadingBadges) {
                LoadingBadgesIndicator()
            }
            
            // Derived from the selection, and scoped to the visible apps, so it
            // stays in sync and never clears selections on the other tab.
            // Select-all never picks apps the UI marks unsafe unless the user allowed it.
            val selectablePackages = appList
                .filter { it.badgeInfo != AppBadgeInfo.UNSAFE || allowUnsafeUninstalls }
                .map { it.packageName }

            val allSelected = selectablePackages.isNotEmpty() &&
                selectablePackages.all { it in appListModel.selectedApps }

            fun setAllSelected(selectAll: Boolean) {
                if (selectAll) {
                    appListModel.selectedApps.addAll(selectablePackages)
                } else {
                    selectablePackages.forEach { appListModel.selectedApps.remove(it) }
                }
            }

            if (isAndroidTV) {
                QuickFiltersRow(
                    appListModel = appListModel,
                    checked = allSelected,
                    onSelectAll = ::setAllSelected,
                )
            } else if (selectablePackages.isNotEmpty()) {
                SelectAllRow(checked = allSelected, onCheckedChange = ::setAllSelected)
            }
            
            if (selectedAppList.isNotEmpty()) {
                Dropdown(
                    title = stringResource(Res.string.selected_apps),
                    subtitle = pluralStringResource(
                        Res.plurals.num_selected_apps,
                        selectedAppList.size,
                        selectedAppList.size
                    ),
                    modifier = Modifier.padding(8.dp),
                    backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                    content = {
                        LazyColumn {
                            item {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(all = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    if (appType == AppsType.INSTALLED) {
                                        Button(
                                            onClick = onUninstallSelected,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                            ),
                                        ) {
                                            Text(stringResource(Res.string.uninstall))
                                        }
                                    }
                                    Button(
                                        onClick = {
                                            selectedAppList.forEach { appListModel.selectedApps.remove(it.packageName) }
                                        }
                                    ) {
                                        Text(
                                            pluralStringResource(
                                                Res.plurals.clear_selected_apps,
                                                selectedAppList.size,
                                                selectedAppList.size
                                            )
                                        )
                                    }
                                }
                            }
                            items(selectedAppList) { appInfo ->
                                Box(
                                    modifier = Modifier.padding(vertical = 2.dp).padding(horizontal = 16.dp)
                                ) {
                                    SelectedAppTile(
                                        appInfo = appInfo,
                                        onCheckChanged = {
                                            appListModel.selectedApps.remove(appInfo.packageName)
                                        },
                                        onShowDialog = { showAppDialog = appInfo },
                                    )
                                }
                            }
                            item {
                                Spacer(modifier = Modifier.height(FAB_CLEARANCE))
                            }
                        }
                    }
                )
            }

            if (appList.isNotEmpty()) {
                // Adaptive columns: single column on phone portrait, multiple
                // tiles per row on tablets, desktop and wide browser windows.
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = MIN_TILE_WIDTH),
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = WindowInsets.safeDrawing.asPaddingValues(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(appList, key = { _, app -> app.packageName }) { index, appInfo ->
                        AppTile(
                            modifier = Modifier
                                .padding(vertical = 2.dp)
                                .then(
                                    if (index == 0) Modifier.focusRequester(firstTileFocus) else Modifier
                                ),
                            appInfo = appInfo,
                            isSelected =
                                appListModel.selectedApps.contains(appInfo.packageName),
                            enabled = appInfo.badgeInfo != AppBadgeInfo.UNSAFE || allowUnsafeUninstalls,
                            isCanta = appInfo.packageName == platform.selfPackageName,
                            onCheckChanged = { checked ->
                                if (checked) {
                                    appListModel.selectedApps.add(appInfo.packageName)
                                } else {
                                    appListModel.selectedApps.remove(appInfo.packageName)
                                }
                            },
                            onShowDialog = { showAppDialog = appInfo }
                        )
                    }
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Spacer(modifier = Modifier.height(FAB_CLEARANCE))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            Icons.Default.SearchOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(48.dp),
                        )
                        Text(stringResource(Res.string.no_apps_found))
                    }
                }
            }
        }
    }
}

@Composable
fun QuickFiltersRow(
    appListModel: AppListViewModel,
    checked: Boolean,
    onSelectAll: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Быстрый фильтр "Рекомендуемые"
        QuickFilterButton(
            text = stringResource(Res.string.filter_recommended),
            isSelected = appListModel.selectedFilter.badgeInfo == AppBadgeInfo.RECOMMENDED,
            onClick = {
                appListModel.selectedFilter = Filter.fromBadgeInfo(AppBadgeInfo.RECOMMENDED)
            }
        )
        
        // Быстрый фильтр "Экспертные"
        QuickFilterButton(
            text = stringResource(Res.string.filter_expert),
            isSelected = appListModel.selectedFilter.badgeInfo == AppBadgeInfo.EXPERT,
            onClick = {
                appListModel.selectedFilter = Filter.fromBadgeInfo(AppBadgeInfo.EXPERT)
            }
        )
        
        // Быстрый фильтр "Все"
        QuickFilterButton(
            text = stringResource(Res.string.filter_any),
            isSelected = appListModel.selectedFilter == Filter.any,
            onClick = {
                appListModel.selectedFilter = Filter.any
            }
        )

        // Кнопка "Выбрать все" / "Снять выбор" — справа от быстрых фильтров.
        SelectAllButton(
            checked = checked,
            onToggle = { onSelectAll(!checked) },
        )
    }
}

/** Checkbox version of "Select all" for phones/tablets. */
@Composable
fun SelectAllRow(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Checkbox(checked = checked, onCheckedChange = onCheckedChange)
        Text(
            text = stringResource(Res.string.select_all),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(start = 8.dp),
        )
    }
}

@Composable
fun QuickFilterButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp)
    val modifier = Modifier
        .height(56.dp)
        .padding(horizontal = 4.dp)

    if (isSelected) {
        Button(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
        ) {
            Text(text = text, style = MaterialTheme.typography.titleMedium)
        }
    } else {
        androidx.compose.material3.OutlinedButton(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
        ) {
            Text(text = text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

@Composable
fun LoadingBadgesIndicator() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        CircularProgressIndicator(
            modifier = Modifier.size(32.dp),
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(stringResource(Res.string.loading_badges))
    }
}

@Composable
fun SelectAllButton(
    checked: Boolean,
    onToggle: () -> Unit,
) {
    var isFocused by remember { mutableStateOf(false) }

    Button(
        onClick = onToggle,
        modifier = Modifier
            .onFocusChanged { isFocused = it.isFocused }
            .then(if (isFocused) Modifier.scale(1.1f) else Modifier)
            .then(if (isFocused) Modifier.border(BorderStroke(3.dp, MaterialTheme.colorScheme.primary), androidx.compose.foundation.shape.RoundedCornerShape(8.dp)) else Modifier)
            .height(56.dp)
            .padding(horizontal = 4.dp),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
    ) {
        Text(
            text = if (checked) stringResource(Res.string.deselect_all) else stringResource(Res.string.select_all),
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
fun LoadingAppsInfo() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .fillMaxHeight(), contentAlignment = Alignment.Center
    ) {
        Column {
            CircularProgressIndicator(
                modifier = Modifier
                    .size(48.dp)
                    .align(Alignment.CenterHorizontally),
            )
            Spacer(modifier = Modifier.size(16.dp))
            Text(stringResource(Res.string.loading_apps))
        }
    }
}
