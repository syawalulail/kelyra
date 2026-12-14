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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Stars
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
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.data.model.Mission
import com.example.kelyra.data.model.PackageDef
import com.example.kelyra.data.payment.RegionPricing
import com.example.kelyra.data.model.User
import com.example.kelyra.data.model.WalletTransaction
import com.example.kelyra.ui.theme.*

@Composable
fun WalletScreen(
    user: User?,
    packages: List<PackageDef>,
    missions: List<Mission>,
    transactions: List<WalletTransaction>,
    onClaimMission: (String) -> Unit,
    onBuyPackage: (String) -> Unit,
    isIndonesiaRegion: Boolean = true,
    modifier: Modifier = Modifier
) {
    val language = user?.language ?: "id"
    val isId = language == "id"

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
        contentPadding = PaddingValues(top = 12.dp, bottom = 90.dp)
    ) {
        // Wallet Balance Hero Cards
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Tickets Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(MysticGoldAccent.copy(alpha = 0.15f), MysticalSurface)
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.ConfirmationNumber,
                                    contentDescription = null,
                                    tint = MysticGoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isId) "TIKET" else "TICKETS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticGoldAccent
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${user?.tickets ?: 0}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = TextCream
                            )
                            Text(
                                text = if (isId) "Tiket Sambutan" else "Welcome tickets",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }

                // Crystals Card
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, MysticPurpleLight.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(MysticPurpleDeep.copy(alpha = 0.3f), MysticalSurface)
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Diamond,
                                    contentDescription = null,
                                    tint = MysticPurpleLight,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isId) "KRISTAL" else "CRYSTALS",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticPurpleLight
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${user?.crystals ?: 0}",
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                color = TextCream
                            )
                            Text(
                                text = if (isId) "Kristal Abadi" else "Eternal crystals",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }
                }
            }
        }

        // Section: Missions / Rites
        item {
            Column {
                Text(
                    text = KelyraStrings.t("missions", language),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isId) "Selesaikan laku batin untuk mendapatkan tiket tambahan" else "Perform sacred tasks to earn extra tickets",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        items(missions) { mission ->
            val periodBadge = when (mission.missionId) {
                "share" -> if (isId) "1x / Bulan" else "1x / Month"
                "weekly" -> if (isId) "1x / Minggu" else "1x / Week"
                "ritual" -> if (isId) "Ritual Pertama" else "First Ritual"
                else -> if (isId) "Misi" else "Mission"
            }

            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (mission.completed) Color(0xFF140D24) else MysticalSurface
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (mission.completed) MysticEmerald.copy(alpha = 0.5f) else MysticalCardBorder,
                        RoundedCornerShape(18.dp)
                    )
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    // Top Row: Badges and Status Indicator
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(KelyraElectricViolet.copy(alpha = 0.25f))
                                    .border(0.5.dp, KelyraElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = periodBadge,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KelyraWarmCream
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MysticGoldAccent.copy(alpha = 0.2f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "+${mission.rewardAmount} ${if (isId) "Tiket" else "Ticket"}",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MysticGoldBright
                                )
                            }
                        }

                        // Visual Status Pill
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (mission.completed) MysticEmerald.copy(alpha = 0.18f) else MysticGoldAccent.copy(alpha = 0.15f),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (mission.completed) MysticEmerald.copy(alpha = 0.6f) else MysticGoldBright.copy(alpha = 0.5f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (mission.completed) Icons.Default.Check else Icons.Default.Stars,
                                    contentDescription = null,
                                    tint = if (mission.completed) MysticEmerald else MysticGoldBright,
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = if (mission.completed) {
                                        if (mission.missionId == "share") (if (isId) "Klaim Bulan Ini ✓" else "Claimed ✓")
                                        else (if (isId) "Selesai ✓" else "Completed ✓")
                                    } else {
                                        if (isId) "Belum Diambil" else "Available"
                                    },
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (mission.completed) MysticEmerald else MysticGoldBright
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Middle Row: Title, Description & Action
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (mission.completed) MysticEmerald.copy(alpha = 0.2f) else MysticGoldAccent.copy(alpha = 0.2f)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (mission.missionId) {
                                    "share" -> "📢"
                                    "weekly" -> "⏳"
                                    "ritual" -> "🔮"
                                    else -> "⭐"
                                },
                                fontSize = 18.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isId) mission.titleId else mission.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (mission.completed) TextCream.copy(alpha = 0.8f) else TextCream,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isId) mission.descId else mission.desc,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted,
                                lineHeight = 15.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        if (mission.completed) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MysticalSurfaceLight)
                                    .border(1.dp, MysticEmerald.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
                            ) {
                                Text(
                                    text = if (isId) "Selesai" else "Done",
                                    fontSize = 11.sp,
                                    color = MysticEmerald,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Button(
                                onClick = { onClaimMission(mission.missionId) },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (mission.missionId == "share") Color(0xFF0F766E) else MysticPurpleDeep
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Text(
                                    text = if (isId) mission.ctaId else mission.cta,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextCream
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section: Packages Refill Store
        item {
            Column {
                Text(
                    text = KelyraStrings.t("packages", language),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isId) "Kristal tak pernah hangus dan dapat digunakan untuk konsultasi & obrolan khusus" else "Crystals never expire and unlock deeper readings & consultations",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        items(packages) { pkg ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        if (pkg.tag.isNotBlank()) MysticGoldAccent.copy(alpha = 0.6f) else MysticalCardBorder,
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MysticPurplePrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Diamond,
                            contentDescription = null,
                            tint = MysticPurpleLight,
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "${pkg.crystals} ${if (isId) "Kristal" else "Crystals"}",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream,
                                fontWeight = FontWeight.Black
                            )
                            if (pkg.tag.isNotBlank()) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MysticGoldAccent)
                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = pkg.tag,
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MysticalDarkBg
                                    )
                                }
                            }
                        }
                        if (pkg.note.isNotBlank()) {
                            Text(
                                text = pkg.note,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }
                    }

                    Button(
                        onClick = { onBuyPackage(pkg.packageId) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (pkg.tag.isNotBlank()) MysticGoldAccent else MysticPurpleDeep
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        // Susulan 2026-09-04 -- harga per region; jatuh balik ke harga
                        // domestik kalau admin belum mengisi priceIntl paket ini.
                        val (_, labelTampil, _) = RegionPricing.hargaRegional(pkg, isIndonesiaRegion)
                        Text(
                            text = labelTampil,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (pkg.tag.isNotBlank()) MysticalDarkBg else TextCream
                        )
                    }
                }
            }
        }

        // Section: Transaction History
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.History,
                    contentDescription = null,
                    tint = TextMuted,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isId) "Buku Kas Wangsit" else "Transaction Ledger",
                    style = MaterialTheme.typography.titleMedium,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        items(transactions) { tx ->
            val isCredit = tx.type == "credit"
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(MysticalSurface)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tx.reason,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextCream,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = tx.createdAt,
                        fontSize = 10.sp,
                        color = TextMuted
                    )
                }

                Text(
                    text = "${if (isCredit) "+" else "-"}${tx.amount} ${tx.currency}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isCredit) MysticEmerald else MysticCoral
                )
            }
        }
    }
}
