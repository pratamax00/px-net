package com.pratamax.pxnet.core.vpn

import com.pratamax.pxnet.core.storage.PxNetConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

enum class FilterDecision {
    ALLOWED,
    REWRITE,
    BLOCKED_DENYLIST,
    BLOCKED_ADBLOCK,
    BLOCKED_ANTIBYPASS
}

class DomainFilterEngine {

    @Volatile
    private var adblockEnabled: Boolean = true

    @Volatile
    private var antiBypassEnabled: Boolean = true

    @Volatile
    private var allowlist: Set<String> = emptySet()

    @Volatile
    private var denylist: Set<String> = emptySet()

    @Volatile
    private var rewrites: Map<String, String> = emptyMap()

    @Volatile
    private var remoteBlockedDomains: Set<String> = emptySet()

    fun updateRules(config: PxNetConfig, remoteDomains: Set<String>? = null) {
        adblockEnabled = config.adblockEnabled
        antiBypassEnabled = config.antiBypassEnabled
        allowlist = config.allowlist.mapNotNull { normalizeDomain(it) }.toHashSet()
        denylist = config.denylist.mapNotNull { normalizeDomain(it) }.toHashSet()
        rewrites = config.dnsRewrites
            .mapNotNull { rw ->
                val d = normalizeDomain(rw.domain)
                if (d != null && rw.targetIp.isNotBlank()) d to rw.targetIp.trim() else null
            }
            .toMap()
        if (remoteDomains != null) {
            remoteBlockedDomains = remoteDomains
        }
    }

    fun totalBlocklistSize(): Int = BUILTIN_AD_DOMAINS.size + remoteBlockedDomains.size

    fun findRewriteIp(rawDomain: String): String? {
        val domain = normalizeDomain(rawDomain) ?: return null
        return rewrites[domain]
    }

    fun evaluate(rawDomain: String): FilterDecision {
        val domain = normalizeDomain(rawDomain) ?: return FilterDecision.ALLOWED

        // 0. Local DNS Rewrite (e.g., jellyfin.home -> 192.168.31.254)
        if (rewrites.containsKey(domain)) {
            return FilterDecision.REWRITE
        }

        // 1. Custom Allowlist always wins
        if (matchesDomainOrParent(domain, allowlist)) {
            return FilterDecision.ALLOWED
        }

        // 2. Anti-Bypass (block browser/OS DoH canary & private relay bypass)
        if (antiBypassEnabled && matchesDomainOrParent(domain, ANTIBYPASS_DOMAINS)) {
            return FilterDecision.BLOCKED_ANTIBYPASS
        }

        // 3. Custom Denylist
        if (matchesDomainOrParent(domain, denylist)) {
            return FilterDecision.BLOCKED_DENYLIST
        }

        // 4. Built-in + Remote Ad/Tracker Blocklists
        if (adblockEnabled) {
            if (matchesDomainOrParent(domain, BUILTIN_AD_DOMAINS) ||
                matchesDomainOrParent(domain, remoteBlockedDomains)
            ) {
                return FilterDecision.BLOCKED_ADBLOCK
            }
        }

        return FilterDecision.ALLOWED
    }

    suspend fun fetchBlocklistFromUrl(url: String, maxDomains: Int = 60_000): Result<Set<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val conn = (URL(url).openConnection() as HttpURLConnection).apply {
                    requestMethod = "GET"
                    instanceFollowRedirects = true
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    setRequestProperty("User-Agent", "PX-Net/0.2.0")
                }
                if (conn.responseCode !in 200..299) {
                    throw IllegalStateException("HTTP ${conn.responseCode}")
                }
                val result = HashSet<String>(4096)
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    var line = reader.readLine()
                    while (line != null && result.size < maxDomains) {
                        val parsed = parseBlocklistLine(line)
                        if (parsed != null) result.add(parsed)
                        line = reader.readLine()
                    }
                }
                conn.disconnect()
                result
            }
        }

    companion object {
        fun normalizeDomain(input: String): String? {
            val clean = input.trim().lowercase().trimEnd('.')
            if (clean.isEmpty() || !clean.contains('.') || clean.contains(' ')) return null
            return clean
        }

        fun parseBlocklistLine(rawLine: String): String? {
            val line = rawLine.trim()
            if (line.isEmpty() || line.startsWith("#") || line.startsWith("!") || line.startsWith("@@")) {
                return null
            }

            if (line.startsWith("||")) {
                val body = line.removePrefix("||").substringBefore("^").substringBefore("$").substringBefore("/")
                return normalizeDomain(body)
            }

            if (line.startsWith("0.0.0.0") || line.startsWith("127.0.0.1")) {
                val parts = line.substringBefore("#").trim().split(Regex("\\s+"))
                if (parts.size >= 2) {
                    val host = parts[1].lowercase()
                    if (host == "localhost" || host == "localhost.localdomain" || host == "broadcasthost") {
                        return null
                    }
                    return normalizeDomain(host)
                }
                return null
            }

            if (line.startsWith("*.")) {
                return normalizeDomain(line.removePrefix("*."))
            }

            if (!line.contains("/") && !line.contains("*")) {
                return normalizeDomain(line.substringBefore("#"))
            }
            return null
        }

        fun matchesDomainOrParent(domain: String, set: Set<String>): Boolean {
            if (set.isEmpty()) return false
            if (set.contains(domain)) return true
            var dotIdx = domain.indexOf('.')
            while (dotIdx != -1 && dotIdx + 1 < domain.length) {
                val parent = domain.substring(dotIdx + 1)
                if (set.contains(parent)) return true
                dotIdx = domain.indexOf('.', dotIdx + 1)
            }
            return false
        }

        val ANTIBYPASS_DOMAINS: Set<String> = hashSetOf(
            "use-application-dns.net",
            "mask.icloud.com",
            "mask-h2.icloud.com",
            "mozilla.cloudflare-dns.com",
            "doh.opendns.com",
            "dns.nextdns.io"
        )

        val BUILTIN_AD_DOMAINS: Set<String> = hashSetOf(
            "doubleclick.net",
            "googleadservices.com",
            "googlesyndication.com",
            "adservice.google.com",
            "pagead2.googlesyndication.com",
            "app-measurement.com",
            "ads.facebook.com",
            "an.facebook.com",
            "pixel.facebook.com",
            "ads.tiktok.com",
            "analytics.tiktok.com",
            "log-va.tiktokv.com",
            "ads.twitter.com",
            "ads-api.twitter.com",
            "ads.mopub.com",
            "applovin.com",
            "unityads.unity3d.com",
            "vungle.com",
            "ironsrc.com",
            "chartboost.com",
            "inmobi.com",
            "taboola.com",
            "outbrain.com",
            "criteo.com",
            "pubmatic.com",
            "rubiconproject.com",
            "openx.net",
            "adnxs.com",
            "amazon-adsystem.com",
            "scorecardresearch.com",
            "quantserve.com",
            "branch.io",
            "adjust.com",
            "appsflyer.com",
            "mixpanel.com",
            "amplitude.com",
            "flurry.com",
            "crashlytics.com",
            "bugsnag.com",
            "hotjar.com",
            "adcolony.com",
            "startappservice.com",
            "pangleglobal.com",
            "byteoversea.com",
            "miui.com.ad",
            "tracking.miui.com",
            "data.mistat.xiaomi.com",
            "metrics.icloud.com",
            "samsungads.com",
            "smetrics.samsung.com"
        )
    }
}
