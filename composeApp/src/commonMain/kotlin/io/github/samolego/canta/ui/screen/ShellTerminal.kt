package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.adb_connected
import io.github.samolego.canta.generated.resources.shell_clear
import io.github.samolego.canta.generated.resources.shell_command_hint
import io.github.samolego.canta.generated.resources.shell_copied
import io.github.samolego.canta.generated.resources.shell_copy
import io.github.samolego.canta.generated.resources.shell_disconnected_title
import io.github.samolego.canta.generated.resources.shell_empty_desc
import io.github.samolego.canta.generated.resources.shell_exit_code
import io.github.samolego.canta.generated.resources.shell_history
import io.github.samolego.canta.generated.resources.shell_no_output
import io.github.samolego.canta.generated.resources.shell_not_connected
import io.github.samolego.canta.generated.resources.shell_output_truncated
import io.github.samolego.canta.generated.resources.shell_quick_commands
import io.github.samolego.canta.generated.resources.shell_running
import io.github.samolego.canta.generated.resources.shell_title
import io.github.samolego.canta.generated.resources.tools_run
import io.github.samolego.canta.ui.viewmodel.ShellViewModel
import org.jetbrains.compose.resources.stringResource

/** Console palette: a dark panel in both light and dark themes. */
private val TerminalBackground = Color(0xFF0E1116)
private val TerminalForeground = Color(0xFFD7E2EA)
private val TerminalPrompt = Color(0xFF7BE0B0)
private val TerminalMuted = Color(0xFF8A9BA8)
private val TerminalError = Color(0xFFFF8A80)
private val TerminalWarning = Color(0xFFFFC46B)
private val TerminalBorder = Color(0xFF26313A)

private val QuickCommands = listOf(
    "getprop ro.product.model",
    "pm list packages -3",
    "dumpsys battery",
    "wm size",
    "df -h /data",
    "settings get global device_name",
)

/**
 * Interactive ADB shell: a command log, history and quick commands. Works both
 * as a full screen and inside the Tools hub.
 */
@Composable
internal fun ShellTerminal(
    handler: CantaHandler,
    platform: CantaPlatform,
    modifier: Modifier = Modifier,
    connected: Boolean = handler.supportsTools,
) {
    val viewModel: ShellViewModel = viewModel { ShellViewModel(handler) }
    val entries = viewModel.entries
    val listState = rememberLazyListState()
    var historyExpanded by remember { mutableStateOf(false) }
    val copiedMessage = stringResource(Res.string.shell_copied)
    val copyLabel = stringResource(Res.string.shell_copy)
    val clearLabel = stringResource(Res.string.shell_clear)
    val historyLabel = stringResource(Res.string.shell_history)
    val runLabel = stringResource(Res.string.tools_run)

    LaunchedEffect(
        entries.size,
        entries.lastOrNull()?.running,
        entries.lastOrNull()?.stdout,
        entries.lastOrNull()?.stderr,
    ) {
        if (entries.isNotEmpty()) {
            listState.animateScrollToItem(entries.lastIndex)
        }
    }

    Surface(
        modifier = modifier.fillMaxSize(),
        shape = MaterialTheme.shapes.large,
        color = TerminalBackground,
        border = BorderStroke(1.dp, TerminalBorder),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = TerminalPrompt,
                    modifier = Modifier.size(20.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(Res.string.shell_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = TerminalForeground,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = if (connected) TerminalPrompt else TerminalError,
                            modifier = Modifier.size(7.dp),
                        ) {}
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = stringResource(
                                if (connected) Res.string.adb_connected else Res.string.shell_disconnected_title
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = TerminalMuted,
                        )
                        if (viewModel.isRunning) {
                            Spacer(modifier = Modifier.width(10.dp))
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 2.dp,
                                color = TerminalPrompt,
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(Res.string.shell_running),
                                style = MaterialTheme.typography.labelSmall,
                                color = TerminalMuted,
                            )
                        }
                    }
                }
                IconButton(
                    enabled = entries.isNotEmpty(),
                    onClick = {
                        platform.copyToClipboard(viewModel.allText())
                        platform.showMessage(copiedMessage)
                    },
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = copyLabel,
                        tint = TerminalMuted,
                    )
                }
                IconButton(enabled = entries.isNotEmpty(), onClick = viewModel::clear) {
                    Icon(
                        imageVector = Icons.Default.DeleteSweep,
                        contentDescription = clearLabel,
                        tint = TerminalMuted,
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            LazyColumn(
                state = listState,
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (entries.isEmpty()) {
                    item { TerminalEmptyState() }
                } else {
                    items(entries, key = { it.id }) { entry -> TerminalEntryRow(entry) }
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.08f))

            Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
                Text(
                    text = stringResource(Res.string.shell_quick_commands),
                    style = MaterialTheme.typography.labelSmall,
                    color = TerminalMuted,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    QuickCommands.forEach { command ->
                        AssistChip(
                            onClick = { viewModel.fillInput(command) },
                            enabled = !viewModel.isRunning && connected,
                            label = {
                                Text(
                                    text = command,
                                    fontFamily = FontFamily.Monospace,
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                )
                            },
                            colors = AssistChipDefaults.assistChipColors(
                                containerColor = Color.White.copy(alpha = 0.06f),
                                labelColor = TerminalForeground,
                                disabledContainerColor = Color.White.copy(alpha = 0.03f),
                                disabledLabelColor = TerminalMuted,
                            ),
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                if (!connected) {
                    Text(
                        text = stringResource(Res.string.shell_not_connected),
                        style = MaterialTheme.typography.bodySmall,
                        color = TerminalError,
                        modifier = Modifier.padding(bottom = 6.dp),
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "$",
                        fontFamily = FontFamily.Monospace,
                        color = TerminalPrompt,
                        fontSize = 15.sp,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    OutlinedTextField(
                        value = viewModel.input,
                        onValueChange = viewModel::onInputChange,
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        enabled = connected && !viewModel.isRunning,
                        shape = MaterialTheme.shapes.medium,
                        textStyle = TextStyle(
                            fontFamily = FontFamily.Monospace,
                            color = TerminalForeground,
                            fontSize = 13.sp,
                        ),
                        placeholder = {
                            Text(
                                text = stringResource(Res.string.shell_command_hint),
                                fontFamily = FontFamily.Monospace,
                                color = TerminalMuted,
                                fontSize = 13.sp,
                            )
                        },
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                        keyboardActions = KeyboardActions(onSend = { viewModel.submit() }),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TerminalForeground,
                            unfocusedTextColor = TerminalForeground,
                            disabledTextColor = TerminalMuted,
                            focusedBorderColor = TerminalPrompt,
                            unfocusedBorderColor = TerminalBorder,
                            disabledBorderColor = TerminalBorder,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            cursorColor = TerminalPrompt,
                        ),
                        trailingIcon = {
                            Box {
                                IconButton(
                                    enabled = viewModel.history.isNotEmpty(),
                                    onClick = { historyExpanded = true },
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.History,
                                        contentDescription = historyLabel,
                                        tint = TerminalMuted,
                                    )
                                }
                                DropdownMenu(
                                    expanded = historyExpanded,
                                    onDismissRequest = { historyExpanded = false },
                                ) {
                                    viewModel.history.reversed().forEach { command ->
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = command,
                                                    fontFamily = FontFamily.Monospace,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            },
                                            onClick = {
                                                viewModel.fillInput(command)
                                                historyExpanded = false
                                            },
                                        )
                                    }
                                }
                            }
                        },
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        onClick = viewModel::submit,
                        enabled = connected && viewModel.input.isNotBlank() && !viewModel.isRunning,
                        shape = CircleShape,
                        color = TerminalPrompt,
                        modifier = Modifier.size(46.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (viewModel.isRunning) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = TerminalBackground,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Default.PlayArrow,
                                    contentDescription = runLabel,
                                    tint = TerminalBackground,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TerminalEmptyState() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Surface(
            shape = CircleShape,
            color = TerminalPrompt.copy(alpha = 0.12f),
            modifier = Modifier.size(56.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.Terminal,
                    contentDescription = null,
                    tint = TerminalPrompt,
                    modifier = Modifier.size(28.dp),
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(Res.string.shell_title),
            style = MaterialTheme.typography.titleMedium,
            color = TerminalForeground,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.shell_empty_desc),
            style = MaterialTheme.typography.bodySmall,
            color = TerminalMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun TerminalEntryRow(entry: ShellViewModel.Entry) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row {
            Text(
                text = "$",
                fontFamily = FontFamily.Monospace,
                color = TerminalPrompt,
                fontSize = 13.sp,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = entry.command,
                fontFamily = FontFamily.Monospace,
                color = TerminalForeground,
                fontSize = 13.sp,
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        when {
            entry.running -> Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    modifier = Modifier.size(14.dp),
                    strokeWidth = 2.dp,
                    color = TerminalPrompt,
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.shell_running),
                    style = MaterialTheme.typography.bodySmall,
                    color = TerminalMuted,
                )
            }

            entry.disconnected -> Text(
                text = stringResource(Res.string.shell_not_connected),
                fontFamily = FontFamily.Monospace,
                color = TerminalError,
                fontSize = 12.sp,
            )

            else -> {
                if (entry.stdout.isNotBlank()) {
                    SelectionContainer {
                        Text(
                            text = entry.stdout.trimEnd(),
                            fontFamily = FontFamily.Monospace,
                            color = TerminalForeground,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
                if (entry.stderr.isNotBlank()) {
                    if (entry.stdout.isNotBlank()) Spacer(modifier = Modifier.height(4.dp))
                    SelectionContainer {
                        Text(
                            text = entry.stderr.trimEnd(),
                            fontFamily = FontFamily.Monospace,
                            color = TerminalError,
                            fontSize = 12.sp,
                            lineHeight = 17.sp,
                        )
                    }
                }
                if (entry.stdout.isBlank() && entry.stderr.isBlank()) {
                    Text(
                        text = stringResource(Res.string.shell_no_output),
                        style = MaterialTheme.typography.bodySmall,
                        color = TerminalMuted,
                    )
                }
                if (entry.exitCode != null && entry.exitCode != 0) {
                    Text(
                        text = stringResource(Res.string.shell_exit_code, entry.exitCode),
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalError,
                    )
                }
                if (entry.truncated) {
                    Text(
                        text = stringResource(Res.string.shell_output_truncated),
                        style = MaterialTheme.typography.labelSmall,
                        color = TerminalWarning,
                    )
                }
            }
        }
    }
}

