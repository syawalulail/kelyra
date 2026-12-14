package com.example.kelyra.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kelyra.R
import com.example.kelyra.data.model.Consultation
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.ui.theme.*
import java.text.SimpleDateFormat
import java.util.*
import kotlin.math.abs

/**
 * Aesthetic Themes available for the Fortune Card Template
 */
enum class FortuneCardTheme(
    val title: String,
    val bgColors: List<Color>,
    val primaryAccent: Color,
    val secondaryAccent: Color,
    val textLight: Color,
    val textMuted: Color,
    val cardSurface: Color,
    val sealColor: Color,
    val borderBrush: Brush
) {
    OBSIDIAN_GOLD(
        title = "Emas Keraton",
        bgColors = listOf(Color(0xFF0F0A1C), Color(0xFF1B0F2E), Color(0xFF08040F)),
        primaryAccent = KelyraGoldenYellow,
        secondaryAccent = Color(0xFFF5B759),
        textLight = KelyraWarmCream,
        textMuted = Color(0xFFD4BFE8),
        cardSurface = Color(0x33251545),
        sealColor = Color(0xFFFFD166),
        borderBrush = Brush.linearGradient(
            listOf(Color(0xFFFFD166), Color(0xFF8B5CF6), Color(0xFFFFD166), Color(0xFFFFA07A))
        )
    ),
    COSMIC_VIOLET(
        title = "Galaksi Nebula",
        bgColors = listOf(Color(0xFF1E0A3C), Color(0xFF3B136F), Color(0xFF120324)),
        primaryAccent = KelyraElectricViolet,
        secondaryAccent = KelyraCoralPink,
        textLight = Color(0xFFFAF5FF),
        textMuted = Color(0xFFC4B5FD),
        cardSurface = Color(0x403B136F),
        sealColor = KelyraCoralPink,
        borderBrush = Brush.linearGradient(
            listOf(KelyraElectricViolet, KelyraCoralPink, KelyraElectricViolet, Color(0xFFC4B5FD))
        )
    ),
    MYSTIC_EMERALD(
        title = "Pusaka Zamrud",
        bgColors = listOf(Color(0xFF061A14), Color(0xFF0F382B), Color(0xFF03100C)),
        primaryAccent = KelyraMint,
        secondaryAccent = Color(0xFF6EE7B7),
        textLight = Color(0xFFF0FDF4),
        textMuted = Color(0xFFA7F3D0),
        cardSurface = Color(0x330F382B),
        sealColor = KelyraMint,
        borderBrush = Brush.linearGradient(
            listOf(KelyraMint, Color(0xFF34D399), KelyraGoldenYellow, KelyraMint)
        )
    ),
    ANCIENT_PARCHMENT(
        title = "Rontal Kuno",
        bgColors = listOf(Color(0xFF241508), Color(0xFF3B2411), Color(0xFF1B0E04)),
        primaryAccent = Color(0xFFFBBF24),
        secondaryAccent = Color(0xFFE08936),
        textLight = Color(0xFFFEF3C7),
        textMuted = Color(0xFFD97706),
        cardSurface = Color(0x403B2411),
        sealColor = Color(0xFFDC2626),
        borderBrush = Brush.linearGradient(
            listOf(Color(0xFFFBBF24), Color(0xFFB45309), Color(0xFFFBBF24), Color(0xFF78350F))
        )
    )
}

/**
 * Format Aspect Ratio for the Fortune Card
 */
enum class FortuneCardFormat(val title: String, val aspectRatio: Float, val icon: String) {
    STORY("Story 9:16", 9f / 16f, "📱"),
    FEED("Feed 1:1", 1f, "🖼️"),
    // Susulan Fase 1 (2026-09-17) -- rasio 4:5 dipilih BUKAN sembarang, tapi karena
    // persis rasio native bingkai_potret/bingkai_kutipan (1080x1350px), yang sendirinya
    // memang ukuran resmi rekomendasi Instagram untuk post portrait (lihat katalog aset).
    // Dipaksakan ke STORY/FEED akan memotong 20-30% ornamen tepi bingkai -- dihitung,
    // bukan ditaksir. Karena itu bingkai HANYA dipasang untuk format ini.
    PORTRAIT_POST("Portrait 4:5", 4f / 5f, "📸")
}

/**
 * Weton calculation helper for authentic Indonesian metadata
 */
/**
 * JANGAN DIPAKAI. Ditemukan saat FASE 27 — implementasi weton KETIGA di aplikasi ini, nol
 * pemanggil (kode mati), dan mengidap DUA cacat sekaligus:
 *
 * 1. MELANGGAR KERAHASIAAN (yang paling gawat). Keluarannya berbentuk
 *    `"Kamis Pahing • Neptu 17"` — nama pasaran dan kata "Neptu" mentah-mentah, di dalam
 *    berkas KARTU YANG DIBAGIKAN KE MEDIA SOSIAL. Seluruh TAHAP II dibangun justru untuk
 *    memastikan istilah itu tidak pernah sampai ke mata pengguna. Menyambungkan fungsi ini
 *    ke UI akan membocorkan metode yang sengaja dirahasiakan, ke tempat yang paling terbuka.
 * 2. HITUNGANNYA SALAH. `date.time / 86_400_000` memakai milidetik epoch dari tengah malam
 *    WAKTU LOKAL, jadi hasilnya bergeser mengikuti zona waktu perangkat (bug yang sama
 *    seperti yang diperbaiki di FASE 27), ditambah `+ 1` yang juga keliru. Komentar
 *    jangkarnya pun salah: 1 Januari 1970 adalah Kamis WAGE, bukan Kamis Pahing.
 *
 * Sengaja TIDAK diperbaiki hitungannya dan TIDAK dihapus — memperbaiki angkanya akan
 * terbaca seolah fungsi ini layak dipakai, padahal cacat nomor 1 membuatnya terlarang
 * dipakai apa pun hasilnya. Kalau kelak butuh weton, ambil dari
 * `KelyraDeterministicKnowledgeEngine` (sudah benar sejak FASE 27) dan tampilkan lewat
 * `PetaPerilaku`/`PetaIstilahRekaan`, bukan sebagai nama pasaran.
 */
@Deprecated(
    message = "Membocorkan istilah metode ke kartu bagikan DAN hitungannya salah. " +
        "Pakai KelyraDeterministicKnowledgeEngine + PetaPerilaku.",
    level = DeprecationLevel.WARNING
)
object JavaneseWetonHelper {
    private val DINO = listOf("Minggu", "Senin", "Selasa", "Rabu", "Kamis", "Jumat", "Sabtu")
    private val PASARAN = listOf("Legi", "Pahing", "Pon", "Wage", "Kliwon")

    private val NEPTU_DINO = mapOf("Minggu" to 5, "Senin" to 4, "Selasa" to 3, "Rabu" to 7, "Kamis" to 8, "Jumat" to 6, "Sabtu" to 9)
    private val NEPTU_PASARAN = mapOf("Legi" to 5, "Pahing" to 9, "Pon" to 7, "Wage" to 4, "Kliwon" to 8)

    fun calculateWeton(dateStr: String): String {
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val date = sdf.parse(dateStr) ?: Date()
            val cal = Calendar.getInstance().apply { time = date }

            val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sunday
            val dino = DINO.getOrElse(dayOfWeek) { "Rabu" }

            // Reference baseline for pasaran: 1970-01-01 was Kamis Pahing (index 1)
            val diffDays = (date.time / (1000 * 60 * 60 * 24)).toInt()
            val pasaranIndex = ((diffDays + 1) % 5 + 5) % 5
            val pasaran = PASARAN[pasaranIndex]

            val neptu = (NEPTU_DINO[dino] ?: 7) + (NEPTU_PASARAN[pasaran] ?: 7)
            "$dino $pasaran • Neptu $neptu"
        } catch (_: Exception) {
            "Rabu Pon • Neptu 14"
        }
    }
}

/**
 * The Master Shareable Visual Fortune Card Template (Pure Jetpack Compose UI)
 */
@Composable
fun ShareableFortuneCard(
    consultation: Consultation,
    dukun: Dukun,
    seekerName: String = "",
    archetypeTitle: String? = null,
    theme: FortuneCardTheme = FortuneCardTheme.OBSIDIAN_GOLD,
    format: FortuneCardFormat = FortuneCardFormat.STORY,
    highlightText: String? = null,
    modifier: Modifier = Modifier
) {
    val result = consultation.result
    val effectiveArchetypeTitle = archetypeTitle?.takeIf { it.isNotBlank() } ?: result.title

    // FASE 7 (TAHAP III) — dulu kartu ini selalu memotong result.summary lewat
    // smartTruncateQuote(), yang sering menghasilkan kutipan yang bukan intisari ("berisi
    // bullshit tidak jelas dari hasil ramalan, bukan intisari"). Sekarang kartu memakai
    // kalimat yang AI SENDIRI sudah nominasikan sebagai intisari (envelope.sorotan,
    // field tersembunyi — lihat Models.kt/SorotanKartu), dengan jalur mundur berlapis
    // supaya kartu TIDAK PERNAH kosong, termasuk untuk bacaan lama dari DB yang belum
    // punya sorotan sama sekali:
    //   highlightText (pilihan eksplisit pemanggil) -> sorotan.kalimatUtama (bila layak
    //   dibagikan) -> envelope.kartuBagikan.kalimat -> result.summary (jalur lama, tetap
    //   melewati smartTruncateQuote() di FortuneInsightBox sebagai jaring pengaman akhir).
    val sorotan = result.envelope?.sorotan
    val sorotanLayak = sorotan?.takeIf { it.layakDibagikan }
    val selectedInsight = highlightText?.takeIf { it.isNotBlank() }
        ?: sorotanLayak?.kalimatUtama?.takeIf { it.isNotBlank() }
        ?: result.envelope?.kartuBagikan?.kalimat?.takeIf { it.isNotBlank() }
        ?: result.summary
    val isStory = format == FortuneCardFormat.STORY

    // Susulan Fase 1 -- `dukun` diterima sejak awal berkas ini ditulis tapi TAK PERNAH
    // dipakai; wajah dukun belum pernah tampil di kartu bagikan sama sekali. Sekarang
    // dipakai, tapi dijaga aturan yang sama seperti Babak Pengakuan: bacaan yang
    // sorotan-nya EKSPLISIT ditandai `layakDibagikan = false` (perkara sensitif) mundur
    // ke bingkai tanpa wajah. Bacaan lama tanpa sorotan sama sekali (sorotan == null)
    // BUKAN kasus sensitif -- default aman (true), bukan ikut mundur.
    val amanTampilkanWajah = sorotan?.layakDibagikan ?: true
    val isPortraitPost = format == FortuneCardFormat.PORTRAIT_POST
    val tampilkanWajah = isPortraitPost && amanTampilkanWajah

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = theme.bgColors.first()),
        modifier = modifier
            .aspectRatio(format.aspectRatio)
            .shadow(16.dp, RoundedCornerShape(22.dp), spotColor = theme.primaryAccent)
            .border(2.dp, theme.borderBrush, RoundedCornerShape(22.dp))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(theme.bgColors))
        ) {
            // 0. Wajah dukun (HANYA Portrait 4:5, dan HANYA saat aman dibagikan).
            //    Alignment.TopCenter disengaja: potret 1440x1920 (rasio 0.75) di-Crop ke
            //    bingkai 4:5 (rasio 0.8) memotong 6.2% tinggi gambar -- dihitung, bukan
            //    ditaksir -- dan TopCenter memastikan seluruh potongan itu diambil dari
            //    sepertiga BAWAH yang memang sengaja dikosongkan di brief potretnya,
            //    bukan dari kepala/hiasan rambut di atas.
            if (tampilkanWajah) {
                AsyncImage(
                    model = dukun.img.replace("_avatar", "_portrait"),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alignment = Alignment.TopCenter,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 1. Dark Starry Vector Background Layer (Opaque & Atmospheric)
            //    Susulan tinjau-ulang -- KETEMU bug nyata di rencana semula ("diredupkan
            //    ke 0.35f saat wajah tampil"): drawable ini BUKAN taburan bintang tipis,
            //    baris pertamanya sendiri adalah persegi gradasi OPAQUE (alpha penuh)
            //    memenuhi SELURUH kanvas (lihat bg_fortune_card_starry.xml). Alpha 0.35f
            //    di atas potret berarti wash gelap 35% menutupi SELURUH wajah, persis
            //    kebalikan dari tujuan Fase 1 ("wajah dukun tampil jelas"). Diperbaiki:
            //    lapis ini DILEWATI SEPENUHNYA saat wajah tampil -- potretnya sendiri
            //    sudah menyediakan kekayaan visual, gradien radial di bawah (item 2, jauh
            //    lebih lembut -- memudar ke transparan di tepi) sudah cukup untuk suasana.
            if (!tampilkanWajah) {
                Image(
                    painter = painterResource(id = R.drawable.bg_fortune_card_starry),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    alpha = 0.95f
                )
            }

            // 2. Themed Ambient Color Radial Gradient Overlay
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                theme.primaryAccent.copy(alpha = 0.18f),
                                theme.cardSurface.copy(alpha = 0.4f),
                                Color.Transparent
                            ),
                            radius = 900f
                        )
                    )
            )

            // 3. Bingkai. Untuk Portrait 4:5, pakai gambar asli (rasio native, Crop tanpa
            //    distorsi/pemotongan berarti -- lihat komentar PORTRAIT_POST di atas).
            //    Story & Feed TETAP memakai bingkai lama (SacredAstralFrame) -- memaksakan
            //    gambar 4:5 ke rasio itu memotong 20-30% ornamennya, jadi sengaja BELUM
            //    disentuh di fase ini.
            if (isPortraitPost) {
                Image(
                    painter = painterResource(
                        id = if (tampilkanWajah) R.drawable.bingkai_potret else R.drawable.bingkai_kutipan
                    ),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                SacredAstralFrame(theme = theme, isStory = isStory)
                FortuneCardBackgroundAccents(theme = theme, isStory = isStory)
            }

            // Inner Content Box (Focused 100% on the fortune results, clean and aesthetic)
            // Susulan Fase 1 -- Portrait 4:5 dapat padding sendiri, LEBIH BESAR dari
            // Story/Feed. Brief bingkai_potret/kutipan minta margin aman ~8% dari tepi
            // (90px dari 1080px) supaya ornamennya tidak bertabrakan dengan teks;
            // 16.dp lama terlalu tipis untuk bingkai bergambar (aman untuk garis tipis
            // programatik SacredAstralFrame, tapi bingkai_potret jauh lebih tebal).
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = when {
                            isPortraitPost -> 26.dp
                            isStory -> 18.dp
                            else -> 16.dp
                        },
                        vertical = when {
                            isPortraitPost -> 30.dp
                            isStory -> 18.dp
                            else -> 14.dp
                        }
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // 1. TOP HEADER: Sanctuary Title & Sacred Sigil
                CardHeaderSection(
                    theme = theme,
                    consultationDate = consultation.createdAt.take(10),
                    isStory = isStory
                )

                // 2. MAIN ARCHETYPE & HERO TITLE
                ArchetypeTitleSection(
                    title = effectiveArchetypeTitle,
                    theme = theme,
                    isStory = isStory
                )

                // 3. CORE ARCHETYPE INSIGHT (Clean, inspiring, share-worthy)
                FortuneInsightBox(
                    insightText = selectedInsight,
                    theme = theme,
                    isStory = isStory
                )

                // 4. ATTRIBUTES / STRENGTHS PILL BADGES
                // FASE 7 — "serpih" (3 serpihan naskah pilihan AI) dipakai bila tersedia,
                // sama seperti selectedInsight di atas; result.strengths tetap jadi jalur
                // mundur untuk bacaan lama tanpa sorotan.
                val badgeItems = sorotanLayak?.serpih?.takeIf { it.isNotEmpty() } ?: result.strengths
                if (badgeItems.isNotEmpty()) {
                    StrengthsBadgeRow(
                        strengths = badgeItems.take(3),
                        theme = theme,
                        isStory = isStory
                    )
                }

                // 5. ACTIONABLE LIFE DIRECTION / WISDOM
                val lifeDirection = result.actions.firstOrNull() ?: result.conclusion
                if (lifeDirection.isNotBlank()) {
                    LifeDirectionSnippet(
                        direction = lifeDirection,
                        theme = theme,
                        isStory = isStory
                    )
                }

                // 6. FOOTER: Seal of Padepokan Kelyra & Watermark
                CardFooterSection(
                    theme = theme,
                    isStory = isStory
                )
            }
        }
    }
}

@Composable
private fun SacredAstralFrame(theme: FortuneCardTheme, isStory: Boolean) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (isStory) 8.dp else 6.dp)
            .border(
                0.8.dp,
                Brush.linearGradient(
                    listOf(
                        theme.primaryAccent.copy(alpha = 0.55f),
                        theme.secondaryAccent.copy(alpha = 0.2f),
                        theme.primaryAccent.copy(alpha = 0.55f)
                    )
                ),
                RoundedCornerShape(16.dp)
            )
    )
}

@Composable
private fun FortuneCardBackgroundAccents(theme: FortuneCardTheme, isStory: Boolean) {
    val pad = if (isStory) 12.dp else 8.dp
    Box(modifier = Modifier.fillMaxSize()) {
        // Top Left Rune Accent
        Text(
            text = "✦",
            fontSize = if (isStory) 16.sp else 13.sp,
            color = theme.primaryAccent.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(pad)
        )
        // Top Right Rune Accent
        Text(
            text = "✦",
            fontSize = if (isStory) 16.sp else 13.sp,
            color = theme.primaryAccent.copy(alpha = 0.7f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(pad)
        )
        // Bottom Left Rune Accent
        Text(
            text = "❖",
            fontSize = if (isStory) 14.sp else 11.sp,
            color = theme.secondaryAccent.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(pad)
        )
        // Bottom Right Rune Accent
        Text(
            text = "❖",
            fontSize = if (isStory) 14.sp else 11.sp,
            color = theme.secondaryAccent.copy(alpha = 0.6f),
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(pad)
        )
    }
}

@Composable
private fun CardHeaderSection(
    theme: FortuneCardTheme,
    consultationDate: String,
    isStory: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = "✦", fontSize = if (isStory) 11.sp else 9.sp, color = theme.primaryAccent)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "PADEPOKAN KELYRA",
                fontSize = if (isStory) 12.sp else 10.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 2.sp,
                color = theme.primaryAccent
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = "✦", fontSize = if (isStory) 11.sp else 9.sp, color = theme.primaryAccent)
        }

        Spacer(modifier = Modifier.height(2.dp))

        Text(
            text = "KARTU WANGSIT & ENERGI BATIN",
            fontSize = if (isStory) 8.sp else 7.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
            color = theme.textMuted
        )
    }
}

@Composable
private fun ArchetypeTitleSection(
    title: String,
    theme: FortuneCardTheme,
    isStory: Boolean
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(theme.cardSurface)
                .border(0.8.dp, theme.primaryAccent.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
                .padding(horizontal = 12.dp, vertical = 3.dp)
        ) {
            Text(
                text = "✦ JULUKAN ARKETIPE ✦",
                fontSize = if (isStory) 8.5.sp else 7.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.4.sp,
                color = theme.primaryAccent
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = title,
            fontSize = if (isStory) 17.sp else 14.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            color = theme.textLight,
            lineHeight = if (isStory) 22.sp else 18.sp
        )
    }
}

/**
 * BUG FIXED HERE: the card used to hand whatever text it was given (often the AI's raw
 * "wangsit" sentence, which doesn't always obey the "one short sentence" instruction in
 * the prompt — see KelyraAIEngine's wangsit schema hint) straight to a Text with
 * maxLines + TextOverflow.Ellipsis. On anything longer than the box could fit, that cuts
 * the text off mid-word/mid-sentence, which reads as garbled nonsense rather than a
 * quote — exactly the "terpotong begitu saja" complaint. This trims to whole sentences
 * (or, failing that, whole words) within [maxChars] BEFORE it ever reaches the Text
 * composable, so what's shown is always a complete thought, never a mid-sentence cut.
 */
private fun smartTruncateQuote(text: String, maxChars: Int): String {
    val trimmed = text.trim()
    if (trimmed.length <= maxChars) return trimmed

    val window = trimmed.take(maxChars)
    val lastSentenceEnd = window.lastIndexOfAny(charArrayOf('.', '!', '?'))
    // Only trust a sentence-boundary cut if it doesn't throw away most of the text.
    if (lastSentenceEnd >= (maxChars * 0.4).toInt()) {
        return window.substring(0, lastSentenceEnd + 1).trim()
    }

    // No sentence boundary in range — cut at the last whole word instead of mid-word.
    val lastSpace = window.lastIndexOf(' ')
    val safeCut = if (lastSpace > 0) window.substring(0, lastSpace) else window
    return safeCut.trim() + "…"
}

@Composable
private fun FortuneInsightBox(
    insightText: String,
    theme: FortuneCardTheme,
    isStory: Boolean
) {
    val displayText = remember(insightText, isStory) {
        smartTruncateQuote(insightText, maxChars = if (isStory) 210 else 130)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(theme.cardSurface)
            .border(0.8.dp, theme.borderBrush, RoundedCornerShape(14.dp))
            .padding(
                horizontal = if (isStory) 14.dp else 12.dp,
                vertical = if (isStory) 12.dp else 8.dp
            )
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = "ESENSI KARAKTER & ANALISIS BATIN",
                fontSize = if (isStory) 7.5.sp else 6.5.sp,
                fontWeight = FontWeight.Black,
                letterSpacing = 1.2.sp,
                color = theme.primaryAccent
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = displayText,
                fontSize = if (isStory) 11.5.sp else 10.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = if (isStory) 17.sp else 14.sp,
                textAlign = TextAlign.Center,
                color = theme.textLight,
                maxLines = if (isStory) 8 else 5,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StrengthsBadgeRow(
    strengths: List<String>,
    theme: FortuneCardTheme,
    isStory: Boolean
) {
    if (strengths.isEmpty()) return

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "TRIAD KARUNIA & KEKUATAN BATIN",
            fontSize = if (isStory) 7.5.sp else 6.5.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            color = theme.textMuted
        )
        Spacer(modifier = Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            strengths.forEach { str ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(theme.cardSurface)
                        .border(0.6.dp, theme.secondaryAccent.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 4.dp, vertical = if (isStory) 4.dp else 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "✦ $str",
                        fontSize = if (isStory) 8.sp else 7.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = theme.textLight,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun LifeDirectionSnippet(
    direction: String,
    theme: FortuneCardTheme,
    isStory: Boolean
) {
    val displayDirection = remember(direction, isStory) {
        smartTruncateQuote(direction, maxChars = if (isStory) 110 else 60)
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(theme.cardSurface)
            .border(0.8.dp, theme.primaryAccent.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp, vertical = if (isStory) 7.dp else 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = "🧭", fontSize = if (isStory) 13.sp else 11.sp)
        Spacer(modifier = Modifier.width(6.dp))
        Column {
            Text(
                text = "PANDUAN & ARAH LANGKAH",
                fontSize = if (isStory) 7.5.sp else 6.5.sp,
                fontWeight = FontWeight.Bold,
                color = theme.primaryAccent,
                letterSpacing = 1.sp
            )
            Text(
                text = displayDirection,
                fontSize = if (isStory) 9.5.sp else 8.5.sp,
                color = theme.textLight,
                maxLines = if (isStory) 2 else 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CardFooterSection(
    theme: FortuneCardTheme,
    isStory: Boolean
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Watermark and Tagline
        // BUG FIXED HERE: the card had no actual Kelyra logo anywhere on it — just a
        // generic 🔮 emoji. This swaps in the real official mascot artwork.
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.kelyra_mascot_icon),
                    contentDescription = "Kelyra",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (isStory) 20.dp else 16.dp)
                        .clip(CircleShape)
                        .border(0.6.dp, theme.primaryAccent.copy(alpha = 0.6f), CircleShape)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = "Kelyra App",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Black,
                    color = theme.primaryAccent
                )
            }
            Text(
                text = "Padepokan Kelyra • Penyingkap Tabir Batin",
                fontSize = 7.sp,
                color = theme.textMuted
            )
        }

        // Official Red/Gold Wax Seal Stamp
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(20.dp))
                .background(theme.sealColor.copy(alpha = 0.15f))
                .border(1.dp, theme.sealColor, RoundedCornerShape(20.dp))
                .padding(horizontal = 8.dp, vertical = 3.dp),
            contentAlignment = Alignment.Center
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "✦", fontSize = 7.sp, color = theme.sealColor)
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = "SEGEL WANGSIT RESMI",
                    fontSize = 7.sp,
                    fontWeight = FontWeight.Black,
                    color = theme.sealColor,
                    letterSpacing = 0.5.sp
                )
            }
        }
    }
}
