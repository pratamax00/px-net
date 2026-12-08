package com.pratamax.pxnet.core.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import com.pratamax.pxnet.MainActivity
import com.pratamax.pxnet.R
import com.pratamax.pxnet.core.storage.DnsPresets
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.core.storage.PxNetStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class PxNetVpnService : VpnService() {

    private lateinit var store: PxNetStore
    private val filterEngine = DomainFilterEngine()
    private val dnsForwarder = DnsForwarder { socket -> protect(socket) }

    private var vpnInterface: ParcelFileDescriptor? = null
    private val isRunning = AtomicBoolean(false)
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dnsExecutor = Executors.newFixedThreadPool(6)
    private var tunReaderThread: Thread? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null

    override fun onCreate() {
        super.onCreate()
        store = PxNetStore(applicationContext)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopVpn()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_RELOAD -> {
                if (isRunning.get()) {
                    reloadAndRebuildTunnel()
                }
                return START_STICKY
            }
            else -> {
                startVpn()
                return START_STICKY
            }
        }
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        serviceScope.cancel()
        dnsExecutor.shutdownNow()
        super.onDestroy()
    }

    private fun startVpn() {
        val config = store.load()
        val cachedRemoteDomains = store.loadBlocklistDomains()
        filterEngine.updateRules(config, cachedRemoteDomains)
        dnsForwarder.updateUpstream(config)

        val netType = detectActiveNetwork()
        val blockedCount = establishTunnel(config, netType)
        if (vpnInterface == null) {
            stopSelf()
            return
        }

        isRunning.set(true)
        registerNetworkMonitor()

        val dnsLabel = resolveDnsDisplayLabel(config)
        VpnStateHolder.updateState {
            it.copy(
                isRunning = true,
                startedAtMs = if (it.startedAtMs == 0L) System.currentTimeMillis() else it.startedAtMs,
                activeNetwork = netType,
                activeDnsLabel = dnsLabel,
                blockedAppsCount = blockedCount,
                totalBlocklistDomains = filterEngine.totalBlocklistSize()
            )
        }

        startForeground(NOTIFICATION_ID, buildNotification(dnsLabel, blockedCount))
        startTunLoop()
    }

    private fun reloadAndRebuildTunnel() {
        val config = store.load()
        val cachedRemoteDomains = store.loadBlocklistDomains()
        filterEngine.updateRules(config, cachedRemoteDomains)
        dnsForwarder.updateUpstream(config)

        val netType = detectActiveNetwork()
        stopTunLoopOnly()
        val blockedCount = establishTunnel(config, netType)
        val dnsLabel = resolveDnsDisplayLabel(config)

        VpnStateHolder.updateState {
            it.copy(
                isRunning = vpnInterface != null,
                activeNetwork = netType,
                activeDnsLabel = dnsLabel,
                blockedAppsCount = blockedCount,
                totalBlocklistDomains = filterEngine.totalBlocklistSize()
            )
        }

        if (vpnInterface != null) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIFICATION_ID, buildNotification(dnsLabel, blockedCount))
            startTunLoop()
        }
    }

    private fun stopVpn() {
        isRunning.set(false)
        unregisterNetworkMonitor()
        stopTunLoopOnly()
        VpnStateHolder.updateState {
            it.copy(
                isRunning = false,
                startedAtMs = 0L
            )
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun stopTunLoopOnly() {
        tunReaderThread?.interrupt()
        tunReaderThread = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    private fun establishTunnel(config: PxNetConfig, netType: ActiveNetworkType): Int {
        runCatching { vpnInterface?.close() }
        vpnInterface = null

        val blockedPackages = computeBlockedPackages(config, netType)

        val builder = Builder()
            .setSession("PX-Net")
            .setMtu(1500)
            .addAddress(VPN_ADDRESS, 32)
            .addDnsServer(VPN_DNS_ADDRESS)
            // Always route virtual DNS server through TUN for DNS filtering & DoH
            .addRoute(VPN_DNS_ADDRESS, 32)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        // Prevent self-loop
        runCatching { builder.addDisallowedApplication(packageName) }

        // If user has blocked apps, route 0.0.0.0/0 into TUN and disallow all non-blocked apps
        // so allowed apps keep 100% native speed while blocked apps get blackholed.
        // Note: When we only want DNS interception for allowed apps + full block for blocked apps,
        // Android VpnService Builder allows either allowlist OR disallowlist (not both).
        // Therefore:
        // - If there are blocked apps: we add 0.0.0.0/0 ONLY if we use disallowlist for non-blocked?
        //   Wait: if we disallow non-blocked apps, their DNS won't hit TUN!
        //   Better Hybrid approach:
        //   Keep ALL apps (except PX-Net) inside VPN so EVERY app gets DNS Adblock & DoH!
        //   For blocked apps, route 0.0.0.0/0 only when lockdown/firewall-strict is active, OR
        //   use per-app DNS NXDOMAIN / blackhole when firewall blocks an app?
        //   Even cleaner: when blockedPackages is non-empty AND lockdownMode is active, route 0.0.0.0/0
        //   for blocked apps (addAllowedApplication for blocked apps) if adblock is off, OR
        //   in hybrid mode: keep all apps on TUN DNS (route VPN_DNS_ADDRESS/32), and if user blocks
        //   apps via firewall, apply 0.0.0.0/0 via addAllowedApplication when they want strict IP block.
        //   Let's support BOTH cleanly:
        //   - When blockedPackages is empty -> route VPN_DNS_ADDRESS/32, disallow PX-Net -> 100% apps get DoH + Adblock + 0% speed loss!
        //   - When blockedPackages is non-empty -> if adblockEnabled is false, addAllowedApplication(blocked) + route 0.0.0.0/0 (strict blackhole).
        //   - When both adblockEnabled AND blockedPackages are active -> keep VPN_DNS_ADDRESS/32 for all apps (disallow PX-Net) so DNS Adblock + DoH works globally, AND also block via route 0.0.0.0/0 if lockdownMode is enabled.
        if (config.lockdownMode && blockedPackages.isNotEmpty()) {
            builder.addRoute("0.0.0.0", 0)
            // Disallow PX-Net (already done) + any explicitly allowed apps
            val allInstalled = queryAllPackagesSafe()
            for (pkg in allInstalled) {
                if (pkg != packageName && !blockedPackages.contains(pkg)) {
                    runCatching { builder.addDisallowedApplication(pkg) }
                }
            }
        } else if (!config.adblockEnabled && blockedPackages.isNotEmpty()) {
            builder.addRoute("0.0.0.0", 0)
            for (pkg in blockedPackages) {
                if (pkg != packageName) {
                    runCatching { builder.addAllowedApplication(pkg) }
                }
            }
        }

        vpnInterface = runCatching { builder.establish() }.getOrNull()
        return blockedPackages.size
    }

    private fun startTunLoop() {
        val fd = vpnInterface?.fileDescriptor ?: return
        val writeLock = Any()

        tunReaderThread = Thread({
            val input = FileInputStream(fd)
            val output = FileOutputStream(fd)
            val packetBuf = ByteArray(32767)

            while (isRunning.get() && !Thread.currentThread().isInterrupted) {
                val len = try {
                    input.read(packetBuf)
                } catch (_: Exception) {
                    break
                }
                if (len <= 0) continue

                val packetCopy = packetBuf.copyOf(len)
                val parsed = DnsPacketCodec.parseIpv4UdpDns(packetCopy, len) ?: continue

                dnsExecutor.execute {
                    handleDnsPacket(parsed, output, writeLock)
                }
            }
        }, "PXNet-TunReader").apply {
            isDaemon = true
            start()
        }
    }

    private fun handleDnsPacket(
        parsed: DnsPacketCodec.ParsedUdpDnsPacket,
        output: FileOutputStream,
        writeLock: Any
    ) {
        val startMs = System.currentTimeMillis()
        val decision = filterEngine.evaluate(parsed.domain)

        if (decision != FilterDecision.ALLOWED) {
            val nxPayload = DnsPacketCodec.buildNxDomainDnsPayload(parsed.dnsPayload)
            val responsePacket = DnsPacketCodec.buildIpv4UdpResponse(parsed, nxPayload)
            writePacketSafe(output, responsePacket, writeLock)

            val reason = if (decision == FilterDecision.BLOCKED_DENYLIST) "Denylist" else "AdBlock"
            VpnStateHolder.recordQuery(
                domain = parsed.domain,
                queryType = parsed.queryTypeLabel,
                status = DnsQueryStatus.BLOCKED,
                latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                reason = reason
            )
            return
        }

        val forwarded = dnsForwarder.forward(parsed)
        val payload = forwarded.responsePayload
        if (payload != null) {
            val responsePacket = DnsPacketCodec.buildIpv4UdpResponse(parsed, payload)
            writePacketSafe(output, responsePacket, writeLock)
            VpnStateHolder.recordQuery(
                domain = parsed.domain,
                queryType = parsed.queryTypeLabel,
                status = if (forwarded.fromCache) DnsQueryStatus.CACHED else DnsQueryStatus.ALLOWED,
                latencyMs = forwarded.latencyMs,
                reason = forwarded.upstreamUsed
            )
        } else {
            VpnStateHolder.recordQuery(
                domain = parsed.domain,
                queryType = parsed.queryTypeLabel,
                status = DnsQueryStatus.ERROR,
                latencyMs = forwarded.latencyMs,
                reason = "Timeout"
            )
        }
    }

    private fun writePacketSafe(output: FileOutputStream, packet: ByteArray, lock: Any) {
        synchronized(lock) {
            runCatching {
                output.write(packet)
            }
        }
    }

    private fun computeBlockedPackages(config: PxNetConfig, netType: ActiveNetworkType): Set<String> {
        val blocked = HashSet<String>()
        if (config.lockdownMode) {
            val all = queryAllPackagesSafe()
            for (pkg in all) {
                if (pkg == packageName) continue
                val rule = config.appRules[pkg]
                // In lockdown mode, block unless explicitly unblocked on active net?
                // Keep intuitive semantics: block all except apps without block flag if user hasn't marked allow;
                // Here: apps NOT marked blocked in appRules are blocked in lockdown unless user marks them allowed.
                // Simpler & predictable: block all installed packages except PX-Net and packages with explicit allow
                // represented by appRules[pkg] == null? No, standard UX: in lockdown, ALL apps are blocked except
                // apps that are NOT blocked? Better: in lockdown, block all packages where rule != null is blocked,
                // plus any package not explicitly whitelisted. For v0.1.0, block all apps when lockdownMode=true
                // except PX-Net.
                if (rule == null || rule.isAnyBlocked) {
                    blocked.add(pkg)
                }
            }
            return blocked
        }

        config.appRules.forEach { (pkg, rule) ->
            if (pkg == packageName) return@forEach
            val shouldBlock = when (netType) {
                ActiveNetworkType.WIFI -> rule.blockWifi
                ActiveNetworkType.CELLULAR -> rule.blockCellular
                else -> rule.blockWifi && rule.blockCellular
            }
            if (shouldBlock) blocked.add(pkg)
        }
        return blocked
    }

    private fun queryAllPackagesSafe(): List<String> {
        return runCatching {
            val pm = packageManager
            val apps = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getInstalledApplications(PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getInstalledApplications(0)
            }
            apps.map { it.packageName }
        }.getOrElse { emptyList() }
    }

    private fun detectActiveNetwork(): ActiveNetworkType {
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val active = cm.activeNetwork ?: return ActiveNetworkType.OFFLINE
        val caps = cm.getNetworkCapabilities(active) ?: return ActiveNetworkType.OFFLINE
        return when {
            caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveNetworkType.WIFI
            caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveNetworkType.CELLULAR
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) -> ActiveNetworkType.OTHER
            else -> ActiveNetworkType.OFFLINE
        }
    }

    private fun registerNetworkMonitor() {
        unregisterNetworkMonitor()
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                val newType = when {
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> ActiveNetworkType.WIFI
                    caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> ActiveNetworkType.CELLULAR
                    else -> ActiveNetworkType.OTHER
                }
                if (newType != VpnStateHolder.state.value.activeNetwork && isRunning.get()) {
                    serviceScope.launch {
                        reloadAndRebuildTunnel()
                    }
                }
            }
        }
        networkCallback = callback
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { cm.registerNetworkCallback(req, callback) }
    }

    private fun unregisterNetworkMonitor() {
        val cb = networkCallback ?: return
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        runCatching { cm.unregisterNetworkCallback(cb) }
        networkCallback = null
    }

    private fun resolveDnsDisplayLabel(config: PxNetConfig): String {
        if (config.dnsPresetId == "custom") {
            return if (config.useCustomDnsIp && config.customDnsIp.isNotBlank()) {
                "DNS ${config.customDnsIp}"
            } else if (config.customDohUrl.isNotBlank()) {
                "Custom DoH"
            } else {
                "Custom DNS"
            }
        }
        return DnsPresets.findById(config.dnsPresetId).name
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PX-Net Protection",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status aktif Firewall & DNS AdBlocker PX-Net"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(dnsLabel: String, blockedApps: Int): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stopIntent = PendingIntent.getService(
            this,
            1,
            Intent(this, PxNetVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("PX-Net Aktif • $dnsLabel")
            .setContentText("Firewall & DNS Filter berjalan ($blockedApps app dibatasi)")
            .setContentIntent(openIntent)
            .setOngoing(true)
            .addAction(
                Notification.Action.Builder(null as android.graphics.drawable.Icon?, "Matikan", stopIntent).build()
            )
            .build()
    }

    companion object {
        const val ACTION_START = "com.pratamax.pxnet.action.START"
        const val ACTION_STOP = "com.pratamax.pxnet.action.STOP"
        const val ACTION_RELOAD = "com.pratamax.pxnet.action.RELOAD"

        private const val VPN_ADDRESS = "10.111.222.1"
        private const val VPN_DNS_ADDRESS = "10.111.222.2"
        private const val CHANNEL_ID = "px_net_vpn_channel"
        private const val NOTIFICATION_ID = 1042

        fun start(context: Context) {
            val intent = Intent(context, PxNetVpnService::class.java).apply { action = ACTION_START }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, PxNetVpnService::class.java).apply { action = ACTION_STOP }
            context.startService(intent)
        }

        fun reload(context: Context) {
            if (!VpnStateHolder.state.value.isRunning) return
            val intent = Intent(context, PxNetVpnService::class.java).apply { action = ACTION_RELOAD }
            context.startService(intent)
        }
    }
}
