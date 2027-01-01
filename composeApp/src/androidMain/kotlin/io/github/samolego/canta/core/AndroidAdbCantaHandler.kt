package io.github.samolego.canta.core

import android.content.Context
import dadb.AdbKeyPair
import dadb.Dadb
import io.github.samolego.canta.core.adb.AdbCantaHandler
import io.github.samolego.canta.core.adb.ShellCommandException
import io.github.samolego.canta.data.install.APK_SET_DIR
import io.github.samolego.canta.data.install.ApkEntry
import io.github.samolego.canta.data.install.ApkInstallResult
import io.github.samolego.canta.data.install.InstallOptions
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.zip.ZipFile

/**
 * [CantaHandler] for another device reached over ADB on the local network
 * (a TV, a box, a phone). No Shizuku and no root is needed on the target:
 * Canta connects with dadb, pushes the helper APK to `/data/local/tmp` and
 * runs it in the device shell.
 *
 * The user enters the address in [MainDialog.AdbConnect]; the first
 * connection shows the usual "Allow USB debugging?" prompt on the target.
 *
 * `adb pair` (Android 11+ wireless debugging with a code) is not implemented:
 * the target must expose network ADB (usually port 5555) or be paired first.
 */
class AndroidAdbCantaHandler(
    private val context: Context,
    private val dadbTransport: DadbTransport,
) : AdbCantaHandler(dadbTransport), ManualAdbHandler {

    private companion object {
        const val TAG = "AndroidAdbCantaHandler"
        const val CONNECT_TIMEOUT_MS = 8_000
        // Installs (dexopt on slow TV boxes) can take minutes without any output.
        const val SOCKET_TIMEOUT_MS = 120_000
        /** Refuse absurd files instead of trying to buffer them in memory. */
        const val MAX_APK_BYTES = 300L * 1024 * 1024
        /** Regular file, rw-r--r--; adbd expects the file type bits. */
        const val FILE_MODE = 0x8000 or 0b110_100_100
    }

    private val keyDirectory = File(context.filesDir, "adb")

    private val mutex = Mutex()

    @Volatile
    private var connected = false

    @Volatile
    private var lastHost: String? = null

    @Volatile
    private var lastPort: Int = 0

    init {
        // The transport calls this when a shell/push fails on the current connection.
        dadbTransport.reconnect = { reconnectInternal(force = true) }
    }

    override val backend: PrivilegeBackend
        get() = PrivilegeBackend.ADB

    override val isConnected: Boolean
        get() = connected

    override fun handleConnectionLost() {
        if (!connected) return
        connected = false
        val old = dadbTransport.connection
        dadbTransport.connection = null
        runCatching { old?.close() }
        if (lastConnectionFailure == null) {
            lastConnectionFailure = DeviceConnectionFailure.Unknown("ADB connection lost")
        }
        LogUtils.w(TAG, "ADB connection lost; reconnect to continue")
        if (lastHost != null) {
            GlobalScope.launch(Dispatchers.IO) { reconnectInternal() }
        }
    }

    override val deviceDiscovery: DeviceDiscovery
        get() = DeviceDiscovery.Manual

    override val privilegeStatus: PrivilegeStatus
        get() = if (connected) PrivilegeStatus.ACTIVE else PrivilegeStatus.NOT_AUTHORIZED

    override suspend fun connectToEndpoint(host: String, port: Int): Boolean =
        withContext(Dispatchers.IO) {
            mutex.withLock {
                connectLocked(host, port)
            }
        }

    private suspend fun connectLocked(host: String, port: Int, preserveUserId: Boolean = false): Boolean {
        lastConnectionFailure = null
        disconnectLocked()

        val candidate = try {
            Dadb.create(
                host,
                port,
                keyPair(),
                CONNECT_TIMEOUT_MS,
                SOCKET_TIMEOUT_MS,
            )
        } catch (e: Exception) {
            LogUtils.e(TAG, "Could not reach $host:$port", e)
            lastConnectionFailure = DeviceConnectionFailure.Unknown(e.message ?: e.toString())
            return false
        }

        try {
            // Fails when the device hasn't authorized this key yet or is unreachable.
            candidate.shell("echo ok")
        } catch (e: Exception) {
            LogUtils.e(TAG, "ADB handshake with $host:$port failed", e)
            lastConnectionFailure = DeviceConnectionFailure.Unknown(e.message ?: e.toString())
            runCatching { candidate.close() }
            return false
        }

        dadbTransport.connection = candidate
        if (!onConnected(preserveUserId = preserveUserId)) {
            runCatching { candidate.close() }
            dadbTransport.connection = null
            return false
        }
        connected = true
        lastHost = host
        lastPort = port
        LogUtils.i(TAG, "Connected over ADB to $host:$port")
        return true
    }

    override suspend fun disconnectEndpoint() = withContext(Dispatchers.IO) {
        mutex.withLock {
            lastHost = null
            lastPort = 0
            disconnectLocked()
        }
    }

    private suspend fun reconnectInternal(force: Boolean = false): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (connected && !force) return@withLock true
            val host = lastHost ?: return@withLock false
            val port = lastPort.takeIf { it > 0 } ?: return@withLock false
            LogUtils.i(TAG, "Reconnecting ADB to $host:$port")
            connectLocked(host, port, preserveUserId = true)
        }
    }

    override suspend fun discoverNearby(): List<CantaDevice> = discoverAdbEndpoints(context)

    private fun disconnectLocked() {
        dadbTransport.connection?.let { runCatching { it.close() } }
        dadbTransport.connection = null
        connected = false
    }

    /** APKs imported through the file picker are installed with `pm install`. */
    override val supportsApkInstall: Boolean = true

    // Ping/reconnect before each APK; retry the same APK once after a transport failure.
    override fun installApks(
        entries: List<ApkEntry>,
        options: InstallOptions,
    ): Flow<ApkInstallResult> =
        flow {
            for (entry in entries) {
                if (!ensureConnection()) {
                    emit(ApkInstallResult(entry, success = false, message = "ADB connection is not available"))
                    continue
                }
                var result = installOne(entry, options)
                if (!result.success && (isConnectionFailure(result.message) || lastConnectionFailure != null)) {
                    if (ensureConnection()) {
                        result = installOne(entry, options)
                    }
                }
                emit(result)
            }
        }.flowOn(Dispatchers.IO)

    private suspend fun ensureConnection(): Boolean {
        if (isConnected) {
            val ok = runCatching { transport.shell("echo ok").stdout.contains("ok", ignoreCase = true) }
                .getOrDefault(false)
            if (ok) return true
            handleConnectionLost()
        }
        return reconnectInternal()
    }

    private fun isConnectionFailure(message: String?): Boolean {
        val text = message.orEmpty().lowercase()
        if (text.contains("install_failed")) return false
        return listOf(
            "offline",
            "unauthorized",
            "connection",
            "socket",
            "closed",
            "broken pipe",
            "eof",
            "timeout",
            "no devices",
            "no adb device",
            "not connected",
            "device disconnected",
            "device offline",
            "connection reset",
            "connection lost",
        ).any { it in text }
    }

    /** `pm install` prints "Success" in varying case; some firmwares return a non-zero exit code anyway. */
    private fun installSucceeded(exitCode: Int, output: String): Boolean {
        val text = output.lowercase()
        if ("failure" in text) return false
        return "success" in text || exitCode == 0
    }

    private suspend fun installOne(entry: ApkEntry, options: InstallOptions): ApkInstallResult {
        val safeId = File(entry.id).name
        val file = File(File(context.filesDir, APK_SET_DIR), safeId)
        if (safeId != entry.id || !file.isFile) {
            return ApkInstallResult(entry, success = false, message = "APK file is missing")
        }
        if (file.length() > MAX_APK_BYTES) {
            return ApkInstallResult(entry, success = false, message = "APK is too large")
        }
        if (isSplitBundle(entry.name)) {
            return installBundle(entry, file, options)
        }
        val remote = "/data/local/tmp/canta-install-${System.currentTimeMillis()}.apk"
        return try {
            transport.push(file.readBytes(), remote, FILE_MODE)
            val flags = buildString {
                if (options.replace) append("-r ")
                if (options.allowDowngrade) append("-d ")
                if (options.grantPermissions) append("-g ")
            }
            val result = transport.shell("pm install $flags--user $selectedUserId $remote")
            val output = (result.stdout + "\n" + result.stderr).trim()
            val success = installSucceeded(result.exitCode, output)
            ApkInstallResult(
                entry = entry,
                success = success,
                message = if (success) "" else output.take(300).ifBlank {
                    "pm install exited with ${result.exitCode}"
                },
            )
        } catch (e: Exception) {
            LogUtils.e(TAG, "Could not install '${entry.name}'", e)
            if (e !is ShellCommandException) handleConnectionLost()
            ApkInstallResult(entry, success = false, message = e.message ?: e.toString())
        } finally {
            runCatching { transport.shell("rm -f $remote") }
        }
    }

    private fun isSplitBundle(name: String): Boolean {
        val lower = name.lowercase()
        return lower.endsWith(".apks") || lower.endsWith(".xapk") || lower.endsWith(".apkm")
    }

    /**
     * Installs APKS/XAPK/APKM bundles: every `*.apk` inside the archive is
     * pushed as a split and installed with one `pm install-multiple` call.
     */
    private suspend fun installBundle(
        entry: ApkEntry,
        file: File,
        options: InstallOptions,
    ): ApkInstallResult {
        val tempDir = File(context.cacheDir, "bundle-${entry.id}-${System.currentTimeMillis()}")
        val remoteFiles = mutableListOf<String>()
        return try {
            tempDir.mkdirs()
            val splits = mutableListOf<File>()
            ZipFile(file).use { zip ->
                val apkEntries = zip.entries().asSequence()
                    .filter { !it.isDirectory && it.name.endsWith(".apk", ignoreCase = true) }
                    .toList()
                apkEntries.forEachIndexed { index, zipEntry ->
                    val target = File(tempDir, "$index-${zipEntry.name.substringAfterLast('/')}")
                    zip.getInputStream(zipEntry).use { input ->
                        target.outputStream().use { output -> input.copyTo(output) }
                    }
                    splits += target
                }
            }
            if (splits.isEmpty()) {
                return ApkInstallResult(entry, success = false, message = "No APK splits in the bundle")
            }
            splits.forEachIndexed { index, split ->
                val remote = "/data/local/tmp/chisto-split-$index-${System.currentTimeMillis()}.apk"
                transport.push(split.readBytes(), remote, FILE_MODE)
                remoteFiles += remote
            }
            val flags = buildString {
                if (options.replace) append("-r ")
                if (options.allowDowngrade) append("-d ")
                if (options.grantPermissions) append("-g ")
            }
            val result = transport.shell(
                "pm install-multiple $flags--user $selectedUserId ${remoteFiles.joinToString(" ")}"
            )
            val output = (result.stdout + "\n" + result.stderr).trim()
            val success = installSucceeded(result.exitCode, output)
            ApkInstallResult(
                entry = entry,
                success = success,
                message = if (success) "" else output.take(300).ifBlank {
                    "pm install-multiple exited with ${result.exitCode}"
                },
            )
        } catch (e: Exception) {
            LogUtils.e(TAG, "Could not install bundle '${entry.name}'", e)
            ApkInstallResult(entry, success = false, message = e.message ?: e.toString())
        } finally {
            remoteFiles.forEach { runCatching { transport.shell("rm -f $it") } }
            runCatching { tempDir.deleteRecursively() }
        }
    }

    /** The persisted ADB key pair, generated on first use. */
    private fun keyPair(): AdbKeyPair {
        val privateKey = File(keyDirectory, "adbkey")
        val publicKey = File(keyDirectory, "adbkey.pub")
        if (!privateKey.exists() || !publicKey.exists()) {
            keyDirectory.mkdirs()
            AdbKeyPair.generate(privateKey, publicKey)
        }
        return AdbKeyPair.read(privateKey, publicKey)
    }
}
