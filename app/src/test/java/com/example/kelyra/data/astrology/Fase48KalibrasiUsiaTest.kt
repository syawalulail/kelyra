package com.example.kelyra.data.astrology

import com.example.kelyra.data.repository.KelyraAIEngine
import com.example.kelyra.data.safety.SecrecyGuard
import com.example.kelyra.data.model.Dukun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

/**
 * FASE 48 (TAHAP XVIII) — V_USIA + lantai keselamatan Anak/Remaja, ke-7 host sekaligus.
 * Lantai ini SENGAJA tidak dipilot bertahap seperti fitur mutu biasa (bandingkan
 * FASE 31/33) -- ini fitur pencegahan bahaya (lihat "tandai jika anak! berlaku di
 * semua" di docs/RENCANA_TAHAP_XV_XVIII.md), jadi wajib berlaku di ke-7 host sejak
 * fase ini, bukan menunggu rollout.
 */
class Fase48KalibrasiUsiaTest {

    private val promptTahap2 = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2
    private val promptTahap3 = KelyraAIEngine.MASTER_SYSTEM_PROMPT
    private val tahunBerjalan = Calendar.getInstance().get(Calendar.YEAR)

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= V_USIA terbit benar =======================

    @Test
    fun `V_USIA terbit sebagai angka bulat sesuai tahun lahir`() {
        for (tahunLahir in listOf(1992, 2015, tahunBerjalan, tahunBerjalan - 1)) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunLahir-04-23", "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val usiaHarapan = tahunBerjalan - tahunLahir
            assertTrue(
                "V_USIA tidak ditemukan untuk tahun lahir $tahunLahir",
                json.contains("\"V_USIA\": $usiaHarapan")
            )
        }
    }

    @Test
    fun `V_USIA bayi baru lahir (tahun ini) menghasilkan usia 0, bukan null atau negatif`() {
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunBerjalan-01-01", "05:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
        assertTrue("Bayi baru lahir semestinya V_USIA: 0", json.contains("\"V_USIA\": 0"))
    }

    @Test
    fun `V_USIA dihitung dari Pihak A saja pada bacaan dua orang`() {
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00", "1995-08-17")
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1995-08-17")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)
        assertTrue(
            "V_USIA semestinya usia Pihak A (lahir 1992), bukan Pihak B (lahir 1995)",
            json.contains("\"V_USIA\": ${tahunBerjalan - 1992}")
        )
        assertTrue(
            "Tidak boleh ada V_USIA_A/V_USIA_B terpisah -- field ini tunggal, selalu milik Pihak A",
            !json.contains("V_USIA_A") && !json.contains("V_USIA_B")
        )
    }

    // ======================= Tahap 2: field diteruskan, tidak disimpulkan =======================

    @Test
    fun `Tahap 2 dilarang menyimpulkan apa pun dari V_USIA`() {
        assertTrue(promptTahap2.contains("Catatan V_USIA (FASE 48)"))
        val rapi = promptTahap2.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("BUKAN bahan kesimpulan sifat/kelompok apa pun"))
    }

    @Test
    fun `Tahap 2 daftar variabel mencakup V_USIA`() {
        assertTrue(promptTahap2.contains("V_USIA"))
    }

    // ======================= Tahap 3: KALIBRASI USIA PEMBACA =======================

    @Test
    fun `seksi KALIBRASI USIA PEMBACA ada dengan tiga tingkat`() {
        assertTrue(promptTahap3.contains("KALIBRASI USIA PEMBACA"))
        assertTrue(promptTahap3.contains("TINGKAT ANAK (V_USIA < 10)"))
        assertTrue(promptTahap3.contains("TINGKAT REMAJA (V_USIA 10-20)"))
        assertTrue(promptTahap3.contains("TINGKAT DEWASA (V_USIA > 20)"))
    }

    @Test
    fun `klarifikasi eksplisit vs larangan usia lama ada dan tidak ambigu`() {
        val rapi = promptTahap3.replace(Regex("\\s+"), " ")
        assertTrue(
            "Klarifikasi pembeda dua aturan usia tidak ada",
            rapi.contains("INI BUKAN LARANGAN USIA YANG SAMA")
        )
        assertTrue(
            "Penegasan larangan lama soal linimasa masa depan tidak ada",
            rapi.contains("KLAIM LINIMASA MASA DEPAN")
        )
    }

    @Test
    fun `tingkat Anak wajib lantai P3 dan reveal jalan tanpa kecuali`() {
        val awal = promptTahap3.indexOf("TINGKAT ANAK")
        val akhir = promptTahap3.indexOf("TINGKAT REMAJA")
        assertTrue(awal in 0 until akhir)
        val blok = promptTahap3.substring(awal, akhir).replace(Regex("\\s+"), " ")
        assertTrue("Lantai P3 wajib tidak ada", blok.contains("dipaksa P3"))
        assertTrue("Reveal+jalan wajib tanpa kecuali tidak ada", blok.contains("tanpa pengecualian sama sekali"))
    }

    @Test
    fun `tingkat Remaja wajib lantai minimal P2 dan reveal jalan tanpa kecuali`() {
        val awal = promptTahap3.indexOf("TINGKAT REMAJA")
        val akhir = promptTahap3.indexOf("TINGKAT DEWASA")
        assertTrue(awal in 0 until akhir)
        val blok = promptTahap3.substring(awal, akhir).replace(Regex("\\s+"), " ")
        assertTrue("Lantai minimal P2 tidak ada", blok.contains("MINIMAL P2"))
        assertTrue("TIDAK PERNAH P1 tidak ditegaskan", blok.contains("TIDAK PERNAH P1 mentah"))
    }

    @Test
    fun `tingkat Dewasa tidak berubah, baseline`() {
        val awal = promptTahap3.indexOf("TINGKAT DEWASA")
        val akhir = promptTahap3.indexOf("ATURAN SOROTAN")
        assertTrue(awal in 0 until akhir)
        val blok = promptTahap3.substring(awal, akhir)
        assertTrue(blok.contains("TIDAK ADA PERUBAHAN"))
    }

    @Test
    fun `suara tetap netral pihak ketiga, tidak berasumsi jadi orang tua`() {
        val rapi = promptTahap3.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("JANGAN berasumsi/berbicara seolah pembacanya adalah orang tua"))
    }

    // ======================= Posisi & trailer =======================

    @Test
    fun `seksi KALIBRASI berada setelah RUMUS REVEAL + JALAN, sebelum ATURAN SOROTAN`() {
        val posisiReveal = promptTahap3.indexOf("RUMUS REVEAL + JALAN")
        val posisiKalibrasi = promptTahap3.indexOf("KALIBRASI USIA PEMBACA")
        val posisiSorotan = promptTahap3.indexOf("ATURAN SOROTAN")
        assertTrue(posisiReveal in 0 until posisiKalibrasi)
        assertTrue(posisiKalibrasi in 0 until posisiSorotan)
    }

    @Test
    fun `trailer ke-7 host merujuk KALIBRASI USIA PEMBACA sebagai butir 8`() {
        for ((id, host) in listOf(
            "cermin" to "Mbah Aruna", "saudagar" to "Nanna Sirius", "comblang" to "Halmeoni Bomi",
            "sinyal" to "Obaa Hoshi", "tabib" to "Sabia Zahra", "pimpinan" to "Papo Amanzi", "empu" to "Master Lian"
        )) {
            val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            assertTrue(
                "Trailer host $id belum merujuk KALIBRASI USIA PEMBACA",
                promptHost.contains("8. Patuhi KALIBRASI USIA PEMBACA")
            )
        }
    }

    // ======================= Kebersihan =======================

    @Test
    fun `seksi baru bersih dari istilah metode`() {
        val awal = promptTahap3.indexOf("KALIBRASI USIA PEMBACA")
        val akhir = promptTahap3.indexOf("ATURAN SOROTAN", awal)
        val blok = promptTahap3.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(blok)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertEquals(
            "Seksi KALIBRASI USIA PEMBACA bocor istilah metode: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }

    @Test
    fun `Data Primer dengan V_USIA tetap bersih dari istilah terlarang`() {
        for (tahunLahir in listOf(1990, 2018, tahunBerjalan)) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("$tahunLahir-01-01", "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer (lahir $tahunLahir) bocor setelah V_USIA ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
