package com.pratamax.pxnet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.storage.DnsPresets
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.core.updater.ReleaseInfo
import com.pratamax.pxnet.core.vpn.ActiveNetworkType
import com.pratamax.pxnet.core.vpn.VpnRuntimeState
import com.pratamax.pxnet.core.vpn.VpnStateHolder
import com.pratamax.pxnet.ui.components.FloatingUpdateBanner
import com.pratamax.pxnet.ui.components.PxCard
import com.pratamax.pxnet.ui.components.PxCompactLogo
import com.pratamax.pxnet.ui.components.PxIcons
import com.pratamax.pxnet.ui.components.PxSectionTitle
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr

@Composable
fun DashboardScreen(
    config: PxNetConfig,
    vpnState: VpnRuntimeState,
    pendingUpdate: ReleaseInfo?,
    isDownloadingUpdate: Boolean,
    downloadProgress: Float,
    onToggleVpn: () -> Unit,
    onPauseVpn: (Int) -> Unit,
    onResumeVpn: () -> Unit,
    onToggleAdblock: (Boolean) -> Unit,
    onToggleAntiBypass: (Boolean) -> Unit,
    onToggleLockdown: (Boolean) -> Unit,
    onSelectDnsPreset: (String) -> Unit,
    onOpenSettings: () -> Unit,
    onStartUpdateDownload: () -> Unit,
    onDismissUpdate: () -> Unit
) {
    val s = PxStr.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    PxCompactLogo()
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "PX-Net",
                            style = MaterialTheme.typography.headlineSmall,
                            color = PxColors.TextPrimary
                        )
                        val netText = when (vpnState.activeNetwork) {
                            ActiveNetworkType.WIFI -> if (vpnState.homeProfileActive) "Wi-Fi Rumah" else "Wi-Fi"
                            ActiveNetworkType.CELLULAR -> "Cellular"
                            ActiveNetworkType.OTHER -> "Network"
                            ActiveNetworkType.OFFLINE -> "Offline"
                        }
                        Text(
                            text = "${s.networkLabel}: $netText • ${vpnState.activeDnsLabel}",
                            style = MaterialTheme.typography.labelMedium,
                            color = PxColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                IconButton(onClick = onOpenSettings) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = s.settingsTitle,
                        tint = PxColors.TextPrimary
                    )
                }
            }
        }

        // Anti-overlap Floating Update Banner inline below header
        if (pendingUpdate != null) {
            item {
                FloatingUpdateBanner(
                    release = pendingUpdate,
                    isDownloading = isDownloadingUpdate,
                    downloadProgress = downloadProgress,
                    onUpdateClick = onStartUpdateDownload,
                    onDismiss = onDismissUpdate
                )
            }
        }

        // Master Protection Card + Temporary Pause Bar
        item {
            val active = vpnState.isRunning && !vpnState.isPaused
            val paused = vpnState.isRunning && vpnState.isPaused
            val borderColor = when {
                paused -> PxColors.Warning
                active -> PxColors.RunningBorder
                else -> PxColors.Border
            }
            val dotColor = when {
                paused -> PxColors.Warning
                active -> PxColors.RunningGreen
                else -> PxColors.TextMuted
            }
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = { if (paused) onResumeVpn() else onToggleVpn() }),
                shape = RoundedCornerShape(18.dp),
                color = PxColors.Surface,
                border = BorderStroke(1.2.dp, borderColor)
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when {
                                        paused -> "Dijeda Sementara"
                                        active -> s.protectionActive
                                        else -> s.protectionInactive
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 17.sp,
                                    color = PxColors.TextPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = when {
                                    paused -> "Ketuk untuk langsung melanjutkan proteksi"
                                    active -> "↓ ${VpnStateHolder.formatSpeed(vpnState.downloadBytesPerSec)}  •  ↑ ${VpnStateHolder.formatSpeed(vpnState.uploadBytesPerSec)}"
                                    else -> s.tapToStart
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = if (active) PxColors.RunningGreen else PxColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        paused -> PxColors.Warning
                                        active -> PxColors.RunningGreen
                                        else -> PxColors.SurfaceElevated
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (active || paused) dotColor else PxColors.Border,
                                    CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = PxIcons.Power,
                                contentDescription = "Toggle",
                                tint = if (active || paused) PxColors.OnPrimary else PxColors.TextPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }

                    // Quick Temporary Pause Pills when active
                    if (active) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Jeda:",
                                fontSize = 11.sp,
                                color = PxColors.TextMuted
                            )
                            listOf(5 to "5m", 15 to "15m", 60 to "1j").forEach { (mins, lbl) ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PxColors.SurfaceElevated,
                                    border = BorderStroke(1.dp, PxColors.Border),
                                    modifier = Modifier.clickable { onPauseVpn(mins) }
                                ) {
                                    Text(
                                        text = lbl,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = PxColors.TextPrimary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2x2 Stats Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = s.statTotalQueries,
                        value = vpnState.totalQueries.toString(),
                        accent = PxColors.TextPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = s.statBlocked,
                        value = vpnState.blockedQueries.toString(),
                        accent = PxColors.Destructive,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    StatTile(
                        label = s.statBlockRate,
                        value = "${vpnState.blockRatePercent}%",
                        accent = PxColors.RunningGreen,
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = s.statAppsRestricted,
                        value = config.appRules.count { it.value.isAnyBlocked }.toString(),
                        accent = PxColors.Warning,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // Quick Controls (Adblock + Anti-Bypass + Lockdown)
        item {
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.adblockEnabledLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = PxColors.TextPrimary
                            )
                            Text(
                                text = "${vpnState.totalBlocklistDomains} domain filter aktif",
                                style = MaterialTheme.typography.labelMedium,
                                color = PxColors.TextMuted
                            )
                        }
                        Switch(
                            checked = config.adblockEnabled,
                            onCheckedChange = onToggleAdblock,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PxColors.OnPrimary,
                                checkedTrackColor = PxColors.RunningGreen
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Anti-Bypass DoH/Canary",
                                style = MaterialTheme.typography.titleMedium,
                                color = PxColors.TextPrimary
                            )
                            Text(
                                text = "Cegah browser/app melewati filter DNS PX-Net",
                                style = MaterialTheme.typography.labelMedium,
                                color = PxColors.TextMuted
                            )
                        }
                        Switch(
                            checked = config.antiBypassEnabled,
                            onCheckedChange = onToggleAntiBypass,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PxColors.OnPrimary,
                                checkedTrackColor = PxColors.RunningGreen
                            )
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = s.lockdownModeLabel,
                                style = MaterialTheme.typography.titleMedium,
                                color = PxColors.TextPrimary
                            )
                            Text(
                                text = if (config.lockdownMode) "Semua app dibatasi ketat" else "Gunakan aturan per-aplikasi",
                                style = MaterialTheme.typography.labelMedium,
                                color = PxColors.TextMuted
                            )
                        }
                        Switch(
                            checked = config.lockdownMode,
                            onCheckedChange = onToggleLockdown,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PxColors.OnPrimary,
                                checkedTrackColor = PxColors.Warning
                            )
                        )
                    }
                }
            }
        }

        // Top Blocked Trackers Analytics (when available)
        if (vpnState.topBlockedDomains.isNotEmpty()) {
            item {
                PxSectionTitle("TOP TRACKER DIBLOKIR")
                PxCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        vpnState.topBlockedDomains.take(5).forEach { top ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = top.domain,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${top.count}×",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PxColors.Destructive
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick DNS Switcher
        item {
            PxSectionTitle(s.quickDnsSwitch)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(DnsPresets.ALL, key = { it.id }) { preset ->
                    val selected = config.dnsPresetId == preset.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) PxColors.Primary else PxColors.Surface,
                        border = BorderStroke(1.dp, if (selected) PxColors.Primary else PxColors.Border),
                        modifier = Modifier.clickable { onSelectDnsPreset(preset.id) }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
                            Text(
                                text = preset.name,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) PxColors.OnPrimary else PxColors.TextPrimary
                            )
                            Text(
                                text = preset.fallbackIp,
                                fontSize = 11.sp,
                                color = if (selected) PxColors.OnPrimary.copy(alpha = 0.75f) else PxColors.TextMuted
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    PxCard(modifier = modifier, padding = 14.dp) {
        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = PxColors.TextMuted
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = accent
            )
        }
    }
}
