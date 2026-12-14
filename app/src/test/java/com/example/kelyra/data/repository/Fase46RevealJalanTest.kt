package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 46 (TAHAP XVII) — RUMUS REVEAL + JALAN. Sifat negatif Pihak A tidak boleh
 * berhenti di titik pengungkapan saja -- selalu disusul arah yang bisa dilangkah.
 * Beda dengan RUMUS KEMAMPUAN (FASE 32, khusus Pihak B, mengubah LABEL jadi
 * kecakapan): rumus ini tidak mengubah label Pihak A sama sekali, hanya menambah
 * pintu keluar setelahnya.
 */
class Fase46RevealJalanTest {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= Seksi baru =======================

    @Test
    fun `seksi RUMUS REVEAL + JALAN ada dengan rumus tiga bagian`() {
        assertTrue(prompt.contains("RUMUS REVEAL + JALAN"))
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Rumus tiga bagian tidak lengkap",
            rapi.contains("[SIFATNYA APA ADANYA]") &&
                rapi.contains("[INI UJIAN YANG BISA DILEWATI, BUKAN VONIS TETAP]") &&
                rapi.contains("[SATU LANGKAH KONKRET AWAL]")
        )
    }

    @Test
    fun `seksi baru menyertakan contoh konkret`() {
        val awal = prompt.indexOf("RUMUS REVEAL + JALAN")
        val akhir = prompt.indexOf("ATURAN SOROTAN", awal)
        assertTrue("Seksi tidak ditemukan dalam batas wajar", awal in 0 until akhir)
        val blok = prompt.substring(awal, akhir)
        assertTrue("Label CONTOH tidak ada -- kaidah tanpa contoh cenderung ditafsirkan longgar", blok.contains("CONTOH:"))
        assertTrue("Contoh tidak menyebut ketiga bagian rumus", blok.contains("(SIFATNYA)") && blok.contains("(UJIAN, BUKAN VONIS)") && blok.contains("(LANGKAH AWAL)"))
    }

    @Test
    fun `beda tegas dengan RUMUS KEMAMPUAN (khusus Pihak B)`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Penegasan bahwa rumus ini TIDAK mengubah label Pihak A tidak ada",
            rapi.contains("TIDAK mengubah label Pihak A sama sekali")
        )
    }

    @Test
    fun `uji lolosnya dijelaskan, bukan cuma dicontohkan`() {
        assertTrue(prompt.contains("UJI LOLOSNYA: buang bagian LANGKAH AWAL"))
    }

    @Test
    fun `tidak boleh bentrok dengan UJI NASIB MUTLAK`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Larangan janji pasti berhasil tidak ada -- rumus ini bisa bentrok UJI NASIB MUTLAK kalau tidak ditegaskan",
            rapi.contains("TIDAK BOLEH berbunyi seperti janji pasti berhasil")
        )
    }

    @Test
    fun `hanya wajib untuk sifat negatif Pihak A, bukan field netral atau positif`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("HANYA UNTUK SIFAT NEGATIF PIHAK A"))
    }

    // ======================= Posisi seksi =======================

    @Test
    fun `seksi baru ada di antara TINGKAT PELEMBUTAN dan ATURAN SOROTAN`() {
        val posisiPelembutan = prompt.indexOf("TINGKAT PELEMBUTAN")
        val posisiRevealJalan = prompt.indexOf("RUMUS REVEAL + JALAN")
        val posisiSorotan = prompt.indexOf("ATURAN SOROTAN")
        assertTrue(posisiPelembutan in 0 until posisiRevealJalan)
        assertTrue(posisiRevealJalan in 0 until posisiSorotan)
    }

    // ======================= Trailer tiap host =======================

    @Test
    fun `trailer ATURAN OUTPUT MUTLAK tiap host merujuk RUMUS REVEAL + JALAN sebagai butir 7`() {
        for ((id, host) in listOf(
            "cermin" to "Mbah Aruna", "saudagar" to "Nanna Sirius", "comblang" to "Halmeoni Bomi",
            "sinyal" to "Obaa Hoshi", "tabib" to "Sabia Zahra", "pimpinan" to "Papo Amanzi", "empu" to "Master Lian"
        )) {
            val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            assertTrue(
                "Trailer host $id belum menyebut RUMUS REVEAL + JALAN",
                promptHost.contains("7. Sifat negatif Pihak A WAJIB lewat RUMUS REVEAL + JALAN")
            )
        }
    }

    // ======================= Kebersihan & regresi =======================

    @Test
    fun `seksi baru bersih dari istilah metode`() {
        val awal = prompt.indexOf("RUMUS REVEAL + JALAN")
        val akhir = prompt.indexOf("ATURAN SOROTAN", awal)
        val blok = prompt.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(blok)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertEquals(
            "Seksi RUMUS REVEAL + JALAN bocor istilah metode: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }

    @Test
    fun `mekanisme FASE 29-35 sebelumnya tidak ikut berubah bentuk`() {
        assertTrue(prompt.contains("UJI RELATE & DAYA SINGGUNG"))
        assertTrue(prompt.contains("RUMUS KEMAMPUAN — SEBUTKAN KEMAMPUANNYA, BUKAN CACATNYA (KHUSUS PIHAK B)"))
        assertTrue(prompt.contains("SIFAT TAK SEDAP BOLEH masuk sorotan (FASE 35)"))
    }
}
