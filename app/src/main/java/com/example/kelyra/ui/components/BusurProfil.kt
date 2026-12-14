package com.example.kelyra.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.kelyra.ui.theme.KelyraCoralPink
import com.example.kelyra.ui.theme.KelyraElectricViolet
import com.example.kelyra.ui.theme.KelyraGoldenYellow
import com.example.kelyra.ui.theme.KelyraMint
import com.example.kelyra.ui.theme.TextMuted

/**
 * Susulan 2026-09-22 -- bentuk drama per host.
 *
 * LATAR: busur 5 babak sudah ada sejak FASE 51-58 dan sudah host-specific ISInya
 * (cermin "LAPISAN LEBIH DALAM", tabib "LUKA SIAPA PUNYA SIAPA", saudagar
 * "TITIK MENTOK"). Tapi dua hal membuatnya tak pernah terasa:
 *
 *  1. Busur itu HANYA komentar kode. Yang dirender cuma Column(spacedBy(14.dp)) --
 *     18 kartu berjarak seragam, tanpa satu pun batas babak yang terlihat.
 *     Dramanya dirancang, tidak pernah dipentaskan.
 *  2. BENTUK-nya seragam: ketujuhnya ditandai "ketegangan memuncak" di Babak 3
 *     dan ditutup "refleksi". Padahal pembacanya datang dengan kondisi batin
 *     yang berbeda-beda.
 *
 * Poin kedua itu penting dan bukan soal selera. Pembaca tabib datang TERLUKA;
 * pembaca sinyal datang CEMAS. Menaikkan tegangan pada mereka bukan cuma tak
 * pas -- itu membuat mereka menutup aplikasi. Pembaca saudagar justru datang
 * untuk ditantang, dan pembaca empu sedang MENIMBANG kongsi bisnis: di sana
 * mistisisme-sebagai-tontonan menolak dirinya sendiri, ketajamannya datang dari
 * penahanan.
 *
 * Nilai di bawah BUKAN dikarang -- disetel dari pengukuran BOBOT ISI tiap babak
 * di [Stage3HostResultViews]: jumlah field `body.*` unik yang benar-benar
 * dirender per babak.
 *
 *   host      B1  B2  B3  B4  B5   puncak
 *   cermin     3   5   8   4   4   B3  <- menyelam ke lapisan terdalam
 *   comblang   2   3   7   9   4   B4  <- memuncak di penyatuan, bukan gesekan
 *   sinyal     3   4   6   5   2   B4
 *   tabib      4   4   6   5   2   B3
 *   pimpinan   3   2   7   6   4   B3
 *   saudagar   4   3   5   7   4   B4  <- tuas, bukan langit-langit
 *   empu       3   4   7   7   2   B3
 *
 * KOREKSI PENGUKURAN (2026-09-22). Versi pertama catatan ini mengukur JUMLAH
 * BARIS KODE per babak dan menyimpulkan dua "cacat": tuas saudagar kelaparan
 * (25 baris) dan titik gesek comblang terlalu tipis (31 baris). KEDUANYA SALAH.
 * Baris kode bukan ukuran isi -- satu panggilan seperti `LakuHarianCard(...)`
 * memakan 1 baris tapi merender satu kartu penuh. Diukur dari field yang
 * benar-benar dirender, tuas saudagar justru babak TERKAYA miliknya (7 field)
 * dan titik gesek comblang punya 7 field. Tak ada yang perlu ditambal.
 *
 * Yang benar-benar timpang tinggal satu dan sudah dibetulkan di sini: puncak
 * saudagar dulu disetel B3 (titik mentok) padahal bobot isinya di B4. B4 juga
 * lebih tepat secara produk -- pembaca saudagar datang untuk mendapat tuas yang
 * bisa ditarik, bukan untuk dikabari bahwa ia mentok.
 */
enum class ArahBusur {
    /** Tegangan naik tiap babak -- pembaca datang siap ditantang. */
    MENAIK,

    /** Tegangan TURUN tiap babak -- pembaca datang sudah cemas, tugas kita meredakan. */
    MENURUN,

    /** Bingkai melebar tiap babak; tegangan tetap. Dari "kenapa aku" jadi melihat peta. */
    MELEBAR,

    /** Sengaja rata. Ketajamannya dari penahanan, bukan penekanan. */
    DATAR,

    /** Tegangan tetap sedang, tapi ruang napasnya paling lapang dari semua. */
    LAMBAT,

    /** Menyelam sampai dasar lalu naik lagi membawa sesuatu. */
    MENYELAM
}

data class BusurProfil(
    /** Babak yang memikul puncak dramatik. BUKAN selalu 3. */
    val puncakDi: Int,
    val arah: ArahBusur,
    /** Babak yang diberi ruang napas ekstra; `null` = tak ada (empu sengaja rapat). */
    val babakLapang: Int?,
    val aksen: Color,
    /** Nama babak sebagaimana akan TAMPIL. Sengaja dipisah dari komentar
     *  `// BABAK n -- ...` di [Stage3HostResultViews]: komentar itu dikunci tes
     *  busur FASE 51-58 (dibaca dari berkas sumber), jadi tak boleh berubah. */
    val namaBabak: List<String>
) {
    /**
     * Bobot visual babat ke-[nomor] pada rentang 0f..1f -- dipakai untuk kepekatan
     * garis dan label. Inilah tempat "arah" berhenti jadi kata dan mulai terasa.
     */
    private fun dasar(nomor: Int): Float {
        val n = (nomor - 1).coerceIn(0, 4)
        return when (arah) {
            ArahBusur.MENAIK -> 0.35f + 0.15f * n
            ArahBusur.MENURUN -> 0.95f - 0.15f * n
            ArahBusur.MELEBAR -> 0.55f
            ArahBusur.DATAR -> 0.40f
            ArahBusur.LAMBAT -> 0.50f
            ArahBusur.MENYELAM -> floatArrayOf(0.45f, 0.65f, 0.95f, 0.65f, 0.45f)[n]
        }
    }

    fun bobot(nomor: Int): Float {
        val dasar = dasar(nomor)
        // Dua busur sengaja TIDAK mendapat dorongan kepekatan di puncaknya:
        //   DATAR   -- menonjolkan puncak justru menghapus maksud busurnya.
        //   MENURUN -- dorongan di sini akan melawan penurunan yang JADI inti
        //              profil itu (bobot babak 4 jadi setara babak 3, penurunannya
        //              hilang). Puncaknya tetap ditandai, tapi lewat ukuran &
        //              bobot huruf dan ukuran ornamen di [PenandaBabak], bukan alpha.
        val dorongan = when (arah) {
            ArahBusur.DATAR, ArahBusur.MENURUN -> 0f
            else -> if (nomor == puncakDi) 0.15f else 0f
        }
        var nilai = (dasar + dorongan).coerceIn(0.25f, 1f)

        // Puncak wajib BERDIRI SENDIRI. Tanpa ini, busur MENAIK menaruh babak
        // sesudah puncaknya pada kepekatan yang sama persis (saudagar B4 = B3 =
        // 0.80) sehingga puncaknya kehilangan tempat berdiri. Tidak berlaku pada
        // DATAR (tak punya puncak visual) dan MENURUN (penurunannya yang memimpin).
        if (arah != ArahBusur.DATAR && arah != ArahBusur.MENURUN && nomor != puncakDi) {
            val nilaiPuncak = (dasar(puncakDi) + 0.15f).coerceIn(0.25f, 1f)
            nilai = minOf(nilai, nilaiPuncak - 0.08f)
        }

        // Babak 5 selalu KODA, tak pernah klimaks -- tanpa ini comblang menutup
        // pada 0.95, menyamai puncaknya sendiri di babak 4.
        if (nomor == 5 && arah != ArahBusur.DATAR) nilai = minOf(nilai, 0.55f)

        return nilai
    }

    /** Lebar garis sebagai pecahan lebar layar -- hanya MELEBAR yang menumbuhkannya. */
    fun lebarGaris(nomor: Int): Float =
        if (arah == ArahBusur.MELEBAR) (0.30f + 0.17f * (nomor - 1).coerceIn(0, 4))
        else 0.62f

    fun ruangAtas(nomor: Int): Int {
        val dasar = when {
            nomor == 1 -> 2                      // babak 1 duduk tepat di bawah judul
            arah == ArahBusur.LAMBAT -> 26       // tabib: napas paling lapang dari tujuh
            arah == ArahBusur.DATAR -> 8         // empu: paling rapat, disengaja
            else -> 16
        }
        // Aditif, BUKAN cabang tersendiri. Versi pertama memakai `when` berurutan
        // dengan `nomor == 1` di atas `nomor == babakLapang`, sehingga babak lapang
        // tabib -- yang justru babak 1 -- tidak pernah aktif sama sekali. Ditangkap
        // BusurProfilTest, bukan ditemukan saat membaca ulang.
        return if (nomor == babakLapang) dasar + 26 else dasar
    }

    companion object {
        fun untuk(dukunId: String): BusurProfil? = when (dukunId) {
            // Menyelam berlapis: permukaan -> tengah -> dasar (simpul), lalu naik
            // membawa nama untuk hal yang selama ini tak bisa dinamai.
            "cermin" -> BusurProfil(
                puncakDi = 3, arah = ArahBusur.MENYELAM, babakLapang = 3,
                aksen = KelyraCoralPink,
                namaBabak = listOf(
                    "KILAS CERMIN", "WATAK KESEHARIAN", "LAPISAN LEBIH DALAM",
                    "LAKU & LANGKAH", "REFLEKSI PENUTUP"
                )
            )

            // Audit lalu pengungkit. Bukti menumpuk menuju satu angka tak nyaman.
            // Pembaca datang untuk ditantang, bukan untuk katarsis.
            "saudagar" -> BusurProfil(
                // puncakDi = 4, BUKAN 3: bobot isi babak 4 (7 field) melampaui
                // babak 3 (5 field), dan tuas memang bayaran yang dicari pembaca
                // host ini. babakLapang tetap 1 -- auditnya butuh ruang di depan.
                puncakDi = 4, arah = ArahBusur.MENAIK, babakLapang = 1,
                aksen = KelyraGoldenYellow,
                namaBabak = listOf(
                    "MODAL ALAMI", "CARA KAU BEKERJA", "TITIK MENTOK",
                    "YANG BELUM DIJUAL", "REFLEKSI PENUTUP"
                )
            )

            // Dua benang: selang-seling kenal tiap sisi, lalu menyatu. Puncak di
            // penyatuan (B4), BUKAN di gesekan -- pembaca datang berharap.
            "comblang" -> BusurProfil(
                puncakDi = 4, arah = ArahBusur.MENAIK, babakLapang = 2,
                aksen = KelyraCoralPink,
                namaBabak = listOf(
                    "CITRA DI LUAR", "SISI ASLI KALIAN BERDUA", "TITIK GESEK",
                    "JALAN RUKUN & BERTUMBUH", "REFLEKSI PENUTUP"
                )
            )

            // Satu-satunya busur yang MENURUN. Pembaca datang cemas dan
            // kebanyakan menganalisis; puncaknya adalah kelegaan (izin berhenti
            // mengejar), bukan bahaya.
            "sinyal" -> BusurProfil(
                puncakDi = 4, arah = ArahBusur.MENURUN, babakLapang = 4,
                aksen = KelyraElectricViolet,
                namaBabak = listOf(
                    "SKOR & RADAR", "MEMBACA DIA", "RISIKO SALAH BACA",
                    "LATIHAN & LANGKAH", "REFLEKSI PENUTUP"
                )
            )

            // Merawat sebelum membuka. Pembaca datang terluka: Babak 1 harus
            // terasa aman DULU, diagnosis menyusul. Laju paling lambat dari tujuh.
            "tabib" -> BusurProfil(
                puncakDi = 3, arah = ArahBusur.LAMBAT, babakLapang = 1,
                aksen = KelyraMint,
                namaBabak = listOf(
                    "POTRET KALIAN SAAT INI", "DI MANA LUKANYA BERMULA",
                    "LUKA SIAPA PUNYA SIAPA", "JALAN MENENUN ULANG", "REFLEKSI PENUTUP"
                )
            )

            // Dari bawah ke peta: bingkai melebar tiap babak. Puncaknya saat pola
            // dinamai -- "ini bukan acak, ini lingkaran".
            "pimpinan" -> BusurProfil(
                puncakDi = 3, arah = ArahBusur.MELEBAR, babakLapang = 3,
                aksen = KelyraMint,
                namaBabak = listOf(
                    "BAGAIMANA KAU DILIHAT", "MENGENAL SANG PEMIMPIN",
                    "POLA YANG TERUS BERULANG", "ARAH YANG BENAR", "REFLEKSI PENUTUP"
                )
            )

            // Neraca, bukan drama. Paling sedikit teatrikal dari tujuh, disengaja:
            // pembaca sedang menimbang kongsi dan menolak tontonan.
            "empu" -> BusurProfil(
                puncakDi = 3, arah = ArahBusur.DATAR, babakLapang = null,
                aksen = KelyraGoldenYellow,
                namaBabak = listOf(
                    "KECOCOKAN AWAL", "NERACA KONGSI", "TITIK RAWAN",
                    "KLAUSUL & LANGKAH", "REFLEKSI PENUTUP"
                )
            )

            else -> null
        }
    }
}

/**
 * Batas babak yang TERLIHAT -- inti dari pementasan busur.
 *
 * Sebelum ini batas babak cuma komentar kode, jadi pengguna melihat 18 kartu
 * berjarak 14dp seragam tanpa tanda bahwa naskahnya punya babak sama sekali.
 *
 * Memakai `KelyraIconRegistry.ornamen()` yang selama ini NOL pemanggil -- tujuh
 * ornamen pembatas bab itu memang dibuat untuk ini lalu tak pernah disambung.
 *
 * Dekoratif: `contentDescription = null` disengaja, nama babak tepat di sebelahnya
 * sudah terbaca pembaca layar.
 */
@Composable
fun PenandaBabak(dukunId: String, nomor: Int) {
    val profil = BusurProfil.untuk(dukunId) ?: return
    val nama = profil.namaBabak.getOrNull(nomor - 1) ?: return
    val bobot = profil.bobot(nomor)
    val warna = profil.aksen.copy(alpha = bobot)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = profil.ruangAtas(nomor).dp, bottom = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(profil.lebarGaris(nomor)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(profil.aksen.copy(alpha = bobot * 0.45f))
            )
            val ornamen = KelyraIconRegistry.ornamen(dukunId)
            if (ornamen != null) {
                Spacer(modifier = Modifier.width(10.dp))
                KelyraIcon(id = ornamen, tint = warna, size = if (nomor == profil.puncakDi) 20.dp else 16.dp)
                Spacer(modifier = Modifier.width(10.dp))
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(profil.aksen.copy(alpha = bobot * 0.45f))
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = nama,
            fontSize = if (nomor == profil.puncakDi) 12.sp else 10.sp,
            fontWeight = if (nomor == profil.puncakDi) FontWeight.Black else FontWeight.Bold,
            color = warna,
            letterSpacing = 2.sp,
            textAlign = TextAlign.Center
        )
        Text(
            text = "BABAK $nomor",
            fontSize = 8.sp,
            fontWeight = FontWeight.Medium,
            color = TextMuted.copy(alpha = 0.55f),
            letterSpacing = 3.sp,
            textAlign = TextAlign.Center
        )
    }
}
