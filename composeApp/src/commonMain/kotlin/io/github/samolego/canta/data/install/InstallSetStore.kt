package io.github.samolego.canta.data.install

import io.github.samolego.canta.data.AppBlobStorage
import io.github.samolego.canta.util.LogUtils
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlin.random.Random

/**
 * Named install sets. Only metadata lives here; APK files stay in the app's
 * private `apk-set` folder. The previous single-set format is migrated into
 * one unnamed set on first read.
 */
class InstallSetStore(private val storage: AppBlobStorage) {

    private companion object {
        const val TAG = "InstallSetStore"
        val json = Json { ignoreUnknownKeys = true }
    }

    private val mutex = Mutex()

    private val stateFlow = MutableStateFlow(load())

    val state: StateFlow<InstallSetsState> = stateFlow.asStateFlow()

    /** Appends [newEntries] to the active set, creating one when needed. */
    suspend fun addEntries(newEntries: List<ApkEntry>) = update { current ->
        val active = current.active
        if (active == null) {
            val set = ApkSet(id = newId(), entries = newEntries)
            current.copy(sets = current.sets + set, activeId = set.id)
        } else {
            val known = active.entries.mapTo(mutableSetOf()) { it.id }
            val added = newEntries.filter { it.id !in known }
            val updated = active.copy(entries = active.entries + added)
            current.copy(sets = current.sets.map { if (it.id == active.id) updated else it })
        }
    }

    /** Creates a set and makes it active; returns its id. */
    suspend fun createSet(name: String): String {
        val id = newId()
        update { it.copy(sets = it.sets + ApkSet(id = id, name = name.trim()), activeId = id) }
        return id
    }

    suspend fun renameSet(id: String, name: String) = update { current ->
        current.copy(
            sets = current.sets.map {
                if (it.id == id) it.copy(name = name.trim()) else it
            }
        )
    }

    suspend fun deleteSet(id: String) = update { current ->
        val remaining = current.sets.filterNot { it.id == id }
        current.copy(
            sets = remaining,
            activeId = if (current.activeId == id) remaining.firstOrNull()?.id.orEmpty() else current.activeId,
        )
    }

    suspend fun selectSet(id: String) = update { current ->
        if (current.sets.any { it.id == id }) current.copy(activeId = id) else current
    }

    suspend fun removeEntry(entryId: String) = update { current ->
        val active = current.active ?: return@update current
        current.copy(
            sets = current.sets.map {
                if (it.id == active.id) it.copy(entries = it.entries.filterNot { entry -> entry.id == entryId }) else it
            }
        )
    }

    suspend fun clearActive() = update { current ->
        val active = current.active ?: return@update current
        current.copy(
            sets = current.sets.map {
                if (it.id == active.id) it.copy(entries = emptyList()) else it
            }
        )
    }

    private suspend fun update(transform: (InstallSetsState) -> InstallSetsState) = mutex.withLock {
        val updated = transform(stateFlow.value)
        try {
            storage.write(json.encodeToString(InstallSetsState.serializer(), updated).encodeToByteArray())
            stateFlow.value = updated
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to persist the install sets", e)
        }
    }

    private fun load(): InstallSetsState {
        val bytes = try {
            storage.read()?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to read the install sets", e)
            null
        } ?: return InstallSetsState()

        return try {
            val text = bytes.decodeToString()
            val root = json.parseToJsonElement(text).jsonObject
            // Older builds stored a bare {"entries": [...]} object.
            if ("entries" in root && "sets" !in root) {
                val legacy = json.decodeFromString(LegacyApkSet.serializer(), text)
                if (legacy.entries.isEmpty()) {
                    InstallSetsState()
                } else {
                    val set = ApkSet(id = newId(), entries = legacy.entries)
                    InstallSetsState(sets = listOf(set), activeId = set.id)
                }
            } else {
                json.decodeFromString(InstallSetsState.serializer(), text)
            }
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to parse the install sets", e)
            InstallSetsState()
        }
    }

    private fun newId(): String =
        currentTimeMillis().toString(36) + "-" + Random.nextInt(1_000_000).toString(36)
}
