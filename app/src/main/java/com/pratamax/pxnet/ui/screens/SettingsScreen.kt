package com.pratamax.pxnet.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pratamax.pxnet.BuildConfig
import com.pratamax.pxnet.core.storage.PxNetConfig
import com.pratamax.pxnet.ui.components.PxCard
import com.pratamax.pxnet.ui.components.PxSectionTitle
import com.pratamax.pxnet.ui.theme.PxColors
import com.pratamax.pxnet.ui.theme.PxStr

@Composable
fun SettingsScreen(
    config: PxNetConfig,
    isCheckingUpdates: Boolean,
    onBack: () -> Unit,
    onSelectTheme: (String) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleAutoStart: (Boolean) -> Unit,
    onToggleAutoSync: (Boolean) -> Unit,
    onExportBackup: () -> Unit,
    onImportBackup: () -> Unit,
    onCheckUpdates: () -> Unit
) {
    val s = PxStr.current

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(PxColors.Background),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = PxColors.TextPrimary
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = s.settingsTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    color = PxColors.TextPrimary
                )
            }
        }

        // Automation & System
        item {
            PxSectionTitle("OTOMASI & SISTEM")
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Auto-Start Saat HP Menyala",
                                style = MaterialTheme.typography.titleMedium,
                                color = PxColors.TextPrimary
                            )
                            Text(
                                text = "Aktifkan PX-Net otomatis setelah boot ulang",
                                fontSize = 11.sp,
                                color = PxColors.TextMuted
                            )
                        }
                        Switch(
                            checked = config.autoStartOnBoot,
                            onCheckedChange = onToggleAutoStart,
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
                                text = "Auto-Sync Blocklist (Wi-Fi)",
                                style = MaterialTheme.typography.titleMedium,
                                color = PxColors.TextPrimary
                            )
                            Text(
                                text = "Perbarui daftar blokir otomatis tiap 3 hari di Wi-Fi",
                                fontSize = 11.sp,
                                color = PxColors.TextMuted
                            )
                        }
                        Switch(
                            checked = config.autoSyncBlocklist,
                            onCheckedChange = onToggleAutoSync,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = PxColors.OnPrimary,
                                checkedTrackColor = PxColors.RunningGreen
                            )
                        )
                    }
                }
            }
        }

        // Theme & Language
        item {
            PxSectionTitle(s.appearanceSection)
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = s.themeLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = PxColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("AMOLED", "DARK", "LIGHT", "SYSTEM").forEach { mode ->
                            FilterChip(
                                selected = config.themeMode.equals(mode, ignoreCase = true),
                                onClick = { onSelectTheme(mode) },
                                label = { Text(mode, fontSize = 11.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PxColors.Primary,
                                    selectedLabelColor = PxColors.OnPrimary,
                                    containerColor = PxColors.SurfaceElevated,
                                    labelColor = PxColors.TextSecondary
                                )
                            )
                        }
                    }

                    Text(
                        text = s.languageLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = PxColors.TextPrimary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("id" to "Indonesia", "en" to "English", "zh" to "中文").forEach { (code, label) ->
                            FilterChip(
                                selected = config.language.equals(code, ignoreCase = true),
                                onClick = { onSelectLanguage(code) },
                                label = { Text(label, fontSize = 12.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PxColors.Primary,
                                    selectedLabelColor = PxColors.OnPrimary,
                                    containerColor = PxColors.SurfaceElevated,
                                    labelColor = PxColors.TextSecondary
                                )
                            )
                        }
                    }
                }
            }
        }

        // Backup & Restore .pxnet
        item {
            PxSectionTitle(s.backupSection)
            PxCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onExportBackup,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.exportBackup, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                    OutlinedButton(
                        onClick = onImportBackup,
                        border = BorderStroke(1.dp, PxColors.Border),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(s.importBackup, color = PxColors.TextPrimary, fontSize = 12.sp)
                    }
                }
            }
        }

        // GitHub Updater
        item {
            PxSectionTitle(s.updatesSection)
            PxCard {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "PX-Net v${BuildConfig.VERSION_NAME} (pratamax00/px-net)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = PxColors.TextSecondary
                    )
                    Button(
                        enabled = !isCheckingUpdates,
                        onClick = onCheckUpdates,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = PxColors.Primary,
                            contentColor = PxColors.OnPrimary
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isCheckingUpdates) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = PxColors.OnPrimary
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Text(
                            text = if (isCheckingUpdates) s.checkingUpdates else s.checkUpdates,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}
