package io.github.samolego.canta.data.tv

import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.app.PROTECTED_PACKAGES
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class TvCleanDb(
    val version: Int = 0,
    val updated: String = "",
    @SerialName("lists_total") val listsTotal: Int = 0,
    val platforms: List<TvCleanPlatform> = emptyList(),
    val packages: List<TvCleanPackage> = emptyList(),
)

@Serializable
data class TvCleanPlatform(
    val id: String,
    val name: String,
    @SerialName("detect_packages") val detectPackages: List<String> = emptyList(),
    @SerialName("detect_manufacturer") val detectManufacturer: String? = null,
)

@Serializable
data class TvCleanPackage(
    val id: String,
    val platform: String = "any",
    val group: String = "",
    val action: String = "ask",
    val title: String = "",
    val note: String = "",
    val launcher: Boolean = false,
    val requires: List<String> = emptyList(),
    val lists: Int = 0,
)

data class TvCleanEntry(
    val packageName: String,
    val title: String,
    val note: String,
    val recommended: Boolean,
    val lists: Int = 0,
)

data class TvCleanGroup(
    val key: String,
    val entries: List<TvCleanEntry>,
)

data class TvCleanPlan(
    val platformNames: List<String>,
    val groups: List<TvCleanGroup>,
    val recommended: Set<String>,
    /** Installed apps the clean-up never offers: system, keep rules, remote/HDMI and user apps. */
    val kept: List<TvCleanEntry> = emptyList(),
    /** How many tested CleanYourTV lists the database was built from. */
    val listsTotal: Int = 0,
) {
    val totalCount: Int get() = groups.sumOf { it.entries.size }
}

class TvCleanRepository {

    private companion object {
        const val TAG = "TvCleanRepository"
        const val DB_PATH = "files/chistytv-packages.json"
        val GROUP_ORDER = listOf("ads", "telemetry", "apps", "updates", "streaming", "assistant", "other")
    }

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    private val mutex = Mutex()
    private var cachedDb: TvCleanDb? = null

    suspend fun db(): TvCleanDb? = mutex.withLock {
        cachedDb?.let { return it }
        return withContext(Dispatchers.Default) {
            val parsed = try {
                json.decodeFromString(
                    TvCleanDb.serializer(),
                    Res.readBytes(DB_PATH).decodeToString(),
                )
            } catch (e: Exception) {
                LogUtils.e(TAG, "Could not read the bundled ChistyTV package database", e)
                null
            }
            cachedDb = parsed
            parsed
        }
    }

    internal fun setDbForTests(db: TvCleanDb?) {
        cachedDb = db
    }

    suspend fun plan(properties: Map<String, String>, apps: List<AppInfo>): TvCleanPlan {
        val db = db() ?: return TvCleanPlan(emptyList(), emptyList(), emptySet())
        val present = apps.asSequence().filter { !it.isUninstalled }.map { it.packageName }.toSet()
        val disabled = apps.asSequence().filter { it.isDisabled }.map { it.packageName }.toSet()
        val manufacturer = properties["manufacturer"].orEmpty()
        val brand = properties["brand"].orEmpty()

        val platforms = db.platforms.filter { p ->
            p.detectPackages.any { it in present } ||
                (p.detectManufacturer != null && Regex(p.detectManufacturer, RegexOption.IGNORE_CASE).let {
                    it.containsMatchIn(manufacturer) || it.containsMatchIn(brand)
                })
        }
        val platformIds = setOf("any") + platforms.map { it.id }
        // A device-specific rule beats the generic (TVCleanzer-derived) entry for the same package.
        val candidates = db.packages.asSequence()
            .filter { it.platform in platformIds }
            .groupBy { it.id }
            .mapValues { (_, list) -> list.firstOrNull { it.platform != "any" } ?: list.first() }

        val entries = mutableListOf<Pair<String, TvCleanEntry>>()
        val kept = mutableListOf<TvCleanEntry>()
        for (app in apps) {
            if (app.isUninstalled || app.isDisabled) continue
            val id = app.packageName
            val pkg = candidates[id]
            val protected = id in PROTECTED_PACKAGES || Protect.isProtected(id)
            when {
                pkg != null && pkg.action == "keep" -> kept += TvCleanEntry(
                    packageName = id,
                    title = pkg.title.ifBlank { app.name },
                    note = pkg.note.trim(),
                    recommended = false,
                    lists = pkg.lists,
                )

                protected -> kept += TvCleanEntry(
                    packageName = id,
                    title = pkg?.title?.ifBlank { app.name } ?: app.name,
                    note = pkg?.note?.trim().orEmpty(),
                    recommended = false,
                    lists = pkg?.lists ?: 0,
                )

                pkg != null -> {
                    var recommended = pkg.action == "disable"
                    var note = pkg.note.trim()
                    // A list entry for a preinstalled app must not turn the owner's own app into "junk".
                    if (recommended && !app.isSystemApp) {
                        recommended = false
                        note = listOf(note, "Установлено вами или из магазина — уберите, только если не пользуетесь.")
                            .filter { it.isNotBlank() }
                            .joinToString(" ")
                    }
                    entries += (pkg.group.ifBlank { "other" }) to TvCleanEntry(
                        packageName = id,
                        title = pkg.title.ifBlank { app.name },
                        note = note,
                        recommended = recommended,
                        lists = pkg.lists,
                    )
                }

                else -> kept += TvCleanEntry(
                    packageName = id,
                    title = app.name,
                    note = "",
                    recommended = false,
                )
            }
        }

        val groups = entries
            .groupBy { it.first }
            .toSortedMap(compareBy<String> { key -> GROUP_ORDER.indexOf(key).let { i -> if (i == -1) GROUP_ORDER.size else i } }.thenBy { it })
            .map { (key, items) ->
                TvCleanGroup(
                    key = key,
                    entries = items
                        .map { it.second }
                        .sortedWith(
                            compareByDescending<TvCleanEntry> { it.lists }
                                .thenBy { it.title.lowercase() }
                                .thenBy { it.packageName.lowercase() },
                        ),
                )
            }

        val recommended = entries.asSequence().map { it.second }.filter { it.recommended }.map { it.packageName }.toSet()
        val keptSorted = kept
            .distinctBy { it.packageName }
            .sortedWith(compareBy<TvCleanEntry> { it.title.lowercase() }.thenBy { it.packageName.lowercase() })
        val platformNames = platforms.map { it.name }
        return TvCleanPlan(
            platformNames = platformNames,
            groups = groups,
            recommended = recommended,
            kept = keptSorted,
            listsTotal = db.listsTotal,
        )
    }

    object Protect {
        val patterns = listOf(
            "^android$",
            "^com\\.android\\.systemui$",
            "^com\\.android\\.settings$",
            "^com\\.android\\.tv\\.settings$",
            "packageinstaller",
            "inputmethod",
            "keyboard",
            "leanbackime",
            "\\.ime$",
            "tvinput",
            "tvcenter",
            "tv\\.service",
            "bluetooth",
            "remote",
            "factory",
            "fac$",
            "\\.hkcfac",
            "^com\\.android\\.vending$",
            "^com\\.google\\.android\\.gms$",
            "^com\\.google\\.android\\.gsf$",
            "setupwraith",
            "setupwizard",
            "provision",
            "networkstack",
            "wifi",
            "webview",
            "^com\\.cvte\\.tv\\.launcher",
        )

        private val regexes = patterns.map { Regex(it, RegexOption.IGNORE_CASE) }

        fun isProtected(pkg: String): Boolean = regexes.any { it.containsMatchIn(pkg) }
    }
}
