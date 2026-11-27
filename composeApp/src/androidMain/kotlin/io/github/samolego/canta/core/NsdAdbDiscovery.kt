package io.github.samolego.canta.core

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withTimeoutOrNull

private const val TAG = "NsdAdbDiscovery"

/** Service types Android advertises for wireless debugging. */
private val ADB_SERVICE_TYPES = listOf("_adb-tls-connect._tcp.", "_adb._tcp.")

/**
 * Discovers ADB endpoints announced over mDNS on the local network, which is
 * how Android TV / Google TV wireless debugging advertises itself.
 *
 * Discovery is best-effort: it stops after [timeoutMs] and returns whatever
 * was resolved (possibly nothing when the network filters multicast).
 */
suspend fun discoverAdbEndpoints(context: Context, timeoutMs: Long = 5_000): List<CantaDevice> {
    val nsd = context.getSystemService(Context.NSD_SERVICE) as? NsdManager ?: return emptyList()
    val devices = withTimeoutOrNull(timeoutMs) {
        callbackFlow {
            val listeners = mutableListOf<NsdManager.DiscoveryListener>()
            val resolving = mutableSetOf<String>()

            fun resolve(info: NsdServiceInfo) {
                val key = info.serviceName + "/" + info.serviceType
                if (!resolving.add(key)) return
                @Suppress("DEPRECATION")
                nsd.resolveService(info, object : NsdManager.ResolveListener {
                    override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                        LogUtils.w(TAG, "Could not resolve ${serviceInfo.serviceName}: $errorCode")
                    }

                    override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                        val host = serviceInfo.host?.hostAddress ?: return
                        trySend(
                            CantaDevice(
                                id = "$host:${serviceInfo.port}",
                                displayName = serviceInfo.serviceName.ifBlank { host },
                                detail = "$host:${serviceInfo.port}",
                            )
                        )
                    }
                })
            }

            ADB_SERVICE_TYPES.forEach { type ->
                val listener = object : NsdManager.DiscoveryListener {
                    override fun onDiscoveryStarted(serviceType: String) = Unit
                    override fun onServiceFound(serviceInfo: NsdServiceInfo) = resolve(serviceInfo)
                    override fun onServiceLost(serviceInfo: NsdServiceInfo) = Unit
                    override fun onDiscoveryStopped(serviceType: String) = Unit
                    override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                        LogUtils.w(TAG, "Discovery of $serviceType failed: $errorCode")
                    }

                    override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
                }
                listeners += listener
                runCatching {
                    nsd.discoverServices(type, NsdManager.PROTOCOL_DNS_SD, listener)
                }.onFailure { LogUtils.w(TAG, "Could not start discovery of $type: $it") }
            }

            awaitClose {
                listeners.forEach { runCatching { nsd.stopServiceDiscovery(it) } }
            }
        }.flowOn(Dispatchers.IO).toList()
    }
    return devices.orEmpty().distinctBy { it.id }
}
