package io.github.samolego.canta.data.restore

import io.github.samolego.canta.data.AppBlobStorage
import io.github.samolego.canta.util.LogUtils
import io.github.samolego.canta.util.currentTimeMillis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** What the last change did, so it can be undone. */
@Serializable
enum class RestoreAction {
    /** Apps were disabled; undo enables them. */
    DISABLE,

    /** Apps were uninstalled for the user; undo reinstalls them. */
    UNINSTALL,
}

/**
 * The last state-changing action, kept so the user can put everything back
 * with one tap (the success dialog and Settings both offer it).
 *
 * @param packageNames packages the action succeeded on.
 * @param createdAt epoch milliseconds, for display.
 */
@Serializable
data class RestorePoint(
    val action: RestoreAction,
    val packageNames: List<String> = emptyList(),
    val createdAt: Long = 0,
)

/**
 * Persists the most recent [RestorePoint] as one JSON blob. Written after
 * every successful disable/uninstall; cleared by an undo.
 */
class RestorePointStore(private val storage: AppBlobStorage) {

    private companion object {
        const val TAG = "RestorePointStore"
        val json = Json { ignoreUnknownKeys = true }
    }

    private val mutex = Mutex()

    private val state = MutableStateFlow(load())

    /** The last action, or null when there is nothing to undo. */
    val current: StateFlow<RestorePoint?> = state.asStateFlow()

    /** Persists [point] and makes it current. */
    suspend fun save(point: RestorePoint) = mutex.withLock {
        val stamped = point.copy(createdAt = currentTimeMillis())
        try {
            storage.write(json.encodeToString(RestorePoint.serializer(), stamped).encodeToByteArray())
            state.value = stamped
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to persist the restore point", e)
        }
    }

    /** Forgets the current restore point. */
    suspend fun clear() = mutex.withLock {
        try {
            storage.write(ByteArray(0))
            state.value = null
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to clear the restore point", e)
        }
    }

    private fun load(): RestorePoint? {
        val bytes = try {
            storage.read()?.takeIf { it.isNotEmpty() }
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to read the restore point", e)
            null
        } ?: return null
        return try {
            json.decodeFromString(RestorePoint.serializer(), bytes.decodeToString())
        } catch (e: Exception) {
            LogUtils.e(TAG, "Failed to parse the restore point", e)
            null
        }
    }
}
