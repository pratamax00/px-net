package com.pratamax.pxnet.core.vpn

import java.net.Inet4Address
import java.net.InetAddress

/**
 * Pure-Kotlin IPv4 + UDP + DNS packet parser and response builder.
 * Supports NXDOMAIN blocking and synthetic A-record DNS Rewrites.
 */
object DnsPacketCodec {

    data class ParsedUdpDnsPacket(
        val srcIp: ByteArray,
        val dstIp: ByteArray,
        val srcPort: Int,
        val dstPort: Int,
        val dnsPayload: ByteArray,
        val transactionId: Int,
        val domain: String,
        val queryType: Int,
        val questionEndOffset: Int
    ) {
        val queryTypeLabel: String
            get() = when (queryType) {
                1 -> "A"
                2 -> "NS"
                5 -> "CNAME"
                12 -> "PTR"
                15 -> "MX"
                16 -> "TXT"
                28 -> "AAAA"
                33 -> "SRV"
                65 -> "HTTPS"
                else -> "T$queryType"
            }
    }

    fun parseIpv4UdpDns(packet: ByteArray, length: Int): ParsedUdpDnsPacket? {
        if (length < 28) return null
        val version = (packet[0].toInt() ushr 4) and 0x0F
        if (version != 4) return null

        val ihl = (packet[0].toInt() and 0x0F) * 4
        if (ihl < 20 || length < ihl + 8) return null

        val protocol = packet[9].toInt() and 0xFF
        if (protocol != 17) return null // UDP

        val srcIp = packet.copyOfRange(12, 16)
        val dstIp = packet.copyOfRange(16, 20)

        val srcPort = readUInt16(packet, ihl)
        val dstPort = readUInt16(packet, ihl + 2)
        if (dstPort != 53) return null

        val udpLength = readUInt16(packet, ihl + 4)
        val dnsOffset = ihl + 8
        val dnsLength = (udpLength - 8).coerceAtMost(length - dnsOffset)
        if (dnsLength < 12) return null

        val dnsPayload = packet.copyOfRange(dnsOffset, dnsOffset + dnsLength)
        val txId = readUInt16(dnsPayload, 0)
        val flags = readUInt16(dnsPayload, 2)
        val isResponse = (flags and 0x8000) != 0
        if (isResponse) return null

        val qdCount = readUInt16(dnsPayload, 4)
        if (qdCount < 1) return null

        val (domain, nextOffset) = parseDomainName(dnsPayload, 12) ?: return null
        val qType = if (nextOffset + 2 <= dnsPayload.size) readUInt16(dnsPayload, nextOffset) else 1
        val questionEnd = (nextOffset + 4).coerceAtMost(dnsPayload.size)

        return ParsedUdpDnsPacket(
            srcIp = srcIp,
            dstIp = dstIp,
            srcPort = srcPort,
            dstPort = dstPort,
            dnsPayload = dnsPayload,
            transactionId = txId,
            domain = domain.lowercase().trimEnd('.'),
            queryType = qType,
            questionEndOffset = questionEnd
        )
    }

    fun buildNxDomainDnsPayload(queryPayload: ByteArray): ByteArray {
        val resp = queryPayload.copyOf()
        if (resp.size >= 12) {
            val reqRd = resp[2].toInt() and 0x01
            resp[2] = (0x80 or reqRd).toByte()
            resp[3] = 0x83.toByte()
            resp[6] = 0; resp[7] = 0
            resp[8] = 0; resp[9] = 0
            resp[10] = 0; resp[11] = 0
        }
        return resp
    }

    /**
     * Builds a synthetic DNS A-record response for Local DNS Rewrites (e.g. jellyfin.home -> 192.168.31.254).
     */
    fun buildARecordDnsPayload(parsed: ParsedUdpDnsPacket, targetIpv4: String): ByteArray? {
        val addr = runCatching { InetAddress.getByName(targetIpv4) }.getOrNull() as? Inet4Address ?: return null
        val ipBytes = addr.address
        if (ipBytes.size != 4) return null

        val qEnd = parsed.questionEndOffset.coerceAtLeast(12).coerceAtMost(parsed.dnsPayload.size)
        // Header + Question + 16-byte Answer (name ptr 2 + type 2 + class 2 + ttl 4 + rdlen 2 + ipv4 4)
        val out = ByteArray(qEnd + 16)
        System.arraycopy(parsed.dnsPayload, 0, out, 0, qEnd)

        val reqRd = out[2].toInt() and 0x01
        out[2] = (0x84 or reqRd).toByte() // QR=1, AA=1, preserve RD
        out[3] = 0x80.toByte() // RA=1, RCODE=0 (NOERROR)
        writeUInt16(out, 4, 1) // QDCOUNT = 1
        writeUInt16(out, 6, 1) // ANCOUNT = 1
        writeUInt16(out, 8, 0)
        writeUInt16(out, 10, 0)

        var off = qEnd
        writeUInt16(out, off, 0xC00C) // Pointer to domain at offset 12
        off += 2
        writeUInt16(out, off, 1) // TYPE A
        off += 2
        writeUInt16(out, off, 1) // CLASS IN
        off += 2
        // TTL = 120s
        out[off] = 0; out[off + 1] = 0; out[off + 2] = 0; out[off + 3] = 120.toByte()
        off += 4
        writeUInt16(out, off, 4) // RDLENGTH = 4
        off += 2
        System.arraycopy(ipBytes, 0, out, off, 4)
        return out
    }

    fun buildIpv4UdpResponse(
        original: ParsedUdpDnsPacket,
        dnsResponsePayload: ByteArray
    ): ByteArray {
        val ipHeaderLen = 20
        val udpHeaderLen = 8
        val totalLen = ipHeaderLen + udpHeaderLen + dnsResponsePayload.size
        val out = ByteArray(totalLen)

        out[0] = 0x45.toByte()
        out[1] = 0x00
        writeUInt16(out, 2, totalLen)
        writeUInt16(out, 4, original.transactionId and 0xFFFF)
        out[6] = 0x40.toByte()
        out[7] = 0x00
        out[8] = 64.toByte()
        out[9] = 17.toByte()
        out[10] = 0
        out[11] = 0

        System.arraycopy(original.dstIp, 0, out, 12, 4)
        System.arraycopy(original.srcIp, 0, out, 16, 4)

        val ipChecksum = computeChecksum(out, 0, ipHeaderLen)
        writeUInt16(out, 10, ipChecksum)

        val udpLen = udpHeaderLen + dnsResponsePayload.size
        writeUInt16(out, ipHeaderLen, original.dstPort)
        writeUInt16(out, ipHeaderLen + 2, original.srcPort)
        writeUInt16(out, ipHeaderLen + 4, udpLen)
        writeUInt16(out, ipHeaderLen + 6, 0)

        System.arraycopy(dnsResponsePayload, 0, out, ipHeaderLen + udpHeaderLen, dnsResponsePayload.size)

        val udpChecksum = computeUdpChecksum(out, ipHeaderLen, udpLen, original.dstIp, original.srcIp)
        writeUInt16(out, ipHeaderLen + 6, udpChecksum)

        return out
    }

    fun extractMinTtlSeconds(dnsResponse: ByteArray): Long {
        if (dnsResponse.size < 12) return 60L
        val qdCount = readUInt16(dnsResponse, 4)
        val anCount = readUInt16(dnsResponse, 6)
        if (anCount == 0) return 30L

        var offset = 12
        for (i in 0 until qdCount) {
            val (_, next) = parseDomainName(dnsResponse, offset) ?: return 60L
            offset = next + 4
            if (offset > dnsResponse.size) return 60L
        }

        var minTtl = 300L
        for (i in 0 until anCount) {
            val (_, next) = parseDomainName(dnsResponse, offset) ?: break
            if (next + 10 > dnsResponse.size) break
            val ttl = ((dnsResponse[next + 4].toLong() and 0xFF) shl 24) or
                ((dnsResponse[next + 5].toLong() and 0xFF) shl 16) or
                ((dnsResponse[next + 6].toLong() and 0xFF) shl 8) or
                (dnsResponse[next + 7].toLong() and 0xFF)
            val rdLength = readUInt16(dnsResponse, next + 8)
            if (ttl in 1 until minTtl) minTtl = ttl
            offset = next + 10 + rdLength
            if (offset > dnsResponse.size) break
        }
        return minTtl.coerceIn(30L, 600L)
    }

    internal fun parseDomainName(data: ByteArray, startOffset: Int): Pair<String, Int>? {
        val sb = StringBuilder()
        var offset = startOffset
        var endOffset = -1
        var jumps = 0

        while (offset < data.size && jumps < 10) {
            val len = data[offset].toInt() and 0xFF
            if (len == 0) {
                if (endOffset == -1) endOffset = offset + 1
                break
            }
            if ((len and 0xC0) == 0xC0) {
                if (offset + 1 >= data.size) return null
                if (endOffset == -1) endOffset = offset + 2
                val pointer = ((len and 0x3F) shl 8) or (data[offset + 1].toInt() and 0xFF)
                offset = pointer
                jumps++
            } else {
                offset++
                if (offset + len > data.size) return null
                if (sb.isNotEmpty()) sb.append('.')
                for (i in 0 until len) {
                    sb.append(data[offset + i].toInt().toChar())
                }
                offset += len
            }
        }
        if (endOffset == -1) return null
        return sb.toString() to endOffset
    }

    private fun readUInt16(data: ByteArray, offset: Int): Int {
        return ((data[offset].toInt() and 0xFF) shl 8) or (data[offset + 1].toInt() and 0xFF)
    }

    private fun writeUInt16(data: ByteArray, offset: Int, value: Int) {
        data[offset] = ((value ushr 8) and 0xFF).toByte()
        data[offset + 1] = (value and 0xFF).toByte()
    }

    private fun computeChecksum(data: ByteArray, offset: Int, length: Int): Int {
        var sum = 0L
        var i = offset
        val end = offset + length
        while (i + 1 < end) {
            sum += ((data[i].toInt() and 0xFF) shl 8) or (data[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) {
            sum += (data[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        return (sum.inv() and 0xFFFF).toInt()
    }

    private fun computeUdpChecksum(
        packet: ByteArray,
        udpOffset: Int,
        udpLength: Int,
        srcIp: ByteArray,
        dstIp: ByteArray
    ): Int {
        var sum = 0L
        sum += ((srcIp[0].toInt() and 0xFF) shl 8) or (srcIp[1].toInt() and 0xFF)
        sum += ((srcIp[2].toInt() and 0xFF) shl 8) or (srcIp[3].toInt() and 0xFF)
        sum += ((dstIp[0].toInt() and 0xFF) shl 8) or (dstIp[1].toInt() and 0xFF)
        sum += ((dstIp[2].toInt() and 0xFF) shl 8) or (dstIp[3].toInt() and 0xFF)
        sum += 17L
        sum += udpLength.toLong()

        var i = udpOffset
        val end = udpOffset + udpLength
        while (i + 1 < end) {
            sum += ((packet[i].toInt() and 0xFF) shl 8) or (packet[i + 1].toInt() and 0xFF)
            i += 2
        }
        if (i < end) {
            sum += (packet[i].toInt() and 0xFF) shl 8
        }
        while ((sum ushr 16) != 0L) {
            sum = (sum and 0xFFFF) + (sum ushr 16)
        }
        val result = (sum.inv() and 0xFFFF).toInt()
        return if (result == 0) 0xFFFF else result
    }
}
