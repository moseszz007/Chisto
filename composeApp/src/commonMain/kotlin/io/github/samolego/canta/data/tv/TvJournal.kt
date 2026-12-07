package io.github.samolego.canta.data.tv

import io.github.samolego.canta.core.CantaHandler

object TvJournal {
    const val DIR = "/data/local/tmp/chistytv"
    const val FILE = "$DIR/disabled-by-chistytv.txt"
    private val PKG = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")

    suspend fun record(handler: CantaHandler, packageName: String) {
        recordAll(handler, listOf(packageName))
    }

    suspend fun recordAll(handler: CantaHandler, packageNames: List<String>) {
        val safe = packageNames.filter { PKG.matches(it) }.distinct()
        if (safe.isEmpty()) return
        val command = "mkdir -p $DIR && " + safe.joinToString(" && ") { "echo $it >> $FILE" }
        handler.runShell(command)
    }

    suspend fun read(handler: CantaHandler): List<String> {
        return handler.runShell("cat $FILE 2>/dev/null")
            .orEmpty()
            .lineSequence()
            .map { it.trim() }
            .filter { PKG.matches(it) }
            .distinct()
            .toList()
    }

    suspend fun archive(handler: CantaHandler) {
        handler.runShell("mv $FILE $FILE.restored 2>/dev/null")
    }
}
