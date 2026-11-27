package io.github.samolego.canta.data.bloat

import io.github.samolego.canta.data.AppBlobStorage
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.util.LogUtils
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put

/**
 * Russian descriptions of the bloat-list apps.
 *
 * Most texts ship in the APK (`files/uad_lists_ru.json`, machine-translated
 * from the English UAD list). Apps that appeared after that file was generated
 * are translated on demand and cached in [storage], so they are translated
 * once and stay Russian offline afterwards.
 *
 * Any network problem just leaves the English text from the UAD list in place.
 */
class RussianDescriptions(
    private val storage: AppBlobStorage,
    private val client: HttpClient,
) {

    private companion object {
        const val TAG = "RussianDescriptions"
        const val BUNDLED_PATH = "files/uad_lists_ru.json"
        const val TRANSLATE_URL = "https://translate.googleapis.com/translate_a/single"
        const val SEPARATOR = "\u00a7\u00a7\u00a7"
        const val BATCH_CHARS = 900
    }

    private val mutex = Mutex()
    private var descriptions: Map<String, String>? = null

    /** Translations received at runtime and not present in the bundled file. */
    private val extra = mutableMapOf<String, String>()

    /** Bundled translations plus the cached runtime ones. */
    suspend fun load(): Map<String, String> = mutex.withLock {
        descriptions?.let { return it }
        val merged = withContext(Dispatchers.Default) {
            val bundled = runCatching {
                parseDescriptions(Res.readBytes(BUNDLED_PATH).decodeToString())
            }
                .onFailure { LogUtils.w(TAG, "Could not read the bundled Russian descriptions: ${it.message}") }
                .getOrDefault(emptyMap())
            val cached = runCatching {
                storage.read()?.decodeToString()?.let(::parseDescriptions)
            }
                .onFailure { LogUtils.w(TAG, "Could not read the cached Russian descriptions: ${it.message}") }
                .getOrNull()
                .orEmpty()
            extra.putAll(cached)
            bundled + cached
        }
        descriptions = merged
        merged
    }

    /**
     * Translates the [missing] English descriptions and caches the result.
     * Returns only the texts that were translated successfully.
     */
    suspend fun translate(missing: Map<String, String>): Map<String, String> {
        if (missing.isEmpty()) return emptyMap()
        val translated = mutableMapOf<String, String>()
        for (batch in makeBatches(missing)) {
            val joined = batch.joinToString(" $SEPARATOR ") { it.value }
            val parts = translateText(joined)
                ?.split(SEPARATOR)
                ?.map { it.trim() }
            if (parts != null && parts.size == batch.size && parts.all { it.isNotEmpty() }) {
                batch.zip(parts).forEach { (entry, text) -> translated[entry.key] = text }
            } else {
                // A separator got lost: translate one by one so texts cannot mix up.
                for (entry in batch) {
                    translateText(entry.value)?.trim()?.takeIf { it.isNotEmpty() }
                        ?.let { translated[entry.key] = it }
                }
            }
        }
        if (translated.isNotEmpty()) remember(translated)
        return translated
    }

    private suspend fun remember(translated: Map<String, String>) = mutex.withLock {
        extra.putAll(translated)
        descriptions = (descriptions ?: emptyMap()) + translated
        val json = buildJsonObject { extra.forEach { (packageName, text) -> put(packageName, text) } }
        runCatching { storage.write(json.toString().encodeToByteArray()) }
            .onFailure { LogUtils.w(TAG, "Could not cache the translated descriptions: ${it.message}") }
    }

    private suspend fun translateText(text: String): String? = runCatching {
        val raw = client.get(TRANSLATE_URL) {
            header("User-Agent", "Mozilla/5.0")
            parameter("client", "gtx")
            parameter("sl", "en")
            parameter("tl", "ru")
            parameter("dt", "t")
            parameter("q", text)
        }.bodyAsText()
        Json.parseToJsonElement(raw).jsonArray
            .first().jsonArray
            .mapNotNull { part -> runCatching { part.jsonArray.first().jsonPrimitive.content }.getOrNull() }
            .joinToString("")
    }
        .onFailure { LogUtils.w(TAG, "Could not translate an app description: ${it.message}") }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }

    private fun makeBatches(missing: Map<String, String>): List<List<Map.Entry<String, String>>> {
        val batches = mutableListOf<MutableList<Map.Entry<String, String>>>()
        var batch = mutableListOf<Map.Entry<String, String>>()
        var size = 0
        for (entry in missing.entries) {
            if (batch.isNotEmpty() && size + entry.value.length > BATCH_CHARS) {
                batches += batch
                batch = mutableListOf()
                size = 0
            }
            batch += entry
            size += entry.value.length + SEPARATOR.length + 2
        }
        if (batch.isNotEmpty()) batches += batch
        return batches
    }

    private fun parseDescriptions(json: String): Map<String, String> =
        Json.parseToJsonElement(json)
            .jsonObject
            .mapNotNull { (packageName, value) ->
                runCatching { value.jsonPrimitive }
                    .getOrNull()
                    ?.takeIf { it.isString }
                    ?.let { packageName to it.content }
            }
            .toMap()
}
