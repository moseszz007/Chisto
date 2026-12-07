package io.github.samolego.canta.core

import android.content.Context
import android.os.Build
import io.github.samolego.canta.core.adb.AdbCantaHandler
import io.github.samolego.canta.data.app.AppInfo
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [CantaHandler] for a rooted device: the on-device helper is run through
 * `su` instead of Shizuku. The helper APK, package operations and icon
 * streaming are shared with the ADB backend ([AdbCantaHandler]).
 *
 * Root is probed in the background at startup; [requestAuthorization] retries
 * after the user grants root in their superuser app.
 */
class RootCantaHandler(
    context: Context,
    private val rootTransport: RootTransport = RootTransport(context),
) : AdbCantaHandler(rootTransport) {

    private val mutex = Mutex()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    private var ready = false

    init {
        scope.launch { connectInternal() }
    }

    override val backend: PrivilegeBackend
        get() = PrivilegeBackend.ROOT

    override val isConnected: Boolean
        get() = ready

    override val deviceDiscovery: DeviceDiscovery
        get() = DeviceDiscovery.None

    override val privilegeStatus: PrivilegeStatus
        get() = when {
            ready -> PrivilegeStatus.ACTIVE
            rootTransport.hasRoot -> PrivilegeStatus.NOT_AUTHORIZED
            else -> PrivilegeStatus.NOT_AVAILABLE
        }

    override suspend fun requestAuthorization() {
        connectInternal()
    }

    /** Probes root (and sets up the helper) before the first listing. */
    override suspend fun loadApps(): List<AppInfo> {
        connectInternal()
        return super.loadApps()
    }

    /** Probes root and sets up the helper; safe to call repeatedly. */
    private suspend fun connectInternal(): Boolean = mutex.withLock {
        if (ready) return true
        if (!rootTransport.probe()) return false
        if (!onConnected()) return false
        ready = true
        true
    }

    override suspend fun deviceProperties(): Map<String, String> = mapOf(
        "manufacturer" to Build.MANUFACTURER.orEmpty(),
        "brand" to Build.BRAND.orEmpty(),
        "model" to Build.MODEL.orEmpty(),
        "name" to Build.PRODUCT.orEmpty(),
        "device" to Build.DEVICE.orEmpty(),
        "sdk" to Build.VERSION.SDK_INT.toString(),
        "fingerprint" to Build.FINGERPRINT.orEmpty(),
    )
}
