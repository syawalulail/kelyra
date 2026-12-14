package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 15 (TAHAP VI), butir "Wanci 12 laras" — `calculateWanciLahir` sudah punya 12 jendela
 * 2-jam sejak lama; sebelumnya cuma bucket kasar 2-pilihan (siang/malam) yang dikirim.
 * Fokus tes: (1) ketajaman 12 laras benar-benar sampai ke Data Primer, (2) nama laras
 * ("Wanci Sirna" dkk) TIDAK ikut terbawa -- cuma isinya.
 */
class Fase15WanciLarasTest {

    @Test
    fun `jam lahir terisi menghasilkan V_JAM_RINCI berisi`() {
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        )
        assertTrue("V_JAM_RINCI tidak ditemukan padahal jam lahir diisi", json.contains("\"V_JAM_RINCI\":"))
    }

    @Test
    fun `jam lahir kosong tidak memaksakan V_JAM_RINCI`() {
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23")
        )
        assertFalse("V_JAM_RINCI muncul padahal jam lahir tidak diisi -- seharusnya null/tidak dikirim", json.contains("\"V_JAM_RINCI\":"))
    }

    @Test
    fun `dua belas laras berbeda menghasilkan isi yang berbeda pula`() {
        // Satu jam per laras (12 laras x jendela 2 jam = 24 jam), memastikan seluruh siklus
        // benar-benar tersapu, bukan cuma satu-dua kasus kebetulan.
        val jamUji = listOf("00:00", "02:00", "04:00", "06:00", "08:00", "10:00", "12:00", "14:00", "16:00", "18:00", "20:00", "22:00")
        val hasil = jamUji.map { jam ->
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", jam)
            )
            val awal = json.indexOf("\"V_JAM_RINCI\": {")
            val akhir = json.indexOf("\n  }", awal)
            if (awal >= 0 && akhir >= 0) json.substring(awal, akhir) else ""
        }.filter { it.isNotBlank() }.toSet()

        assertTrue(
            "12 jam uji (mewakili seluruh laras) hanya menghasilkan ${hasil.size} varian " +
                "V_JAM_RINCI -- ketajaman 12 laras tidak benar-benar tersalurkan",
            hasil.size >= 8 // toleransi: beberapa laras berdekatan bisa kebetulan senada
        )
    }

    @Test
    fun `nama laras tidak ikut terbawa ke Data Primer`() {
        // Uji nama laras yang PALING mudah lolos kalau prefix-stripping gagal: "Sirna" dan
        // "Bedhug" (nama unik, tidak umum dipakai di luar konteks ini).
        val jamPerLaras = mapOf(
            "01:00" to "Sirna",
            "11:00" to "Bedhug",
            "17:00" to "Sandyakala"
        )
        for ((jam, namaLaras) in jamPerLaras) {
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", jam)
            )
            val awal = json.indexOf("\"V_JAM_RINCI\": {")
            val akhir = json.indexOf("\n  }", awal)
            val blok = if (awal >= 0 && akhir >= 0) json.substring(awal, akhir) else ""
            assertFalse(
                "Nama laras \"$namaLaras\" ikut terbawa ke V_JAM_RINCI untuk jam $jam: $blok",
                blok.contains(namaLaras)
            )
            assertFalse("Kata \"Wanci\" ikut terbawa untuk jam $jam: $blok", blok.contains("Wanci"))
        }
    }

    @Test
    fun `frasaWanciLaras bersih dari istilah terlarang untuk seluruh 24 jam`() {
        for (jam in 0..23) {
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
                KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "%02d:00".format(jam))
            )
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer (jam $jam) bocor setelah V_JAM_RINCI ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
