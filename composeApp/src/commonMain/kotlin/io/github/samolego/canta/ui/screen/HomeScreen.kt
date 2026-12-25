package io.github.samolego.canta.ui.screen

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Bookmarks
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Devices
import androidx.compose.material.icons.filled.Eco
import androidx.compose.material.icons.filled.InstallMobile
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SettingsRemote
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.ui.theme.CantaColors
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_connected
import io.github.samolego.canta.generated.resources.app_subtitle
import io.github.samolego.canta.generated.resources.backend_adb
import io.github.samolego.canta.generated.resources.backend_root
import io.github.samolego.canta.generated.resources.backend_shizuku
import io.github.samolego.canta.generated.resources.devices
import io.github.samolego.canta.generated.resources.home_apps
import io.github.samolego.canta.generated.resources.home_apps_subtitle
import io.github.samolego.canta.generated.resources.home_change
import io.github.samolego.canta.generated.resources.home_connect
import io.github.samolego.canta.generated.resources.home_connection_subtitle
import io.github.samolego.canta.generated.resources.home_install_subtitle
import io.github.samolego.canta.generated.resources.home_logs_subtitle
import io.github.samolego.canta.generated.resources.home_need_connection
import io.github.samolego.canta.generated.resources.home_not_connected
import io.github.samolego.canta.generated.resources.home_presets_subtitle
import io.github.samolego.canta.generated.resources.home_section_main
import io.github.samolego.canta.generated.resources.home_section_more
import io.github.samolego.canta.generated.resources.home_settings_subtitle
import io.github.samolego.canta.generated.resources.home_terminal_subtitle
import io.github.samolego.canta.generated.resources.home_tools_subtitle
import io.github.samolego.canta.generated.resources.home_tv_subtitle
import io.github.samolego.canta.generated.resources.install_apks_menu
import io.github.samolego.canta.generated.resources.logs
import io.github.samolego.canta.generated.resources.presets
import io.github.samolego.canta.generated.resources.settings
import io.github.samolego.canta.generated.resources.shell_title
import io.github.samolego.canta.generated.resources.tools
import io.github.samolego.canta.generated.resources.tv_cleanup
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    handler: CantaHandler,
    appCount: Int,
    onOpenApps: () -> Unit,
    onOpenDevices: () -> Unit,
    onOpenTvCleanup: () -> Unit,
    onOpenTools: () -> Unit,
    onOpenShell: () -> Unit,
    onOpenPresets: () -> Unit,
    onOpenInstall: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenLogs: () -> Unit,
) {
    var connected by remember { mutableStateOf(handler.isAuthorized) }
    var deviceProps by remember { mutableStateOf<Map<String, String>>(emptyMap()) }

    LaunchedEffect(Unit) {
        while (true) {
            connected = handler.isAuthorized
            delay(1500)
        }
    }
    LaunchedEffect(connected) {
        deviceProps = if (connected) {
            runCatching { handler.deviceProperties() }.getOrDefault(emptyMap())
        } else {
            emptyMap()
        }
    }

    val backendLabel = when (handler.backend) {
        PrivilegeBackend.SHIZUKU -> stringResource(Res.string.backend_shizuku)
        PrivilegeBackend.ROOT -> stringResource(Res.string.backend_root)
        PrivilegeBackend.ADB -> stringResource(Res.string.backend_adb)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.linearGradient(listOf(CantaColors.Teal, CantaColors.Cyan)),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Default.Eco,
                                contentDescription = null,
                                tint = Color(0xFF06251F),
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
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
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onSurface,
                ),
            )
        },
        containerColor = Color.Transparent,
    ) { innerPadding ->
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 140.dp),
            modifier = Modifier.fillMaxSize().padding(innerPadding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                ConnectionCard(
                    connected = connected,
                    backendLabel = backendLabel,
                    deviceProps = deviceProps,
                    showChange = handler.backend == PrivilegeBackend.ADB,
                    onOpenDevices = onOpenDevices,
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(Res.string.home_section_main))
            }

            item {
                HomeTile(
                    title = stringResource(Res.string.home_apps),
                    subtitle = stringResource(Res.string.home_apps_subtitle, appCount),
                    icon = Icons.Default.Apps,
                    accent = CantaColors.Teal,
                    animationIndex = 0,
                    onClick = onOpenApps,
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.tv_cleanup),
                    subtitle = stringResource(Res.string.home_tv_subtitle),
                    icon = Icons.Default.CleaningServices,
                    accent = CantaColors.VioletSoft,
                    animationIndex = 1,
                    badge = if (connected) null else stringResource(Res.string.home_need_connection),
                    onClick = { if (connected) onOpenTvCleanup() else onOpenDevices() },
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.devices),
                    subtitle = stringResource(Res.string.home_connection_subtitle),
                    icon = Icons.Default.Devices,
                    accent = CantaColors.Blue,
                    animationIndex = 2,
                    onClick = onOpenDevices,
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.tools),
                    subtitle = stringResource(Res.string.home_tools_subtitle),
                    icon = Icons.Default.SettingsRemote,
                    accent = CantaColors.Amber,
                    animationIndex = 3,
                    badge = if (connected) null else stringResource(Res.string.home_need_connection),
                    onClick = { if (connected) onOpenTools() else onOpenDevices() },
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.shell_title),
                    subtitle = stringResource(Res.string.home_terminal_subtitle),
                    icon = Icons.Default.Terminal,
                    accent = CantaColors.Green,
                    animationIndex = 4,
                    badge = if (connected) null else stringResource(Res.string.home_need_connection),
                    onClick = { if (connected) onOpenShell() else onOpenDevices() },
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                SectionTitle(stringResource(Res.string.home_section_more))
            }

            item {
                HomeTile(
                    title = stringResource(Res.string.presets),
                    subtitle = stringResource(Res.string.home_presets_subtitle),
                    icon = Icons.Default.Bookmarks,
                    accent = CantaColors.Rose,
                    animationIndex = 5,
                    onClick = onOpenPresets,
                )
            }
            if (handler.supportsApkInstall) {
                item {
                    HomeTile(
                        title = stringResource(Res.string.install_apks_menu),
                        subtitle = stringResource(Res.string.home_install_subtitle),
                        icon = Icons.Default.InstallMobile,
                        accent = CantaColors.Cyan,
                        animationIndex = 6,
                        onClick = onOpenInstall,
                    )
                }
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.settings),
                    subtitle = stringResource(Res.string.home_settings_subtitle),
                    icon = Icons.Default.Settings,
                    accent = CantaColors.VioletSoft,
                    animationIndex = 7,
                    onClick = onOpenSettings,
                )
            }
            item {
                HomeTile(
                    title = stringResource(Res.string.logs),
                    subtitle = stringResource(Res.string.home_logs_subtitle),
                    icon = Icons.Default.Article,
                    accent = CantaColors.Teal,
                    animationIndex = 8,
                    onClick = onOpenLogs,
                )
            }

            item(span = { GridItemSpan(maxLineSpan) }) {
                Spacer(modifier = Modifier.navigationBarsPadding().height(8.dp))
            }
        }
    }
}

@Composable
private fun ConnectionCard(
    connected: Boolean,
    backendLabel: String,
    deviceProps: Map<String, String>,
    showChange: Boolean,
    onOpenDevices: () -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val brush = if (connected) {
        Brush.linearGradient(
            listOf(
                CantaColors.Teal.copy(alpha = 0.18f),
                CantaColors.Violet.copy(alpha = 0.12f),
                CantaColors.CardHigh.copy(alpha = 0.92f),
            ),
        )
    } else {
        Brush.linearGradient(
            listOf(CantaColors.CardHigh.copy(alpha = 0.9f), CantaColors.Card.copy(alpha = 0.9f)),
        )
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(brush)
            .border(
                1.dp,
                if (connected) CantaColors.Teal.copy(alpha = 0.35f) else CantaColors.CardBorder,
                shape,
            )
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            StatusDot(connected = connected)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (connected) stringResource(Res.string.adb_connected) else stringResource(Res.string.home_not_connected),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = backendLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (connected) CantaColors.TealSoft else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (connected) {
                    val details = buildDeviceDetails(deviceProps)
                    if (details != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = details,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            if (connected && showChange) {
                TextButton(onClick = onOpenDevices) {
                    Text(stringResource(Res.string.home_change))
                }
            } else if (!connected) {
                Button(onClick = onOpenDevices) {
                    Text(stringResource(Res.string.home_connect))
                }
            }
        }
    }
}

@Composable
private fun StatusDot(connected: Boolean) {
    val transition = rememberInfiniteTransition(label = "statusDot")
    val pulse by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1500),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "statusPulse",
    )
    val dotColor = if (connected) CantaColors.Teal else CantaColors.InkFaint
    Box(modifier = Modifier.size(18.dp), contentAlignment = Alignment.Center) {
        if (connected) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(dotColor.copy(alpha = 0.14f + 0.18f * pulse)),
            )
        }
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
    }
}

private fun buildDeviceDetails(properties: Map<String, String>): String? {
    if (properties.isEmpty()) return null
    val brand = properties["brand"].orEmpty().trim()
    val model = properties["model"].orEmpty().trim()
    val device = properties["device"].orEmpty().trim()
    val sdk = properties["sdk"].orEmpty().trim()
    val name = when {
        model.isEmpty() -> brand
        brand.isEmpty() || model.startsWith(brand, ignoreCase = true) -> model
        else -> "$brand $model"
    }.trim()
    val parts = buildList {
        if (name.isNotBlank()) add(name)
        if (device.isNotBlank() && !device.equals(model, ignoreCase = true)) add(device)
        if (sdk.isNotBlank()) add("SDK $sdk")
    }
    return parts.joinToString(" · ").ifBlank { null }
}

@Composable
private fun SectionTitle(text: String) {
    Row(
        modifier = Modifier.padding(top = 10.dp, bottom = 2.dp),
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

@Composable
private fun HomeTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    onClick: () -> Unit,
    badge: String? = null,
    enabled: Boolean = true,
    accent: Color = CantaColors.Teal,
    animationIndex: Int = 0,
) {
    var focused by remember { mutableStateOf(false) }
    var appeared by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((animationIndex.coerceIn(0, 12) * 45).toLong())
        appeared = true
    }
    val appear by animateFloatAsState(
        targetValue = if (appeared) 1f else 0f,
        animationSpec = tween(durationMillis = 340),
        label = "tileAppear",
    )
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.97f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "tilePress",
    )
    val shape = MaterialTheme.shapes.large
    val glass = Brush.linearGradient(
        listOf(
            CantaColors.CardHigh.copy(alpha = 0.92f),
            CantaColors.Card.copy(alpha = 0.86f),
        ),
    )
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            1.dp,
            if (focused) MaterialTheme.colorScheme.primary else CantaColors.CardBorder,
        ),
        interactionSource = interactionSource,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = appear
                translationY = (1f - appear) * 28f
                scaleX = scale
                scaleY = scale
            }
            .onFocusChanged { focused = it.isFocused },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(glass, shape)
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(accent.copy(alpha = 0.28f), accent.copy(alpha = 0.08f)),
                        ),
                        RoundedCornerShape(16.dp),
                    )
                    .border(1.dp, accent.copy(alpha = 0.32f), RoundedCornerShape(16.dp)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (badge != null) {
                Spacer(modifier = Modifier.height(10.dp))
                StatusBadge(text = badge)
            }
        }
    }
}

@Composable
private fun StatusBadge(text: String) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = CantaColors.Amber.copy(alpha = 0.14f),
        contentColor = CantaColors.Amber,
        border = BorderStroke(1.dp, CantaColors.Amber.copy(alpha = 0.28f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
