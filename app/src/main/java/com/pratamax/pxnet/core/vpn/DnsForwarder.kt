package com.pratamax.pxnet.core.vpn

import android.util.LruCache
import com.pratamax.pxnet.core.storage.PxNetConfig
import java.io.DataInputStream
import java.io.DataOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class DnsForwarder(
    private val protectDatagram: (DatagramSocket) -> Boolean,
    private val protectTcp: (Socket) -> Boolean = { true }
) {
    private data class CachedDnsEntry(
        val responseBytes: ByteArray,
        val expiresAtMs: Long
    )

    data class ForwardResult(
        val responsePayload: ByteArray?,
        val fromCache: Boolean,
        val latencyMs: Long,
        val upstreamUsed: String
    )

    private val cache = LruCache<String, CachedDnsEntry>(512)

    @Volatile
    private var dohUrl: String? = "https://cloudflare-dns.com/dns-query"

    @Volatile
    private var dotHost: String? = null

    @Volatile
    private var udpFallbackIp: String = "1.1.1.1"

    @Volatile
    private var forceLocalUdp: Boolean = false

    fun updateUpstream(config: PxNetConfig, currentWifiSsid: String? = null) {
        val homeMatched = config.isHomeWifiMatched(currentWifiSsid)
        forceLocalUdp = homeMatched
        dohUrl = if (homeMatched) null else config.resolveActiveDohUrl()
        dotHost = if (homeMatched) null else config.resolveActiveDotHost()
        udpFallbackIp = config.resolveActiveUdpIp(currentWifiSsid)
        clearCache()
    }

    fun clearCache() {
        cache.evictAll()
    }

    fun forward(parsed: DnsPacketCodec.ParsedUdpDnsPacket): ForwardResult {
        val start = System.currentTimeMillis()
        val cacheKey = "${parsed.domain}:${parsed.queryType}"

        // 1. Check TTL cache
        val cached = cache.get(cacheKey)
        if (cached != null && System.currentTimeMillis() < cached.expiresAtMs) {
            val response = cached.responseBytes.copyOf()
            if (response.size >= 2) {
                response[0] = ((parsed.transactionId ushr 8) and 0xFF).toByte()
                response[1] = (parsed.transactionId and 0xFF).toByte()
            }
            return ForwardResult(
                responsePayload = response,
                fromCache = true,
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(0L),
                upstreamUsed = "Cache"
            )
        }

        // 2. If Smart Home Wi-Fi matched, go straight to local Homeserver UDP DNS
        if (forceLocalUdp) {
            val localResp = queryUdp(udpFallbackIp, parsed.dnsPayload)
            if (localResp != null && localResp.size >= 12) {
                cacheResponse(cacheKey, localResp)
                return ForwardResult(
                    responsePayload = localResp,
                    fromCache = false,
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                    upstreamUsed = "Home ($udpFallbackIp)"
                )
            }
        }

        // 3. Try DoT (RFC 7858 port 853) if selected
        val activeDot = dotHost
        if (!activeDot.isNullOrBlank()) {
            val dotResp = queryDot(activeDot, parsed.dnsPayload)
            if (dotResp != null && dotResp.size >= 12) {
                cacheResponse(cacheKey, dotResp)
                return ForwardResult(
                    responsePayload = dotResp,
                    fromCache = false,
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                    upstreamUsed = "DoT 853"
                )
            }
        }

        // 4. Try DoH (RFC 8484 wireformat) if configured
        val activeDoh = dohUrl
        if (!activeDoh.isNullOrBlank()) {
            val dohResp = queryDoh(activeDoh, parsed.dnsPayload)
            if (dohResp != null && dohResp.size >= 12) {
                cacheResponse(cacheKey, dohResp)
                return ForwardResult(
                    responsePayload = dohResp,
                    fromCache = false,
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                    upstreamUsed = "DoH"
                )
            }
        }

        // 5. Fallback to protected UDP DNS
        val udpResp = queryUdp(udpFallbackIp, parsed.dnsPayload)
        if (udpResp != null && udpResp.size >= 12) {
            cacheResponse(cacheKey, udpResp)
            return ForwardResult(
                responsePayload = udpResp,
                fromCache = false,
                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                upstreamUsed = "UDP ($udpFallbackIp)"
            )
        }

        return ForwardResult(
            responsePayload = null,
            fromCache = false,
            latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
            upstreamUsed = "Error"
        )
    }

    private fun cacheResponse(key: String, response: ByteArray) {
        val rcode = response[3].toInt() and 0x0F
        if (rcode != 0) return
        val ttlSec = DnsPacketCodec.extractMinTtlSeconds(response)
        cache.put(
            key,
            CachedDnsEntry(
                responseBytes = response.copyOf(),
                expiresAtMs = System.currentTimeMillis() + ttlSec * 1000L
            )
        )
    }

    private fun queryDot(host: String, dnsPayload: ByteArray): ByteArray? {
        var rawSocket: Socket? = null
        var sslSocket: SSLSocket? = null
        return runCatching {
            rawSocket = Socket()
            protectTcp(rawSocket!!)
            rawSocket!!.connect(InetSocketAddress(host, 853), 4_000)
            rawSocket!!.soTimeout = 4_000

            val factory = SSLSocketFactory.getDefault() as SSLSocketFactory
            sslSocket = factory.createSocket(rawSocket, host, 853, true) as SSLSocket
            sslSocket!!.startHandshake()

            val out = DataOutputStream(sslSocket!!.outputStream)
            out.writeShort(dnsPayload.size)
            out.write(dnsPayload)
            out.flush()

            val input = DataInputStream(sslSocket!!.inputStream)
            val respLen = input.readUnsignedShort()
            if (respLen in 12..4096) {
                val buf = ByteArray(respLen)
                input.readFully(buf)
                buf
            } else {
                null
            }
        }.getOrNull().also {
            runCatching { sslSocket?.close() }
            runCatching { rawSocket?.close() }
        }
    }

    private fun queryDoh(endpoint: String, dnsPayload: ByteArray): ByteArray? {
        return runCatching {
            val conn = (URL(endpoint).openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 4_000
                readTimeout = 4_000
                setRequestProperty("Content-Type", "application/dns-message")
                setRequestProperty("Accept", "application/dns-message")
                setRequestProperty("User-Agent", "PX-Net/0.2.0")
            }
            conn.outputStream.use { it.write(dnsPayload) }
            val code = conn.responseCode
            val result = if (code in 200..299) {
                conn.inputStream.use { it.readBytes() }
            } else {
                null
            }
            conn.disconnect()
            result
        }.getOrNull()
    }

    private fun queryUdp(dnsIp: String, dnsPayload: ByteArray): ByteArray? {
        var socket: DatagramSocket? = null
        return runCatching {
            socket = DatagramSocket()
            protectDatagram(socket!!)
            socket!!.soTimeout = 3_500
            val address = InetAddress.getByName(dnsIp)
            val sendPacket = DatagramPacket(dnsPayload, dnsPayload.size, address, 53)
            socket!!.send(sendPacket)

            val buf = ByteArray(2048)
            val recvPacket = DatagramPacket(buf, buf.size)
            socket!!.receive(recvPacket)
            buf.copyOf(recvPacket.length)
        }.getOrNull().also {
            runCatching { socket?.close() }
        }
    }
}
