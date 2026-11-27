package io.github.samolego.canta.core

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import io.github.samolego.canta.util.LogUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

private const val TAG = "NsdAdbDiscovery"

/** Service types Android advertises for wireless debugging. */
private val ADB_SERVICE_TYPES = listOf("_adb-tls-connect._tcp.", "_adb._tcp.")

/** Port scanned on every local IPv4 host when mDNS doesn't answer. */
private const val SCAN_ADB_PORT = 5555

/** Short connect timeout: a closed port answers immediately, a filtered one is skipped. */
private const val SCAN_TIMEOUT_MS = 250

/**
 * Discovers ADB endpoints on the local network: mDNS first (Android TV /
 * Google TV wireless debugging advertises itself there), plus a fast TCP scan
 * of the local /24 subnet on the default ADB port for devices that don't
 * advertise over mDNS.
 *
 * Discovery is best-effort: it stops after [timeoutMs] and returns whatever
 * was found (possibly nothing when the network filters multicast).
 */
suspend fun discoverAdbEndpoints(context: Context, timeoutMs: Long = 5_000): List<CantaDevice> =
    coroutineScope {
        val mdns = async { discoverMdns(context, timeoutMs) }
        val scan = async { scanLocalSubnet() }
        (mdns.await() + scan.await()).distinctBy { it.id }
    }

private suspend fun discoverMdns(context: Context, timeoutMs: Long): List<CantaDevice> {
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

/** Scans `x.y.z.1..254:5555` for each local IPv4 subnet. */
private suspend fun scanLocalSubnet(): List<CantaDevice> = coroutineScope {
    val prefixes = withContext(Dispatchers.IO) { localSubnetPrefixes() }
    if (prefixes.isEmpty()) return@coroutineScope emptyList()
    val devices = prefixes.flatMap { prefix ->
        (1..254).map { octet ->
            async(Dispatchers.IO) {
                val host = "$prefix.$octet"
                if (canConnect(host, SCAN_ADB_PORT)) {
                    CantaDevice(
                        id = "$host:$SCAN_ADB_PORT",
                        displayName = host,
                        detail = "$host:$SCAN_ADB_PORT",
                    )
                } else {
                    null
                }
            }
        }
    }.awaitAll()
    devices.filterNotNull()
}

private fun localSubnetPrefixes(): List<String> = runCatching {
    NetworkInterface.getNetworkInterfaces().toList()
        .flatMap { it.inetAddresses.toList() }
        .filterIsInstance<Inet4Address>()
        .filter { it.isSiteLocalAddress && !it.isLoopbackAddress }
        .mapNotNull { it.hostAddress?.substringBeforeLast('.', missingDelimiterValue = "") }
        .filter { it.isNotEmpty() }
        .distinct()
}.getOrDefault(emptyList())

private fun canConnect(host: String, port: Int): Boolean = runCatching {
    Socket().use { it.connect(InetSocketAddress(host, port), SCAN_TIMEOUT_MS) }
}.isSuccess
