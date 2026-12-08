package com.pratamax.pxnet.core.vpn

import android.util.LruCache
import com.pratamax.pxnet.core.storage.PxNetConfig
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.URL

class DnsForwarder(
    private val protectSocket: (DatagramSocket) -> Boolean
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
    private var udpFallbackIp: String = "1.1.1.1"

    fun updateUpstream(config: PxNetConfig) {
        dohUrl = config.resolveActiveDohUrl()
        udpFallbackIp = config.resolveActiveUdpIp()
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

        // 2. Try DoH (RFC 8484 wireformat) if configured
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

        // 3. Fallback to protected UDP DNS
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
        if (rcode != 0) return // Only cache NOERROR
        val ttlSec = DnsPacketCodec.extractMinTtlSeconds(response)
        cache.put(
            key,
            CachedDnsEntry(
                responseBytes = response.copyOf(),
                expiresAtMs = System.currentTimeMillis() + ttlSec * 1000L
            )
        )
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
                setRequestProperty("User-Agent", "PX-Net/0.1.0")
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
            protectSocket(socket!!)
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
