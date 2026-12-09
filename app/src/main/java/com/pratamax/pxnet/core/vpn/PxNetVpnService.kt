package com.pratamax.pxnet.core.vpn

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.TrafficStats
import android.net.VpnService
import android.net.wifi.WifiManager
import android.os.Build
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import com.pratamax.pxnet.MainActivity
import com.pratamax.pxnet.R
import com.pratamax.pxnet.core.storage.DnsPresets
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.core.storage.PxNetStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean

class PxNetVpnService : VpnService() {

    private lateinit var store: PxNetStore
    private val filterEngine = DomainFilterEngine()
    private val dnsForwarder = DnsForwarder(
        protectDatagram = { socket -> protect(socket) },
        protectTcp = { socket -> protect(socket) }
    )

    private var vpnInterface: ParcelFileDescriptor? = null
    private val isRunning = AtomicBoolean(false)
    private val isPaused = AtomicBoolean(false)
    private val isScreenOff = AtomicBoolean(false)

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val dnsExecutor = Executors.newFixedThreadPool(6)
    private var tunReaderThread: Thread? = null
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var screenReceiver: BroadcastReceiver? = null
    private var speedJob: Job? = null
    private var pauseTimerJob: Job? = null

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
                if (isRunning.get() && !isPaused.get()) {
                    reloadAndRebuildTunnel()
                }
                return START_STICKY
            }
            ACTION_PAUSE -> {
                val minutes = intent.getIntExtra(EXTRA_PAUSE_MINUTES, 5).coerceIn(1, 180)
                pauseVpn(minutes)
                return START_STICKY
            }
            ACTION_RESUME -> {
                resumeVpn()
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
        pauseTimerJob?.cancel()
        isPaused.set(false)
        isScreenOff.set(!isDeviceInteractive())

        val config = store.load()
        val cachedRemoteDomains = store.loadBlocklistDomains()
        val netType = detectActiveNetwork()
        val ssid = if (netType == ActiveNetworkType.WIFI) detectWifiSsid() else ""

        filterEngine.updateRules(config, cachedRemoteDomains)
        dnsForwarder.updateUpstream(config, ssid)

        val blockedCount = establishTunnel(config, netType, isScreenOff.get())
        if (vpnInterface == null) {
            stopSelf()
            return
        }

        isRunning.set(true)
        registerNetworkMonitor()
        registerScreenReceiver()
        startSpeedMonitor()

        val homeMatched = config.isHomeWifiMatched(ssid)
        val dnsLabel = resolveDnsDisplayLabel(config, homeMatched)
        VpnStateHolder.updateState {
            it.copy(
                isRunning = true,
                isPaused = false,
                pausedUntilMs = 0L,
                startedAtMs = if (it.startedAtMs == 0L) System.currentTimeMillis() else it.startedAtMs,
                activeNetwork = netType,
                currentWifiSsid = ssid,
                homeProfileActive = homeMatched,
                screenOffActive = isScreenOff.get(),
                activeDnsLabel = dnsLabel,
                blockedAppsCount = blockedCount,
                totalBlocklistDomains = filterEngine.totalBlocklistSize()
            )
        }

        startForeground(NOTIFICATION_ID, buildNotification(dnsLabel, blockedCount, 0L, 0L, paused = false))
        PxNetTileService.requestSync(applicationContext)
        startTunLoop()
    }

    private fun pauseVpn(minutes: Int) {
        if (!isRunning.get()) return
        pauseTimerJob?.cancel()
        isPaused.set(true)
        stopTunLoopOnly()
        val untilMs = System.currentTimeMillis() + minutes * 60_000L

        VpnStateHolder.updateState {
            it.copy(
                isPaused = true,
                pausedUntilMs = untilMs,
                downloadBytesPerSec = 0L,
                uploadBytesPerSec = 0L
            )
        }

        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.notify(
            NOTIFICATION_ID,
            buildNotification("Dijeda ${minutes}m", 0, 0L, 0L, paused = true)
        )
        PxNetTileService.requestSync(applicationContext)

        pauseTimerJob = serviceScope.launch {
            delay(minutes * 60_000L)
            if (isPaused.get()) {
                resumeVpn()
            }
        }
    }

    private fun resumeVpn() {
        pauseTimerJob?.cancel()
        isPaused.set(false)
        startVpn()
    }

    private fun reloadAndRebuildTunnel() {
        if (isPaused.get()) return
        val config = store.load()
        val cachedRemoteDomains = store.loadBlocklistDomains()
        val netType = detectActiveNetwork()
        val ssid = if (netType == ActiveNetworkType.WIFI) detectWifiSsid() else ""

        filterEngine.updateRules(config, cachedRemoteDomains)
        dnsForwarder.updateUpstream(config, ssid)

        stopTunLoopOnly()
        val blockedCount = establishTunnel(config, netType, isScreenOff.get())
        val homeMatched = config.isHomeWifiMatched(ssid)
        val dnsLabel = resolveDnsDisplayLabel(config, homeMatched)

        VpnStateHolder.updateState {
            it.copy(
                isRunning = vpnInterface != null,
                activeNetwork = netType,
                currentWifiSsid = ssid,
                homeProfileActive = homeMatched,
                screenOffActive = isScreenOff.get(),
                activeDnsLabel = dnsLabel,
                blockedAppsCount = blockedCount,
                totalBlocklistDomains = filterEngine.totalBlocklistSize()
            )
        }

        if (vpnInterface != null) {
            val st = VpnStateHolder.state.value
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(
                NOTIFICATION_ID,
                buildNotification(dnsLabel, blockedCount, st.downloadBytesPerSec, st.uploadBytesPerSec, paused = false)
            )
            startTunLoop()
        }
    }

    private fun stopVpn() {
        pauseTimerJob?.cancel()
        speedJob?.cancel()
        isRunning.set(false)
        isPaused.set(false)
        unregisterNetworkMonitor()
        unregisterScreenReceiver()
        stopTunLoopOnly()
        VpnStateHolder.updateState {
            it.copy(
                isRunning = false,
                isPaused = false,
                pausedUntilMs = 0L,
                startedAtMs = 0L,
                downloadBytesPerSec = 0L,
                uploadBytesPerSec = 0L
            )
        }
        PxNetTileService.requestSync(applicationContext)
        stopForeground(STOP_FOREGROUND_REMOVE)
    }

    private fun stopTunLoopOnly() {
        tunReaderThread?.interrupt()
        tunReaderThread = null
        runCatching { vpnInterface?.close() }
        vpnInterface = null
    }

    private fun establishTunnel(config: PxNetConfig, netType: ActiveNetworkType, screenOff: Boolean): Int {
        runCatching { vpnInterface?.close() }
        vpnInterface = null

        val blockedPackages = computeBlockedPackages(config, netType, screenOff)

        val builder = Builder()
            .setSession("PX-Net")
            .setMtu(1500)
            .addAddress(VPN_ADDRESS, 32)
            .addDnsServer(VPN_DNS_ADDRESS)
            .addRoute(VPN_DNS_ADDRESS, 32)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            builder.setMetered(false)
        }

        // Always exclude PX-Net to avoid packet loop
        runCatching { builder.addDisallowedApplication(packageName) }

        if (config.lockdownMode && blockedPackages.isNotEmpty()) {
            builder.addRoute("0.0.0.0", 0)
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

            while (isRunning.get() && !isPaused.get() && !Thread.currentThread().isInterrupted) {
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

        // Local DNS Rewrite (e.g. jellyfin.home -> 192.168.31.254)
        if (decision == FilterDecision.REWRITE) {
            val targetIp = filterEngine.findRewriteIp(parsed.domain)
            val synthetic = if (targetIp != null && parsed.queryType == 1) {
                DnsPacketCodec.buildARecordDnsPayload(parsed, targetIp)
            } else {
                null
            }
            if (synthetic != null) {
                val responsePacket = DnsPacketCodec.buildIpv4UdpResponse(parsed, synthetic)
                writePacketSafe(output, responsePacket, writeLock)
                VpnStateHolder.recordQuery(
                    domain = parsed.domain,
                    queryType = parsed.queryTypeLabel,
                    status = DnsQueryStatus.REWRITE,
                    latencyMs = (System.currentTimeMillis() - startMs).coerceAtLeast(0L),
                    reason = "Rewrite → $targetIp"
                )
                return
            }
        }

        if (decision == FilterDecision.BLOCKED_DENYLIST ||
            decision == FilterDecision.BLOCKED_ADBLOCK ||
            decision == FilterDecision.BLOCKED_ANTIBYPASS
        ) {
            val nxPayload = DnsPacketCodec.buildNxDomainDnsPayload(parsed.dnsPayload)
            val responsePacket = DnsPacketCodec.buildIpv4UdpResponse(parsed, nxPayload)
            writePacketSafe(output, responsePacket, writeLock)

            val reason = when (decision) {
                FilterDecision.BLOCKED_DENYLIST -> "Denylist"
                FilterDecision.BLOCKED_ANTIBYPASS -> "Anti-Bypass"
                else -> "AdBlock"
            }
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
            runCatching { output.write(packet) }
        }
    }

    private fun startSpeedMonitor() {
        speedJob?.cancel()
        speedJob = serviceScope.launch {
            var prevRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
            var prevTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
            var tickCount = 0

            while (isActive && isRunning.get()) {
                delay(2_000L)
                if (isPaused.get()) continue
                val curRx = TrafficStats.getTotalRxBytes().coerceAtLeast(0L)
                val curTx = TrafficStats.getTotalTxBytes().coerceAtLeast(0L)
                val dlSpeed = ((curRx - prevRx).coerceAtLeast(0L)) / 2L
                val ulSpeed = ((curTx - prevTx).coerceAtLeast(0L)) / 2L
                prevRx = curRx
                prevTx = curTx

                VpnStateHolder.updateState {
                    it.copy(downloadBytesPerSec = dlSpeed, uploadBytesPerSec = ulSpeed)
                }

                // Refresh notification every 4 seconds to avoid notification spam
                tickCount++
                if (tickCount % 2 == 0) {
                    val st = VpnStateHolder.state.value
                    val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                    nm.notify(
                        NOTIFICATION_ID,
                        buildNotification(st.activeDnsLabel, st.blockedAppsCount, dlSpeed, ulSpeed, paused = false)
                    )
                }
            }
        }
    }

    private fun computeBlockedPackages(
        config: PxNetConfig,
        netType: ActiveNetworkType,
        screenOff: Boolean
    ): Set<String> {
        val blocked = HashSet<String>()
        if (config.lockdownMode) {
            val all = queryAllPackagesSafe()
            for (pkg in all) {
                if (pkg == packageName) continue
                val rule = config.appRules[pkg]
                if (rule == null || rule.isAnyBlocked) {
                    blocked.add(pkg)
                }
            }
            return blocked
        }

        config.appRules.forEach { (pkg, rule) ->
            if (pkg == packageName) return@forEach
            val blockedByNet = when (netType) {
                ActiveNetworkType.WIFI -> rule.blockWifi
                ActiveNetworkType.CELLULAR -> rule.blockCellular
                else -> rule.blockWifi && rule.blockCellular
            }
            val blockedByScreen = screenOff && rule.blockScreenOff
            if (blockedByNet || blockedByScreen) blocked.add(pkg)
        }
        return blocked
    }

    private fun registerScreenReceiver() {
        unregisterScreenReceiver()
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        if (isScreenOff.compareAndSet(false, true) && isRunning.get() && !isPaused.get()) {
                            serviceScope.launch { reloadAndRebuildTunnel() }
                        }
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        if (isScreenOff.compareAndSet(true, false) && isRunning.get() && !isPaused.get()) {
                            serviceScope.launch { reloadAndRebuildTunnel() }
                        }
                    }
                }
            }
        }
        screenReceiver = receiver
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(receiver, filter)
        }
    }

    private fun unregisterScreenReceiver() {
        val rec = screenReceiver ?: return
        runCatching { unregisterReceiver(rec) }
        screenReceiver = null
    }

    private fun isDeviceInteractive(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
        return pm?.isInteractive ?: true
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

    @Suppress("DEPRECATION")
    private fun detectWifiSsid(): String {
        return runCatching {
            val wm = applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager
            val raw = wm?.connectionInfo?.ssid ?: ""
            if (raw.isBlank() || raw == "<unknown ssid>") "" else raw.trim('"')
        }.getOrDefault("")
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
                val newSsid = if (newType == ActiveNetworkType.WIFI) detectWifiSsid() else ""
                val st = VpnStateHolder.state.value
                if ((newType != st.activeNetwork || newSsid != st.currentWifiSsid) && isRunning.get() && !isPaused.get()) {
                    serviceScope.launch { reloadAndRebuildTunnel() }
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

    private fun resolveDnsDisplayLabel(config: PxNetConfig, homeMatched: Boolean): String {
        if (homeMatched) {
            return "Home (${config.homeWifiDnsIp})"
        }
        if (config.dnsPresetId == "custom") {
            return when {
                config.useCustomDnsIp && config.customDnsIp.isNotBlank() -> "DNS ${config.customDnsIp}"
                config.dnsProtocol.equals("DOT", ignoreCase = true) && config.customDotHost.isNotBlank() -> "Custom DoT"
                config.customDohUrl.isNotBlank() -> "Custom DoH"
                else -> "Custom DNS"
            }
        }
        val proto = config.dnsProtocol.uppercase()
        return "${DnsPresets.findById(config.dnsPresetId).name} ($proto)"
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "PX-Net Protection",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Status aktif Firewall, DNS Filter & Speed Meter PX-Net"
                setShowBadge(false)
            }
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildNotification(
        dnsLabel: String,
        blockedApps: Int,
        dlSpeed: Long,
        ulSpeed: Long,
        paused: Boolean
    ): Notification {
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
        val resumeIntent = PendingIntent.getService(
            this,
            2,
            Intent(this, PxNetVpnService::class.java).apply { action = ACTION_RESUME },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val title = if (paused) "PX-Net Dijeda • $dnsLabel" else "PX-Net • $dnsLabel"
        val body = if (paused) {
            "Proteksi dijeda sementara. Ketuk Lanjutkan untuk mengaktifkan kembali."
        } else {
            "↓ ${VpnStateHolder.formatSpeed(dlSpeed)}  ↑ ${VpnStateHolder.formatSpeed(ulSpeed)} • $blockedApps app dibatasi"
        }

        builder
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setContentIntent(openIntent)
            .setOngoing(true)

        if (paused) {
            builder.addAction(
                Notification.Action.Builder(null as android.graphics.drawable.Icon?, "Lanjutkan", resumeIntent).build()
            )
        }
        builder.addAction(
            Notification.Action.Builder(null as android.graphics.drawable.Icon?, "Matikan", stopIntent).build()
        )
        return builder.build()
    }

    companion object {
        const val ACTION_START = "com.pratamax.pxnet.action.START"
        const val ACTION_STOP = "com.pratamax.pxnet.action.STOP"
        const val ACTION_RELOAD = "com.pratamax.pxnet.action.RELOAD"
        const val ACTION_PAUSE = "com.pratamax.pxnet.action.PAUSE"
        const val ACTION_RESUME = "com.pratamax.pxnet.action.RESUME"
        const val EXTRA_PAUSE_MINUTES = "extra_pause_minutes"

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

        fun pause(context: Context, minutes: Int) {
            val intent = Intent(context, PxNetVpnService::class.java).apply {
                action = ACTION_PAUSE
                putExtra(EXTRA_PAUSE_MINUTES, minutes)
            }
            context.startService(intent)
        }

        fun resume(context: Context) {
            val intent = Intent(context, PxNetVpnService::class.java).apply { action = ACTION_RESUME }
            context.startService(intent)
        }

        fun reload(context: Context) {
            if (!VpnStateHolder.state.value.isRunning) return
            val intent = Intent(context, PxNetVpnService::class.java).apply { action = ACTION_RELOAD }
            context.startService(intent)
        }
    }
}
