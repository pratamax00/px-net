package com.pratamax.pxnet.core.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DnsPacketCodecTest {

    @Test
    fun parsesIpv4UdpDnsQueryAndBuildsNxDomainResponse() {
        // Minimal DNS query for "example.com" (type A)
        val dnsQuery = byteArrayOf(
            0x12, 0x34, // TxID
            0x01, 0x00, // Flags (standard query, RD=1)
            0x00, 0x01, // QDCOUNT = 1
            0x00, 0x00, // ANCOUNT = 0
            0x00, 0x00, // NSCOUNT = 0
            0x00, 0x00, // ARCOUNT = 0
            0x07, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(), 'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00, // root label
            0x00, 0x01, // QTYPE = A
            0x00, 0x01  // QCLASS = IN
        )

        val udpLen = 8 + dnsQuery.size
        val totalLen = 20 + udpLen
        val packet = ByteArray(totalLen)
        packet[0] = 0x45.toByte()
        packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
        packet[3] = (totalLen and 0xFF).toByte()
        packet[9] = 17.toByte() // UDP
        // src IP 10.111.222.1
        packet[12] = 10; packet[13] = 111; packet[14] = 222.toByte(); packet[15] = 1
        // dst IP 10.111.222.2
        packet[16] = 10; packet[17] = 111; packet[18] = 222.toByte(); packet[19] = 2
        // srcPort 54321, dstPort 53
        packet[20] = ((54321 ushr 8) and 0xFF).toByte()
        packet[21] = (54321 and 0xFF).toByte()
        packet[22] = 0
        packet[23] = 53
        packet[24] = ((udpLen ushr 8) and 0xFF).toByte()
        packet[25] = (udpLen and 0xFF).toByte()
        System.arraycopy(dnsQuery, 0, packet, 28, dnsQuery.size)

        val parsed = DnsPacketCodec.parseIpv4UdpDns(packet, packet.size)
        assertNotNull(parsed)
        assertEquals("example.com", parsed!!.domain)
        assertEquals("A", parsed.queryTypeLabel)
        assertEquals(0x1234, parsed.transactionId)

        val nx = DnsPacketCodec.buildNxDomainDnsPayload(parsed.dnsPayload)
        assertEquals(0x83, nx[3].toInt() and 0xFF) // RA=1, RCODE=3 (NXDOMAIN)

        val responsePacket = DnsPacketCodec.buildIpv4UdpResponse(parsed, nx)
        assertEquals(packet.size, responsePacket.size)
        // Verify swapped IP src/dst
        assertEquals(2, responsePacket[15].toInt() and 0xFF)
        assertEquals(1, responsePacket[19].toInt() and 0xFF)
    }
}
