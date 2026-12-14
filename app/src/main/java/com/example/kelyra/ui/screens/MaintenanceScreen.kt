package com.example.kelyra.ui.screens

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.data.model.PaymentGatewaySettings
import com.example.kelyra.ui.theme.*

@Composable
fun MaintenanceScreen(
    settings: PaymentGatewaySettings,
    isChecking: Boolean = false,
    onRefreshStatus: () -> Unit,
    onOpenAdminLogin: () -> Unit = {},
    onOpenPrivacyPolicy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "maintenancePulse")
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
                    listOf(
                        MysticalDarkBg,
                        Color(0xFF130922),
                        MysticalSurface
                    )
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

            // Mystical Lantern & Aura Indicator
            Box(
                modifier = Modifier
                    .size(130.dp)
                    .scale(pulseScale),
                contentAlignment = Alignment.Center
            ) {
                // Outer subtle glow
                Box(
                    modifier = Modifier
                        .size(130.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MysticPurpleLight.copy(alpha = 0.35f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Rotating sacred ring
                Box(
                    modifier = Modifier
                        .size(105.dp)
                        .rotate(rotation)
                        .border(
                            2.dp,
                            Brush.sweepGradient(
                                listOf(
                                    MysticGoldAccent,
                                    Color.Transparent,
                                    MysticPurplePrimary,
                                    Color.Transparent,
                                    MysticGoldAccent
                                )
                            ),
                            CircleShape
                        )
                )

                // Core Spiritual Emblem
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    MysticPurpleDeep,
                                    Color(0xFF1C0E30)
                                )
                            )
                        )
                        .border(1.5.dp, MysticGoldAccent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.HourglassTop,
                        contentDescription = "Pemeliharaan Padepokan",
                        tint = MysticGoldBright,
                        modifier = Modifier.size(38.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Status Badge
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MysticPurpleDeep.copy(alpha = 0.7f),
                border = androidx.compose.foundation.BorderStroke(1.dp, MysticGoldAccent.copy(alpha = 0.6f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(MysticGoldBright)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "SEDANG PENYELARASAN ENERGI SISTEM",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MysticGoldBright,
                        letterSpacing = 1.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Main Title
            Text(
                text = settings.maintenanceTitle.ifBlank { "Padepokan Sedang Tirakat & Pemeliharaan" },
                style = MaterialTheme.typography.headlineSmall,
                color = TextCream,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
                lineHeight = 28.sp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Maintenance Custom Message Card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface.copy(alpha = 0.9f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(18.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.FormatQuote,
                        contentDescription = null,
                        tint = MysticPurpleLight,
                        modifier = Modifier.size(24.dp)
                    )

                    Text(
                        text = settings.maintenanceMessage.ifBlank {
                            "Para sesepuh sedang melakukan penyelarasan energi langit dan pembaruan sistem berkala. Layanan konsultasi akan segera dibuka kembali. Mohon kesabaran peziarah."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextCream.copy(alpha = 0.9f),
                        textAlign = TextAlign.Center,
                        lineHeight = 22.sp
                    )

                    HorizontalDivider(color = MysticalCardBorder)

                    // Estimated Time Pill
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Schedule,
                            contentDescription = null,
                            tint = MysticEmerald,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = settings.maintenanceEstimatedTime.ifBlank { "Estimasi Selesai: 15 - 30 Menit" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MysticEmerald,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Check & Refresh Button
            Button(
                onClick = onRefreshStatus,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = MysticPurplePrimary),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
            ) {
                if (isChecking) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MysticalDarkBg,
                        strokeWidth = 2.5.dp
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Memeriksa Kondisi Padepokan...",
                        fontWeight = FontWeight.Bold,
                        color = MysticalDarkBg,
                        fontSize = 13.sp
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Refresh,
                        contentDescription = null,
                        tint = MysticalDarkBg,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Muat Ulang / Periksa Status",
                        fontWeight = FontWeight.Bold,
                        color = MysticalDarkBg,
                        fontSize = 13.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Admin Login Link
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onOpenPrivacyPolicy) {
                    Icon(
                        imageVector = Icons.Default.Shield,
                        contentDescription = null,
                        tint = TextMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Kebijakan Padepokan",
                        color = TextMuted,
                        fontSize = 11.sp
                    )
                }

                TextButton(onClick = onOpenAdminLogin) {
                    Icon(
                        imageVector = Icons.Default.AdminPanelSettings,
                        contentDescription = null,
                        tint = MysticGoldAccent,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Masuk sebagai Pengelola (Admin)",
                        color = MysticGoldAccent,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(40.dp))
        }
    }
}
