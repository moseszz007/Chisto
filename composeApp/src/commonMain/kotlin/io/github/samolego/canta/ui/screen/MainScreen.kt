package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.disable
import io.github.samolego.canta.generated.resources.enable
import io.github.samolego.canta.generated.resources.reinstall
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.component.AppList
import io.github.samolego.canta.ui.component.CantaTopBar
import io.github.samolego.canta.ui.component.fab.PresetEditFAB
import io.github.samolego.canta.ui.dialog.AdbConnectDialog
import io.github.samolego.canta.ui.dialog.DeviceChooserDialog
import io.github.samolego.canta.ui.dialog.ExplainBadgesDialog
import io.github.samolego.canta.ui.dialog.NoWarrantyDialog
import io.github.samolego.canta.ui.dialog.PrivilegeSetupDialog
import io.github.samolego.canta.ui.dialog.SuccessDialog
import io.github.samolego.canta.ui.dialog.TvPlanDialog
import io.github.samolego.canta.ui.dialog.UninstallAppsDialog
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.MainDialog
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The app list screen: installed/uninstalled tabs, the action FAB and its dialogs. */
@Composable
fun MainScreen(
    handler: CantaHandler,
    platform: CantaPlatform,
    pagerState: PagerState,
    mainViewModel: MainViewModel,
    appListViewModel: AppListViewModel,
    settingsViewModel: SettingsViewModel,
    presetEditMode: Boolean,
    onPresetEditFinish: () -> Unit,
    navigateToPage: (route: String) -> Unit,
    closeApp: () -> Unit,
    enableSelectAll: Boolean,
) {
    // Pager state is hoisted to CantaNavigation so preset-applying knows the tab.
    val selectedAppsType = AppsType.entries[pagerState.currentPage]

    LaunchedEffect(pagerState) {
        // Filters and selection are per tab: reset them when the user switches
        // tabs. The first emission is skipped: returning from the Presets screen
        // recomposes MainScreen, and an applied preset populates the selection
        // just before that navigation.
        snapshotFlow { pagerState.currentPage }.drop(1).collect { page ->
            appListViewModel.selectedFilter = if (AppsType.entries[page] == AppsType.INSTALLED) {
                Filter.fromBadgeInfo(AppBadgeInfo.RECOMMENDED)
            } else {
                Filter.any
            }
            appListViewModel.selectedApps.clear()
        }
    }

    Scaffold(
        topBar = {
            CantaTopBar(
                openBadgesInfoDialog = mainViewModel::showBadgesExplanation,
                onTvCleanup = mainViewModel::openTvPlan,
                navigateToPage = navigateToPage,
                appListViewModel = appListViewModel,
                showInstall = handler.supportsApkInstall,
            )
        },
        floatingActionButton = {
            MainFab(
                visible = appListViewModel.selectedApps.isNotEmpty(),
                presetEditMode = presetEditMode,
                appsType = selectedAppsType,
                onPresetEditFinish = onPresetEditFinish,
                onClick = { mainViewModel.applyToSelected(selectedAppsType) },
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            AppsTabs(pagerState)
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) { page ->
                AppList(
                    appType = AppsType.entries[page],
                    appListModel = appListViewModel,
                    settingsViewModel = settingsViewModel,
                    platform = platform,
                    handler = handler,
                    enableSelectAll = enableSelectAll,
                    onUninstallSelected = { mainViewModel.uninstallSelected(AppsType.INSTALLED) },
                )
            }
        }
    }

    MainDialogs(handler, platform, mainViewModel, settingsViewModel, closeApp)
}

@Composable
private fun MainFab(
    visible: Boolean,
    presetEditMode: Boolean,
    appsType: AppsType,
    onPresetEditFinish: () -> Unit,
    onClick: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn() + scaleIn(),
        exit = fadeOut() + scaleOut()
    ) {
        if (presetEditMode) {
            PresetEditFAB(onPresetEditFinish = onPresetEditFinish)
            return@AnimatedVisibility
        }
        val icon = when (appsType) {
            AppsType.INSTALLED -> Icons.Default.Block
            AppsType.DISABLED -> Icons.Default.CheckCircle
            AppsType.UNINSTALLED -> Icons.Default.InstallMobile
        }
        val label = when (appsType) {
            AppsType.INSTALLED -> Res.string.disable
            AppsType.DISABLED -> Res.string.enable
            AppsType.UNINSTALLED -> Res.string.reinstall
        }
        val container = when (appsType) {
            AppsType.INSTALLED -> MaterialTheme.colorScheme.primaryContainer
            AppsType.DISABLED -> MaterialTheme.colorScheme.secondaryContainer
            AppsType.UNINSTALLED -> MaterialTheme.colorScheme.tertiaryContainer
        }
        val content = when (appsType) {
            AppsType.INSTALLED -> MaterialTheme.colorScheme.onPrimaryContainer
            AppsType.DISABLED -> MaterialTheme.colorScheme.onSecondaryContainer
            AppsType.UNINSTALLED -> MaterialTheme.colorScheme.onTertiaryContainer
        }
        ExtendedFloatingActionButton(
            onClick = onClick,
            text = { Text(stringResource(label), style = MaterialTheme.typography.titleSmall) },
            icon = { Icon(icon, contentDescription = null) },
            containerColor = container,
            contentColor = content,
            shape = MaterialTheme.shapes.large,
            modifier = Modifier.padding(20.dp).navigationBarsPadding(),
        )
    }
}

@Composable
private fun AppsTabs(pagerState: PagerState) {
    val coroutineScope = rememberCoroutineScope()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            AppsType.entries.forEach { tab ->
                val selected = pagerState.currentPage == tab.ordinal
                var focused by remember { mutableStateOf(false) }
                Surface(
                    onClick = {
                        coroutineScope.launch { pagerState.animateScrollToPage(tab.ordinal) }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .onFocusChanged { focused = it.isFocused }
                        .then(
                            if (focused) {
                                Modifier.border(
                                    2.dp,
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.shapes.medium,
                                )
                            } else {
                                Modifier
                            }
                        ),
                    shape = MaterialTheme.shapes.medium,
                    color = if (selected) {
                        MaterialTheme.colorScheme.surface
                    } else {
                        Color.Transparent
                    },
                    contentColor = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    tonalElevation = if (selected) 2.dp else 0.dp,
                    shadowElevation = if (selected) 1.dp else 0.dp,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(tab.label),
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

/** Renders [MainViewModel.dialog] (once, outside the pager) and the startup disclaimer. */
@Composable
private fun MainDialogs(
    handler: CantaHandler,
    platform: CantaPlatform,
    mainViewModel: MainViewModel,
    settingsViewModel: SettingsViewModel,
    closeApp: () -> Unit,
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
        is MainDialog.AdbConnect -> AdbConnectDialog(
            host = dialog.host,
            port = dialog.port,
            isConnecting = dialog.isConnecting,
            error = dialog.error,
            nearby = dialog.nearby,
            isSearching = dialog.isSearching,
            saved = dialog.saved,
            onConnect = mainViewModel::connectAdb,
            onSearch = mainViewModel::discoverNearby,
            onRemoveSaved = mainViewModel::removeSavedDevice,
            onDismiss = mainViewModel::dismissDialog,
        )
        is MainDialog.TvPlan -> TvPlanDialog(
            plan = dialog,
            onApply = mainViewModel::applyTvPlan,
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
