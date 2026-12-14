package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * FASE 16 (TAHAP VI) — empat butir relasional, hanya berlaku pada bacaan dua orang: taut
 * mod 8, neraca kuasa, resonansi, dan benturan/gabungan cabang. Semua kode baru, jadi diuji
 * dengan sapuan tanggal nyata (bukan cuma satu kasus kebetulan).
 */
class Fase16RelasionalTest {

    private fun tanggalBerturut(mulai: String, jumlah: Int): List<String> {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance().apply { time = fmt.parse(mulai)!! }
        return (0 until jumlah).map {
            val s = fmt.format(cal.time)
            cal.add(Calendar.DAY_OF_MONTH, 1)
            s
        }
    }

    private fun blok(json: String, nama: String): String? {
        val awal = json.indexOf("\"$nama\": {")
        if (awal < 0) return null
        val akhir = json.indexOf("\n  }", awal)
        return if (akhir < 0) null else json.substring(awal, akhir)
    }

    private fun duaOrangJson(tglA: String, tglB: String): String {
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglA, "", tglB)
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tglB)
        return KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)
    }

    // ============================ Taut Dua Orang mod 8 ============================

    @Test
    fun `V_KESERASIAN_8 selalu muncul pada bacaan dua orang dan bervariasi`() {
        val pasangan = listOf(
            "1992-04-23" to "1995-08-17", "1988-11-11" to "1990-05-05",
            "2001-02-28" to "1999-07-07", "1990-01-01" to "1990-01-02",
            "1985-12-25" to "2005-03-15"
        )
        val hasil = pasangan.map { (a, b) -> blok(duaOrangJson(a, b), "V_KESERASIAN_8") }
        assertTrue("V_KESERASIAN_8 hilang di sebagian pasangan", hasil.all { it != null })
        assertTrue(
            "Sapuan 5 pasangan hanya menghasilkan ${hasil.toSet().size} varian V_KESERASIAN_8",
            hasil.toSet().size > 1
        )
    }

    // ============================ Neraca Kuasa ============================

    @Test
    fun `V_NERACA_KUASA muncul dan tidak pernah menyebut pihak mana yang dominan`() {
        val json = duaOrangJson("1992-04-23", "1995-08-17")
        val blok = blok(json, "V_NERACA_KUASA")
        assertTrue("V_NERACA_KUASA tidak ditemukan", blok != null)
        assertTrue("V_NERACA_KUASA menyebut pihak A secara eksplisit", blok?.contains(" A ") != true)
        assertTrue("V_NERACA_KUASA menyebut pihak B secara eksplisit", blok?.contains(" B ") != true)
    }

    // ============================ Resonansi ============================

    @Test
    fun `V_RESONANSI muncul saat hari kelahiran sama, tidak muncul saat beda jauh`() {
        // 1992-04-23 dan 1992-05-07 berselisih tepat 14 hari -> hari yang sama (14 % 7 == 0).
        val jsonSama = duaOrangJson("1992-04-23", "1992-05-07")
        assertTrue("V_RESONANSI tidak muncul padahal hari kelahiran sama", blok(jsonSama, "V_RESONANSI") != null)
    }

    @Test
    fun `V_RESONANSI tidak dipaksakan saat memang tidak ada kemiripan`() {
        // Sapuan cari SATU pasangan yang benar-benar tidak beresonansi sama sekali.
        val basis = "1992-04-23"
        val kandidat = tanggalBerturut("1992-04-24", 30)
        val adaYangKosong = kandidat.any { blok(duaOrangJson(basis, it), "V_RESONANSI") == null }
        assertTrue("Tidak satu pun dari 30 tanggal berikutnya menghasilkan V_RESONANSI kosong -- kemungkinan dipaksakan selalu ada", adaYangKosong)
    }

    // ============================ Benturan & Gabungan Cabang ============================

    @Test
    fun `sapuan pasangan tanggal menemukan setidaknya satu BENTURAN dan satu GABUNGAN`() {
        val basis = "1992-04-23"
        val kandidat = tanggalBerturut("1990-01-01", 40)
        var adaBenturan = false
        var adaGabungan = false
        for (tgl in kandidat) {
            val json = duaOrangJson(basis, tgl)
            val b = blok(json, "V_RANAH_LINTAS") ?: continue
            if (b.contains("\"sifat_negatif\": [\"")) adaBenturan = true
            if (b.contains("\"sifat_positif\": [\"")) adaGabungan = true
        }
        assertTrue("Sapuan 40 tanggal tidak pernah menghasilkan V_RANAH_LINTAS berupa BENTURAN", adaBenturan)
        assertTrue("Sapuan 40 tanggal tidak pernah menghasilkan V_RANAH_LINTAS berupa GABUNGAN", adaGabungan)
    }

    @Test
    fun `relasiCabang tidak pernah mengembalikan BENTURAN dan GABUNGAN sekaligus`() {
        // Sifat matematis wajib benar: satu pasangan cabang tidak mungkin berbentur DAN
        // bergabung sekaligus (dua definisi berbeda, indeks target yang berbeda).
        val basis = "1992-04-23"
        val kandidat = tanggalBerturut("1990-01-01", 60)
        for (tgl in kandidat) {
            val json = duaOrangJson(basis, tgl)
            val b = blok(json, "V_RANAH_LINTAS") ?: continue
            val adaPositif = b.contains("\"sifat_positif\": [\"")
            val adaNegatif = b.contains("\"sifat_negatif\": [\"")
            assertTrue(
                "V_RANAH_LINTAS ($basis vs $tgl) punya sifat_positif DAN sifat_negatif sekaligus -- relasiCabang() salah logika",
                !(adaPositif && adaNegatif)
            )
        }
    }

    // ============================ Kebersihan & regresi ============================

    @Test
    fun `seluruh variabel FASE 16 bersih dari istilah terlarang`() {
        val pasangan = listOf(
            "1992-04-23" to "1995-08-17", "1988-11-11" to "1990-05-05", "2001-02-28" to "1999-07-07"
        )
        for ((a, b) in pasangan) {
            val temuan = SecrecyGuard.istilahBocor(duaOrangJson(a, b)).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer dua orang ($a + $b) bocor setelah FASE 16: $temuan", temuan.isEmpty())
        }
    }

    @Test
    fun `variabel FASE 16 sama sekali tidak muncul pada bacaan satu orang`() {
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(
            KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23")
        )
        for (nama in listOf("V_KESERASIAN_8", "V_NERACA_KUASA", "V_RESONANSI", "V_RANAH_LINTAS")) {
            assertEquals("$nama seharusnya tidak ada pada bacaan satu orang", null, blok(json, nama))
        }
    }
}
