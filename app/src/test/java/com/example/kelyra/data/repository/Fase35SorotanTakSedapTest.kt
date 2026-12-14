package com.example.kelyra.data.repository

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 35 (TAHAP XIII) — "Kartu bagikan boleh memuat sifat tak sedap". Sebelum fase ini, ATURAN
 * SOROTAN butir 3 melarang MENTAH-MENTAH kalimat yang "memalukan pemiliknya" masuk kartu ramalan
 * -- padahal sifat tak sedap yang diakui SENDIRI, bernada memiliki (bukan tuduhan), justru
 * kutipan yang paling kuat untuk dibagikan. Fase ini melonggarkan larangan itu SECARA SEMPIT:
 * hanya untuk pengakuan diri Pihak A, dan HANYA mengubah bingkai (siapa mengaku vs siapa
 * dituduh) -- bukan mengizinkan tuduhan telanjang, dan sama sekali tidak menyentuh larangan
 * menyudutkan Pihak B (bacaan 2 orang).
 */
class Fase35SorotanTakSedapTest {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT

    // ======================= Kaidah baru butir 3b =======================

    @Test
    fun `sifat tak sedap boleh masuk sorotan bila pengakuan diri bernada memiliki`() {
        assertTrue(
            "Kaidah baru FASE 35 tidak ditemukan di ATURAN SOROTAN",
            prompt.contains("SIFAT TAK SEDAP BOLEH masuk sorotan (FASE 35)")
        )
        assertTrue(
            "Syarat pembeda (pengakuan diri, bukan tuduhan) tidak ada",
            prompt.contains("PENGAKUAN DIRI BERNADA MEMILIKI")
        )
    }

    @Test
    fun `contoh dilarang dan boleh dari rencana ada verbatim`() {
        assertTrue(
            "Contoh tuduhan memalukan yang tetap dilarang tidak ada",
            prompt.contains("Kamu haus pujian dan gampang meremehkan orang.")
        )
        assertTrue(
            "Contoh pengakuan diri yang kini diperbolehkan tidak ada",
            prompt.contains("Sumbuku pendek")
        )
    }

    @Test
    fun `uji cepatnya dijelaskan, bukan cuma dicontohkan`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Uji cepat (wajar diucapkan pemiliknya sendiri) tidak dijelaskan -- tanpa ini " +
                "aturan cuma dua contoh tanpa kaidah umum",
            rapi.contains("WAJAR diucapkan pemiliknya sendiri tentang dirinya sendiri")
        )
    }

    // ======================= Yang TIDAK berubah =======================

    @Test
    fun `larangan menyudutkan Pihak B pada bacaan 2 orang tetap tegas, tidak ikut longgar`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Penegasan bahwa pelonggaran HANYA untuk Pihak A tidak ada",
            rapi.contains("HANYA berlaku untuk sifat milik Pihak A")
        )
        assertTrue(
            "Penegasan larangan Pihak B TIDAK BERUBAH tidak ada",
            rapi.contains("Larangan menyudutkan Pihak B pada bacaan 2 orang TIDAK BERUBAH")
        )
        assertTrue(
            "Penutup tegas: sifat negatif Pihak B tidak pernah masuk sorotan, diakui atau dituduhkan",
            rapi.contains("sifat negatif Pihak B tidak pernah masuk sorotan dalam bentuk apa pun")
        )
    }

    @Test
    fun `larangan menakut-nakuti tanpa jalan keluar tetap ada, hanya dipindah ke butir 3a`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("DILARANG menakut-nakuti tanpa jalan keluar"))
        assertTrue(rapi.contains("jalan keluarnya ikut disebut dalam kalimat yang SAMA"))
    }

    @Test
    fun `butir SOROTAN lain (1 2 4 5 6) tidak ikut hilang saat butir 3 direvisi`() {
        assertTrue("Butir 1 (memilih bukan mengarang) hilang", prompt.contains("1. MEMILIH, BUKAN MENGARANG"))
        assertTrue("Butir 2 (berdiri sendiri) hilang", prompt.contains("2. BERDIRI SENDIRI"))
        assertTrue("Butir 4 (bebas istilah sumber) hilang", prompt.contains("4. BEBAS ISTILAH SUMBER"))
        assertTrue("Butir 5 (layak_dibagikan) hilang", prompt.contains("5. \"layak_dibagikan\""))
        assertTrue("Butir 6 (batas kata) hilang", prompt.contains("6. \"kalimat_utama\" MAKS 18 kata"))
    }

    // ======================= Kerahasiaan tidak ikut longgar =======================

    @Test
    fun `revisi butir 3 tidak membocorkan istilah metode`() {
        val awal = prompt.indexOf("ATURAN SOROTAN")
        val akhir = prompt.indexOf("ATURAN KHUSUS UNTUK KARAKTER 2 INPUT")
        assertTrue("Seksi ATURAN SOROTAN tidak ditemukan", awal in 0 until akhir)
        val seksi = prompt.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(seksi)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertEquals(
            "Seksi ATURAN SOROTAN bocor istilah metode setelah FASE 35: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }
}
