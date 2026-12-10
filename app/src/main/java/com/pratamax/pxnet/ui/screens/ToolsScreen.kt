package com.pratamax.pxnet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.storage.PingLogRecord
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.core.storage.SpeedTestRecord
import com.pratamax.pxnet.core.storage.WolDevice
import com.pratamax.pxnet.core.tools.DnsLookupResult
import com.pratamax.pxnet.core.tools.HttpSslResult
import com.pratamax.pxnet.core.tools.LanDeviceItem
import com.pratamax.pxnet.core.tools.NetworkToolkit
import com.pratamax.pxnet.core.tools.PingPacketEvent
import com.pratamax.pxnet.core.tools.PingResult
import com.pratamax.pxnet.core.tools.PortScanItem
import com.pratamax.pxnet.core.tools.SpeedTestPhase
import com.pratamax.pxnet.core.tools.SpeedTestProgress
import com.pratamax.pxnet.core.tools.WifiAnalyzerInfo
import com.pratamax.pxnet.core.vpn.ActiveNetworkType
import com.pratamax.pxnet.core.vpn.VpnStateHolder
import com.pratamax.pxnet.ui.components.PxCard
import com.pratamax.pxnet.ui.components.PxSectionTitle
import com.pratamax.pxnet.ui.components.SpeedometerGauge
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ToolsScreen(
    config: PxNetConfig,
    onAddWolDevice: (WolDevice) -> Unit,
    onRemoveWolDevice: (String) -> Unit,
    onSaveSpeedTest: (SpeedTestRecord) -> Unit,
    onClearSpeedHistory: () -> Unit,
    onSavePingLog: (PingLogRecord) -> Unit,
    onClearPingHistory: () -> Unit,
    onNotify: (String) -> Unit
) {
    val s = PxStr.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dateFmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.getDefault()) }
    val timeFmt = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    var activeTool by remember { mutableStateOf("SPEED") }
    var targetHost by remember { mutableStateOf("1.1.1.1") }
    var isBusy by remember { mutableStateOf(false) }

    // Speed Test state
    var speedProgress by remember { mutableStateOf(SpeedTestProgress()) }
    var speedJob by remember { mutableStateOf<Job?>(null) }

    // Live Ping state
    var pingCount by remember { mutableIntStateOf(6) }
    var pingEvents by remember { mutableStateOf<List<PingPacketEvent>>(emptyList()) }
    var pingResult by remember { mutableStateOf<PingResult?>(null) }
    var pingJob by remember { mutableStateOf<Job?>(null) }

    var wifiInfo by remember { mutableStateOf<WifiAnalyzerInfo?>(null) }
    var httpSslResult by remember { mutableStateOf<HttpSslResult?>(null) }
    var dnsResult by remember { mutableStateOf<DnsLookupResult?>(null) }
    var portResults by remember { mutableStateOf<List<PortScanItem>>(emptyList()) }
    var lanDevices by remember { mutableStateOf<List<LanDeviceItem>>(emptyList()) }
    var lanProgress by remember { mutableFloatStateOf(0f) }

    var wolName by remember { mutableStateOf("") }
    var wolMac by remember { mutableStateOf("") }
    var wolBroadcast by remember { mutableStateOf("255.255.255.255") }

    val localIp = remember { NetworkToolkit.getLocalIpv4Address() ?: "-" }

    fun startLivePing(hostToPing: String) {
        pingJob?.cancel()
        pingEvents = emptyList()
        pingResult = null
        isBusy = true
        pingJob = scope.launch {
            val res = NetworkToolkit.pingHostLive(
                host = hostToPing,
                count = pingCount,
                onPacket = { ev -> pingEvents = pingEvents + ev }
            )
            pingResult = res
            isBusy = false
            val sent = pingEvents.size.coerceAtLeast(1)
            val recv = res.rttMsList.size
            val jitter = NetworkToolkit.computeJitterMs(res.rttMsList)
            onSavePingLog(
                PingLogRecord(
                    id = "ping_${System.currentTimeMillis()}",
                    timestampMs = System.currentTimeMillis(),
                    host = res.host.ifBlank { hostToPing },
                    resolvedIp = res.resolvedIp,
                    sentCount = sent,
                    receivedCount = recv,
                    minMs = res.minMs,
                    avgMs = res.avgMs,
                    maxMs = res.maxMs,
                    jitterMs = jitter
                )
            )
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column {
                Text(
                    text = s.toolsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PxColors.TextPrimary
                )
                Text(
                    text = "IP Lokal: $localIp",
                    style = MaterialTheme.typography.labelMedium,
                    color = PxColors.TextMuted
                )
            }
        }

        item {
            val tools = listOf(
                "SPEED" to "Speed Test",
                "PING" to s.toolPing,
                "WIFI" to "Wi-Fi",
                "SSL" to "HTTP/SSL",
                "DNS" to s.toolDnsLookup,
                "PORT" to s.toolPortScan,
                "LAN" to s.toolLanScan,
                "WOL" to s.toolWol
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tools, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = activeTool == key,
                        onClick = { activeTool = key },
                        label = { Text(label, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = PxColors.Primary,
                            selectedLabelColor = PxColors.OnPrimary,
                            containerColor = PxColors.Surface,
                            labelColor = PxColors.TextSecondary
                        )
                    )
                }
            }
        }

        when (activeTool) {
            "SPEED" -> {
                item {
                    val running = speedProgress.phase == SpeedTestPhase.PING ||
                        speedProgress.phase == SpeedTestPhase.DOWNLOAD ||
                        speedProgress.phase == SpeedTestPhase.UPLOAD
                    PxCard {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            SpeedometerGauge(
                                mbps = speedProgress.currentMbps,
                                phase = speedProgress.phase
                            )

                            if (running) {
                                LinearProgressIndicator(
                                    progress = { speedProgress.progressFraction },
                                    color = if (speedProgress.phase == SpeedTestPhase.UPLOAD) PxColors.Warning else PxColors.RunningGreen,
                                    trackColor = PxColors.SurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }

                            // 4 compact metric pills: Download, Upload, Ping, Jitter
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SpeedMetricBox(
                                    label = "Unduh",
                                    value = String.format("%.1f", speedProgress.downloadMbps),
                                    unit = "Mbps",
                                    color = PxColors.RunningGreen,
                                    modifier = Modifier.weight(1f)
                                )
                                SpeedMetricBox(
                                    label = "Unggah",
                                    value = String.format("%.1f", speedProgress.uploadMbps),
                                    unit = "Mbps",
                                    color = PxColors.Warning,
                                    modifier = Modifier.weight(1f)
                                )
                                SpeedMetricBox(
                                    label = "Ping",
                                    value = "${speedProgress.pingMs}",
                                    unit = "ms",
                                    color = PxColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                SpeedMetricBox(
                                    label = "Jitter",
                                    value = "${speedProgress.jitterMs}",
                                    unit = "ms",
                                    color = PxColors.TextSecondary,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            if (speedProgress.error != null) {
                                Text(
                                    text = speedProgress.error!!,
                                    color = PxColors.Destructive,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                            }

                            Button(
                                onClick = {
                                    if (running) {
                                        speedJob?.cancel()
                                        speedProgress = SpeedTestProgress(phase = SpeedTestPhase.IDLE)
                                    } else {
                                        speedJob = scope.launch {
                                            val result = NetworkToolkit.runSpeedTest { prog ->
                                                speedProgress = prog
                                            }
                                            if (result.phase == SpeedTestPhase.DONE) {
                                                val netLbl = when (VpnStateHolder.state.value.activeNetwork) {
                                                    ActiveNetworkType.WIFI -> "Wi-Fi"
                                                    ActiveNetworkType.CELLULAR -> "Cellular"
                                                    else -> "Network"
                                                }
                                                onSaveSpeedTest(
                                                    SpeedTestRecord(
                                                        id = "st_${System.currentTimeMillis()}",
                                                        timestampMs = System.currentTimeMillis(),
                                                        downloadMbps = result.downloadMbps,
                                                        uploadMbps = result.uploadMbps,
                                                        pingMs = result.pingMs,
                                                        jitterMs = result.jitterMs,
                                                        networkLabel = netLbl
                                                    )
                                                )
                                            }
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (running) PxColors.Destructive else PxColors.Primary,
                                    contentColor = if (running) PxColors.TextPrimary else PxColors.OnPrimary
                                ),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (running) "Hentikan Uji" else "Mulai Speed Test",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                if (config.speedTestHistory.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PxSectionTitle("RIWAYAT SPEED TEST", modifier = Modifier.padding(bottom = 0.dp))
                            Text(
                                text = "Hapus",
                                fontSize = 11.sp,
                                color = PxColors.Destructive,
                                modifier = Modifier.clickable(onClick = onClearSpeedHistory)
                            )
                        }
                    }
                    items(config.speedTestHistory, key = { it.id }) { rec ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = PxColors.Surface,
                            border = BorderStroke(1.dp, PxColors.Border)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "↓ ${String.format("%.1f", rec.downloadMbps)} Mbps  •  ↑ ${String.format("%.1f", rec.uploadMbps)} Mbps",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 13.sp,
                                        color = PxColors.TextPrimary
                                    )
                                    Text(
                                        text = "Ping ${rec.pingMs}ms • Jitter ${rec.jitterMs}ms • ${rec.networkLabel}",
                                        fontSize = 11.sp,
                                        color = PxColors.TextMuted
                                    )
                                }
                                Text(
                                    text = dateFmt.format(Date(rec.timestampMs)),
                                    fontSize = 11.sp,
                                    color = PxColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            "PING" -> {
                item {
                    PxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = targetHost,
                                onValueChange = { targetHost = it },
                                placeholder = { Text(s.hostHint, color = PxColors.TextMuted) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text("Paket:", fontSize = 12.sp, color = PxColors.TextMuted)
                                listOf(4, 6, 10, 20).forEach { cnt ->
                                    FilterChip(
                                        selected = pingCount == cnt,
                                        onClick = { pingCount = cnt },
                                        label = { Text("${cnt}×", fontSize = 11.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PxColors.Primary,
                                            selectedLabelColor = PxColors.OnPrimary,
                                            containerColor = PxColors.SurfaceElevated,
                                            labelColor = PxColors.TextSecondary
                                        )
                                    )
                                }
                            }
                            Button(
                                onClick = {
                                    if (isBusy) {
                                        pingJob?.cancel()
                                        isBusy = false
                                    } else if (targetHost.isNotBlank()) {
                                        startLivePing(targetHost)
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isBusy) PxColors.Destructive else PxColors.Primary,
                                    contentColor = if (isBusy) PxColors.TextPrimary else PxColors.OnPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isBusy) "Hentikan Ping" else "Mulai Ping Live", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                // Live Packet Stream Log
                if (pingEvents.isNotEmpty()) {
                    item {
                        val rtts = pingEvents.filter { it.reachable }.map { it.rttMs }
                        val lossPct = (((pingEvents.size - rtts.size) * 100) / pingEvents.size).coerceIn(0, 100)
                        val jitter = NetworkToolkit.computeJitterMs(rtts)
                        PxCard(borderColor = if (lossPct == 0) PxColors.RunningBorder else PxColors.Warning) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Live Ping: ${pingEvents.first().host} (${pingEvents.first().resolvedIp})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PxColors.TextPrimary
                                )
                                Text(
                                    text = "Terkirim ${pingEvents.size} • Diterima ${rtts.size} • Loss ${lossPct}% • Jitter ${jitter}ms",
                                    fontSize = 11.sp,
                                    color = if (lossPct == 0) PxColors.RunningGreen else PxColors.Warning
                                )
                                if (rtts.isNotEmpty()) {
                                    Text(
                                        text = "Min ${rtts.min()}ms • Avg ${rtts.average().toLong()}ms • Max ${rtts.max()}ms",
                                        fontSize = 11.sp,
                                        color = PxColors.TextSecondary
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                pingEvents.asReversed().forEach { ev ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "#${ev.seq}  ${ev.resolvedIp}",
                                            fontSize = 11.sp,
                                            color = PxColors.TextSecondary
                                        )
                                        Text(
                                            text = if (ev.reachable) "${ev.rttMs} ms • ${timeFmt.format(Date(ev.timestampMs))}" else "TIMEOUT",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = if (ev.reachable) PxColors.RunningGreen else PxColors.Destructive
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Saved Ping History Log
                if (config.pingHistory.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            PxSectionTitle("RIWAYAT LOG PING (${config.pingHistory.size})", modifier = Modifier.padding(bottom = 0.dp))
                            Text(
                                text = "Hapus Log",
                                fontSize = 11.sp,
                                color = PxColors.Destructive,
                                modifier = Modifier.clickable(onClick = onClearPingHistory)
                            )
                        }
                    }
                    items(config.pingHistory, key = { it.id }) { rec ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    targetHost = rec.host
                                    startLivePing(rec.host)
                                },
                            shape = RoundedCornerShape(12.dp),
                            color = PxColors.Surface,
                            border = BorderStroke(
                                1.dp,
                                if (rec.lossPercent == 0) PxColors.Border else PxColors.Warning.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${rec.host} (${rec.resolvedIp.ifBlank { "-" }})",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontSize = 13.sp,
                                        color = PxColors.TextPrimary
                                    )
                                    Text(
                                        text = "Avg ${rec.avgMs}ms (Min ${rec.minMs} / Max ${rec.maxMs}) • Loss ${rec.lossPercent}% • Jitter ${rec.jitterMs}ms",
                                        fontSize = 11.sp,
                                        color = if (rec.lossPercent == 0) PxColors.RunningGreen else PxColors.Warning
                                    )
                                }
                                Text(
                                    text = dateFmt.format(Date(rec.timestampMs)),
                                    fontSize = 10.sp,
                                    color = PxColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            "WIFI" -> {
                item {
                    PxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Analisis Sinyal Wi-Fi, Gateway & IP Publik",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PxColors.TextSecondary
                            )
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        wifiInfo = NetworkToolkit.inspectWifiNetwork(context)
                                        isBusy = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PxColors.Primary,
                                    contentColor = PxColors.OnPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = PxColors.OnPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text("Analisis Jaringan Sekarang", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                if (wifiInfo != null) {
                    val info = wifiInfo!!
                    item {
                        PxCard(borderColor = PxColors.RunningBorder) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(info.ssid, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                                Text("IP Lokal: ${info.localIp}  •  Gateway: ${info.gatewayIp}", style = MaterialTheme.typography.bodyMedium, color = PxColors.TextSecondary)
                                Text("IP Publik: ${info.publicIp}", style = MaterialTheme.typography.bodyMedium, color = PxColors.RunningGreen)
                                Text(
                                    text = "Sinyal: ${info.rssiDbm} dBm  •  Link: ${info.linkSpeedMbps} Mbps  •  ${info.bandLabel} (${info.frequencyMhz} MHz)",
                                    fontSize = 12.sp,
                                    color = PxColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            "SSL", "DNS", "PORT" -> {
                item {
                    PxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = targetHost,
                                onValueChange = { targetHost = it },
                                placeholder = {
                                    Text(
                                        if (activeTool == "SSL") "https://github.com atau IP:Port" else s.hostHint,
                                        color = PxColors.TextMuted
                                    )
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                ),
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                enabled = !isBusy && targetHost.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        when (activeTool) {
                                            "SSL" -> httpSslResult = NetworkToolkit.inspectHttpSsl(targetHost)
                                            "DNS" -> dnsResult = NetworkToolkit.dnsLookup(targetHost)
                                            "PORT" -> portResults = NetworkToolkit.scanCommonPorts(targetHost)
                                        }
                                        isBusy = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PxColors.Primary,
                                    contentColor = PxColors.OnPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (isBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = PxColors.OnPrimary
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                }
                                Text(
                                    text = if (activeTool == "PORT") s.scanAction else s.runAction,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                if (activeTool == "SSL" && httpSslResult != null) {
                    val res = httpSslResult!!
                    item {
                        PxCard(borderColor = if (res.error == null && res.statusCode in 200..399) PxColors.RunningBorder else PxColors.Destructive) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(res.url, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                                if (res.error != null) {
                                    Text(res.error, color = PxColors.Destructive, style = MaterialTheme.typography.bodyMedium)
                                } else {
                                    Text(
                                        text = "HTTP ${res.statusCode}  •  ${res.latencyMs}ms  •  Server: ${res.serverHeader}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PxColors.RunningGreen
                                    )
                                    Text("SSL Issuer: ${res.sslIssuer}", fontSize = 12.sp, color = PxColors.TextSecondary)
                                    if (res.sslDaysRemaining != null) {
                                        Text(
                                            text = "Masa Berlaku SSL: ${res.sslDaysRemaining} hari lagi",
                                            fontSize = 12.sp,
                                            color = if (res.sslDaysRemaining < 14) PxColors.Warning else PxColors.RunningGreen
                                        )
                                    }
                                    Text("Cipher: ${res.tlsProtocol}", fontSize = 11.sp, color = PxColors.TextMuted)
                                }
                            }
                        }
                    }
                }

                if (activeTool == "DNS" && dnsResult != null) {
                    val res = dnsResult!!
                    item {
                        PxCard {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${res.host} (${res.latencyMs}ms)",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PxColors.TextPrimary
                                )
                                if (res.error != null) {
                                    Text(res.error, color = PxColors.Destructive, style = MaterialTheme.typography.bodyMedium)
                                } else {
                                    res.addresses.forEach { ip ->
                                        Text(ip, color = PxColors.RunningGreen, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                            }
                        }
                    }
                }

                if (activeTool == "PORT" && portResults.isNotEmpty()) {
                    items(portResults, key = { it.port }) { item ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = PxColors.Surface,
                            border = BorderStroke(
                                1.dp,
                                if (item.isOpen) PxColors.RunningBorder else PxColors.Border
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Port ${item.port} (${item.serviceName})",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PxColors.TextPrimary
                                )
                                Text(
                                    text = if (item.isOpen) "OPEN • ${item.latencyMs}ms" else "CLOSED",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.isOpen) PxColors.RunningGreen else PxColors.TextMuted
                                )
                            }
                        }
                    }
                }
            }

            "LAN" -> {
                item {
                    PxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text(
                                text = "Subnet Wi-Fi Lokal (/24) • Ketuk perangkat untuk Port Scan",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PxColors.TextSecondary
                            )
                            if (isBusy) {
                                LinearProgressIndicator(
                                    progress = { lanProgress },
                                    color = PxColors.RunningGreen,
                                    trackColor = PxColors.SurfaceElevated,
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                            Button(
                                enabled = !isBusy,
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        lanProgress = 0f
                                        lanDevices = NetworkToolkit.scanLocalSubnet { p -> lanProgress = p }
                                        isBusy = false
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PxColors.Primary,
                                    contentColor = PxColors.OnPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.scanAction, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
                items(lanDevices, key = { it.ip }) { dev ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                targetHost = dev.ip
                                activeTool = "PORT"
                                scope.launch {
                                    isBusy = true
                                    portResults = NetworkToolkit.scanCommonPorts(dev.ip)
                                    isBusy = false
                                }
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = PxColors.Surface,
                        border = BorderStroke(1.dp, PxColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column {
                                Text(dev.ip, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                                Text("${dev.hostname} • Ketuk untuk Scan Port", fontSize = 11.sp, color = PxColors.TextMuted)
                            }
                            Text(
                                text = "${dev.rttMs}ms",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = PxColors.RunningGreen
                            )
                        }
                    }
                }
            }

            "WOL" -> {
                item {
                    PxCard {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(
                                value = wolName,
                                onValueChange = { wolName = it },
                                placeholder = { Text("Nama Server (mis. Homeserver Vio)", color = PxColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = wolMac,
                                onValueChange = { wolMac = it },
                                placeholder = { Text("MAC (AA:BB:CC:DD:EE:FF)", color = PxColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                            OutlinedTextField(
                                value = wolBroadcast,
                                onValueChange = { wolBroadcast = it },
                                placeholder = { Text("Broadcast IP (255.255.255.255)", color = PxColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                            Button(
                                onClick = {
                                    if (wolMac.isBlank()) {
                                        onNotify("Masukkan MAC address terlebih dahulu")
                                        return@Button
                                    }
                                    onAddWolDevice(
                                        WolDevice(
                                            id = "wol_${System.currentTimeMillis()}",
                                            name = wolName.ifBlank { "Homeserver" },
                                            macAddress = wolMac.trim().uppercase(),
                                            broadcastIp = wolBroadcast.trim().ifBlank { "255.255.255.255" }
                                        )
                                    )
                                    wolName = ""
                                    wolMac = ""
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = PxColors.Primary,
                                    contentColor = PxColors.OnPrimary
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(s.addWolDevice, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }

                items(config.wolDevices, key = { it.id }) { dev ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = PxColors.Surface,
                        border = BorderStroke(1.dp, PxColors.Border)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(dev.name, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                                Text("${dev.macAddress} • ${dev.broadcastIp}", fontSize = 11.sp, color = PxColors.TextMuted)
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = PxColors.RunningGreen.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, PxColors.RunningBorder),
                                modifier = Modifier.clickable {
                                    scope.launch {
                                        val res = NetworkToolkit.sendWakeOnLan(dev.macAddress, dev.broadcastIp, dev.port)
                                        onNotify(
                                            if (res.isSuccess) "Magic Packet dikirim ke ${dev.name}"
                                            else "Gagal WoL: ${res.exceptionOrNull()?.message}"
                                        )
                                    }
                                }
                            ) {
                                Text(
                                    text = s.sendWolAction,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = PxColors.RunningGreen,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                            IconButton(
                                onClick = { onRemoveWolDevice(dev.id) },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Delete",
                                    tint = PxColors.TextMuted,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SpeedMetricBox(
    label: String,
    value: String,
    unit: String,
    color: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = PxColors.SurfaceElevated,
        border = BorderStroke(1.dp, PxColors.Border)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
        ) {
            Text(label, fontSize = 10.sp, color = PxColors.TextMuted)
            Text(value, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = color)
            Text(unit, fontSize = 9.sp, color = PxColors.TextMuted)
        }
    }
}
