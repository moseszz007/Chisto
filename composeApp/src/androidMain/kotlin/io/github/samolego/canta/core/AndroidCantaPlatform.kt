package io.github.samolego.canta.core

import android.app.UiModeManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.fragment.app.FragmentActivity
import io.github.samolego.canta.data.install.APK_SET_DIR
import io.github.samolego.canta.data.install.ApkEntry
import io.github.samolego.canta.util.LogUtils
import java.io.File
import java.util.UUID

class AndroidCantaPlatform(
    private val context: Context,
) : CantaPlatform {

    companion object {
        private const val TAG = "AndroidCantaPlatform"
    }

    @Volatile
    private var biometricActivity: FragmentActivity? = null

    /** Launches the APK picker and delivers the chosen URIs to the callback. */
    @Volatile
    private var apkPicker: (((List<Uri>) -> Unit) -> Unit)? = null

    /** Attach the activity (from `onCreate`); used for biometric prompts. */
    fun attachActivity(activity: FragmentActivity) {
        biometricActivity = activity
    }

    /** Attach the activity's multi-file picker (from `onCreate`). */
    fun attachApkPicker(launcher: ((List<Uri>) -> Unit) -> Unit) {
        apkPicker = launcher
    }

    /** Detach the activity when it is destroyed. */
    fun detachActivity(activity: FragmentActivity) {
        if (biometricActivity === activity) {
            biometricActivity = null
            apkPicker = null
        }
    }

    override fun showMessage(message: String) {
        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
    }

    override fun openUrl(url: String) {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri()).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    override fun requireBiometric(title: String, subtitle: String, onSuccess: () -> Unit) {
        val activity = biometricActivity
        if (activity == null) {
            // Fail closed: skipping authentication would bypass the setting.
            LogUtils.e(TAG, "No FragmentActivity attached; cannot authenticate")
            return
        }
        val executor = ContextCompat.getMainExecutor(context)

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setAllowedAuthenticators(
                BiometricManager.Authenticators.BIOMETRIC_STRONG or
                    BiometricManager.Authenticators.DEVICE_CREDENTIAL
            )
            .build()

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onSuccess()
                }

                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    LogUtils.e(
                        TAG,
                        "Biometric error. Code: $errorCode, message: $errString"
                    )
                }

                override fun onAuthenticationFailed() {
                    LogUtils.w(TAG, "Biometric authentication failed!")
                }
            })

        biometricPrompt.authenticate(promptInfo)
    }

    override fun copyToClipboard(text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText("Canta", text))
    }

    override fun readClipboard(): String? {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return null
        val clip = clipboard.primaryClip ?: return null
        if (clip.itemCount == 0) return null
        return clip.getItemAt(0).text?.toString()
    }

    /** Android is the only target that can switch privilege backends. */
    override val supportsBackendSelection: Boolean = true

    /** The actual package name, including the TV flavor's `.tv` suffix. */
    override val selfPackageName: String = context.packageName

    /** Restarts Canta so a changed backend is picked up. */
    override fun restartApp(): Boolean = try {
        val intent = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        context.startActivity(intent)
        android.os.Process.killProcess(android.os.Process.myPid())
        true
    } catch (e: Exception) {
        LogUtils.e(TAG, "Could not restart the app", e)
        false
    }

    override val supportsApkImport: Boolean = true

    override fun pickApkFiles(onPicked: (List<ApkEntry>) -> Unit) {
        val launcher = apkPicker
        if (launcher == null) {
            LogUtils.w(TAG, "APK picker is not attached")
            onPicked(emptyList())
            return
        }
        launcher { uris ->
            Thread {
                val imported = importApks(uris)
                Handler(Looper.getMainLooper()).post { onPicked(imported) }
            }.start()
        }
    }

    override fun deleteApkFile(id: String) {
        val safe = File(id).name
        if (safe == id) File(File(context.filesDir, APK_SET_DIR), id).delete()
    }

    override fun saveFile(bytes: ByteArray, fileName: String, mimeType: String): Boolean = try {
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Downloads.EXTERNAL_CONTENT_URI
        } else {
            MediaStore.Files.getContentUri("external")
        }
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
            put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.MediaColumns.RELATIVE_PATH,
                    Environment.DIRECTORY_DOWNLOADS + "/Chisto",
                )
            }
        }
        val uri = context.contentResolver.insert(collection, values) ?: return false
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
        true
    } catch (e: Exception) {
        LogUtils.e(TAG, "Could not save the file", e)
        false
    }

    override fun saveImage(bytes: ByteArray, fileName: String): Boolean = try {
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(
                    MediaStore.Images.Media.RELATIVE_PATH,
                    Environment.DIRECTORY_PICTURES + "/Chisto",
                )
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: return false
        context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) } ?: return false
        true
    } catch (e: Exception) {
        LogUtils.e(TAG, "Could not save the screenshot", e)
        false
    }

    /** Copies the picked documents into app storage so the set survives restarts. */
    private fun importApks(uris: List<Uri>): List<ApkEntry> {
        val directory = File(context.filesDir, APK_SET_DIR).apply { mkdirs() }
        return uris.mapNotNull { uri ->
            val displayName = apkDisplayName(uri)
                ?: uri.lastPathSegment
                ?: "app.apk"
            val id = UUID.randomUUID().toString() + ".apk"
            val target = File(directory, id)
            try {
                val stream = context.contentResolver.openInputStream(uri)
                    ?: return@mapNotNull null
                stream.use { input ->
                    target.outputStream().use { output -> input.copyTo(output) }
                }
                ApkEntry(id = id, name = displayName, size = target.length())
            } catch (e: Exception) {
                target.delete()
                LogUtils.e(TAG, "Could not import '$displayName'", e)
                null
            }
        }
    }

    private fun apkDisplayName(uri: Uri): String? =
        context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }

    override val isTv: Boolean =
        (context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager)
            ?.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION ||
            context.packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_LEANBACK)
}