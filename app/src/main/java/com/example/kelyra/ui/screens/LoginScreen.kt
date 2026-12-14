package com.example.kelyra.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.ui.components.KelyraCharacterHero
import com.example.kelyra.ui.components.KelyraPillar
import com.example.kelyra.ui.theme.*

/**
 * Susulan 2026-09-04 — logika murni (bukan `@Composable`) diekstrak dari tombol
 * submit form pendaftaran supaya bisa diuji lewat tes JVM biasa, tanpa perlu
 * Compose testing/Robolectric (proyek ini sengaja tidak memilikinya -- lihat
 * "Standing facts" ihwal keterbatasan pengujian UI). Ambang panjang kata sandi
 * (4) WAJIB sama persis dengan pemeriksaan sungguhan di
 * `KelyraRepository.register()` -- kalau salah satu berubah tanpa yang lain,
 * pengguna bisa lolos validasi UI (tombol aktif) tapi tetap ditolak server,
 * atau sebaliknya tombol terkunci padahal server sebenarnya akan menerima.
 */
internal fun registerFormValidPure(
    isRegister: Boolean,
    allAgreed: Boolean,
    password: String,
    confirmPassword: String
): Boolean = !isRegister || (allAgreed && password.length >= 4 && password == confirmPassword)

@Composable
fun LoginScreen(
    language: String,
    isLoading: Boolean = false,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, Boolean) -> Unit,
    onGoogleLogin: () -> Unit = {},
    onLanguageClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showAuthPage by remember { mutableStateOf(false) }
    var showPrivacyPolicy by remember { mutableStateOf(false) }
    var agreedAllFromPolicy by remember { mutableStateOf(false) }

    if (showPrivacyPolicy) {
        PrivacyPolicyScreen(
            language = language,
            onBack = { showPrivacyPolicy = false },
            onAcceptAndReturn = {
                agreedAllFromPolicy = true
                showPrivacyPolicy = false
            },
            modifier = modifier
        )
    } else {
        AnimatedContent(
            targetState = showAuthPage,
            transitionSpec = {
                if (targetState) {
                    (slideInHorizontally { width -> width } + fadeIn()).togetherWith(
                        slideOutHorizontally { width -> -width } + fadeOut()
                    )
                } else {
                    (slideInHorizontally { width -> -width } + fadeIn()).togetherWith(
                        slideOutHorizontally { width -> width } + fadeOut()
                    )
                }
            },
            label = "PageTransition"
        ) { isAuth ->
            if (isAuth) {
                AuthPage(
                    language = language,
                    isLoading = isLoading,
                    agreedAllFromPolicy = agreedAllFromPolicy,
                    onResetPolicyTrigger = { agreedAllFromPolicy = false },
                    onBack = { showAuthPage = false },
                    onLogin = onLogin,
                    onRegister = onRegister,
                    onGoogleLogin = onGoogleLogin,
                    onLanguageClick = onLanguageClick,
                    onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                    modifier = modifier
                )
            } else {
                FrontLandingPage(
                    language = language,
                    onNavigateToAuth = { showAuthPage = true },
                    onOpenPrivacyPolicy = { showPrivacyPolicy = true },
                    onLanguageClick = onLanguageClick,
                    modifier = modifier
                )
            }
        }
    }
}

/**
 * HALAMAN 1: Front Page / Landing Page
 * Berisi copywriting lengkap tentang Kelyra, pengenalan aplikasi, pilar ramalan, dan 1 tombol utama Masuk/Daftar.
 */
@Composable
private fun FrontLandingPage(
    language: String,
    onNavigateToAuth: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    onLanguageClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedPillar by remember { mutableStateOf(KelyraPillar.SELF) }
    var instantWisdom by remember { mutableStateOf<String?>(null) }

    val langOption = KelyraStrings.getLanguageOption(language)
    val isId = language.lowercase().take(2) == "id"

    val fortuneWisdomsId = listOf(
        "\"Bintang dan getaran lahirmu malam ini memancarkan aura kejernihan. Langkah barumu akan membawa rezeki tak terduga.\"",
        "\"Ketenangan hati adalah gerbang dari segala petunjuk batin. Dengarkan nuranimu dalam mengambil keputusan.\"",
        "\"Energi asmara di sekitarmu sedang menghangat. Keterbukaan komunikasi akan mempererat ikatan batin.\"",
        "\"Waktu terbaik menanam benih adalah saat ini. Usaha yang dimulai dengan niat tulus akan berbuah manis.\""
    )

    val fortuneWisdomsEn = listOf(
        "\"Your celestial stars radiate clarity today. A bold new step will unlock unexpected prosperity.\"",
        "\"Inner calm is the gateway to intuition. Listen to your soul when making important life choices.\"",
        "\"Romantic and social harmony is surrounding you. Openhearted conversation will deepen your bonds.\"",
        "\"The best time to plant your dream is now. Endeavors born of genuine passion will flourish.\""
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            contentPadding = PaddingValues(top = 20.dp, bottom = 100.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // TOP BAR: Language Selector Pill & Official Badge
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Subtle badge
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            tint = KelyraGoldenYellow,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "Official Oracle App",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MysticPurpleLight
                        )
                    }

                    // Language Selector
                    Surface(
                        onClick = onLanguageClick,
                        shape = RoundedCornerShape(20.dp),
                        color = MysticalSurface,
                        border = androidx.compose.foundation.BorderStroke(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${langOption.flag} ${langOption.nativeName}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = KelyraGoldenYellow
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = Icons.Default.ArrowDropDown,
                                contentDescription = null,
                                tint = KelyraGoldenYellow,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // HERO: Official Art Card Illustration — already carries the full brand
            // lockup (mascot + "kelyra" wordmark + tagline) baked into the artwork,
            // so it stands alone as the single hero instead of stacking under a
            // second, separately-rendered KelyraMainLogo with the same wordmark.
            item {
                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(
                            1.5.dp,
                            Brush.linearGradient(
                                listOf(
                                    KelyraGoldenYellow,
                                    KelyraElectricViolet,
                                    KelyraGoldenYellow
                                )
                            ),
                            RoundedCornerShape(22.dp)
                        )
                ) {
                    Box(modifier = Modifier.fillMaxWidth()) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = com.example.kelyra.R.drawable.kelyra_banner_art),
                            contentDescription = "Kelyra Game Title Card",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(1.5f)
                                .clip(RoundedCornerShape(22.dp))
                        )

                        // Subtle bottom gradient overlay for harmonious blending
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(60.dp)
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Transparent,
                                            MysticalDarkBg.copy(alpha = 0.75f)
                                        )
                                    )
                                )
                        )
                    }
                }
            }

            // INSTANT WISDOM INTERACTIVE BAR
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    // Interactive Crystal Ball Tap Cue
                    Surface(
                        onClick = {
                            val wisdoms = if (isId) fortuneWisdomsId else fortuneWisdomsEn
                            instantWisdom = wisdoms.random()
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = MysticalSurfaceLight,
                        border = androidx.compose.foundation.BorderStroke(1.dp, KelyraElectricViolet.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = KelyraGoldenYellow,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = KelyraStrings.t("instant_wisdom_ball", language),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TextCream
                            )
                        }
                    }

                    // Animated Instant Wisdom Card
                    AnimatedVisibility(visible = instantWisdom != null) {
                        instantWisdom?.let { quote ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = KelyraPlumPurple.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp)
                                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f), RoundedCornerShape(16.dp))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = KelyraStrings.t("today_wisdom", language),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Black,
                                        color = KelyraGoldenYellow
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = quote,
                                        fontSize = 12.sp,
                                        color = TextCream,
                                        textAlign = TextAlign.Center,
                                        lineHeight = 18.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // ABOUT KELYRA: Copywriting Section
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, MysticalCardBorder, RoundedCornerShape(20.dp))
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(KelyraPlumPurple),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = KelyraGoldenYellow,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = if (isId) "Perjalanan Mengenal Diri" else "Your Journey to Self-Discovery",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextCream,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isId) "Sahabat Spiritual Pribadi & Penyelaras Energi" else "Private Fortune Teller & Soul Guide",
                                    fontSize = 11.sp,
                                    color = MysticPurpleLight
                                )
                            }
                        }

                        Text(
                            text = if (isId)
                                "Kelyra adalah tempat perlindungan spiritual digital yang memadukan kearifan tradisi luhur Nusantara, astrologi bintang, dan bimbingan intuitif. Temukan jawaban seputar jati diri, asmara, karir, rezeki, dan masa depanmu dalam suasana yang damai dan menenangkan jiwa."
                            else
                                "Kelyra is a digital spiritual sanctuary blending ancient mystical wisdom, astrological charts, and intuitive guidance. Discover profound answers about love, career, fortune, and your destiny in a serene and uplifting sanctuary.",
                            fontSize = 12.sp,
                            color = TextCream.copy(alpha = 0.9f),
                            lineHeight = 18.sp
                        )

                        HorizontalDivider(color = MysticalCardBorder)

                        // 5 Dimensions / Pillars of Kelyra
                        Text(
                            text = if (isId) "5 Dimensi Kebijaksanaan Kelyra:" else "5 Dimensions of Kelyra Wisdom:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = KelyraGoldenYellow
                        )

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(KelyraPillar.values()) { pillar ->
                                val isSelected = selectedPillar == pillar
                                Surface(
                                    onClick = { selectedPillar = pillar },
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
                                            text = pillar.subtitle,
                                            fontSize = 11.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                            color = if (isSelected) TextCream else TextMuted
                                        )
                                    }
                                }
                            }
                        }

                        // Pillar description detail card
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MysticalDarkBg)
                                .border(1.dp, selectedPillar.color.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Row(verticalAlignment = Alignment.Top) {
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(selectedPillar.color.copy(alpha = 0.2f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = selectedPillar.icon,
                                        contentDescription = null,
                                        tint = selectedPillar.color,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        text = "${selectedPillar.title} • ${selectedPillar.subtitle}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = selectedPillar.color
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = if (isId) selectedPillar.descId else selectedPillar.descEn,
                                        fontSize = 11.sp,
                                        color = TextCream,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // WELCOME GIFT HIGHLIGHT BANNER
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = KelyraPlumPurple.copy(alpha = 0.35f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(KelyraGoldenYellow.copy(alpha = 0.2f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.CardGiftcard,
                                contentDescription = null,
                                tint = KelyraGoldenYellow,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = if (isId) "Hadiah Sambutan Tiket Gratis" else "Free Welcome Fortune Tickets",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = KelyraGoldenYellow
                            )
                            Text(
                                text = if (isId) "Dapatkan 5 Tiket Konsultasi langsung saat mendaftar hari ini!" else "Claim 5 Free Consultation Tickets when you sign up today!",
                                fontSize = 11.sp,
                                color = TextCream,
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            }
        }

        // BOTTOM FLOATING PRIMARY ACTION BUTTON (The Single Dedicated Action Button)
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.Transparent,
                            MysticalDarkBg.copy(alpha = 0.85f),
                            MysticalDarkBg
                        )
                    )
                )
                .padding(horizontal = 20.dp, vertical = 16.dp),
            color = Color.Transparent
        ) {
            Button(
                onClick = onNavigateToAuth,
                colors = ButtonDefaults.buttonColors(
                    containerColor = KelyraPlumPurple
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .border(1.5.dp, KelyraGoldenYellow, RoundedCornerShape(16.dp))
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = KelyraGoldenYellow,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = KelyraStrings.t("login_or_signup", language),
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        color = TextCream
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                        contentDescription = null,
                        tint = KelyraGoldenYellow,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

/**
 * HALAMAN 2: Halaman Khusus Login & Autentikasi
 * Khusus menangani formulir login, registrasi, Google Auth, persetujuan syarat padepokan, dan tombol kembali.
 */
@Composable
private fun AuthPage(
    language: String,
    isLoading: Boolean = false,
    agreedAllFromPolicy: Boolean = false,
    onResetPolicyTrigger: () -> Unit = {},
    onBack: () -> Unit,
    onLogin: (String, String) -> Unit,
    onRegister: (String, String, String, Boolean) -> Unit,
    onGoogleLogin: () -> Unit,
    onLanguageClick: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var isRegister by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    // Susulan 2026-09-04 -- BUG NYATA ditemukan: form pendaftaran cuma punya
    // SATU kolom kata sandi sama sekali, tidak ada konfirmasi -- standar form
    // pendaftaran (email/kata sandi) di mana pun selalu dua kali, supaya salah
    // ketik kata sandi (yang tidak kelihatan hurufnya, tertutup titik-titik)
    // tidak terbawa jadi kata sandi akun tanpa pemiliknya sadar. Ditambahkan
    // di sini, KHUSUS saat isRegister -- tidak menyentuh tanda tangan
    // onRegister() sama sekali (tetap 4 parameter lama), validasinya murni di
    // lapisan UI: tombol Daftar dinonaktifkan + pesan galat tampil kalau belum
    // cocok, meniru pola allAgreed yang sudah ada di berkas ini.
    var confirmPassword by remember { mutableStateOf("") }
    var name by remember { mutableStateOf("") }
    // Susulan 2026-09-13 -- ikon mata untuk buka/tutup kata sandi. Dua flag
    // terpisah (bukan satu untuk kedua field) supaya pengguna bisa membuka
    // salah satu tanpa membuka yang lain -- pola yang sama seperti
    // ChangePasswordDialog.kt, dipertahankan di sini demi konsistensi.
    var showPassword by remember { mutableStateOf(false) }
    var showConfirmPassword by remember { mutableStateOf(false) }

    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current

    var agreeRoleplay by remember { mutableStateOf(false) }
    var agreeEntertainment by remember { mutableStateOf(false) }
    var agreePrivacy by remember { mutableStateOf(false) }
    var agreeAge by remember { mutableStateOf(false) }

    LaunchedEffect(agreedAllFromPolicy) {
        if (agreedAllFromPolicy) {
            agreeRoleplay = true
            agreeEntertainment = true
            agreePrivacy = true
            agreeAge = true
            isRegister = true
            onResetPolicyTrigger()
        }
    }

    val allAgreed = agreeRoleplay && agreeEntertainment && agreePrivacy && agreeAge
    val langOption = KelyraStrings.getLanguageOption(language)

    val loginFieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = TextPureWhite,
        unfocusedTextColor = TextPureWhite,
        focusedContainerColor = InputContainerFocusedColor,
        unfocusedContainerColor = InputContainerColor,
        focusedBorderColor = MysticGoldAccent,
        unfocusedBorderColor = MysticPurplePrimary.copy(alpha = 0.5f),
        focusedLabelColor = MysticGoldBright,
        unfocusedLabelColor = MysticPurpleLight,
        focusedPlaceholderColor = TextMuted,
        unfocusedPlaceholderColor = TextMuted,
        cursorColor = MysticGoldBright,
        selectionColors = androidx.compose.foundation.text.selection.TextSelectionColors(
            handleColor = MysticGoldBright,
            backgroundColor = MysticPurpleDeep
        )
    )

    val loginTextStyle = androidx.compose.ui.text.TextStyle(
        color = TextPureWhite,
        fontSize = 14.sp,
        fontWeight = FontWeight.Medium
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MysticalDarkBg)
            .imePadding()
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = 16.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // TOP NAV: Back Button & Language Selector
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Back Button
                Surface(
                    onClick = {
                        keyboardController?.hide()
                        focusManager.clearFocus()
                        onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    color = MysticalSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MysticalCardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = KelyraGoldenYellow,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = KelyraStrings.t("back_to_front", language),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextCream
                        )
                    }
                }

                // Language Pill
                Surface(
                    onClick = onLanguageClick,
                    shape = RoundedCornerShape(20.dp),
                    color = MysticalSurface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${langOption.flag} ${langOption.nativeName}",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = KelyraGoldenYellow
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Default.ArrowDropDown,
                            contentDescription = null,
                            tint = KelyraGoldenYellow,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        // BRAND EMBLEM & HEADER
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
            ) {
                androidx.compose.foundation.Image(
                    painter = androidx.compose.ui.res.painterResource(id = com.example.kelyra.R.drawable.kelyra_mascot_icon),
                    contentDescription = "Kelyra Logo",
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                )
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = if (isRegister) KelyraStrings.t("register", language) else KelyraStrings.t("login", language),
                    style = MaterialTheme.typography.titleLarge,
                    color = TextCream,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = KelyraStrings.t("auth_header_desc", language),
                    fontSize = 12.sp,
                    color = MysticPurpleLight,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
            }
        }

        // DEDICATED AUTH CARD CONTAINER
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, MysticalCardBorder, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    // Tab Switcher (Masuk / Daftar)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(MysticalDarkBg)
                            .padding(4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (!isRegister) KelyraPlumPurple else Color.Transparent)
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    isRegister = false
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = KelyraStrings.t("login", language),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (!isRegister) TextCream else TextMuted
                            )
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isRegister) KelyraPlumPurple else Color.Transparent)
                                .clickable {
                                    keyboardController?.hide()
                                    focusManager.clearFocus()
                                    isRegister = true
                                }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = KelyraStrings.t("register", language),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isRegister) TextCream else TextMuted
                            )
                        }
                    }

                    // Google Sign-In Button (Prominent Brand Style)
                    // Susulan 2026-09-04 -- dinonaktifkan selama isLoading (login/
                    // daftar email sedang berlangsung). Sebelum perbaikan ANR di
                    // login()/register() (lihat MainViewModel.kt), thread utama
                    // sempat benar-benar berhenti total selama itu -- tombol ini
                    // pun ikut tidak merespons, terlihat seperti "tidak terbuka"
                    // sama sekali walau sebenarnya app sedang macet karena aksi
                    // LAIN, bukan gagal berdiri sendiri. enabled=false di sini
                    // sekarang genuinely benar (thread utama tetap bebas, tombol
                    // sengaja dikunci) alih-alih diam-diam macet.
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            onGoogleLogin()
                        },
                        enabled = !isLoading,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF1F1F1F),
                            disabledContainerColor = Color.White.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color.White,
                                modifier = Modifier.size(24.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "G",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 16.sp,
                                        color = Color(0xFF4285F4)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = KelyraStrings.t("continue_google", language),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF1F1F1F)
                            )
                        }
                    }

                    // Divider with "ATAU / OR"
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MysticalCardBorder
                        )
                        Text(
                            text = KelyraStrings.t("or", language),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextMuted,
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                        HorizontalDivider(
                            modifier = Modifier.weight(1f),
                            color = MysticalCardBorder
                        )
                    }

                    // Registration Name Field
                    if (isRegister) {
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text(KelyraStrings.t("name", language)) },
                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = MysticGoldAccent) },
                            singleLine = true,
                            textStyle = loginTextStyle,
                            colors = loginFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    // Email / Username Field
                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(KelyraStrings.t("email", language)) },
                        leadingIcon = { Icon(Icons.Default.Mail, contentDescription = null, tint = MysticGoldAccent) },
                        singleLine = true,
                        textStyle = loginTextStyle,
                        colors = loginFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Password Field
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text(KelyraStrings.t("password", language)) },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MysticGoldAccent) },
                        visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                        // Susulan 2026-09-13 -- ikon mata. contentDescription BUKAN
                        // null (beda dari pola lama di ChangePasswordDialog.kt) --
                        // ikon ini satu-satunya isi tombolnya, jadi wajib punya
                        // nama yang bisa diumumkan pembaca layar, dan diumumkan
                        // sebagai AKSI ("Tampilkan"/"Sembunyikan"), bukan status.
                        trailingIcon = {
                            IconButton(onClick = { showPassword = !showPassword }) {
                                Icon(
                                    imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                    contentDescription = KelyraStrings.t(
                                        if (showPassword) "hide_password" else "show_password",
                                        language
                                    ),
                                    tint = MysticPurpleLight
                                )
                            }
                        },
                        singleLine = true,
                        textStyle = loginTextStyle,
                        colors = loginFieldColors,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Confirm Password Field -- HANYA saat mendaftar. Standar form
                    // pendaftaran email/kata sandi di mana pun, ditemukan hilang
                    // total sebelumnya (bukan cuma dibuat lebih ketat -- genuinely
                    // tidak ada kolomnya sama sekali).
                    if (isRegister) {
                        OutlinedTextField(
                            value = confirmPassword,
                            onValueChange = { confirmPassword = it },
                            label = { Text(KelyraStrings.t("confirm_password", language)) },
                            leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MysticGoldAccent) },
                            visualTransformation = if (showConfirmPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showConfirmPassword = !showConfirmPassword }) {
                                    Icon(
                                        imageVector = if (showConfirmPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = KelyraStrings.t(
                                            if (showConfirmPassword) "hide_password" else "show_password",
                                            language
                                        ),
                                        tint = MysticPurpleLight
                                    )
                                }
                            },
                            singleLine = true,
                            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
                            textStyle = loginTextStyle,
                            colors = loginFieldColors,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (confirmPassword.isNotEmpty() && confirmPassword != password) {
                            Text(
                                text = KelyraStrings.t("password_mismatch", language),
                                fontSize = 11.sp,
                                color = KelyraCoralPink,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        } else if (password.isNotEmpty() && password.length < 4) {
                            Text(
                                text = KelyraStrings.t("password_too_short", language),
                                fontSize = 11.sp,
                                color = KelyraCoralPink,
                                modifier = Modifier.padding(start = 4.dp)
                            )
                        }
                    }

                    // Registration Spiritual Agreements
                    if (isRegister) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = KelyraStrings.t("sanctuary_agreement", language),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MysticPurpleLight
                                )
                                Text(
                                    text = "Lihat Aturan ➔",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KelyraGoldenYellow,
                                    modifier = Modifier
                                        .clickable { onOpenPrivacyPolicy() }
                                        .padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }

                            // Dedicated Clickable Privacy Policy & Terms Link Card
                            Surface(
                                onClick = onOpenPrivacyPolicy,
                                shape = RoundedCornerShape(12.dp),
                                color = KelyraPlumPurple.copy(alpha = 0.35f),
                                border = androidx.compose.foundation.BorderStroke(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = KelyraGoldenYellow,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Kebijakan Privasi & Ketentuan",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = KelyraGoldenYellow
                                        )
                                        Text(
                                            text = "Ketuk untuk membuka daftar aturan & perlindungan data lengkap",
                                            fontSize = 10.sp,
                                            color = TextCream
                                        )
                                    }
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        tint = KelyraGoldenYellow,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = agreeRoleplay,
                                    onCheckedChange = { agreeRoleplay = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MysticGoldAccent, uncheckedColor = TextMuted)
                                )
                                Text(
                                    text = KelyraStrings.t("agree_roleplay", language),
                                    fontSize = 11.sp,
                                    color = TextCream,
                                    lineHeight = 14.sp
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = agreeEntertainment,
                                    onCheckedChange = { agreeEntertainment = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MysticGoldAccent, uncheckedColor = TextMuted)
                                )
                                Text(
                                    text = KelyraStrings.t("agree_entertainment", language),
                                    fontSize = 11.sp,
                                    color = TextCream,
                                    lineHeight = 14.sp
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = agreePrivacy,
                                    onCheckedChange = { agreePrivacy = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MysticGoldAccent, uncheckedColor = TextMuted)
                                )
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { onOpenPrivacyPolicy() }
                                ) {
                                    Text(
                                        text = KelyraStrings.t("agree_privacy", language),
                                        fontSize = 11.sp,
                                        color = TextCream,
                                        lineHeight = 14.sp
                                    )
                                    Text(
                                        text = "📜 Ketuk di sini untuk membaca Kebijakan Privasi & Aturan Lengkap (11 Pasal)",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraGoldenYellow
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = agreeAge,
                                    onCheckedChange = { agreeAge = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MysticGoldAccent, uncheckedColor = TextMuted)
                                )
                                Text(
                                    text = KelyraStrings.t("agree_age", language),
                                    fontSize = 11.sp,
                                    color = TextCream,
                                    lineHeight = 14.sp
                                )
                            }

                            if (!allAgreed) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    Text(
                                        text = "Centang Semua Persetujuan ✨",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MysticGoldAccent,
                                        modifier = Modifier
                                            .clickable {
                                                agreeRoleplay = true
                                                agreeEntertainment = true
                                                agreePrivacy = true
                                                agreeAge = true
                                            }
                                            .padding(vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }

                    // Main Submit Action Button
                    // Susulan 2026-09-04 -- dua perbaikan sekaligus:
                    // 1. registerFormValid: tombol Daftar sekarang juga terkunci kalau
                    //    kata sandi & konfirmasinya belum cocok atau terlalu pendek --
                    //    dulu tidak ada pemeriksaan apa pun (kolom konfirmasinya sendiri
                    //    memang belum ada), formulir langsung terkirim ke onRegister()
                    //    apa pun isinya.
                    // 2. enabled=!isLoading + ganti isi tombol jadi CircularProgressIndicator
                    //    selama panggilan berlangsung -- mencegah tekan berkali-kali
                    //    (double-submit, yang sebelum perbaikan ANR bisa memicu DUA
                    //    permintaan buat-akun bersamaan) dan memberi kepastian visual
                    //    bahwa app sedang bekerja, bukan macet -- lihat doc comment
                    //    MainViewModel.register() ihwal akar "app hang dan blank".
                    val registerFormValid = registerFormValidPure(isRegister, allAgreed, password, confirmPassword)
                    Button(
                        onClick = {
                            keyboardController?.hide()
                            focusManager.clearFocus()
                            if (isRegister) {
                                onRegister(email, password, name, allAgreed)
                            } else {
                                onLogin(email, password)
                            }
                        },
                        enabled = !isLoading && registerFormValid,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isRegister && !registerFormValid) TextMuted else KelyraPlumPurple,
                            disabledContainerColor = TextMuted
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = KelyraGoldenYellow,
                                strokeWidth = 2.dp
                            )
                        } else {
                            Icon(
                                imageVector = if (isRegister) Icons.Default.Stars else Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = KelyraGoldenYellow,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isRegister) {
                                    KelyraStrings.t("register_and_claim", language)
                                } else {
                                    KelyraStrings.t("enter_sanctuary", language)
                                },
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = TextCream
                            )
                        }
                    }
                }
            }
        }

        // FOOTER: Encrypted Security Badge
        item {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = KelyraStrings.t("secure_spiritual_auth", language),
                    fontSize = 11.sp,
                    color = MysticPurpleLight.copy(alpha = 0.8f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
