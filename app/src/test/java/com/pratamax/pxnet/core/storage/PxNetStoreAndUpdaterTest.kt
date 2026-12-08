package com.pratamax.pxnet.core.storage

import com.pratamax.pxnet.core.tools.NetworkToolkit
import com.pratamax.pxnet.core.updater.GitHubUpdater
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PxNetStoreAndUpdaterTest {

    @Test
    fun configJsonRoundTripPreservesFields() {
        val original = PxNetConfig(
            themeMode = "DARK",
            language = "en",
            adblockEnabled = true,
            lockdownMode = true,
            dnsPresetId = "custom",
            customDnsIp = "192.168.1.2",
            useCustomDnsIp = true,
            appRules = mapOf("com.example.app" to AppFirewallRule(blockWifi = true, blockCellular = false)),
            allowlist = listOf("ok.example.com"),
            denylist = listOf("ads.example.com"),
            wolDevices = listOf(WolDevice("w1", "Vio", "AA:BB:CC:DD:EE:FF"))
        )

        val json = PxNetStore.toJson(original)
        val restored = PxNetStore.fromJson(json)

        assertEquals(original.themeMode, restored.themeMode)
        assertEquals(original.language, restored.language)
        assertEquals(original.lockdownMode, restored.lockdownMode)
        assertEquals("192.168.1.2", restored.customDnsIp)
        assertTrue(restored.appRules["com.example.app"]?.blockWifi == true)
        assertEquals(listOf("ok.example.com"), restored.allowlist)
        assertEquals(1, restored.wolDevices.size)
    }

    @Test
    fun versionComparisonWorksCorrectly() {
        assertTrue(GitHubUpdater.isVersionNewer("v0.2.0", "0.1.0"))
        assertTrue(GitHubUpdater.isVersionNewer("v1.0.0", "0.9.9"))
        assertFalse(GitHubUpdater.isVersionNewer("v0.1.0", "0.1.0"))
        assertFalse(GitHubUpdater.isVersionNewer("v0.0.9", "0.1.0"))
    }

    @Test
    fun parsesWolMacAddress() {
        val bytes = NetworkToolkit.parseMacBytes("AA:BB:CC:DD:EE:FF")
        assertEquals(6, bytes.size)
        assertEquals(0xAA, bytes[0].toInt() and 0xFF)
        assertEquals(0xFF, bytes[5].toInt() and 0xFF)
    }
}
