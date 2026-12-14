package com.example.kelyra.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.Image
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.kelyra.R
import com.example.kelyra.data.model.*
import com.example.kelyra.data.repository.variantBedahDia
import com.example.kelyra.ui.theme.*

// =========================================================================
// 0. HELPER BERSAMA (FASE 0.2)
//
// Sebelum ini berkas ini tidak punya satu pun helper: tiap field ditulis ulang sebagai blok
// Card { Column { Text... } } sepanjang 30-50 baris. Itu sebabnya 24 field yang sudah
// dihasilkan AI tidak pernah ditampilkan — menambah satu bagian terlalu mahal.
//
// Helper di bawah menyalin persis bahasa visual yang sudah dipakai ketujuh view (sudut 20.dp,
// garis tepi 1.dp beralpha, judul 11.sp FontWeight.Black berwarna aksen, isi 11-12.sp), supaya
// bagian baru terlihat menyatu dengan yang lama.
//
// CATATAN: view lama SENGAJA tidak dirombak memakai helper ini. Merombak tampilan yang sudah
// bekerja berarti menanggung risiko regresi visual tanpa manfaat bagi pengguna. Helper ini
// dipakai untuk bagian BARU saja.
// =========================================================================

/** Benar bila setidaknya satu potongan teks benar-benar berisi. */
internal fun adaIsi(vararg teks: String?): Boolean = teks.any { !it.isNullOrBlank() }

/**
 * Kartu bagian standar.
 *
 * [tampilBila] adalah penjaga "kartu kosong": objek body bisa saja non-null tapi seluruh
 * field-nya string kosong (model kadang mengirim `{}`), sehingga `?.let` tetap lolos dan
 * pengguna melihat kartu berjudul tanpa isi. Selalu isi parameter ini dengan `adaIsi(...)`
 * atas field yang benar-benar dipakai di dalamnya.
 */
@Composable
internal fun SectionCard(
    emoji: String = "",
    judul: String,
    aksen: Color,
    modifier: Modifier = Modifier,
    latar: Color = MysticalSurface,
    tampilBila: Boolean = true,
    // Susulan Fase 2 (2026-09-17) -- pengganti `emoji` host demi host. `emoji`
    // TETAP ada (bawaan "") untuk host yang belum digilir; begitu iconId diisi,
    // dia yang menang, `emoji` diabaikan. contentDescription SELALU null di sini
    // dengan sengaja -- setiap pemanggilan menaruh ikon persis di sebelah `judul`
    // yang sudah terbaca sendiri, jadi ini kasus "decorative beside visible text"
    // (lihat panduan ui-ux-pro-max yang dipakai menyusun Fase 2), bukan default
    // yang dipilih asal.
    iconId: Int? = null,
    aksiKanan: (@Composable () -> Unit)? = null,
    isi: @Composable ColumnScope.() -> Unit
) {
    if (!tampilBila) return
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = latar),
        modifier = modifier
            .fillMaxWidth()
            .border(1.dp, aksen.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            val judulRow: @Composable RowScope.() -> Unit = {
                if (iconId != null) {
                    // Susulan 2026-09-22 -- penanda bab memakai ILUSTRASI penuh warna
                    // bila ada padanannya; mundur ke vektor garis bila tidak. 14dp
                    // diuji tak terbaca untuk ilustrasi (jadi bubur), 28dp terbaca --
                    // lihat catatan ukuran di [KelyraArtIcon]. `aksen` tidak hilang:
                    // dia tetap mewarnai border kartu dan teks judul di bawah ini.
                    val art = KelyraIconRegistry.artUntuk(iconId)
                    if (art != null) {
                        KelyraArtIcon(id = art, size = 28.dp)
                    } else {
                        KelyraIcon(id = iconId, tint = aksen, size = 14.dp)
                    }
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = judul, fontSize = 11.sp, fontWeight = FontWeight.Black, color = aksen)
                } else {
                    Text(text = "$emoji $judul".trim(), fontSize = 11.sp, fontWeight = FontWeight.Black, color = aksen)
                }
            }
            if (aksiKanan != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, content = judulRow)
                    aksiKanan()
                }
            } else {
                Row(verticalAlignment = Alignment.CenterVertically, content = judulRow)
            }
            Spacer(modifier = Modifier.height(10.dp))
            isi()
        }
    }
}

/** Kotak isi di dalam kartu, untuk item berulang (satu laku, satu gerak, satu langkah). */
@Composable
internal fun ItemBox(
    modifier: Modifier = Modifier,
    latar: Color = Color(0xFF281745),
    isi: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(latar)
            .padding(12.dp)
    ) {
        Column(content = isi)
    }
}

/** Pasangan label kecil + nilai. Menghilang sepenuhnya bila nilainya kosong. */
@Composable
internal fun LabeledText(
    label: String,
    nilai: String?,
    warnaNilai: Color = KelyraWarmCream,
    warnaLabel: Color = TextMuted,
    ukuranNilai: Int = 11
) {
    if (nilai.isNullOrBlank()) return
    Text(text = label, fontSize = 9.sp, color = warnaLabel)
    Text(
        text = nilai,
        fontSize = ukuranNilai.sp,
        color = warnaNilai,
        lineHeight = (ukuranNilai + 4).sp
    )
    Spacer(modifier = Modifier.height(6.dp))
}

/** Satu baris teks mengalir tanpa label. Menghilang bila kosong. */
@Composable
internal fun BodyText(
    teks: String?,
    warna: Color = KelyraWarmCream,
    ukuran: Int = 12,
    tebal: FontWeight = FontWeight.Normal
) {
    if (teks.isNullOrBlank()) return
    Text(
        text = teks,
        fontSize = ukuran.sp,
        color = warna,
        fontWeight = tebal,
        lineHeight = (ukuran + 5).sp
    )
}

/** Daftar berbutir sederhana. Butir kosong dibuang, bukan dirender sebagai butir hampa. */
@Composable
internal fun BulletList(
    item: List<String>,
    warna: Color = KelyraWarmCream,
    penanda: String = "•"
) {
    val bersih = item.filter { it.isNotBlank() }
    if (bersih.isEmpty()) return
    bersih.forEach { baris ->
        Row(modifier = Modifier.padding(vertical = 2.dp)) {
            Text(text = "$penanda ", fontSize = 11.sp, color = warna.copy(alpha = 0.7f))
            Text(text = baris, fontSize = 11.sp, color = warna, lineHeight = 16.sp)
        }
    }
}

/**
 * Dua kartu berdampingan (pola "kamu vs dia" yang dipakai Zahra & Bomi).
 *
 * Bila salah satu sisi tidak ada, sisi yang tersisa TIDAK melebar memenuhi baris — diberi
 * pengisi berbobot sama supaya tata letaknya tidak berubah bentuk dan terlihat pincang.
 */
@Composable
internal fun TwoColumnCards(
    kiri: (@Composable ColumnScope.() -> Unit)?,
    kanan: (@Composable ColumnScope.() -> Unit)?
) {
    if (kiri == null && kanan == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (kiri != null) Column(modifier = Modifier.weight(1f), content = kiri)
        else Spacer(modifier = Modifier.weight(1f))

        if (kanan != null) Column(modifier = Modifier.weight(1f), content = kanan)
        else Spacer(modifier = Modifier.weight(1f))
    }
}

/**
 * Lencana tingkat keyakinan (MODUL D, dipakai mulai TAHAP VIII).
 *
 * Sumbernya `_jangkar` dari Tahap 2 — HANYA tingkat buktinya, tidak pernah nama variabelnya,
 * karena nama variabel adalah bagian dari metode yang dirahasiakan.
 */
@Composable
internal fun BadgeKeyakinan(tingkat: String?) {
    if (tingkat.isNullOrBlank()) return
    val (label, warna) = when (tingkat.lowercase()) {
        "kuat" -> "kuat" to KelyraMint
        "sedang" -> "cenderung" to KelyraGoldenYellow
        "butuh_kondisi_pemisah" -> "tergantung kondisi" to KelyraCoralPink
        else -> return
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(warna.copy(alpha = 0.18f))
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(text = label, fontSize = 9.sp, fontWeight = FontWeight.Bold, color = warna)
    }
}

// =========================================================================
// 0b. HELPER PER-MODUL (TAHAP IX) — dipakai rollout FASE 22-26 ke 5 host tersisa.
//
// Hoshi & Zahra (TAHAP VIII) sengaja TIDAK diretrofit ke helper ini — kode mereka sudah
// diuji & bekerja, merombaknya cuma menambah risiko regresi visual tanpa manfaat bagi
// pengguna (prinsip yang sama seperti helper FASE 0.2). Helper di bawah dipakai murni untuk
// bagian BARU di 5 host FASE 22-26.
// =========================================================================

@Composable
internal fun ModulRisikoBilaDibiarkan(judul: String, r: RisikoBilaDibiarkan?) {
    if (r == null) return
    SectionCard(
        iconId = KelyraIconRegistry.peringatan, judul = judul, aksen = KelyraCoralPink,
        tampilBila = adaIsi(r.mekanisme, r.ongkos, r.penghenti)
    ) {
        LabeledText("Mekanismenya:", r.mekanisme)
        LabeledText("Ongkosnya:", r.ongkos, warnaNilai = KelyraCoralPink)
        LabeledText("Cara Menghentikannya:", r.penghenti, warnaNilai = KelyraMint)
    }
}

@Composable
internal fun ModulTanggaLatihan(judul: String, item: List<TanggaLatihanItem>) {
    SectionCard(
        iconId = KelyraIconRegistry.tangga, judul = judul, aksen = KelyraMint, latar = Color(0xFF0C2420),
        tampilBila = item.any { adaIsi(it.laku, it.jenjang, it.tandaBerhasil) }
    ) {
        item.filter { adaIsi(it.laku, it.jenjang, it.tandaBerhasil) }.forEach { langkah ->
            ItemBox(latar = Color(0xFF12352F)) {
                LabeledText("Jenjang:", langkah.jenjang, warnaNilai = KelyraGoldenYellow)
                BodyText(langkah.laku, warna = KelyraWarmCream, tebal = FontWeight.Bold)
                LabeledText("Tanda Berhasil:", langkah.tandaBerhasil, warnaNilai = KelyraMint)
            }
        }
    }
}

@Composable
internal fun ModulTandaMundur(judul: String, item: List<String>) {
    SectionCard(iconId = KelyraIconRegistry.panahTurun, judul = judul, aksen = KelyraCoralPink, tampilBila = item.any { it.isNotBlank() }) {
        BulletList(item, warna = KelyraCoralPink)
    }
}

@Composable
internal fun ModulDuaKutub(judul: String, item: List<DuaKutubItem>) {
    SectionCard(
        iconId = KelyraIconRegistry.duaKutub, judul = judul, aksen = KelyraElectricViolet, latar = Color(0xFF1E1035),
        tampilBila = item.any { adaIsi(it.kutubA, it.kutubB, it.kondisiPemisah) }
    ) {
        item.filter { adaIsi(it.kutubA, it.kutubB, it.kondisiPemisah) }.forEach { kutub ->
            ItemBox {
                LabeledText("Kutub yang Sering Dipakai:", kutub.kutubA, warnaNilai = KelyraGoldenYellow)
                LabeledText("Kutub Penyeimbang:", kutub.kutubB, warnaNilai = KelyraMint)
                LabeledText("Kapan Tiap Sisi Muncul:", kutub.kondisiPemisah)
            }
        }
    }
}

@Composable
internal fun ModulYangKosongDalamDirimu(yk: YangKosongDalamDirimu?) {
    if (yk == null) return
    SectionCard(
        iconId = KelyraIconRegistry.toples, judul = "YANG KOSONG DALAM DIRIMU", aksen = KelyraGoldenYellow, latar = Color(0xFF201335),
        tampilBila = adaIsi(yk.kapasitasYangBelumDiasah, yk.caraMeminjamnyaSementara)
    ) {
        LabeledText("Kapasitas Belum Diasah:", yk.kapasitasYangBelumDiasah)
        LabeledText("Cara Meminjamnya Sementara:", yk.caraMeminjamnyaSementara, warnaNilai = KelyraMint)
    }
}

@Composable
internal fun ModulEmpatLensa(el: EmpatLensa?) {
    if (el == null) return
    SectionCard(
        iconId = KelyraIconRegistry.kristal, judul = "EMPAT LENSA", aksen = KelyraElectricViolet, latar = Color(0xFF1E1035),
        tampilBila = adaIsi(el.warisan, el.yangKauBangun, el.siapaKauKini, el.yangKauTinggalkan)
    ) {
        LabeledText("Warisan:", el.warisan)
        LabeledText("Yang Kau Bangun:", el.yangKauBangun, warnaNilai = KelyraMint)
        LabeledText("Siapa Kau Kini:", el.siapaKauKini, warnaNilai = KelyraGoldenYellow)
        LabeledText("Yang Kau Tinggalkan:", el.yangKauTinggalkan)
    }
}

@Composable
internal fun ModulTingkatKeyakinan(item: List<LencanaKeyakinanItem>, judul: String = "TINGKAT KEYAKINAN") {
    // Susulan Fase 2 -- tak ada ikon 24px yang dirancang khusus utk "tingkat
    // keyakinan" (BadgeKeyakinan per baris sudah jadi indikator sungguhannya,
    // ikon di judul cuma dekoratif). `penggaris` dipilih karena maknanya paling
    // dekat ("membandingkan dua besaran") -- dicatat di rencana Fase 2 sebagai
    // satu-satunya kompromi, bukan kecocokan sempurna.
    SectionCard(iconId = KelyraIconRegistry.penggaris, judul = judul, aksen = KelyraMint, tampilBila = item.any { it.bagian.isNotBlank() }) {
        item.filter { it.bagian.isNotBlank() }.forEach { lencana ->
            // Susulan 2026-09-04 -- dipakai SEMUA 7 host (tingkat_keyakinan universal),
            // jadi diberi perlindungan yang sama seperti bug overlap laku_fajar/
            // pelepasan_simpul & teraRanah: lencana.bagian idealnya nama field pendek
            // ("tiga_retak"), tapi tidak dijamin -- kalau AI menuliskannya lebih
            // panjang, weight(1f, fill=false) di sini membiarkannya membungkus,
            // BadgeKeyakinan (lebar tetap) tetap aman di ujung kanan.
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = lencana.bagian,
                    fontSize = 11.sp,
                    color = KelyraWarmCream,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(modifier = Modifier.width(6.dp))
                BadgeKeyakinan(lencana.tingkat)
            }
        }
    }
}

@Composable
internal fun ModulCerminPertanyaan(item: List<String>, judul: String = "CERMIN PERTANYAAN") {
    SectionCard(iconId = KelyraIconRegistry.tandaTanya, judul = judul, aksen = KelyraMint, tampilBila = item.any { it.isNotBlank() }) {
        BulletList(item)
    }
}

@Composable
internal fun ModulPetaDuaSumbu(judul: String, dt: PetaDuaSumbu?) {
    if (dt == null) return
    SectionCard(
        iconId = KelyraIconRegistry.jamPasir, judul = judul, aksen = KelyraGoldenYellow,
        tampilBila = adaIsi(dt.tempoMu, dt.fokusMu, dt.tempoDia, dt.fokusDia, dt.jarakDanGesekannya)
    ) {
        TwoColumnCards(
            kiri = if (adaIsi(dt.tempoMu, dt.fokusMu)) {
                { LabeledText("Tempomu:", dt.tempoMu, warnaNilai = KelyraMint); LabeledText("Fokusmu:", dt.fokusMu, warnaNilai = KelyraMint) }
            } else null,
            kanan = if (adaIsi(dt.tempoDia, dt.fokusDia)) {
                { LabeledText("Tempo Dia:", dt.tempoDia, warnaNilai = KelyraCoralPink); LabeledText("Fokus Dia:", dt.fokusDia, warnaNilai = KelyraCoralPink) }
            } else null
        )
        LabeledText("Jarak & Gesekannya:", dt.jarakDanGesekannya)
    }
}

@Composable
internal fun ModulCerminSilang(cs: CerminSilang?, judul: String = "CERMIN SILANG") {
    if (cs == null) return
    SectionCard(
        iconId = KelyraIconRegistry.simbolCermin, judul = judul, aksen = KelyraElectricViolet, latar = Color(0xFF1E1035),
        tampilBila = adaIsi(cs.yangIaCari, cs.yangKauBawaTanpaSadar, cs.bisaDilenturkan, cs.harusDiterima, cs.jalanTengahnya)
    ) {
        LabeledText("Yang Ia Cari:", cs.yangIaCari)
        LabeledText("Kau Bawa Tanpa Sadar:", cs.yangKauBawaTanpaSadar, warnaNilai = KelyraCoralPink)
        LabeledText("Bisa Dilenturkan:", cs.bisaDilenturkan, warnaNilai = KelyraMint)
        LabeledText("Harus Diterima:", cs.harusDiterima)
        LabeledText("Jalan Tengahnya:", cs.jalanTengahnya, warnaNilai = KelyraGoldenYellow)
    }
}

// =========================================================================
// 1. ENVELOPE HEADER CARD (GELAR, SAPA PEMBUKA, WANGSIT UTAMA)
// =========================================================================
@Composable
fun Stage3EnvelopeHeaderCard(
    envelope: KelyraEnvelope,
    dukun: Dukun,
    birthDate: String,
    targetBirthDate: String = "",
    isFortuneCardEnabled: Boolean = false,
    onOpenFortuneCard: () -> Unit,
    onOpenShare: () -> Unit,
    isShareClaimed: Boolean
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MysticalSurface),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(12.dp, RoundedCornerShape(24.dp), spotColor = KelyraGoldenYellow)
            .border(
                1.5.dp,
                Brush.horizontalGradient(
                    listOf(KelyraGoldenYellow, KelyraElectricViolet, KelyraMint)
                ),
                RoundedCornerShape(24.dp)
            )
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.bg_fortune_card_starry),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize(),
                alpha = 0.5f
            )

            Column(modifier = Modifier.padding(20.dp)) {
                // Header Meta Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AsyncImage(
                            model = dukun.img,
                            contentDescription = dukun.host,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .border(1.dp, KelyraGoldenYellow, CircleShape)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = dukun.host,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Black,
                                color = KelyraGoldenYellow
                            )
                            Text(
                                text = dukun.title,
                                fontSize = 10.sp,
                                color = KelyraWarmCream.copy(alpha = 0.7f)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(KelyraMint.copy(alpha = 0.15f))
                            .border(1.dp, KelyraMint.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (targetBirthDate.isNotBlank()) "2 DATA (SILANG)" else "1 DATA (TUNGGAL)",
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Black,
                            color = KelyraMint
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Gelar Arketipe
                Text(
                    text = envelope.gelar.ifBlank { "Pewahyuan Sukma & Pamor Batin" },
                    style = MaterialTheme.typography.headlineSmall,
                    color = KelyraWarmCream,
                    fontWeight = FontWeight.Black,
                    lineHeight = 28.sp
                )

                // Sapaan Pembuka Host
                if (envelope.sapaPembuka.isNotBlank()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“${envelope.sapaPembuka}”",
                        style = MaterialTheme.typography.bodyMedium,
                        color = KelyraGoldenYellow.copy(alpha = 0.9f),
                        fontStyle = FontStyle.Italic,
                        lineHeight = 20.sp
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Wangsit Utama
                Text(
                    text = envelope.wangsit,
                    style = MaterialTheme.typography.bodyLarge,
                    color = KelyraWarmCream.copy(alpha = 0.95f),
                    lineHeight = 23.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Actions Row (Conditional Fortune Card based on isFortuneCardEnabled)
                if (isFortuneCardEnabled) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(Color(0xFF2E1065), Color(0xFF581C87), Color(0xFF7E22CE))
                                    )
                                )
                                .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.8f), RoundedCornerShape(12.dp))
                                .clickable { onOpenFortuneCard() }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                // Susulan tinjau-ulang -- ini tombol AKSI generik (buka dialog
                                // kartu gambar), bukan konsep bacaan host -- ikon Material
                                // standar dipakai, bukan dipaksakan ke 54 ikon katalog.
                                Icon(Icons.Default.Image, contentDescription = null, tint = KelyraWarmCream, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Kartu Gambar",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KelyraWarmCream
                                )
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isShareClaimed)
                                        Brush.horizontalGradient(listOf(Color(0xFF1E1435), Color(0xFF2D1B4E)))
                                    else
                                        Brush.horizontalGradient(listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF059669)))
                                )
                                .border(
                                    1.dp,
                                    if (isShareClaimed) KelyraElectricViolet.copy(alpha = 0.6f) else KelyraMint,
                                    RoundedCornerShape(12.dp)
                                )
                                .clickable { onOpenShare() }
                                .padding(vertical = 10.dp, horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Share, contentDescription = null, tint = if (isShareClaimed) KelyraWarmCream else Color.White, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isShareClaimed) "Bagikan Hasil" else "Bagikan (+1 Tiket)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isShareClaimed) KelyraWarmCream else Color.White
                                )
                            }
                        }
                    }
                } else {
                    // Full-width Share & Manuscript Action when Fortune Card is OFF
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isShareClaimed)
                                    Brush.horizontalGradient(listOf(Color(0xFF1E1435), Color(0xFF2D1B4E)))
                                else
                                    Brush.horizontalGradient(listOf(Color(0xFF065F46), Color(0xFF047857), Color(0xFF059669)))
                            )
                            .border(
                                1.dp,
                                if (isShareClaimed) KelyraElectricViolet.copy(alpha = 0.6f) else KelyraMint,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable { onOpenShare() }
                            .padding(vertical = 11.dp, horizontal = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, tint = if (isShareClaimed) KelyraWarmCream else Color.White, modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (isShareClaimed) "Bagikan Naskah Ramalan Lengkap" else "Bagikan Naskah Lengkap (+1 Tiket Bonus)",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (isShareClaimed) KelyraWarmCream else Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

// =========================================================================
// 2. MBAH ARUNA (ID: cermin) - 1 INPUT INDIVIDUAL
// =========================================================================
/**
 * Laku harian -- SATU kebiasaan kecil, dirender di Babak 4 (resolusi/aksi) pada
 * enam host non-cermin. Cermin tidak memakainya: `laku_fajar` miliknya sudah
 * punya bentuk pemicu+cara+tanda sejak awal, dan justru jadi acuan bentuk ini.
 *
 * Aksen diambil dari [BusurProfil] supaya kartu ini ikut identitas warna host,
 * bukan warna lepas yang dipilih per pemanggilan.
 */
@Composable
internal fun LakuHarianCard(dukunId: String, laku: LakuHarian?) {
    if (laku == null) return
    val aksen = BusurProfil.untuk(dukunId)?.aksen ?: KelyraMint
    val adaIsi = listOf(
        laku.nama, laku.pemicu, laku.lakuDuaMenit, laku.lakuPenuh, laku.tanda, laku.kalauTerlewat
    ).any { it.isNotBlank() }
    SectionCard(
        iconId = KelyraIconRegistry.kalender,
        judul = "LAKU HARIAN",
        aksen = aksen,
        tampilBila = adaIsi
    ) {
        BodyText(laku.nama.takeIf { it.isNotBlank() }, warna = aksen, ukuran = 13, tebal = FontWeight.Black)
        Spacer(modifier = Modifier.height(8.dp))
        LabeledText("PEMICU", laku.pemicu)
        LabeledText("VERSI DUA MENIT", laku.lakuDuaMenit)
        LabeledText("VERSI PENUH", laku.lakuPenuh)
        LabeledText("TANDA", laku.tanda)
        LabeledText("KALAU TERLEWAT", laku.kalauTerlewat)
    }
}


/**
 * Pembukaan naskah -- dirender PALING ATAS, sebelum penanda Babak 1.
 *
 * Sengaja TIDAK memakai [SectionCard]: ini pembuka, bukan salah satu dari 18
 * seksi. Kalau bentuknya sama dengan seksi lain, efek "dibukakan pintu" yang
 * jadi alasan blok ini ada langsung hilang.
 *
 * `sapaan` di sini berbeda dari `envelope.sapaPembuka` yang sudah dirender di
 * kartu kepala: yang itu sapaan suasana, yang ini menyebut keperluan.
 */
@Composable
internal fun PembukaanCard(dukunId: String, pembukaan: Pembukaan?) {
    if (pembukaan == null) return
    val resonansi = pembukaan.resonansi.filter { it.isNotBlank() }
    if (pembukaan.sapaan.isBlank() && pembukaan.keperluanmu.isBlank() && resonansi.isEmpty()) return
    val aksen = BusurProfil.untuk(dukunId)?.aksen ?: KelyraMint
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1B0F31)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, aksen.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            if (pembukaan.sapaan.isNotBlank()) {
                Text(
                    text = pembukaan.sapaan,
                    fontSize = 12.sp,
                    color = aksen.copy(alpha = 0.95f),
                    fontStyle = FontStyle.Italic,
                    lineHeight = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
            if (pembukaan.keperluanmu.isNotBlank()) {
                Text(
                    text = pembukaan.keperluanmu,
                    fontSize = 13.sp,
                    color = KelyraWarmCream,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 19.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
            }
            resonansi.forEach { baris ->
                Row(modifier = Modifier.padding(vertical = 3.dp)) {
                    Text(text = "—  ", fontSize = 12.sp, color = aksen.copy(alpha = 0.6f))
                    Text(text = baris, fontSize = 12.sp, color = KelyraWarmCream.copy(alpha = 0.92f), lineHeight = 18.sp)
                }
            }
        }
    }
}


@Composable
fun ArunaResultView(body: ArunaBody) {
    // ==========================================================================================
    // FASE 58 (TAHAP XIX) — busur khusus cermin: introspeksi diri. Alur: (1) KILAS CERMIN --
    // kilas awal (tiga keretakan, lapis permukaan) -> (2) WATAK KESEHARIAN & DUGAAN ASAL --
    // kenal watak harian lalu asal-usulnya (watak keseharian, sifat yang disimpan, cara kau
    // meletup, nasihat meletup, dugaan asal) -> (3) LAPISAN LEBIH DALAM -- ketegangan memuncak
    // (lapis tengah, lapis karya, lapis dasar, dua kutub, ambang negosiasi, risiko dibiarkan,
    // tanda mundur, pantulan utuh) -> (4) LAKU & LANGKAH -- resolusi/aksi (laku fajar, tangga
    // latihan, yang kosong dalam dirimu, empat lensa) -> (5) REFLEKSI PENUTUP. Menggantikan
    // urutan lama FASE 34 (yang cuma menata level makro) dengan urutan granular per field. Lihat
    // docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX.
    //
    // Checklist ke-21 field ArunaBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // tigaRetak, lapisPermukaan, lapisTengah, lapisKarya, lapisDasar, pantulanUtuh, lakuFajar,
    // ambangNego, duaKutub, yangKosongDalamDirimu, empatLensa, risikoBilaDibiarkan,
    // tanggaLatihan, tandaKauMundur, tingkatKeyakinan, cerminPertanyaan, watakKesehariaan,
    // sifatYangDisimpan, caraKauMeletup, nasihatMeletup, dugaanAsal.
    //
    // dugaan_asal TETAP di sini, TIDAK dipindah/diubah strukturnya -- satu-satunya perubahan
    // adalah POSISI relatifnya dalam busur baru (tetap menutup Babak 2, persis seperti urutan
    // makro FASE 34 lama). Field ini permanen eksklusif cermin, dijaga
    // DugaanAsalEksklusifCerminTest.kt -- lihat [[kelyra-dugaan-asal-cermin-only]].
    //
    // TEMUAN (M2): TIDAK ada duplikat sejak-definisi di host ini -- cermin cuma 1 orang, jadi
    // tidak punya field dua-orang (peta_dua_sumbu/neraca_memberi dkk) yang jadi sumber duplikat
    // di 3 host lain (comblang/tabib/empu).
    //
    // Judul host ini PALING SEDIKIT butuh perbaikan dari ke-7 host -- cuma 1 dari 21 diganti
    // (cerminPertanyaan, konsisten lintas host). Cermin adalah host pertama/paling lama
    // diiterasi ("Pembaca Cermin Sukma") dan sudah punya kualifier jelas di hampir semua judul
    // sejak awal ("LAPIS DASAR (SIMPUL UTAMA)", "DUA KUTUB DALAM DIRIMU").
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- KILAS CERMIN (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "cermin", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "cermin", nomor = 1)
        if (body.tigaRetak.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF210D1E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.simbolCermin, tint = KelyraCoralPink, size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "TIGA KERETAKAN BATIN",
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraCoralPink,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Text(
                        text = "Kaca benggala menyingkap pola yang kerap kau sembunyikan dari pandangan luar.",
                        fontSize = 11.sp,
                        color = TextMuted,
                        modifier = Modifier.padding(vertical = 4.dp)
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    body.tigaRetak.forEachIndexed { idx, item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF2F102B))
                                .border(1.dp, KelyraCoralPink.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(20.dp)
                                            .clip(CircleShape)
                                            .background(KelyraCoralPink.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = "${idx + 1}", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = KelyraCoralPink)
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.retak,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraCoralPink
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = item.penyingkapan,
                                    fontSize = 12.sp,
                                    color = KelyraWarmCream,
                                    lineHeight = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        body.lapisPermukaan?.let { perm ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraMint.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.Cermin.lapisPermukaan, tint = KelyraMint, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "LAPIS PERMUKAAN", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Yang Orang Lihat:", fontSize = 10.sp, color = TextMuted)
                    Text(text = perm.yangOrangLihat, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Di Kelompok:", fontSize = 10.sp, color = TextMuted)
                    Text(text = perm.yangKauTunjukkanDiKelompok, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- WATAK KESEHARIAN & DUGAAN ASAL
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "cermin", nomor = 2)
        SectionCard(
            iconId = KelyraIconRegistry.Cermin.watakKeseharian, judul = "WATAK KESEHARIAN", aksen = KelyraGoldenYellow,
            tampilBila = adaIsi(body.watakKesehariaan)
        ) {
            BodyText(body.watakKesehariaan)
        }
        SectionCard(
            iconId = KelyraIconRegistry.Cermin.sifatDisimpan, judul = "SIFAT YANG DISIMPAN", aksen = KelyraElectricViolet, latar = Color(0xFF1E1035),
            tampilBila = adaIsi(body.sifatYangDisimpan)
        ) {
            BodyText(body.sifatYangDisimpan)
        }
        body.caraKauMeletup?.let { c ->
            SectionCard(
                iconId = KelyraIconRegistry.Cermin.caraMeletup, judul = "CARA KAU MELETUP", aksen = KelyraCoralPink,
                tampilBila = adaIsi(c.sisiMenyalakan, c.sisiMemadamkan, c.kondisiPemisah)
            ) {
                LabeledText("Sisi yang Menyalakan:", c.sisiMenyalakan, warnaNilai = KelyraCoralPink)
                LabeledText("Sisi yang Memadamkan:", c.sisiMemadamkan, warnaNilai = KelyraMint)
                LabeledText("Kapan Tiap Sisi Muncul:", c.kondisiPemisah)
            }
        }
        SectionCard(
            iconId = KelyraIconRegistry.Cermin.nasihatMeletup, judul = "NASIHAT MELETUP", aksen = KelyraMint, latar = Color(0xFF0C2420),
            tampilBila = adaIsi(body.nasihatMeletup)
        ) {
            BodyText(body.nasihatMeletup)
        }

        // dugaan_asal -- lihat doc comment arsitektur di atas fungsi ini. TIDAK diubah
        // strukturnya, cuma posisinya (tetap menutup Babak 2, sama seperti urutan makro
        // FASE 34 lama). FASE 49 (TAHAP XVIII) — d.bentukPencegahan (Tingkat Anak) DAN
        // d.rumah (Remaja/Dewasa) SALING MENIADAKAN per bacaan (ditentukan usia saat
        // bacaan dibuat) -- render salah satu, tidak pernah keduanya.
        body.dugaanAsal?.let { d ->
            SectionCard(
                iconId = KelyraIconRegistry.Cermin.dugaanAsal, judul = "DUGAAN ASAL", aksen = KelyraGoldenYellow, latar = Color(0xFF201335),
                tampilBila = adaIsi(d.pembuka) || d.rumah.isNotEmpty() || d.bentukPencegahan != null
            ) {
                if (d.sifatYangDitelusuri.isNotBlank()) {
                    LabeledText("Sifat yang Ditelusuri:", d.sifatYangDitelusuri, warnaNilai = KelyraGoldenYellow)
                }
                val pencegahan = d.bentukPencegahan
                if (pencegahan != null) {
                    BodyText(pencegahan.bingkaiWajib, tebal = FontWeight.Bold)
                    ItemBox {
                        LabeledText("Yang Dipantau:", pencegahan.sifatYangDipantau, warnaNilai = KelyraWarmCream)
                        LabeledText("Kondisi yang Menguatkan:", pencegahan.kondisiYangMenguatkan, warnaNilai = KelyraCoralPink)
                        LabeledText("Kondisi yang Meredakan:", pencegahan.kondisiYangMeredakan, warnaNilai = KelyraMint)
                    }
                    BodyText(d.penutup)
                    LabeledText("Yang Bisa Kau Lakukan Sekarang:", d.yangBisaKauLakukanSekarang, warnaNilai = KelyraGoldenYellow)
                } else {
                    BodyText(d.pembuka, tebal = FontWeight.Bold)
                    d.rumah
                        .filter { adaIsi(it.gambaran, it.yangKauPelajariDiSana) }
                        .forEachIndexed { i, rumah ->
                            ItemBox {
                                BodyText("${i + 1}. ${rumah.gambaran}", warna = KelyraWarmCream, tebal = FontWeight.Bold)
                                LabeledText("Yang Kau Pelajari di Sana:", rumah.yangKauPelajariDiSana, warnaNilai = KelyraMint)
                            }
                        }
                    BodyText(d.penutup)
                    LabeledText("Yang Bisa Kau Lakukan Sekarang:", d.yangBisaKauLakukanSekarang, warnaNilai = KelyraGoldenYellow)
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- LAPISAN LEBIH DALAM (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "cermin", nomor = 3)
        body.lapisTengah?.let { tengah ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.Cermin.lapisTengah, tint = KelyraElectricViolet, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "LAPIS TENGAH", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraElectricViolet)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Cara Memutus:", fontSize = 10.sp, color = TextMuted)
                    Text(text = tengah.caraKauMemutus, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Seberapa Kau Bertahan:", fontSize = 10.sp, color = TextMuted)
                    Text(text = tengah.seberapaKauBertahan, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Pagar Diri:", fontSize = 10.sp, color = TextMuted)
                    Text(text = tengah.diManaKauMemasangPagar, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                }
            }
        }

        // 4. Lapis Karya & Pintu Rezeki (bagian inti lama)
        body.lapisKarya?.let { karya ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Susulan Fase 2 -- tak ada ikon 24px khusus "lapis karya" di
                        // katalog. `kunci` dipilih karena bagian ini SECARA HARFIAH
                        // membahas "Pintu Rezeki" + "Cara Membukanya" (lihat field di
                        // bawah) -- kunci membuka pintu, kecocokan dari ISI field,
                        // bukan dari emoji 🌾 lama yang cuma dekorasi generik "panen".
                        KelyraIcon(id = KelyraIconRegistry.kunci, tint = KelyraGoldenYellow, size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LAPIS KARYA & PINTU REZEKI",
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraGoldenYellow,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(text = "Arah Panggilan:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = KelyraGoldenYellow)
                    Text(text = karya.panggilan, fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 18.sp)

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Pintu & Cara Membuka Rezeki:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = KelyraMint)
                    Text(text = "${karya.pintuRezeki} — ${karya.caraMembukanya}", fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 18.sp)

                    if (karya.keahlianYangBelumKaupakai.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Keahlian yang Belum Kaupakai:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = KelyraElectricViolet)
                        Text(text = karya.keahlianYangBelumKaupakai, fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 18.sp)
                    }

                    if (karya.hubunganmuDenganNilai.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(text = "Hubunganmu dengan Nilai & Pertukaran:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = KelyraCoralPink)
                        Text(text = karya.hubunganmuDenganNilai, fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 18.sp)
                    }
                }
            }
        }

        // 4. Lapis Dasar Simpul (bagian inti lama)
        body.lapisDasar?.let { dasar ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF190C28)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // `akar` dipilih karena field di bawah literal berjudul "Akar:
                        // ${dasar.akarnya}" -- kecocokan dari isi, bukan dari emoji
                        // 🗝️ lama.
                        KelyraIcon(id = KelyraIconRegistry.akar, tint = KelyraElectricViolet, size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "LAPIS DASAR (SIMPUL UTAMA)",
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraElectricViolet,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(text = dasar.namaSimpul, fontSize = 13.sp, fontWeight = FontWeight.Black, color = KelyraWarmCream)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Akar: ${dasar.akarnya}", fontSize = 12.sp, color = KelyraWarmCream.copy(alpha = 0.85f), lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Putaran Berulang: ${dasar.putaranBerulang}", fontSize = 12.sp, color = KelyraWarmCream.copy(alpha = 0.85f), lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Yang Telah Kaubayar: ${dasar.yangKaubayar}", fontSize = 12.sp, color = KelyraCoralPink, lineHeight = 18.sp)
                }
            }
        }

        ModulDuaKutub("DUA KUTUB DALAM DIRIMU", body.duaKutub)
        SectionCard(
            iconId = KelyraIconRegistry.Cermin.ambangNego, judul = "AMBANG NEGOSIASI", aksen = KelyraGoldenYellow,
            tampilBila = adaIsi(body.ambangNego)
        ) {
            BodyText(body.ambangNego)
        }
        ModulRisikoBilaDibiarkan("RISIKO BILA DIBIARKAN", body.risikoBilaDibiarkan)
        ModulTandaMundur("TANDA KAU SEDANG MUNDUR", body.tandaKauMundur)

        // Pantulan Utuh -- menutup Babak 3 sebagai sintesis lapisan-lapisan di atas,
        // sebelum masuk ke aksi (dipindah dari posisi paling akhir/penutup lama).
        if (body.pantulanUtuh.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF28183E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "PANTULAN UTUH KARAKTER",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = KelyraGoldenYellow
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "“${body.pantulanUtuh}”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = KelyraWarmCream,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 4 -- LAKU & LANGKAH (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "cermin", nomor = 4)
        if (body.lakuFajar.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraMint.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // `kalender` dipilih -- item.laku/waktunya/caranya di bawah
                        // persis pola "rencana bertahap harian" yang ikon ini rancang.
                        KelyraIcon(id = KelyraIconRegistry.kalender, tint = KelyraMint, size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            // Susulan 2026-09-04 -- BUG NYATA dilaporkan pemilik proyek dari
                            // device sungguhan: "terjadi overlap di hasil aruna part laku fajar
                            // dan pelepasan simpul." Judul ganda ini SENGAJA hiasan (isinya cuma
                            // body.lakuFajar, tidak ada field "pelepasan_simpul" terpisah di
                            // ArunaBody) -- diminta dipangkas jadi satu nama saja. Penyebab
                            // overlap SUNGGUHAN lebih mungkin di Row item.laku/item.waktunya di
                            // bawah (diperbaiki di susulan yang sama, lihat komentarnya).
                            text = "PELEPASAN SIMPUL",
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraMint,
                            fontWeight = FontWeight.Black
                        )
                    }
                    Spacer(modifier = Modifier.height(12.dp))

                    body.lakuFajar.forEachIndexed { idx, item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0F2624))
                                .border(1.dp, KelyraMint.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Column {
                                // Susulan 2026-09-04 -- item.laku TIDAK PERNAH dibatasi lebarnya
                                // sebelum ini (naskah AI sungguhan sering menghasilkan kalimat
                                // "laku" yang panjang, mis. "Menuliskan dulu apa yang mau
                                // dikatakan, sebelum benar-benar mengatakannya") -- di dalam Row
                                // bersama Spacer(weight(1f)) + item.waktunya, teks panjang bisa
                                // mendesak/bertumpuk dengan waktunya alih-alih meluruh ke baris
                                // baru. weight(1f, fill=false) di sini membiarkannya membungkus
                                // (wrap) ke baris berikutnya, waktunya tetap di ujung kanan atas.
                                Row(verticalAlignment = Alignment.Top) {
                                    // Susulan Fase 2 -- ikon di LUAR slot weight(1f, fill=false)
                                    // dengan sengaja: lebar tetap punya ikon (tidak ikut
                                    // membungkus), cuma teks item.laku yang mewarisi
                                    // penanganan overlap dari susulan 2026-09-04 di atas.
                                    KelyraIcon(
                                        id = KelyraIconRegistry.Cermin.lakuItem,
                                        tint = KelyraMint,
                                        size = 11.dp,
                                        modifier = Modifier.padding(top = 3.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = item.laku,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KelyraMint,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = item.waktunya,
                                        fontSize = 9.sp,
                                        color = KelyraGoldenYellow,
                                        textAlign = TextAlign.End
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = item.caranya, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Tanda Luruh: ${item.tandaLuruh}", fontSize = 10.sp, color = KelyraMint.copy(alpha = 0.8f))
                            }
                        }
                    }
                }
            }
        }

        ModulTanggaLatihan("TANGGA LATIHAN", body.tanggaLatihan)
        ModulYangKosongDalamDirimu(body.yangKosongDalamDirimu)
        ModulEmpatLensa(body.empatLensa)

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "cermin", nomor = 5)
        ModulTingkatKeyakinan(body.tingkatKeyakinan)
        ModulCerminPertanyaan(body.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
    }
}

// =========================================================================
// 3. HALMEONI BOMI (ID: comblang) - 2 INPUT RELASIONAL ASMARA
// =========================================================================
@Composable
fun BomiResultView(body: BomiBody) {
    // ==========================================================================================
    // FASE 52 (TAHAP XIX) — busur khusus comblang: kecocokan pasangan yang sudah serius.
    // Alur: (1) CITRA DI LUAR -- kilas awal -> (2) SISI ASLI KALIAN BERDUA -- kenal tiap orang
    // -> (3) TITIK GESEK -- gesekan memuncak -> (4) JALAN RUKUN & BERTUMBUH -- resolusi/aksi
    // -> (5) REFLEKSI PENUTUP. Bukan cetakan generik dipakai host lain -- lihat
    // docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX untuk arah tiap host (beda-beda per topik).
    //
    // Checklist ke-21 field BomiBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // panelSatuDariLuar, panelDuaSisiKamu, panelTigaSisiDia, panelEmpatTakTerucap, iramaHarian,
    // petaDuaSumbu, neracaKuasa, neracaMemberi, duaKutub, tandaKauMundur, risikoBilaDibiarkan,
    // cerminSilang, kunciPenakluk, pantanganMaut, lakuMerajut, tanggaLatihan, bahasaKasih,
    // pertumbuhanBersama, corakBenangJodoh, tingkatKeyakinan, cerminPertanyaan.
    //
    // TEMUAN dicatat (bukan dibiarkan, sesuai arahan pemilik "M2" di plan doc): iramaHarian
    // (tempo_kamu/tempo_dia/di_mana_bertabrakan) dan petaDuaSumbu (tempo_mu/fokus_mu/tempo_dia/
    // fokus_dia/jarak_dan_gesekannya) intinya SAMA sejak definisinya -- keduanya "tempo A vs B +
    // titik benturan", petaDuaSumbu cuma versi lebih kaya (+sumbu fokus). Belum digabung/dibedakan
    // di skema (di luar cakupan fase UI-only ini) -- ditempatkan berjauhan (satu di awal Titik
    // Gesek sbg sentuhan ringan, satu lebih dalam sbg pembahasan tempo+prioritas) supaya TIDAK
    // bersebelahan dan judulnya sengaja tidak lagi berbagi kata "sumbu". Perlu instruksi Tahap 3
    // yang membedakan fokus keduanya secara eksplisit -- direkomendasikan masuk FASE 59.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- CITRA DI LUAR (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "comblang", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "comblang", nomor = 1)
        body.panelSatuDariLuar?.let { p1 ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(
                        text = "YANG TERLIHAT, YANG SEBENARNYA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = KelyraCoralPink
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Yang Orang Lihat:", fontSize = 10.sp, color = TextMuted)
                    Text(text = p1.yangOrangLihat, fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 18.sp)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Yang Sebenarnya Terjadi:", fontSize = 10.sp, color = KelyraGoldenYellow)
                    Text(text = p1.yangSebenarnya, fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 18.sp)
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- SISI ASLI KALIAN BERDUA (kenal tiap orang)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "comblang", nomor = 2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            body.panelDuaSisiKamu?.let { kamu ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, KelyraMint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.figur, tint = KelyraMint, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "SISI KAMU", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Mendekat:", fontSize = 9.sp, color = TextMuted)
                        Text(text = kamu.caraKauMendekat, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Menarik Diri:", fontSize = 9.sp, color = TextMuted)
                        Text(text = kamu.saatKauMenarikDiri, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Lelah:", fontSize = 9.sp, color = TextMuted)
                        Text(text = kamu.saatKauLelah, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Batas Diri:", fontSize = 9.sp, color = TextMuted)
                        Text(text = kamu.batasYangKauJaga, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                    }
                }
            }

            body.panelTigaSisiDia?.let { dia ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.figur, tint = KelyraCoralPink, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "SISI DIA", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraCoralPink)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Mendekat:", fontSize = 9.sp, color = TextMuted)
                        Text(text = dia.caraKauMendekat, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Menarik Diri:", fontSize = 9.sp, color = TextMuted)
                        Text(text = dia.saatKauMenarikDiri, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Lelah:", fontSize = 9.sp, color = TextMuted)
                        Text(text = dia.saatKauLelah, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Batas Diri:", fontSize = 9.sp, color = TextMuted)
                        Text(text = dia.batasYangKauJaga, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                    }
                }
            }
        }

        if (body.panelEmpatTakTerucap.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1D1130)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.topeng, tint = KelyraElectricViolet, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "YANG BELUM TERUCAP",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Black,
                            color = KelyraElectricViolet
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    body.panelEmpatTakTerucap.forEachIndexed { idx, item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 3.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(text = "•", color = KelyraElectricViolet, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(text = item, fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 17.sp)
                        }
                    }
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- TITIK GESEK (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "comblang", nomor = 3)
        body.iramaHarian?.let { irama ->
            SectionCard(
                iconId = KelyraIconRegistry.jamPasir, judul = "BEDA KECEPATAN SEHARI-HARI", aksen = KelyraGoldenYellow,
                tampilBila = adaIsi(irama.tempoKamu, irama.tempoDia, irama.diManaBertabrakan)
            ) {
                Text(text = "Tempo Kamu: ${irama.tempoKamu}", fontSize = 11.sp, color = KelyraMint)
                Text(text = "Tempo Dia: ${irama.tempoDia}", fontSize = 11.sp, color = KelyraCoralPink)
                Spacer(modifier = Modifier.height(6.dp))
                Text(text = "Titik Tabrakan: ${irama.diManaBertabrakan}", fontSize = 12.sp, color = KelyraWarmCream, lineHeight = 17.sp)
            }
        }
        ModulPetaDuaSumbu("BEDA ARAH & PRIORITAS", body.petaDuaSumbu)
        SectionCard(iconId = KelyraIconRegistry.neraca, judul = "NERACA KUASA", aksen = KelyraGoldenYellow, tampilBila = adaIsi(body.neracaKuasa)) {
            BodyText(body.neracaKuasa)
        }
        body.neracaMemberi?.let { neraca ->
            SectionCard(
                iconId = KelyraIconRegistry.neraca, judul = "SIAPA LEBIH BANYAK MEMBERI", aksen = KelyraGoldenYellow,
                tampilBila = adaIsi(neraca.siapaMerasaLebihBanyakMemberi, neraca.yangSebenarnyaTerjadi)
            ) {
                Text(text = neraca.siapaMerasaLebihBanyakMemberi, fontSize = 11.sp, color = KelyraWarmCream)
                Text(text = "Kenyataan: ${neraca.yangSebenarnyaTerjadi}", fontSize = 11.sp, color = KelyraMint, lineHeight = 16.sp)
            }
        }
        ModulDuaKutub("DUA SISI YANG MUNCUL BERGANTIAN", body.duaKutub)
        ModulTandaMundur("TANDA KALIAN MULAI MENJAUH", body.tandaKauMundur)
        ModulRisikoBilaDibiarkan("RISIKO BILA DIBIARKAN", body.risikoBilaDibiarkan)

        // ---------------------------------------------------------------
        // BABAK 4 -- JALAN RUKUN & BERTUMBUH (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "comblang", nomor = 4)
        LakuHarianCard(dukunId = "comblang", laku = body.lakuHarian)
        ModulCerminSilang(body.cerminSilang, "MENEMUKAN JALAN TENGAH")

        if (body.kunciPenakluk.isNotEmpty() || body.pantanganMaut.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // DO
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0C261F)),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, KelyraMint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.centang, tint = KelyraMint, size = 12.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(text = "YANG MEMBUATNYA LULUH", fontSize = 10.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        body.kunciPenakluk.forEach { item ->
                            Text(text = "• ${item.laku}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                            Text(text = "Kenapa manjur: ${item.kenapaManjurPadanya}", fontSize = 9.sp, color = KelyraMint.copy(alpha = 0.8f))
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }

                // DON'T
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF2B0F1C)),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.silang, tint = KelyraCoralPink, size = 12.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(text = "YANG SEBAIKNYA DIHINDARI", fontSize = 10.sp, fontWeight = FontWeight.Black, color = KelyraCoralPink)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        body.pantanganMaut.forEach { item ->
                            Text(text = "• ${item.pantangan}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                            Text(text = "Dampak batin: ${item.yangTerjadiDiBatinnya}", fontSize = 9.sp, color = KelyraCoralPink.copy(alpha = 0.8f))
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    }
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.benangRajut,
            judul = "LANGKAH MERAWAT HUBUNGAN",
            aksen = KelyraMint,
            latar = Color(0xFF0C2420),
            tampilBila = body.lakuMerajut.any { adaIsi(it.laku, it.caranya, it.tandaMengendur) }
        ) {
            body.lakuMerajut
                .filter { adaIsi(it.laku, it.caranya, it.tandaMengendur) }
                .forEachIndexed { i, item ->
                    ItemBox(latar = Color(0xFF12352F)) {
                        BodyText(
                            "${i + 1}. ${item.laku}",
                            warna = KelyraWarmCream,
                            tebal = FontWeight.Bold
                        )
                        LabeledText("Caranya:", item.caranya)
                        LabeledText("Tanda Mengendur:", item.tandaMengendur, warnaNilai = KelyraMint)
                    }
                }
        }
        ModulTanggaLatihan("TANGGA LATIHAN", body.tanggaLatihan)

        body.bahasaKasih?.let { bk ->
            SectionCard(
                iconId = KelyraIconRegistry.kasih, judul = "BAHASA KASIH", aksen = KelyraMint,
                tampilBila = adaIsi(bk.caramuMemberi, bk.caraKauInginDiterima, bk.caraDiaMemberi, bk.caraDiaInginDiterima)
            ) {
                TwoColumnCards(
                    kiri = if (adaIsi(bk.caramuMemberi, bk.caraKauInginDiterima)) {
                        {
                            LabeledText("Caramu Memberi:", bk.caramuMemberi, warnaNilai = KelyraMint)
                            LabeledText("Cara Kau Ingin Diterima:", bk.caraKauInginDiterima, warnaNilai = KelyraMint)
                        }
                    } else null,
                    kanan = if (adaIsi(bk.caraDiaMemberi, bk.caraDiaInginDiterima)) {
                        {
                            LabeledText("Cara Dia Memberi:", bk.caraDiaMemberi, warnaNilai = KelyraCoralPink)
                            LabeledText("Cara Dia Ingin Diterima:", bk.caraDiaInginDiterima, warnaNilai = KelyraCoralPink)
                        }
                    } else null
                )
            }
        }
        SectionCard(iconId = KelyraIconRegistry.daun, judul = "PERTUMBUHAN BERSAMA", aksen = KelyraMint, tampilBila = adaIsi(body.pertumbuhanBersama)) {
            BodyText(body.pertumbuhanBersama)
        }

        // FASE 51 (TAHAP XVIII) — corak_benang_jodoh: memanfaatkan V_KESERASIAN_8 (Primbon
        // mod-8) + V_RANAH_LINTAS (BaZi liuhe/liuchong), dua sistem kecocokan yang sebelum
        // fase itu terhitung tapi tak pernah tersambung ke host manapun. Ditaruh sebagai
        // penutup Babak 4 -- semacam "kata akhir" pola kecocokan sebelum masuk refleksi.
        // (FASE 51 sempat merender dugaan_asal di sini juga, DICABUT atas permintaan eksplisit
        // pemilik -- "dugaan rumah hanya ada di ARUNA". corak_benang_jodoh TIDAK ikut dicabut.)
        body.corakBenangJodoh?.let { cbj ->
            SectionCard(
                iconId = KelyraIconRegistry.benangSimpul, judul = "POLA JODOH KALIAN", aksen = KelyraCoralPink, latar = Color(0xFF2A0F1E),
                tampilBila = adaIsi(cbj.corakMenyeluruh, cbj.titikHarmoniAlami, cbj.titikGesekAlami)
            ) {
                BodyText(cbj.corakMenyeluruh)
                if (adaIsi(cbj.titikHarmoniAlami)) {
                    LabeledText("Titik Harmoni Alami:", cbj.titikHarmoniAlami, warnaNilai = KelyraMint)
                }
                if (adaIsi(cbj.titikGesekAlami)) {
                    LabeledText("Titik Gesek Alami:", cbj.titikGesekAlami, warnaNilai = KelyraCoralPink)
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "comblang", nomor = 5)
        ModulTingkatKeyakinan(body.tingkatKeyakinan)
        ModulCerminPertanyaan(body.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
    }
}

// =========================================================================
// 4. OBAA HOSHI (ID: sinyal) - 2 INPUT RELASIONAL PDKT
// =========================================================================
@Composable
fun HoshiResultView(body: HoshiBody) {
    val context = LocalContext.current

    // ==========================================================================================
    // FASE 54 (TAHAP XIX) — busur khusus sinyal: membaca sinyal PDKT tahap awal. Alur:
    // (1) SKOR & RADAR -- kilas awal (tera utama, tera ranah) -> (2) MEMBACA DIA -- kenal
    // sinyalnya (pamor, topeng & isi, gerak terbaca, pola ketertarikanmu) -> (3) RISIKO SALAH
    // BACA -- ketegangan memuncak (dua tempo kalian, cermin silang, dua kutub, ambang
    // mengejarmu, risiko dibiarkan, tanda mundur) -> (4) LATIHAN & LANGKAH -- resolusi/aksi
    // (latihan diri, laku tujuh hari, kalimat pemantik, yang kosong dalam dirimu) ->
    // (5) REFLEKSI PENUTUP. Beda dari comblang (kecocokan pasangan MAPAN) -- sinyal soal
    // MEMBACA sinyal tahap awal, belum resmi jadi pasangan. Lihat docs/RENCANA_TAHAP_XV_XVIII.md
    // TAHAP XIX.
    //
    // Checklist ke-18 field HoshiBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // teraUtama, teraRanah, pamormu, gerakTerbaca, topengDanIsi, ambangMengejarmu, lakuTujuhHari,
    // kalimatPemantik, cerminSilang, duaTempoKalian, polaKetertarikanmu, latihanDiri,
    // risikoBilaDibiarkan, tandaKauMundur, duaKutub, yangKosongDalamDirimu, tingkatKeyakinan,
    // cerminPertanyaan.
    //
    // TEMUAN (diperiksa per arahan pemilik, "M2"): tidak ditemukan duplikat sejak-definisi
    // seperti komblang. "dua_tempo_kalian" memakai tipe PetaDuaSumbu yang SAMA dengan
    // "peta_dua_sumbu" comblang, tapi judulnya di sini SUDAH "DUA TEMPO KALIAN" -- tidak pernah
    // memakai kata "sumbu" sama sekali, jadi tidak ada tabrakan makna dengan bagian lain di sini.
    //
    // Judul di host ini TERNYATA SUDAH banyak yang jelas sejak awal (bahkan "DUA KUTUB DALAM
    // DIRIMU" di sini sudah punya kualifier "dalam dirimu" yang tadinya HILANG di comblang) --
    // cuma 3 dari 18 judul diganti: "AMBANG MENGEJARMU" (abstrak, per audit awal) ->
    // "KAPAN SAATNYA BERHENTI"; "CERMIN SILANG" -> "MENEMUKAN JALAN TENGAH" (konsisten dengan
    // comblang, modul generik yang sama); "CERMIN PERTANYAAN" -> "PERTANYAAN UNTUK
    // DIRENUNGKAN" (konsisten lintas host).
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- SKOR & RADAR (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "sinyal", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "sinyal", nomor = 1)
        body.teraUtama?.let { utama ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.kompas, tint = KelyraElectricViolet, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "RADAR TERA KECOCOKAN SINYAL",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Black,
                                color = KelyraElectricViolet
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .background(KelyraElectricViolet.copy(alpha = 0.2f))
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(text = "${utama.angka}%", fontSize = 14.sp, fontWeight = FontWeight.Black, color = KelyraElectricViolet)
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = utama.sebutan, fontSize = 13.sp, fontWeight = FontWeight.Black, color = KelyraWarmCream)
                    Text(text = utama.satuKalimat, fontSize = 12.sp, color = KelyraWarmCream.copy(alpha = 0.85f), lineHeight = 17.sp)

                    if (body.teraRanah.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        body.teraRanah.forEach { ranah ->
                            // Susulan 2026-09-04 -- pola risiko overlap yang SAMA seperti bug
                            // laku_fajar/pelepasan_simpul (cermin) yang dilaporkan pemilik
                            // proyek: `Arrangement.SpaceBetween` mengasumsikan kedua Text muat
                            // berdampingan, tapi `ranah.bunyinya` adalah teks AI bebas panjang
                            // -- kalau melebihi lebar tersisa, keduanya bisa saling bertumpuk di
                            // tengah, bukan meluruh ke baris baru. Diperbaiki dengan pola yang
                            // sama: label kiri diberi weight(1f) supaya membungkus (wrap),
                            // nilai kanan menyusul di baris sendiri kalau perlu.
                            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                                Text(text = ranah.ranah, fontSize = 11.sp, color = TextMuted)
                                Text(
                                    text = "${ranah.angka}% — ${ranah.bunyinya}",
                                    fontSize = 11.sp,
                                    color = KelyraWarmCream,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- MEMBACA DIA (kenal sinyalnya)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "sinyal", nomor = 2)
        body.pamormu?.let { pamor ->
            SectionCard(
                iconId = KelyraIconRegistry.kilau,
                judul = "PAMOR DAYA PIKATMU",
                aksen = KelyraGoldenYellow,
                latar = Color(0xFF201335),
                tampilBila = adaIsi(pamor.taraf, pamor.sebabnya, pamor.apaYangMenggesernya)
            ) {
                LabeledText("Taraf Pesonamu:", pamor.taraf, warnaNilai = KelyraGoldenYellow)
                LabeledText("Sebabnya:", pamor.sebabnya)
                LabeledText(
                    "Yang Menggesernya:",
                    pamor.apaYangMenggesernya,
                    warnaNilai = KelyraCoralPink
                )
            }
        }

        body.topengDanIsi?.let { topeng ->
            SectionCard(
                iconId = KelyraIconRegistry.topeng,
                judul = "TOPENG DAN ISI",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(topeng.yangIaTunjukkan, topeng.yangIaSimpan)
            ) {
                LabeledText("Yang Ia Tunjukkan:", topeng.yangIaTunjukkan)
                LabeledText("Yang Ia Simpan:", topeng.yangIaSimpan, warnaNilai = KelyraMint)
            }
        }

        if (body.gerakTerbaca.isNotEmpty()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1035)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.teropong, tint = KelyraGoldenYellow, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "GERAK-GERIK TERBACA", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraGoldenYellow)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    body.gerakTerbaca.forEach { item ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF281745))
                                .padding(12.dp)
                        ) {
                            Column {
                                Text(text = "Gerak: ${item.gerakYangKaulihat}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(text = "Artinya: ${item.artinya}", fontSize = 11.sp, color = KelyraMint)
                                if (item.bukanBerarti.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.Top) {
                                        KelyraIcon(
                                            id = KelyraIconRegistry.peringatan, tint = KelyraCoralPink,
                                            size = 11.dp, modifier = Modifier.padding(top = 2.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(text = "BUKAN BERARTI: ${item.bukanBerarti}", fontSize = 11.sp, color = KelyraCoralPink, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.putaran,
            judul = "POLA KETERTARIKANMU",
            aksen = KelyraCoralPink,
            tampilBila = adaIsi(body.polaKetertarikanmu)
        ) {
            BodyText(body.polaKetertarikanmu)
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- RISIKO SALAH BACA (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "sinyal", nomor = 3)
        body.duaTempoKalian?.let { dt ->
            SectionCard(
                iconId = KelyraIconRegistry.jamPasir,
                judul = "DUA TEMPO KALIAN",
                aksen = KelyraGoldenYellow,
                tampilBila = adaIsi(dt.tempoMu, dt.fokusMu, dt.tempoDia, dt.fokusDia, dt.jarakDanGesekannya)
            ) {
                TwoColumnCards(
                    kiri = if (adaIsi(dt.tempoMu, dt.fokusMu)) {
                        {
                            LabeledText("Tempomu:", dt.tempoMu, warnaNilai = KelyraMint)
                            LabeledText("Fokusmu:", dt.fokusMu, warnaNilai = KelyraMint)
                        }
                    } else null,
                    kanan = if (adaIsi(dt.tempoDia, dt.fokusDia)) {
                        {
                            LabeledText("Tempo Dia:", dt.tempoDia, warnaNilai = KelyraCoralPink)
                            LabeledText("Fokus Dia:", dt.fokusDia, warnaNilai = KelyraCoralPink)
                        }
                    } else null
                )
                LabeledText("Jarak & Gesekannya:", dt.jarakDanGesekannya)
            }
        }

        body.cerminSilang?.let { cs ->
            SectionCard(
                iconId = KelyraIconRegistry.simbolCermin,
                judul = "MENEMUKAN JALAN TENGAH",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(cs.yangIaCari, cs.yangKauBawaTanpaSadar, cs.bisaDilenturkan, cs.harusDiterima, cs.jalanTengahnya)
            ) {
                LabeledText("Yang Ia Cari:", cs.yangIaCari)
                LabeledText("Kau Bawa Tanpa Sadar:", cs.yangKauBawaTanpaSadar, warnaNilai = KelyraCoralPink)
                LabeledText("Bisa Dilenturkan:", cs.bisaDilenturkan, warnaNilai = KelyraMint)
                LabeledText("Harus Diterima:", cs.harusDiterima)
                LabeledText("Jalan Tengahnya:", cs.jalanTengahnya, warnaNilai = KelyraGoldenYellow)
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.duaKutub,
            judul = "DUA KUTUB DALAM DIRIMU",
            aksen = KelyraElectricViolet,
            latar = Color(0xFF1E1035),
            tampilBila = body.duaKutub.any { adaIsi(it.kutubA, it.kutubB, it.kondisiPemisah) }
        ) {
            body.duaKutub
                .filter { adaIsi(it.kutubA, it.kutubB, it.kondisiPemisah) }
                .forEach { kutub ->
                    ItemBox {
                        LabeledText("Kutub yang Sering Dipakai:", kutub.kutubA, warnaNilai = KelyraGoldenYellow)
                        LabeledText("Kutub Penyeimbang:", kutub.kutubB, warnaNilai = KelyraMint)
                        LabeledText("Kapan Tiap Sisi Muncul:", kutub.kondisiPemisah)
                    }
                }
        }

        body.ambangMengejarmu?.let { ambang ->
            SectionCard(
                iconId = KelyraIconRegistry.stop,
                judul = "KAPAN SAATNYA BERHENTI",
                aksen = KelyraCoralPink,
                tampilBila = adaIsi(ambang.sampaiManaKauBertahan, ambang.tandaUntukBerhenti)
            ) {
                LabeledText("Sampai Mana Kau Bertahan:", ambang.sampaiManaKauBertahan)
                LabeledText(
                    "Tanda untuk Berhenti:",
                    ambang.tandaUntukBerhenti,
                    warnaNilai = KelyraCoralPink
                )
            }
        }

        body.risikoBilaDibiarkan?.let { r ->
            SectionCard(
                iconId = KelyraIconRegistry.peringatan,
                judul = "RISIKO BILA DIBIARKAN",
                aksen = KelyraCoralPink,
                tampilBila = adaIsi(r.mekanisme, r.ongkos, r.penghenti)
            ) {
                LabeledText("Mekanismenya:", r.mekanisme)
                LabeledText("Ongkosnya:", r.ongkos, warnaNilai = KelyraCoralPink)
                LabeledText("Cara Menghentikannya:", r.penghenti, warnaNilai = KelyraMint)
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.panahTurun,
            judul = "TANDA KAU SEDANG MUNDUR",
            aksen = KelyraCoralPink,
            tampilBila = body.tandaKauMundur.any { it.isNotBlank() }
        ) {
            BulletList(body.tandaKauMundur, warna = KelyraCoralPink)
        }

        // ---------------------------------------------------------------
        // BABAK 4 -- LATIHAN & LANGKAH (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "sinyal", nomor = 4)
        LakuHarianCard(dukunId = "sinyal", laku = body.lakuHarian)
        SectionCard(
            iconId = KelyraIconRegistry.duduk,
            judul = "LATIHAN UNTUK DIRIMU SENDIRI",
            aksen = KelyraMint,
            latar = Color(0xFF0C2420),
            tampilBila = body.latihanDiri.any { adaIsi(it.laku, it.jenjang, it.tandaBerhasil) }
        ) {
            body.latihanDiri
                .filter { adaIsi(it.laku, it.jenjang, it.tandaBerhasil) }
                .forEach { langkah ->
                    ItemBox(latar = Color(0xFF12352F)) {
                        LabeledText("Jenjang:", langkah.jenjang, warnaNilai = KelyraGoldenYellow)
                        BodyText(langkah.laku, warna = KelyraWarmCream, tebal = FontWeight.Bold)
                        LabeledText("Tanda Berhasil:", langkah.tandaBerhasil, warnaNilai = KelyraMint)
                    }
                }
        }

        SectionCard(
            iconId = KelyraIconRegistry.kalender,
            judul = "LAKU TUJUH HARI",
            aksen = KelyraMint,
            latar = Color(0xFF0C2420),
            tampilBila = body.lakuTujuhHari.any { adaIsi(it.laku, it.caranya, it.tandaBerhasil) }
        ) {
            body.lakuTujuhHari
                .filter { adaIsi(it.laku, it.caranya, it.tandaBerhasil) }
                .forEachIndexed { i, langkah ->
                    ItemBox(latar = Color(0xFF12352F)) {
                        BodyText(
                            "${i + 1}. ${langkah.laku}",
                            warna = KelyraWarmCream,
                            tebal = FontWeight.Bold
                        )
                        LabeledText("Caranya:", langkah.caranya)
                        LabeledText("Tanda Berhasil:", langkah.tandaBerhasil, warnaNilai = KelyraMint)
                    }
                }
        }

        // Kalimat Pemantik Chat (Siap Pakai)
        body.kalimatPemantik?.let { pemantik ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0C2420)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraMint.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Susulan Fase 2 -- tak ada ikon "obrolan/kalimat pembuka" di
                            // katalog 54 ikon. `kunci` dipakai sebagai kompromi (kalimat ini
                            // "membuka" percakapan), dicatat sebagai gap jujur seperti
                            // Tingkat Keyakinan di Modul bersama.
                            KelyraIcon(id = KelyraIconRegistry.kunci, tint = KelyraMint, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "KALIMAT PEMANTIK INTERAKSI", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Kalimat Pemantik", pemantik.teks))
                                Toast.makeText(context, "Kalimat disalin!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Salin", tint = KelyraMint, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“${pemantik.teks}”",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Lepas saat: ${pemantik.lepasSaat}", fontSize = 10.sp, color = KelyraMint)
                    if (pemantik.janganDilepasBila.isNotBlank()) {
                        Text(text = "Jangan lepas bila: ${pemantik.janganDilepasBila}", fontSize = 10.sp, color = KelyraCoralPink)
                    }
                }
            }
        }

        body.yangKosongDalamDirimu?.let { yk ->
            SectionCard(
                iconId = KelyraIconRegistry.toples,
                judul = "YANG KOSONG DALAM DIRIMU",
                aksen = KelyraGoldenYellow,
                latar = Color(0xFF201335),
                tampilBila = adaIsi(yk.kapasitasYangBelumDiasah, yk.caraMeminjamnyaSementara)
            ) {
                LabeledText("Kapasitas Belum Diasah:", yk.kapasitasYangBelumDiasah)
                LabeledText("Cara Meminjamnya Sementara:", yk.caraMeminjamnyaSementara, warnaNilai = KelyraMint)
            }
        }

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "sinyal", nomor = 5)
        // Susulan 2026-09-04 -- diganti dari salinan inline (identik persis dengan
        // ModulTingkatKeyakinan) jadi panggilan langsung ke komponen bersama itu --
        // supaya perbaikan overlap yang dipasang di sana (weight(1f, fill=false) pada
        // item.bagian) otomatis berlaku di sini juga, tanpa dua tempat berbeda bisa
        // diam-diam menyimpang lagi ke depannya.
        ModulTingkatKeyakinan(body.tingkatKeyakinan)

        SectionCard(
            iconId = KelyraIconRegistry.tandaTanya,
            judul = "PERTANYAAN UNTUK DIRENUNGKAN",
            aksen = KelyraMint,
            tampilBila = body.cerminPertanyaan.any { it.isNotBlank() }
        ) {
            BulletList(body.cerminPertanyaan)
        }
    }
}

// =========================================================================
// 5. SABIA ZAHRA (ID: tabib) - 2 INPUT RELASIONAL KONFLIK
// =========================================================================
@Composable
fun ZahraResultView(body: ZahraBody) {
    val context = LocalContext.current

    // ==========================================================================================
    // FASE 55 (TAHAP XIX) — busur khusus tabib: pemulihan hubungan yang terluka. Alur:
    // (1) POTRET KALIAN SAAT INI -- kilas awal (benang kamu/dia, gambaran hubungan kalian) ->
    // (2) DI MANA LUKANYA BERMULA -- diagnosis (titik silang, beda irama, akar yang sebenarnya,
    // pola lama yang berulang) -> (3) LUKA SIAPA PUNYA SIAPA -- ketegangan memuncak (dua jenis
    // luka, neraca, pola jalinan, dua sisi bergantian, tanda mundur, risiko dibiarkan) ->
    // (4) JALAN MENENUN ULANG -- resolusi/aksi (menenun ulang, bahasa minta maaf, kalimat
    // penawar, tanda pemulihan bertahap) -> (5) REFLEKSI PENUTUP. Beda dari comblang (pasangan
    // MAPAN, belum tentu ada luka) -- tabib soal PEMULIHAN dari luka yang sudah terjadi. Lihat
    // docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX.
    //
    // Checklist ke-19 field ZahraBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // benangKamu, benangDia, titikSilang, bedaIrama, neracaLuka, simpulTertua, pantulanKalian,
    // menenunUlang, kalimatPenawar, akarYangSebenarnya, duaTenun, duaJenisLuka,
    // bahasaPermintaanMaaf, tandaPemulihanBertahap, risikoBilaDibiarkan, tandaKauMundur,
    // duaKutub, tingkatKeyakinan, cerminPertanyaan.
    //
    // TEMUAN (M2): tidak ada duplikat sejak-definisi antar field tabib sendiri. TAPI "neraca_luka"
    // (siapa_merasa_lebih_banyak_memberi/kenapa_itu_menumpuk) memakai KONSEP YANG SAMA PERSIS
    // dengan "neraca_memberi" comblang, cuma namanya diganti "luka" -- judulnya sekarang
    // disamakan gaya dengan comblang ("SIAPA MERASA LEBIH BANYAK MEMBERI") supaya jujur soal
    // isinya (bukan tentang wound sama sekali, tapi soal ketimpangan memberi).
    //
    // Host ini termasuk YANG BANYAK butuh perbaikan judul (6 dari 19) -- mendukung pola yang
    // mulai terlihat sejak FASE 52-54: host "romantis-matang" (comblang, tabib) lebih rawan
    // judul abstrak/metafora berlebihan dibanding host "analitis" (saudagar, sinyal). "BENANG
    // KAMU/DIA", "MENENUN ULANG HUBUNGAN", "KALIMAT PENAWAR LUKA" dipertahankan -- metafora
    // benang/tenun sudah mapan DI DALAM host ini sendiri (dipakai berulang, konsisten), beda
    // dengan "SIMPUL TERTUA"/"DUA TENUN"/"PANTULAN KALIAN BERDUA"/"NERACA LUKA" yang masih
    // gagal uji tebak-isi-sebelum-baca walau ikut kosakata yang sama.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- POTRET KALIAN SAAT INI (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "tabib", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "tabib", nomor = 1)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            body.benangKamu?.let { kamu ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, KelyraMint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.benangRajut, tint = KelyraMint, size = 12.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(text = "BENANG KAMU", fontSize = 10.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = kamu.warna, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Menegang:", fontSize = 9.sp, color = TextMuted)
                        Text(text = kamu.saatMenegang, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Membeku:", fontSize = 9.sp, color = TextMuted)
                        Text(text = kamu.saatMembeku, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                    }
                }
            }

            body.benangDia?.let { dia ->
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                    modifier = Modifier
                        .weight(1f)
                        .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.benangRajut, tint = KelyraCoralPink, size = 12.dp)
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(text = "BENANG DIA", fontSize = 10.sp, fontWeight = FontWeight.Black, color = KelyraCoralPink)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = dia.warna, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Menegang:", fontSize = 9.sp, color = TextMuted)
                        Text(text = dia.saatMenegang, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(text = "Saat Membeku:", fontSize = 9.sp, color = TextMuted)
                        Text(text = dia.saatMembeku, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                    }
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.ombak,
            judul = "GAMBARAN HUBUNGAN KALIAN",
            aksen = KelyraMint,
            tampilBila = adaIsi(body.pantulanKalian)
        ) {
            BodyText(body.pantulanKalian)
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- DI MANA LUKANYA BERMULA (diagnosis)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "tabib", nomor = 2)
        body.titikSilang?.let { silang ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF200F2E)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.peringatan, tint = KelyraElectricViolet, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "TITIK SILANG GESEKAN", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraElectricViolet)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Area Sensitif: ${silang.diMana}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                    Text(text = "Akar: ${silang.kenapaDiSitu}", fontSize = 11.sp, color = KelyraWarmCream.copy(alpha = 0.85f), lineHeight = 16.sp)

                    body.bedaIrama?.let { irama ->
                        Spacer(modifier = Modifier.height(10.dp))
                        // FASE 2 — kedua tempo sebelumnya dibuang; hanya dampak benturannya
                        // yang tampil, sehingga pembaca tak pernah tahu tempo siapa yang mana.
                        Text(text = "Tempo Kamu: ${irama.tempomu}", fontSize = 11.sp, color = KelyraMint, lineHeight = 16.sp)
                        Text(text = "Tempo Dia: ${irama.tempoDia}", fontSize = 11.sp, color = KelyraCoralPink, lineHeight = 16.sp)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(text = "Dampak Benturan: ${irama.yangTerjadiSaatBertemu}", fontSize = 11.sp, color = KelyraCoralPink, lineHeight = 16.sp)
                    }
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.akar,
            judul = "AKAR YANG SEBENARNYA",
            aksen = KelyraCoralPink,
            latar = Color(0xFF2A1010),
            tampilBila = adaIsi(body.akarYangSebenarnya)
        ) {
            BodyText(body.akarYangSebenarnya)
        }

        body.simpulTertua?.let { simpul ->
            SectionCard(
                iconId = KelyraIconRegistry.jangkar,
                judul = "POLA LAMA YANG TERUS BERULANG",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(simpul.bentuknya, simpul.sejakPolaIniMuncul)
            ) {
                LabeledText("Bentuknya:", simpul.bentuknya)
                LabeledText("Muncul Dalam Keadaan:", simpul.sejakPolaIniMuncul)
            }
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- LUKA SIAPA PUNYA SIAPA (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "tabib", nomor = 3)
        body.duaJenisLuka?.let { dl ->
            SectionCard(
                iconId = KelyraIconRegistry.perban,
                judul = "DUA JENIS LUKA",
                aksen = KelyraGoldenYellow,
                latar = Color(0xFF201335),
                tampilBila = adaIsi(dl.lukaYangKauBawaSendiri, dl.lukaDariHubunganIni)
            ) {
                LabeledText("Kau Bawa Sendiri (sebelum hubungan ini):", dl.lukaYangKauBawaSendiri)
                LabeledText("Lahir dari Hubungan Ini:", dl.lukaDariHubunganIni, warnaNilai = KelyraCoralPink)
            }
        }

        body.neracaLuka?.let { neraca ->
            SectionCard(
                iconId = KelyraIconRegistry.neraca,
                judul = "SIAPA MERASA LEBIH BANYAK MEMBERI",
                aksen = KelyraGoldenYellow,
                latar = Color(0xFF201335),
                tampilBila = adaIsi(neraca.siapaMerasaLebihBanyakMemberi, neraca.kenapaItuMenumpuk)
            ) {
                LabeledText("Yang Merasa Lebih Banyak Memberi:", neraca.siapaMerasaLebihBanyakMemberi)
                LabeledText("Kenapa Itu Menumpuk:", neraca.kenapaItuMenumpuk, warnaNilai = KelyraCoralPink)
            }
        }

        body.duaTenun?.let { dt ->
            SectionCard(
                iconId = KelyraIconRegistry.benangRajut,
                judul = "POLA JALINAN KALIAN",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(dt.polanyaKalauDisatukan, dt.titikKuatTenunan, dt.titikRapuhTenunan)
            ) {
                LabeledText("Polanya Kalau Disatukan:", dt.polanyaKalauDisatukan)
                LabeledText("Titik Kuat:", dt.titikKuatTenunan, warnaNilai = KelyraMint)
                LabeledText("Titik Rapuh:", dt.titikRapuhTenunan, warnaNilai = KelyraCoralPink)
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.duaKutub,
            judul = "DUA SISI YANG MUNCUL BERGANTIAN",
            aksen = KelyraElectricViolet,
            latar = Color(0xFF1E1035),
            tampilBila = body.duaKutub.any { adaIsi(it.kutubA, it.kutubB, it.kondisiPemisah) }
        ) {
            body.duaKutub
                .filter { adaIsi(it.kutubA, it.kutubB, it.kondisiPemisah) }
                .forEach { kutub ->
                    ItemBox {
                        LabeledText("Kutub yang Sering Dipakai:", kutub.kutubA, warnaNilai = KelyraGoldenYellow)
                        LabeledText("Kutub Penyeimbang:", kutub.kutubB, warnaNilai = KelyraMint)
                        LabeledText("Kapan Tiap Sisi Muncul:", kutub.kondisiPemisah)
                    }
                }
        }

        SectionCard(
            iconId = KelyraIconRegistry.panahTurun,
            judul = "TANDA KALIAN SEDANG MUNDUR",
            aksen = KelyraCoralPink,
            tampilBila = body.tandaKauMundur.any { it.isNotBlank() }
        ) {
            BulletList(body.tandaKauMundur, warna = KelyraCoralPink)
        }

        body.risikoBilaDibiarkan?.let { r ->
            SectionCard(
                iconId = KelyraIconRegistry.peringatan,
                judul = "RISIKO BILA DIBIARKAN",
                aksen = KelyraCoralPink,
                tampilBila = adaIsi(r.mekanisme, r.ongkos, r.penghenti)
            ) {
                LabeledText("Mekanismenya:", r.mekanisme)
                LabeledText("Ongkosnya:", r.ongkos, warnaNilai = KelyraCoralPink)
                LabeledText("Cara Menghentikannya:", r.penghenti, warnaNilai = KelyraMint)
            }
        }

        // ---------------------------------------------------------------
        // BABAK 4 -- JALAN MENENUN ULANG (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "tabib", nomor = 4)
        LakuHarianCard(dukunId = "tabib", laku = body.lakuHarian)
        SectionCard(
            iconId = KelyraIconRegistry.daun,
            judul = "MENENUN ULANG HUBUNGAN",
            aksen = KelyraMint,
            latar = Color(0xFF0C2420),
            tampilBila = body.menenunUlang.any { adaIsi(it.langkah, it.kapan, it.tandaReda) }
        ) {
            body.menenunUlang
                .filter { adaIsi(it.langkah, it.kapan, it.tandaReda) }
                .forEachIndexed { i, langkah ->
                    ItemBox(latar = Color(0xFF12352F)) {
                        BodyText(
                            "${i + 1}. ${langkah.langkah}",
                            warna = KelyraWarmCream,
                            tebal = FontWeight.Bold
                        )
                        LabeledText("Kapan:", langkah.kapan)
                        LabeledText("Tanda Mereda:", langkah.tandaReda, warnaNilai = KelyraMint)
                    }
                }
        }

        body.bahasaPermintaanMaaf?.let { bm ->
            SectionCard(
                iconId = KelyraIconRegistry.maaf,
                judul = "BAHASA PERMINTAAN MAAF",
                aksen = KelyraMint,
                tampilBila = adaIsi(bm.caramuPalingPas, bm.caraDiaPalingPas)
            ) {
                TwoColumnCards(
                    kiri = if (adaIsi(bm.caramuPalingPas)) {
                        { LabeledText("Caramu Paling Pas:", bm.caramuPalingPas, warnaNilai = KelyraMint) }
                    } else null,
                    kanan = if (adaIsi(bm.caraDiaPalingPas)) {
                        { LabeledText("Cara Dia Paling Pas:", bm.caraDiaPalingPas, warnaNilai = KelyraCoralPink) }
                    } else null
                )
            }
        }

        body.kalimatPenawar?.let { penawar ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0F2624)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraMint.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.perban, tint = KelyraMint, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "KALIMAT PENAWAR LUKA", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                        }
                        IconButton(
                            onClick = {
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Kalimat Penawar", penawar.teks))
                                Toast.makeText(context, "Kalimat penawar disalin!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Salin", tint = KelyraMint, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“${penawar.teks}”",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 20.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Kapan diucapkan: ${penawar.lepasSaat}", fontSize = 10.sp, color = KelyraMint)
                    if (penawar.janganDilepasBila.isNotBlank()) {
                        Text(text = "Jangan dipakai bila: ${penawar.janganDilepasBila}", fontSize = 10.sp, color = KelyraCoralPink)
                    }
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.tunas,
            judul = "TANDA PEMULIHAN BERTAHAP",
            aksen = KelyraMint,
            latar = Color(0xFF0C2420),
            tampilBila = body.tandaPemulihanBertahap.any { adaIsi(it.tahap, it.tandanya) }
        ) {
            body.tandaPemulihanBertahap
                .filter { adaIsi(it.tahap, it.tandanya) }
                .forEach { tanda ->
                    ItemBox(latar = Color(0xFF12352F)) {
                        LabeledText("Tahap:", tanda.tahap, warnaNilai = KelyraGoldenYellow)
                        BodyText(tanda.tandanya)
                    }
                }
        }

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "tabib", nomor = 5)
        // Susulan 2026-09-04 -- diganti dari salinan inline (identik persis dengan
        // ModulTingkatKeyakinan) jadi panggilan langsung ke komponen bersama itu --
        // supaya perbaikan overlap yang dipasang di sana (weight(1f, fill=false) pada
        // item.bagian) otomatis berlaku di sini juga, tanpa dua tempat berbeda bisa
        // diam-diam menyimpang lagi ke depannya.
        ModulTingkatKeyakinan(body.tingkatKeyakinan)

        SectionCard(
            iconId = KelyraIconRegistry.tandaTanya,
            judul = "PERTANYAAN UNTUK DIRENUNGKAN",
            aksen = KelyraMint,
            tampilBila = body.cerminPertanyaan.any { it.isNotBlank() }
        ) {
            BulletList(body.cerminPertanyaan)
        }
    }
}

// =========================================================================
// 6. PAPO AMANZI (ID: pimpinan) - 2 INPUT RELASIONAL HIERARKI
// =========================================================================
@Composable
fun AmanziResultView(body: AmanziBody) {
    val context = LocalContext.current

    // ==========================================================================================
    // FASE 56 (TAHAP XIX) — busur khusus pimpinan: kepemimpinan & pola berulang dengan atasan.
    // Alur: (1) BAGAIMANA KAU DILIHAT -- kilas awal (posisimu, dirimu dilihat dari atas) ->
    // (2) MENGENAL SANG PEMIMPIN -- baca atasannya (rasi atasan, yang ditakutkan pemimpinmu) ->
    // (3) POLA YANG TERUS BERULANG -- ketegangan memuncak (pola berulang, kenapa selalu begini,
    // jebakan tersembunyi, batas toleransimu, beda arah & prioritas, menemukan jalan tengah,
    // tanda mundur) -> (4) ARAH YANG BENAR -- resolusi/aksi (siasat yang mempan, kemampuan yang
    // perlu dibangun, naskah 1 halaman, tangga latihan, empat lensa) -> (5) REFLEKSI PENUTUP.
    // Bukan cetakan generik host lain -- busur ini dari topik hierarki atasan-bawahan itu
    // sendiri. Lihat docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX.
    //
    // Checklist ke-18 field AmanziBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // posisimuSekarang, rasiSangPemimpin, arahAngin, pusaranYangBerulang, arahYangBenar,
    // karangTersembunyi, batasDagumu, naskahSatuHalaman, kenapaSelaluBegini,
    // kemampuanYangPerluKauBangun, dirimuDilihatDariAtas, petaDuaSumbu, cerminSilang,
    // tanggaLatihan, tandaKauMundur, empatLensa, tingkatKeyakinan, cerminPertanyaan.
    //
    // TEMUAN (M2): "peta_dua_sumbu" host ini memakai tipe PetaDuaSumbu yang SAMA dengan
    // comblang/tabib -- judul disamakan ("BEDA ARAH & PRIORITAS") untuk konsistensi. Tidak ada
    // duplikat BARU sejak-definisi khusus host ini.
    //
    // Judul host ini TERNYATA tidak sesederhana saudagar/sinyal walau sama-sama topik
    // "pekerjaan" -- 8 dari 18 diganti (mirip tabib). Beda dari saudagar yang bahasanya
    // langsung ("MEDAN KERJA", "TITIK KURAS"), pimpinan banyak memakai metafora alam yang
    // tidak instan dipahami ("ARAH ANGIN", "PUSARAN", "KARANG TERSEMBUNYI", "DAGU") --
    // memperhalus hipotesis dari FASE 52-55: bukan soal "romantis vs analitis", tapi soal
    // host mana yang condong ke metafora alam/tubuh vs bahasa kerja yang lugas.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- BAGAIMANA KAU DILIHAT (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "pimpinan", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "pimpinan", nomor = 1)
        body.posisimuSekarang?.let { pos ->
            SectionCard(
                iconId = KelyraIconRegistry.figur, judul = "POSISIMU", aksen = KelyraMint,
                tampilBila = adaIsi(pos.terbacaSebagai, pos.yangBelumIaLihat)
            ) {
                LabeledText("Terbaca Sebagai:", pos.terbacaSebagai)
                LabeledText("Belum Ia Sadari:", pos.yangBelumIaLihat, warnaNilai = KelyraGoldenYellow)
            }
        }

        SectionCard(iconId = KelyraIconRegistry.teropong, judul = "DIRIMU DILIHAT DARI ATAS", aksen = KelyraElectricViolet, tampilBila = adaIsi(body.dirimuDilihatDariAtas)) {
            BodyText(body.dirimuDilihatDariAtas)
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- MENGENAL SANG PEMIMPIN (baca atasannya)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "pimpinan", nomor = 2)
        body.rasiSangPemimpin?.let { rasi ->
            SectionCard(
                iconId = KelyraIconRegistry.mahkota, judul = "RASI ATASAN", aksen = KelyraGoldenYellow,
                tampilBila = adaIsi(rasi.caraIaMemutus, rasi.caraIaMenilaiOrang, rasi.saatIaTertekan)
            ) {
                LabeledText("Cara Memutus:", rasi.caraIaMemutus)
                LabeledText("Cara Menilai Orang:", rasi.caraIaMenilaiOrang)
                LabeledText("Saat Tertekan:", rasi.saatIaTertekan, warnaNilai = KelyraCoralPink)
            }
        }

        body.arahAngin?.let { angin ->
            SectionCard(
                iconId = KelyraIconRegistry.peringatan,
                judul = "YANG DITAKUTKAN PEMIMPINMU",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(angin.yangIaTakutkan, angin.tandanyaApa)
            ) {
                LabeledText("Yang Ia Takutkan:", angin.yangIaTakutkan)
                LabeledText("Tandanya Apa:", angin.tandanyaApa, warnaNilai = KelyraGoldenYellow)
            }
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- POLA YANG TERUS BERULANG (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "pimpinan", nomor = 3)
        body.pusaranYangBerulang?.let { pusaran ->
            SectionCard(
                iconId = KelyraIconRegistry.putaran,
                judul = "POLA YANG TERUS BERULANG",
                aksen = KelyraCoralPink,
                tampilBila = adaIsi(pusaran.pola, pusaran.kenapaTerulangDenganAtasanBerbeda)
            ) {
                LabeledText("Polanya:", pusaran.pola)
                LabeledText(
                    "Kenapa Terulang dengan Atasan Berbeda:",
                    pusaran.kenapaTerulangDenganAtasanBerbeda,
                    warnaNilai = KelyraCoralPink
                )
            }
        }

        SectionCard(iconId = KelyraIconRegistry.jangkar, judul = "KENAPA SELALU BEGINI", aksen = KelyraCoralPink, tampilBila = adaIsi(body.kenapaSelaluBegini)) {
            BodyText(body.kenapaSelaluBegini)
        }

        SectionCard(iconId = KelyraIconRegistry.peringatan, judul = "JEBAKAN TERSEMBUNYI", aksen = KelyraCoralPink, tampilBila = body.karangTersembunyi.isNotEmpty()) {
            body.karangTersembunyi.forEach { karang ->
                Text(text = "Jebakan: ${karang.jebakan}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraCoralPink)
                Text(text = "Dampak: ${karang.akibatYangTakTerlihat}", fontSize = 10.sp, color = KelyraCoralPink.copy(alpha = 0.8f))
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        body.batasDagumu?.let { batas ->
            SectionCard(
                iconId = KelyraIconRegistry.perisai,
                judul = "BATAS TOLERANSIMU",
                aksen = KelyraMint,
                tampilBila = adaIsi(batas.sampaiManaKauMengalah, batas.kapanKauBolehMenuntut)
            ) {
                LabeledText("Sampai Mana Kau Mengalah:", batas.sampaiManaKauMengalah)
                LabeledText(
                    "Kapan Kau Boleh Menuntut:",
                    batas.kapanKauBolehMenuntut,
                    warnaNilai = KelyraMint
                )
            }
        }

        ModulPetaDuaSumbu("BEDA ARAH & PRIORITAS", body.petaDuaSumbu)
        ModulCerminSilang(body.cerminSilang, "MENEMUKAN JALAN TENGAH")
        ModulTandaMundur("TANDA KAU SEDANG MUNDUR", body.tandaKauMundur)

        // ---------------------------------------------------------------
        // BABAK 4 -- ARAH YANG BENAR (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "pimpinan", nomor = 4)
        LakuHarianCard(dukunId = "pimpinan", laku = body.lakuHarian)
        SectionCard(iconId = KelyraIconRegistry.kompas, judul = "SIASAT YANG MEMPAN", aksen = KelyraMint, tampilBila = body.arahYangBenar.isNotEmpty()) {
            body.arahYangBenar.forEach { item ->
                Text(text = "Siasat: ${item.siasat}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = KelyraMint)
                Text(text = "Cara: ${item.caranya}", fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 16.sp)
                if (item.kenapaMempanPadaLangitIni.isNotBlank()) {
                    Text(text = "Kenapa Mempan: ${item.kenapaMempanPadaLangitIni}", fontSize = 11.sp, color = TextMuted, lineHeight = 16.sp)
                }
                Spacer(modifier = Modifier.height(6.dp))
            }
        }

        SectionCard(iconId = KelyraIconRegistry.tangga, judul = "KEMAMPUAN YANG PERLU KAU BANGUN", aksen = KelyraGoldenYellow, tampilBila = adaIsi(body.kemampuanYangPerluKauBangun)) {
            BodyText(body.kemampuanYangPerluKauBangun)
        }

        body.naskahSatuHalaman?.let { memo ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1B1432)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.gulungan, tint = KelyraGoldenYellow, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "NASKAH 1 HALAMAN SIAP PAKAI", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraGoldenYellow)
                        }
                        IconButton(
                            onClick = {
                                val textToCopy = "Kepada: ${memo.kepada}\nPerkara: ${memo.perkara}\n\nKeadaan:\n${memo.keadaan}\n\nDua Jalan:\n${memo.duaJalan}\n\nUsulku:\n${memo.usulku}\n\nYang Dibutuhkan:\n${memo.yangKubutuh}"
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Naskah 1 Halaman", textToCopy))
                                Toast.makeText(context, "Naskah 1 halaman disalin!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Salin", tint = KelyraGoldenYellow, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Perkara: ${memo.perkara}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                    Text(text = "Keadaan: ${memo.keadaan}", fontSize = 11.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = "Dua Pilihan Solusi: ${memo.duaJalan}", fontSize = 11.sp, color = KelyraMint)
                    Text(text = "Rekomendasi: ${memo.usulku}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraGoldenYellow)
                    Text(text = "Keputusan Dibutuhkan: ${memo.yangKubutuh}", fontSize = 10.sp, color = KelyraCoralPink)
                }
            }
        }

        ModulTanggaLatihan("TANGGA LATIHAN", body.tanggaLatihan)
        ModulEmpatLensa(body.empatLensa)

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "pimpinan", nomor = 5)
        ModulTingkatKeyakinan(body.tingkatKeyakinan)
        ModulCerminPertanyaan(body.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
    }
}

// =========================================================================
// 7. NANNA SIRIUS (ID: saudagar) - 1 INPUT INDIVIDUAL KARIER
// =========================================================================
@Composable
fun SiriusResultView(body: SiriusBody) {
    // ==========================================================================================
    // FASE 53 (TAHAP XIX) — busur khusus saudagar: karier & rezeki. Alur: (1) MODAL ALAMI --
    // kilas awal (empat cahaya, sisi paling redup, benang merah) -> (2) CARA KAU BEKERJA --
    // kenal pola kerjamu (medan kerja, daya tahan, cara menakar diri) -> (3) TITIK MENTOK --
    // ketegangan memuncak (titik kuras, simpul arah, kapasitas vs ambisi, plafon & pengungkit,
    // tanda mundur) -> (4) YANG BELUM DIJUAL & LANGKAH MAJU -- resolusi/aksi (keahlian belum
    // terjual, arah rezeki, kunci pergeseran, yang kosong dalam dirimu, tangga latihan, empat
    // lensa) -> (5) REFLEKSI PENUTUP. Bukan cetakan generik comblang -- busur ini dari topik
    // karier itu sendiri. Lihat docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX.
    //
    // Checklist ke-19 field SiriusBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // empatCahaya, cahayaPalingRedup, medanKerjamu, dayaTahanmu, titikKurasKariermu,
    // caramuMenakarDiri, benangMerahKariermu, simpulArah, kunciPergeseran,
    // plafonDanPengungkitnya, keahlianYangBelumKaujual, kapasitasVsAmbisi, arahRezeki,
    // empatLensa, tanggaLatihan, tandaKauMundur, yangKosongDalamDirimu, tingkatKeyakinan,
    // cerminPertanyaan.
    //
    // TEMUAN (diperiksa per arahan pemilik, "M2" di plan doc): TIDAK ditemukan field yang
    // intinya sama sejak definisi skema di host ini -- titik_kuras (kelelahan energi),
    // simpul_arah (macet arah), plafon_dan_pengungkitnya (plafon struktural + risiko
    // dibiarkan), kapasitas_vs_ambisi (jarak skill) semuanya diagnosis BERBEDA meski
    // sama-sama "kenapa belum maju". Beda dari komblang (irama_harian vs peta_dua_sumbu),
    // saudagar tidak punya pasangan field yang tumpang tindih sejak definisinya.
    //
    // Judul yang SUDAH cukup jelas sejak awal (bahasa karier lugas, bukan metafora
    // romantis comblang) sengaja TIDAK diubah -- cuma "CERMIN PERTANYAAN" yang diganti,
    // konsisten dengan perbaikan yang sama di comblang (masalahnya generik lintas host,
    // bukan spesifik satu host).
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- MODAL ALAMI (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "saudagar", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "saudagar", nomor = 1)
        body.empatCahaya?.let { cahaya ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.kilau, tint = KelyraGoldenYellow, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "EMPAT CAHAYA BINTANG KARIER & REZEKI", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraGoldenYellow)
                    }
                    Spacer(modifier = Modifier.height(10.dp))

                    cahaya.cahayaGairah?.let {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KelyraIcon(id = KelyraIconRegistry.petir, tint = KelyraCoralPink, size = 12.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Gairah (${it.terang}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraCoralPink)
                            }
                        }
                        Text(text = it.isi, fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        if (it.tampakSaat.isNotBlank()) {
                            Text(text = "Tampak Saat: ${it.tampakSaat}", fontSize = 10.sp, color = TextMuted, lineHeight = 14.sp)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // FASE 1 — cahaya kedua dari empat; sebelumnya dilewati sehingga kartu
                    // "EMPAT CAHAYA" sebenarnya hanya menampilkan tiga.
                    cahaya.cahayaPanggilan?.let {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KelyraIcon(id = KelyraIconRegistry.kompas, tint = KelyraElectricViolet, size = 12.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Panggilan (${it.terang}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraElectricViolet)
                            }
                        }
                        Text(text = "${it.isi} — Dibutuhkan oleh: ${it.dibutuhkanOleh}", fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    cahaya.cahayaRezeki?.let {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KelyraIcon(id = KelyraIconRegistry.kunci, tint = KelyraMint, size = 12.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Pintu Rezeki (${it.terang}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraMint)
                            }
                        }
                        Text(text = "${it.isi} — Bidang: ${it.bidang}", fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    cahaya.cahayaKeahlian?.let {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                KelyraIcon(id = KelyraIconRegistry.kristal, tint = KelyraGoldenYellow, size = 12.dp)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = "Keahlian (${it.terang}%)", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraGoldenYellow)
                            }
                        }
                        Text(text = "${it.isi} — ${it.caraMemakainya}", fontSize = 11.sp, color = KelyraWarmCream, lineHeight = 15.sp)
                    }
                }
            }
        }

        body.cahayaPalingRedup?.let { redup ->
            SectionCard(
                // Susulan -- ikon ini sengaja SAMA dengan Cermin.nasihatMeletup: sudah
                // dicatat sejak katalog ikon dibuat sebagai pemakaian ulang bertujuan
                // ("Bisa dipakai ulang persis untuk 'Cahaya Paling Redup' milik saudagar").
                iconId = KelyraIconRegistry.Cermin.nasihatMeletup,
                judul = "CAHAYA PALING REDUP",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(redup.yangMana, redup.kenapaBelumMenyala, redup.apaYangMenyalakannya)
            ) {
                LabeledText("Yang Mana:", redup.yangMana)
                LabeledText("Kenapa Belum Menyala:", redup.kenapaBelumMenyala)
                LabeledText("Yang Menyalakannya:", redup.apaYangMenyalakannya, warnaNilai = KelyraMint)
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.kompas,
            judul = "BENANG MERAH KARIERMU",
            aksen = KelyraGoldenYellow,
            latar = Color(0xFF1E1035),
            tampilBila = adaIsi(body.benangMerahKariermu)
        ) {
            BodyText(body.benangMerahKariermu)
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- CARA KAU BEKERJA (kenal pola kerjamu)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "saudagar", nomor = 2)
        body.medanKerjamu?.let { medan ->
            SectionCard(
                iconId = KelyraIconRegistry.daun, judul = "MEDAN KERJA", aksen = KelyraMint,
                tampilBila = adaIsi(medan.kauHidupDi, medan.kauLayuDi, medan.peranmuDiTim)
            ) {
                LabeledText("Kau Hidup Di:", medan.kauHidupDi)
                LabeledText("Kau Layu Di:", medan.kauLayuDi, warnaNilai = KelyraCoralPink)
                LabeledText("Peranmu di Tim:", medan.peranmuDiTim)
            }
        }

        body.dayaTahanmu?.let { daya ->
            SectionCard(
                iconId = KelyraIconRegistry.perisai,
                judul = "DAYA TAHANMU",
                aksen = KelyraMint,
                tampilBila = adaIsi(daya.padaHalYangBerubah, daya.padaHalYangPanjang)
            ) {
                LabeledText("Pada Hal yang Berubah-ubah:", daya.padaHalYangBerubah)
                LabeledText("Pada Hal yang Panjang:", daya.padaHalYangPanjang)
            }
        }

        body.caramuMenakarDiri?.let { takar ->
            SectionCard(
                iconId = KelyraIconRegistry.neraca,
                judul = "CARA KAU MENAKAR DIRI",
                aksen = KelyraGoldenYellow,
                tampilBila = adaIsi(takar.caraKauMenghargaiKerjamu, takar.kapanKauMenjualMurah)
            ) {
                LabeledText("Cara Kau Menghargai Kerjamu:", takar.caraKauMenghargaiKerjamu)
                LabeledText(
                    "Kapan Kau Menjual Murah:",
                    takar.kapanKauMenjualMurah,
                    warnaNilai = KelyraCoralPink
                )
            }
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- TITIK MENTOK (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "saudagar", nomor = 3)
        body.titikKurasKariermu?.let { kuras ->
            SectionCard(
                iconId = KelyraIconRegistry.petir, judul = "TITIK KURAS", aksen = KelyraCoralPink,
                tampilBila = adaIsi(kuras.yangMenguras, kuras.tandanyaSaatMulaiTerkuras)
            ) {
                LabeledText("Yang Menguras:", kuras.yangMenguras)
                LabeledText("Tanda Awal:", kuras.tandanyaSaatMulaiTerkuras, warnaNilai = KelyraCoralPink)
            }
        }

        body.simpulArah?.let { simpul ->
            SectionCard(
                iconId = KelyraIconRegistry.jangkar,
                judul = "SIMPUL ARAH & KEBUNTUAN",
                aksen = KelyraCoralPink,
                tampilBila = adaIsi(simpul.kebuntuan, simpul.dalamKeadaanApaMuncul)
            ) {
                LabeledText("Kebuntuan:", simpul.kebuntuan, warnaNilai = KelyraCoralPink)
                LabeledText("Muncul Dalam Keadaan:", simpul.dalamKeadaanApaMuncul)
            }
        }

        body.kapasitasVsAmbisi?.let { kva ->
            SectionCard(
                iconId = KelyraIconRegistry.penggaris, judul = "KAPASITAS VS AMBISI", aksen = KelyraElectricViolet, latar = Color(0xFF1E1035),
                tampilBila = adaIsi(kva.kapasitasmuSekarang, kva.ambisiYangKauIncar, kva.jaraknya)
            ) {
                LabeledText("Kapasitasmu Sekarang:", kva.kapasitasmuSekarang)
                LabeledText("Ambisi yang Kau Incar:", kva.ambisiYangKauIncar, warnaNilai = KelyraGoldenYellow)
                LabeledText("Jaraknya:", kva.jaraknya, warnaNilai = KelyraCoralPink)
            }
        }
        ModulRisikoBilaDibiarkan("PLAFON & PENGUNGKITNYA", body.plafonDanPengungkitnya)
        ModulTandaMundur("TANDA KAU SEDANG MUNDUR", body.tandaKauMundur)

        // ---------------------------------------------------------------
        // BABAK 4 -- YANG BELUM DIJUAL & LANGKAH MAJU (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "saudagar", nomor = 4)
        LakuHarianCard(dukunId = "saudagar", laku = body.lakuHarian)
        SectionCard(iconId = KelyraIconRegistry.permata, judul = "KEAHLIAN YANG BELUM KAUJUAL", aksen = KelyraGoldenYellow, tampilBila = adaIsi(body.keahlianYangBelumKaujual)) {
            BodyText(body.keahlianYangBelumKaujual)
        }
        SectionCard(iconId = KelyraIconRegistry.kompas, judul = "ARAH REZEKI", aksen = KelyraMint, tampilBila = adaIsi(body.arahRezeki)) {
            BodyText(body.arahRezeki)
        }
        body.kunciPergeseran?.let { kunci ->
            SectionCard(
                iconId = KelyraIconRegistry.kunci,
                judul = "KUNCI PERGESERAN",
                aksen = KelyraMint,
                latar = Color(0xFF0C2420),
                tampilBila = adaIsi(kunci.arahBelumDicoba, kunci.langkahPertama)
            ) {
                LabeledText("Arah yang Belum Dicoba:", kunci.arahBelumDicoba)
                LabeledText("Langkah Pertama:", kunci.langkahPertama, warnaNilai = KelyraMint)
            }
        }
        ModulYangKosongDalamDirimu(body.yangKosongDalamDirimu)
        ModulTanggaLatihan("TANGGA LATIHAN", body.tanggaLatihan)
        ModulEmpatLensa(body.empatLensa)

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "saudagar", nomor = 5)
        ModulTingkatKeyakinan(body.tingkatKeyakinan)
        ModulCerminPertanyaan(body.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
        // FASE 50 sempat merender dugaan_asal di sini, DICABUT atas permintaan eksplisit
        // pemilik -- "dugaan rumah hanya ada di ARUNA". Lihat ArunaResultView untuk
        // satu-satunya tempat blok ini seharusnya ada.
    }
}

// =========================================================================
// 8. MASTER LIAN (ID: empu) - 2 INPUT RELASIONAL BISNIS & KONGSI
// =========================================================================
@Composable
fun LianResultView(body: LianBody) {
    val context = LocalContext.current

    // ==========================================================================================
    // FASE 57 (TAHAP XIX) — busur khusus empu: kesiapan kongsi/bisnis. Alur: (1) KECOCOKAN AWAL
    // -- kilas awal (mode/ragam persekutuan, kesan awal vs kenyataan) -> (2) NERACA KONGSI --
    // menimbang apa yang dibawa (pos menguatkan/membebani, intisari dia, siapa lebih banyak
    // berkontribusi) -> (3) TITIK RAWAN -- ketegangan memuncak (beda irama kerja, pola kongsi
    // berulang, tanda awal retak, beda arah & prioritas, menemukan jalan tengah, risiko
    // dibiarkan, garis bawah/putusan) -> (4) KLAUSUL & LANGKAH -- resolusi/aksi (lakukan,
    // hindari, klausul yang perlu ditulis, naskah siap pakai, empat lensa) -> (5) REFLEKSI
    // PENUTUP. Bukan cetakan generik host lain -- busur ini dari topik kesiapan bisnis itu
    // sendiri. Lihat docs/RENCANA_TAHAP_XV_XVIII.md TAHAP XIX.
    //
    // Checklist ke-20 field LianBody (langkah (0) wajib per doc) -- semua dipetakan, nol hilang:
    // mode, kesanPertamaVsKenyataan, kolomMenguatkan, kolomMembebani, bedaIramaKerja,
    // pusaranKongsi, garisBawah, intisariDia, lakukan, hindari, naskahSiapPakai,
    // neracaKontribusi, tandaAwalRetak, klausulYangPerluDitulis, petaDuaSumbu,
    // risikoBilaDibiarkan, cerminSilang, empatLensa, tingkatKeyakinan, cerminPertanyaan.
    //
    // TEMUAN (M2) -- host ini punya DUA duplikat sejak-definisi, bukan cuma satu:
    // 1. "neraca_kontribusi" memakai tipe NeracaMemberi yang SAMA PERSIS dengan comblang
    //    ("neraca_memberi") dan tabib ("neraca_luka") -- kode ini bahkan sudah mengaku lewat
    //    komentar "dipinjam dari Bomi, konsep sama". Judul disamakan gayanya ("SIAPA MERASA
    //    LEBIH BANYAK BERKONTRIBUSI") untuk konsisten dengan dua host lain.
    // 2. "beda_irama_kerja" (tempo_mu/tempo_dia/titik_tabrakan) vs "peta_dua_sumbu"
    //    (tempo_mu/fokus_mu/tempo_dia/fokus_dia/jarak_dan_gesekannya) -- pola SAMA seperti
    //    irama_harian/peta_dua_sumbu di comblang. Judul dijaga tetap berbeda ("BEDA IRAMA
    //    KERJA" vs "BEDA ARAH & PRIORITAS") supaya tidak terlihat berulang walau perlu
    //    instruksi Tahap 3 yang membedakan fokusnya (rekomendasi sama seperti comblang, FASE 59).
    //
    // Judul host ini SEBAGIAN BESAR sudah lugas (bahasa bisnis/kontrak, bukan metafora alam
    // seperti pimpinan) -- kecuali SATU kebocoran nyata: judul lama menyebut nama host sendiri
    // ("PENIMBANGAN AWAL MASTER LIAN") -- bahasa internal-authoring yang bocor ke pengguna, pola
    // yang sama seperti "PANEL SATU" di comblang FASE 52. 6 dari 20 judul diganti totalnya.
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // ---------------------------------------------------------------
        // BABAK 1 -- KECOCOKAN AWAL (kilas awal)
        // ---------------------------------------------------------------
        PembukaanCard(dukunId = "empu", pembukaan = body.pembukaan)
        PenandaBabak(dukunId = "empu", nomor = 1)
        val labelMode = when (body.mode.lowercase()) {
            "pegawai" -> "Pembacaan Calon/Rekan Pegawai"
            "client" -> "Pembacaan Calon Klien"
            else -> "Pembacaan Rekan Kongsi"
        }
        SectionCard(
            iconId = KelyraIconRegistry.label,
            judul = "RAGAM PERSEKUTUAN",
            aksen = KelyraElectricViolet,
            tampilBila = adaIsi(body.mode)
        ) {
            BodyText(labelMode, warna = KelyraWarmCream, tebal = FontWeight.Bold)
        }

        body.kesanPertamaVsKenyataan?.let { k ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.kristal, tint = KelyraGoldenYellow, size = 14.dp)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "KESAN AWAL VS KENYATAAN", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraGoldenYellow)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(text = "Yang Tampak di Luar: ${k.yangTampak}", fontSize = 11.sp, color = TextMuted)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(text = "Kenyataan Integritas & Kapasitas: ${k.yangTerbaca}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream, lineHeight = 17.sp)
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 2 -- NERACA KONGSI (menimbang apa yang dibawa)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "empu", nomor = 2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Menguatkan
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF0D251D)),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, KelyraMint.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.daun, tint = KelyraMint, size = 12.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "POS MENGUATKAN", fontSize = 10.sp, fontWeight = FontWeight.Black, color = KelyraMint)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    body.kolomMenguatkan.forEach { pos ->
                        Text(text = "• ${pos.pos}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                        Text(text = pos.nilainya, fontSize = 9.sp, color = KelyraMint.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }

            // Membebani
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF280F1E)),
                modifier = Modifier
                    .weight(1f)
                    .border(1.dp, KelyraCoralPink.copy(alpha = 0.5f), RoundedCornerShape(18.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        KelyraIcon(id = KelyraIconRegistry.panahTurun, tint = KelyraCoralPink, size = 12.dp)
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(text = "POS MEMBEBANI", fontSize = 10.sp, fontWeight = FontWeight.Black, color = KelyraCoralPink)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    body.kolomMembebani.forEach { pos ->
                        Text(text = "• ${pos.pos}", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = KelyraWarmCream)
                        Text(text = pos.biayanya, fontSize = 9.sp, color = KelyraCoralPink.copy(alpha = 0.8f))
                        Spacer(modifier = Modifier.height(4.dp))
                    }
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.lampu,
            judul = "INTISARI KARAKTER DIA",
            aksen = KelyraGoldenYellow,
            latar = Color(0xFF201335),
            tampilBila = adaIsi(body.intisariDia)
        ) {
            BodyText(body.intisariDia)
        }

        body.neracaKontribusi?.let { nk ->
            SectionCard(
                iconId = KelyraIconRegistry.neraca, judul = "SIAPA MERASA LEBIH BANYAK BERKONTRIBUSI", aksen = KelyraGoldenYellow, latar = Color(0xFF201335),
                tampilBila = adaIsi(nk.siapaMerasaLebihBanyakMemberi, nk.yangSebenarnyaTerjadi)
            ) {
                LabeledText("Yang Merasa Lebih Banyak Berkontribusi:", nk.siapaMerasaLebihBanyakMemberi)
                LabeledText("Kenyataannya:", nk.yangSebenarnyaTerjadi, warnaNilai = KelyraCoralPink)
            }
        }

        // ---------------------------------------------------------------
        // BABAK 3 -- TITIK RAWAN (ketegangan memuncak)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "empu", nomor = 3)
        body.bedaIramaKerja?.let { irama ->
            SectionCard(
                iconId = KelyraIconRegistry.jamPasir,
                judul = "BEDA IRAMA KERJA",
                aksen = KelyraElectricViolet,
                latar = Color(0xFF1E1035),
                tampilBila = adaIsi(irama.tempomu, irama.tempoDia, irama.titikTabrakan)
            ) {
                LabeledText("Tempo Kerjamu:", irama.tempomu, warnaNilai = KelyraMint)
                LabeledText("Tempo Kerja Dia:", irama.tempoDia, warnaNilai = KelyraCoralPink)
                LabeledText("Titik Tabrakan:", irama.titikTabrakan)
            }
        }

        body.pusaranKongsi?.let { pusaran ->
            SectionCard(
                iconId = KelyraIconRegistry.putaran,
                judul = "POLA KONGSI YANG BERULANG",
                aksen = KelyraCoralPink,
                tampilBila = adaIsi(pusaran.pola, pusaran.kenapaTerulang)
            ) {
                LabeledText("Polanya:", pusaran.pola)
                LabeledText("Kenapa Terulang:", pusaran.kenapaTerulang, warnaNilai = KelyraCoralPink)
            }
        }

        ModulTandaMundur("TANDA AWAL RETAK", body.tandaAwalRetak)
        ModulPetaDuaSumbu("BEDA ARAH & PRIORITAS", body.petaDuaSumbu)
        ModulCerminSilang(body.cerminSilang, "MENEMUKAN JALAN TENGAH")
        ModulRisikoBilaDibiarkan("RISIKO BILA DIBIARKAN", body.risikoBilaDibiarkan)

        body.garisBawah?.let { garis ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF201335)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.5.dp, KelyraGoldenYellow, RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.neraca, tint = KelyraGoldenYellow, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = "GARIS BAWAH KELAYAKAN KONGSI", fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraGoldenYellow)
                        }
                        Text(text = "${garis.angkaHiasan}%", fontSize = 14.sp, fontWeight = FontWeight.Black, color = KelyraGoldenYellow)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(text = garis.putusan, fontSize = 13.sp, fontWeight = FontWeight.Black, color = KelyraWarmCream)
                    Text(text = garis.sebabnya, fontSize = 11.sp, color = KelyraWarmCream.copy(alpha = 0.85f), lineHeight = 16.sp)
                }
            }
        }

        // ---------------------------------------------------------------
        // BABAK 4 -- KLAUSUL & LANGKAH (resolusi, aksi)
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "empu", nomor = 4)
        LakuHarianCard(dukunId = "empu", laku = body.lakuHarian)
        // Lakukan & Hindari — pada mode "pegawai" keduanya terikat Gerbang HR: tiap catatan
        // tentang pihak B wajib berpasangan dengan satu hal yang bisa pihak A ubah lebih dulu.
        SectionCard(
            iconId = KelyraIconRegistry.centang,
            judul = "YANG SEBAIKNYA KAU LAKUKAN",
            aksen = KelyraMint,
            latar = Color(0xFF0C2420),
            tampilBila = body.lakukan.any { adaIsi(it.tindakan, it.alasan, it.akibat) }
        ) {
            body.lakukan.filter { adaIsi(it.tindakan, it.alasan, it.akibat) }.forEach { item ->
                ItemBox(latar = Color(0xFF12352F)) {
                    BodyText(item.tindakan, warna = KelyraWarmCream, tebal = FontWeight.Bold)
                    LabeledText("Alasan:", item.alasan)
                    LabeledText("Hasil yang Diharap:", item.akibat, warnaNilai = KelyraMint)
                }
            }
        }

        SectionCard(
            iconId = KelyraIconRegistry.silang,
            judul = "YANG SEBAIKNYA KAU HINDARI",
            aksen = KelyraCoralPink,
            latar = Color(0xFF2A1220),
            tampilBila = body.hindari.any { adaIsi(it.tindakan, it.alasan, it.akibat) }
        ) {
            body.hindari.filter { adaIsi(it.tindakan, it.alasan, it.akibat) }.forEach { item ->
                ItemBox(latar = Color(0xFF3A1A2A)) {
                    BodyText(item.tindakan, warna = KelyraWarmCream, tebal = FontWeight.Bold)
                    LabeledText("Alasan:", item.alasan)
                    LabeledText("Risiko Bila Diteruskan:", item.akibat, warnaNilai = KelyraCoralPink)
                }
            }
        }

        // Matriks Wewenang Siap Pakai
        body.naskahSiapPakai?.let { matriks ->
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MysticalSurface),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraElectricViolet.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            KelyraIcon(id = KelyraIconRegistry.gulungan, tint = KelyraElectricViolet, size = 14.dp)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(text = when (body.mode.lowercase()) {
                                "pegawai" -> "KARTU ASAH PEGAWAI"
                                "client" -> "KARTU TAWAR KLIEN"
                                else -> "MATRIKS WEWENANG TERTULIS"
                            }, fontSize = 11.sp, fontWeight = FontWeight.Black, color = KelyraElectricViolet)
                        }
                        IconButton(
                            onClick = {
                                // FASE 1 — teks salinan ikut mode dan hanya memuat field yang
                                // benar-benar terisi. Sebelumnya selalu menyalin empat field
                                // versi kongsi, sehingga pengguna mode pegawai/klien menyalin
                                // judul beserta empat baris kosong.
                                val textToCopy = buildString {
                                    appendLine(
                                        when (body.mode.lowercase()) {
                                            "pegawai" -> "KARTU ASAH PEGAWAI:"
                                            "client" -> "KARTU TAWAR KLIEN:"
                                            else -> "MATRIKS WEWENANG KONGSI:"
                                        }
                                    )
                                    val baris = listOf(
                                        "Wewenang Pihak A" to matriks.wewenangA,
                                        "Wewenang Pihak B" to matriks.wewenangB,
                                        "Keputusan Bersama" to matriks.bersama,
                                        "Tumbuh Subur Di" to matriks.tumbuhSuburDi,
                                        "Retak Saat" to matriks.retakSaat,
                                        "Cara Memberi Arahan" to matriks.caraMemberiArahan,
                                        "Batas Bawah" to matriks.batasBawah,
                                        "Kartu Truf" to matriks.kartuTruf,
                                        "Kalimat Jeda" to matriks.kalimatJeda,
                                        "Catatan Notaris" to matriks.catatanNotaris
                                    )
                                    baris.filter { it.second.isNotBlank() }.forEach { (label, isi) ->
                                        appendLine()
                                        appendLine("$label:")
                                        appendLine(isi)
                                    }
                                }
                                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                clipboard.setPrimaryClip(ClipData.newPlainText("Naskah Siap Pakai", textToCopy))
                                Toast.makeText(context, "Naskah disalin!", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.size(28.dp)
                        ) {
                            Icon(Icons.Default.ContentCopy, contentDescription = "Salin", tint = KelyraElectricViolet, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    // FASE 1 — sebelumnya hanya tiga field yang dirender (wewenangA/B/bersama),
                    // padahal ketiganya SENGAJA dikosongkan pada mode "pegawai" dan "client".
                    // Akibatnya dua dari tiga mode menampilkan kartu berjudul tanpa isi sama
                    // sekali. LabeledText menghilang sendiri bila nilainya kosong, jadi tiap
                    // mode kini hanya memunculkan field yang memang diisi untuk mode itu.
                    LabeledText("Wewenang Pihak A (Kamu):", matriks.wewenangA, warnaLabel = KelyraMint)
                    LabeledText("Wewenang Pihak B (Mitra):", matriks.wewenangB, warnaLabel = KelyraCoralPink)
                    LabeledText("Keputusan Bersama:", matriks.bersama, warnaLabel = KelyraGoldenYellow)
                    LabeledText("Tumbuh Subur Di:", matriks.tumbuhSuburDi, warnaLabel = KelyraMint)
                    LabeledText("Retak Saat:", matriks.retakSaat, warnaLabel = KelyraCoralPink)
                    LabeledText("Cara Memberi Arahan:", matriks.caraMemberiArahan, warnaLabel = KelyraMint)
                    LabeledText("Batas Bawah:", matriks.batasBawah, warnaLabel = KelyraCoralPink)
                    LabeledText("Kartu Truf:", matriks.kartuTruf, warnaLabel = KelyraGoldenYellow)
                    LabeledText("Kalimat Jeda:", matriks.kalimatJeda, warnaLabel = KelyraElectricViolet)
                    LabeledText("Catatan Notaris:", matriks.catatanNotaris, warnaLabel = TextMuted)
                }
            }
        }

        SectionCard(iconId = KelyraIconRegistry.gulungan, judul = "KLAUSUL YANG PERLU DITULIS", aksen = KelyraElectricViolet, tampilBila = adaIsi(body.klausulYangPerluDitulis)) {
            BodyText(body.klausulYangPerluDitulis)
        }
        ModulEmpatLensa(body.empatLensa)

        // ---------------------------------------------------------------
        // BABAK 5 -- REFLEKSI PENUTUP
        // ---------------------------------------------------------------
        PenandaBabak(dukunId = "empu", nomor = 5)
        ModulTingkatKeyakinan(body.tingkatKeyakinan)
        ModulCerminPertanyaan(body.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
    }
}

// =========================================================================
// 9. KARTU BAGIKAN ESTETIK (POV "AKU..." DI BAWAH 20 KATA)
// =========================================================================
@Composable
fun Stage3KartuBagikanCard(
    kartu: KartuBagikan,
    dukun: Dukun,
    onShare: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1F1238)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                KelyraIcon(id = KelyraIconRegistry.kilau, tint = KelyraGoldenYellow, size = 14.dp)
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = kartu.sebutan.ifBlank { "KARTU REFLEKSI DIRI" },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Black,
                    color = KelyraGoldenYellow,
                    letterSpacing = 1.sp
                )
                Spacer(modifier = Modifier.width(6.dp))
                KelyraIcon(id = KelyraIconRegistry.kilau, tint = KelyraGoldenYellow, size = 14.dp)
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = "“${kartu.kalimat}”",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = KelyraWarmCream,
                textAlign = TextAlign.Center,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "— Wejangan ${dukun.host} via Kelyra",
                fontSize = 11.sp,
                color = KelyraMint,
                fontStyle = FontStyle.Italic
            )
        }
    }
}

// =========================================================================
// 10. PESAN PENUTUP & MAKLUMAT TETAP
// =========================================================================
@Composable
fun Stage3PesanPenutupCard(
    pesanPenutup: String,
    maklumatTetap: String,
    hostName: String
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (pesanPenutup.isNotBlank()) {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1135)),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, KelyraGoldenYellow.copy(alpha = 0.6f), RoundedCornerShape(20.dp))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        // Susulan tinjau-ulang -- tak ada ikon "bulu/nasihat penutup" di
                        // katalog. `daun` dipilih (nada tenang/organik yang pas untuk
                        // penutup lembut), dicatat sebagai kompromi seperti gap lain.
                        KelyraIcon(id = KelyraIconRegistry.daun, tint = KelyraGoldenYellow, size = 18.dp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Nasihat Penutup $hostName",
                            style = MaterialTheme.typography.titleMedium,
                            color = KelyraGoldenYellow,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "“$pesanPenutup”",
                        style = MaterialTheme.typography.bodyLarge,
                        color = KelyraWarmCream,
                        fontStyle = FontStyle.Italic,
                        lineHeight = 22.sp
                    )
                }
            }
        }

        // Maklumat Tetap Refleksi Batin
        Text(
            text = maklumatTetap.ifBlank { "Hasil dibuat untuk hiburan dan refleksi diri. Bukan asesmen psikologis, diagnosis, atau nasihat profesional." },
            fontSize = 10.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            lineHeight = 14.sp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

// Susulan 2026-09-04 -- GerbangTerkunciCard (FASE 37/TAHAP XIV) DIHAPUS dari sini.
// Fitur "Gerbang Terkunci" (kartu "Buka Gerbang -- N Kristal" yang muncul setelah
// hasil keluar) dihapus total atas permintaan eksplisit pemilik proyek, setelah
// diperlihatkan kartunya tidak pernah punya penjelasan tetap ("menu aneh... saya
// tidak tau untuk apa... 8 kristal terlalu mahal" -> "hapus total fiturnya").
// Titik pemakaiannya (ConsultScreen.kt) dan jalur pembelanjaan kristalnya
// (KelyraRepository/MainViewModel.bukaGerbangTerkunci) dihapus bersamaan -- lihat
// doc comment di posisi lama masing-masing.

/**
 * FASE 39 (TAHAP XIV) — PINTU PALSU "Bedah Dia". BUKAN fitur nyata: mengetuk tombolnya
 * TIDAK memanggil AI, TIDAK mendebit apa pun, TIDAK menyimpan apa pun ke server — cuma
 * menampilkan pesan "segera hadir". Tujuannya semata mengukur kesediaan bayar sebelum
 * satu baris kode fitur sungguhan ditulis (rencana: "Nol biaya AI, memberi kesediaan
 * bayar yang nyata").
 *
 * Host pertama SENGAJA hanya sinyal (Obaa Hoshi) — urgensi emosional tertinggi, paling
 * sering dibuka ulang, risiko reputasi paling rendah (gerbang dukunId + syarat 2-orang
 * ada di pemanggil, ConsultScreen). Harga yang tampil adalah salah satu dari dua varian
 * uji (lihat [variantBedahDia]) — STABIL per pengguna, bukan berubah tiap tampil.
 */
@Composable
fun BedahDiaPintuPalsuCard(userId: String) {
    val context = LocalContext.current
    val harga = remember(userId) { variantBedahDia(userId) }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A0F2E)),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, KelyraElectricViolet.copy(alpha = 0.55f), RoundedCornerShape(20.dp))
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                // `teropong` -- kartu ini khusus host sinyal (lihat doc comment di atas),
                // "mengintip" sesuatu yang belum sepenuhnya terbuka (fitur "segera hadir").
                KelyraIcon(id = KelyraIconRegistry.teropong, tint = KelyraElectricViolet, size = 18.dp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Bedah Dia — Sinyal Penuh Tentang Dia",
                    style = MaterialTheme.typography.titleMedium,
                    color = KelyraElectricViolet,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Radar barusan cuma menangkap sebagian sinyalnya. Bedah Dia membuka frekuensi penuh — analisis utuh tentang dia, bukan cuma potongannya.",
                fontSize = 12.sp,
                color = KelyraWarmCream.copy(alpha = 0.85f),
                lineHeight = 18.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(listOf(KelyraElectricViolet, KelyraCoralPink)),
                        RoundedCornerShape(12.dp)
                    )
                    .clickable {
                        val pesan = "Bedah Dia segera hadir! Kami catat kamu tertarik di harga ini."
                        Toast.makeText(context, pesan, Toast.LENGTH_LONG).show()
                    }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "Buka Frekuensi Penuh — Rp${"%,d".format(harga).replace(',', '.')}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = MysticalDarkBg
                )
            }
        }
    }
}
