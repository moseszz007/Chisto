package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.data.tv.TvProfileMatch
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.tv_plan_tested_by
import io.github.samolego.canta.generated.resources.tv_profile_catalog_error
import io.github.samolego.canta.generated.resources.tv_profile_detected
import io.github.samolego.canta.generated.resources.tv_profile_detected_unknown
import io.github.samolego.canta.generated.resources.tv_profile_found_count
import io.github.samolego.canta.generated.resources.tv_profile_pick_empty
import io.github.samolego.canta.generated.resources.tv_profile_pick_hint
import io.github.samolego.canta.generated.resources.tv_profile_pick_title
import io.github.samolego.canta.generated.resources.tv_profile_retry
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

@Composable
fun TvProfilePickerDialog(
    profiles: List<TvProfileMatch>,
    detected: String?,
    catalogError: Boolean,
    brandHint: String?,
    onSelect: (TvProfileMatch) -> Unit,
    onRetry: () -> Unit,
    onDismiss: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }

    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.tv_profile_pick_title),
        widthFraction = WIDE_DIALOG_WIDTH,
        scrollable = false,
        buttons = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
        },
    ) {
        if (catalogError) {
            Text(
                text = stringResource(Res.string.tv_profile_catalog_error),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 12.dp),
            )
            TextButton(onClick = onRetry) {
                Text(stringResource(Res.string.tv_profile_retry))
            }
            return@CantaDialog
        }

        Text(
            text = if (detected.isNullOrBlank()) {
                stringResource(Res.string.tv_profile_detected_unknown)
            } else {
                stringResource(Res.string.tv_profile_detected, detected)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 12.dp),
        )

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text(stringResource(Res.string.tv_profile_pick_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
        )

        val brandHintNormalized = brandHint?.trim()?.lowercase()?.takeIf { it.isNotEmpty() }
        val sorted = profiles.sortedWith(
            compareBy<TvProfileMatch> { profile ->
                val brand = profile.profile.match.brand.trim().lowercase()
                if (brandHintNormalized != null && brand == brandHintNormalized) 0 else 1
            }.thenBy { it.profile.match.brand.trim().lowercase() }
                .thenBy { it.label.trim().lowercase() }
                .thenBy { it.id.trim().lowercase() }
        )

        val normalizedQuery = query.trim().lowercase()
        val filtered = if (normalizedQuery.isEmpty()) {
            sorted
        } else {
            sorted.filter { profile -> profile.matchesQuery(normalizedQuery) }
        }

        Text(
            text = stringResource(Res.string.tv_profile_found_count, filtered.size),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )

        if (filtered.isEmpty()) {
            Text(
                text = stringResource(Res.string.tv_profile_pick_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                items(filtered, key = { it.id }) { profile ->
                    ProfileRow(profile = profile, onSelect = { onSelect(profile) })
                }
            }
        }
    }
}

@Composable
private fun ProfileRow(
    profile: TvProfileMatch,
    onSelect: () -> Unit,
) {
    val match = profile.profile.match
    val title = match.models.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: match.devices.firstOrNull()?.takeIf { it.isNotBlank() }
        ?: profile.id
    val subtitleParts = listOf(match.brand, profile.profile.platform)
        .map { it.trim() }
        .filter { it.isNotBlank() }
    val subtitle = subtitleParts.joinToString(" · ")
    val testedBy = profile.profile.tested?.by?.takeIf { it.isNotBlank() }

    Surface(
        onClick = onSelect,
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Default.Tv,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (testedBy != null) {
                    Text(
                        text = stringResource(Res.string.tv_plan_tested_by, testedBy),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun TvProfileMatch.matchesQuery(query: String): Boolean {
    val profile = this.profile
    val haystacks = buildList {
        add(id)
        add(label)
        add(profile.match.brand)
        add(profile.platform)
        addAll(profile.match.models)
        addAll(profile.match.devices)
    }
    return haystacks.any { it.contains(query, ignoreCase = true) }
}
