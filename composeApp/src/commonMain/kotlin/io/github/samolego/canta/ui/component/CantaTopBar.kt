package io.github.samolego.canta.ui.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.FilterAlt
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.app_subtitle
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.generated.resources.clear_search
import io.github.samolego.canta.generated.resources.devices
import io.github.samolego.canta.generated.resources.filter
import io.github.samolego.canta.generated.resources.more_options
import io.github.samolego.canta.generated.resources.search
import io.github.samolego.canta.generated.resources.search_apps
import io.github.samolego.canta.generated.resources.tools
import io.github.samolego.canta.ui.menu.FiltersMenu
import io.github.samolego.canta.ui.menu.MoreOptionsMenu
import io.github.samolego.canta.ui.viewmodel.AppListViewModel
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CantaTopBar(
    openBadgesInfoDialog: () -> Unit,
    onTvCleanup: () -> Unit,
    navigateToPage: (route: String) -> Unit,
    appListViewModel: AppListViewModel,
    showInstall: Boolean = false,
    onOpenDevices: (() -> Unit)? = null,
    showDeviceButton: Boolean = onOpenDevices != null,
    showTools: Boolean = false,
    onOpenTools: () -> Unit = {},
) {
    var showMoreOptionsMenu by remember { mutableStateOf(false) }
    var showFiltersMenu by remember { mutableStateOf(false) }
    var searchActive by remember { mutableStateOf(false) }
    val searchFocusRequester = remember { FocusRequester() }

    Column {
        TopAppBar(
            title = {
                Box(contentAlignment = Alignment.CenterStart, modifier = Modifier.fillMaxWidth()) {
                    Crossfade(targetState = searchActive, label = "topBarSearch") { active ->
                        if (active) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                IconClickButton(
                                    onClick = {
                                        searchActive = false
                                        appListViewModel.searchQuery = ""
                                    },
                                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = stringResource(Res.string.back),
                                )

                                TextField(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester),
                                    value = appListViewModel.searchQuery,
                                    onValueChange = { appListViewModel.searchQuery = it },
                                    placeholder = { Text(stringResource(Res.string.search_apps)) },
                                    singleLine = true,
                                    shape = MaterialTheme.shapes.large,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                    keyboardActions = KeyboardActions(onSearch = {}),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent,
                                        disabledIndicatorColor = Color.Transparent,
                                        errorIndicatorColor = Color.Transparent,
                                    ),
                                )
                            }

                            LaunchedEffect(active) {
                                searchFocusRequester.requestFocus()
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(38.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Eco,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = APP_NAME,
                                        style = MaterialTheme.typography.titleLarge,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = stringResource(Res.string.app_subtitle),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            },
            actions = {
                if (showDeviceButton && onOpenDevices != null) {
                    IconClickButton(
                        onClick = onOpenDevices,
                        icon = Icons.Default.Devices,
                        contentDescription = stringResource(Res.string.devices),
                    )
                }

                IconClickButton(
                    onClick = {
                        if (searchActive) {
                            appListViewModel.searchQuery = ""
                        } else {
                            searchActive = true
                        }
                    },
                    icon = if (searchActive) Icons.Default.Clear else Icons.Default.Search,
                    contentDescription = stringResource(
                        if (searchActive) Res.string.clear_search else Res.string.search
                    ),
                )

                if (showTools) {
                    IconClickButton(
                        onClick = onOpenTools,
                        icon = Icons.Default.SettingsRemote,
                        contentDescription = stringResource(Res.string.tools),
                    )
                }

                IconClickButton(
                    onClick = { showFiltersMenu = !showFiltersMenu },
                    icon = Icons.Default.FilterAlt,
                    contentDescription = stringResource(Res.string.filter),
                )

                IconClickButton(
                    onClick = { showMoreOptionsMenu = !showMoreOptionsMenu },
                    icon = Icons.Default.MoreVert,
                    contentDescription = stringResource(Res.string.more_options),
                )

                FiltersMenu(
                    showMenu = showFiltersMenu,
                    onDismiss = { showFiltersMenu = false },
                    appListViewModel = appListViewModel,
                )

                MoreOptionsMenu(
                    showMenu = showMoreOptionsMenu,
                    showBadgeInfoDialog = openBadgesInfoDialog,
                    onTvCleanup = onTvCleanup,
                    navigateToPage = navigateToPage,
                    showInstall = showInstall,
                    showShell = showTools,
                    onDismiss = { showMoreOptionsMenu = false },
                )
            },
            colors = TopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
                scrolledContainerColor = MaterialTheme.colorScheme.surface,
                navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                actionIconContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                subtitleContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
        )
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
    }
}
