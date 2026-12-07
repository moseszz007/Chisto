package io.github.samolego.canta.ui.dialog

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.tv_cleanup
import io.github.samolego.canta.generated.resources.tv_plan_apply
import io.github.samolego.canta.generated.resources.tv_plan_manual_warning
import io.github.samolego.canta.generated.resources.tv_plan_missing
import io.github.samolego.canta.generated.resources.tv_plan_more
import io.github.samolego.canta.generated.resources.tv_plan_none
import io.github.samolego.canta.generated.resources.tv_plan_summary
import io.github.samolego.canta.generated.resources.tv_plan_tested_by
import io.github.samolego.canta.generated.resources.tv_profile_choose_another
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import io.github.samolego.canta.ui.viewmodel.MainDialog
import org.jetbrains.compose.resources.stringResource

/** Shows the ChistyTV clean-up plan for the connected TV before changing anything. */
@Composable
fun TvPlanDialog(
    plan: MainDialog.TvPlan,
    onApply: () -> Unit,
    onChooseProfile: () -> Unit,
    onDismiss: () -> Unit,
) {
    CantaDialog(
        onDismissRequest = onDismiss,
        title = stringResource(Res.string.tv_cleanup),
        widthFraction = WIDE_DIALOG_WIDTH,
        scrollable = true,
        buttons = {
            TextButton(onClick = onDismiss) { Text(stringResource(Res.string.close)) }
            TextButton(enabled = plan.entries.isNotEmpty(), onClick = onApply) {
                Text(stringResource(Res.string.tv_plan_apply))
            }
        },
    ) {
        Text(
            text = "${plan.profileLabel} · ${plan.platform}",
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        plan.testedBy?.let {
            Text(
                text = stringResource(Res.string.tv_plan_tested_by, it),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        if (plan.manual) {
            Surface(
                color = MaterialTheme.colorScheme.tertiaryContainer,
                contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            ) {
                Text(
                    text = stringResource(Res.string.tv_plan_manual_warning),
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                )
            }
        }
        Text(
            text = stringResource(Res.string.tv_plan_summary, plan.entries.size, plan.optionalCount),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        if (plan.notInstalledCount > 0) {
            Text(
                text = stringResource(Res.string.tv_plan_missing, plan.notInstalledCount),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(bottom = 8.dp),
            )
        }
        TextButton(onClick = onChooseProfile, modifier = Modifier.padding(bottom = 4.dp)) {
            Text(stringResource(Res.string.tv_profile_choose_another))
        }

        if (plan.entries.isEmpty()) {
            Text(
                text = stringResource(Res.string.tv_plan_none),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Column {
                plan.entries.take(40).forEach { entry ->
                    Text(
                        text = "• ${entry.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(vertical = 1.dp),
                    )
                }
                if (plan.entries.size > 40) {
                    Text(
                        text = stringResource(Res.string.tv_plan_more, plan.entries.size - 40),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp),
                    )
                }
            }
        }
    }
}
