package io.github.samolego.canta.core

/** Port a device listens on for network ADB by default. */
const val DEFAULT_ADB_PORT = 5555

/**
 * How Canta reaches the privileged package APIs.
 *
 *  - [SHIZUKU]: the local device, through the Shizuku/Sui service.
 *  - [ROOT]: the local device, through `su`.
 *  - [ADB]: another device (a TV, a box, a phone) over ADB on the network.
 */
enum class PrivilegeBackend {
    SHIZUKU,
    ROOT,
    ADB,
}

/**
 * A handler that connects to a device at an address the user enters, instead
 * of discovering devices or using a privileged runtime on this device.
 *
 * Implemented by the Android ADB-over-Wi-Fi backend. The UI checks for this
 * interface to show the connection dialog.
 */
interface ManualAdbHandler {
    /**
     * Connects to `host:port` and prepares the device for package operations.
     * Returns whether the connection succeeded; on failure
     * [CantaHandler.lastConnectionFailure] explains why.
     */
    suspend fun connectToEndpoint(host: String, port: Int): Boolean

    /** Drops the current connection, if any. */
    suspend fun disconnectEndpoint()

    /**
     * Devices announcing themselves over mDNS on the local network (Android
     * TVs with wireless debugging). Empty where discovery isn't supported.
     */
    suspend fun discoverNearby(): List<CantaDevice> = emptyList()
}
