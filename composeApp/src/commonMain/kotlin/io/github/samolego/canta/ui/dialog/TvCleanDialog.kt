package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.tv.TvCleanGroup
import io.github.samolego.canta.data.tv.TvCleanPlan
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.tv_clean_apply
import io.github.samolego.canta.generated.resources.tv_clean_clear
import io.github.samolego.canta.generated.resources.tv_clean_detected
import io.github.samolego.canta.generated.resources.tv_clean_empty
import io.github.samolego.canta.generated.resources.tv_clean_group_ads
import io.github.samolego.canta.generated.resources.tv_clean_group_apps
import io.github.samolego.canta.generated.resources.tv_clean_group_assistant
import io.github.samolego.canta.generated.resources.tv_clean_group_other
import io.github.samolego.canta.generated.resources.tv_clean_group_streaming
import io.github.samolego.canta.generated.resources.tv_clean_group_telemetry
import io.github.samolego.canta.generated.resources.tv_clean_group_updates
import io.github.samolego.canta.generated.resources.tv_clean_no_platform
import io.github.samolego.canta.generated.resources.tv_clean_optional
import io.github.samolego.canta.generated.resources.tv_clean_profile_fallback
import io.github.samolego.canta.generated.resources.tv_clean_recommended
import io.github.samolego.canta.generated.resources.tv_clean_safety
import io.github.samolego.canta.generated.resources.tv_clean_select_recommended
import io.github.samolego.canta.generated.resources.tv_clean_title
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

@Composable
fun TvCleanDialog(
    plan: TvCleanPlan,
    onApply: (List<String>) -> Unit,
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selected by remember(plan) { mutableStateOf(plan.recommended) }

    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.tv_clean_title),
        widthFraction = WIDE_DIALOG_WIDTH,
        scrollable = true,
        buttons = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(Res.string.close))
            }
            Button(
                onClick = { onApply(selected.toList()) },
                enabled = selected.isNotEmpty(),
            ) {
                Text(stringResource(Res.string.tv_clean_apply, selected.size))
            }
        },
    ) {
        Text(
            text = if (plan.platformNames.isNotEmpty()) {
                stringResource(Res.string.tv_clean_detected, plan.platformNames.joinToString(", "))
            } else {
                stringResource(Res.string.tv_clean_no_platform)
            },
            style = MaterialTheme.typography.bodyMedium,
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = stringResource(Res.string.tv_clean_safety),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(8.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            TextButton(onClick = { selected = plan.recommended }) {
                Text(stringResource(Res.string.tv_clean_select_recommended))
            }
            TextButton(onClick = { selected = emptySet() }) {
                Text(stringResource(Res.string.tv_clean_clear))
            }
        }

        if (plan.groups.isEmpty()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(Res.string.tv_clean_empty),
                style = MaterialTheme.typography.bodyMedium,
            )
            TextButton(onClick = onOpenProfile) {
                Text(stringResource(Res.string.tv_clean_profile_fallback))
            }
        } else {
            plan.groups.forEach { group ->
                Text(
                    text = groupLabel(group.key),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                )
                group.entries.forEach { entry ->
                    val checked = entry.packageName in selected
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .toggleable(
                                value = checked,
                                role = Role.Checkbox,
                                onValueChange = {
                                    selected = if (checked) selected - entry.packageName else selected + entry.packageName
                                },
                            )
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = null,
                            modifier = Modifier.focusProperties { canFocus = false },
                        )
                        Column(modifier = Modifier.weight(1f).padding(start = 8.dp)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            if (entry.note.isNotBlank()) {
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                text = stringResource(
                                    if (entry.recommended) Res.string.tv_clean_recommended
                                    else Res.string.tv_clean_optional
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (entry.recommended) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            TextButton(onClick = onOpenProfile) {
                Text(stringResource(Res.string.tv_clean_profile_fallback))
            }
        }
    }
}

@Composable
private fun groupLabel(key: String): String = when (key) {
    "ads" -> stringResource(Res.string.tv_clean_group_ads)
    "telemetry" -> stringResource(Res.string.tv_clean_group_telemetry)
    "apps" -> stringResource(Res.string.tv_clean_group_apps)
    "updates" -> stringResource(Res.string.tv_clean_group_updates)
    "streaming" -> stringResource(Res.string.tv_clean_group_streaming)
    "assistant" -> stringResource(Res.string.tv_clean_group_assistant)
    "other" -> stringResource(Res.string.tv_clean_group_other)
    else -> stringResource(Res.string.tv_clean_group_other)
}
