package io.github.samolego.canta.data.tv

import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json

/**
 * Matches the connected device against the bundled ChistyTV profiles and
 * builds a "what to switch off" plan from the matching one.
 *
 * The catalog is shipped in the APK (`files/tv-profiles.json`, converted from the
 * ChistyTV project data) and parsed once.
 */
class TvProfileRepository {

    private companion object {
        const val TAG = "TvProfileRepository"
        const val CATALOG_PATH = "files/tv-profiles.json"

        /** Things that would change the home screen, which Canta doesn't do. */
        const val HOME_CATEGORY = "home"
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mutex = Mutex()

    private var catalog: TvProfileCatalog? = null

    internal fun setCatalogForTests(catalog: TvProfileCatalog?) {
        this.catalog = catalog
    }

    /** The parsed catalog, or null when the bundled file is unreadable. */
    suspend fun catalog(): TvProfileCatalog? = mutex.withLock {
        catalog?.let { return it }
        return withContext(Dispatchers.Default) {
            val parsed = try {
                json.decodeFromString(
                    TvProfileCatalog.serializer(),
                    Res.readBytes(CATALOG_PATH).decodeToString(),
                )
            } catch (e: Exception) {
                LogUtils.e(TAG, "Could not read the bundled TV profiles", e)
                null
            }
            catalog = parsed
            parsed
        }
    }

    /** All profiles from the catalog, sorted by brand then by label. */
    suspend fun allProfiles(): List<TvProfileMatch> {
        val catalog = catalog() ?: return emptyList()
        return catalog.profiles
            .map { (id, profile) -> TvProfileMatch(id, profile) }
            .sortedWith(
                compareBy<TvProfileMatch> { it.profile.match.brand.normalized() }
                    .thenBy { it.label.normalized() }
                    .thenBy { it.id.normalized() }
            )
    }

    /**
     * The most specific profile matching [properties] (`brand`, `model`,
     * `name`, `device`, `sdk`, `fingerprint`), or null when none matches.
     */
    suspend fun match(properties: Map<String, String>): TvProfileMatch? {
        val catalog = catalog() ?: return null
        val brand = properties["brand"].normalized()
        val model = properties["model"].normalized()
        val name = properties["name"].normalized()
        val device = properties["device"].normalized()
        val sdk = properties["sdk"]?.trim()?.toIntOrNull()
        val fingerprint = properties["fingerprint"].normalized()

        var bestScore = -1
        var bestMatch: TvProfileMatch? = null
        var bestSpecific = false
        val brandOnly = mutableListOf<TvProfile>()
        for ((id, profile) in catalog.profiles) {
            val match = profile.match
            val profileBrands = match.brand.normalized()
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
            if (profileBrands.isNotEmpty() && brand !in profileBrands) continue
            if (match.sdkMin != null && sdk != null && sdk < match.sdkMin) continue
            if (match.sdkMax != null && sdk != null && sdk > match.sdkMax) continue
            val fingerprintPrefix = match.fingerprintPrefix.normalized()
            if (fingerprintPrefix.isNotEmpty() && fingerprint.isNotEmpty() &&
                !fingerprint.startsWith(fingerprintPrefix)
            ) {
                continue
            }

            val modelStrength = if (match.models.isNotEmpty()) {
                bestMatch(listOf(model, name), match.models)
            } else {
                MatchStrength.NONE
            }
            val deviceStrength = if (match.devices.isNotEmpty()) {
                bestMatch(listOf(device), match.devices)
            } else {
                MatchStrength.NONE
            }

            val hasModelList = match.models.isNotEmpty()
            val hasDeviceList = match.devices.isNotEmpty()
            val specific = when {
                hasModelList && hasDeviceList ->
                    modelStrength != MatchStrength.NONE || deviceStrength != MatchStrength.NONE
                hasModelList -> modelStrength != MatchStrength.NONE
                hasDeviceList -> deviceStrength != MatchStrength.NONE
                else -> false
            }
            if (hasModelList || hasDeviceList) {
                if (!specific) continue
            } else {
                brandOnly += profile
            }

            val score =
                modelStrength.modelScore +
                    deviceStrength.deviceScore +
                    (if (profileBrands.isNotEmpty()) 2 else 0) +
                    (if (sdk != null) 1 else 0)
            if (score > bestScore) {
                bestScore = score
                bestMatch = TvProfileMatch(id, profile)
                bestSpecific = specific
            }
        }

        // A model/device match is trusted as is. Otherwise use only what every
        // profile of this brand agrees on, like ChistyTV does.
        if (bestSpecific && bestMatch != null) return bestMatch
        if (brandOnly.isNotEmpty()) {
            val common = brandOnly
                .map { it.defaultPackages() }
                .reduce { acc, packages -> acc intersect packages }
            if (common.isNotEmpty()) {
                val brandName = properties["brand"]?.trim().orEmpty().ifBlank { "TV" }
                val synthetic = TvProfile(
                    match = TvMatch(brand = brandName),
                    platform = bestMatch?.profile?.platform.orEmpty(),
                    packages = common.associateWith { TvPackageRule(category = "other") },
                )
                return TvProfileMatch("brand-${brandName.normalized()}", synthetic)
            }
        }
        return bestMatch
    }

    /** Builds the switch-off plan for [match]. */
    fun plan(match: TvProfileMatch): TvPlan {
        val profile = match.profile
        val blocked = profile.neverDisable.toSet()
        val defaults = profile.defaultPackages().sorted()
        val optional = profile.packages.asSequence()
            .filter { (packageName, rule) ->
                packageName !in blocked && rule.category != HOME_CATEGORY && rule.ask
            }
            .map { it.key }
            .sorted()
            .toList()
        return TvPlan(
            match = match,
            defaultPackages = defaults,
            optionalPackages = optional,
        )
    }

    /** Packages safe to disable by default: not optional, not home/launcher, not protected. */
    private fun TvProfile.defaultPackages(): Set<String> {
        val blocked = neverDisable.toSet()
        return packages.asSequence()
            .filter { (packageName, rule) ->
                packageName !in blocked && rule.category != HOME_CATEGORY && !rule.ask
            }
            .map { it.key }
            .toSet()
    }
}

private enum class MatchStrength {
    EXACT,
    PREFIX,
    CONTAINS,
    NONE,
}

private val MatchStrength.modelScore: Int
    get() = when (this) {
        MatchStrength.EXACT -> 8
        MatchStrength.PREFIX -> 6
        MatchStrength.CONTAINS -> 5
        MatchStrength.NONE -> 0
    }

private val MatchStrength.deviceScore: Int
    get() = when (this) {
        MatchStrength.EXACT -> 4
        MatchStrength.PREFIX -> 3
        MatchStrength.CONTAINS -> 2
        MatchStrength.NONE -> 0
    }

private fun bestMatch(candidates: List<String>, values: List<String>): MatchStrength {
    var best = MatchStrength.NONE
    for (candidateRaw in candidates) {
        val candidate = candidateRaw.normalized()
        if (candidate.isEmpty()) continue
        for (valueRaw in values) {
            val value = valueRaw.normalized()
            if (value.isEmpty()) continue
            val strength = when {
                candidate == value -> MatchStrength.EXACT
                candidate.startsWith(value) || value.startsWith(candidate) -> MatchStrength.PREFIX
                candidate.contains(value) || value.contains(candidate) -> MatchStrength.CONTAINS
                else -> MatchStrength.NONE
            }
            if (strength.ordinal < best.ordinal) best = strength
            if (best == MatchStrength.EXACT) return best
        }
    }
    return best
}

private fun String?.normalized(): String = this?.trim()?.lowercase().orEmpty()
