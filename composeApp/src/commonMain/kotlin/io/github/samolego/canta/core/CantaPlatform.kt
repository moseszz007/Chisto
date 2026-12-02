package io.github.samolego.canta.core

import io.github.samolego.canta.CANTA_PACKAGE_NAME
import io.github.samolego.canta.data.install.ApkEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow

/**
 * Abstraction over small, UI-facing platform capabilities so the shared UI
 * can remain target-agnostic. Each platform provides its own implementation.
 */
interface CantaPlatform {
    /**
     * Show a transient short message. Android shows a Toast; platforms without
     * one emit it on [messages] instead, which the app shows as a snackbar.
     */
    fun showMessage(message: String)

    /** Messages to show as snackbars; empty where [showMessage] shows them itself. */
    val messages: Flow<String>
        get() = emptyFlow()

    /** Open a URL in the platform's default browser. */
    fun openUrl(url: String)

    /**
     * Request biometric/device-credential authentication before an action.
     * [title] and [subtitle] are shown by the system prompt; platforms
     * without biometrics should invoke [onSuccess] immediately.
     */
    fun requireBiometric(title: String, subtitle: String, onSuccess: () -> Unit)

    fun copyToClipboard(text: String)
    fun readClipboard(): String?

    /** Whether the platform lets the user pick a privilege backend (Android). */
    val supportsBackendSelection: Boolean
        get() = false

    /**
     * This app's own package name. Android builds may use a suffix (e.g. the
     * TV flavor), so the UI can't compare against [CANTA_PACKAGE_NAME] alone.
     */
    val selfPackageName: String
        get() = CANTA_PACKAGE_NAME

    /**
     * Restarts the app so a changed backend takes effect. Returns false on
     * platforms that can't restart themselves.
     */
    fun restartApp(): Boolean = false

    /** Whether the app is running on an Android TV / Leanback device. */
    val isTv: Boolean
        get() = false

    /** Whether this platform can import APKs into Canta's install set. */
    val supportsApkImport: Boolean
        get() = false

    /**
     * Opens the system file picker for APK files. Picked files are copied into
     * Canta's private storage and returned as [ApkEntry] values.
     */
    fun pickApkFiles(onPicked: (List<ApkEntry>) -> Unit) {
        onPicked(emptyList())
    }

    /** Deletes one imported APK from private storage. */
    fun deleteApkFile(id: String) = Unit

    /** Saves PNG [bytes] to the gallery/Downloads; false when unsupported. */
    fun saveImage(bytes: ByteArray, fileName: String): Boolean = false

    /** Saves arbitrary [bytes] to Downloads with [mimeType]; false when unsupported. */
    fun saveFile(bytes: ByteArray, fileName: String, mimeType: String = "application/octet-stream"): Boolean = false
}
