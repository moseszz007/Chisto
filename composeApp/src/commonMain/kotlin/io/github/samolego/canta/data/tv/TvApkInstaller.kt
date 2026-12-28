package io.github.samolego.canta.data.tv

import io.github.samolego.canta.core.CantaHandler
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get

class TvApkInstaller(private val handler: CantaHandler) {

    suspend fun install(bytes: ByteArray): String? {
        val remote = "/data/local/tmp/chisto-install.apk"
        if (!handler.writeFile(remote, bytes)) {
            return "Не удалось передать APK на устройство."
        }
        val result = handler.runShellCommand("pm install -r $remote")
        handler.runShell("rm -f $remote")
        if (result == null) {
            return "Не удалось выполнить pm install на устройстве."
        }
        val output = buildString {
            if (result.stdout.isNotBlank()) append(result.stdout.trim())
            if (result.stderr.isNotBlank()) {
                if (isNotEmpty()) append('\n')
                append(result.stderr.trim())
            }
        }
        val text = output.lowercase()
        val success = !text.contains("failure") && (text.contains("success") || result.exitCode == 0)
        return if (success) null else output.take(500).ifBlank {
            "pm install exited with ${result.exitCode}"
        }
    }

    companion object {
        suspend fun download(url: String): ByteArray? = runCatching {
            HttpClient().use { client ->
                client.get(url).body<ByteArray>()
            }
        }.getOrNull()
    }
}
