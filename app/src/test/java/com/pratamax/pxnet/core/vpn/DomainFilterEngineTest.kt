package com.pratamax.pxnet.core.vpn

import com.pratamax.pxnet.core.storage.DnsRewriteRule
import com.pratamax.pxnet.core.storage.PxNetConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DomainFilterEngineTest {

    @Test
    fun rewriteAllowlistAntiBypassDenylistAndAdblockPriority() {
        val engine = DomainFilterEngine()
        engine.updateRules(
            PxNetConfig(
                adblockEnabled = true,
                antiBypassEnabled = true,
                allowlist = listOf("doubleclick.net"),
                denylist = listOf("doubleclick.net", "tracker.example.com"),
                dnsRewrites = listOf(DnsRewriteRule("jellyfin.home", "192.168.31.254"))
            )
        )

        assertEquals(FilterDecision.REWRITE, engine.evaluate("jellyfin.home"))
        assertEquals("192.168.31.254", engine.findRewriteIp("jellyfin.home"))
        assertEquals(FilterDecision.ALLOWED, engine.evaluate("ad.doubleclick.net"))
        assertEquals(FilterDecision.BLOCKED_ANTIBYPASS, engine.evaluate("use-application-dns.net"))
        assertEquals(FilterDecision.BLOCKED_DENYLIST, engine.evaluate("sub.tracker.example.com"))
        assertEquals(FilterDecision.BLOCKED_ADBLOCK, engine.evaluate("pagead2.googlesyndication.com"))
        assertEquals(FilterDecision.ALLOWED, engine.evaluate("github.com"))
    }

    @Test
    fun parsesHostsAndAdblockFormats() {
        assertEquals("ads.example.com", DomainFilterEngine.parseBlocklistLine("0.0.0.0 ads.example.com"))
        assertEquals("tracker.test.org", DomainFilterEngine.parseBlocklistLine("||tracker.test.org^"))
        assertEquals("sub.ad.net", DomainFilterEngine.parseBlocklistLine("*.sub.ad.net"))
        assertNull(DomainFilterEngine.parseBlocklistLine("# comment line"))
        assertNull(DomainFilterEngine.parseBlocklistLine("127.0.0.1 localhost"))
    }
}
