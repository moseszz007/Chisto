package io.github.samolego.canta.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoDelete
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.tab_disabled
import io.github.samolego.canta.generated.resources.tab_installed
import io.github.samolego.canta.generated.resources.tab_uninstalled
import org.jetbrains.compose.resources.StringResource

/**
 * The app tabs:
 *  - [INSTALLED]: apps that are on and can be disabled (or uninstalled),
 *  - [DISABLED]: apps switched off for the user, which can be enabled again,
 *  - [UNINSTALLED]: apps removed for the user, which can be reinstalled.
 */
enum class AppsType(val icon: ImageVector, val label: StringResource) {
    INSTALLED(Icons.Default.AutoDelete, Res.string.tab_installed),
    DISABLED(Icons.Default.Block, Res.string.tab_disabled),
    UNINSTALLED(Icons.Default.DeleteForever, Res.string.tab_uninstalled);

    fun matches(app: AppInfo): Boolean = when (this) {
        INSTALLED -> !app.isUninstalled && !app.isDisabled
        DISABLED -> !app.isUninstalled && app.isDisabled
        UNINSTALLED -> app.isUninstalled
    }
}
