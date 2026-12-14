package com.example.kelyra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.data.model.Consultation
import com.example.kelyra.data.model.User
import com.example.kelyra.ui.components.ChangePasswordDialog
import com.example.kelyra.ui.components.DeleteAccountDialog
import com.example.kelyra.ui.theme.*

@Composable
fun ProfileScreen(
    user: User?,
    consultations: List<Consultation>,
    isFortuneCardEnabled: Boolean = false,
    onToggleFortuneCard: (Boolean) -> Unit = {},
    onSelectConsultation: (Consultation) -> Unit,
    onToggleLanguage: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onOpenAdminDashboard: () -> Unit = {},
    onChangePassword: (oldPassword: String, newPassword: String, onResult: (Result<Unit>) -> Unit) -> Unit = { _, _, cb -> cb(Result.failure(Exception("Not available"))) },
    // FASE 73 (Standar Play Store) -- jalur dalam-aplikasi wajib penghapusan akun.
    onDeleteAccount: (onResult: (Result<Unit>) -> Unit) -> Unit = { cb -> cb(Result.failure(Exception("Not available"))) },
    onLogout: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = user?.language ?: "id"
    val isId = language == "id"
    var showChangePasswordDialog by remember { mutableStateOf(false) }
    var showDeleteAccountDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        // Profile Info Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(20.dp))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(listOf(MysticPurpleLight, MysticPurpleDeep))
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = (user?.name ?: "S").take(1).uppercase(),
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            color = TextCream
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.name ?: "Sang Penziarah",
                            style = MaterialTheme.typography.titleLarge,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = user?.email ?: "seeker@kelyra.app",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                }
            }
        }

        // App Settings Card (Language & Fitur Wangsit)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(8.dp)) {
                    // Language Switch Row
                    val langOption = KelyraStrings.getLanguageOption(language)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleLanguage() }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MysticGoldAccent,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = KelyraStrings.t("language", language),
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream
                            )
                        }

                        Text(
                            text = "${langOption.nativeName} ${langOption.flag}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticGoldAccent
                        )
                    }

                    HorizontalDivider(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        color = MysticalCardBorder.copy(alpha = 0.5f)
                    )

                    // On/Off Feature: Pembuatan Kartu Wangsit (Default OFF)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onToggleFortuneCard(!isFortuneCardEnabled) }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (isFortuneCardEnabled) MysticPurpleDeep else MysticalDarkBg
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "🎴",
                                    fontSize = 18.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (isId) "Pembuatan Kartu Wangsit" else "Fortune Card Generator",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextCream,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = if (isFortuneCardEnabled) {
                                        if (isId) "Status: Aktif (Gambar Kartu Estetik)" else "Status: Active (Aesthetic Image Card)"
                                    } else {
                                        if (isId) "Status: Nonaktif (Bawaan: OFF)" else "Status: Disabled (Default: OFF)"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (isFortuneCardEnabled) MysticMint else TextMuted,
                                    fontSize = 11.sp
                                )
                            }
                        }

                        Switch(
                            checked = isFortuneCardEnabled,
                            onCheckedChange = { onToggleFortuneCard(it) },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MysticGoldBright,
                                checkedTrackColor = MysticPurpleDeep,
                                uncheckedThumbColor = TextMuted,
                                uncheckedTrackColor = MysticalDarkBg,
                                checkedBorderColor = MysticGoldAccent,
                                uncheckedBorderColor = MysticalCardBorder
                            )
                        )
                    }
                }
            }
        }

        // Section: Reading History
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = KelyraStrings.t("history", language),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${consultations.size} Naskah",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        if (consultations.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = KelyraStrings.t("no_history", language),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextMuted
                        )
                    }
                }
            }
        } else {
            items(consultations) { item ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                        .clickable { onSelectConsultation(item) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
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
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.result.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${item.dukunHost} • ${item.createdAt}",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Buka",
                            tint = TextMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Panel Admin Pengendali Sesepuh (Khusus Admin / Sesepuh Padepokan)
        if (user?.role == "admin" || user?.email?.contains("admin", ignoreCase = true) == true) {
            item {
                Surface(
                    onClick = onOpenAdminDashboard,
                    shape = RoundedCornerShape(14.dp),
                    color = MysticPurpleDeep,
                    border = androidx.compose.foundation.BorderStroke(1.5.dp, MysticGoldAccent),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(MysticGoldAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AdminPanelSettings,
                                contentDescription = null,
                                tint = MysticGoldBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Panel Pengendali Sesepuh (Admin)",
                                style = MaterialTheme.typography.titleSmall,
                                color = MysticGoldBright,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Kelola Tokoh, Primbon, Gateway, Mode Maintenance & Sync",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextCream.copy(alpha = 0.8f),
                                fontSize = 10.sp
                            )
                        }

                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = "Buka Admin",
                            tint = MysticGoldBright,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Ubah Kata Sandi
        item {
            Surface(
                onClick = { showChangePasswordDialog = true },
                shape = RoundedCornerShape(14.dp),
                color = MysticalSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MysticalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MysticPurpleDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Lock,
                            contentDescription = null,
                            tint = MysticGoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isId) "Ubah Kata Sandi" else "Change Password",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (isId) "Perbarui kata sandi akun secara berkala" else "Update your account password regularly",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Buka",
                        tint = MysticGoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Kebijakan Privasi & Syarat Ketentuan
        item {
            Surface(
                onClick = onOpenPrivacyPolicy,
                shape = RoundedCornerShape(14.dp),
                color = MysticalSurface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MysticalCardBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MysticPurpleDeep),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Shield,
                            contentDescription = null,
                            tint = MysticGoldAccent,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Kebijakan Privasi & Syarat Ketentuan",
                            style = MaterialTheme.typography.titleSmall,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Aturan resmi perlindungan data dan padepokan",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            fontSize = 11.sp
                        )
                    }

                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = "Buka",
                        tint = MysticGoldAccent,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Logout Action
        item {
            OutlinedButton(
                onClick = onLogout,
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MysticCoral),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = KelyraStrings.t("logout", language),
                    fontWeight = FontWeight.Bold
                )
            }
        }

        // Hapus Akun (FASE 73, Standar Play Store) -- jalur dalam-aplikasi wajib,
        // dipisah visual dari Keluar (bukan destruktif) lewat warna & posisi paling
        // bawah, area "berbahaya" yang sengaja tidak menyatu dengan aksi lain.
        item {
            OutlinedButton(
                onClick = { showDeleteAccountDialog = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextSubtle),
                border = androidx.compose.foundation.BorderStroke(1.dp, MysticalCardBorder.copy(alpha = 0.6f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteForever,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (isId) "Hapus Akun" else "Delete Account",
                    fontSize = 13.sp
                )
            }
        }

        // Disclaimer & Version
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = KelyraStrings.t("disclaimer", language),
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSubtle,
                    fontSize = 10.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Kelyra v1.1.0 • Built with Jetpack Compose",
                    fontSize = 10.sp,
                    color = TextSubtle
                )
            }
        }
    }

    if (showChangePasswordDialog) {
        ChangePasswordDialog(
            language = language,
            onSubmit = onChangePassword,
            onDismiss = { showChangePasswordDialog = false }
        )
    }

    if (showDeleteAccountDialog) {
        DeleteAccountDialog(
            language = language,
            onSubmit = onDeleteAccount,
            onDismiss = { showDeleteAccountDialog = false }
        )
    }
}
