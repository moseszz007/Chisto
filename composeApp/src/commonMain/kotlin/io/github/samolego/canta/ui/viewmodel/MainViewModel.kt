package io.github.samolego.canta.ui.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.samolego.canta.core.CantaDevice
import io.github.samolego.canta.core.CantaHandler
import io.github.samolego.canta.core.CantaPlatform
import io.github.samolego.canta.core.DEFAULT_ADB_PORT
import io.github.samolego.canta.core.DeviceDiscovery
import io.github.samolego.canta.core.ManualAdbHandler
import io.github.samolego.canta.core.PrivilegeBackend
import io.github.samolego.canta.data.CantaSettings
import io.github.samolego.canta.data.app.AppAction
import io.github.samolego.canta.data.app.PROTECTED_PACKAGES
import io.github.samolego.canta.data.restore.RestoreAction
import io.github.samolego.canta.data.restore.RestorePoint
import io.github.samolego.canta.data.restore.RestorePointStore
import io.github.samolego.canta.data.tv.TvCleanPlan
import io.github.samolego.canta.data.tv.TvCleanRepository
import io.github.samolego.canta.data.tv.TvJournal
import io.github.samolego.canta.data.tv.TvProfileMatch
import io.github.samolego.canta.data.tv.TvProfileRepository
import io.github.samolego.canta.generated.resources.Res
import io.github.samolego.canta.generated.resources.action_failed
import io.github.samolego.canta.generated.resources.adb_connected
import io.github.samolego.canta.generated.resources.adb_switch_backend_description
import io.github.samolego.canta.generated.resources.auth_required
import io.github.samolego.canta.generated.resources.auth_required_description
import io.github.samolego.canta.generated.resources.cannot_uninstall_canta
import io.github.samolego.canta.generated.resources.device_unreachable
import io.github.samolego.canta.generated.resources.protected_app
import io.github.samolego.canta.generated.resources.undo_done
import io.github.samolego.canta.ui.AppsType
import io.github.samolego.canta.ui.dialog.message
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/** The dialog the main screen is showing; at most one at a time. */
sealed interface MainDialog {
    data class ConfirmUninstall(
        val appCount: Int,
        val canResetToFactory: Boolean,
        /** True when the action disables the apps instead of uninstalling them. */
        val disable: Boolean = false,
    ) : MainDialog

    data class Success(
        val count: Int,
        val action: AppAction = AppAction.UNINSTALL,
        /** True when [MainViewModel.undoLastAction] can put the apps back. */
        val canUndo: Boolean = false,
    ) : MainDialog

    data object PrivilegeSetup : MainDialog
    data object ExplainBadges : MainDialog

    /** The user wants to connect to another device, but the ADB backend is off. */
    data object SwitchToAdb : MainDialog
    data class DeviceChooser(val devices: List<CantaDevice> = emptyList(), val isLoading: Boolean = false) : MainDialog

    /** Asks for the address of a device to reach over ADB (Android, [DeviceDiscovery.Manual]). */
    data class AdbConnect(
        val host: String = "",
        val port: Int = DEFAULT_ADB_PORT,
        val isConnecting: Boolean = false,
        val error: String? = null,
        /** TVs found over mDNS or the local subnet scan. */
        val nearby: List<CantaDevice> = emptyList(),
        val isSearching: Boolean = false,
        /** Endpoints the user connected to before. */
        val saved: List<CantaDevice> = emptyList(),
    ) : MainDialog

    /** Manual selection of a ChistyTV profile. */
    data class TvProfilePicker(
        val profiles: List<TvProfileMatch>,
        val detected: String? = null,
        val catalogError: Boolean = false,
        val brandHint: String? = null,
    ) : MainDialog

    /** The ChistyTV plan for the connected TV, ready to review and apply. */
    data class TvPlan(
        val profileLabel: String,
        val platform: String,
        val testedBy: String?,
        val entries: List<TvPlanEntry>,
        val optionalCount: Int,
        val notInstalledCount: Int,
        val manual: Boolean = false,
    ) : MainDialog

    /** ChistyTV package-db cleanup plan (platform rules). */
    data class TvClean(val plan: TvCleanPlan) : MainDialog
}

/** One app in a [MainDialog.TvPlan]. */
data class TvPlanEntry(val packageName: String, val label: String)

/**
 * Drives the main screen's flows: connecting to a device and the
 * authorize → confirm → authenticate → uninstall/reinstall sequence, exposing
 * the current step as [dialog].
 */
class MainViewModel(
    private val handler: CantaHandler,
    private val platform: CantaPlatform,
    private val settings: CantaSettings,
    private val appList: AppListViewModel,
    private val restorePoints: RestorePointStore,
    private val tvProfiles: TvProfileRepository,
    private val tvClean: TvCleanRepository = TvCleanRepository(),
) : ViewModel() {

    var dialog by mutableStateOf<MainDialog?>(null)
        private set

    /** What to do once the pending connection/authorization succeeds. */
    private var afterConnect: (suspend () -> Unit)? = null

    /** The action the confirmation dialog was opened for. */
    private var pendingAction: AppAction? = null

    init {
        viewModelScope.launch {
            appList.loadApps()
        }
    }

    fun dismissDialog() {
        dialog = null
        afterConnect = null
        pendingAction = null
    }

    fun showBadgesExplanation() {
        dialog = MainDialog.ExplainBadges
    }

    /** The FAB: disables installed apps, enables or reinstalls the selected apps. */
    fun applyToSelected(type: AppsType, uninstall: Boolean = false) {
        viewModelScope.launch {
            if (platform.selfPackageName in appList.selectedApps) {
                platform.showMessage(getString(Res.string.cannot_uninstall_canta))
                return@launch
            }
            val protected = appList.selectedApps.firstOrNull { it in PROTECTED_PACKAGES }
            if (protected != null) {
                platform.showMessage(getString(Res.string.protected_app, protected))
                return@launch
            }
            whenAuthorized { confirm(type, uninstall) }
        }
    }

    /** Explicit uninstall from the selected-apps panel. */
    fun uninstallSelected(type: AppsType) = applyToSelected(type, uninstall = true)

    private suspend fun whenAuthorized(action: suspend () -> Unit) {
        when {
            handler.isAuthorized -> action()
            handler.isManualAdb() -> openAdbConnect(action)
            handler.requiresDeviceSelection -> openDeviceChooser(action)
            else -> {
                afterConnect = action
                dialog = MainDialog.PrivilegeSetup
            }
        }
    }

    /** [MainDialog.PrivilegeSetup] closed; [proceed] requests authorization and continues. */
    fun onPrivilegeSetupClosed(proceed: Boolean) {
        val action = afterConnect
        dismissDialog()
        if (!proceed || action == null) return
        viewModelScope.launch {
            handler.requestAuthorization()
            if (handler.isAuthorized) action() else platform.showMessage(getString(Res.string.device_unreachable))
        }
    }

    /** Connects to a manually entered ADB endpoint and continues once it works. */
    fun connectAdb(host: String, port: Int) {
        val manual = handler as? ManualAdbHandler ?: return
        viewModelScope.launch {
            updateAdb { copy(isConnecting = true, error = null) }
            if (connectAndRemember(manual, host, port)) {
                appList.selectedApps.clear()
                platform.showMessage(getString(Res.string.adb_connected))
                val action = afterConnect
                dismissDialog()
                action?.invoke()
            } else {
                val reason = handler.lastConnectionFailure?.message().orEmpty()
                updateAdb { copy(isConnecting = false, error = reason) }
            }
        }
    }

    /** Opens the most appropriate connection flow for the current backend/state. */
    fun openConnectionFlow() {
        when {
            handler.isAuthorized -> {
                if (handler.backend == PrivilegeBackend.ADB) openDevicePanel()
            }
            handler.isManualAdb() -> openAdbConnect { appList.loadApps() }
            handler.requiresDeviceSelection -> openDeviceChooser { appList.loadApps() }
            else -> {
                afterConnect = { appList.loadApps() }
                dialog = MainDialog.PrivilegeSetup
            }
        }
    }

    /**
     * The "Devices" button in the top bar: opens the ADB connection panel on
     * Android, the USB/WebUSB picker elsewhere, or offers to switch to the ADB
     * backend when the current one cannot reach other devices.
     */
    fun openDevicePanel() {
        val manual = handler as? ManualAdbHandler
        when {
            handler.backend == PrivilegeBackend.ADB && manual != null ->
                openAdbConnect { appList.loadApps() }

            handler.deviceDiscovery == DeviceDiscovery.List ||
                handler.deviceDiscovery == DeviceDiscovery.SystemPicker ->
                openDeviceChooser { appList.loadApps() }

            manual != null && platform.supportsBackendSelection ->
                dialog = MainDialog.SwitchToAdb

            else -> viewModelScope.launch {
                platform.showMessage(getString(Res.string.adb_switch_backend_description))
            }
        }
    }

    /** Switches to the ADB backend and restarts, after [MainDialog.SwitchToAdb]. */
    fun switchToAdb() {
        viewModelScope.launch {
            dialog = null
            settings.setBackend(PrivilegeBackend.ADB)
            platform.restartApp()
        }
    }

    /** Connects, remembers the endpoint and the device model name read over ADB. */
    private suspend fun connectAndRemember(manual: ManualAdbHandler, host: String, port: Int): Boolean {
        val connected = runCatching { manual.connectToEndpoint(host, port) }.getOrElse { false }
        if (!connected) return false
        settings.setAdbEndpoint(host, port)
        settings.addSavedAdbDevice(host, port, handler.deviceProperties().displayName())
        return true
    }

    fun removeSavedDevice(device: CantaDevice) {
        val host = device.id.substringBeforeLast(':')
        val port = device.id.substringAfterLast(':').toIntOrNull() ?: DEFAULT_ADB_PORT
        viewModelScope.launch {
            settings.removeSavedAdbDevice(host, port)
            updateAdb { copy(saved = saved.filterNot { it.id == device.id }) }
        }
    }

    private fun actionFor(type: AppsType, uninstall: Boolean): AppAction = when (type) {
        AppsType.INSTALLED -> if (uninstall) AppAction.UNINSTALL else AppAction.DISABLE
        AppsType.DISABLED -> AppAction.ENABLE
        AppsType.UNINSTALLED -> AppAction.REINSTALL
    }

    private suspend fun confirm(type: AppsType, uninstall: Boolean) {
        val action = actionFor(type, uninstall)
        if (type == AppsType.INSTALLED && settings.confirmBeforeUninstallFlow.first()) {
            val selected = appList.selectedApps.toList()
            if (selected.isEmpty()) return
            pendingAction = action
            dialog = MainDialog.ConfirmUninstall(
                appCount = selected.size,
                canResetToFactory = action == AppAction.UNINSTALL && selected.any { handler.canResetToFactory(it) },
                disable = action == AppAction.DISABLE,
            )
        } else {
            authenticateAndApply(type, action, resetToFactory = false)
        }
    }

    fun onUninstallConfirmed(resetToFactory: Boolean) {
        val action = pendingAction ?: AppAction.DISABLE
        pendingAction = null
        dialog = null
        viewModelScope.launch {
            authenticateAndApply(
                type = AppsType.INSTALLED,
                action = action,
                resetToFactory = resetToFactory && action == AppAction.UNINSTALL,
            )
        }
    }

    private suspend fun authenticateAndApply(type: AppsType, action: AppAction, resetToFactory: Boolean) {
        if (settings.authEnabledFlow.first()) {
            platform.requireBiometric(
                title = getString(Res.string.auth_required),
                subtitle = getString(Res.string.auth_required_description),
            ) { viewModelScope.launch { apply(type, action, resetToFactory) } }
        } else {
            apply(type, action, resetToFactory)
        }
    }

    private suspend fun apply(type: AppsType, action: AppAction, resetToFactory: Boolean) {
        val succeeded = appList.applyToSelected(action, resetToFactory)
        if (succeeded.isEmpty()) {
            platform.showMessage(getString(Res.string.action_failed))
            return
        }
        when (action) {
            AppAction.DISABLE -> {
                restorePoints.save(RestorePoint(RestoreAction.DISABLE, succeeded))
                TvJournal.recordAll(handler, succeeded)
            }
            AppAction.UNINSTALL -> restorePoints.save(RestorePoint(RestoreAction.UNINSTALL, succeeded))
            // Enabling or reinstalling is itself the undo: nothing left to restore.
            AppAction.ENABLE, AppAction.REINSTALL -> restorePoints.clear()
        }
        if (!settings.hideSuccessDialogFlow.first()) {
            dialog = MainDialog.Success(
                count = succeeded.size,
                action = action,
                canUndo = action == AppAction.DISABLE || action == AppAction.UNINSTALL,
            )
        }
    }

    /**
     * Puts back the apps the last disable/uninstall changed: enables them or
     * reinstalls them. Available from the success dialog and Settings.
     */
    fun undoLastAction() {
        viewModelScope.launch {
            val point = restorePoints.current.value ?: return@launch
            val results = when (point.action) {
                RestoreAction.DISABLE -> handler.enableApps(point.packageNames)
                RestoreAction.UNINSTALL -> handler.reinstallApps(point.packageNames)
            }
            val remaining = point.packageNames.toMutableSet()
            results.collect { if (it.success) remaining -= it.packageName }
            if (remaining.isEmpty()) {
                restorePoints.clear()
            } else {
                restorePoints.save(point.copy(packageNames = remaining.toList()))
            }
            dialog = null
            appList.loadApps()
            platform.showMessage(getString(Res.string.undo_done, point.packageNames.size - remaining.size))
        }
    }

    // TV profiles (ChistyTV project data).

    /** Shows the ChistyTV package-db cleanup plan for the connected device. */
    fun openTvClean() {
        viewModelScope.launch {
            if (!handler.isAuthorized) {
                openConnectionFlow()
                return@launch
            }
            if (appList.apps.isEmpty()) appList.loadApps().join()
            val plan = tvClean.plan(handler.deviceProperties(), appList.apps)
            dialog = MainDialog.TvClean(plan)
        }
    }

    /** Selects the chosen packages and disables or uninstalls them. */
    fun applyTvClean(ids: List<String>, uninstall: Boolean = false) {
        val allowed = ids.filter {
            it != platform.selfPackageName &&
                it !in PROTECTED_PACKAGES &&
                !TvCleanRepository.Protect.isProtected(it)
        }
        if (allowed.isEmpty()) return
        appList.selectedApps.clear()
        appList.selectedApps.addAll(allowed)
        dialog = null
        afterConnect = null
        pendingAction = null
        if (uninstall) {
            // The wizard already asked for confirmation, so skip the extra uninstall dialog.
            viewModelScope.launch {
                authenticateAndApply(AppsType.INSTALLED, AppAction.UNINSTALL, resetToFactory = false)
            }
        } else {
            applyToSelected(AppsType.INSTALLED)
        }
    }

    /** Matches the connected device against the bundled profiles and shows the plan. */
    fun openTvPlan() {
        viewModelScope.launch {
            val catalog = tvProfiles.catalog()
            if (catalog == null || catalog.profiles.isEmpty()) {
                dialog = MainDialog.TvProfilePicker(
                    profiles = emptyList(),
                    detected = null,
                    catalogError = true,
                    brandHint = null,
                )
                return@launch
            }
            val properties = handler.deviceProperties()
            val detected = deviceLabel(properties)
            val match = if (properties.isNotEmpty()) tvProfiles.match(properties) else null
            if (match != null) {
                showTvPlan(match, manual = false)
            } else {
                dialog = MainDialog.TvProfilePicker(
                    profiles = tvProfiles.allProfiles(),
                    detected = detected,
                    brandHint = properties["brand"]?.trim()?.takeIf { it.isNotBlank() },
                )
            }
        }
    }

    /** Always opens the manual profile picker, even when an auto-match exists. */
    fun openTvProfilePicker() {
        viewModelScope.launch {
            val catalog = tvProfiles.catalog()
            if (catalog == null || catalog.profiles.isEmpty()) {
                dialog = MainDialog.TvProfilePicker(
                    profiles = emptyList(),
                    detected = null,
                    catalogError = true,
                    brandHint = null,
                )
                return@launch
            }
            val properties = handler.deviceProperties()
            dialog = MainDialog.TvProfilePicker(
                profiles = tvProfiles.allProfiles(),
                detected = deviceLabel(properties),
                brandHint = properties["brand"]?.trim()?.takeIf { it.isNotBlank() },
            )
        }
    }

    /** Shows the plan for a profile chosen manually. */
    fun selectTvProfile(match: TvProfileMatch) {
        viewModelScope.launch {
            showTvPlan(match, manual = true)
        }
    }

    private suspend fun showTvPlan(match: TvProfileMatch, manual: Boolean) {
        val plan = tvProfiles.plan(match)
        val byPackage = appList.apps.associateBy { it.packageName }
        val entries = plan.defaultPackages.mapNotNull { packageName ->
            byPackage[packageName]
                ?.takeIf {
                    !it.isUninstalled && !it.isDisabled && packageName !in PROTECTED_PACKAGES
                }
                ?.let { TvPlanEntry(packageName, it.name) }
        }
        dialog = MainDialog.TvPlan(
            profileLabel = match.label,
            platform = match.profile.platform,
            testedBy = match.profile.tested?.by?.takeIf { it.isNotBlank() },
            entries = entries,
            optionalCount = plan.optionalPackages.size,
            notInstalledCount = plan.defaultPackages.size - entries.size,
            manual = manual,
        )
    }

    private fun deviceLabel(properties: Map<String, String>): String? {
        if (properties.isEmpty()) return null
        val brand = properties["brand"].orEmpty().trim()
        val model = properties["model"].orEmpty().trim()
        val device = properties["device"].orEmpty().trim()
        val sdk = properties["sdk"].orEmpty().trim()
        val name = when {
            model.isEmpty() -> brand
            brand.isEmpty() || model.startsWith(brand, ignoreCase = true) -> model
            else -> "$brand $model"
        }.trim()
        val parts = buildList {
            if (name.isNotBlank()) add(name)
            if (device.isNotBlank() && !device.equals(model, ignoreCase = true)) add(device)
            if (sdk.isNotBlank()) add("SDK $sdk")
        }
        return parts.joinToString(" · ").ifBlank { null }
    }

    /** Selects every app in the TV plan and runs the normal disable flow. */
    fun applyTvPlan() {
        val plan = dialog as? MainDialog.TvPlan ?: return
        if (plan.entries.isEmpty()) return
        dialog = null
        appList.selectedApps.clear()
        appList.selectedApps.addAll(plan.entries.map { it.packageName })
        applyToSelected(AppsType.INSTALLED)
    }

    // Device selection (desktop, web).

    private fun openDeviceChooser(then: suspend () -> Unit) {
        afterConnect = then
        dialog = MainDialog.DeviceChooser()
        if (handler.deviceDiscovery == DeviceDiscovery.List) refreshDevices()
    }

    fun refreshDevices() {
        viewModelScope.launch {
            updateChooser { copy(isLoading = true) }
            val devices = handler.availableDevices()
            updateChooser { copy(devices = devices, isLoading = false) }
        }
    }

    fun selectDevice(device: CantaDevice) = connect {
        handler.selectDevice(device)
        handler.isAuthorized
    }

    fun pickSystemDevice() = connect { handler.pickSystemDevice() != null }

    private fun connect(attempt: suspend () -> Boolean) {
        viewModelScope.launch {
            updateChooser { copy(isLoading = true) }
            if (attempt()) {
                val action = afterConnect
                dismissDialog()
                action?.invoke()
            } else {
                updateChooser { copy(isLoading = false) }
                handler.lastConnectionFailure?.let { platform.showMessage(it.message()) }
                if (handler.deviceDiscovery == DeviceDiscovery.List) refreshDevices()
            }
        }
    }

    private fun updateChooser(update: MainDialog.DeviceChooser.() -> MainDialog.DeviceChooser) {
        (dialog as? MainDialog.DeviceChooser)?.let { dialog = it.update() }
    }

    // Manual ADB connection (Android).

    private fun openAdbConnect(then: suspend () -> Unit) {
        afterConnect = then
        dialog = MainDialog.AdbConnect(
            host = settings.currentAdbHost(),
            port = settings.currentAdbPort(),
            saved = settings.currentSavedAdbDevices().map { saved ->
                val address = "${saved.host}:${saved.port.takeIf { it > 0 } ?: DEFAULT_ADB_PORT}"
                CantaDevice(
                    id = address,
                    displayName = saved.name.ifBlank { address },
                    detail = address.takeIf { saved.name.isNotBlank() },
                )
            }.reversed(),
        )
    }

    /** Searches the local network for TVs advertising wireless debugging. */
    fun discoverNearby() {
        val manual = handler as? ManualAdbHandler ?: return
        viewModelScope.launch {
            updateAdb { copy(isSearching = true) }
            val devices = runCatching { manual.discoverNearby() }.getOrDefault(emptyList())
            updateAdb { copy(isSearching = false, nearby = devices) }
        }
    }

    private fun updateAdb(update: MainDialog.AdbConnect.() -> MainDialog.AdbConnect) {
        (dialog as? MainDialog.AdbConnect)?.let { dialog = it.update() }
    }
}

/** Whether the handler connects to a manually entered ADB endpoint. */
private fun CantaHandler.isManualAdb(): Boolean =
    this is ManualAdbHandler && backend == PrivilegeBackend.ADB

/** "Brand Model" from `getprop`, falling back to the product name. */
private fun Map<String, String>.displayName(): String {
    val brand = this["brand"].orEmpty().trim()
    val model = this["model"].orEmpty().trim()
    val name = this["name"].orEmpty().trim()
    return when {
        model.isEmpty() -> name
        brand.isEmpty() || model.startsWith(brand, ignoreCase = true) -> model
        else -> "$brand $model"
    }
}
