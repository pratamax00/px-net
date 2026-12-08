package com.pratamax.pxnet.core.tools

import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.Inet4Address
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

@Immutable
data class PingResult(
    val host: String,
    val resolvedIp: String,
    val reachable: Boolean,
    val rttMsList: List<Long>,
    val error: String? = null
) {
    val avgMs: Long get() = if (rttMsList.isEmpty()) 0L else rttMsList.average().toLong()
    val minMs: Long get() = rttMsList.minOrNull() ?: 0L
    val maxMs: Long get() = rttMsList.maxOrNull() ?: 0L
}

@Immutable
data class DnsLookupResult(
    val host: String,
    val addresses: List<String>,
    val latencyMs: Long,
    val error: String? = null
)

@Immutable
data class PortScanItem(
    val port: Int,
    val serviceName: String,
    val isOpen: Boolean,
    val latencyMs: Long
)

@Immutable
data class LanDeviceItem(
    val ip: String,
    val hostname: String,
    val rttMs: Long
)

object NetworkToolkit {

    private val COMMON_PORTS = listOf(
        22 to "SSH",
        53 to "DNS",
        80 to "HTTP",
        443 to "HTTPS",
        445 to "SMB",
        3000 to "Web/Dev",
        3389 to "RDP",
        5000 to "NAS/Web",
        8080 to "HTTP-Alt",
        8096 to "Jellyfin",
        8443 to "HTTPS-Alt",
        9000 to "Portainer"
    )

    suspend fun pingHost(host: String, count: Int = 4, timeoutMs: Int = 2000): PingResult =
        withContext(Dispatchers.IO) {
            val clean = host.trim()
            if (clean.isEmpty()) {
                return@withContext PingResult("", "", false, emptyList(), "Host kosong")
            }
            try {
                val addr = InetAddress.getByName(clean)
                val ip = addr.hostAddress ?: clean
                val rtts = mutableListOf<Long>()
                for (i in 0 until count) {
                    val start = System.currentTimeMillis()
                    val ok = addr.isReachable(timeoutMs) || tryTcpReach(ip, 443, 800) || tryTcpReach(ip, 80, 800)
                    val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                    if (ok) rtts.add(elapsed)
                }
                PingResult(
                    host = clean,
                    resolvedIp = ip,
                    reachable = rtts.isNotEmpty(),
                    rttMsList = rtts,
                    error = if (rtts.isEmpty()) "Host tidak merespons (timeout)" else null
                )
            } catch (e: Exception) {
                PingResult(clean, "", false, emptyList(), e.message ?: "Gagal resolve host")
            }
        }

    suspend fun dnsLookup(host: String): DnsLookupResult = withContext(Dispatchers.IO) {
        val clean = host.trim()
        if (clean.isEmpty()) {
            return@withContext DnsLookupResult("", emptyList(), 0L, "Domain kosong")
        }
        val start = System.currentTimeMillis()
        try {
            val addrs = InetAddress.getAllByName(clean).mapNotNull { it.hostAddress }.distinct()
            val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
            DnsLookupResult(clean, addrs, elapsed)
        } catch (e: Exception) {
            DnsLookupResult(clean, emptyList(), System.currentTimeMillis() - start, e.message ?: "Resolve gagal")
        }
    }

    suspend fun scanCommonPorts(host: String, extraPorts: List<Int> = emptyList()): List<PortScanItem> =
        withContext(Dispatchers.IO) {
            val clean = host.trim()
            if (clean.isEmpty()) return@withContext emptyList()
            val targets = (COMMON_PORTS + extraPorts.filter { p -> COMMON_PORTS.none { it.first == p } }
                .map { it to "Custom" })
            coroutineScope {
                targets.map { (port, name) ->
                    async(Dispatchers.IO) {
                        val start = System.currentTimeMillis()
                        val open = tryTcpReach(clean, port, 700)
                        val elapsed = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                        PortScanItem(port, name, open, elapsed)
                    }
                }.awaitAll()
            }
        }

    fun getLocalIpv4Address(): String? {
        return runCatching {
            val interfaces = NetworkInterface.getNetworkInterfaces()
            while (interfaces.hasMoreElements()) {
                val iface = interfaces.nextElement()
                if (!iface.isUp || iface.isLoopback || iface.name.startsWith("tun")) continue
                val addrs = iface.inetAddresses
                while (addrs.hasMoreElements()) {
                    val addr = addrs.nextElement()
                    if (addr is Inet4Address && !addr.isLoopbackAddress) {
                        return@runCatching addr.hostAddress
                    }
                }
            }
            null
        }.getOrNull()
    }

    suspend fun scanLocalSubnet(onProgress: (Float) -> Unit = {}): List<LanDeviceItem> =
        withContext(Dispatchers.IO) {
            val localIp = getLocalIpv4Address() ?: return@withContext emptyList()
            val parts = localIp.split(".")
            if (parts.size != 4) return@withContext emptyList()
            val prefix = "${parts[0]}.${parts[1]}.${parts[2]}"
            val found = mutableListOf<LanDeviceItem>()

            // Scan in batches of 32 hosts for fast parallel sweep
            var done = 0
            for (batchStart in 1..254 step 32) {
                val batchEnd = (batchStart + 31).coerceAtMost(254)
                val batchResults = coroutineScope {
                    (batchStart..batchEnd).map { lastOctet ->
                        async(Dispatchers.IO) {
                            val ip = "$prefix.$lastOctet"
                            val start = System.currentTimeMillis()
                            val addr = InetAddress.getByName(ip)
                            val reachable = runCatching { addr.isReachable(350) }.getOrDefault(false)
                            if (reachable) {
                                val rtt = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                                val name = runCatching { addr.canonicalHostName }.getOrDefault(ip)
                                LanDeviceItem(ip, if (name == ip) "Perangkat LAN" else name, rtt)
                            } else {
                                null
                            }
                        }
                    }.awaitAll().filterNotNull()
                }
                found.addAll(batchResults)
                done = batchEnd
                onProgress(done / 254f)
            }
            found.sortedBy { it.ip.substringAfterLast('.').toIntOrNull() ?: 0 }
        }

    suspend fun sendWakeOnLan(
        macAddress: String,
        broadcastIp: String = "255.255.255.255",
        port: Int = 9
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val macBytes = parseMacBytes(macAddress)
            val magicPacket = ByteArray(6 + 16 * macBytes.size)
            for (i in 0 until 6) {
                magicPacket[i] = 0xFF.toByte()
            }
            for (i in 6 until magicPacket.size step macBytes.size) {
                System.arraycopy(macBytes, 0, magicPacket, i, macBytes.size)
            }
            val address = InetAddress.getByName(broadcastIp.ifBlank { "255.255.255.255" })
            DatagramSocket().use { socket ->
                socket.broadcast = true
                val packet = DatagramPacket(magicPacket, magicPacket.size, address, port)
                socket.send(packet)
            }
        }
    }

    internal fun parseMacBytes(mac: String): ByteArray {
        val hex = mac.trim().split(":", "-").filter { it.isNotEmpty() }
        require(hex.size == 6) { "Format MAC tidak valid (contoh: AA:BB:CC:DD:EE:FF)" }
        return ByteArray(6) { idx ->
            hex[idx].toInt(16).toByte()
        }
    }

    private fun tryTcpReach(host: String, port: Int, timeoutMs: Int): Boolean {
        return runCatching {
            Socket().use { socket ->
                socket.connect(InetSocketAddress(host, port), timeoutMs)
                true
            }
        }.getOrDefault(false)
    }
}
