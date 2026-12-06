package io.github.samolego.canta.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.core.CantaHandler
import kotlinx.coroutines.launch

/**
 * Keeps the interactive ADB shell state: the command log, the input field and
 * a bounded command history.
 */
class ShellViewModel(
    private val handler: CantaHandler,
) : ViewModel() {

    /** One submitted command and its output. [running] is true until it finishes. */
    data class Entry(
        val id: Int,
        val command: String,
        val stdout: String = "",
        val stderr: String = "",
        val exitCode: Int? = null,
        val running: Boolean = true,
        val disconnected: Boolean = false,
        val truncated: Boolean = false,
    )

    private companion object {
        const val MAX_ENTRIES = 100
        const val MAX_HISTORY = 50
        const val MAX_OUTPUT_CHARS = 50_000
    }

    val entries = mutableStateListOf<Entry>()
    val history = mutableStateListOf<String>()

    var input by mutableStateOf("")
        private set

    var isRunning by mutableStateOf(false)
        private set

    private var nextId = 0

    fun onInputChange(value: String) {
        input = value
    }

    /** Replaces the input, e.g. when a quick command chip is tapped. */
    fun fillInput(value: String) {
        input = value
    }

    fun submit() {
        val command = input.trim()
        if (command.isEmpty() || isRunning) return
        input = ""

        if (history.lastOrNull() != command) {
            history.add(command)
            if (history.size > MAX_HISTORY) history.removeAt(0)
        }

        val id = nextId++
        entries.add(Entry(id = id, command = command))
        if (entries.size > MAX_ENTRIES) entries.removeAt(0)
        isRunning = true

        viewModelScope.launch {
            val result = handler.runShellCommand(command)
            val index = entries.indexOfFirst { it.id == id }
            if (index >= 0) {
                entries[index] = if (result == null) {
                    Entry(id = id, command = command, running = false, disconnected = true)
                } else {
                    val truncated = result.stdout.length > MAX_OUTPUT_CHARS ||
                        result.stderr.length > MAX_OUTPUT_CHARS
                    Entry(
                        id = id,
                        command = command,
                        stdout = if (truncated) result.stdout.takeLast(MAX_OUTPUT_CHARS) else result.stdout,
                        stderr = if (truncated) result.stderr.takeLast(MAX_OUTPUT_CHARS) else result.stderr,
                        exitCode = result.exitCode,
                        running = false,
                        truncated = truncated,
                    )
                }
            }
            isRunning = false
        }
    }

    fun clear() {
        entries.clear()
    }

    /** Everything shown in the log, for the copy action. */
    fun allText(): String = buildString {
        entries.forEach { entry ->
            append("$ ").append(entry.command).append('\n')
            if (entry.stdout.isNotBlank()) append(entry.stdout.trimEnd()).append('\n')
            if (entry.stderr.isNotBlank()) append(entry.stderr.trimEnd()).append('\n')
            if (entry.exitCode != null && entry.exitCode != 0) {
                append("[exit ").append(entry.exitCode).append("]\n")
            }
        }
    }.trimEnd()
}
