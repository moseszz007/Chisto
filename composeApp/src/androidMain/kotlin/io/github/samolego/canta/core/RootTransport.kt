package io.github.samolego.canta.core

import android.content.Context
import io.github.samolego.canta.core.adb.AdbTransport
import io.github.samolego.canta.core.adb.ShellCommandException
import io.github.samolego.canta.core.adb.ShellResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID
import kotlin.concurrent.thread

/**
 * [AdbTransport] that runs the same commands as a remote ADB shell, but
 * locally through `su -c`. This lets the root backend reuse [AdbHelper] and
 * the on-device helper APK: `app_process` then runs as uid 0.
 *
 * Every command is a separate `su` invocation; a session can't be kept open
 * because `su` doesn't expose one.
 */
class RootTransport(private val context: Context) : AdbTransport {

    /** Whether the last [probe] found a working `su` that grants uid 0. */
    @Volatile
    var hasRoot: Boolean = false
        private set

    /** Runs `id` as root once; returns whether root access works. Never throws. */
    suspend fun probe(): Boolean = withContext(Dispatchers.IO) {
        val result = try {
            run("id")
        } catch (e: Exception) {
            null
        }
        val rooted = result != null &&
            result.exitCode == 0 &&
            (result.stdout.contains("uid=0") || result.stderr.contains("uid=0"))
        hasRoot = rooted
        rooted
    }

    override suspend fun shell(command: String): ShellResult = withContext(Dispatchers.IO) {
        run(command)
    }

    override fun shellLines(command: String): Flow<String> = flow {
        val process = start(command)
        try {
            val stderr = StringBuilder()
            val stderrReader = thread(isDaemon = true) {
                process.errorStream.bufferedReader().forEachLine { stderr.appendLine(it) }
            }
            process.inputStream.bufferedReader().use { reader ->
                while (true) {
                    val line = reader.readLine() ?: break
                    emit(line)
                }
            }
            val exitCode = process.waitFor()
            stderrReader.join(1_000)
            if (exitCode != 0) {
                throw ShellCommandException(command, exitCode, stderr.toString())
            }
        } finally {
            process.destroy()
        }
    }.flowOn(Dispatchers.IO)

    /**
     * Pushes [bytes] to [remotePath]: the file is written to the app's cache
     * (which root can read) and then copied with `su`.
     */
    override suspend fun push(bytes: ByteArray, remotePath: String, mode: Int) {
        withContext(Dispatchers.IO) {
            val temp = File(context.cacheDir, "canta-push-${UUID.randomUUID()}")
            try {
                temp.writeBytes(bytes)
                val parent = remotePath.substringBeforeLast('/', missingDelimiterValue = "")
                val script = buildString {
                    if (parent.isNotEmpty()) append("mkdir -p ${shellQuote(parent)} && ")
                    append("cp ${shellQuote(temp.absolutePath)} ${shellQuote(remotePath)}")
                    append(" && chmod ${(mode and 0xFFF).toString(8)} ${shellQuote(remotePath)}")
                }
                val result = run(script)
                if (result.exitCode != 0) {
                    error("root push failed (${result.exitCode}): ${result.stderr.ifBlank { result.stdout }}")
                }
            } finally {
                temp.delete()
            }
        }
    }

    /** Starts `su -c [command]`, trying the usual binary locations. */
    private fun start(command: String): Process {
        val candidates = listOf("su", "/system/bin/su", "/system/xbin/su", "/sbin/su")
        var last: Exception? = null
        for (binary in candidates) {
            try {
                return ProcessBuilder(binary, "-c", command).start()
            } catch (e: Exception) {
                last = e
            }
        }
        throw IllegalStateException("su is not available", last)
    }

    /** Runs [command] as root and returns its output and exit code. */
    private fun run(command: String): ShellResult {
        val process = start(command)
        return try {
            val stderr = StringBuilder()
            val stderrReader = thread(isDaemon = true) {
                process.errorStream.bufferedReader().forEachLine { stderr.appendLine(it) }
            }
            val stdout = process.inputStream.bufferedReader().readText()
            val exitCode = process.waitFor()
            stderrReader.join(1_000)
            ShellResult(exitCode, stdout, stderr.toString())
        } finally {
            process.destroy()
        }
    }

    /** Wraps [value] in single quotes for the device shell. */
    private fun shellQuote(value: String): String = "'" + value.replace("'", "'\\''") + "'"
}
