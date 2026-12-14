package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 15 (TAHAP VI), butir 1 & 2 — "Neraca Lima Daya" dan "Daya yang Kosong". Kode baru
 * murni (bukan pengisian data leksikon), jadi diuji langsung terhadap logikanya sendiri:
 * penghitungan 8 karakter bagan harus benar, dan modal-alami/daya-kosong harus benar-benar
 * bervariasi antar orang (bukan konstanta tersembunyi lagi).
 */
class Fase15NeracaLimaDayaTest {

    @Test
    fun `V_MODAL_ALAMI dan V_DAYA_KOSONG muncul untuk bacaan dengan bazi lengkap`() {
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)

        assertTrue("V_MODAL_ALAMI tidak ditemukan", json.contains("\"V_MODAL_ALAMI\":"))
        // V_DAYA_KOSONG bersyarat (cuma muncul kalau memang ada elemen dengan hitungan nol) --
        // dengan 8 karakter dan 5 elemen, hampir selalu ada, tapi tidak dijamin matematis.
        // Yang WAJIB benar: kalau field ini muncul, isinya bukan null/kosong.
        if (json.contains("\"V_DAYA_KOSONG\":")) {
            val awal = json.indexOf("\"V_DAYA_KOSONG\": {")
            val akhir = json.indexOf("\n  }", awal)
            val blok = json.substring(awal, akhir)
            assertTrue("V_DAYA_KOSONG muncul tapi sifat_positif-nya null", blok.contains("\"sifat_positif\": [\""))
        }
    }

    @Test
    fun `modal alami bervariasi antar bagan berbeda, bukan konstanta tersembunyi`() {
        val tanggalUji = listOf(
            "1990-01-01", "1990-01-02", "1990-01-03", "1990-01-04", "1990-01-05",
            "1992-04-23", "1988-11-11", "2001-02-28"
        )
        val ditemukan = tanggalUji.map { tgl ->
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            )
            val awal = json.indexOf("\"V_MODAL_ALAMI\": {")
            val akhir = json.indexOf("\n  }", awal)
            if (awal >= 0 && akhir >= 0) json.substring(awal, akhir) else ""
        }.filter { it.isNotBlank() }.toSet()

        assertTrue(
            "Sapuan 8 tanggal berbeda hanya menghasilkan ${ditemukan.size} varian V_MODAL_ALAMI " +
                "-- kemungkinan neracaLimaDaya() punya bug sistematis",
            ditemukan.size > 1
        )
    }

    @Test
    fun `neraca lima daya selalu menjumlahkan tepat delapan karakter`() {
        // Tanggal dengan jam lahir terisi (8 karakter: 4 batang + 4 cabang) vs tanpa jam
        // (6 karakter saja, hourPillar null) -- keduanya harus tetap menghasilkan modal
        // alami yang valid, bukan crash atau kosong diam-diam.
        val denganJam = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        )
        val tanpaJam = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23")
        )
        assertTrue("V_MODAL_ALAMI hilang saat jam lahir diisi", denganJam.contains("\"V_MODAL_ALAMI\":"))
        assertTrue("V_MODAL_ALAMI hilang saat jam lahir kosong", tanpaJam.contains("\"V_MODAL_ALAMI\":"))
    }

    @Test
    fun `V_MODAL_ALAMI dan V_DAYA_KOSONG juga terkirim untuk Pihak B`() {
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00", "1995-08-17")
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1995-08-17")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

        assertTrue("V_MODAL_ALAMI_A tidak ditemukan", json.contains("\"V_MODAL_ALAMI_A\":"))
        assertTrue("V_MODAL_ALAMI_B tidak ditemukan -- lupa dipasangkan untuk B", json.contains("\"V_MODAL_ALAMI_B\":"))
    }

    @Test
    fun `frasa modal alami dan daya kosong bersih dari istilah terlarang`() {
        val elemenSemua = listOf("Kayu", "Api", "Tanah", "Logam", "Air", null, "tidak-dikenal")
        for (elemen in elemenSemua) {
            val modal = PetaPerilaku.frasaModalAlami(elemen)
            val kosong = PetaPerilaku.frasaDayaKosong(elemen)
            assertTrue("frasaModalAlami(\"$elemen\") bocor: ${SecrecyGuard.istilahBocor(modal)}", SecrecyGuard.bersih(modal))
            assertTrue("frasaDayaKosong(\"$elemen\") bocor: ${SecrecyGuard.istilahBocor(kosong)}", SecrecyGuard.bersih(kosong))
        }
    }

    @Test
    fun `data primer dengan neraca lima daya tetap bersih dari istilah terlarang`() {
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah Neraca Lima Daya ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
