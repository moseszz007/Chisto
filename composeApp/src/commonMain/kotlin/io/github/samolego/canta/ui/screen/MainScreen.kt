package io.github.samolego.canta.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.app.Filter
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.disable
import io.github.samolego.canta.generated.resources.enable
import io.github.samolego.canta.generated.resources.reinstall
import io.github.samolego.canta.generated.resources.uninstall
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.component.AppList
import io.github.samolego.canta.ui.component.CantaTopBar
import io.github.samolego.canta.ui.component.fab.PresetEditFAB
import io.github.samolego.canta.ui.theme.CantaColors
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import io.github.samolego.canta.ui.viewmodel.MainViewModel
import io.github.samolego.canta.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource

/** The app list screen: installed/uninstalled tabs, the action FAB and the app list. */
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
    onOpenDevices: () -> Unit,
    onNavigateHome: () -> Unit,
    enableSelectAll: Boolean,
) {
    // Pager state is hoisted to CantaNavigation so preset-applying knows the tab.
    val selectedAppsType = AppsType.entries[pagerState.currentPage]

    LaunchedEffect(pagerState) {
        // Filters and selection are per tab: reset them when the user switches
        // tabs. The first emission is skipped: returning from the Presets screen
        // recomposes MainScreen, and an applied preset populates the selection
        // just before that navigation.
        snapshotFlow { pagerState.currentPage }.drop(1).collect {
            appListViewModel.selectedFilter = Filter.any
            appListViewModel.selectedApps.clear()
        }
    }

    Scaffold(
        topBar = {
            CantaTopBar(
                openBadgesInfoDialog = mainViewModel::showBadgesExplanation,
                onTvCleanup = mainViewModel::openTvClean,
                navigateToPage = navigateToPage,
                onOpenDevices = onOpenDevices,
                onHome = onNavigateHome,
                appListViewModel = appListViewModel,
                showInstall = handler.supportsApkInstall,
                showTools = handler.supportsTools,
            )
        },
        bottomBar = {
            SelectionActionBar(
                visible = appListViewModel.selectedApps.isNotEmpty() && !presetEditMode,
                appsType = selectedAppsType,
                onDisable = { mainViewModel.applyToSelected(AppsType.INSTALLED) },
                onUninstall = { mainViewModel.uninstallSelected(AppsType.INSTALLED) },
                onEnable = { mainViewModel.applyToSelected(AppsType.DISABLED) },
                onReinstall = { mainViewModel.applyToSelected(AppsType.UNINSTALLED) },
            )
        },
        floatingActionButton = {
            if (presetEditMode) {
                PresetEditFAB(onPresetEditFinish = onPresetEditFinish)
            }
        },
        containerColor = Color.Transparent,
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
                    onDisableSelected = { mainViewModel.applyToSelected(AppsType.INSTALLED) },
                    onUninstallSelected = { mainViewModel.uninstallSelected(AppsType.INSTALLED) },
                )
            }
        }
    }
}

@Composable
private fun SelectionActionBar(
    visible: Boolean,
    appsType: AppsType,
    onDisable: () -> Unit,
    onUninstall: () -> Unit,
    onEnable: () -> Unit,
    onReinstall: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
    ) {
        Surface(
            shape = MaterialTheme.shapes.extraLarge,
            color = CantaColors.CardHigh.copy(alpha = 0.95f),
            contentColor = MaterialTheme.colorScheme.onSurface,
            border = BorderStroke(1.dp, CantaColors.Teal.copy(alpha = 0.25f)),
            tonalElevation = 0.dp,
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .navigationBarsPadding(),
        ) {
            Row(
                modifier = Modifier.padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                when (appsType) {
                    AppsType.INSTALLED -> {
                        Button(
                            onClick = onDisable,
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Default.Block, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.disable))
                        }
                        Button(
                            onClick = onUninstall,
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                            ),
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.uninstall))
                        }
                    }

                    AppsType.DISABLED -> {
                        Button(
                            onClick = onEnable,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.enable))
                        }
                    }

                    AppsType.UNINSTALLED -> {
                        Button(
                            onClick = onReinstall,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Icon(Icons.Default.InstallMobile, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(stringResource(Res.string.reinstall))
                        }
                    }
                }
            }
        }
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
        color = CantaColors.Card.copy(alpha = 0.82f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, CantaColors.CardBorder),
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
                        CantaColors.Teal.copy(alpha = 0.16f)
                    } else {
                        Color.Transparent
                    },
                    border = if (selected) {
                        BorderStroke(1.dp, CantaColors.Teal.copy(alpha = 0.35f))
                    } else {
                        null
                    },
                    contentColor = if (selected) {
                        CantaColors.Teal
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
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
