package io.github.samolego.canta.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.data.install.ApkEntry
import io.github.samolego.canta.data.install.ApkInstallResult
import io.github.samolego.canta.data.install.InstallOptions
import io.github.samolego.canta.data.install.InstallSetStore
import io.github.samolego.canta.data.install.InstallSetsState
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Drives the install-set screen: named sets, imported APKs and installation. */
class InstallViewModel(
    private val store: InstallSetStore,
    private val handler: CantaHandler,
    private val platform: CantaPlatform,
    private val appList: AppListViewModel,
) : ViewModel() {

    val state: StateFlow<InstallSetsState> = store.state

    var options by mutableStateOf(InstallOptions())
        private set

    var installing by mutableStateOf(false)
        private set

    var results by mutableStateOf<List<ApkInstallResult>>(emptyList())
        private set

    val canInstall: Boolean
        get() = handler.supportsApkInstall

    fun setReplace(replace: Boolean) {
        options = options.copy(replace = replace)
    }

    fun setGrantPermissions(grant: Boolean) {
        options = options.copy(grantPermissions = grant)
    }

    fun setAllowDowngrade(allow: Boolean) {
        options = options.copy(allowDowngrade = allow)
    }

    /** Opens the system picker; Android copies the chosen APKs into app storage. */
    fun pickApks() {
        if (!platform.supportsApkImport || installing) return
        platform.pickApkFiles { picked ->
            if (picked.isNotEmpty()) viewModelScope.launch { store.addEntries(picked) }
        }
    }

    fun selectSet(id: String) {
        viewModelScope.launch {
            store.selectSet(id)
            results = emptyList()
        }
    }

    fun createSet(name: String) {
        viewModelScope.launch {
            store.createSet(name)
            results = emptyList()
        }
    }

    fun renameActive(name: String) {
        val active = state.value.active ?: return
        viewModelScope.launch {
            store.renameSet(active.id, name)
            results = emptyList()
        }
    }

    fun deleteActive() {
        val active = state.value.active ?: return
        viewModelScope.launch {
            active.entries.forEach { platform.deleteApkFile(it.id) }
            store.deleteSet(active.id)
            results = emptyList()
        }
    }

    fun remove(entry: ApkEntry) {
        viewModelScope.launch {
            store.removeEntry(entry.id)
            platform.deleteApkFile(entry.id)
            results = results.filterNot { it.entry.id == entry.id }
        }
    }

    fun clearActive() {
        val active = state.value.active ?: return
        viewModelScope.launch {
            active.entries.forEach { platform.deleteApkFile(it.id) }
            store.clearActive()
            results = emptyList()
        }
    }

    /** Installs every APK of the active set, one result per file. */
    fun installAll() {
        if (installing) return
        val list = state.value.active?.entries.orEmpty()
        if (list.isEmpty()) return
        viewModelScope.launch {
            installing = true
            results = emptyList()
            val collected = mutableListOf<ApkInstallResult>()
            try {
                handler.installApks(list, options).collect { result ->
                    collected += result
                    results = collected.toList()
                }
            } finally {
                installing = false
            }
            if (collected.any { it.success }) appList.loadApps()
        }
    }
}
