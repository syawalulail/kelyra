package com.example.kelyra.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.BuildConfig
import com.example.kelyra.data.model.PaymentGatewaySettings
import com.example.kelyra.ui.theme.*

/**
 * Susulan 2026-09-03 — audit "pastikan sistem update app... bisa berjalan,
 * jangan mengarang" menemukan `forceUpdateEnabled`/`minimumAppVersion` bisa
 * diisi admin tapi TIDAK PERNAH benar-benar memblokir siapa pun sebelum ini
 * -- layar ini adalah bagian yang sebelumnya hilang. Ditampilkan dari
 * `MainActivity.kt` ketika `KelyraRepository.wajibUpdatePaksa(settings)`
 * mengembalikan `true` (fungsi murni, diuji lewat
 * `AppUpdateVersionCompareTest.kt`) -- gaya visual sengaja disamakan dengan
 * `MaintenanceScreen.kt` (pola & palet warna yang sama) supaya terasa satu
 * keluarga, bukan layar darurat asing.
 *
 * Berbeda dari `MaintenanceScreen`: TIDAK ADA jalur "masuk sebagai admin"
 * di sini yang membuka app -- pemeriksaan versi ini murni soal kompatibilitas
 * klien, bukan status operasional padepokan. `MainActivity.kt` yang
 * memutuskan admin tetap boleh lewat (dengan banner peringatan, bukan blokir
 * penuh) supaya admin tidak pernah terkunci dari akun sendiri kalau salah
 * setel `minimumAppVersion` -- lihat pemanggilnya untuk detail itu.
 */
@Composable
fun UpdateRequiredScreen(
    settings: PaymentGatewaySettings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val infiniteTransition = rememberInfiniteTransition(label = "updatePulse")
    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulseScale"
    )
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(18000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "rotation"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(MysticalDarkBg, Color(0xFF130922), MysticalSurface)
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            Box(
                modifier = Modifier
                    .size(130.dp)
                    .scale(pulseScale),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(MysticCoral.copy(alpha = 0.35f), Color.Transparent)
                            )
                        )
                )
                Box(
                    modifier = Modifier
                        .size(105.dp)
                        .rotate(rotation)
                        .border(
                            2.dp,
                            Brush.sweepGradient(
                                listOf(MysticGoldAccent, Color.Transparent, MysticCoral, Color.Transparent, MysticGoldAccent)
                            ),
                            CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(listOf(MysticPurpleDeep, Color(0xFF1C0E30)))
                        )
                        .border(1.5.dp, MysticGoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.SystemUpdate,
                        contentDescription = "Pembaruan Wajib",
                        tint = MysticGoldBright,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MysticPurpleDeep.copy(alpha = 0.7f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MysticCoral.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier.size(8.dp).clip(CircleShape).background(MysticCoral)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "PEMBARUAN WAJIB",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MysticGoldBright,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Versi Padepokan Ini Sudah Usang",
                style = MaterialTheme.typography.headlineSmall,
                color = TextCream,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface.copy(alpha = 0.9f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Perangkat ini memakai versi ${BuildConfig.VERSION_NAME}, sedangkan versi minimum yang masih didukung sekarang adalah ${settings.minimumAppVersion}. Perbarui dulu sebelum melanjutkan.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextCream.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    if (settings.updateChangelog.isNotBlank()) {
                        HorizontalDivider(color = MysticalCardBorder)
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = null,
                            tint = MysticPurpleLight,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = settings.updateChangelog,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextCream.copy(alpha = 0.85f),
                            textAlign = TextAlign.Center,
                            lineHeight = 20.sp
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            Button(
                onClick = {
                    if (settings.updateDownloadUrl.isNotBlank()) {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(settings.updateDownloadUrl)))
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }
                    }
                },
                enabled = settings.updateDownloadUrl.isNotBlank(),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MysticGoldAccent),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    tint = MysticalDarkBg,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (settings.updateDownloadUrl.isNotBlank()) "Unduh Pembaruan Sekarang" else "Tautan unduhan belum diisi admin",
                    fontWeight = FontWeight.Bold,
                    color = MysticalDarkBg,
                    fontSize = 13.sp
                )
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
