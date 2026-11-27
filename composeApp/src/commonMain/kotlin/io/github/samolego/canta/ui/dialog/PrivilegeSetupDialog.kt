package io.github.samolego.canta.ui.dialog

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.padding
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.close
import io.github.samolego.canta.generated.resources.root_required
import io.github.samolego.canta.generated.resources.root_required_description
import io.github.samolego.canta.generated.resources.root_retry
import io.github.samolego.canta.ui.component.CantaDialog
import io.github.samolego.canta.ui.component.WIDE_DIALOG_WIDTH
import org.jetbrains.compose.resources.stringResource

/**
 * Shown when the selected backend isn't ready yet: the Shizuku walkthrough,
 * or a root retry prompt. The ADB backend has its own connection dialog
 * ([AdbConnectDialog]).
 *
 * [onClose] with `true` means "retry/authorize and continue".
 */
@Composable
fun PrivilegeSetupDialog(
    handler: CantaHandler,
    platform: CantaPlatform,
    onClose: (shouldProceed: Boolean) -> Unit,
) {
    when (handler.backend) {
        PrivilegeBackend.SHIZUKU -> ShizukuRequirementDialog(onClose, handler, platform)
        PrivilegeBackend.ROOT -> RootRequirementDialog(onClose)
        PrivilegeBackend.ADB -> Unit
    }
}

/** Tells the user how to grant root access and lets them retry. */
@Composable
private fun RootRequirementDialog(onClose: (shouldProceed: Boolean) -> Unit) {
    CantaDialog(
        onDismissRequest = { onClose(false) },
        title = stringResource(Res.string.root_required),
        widthFraction = WIDE_DIALOG_WIDTH,
        scrollable = true,
        buttons = {
            TextButton(onClick = { onClose(false) }) { Text(stringResource(Res.string.close)) }
            TextButton(onClick = { onClose(true) }) { Text(stringResource(Res.string.root_retry)) }
        },
    ) {
        Text(
            text = stringResource(Res.string.root_required_description),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(bottom = 8.dp),
        )
    }
}
