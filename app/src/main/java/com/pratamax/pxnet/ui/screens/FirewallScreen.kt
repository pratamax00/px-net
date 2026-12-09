package com.pratamax.pxnet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.storage.AppFirewallRule
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.data.InstalledAppItem
import com.pratamax.pxnet.data.InstalledAppRepository
import com.pratamax.pxnet.ui.components.PxIcons
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr

enum class FirewallToggleType {
    WIFI,
    CELLULAR,
    SCREEN_OFF
}

@Composable
fun FirewallScreen(
    config: PxNetConfig,
    appRepository: InstalledAppRepository,
    onToggleAppRule: (packageName: String, toggleType: FirewallToggleType) -> Unit,
    onAllowAll: () -> Unit
) {
    val s = PxStr.current
    var apps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }

    LaunchedEffect(Unit) {
        isLoading = true
        apps = appRepository.loadInstalledApps()
        isLoading = false
    }

    val filtered = remember(apps, query, filterMode, config.appRules) {
        apps.filter { app ->
            val rule = config.appRules[app.packageName]
            val matchesFilter = when (filterMode) {
                "BLOCKED" -> rule?.isAnyBlocked == true
                "SYSTEM" -> app.isSystemApp
                else -> !app.isSystemApp || rule?.isAnyBlocked == true
            }
            val matchesQuery = query.isBlank() ||
                app.label.contains(query, ignoreCase = true) ||
                app.packageName.contains(query, ignoreCase = true)
            matchesFilter && matchesQuery
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = s.navFirewall,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PxColors.TextPrimary
                )
                Text(
                    text = "Wi-Fi • Seluler • Layar Mati",
                    fontSize = 11.sp,
                    color = PxColors.TextMuted
                )
            }
            if (config.appRules.any { it.value.isAnyBlocked }) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PxColors.SurfaceElevated,
                    border = BorderStroke(1.dp, PxColors.Border),
                    modifier = Modifier.clickable(onClick = onAllowAll)
                ) {
                    Text(
                        text = s.allowAllApps,
                        style = MaterialTheme.typography.labelMedium,
                        color = PxColors.TextPrimary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text(s.firewallSearchHint, color = PxColors.TextMuted) },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = PxColors.TextMuted) },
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
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(
                "ALL" to s.filterAll,
                "BLOCKED" to s.filterBlocked,
                "SYSTEM" to s.filterSystem
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filterMode == key,
                    onClick = { filterMode = key },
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

        Spacer(modifier = Modifier.height(8.dp))

        if (isLoading) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = PxColors.Primary, strokeWidth = 2.5.dp)
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(s.loadingApps, color = PxColors.TextMuted, style = MaterialTheme.typography.bodyMedium)
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.packageName }) { app ->
                    val rule = config.appRules[app.packageName] ?: AppFirewallRule()
                    FirewallAppRow(
                        app = app,
                        rule = rule,
                        appRepository = appRepository,
                        onToggleWifi = { onToggleAppRule(app.packageName, FirewallToggleType.WIFI) },
                        onToggleCellular = { onToggleAppRule(app.packageName, FirewallToggleType.CELLULAR) },
                        onToggleScreenOff = { onToggleAppRule(app.packageName, FirewallToggleType.SCREEN_OFF) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FirewallAppRow(
    app: InstalledAppItem,
    rule: AppFirewallRule,
    appRepository: InstalledAppRepository,
    onToggleWifi: () -> Unit,
    onToggleCellular: () -> Unit,
    onToggleScreenOff: () -> Unit
) {
    val iconBitmap = remember(app.packageName) { appRepository.getAppIcon(app.packageName) }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = PxColors.Surface,
        border = BorderStroke(
            1.dp,
            if (rule.isAnyBlocked) PxColors.Destructive.copy(alpha = 0.5f) else PxColors.Border
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (iconBitmap != null) {
                Image(
                    bitmap = iconBitmap.asImageBitmap(),
                    contentDescription = app.label,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(PxColors.SurfaceElevated),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = app.label.take(1).uppercase(),
                        fontWeight = FontWeight.Bold,
                        color = PxColors.TextPrimary
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.label,
                    style = MaterialTheme.typography.titleMedium,
                    fontSize = 14.sp,
                    color = PxColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = app.packageName,
                    fontSize = 10.sp,
                    color = PxColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Wi-Fi toggle
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (rule.blockWifi) PxColors.Destructive.copy(alpha = 0.16f) else PxColors.SurfaceElevated,
                border = BorderStroke(1.dp, if (rule.blockWifi) PxColors.Destructive else PxColors.Border),
                modifier = Modifier.clickable(onClick = onToggleWifi)
            ) {
                Icon(
                    imageVector = PxIcons.Wifi,
                    contentDescription = "Wi-Fi",
                    tint = if (rule.blockWifi) PxColors.Destructive else PxColors.RunningGreen,
                    modifier = Modifier.padding(7.dp).size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(5.dp))

            // Cellular toggle
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (rule.blockCellular) PxColors.Destructive.copy(alpha = 0.16f) else PxColors.SurfaceElevated,
                border = BorderStroke(1.dp, if (rule.blockCellular) PxColors.Destructive else PxColors.Border),
                modifier = Modifier.clickable(onClick = onToggleCellular)
            ) {
                Icon(
                    imageVector = PxIcons.Cellular,
                    contentDescription = "Cellular",
                    tint = if (rule.blockCellular) PxColors.Destructive else PxColors.RunningGreen,
                    modifier = Modifier.padding(7.dp).size(16.dp)
                )
            }

            Spacer(modifier = Modifier.width(5.dp))

            // Screen-Off toggle
            Surface(
                shape = RoundedCornerShape(9.dp),
                color = if (rule.blockScreenOff) PxColors.Warning.copy(alpha = 0.16f) else PxColors.SurfaceElevated,
                border = BorderStroke(1.dp, if (rule.blockScreenOff) PxColors.Warning else PxColors.Border),
                modifier = Modifier.clickable(onClick = onToggleScreenOff)
            ) {
                Icon(
                    imageVector = PxIcons.ScreenOff,
                    contentDescription = "Screen Off",
                    tint = if (rule.blockScreenOff) PxColors.Warning else PxColors.TextMuted,
                    modifier = Modifier.padding(7.dp).size(16.dp)
                )
            }
        }
    }
}
