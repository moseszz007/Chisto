package io.github.samolego.canta.data.app

import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.filter_advanced
import io.github.samolego.canta.generated.resources.filter_any
import io.github.samolego.canta.generated.resources.filter_disabled
import io.github.samolego.canta.generated.resources.filter_expert
import io.github.samolego.canta.generated.resources.filter_recommended
import io.github.samolego.canta.generated.resources.filter_system
import io.github.samolego.canta.generated.resources.filter_unclassified
import io.github.samolego.canta.generated.resources.filter_unsafe
import io.github.samolego.canta.generated.resources.filter_user
import org.jetbrains.compose.resources.StringResource

/**
 * Filter for the app list.
 * @param name Name of the filter.
 * @param shouldShow Function to determine if the app should be shown.
 * @param labelRes Localized label for the filter menu.
 */
class Filter(
    val name: String,
    val shouldShow: (AppInfo) -> Boolean,
    val badgeInfo: AppBadgeInfo? = null,
    val labelRes: StringResource? = null,
) {
    companion object {
        private fun capitalize(value: String): String =
            value.lowercase().replaceFirstChar { it.uppercase() }

        /**
         * Filter to show all apps.
         */
        val any: Filter = Filter(name = "Any", shouldShow = { true }, labelRes = Res.string.filter_any)

        val user = Filter(
            name = "User",
            shouldShow = { app -> !app.isSystemApp },
            labelRes = Res.string.filter_user,
        )

        fun fromBadgeInfo(badgeInfo: AppBadgeInfo): Filter =
            availableFilters.firstOrNull { it.badgeInfo == badgeInfo }
                ?: Filter(
                    name = capitalize(badgeInfo.toString()),
                    shouldShow = { app -> app.badgeInfo == badgeInfo },
                    badgeInfo = badgeInfo,
                    labelRes = badgeInfo.filterLabelRes(),
                )

        /**
         * List of available filters.
         */
        val availableFilters: List<Filter>

        init {
            val removalFilters =
                AppBadgeInfo.entries.filter { AppBadgeInfo.SYSTEM != it }
                    .map { entry ->
                        Filter(
                            name = capitalize(entry.toString()),
                            shouldShow = { app -> app.badgeInfo == entry },
                            badgeInfo = entry,
                            labelRes = entry.filterLabelRes(),
                        )
                    }.toMutableList()
            removalFilters.add(0, any)

            removalFilters.add(1, user)

            val unclassified =
                Filter(
                    name = "Unclassified",
                    shouldShow = { app -> app.badgeInfo == null },
                    labelRes = Res.string.filter_unclassified,
                )
            removalFilters.add(2, unclassified)

            val disabled = Filter(
                name = "Disabled",
                shouldShow = { app -> app.isDisabled },
                labelRes = Res.string.filter_disabled,
            )
            removalFilters.add(3, disabled)

            availableFilters = removalFilters
        }
    }
}

/** Localized menu label for a badge filter. */
fun AppBadgeInfo.filterLabelRes(): StringResource = when (this) {
    AppBadgeInfo.RECOMMENDED -> Res.string.filter_recommended
    AppBadgeInfo.ADVANCED -> Res.string.filter_advanced
    AppBadgeInfo.EXPERT -> Res.string.filter_expert
    AppBadgeInfo.UNSAFE -> Res.string.filter_unsafe
    AppBadgeInfo.SYSTEM -> Res.string.filter_system
}
