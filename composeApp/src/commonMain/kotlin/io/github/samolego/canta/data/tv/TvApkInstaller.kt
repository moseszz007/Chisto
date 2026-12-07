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
        val out = handler.runShell("pm install -r $remote").orEmpty()
        handler.runShell("rm -f $remote")
        return if (out.contains("Success")) null else out.take(500).ifBlank { "pm install failed" }
    }

    companion object {
        suspend fun download(url: String): ByteArray? = runCatching {
            HttpClient().use { client ->
                client.get(url).body<ByteArray>()
            }
        }.getOrNull()
    }
}
