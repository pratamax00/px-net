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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.storage.DnsPresets
import com.pratamax.pxnet.core.storage.DnsRewriteRule
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.ui.components.PxCard
import com.pratamax.pxnet.ui.components.PxIcons
import com.pratamax.pxnet.ui.components.PxSectionTitle
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr

@Composable
fun DnsRulesScreen(
    config: PxNetConfig,
    isSyncingBlocklists: Boolean,
    onSelectDnsProtocol: (String) -> Unit,
    onSelectDnsPreset: (String) -> Unit,
    onUpdateCustomDns: (dohUrl: String, dotHost: String, dnsIp: String, useIp: Boolean) -> Unit,
    onUpdateHomeWifi: (enabled: Boolean, ssid: String, dnsIp: String) -> Unit,
    onToggleBlocklist: (id: String, enabled: Boolean) -> Unit,
    onSyncBlocklists: () -> Unit,
    onAddDomainRule: (domain: String, isAllowlist: Boolean) -> Unit,
    onRemoveDomainRule: (domain: String, isAllowlist: Boolean) -> Unit,
    onAddRewrite: (domain: String, targetIp: String) -> Unit,
    onRemoveRewrite: (DnsRewriteRule) -> Unit
) {
    val s = PxStr.current
    var customDoh by remember(config.customDohUrl) { mutableStateOf(config.customDohUrl) }
    var customDot by remember(config.customDotHost) { mutableStateOf(config.customDotHost) }
    var customIp by remember(config.customDnsIp) { mutableStateOf(config.customDnsIp) }
    var homeSsid by remember(config.homeWifiSsid) { mutableStateOf(config.homeWifiSsid) }
    var homeIp by remember(config.homeWifiDnsIp) { mutableStateOf(config.homeWifiDnsIp) }
    var ruleTabAllow by remember { mutableStateOf(false) }
    var domainInput by remember { mutableStateOf("") }
    var rewriteDomain by remember { mutableStateOf("") }
    var rewriteIp by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = s.navDns,
                style = MaterialTheme.typography.headlineSmall,
                color = PxColors.TextPrimary
            )
        }

        // DNS Protocol Selector (DoH / DoT 853 / UDP)
        item {
            PxSectionTitle("PROTOKOL DNS")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("DOH" to "DoH (HTTPS)", "DOT" to "DoT (853)", "UDP" to "UDP (53)").forEach { (proto, label) ->
                    FilterChip(
                        selected = config.dnsProtocol.equals(proto, ignoreCase = true),
                        onClick = { onSelectDnsProtocol(proto) },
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

        // Upstream DNS Presets
        item {
            PxSectionTitle(s.dnsUpstreamSection)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                DnsPresets.ALL.forEach { preset ->
                    val selected = config.dnsPresetId == preset.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = PxColors.Surface,
                        border = BorderStroke(
                            1.dp,
                            if (selected) PxColors.RunningGreen else PxColors.Border
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectDnsPreset(preset.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PxColors.TextPrimary
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = PxColors.TextMuted
                                )
                            }
                            if (selected) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = PxColors.RunningGreen.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "AKTIF",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PxColors.RunningGreen,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom / Homeserver DNS Inputs
        if (config.dnsPresetId == "custom") {
            item {
                PxCard {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = s.useLocalDnsIp,
                                style = MaterialTheme.typography.bodyMedium,
                                color = PxColors.TextPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            Switch(
                                checked = config.useCustomDnsIp,
                                onCheckedChange = { useIp ->
                                    onUpdateCustomDns(customDoh, customDot, customIp, useIp)
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PxColors.OnPrimary,
                                    checkedTrackColor = PxColors.RunningGreen
                                )
                            )
                        }

                        if (config.useCustomDnsIp || config.dnsProtocol.equals("UDP", ignoreCase = true)) {
                            OutlinedTextField(
                                value = customIp,
                                onValueChange = { customIp = it },
                                placeholder = { Text(s.customDnsIpHint, color = PxColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                        } else if (config.dnsProtocol.equals("DOT", ignoreCase = true)) {
                            OutlinedTextField(
                                value = customDot,
                                onValueChange = { customDot = it },
                                placeholder = { Text("Host DoT (mis. dns.adguard-dns.com)", color = PxColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                        } else {
                            OutlinedTextField(
                                value = customDoh,
                                onValueChange = { customDoh = it },
                                placeholder = { Text(s.customDohHint, color = PxColors.TextMuted) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = PxColors.Primary,
                                    unfocusedBorderColor = PxColors.Border,
                                    focusedTextColor = PxColors.TextPrimary,
                                    unfocusedTextColor = PxColors.TextPrimary
                                )
                            )
                        }

                        Button(
                            onClick = { onUpdateCustomDns(customDoh, customDot, customIp, config.useCustomDnsIp) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.Primary,
                                contentColor = PxColors.OnPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simpan DNS Kustom", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Smart Wi-Fi SSID Profile (Homeserver-Aware)
        item {
            PxSectionTitle("SMART HOME WI-FI (HOMESERVER)")
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Otomatis DNS Lokal di Wi-Fi Rumah",
                                style = MaterialTheme.typography.titleMedium,
                                color = PxColors.TextPrimary
                            )
                            Text(
                                text = "Pakai AdGuard Home/Pi-hole lokal saat di SSID rumah",
                                fontSize = 11.sp,
                                color = PxColors.TextMuted
                            )
                        }
                        Switch(
                            checked = config.homeWifiEnabled,
                            onCheckedChange = { enabled -> onUpdateHomeWifi(enabled, homeSsid, homeIp) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PxColors.OnPrimary,
                                checkedTrackColor = PxColors.RunningGreen
                            )
                        )
                    }

                    if (config.homeWifiEnabled) {
                        OutlinedTextField(
                            value = homeSsid,
                            onValueChange = { homeSsid = it },
                            placeholder = { Text("Nama SSID Wi-Fi Rumah", color = PxColors.TextMuted) },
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
                            value = homeIp,
                            onValueChange = { homeIp = it },
                            placeholder = { Text("IP DNS Homeserver (mis. 192.168.31.254)", color = PxColors.TextMuted) },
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
                            onClick = { onUpdateHomeWifi(true, homeSsid, homeIp) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = PxColors.Primary,
                                contentColor = PxColors.OnPrimary
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Simpan Profil Wi-Fi Rumah", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Local DNS Rewrites (Custom Hosts)
        item {
            PxSectionTitle("LOCAL DNS REWRITES (HOSTS LOKAL)")
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = rewriteDomain,
                            onValueChange = { rewriteDomain = it },
                            placeholder = { Text("jellyfin.home", color = PxColors.TextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PxColors.Primary,
                                unfocusedBorderColor = PxColors.Border,
                                focusedTextColor = PxColors.TextPrimary,
                                unfocusedTextColor = PxColors.TextPrimary
                            )
                        )
                        OutlinedTextField(
                            value = rewriteIp,
                            onValueChange = { rewriteIp = it },
                            placeholder = { Text("192.168.31.254", color = PxColors.TextMuted, fontSize = 12.sp) },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PxColors.Primary,
                                unfocusedBorderColor = PxColors.Border,
                                focusedTextColor = PxColors.TextPrimary,
                                unfocusedTextColor = PxColors.TextPrimary
                            )
                        )
                    }
                    Button(
                        onClick = {
                            if (rewriteDomain.isNotBlank() && rewriteIp.isNotBlank()) {
                                onAddRewrite(rewriteDomain, rewriteIp)
                                rewriteDomain = ""
                                rewriteIp = ""
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Tambah DNS Rewrite", fontWeight = FontWeight.SemiBold)
                    }

                    config.dnsRewrites.forEach { rw ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${rw.domain} → ${rw.targetIp}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = PxColors.RunningGreen,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { onRemoveRewrite(rw) },
                                modifier = Modifier.size(28.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Remove",
                                    tint = PxColors.TextMuted,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Remote Blocklists
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                PxSectionTitle(s.blocklistsSection, modifier = Modifier.padding(bottom = 0.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PxColors.Primary,
                    modifier = Modifier.clickable(enabled = !isSyncingBlocklists, onClick = onSyncBlocklists)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isSyncingBlocklists) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(14.dp),
                                strokeWidth = 2.dp,
                                color = PxColors.OnPrimary
                            )
                        } else {
                            Icon(
                                imageVector = PxIcons.Sync,
                                contentDescription = null,
                                tint = PxColors.OnPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSyncingBlocklists) s.syncing else s.syncBlocklists,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PxColors.OnPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    config.remoteBlocklists.forEach { src ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = src.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = PxColors.TextPrimary
                                )
                                Text(
                                    text = if (src.domainCount > 0) "${src.domainCount} domain tersimpan" else src.url,
                                    fontSize = 11.sp,
                                    color = PxColors.TextMuted,
                                    maxLines = 1
                                )
                            }
                            Switch(
                                checked = src.enabled,
                                onCheckedChange = { onToggleBlocklist(src.id, it) },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = PxColors.OnPrimary,
                                    checkedTrackColor = PxColors.RunningGreen
                                )
                            )
                        }
                    }
                }
            }
        }

        // Custom Allowlist / Denylist
        item {
            PxSectionTitle(s.customRulesSection)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !ruleTabAllow,
                    onClick = { ruleTabAllow = false },
                    label = { Text("${s.denylistTab} (${config.denylist.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PxColors.Destructive,
                        selectedLabelColor = PxColors.TextPrimary,
                        containerColor = PxColors.Surface,
                        labelColor = PxColors.TextSecondary
                    )
                )
                FilterChip(
                    selected = ruleTabAllow,
                    onClick = { ruleTabAllow = true },
                    label = { Text("${s.allowlistTab} (${config.allowlist.size})") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = PxColors.RunningGreen,
                        selectedLabelColor = PxColors.OnPrimary,
                        containerColor = PxColors.Surface,
                        labelColor = PxColors.TextSecondary
                    )
                )
            }
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = domainInput,
                    onValueChange = { domainInput = it },
                    placeholder = { Text(s.domainInputHint, color = PxColors.TextMuted) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = PxColors.Primary,
                        unfocusedBorderColor = PxColors.Border,
                        focusedContainerColor = PxColors.Surface,
                        unfocusedContainerColor = PxColors.Surface,
                        focusedTextColor = PxColors.TextPrimary,
                        unfocusedTextColor = PxColors.TextPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = PxColors.Primary,
                    modifier = Modifier
                        .size(52.dp)
                        .clickable {
                            if (domainInput.isNotBlank()) {
                                onAddDomainRule(domainInput, ruleTabAllow)
                                domainInput = ""
                            }
                        }
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = s.addAction,
                        tint = PxColors.OnPrimary,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            val activeList = if (ruleTabAllow) config.allowlist else config.denylist
            if (activeList.isNotEmpty()) {
                PxCard {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        activeList.forEach { domain ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = domain,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = PxColors.TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onRemoveDomainRule(domain, ruleTabAllow) },
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Remove",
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
}
