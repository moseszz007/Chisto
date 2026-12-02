package io.github.samolego.canta

import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.fragment.app.FragmentActivity
import io.github.samolego.canta.ui.CantaApp

class MainActivity : FragmentActivity() {

    private val app: CantaApplication
        get() = application as CantaApplication

    private var apkCallback: ((List<Uri>) -> Unit)? = null

    private val openApks =
        registerForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
            val callback = apkCallback
            apkCallback = null
            callback?.invoke(uris)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.VANILLA_ICE_CREAM) {
            enableEdgeToEdge()
        }
        super.onCreate(savedInstanceState)

        app.platform.attachActivity(this)
        app.platform.attachApkPicker { callback ->
            apkCallback = callback
            openApks.launch(
                arrayOf(
                    "application/vnd.android.package-archive",
                    "application/octet-stream",
                    "application/zip",
                    "application/x-zip-compressed",
                )
            )
        }

        setContent {
            CantaApp(deps = app.dependencies, closeApp = { finishAndRemoveTask() })
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        app.platform.detachActivity(this)
    }
}
