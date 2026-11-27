package io.github.samolego.canta.data.install

import kotlinx.serialization.Serializable

/** Folder inside the app's private storage where imported APKs are kept. */
const val APK_SET_DIR = "apk-set"

/**
 * One APK in an install set. [id] is the file name inside [APK_SET_DIR];
 * [name] is what the file picker reported.
 */
@Serializable
data class ApkEntry(
    val id: String,
    val name: String,
    val size: Long = 0,
)

/** A named group of APKs that can be installed together. */
@Serializable
data class ApkSet(
    val id: String,
    /** Empty means the default name; the UI localizes it. */
    val name: String = "",
    val entries: List<ApkEntry> = emptyList(),
)

/** Persisted sets plus the one the screen is editing. */
@Serializable
data class InstallSetsState(
    val sets: List<ApkSet> = emptyList(),
    val activeId: String = "",
) {
    /** The selected set, or the first one when the stored id is stale. */
    val active: ApkSet?
        get() = sets.firstOrNull { it.id == activeId } ?: sets.firstOrNull()
}

/** Previous single-set format, kept for migration. */
@Serializable
internal data class LegacyApkSet(
    val entries: List<ApkEntry> = emptyList(),
)

/** Flags passed to `pm install`. */
data class InstallOptions(
    /** `-r`: replace an already installed app. */
    val replace: Boolean = true,
    /** `-g`: grant all runtime permissions the app requests. */
    val grantPermissions: Boolean = true,
    /** `-d`: allow installing an older version. */
    val allowDowngrade: Boolean = false,
)

/** The outcome of installing one APK from a set. */
data class ApkInstallResult(
    val entry: ApkEntry,
    val success: Boolean,
    val message: String = "",
)
