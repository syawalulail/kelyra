package com.example.kelyra.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.ConfirmationNumber
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Stars
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kelyra.data.i18n.KelyraStrings
import androidx.compose.ui.tooling.preview.Preview
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.User
import com.example.kelyra.data.model.WeeklyChallenge
import com.example.kelyra.ui.components.KelyraPillar
import com.example.kelyra.ui.theme.*

@Preview(showBackground = true, backgroundColor = 0xFF0B0812)
@Composable
fun HomeScreenPreview() {
    KelyraTheme {
        HomeScreen(
            user = User(id = "1", email = "test@example.com", name = "Peziarah", tickets = 5, crystals = 100),
            dukuns = listOf(
                Dukun(
                    dukunId = "aruna",
                    host = "Mbah Aruna",
                    test = "Cermin Jiwa & Weton",
                    img = "",
                    ring = "#8B5CF6",
                    greet = "Selamat datang, Cah Ayu...",
                    ask = "Apa yang ingin kau tanyakan pada cermin?",
                    desc = "Sesepuh yang melihat melalui pantulan jiwa.",
                    active = true,
                    costN = 1
                ),
                Dukun(
                    dukunId = "bomi",
                    host = "Halmeoni Bomi",
                    test = "Comblang & Asmara",
                    img = "",
                    ring = "#F43F5E",
                    greet = "Aigo, cucuku yang cantik...",
                    ask = "Siapa yang membuat hatimu gundah?",
                    desc = "Nenek yang ahli dalam urusan perjodohan.",
                    active = true,
                    costN = 2
                )
            ),
            weeklyChallenge = WeeklyChallenge(
                titleId = "Ritual Malam Satu Suro",
                titleEn = "The Night of One Suro Ritual",
                descId = "Pembersihan diri bersama Mbah Aruna",
                descEn = "Self-purification with Mbah Aruna",
                dukunId = "aruna",
                discountPct = 50,
                active = true
            ),
            onDukunSelected = {},
            onWalletClick = {}
        )
    }
}

@Composable
fun HomeScreen(
    user: User?,
    dukuns: List<Dukun>,
    weeklyChallenge: WeeklyChallenge?,
    onDukunSelected: (Dukun) -> Unit,
    onWalletClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val language = user?.language ?: "id"
    val isId = language == "id"
    var selectedPillarFilter by remember { mutableStateOf<KelyraPillar?>(null) }

    val filteredDukuns = remember(dukuns, selectedPillarFilter) {
        val activeList = dukuns.filter { it.active }
        when (selectedPillarFilter) {
            KelyraPillar.SELF -> activeList.filter { it.test.contains("Weton", true) || it.test.contains("Jiwa", true) || it.host.contains("Roso", true) || it.host.contains("Kwan", true) }
            KelyraPillar.MATCH -> activeList.filter { it.test.contains("Asmara", true) || it.test.contains("Jodoh", true) || it.test.contains("Cinta", true) || it.host.contains("Asih", true) }
            KelyraPillar.WORK -> activeList.filter { it.test.contains("Karir", true) || it.test.contains("Rezeki", true) || it.host.contains("Prana", true) || it.host.contains("Ageng", true) }
            KelyraPillar.BUSINESS -> activeList.filter { it.test.contains("Usaha", true) || it.test.contains("Bisnis", true) || it.test.contains("Feng", true) || it.host.contains("Chen", true) }
            KelyraPillar.SOCIAL -> activeList.filter { it.test.contains("Aura", true) || it.test.contains("Tarot", true) || it.test.contains("Sosial", true) || it.host.contains("Olivia", true) }
            null -> activeList
        }.ifEmpty { activeList }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(bottom = 90.dp, top = 8.dp)
    ) {
        // Hero Atmospheric Card
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.dp,
                        Brush.linearGradient(
                            listOf(MysticPurplePrimary.copy(alpha = 0.6f), MysticGoldAccent.copy(alpha = 0.3f))
                        ),
                        RoundedCornerShape(20.dp)
                    )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(MysticPurpleDeep.copy(alpha = 0.4f), MysticalSurface)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.Stars,
                                    contentDescription = null,
                                    tint = MysticGoldAccent,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isId) "PADEPOKAN KELYRA" else "KELYRA SANCTUARY",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticGoldAccent,
                                    letterSpacing = 1.sp
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Text(
                                text = KelyraStrings.t("hello", language),
                                style = MaterialTheme.typography.headlineSmall,
                                color = TextCream,
                                fontWeight = FontWeight.Bold
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Text(
                                text = KelyraStrings.t("select_dukun", language),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        }

                        // Prominent Official Mascot Avatar from Official Asset
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.kelyra.R.drawable.kelyra_mascot_icon),
                            contentDescription = "Logo Resmi Eyang Kelyra",
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .border(1.5.dp, MysticGoldAccent.copy(alpha = 0.7f), RoundedCornerShape(18.dp))
                        )
                    }
                }
            }
        }

        // Weekly Challenge / Event Banner
        if (weeklyChallenge != null && weeklyChallenge.active) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurfaceLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticGoldAccent.copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                        .clickable {
                            val targetDukun = dukuns.find { it.dukunId == weeklyChallenge.dukunId } ?: dukuns.firstOrNull()
                            if (targetDukun != null) onDukunSelected(targetDukun)
                        }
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
                                .background(MysticGoldAccent.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.LocalFireDepartment,
                                contentDescription = null,
                                tint = MysticGoldBright,
                                modifier = Modifier.size(26.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = KelyraStrings.t("weekly_event", language),
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Black,
                                    color = MysticGoldAccent,
                                    letterSpacing = 0.5.sp
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(MysticCoral)
                                        .padding(horizontal = 4.dp, vertical = 1.dp)
                                ) {
                                    Text(
                                        text = "-${weeklyChallenge.discountPct}%",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = if (isId) weeklyChallenge.titleId else weeklyChallenge.titleEn,
                                style = MaterialTheme.typography.titleMedium,
                                color = TextCream,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (isId) weeklyChallenge.descId else weeklyChallenge.descEn,
                                style = MaterialTheme.typography.bodySmall,
                                color = TextMuted
                            )
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = "Buka",
                            tint = MysticGoldAccent,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }

        // Kelyra 5-Pillars Discovery Filter
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (isId) "Kategori Wangsit & Dimensi:" else "Oracle Dimensions:",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = MysticGoldAccent
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // "Semua" Chip
                    item {
                        Surface(
                            onClick = { selectedPillarFilter = null },
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedPillarFilter == null) MysticPurpleDeep else MysticalSurfaceLight,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selectedPillarFilter == null) MysticGoldAccent else MysticalCardBorder
                            )
                        ) {
                            Text(
                                text = if (isId) "Semua Sesepuh" else "All Guides",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selectedPillarFilter == null) TextCream else TextMuted,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }

                    // 5 Avatar Pillar Chips
                    items(KelyraPillar.values()) { pillar ->
                        val isSelected = selectedPillarFilter == pillar
                        Surface(
                            onClick = { selectedPillarFilter = if (isSelected) null else pillar },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) pillar.color.copy(alpha = 0.35f) else MysticalSurfaceLight,
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (isSelected) pillar.color else MysticalCardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = pillar.icon,
                                    contentDescription = null,
                                    tint = pillar.color,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = pillar.title,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) TextCream else TextMuted
                                )
                            }
                        }
                    }
                }
            }
        }

        // Section Title: Paranormals
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = KelyraStrings.t("paranormals", language),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${dukuns.size} Karakter",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextMuted
                )
            }
        }

        // List of Paranormals (Filtered or All)
        items(filteredDukuns) { dukun ->
            DukunCard(
                dukun = dukun,
                language = language,
                onClick = { onDukunSelected(dukun) }
            )
        }

        // Crystal Refill Store Teaser Banner
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(16.dp))
                    .clickable { onWalletClick() }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(MysticPurplePrimary.copy(alpha = 0.2f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Diamond,
                            contentDescription = null,
                            tint = MysticPurpleLight,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = KelyraStrings.t("need_crystals", language),
                            style = MaterialTheme.typography.titleMedium,
                            color = TextCream,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = KelyraStrings.t("topup_claim", language),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }

                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Dompet",
                        tint = TextMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun DukunCard(
    dukun: Dukun,
    language: String,
    onClick: () -> Unit
) {
    val isId = language == "id"
    val localizedHost = KelyraStrings.getDukunHost(dukun.dukunId, language)
    val localizedTest = KelyraStrings.getDukunTest(dukun.dukunId, language)
    val localizedGreet = KelyraStrings.getDukunGreet(dukun.dukunId, language)
    val localizedDesc = KelyraStrings.getDukunDesc(dukun.dukunId, language)
    val localizedGets = KelyraStrings.getDukunGets(dukun.dukunId, language)

    val ringColor = try {
        Color(android.graphics.Color.parseColor(dukun.ring))
    } catch (e: Exception) {
        MysticPurplePrimary
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MysticalCardBorder, RoundedCornerShape(20.dp))
            .clickable { onClick() }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header Row: Avatar, Host, Test, Cost
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Paranormal Avatar with colored aura ring
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .border(2.dp, ringColor, CircleShape)
                        .background(MysticalSurfaceLight),
                    contentAlignment = Alignment.Center
                ) {
                    AsyncImage(
                        model = dukun.img,
                        contentDescription = localizedHost,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    val localizedCulture = KelyraStrings.getDukunCulture(dukun.dukunId, language).ifBlank { dukun.culture }
                    if (localizedCulture.isNotBlank()) {
                        Text(
                            text = localizedCulture.uppercase(),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticGoldAccent,
                            letterSpacing = 0.5.sp
                        )
                    }
                    Text(
                        text = localizedHost,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextCream,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = localizedTest,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ringColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                // Cost Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(12.dp))
                        .background(MysticalSurfaceLight)
                        .border(1.dp, ringColor.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.ConfirmationNumber,
                            contentDescription = null,
                            tint = MysticGoldAccent,
                            modifier = Modifier.size(13.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "${dukun.costN} ${if (isId) "Tiket" else if (language == "zh") "张辟邪符" else if (language == "hi") "टिकट" else "Ticket"}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextCream
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Greeting Quote
            Text(
                text = "\"$localizedGreet\"",
                style = MaterialTheme.typography.bodyMedium,
                color = TextMuted,
                fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Description
            Text(
                text = localizedDesc,
                style = MaterialTheme.typography.bodySmall,
                color = TextCream.copy(alpha = 0.85f)
            )

            if (localizedGets.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                localizedGets.take(2).forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = ringColor,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = item,
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Launch Action Pill
            Button(
                onClick = onClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MysticPurpleDeep
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = when (language.lowercase().take(2)) {
                        "zh" -> "开启灵视占卜 • $localizedHost"
                        "hi" -> "साधना प्रारंभ करें • $localizedHost"
                        "en" -> "Begin Ritual with $localizedHost"
                        else -> "Mulai Ritual Bersama $localizedHost"
                    },
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextCream
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

