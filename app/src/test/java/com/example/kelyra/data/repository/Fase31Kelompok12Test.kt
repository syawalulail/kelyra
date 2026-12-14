package com.example.kelyra.data.repository

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 31 (TAHAP XII) — Kelompok 12 (Watak Keseharian) + pencabutan daftar ABAIKAN untuk
 * delapan variabel yang FASE 30 baru menyalakan. Sama seperti Fase1719Tahap2PerluasanTest:
 * karena Tahap 2 hanya dijalankan lewat AI sungguhan (tidak bisa diuji di lingkungan ini
 * tanpa API key), yang diuji adalah kelengkapan & konsistensi skema prompt itu sendiri.
 */
class Fase31Kelompok12Test {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2

    // ======================= Pencabutan daftar ABAIKAN =======================

    @Test
    fun `delapan variabel yang dulu diabaikan sekarang TIDAK ada di kalimat ABAIKAN`() {
        val awal = prompt.indexOf("Catatan: DATA_PRIMER yang kau terima")
        val akhir = prompt.indexOf("CATATAN PENTING (FASE 31)")
        assertTrue("Kalimat ABAIKAN tidak ditemukan", awal in 0 until akhir)
        val kalimatAbaikan = prompt.substring(awal, akhir)

        for (v in listOf(
            "V_HARI", "V_PASARAN", "V_TANGGAL", "V_BULAN", "V_JAM_UMUM",
            "V_JAM_RINCI", "V_ARAH_REZEKI", "V_RANAH_1", "V_RANAH_2", "V_RANAH_3", "V_RANAH_4"
        )) {
            assertFalse(
                "$v masih ada di kalimat ABAIKAN -- pencabutannya gagal",
                kalimatAbaikan.contains(v)
            )
        }
        // Variabel yang MEMANG masih sah diabaikan (dari FASE 15/16, sifatnya kondisional)
        // harus tetap ada supaya tidak ada yang menyangka SEMUA variabel kini wajib dipakai.
        assertTrue(kalimatAbaikan.contains("V_MODAL_ALAMI"))
        assertTrue(kalimatAbaikan.contains("V_DAYA_KOSONG"))
        assertTrue(kalimatAbaikan.contains("V_KUTUB_DIRI"))
    }

    @Test
    fun `kedelapan variabel yang dicabut disebut eksplisit sudah dicabut, bukan hilang diam-diam`() {
        assertTrue(
            "Pencabutan wajib terdokumentasi di prompt sendiri, supaya tidak ada yang " +
                "menganggapnya lupa ditulis lalu menambahkannya kembali ke daftar ABAIKAN",
            prompt.contains("CATATAN PENTING (FASE 31)") &&
                prompt.contains("DICABUT dari daftar")
        )
    }

    // ======================= Kelompok 12 =======================

    @Test
    fun `Kelompok 12 punya seksi lengkap dengan keempat field`() {
        assertTrue(prompt.contains("KELOMPOK 12"))
        for (field in listOf(
            "watak_kesehariaan", "sifat_yang_disimpan", "cara_kau_meletup", "nasihat_meletup"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt", prompt.contains(field))
        }
    }

    @Test
    fun `watak_kesehariaan dan sifat_yang_disimpan bersumber dari facet V_SIFAT_ASLI yang benar`() {
        val awal = prompt.indexOf("KELOMPOK 12")
        val akhir = prompt.indexOf("METODE DUA ORANG", awal)
        val blok = prompt.substring(awal, akhir)
        assertTrue(blok.contains("V_SIFAT_ASLI:kentara"))
        assertTrue(blok.contains("V_SIFAT_ASLI:tersimpan"))
        assertTrue(blok.contains("V_SIFAT_ASLI:yang_menyalakan"))
        assertTrue(blok.contains("V_SIFAT_ASLI:yang_memadamkan"))
    }

    @Test
    fun `cara_kau_meletup wajib dua sisi sekaligus, seperti dua_kutub`() {
        val awal = prompt.indexOf("KELOMPOK 12")
        val akhir = prompt.indexOf("METODE DUA ORANG", awal)
        val blokRapi = prompt.substring(awal, akhir).replace(Regex("\\s+"), " ")
        assertTrue(blokRapi.contains("WAJIB tulis DUA SISI SEKALIGUS"))
        assertTrue(blokRapi.contains("DILARANG memilih hanya satu sisi"))
    }

    @Test
    fun `nasihat_meletup tunduk pada aturan mutlak Kelompok 9 -- penghenti konkret`() {
        val awal = prompt.indexOf("KELOMPOK 12")
        val akhir = prompt.indexOf("METODE DUA ORANG", awal)
        val blokRapi = prompt.substring(awal, akhir).replace(Regex("\\s+"), " ")
        assertTrue(blokRapi.contains("TUNDUK PADA ATURAN MUTLAK Kelompok 9"))
        assertTrue(blokRapi.contains("tindakan konkret yang bisa diamati"))
        assertTrue(
            "Larangan menambal dengan nasihat generik tidak ada",
            blokRapi.contains("kendalikan emosimu")
        )
    }

    @Test
    fun `kuota wajib Kelompok 12 tertulis dengan angka yang tepat`() {
        val awal = prompt.indexOf("KELOMPOK 12")
        val akhir = prompt.indexOf("METODE DUA ORANG", awal)
        val blok = prompt.substring(awal, akhir)
        val blokRapi = blok.replace(Regex("\\s+"), " ") // tekstualnya terbungkus baris di sumber
        assertTrue(blokRapi.contains("KUOTA WAJIB"))
        assertTrue("Angka minimal 6 sifat tidak ada", blokRapi.contains("sedikitnya 6 sifat"))
        assertTrue("Syarat minimal 2 berlawanan tidak ada", blokRapi.contains("sedikitnya 2 yang saling berpasangan berlawanan"))
        assertTrue("Syarat minimal 1 tidak sedap tidak ada", blokRapi.contains("sedikitnya 1 yang tidak sedap"))
        assertTrue(
            "Pengecualian saat data kurang dari 6 tidak ada -- tanpa ini kuota bisa " +
                "memaksa AI mengarang data yang tidak tersedia",
            blokRapi.contains("kurang dari 6 sifat total")
        )
    }

    // ======================= Konsistensi struktural =======================

    @Test
    fun `catatan V_SIFAT_ASLI menjelaskan bentuknya yang beda dari variabel lain`() {
        assertTrue(prompt.contains("Catatan V_SIFAT_ASLI"))
        assertTrue(prompt.contains("kentara") && prompt.contains("yang_menyalakan") && prompt.contains("yang_memadamkan"))
    }

    @Test
    fun `V_SIFAT_ASLI masuk daftar variabel individu`() {
        val awal = prompt.indexOf("DAFTAR VARIABEL")
        val akhir = prompt.indexOf("KELOMPOK 1 ")
        val blok = prompt.substring(awal, akhir)
        assertTrue(blok.contains("Individu:") && blok.contains("V_SIFAT_ASLI"))
    }

    @Test
    fun `skema JSON pihak_a memuat keempat field Kelompok 12`() {
        val awalPihakA = prompt.indexOf("\"pihak_a\": {")
        val awalPihakB = prompt.indexOf("\"pihak_b\":")
        assertTrue(awalPihakA in 0 until awalPihakB)
        val blokPihakA = prompt.substring(awalPihakA, awalPihakB)
        for (field in listOf(
            "watak_kesehariaan", "sifat_yang_disimpan", "cara_kau_meletup", "nasihat_meletup"
        )) {
            assertTrue("Field '$field' tidak ada di skema pihak_a", blokPihakA.contains("\"$field\""))
        }
    }

    @Test
    fun `Kelompok 12 masuk urutan kerja wajib dan uji tumpang tindih`() {
        assertTrue(prompt.contains("Kelompok 12 (berdiri sendiri dari V_SIFAT_ASLI"))
        assertTrue(prompt.contains("Kelompok 1-6, 8, 9, 10, 11, 12"))
    }

    @Test
    fun `daftar periksa akhir mencakup kuota, dua sisi, dan penghenti Kelompok 12`() {
        assertTrue(prompt.contains("19. Kelompok 12 KUOTA WAJIB"))
        assertTrue(prompt.contains("20. cara_kau_meletup"))
        assertTrue(prompt.contains("21. nasihat_meletup"))
    }

    // ======================= Kebersihan =======================

    @Test
    fun `seksi Kelompok 12 bersih dari istilah metode`() {
        val awal = prompt.indexOf("KELOMPOK 12")
        val akhir = prompt.indexOf("METODE DUA ORANG", awal)
        val blok = prompt.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(blok)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertTrue("Kelompok 12 bocor istilah metode: ${temuan.map { it.istilah }}", temuan.isEmpty())
    }

    @Test
    fun `PETA_LAWAN_KATA milik FASE 30 tidak menyebut nama sistem sumber apa pun`() {
        // Jaring pengaman langsung: kata kunci yang dipakai untuk mendeteksi pasangan
        // berlawanan harus murni kata sifat harian, bukan istilah metode.
        val (menyalakanContoh, memadamkanContoh) = com.example.kelyra.data.astrology
            .KelyraDeterministicKnowledgeEngine.temukanPasanganBerlawanan(
                listOf(
                    com.example.kelyra.data.astrology.KelyraDeterministicKnowledgeEngine
                        .SumberSifat("s1", listOf("lekas panas dan pemarah")),
                    com.example.kelyra.data.astrology.KelyraDeterministicKnowledgeEngine
                        .SumberSifat("s2", listOf("cepat kembali tenang"))
                )
            )
        val gabungan = (menyalakanContoh + memadamkanContoh).joinToString(" ")
        val temuan = SecrecyGuard.scan(gabungan).filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
        assertTrue("Contoh pasangan berlawanan bocor istilah metode: ${temuan.map { it.istilah }}", temuan.isEmpty())
    }
}
