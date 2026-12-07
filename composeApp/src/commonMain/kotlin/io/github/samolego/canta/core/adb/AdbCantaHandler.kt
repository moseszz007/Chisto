package io.github.samolego.canta.core.adb

import androidx.compose.ui.graphics.ImageBitmap
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.DeviceConnectionFailure
import io.github.samolego.canta.core.DeviceStats
import io.github.samolego.canta.core.DeviceUser
import io.github.samolego.canta.core.ShellExecution
import io.github.samolego.canta.data.app.AppInfo
import io.github.samolego.canta.packages.OperationResult
import io.github.samolego.canta.packages.PackageDetails
import io.github.samolego.canta.packages.canResetToFactory
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.mapNotNull
import org.jetbrains.compose.resources.decodeToImageBitmap

/**
 * Everything the ADB-backed handlers (desktop via dadb, web via WebUSB) share.
 * All package work goes through the on-device [AdbHelper]; subclasses only
 * implement discovering and connecting devices.
 */
abstract class AdbCantaHandler(protected val transport: AdbTransport) : CantaHandler {

    private companion object {
        const val TAG = "AdbCantaHandler"
        const val ICON_SIZE_PX = 96
        val REGEX_GETPROP = Regex("""^\[([^]]+)]: \[(.*)]$""", RegexOption.MULTILINE)
    }

    private val helper = AdbHelper(transport, onConnectionLost = ::handleConnectionLost)

    /** The packages from the last [loadApps], for lookups that need no device round trip. */
    private var packages: Map<String, PackageDetails> = emptyMap()

    override val selectedUserId: Int
        get() = helper.userId

    /** Whether a device is connected and the transport can reach it. */
    protected abstract val isConnected: Boolean

    /** Called when the ADB transport fails; subclasses should mark the device disconnected. */
    protected open fun handleConnectionLost() {}

    override val isAuthorized: Boolean
        get() = isConnected

    final override var lastConnectionFailure: DeviceConnectionFailure? = null
        protected set

    /**
     * Call once a device is connected: sets up the helper, without which
     * nothing works. Returns false (with [lastConnectionFailure] set) if the
     * device is too old for it or it can't be set up; the caller should then
     * drop the connection. The managed user is reset to the device's current one
     * unless [preserveUserId] is set (used by transparent reconnects).
     */
    protected suspend fun onConnected(preserveUserId: Boolean = false): Boolean {
        packages = emptyMap()
        devicePropertiesCache = null
        // A different device (or a restarted adbd) may not have the helper.
        helper.resetInstallState()
        if (!preserveUserId) helper.userId = helper.currentUserId() ?: 0
        lastConnectionFailure = when {
            !helper.supportsDevice() -> DeviceConnectionFailure.UnsupportedAndroidVersion
            !helper.ensureInstalled() -> DeviceConnectionFailure.HelperUnavailable
            else -> return true
        }
        return false
    }

    override suspend fun availableUsers(): List<DeviceUser> = if (isConnected) helper.users() else emptyList()

    override suspend fun selectUser(id: Int) {
        helper.userId = id
        packages = emptyMap()
    }

    override suspend fun loadApps(): List<AppInfo> {
        if (!isConnected) return emptyList()
        val details = helper.packages()
        if (details == null) {
            LogUtils.w(TAG, "Could not read packages from the helper")
            return emptyList()
        }
        packages = details.associateBy { it.packageName }
        return details.map { AppInfo(it) }
    }

    override fun loadIcons(): Flow<Pair<String, ImageBitmap>> {
        if (!isConnected) return emptyFlow()
        return helper.icons(ICON_SIZE_PX)
            .mapNotNull { icon ->
                runCatching { icon.packageName to icon.png.decodeToImageBitmap() }
                    .onFailure { LogUtils.w(TAG, "Undecodable icon for '${icon.packageName}': $it") }
                    .getOrNull()
            }
            .flowOn(Dispatchers.Default) // Decoding PNGs is CPU work; keep it off the UI thread.
    }

    override suspend fun canResetToFactory(packageName: String): Boolean =
        packages[packageName]?.canResetToFactory == true

    override fun uninstallApps(packageNames: List<String>, resetToFactory: Boolean): Flow<OperationResult> =
        if (isConnected) helper.uninstall(packageNames, resetToFactory) else emptyFlow()

    override fun reinstallApps(packageNames: List<String>): Flow<OperationResult> =
        if (isConnected) helper.reinstall(packageNames) else emptyFlow()

    override fun disableApps(packageNames: List<String>): Flow<OperationResult> =
        if (isConnected) helper.disable(packageNames) else emptyFlow()

    override fun enableApps(packageNames: List<String>): Flow<OperationResult> =
        if (isConnected) helper.enable(packageNames) else emptyFlow()

    /** Cached result of `getprop`, parsed once per connection. */
    private var devicePropertiesCache: Map<String, String>? = null

    override suspend fun deviceProperties(): Map<String, String> {
        devicePropertiesCache?.let { return it }
        if (!isConnected) return emptyMap()
        val output = runCatching { transport.shell("getprop").stdout }
            .onFailure { if (it is Exception && it !is ShellCommandException) handleConnectionLost() }
            .getOrDefault("")
        val all = buildMap {
            REGEX_GETPROP.findAll(output).forEach { put(it.groupValues[1], it.groupValues[2]) }
        }
        val wanted = mapOf(
            "manufacturer" to all["ro.product.manufacturer"].orEmpty(),
            "brand" to all["ro.product.brand"].orEmpty(),
            "model" to all["ro.product.model"].orEmpty(),
            "name" to all["ro.product.name"].orEmpty(),
            "device" to all["ro.product.device"].orEmpty(),
            "sdk" to all["ro.build.version.sdk"].orEmpty(),
            "fingerprint" to all["ro.build.fingerprint"].orEmpty(),
        )
        if (wanted["model"].isNullOrBlank() && wanted["device"].isNullOrBlank()) return emptyMap()
        devicePropertiesCache = wanted
        return wanted
    }

    override suspend fun packageExists(packageName: String): Boolean {
        if (!isConnected) return false
        if (packages.isEmpty()) loadApps()
        return packageName in packages
    }

    override suspend fun openAppDetails(packageName: String) {
        if (!isConnected) return
        if (packageName.any { !it.isLetterOrDigit() && it != '.' && it != '_' }) {
            LogUtils.w(TAG, "Refusing to open app details for suspicious package name")
            return
        }
        runCatching {
            transport.shell(
                "am start --user ${helper.userId} -a android.settings.APPLICATION_DETAILS_SETTINGS -d package:$packageName"
            )
        }.onFailure {
            LogUtils.e(TAG, "Failed to open app details for '$packageName'", it)
            if (it is Exception && it !is ShellCommandException) handleConnectionLost()
        }
    }

    override val supportsTools: Boolean
        get() = isConnected

    override suspend fun sendKey(keyCode: Int): Boolean =
        if (!isConnected) false
        else runCatching { transport.shell("input keyevent $keyCode").exitCode == 0 }.getOrDefault(false)

    override suspend fun sendText(text: String): Boolean {
        if (!isConnected || text.isEmpty()) return false
        val escaped = text
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("$", "\\$")
            .replace("`", "\\`")
            .replace(" ", "%s")
        return runCatching {
            transport.shell("input text \"$escaped\"").exitCode == 0
        }.getOrDefault(false)
    }

    override suspend fun takeScreenshot(): ByteArray? {
        if (!isConnected) return null
        return runCatching { transport.shellBytes("screencap -p") }.getOrNull()
    }

    override fun mirrorStream(width: Int, height: Int, bitRate: Int): Flow<ByteArray> {
        if (!isConnected) return emptyFlow()
        val base = "screenrecord --output-format=h264 --size ${width}x$height " +
            "--bit-rate $bitRate --time-limit 180"
        // `-` is the documented stdout target, but some TV firmwares only
        // accept a real path; try the usual aliases before giving up.
        return flow {
            for (target in listOf("-", "/dev/stdout", "/proc/self/fd/1")) {
                var emitted = false
                var h264 = false
                runCatching {
                    transport.shellStream("$base $target").collect { chunk ->
                        if (!emitted && chunk.isNotEmpty()) {
                            h264 = chunk.containsStartCode()
                        }
                        emitted = true
                        emit(chunk)
                    }
                }
                if (emitted && h264) break
            }
        }
    }

    private fun ByteArray.containsStartCode(): Boolean {
        for (i in 0..size - 3) {
            if (this[i] == 0.toByte() && this[i + 1] == 0.toByte()) {
                if (this[i + 2] == 1.toByte()) return true
                if (i + 3 < size && this[i + 2] == 0.toByte() && this[i + 3] == 1.toByte()) return true
            }
        }
        return false
    }

    override suspend fun readFile(path: String): ByteArray? {
        if (!isConnected) return null
        return runCatching { transport.shellBytes("cat ${shellQuote(path)}") }.getOrNull()
    }

    override suspend fun writeFile(path: String, bytes: ByteArray): Boolean {
        if (!isConnected) return false
        return runCatching {
            transport.push(bytes, path, 0b110_100_100)
            true
        }.getOrDefault(false)
    }

    override suspend fun runShell(command: String): String? {
        val result = runShellCommand(command) ?: return null
        return buildString {
            if (result.stdout.isNotBlank()) append(result.stdout)
            if (result.stderr.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(result.stderr)
            }
            if (isEmpty()) append("exit ${result.exitCode}")
        }
    }

    override suspend fun runShellCommand(command: String): ShellExecution? {
        if (!isConnected || command.isBlank()) return null
        return runCatching {
            val result = transport.shell(command)
            ShellExecution(result.stdout, result.stderr, result.exitCode)
        }.getOrNull()
    }

    override suspend fun deviceStats(): DeviceStats? {
        if (!isConnected) return null
        val props = deviceProperties()
        val batteryRaw = shellOutput("dumpsys battery")
        val level = Regex("(?m)^\\s*level:\\s*(\\d+)").find(batteryRaw)?.groupValues?.get(1)
        val temperature = Regex("(?m)^\\s*temperature:\\s*(\\d+)")
            .find(batteryRaw)?.groupValues?.get(1)?.toIntOrNull()?.div(10f)
        val battery = buildString {
            if (level != null) append("$level%")
            if (temperature != null) {
                if (isNotEmpty()) append(" · ")
                append("$temperature°C")
            }
        }

        val df = shellOutput("df -h /data")
        val dfLine = df.lineSequence().lastOrNull { it.contains("/data") }
            ?: df.lineSequence().drop(1).lastOrNull { it.isNotBlank() }
        val storage = dfLine?.split(Regex("\\s+"))?.filter { it.isNotBlank() }
            ?.takeIf { it.size >= 5 }
            ?.let { "${it[2]} / ${it[1]}" }

        val memInfo = shellOutput("cat /proc/meminfo")
        val totalKb = Regex("MemTotal:\\s*(\\d+)").find(memInfo)?.groupValues?.get(1)?.toLongOrNull()
        val availableKb = Regex("MemAvailable:\\s*(\\d+)").find(memInfo)?.groupValues?.get(1)?.toLongOrNull()
        val memory = if (totalKb != null && availableKb != null) {
            "${formatKb(totalKb - availableKb)} / ${formatKb(totalKb)}"
        } else {
            ""
        }

        val ip = Regex("src (\\d+\\.\\d+\\.\\d+\\.\\d+)")
            .find(shellOutput("ip route get 1.1.1.1"))
            ?.groupValues?.get(1)
            .orEmpty()
        val uptimeSeconds = shellOutput("cat /proc/uptime")
            .trim().substringBefore(' ').toDoubleOrNull()

        val model = listOf(props["brand"].orEmpty(), props["model"].orEmpty())
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .ifBlank { props["model"].orEmpty() }

        return DeviceStats(
            model = model.ifBlank { "Android" },
            androidVersion = shellOutput("getprop ro.build.version.release").trim(),
            sdk = props["sdk"].orEmpty(),
            ipAddress = ip,
            battery = battery,
            storage = storage.orEmpty(),
            memory = memory,
            uptime = formatUptime(uptimeSeconds),
        )
    }

    private suspend fun shellOutput(command: String): String =
        runCatching { transport.shell(command).stdout }.getOrDefault("")

    private fun shellQuote(value: String): String =
        "'" + value.replace("'", "'\\''") + "'"

    private fun formatKb(kb: Long): String {
        val mb = kb / 1024
        return if (mb >= 1024) "${mb / 1024} GB" else "$mb MB"
    }

    private fun formatUptime(seconds: Double?): String {
        if (seconds == null) return ""
        val total = seconds.toLong()
        val days = total / 86_400
        val hours = (total % 86_400) / 3_600
        val minutes = (total % 3_600) / 60
        return buildString {
            if (days > 0) append("${days}d ")
            if (hours > 0 || days > 0) append("${hours}h ")
            append("${minutes}m")
        }.trim()
    }
}
