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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.core.storage.WolDevice
import com.pratamax.pxnet.core.tools.DnsLookupResult
import com.pratamax.pxnet.core.tools.LanDeviceItem
import com.pratamax.pxnet.core.tools.NetworkToolkit
import com.pratamax.pxnet.core.tools.PingResult
import com.pratamax.pxnet.core.tools.PortScanItem
import com.pratamax.pxnet.ui.components.PxCard
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr
import kotlinx.coroutines.launch

@Composable
fun ToolsScreen(
    config: PxNetConfig,
    onAddWolDevice: (WolDevice) -> Unit,
    onRemoveWolDevice: (String) -> Unit,
    onNotify: (String) -> Unit
) {
    val s = PxStr.current
    val scope = rememberCoroutineScope()
    var activeTool by remember { mutableStateOf("PING") }

    // Tool states
    var targetHost by remember { mutableStateOf("1.1.1.1") }
    var isBusy by remember { mutableStateOf(false) }

    var pingResult by remember { mutableStateOf<PingResult?>(null) }
    var dnsResult by remember { mutableStateOf<DnsLookupResult?>(null) }
    var portResults by remember { mutableStateOf<List<PortScanItem>>(emptyList()) }
    var lanDevices by remember { mutableStateOf<List<LanDeviceItem>>(emptyList()) }
    var lanProgress by remember { mutableFloatStateOf(0f) }

    // WoL inputs
    var wolName by remember { mutableStateOf("") }
    var wolMac by remember { mutableStateOf("") }
    var wolBroadcast by remember { mutableStateOf("255.255.255.255") }

    val localIp = remember { NetworkToolkit.getLocalIpv4Address() ?: "-" }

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
                "PING" to s.toolPing,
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
            "PING", "DNS", "PORT" -> {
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
                            Button(
                                enabled = !isBusy && targetHost.isNotBlank(),
                                onClick = {
                                    scope.launch {
                                        isBusy = true
                                        when (activeTool) {
                                            "PING" -> pingResult = NetworkToolkit.pingHost(targetHost)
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

                if (activeTool == "PING" && pingResult != null) {
                    val res = pingResult!!
                    item {
                        PxCard(borderColor = if (res.reachable) PxColors.RunningBorder else PxColors.Destructive) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "${res.host} (${res.resolvedIp.ifBlank { "-" }})",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PxColors.TextPrimary
                                )
                                if (res.reachable) {
                                    Text(
                                        text = "Min ${res.minMs}ms • Avg ${res.avgMs}ms • Max ${res.maxMs}ms",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PxColors.RunningGreen
                                    )
                                    Text(
                                        text = "Sampel: ${res.rttMsList.joinToString("ms, ")}ms",
                                        fontSize = 12.sp,
                                        color = PxColors.TextMuted
                                    )
                                } else {
                                    Text(
                                        text = res.error ?: "Unreachable",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = PxColors.Destructive
                                    )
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
                                text = "Subnet Wi-Fi Lokal (/24) • IP HP: $localIp",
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
                                Text(dev.ip, style = MaterialTheme.typography.titleMedium, color = PxColors.TextPrimary)
                                Text(dev.hostname, fontSize = 11.sp, color = PxColors.TextMuted)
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
