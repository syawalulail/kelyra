package com.example.kelyra.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.data.model.PaymentGatewaySettings
import com.example.kelyra.ui.screens.MaintenanceScreen
import com.example.kelyra.ui.theme.*

@Composable
fun SystemMaintenanceAdminSection(
    settings: PaymentGatewaySettings,
    isFortuneCardEnabled: Boolean,
    onToggleFortuneCard: (Boolean) -> Unit,
    onSaveSettings: (PaymentGatewaySettings) -> Unit,
    onCheckUpdateNow: () -> Unit,
    adminFieldColors: TextFieldColors,
    adminTextStyle: TextStyle,
    modifier: Modifier = Modifier
) {
    var maintenanceEnabled by remember(settings.maintenanceModeEnabled) { mutableStateOf(settings.maintenanceModeEnabled) }
    var maintenanceTitle by remember(settings.maintenanceTitle) { mutableStateOf(settings.maintenanceTitle) }
    var maintenanceMessage by remember(settings.maintenanceMessage) { mutableStateOf(settings.maintenanceMessage) }
    var maintenanceEstTime by remember(settings.maintenanceEstimatedTime) { mutableStateOf(settings.maintenanceEstimatedTime) }

    var autoCheckUpdate by remember(settings.autoCheckUpdateOnLaunch) { mutableStateOf(settings.autoCheckUpdateOnLaunch) }
    var appVersion by remember(settings.appCurrentVersion) { mutableStateOf(settings.appCurrentVersion) }
    var latestServerVer by remember(settings.latestServerVersion) { mutableStateOf(settings.latestServerVersion) }
    var minAppVer by remember(settings.minimumAppVersion) { mutableStateOf(settings.minimumAppVersion) }
    var forceUpdate by remember(settings.forceUpdateEnabled) { mutableStateOf(settings.forceUpdateEnabled) }
    var changelog by remember(settings.updateChangelog) { mutableStateOf(settings.updateChangelog) }
    var downloadUrl by remember(settings.updateDownloadUrl) { mutableStateOf(settings.updateDownloadUrl) }

    var showPreviewDialog by remember { mutableStateOf(false) }

    fun commitChanges() {
        val updated = settings.copy(
            maintenanceModeEnabled = maintenanceEnabled,
            maintenanceTitle = maintenanceTitle.trim(),
            maintenanceMessage = maintenanceMessage.trim(),
            maintenanceEstimatedTime = maintenanceEstTime.trim(),
            autoCheckUpdateOnLaunch = autoCheckUpdate,
            appCurrentVersion = appVersion.trim(),
            latestServerVersion = latestServerVer.trim(),
            minimumAppVersion = minAppVer.trim(),
            forceUpdateEnabled = forceUpdate,
            updateChangelog = changelog.trim(),
            updateDownloadUrl = downloadUrl.trim()
        )
        onSaveSettings(updated)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Master Maintenance Mode Controller Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = if (maintenanceEnabled) Color(0xFF2D1218) else MysticalSurface
            ),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    1.5.dp,
                    if (maintenanceEnabled) MysticCoral else MysticalCardBorder,
                    RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header with Switch
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (maintenanceEnabled) MysticCoral.copy(alpha = 0.2f) else MysticPurpleDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (maintenanceEnabled) Icons.Default.Warning else Icons.Default.Construction,
                                contentDescription = null,
                                tint = if (maintenanceEnabled) MysticCoral else MysticGoldAccent,
                                modifier = Modifier.size(22.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Mode Pemeliharaan (Maintenance)",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (maintenanceEnabled)
                                    "AKTIF - Peziarah umum dialihkan ke layar pemeliharaan"
                                else
                                    "STANDBY - Aplikasi berjalan normal untuk seluruh pengguna",
                                fontSize = 11.sp,
                                color = if (maintenanceEnabled) MysticCoral else MysticEmerald,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Switch(
                        checked = maintenanceEnabled,
                        onCheckedChange = {
                            maintenanceEnabled = it
                            commitChanges()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MysticCoral,
                            checkedTrackColor = Color(0xFF6B1A24),
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = MysticalDarkBg
                        )
                    )
                }

                HorizontalDivider(color = MysticalCardBorder)

                // Message Configuration for User Screen
                Text(
                    text = "Konfigurasi Pesan Layar Peziarah (User Maintenance Screen)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MysticGoldBright
                )

                // Title Input
                OutlinedTextField(
                    value = maintenanceTitle,
                    onValueChange = { maintenanceTitle = it },
                    label = { Text("Judul Pemeliharaan di Layar User", fontSize = 10.sp) },
                    placeholder = { Text("Padepokan Sedang Tirakat & Pemeliharaan", fontSize = 10.sp) },
                    textStyle = adminTextStyle,
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Message Input (Multiline)
                OutlinedTextField(
                    value = maintenanceMessage,
                    onValueChange = { maintenanceMessage = it },
                    label = { Text("Isi Pesan / Penjelasan untuk Peziarah", fontSize = 10.sp) },
                    placeholder = { Text("Tuliskan pesan yang menenangkan dan informatif...", fontSize = 10.sp) },
                    textStyle = adminTextStyle.copy(fontSize = 11.sp, lineHeight = 16.sp),
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )

                // Estimated Time Input
                OutlinedTextField(
                    value = maintenanceEstTime,
                    onValueChange = { maintenanceEstTime = it },
                    label = { Text("Estimasi Waktu Selesai (Ditampilkan di layar)", fontSize = 10.sp) },
                    placeholder = { Text("Estimasi Selesai: 15 - 30 Menit", fontSize = 10.sp) },
                    textStyle = adminTextStyle,
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(10.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Quick Templates Row
                Text(
                    text = "Template Cepat Pesan Sesepuh:",
                    fontSize = 10.sp,
                    color = TextMuted
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = {
                            maintenanceTitle = "Padepokan Sedang Tirakat & Penyelarasan"
                            maintenanceMessage = "Para sesepuh sedang melakukan penyelarasan energi langit dan pembaruan sistem berkala. Layanan konsultasi akan segera dibuka kembali. Mohon kesabaran peziarah."
                            maintenanceEstTime = "Estimasi Selesai: 15 - 30 Menit"
                        },
                        label = { Text("Tirakat", fontSize = 10.sp, color = TextCream) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MysticPurpleDeep)
                    )

                    AssistChip(
                        onClick = {
                            maintenanceTitle = "Penyelarasan Gerbang Mahar & Pembayaran"
                            maintenanceMessage = "Sistem gerbang transaksi Midtrans dan Google Play sedang diperbarui guna mempercepat pengiriman tiket dan kristal spiritual Anda."
                            maintenanceEstTime = "Estimasi Selesai: 10 - 20 Menit"
                        },
                        label = { Text("Gerbang Mahar", fontSize = 10.sp, color = TextCream) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MysticPurpleDeep)
                    )

                    AssistChip(
                        onClick = {
                            maintenanceTitle = "Pembaruan Naskah Primbon & BaZi"
                            maintenanceMessage = "Kami sedang mengunggah kaidah spiritual BaZi 4 Pilar dan Primbon Jawa versi termutakhir untuk hasil ramalan yang kian presisi."
                            maintenanceEstTime = "Estimasi Selesai: 20 - 45 Menit"
                        },
                        label = { Text("Kitab Primbon", fontSize = 10.sp, color = TextCream) },
                        colors = AssistChipDefaults.assistChipColors(containerColor = MysticPurpleDeep)
                    )
                }

                // Action Buttons for Maintenance
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { showPreviewDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticGoldBright),
                        border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.6f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Visibility, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Pratinjau Layar", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    Button(
                        onClick = { commitChanges() },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                        modifier = Modifier.weight(1.3f)
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null, tint = MysticalDarkBg, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Simpan Status & Pesan", fontSize = 11.sp, color = MysticalDarkBg, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Startup Update & Auto Sync Settings Card
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(MysticPurpleDeep),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CloudSync,
                                contentDescription = null,
                                tint = MysticGoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = "Cek Update & Sinkronisasi Awal",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Otomatis sinkronkan data & resource saat app dibuka",
                                fontSize = 11.sp,
                                color = MysticPurpleLight
                            )
                        }
                    }

                    Switch(
                        checked = autoCheckUpdate,
                        onCheckedChange = {
                            autoCheckUpdate = it
                            commitChanges()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MysticGoldBright,
                            checkedTrackColor = MysticPurpleDeep
                        )
                    )
                }

                HorizontalDivider(color = MysticalCardBorder)

                // Version comparison rows
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = appVersion,
                        onValueChange = { appVersion = it },
                        label = { Text("Versi Saat Ini", fontSize = 10.sp) },
                        textStyle = adminTextStyle,
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )

                    OutlinedTextField(
                        value = latestServerVer,
                        onValueChange = { latestServerVer = it },
                        label = { Text("Versi Server Terbaru", fontSize = 10.sp) },
                        textStyle = adminTextStyle,
                        colors = adminFieldColors,
                        shape = RoundedCornerShape(8.dp),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = downloadUrl,
                    onValueChange = { downloadUrl = it },
                    label = { Text("URL Download / Resource Update Server", fontSize = 10.sp) },
                    textStyle = adminTextStyle.copy(fontSize = 11.sp),
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = changelog,
                    onValueChange = { changelog = it },
                    label = { Text("Catatan Pembaruan (Changelog)", fontSize = 10.sp) },
                    textStyle = adminTextStyle.copy(fontSize = 11.sp),
                    colors = adminFieldColors,
                    shape = RoundedCornerShape(8.dp),
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                // Force Update toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(MysticPurpleDeep.copy(alpha = 0.5f))
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Wajibkan Pembaruan (Force Update)",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                        Text(
                            text = "Kunci aplikasi jika versi pengguna di bawah $minAppVer",
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }

                    Switch(
                        checked = forceUpdate,
                        onCheckedChange = {
                            forceUpdate = it
                            commitChanges()
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MysticCoral,
                            checkedTrackColor = MysticPurpleDeep
                        )
                    )
                }

                // Check update trigger button
                Button(
                    onClick = onCheckUpdateNow,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurpleDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                ) {
                    Icon(Icons.Default.Sync, contentDescription = null, tint = MysticGoldBright, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Jalankan Cek Update & Sinkronisasi Resource Sekarang",
                        fontWeight = FontWeight.Bold,
                        color = TextCream,
                        fontSize = 11.sp
                    )
                }
            }
        }

        // 3. Global Fortune Card (Kartu Wangsit) Master Control
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MysticalSurface),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(MysticPurpleDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = MysticGoldAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column {
                        Text(
                            text = "Fitur Kartu Wangsit (Fortune Card)",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isFortuneCardEnabled)
                                "ON - Tombol & kartu wangsit aktif pada naskah ramalan"
                            else
                                "OFF (Default) - Tombol pembuatan kartu wangsit disembunyikan",
                            fontSize = 11.sp,
                            color = if (isFortuneCardEnabled) MysticEmerald else TextMuted
                        )
                    }
                }

                Switch(
                    checked = isFortuneCardEnabled,
                    onCheckedChange = { onToggleFortuneCard(it) },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MysticGoldBright,
                        checkedTrackColor = MysticPurpleDeep
                    )
                )
            }
        }
    }

    // Modal Preview of Maintenance Screen
    if (showPreviewDialog) {
        AlertDialog(
            onDismissRequest = { showPreviewDialog = false },
            properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false),
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.9f),
            text = {
                Box(modifier = Modifier.fillMaxSize()) {
                    MaintenanceScreen(
                        settings = settings.copy(
                            maintenanceTitle = maintenanceTitle,
                            maintenanceMessage = maintenanceMessage,
                            maintenanceEstimatedTime = maintenanceEstTime
                        ),
                        isChecking = false,
                        onRefreshStatus = {},
                        onOpenAdminLogin = { showPreviewDialog = false },
                        onOpenPrivacyPolicy = {}
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = { showPreviewDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary)
                ) {
                    Text("Tutup Pratinjau", color = MysticalDarkBg, fontWeight = FontWeight.Bold)
                }
            },
            containerColor = MysticalDarkBg,
            shape = RoundedCornerShape(16.dp)
        )
    }
}
