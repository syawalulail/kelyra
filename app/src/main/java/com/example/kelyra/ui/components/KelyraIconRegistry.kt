package com.example.kelyra.ui.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.kelyra.R

/**
 * Susulan 2026-09-17 -- Fase 2 (ikon). Satu pintu untuk 68 ikon garis 2px hasil
 * produksi (54 ikon hasil bacaan + 7 pusaka + 7 ornamen pembatas babak),
 * menggantikan 103 pemakaian emoji Unicode langsung di [Stage3HostResultViews]
 * (68 simbol unik, diaudit sebelum fase ini dimulai).
 *
 * Kenapa registry, bukan `painterResource(R.drawable.ic_hasil_x)` ditulis ulang
 * di 7 fungsi host: 41 dari 54 ikon hasil sengaja DIPAKAI BERSAMA lintas host
 * (mis. neraca dipakai comblang/tabib/empu) -- didaftarkan SEKALI di sini,
 * dipanggil dari mana pun tanpa menduplikasi nama resource. Menambah dukun
 * ke-8 nanti tinggal menambah satu cabang `pusaka()`/`ornamen()`, bukan menulis
 * ulang logic.
 *
 * Semua ikon dikonversi dari SVG (garis 2px, tanpa isian, ujung membulat -- lihat
 * `KONTRAK_IKON` di katalog aset) jadi Android VectorDrawable lewat skrip konversi
 * yang divalidasi dulu: pengubahan circle->path diverifikasi render sebagai
 * lingkaran utuh sebelum dipakai batch, dan seluruh 68 hasil lolos
 * `processDebugResources` (AAPT2) tanpa galat.
 */
object KelyraIconRegistry {

    // ----- 41 ikon bersama, lintas host (lihat KelyraIconRegistry.md di katalog
    // untuk arti tiap ikon; nama di sini persis mengikuti kunci katalog). -----
    val neraca = R.drawable.ic_hasil_neraca
    val jamPasir = R.drawable.ic_hasil_jam_pasir
    val duaKutub = R.drawable.ic_hasil_dua_kutub
    val kompas = R.drawable.ic_hasil_kompas
    val perisai = R.drawable.ic_hasil_perisai
    val putaran = R.drawable.ic_hasil_putaran
    val jangkar = R.drawable.ic_hasil_jangkar
    val benangRajut = R.drawable.ic_hasil_benang_rajut
    val daun = R.drawable.ic_hasil_daun
    val kilau = R.drawable.ic_hasil_kilau
    val tunas = R.drawable.ic_hasil_tunas
    // Susulan: kunci katalognya "cermin_ikon" (simbol cermin kecil, BUKAN milik
    // host cermin -- dipakai lintas host untuk konsep "jalan tengah/refleksi").
    // Nama resource sengaja BUKAN ic_hasil_cermin_* supaya tidak tertukar dengan
    // 13 ikon khusus cermin di bawah.
    val simbolCermin = R.drawable.ic_hasil_simbol_cermin
    val peringatan = R.drawable.ic_hasil_peringatan
    val panahTurun = R.drawable.ic_hasil_panah_turun
    val gulungan = R.drawable.ic_hasil_gulungan
    val tangga = R.drawable.ic_hasil_tangga
    val benangSimpul = R.drawable.ic_hasil_benang_simpul
    val tandaTanya = R.drawable.ic_hasil_tanda_tanya
    val centang = R.drawable.ic_hasil_centang
    val silang = R.drawable.ic_hasil_silang
    val akar = R.drawable.ic_hasil_akar
    val ambangNego2 = R.drawable.ic_hasil_ambang_nego2
    val kasih = R.drawable.ic_hasil_kasih
    val maaf = R.drawable.ic_hasil_maaf
    val teropong = R.drawable.ic_hasil_teropong
    val perban = R.drawable.ic_hasil_perban
    val kristal = R.drawable.ic_hasil_kristal
    val ombak = R.drawable.ic_hasil_ombak
    val lampu = R.drawable.ic_hasil_lampu
    val stop = R.drawable.ic_hasil_stop
    val penggaris = R.drawable.ic_hasil_penggaris
    val permata = R.drawable.ic_hasil_permata
    val kunci = R.drawable.ic_hasil_kunci
    val kalender = R.drawable.ic_hasil_kalender
    val duduk = R.drawable.ic_hasil_duduk
    val figur = R.drawable.ic_hasil_figur
    val label = R.drawable.ic_hasil_label
    val mahkota = R.drawable.ic_hasil_mahkota
    val petir = R.drawable.ic_hasil_petir
    val topeng = R.drawable.ic_hasil_topeng
    val toples = R.drawable.ic_hasil_toples

    /**
     * 13 ikon nyata dari layar hasil Mbah Aruna (ditarik dari kode, bukan
     * ditebak -- lihat katalog aset). Enam host lain menyusul giliran
     * masing-masing di fase berikutnya.
     */
    object Cermin {
        val lapisPermukaan = R.drawable.ic_hasil_cermin_lapis_permukaan
        val lapisTengah = R.drawable.ic_hasil_cermin_lapis_tengah
        val watakKeseharian = R.drawable.ic_hasil_cermin_watak_keseharian
        val sifatDisimpan = R.drawable.ic_hasil_cermin_sifat_disimpan
        val caraMeletup = R.drawable.ic_hasil_cermin_cara_meletup
        val nasihatMeletup = R.drawable.ic_hasil_cermin_nasihat_meletup
        val dugaanAsal = R.drawable.ic_hasil_cermin_dugaan_asal
        val lakuItem = R.drawable.ic_hasil_cermin_laku_item
        val ambangNego = R.drawable.ic_hasil_cermin_ambang_nego
        val flourishA = R.drawable.ic_hasil_cermin_flourish_a
        val flourishB = R.drawable.ic_hasil_cermin_flourish_b
        val flourishC = R.drawable.ic_hasil_cermin_flourish_c
        val flourishD = R.drawable.ic_hasil_cermin_flourish_d
    }

    /** Ikon pusaka per dukun -- `null` kalau dukunId tak dikenal (mis. entri admin baru). */
    @DrawableRes
    fun pusaka(dukunId: String): Int? = when (dukunId) {
        "cermin" -> R.drawable.ic_pusaka_cermin
        "comblang" -> R.drawable.ic_pusaka_comblang
        "sinyal" -> R.drawable.ic_pusaka_sinyal
        "tabib" -> R.drawable.ic_pusaka_tabib
        "pimpinan" -> R.drawable.ic_pusaka_pimpinan
        "saudagar" -> R.drawable.ic_pusaka_saudagar
        "empu" -> R.drawable.ic_pusaka_empu
        else -> null
    }

    /** Ornamen pembatas babak per dukun -- `null` kalau dukunId tak dikenal. */
    @DrawableRes
    fun ornamen(dukunId: String): Int? = when (dukunId) {
        "cermin" -> R.drawable.ic_ornamen_cermin
        "comblang" -> R.drawable.ic_ornamen_comblang
        "sinyal" -> R.drawable.ic_ornamen_sinyal
        "tabib" -> R.drawable.ic_ornamen_tabib
        "pimpinan" -> R.drawable.ic_ornamen_pimpinan
        "saudagar" -> R.drawable.ic_ornamen_saudagar
        "empu" -> R.drawable.ic_ornamen_empu
        else -> null
    }

    // Susulan Fase 4 (2026-09-17) -- 3 lapis latar per dukun (jauh/tengah/dekat,
    // 1440x2560px, PNG+alpha). Awalnya direncanakan untuk parallax scroll di
    // ConsultScreen, TAPI dibatalkan setelah dicek: kartu hasil di sana semua
    // opaque (containerColor = MysticalSurface, tanpa alpha) dan root-nya juga
    // opaque -- latar di belakangnya cuma akan kelihatan di celah 16dp antar-
    // kartu, nyaris tak terlihat. Dipindah ke BabakPengakuanOverlay (potret
    // sudah tampil full-bleed di sana, kanvas di belakangnya genuinely kosong).

    @DrawableRes
    fun latarJauh(dukunId: String): Int? = when (dukunId) {
        "cermin" -> R.drawable.cermin_latar_jauh
        "comblang" -> R.drawable.comblang_latar_jauh
        "sinyal" -> R.drawable.sinyal_latar_jauh
        "tabib" -> R.drawable.tabib_latar_jauh
        "pimpinan" -> R.drawable.pimpinan_latar_jauh
        "saudagar" -> R.drawable.saudagar_latar_jauh
        "empu" -> R.drawable.empu_latar_jauh
        else -> null
    }

    @DrawableRes
    fun latarTengah(dukunId: String): Int? = when (dukunId) {
        "cermin" -> R.drawable.cermin_latar_tengah
        "comblang" -> R.drawable.comblang_latar_tengah
        "sinyal" -> R.drawable.sinyal_latar_tengah
        "tabib" -> R.drawable.tabib_latar_tengah
        "pimpinan" -> R.drawable.pimpinan_latar_tengah
        "saudagar" -> R.drawable.saudagar_latar_tengah
        "empu" -> R.drawable.empu_latar_tengah
        else -> null
    }

    @DrawableRes
    fun latarDekat(dukunId: String): Int? = when (dukunId) {
        "cermin" -> R.drawable.cermin_latar_dekat
        "comblang" -> R.drawable.comblang_latar_dekat
        "sinyal" -> R.drawable.sinyal_latar_dekat
        "tabib" -> R.drawable.tabib_latar_dekat
        "pimpinan" -> R.drawable.pimpinan_latar_dekat
        "saudagar" -> R.drawable.saudagar_latar_dekat
        "empu" -> R.drawable.empu_latar_dekat
        else -> null
    }

    /**
     * Susulan 2026-09-22 -- padanan ILUSTRASI PENUH WARNA untuk ikon garis di
     * atas. 61 berkas WebP 256px di `drawable-nodpi` (~0,97 MB) hasil konversi
     * 52 PNG 1024x1024 asli (42,46 MB). Sumber 1024px sengaja TIDAK dipakai
     * langsung: layar terpadat (13 SectionCard + 4 ikon sebaris = 17 bitmap)
     * x 4,19 MB per bitmap ARGB_8888 = ~71 MB, cukup untuk OOM. Di 256px
     * jadi 262 KB per bitmap (~4,5 MB residen) -- aman.
     *
     * Dipakai HANYA sebagai penanda bab (lihat SectionCard). 36 pemanggilan
     * [KelyraIcon] langsung TETAP vektor garis, dan itu bukan soal selera:
     * di sana `tint` yang membawa makna, bukan gambarnya. Ikon `figur` yang
     * SAMA diwarnai Mint vs CoralPink untuk menandai DUA ORANG BERBEDA
     * (Stage3HostResultViews.kt:1170 vs :1200); `benangRajut` dipakai begitu
     * juga (:1905/:1931), demikian pula pasangan `centang`/`silang`.
     * Ilustrasi penuh warna tidak bisa menyatakan oposisi itu, jadi dua tier
     * ini permanen: ilustrasi = "ini bab", garis = "ini butir".
     *
     * `null` artinya ikon itu tidak punya padanan ilustrasi -- pemanggil wajib
     * mundur ke vektornya, jangan menganggap selalu ada.
     */
    @DrawableRes
    fun artUntuk(@DrawableRes vectorId: Int): Int? = when (vectorId) {
        R.drawable.ic_hasil_akar -> R.drawable.art_hasil_akar
        R.drawable.ic_hasil_ambang_nego2 -> R.drawable.art_hasil_ambang_nego2
        R.drawable.ic_hasil_benang_rajut -> R.drawable.art_hasil_benang_rajut
        R.drawable.ic_hasil_benang_simpul -> R.drawable.art_hasil_benang_simpul
        R.drawable.ic_hasil_centang -> R.drawable.art_hasil_centang
        R.drawable.ic_hasil_cermin_ambang_nego -> R.drawable.art_hasil_cermin_ambang_nego
        R.drawable.ic_hasil_cermin_cara_meletup -> R.drawable.art_hasil_cermin_cara_meletup
        R.drawable.ic_hasil_cermin_dugaan_asal -> R.drawable.art_hasil_cermin_dugaan_asal
        R.drawable.ic_hasil_cermin_flourish_a -> R.drawable.art_hasil_cermin_flourish_a
        R.drawable.ic_hasil_cermin_flourish_b -> R.drawable.art_hasil_cermin_flourish_b
        R.drawable.ic_hasil_cermin_flourish_c -> R.drawable.art_hasil_cermin_flourish_c
        R.drawable.ic_hasil_cermin_flourish_d -> R.drawable.art_hasil_cermin_flourish_d
        R.drawable.ic_hasil_cermin_laku_item -> R.drawable.art_hasil_cermin_laku_item
        R.drawable.ic_hasil_cermin_lapis_permukaan -> R.drawable.art_hasil_cermin_lapis_permukaan
        R.drawable.ic_hasil_cermin_lapis_tengah -> R.drawable.art_hasil_cermin_lapis_tengah
        R.drawable.ic_hasil_cermin_nasihat_meletup -> R.drawable.art_hasil_cermin_nasihat_meletup
        R.drawable.ic_hasil_cermin_sifat_disimpan -> R.drawable.art_hasil_cermin_sifat_disimpan
        R.drawable.ic_hasil_cermin_watak_keseharian -> R.drawable.art_hasil_cermin_watak_keseharian
        R.drawable.ic_hasil_daun -> R.drawable.art_hasil_daun
        R.drawable.ic_hasil_dua_kutub -> R.drawable.art_hasil_dua_kutub
        R.drawable.ic_hasil_duduk -> R.drawable.art_hasil_duduk
        R.drawable.ic_hasil_figur -> R.drawable.art_hasil_figur
        R.drawable.ic_hasil_gulungan -> R.drawable.art_hasil_gulungan
        R.drawable.ic_hasil_jam_pasir -> R.drawable.art_hasil_jam_pasir
        R.drawable.ic_hasil_jangkar -> R.drawable.art_hasil_jangkar
        R.drawable.ic_hasil_kalender -> R.drawable.art_hasil_kalender
        R.drawable.ic_hasil_kasih -> R.drawable.art_hasil_kasih
        R.drawable.ic_hasil_kilau -> R.drawable.art_hasil_kilau
        R.drawable.ic_hasil_kompas -> R.drawable.art_hasil_kompas
        R.drawable.ic_hasil_kristal -> R.drawable.art_hasil_kristal
        R.drawable.ic_hasil_kunci -> R.drawable.art_hasil_kunci
        R.drawable.ic_hasil_label -> R.drawable.art_hasil_label
        R.drawable.ic_hasil_lampu -> R.drawable.art_hasil_lampu
        R.drawable.ic_hasil_maaf -> R.drawable.art_hasil_maaf
        R.drawable.ic_hasil_mahkota -> R.drawable.art_hasil_mahkota
        R.drawable.ic_hasil_neraca -> R.drawable.art_hasil_neraca
        R.drawable.ic_hasil_ombak -> R.drawable.art_hasil_ombak
        R.drawable.ic_hasil_panah_turun -> R.drawable.art_hasil_panah_turun
        R.drawable.ic_hasil_penggaris -> R.drawable.art_hasil_penggaris
        R.drawable.ic_hasil_perban -> R.drawable.art_hasil_perban
        R.drawable.ic_hasil_peringatan -> R.drawable.art_hasil_peringatan
        R.drawable.ic_hasil_perisai -> R.drawable.art_hasil_perisai
        R.drawable.ic_hasil_permata -> R.drawable.art_hasil_permata
        R.drawable.ic_hasil_petir -> R.drawable.art_hasil_petir
        R.drawable.ic_hasil_putaran -> R.drawable.art_hasil_putaran
        R.drawable.ic_hasil_silang -> R.drawable.art_hasil_silang
        R.drawable.ic_hasil_simbol_cermin -> R.drawable.art_hasil_simbol_cermin
        R.drawable.ic_hasil_stop -> R.drawable.art_hasil_stop
        R.drawable.ic_hasil_tanda_tanya -> R.drawable.art_hasil_tanda_tanya
        R.drawable.ic_hasil_tangga -> R.drawable.art_hasil_tangga
        R.drawable.ic_hasil_teropong -> R.drawable.art_hasil_teropong
        R.drawable.ic_hasil_topeng -> R.drawable.art_hasil_topeng
        R.drawable.ic_hasil_toples -> R.drawable.art_hasil_toples
        R.drawable.ic_hasil_tunas -> R.drawable.art_hasil_tunas
        R.drawable.ic_pusaka_cermin -> R.drawable.art_pusaka_cermin
        R.drawable.ic_pusaka_comblang -> R.drawable.art_pusaka_comblang
        R.drawable.ic_pusaka_empu -> R.drawable.art_pusaka_empu
        R.drawable.ic_pusaka_pimpinan -> R.drawable.art_pusaka_pimpinan
        R.drawable.ic_pusaka_saudagar -> R.drawable.art_pusaka_saudagar
        R.drawable.ic_pusaka_sinyal -> R.drawable.art_pusaka_sinyal
        R.drawable.ic_pusaka_tabib -> R.drawable.art_pusaka_tabib
        else -> null
    }
}

/**
 * Wrapper tunggal untuk menampilkan ikon dari [KelyraIconRegistry]. SEMUA
 * pemanggilan ikon hasil lewat sini -- bukan `Icon(painterResource(...))`
 * ditulis ulang di tiap host, supaya ukuran/warna bawaan konsisten satu tempat.
 *
 * `contentDescription = null` (bawaan) untuk pemakaian DEKORATIF -- ikon di
 * sebelah teks yang sudah menjelaskan dirinya sendiri, pembaca layar boleh
 * melewatinya. Isi eksplisit HANYA kalau ikon itu satu-satunya penanda makna
 * tanpa teks yang setara di sebelahnya (baca panduan aksesibilitas ui-ux-pro-max
 * yang dipakai menyusun Fase 2: "decorative beside visible text -> aria-hidden;
 * meaningful without equivalent visible text -> beri nama").
 */
@Composable
fun KelyraIcon(
    @DrawableRes id: Int,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    size: Dp = 18.dp
) {
    Icon(
        painter = painterResource(id = id),
        contentDescription = contentDescription,
        tint = tint,
        modifier = modifier.size(size)
    )

}

/**
 * Ilustrasi penuh warna dari [KelyraIconRegistry.artUntuk].
 *
 * SENGAJA [Image], bukan [Icon]: `Icon` memasang `tint` sebagai ColorFilter ke
 * seluruh painter, jadi ilustrasi apa pun akan rata jadi siluet satu warna --
 * persis menghapus alasan aset ini dibuat. [ContentScale.Fit], bukan `Crop`,
 * karena kanvasnya persegi dengan margin sengaja (~28% dari lebar) dan
 * BACA-DULU asetnya meminta "contain".
 *
 * `size` WAJIB eksplisit di tiap pemanggilan: berkasnya di `drawable-nodpi`,
 * jadi ukuran intrinsiknya terkunci 256px (= 64dp di xxhdpi) kalau dibiarkan.
 * Diuji pada latar kartu sesungguhnya (MysticalSurface #190E2E): 14dp tak
 * terbaca, 28dp terbaca, 56dp baru benar-benar hidup.
 */
@Composable
fun KelyraArtIcon(
    @DrawableRes id: Int,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    size: Dp = 28.dp
) {
    Image(
        painter = painterResource(id = id),
        contentDescription = contentDescription,
        contentScale = ContentScale.Fit,
        modifier = modifier.size(size)
    )
}
