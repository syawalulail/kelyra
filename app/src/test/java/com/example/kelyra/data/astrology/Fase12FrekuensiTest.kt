package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 12 — membuktikan klaim inti rencana: "frekuensi = bobot bukti alami, gratis". Kalau
 * `.distinct()` yang dulu ada benar-benar membuang informasi berharga, sapuan tanggal nyata
 * harus menghasilkan setidaknya satu sifat dengan `muncul_dari` > 1 (muncul dari lebih dari
 * satu entitas independen). Kalau sapuan ini tidak pernah menemukan satu pun, klaimnya salah
 * dan fase ini tidak benar-benar menambah apa pun.
 */
class Fase12FrekuensiTest {

    @Test
    fun `sapuan tanggal nyata menemukan sifat dengan muncul_dari lebih dari satu`() {
        val tanggalUji = listOf(
            "1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28",
            "1995-08-17", "1999-07-07", "2005-03-15", "1985-12-25"
        )
        var ditemukanMuncul2x = false
        var contohSifat = ""
        var contohJumlah = 0

        for (tgl in tanggalUji) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)

            // "muncul_dari": N dengan N >= 2 membuktikan frekuensi asli tersalurkan
            // (bukan cuma daftar unik yang diberi label "muncul_dari": 1 semua).
            val regex = Regex(""""muncul_dari":\s*([2-9]\d*)""")
            val match = regex.find(json)
            if (match != null) {
                ditemukanMuncul2x = true
                contohJumlah = match.groupValues[1].toInt()
                contohSifat = json.substring(maxOf(0, match.range.first - 60), match.range.first)
                break
            }
        }

        assertTrue(
            "Tidak satu pun tanggal uji menghasilkan sifat dengan muncul_dari >= 2 -- " +
                "mekanisme frekuensi FASE 12 tidak benar-benar menambah bobot bukti. " +
                "Konteks terakhir diperiksa: \"$contohSifat\" ($contohJumlah)",
            ditemukanMuncul2x
        )
    }

    @Test
    fun `V_AGREGAT diurutkan dari muncul_dari terbesar`() {
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)

        val blokPositif = Regex(""""V_AGREGAT_POSITIF":\s*(\[[^]]*\]|null)""", RegexOption.DOT_MATCHES_ALL)
            .find(json)?.groupValues?.get(1) ?: ""
        val angka = Regex(""""muncul_dari":\s*(\d+)""").findAll(blokPositif).map { it.groupValues[1].toInt() }.toList()

        if (angka.size > 1) {
            val terurut = angka.sortedDescending()
            assertTrue(
                "V_AGREGAT_POSITIF tidak terurut dari muncul_dari terbesar: $angka",
                angka == terurut
            )
        }
    }

    @Test
    fun `data primer dengan V_AGREGAT tetap bersih dari istilah terlarang`() {
        val tanggalUji = listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28")
        for (tgl in tanggalUji) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah V_AGREGAT ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
