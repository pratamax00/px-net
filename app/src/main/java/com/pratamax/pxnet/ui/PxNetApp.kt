package com.pratamax.pxnet.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.storage.AppFirewallRule
import com.pratamax.pxnet.core.storage.DnsRewriteRule
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.core.storage.PxNetStore
import com.pratamax.pxnet.core.updater.GitHubUpdater
import com.pratamax.pxnet.core.updater.ReleaseInfo
import com.pratamax.pxnet.core.vpn.BlocklistSyncJobService
import com.pratamax.pxnet.core.vpn.DomainFilterEngine
import com.pratamax.pxnet.core.vpn.VpnStateHolder
import com.pratamax.pxnet.data.InstalledAppRepository
import com.pratamax.pxnet.ui.components.PxIcons
import com.pratamax.pxnet.ui.components.PxSplashScreen
import com.pratamax.pxnet.ui.screens.DashboardScreen
import com.pratamax.pxnet.ui.screens.DnsRulesScreen
import com.pratamax.pxnet.ui.screens.FirewallScreen
import com.pratamax.pxnet.ui.screens.FirewallToggleType
import com.pratamax.pxnet.ui.screens.LogsScreen
import com.pratamax.pxnet.ui.screens.SettingsScreen
import com.pratamax.pxnet.ui.screens.ToolsScreen
import com.pratamax.pxnet.ui.theme.ProvidePxStrings
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxNetTheme
import com.pratamax.pxnet.ui.theme.PxStr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun PxNetApp(
    store: PxNetStore,
    appRepository: InstalledAppRepository,
    updater: GitHubUpdater,
    onRequestStartVpn: () -> Unit,
    onRequestStopVpn: () -> Unit,
    onPauseVpn: (Int) -> Unit,
    onResumeVpn: () -> Unit,
    onReloadVpn: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var showSplash by remember { mutableStateOf(true) }
    var config by remember { mutableStateOf(store.load()) }
    var selectedTab by remember { mutableIntStateOf(0) }
    var showSettings by remember { mutableStateOf(false) }

    val vpnState by VpnStateHolder.state.collectAsState()
    val logs by VpnStateHolder.logs.collectAsState()

    var pendingUpdate by remember { mutableStateOf<ReleaseInfo?>(null) }
    var isCheckingUpdates by remember { mutableStateOf(false) }
    var isDownloadingUpdate by remember { mutableStateOf(false) }
    var downloadProgress by remember { mutableFloatStateOf(0f) }
    var isSyncingBlocklists by remember { mutableStateOf(false) }

    fun showToast(message: String) {
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(message)
        }
    }

    fun updateConfig(reloadVpn: Boolean = true, transform: (PxNetConfig) -> PxNetConfig) {
        val updated = transform(config)
        config = updated
        store.save(updated)
        if (reloadVpn) onReloadVpn()
    }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(store.exportJson(config).toByteArray(Charsets.UTF_8))
                }
            }.onSuccess {
                showToast("Cadangan .pxnet berhasil diekspor")
            }.onFailure {
                showToast("Gagal mengekspor cadangan")
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                val raw = context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                    it.readText()
                } ?: throw IllegalStateException("File kosong")
                store.importJson(raw).getOrThrow()
            }.onSuccess { restored ->
                config = restored
                BlocklistSyncJobService.scheduleOrCancel(context, restored.autoSyncBlocklist)
                onReloadVpn()
                showToast("Konfigurasi .pxnet berhasil dipulihkan")
            }.onFailure {
                showToast("Gagal memulihkan file .pxnet")
            }
        }
    }

    LaunchedEffect(Unit) {
        BlocklistSyncJobService.scheduleOrCancel(context, config.autoSyncBlocklist)
        delay(550)
        showSplash = false
        updater.checkLatestRelease().onSuccess { release ->
            if (release.isNewerThanCurrent) {
                pendingUpdate = release
            }
        }
    }

    PxNetTheme(themeMode = config.themeMode) {
        ProvidePxStrings(language = config.language) {
            val s = PxStr.current

            if (showSplash) {
                PxSplashScreen()
                return@ProvidePxStrings
            }

            if (showSettings) {
                Scaffold(
                    containerColor = PxColors.Background,
                    snackbarHost = { SnackbarHost(snackbarHostState) }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        SettingsScreen(
                            config = config,
                            isCheckingUpdates = isCheckingUpdates,
                            onBack = { showSettings = false },
                            onSelectTheme = { mode -> updateConfig(reloadVpn = false) { it.copy(themeMode = mode) } },
                            onSelectLanguage = { lang -> updateConfig(reloadVpn = false) { it.copy(language = lang) } },
                            onToggleAutoStart = { enabled ->
                                updateConfig(reloadVpn = false) { it.copy(autoStartOnBoot = enabled) }
                            },
                            onToggleAutoSync = { enabled ->
                                updateConfig(reloadVpn = false) { it.copy(autoSyncBlocklist = enabled) }
                                BlocklistSyncJobService.scheduleOrCancel(context, enabled)
                            },
                            onExportBackup = { exportLauncher.launch("px-net-backup.pxnet") },
                            onImportBackup = { importLauncher.launch(arrayOf("*/*")) },
                            onCheckUpdates = {
                                scope.launch {
                                    isCheckingUpdates = true
                                    updater.checkLatestRelease()
                                        .onSuccess { rel ->
                                            if (rel.isNewerThanCurrent) {
                                                pendingUpdate = rel
                                                showSettings = false
                                                showToast("Pembaruan ${rel.tagName} tersedia")
                                            } else {
                                                showToast(s.alreadyLatest)
                                            }
                                        }
                                        .onFailure { err ->
                                            showToast(err.message ?: "Gagal memeriksa pembaruan")
                                        }
                                    isCheckingUpdates = false
                                }
                            }
                        )
                    }
                }
                return@ProvidePxStrings
            }

            Scaffold(
                containerColor = PxColors.Background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    NavigationBar(
                        containerColor = PxColors.NavBarBg,
                        tonalElevation = 0.dp
                    ) {
                        val tabs = listOf(
                            Triple(0, s.navDashboard, PxIcons.Shield),
                            Triple(1, s.navFirewall, PxIcons.Firewall),
                            Triple(2, s.navDns, PxIcons.Dns),
                            Triple(3, s.navLogs, PxIcons.Logs),
                            Triple(4, s.navTools, PxIcons.Tools)
                        )
                        tabs.forEach { (idx, label, icon) ->
                            NavigationBarItem(
                                selected = selectedTab == idx,
                                onClick = { selectedTab = idx },
                                icon = {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                },
                                label = { Text(label, fontSize = 10.sp) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = PxColors.Primary,
                                    selectedTextColor = PxColors.Primary,
                                    unselectedIconColor = PxColors.TextMuted,
                                    unselectedTextColor = PxColors.TextMuted,
                                    indicatorColor = PxColors.SurfaceElevated
                                )
                            )
                        }
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PxColors.Background)
                        .padding(innerPadding)
                ) {
                    when (selectedTab) {
                        0 -> DashboardScreen(
                            config = config,
                            vpnState = vpnState,
                            pendingUpdate = pendingUpdate,
                            isDownloadingUpdate = isDownloadingUpdate,
                            downloadProgress = downloadProgress,
                            onToggleVpn = {
                                if (vpnState.isRunning) onRequestStopVpn() else onRequestStartVpn()
                            },
                            onPauseVpn = { mins ->
                                onPauseVpn(mins)
                                showToast("Proteksi dijeda selama ${mins} menit")
                            },
                            onResumeVpn = {
                                onResumeVpn()
                                showToast("Proteksi dilanjutkan")
                            },
                            onToggleAdblock = { enabled ->
                                updateConfig { it.copy(adblockEnabled = enabled) }
                            },
                            onToggleAntiBypass = { enabled ->
                                updateConfig { it.copy(antiBypassEnabled = enabled) }
                            },
                            onToggleLockdown = { enabled ->
                                updateConfig { it.copy(lockdownMode = enabled) }
                            },
                            onSelectDnsPreset = { presetId ->
                                updateConfig { it.copy(dnsPresetId = presetId) }
                                showToast("Profil DNS diubah")
                            },
                            onOpenSettings = { showSettings = true },
                            onStartUpdateDownload = {
                                val url = pendingUpdate?.apkDownloadUrl
                                if (url.isNullOrBlank()) {
                                    showToast("Tautan APK tidak ditemukan pada rilis ini")
                                } else {
                                    scope.launch {
                                        isDownloadingUpdate = true
                                        downloadProgress = 0f
                                        updater.downloadApk(url) { p -> downloadProgress = p }
                                            .onSuccess { file -> updater.launchApkInstaller(file) }
                                            .onFailure { showToast("Gagal mengunduh pembaruan") }
                                        isDownloadingUpdate = false
                                    }
                                }
                            },
                            onDismissUpdate = { pendingUpdate = null }
                        )

                        1 -> FirewallScreen(
                            config = config,
                            appRepository = appRepository,
                            onToggleAppRule = { pkg, toggleType ->
                                updateConfig { current ->
                                    val old = current.appRules[pkg] ?: AppFirewallRule()
                                    val next = when (toggleType) {
                                        FirewallToggleType.WIFI -> old.copy(blockWifi = !old.blockWifi)
                                        FirewallToggleType.CELLULAR -> old.copy(blockCellular = !old.blockCellular)
                                        FirewallToggleType.SCREEN_OFF -> old.copy(blockScreenOff = !old.blockScreenOff)
                                    }
                                    val mutable = current.appRules.toMutableMap()
                                    if (next.isAnyBlocked) mutable[pkg] = next else mutable.remove(pkg)
                                    current.copy(appRules = mutable)
                                }
                            },
                            onAllowAll = {
                                updateConfig { it.copy(appRules = emptyMap(), lockdownMode = false) }
                                showToast("Semua aplikasi diizinkan")
                            }
                        )

                        2 -> DnsRulesScreen(
                            config = config,
                            isSyncingBlocklists = isSyncingBlocklists,
                            onSelectDnsProtocol = { proto ->
                                updateConfig { it.copy(dnsProtocol = proto) }
                                showToast("Protokol DNS: $proto")
                            },
                            onSelectDnsPreset = { presetId ->
                                updateConfig { it.copy(dnsPresetId = presetId) }
                            },
                            onUpdateCustomDns = { doh, dot, ip, useIp ->
                                updateConfig {
                                    it.copy(
                                        dnsPresetId = "custom",
                                        customDohUrl = doh.trim(),
                                        customDotHost = dot.trim(),
                                        customDnsIp = ip.trim(),
                                        useCustomDnsIp = useIp
                                    )
                                }
                                showToast("DNS Kustom disimpan")
                            },
                            onUpdateHomeWifi = { enabled, ssid, ip ->
                                updateConfig {
                                    it.copy(
                                        homeWifiEnabled = enabled,
                                        homeWifiSsid = ssid.trim(),
                                        homeWifiDnsIp = ip.trim()
                                    )
                                }
                                showToast(if (enabled) "Profil Wi-Fi Rumah disimpan" else "Profil Wi-Fi Rumah dinonaktifkan")
                            },
                            onToggleBlocklist = { id, enabled ->
                                updateConfig(reloadVpn = false) { current ->
                                    current.copy(
                                        remoteBlocklists = current.remoteBlocklists.map {
                                            if (it.id == id) it.copy(enabled = enabled) else it
                                        }
                                    )
                                }
                            },
                            onSyncBlocklists = {
                                scope.launch {
                                    isSyncingBlocklists = true
                                    val engine = DomainFilterEngine()
                                    val merged = HashSet<String>()
                                    val updatedSources = config.remoteBlocklists.map { src ->
                                        if (!src.enabled) {
                                            src
                                        } else {
                                            val fetched = engine.fetchBlocklistFromUrl(src.url).getOrNull()
                                            if (fetched != null) {
                                                merged.addAll(fetched)
                                                src.copy(
                                                    domainCount = fetched.size,
                                                    lastUpdatedEpoch = System.currentTimeMillis()
                                                )
                                            } else {
                                                src
                                            }
                                        }
                                    }
                                    store.saveBlocklistDomains(merged)
                                    updateConfig { it.copy(remoteBlocklists = updatedSources) }
                                    isSyncingBlocklists = false
                                    showToast("Blocklist tersinkron (${merged.size} domain)")
                                }
                            },
                            onAddDomainRule = { rawDomain, isAllow ->
                                val clean = DomainFilterEngine.normalizeDomain(rawDomain)
                                if (clean == null) {
                                    showToast("Format domain tidak valid")
                                } else {
                                    updateConfig { current ->
                                        if (isAllow) {
                                            current.copy(
                                                allowlist = (current.allowlist + clean).distinct(),
                                                denylist = current.denylist - clean
                                            )
                                        } else {
                                            current.copy(
                                                denylist = (current.denylist + clean).distinct(),
                                                allowlist = current.allowlist - clean
                                            )
                                        }
                                    }
                                    showToast(if (isAllow) "Ditambahkan ke Allowlist: $clean" else "Ditambahkan ke Denylist: $clean")
                                }
                            },
                            onRemoveDomainRule = { domain, isAllow ->
                                updateConfig { current ->
                                    if (isAllow) {
                                        current.copy(allowlist = current.allowlist - domain)
                                    } else {
                                        current.copy(denylist = current.denylist - domain)
                                    }
                                }
                            },
                            onAddRewrite = { rawDomain, rawIp ->
                                val cleanDom = DomainFilterEngine.normalizeDomain(rawDomain)
                                val cleanIp = rawIp.trim()
                                if (cleanDom == null || cleanIp.isBlank()) {
                                    showToast("Domain atau IP target tidak valid")
                                } else {
                                    updateConfig { current ->
                                        val filtered = current.dnsRewrites.filterNot { it.domain == cleanDom }
                                        current.copy(dnsRewrites = filtered + DnsRewriteRule(cleanDom, cleanIp))
                                    }
                                    showToast("Rewrite: $cleanDom → $cleanIp")
                                }
                            },
                            onRemoveRewrite = { rw ->
                                updateConfig { current ->
                                    current.copy(dnsRewrites = current.dnsRewrites.filterNot { it.domain == rw.domain })
                                }
                            }
                        )

                        3 -> LogsScreen(
                            logs = logs,
                            onClearLogs = {
                                VpnStateHolder.clearLogs()
                                showToast("Log DNS dibersihkan")
                            },
                            onQuickRule = { domain, allow ->
                                updateConfig { current ->
                                    if (allow) {
                                        current.copy(
                                            allowlist = (current.allowlist + domain).distinct(),
                                            denylist = current.denylist - domain
                                        )
                                    } else {
                                        current.copy(
                                            denylist = (current.denylist + domain).distinct(),
                                            allowlist = current.allowlist - domain
                                        )
                                    }
                                }
                                showToast(if (allow) "Diizinkan: $domain" else "Diblokir: $domain")
                            }
                        )

                        4 -> ToolsScreen(
                            config = config,
                            onAddWolDevice = { dev ->
                                updateConfig(reloadVpn = false) { it.copy(wolDevices = it.wolDevices + dev) }
                                showToast("Perangkat WoL disimpan")
                            },
                            onRemoveWolDevice = { id ->
                                updateConfig(reloadVpn = false) {
                                    it.copy(wolDevices = it.wolDevices.filterNot { d -> d.id == id })
                                }
                            },
                            onSaveSpeedTest = { rec ->
                                updateConfig(reloadVpn = false) {
                                    it.copy(speedTestHistory = (listOf(rec) + it.speedTestHistory).take(15))
                                }
                            },
                            onClearSpeedHistory = {
                                updateConfig(reloadVpn = false) { it.copy(speedTestHistory = emptyList()) }
                                showToast("Riwayat Speed Test dibersihkan")
                            },
                            onSavePingLog = { rec ->
                                updateConfig(reloadVpn = false) {
                                    it.copy(pingHistory = (listOf(rec) + it.pingHistory).take(30))
                                }
                            },
                            onClearPingHistory = {
                                updateConfig(reloadVpn = false) { it.copy(pingHistory = emptyList()) }
                                showToast("Riwayat Log Ping dibersihkan")
                            },
                            onNotify = { showToast(it) }
                        )
                    }
                }
            }
        }
    }
}
