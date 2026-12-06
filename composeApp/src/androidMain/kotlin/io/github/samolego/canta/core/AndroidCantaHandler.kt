package io.github.samolego.canta.core

import android.content.Context
import androidx.compose.ui.graphics.ImageBitmap
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.data.install.ApkEntry
import io.github.samolego.canta.data.install.ApkInstallResult
import io.github.samolego.canta.data.install.InstallOptions
import io.github.samolego.canta.packages.OperationResult
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * The Android [CantaHandler]: picks one of the three backends from
 * [CantaSettings] and delegates everything to it.
 *
 * The backend is read once per process; the settings screen restarts the app
 * after a change (see [CantaPlatform.restartApp]), so no live switching is
 * needed here.
 */
class AndroidCantaHandler(
    context: Context,
    private val settings: CantaSettings,
) : CantaHandler, ManualAdbHandler {

    private val shizuku by lazy { ShizukuCantaHandler(context) }
    private val root by lazy { RootCantaHandler(context) }
    private val adb by lazy { AndroidAdbCantaHandler(context, DadbTransport()) }

    private val active: CantaHandler
        get() = when (settings.currentBackend()) {
            PrivilegeBackend.SHIZUKU -> shizuku
            PrivilegeBackend.ROOT -> root
            PrivilegeBackend.ADB -> adb
        }

    private val manualAdb: ManualAdbHandler?
        get() = when (settings.currentBackend()) {
            PrivilegeBackend.ADB -> adb
            else -> null
        }

    override val backend: PrivilegeBackend
        get() = settings.currentBackend()

    override val isAuthorized: Boolean
        get() = active.isAuthorized

    override val privilegeStatus: PrivilegeStatus
        get() = active.privilegeStatus

    override suspend fun loadApps(): List<AppInfo> = active.loadApps()

    override fun loadIcons(): Flow<Pair<String, ImageBitmap>> = active.loadIcons()

    override suspend fun canResetToFactory(packageName: String): Boolean =
        active.canResetToFactory(packageName)

    override fun uninstallApps(packageNames: List<String>, resetToFactory: Boolean): Flow<OperationResult> =
        active.uninstallApps(packageNames, resetToFactory)

    override fun reinstallApps(packageNames: List<String>): Flow<OperationResult> =
        active.reinstallApps(packageNames)

    override fun disableApps(packageNames: List<String>): Flow<OperationResult> =
        active.disableApps(packageNames)

    override fun enableApps(packageNames: List<String>): Flow<OperationResult> =
        active.enableApps(packageNames)

    override val supportsApkInstall: Boolean
        get() = active.supportsApkInstall

    override fun installApks(
        entries: List<ApkEntry>,
        options: InstallOptions,
    ): Flow<ApkInstallResult> = active.installApks(entries, options)

    override suspend fun packageExists(packageName: String): Boolean = active.packageExists(packageName)

    override suspend fun deviceProperties(): Map<String, String> = active.deviceProperties()

    override suspend fun openAppDetails(packageName: String) = active.openAppDetails(packageName)

    override val supportsTools: Boolean
        get() = settings.currentBackend() == PrivilegeBackend.ADB && adb.isAuthorized

    override suspend fun sendKey(keyCode: Int): Boolean =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.sendKey(keyCode) else false

    override suspend fun sendText(text: String): Boolean =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.sendText(text) else false

    override suspend fun takeScreenshot(): ByteArray? =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.takeScreenshot() else null

    override fun mirrorStream(width: Int, height: Int, bitRate: Int): Flow<ByteArray> =
        if (settings.currentBackend() == PrivilegeBackend.ADB) {
            adb.mirrorStream(width, height, bitRate)
        } else {
            emptyFlow()
        }

    override suspend fun readFile(path: String): ByteArray? =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.readFile(path) else null

    override suspend fun writeFile(path: String, bytes: ByteArray): Boolean =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.writeFile(path, bytes) else false

    override suspend fun runShell(command: String): String? =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.runShell(command) else null

    override suspend fun runShellCommand(command: String) =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.runShellCommand(command) else null

    override suspend fun deviceStats() =
        if (settings.currentBackend() == PrivilegeBackend.ADB) adb.deviceStats() else null

    override suspend fun requestAuthorization() = active.requestAuthorization()

    override val deviceDiscovery: DeviceDiscovery
        get() = active.deviceDiscovery

    override val requiresDeviceSelection: Boolean
        get() = active.requiresDeviceSelection

    override suspend fun availableDevices(): List<CantaDevice> = active.availableDevices()

    override suspend fun selectDevice(device: CantaDevice) = active.selectDevice(device)

    override suspend fun pickSystemDevice(): CantaDevice? = active.pickSystemDevice()

    override suspend fun availableUsers(): List<DeviceUser> = active.availableUsers()

    override val selectedUserId: Int?
        get() = active.selectedUserId

    override suspend fun selectUser(id: Int) = active.selectUser(id)

    override val connectionSupported: Boolean
        get() = active.connectionSupported

    override val lastConnectionFailure: DeviceConnectionFailure?
        get() = active.lastConnectionFailure

    override suspend fun connectToEndpoint(host: String, port: Int): Boolean =
        manualAdb?.connectToEndpoint(host, port) ?: false

    override suspend fun disconnectEndpoint() {
        manualAdb?.disconnectEndpoint()
    }

    override suspend fun discoverNearby(): List<CantaDevice> =
        manualAdb?.discoverNearby() ?: emptyList()
}
