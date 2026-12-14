package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 11 — dua hal diuji terpisah dari [DataPrimerSecrecyTest]/[LexiconCoverageTest]:
 * 1. Watak yang tadinya cuma ada di `entity.varian[]` (28 entitas, 56 varian, dulu hilang
 *    total) sekarang benar-benar sampai ke JSON yang dikirim ke Tahap 2.
 * 2. Enam variabel yang sudah dihitung tapi dulu tak pernah dikirim (V_HARI, V_PASARAN,
 *    V_ARAH_REZEKI, V_JAM_UMUM, V_TANGGAL, V_BULAN) sekarang benar-benar muncul berisi.
 */
class Fase11VarianDanVariabelBaruTest {

    // Ahad (Minggu), 1 Januari 2023 -- dipilih murni karena harinya Ahad; wataknya di
    // HARI_AHAD sengaja disimpan sebagai varian_a/varian_b saat FASE 10 menggabungkan.
    private val tanggalAhad = "2023-01-01"

    @Test
    fun `watak dari varian HARI_AHAD ikut terkirim, tidak lagi hilang`() {
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tanggalAhad)
        assertTrue("Tanggal uji bukan hari Ahad, perbaiki tanggalnya", primary.dino.lowercase().let { it == "ahad" || it == "minggu" })

        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)

        // "Dapat memerintah" HANYA ada di varian_a HARI_AHAD, tidak ada di top-level manapun.
        // Kalau ini muncul di JSON, varian[] benar-benar sudah dibaca appendVar.
        assertTrue(
            "Watak dari varian (\"Dapat memerintah\") tidak ditemukan di Data Primer -- " +
                "varian[] belum benar-benar terbaca",
            json.contains("Dapat memerintah")
        )
        // "Suka bimbang" hanya ada di varian_b.
        assertTrue(
            "Watak dari varian kedua (\"Suka bimbang\") tidak ditemukan di Data Primer",
            json.contains("Suka bimbang")
        )
    }

    @Test
    fun `enam variabel yang dulu tak pernah dikirim sekarang muncul berisi`() {
        // Bacaan satu orang: dua_orang=false, jadi kunci variabel TANPA akhiran "_A".
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tanggalAhad, "14:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)

        for (kunci in listOf("V_HARI", "V_PASARAN", "V_ARAH_REZEKI", "V_JAM_UMUM", "V_TANGGAL", "V_BULAN")) {
            assertTrue(
                "Variabel \"$kunci\" tidak ditemukan sama sekali di Data Primer satu orang",
                json.contains("\"$kunci\":")
            )
        }
    }

    @Test
    fun `enam variabel baru juga terkirim untuk Pihak B pada bacaan dua orang`() {
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(
            "1992-04-23", "02:00", "1995-08-17"
        )
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1995-08-17")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

        for (dasar in listOf("V_HARI", "V_PASARAN", "V_ARAH_REZEKI", "V_JAM_UMUM", "V_TANGGAL", "V_BULAN")) {
            assertTrue("\"${dasar}_A\" tidak ditemukan", json.contains("\"${dasar}_A\":"))
            assertTrue("\"${dasar}_B\" tidak ditemukan", json.contains("\"${dasar}_B\":"))
        }

        // "ranah warisan" SENGAJA tidak diduplikasi sebagai variabel terpisah (FASE 4 sudah
        // mengirim isi yang sama lewat V_RANAH_1) -- tegaskan itu tidak diam-diam ditambahkan.
        assertFalse(json.contains("V_RANAH_WARISAN"))
    }

    @Test
    fun `data primer dengan varian tergabung tetap bersih dari istilah terlarang`() {
        val tanggalCakupanVarian = listOf("2023-01-01", "2023-01-02", "2023-01-03", "2023-01-04", "1992-04-23")
        for (tgl in tanggalCakupanVarian) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah varian+variabel baru digabung: $temuan", temuan.isEmpty())
        }
    }
}
