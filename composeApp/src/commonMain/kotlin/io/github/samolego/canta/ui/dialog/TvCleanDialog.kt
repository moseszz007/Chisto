package io.github.samolego.canta.ui.dialog

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.tv.TvCleanEntry
import io.github.samolego.canta.data.tv.TvCleanPlan
import io.github.samolego.canta.ui.theme.CantaColors
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.back
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.tv_clean_apply
import io.github.samolego.canta.generated.resources.tv_clean_caution_hint
import io.github.samolego.canta.generated.resources.tv_clean_clean_action
import io.github.samolego.canta.generated.resources.tv_clean_clear
import io.github.samolego.canta.generated.resources.tv_clean_confirm_count
import io.github.samolego.canta.generated.resources.tv_clean_confirm_disable_note
import io.github.samolego.canta.generated.resources.tv_clean_confirm_title
import io.github.samolego.canta.generated.resources.tv_clean_confirm_uninstall_note
import io.github.samolego.canta.generated.resources.tv_clean_detected
import io.github.samolego.canta.generated.resources.tv_clean_empty
import io.github.samolego.canta.generated.resources.tv_clean_lists_count
import io.github.samolego.canta.generated.resources.tv_clean_mode_disable
import io.github.samolego.canta.generated.resources.tv_clean_mode_disable_hint
import io.github.samolego.canta.generated.resources.tv_clean_mode_title
import io.github.samolego.canta.generated.resources.tv_clean_mode_uninstall
import io.github.samolego.canta.generated.resources.tv_clean_mode_uninstall_hint
import io.github.samolego.canta.generated.resources.tv_clean_more_kept
import io.github.samolego.canta.generated.resources.tv_clean_profile_fallback
import io.github.samolego.canta.generated.resources.tv_clean_remove_hint
import io.github.samolego.canta.generated.resources.tv_clean_safety
import io.github.samolego.canta.generated.resources.tv_clean_section_caution
import io.github.samolego.canta.generated.resources.tv_clean_section_keep
import io.github.samolego.canta.generated.resources.tv_clean_section_keep_hint
import io.github.samolego.canta.generated.resources.tv_clean_section_remove
import io.github.samolego.canta.generated.resources.tv_clean_select_recommended
import io.github.samolego.canta.generated.resources.tv_clean_summary_all_hidden
import io.github.samolego.canta.generated.resources.tv_clean_summary_caution
import io.github.samolego.canta.generated.resources.tv_clean_summary_clean
import io.github.samolego.canta.generated.resources.tv_clean_summary_found
import io.github.samolego.canta.generated.resources.tv_clean_title
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

private enum class CleanStep { Review, Confirm }

private enum class CleanMode { Disable, Uninstall }

/**
 * Step-by-step TV clean-up: review what the merged package database suggests
 * (recommended / optional / not touched), confirm, then disable or uninstall.
 */
@Composable
fun TvCleanDialog(
    plan: TvCleanPlan,
    onApply: (List<String>, Boolean) -> Unit,
    onOpenProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    var step by remember(plan) { mutableStateOf(CleanStep.Review) }
    var selected by remember(plan) { mutableStateOf(plan.recommended) }
    var mode by remember(plan) { mutableStateOf(CleanMode.Disable) }
    var keptExpanded by remember(plan) { mutableStateOf(false) }

    val allEntries = remember(plan) {
        plan.groups.flatMap { it.entries }.distinctBy { it.packageName }
    }
    val recommendedEntries = remember(plan) {
        allEntries
            .filter { it.recommended }
            .sortedWith(
                compareByDescending<TvCleanEntry> { it.lists }
                    .thenBy { it.title.lowercase() }
                    .thenBy { it.packageName.lowercase() },
            )
    }
    val optionalEntries = remember(plan) {
        allEntries
            .filter { !it.recommended }
            .sortedWith(
                compareByDescending<TvCleanEntry> { it.lists }
                    .thenBy { it.title.lowercase() }
                    .thenBy { it.packageName.lowercase() },
            )
    }
    val chosen = remember(selected, recommendedEntries, optionalEntries) {
        (recommendedEntries + optionalEntries).filter { it.packageName in selected }
    }

    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(
            if (step == CleanStep.Review) Res.string.tv_clean_title else Res.string.tv_clean_confirm_title,
        ),
        widthFraction = WIDE_DIALOG_WIDTH,
        scrollable = true,
        buttons = {
            if (step == CleanStep.Review) {
                TextButton(onClick = onDismiss) {
                    Text(stringResource(Res.string.close))
                }
                Button(
                    onClick = { step = CleanStep.Confirm },
                    enabled = selected.isNotEmpty(),
                ) {
                    Text(stringResource(Res.string.tv_clean_apply, selected.size))
                }
            } else {
                TextButton(onClick = { step = CleanStep.Review }) {
                    Text(stringResource(Res.string.back))
                }
                Button(
                    onClick = {
                        onApply(chosen.map { it.packageName }, mode == CleanMode.Uninstall)
                    },
                    enabled = chosen.isNotEmpty(),
                ) {
                    Text(stringResource(Res.string.tv_clean_clean_action, chosen.size))
                }
            }
        },
    ) {
        AnimatedContent(
            targetState = step,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(260)) { it / 14 }) togetherWith
                    (fadeOut(tween(140)) + slideOutVertically(tween(160)) { -it / 20 })
            },
            label = "cleanWizardStep",
        ) { current ->
            // AnimatedContent is a Box: wrap the step in a Column so its texts and
            // rows stack vertically instead of drawing on top of each other.
            Column(modifier = Modifier.fillMaxWidth()) {
                if (current == CleanStep.Review) {
                    ReviewStep(
                        plan = plan,
                        recommendedEntries = recommendedEntries,
                        optionalEntries = optionalEntries,
                        selected = selected,
                        onSelectedChange = { selected = it },
                        keptExpanded = keptExpanded,
                        onKeptExpandedChange = { keptExpanded = it },
                        onOpenProfile = onOpenProfile,
                    )
                } else {
                    ConfirmStep(
                        plan = plan,
                        chosen = chosen,
                        mode = mode,
                        onModeChange = { mode = it },
                    )
                }
            }
        }
    }
}

@Composable
private fun ReviewStep(
    plan: TvCleanPlan,
    recommendedEntries: List<TvCleanEntry>,
    optionalEntries: List<TvCleanEntry>,
    selected: Set<String>,
    onSelectedChange: (Set<String>) -> Unit,
    keptExpanded: Boolean,
    onKeptExpandedChange: (Boolean) -> Unit,
    onOpenProfile: () -> Unit,
) {
    val hasEntries = recommendedEntries.isNotEmpty() || optionalEntries.isNotEmpty()

    // Summary card, like TVCleanzer's scan result.
    val summaryShape = MaterialTheme.shapes.large
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(summaryShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        CantaColors.Teal.copy(alpha = 0.22f),
                        CantaColors.Violet.copy(alpha = 0.14f),
                        CantaColors.CardHigh.copy(alpha = 0.92f),
                    ),
                ),
            )
            .border(1.dp, CantaColors.Teal.copy(alpha = 0.30f), summaryShape)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            imageVector = if (recommendedEntries.isEmpty()) Icons.Default.CheckCircle else Icons.Default.Delete,
            contentDescription = null,
            tint = if (recommendedEntries.isEmpty()) CantaColors.Teal else CantaColors.Rose,
            modifier = Modifier.size(28.dp),
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = if (recommendedEntries.isNotEmpty()) {
                    stringResource(Res.string.tv_clean_summary_found, recommendedEntries.size)
                } else {
                    stringResource(Res.string.tv_clean_summary_clean)
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = if (optionalEntries.isNotEmpty()) {
                    stringResource(Res.string.tv_clean_summary_caution, optionalEntries.size)
                } else {
                    stringResource(Res.string.tv_clean_summary_all_hidden)
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    if (plan.platformNames.isNotEmpty()) {
        Text(
            text = stringResource(Res.string.tv_clean_detected, plan.platformNames.joinToString(", ")),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 8.dp),
        )
    }
    Text(
        text = stringResource(Res.string.tv_clean_safety),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 4.dp),
    )

    if (hasEntries) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            TextButton(onClick = { onSelectedChange(plan.recommended) }) {
                Text(stringResource(Res.string.tv_clean_select_recommended))
            }
            TextButton(onClick = { onSelectedChange(emptySet()) }) {
                Text(stringResource(Res.string.tv_clean_clear))
            }
        }
    }

    if (recommendedEntries.isNotEmpty()) {
        SectionHeader(
            label = stringResource(Res.string.tv_clean_section_remove),
            count = recommendedEntries.size,
            color = MaterialTheme.colorScheme.error,
        )
        Text(
            text = stringResource(Res.string.tv_clean_remove_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        recommendedEntries.forEach { entry ->
            val checked = entry.packageName in selected
            PackageRow(
                entry = entry,
                checked = checked,
                listsTotal = plan.listsTotal,
                onToggle = {
                    onSelectedChange(
                        if (checked) selected - entry.packageName else selected + entry.packageName,
                    )
                },
            )
        }
    }

    if (optionalEntries.isNotEmpty()) {
        SectionHeader(
            label = stringResource(Res.string.tv_clean_section_caution),
            count = optionalEntries.size,
            color = MaterialTheme.colorScheme.tertiary,
        )
        Text(
            text = stringResource(Res.string.tv_clean_caution_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        optionalEntries.forEach { entry ->
            val checked = entry.packageName in selected
            PackageRow(
                entry = entry,
                checked = checked,
                listsTotal = plan.listsTotal,
                onToggle = {
                    onSelectedChange(
                        if (checked) selected - entry.packageName else selected + entry.packageName,
                    )
                },
            )
        }
    }

    if (!hasEntries) {
        Text(
            text = stringResource(Res.string.tv_clean_empty),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 8.dp),
        )
    }

    if (plan.kept.isNotEmpty()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onKeptExpandedChange(!keptExpanded) }
                .padding(top = 12.dp, bottom = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .height(14.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp)),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(Res.string.tv_clean_section_keep),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = plan.kept.size.toString(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = if (keptExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Text(
            text = stringResource(Res.string.tv_clean_section_keep_hint),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        if (keptExpanded) {
            plan.kept.take(120).forEach { entry -> KeptRow(entry) }
            if (plan.kept.size > 120) {
                Text(
                    text = stringResource(Res.string.tv_clean_more_kept, plan.kept.size - 120),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }

    TextButton(onClick = onOpenProfile, modifier = Modifier.padding(top = 4.dp)) {
        Text(stringResource(Res.string.tv_clean_profile_fallback))
    }
}

@Composable
private fun ConfirmStep(
    plan: TvCleanPlan,
    chosen: List<TvCleanEntry>,
    mode: CleanMode,
    onModeChange: (CleanMode) -> Unit,
) {
    val noticeShape = MaterialTheme.shapes.medium
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(noticeShape)
            .background(
                Brush.linearGradient(
                    listOf(
                        CantaColors.Violet.copy(alpha = 0.20f),
                        CantaColors.Teal.copy(alpha = 0.10f),
                        CantaColors.CardHigh.copy(alpha = 0.90f),
                    ),
                ),
            )
            .border(1.dp, CantaColors.VioletSoft.copy(alpha = 0.28f), noticeShape)
            .padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            imageVector = Icons.Default.Info,
            contentDescription = null,
            tint = CantaColors.VioletSoft,
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(
                if (mode == CleanMode.Disable) {
                    Res.string.tv_clean_confirm_disable_note
                } else {
                    Res.string.tv_clean_confirm_uninstall_note
                },
            ),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
    }
    Text(
        text = stringResource(Res.string.tv_clean_confirm_count, chosen.size),
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp),
    )
    Text(
        text = stringResource(Res.string.tv_clean_mode_title),
        style = MaterialTheme.typography.titleSmall,
        modifier = Modifier.padding(top = 4.dp),
    )
    ModeOption(
        title = stringResource(Res.string.tv_clean_mode_disable),
        hint = stringResource(Res.string.tv_clean_mode_disable_hint),
        selected = mode == CleanMode.Disable,
        onSelect = { onModeChange(CleanMode.Disable) },
    )
    ModeOption(
        title = stringResource(Res.string.tv_clean_mode_uninstall),
        hint = stringResource(Res.string.tv_clean_mode_uninstall_hint),
        selected = mode == CleanMode.Uninstall,
        onSelect = { onModeChange(CleanMode.Uninstall) },
    )
    Spacer(modifier = Modifier.height(6.dp))
    chosen.forEach { entry ->
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        ) {
            Text(
                text = entry.title,
                style = MaterialTheme.typography.bodyLarge,
            )
            if (entry.note.isNotBlank()) {
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(label: String, count: Int, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(top = 12.dp, bottom = 2.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .height(14.dp)
                .background(color, RoundedCornerShape(2.dp)),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelMedium,
            color = color,
        )
    }
}

@Composable
private fun PackageRow(
    entry: TvCleanEntry,
    checked: Boolean,
    listsTotal: Int,
    onToggle: () -> Unit,
) {
    val accent = if (entry.recommended) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .toggleable(
                value = checked,
                role = Role.Checkbox,
                onValueChange = { onToggle() },
            )
            .padding(vertical = 6.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Surface(
            shape = RoundedCornerShape(8.dp),
            color = accent.copy(alpha = 0.12f),
            contentColor = accent,
            modifier = Modifier.size(36.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = if (entry.recommended) Icons.Default.Delete else Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f).padding(start = 10.dp, top = 2.dp),
        ) {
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
            if (entry.lists > 0 && listsTotal > 0) {
                Text(
                    text = stringResource(Res.string.tv_clean_lists_count, entry.lists, listsTotal),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Checkbox(
            checked = checked,
            onCheckedChange = null,
            modifier = Modifier.focusProperties { canFocus = false },
        )
    }
}

@Composable
private fun KeptRow(entry: TvCleanEntry) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp, horizontal = 4.dp),
    ) {
        Text(
            text = entry.title,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (entry.note.isNotBlank()) {
            Text(
                text = entry.note,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun ModeOption(
    title: String,
    hint: String,
    selected: Boolean,
    onSelect: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(selected = selected, onClick = null)
        Column(modifier = Modifier.weight(1f).padding(start = 6.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = hint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
