package io.github.samolego.canta.core

import io.github.samolego.canta.data.AppBlobStorage
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.bloat.BloatRepository
import io.github.samolego.canta.data.bloat.RussianDescriptions
import io.github.samolego.canta.data.install.InstallSetStore
import io.github.samolego.canta.data.preset.CantaPresetStore
import io.github.samolego.canta.data.restore.RestorePointStore
import io.github.samolego.canta.data.tv.TvProfileRepository
import io.ktor.client.HttpClient

/**
 * Bundle of the platform implementations handed to the UI.
 * Built once per platform at application start (see [cantaAppDependencies])
 * and passed down explicitly, keeping the UI free of global singletons.
 */
class CantaAppDependencies(
    val handler: CantaHandler,
    val settings: CantaSettings,
    val presetStore: CantaPresetStore,
    val platform: CantaPlatform,
    val bloatRepository: BloatRepository,
    val russianDescriptions: RussianDescriptions,
    val restorePoints: RestorePointStore,
    val tvProfiles: TvProfileRepository,
    val installSet: InstallSetStore,
)

/** Names of the persisted blobs; each platform maps them to a file or storage key. */
object StoredData {
    const val SETTINGS = "app_settings.pb"
    const val PRESETS = "presets.pb"
    const val BLOAT_LIST = "bloat_list.json"
    const val DESCRIPTIONS_RU = "descriptions_ru.json"
    const val RESTORE_POINT = "restore_point.json"
    const val INSTALL_SET = "install_set.json"
}

/**
 * Wires up the shared stores and services. Platforms only decide where data
 * lives ([storage], keyed by [StoredData] names) and provide their
 * [platform] and [handler].
 */
fun cantaAppDependencies(
    storage: (name: String) -> AppBlobStorage,
    platform: CantaPlatform,
    handler: (CantaSettings) -> CantaHandler,
): CantaAppDependencies {
    val settings = CantaSettings(storage(StoredData.SETTINGS))
    // Ktor picks the platform's engine: OkHttp on Android/desktop (the
    // jvmCommonMain dependency), the browser's fetch on web.
    val httpClient = HttpClient()
    return CantaAppDependencies(
        handler = handler(settings),
        settings = settings,
        presetStore = CantaPresetStore(storage(StoredData.PRESETS)),
        platform = platform,
        bloatRepository = BloatRepository(httpClient, storage(StoredData.BLOAT_LIST), settings),
        russianDescriptions = RussianDescriptions(storage(StoredData.DESCRIPTIONS_RU), httpClient),
        restorePoints = RestorePointStore(storage(StoredData.RESTORE_POINT)),
        tvProfiles = TvProfileRepository(),
        installSet = InstallSetStore(storage(StoredData.INSTALL_SET)),
    )
}
