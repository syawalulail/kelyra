package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 29 (TAHAP XI) — mekanisme GAS: UJI RELATE & DAYA SINGGUNG + Tingkat Pelembutan.
 *
 * Sebelum fase ini sistem punya sembilan mekanisme pengekang (Gerbang Kekuatan Bukti, Uji
 * Nasib Mutlak, Uji Tumpang Tindih, Bahasa Aman, Pantangan Kata, Uji Etika, Gerbang HR,
 * Gerbang Negosiasi, Secrecy Guard) dan NOL mekanisme penajam. Hasil yang hambar bukan
 * kegagalan pelaksanaan — itu keluaran yang persis diminta rancangannya.
 *
 * Yang paling penting dijaga di sini: ujinya harus BERREL DUA. Versi awal rancangan hanya
 * punya rel bawah (minimal sekeras apa) tanpa batas atas — dan uji semacam itu mendorong
 * naskah makin lama makin kasar karena tidak ada yang menahannya.
 */
class Fase29RelateSinggungTest {

    private val promptTahap3 = KelyraAIEngine.MASTER_SYSTEM_PROMPT
    private val promptTahap2 = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= Dua rel, bukan satu =======================

    @Test
    fun `uji relate dan daya singgung punya REL BAWAH dan REL ATAS`() {
        assertTrue("Seksi ujinya tidak ada di prompt Tahap 3",
            promptTahap3.contains("UJI RELATE & DAYA SINGGUNG"))
        assertTrue("Rel bawah (jangan hambar) tidak ada",
            promptTahap3.contains("REL BAWAH"))
        assertTrue("Rel atas (jangan melukai) tidak ada — tanpa ini ujinya mendorong naskah makin kasar",
            promptTahap3.contains("REL ATAS"))
    }

    @Test
    fun `alat ukurnya senyum kecut, bukan wajah memerah`() {
        assertTrue(promptTahap3.contains("SENYUM KECUT"))
        assertTrue(
            "Ketiga hasil kalibrasi wajib disebut supaya batas atas dan bawahnya jelas",
            promptTahap3.contains("MENGANGGUK DATAR") && promptTahap3.contains("TERSINGGUNG")
        )
        assertTrue(
            "Sasaran akhirnya harus dinyatakan tegas",
            promptTahap3.contains("BUKAN wajah memerah")
        )
    }

    @Test
    fun `rel atas punya tiga syarat yang wajib lolos sekaligus`() {
        val awal = promptTahap3.indexOf("REL ATAS")
        val akhir = promptTahap3.indexOf("ALAT UKURNYA")
        assertTrue("Blok REL ATAS tidak ditemukan", awal in 0 until akhir)
        val blok = promptTahap3.substring(awal, akhir)
        assertTrue("Syarat 'tidak terdorong membela diri' hilang", blok.contains("membela diri"))
        assertTrue("Syarat 'ada sisi mengimbangi' hilang", blok.contains("mengimbangi"))
        assertTrue("Syarat 'tidak menghakimi harga diri' hilang", blok.contains("harga dirinya"))
    }

    // ======================= Tingkat pelembutan =======================

    @Test
    fun `tingkat pelembutan P1 P2 P3 terpasang dengan kaidah penentunya`() {
        assertTrue(promptTahap3.contains("TINGKAT PELEMBUTAN"))
        for (tingkat in listOf("P1 (", "P2 (", "P3 (")) {
            assertTrue("Tingkat $tingkat tidak ada", promptTahap3.contains(tingkat))
        }
        assertTrue(
            "Kaidah inti hilang: pelembutan boleh mengubah bingkai, TIDAK boleh mengubah klaim",
            promptTahap3.contains("TIDAK BOLEH mengubah ISI KLAIM")
        )
    }

    @Test
    fun `beda vonis dan pengamatan dicontohkan gamblang`() {
        assertTrue(promptTahap3.contains("BEDA VONIS DAN PENGAMATAN"))
        assertTrue(
            "Contoh vonis telanjang yang dilarang tidak ada",
            promptTahap3.contains("Kamu adalah seorang pemarah")
        )
        assertTrue(
            "Contoh pengamatan host yang diperbolehkan tidak ada",
            promptTahap3.contains("Mbah merasakan api darimu")
        )
    }

    // ======================= Daftar larangan kata dicabut =======================

    @Test
    fun `daftar label menghakimi sudah dicabut dari BAHASA AMAN`() {
        // Kata-kata ini dulu dilarang mutlak. Sekarang boleh, diatur lewat tingkat
        // pelembutan — bukan lewat larangan kata.
        assertFalse(
            "Baris larangan label menghakimi masih ada; kosakata temperamen tetap terberangus",
            promptTahap2.contains("Label menghakimi sebagai sifat orang:")
        )
        assertTrue(
            "Alasan pencabutannya wajib tertulis, supaya tidak dikembalikan tanpa sadar",
            promptTahap2.contains("DIHAPUS dari sini")
        )
    }

    @Test
    fun `larangan yang benar-benar menjaga TETAP ada`() {
        // Pencabutan daftar label TIDAK boleh ikut melonggarkan yang lain.
        assertTrue("Istilah sumber wajib tetap terlarang (kerahasiaan metode)",
            promptTahap2.contains("Nama sistem sumber:"))
        assertTrue("Nama kerangka psikologi wajib tetap terlarang",
            promptTahap2.contains("Nama kerangka:"))
        assertTrue("Gerbang Kekuatan Bukti wajib tetap ada — inilah yang sebenarnya mencegah tuduhan",
            promptTahap2.contains("GERBANG KEKUATAN BUKTI"))
        assertTrue("Uji Nasib Mutlak wajib tetap ada",
            promptTahap2.contains("UJI NASIB MUTLAK"))
    }

    // ======================= Sisi pasokan di Tahap 2 =======================

    @Test
    fun `Tahap 2 punya UJI KEKHUSUSAN sebagai penyeimbang`() {
        assertTrue(
            "Tanpa ini Tahap 2 menyerahkan kesimpulan kabur, dan Tahap 3 tidak bisa " +
                "menambahkan kekhususan yang tidak pernah ada",
            promptTahap2.contains("UJI KEKHUSUSAN")
        )
        assertTrue(
            "Perintah untuk tidak mengaburkan demi terdengar aman hilang",
            promptTahap2.contains("DILARANG mengaburkan kesimpulan demi terdengar aman")
        )
    }

    @Test
    fun `daftar periksa Tahap 2 ikut menegakkan uji kekhususan`() {
        assertTrue(promptTahap2.contains("17. UJI KEKHUSUSAN"))
        assertTrue(promptTahap2.contains("18. Adakah kesimpulan yang kau kaburkan"))
    }

    @Test
    fun `aturan output tiap host ikut menuntut dua rel itu`() {
        for ((id, host) in listOf("cermin" to "Mbah Aruna", "sinyal" to "Obaa Hoshi")) {
            val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            assertTrue(
                "Aturan output host $id belum menuntut UJI RELATE & DAYA SINGGUNG",
                prompt.contains("WAJIB lolos UJI RELATE & DAYA SINGGUNG")
            )
            assertTrue(
                "Aturan output host $id belum menyebut tingkat pelembutan",
                prompt.contains("TINGKAT PELEMBUTAN P1/P2/P3")
            )
        }
    }

    // ======================= Kerahasiaan tidak ikut longgar =======================

    @Test
    fun `seksi baru tidak membocorkan istilah metode`() {
        val awal = promptTahap3.indexOf("UJI RELATE & DAYA SINGGUNG")
        val akhir = promptTahap3.indexOf("ATURAN SOROTAN")
        assertTrue(awal in 0 until akhir)
        val seksiBaru = promptTahap3.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(seksiBaru)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertEquals(
            "Seksi FASE 29 bocor istilah metode: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }
}
