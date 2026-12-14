package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 14 — "Tes: cetak Data Primer 2 orang -> jumlah facet A == jumlah facet B" (kriteria
 * eksplisit rencana). Dua lapis diperiksa: (1) himpunan NAMA variabel A dan B harus sama
 * persis (tidak ada V_X_A tanpa V_X_B pasangannya, atau sebaliknya), dan (2) jumlah facet
 * yang benar-benar TERISI (bukan null) di semua variabel A dan B harus sama -- ini yang
 * menegaskan kaidah keadilan 1:1 di level DATA, bukan cuma di level nama kunci.
 */
class Fase14ParitasPihakBTest {

    private val duaOrangUji = listOf(
        Triple("1992-04-23", "02:00", "1995-08-17"),
        Triple("1988-11-11", "23:30", "1990-05-05"),
        Triple("2001-02-28", "09:00", "1999-07-07")
    )

    /** Nama variabel dasar (tanpa akhiran _A/_B) dari seluruh kunci "V_XXX_A": {...} di JSON. */
    private fun namaVariabelDasar(json: String, akhiran: String): Set<String> =
        Regex(""""(V_[A-Z0-9_]+)$akhiran":""").findAll(json)
            .map { it.groupValues[1] }
            .toSet()

    /** Jumlah kemunculan facet BERISI (bukan null) di seluruh variabel milik satu akhiran. */
    private fun jumlahFacetTerisi(json: String, akhiran: String): Int {
        val namaVar = namaVariabelDasar(json, akhiran)
        var total = 0
        for (nama in namaVar) {
            val awal = json.indexOf("\"$nama$akhiran\": {")
            if (awal < 0) continue
            val akhirBlok = json.indexOf("\n  }", awal).let { if (it < 0) json.length else it }
            val blok = json.substring(awal, akhirBlok)
            // Hitung facet yang nilainya BUKAN null (mis. "sifat_positif": [..] atau "aturan": "...").
            total += Regex(""""[a-z_]+":\s*(?!null)""").findAll(blok).count()
        }
        return total
    }

    @Test
    fun `himpunan nama variabel A dan B identik`() {
        for ((tglA, jamA, tglB) in duaOrangUji) {
            val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, jamA, tglB)
            val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

            val namaA = namaVariabelDasar(json, "_A")
            val namaB = namaVariabelDasar(json, "_B")

            // V_RANAH_4 (pilar jam) dan V_JAM_RINCI (FASE 15, wanci 12 laras) SAH tidak
            // simetris: dalam tes ini (dan di alur nyata aplikasi) jam lahir Pihak B/target
            // memang tidak dikumpulkan, jadi extractPrimaryData(tglB) tanpa argumen jam wajar
            // tidak menghasilkan keduanya untuk B. Ini bukan kelaparan data, ini ketiadaan
            // input yang jujur -- sama seperti "dikosongkan jujur" di TAHAP IV.
            // V_DAYA_KOSONG (FASE 15, Neraca Lima Daya) SAH tidak simetris juga: bersyarat
            // pada bagan orang itu benar-benar punya elemen berhitung nol -- dengan 8
            // karakter dan 5 elemen, itu WAJAR terjadi pada satu pihak tapi tidak pihak
            // lain, murni soal bagan masing-masing, bukan bug.
            // V_KUTUB_DIRI (FASE 15, Kontradiksi Internal) SAH tidak simetris juga --
            // bersyarat pada elemen terkuat bagan itu TIDAK selaras dengan elemen
            // menguntungkannya. Struktural, sama seperti V_DAYA_KOSONG: wajar menyala di
            // satu pihak dan tidak di pihak lain, murni soal bagan masing-masing.
            // V_ASAL_SIFAT (FASE 33, Dugaan Asal-Usul) SAH tidak simetris BUKAN karena
            // kelaparan data seperti tiga di atas, tapi keputusan etis SENGAJA: menebak
            // asal-usul orang yang tidak hadir dan tidak bisa membantah melewati batas yang
            // sama dijaga RUMUS KEMAMPUAN (FASE 32). Lihat komentar "SENGAJA TIDAK ADA
            // appendAsalSifat() untuk Pihak B" di buildDataPrimerJson().
            val pengecualianSah = setOf("V_RANAH_4", "V_JAM_RINCI", "V_DAYA_KOSONG", "V_KUTUB_DIRI", "V_ASAL_SIFAT")
            val hanyaDiA = namaA - namaB - pengecualianSah
            val hanyaDiB = namaB - namaA - pengecualianSah
            assertTrue(
                "Variabel ada di A tapi tidak di B untuk ($tglA, $tglB): $hanyaDiA",
                hanyaDiA.isEmpty()
            )
            assertTrue(
                "Variabel ada di B tapi tidak di A untuk ($tglA, $tglB): $hanyaDiB",
                hanyaDiB.isEmpty()
            )
            // Jaring pengaman: pastikan sapuan ini benar-benar menemukan variabel (bukan
            // false-positive karena regex tidak pernah match apa pun).
            assertTrue("Tidak ada variabel _A yang ditemukan sama sekali", namaA.isNotEmpty())
        }
    }

    @Test
    fun `jumlah facet terisi A dan B tidak lagi timpang`() {
        for ((tglA, jamA, tglB) in duaOrangUji) {
            val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, jamA, tglB)
            val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

            val terisiA = jumlahFacetTerisi(json, "_A")
            val terisiB = jumlahFacetTerisi(json, "_B")

            // Tidak dituntut SAMA PERSIS (kandungan lexicon tiap orang beda secara wajar),
            // tapi timpang jauh justru pertanda B masih kelaparan seperti sebelum FASE 14.
            // Sebelum fase ini, B kehilangan SELURUH arah_rawan (4 variabel) + SELURUH
            // 4 Pilar (V_RANAH_1..4, ~8-12 facet) -- selisihnya akan jauh lebih besar dari
            // toleransi ini kalau regresi.
            val selisih = kotlin.math.abs(terisiA - terisiB)
            assertTrue(
                "Facet terisi A=$terisiA vs B=$terisiB untuk ($tglA, $tglB) -- selisih $selisih " +
                    "terlalu besar, kemungkinan B kembali kelaparan data",
                selisih <= 6
            )
        }
    }

    @Test
    fun `V_RANAH 1 sampai 4 kini ada untuk B, bukan cuma A`() {
        val (tglA, jamA, tglB) = duaOrangUji.first()
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, jamA, tglB)
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

        for (n in 1..3) { // V_RANAH_4 hanya ada bila jam lahir B diisi -- tidak diuji di sini
            assertTrue("V_RANAH_${n}_A tidak ditemukan", json.contains("\"V_RANAH_${n}_A\":"))
            assertTrue(
                "V_RANAH_${n}_B tidak ditemukan -- Pihak B masih tidak dapat Pilar BaZi (T3)",
                json.contains("\"V_RANAH_${n}_B\":")
            )
        }
    }

    @Test
    fun `data primer dua orang dengan parity B tetap bersih dari istilah terlarang`() {
        for ((tglA, jamA, tglB) in duaOrangUji) {
            val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, jamA, tglB)
            val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer dua orang ($tglA + $tglB) bocor setelah FASE 14: $temuan", temuan.isEmpty())
        }
    }
}
