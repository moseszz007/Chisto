package io.github.samolego.canta.ui.component

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DisabledByDefault
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.samolego.canta.APP_NAME
import io.github.samolego.canta.data.app.AppBadgeInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_disabled
import org.jetbrains.compose.resources.stringResource

@Composable
fun AppBadge(type: AppBadgeInfo) {
    AppBadgeContent(
        label = stringResource(type.labelRes),
        icon = type.icon,
        tone = when (type) {
            AppBadgeInfo.RECOMMENDED -> MaterialTheme.colorScheme.primary
            AppBadgeInfo.ADVANCED -> MaterialTheme.colorScheme.tertiary
            AppBadgeInfo.EXPERT -> MaterialTheme.colorScheme.error
            AppBadgeInfo.UNSAFE -> MaterialTheme.colorScheme.error
            AppBadgeInfo.SYSTEM -> MaterialTheme.colorScheme.secondary
        },
    )
}

@Composable
fun SystemBadge() {
    AppBadge(type = AppBadgeInfo.SYSTEM)
}

@Composable
fun DisabledBadge() {
    AppBadgeContent(
        label = stringResource(Res.string.badge_disabled),
        icon = Icons.Default.DisabledByDefault,
        tone = MaterialTheme.colorScheme.tertiary,
    )
}

@Composable
fun CantaBadge() {
    AppBadgeContent(
        label = APP_NAME,
        icon = Icons.Default.RestoreFromTrash,
        tone = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun AppBadgeContent(
    label: String,
    icon: ImageVector,
    tone: Color,
) {
    Surface(
        shape = MaterialTheme.shapes.extraSmall,
        color = tone.copy(alpha = 0.14f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                tint = tone,
                modifier = Modifier.size(13.dp),
                contentDescription = label,
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tone,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
