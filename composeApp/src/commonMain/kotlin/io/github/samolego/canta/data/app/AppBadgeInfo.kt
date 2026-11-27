package io.github.samolego.canta.data.app

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.samolego.canta.data.bloat.BloatData
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.badge_advanced
import io.github.samolego.canta.generated.resources.badge_advanced_description
import io.github.samolego.canta.generated.resources.badge_expert
import io.github.samolego.canta.generated.resources.badge_expert_description
import io.github.samolego.canta.generated.resources.badge_recommended
import io.github.samolego.canta.generated.resources.badge_recommended_description
import io.github.samolego.canta.generated.resources.badge_system
import io.github.samolego.canta.generated.resources.badge_system_description
import io.github.samolego.canta.generated.resources.badge_unsafe
import io.github.samolego.canta.generated.resources.badge_unsafe_description
import org.jetbrains.compose.resources.StringResource

/**
 * Badge info for an app, sourced from the UAD list ([BloatData.badgeInfo])
 * or local fallbacks. [SYSTEM] is a local badge (not a UAD removal level)
 * and the base for future badges.
 */
enum class AppBadgeInfo(
    val labelRes: StringResource,
    val descriptionRes: StringResource,
    val icon: ImageVector,
    val badgeColor: Color,
) {
    RECOMMENDED(
        labelRes = Res.string.badge_recommended,
        descriptionRes = Res.string.badge_recommended_description,
        icon = Icons.Default.Check,
        badgeColor = Color.Green,
    ),
    ADVANCED(
        labelRes = Res.string.badge_advanced,
        descriptionRes = Res.string.badge_advanced_description,
        icon = Icons.Default.Settings,
        badgeColor = Color.Yellow,
    ),
    EXPERT(
        labelRes = Res.string.badge_expert,
        descriptionRes = Res.string.badge_expert_description,
        icon = Icons.Default.Warning,
        badgeColor = Color.Red,
    ),
    UNSAFE(
        labelRes = Res.string.badge_unsafe,
        descriptionRes = Res.string.badge_unsafe_description,
        icon = Icons.Default.Close,
        badgeColor = Color.Magenta,
    ),
    SYSTEM(
        labelRes = Res.string.badge_system,
        descriptionRes = Res.string.badge_system_description,
        icon = Icons.Default.Android,
        badgeColor = Color.DarkGray,
    );

    companion object {
        fun byNameIgnoreCaseOrNull(input: String): AppBadgeInfo? {
            return entries.firstOrNull { it.name.equals(input, true) }
        }
    }
}
