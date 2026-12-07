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
)

data class TvCleanEntry(
    val packageName: String,
    val title: String,
    val note: String,
    val recommended: Boolean,
)

data class TvCleanGroup(
    val key: String,
    val entries: List<TvCleanEntry>,
)

data class TvCleanPlan(
    val platformNames: List<String>,
    val groups: List<TvCleanGroup>,
    val recommended: Set<String>,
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
        val installed = apps.asSequence().filter { !it.isUninstalled }.map { it.packageName }.toSet()
        val disabled = apps.asSequence().filter { it.isDisabled }.map { it.packageName }.toSet()
        val manufacturer = properties["manufacturer"].orEmpty()
        val brand = properties["brand"].orEmpty()

        val platforms = db.platforms.filter { p ->
            p.detectPackages.any { it in installed } ||
                (p.detectManufacturer != null && Regex(p.detectManufacturer, RegexOption.IGNORE_CASE).let {
                    it.containsMatchIn(manufacturer) || it.containsMatchIn(brand)
                })
        }
        val platformIds = setOf("any") + platforms.map { it.id }

        val entries = db.packages.filter { e ->
            e.id in installed &&
                e.platform in platformIds &&
                e.action != "keep" &&
                e.id !in disabled &&
                !Protect.isProtected(e.id) &&
                e.id !in PROTECTED_PACKAGES
        }

        val groups = entries
            .groupBy { it.group.ifBlank { "other" } }
            .toSortedMap(compareBy<String> { key -> GROUP_ORDER.indexOf(key).let { i -> if (i == -1) GROUP_ORDER.size else i } }.thenBy { it })
            .map { (key, items) ->
                TvCleanGroup(
                    key = key,
                    entries = items
                        .sortedWith(compareBy<TvCleanPackage> { it.title.ifBlank { it.id }.lowercase() }.thenBy { it.id.lowercase() })
                        .map { pkg ->
                            TvCleanEntry(
                                packageName = pkg.id,
                                title = pkg.title.ifBlank { pkg.id },
                                note = pkg.note.trim(),
                                recommended = pkg.action == "disable",
                            )
                        },
                )
            }

        val recommended = entries.filter { it.action == "disable" }.map { it.id }.toSet()
        val platformNames = platforms.map { it.name }
        return TvCleanPlan(
            platformNames = platformNames,
            groups = groups,
            recommended = recommended,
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
