package io.github.samolego.canta.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.tv.TvJournal
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tools_restore
import io.github.samolego.canta.generated.resources.tools_restore_action
import io.github.samolego.canta.generated.resources.tools_restore_count
import io.github.samolego.canta.generated.resources.tools_restore_desc
import io.github.samolego.canta.generated.resources.tools_restore_done
import io.github.samolego.canta.generated.resources.tools_restore_empty
import io.github.samolego.canta.generated.resources.tools_restore_failed
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun RestoreModule(
    modifier: Modifier = Modifier,
    handler: CantaHandler,
    platform: CantaPlatform,
    onDataChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var journal by remember { mutableStateOf<List<String>>(emptyList()) }
    var busy by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        journal = TvJournal.read(handler)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        ToolCard(title = stringResource(Res.string.tools_restore)) {
            Text(
                text = stringResource(Res.string.tools_restore_desc),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(8.dp))
            if (journal.isEmpty()) {
                Text(
                    text = stringResource(Res.string.tools_restore_empty),
                    style = MaterialTheme.typography.bodyMedium,
                )
            } else {
                Text(
                    text = stringResource(Res.string.tools_restore_count, journal.size),
                    style = MaterialTheme.typography.bodyMedium,
                )
                Spacer(modifier = Modifier.height(8.dp))
                SelectionContainer {
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        journal.take(40).forEach { pkg ->
                            Text(
                                text = pkg,
                                style = MaterialTheme.typography.bodySmall,
                                fontFamily = FontFamily.Monospace,
                            )
                        }
                        if (journal.size > 40) {
                            Text(
                                text = "… +${journal.size - 40}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    scope.launch {
                        busy = true
                        val total = journal.size
                        var ok = 0
                        handler.enableApps(journal).collect { if (it.success) ok++ }
                        if (ok == total) {
                            TvJournal.archive(handler)
                        }
                        journal = TvJournal.read(handler)
                        onDataChanged()
                        platform.showMessage(
                            if (ok == total) getString(Res.string.tools_restore_done, ok)
                            else getString(Res.string.tools_restore_failed)
                        )
                        busy = false
                    }
                },
                enabled = journal.isNotEmpty() && !busy,
            ) {
                Text(stringResource(Res.string.tools_restore_action))
            }
        }
    }
}
