package com.example.kelyra.data.astrology

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- DATA_PRIMER menaati aturan yang dipaksakan promptnya sendiri.
 *
 * Ditemukan dengan MENELUSURI jalurnya, bukan membaca kodenya: `UJI NASIB MUTLAK`
 * di `MASTER_SYSTEM_PROMPT_TAHAP2` melarang model menulis "selalu" / "pasti" /
 * "tidak pernah", tapi 94 dari 120 bacaan (78%) menyuapkan justru kata-kata itu
 * sebagai bahan mentah -- "Selalu mengingat budi baik", "Selalu salah",
 * "Selalu selamat.", "cita-cita yang tak pernah padam".
 *
 * Model lalu dipaksa memilih antara menulis ulang (berisiko menggeser makna) atau
 * menggemakan (melanggar aturannya sendiri). Keduanya buruk, dan keduanya tak
 * perlu terjadi.
 */
class DataPrimerNasibMutlakTest {

    private val KE = KelyraDeterministicKnowledgeEngine

    private fun tanggalUji(n: Int): List<String> =
        (0 until n).map { java.time.LocalDate.of(1958, 6, 2).plusDays(101L * it).toString() }

    /** Batas kata -- "kepastian" memuat "pasti" tapi BUKAN vonis mutlak. */
    private val terlarang = listOf(
        Regex("\\btidak pernah\\b", RegexOption.IGNORE_CASE),
        Regex("\\btak pernah\\b", RegexOption.IGNORE_CASE),
        Regex("\\bselalu\\b", RegexOption.IGNORE_CASE),
        Regex("\\bpasti\\b", RegexOption.IGNORE_CASE)
    )

    @Test
    fun `tak satu pun nilai Data Primer memuat vonis mutlak`() {
        val temuan = mutableListOf<String>()
        tanggalUji(120).forEach { t ->
            val j = KE.buildDataPrimerJson(primaryA = KE.extractPrimaryData(t, "", ""), primaryB = null)
            Regex("\"([^\"]{10,})\"").findAll(j).forEach { m ->
                val v = m.groupValues[1]
                if (terlarang.any { it.containsMatchIn(v) }) temuan += "$t -> $v"
            }
        }
        assertTrue(
            "Data Primer masih menyuapkan vonis mutlak ke AI (${temuan.size} kemunculan). " +
                "Contoh: ${temuan.take(4)}",
            temuan.isEmpty()
        )
    }

    @Test
    fun `pelunakan memakai batas kata -- kata yang cuma memuat potongannya tidak dirusak`() {
        // Versi pertama pengukuran memakai `contains` biasa dan menandai "kepastian"
        // sebagai pelanggaran. Kalau itu ikut diganti, hasilnya "dermaga
        // kebesar kemungkinanan".
        assertEquals("tanpa dermaga kepastian", KE.lunakkanMutlak("tanpa dermaga kepastian"))
        assertEquals("kepastian hukum", KE.lunakkanMutlak("kepastian hukum"))
        assertEquals("terpasti", KE.lunakkanMutlak("terpasti"))
    }

    @Test
    fun `vonis mutlak dilunakkan tanpa kehilangan huruf kapital awal`() {
        assertEquals("Cenderung selamat.", KE.lunakkanMutlak("Selalu selamat."))
        assertEquals("Cenderung salah", KE.lunakkanMutlak("Selalu salah"))
        assertEquals("cenderung dipenuhi kebahagiaan", KE.lunakkanMutlak("selalu dipenuhi kebahagiaan"))
        assertEquals("cita-cita yang jarang padam", KE.lunakkanMutlak("cita-cita yang tak pernah padam"))
        assertEquals("Jarang mengecewakan", KE.lunakkanMutlak("Tidak pernah mengecewakan"))
    }

    @Test
    fun `teks tanpa vonis mutlak dibiarkan apa adanya`() {
        val utuh = "Mendapat kehormatan, dicintai kalangan terpandang"
        assertEquals(utuh, KE.lunakkanMutlak(utuh))
        assertFalse(KE.lunakkanMutlak(utuh).contains("cenderung"))
    }
}
