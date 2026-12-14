package com.example.kelyra.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusEvent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kelyra.R
import com.example.kelyra.data.astrology.KelyraDeterministicKnowledgeEngine
import com.example.kelyra.data.astrology.PrimaryDeterministicReading
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.data.model.ChatMessage
import com.example.kelyra.data.model.Consultation
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.User
import com.example.kelyra.data.model.formatFullReadingManuscript
import androidx.compose.runtime.saveable.rememberSaveable
import com.example.kelyra.ui.reveal.BabakPengakuanOverlay
import com.example.kelyra.ui.reveal.RencanaPengakuan
import com.example.kelyra.ui.components.FortuneCardDialog
import com.example.kelyra.ui.components.ShareResultDialog
import com.example.kelyra.ui.components.Stage3EnvelopeHeaderCard
import com.example.kelyra.ui.components.BedahDiaPintuPalsuCard
import com.example.kelyra.ui.components.Stage3KartuBagikanCard
import com.example.kelyra.ui.components.Stage3PesanPenutupCard
import com.example.kelyra.ui.components.ArunaResultView
import com.example.kelyra.ui.components.BomiResultView
import com.example.kelyra.ui.components.HoshiResultView
import com.example.kelyra.ui.components.ZahraResultView
import com.example.kelyra.ui.components.AmanziResultView
import com.example.kelyra.ui.components.SiriusResultView
import com.example.kelyra.ui.components.LianResultView
import com.example.kelyra.ui.theme.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ConsultScreen(
    dukun: Dukun,
    user: User?,
    consultation: Consultation?,
    chatMessages: List<ChatMessage>,
    onBack: () -> Unit,
    onStartRitual: (String, String, String, String, String, String) -> Unit,
    onSendMessage: (String) -> Unit,
    isSendingReply: Boolean = false,
    onUnlockChat: (String) -> Unit = {},
    onNewReading: () -> Unit,
    onShareResult: (String) -> Unit = {},
    isShareClaimedThisMonth: Boolean = false,
    isFortuneCardEnabled: Boolean = false,
    // Susulan 2026-09-06 -- Babak Pengakuan. Bawaannya false supaya layar ini
    // berperilaku persis seperti sebelumnya kalau pemanggil tidak mengirimnya.
    bacaanBaru: Boolean = false,
    onPengakuanSelesai: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val language = user?.language ?: "id"
    val isId = language == "id"

    val localizedHost = KelyraStrings.getDukunHost(dukun.dukunId, language)
    val localizedTest = KelyraStrings.getDukunTest(dukun.dukunId, language)
    val localizedGets = KelyraStrings.getDukunGets(dukun.dukunId, language).ifEmpty { dukun.gets }
    val localizedNotGets = KelyraStrings.getDukunNotGets(dukun.dukunId, language).ifEmpty { dukun.notGets }
    val localizedPremiumTeaser = KelyraStrings.getDukunPremiumTeaser(dukun.dukunId, language).ifBlank { dukun.premiumTeaser }
    val localizedCulture = KelyraStrings.getDukunCulture(dukun.dukunId, language).ifBlank { dukun.culture }

    val ringColor = try {
        Color(android.graphics.Color.parseColor(dukun.ring))
    } catch (e: Exception) {
        KelyraElectricViolet
    }

    var selectedDay by remember { mutableStateOf("15") }
    var selectedMonth by remember { mutableStateOf("08") }
    var selectedYear by remember { mutableStateOf("1998") }

    // Birth Time (Khusus Mbah Aruna - Tidak Wajib Diisi)
    var selectedBirthHour by remember { mutableStateOf("--") }
    var selectedBirthMinute by remember { mutableStateOf("--") }

    var targetDay by remember { mutableStateOf("22") }
    var targetMonth by remember { mutableStateOf("11") }
    var targetYear by remember { mutableStateOf("1999") }

    // Dropdown Relasi Khusus Master Lian (ID: empu)
    var selectedRelationship by remember { mutableStateOf("Client") }
    val relationshipOptions = listOf(
        "Client",
        "Partner Bisnis / Partner Kerja",
        "Pegawai"
    )

    // Gender (Jenis Kelamin): strictly gender (Laki-laki / Perempuan / Rahasia), NOT sapaan
    var selectedGender by remember { mutableStateOf("Laki-laki") }
    var specificQuestion by remember { mutableStateOf("") }
    var chatInput by remember { mutableStateOf("") }
    var copiedToast by remember { mutableStateOf(false) }
    var showFortuneCardDialog by remember { mutableStateOf(false) }
    var showShareResultDialog by remember { mutableStateOf(false) }
    var showPrimaryDataBreakdown by remember { mutableStateOf(false) }

    // Susulan 2026-09-04 -- status tombol "Buka Gerbang" (FASE 37/TAHAP XIV) dihapus
    // dari sini bersamaan dengan kartunya (lihat doc comment di titik pemakaian lama,
    // dekat BedahDiaPintuPalsuCard) -- fitur dihapus atas permintaan eksplisit pemilik
    // proyek, bukan cuma disembunyikan diam-diam.

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    val chatBringIntoViewRequester = remember { BringIntoViewRequester() }
    val formBringIntoViewRequester = remember { BringIntoViewRequester() }

    // Automatically scroll to the latest message or input when chat messages update
    LaunchedEffect(chatMessages.size) {
        if (chatMessages.isNotEmpty()) {
            delay(100)
            listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
        }
    }

    val days = (1..31).map { it.toString().padStart(2, '0') }
    val months = (1..12).map { it.toString().padStart(2, '0') }
    // Khusus Mbah Aruna (cermin) -- daftar tahun tidak lagi berhenti di 2010. Batas atas
    // dihitung dari tahun berjalan (bukan angka tetap) supaya tidak perlu disunting lagi
    // tiap tahun. Aman menerima kelahiran mendekati masa kini karena mekanisme pelindung
    // anak (FASE 40-an/49, TAHAP XV-XVIII: bentuk_pencegahan Tingkat Anak, ditentukan dari
    // usia saat bacaan dibuat) sudah otomatis berlaku di jalur naskah, bukan digerbangi di
    // sini. Host lain TIDAK disentuh (tetap 1960-2010) -- sesuai permintaan pemilik yang
    // menyebut Aruna secara spesifik.
    val tahunBerjalan = remember { java.util.Calendar.getInstance().get(java.util.Calendar.YEAR) }
    val years = if (dukun.dukunId == "cermin") {
        (1960..tahunBerjalan).reversed().map { it.toString() }
    } else {
        (1960..2010).reversed().map { it.toString() }
    }

    // Pulsing glow animation for visual stage
    val infiniteTransition = rememberInfiniteTransition(label = "mysticGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowPulse"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
            .imePadding()
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp)
        ) {
        // TOP NAV BAR
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onBack()
                    },
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MysticalSurface)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Kembali",
                        tint = KelyraWarmCream
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = localizedHost.uppercase(),
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraWarmCream,
                            fontWeight = FontWeight.Black
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(KelyraPlumPurple.copy(alpha = 0.8f))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = "SESEPUH",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = KelyraGoldenYellow
                            )
                        }
                    }
                    Text(
                        text = dukun.title.ifBlank { localizedTest },
                        style = MaterialTheme.typography.bodySmall,
                        color = ringColor,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                // Balance Quick View Badge
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(20.dp))
                        .background(MysticalSurfaceLight)
                        .border(1.dp, KelyraElectricViolet.copy(alpha = 0.4f), RoundedCornerShape(20.dp))
                        .padding(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(text = "🎟️ ${user?.tickets ?: 0}", fontSize = 11.sp, color = KelyraMint, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "💎 ${user?.crystals ?: 0}", fontSize = 11.sp, color = KelyraGoldenYellow, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // =========================================================================
        // 1. VISUAL CHARACTER SHOWCASE (Uploaded Character Avatar Stage)
        // =========================================================================
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(
                        1.5.dp,
                        Brush.linearGradient(
                            listOf(
                                KelyraElectricViolet.copy(alpha = 0.8f),
                                KelyraPlumPurple,
                                KelyraGoldenYellow.copy(alpha = 0.5f)
                            )
                        ),
                        RoundedCornerShape(24.dp)
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp)
                ) {
                    // Header Tag
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "✦ PANDUAN BATIN RESMI ✦",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            color = KelyraGoldenYellow
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(KelyraCoralPink.copy(alpha = 0.2f))
                                .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = dukun.title.ifBlank { "SESEPUH UTAMA" }.uppercase(),
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Bold,
                                color = KelyraCoralPink
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Character Avatar & Lore
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Visual Character Portrait
                        Box(
                            modifier = Modifier
                                .size(100.dp)
                                .shadow(16.dp, CircleShape, spotColor = ringColor)
                                .clip(CircleShape)
                                .border(2.5.dp, ringColor.copy(alpha = glowAlpha), CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(KelyraElectricViolet.copy(alpha = 0.4f), Color(0xFF140A24))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            AsyncImage(
                                model = dukun.img,
                                contentDescription = dukun.host,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        // Character Info & Motto
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = localizedHost,
                                style = MaterialTheme.typography.titleLarge,
                                color = KelyraWarmCream,
                                fontWeight = FontWeight.Black
                            )
                            Text(
                                text = "Tes: $localizedTest",
                                fontSize = 11.sp,
                                color = KelyraGoldenYellow,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "“${dukun.motto.ifBlank { "Setiap pola punya cerita, dan setiap cerita punya jalan." }}”",
                                fontSize = 11.sp,
                                fontStyle = FontStyle.Italic,
                                color = KelyraWarmCream.copy(alpha = 0.85f),
                                lineHeight = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Character Traits & Aura Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CharacterChip(icon = "✨", label = dukun.energy.ifBlank { "Energi Tenang" }, color = KelyraMint, modifier = Modifier.weight(1f))
                        CharacterChip(icon = "👁️", label = dukun.trait.ifBlank { "Bijak & Waspada" }, color = KelyraElectricViolet, modifier = Modifier.weight(1f))
                        CharacterChip(icon = "🔮", label = dukun.artifactName.ifBlank { "Pusaka Suci" }, color = KelyraGoldenYellow, modifier = Modifier.weight(1f))
                    }
                }
            }
        }

        // =========================================================================
        // 2. INPUT PHASE: FORM CONSULTATION
        // =========================================================================
        if (consultation == null) {
            item {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(24.dp))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        // Title of the Artifact / Reading Focus
                        Text(
                            text = "🔮 ${dukun.artifactName.ifBlank { "PUSAKA & PENYELARASAN WAKTU" }.uppercase()}",
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraGoldenYellow,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp
                        )
                        Text(
                            text = dukun.artifactDesc.ifBlank { "Menyelaraskan energi hari lahir, pasaran Jawa & jejak kepribadianmu." },
                            fontSize = 11.sp,
                            color = KelyraWarmCream.copy(alpha = 0.75f),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )

                        Spacer(modifier = Modifier.height(16.dp))

                        // User birth date selector
                        Text(
                            text = "📅 ${KelyraStrings.t("birth_label", language)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = KelyraWarmCream,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DropdownSelector(
                                label = if (isId) "Tgl" else "Day",
                                value = selectedDay,
                                options = days,
                                onSelect = { selectedDay = it },
                                modifier = Modifier.weight(1f)
                            )
                            DropdownSelector(
                                label = if (isId) "Bln" else "Month",
                                value = selectedMonth,
                                options = months,
                                onSelect = { selectedMonth = it },
                                modifier = Modifier.weight(1f)
                            )
                            DropdownSelector(
                                label = if (isId) "Thn" else "Year",
                                value = selectedYear,
                                options = years,
                                onSelect = { selectedYear = it },
                                modifier = Modifier.weight(1.3f)
                            )
                        }

                        // Jam Lahir (Khusus Mbah Aruna & Nanna Sirius - Tidak Wajib Diisi)
                        if (dukun.dukunId == "cermin" || dukun.dukunId == "saudagar") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "⏰ ${KelyraStrings.t("birth_time_label", language)}",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = KelyraGoldenYellow,
                                    fontWeight = FontWeight.Bold
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = KelyraPlumPurple.copy(alpha = 0.5f),
                                    border = BorderStroke(1.dp, KelyraGoldenYellow.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = if (isId) "TIDAK WAJIB" else "OPTIONAL",
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraGoldenYellow,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = KelyraStrings.t("birth_time_hint", language),
                                fontSize = 11.sp,
                                color = KelyraWarmCream.copy(alpha = 0.7f),
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val hourOptions = listOf(if (isId) "-- (Tidak Tahu)" else "-- (Unknown)") + (0..23).map { it.toString().padStart(2, '0') }
                                DropdownSelector(
                                    label = if (isId) "Jam (00-23)" else "Hour",
                                    value = if (selectedBirthHour == "--") (if (isId) "-- (Tidak Tahu)" else "-- (Unknown)") else selectedBirthHour,
                                    options = hourOptions,
                                    onSelect = { selectedBirthHour = if (it.startsWith("--")) "--" else it },
                                    modifier = Modifier.weight(1.3f)
                                )
                                DropdownSelector(
                                    label = if (isId) "Menit" else "Minute",
                                    value = if (selectedBirthMinute == "--") "--" else selectedBirthMinute,
                                    options = listOf("--", "00", "15", "30", "45"),
                                    onSelect = { selectedBirthMinute = it },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        // Target birth date selector if test needs target
                        if (dukun.needsTarget) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "🎯 ${KelyraStrings.t("target_birth_label", language)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = ringColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                DropdownSelector(
                                    label = if (isId) "Tgl" else "Day",
                                    value = targetDay,
                                    options = days,
                                    onSelect = { targetDay = it },
                                    modifier = Modifier.weight(1f)
                                )
                                DropdownSelector(
                                    label = if (isId) "Bln" else "Month",
                                    value = targetMonth,
                                    options = months,
                                    onSelect = { targetMonth = it },
                                    modifier = Modifier.weight(1f)
                                )
                                DropdownSelector(
                                    label = if (isId) "Thn" else "Year",
                                    value = targetYear,
                                    options = years,
                                    onSelect = { targetYear = it },
                                    modifier = Modifier.weight(1.3f)
                                )
                            }
                        }

                        // Dropdown Relasi Khusus Master Lian (Client, Partner Bisnis / Partner Kerja, Pegawai)
                        if (dukun.dukunId == "empu") {
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "🤝 ${if (isId) "Jenis Hubungan / Relasi Kemitraan" else "Partnership Relationship Type"}",
                                style = MaterialTheme.typography.titleSmall,
                                color = KelyraGoldenYellow,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.align(Alignment.Start)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            DropdownSelector(
                                label = if (isId) "Pilih Jenis Relasi" else "Select Relationship",
                                value = selectedRelationship,
                                options = relationshipOptions,
                                onSelect = { selectedRelationship = it },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Strictly Gender (Jenis Kelamin) Selector
                        Text(
                            text = "👤 ${KelyraStrings.t("gender_label", language)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = KelyraWarmCream,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val genderOptions = listOf(
                                "Laki-laki" to "👨 Laki-laki",
                                "Perempuan" to "👩 Perempuan",
                                "Rahasia" to "🔒 Rahasia"
                            )
                            genderOptions.forEach { (code, label) ->
                                val isSelected = selectedGender == code
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) KelyraElectricViolet else MysticalSurfaceLight)
                                        .border(
                                            1.dp,
                                            if (isSelected) KelyraGoldenYellow else MysticalCardBorder,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { selectedGender = code }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSelected) KelyraWarmCream else KelyraWarmCream.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // Optional Specific Question
                        Text(
                            text = "🕯️ ${KelyraStrings.t("question_optional", language)}",
                            style = MaterialTheme.typography.titleSmall,
                            color = KelyraWarmCream,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = specificQuestion,
                            onValueChange = { specificQuestion = it },
                            placeholder = {
                                Text(
                                    text = "Misal: Pola kepribadianku saat menghadapi keputusan besar...",
                                    fontSize = 12.sp,
                                    color = TextMuted
                                )
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(
                                color = TextPureWhite,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = TextPureWhite,
                                unfocusedTextColor = TextPureWhite,
                                focusedContainerColor = InputContainerFocusedColor,
                                unfocusedContainerColor = InputContainerColor,
                                focusedBorderColor = KelyraGoldenYellow,
                                unfocusedBorderColor = KelyraElectricViolet.copy(alpha = 0.5f),
                                cursorColor = KelyraGoldenYellow
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .bringIntoViewRequester(formBringIntoViewRequester)
                                .onFocusEvent { focusState ->
                                    if (focusState.isFocused) {
                                        coroutineScope.launch {
                                            delay(250)
                                            formBringIntoViewRequester.bringIntoView()
                                        }
                                    }
                                },
                            minLines = 2
                        )

                        if (localizedGets.isNotEmpty() || localizedNotGets.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = MysticalSurfaceLight.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(14.dp))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    if (localizedGets.isNotEmpty()) {
                                        Text(
                                            text = if (isId) "✦ Yang Akan Kamu Dapatkan:" else "✦ What You Will Receive:",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = KelyraGoldenYellow
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        localizedGets.forEach { item ->
                                            Row(
                                                modifier = Modifier.padding(vertical = 2.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(text = "✓", fontSize = 11.sp, color = KelyraMint, fontWeight = FontWeight.Bold)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = item, fontSize = 11.sp, color = KelyraWarmCream.copy(alpha = 0.9f))
                                            }
                                        }
                                    }

                                    if (localizedNotGets.isNotEmpty()) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = if (isId) "⚠️ Bukan Ditujukan Untuk:" else "⚠️ Not Intended For:",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = KelyraCoralPink
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        localizedNotGets.forEach { item ->
                                            Row(
                                                modifier = Modifier.padding(vertical = 1.dp),
                                                verticalAlignment = Alignment.Top
                                            ) {
                                                Text(text = "✕", fontSize = 10.sp, color = KelyraCoralPink)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = item, fontSize = 10.sp, color = TextMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        // Launch Ritual Button
                        Button(
                            onClick = {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                val birth = "$selectedYear-$selectedMonth-$selectedDay"
                                val target = if (dukun.needsTarget) "$targetYear-$targetMonth-$targetDay" else ""
                                val birthTime = if ((dukun.dukunId == "cermin" || dukun.dukunId == "saudagar") && selectedBirthHour != "--") {
                                    "$selectedBirthHour:${if (selectedBirthMinute != "--") selectedBirthMinute else "00"}"
                                } else ""
                                val relationshipParam = if (dukun.dukunId == "empu") selectedRelationship else ""
                                onStartRitual(birth, target, selectedGender, specificQuestion, birthTime, relationshipParam)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                            contentPadding = PaddingValues(),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(54.dp)
                                .shadow(12.dp, RoundedCornerShape(16.dp), spotColor = KelyraElectricViolet)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(KelyraPlumPurple, KelyraElectricViolet, KelyraCoralPink)
                                    ),
                                    RoundedCornerShape(16.dp)
                                )
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "🔮", fontSize = 18.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${KelyraStrings.t("begin_ritual", language)} (${dukun.costN} Tiket)",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Black,
                                    color = KelyraWarmCream
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = KelyraStrings.t("privacy_note", language),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // =========================================================================
        // 3. RESULT PHASE: STAGE 3 CHARACTER PROFILE & ENVELOPE OUTPUT
        // =========================================================================
        if (consultation != null) {
            val result = consultation.result
            val envelope = result.envelope

            if (envelope != null) {
                // 1. Master Envelope Header Card (Gelar, Sapaan Pembuka, Wangsit Utama)
                item {
                    Stage3EnvelopeHeaderCard(
                        envelope = envelope,
                        dukun = dukun,
                        birthDate = consultation.birthDate,
                        targetBirthDate = consultation.targetBirthDate,
                        isFortuneCardEnabled = isFortuneCardEnabled,
                        onOpenFortuneCard = { showFortuneCardDialog = true },
                        onOpenShare = { showShareResultDialog = true },
                        isShareClaimed = isShareClaimedThisMonth
                    )
                }

                // 2. Character-Specific Stage 3 Body
                when (dukun.dukunId) {
                    "cermin" -> {
                        result.arunaBody?.let { body ->
                            item { ArunaResultView(body = body) }
                        }
                    }
                    "comblang" -> {
                        result.bomiBody?.let { body ->
                            item { BomiResultView(body = body) }
                        }
                    }
                    "sinyal" -> {
                        result.hoshiBody?.let { body ->
                            item { HoshiResultView(body = body) }
                        }
                    }
                    "tabib" -> {
                        result.zahraBody?.let { body ->
                            item { ZahraResultView(body = body) }
                        }
                    }
                    "pimpinan" -> {
                        result.amanziBody?.let { body ->
                            item { AmanziResultView(body = body) }
                        }
                    }
                    "saudagar" -> {
                        result.siriusBody?.let { body ->
                            item { SiriusResultView(body = body) }
                        }
                    }
                    "empu" -> {
                        result.lianBody?.let { body ->
                            item { LianResultView(body = body) }
                        }
                    }
                }

                // Susulan 2026-09-04 -- BUG/keluhan NYATA dari pemilik proyek: "ada menu
                // aneh yg meminta 8 kristal setelah hasil keluar, menu ini saya tidak tau
                // sama sekali untuk apa... 8 kristal terlalu mahal." Diperiksa: kartu ini
                // tidak pernah punya penjelasan tetap apa pun (murni mengandalkan teks
                // penggoda tulisan AI, harganya sendiri dipilih AI per bacaan dari
                // {5,8,12}) -- pemilik proyek memilih menghapus fiturnya sepenuhnya
                // (bukan menambah penjelasan) setelah diberi pilihan eksplisit. Kartu UI
                // dihapus di sini; jalur pembelanjaan kristalnya (bukaGerbangTerkunci) ikut
                // dihapus di MainViewModel/KelyraRepository -- lihat doc comment di sana.
                // SENGAJA TIDAK menyentuh instruksi "GERBANG TERKUNCI"/skema JSON di prompt
                // Tahap 3 (7 host) -- AI akan tetap menghasilkan field ini per bacaan, tapi
                // sekarang genuinely tidak pernah dibaca/ditampilkan/bisa dibeli siapa pun.
                // Menghapusnya dari prompt raksasa 7 host berisiko jauh lebih besar
                // (berpotensi merusak skema JSON semua host) daripada manfaatnya (sedikit
                // token terbuang) -- dicatat jujur sebagai keputusan sengaja, bukan
                // "dihapus total" yang menyesatkan. Kalau pemilik proyek nanti juga ingin
                // itu disapu bersih dari prompt, itu pekerjaan terpisah yang lebih besar.

                // 2.6. FASE 39 (TAHAP XIV) — Bedah Dia, pintu palsu. Host pertama SENGAJA
                // hanya sinyal, dan hanya utk bacaan 2 orang (targetBirthDate terisi) --
                // "Bedah Dia (2 orang)" tidak masuk akal utk bacaan 1 orang.
                val userIdUntukBedahDia = user?.id
                if (dukun.dukunId == "sinyal" && consultation.targetBirthDate.isNotBlank() && userIdUntukBedahDia != null) {
                    item {
                        BedahDiaPintuPalsuCard(userId = userIdUntukBedahDia)
                    }
                }

                // 3. Kartu Bagikan Estetik (POV "Aku..." under 20 words)
                if (envelope.kartuBagikan != null) {
                    item {
                        Stage3KartuBagikanCard(
                            kartu = envelope.kartuBagikan,
                            dukun = dukun,
                            onShare = { showShareResultDialog = true }
                        )
                    }
                }

                // 4. Pesan Penutup & Maklumat Tetap Refleksi Batin
                item {
                    Stage3PesanPenutupCard(
                        pesanPenutup = envelope.pesanPenutup,
                        maklumatTetap = envelope.maklumatTetap,
                        hostName = localizedHost
                    )
                }
            } else {
                // Fallback rendering for standard/legacy outputs
                item {
                    Card(
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.5.dp,
                                Brush.horizontalGradient(
                                    listOf(KelyraGoldenYellow, KelyraElectricViolet, KelyraCoralPink)
                                ),
                                RoundedCornerShape(24.dp)
                            )
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text(
                                text = result.title,
                                style = MaterialTheme.typography.headlineMedium,
                                color = KelyraWarmCream,
                                fontWeight = FontWeight.Black
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = result.summary,
                                style = MaterialTheme.typography.bodyLarge,
                                color = KelyraWarmCream.copy(alpha = 0.9f),
                                lineHeight = 22.sp
                            )
                        }
                    }
                }

                if (result.think.isNotBlank()) {
                    item {
                        ReadingCardSection(
                            title = "🧠 " + KelyraStrings.t("think", language),
                            content = result.think,
                            icon = Icons.Default.Psychology,
                            accentColor = KelyraElectricViolet
                        )
                    }
                }

                if (result.interact.isNotBlank()) {
                    item {
                        ReadingCardSection(
                            title = "💬 " + KelyraStrings.t("interact", language),
                            content = result.interact,
                            icon = Icons.Default.People,
                            accentColor = KelyraMint
                        )
                    }
                }

                if (result.conclusion.isNotBlank()) {
                    item {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1135)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                        ) {
                            Column(modifier = Modifier.padding(18.dp)) {
                                Text(
                                    text = "“${result.conclusion}”",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = KelyraWarmCream,
                                    fontStyle = FontStyle.Italic,
                                    lineHeight = 22.sp
                                )
                            }
                        }
                    }
                }
            }

            // Share & New Reading Actions
            item {
                val fullManuscript = remember(dukun, result, consultation.birthDate, consultation.targetBirthDate, consultation.gender) {
                    formatFullReadingManuscript(
                        dukun = dukun,
                        result = result,
                        birthDate = consultation.birthDate,
                        targetBirthDate = consultation.targetBirthDate,
                        gender = consultation.gender
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // 1. Primary Native Share Button (+1 Ticket Bonus)
                    Button(
                        onClick = {
                            onShareResult("Bagikan Naskah")
                            try {
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(Intent.EXTRA_SUBJECT, "Peta Batin & Wangsit Padepokan Kelyra - ${result.title}")
                                    putExtra(Intent.EXTRA_TEXT, fullManuscript)
                                }
                                val shareIntent = Intent.createChooser(sendIntent, if (isId) "Bagikan Seluruh Naskah Ramalan" else "Share Full Fortune Manuscript")
                                context.startActivity(shareIntent)
                            } catch (e: Exception) {
                                showShareResultDialog = true
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                        contentPadding = PaddingValues(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .shadow(8.dp, RoundedCornerShape(14.dp), spotColor = KelyraMint)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF0F766E), Color(0xFF059669), Color(0xFF10B981))
                                ),
                                RoundedCornerShape(14.dp)
                            )
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Share,
                                contentDescription = "Bagikan",
                                tint = Color.White,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(horizontalAlignment = Alignment.Start) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (isId) "Bagikan Seluruh Naskah Ramalan" else "Share Full Fortune Manuscript",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(
                                                if (isShareClaimedThisMonth) Color.Black.copy(alpha = 0.4f) else KelyraGoldenYellow
                                            )
                                            .padding(horizontal = 5.dp, vertical = 1.dp)
                                    ) {
                                        Text(
                                            text = if (isShareClaimedThisMonth) "1x/Bln" else "+1 TIKET",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Black,
                                            color = if (isShareClaimedThisMonth) KelyraWarmCream else Color.Black
                                        )
                                    }
                                }
                                Text(
                                    text = if (isShareClaimedThisMonth) "Kirim seluruh naskah ke aplikasi & media sosial" else "Klaim bonus 1 tiket bulanan dengan membagikan seluruh naskah",
                                    fontSize = 10.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    // 2. Secondary Actions (Conditional Fortune Card based on isFortuneCardEnabled)
                    if (isFortuneCardEnabled) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { showFortuneCardDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                contentPadding = PaddingValues(),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(46.dp)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(KelyraPlumPurple, KelyraElectricViolet, KelyraGoldenYellow)
                                        ),
                                        RoundedCornerShape(12.dp)
                                    )
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(text = "🎴", fontSize = 14.sp)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Gambar Kartu Estetik",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraWarmCream
                                    )
                                }
                            }

                            OutlinedButton(
                                onClick = { showShareResultDialog = true },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = KelyraMint),
                                border = BorderStroke(1.dp, KelyraMint.copy(alpha = 0.7f)),
                                modifier = Modifier
                                    .weight(0.8f)
                                    .height(46.dp)
                            ) {
                                Text(
                                    text = "Pratinjau Teks",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        // Single full-width manuscript preview button when fortune card is OFF
                        OutlinedButton(
                            onClick = { showShareResultDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = KelyraMint),
                            border = BorderStroke(1.dp, KelyraMint.copy(alpha = 0.7f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(text = "📜", fontSize = 14.sp)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Pratinjau & Salin Naskah Lengkap",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    // 3. Copy Entire Manuscript & New Reading
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Naskah Ramalan Kelyra", fullManuscript))
                                copiedToast = true
                                onShareResult("Salin Seluruh Naskah")
                                Toast.makeText(context, "Seluruh naskah ramalan berhasil disalin!", Toast.LENGTH_SHORT).show()
                            },
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (copiedToast) KelyraMint.copy(alpha = 0.15f) else Color.Transparent,
                                contentColor = if (copiedToast) KelyraMint else KelyraGoldenYellow
                            ),
                            border = BorderStroke(
                                1.dp,
                                if (copiedToast) KelyraMint else KelyraGoldenYellow.copy(alpha = 0.8f)
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1.2f)
                        ) {
                            Icon(
                                imageVector = if (copiedToast) Icons.Default.CheckCircle else Icons.Default.ContentCopy,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (copiedToast) "Seluruh Naskah Disalin!" else "Salin Seluruh Naskah",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Button(
                            onClick = onNewReading,
                            colors = ButtonDefaults.buttonColors(containerColor = MysticalSurfaceLight),
                            border = BorderStroke(1.dp, MysticalCardBorder),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(0.8f)
                        ) {
                            Text(text = if (isId) "Ritual Baru" else "New Reading", fontWeight = FontWeight.Bold, color = KelyraWarmCream, fontSize = 12.sp)
                        }
                    }
                }
            }

            // =========================================================================
            // 4. MENU LANJUTKAN CHAT: TARIF TERKUNCI (1 TIKET = 3 PERTANYAAN & JAWABAN)
            // =========================================================================
            item {
                Spacer(modifier = Modifier.height(10.dp))
                val remainingQ = consultation.remainingQuestions
                val isUnlocked = remainingQ > 0
                val userTickets = user?.tickets ?: 0

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            if (isUnlocked)
                                Brush.linearGradient(listOf(KelyraMint.copy(alpha = 0.8f), KelyraElectricViolet))
                            else
                                Brush.linearGradient(listOf(KelyraGoldenYellow.copy(alpha = 0.8f), KelyraCoralPink.copy(alpha = 0.6f))),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isUnlocked) "💬" else "🔒",
                                    fontSize = 20.sp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(
                                        text = if (isId) "Lanjutkan Chat Spiritual" else "Continue Spiritual Chat",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPureWhite,
                                        fontWeight = FontWeight.Black
                                    )
                                    Text(
                                        text = if (isId) "Tarif Tetap: 1 Tiket = 3 Pertanyaan" else "Fixed Rate: 1 Ticket = 3 Questions",
                                        fontSize = 11.sp,
                                        color = KelyraGoldenYellow,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            // Quota Indicator Pill
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(
                                        if (isUnlocked) KelyraMint.copy(alpha = 0.2f) else KelyraPlumPurple.copy(alpha = 0.6f)
                                    )
                                    .border(
                                        1.dp,
                                        if (isUnlocked) KelyraMint else KelyraCoralPink.copy(alpha = 0.8f),
                                        RoundedCornerShape(20.dp)
                                    )
                                    .padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Text(
                                    text = if (isUnlocked) "✨ $remainingQ / 3 Tanya" else "🔒 Terkunci",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isUnlocked) KelyraMint else KelyraWarmCream
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isUnlocked) {
                            // Active Session HUD
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MysticalSurfaceLight)
                                    .border(1.dp, KelyraMint.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                    .padding(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isId) "Sesi Aktif Bersama $localizedHost" else "Active Session with $localizedHost",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraMint
                                    )
                                    Text(
                                        text = "$remainingQ pertanyaan tersisa",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KelyraWarmCream
                                    )
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                // Visual progress bar for 3 questions
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (step in 1..3) {
                                        val isFilled = step <= remainingQ
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(if (isFilled) KelyraMint else Color.Gray.copy(alpha = 0.3f))
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isId) "ℹ️ Sesi akan otomatis terkunci kembali setelah 3 pertanyaan selesai." else "ℹ️ Chat will automatically lock again after 3 questions are completed.",
                                    fontSize = 10.sp,
                                    color = TextMuted
                                )
                            }
                        } else {
                            // Locked State: Prominent Unlock Action
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF1B0C2E))
                                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.4f), RoundedCornerShape(14.dp))
                                    .padding(14.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    text = if (isId) 
                                        "Ingin menanyakan tafsir lebih dalam? Buka kunci obrolan untuk bertanya 3 pertanyaan sepuasnya kepada $localizedHost." 
                                    else 
                                        "Want deeper spiritual insights? Unlock chat to ask 3 tailored questions to $localizedHost.",
                                    fontSize = 12.sp,
                                    color = TextCream,
                                    textAlign = TextAlign.Center,
                                    lineHeight = 17.sp
                                )

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = {
                                        onUnlockChat(consultation.id)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent),
                                    contentPadding = PaddingValues(0.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(KelyraPlumPurple, KelyraElectricViolet, KelyraPlumPurple)
                                            )
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Text(text = "🎟️", fontSize = 16.sp)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = if (isId) "Buka Kunci Chat (1 Tiket = 3 Tanya)" else "Unlock Chat (1 Ticket = 3 Questions)",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            color = KelyraGoldenYellow
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = if (isId) "Saldo Tiketmu: $userTickets Tiket" else "Your Ticket Balance: $userTickets Tickets",
                                    fontSize = 10.sp,
                                    color = if (userTickets > 0) KelyraMint else KelyraCoralPink,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Quick Prompt Chips
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(
                        if (isId) "Apa akar masalah batin saya?" else "What is my core root issue?",
                        if (isId) "Bagaimana solusinya, Sesepuh?" else "What is the path of solution?",
                        if (isId) "Saya bersedia jalani Tirakat 66 Hari" else "I am ready for the 66-day ritual"
                    ).forEach { chip ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MysticalSurfaceLight)
                                .border(1.dp, MysticalCardBorder, RoundedCornerShape(10.dp))
                                .clickable {
                                    chatInput = chip
                                    coroutineScope.launch {
                                        delay(150)
                                        chatBringIntoViewRequester.bringIntoView()
                                        listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
                                    }
                                }
                                .padding(8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chip,
                                fontSize = 10.sp,
                                color = KelyraWarmCream.copy(alpha = 0.85f),
                                textAlign = TextAlign.Center,
                                lineHeight = 13.sp
                            )
                        }
                    }
                }
            }

            // Chat Messages List
            if (chatMessages.isNotEmpty()) {
                items(chatMessages) { msg ->
                    ChatBubble(message = msg, dukunHost = localizedHost)
                }
            }

            // Chat Input Bar with Question Quota HUD
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val remainingQ = consultation.remainingQuestions
                    val placeholderText = if (remainingQ > 0) {
                        if (isId) "Ketik pertanyaan ($remainingQ kuota tersisa)..." else "Ask a question ($remainingQ left)..."
                    } else {
                        if (isId) "Ketik pertanyaan (Otomatis gunakan 1 tiket = 3 tanya)..." else "Ask question (Uses 1 ticket = 3 Q&A)..."
                    }

                    OutlinedTextField(
                        value = chatInput,
                        onValueChange = {
                            chatInput = it
                            coroutineScope.launch {
                                chatBringIntoViewRequester.bringIntoView()
                            }
                        },
                        placeholder = {
                            Text(
                                text = placeholderText,
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        },
                        textStyle = androidx.compose.ui.text.TextStyle(
                            color = TextPureWhite,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = TextPureWhite,
                            unfocusedTextColor = TextPureWhite,
                            focusedContainerColor = InputContainerFocusedColor,
                            unfocusedContainerColor = InputContainerColor,
                            focusedBorderColor = KelyraGoldenYellow,
                            unfocusedBorderColor = KelyraElectricViolet.copy(alpha = 0.5f),
                            cursorColor = KelyraGoldenYellow
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .weight(1f)
                            .bringIntoViewRequester(chatBringIntoViewRequester)
                            .onFocusEvent { focusState ->
                                if (focusState.isFocused) {
                                    coroutineScope.launch {
                                        delay(250)
                                        chatBringIntoViewRequester.bringIntoView()
                                        listState.animateScrollToItem(listState.layoutInfo.totalItemsCount.coerceAtLeast(1) - 1)
                                    }
                                }
                            }
                    )

                    Spacer(modifier = Modifier.width(8.dp))

                    // Susulan 2026-09-04 -- BUG NYATA dilaporkan: "klik kirim, tidak ada
                    // reaksi apa apa... langsung habiskan 3 kesempatan karena tidak ada
                    // pertanda pertanyaan terkirim." Rantai jaringannya sendiri sudah
                    // async sejak awal (lihat doc comment MainViewModel.sendFollowupMessage)
                    // -- yang hilang murni sinyal visual. enabled=false + spinner di sini
                    // MENGGANTIKAN ikon kirim selama balasan AI masih diproses, dan guard
                    // di dalam onClick (selain guard di ViewModel) mencegah tekan
                    // berkali-kali sebelum recomposition sempat menonaktifkan tombolnya.
                    IconButton(
                        onClick = {
                            if (chatInput.isNotBlank() && !isSendingReply) {
                                keyboardController?.hide()
                                focusManager.clearFocus()
                                onSendMessage(chatInput)
                                chatInput = ""
                            }
                        },
                        enabled = !isSendingReply,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    if (isSendingReply) {
                                        listOf(TextMuted, TextMuted.copy(alpha = 0.6f))
                                    } else {
                                        listOf(KelyraPlumPurple, KelyraElectricViolet)
                                    }
                                )
                            )
                    ) {
                        if (isSendingReply) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = KelyraWarmCream,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Kirim",
                                tint = KelyraWarmCream
                            )
                        }
                    }
                }

                // Susulan 2026-09-04 -- indikator "mengetik..." di bawah kolom input,
                // pertanda jelas balasan sedang ditulis (gimmick yang sama semangatnya
                // dengan mantra loading di startRitual) -- tanpa ini pengguna tidak
                // pernah tahu apakah pesannya benar-benar terkirim sebelum balasannya
                // muncul di daftar chat, yang bisa makan waktu nyata untuk host yang
                // balasannya panjang.
                if (isSendingReply) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            color = KelyraElectricViolet,
                            strokeWidth = 1.5.dp
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isId) "${dukun.host} sedang mengetik balasan..." else "${dukun.host} is typing a reply...",
                            fontSize = 10.sp,
                            color = TextMuted
                        )
                    }
                }
            }

            // Bottom Navigation: Dedicated Back Button
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 80.dp),
                    horizontalArrangement = Arrangement.Center
                ) {
                    OutlinedButton(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onBack()
                        },
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = MysticalSurface,
                            contentColor = KelyraWarmCream
                        ),
                        border = BorderStroke(1.dp, KelyraGoldenYellow.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth(0.9f)
                            .height(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Kembali",
                            tint = KelyraGoldenYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isId) "Kembali ke Pemilihan Sesepuh" else "Back to Host Selection",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = KelyraWarmCream
                        )
                    }
                }
            }
        }
    }

    // Floating Bottom Corner Back Button for instant navigation while viewing results
    if (consultation != null) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MysticalSurface.copy(alpha = 0.95f),
            border = BorderStroke(1.2.dp, KelyraGoldenYellow.copy(alpha = 0.8f)),
            shadowElevation = 10.dp,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(start = 16.dp, bottom = 16.dp)
                .clickable {
                    keyboardController?.hide()
                    focusManager.clearFocus()
                    onBack()
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Kembali",
                    tint = KelyraGoldenYellow,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isId) "Kembali" else "Back",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Black,
                    color = KelyraWarmCream
                )
            }
        }
    }

    if (showFortuneCardDialog && isFortuneCardEnabled && consultation != null) {
        FortuneCardDialog(
            consultation = consultation,
            dukun = dukun,
            currentUser = user,
            onDismiss = { showFortuneCardDialog = false },
            onShareTriggered = { platform ->
                onShareResult(platform)
            }
        )
    }

    if (showShareResultDialog && consultation != null) {
        ShareResultDialog(
            dukun = dukun,
            result = consultation.result,
            isClaimedThisMonth = isShareClaimedThisMonth,
            birthDate = consultation.birthDate,
            targetBirthDate = consultation.targetBirthDate,
            gender = consultation.gender,
            onDismiss = { showShareResultDialog = false },
            onShareTriggered = { platform ->
                onShareResult(platform)
            }
        )
    }

    // Susulan 2026-09-06 -- Babak Pengakuan. Sengaja anak TERAKHIR Box ini supaya
    // menggambar di atas seluruh isi layar. Seluruh keputusan "boleh tampil atau
    // tidak" ada di RencanaPengakuan (murni & teruji, 13 tes) -- di sini cuma
    // dipanggil. langsungKeNaskah == true berarti tidak ada yang digambar sama
    // sekali, jadi jalur lama tetap persis seperti sebelumnya.
    val hasilBacaan = consultation?.result
    if (hasilBacaan != null) {
        val rencana = remember(consultation.id, bacaanBaru) {
            RencanaPengakuan.dari(hasilBacaan, bacaanBaru)
        }
        var pengakuanSelesai by rememberSaveable(consultation.id) { mutableStateOf(false) }
        if (!rencana.langsungKeNaskah && !pengakuanSelesai) {
            BabakPengakuanOverlay(
                rencana = rencana,
                dukun = dukun,
                isId = isId,
                onSelesai = {
                    pengakuanSelesai = true
                    onPengakuanSelesai()
                }
            )
        }
    }
}
}

// -------------------------------------------------------------
// HELPER COMPOSABLES: RPG STAT BAR & CHAT BUBBLE
// -------------------------------------------------------------

@Composable
fun CharacterChip(icon: String, label: String, color: Color, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(color.copy(alpha = 0.15f))
            .border(1.dp, color.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(vertical = 6.dp, horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = icon, fontSize = 11.sp)
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

@Composable
fun RpgStatBar(label: String, value: Float, grade: String, color: Color) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(text = label, fontSize = 11.sp, color = KelyraWarmCream, fontWeight = FontWeight.Medium)
            Text(text = grade, fontSize = 11.sp, color = color, fontWeight = FontWeight.Black)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(Color(0xFF140826))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(value)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(4.dp))
                    .background(
                        Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), color))
                    )
            )
        }
    }
}

@Composable
fun QuestItemRow(step: Int, task: String) {
    var isDone by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (isDone) KelyraMint.copy(alpha = 0.15f) else MysticalSurfaceLight)
            .border(
                1.dp,
                if (isDone) KelyraMint.copy(alpha = 0.5f) else MysticalCardBorder,
                RoundedCornerShape(10.dp)
            )
            .clickable { isDone = !isDone }
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(20.dp)
                .clip(CircleShape)
                .background(if (isDone) KelyraMint else KelyraPlumPurple),
            contentAlignment = Alignment.Center
        ) {
            if (isDone) {
                Icon(imageVector = Icons.Default.Check, contentDescription = null, tint = Color.Black, modifier = Modifier.size(14.dp))
            } else {
                Text(text = "$step", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = task,
            fontSize = 12.sp,
            color = if (isDone) KelyraMint else KelyraWarmCream,
            fontWeight = if (isDone) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun ReadingCardSection(
    title: String,
    content: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    accentColor: Color
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, accentColor.copy(alpha = 0.35f), RoundedCornerShape(18.dp))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = accentColor,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = content,
                style = MaterialTheme.typography.bodyLarge,
                color = KelyraWarmCream,
                lineHeight = 21.sp
            )
        }
    }
}

@Composable
fun ChatBubble(
    message: ChatMessage,
    dukunHost: String
) {
    val isUser = message.role == "user"

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        if (!isUser) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(KelyraPlumPurple)
                    .border(1.dp, KelyraGoldenYellow, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "🔮",
                    fontSize = 16.sp
                )
            }
            Spacer(modifier = Modifier.width(8.dp))
        }

        Box(
            modifier = Modifier
                .widthIn(max = 280.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 4.dp,
                        bottomEnd = if (isUser) 4.dp else 16.dp
                    )
                )
                .background(if (isUser) KelyraPlumPurple else MysticalSurfaceLight)
                .border(
                    1.dp,
                    if (isUser) KelyraElectricViolet.copy(alpha = 0.5f) else MysticalCardBorder,
                    RoundedCornerShape(16.dp)
                )
                .padding(12.dp)
        ) {
            Column {
                if (!isUser) {
                    Text(
                        text = dukunHost,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = KelyraGoldenYellow
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                }
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyMedium,
                    color = KelyraWarmCream
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = message.createdAt,
                    fontSize = 9.sp,
                    color = TextSubtle,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}

@Composable
fun DropdownSelector(
    label: String,
    value: String,
    options: List<String>,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        OutlinedCard(
            shape = RoundedCornerShape(10.dp),
            colors = CardDefaults.outlinedCardColors(containerColor = InputContainerColor),
            border = androidx.compose.foundation.BorderStroke(1.dp, KelyraElectricViolet.copy(alpha = 0.4f)),
            modifier = Modifier
                .fillMaxWidth()
                .clickable { expanded = true }
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "$label: $value",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPureWhite
                )
                Icon(
                    imageVector = Icons.Default.ArrowDropDown,
                    contentDescription = null,
                    tint = KelyraGoldenYellow,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            modifier = Modifier
                .background(MysticalSurfaceLight)
                .border(1.dp, MysticalCardBorder, RoundedCornerShape(8.dp))
                .heightIn(max = 240.dp)
        ) {
            options.forEach { opt ->
                DropdownMenuItem(
                    text = { Text(text = opt, color = TextPureWhite, fontWeight = FontWeight.Medium) },
                    onClick = {
                        onSelect(opt)
                        expanded = false
                    }
                )
            }
        }
    }
}
