package io.github.samolego.canta.core

import dadb.AdbShellPacket
import dadb.Dadb
import io.github.samolego.canta.core.adb.AdbTransport
import io.github.samolego.canta.core.adb.ShellCommandException
import io.github.samolego.canta.core.adb.ShellResult
import io.github.samolego.canta.core.adb.splitLines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import okio.Buffer

/**
 * [AdbTransport] over the currently selected dadb [connection]. dadb calls
 * block, so they run on [Dispatchers.IO].
 */
class DadbTransport : AdbTransport {

    @Volatile
    var connection: Dadb? = null

    /** Tries to re-establish the ADB connection after a transport failure. */
    var reconnect: (suspend () -> Boolean)? = null

    override suspend fun shell(command: String): ShellResult = withContext(Dispatchers.IO) {
        runShell(command)
    }

    private suspend fun runShell(command: String): ShellResult {
        try {
            val response = connected().shell(command)
            return ShellResult(response.exitCode, response.output, response.errorOutput)
        } catch (e: Exception) {
            if (reconnect?.invoke() == true) {
                val response = connected().shell(command)
                return ShellResult(response.exitCode, response.output, response.errorOutput)
            }
            throw e
        }
    }

    override fun shellLines(command: String): Flow<String> = flow {
        var emitted = false
        suspend fun kotlinx.coroutines.flow.FlowCollector<String>.runOnce() {
            connected().openShell(command).use { stream ->
                // Only decode up to the last newline: a newline byte never occurs
                // inside a multi-byte UTF-8 character, so no character is split.
                var pending = ByteArray(0)
                val stderr = StringBuilder()
                while (true) {
                    when (val packet = stream.read()) {
                        is AdbShellPacket.StdOut -> {
                            val bytes = pending + packet.payload
                            val end = bytes.lastIndexOf('\n'.code.toByte()) + 1
                            if (end > 0) {
                                emitted = true
                                emit(bytes.decodeToString(0, end))
                            }
                            pending = bytes.copyOfRange(end, bytes.size)
                        }
                        is AdbShellPacket.StdError -> stderr.append(packet.payload.decodeToString())
                        is AdbShellPacket.Exit -> {
                            if (pending.isNotEmpty()) {
                                emitted = true
                                emit(pending.decodeToString())
                            }
                            val exitCode = packet.payload[0].toInt()
                            if (exitCode != 0) throw ShellCommandException(command, exitCode, stderr.toString())
                            return@use
                        }
                    }
                }
            }
        }
        try {
            runOnce()
        } catch (e: Exception) {
            if (!emitted && reconnect?.invoke() == true) runOnce() else throw e
        }
    }.splitLines().flowOn(Dispatchers.IO)

    override suspend fun shellBytes(command: String): ByteArray? = withContext(Dispatchers.IO) {
        connected().openShell(command).use { stream ->
            val output = java.io.ByteArrayOutputStream()
            var exitCode = -1
            while (true) {
                when (val packet = stream.read()) {
                    is AdbShellPacket.StdOut -> output.write(packet.payload)
                    is AdbShellPacket.StdError -> Unit
                    is AdbShellPacket.Exit -> {
                        exitCode = packet.payload[0].toInt()
                        break
                    }
                }
            }
            if (exitCode == 0) output.toByteArray() else null
        }
    }

    override fun shellStream(command: String): Flow<ByteArray> = flow {
        connected().openShell(command).use { stream ->
            while (true) {
                when (val packet = stream.read()) {
                    is AdbShellPacket.StdOut -> emit(packet.payload)
                    is AdbShellPacket.StdError -> Unit
                    is AdbShellPacket.Exit -> return@use
                }
            }
        }
    }.flowOn(Dispatchers.IO)

    override suspend fun push(bytes: ByteArray, remotePath: String, mode: Int) {
        withContext(Dispatchers.IO) {
            try {
                connected().push(Buffer().write(bytes), remotePath, mode, System.currentTimeMillis())
            } catch (e: Exception) {
                if (reconnect?.invoke() == true) {
                    connected().push(Buffer().write(bytes), remotePath, mode, System.currentTimeMillis())
                } else {
                    throw e
                }
            }
        }
    }

    private fun connected(): Dadb = connection ?: error("No ADB device connected")
}
