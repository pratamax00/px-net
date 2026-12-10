package com.pratamax.pxnet.core.storage

import com.pratamax.pxnet.core.tools.NetworkToolkit
import com.pratamax.pxnet.core.updater.GitHubUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PxNetStoreAndUpdaterTest {

    @Test
    fun configJsonRoundTripPreservesV2Fields() {
        val original = PxNetConfig(
            themeMode = "DARK",
            language = "en",
            adblockEnabled = true,
            antiBypassEnabled = true,
            lockdownMode = true,
            autoStartOnBoot = true,
            autoSyncBlocklist = true,
            dnsProtocol = "DOT",
            dnsPresetId = "custom",
            customDotHost = "dns.adguard-dns.com",
            customDnsIp = "192.168.31.254",
            useCustomDnsIp = false,
            homeWifiEnabled = true,
            homeWifiSsid = "VioHome5G",
            homeWifiDnsIp = "192.168.31.254",
            appRules = mapOf(
                "com.example.app" to AppFirewallRule(
                    blockWifi = true,
                    blockCellular = false,
                    blockScreenOff = true
                )
            ),
            allowlist = listOf("ok.example.com"),
            denylist = listOf("ads.example.com"),
            dnsRewrites = listOf(DnsRewriteRule("jellyfin.home", "192.168.31.254")),
            wolDevices = listOf(WolDevice("w1", "Vio", "AA:BB:CC:DD:EE:FF")),
            speedTestHistory = listOf(SpeedTestRecord("s1", 1000L, 92.5, 41.2, 14L, 2L, "Wi-Fi")),
            pingHistory = listOf(PingLogRecord("p1", 2000L, "1.1.1.1", "1.1.1.1", 6, 6, 10L, 12L, 16L, 2L))
        )

        val json = PxNetStore.toJson(original)
        val restored = PxNetStore.fromJson(json)

        assertEquals(3, restored.schemaVersion)
        assertEquals(1, restored.speedTestHistory.size)
        assertEquals(92.5, restored.speedTestHistory[0].downloadMbps, 0.01)
        assertEquals(1, restored.pingHistory.size)
        assertEquals(0, restored.pingHistory[0].lossPercent)
        assertEquals(3L, NetworkToolkit.computeJitterMs(listOf(10L, 14L, 12L)))
        assertEquals("DOT", restored.dnsProtocol)
        assertEquals("dns.adguard-dns.com", restored.customDotHost)
        assertTrue(restored.autoStartOnBoot)
        assertTrue(restored.homeWifiEnabled)
        assertTrue(restored.isHomeWifiMatched("\"VioHome5G\""))
        assertEquals("192.168.31.254", restored.resolveActiveUdpIp("VioHome5G"))
        assertTrue(restored.appRules["com.example.app"]?.blockScreenOff == true)
        assertEquals(1, restored.dnsRewrites.size)
        assertEquals("jellyfin.home", restored.dnsRewrites[0].domain)
    }

    @Test
    fun versionComparisonWorksCorrectly() {
        assertTrue(GitHubUpdater.isVersionNewer("v0.2.0", "0.1.0"))
        assertTrue(GitHubUpdater.isVersionNewer("v1.0.0", "0.9.9"))
        assertFalse(GitHubUpdater.isVersionNewer("v0.2.0", "0.2.0"))
        assertFalse(GitHubUpdater.isVersionNewer("v0.0.9", "0.2.0"))
    }

    @Test
    fun parsesWolMacAddress() {
        val bytes = NetworkToolkit.parseMacBytes("AA:BB:CC:DD:EE:FF")
        assertEquals(6, bytes.size)
        assertEquals(0xAA, bytes[0].toInt() and 0xFF)
        assertEquals(0xFF, bytes[5].toInt() and 0xFF)
    }
}
