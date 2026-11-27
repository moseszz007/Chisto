package io.github.samolego.canta.core.shizuku

import android.os.IBinder
import android.os.Process
import io.github.samolego.canta.packages.SystemServices
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

/** [SystemServices] through Shizuku: calls run with Shizuku's shell (or root) identity. */
object ShizukuServices : SystemServices {

    override fun service(name: String): IBinder = wrap(SystemServiceHelper.getSystemService(name))

    override fun wrap(binder: IBinder): IBinder = ShizukuBinderWrapper(binder)

    /**
     * The user (or profile) Canta runs in. Both root and shell may act across
     * users, so this works from secondary users and work profiles too.
     */
    override val userId: Int
        get() = Process.myUserHandle().hashCode()

    @Suppress("DEPRECATION")
    override fun shell(command: String): Boolean = try {
        val process = newProcessMethod.invoke(
            null,
            arrayOf("sh", "-c", command),
            null,
            null,
        ) as java.lang.Process
        // Drain the output before waiting, otherwise a full pipe blocks the process.
        process.inputStream.bufferedReader().use { it.readText() }
        process.errorStream.bufferedReader().use { it.readText() }
        process.waitFor() == 0
    } catch (e: Exception) {
        false
    }

    /**
     * Shizuku 13 made its `newProcess` helper private; it is still the only
     * API that runs a shell command as the Shizuku identity. R8 keeps the
     * whole `rikka.shizuku` package, so the reflective lookup is stable.
     */
    private val newProcessMethod by lazy {
        Shizuku::class.java
            .getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java,
            )
            .apply { isAccessible = true }
    }
}
