package com.pratamax.pxnet.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.core.vpn.DnsLogEntry
import com.pratamax.pxnet.core.vpn.DnsQueryStatus
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun LogsScreen(
    logs: List<DnsLogEntry>,
    onClearLogs: () -> Unit,
    onQuickRule: (domain: String, allow: Boolean) -> Unit
) {
    val s = PxStr.current
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("ALL") } // ALL, BLOCKED, ALLOWED
    val timeFormatter = remember { SimpleDateFormat("HH:mm:ss", Locale.getDefault()) }

    val filtered = remember(logs, query, filter) {
        logs.filter { entry ->
            val matchStatus = when (filter) {
                "BLOCKED" -> entry.status == DnsQueryStatus.BLOCKED
                "ALLOWED" -> entry.status == DnsQueryStatus.ALLOWED || entry.status == DnsQueryStatus.CACHED
                else -> true
            }
            val matchQuery = query.isBlank() || entry.domain.contains(query, ignoreCase = true)
            matchStatus && matchQuery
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
            Text(
                text = s.navLogs,
                style = MaterialTheme.typography.headlineSmall,
                color = PxColors.TextPrimary
            )
            if (logs.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = PxColors.SurfaceElevated,
                    border = BorderStroke(1.dp, PxColors.Border),
                    modifier = Modifier.clickable(onClick = onClearLogs)
                ) {
                    Text(
                        text = s.clearLogs,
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
            placeholder = { Text(s.logsSearchHint, color = PxColors.TextMuted) },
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
                "ALLOWED" to s.filterAllowed
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filter == key,
                    onClick = { filter = key },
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

        if (filtered.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = s.emptyLogs,
                    style = MaterialTheme.typography.bodyMedium,
                    color = PxColors.TextMuted
                )
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(bottom = 16.dp)
            ) {
                items(filtered, key = { it.id }) { entry ->
                    val statusColor = when (entry.status) {
                        DnsQueryStatus.BLOCKED -> PxColors.Destructive
                        DnsQueryStatus.CACHED -> PxColors.Warning
                        DnsQueryStatus.REWRITE -> PxColors.RunningGreen
                        DnsQueryStatus.ALLOWED -> PxColors.RunningGreen
                        DnsQueryStatus.ERROR -> PxColors.TextMuted
                    }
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
                                Text(
                                    text = entry.domain,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontSize = 14.sp,
                                    color = PxColors.TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = "${entry.queryType} • ${entry.reason} • ${entry.latencyMs}ms • ${timeFormatter.format(Date(entry.timestampMs))}",
                                    fontSize = 11.sp,
                                    color = PxColors.TextMuted
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            val isBlocked = entry.status == DnsQueryStatus.BLOCKED
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = statusColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.5f)),
                                modifier = Modifier.clickable {
                                    onQuickRule(entry.domain, isBlocked)
                                }
                            ) {
                                Text(
                                    text = if (isBlocked) s.allowDomain else s.blockDomain,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = statusColor,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
