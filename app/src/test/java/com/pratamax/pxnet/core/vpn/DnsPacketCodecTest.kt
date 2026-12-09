package com.pratamax.pxnet.core.vpn

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class DnsPacketCodecTest {

    @Test
    fun parsesIpv4UdpDnsQueryAndBuildsNxDomainAndARecordResponses() {
        val dnsQuery = byteArrayOf(
            0x12, 0x34,
            0x01, 0x00,
            0x00, 0x01,
            0x00, 0x00,
            0x00, 0x00,
            0x00, 0x00,
            0x07, 'e'.code.toByte(), 'x'.code.toByte(), 'a'.code.toByte(), 'm'.code.toByte(), 'p'.code.toByte(), 'l'.code.toByte(), 'e'.code.toByte(),
            0x03, 'c'.code.toByte(), 'o'.code.toByte(), 'm'.code.toByte(),
            0x00,
            0x00, 0x01,
            0x00, 0x01
        )

        val udpLen = 8 + dnsQuery.size
        val totalLen = 20 + udpLen
        val packet = ByteArray(totalLen)
        packet[0] = 0x45.toByte()
        packet[2] = ((totalLen ushr 8) and 0xFF).toByte()
        packet[3] = (totalLen and 0xFF).toByte()
        packet[9] = 17.toByte()
        packet[12] = 10; packet[13] = 111; packet[14] = 222.toByte(); packet[15] = 1
        packet[16] = 10; packet[17] = 111; packet[18] = 222.toByte(); packet[19] = 2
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
        assertEquals(0x83, nx[3].toInt() and 0xFF)

        val aRecord = DnsPacketCodec.buildARecordDnsPayload(parsed, "192.168.31.254")
        assertNotNull(aRecord)
        assertEquals(1, aRecord!![7].toInt() and 0xFF) // ANCOUNT = 1
        assertEquals(192, aRecord[aRecord.size - 4].toInt() and 0xFF)
        assertEquals(254, aRecord[aRecord.size - 1].toInt() and 0xFF)

        val responsePacket = DnsPacketCodec.buildIpv4UdpResponse(parsed, nx)
        assertEquals(packet.size, responsePacket.size)
        assertEquals(2, responsePacket[15].toInt() and 0xFF)
        assertEquals(1, responsePacket[19].toInt() and 0xFF)
    }
}
