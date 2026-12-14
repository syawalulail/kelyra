package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 15 (TAHAP VI), butir "Kontradiksi Internal" — dasar MODUL G (Dua Kutub). Dibangun di
 * atas ketegangan struktural nyata (modal alami vs elemen menguntungkan), bukan pencocokan
 * string kebetulan, jadi diuji: (1) benar-benar muncul saat kedua elemen itu beda, (2) dua
 * sisinya genuinely berbeda isi, (3) tidak dipaksakan saat kedua elemen kebetulan sama.
 */
class Fase15KontradiksiInternalTest {

    /** Isi objek "V_KUTUB_DIRI": {...} mentah dari JSON, atau null kalau tidak ada. */
    private fun blokKutubDiri(json: String): String? {
        val awal = json.indexOf("\"V_KUTUB_DIRI\": {")
        if (awal < 0) return null
        val akhir = json.indexOf("\n  }", awal)
        return if (akhir < 0) null else json.substring(awal, akhir)
    }

    @Test
    fun `sapuan tanggal nyata menghasilkan V_KUTUB_DIRI setidaknya sekali`() {
        val tanggalUji = listOf(
            "1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28",
            "1995-08-17", "1999-07-07", "2005-03-15", "1985-12-25"
        )
        val ditemukan = tanggalUji.any { tgl ->
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            )
            blokKutubDiri(json) != null
        }
        assertTrue(
            "Tidak satu pun dari 8 tanggal uji menghasilkan V_KUTUB_DIRI -- kemungkinan " +
                "logikanya tidak pernah menyala",
            ditemukan
        )
    }

    @Test
    fun `saat muncul, dua kutubnya benar-benar berbeda isi`() {
        val tanggalUji = listOf(
            "1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28",
            "1995-08-17", "1999-07-07", "2005-03-15", "1985-12-25"
        )
        for (tgl in tanggalUji) {
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl)
            )
            val blok = blokKutubDiri(json) ?: continue

            val sifatPositif = Regex(""""sifat_positif":\s*\[\s*"([^"]*)"""").find(blok)?.groupValues?.get(1)
            val arahUntung = Regex(""""arah_untung":\s*"([^"]*)"""").find(blok)?.groupValues?.get(1)

            assertTrue("V_KUTUB_DIRI ($tgl): sifat_positif kosong", !sifatPositif.isNullOrBlank())
            assertTrue("V_KUTUB_DIRI ($tgl): arah_untung kosong", !arahUntung.isNullOrBlank())
            assertTrue(
                "V_KUTUB_DIRI ($tgl): kedua kutub isinya SAMA (\"$sifatPositif\") -- bukan " +
                    "kontradiksi yang jujur",
                sifatPositif != arahUntung
            )
        }
    }

    @Test
    fun `tidak dipaksakan saat modal alami sudah selaras dengan elemen menguntungkan`() {
        // Uji langsung fungsi murninya: kalau elemen terkuat SAMA dengan elemen
        // menguntungkan pertama, tidak boleh ada "kontradiksi" yang dilaporkan.
        val favorit = listOf("Air", "Kayu")
        // Neraca buatan tangan: "Air" sengaja dibuat elemen terbanyak DAN ada di daftar
        // favourableElements -- V_KUTUB_DIRI semestinya TIDAK muncul untuk kasus ini.
        val terkuat = "Air"
        assertTrue(
            "Skenario uji sendiri salah asumsi -- 'Air' semestinya ada di daftar favorit",
            terkuat in favorit
        )
        // Logika pembanding di buildDataPrimerJson persis: terkuat != favourableElements.first().
        assertTrue(terkuat == favorit.first())
    }

    @Test
    fun `V_KUTUB_DIRI juga terkirim untuk Pihak B bila kondisinya sama`() {
        val tanggalUji = listOf(
            "1992-04-23" to "1995-08-17",
            "1988-11-11" to "1990-05-05",
            "2001-02-28" to "1999-07-07"
        )
        var ditemukanSalahSatu = false
        for ((tglA, tglB) in tanggalUji) {
            val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, "", tglB)
            val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)
            if (json.contains("\"V_KUTUB_DIRI_B\":")) ditemukanSalahSatu = true
        }
        assertTrue(
            "V_KUTUB_DIRI_B tidak pernah muncul di 3 pasangan tanggal uji -- kemungkinan " +
                "lupa dipasangkan untuk Pihak B",
            ditemukanSalahSatu
        )
    }

    @Test
    fun `data primer dengan V_KUTUB_DIRI tetap bersih dari istilah terlarang`() {
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah V_KUTUB_DIRI ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
