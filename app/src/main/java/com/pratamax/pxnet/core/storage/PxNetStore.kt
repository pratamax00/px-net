package com.pratamax.pxnet.core.storage

import android.content.Context
import androidx.compose.runtime.Immutable
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

@Immutable
data class DnsPreset(
    val id: String,
    val name: String,
    val subtitle: String,
    val dohUrl: String,
    val dotHost: String,
    val fallbackIp: String
)

object DnsPresets {
    val ALL: List<DnsPreset> = listOf(
        DnsPreset(
            id = "cloudflare",
            name = "Cloudflare",
            subtitle = "1.1.1.1 • Cepat & Privasi",
            dohUrl = "https://cloudflare-dns.com/dns-query",
            dotHost = "1dot1dot1dot1.cloudflare-dns.com",
            fallbackIp = "1.1.1.1"
        ),
        DnsPreset(
            id = "adguard",
            name = "AdGuard DNS",
            subtitle = "Blokir Iklan & Tracker",
            dohUrl = "https://dns.adguard-dns.com/dns-query",
            dotHost = "dns.adguard-dns.com",
            fallbackIp = "94.140.14.14"
        ),
        DnsPreset(
            id = "quad9",
            name = "Quad9 Security",
            subtitle = "9.9.9.9 • Anti Malware",
            dohUrl = "https://dns.quad9.net/dns-query",
            dotHost = "dns.quad9.net",
            fallbackIp = "9.9.9.9"
        ),
        DnsPreset(
            id = "cloudflare_family",
            name = "Cloudflare Family",
            subtitle = "1.1.1.3 • Anti Malware & Dewasa",
            dohUrl = "https://family.cloudflare-dns.com/dns-query",
            dotHost = "family.cloudflare-dns.com",
            fallbackIp = "1.1.1.3"
        ),
        DnsPreset(
            id = "google",
            name = "Google DNS",
            subtitle = "8.8.8.8 • Stabil Global",
            dohUrl = "https://dns.google/dns-query",
            dotHost = "dns.google",
            fallbackIp = "8.8.8.8"
        ),
        DnsPreset(
            id = "custom",
            name = "Custom / Homeserver",
            subtitle = "AdGuard Home / Pi-hole / DoH / DoT",
            dohUrl = "",
            dotHost = "",
            fallbackIp = "1.1.1.1"
        )
    )

    fun findById(id: String): DnsPreset = ALL.firstOrNull { it.id == id } ?: ALL.first()
}

@Immutable
data class AppFirewallRule(
    val blockWifi: Boolean = false,
    val blockCellular: Boolean = false,
    val blockScreenOff: Boolean = false
) {
    val isAnyBlocked: Boolean get() = blockWifi || blockCellular || blockScreenOff
}

@Immutable
data class RemoteBlocklistSource(
    val id: String,
    val name: String,
    val url: String,
    val enabled: Boolean = true,
    val domainCount: Int = 0,
    val lastUpdatedEpoch: Long = 0L
)

@Immutable
data class DnsRewriteRule(
    val domain: String,
    val targetIp: String
)

@Immutable
data class WolDevice(
    val id: String,
    val name: String,
    val macAddress: String,
    val broadcastIp: String = "255.255.255.255",
    val port: Int = 9
)

@Immutable
data class SpeedTestRecord(
    val id: String,
    val timestampMs: Long,
    val downloadMbps: Double,
    val uploadMbps: Double,
    val pingMs: Long,
    val jitterMs: Long,
    val networkLabel: String
)

@Immutable
data class PingLogRecord(
    val id: String,
    val timestampMs: Long,
    val host: String,
    val resolvedIp: String,
    val sentCount: Int,
    val receivedCount: Int,
    val minMs: Long,
    val avgMs: Long,
    val maxMs: Long,
    val jitterMs: Long
) {
    val lossPercent: Int
        get() = if (sentCount <= 0) 100 else (((sentCount - receivedCount) * 100) / sentCount).coerceIn(0, 100)
}

@Immutable
data class PxNetConfig(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val themeMode: String = "AMOLED",
    val language: String = "id",
    val adblockEnabled: Boolean = true,
    val antiBypassEnabled: Boolean = true,
    val lockdownMode: Boolean = false,
    val blockSystemApps: Boolean = false,
    val autoStartOnBoot: Boolean = false,
    val autoSyncBlocklist: Boolean = true,
    val dnsProtocol: String = "DOH", // DOH | DOT | UDP
    val dnsPresetId: String = "cloudflare",
    val customDohUrl: String = "",
    val customDotHost: String = "",
    val customDnsIp: String = "",
    val useCustomDnsIp: Boolean = false,
    val homeWifiEnabled: Boolean = false,
    val homeWifiSsid: String = "",
    val homeWifiDnsIp: String = "",
    val appRules: Map<String, AppFirewallRule> = emptyMap(),
    val allowlist: List<String> = emptyList(),
    val denylist: List<String> = emptyList(),
    val dnsRewrites: List<DnsRewriteRule> = emptyList(),
    val remoteBlocklists: List<RemoteBlocklistSource> = DEFAULT_BLOCKLISTS,
    val wolDevices: List<WolDevice> = emptyList(),
    val speedTestHistory: List<SpeedTestRecord> = emptyList(),
    val pingHistory: List<PingLogRecord> = emptyList()
) {
    fun resolveActiveDohUrl(): String? {
        if (dnsProtocol.equals("UDP", ignoreCase = true) || dnsProtocol.equals("DOT", ignoreCase = true)) {
            return null
        }
        if (dnsPresetId == "custom") {
            if (useCustomDnsIp) return null
            return customDohUrl.trim().takeIf { it.startsWith("https://") }
        }
        return DnsPresets.findById(dnsPresetId).dohUrl
    }

    fun resolveActiveDotHost(): String? {
        if (!dnsProtocol.equals("DOT", ignoreCase = true)) return null
        if (dnsPresetId == "custom") {
            if (useCustomDnsIp) return null
            return customDotHost.trim().takeIf { it.isNotEmpty() }
        }
        return DnsPresets.findById(dnsPresetId).dotHost.takeIf { it.isNotEmpty() }
    }

    fun resolveActiveUdpIp(currentWifiSsid: String? = null): String {
        if (homeWifiEnabled &&
            homeWifiSsid.isNotBlank() &&
            homeWifiDnsIp.isNotBlank() &&
            !currentWifiSsid.isNullOrBlank() &&
            currentWifiSsid.trim('"').equals(homeWifiSsid.trim(), ignoreCase = true)
        ) {
            return homeWifiDnsIp.trim()
        }
        if (dnsPresetId == "custom" && customDnsIp.isNotBlank()) {
            return customDnsIp.trim()
        }
        return DnsPresets.findById(dnsPresetId).fallbackIp
    }

    fun isHomeWifiMatched(currentWifiSsid: String?): Boolean {
        return homeWifiEnabled &&
            homeWifiSsid.isNotBlank() &&
            homeWifiDnsIp.isNotBlank() &&
            !currentWifiSsid.isNullOrBlank() &&
            currentWifiSsid.trim('"').equals(homeWifiSsid.trim(), ignoreCase = true)
    }

    companion object {
        const val CURRENT_SCHEMA_VERSION = 3

        val DEFAULT_BLOCKLISTS = listOf(
            RemoteBlocklistSource(
                id = "oisd_small",
                name = "OISD Small (Ads & Trackers)",
                url = "https://small.oisd.nl/domainswild2",
                enabled = true
            ),
            RemoteBlocklistSource(
                id = "adguard_dns",
                name = "AdGuard DNS Filter",
                url = "https://adguardteam.github.io/AdGuardSDNSFilter/Filters/filter.txt",
                enabled = false
            ),
            RemoteBlocklistSource(
                id = "stevenblack",
                name = "StevenBlack Unified Hosts",
                url = "https://raw.githubusercontent.com/StevenBlack/hosts/master/hosts",
                enabled = false
            )
        )
    }
}

class PxNetStore(context: Context) {
    private val storeFile = File(context.filesDir, "px_net_store.json")
    private val blocklistCacheFile = File(context.filesDir, "blocklist_cache.txt")

    @Synchronized
    fun load(): PxNetConfig {
        if (!storeFile.exists()) return PxNetConfig()
        return runCatching {
            val raw = storeFile.readText(Charsets.UTF_8)
            fromJson(raw)
        }.getOrElse { PxNetConfig() }
    }

    @Synchronized
    fun save(config: PxNetConfig) {
        runCatching {
            val tmp = File(storeFile.parentFile, "px_net_store.json.tmp")
            tmp.writeText(toJson(config), Charsets.UTF_8)
            if (storeFile.exists()) storeFile.delete()
            tmp.renameTo(storeFile)
        }
    }

    @Synchronized
    fun saveBlocklistDomains(domains: Set<String>) {
        runCatching {
            blocklistCacheFile.writeText(domains.joinToString("\n"), Charsets.UTF_8)
        }
    }

    @Synchronized
    fun loadBlocklistDomains(): Set<String> {
        if (!blocklistCacheFile.exists()) return emptySet()
        return runCatching {
            blocklistCacheFile.useLines(Charsets.UTF_8) { seq ->
                seq.map { it.trim() }.filter { it.isNotEmpty() }.toHashSet()
            }
        }.getOrElse { emptySet() }
    }

    fun exportJson(config: PxNetConfig): String = toJson(config)

    fun importJson(raw: String): Result<PxNetConfig> = runCatching {
        val parsed = fromJson(raw)
        save(parsed)
        parsed
    }

    companion object {
        fun toJson(config: PxNetConfig): String {
            val root = JSONObject()
            root.put("schemaVersion", PxNetConfig.CURRENT_SCHEMA_VERSION)
            root.put("themeMode", config.themeMode)
            root.put("language", config.language)
            root.put("adblockEnabled", config.adblockEnabled)
            root.put("antiBypassEnabled", config.antiBypassEnabled)
            root.put("lockdownMode", config.lockdownMode)
            root.put("blockSystemApps", config.blockSystemApps)
            root.put("autoStartOnBoot", config.autoStartOnBoot)
            root.put("autoSyncBlocklist", config.autoSyncBlocklist)
            root.put("dnsProtocol", config.dnsProtocol)
            root.put("dnsPresetId", config.dnsPresetId)
            root.put("customDohUrl", config.customDohUrl)
            root.put("customDotHost", config.customDotHost)
            root.put("customDnsIp", config.customDnsIp)
            root.put("useCustomDnsIp", config.useCustomDnsIp)
            root.put("homeWifiEnabled", config.homeWifiEnabled)
            root.put("homeWifiSsid", config.homeWifiSsid)
            root.put("homeWifiDnsIp", config.homeWifiDnsIp)

            val rulesObj = JSONObject()
            config.appRules.forEach { (pkg, rule) ->
                if (rule.isAnyBlocked) {
                    val r = JSONObject()
                    r.put("blockWifi", rule.blockWifi)
                    r.put("blockCellular", rule.blockCellular)
                    r.put("blockScreenOff", rule.blockScreenOff)
                    rulesObj.put(pkg, r)
                }
            }
            root.put("appRules", rulesObj)

            root.put("allowlist", JSONArray(config.allowlist))
            root.put("denylist", JSONArray(config.denylist))

            val rwArr = JSONArray()
            config.dnsRewrites.forEach { rw ->
                val o = JSONObject()
                o.put("domain", rw.domain)
                o.put("targetIp", rw.targetIp)
                rwArr.put(o)
            }
            root.put("dnsRewrites", rwArr)

            val blArr = JSONArray()
            config.remoteBlocklists.forEach { src ->
                val o = JSONObject()
                o.put("id", src.id)
                o.put("name", src.name)
                o.put("url", src.url)
                o.put("enabled", src.enabled)
                o.put("domainCount", src.domainCount)
                o.put("lastUpdatedEpoch", src.lastUpdatedEpoch)
                blArr.put(o)
            }
            root.put("remoteBlocklists", blArr)

            val wolArr = JSONArray()
            config.wolDevices.forEach { d ->
                val o = JSONObject()
                o.put("id", d.id)
                o.put("name", d.name)
                o.put("macAddress", d.macAddress)
                o.put("broadcastIp", d.broadcastIp)
                o.put("port", d.port)
                wolArr.put(o)
            }
            root.put("wolDevices", wolArr)

            val stArr = JSONArray()
            config.speedTestHistory.take(15).forEach { st ->
                val o = JSONObject()
                o.put("id", st.id)
                o.put("timestampMs", st.timestampMs)
                o.put("downloadMbps", st.downloadMbps)
                o.put("uploadMbps", st.uploadMbps)
                o.put("pingMs", st.pingMs)
                o.put("jitterMs", st.jitterMs)
                o.put("networkLabel", st.networkLabel)
                stArr.put(o)
            }
            root.put("speedTestHistory", stArr)

            val pingArr = JSONArray()
            config.pingHistory.take(30).forEach { p ->
                val o = JSONObject()
                o.put("id", p.id)
                o.put("timestampMs", p.timestampMs)
                o.put("host", p.host)
                o.put("resolvedIp", p.resolvedIp)
                o.put("sentCount", p.sentCount)
                o.put("receivedCount", p.receivedCount)
                o.put("minMs", p.minMs)
                o.put("avgMs", p.avgMs)
                o.put("maxMs", p.maxMs)
                o.put("jitterMs", p.jitterMs)
                pingArr.put(o)
            }
            root.put("pingHistory", pingArr)

            return root.toString(2)
        }

        fun fromJson(raw: String): PxNetConfig {
            val root = JSONObject(raw)
            val rulesMap = mutableMapOf<String, AppFirewallRule>()
            val rulesObj = root.optJSONObject("appRules")
            if (rulesObj != null) {
                val keys = rulesObj.keys()
                while (keys.hasNext()) {
                    val pkg = keys.next()
                    val r = rulesObj.optJSONObject(pkg) ?: continue
                    val rule = AppFirewallRule(
                        blockWifi = r.optBoolean("blockWifi", false),
                        blockCellular = r.optBoolean("blockCellular", false),
                        blockScreenOff = r.optBoolean("blockScreenOff", false)
                    )
                    if (rule.isAnyBlocked) {
                        rulesMap[pkg] = rule
                    }
                }
            }

            val allowlist = mutableListOf<String>()
            val allowArr = root.optJSONArray("allowlist")
            if (allowArr != null) {
                for (i in 0 until allowArr.length()) {
                    val item = allowArr.optString(i, "").trim().lowercase()
                    if (item.isNotEmpty() && !allowlist.contains(item)) allowlist.add(item)
                }
            }

            val denylist = mutableListOf<String>()
            val denyArr = root.optJSONArray("denylist")
            if (denyArr != null) {
                for (i in 0 until denyArr.length()) {
                    val item = denyArr.optString(i, "").trim().lowercase()
                    if (item.isNotEmpty() && !denylist.contains(item)) denylist.add(item)
                }
            }

            val rewrites = mutableListOf<DnsRewriteRule>()
            val rwArr = root.optJSONArray("dnsRewrites")
            if (rwArr != null) {
                for (i in 0 until rwArr.length()) {
                    val o = rwArr.optJSONObject(i) ?: continue
                    val dom = o.optString("domain", "").trim().lowercase()
                    val ip = o.optString("targetIp", "").trim()
                    if (dom.isNotEmpty() && ip.isNotEmpty()) {
                        rewrites.add(DnsRewriteRule(dom, ip))
                    }
                }
            }

            val blocklists = mutableListOf<RemoteBlocklistSource>()
            val blArr = root.optJSONArray("remoteBlocklists")
            if (blArr != null && blArr.length() > 0) {
                for (i in 0 until blArr.length()) {
                    val o = blArr.optJSONObject(i) ?: continue
                    val id = o.optString("id", "").ifBlank { "bl_$i" }
                    val name = o.optString("name", id)
                    val url = o.optString("url", "")
                    if (url.isNotBlank()) {
                        blocklists.add(
                            RemoteBlocklistSource(
                                id = id,
                                name = name,
                                url = url,
                                enabled = o.optBoolean("enabled", true),
                                domainCount = o.optInt("domainCount", 0),
                                lastUpdatedEpoch = o.optLong("lastUpdatedEpoch", 0L)
                            )
                        )
                    }
                }
            }

            val wolDevices = mutableListOf<WolDevice>()
            val wolArr = root.optJSONArray("wolDevices")
            if (wolArr != null) {
                for (i in 0 until wolArr.length()) {
                    val o = wolArr.optJSONObject(i) ?: continue
                    val mac = o.optString("macAddress", "").trim()
                    if (mac.isNotEmpty()) {
                        wolDevices.add(
                            WolDevice(
                                id = o.optString("id", "wol_$i"),
                                name = o.optString("name", "Server"),
                                macAddress = mac,
                                broadcastIp = o.optString("broadcastIp", "255.255.255.255"),
                                port = o.optInt("port", 9)
                            )
                        )
                    }
                }
            }

            val speedHistory = mutableListOf<SpeedTestRecord>()
            val stArr = root.optJSONArray("speedTestHistory")
            if (stArr != null) {
                for (i in 0 until stArr.length()) {
                    val o = stArr.optJSONObject(i) ?: continue
                    speedHistory.add(
                        SpeedTestRecord(
                            id = o.optString("id", "st_$i"),
                            timestampMs = o.optLong("timestampMs", 0L),
                            downloadMbps = o.optDouble("downloadMbps", 0.0),
                            uploadMbps = o.optDouble("uploadMbps", 0.0),
                            pingMs = o.optLong("pingMs", 0L),
                            jitterMs = o.optLong("jitterMs", 0L),
                            networkLabel = o.optString("networkLabel", "Network")
                        )
                    )
                }
            }

            val pingHistory = mutableListOf<PingLogRecord>()
            val pingArr = root.optJSONArray("pingHistory")
            if (pingArr != null) {
                for (i in 0 until pingArr.length()) {
                    val o = pingArr.optJSONObject(i) ?: continue
                    val host = o.optString("host", "").trim()
                    if (host.isNotEmpty()) {
                        pingHistory.add(
                            PingLogRecord(
                                id = o.optString("id", "ping_$i"),
                                timestampMs = o.optLong("timestampMs", 0L),
                                host = host,
                                resolvedIp = o.optString("resolvedIp", ""),
                                sentCount = o.optInt("sentCount", 0),
                                receivedCount = o.optInt("receivedCount", 0),
                                minMs = o.optLong("minMs", 0L),
                                avgMs = o.optLong("avgMs", 0L),
                                maxMs = o.optLong("maxMs", 0L),
                                jitterMs = o.optLong("jitterMs", 0L)
                            )
                        )
                    }
                }
            }

            return PxNetConfig(
                schemaVersion = root.optInt("schemaVersion", PxNetConfig.CURRENT_SCHEMA_VERSION),
                themeMode = root.optString("themeMode", "AMOLED"),
                language = root.optString("language", "id"),
                adblockEnabled = root.optBoolean("adblockEnabled", true),
                antiBypassEnabled = root.optBoolean("antiBypassEnabled", true),
                lockdownMode = root.optBoolean("lockdownMode", false),
                blockSystemApps = root.optBoolean("blockSystemApps", false),
                autoStartOnBoot = root.optBoolean("autoStartOnBoot", false),
                autoSyncBlocklist = root.optBoolean("autoSyncBlocklist", true),
                dnsProtocol = root.optString("dnsProtocol", "DOH"),
                dnsPresetId = root.optString("dnsPresetId", "cloudflare"),
                customDohUrl = root.optString("customDohUrl", ""),
                customDotHost = root.optString("customDotHost", ""),
                customDnsIp = root.optString("customDnsIp", ""),
                useCustomDnsIp = root.optBoolean("useCustomDnsIp", false),
                homeWifiEnabled = root.optBoolean("homeWifiEnabled", false),
                homeWifiSsid = root.optString("homeWifiSsid", ""),
                homeWifiDnsIp = root.optString("homeWifiDnsIp", ""),
                appRules = rulesMap,
                allowlist = allowlist,
                denylist = denylist,
                dnsRewrites = rewrites,
                remoteBlocklists = if (blocklists.isNotEmpty()) blocklists else PxNetConfig.DEFAULT_BLOCKLISTS,
                wolDevices = wolDevices,
                speedTestHistory = speedHistory,
                pingHistory = pingHistory
            )
        }
    }
}
