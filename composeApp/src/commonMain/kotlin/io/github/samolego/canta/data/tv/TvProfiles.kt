package io.github.samolego.canta.data.tv

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement

/**
 * One TV model profile from the Clean Your TV community lists
 * (https://github.com/Gathin23/cleanyourtv, MIT), converted to JSON by the
 * Clean Your TV app. Only the fields Canta uses are modelled; unknown ones
 * are ignored.
 */
@Serializable
data class TvProfileCatalog(
    val schema: Int = 0,
    val upstreamCommit: String = "",
    val profiles: Map<String, TvProfile> = emptyMap(),
)

/** Everything known about one TV model: how to recognise it and what to switch off. */
@Serializable
data class TvProfile(
    val match: TvMatch = TvMatch(),
    val platform: String = "",
    val stockLaunchers: List<String> = emptyList(),
    val liveTv: String? = null,
    val setupWraith: String? = null,
    val quirks: List<String> = emptyList(),
    /** Packages the profile says must never be touched, even when listed as removable. */
    val neverDisable: List<String> = emptyList(),
    val suggestedDock: List<String> = emptyList(),
    val tested: TvTested? = null,
    val groups: Map<String, TvGroup> = emptyMap(),
    /** Package name to what to do with it. */
    val packages: Map<String, TvPackageRule> = emptyMap(),
    // Fields the upstream converter writes for a few profiles only; kept opaque.
    val leftOut: JsonElement? = null,
    val setupWraithStaysOn: Boolean? = null,
)

/** How to tell this profile's TV apart from others. */
@Serializable
data class TvMatch(
    val models: List<String> = emptyList(),
    val devices: List<String> = emptyList(),
    val brand: String = "",
    val sdkMin: Int? = null,
    val sdkMax: Int? = null,
    val fingerprintPrefix: String? = null,
)

@Serializable
data class TvGroup(
    val category: String = "",
    val ask: Boolean = false,
)

@Serializable
data class TvPackageRule(
    val category: String = "",
    /** Optional: the Clean Your TV app only switches it off when the user asks. */
    val ask: Boolean = false,
)

@Serializable
data class TvTested(
    val by: String? = null,
    val firmware: String? = null,
    val daysLivedWith: Int? = null,
    val rebootTested: Boolean = false,
)

/** A profile that matches the connected device. */
data class TvProfileMatch(
    val id: String,
    val profile: TvProfile,
) {
    /** A short human-readable name: brand + the model it was matched by. */
    val label: String
        get() = listOf(
            profile.match.brand.ifBlank { id },
            profile.match.models.firstOrNull()
                ?: profile.match.devices.firstOrNull()
                ?: profile.platform,
        ).filter { it.isNotBlank() }.joinToString(" ")
}

/** The apps a profile switches off by default, plus what it leaves optional. */
data class TvPlan(
    val match: TvProfileMatch,
    /** Packages safe to disable now (ask=false, not a launcher/home package). */
    val defaultPackages: List<String>,
    /** Packages the profile marks as optional (ask=true); never applied automatically. */
    val optionalPackages: List<String>,
)
