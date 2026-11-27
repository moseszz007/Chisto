package io.github.samolego.canta.data

import io.github.samolego.canta.core.DEFAULT_ADB_PORT
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.data.bloat.DEFAULT_BLOAT_COMMITS_URL
import io.github.samolego.canta.data.bloat.DEFAULT_BLOAT_URL
import io.github.samolego.canta.data.proto.AppSettingsProto
import io.github.samolego.canta.data.proto.ProtoBlobStore
import io.github.samolego.canta.data.proto.SavedAdbDeviceProto
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/** Settings used when nothing has been stored yet. */
private val DEFAULT_SETTINGS = AppSettingsProto(
    autoUpdateBloatList = true,
    confirmBeforeUninstall = true,
)

/**
 * App settings, persisted as one protobuf-encoded [AppSettingsProto] in
 * [storage]; platforms only choose where that is. The URL flows already
 * resolve empty values to the defaults.
 */
class CantaSettings(storage: AppBlobStorage) {

    private val store =
        ProtoBlobStore(storage, AppSettingsProto.serializer(), DEFAULT_SETTINGS, "CantaSettings")

    private fun <T> field(read: (AppSettingsProto) -> T): Flow<T> = store.state.map(read)

    private suspend fun update(transform: (AppSettingsProto) -> AppSettingsProto) {
        store.update(transform)
    }

    val autoUpdateBloatListFlow = field { it.autoUpdateBloatList }
    val confirmBeforeUninstallFlow = field { it.confirmBeforeUninstall }
    val disableRiskDialogFlow = field { it.disableRiskDialog }
    val latestCommitHashFlow = field { it.latestBloatCommitHash }
    val bloatListUrlFlow = field { it.bloatListUrl.ifEmpty { DEFAULT_BLOAT_URL } }
    val commitsUrlFlow = field { it.commitsUrl.ifEmpty { DEFAULT_BLOAT_COMMITS_URL } }
    val allowUnsafeUninstallsFlow = field { it.allowUnsafeUninstalls }
    val hideSuccessDialogFlow = field { it.hideSuccessDialog }
    val authEnabledFlow = field { it.authEnabled }
    val backendFlow = field { it.backend() }
    val adbHostFlow = field { it.adbHost }
    val adbPortFlow = field { it.adbPort.takeIf { port -> port > 0 } ?: DEFAULT_ADB_PORT }
    val savedAdbDevicesFlow = field { it.savedAdbDevices }
    val useUninstallFlow = field { it.useUninstall }

    /** The backend stored right now; safe to call without a coroutine (the store loads eagerly). */
    fun currentBackend(): PrivilegeBackend = store.state.value.backend()

    /** Last ADB address entered by the user, or empty. */
    fun currentAdbHost(): String = store.state.value.adbHost

    /** Last ADB port entered by the user, or [DEFAULT_ADB_PORT]. */
    fun currentAdbPort(): Int = store.state.value.adbPort.takeIf { it > 0 } ?: DEFAULT_ADB_PORT

    /** Saved ADB endpoints, newest last. */
    fun currentSavedAdbDevices(): List<SavedAdbDeviceProto> = store.state.value.savedAdbDevices

    suspend fun setAutoUpdateBloatList(autoUpdate: Boolean) = update { it.copy(autoUpdateBloatList = autoUpdate) }
    suspend fun setConfirmBeforeUninstall(needsConfirm: Boolean) = update { it.copy(confirmBeforeUninstall = needsConfirm) }
    suspend fun setDisableRiskDialog(disable: Boolean) = update { it.copy(disableRiskDialog = disable) }
    suspend fun setLatestCommitHash(hash: String) = update { it.copy(latestBloatCommitHash = hash) }
    suspend fun setBloatListUrl(url: String) = update { it.copy(bloatListUrl = url) }
    suspend fun setCommitsUrl(url: String) = update { it.copy(commitsUrl = url) }
    suspend fun setAllowUnsafeUninstalls(allow: Boolean) = update { it.copy(allowUnsafeUninstalls = allow) }
    suspend fun setHideSuccessDialog(hide: Boolean) = update { it.copy(hideSuccessDialog = hide) }
    suspend fun setAuthEnabled(enabled: Boolean) = update { it.copy(authEnabled = enabled) }
    suspend fun setBackend(backend: PrivilegeBackend) = update { it.copy(privilegeBackend = backend.name) }
    suspend fun setAdbEndpoint(host: String, port: Int) = update {
        it.copy(adbHost = host, adbPort = port.coerceIn(1, 65535))
    }
    suspend fun setUseUninstall(useUninstall: Boolean) = update { it.copy(useUninstall = useUninstall) }

    /** Remembers a device the user connected to; duplicates by host and port are merged. */
    suspend fun addSavedAdbDevice(host: String, port: Int, name: String = "") = update { current ->
        val cleanHost = host.trim()
        if (cleanHost.isEmpty()) return@update current
        val cleanPort = port.takeIf { it in 1..65535 } ?: DEFAULT_ADB_PORT
        val cleanName = name.trim()
        val exists = current.savedAdbDevices.any { it.host == cleanHost && it.port == cleanPort }
        val devices = if (exists) {
            current.savedAdbDevices.map {
                if (it.host == cleanHost && it.port == cleanPort) {
                    it.copy(name = cleanName.ifBlank { it.name })
                } else {
                    it
                }
            }
        } else {
            current.savedAdbDevices + SavedAdbDeviceProto(cleanHost, cleanPort, cleanName)
        }
        current.copy(savedAdbDevices = devices.takeLast(MAX_SAVED_ADB_DEVICES))
    }

    suspend fun removeSavedAdbDevice(host: String, port: Int) = update { current ->
        current.copy(
            savedAdbDevices = current.savedAdbDevices.filterNot { it.host == host && it.port == port },
        )
    }
}

/** Oldest saved endpoints are dropped beyond this count. */
private const val MAX_SAVED_ADB_DEVICES = 20

/** The stored backend name resolved to the enum, Shizuku when unknown or unset. */
private fun AppSettingsProto.backend(): PrivilegeBackend =
    PrivilegeBackend.entries.firstOrNull { it.name == privilegeBackend } ?: PrivilegeBackend.SHIZUKU
