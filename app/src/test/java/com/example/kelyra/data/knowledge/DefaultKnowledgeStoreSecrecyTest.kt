package com.example.kelyra.data.knowledge

import com.example.kelyra.data.repository.KelyraAIEngine
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-03 — "apakah knowledge advanced untuk membaca data sekunder
 * sudah ada... tambahkan knowledge cara konversi data primer ke sekunder, buat
 * versi advanced knowledge", dilanjutkan "lengkapi lagi tentang knowledge untuk
 * data sekunder, metodenya, variabel yg dipakai, cara bandingin dll." 18 entri
 * baru ditambahkan ke [DefaultKnowledgeStore] (1 ringkasan metodologi + 12
 * per-kerangka analisis + 5 metodologi lanjutan -- kekuatan bukti, dua uji
 * penyeimbang kalimat, cara membandingkan data berlawanan arah, struktur
 * variabel/facet, kesetiaan kerangka), merangkum `MASTER_SYSTEM_PROMPT_TAHAP2`
 * di level konsep, TANPA menyalin nama variabel internal atau istilah sistem
 * apa pun -- prefiks `metodologi_`/`kerangka_` di `unitId`, dipisah dari 29
 * entri BaZi/Primbon lama (prefiks `bazi_`/`primbon_`).
 *
 * ⚠️ **TEMUAN NYATA saat menulis tes ini (dijalankan sungguhan, bukan
 * diasumsikan aman)**: ke-29 entri BaZi/Primbon LAMA bocor istilah rahasia
 * KERAS besar-besaran ("Ba Zi", "Day Master", "Heavenly Stem", "weton",
 * "primbon", "neptu", nama pamor/wuku, dst.) -- SENGAJA seperti itu, karena
 * ke-29 entri itu memang REFERENSI mentah untuk ruang admin (dibaca manusia
 * lewat dashboard), bukan naskah yang tampil ke pengguna. Sebelum susulan
 * [KelyraAIEngine.blokReferensiPengetahuan] ada, kebocoran itu TIDAK masalah
 * (katalog terputus total dari AI). SEKARANG katalog tersambung ke prompt
 * Tahap 3 -- solusinya BUKAN memaksa ke-29 entri lama jadi bersih (akan
 * merusak nilainya sebagai referensi teknis), TAPI menyaringnya di titik
 * penyambungan lewat `SecrecyGuard.bersih()` (lihat tes kedua di bawah).
 * Karena itu tes PERTAMA di sini SENGAJA hanya memindai 18 entri BARU
 * (yang memang dirancang bersih sejak lahir), bukan seluruh katalog.
 */
class DefaultKnowledgeStoreSecrecyTest {

    private val idEntriBaru = listOf(
        "metodologi_data_primer_ke_sekunder",
        "kerangka_jangkar_panggilan_hidup",
        "kerangka_dinamika_karakter_batin",
        "kerangka_gaya_relasi_pemicu_kuras_energi",
        "kerangka_permasalahan_hidup_simpul_eksistensial",
        "kerangka_pesona_musim_pikat",
        "kerangka_corak_nilai_pertukaran",
        "kerangka_karakter_inti",
        "kerangka_corak_kerja_tempo_kelompok",
        "kerangka_risiko_ongkos_nyata",
        "kerangka_kapasitas_latihan",
        "kerangka_dua_kutub",
        "kerangka_watak_keseharian",
        "metodologi_gerbang_kekuatan_bukti",
        "metodologi_uji_nasib_mutlak_kekhususan",
        "metodologi_metode_keinginan_respon",
        "metodologi_struktur_variabel_facet",
        "metodologi_prinsip_kesetiaan_kerangka"
    )

    @Test
    fun `18 entri metodologi BARU lolos SecrecyGuard -- tag, core, dan meta`() {
        val daftar = DefaultKnowledgeStore.getDefaultKnowledgeUnits()
            .filter { it.unitId in idEntriBaru }
        assertTrue("Ke-18 entri baru wajib ditemukan di katalog", daftar.size == 18)

        val bocor = mutableListOf<String>()
        for (unit in daftar) {
            for ((label, teks) in listOf("tag" to unit.tag, "core" to unit.core, "meta" to unit.meta)) {
                if (!SecrecyGuard.bersih(teks)) {
                    val istilah = SecrecyGuard.istilahBocor(teks).joinToString(", ")
                    bocor += "${unit.unitId}.$label bocor istilah: $istilah"
                }
            }
        }
        assertTrue(
            "18 entri metodologi baru SENGAJA ditulis di level konsep supaya bersih -- " +
                "kalau ada yang bocor berarti tertulis salah:\n" + bocor.joinToString("\n"),
            bocor.isEmpty()
        )
    }

    @Test
    fun `seluruh katalog bawaan (termasuk 29 entri lama yang bocor) tetap AMAN begitu lewat blokReferensiPengetahuan`() {
        // Ini tes yang SUNGGUHAN menjamin keamanan jalur AI -- bukan katalog
        // mentahnya yang wajib bersih, tapi APA YANG SAMPAI KE PROMPT. Memakai
        // batasEntri besar (999) supaya SEMUA entri (bersih maupun bocor)
        // dipertimbangkan untuk masuk -- membuktikan penyaringnya bekerja
        // pada skala penuh, bukan cuma kebetulan tidak kepilih karena kalah
        // prioritas oleh batasEntri bawaan (10).
        val seluruhKatalog = DefaultKnowledgeStore.getDefaultKnowledgeUnits()
        val blok = KelyraAIEngine.blokReferensiPengetahuan(seluruhKatalog, batasEntri = 999)
        assertTrue(
            "blokReferensiPengetahuan() WAJIB menyaring keluar seluruh entri yang bocor " +
                "istilah rahasia, walau sumbernya (katalog bawaan) sendiri masih memuatnya",
            SecrecyGuard.bersih(blok)
        )
    }

    @Test
    fun `unitId di seluruh katalog bawaan unik, tidak ada tabrakan`() {
        val ids = DefaultKnowledgeStore.getDefaultKnowledgeUnits().map { it.unitId }
        assertTrue(
            "Ditemukan unitId duplikat: " + ids.groupingBy { it }.eachCount().filter { it.value > 1 }.keys,
            ids.size == ids.toSet().size
        )
    }
}
