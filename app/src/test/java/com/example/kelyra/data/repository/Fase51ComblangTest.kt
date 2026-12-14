package com.example.kelyra.data.repository

import com.example.kelyra.data.model.BomiBody
import com.example.kelyra.data.model.CorakBenangJodoh
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 51 (TAHAP XVIII) — host comblang (Halmeoni Bomi) gets `corak_benang_jodoh`,
 * memanfaatkan V_KESERASIAN_8 (Primbon mod-8) + V_RANAH_LINTAS (BaZi liuhe/liuchong)
 * -- dua sistem pencocokan yang sudah dihitung Tahap 1 sejak FASE 16 tapi sebelum
 * fase ini tidak pernah tersambung ke field silang manapun. Ditemukan lewat
 * pertanyaan pemilik sendiri soal apakah sistem pencocokan primbon-vs-bazi ada di
 * knowledge base -- ternyata ADA tapi terbuang, pola "T2 bug" ketiga di segmen ini.
 *
 * CATATAN: FASE 51 draf awal juga sempat menambah `dugaan_asal` ke comblang, DICABUT
 * SETELAHNYA atas permintaan eksplisit pemilik -- "dugaan rumah hanya ada di ARUNA,
 * tidak ada di yang lain." Field itu (dan tes-tesnya) sudah dihapus lagi dari sini;
 * yang tersisa di berkas ini murni `corak_benang_jodoh`.
 */
class Fase51ComblangTest {

    private val prompt2 = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = true
    )

    // ======================= Tahap 2: corak_benang_jodoh sebagai silang ke-11 =======================

    @Test
    fun `Tahap 2 punya instruksi corak_benang_jodoh sebagai field silang ke-11`() {
        assertTrue(prompt2.contains("k. corak_benang_jodoh -> WAJIB[V_KESERASIAN_8]"))
        assertTrue(prompt2.contains("SEBELAS field lapisan silang"))
    }

    @Test
    fun `instruksi menegaskan titik_harmoni dan titik_gesek saling meniadakan`() {
        val awal = prompt2.indexOf("k. corak_benang_jodoh")
        val akhir = prompt2.indexOf("3. Lapisan silang TAMBAHAN")
        assertTrue(awal in 0 until akhir)
        val blok = prompt2.substring(awal, akhir).replace(Regex("\\s+"), " ")
        assertTrue(blok.contains("titik_harmoni_alami") && blok.contains("titik_gesek_alami"))
        assertTrue(
            "Penegasan V_RANAH_LINTAS tidak ada -> keduanya null tidak ditemukan",
            blok.contains("keduanya null")
        )
    }

    @Test
    fun `instruksi menegaskan beda lensa dari titik_temu titik_gesek, bukan duplikat`() {
        val awal = prompt2.indexOf("k. corak_benang_jodoh")
        val akhir = prompt2.indexOf("3. Lapisan silang TAMBAHAN")
        val blok = prompt2.substring(awal, akhir).replace(Regex("\\s+"), " ")
        assertTrue(blok.contains("BEDA LENSA dari titik_temu/titik_gesek"))
    }

    @Test
    fun `BENTUK KELUARAN skema silang memuat corak_benang_jodoh`() {
        val awalSilang = prompt2.indexOf("\"silang\": {")
        val akhirSilang = prompt2.indexOf("}", prompt2.indexOf("_jangkar", awalSilang))
        val blok = prompt2.substring(awalSilang, akhirSilang)
        assertTrue(blok.contains("\"corak_benang_jodoh\""))
    }

    @Test
    fun `PERIKSA SEBELUM KELUAR mencakup corak_benang_jodoh`() {
        assertTrue(prompt2.contains("23. (dua orang) corak_benang_jodoh"))
    }

    // ======================= dugaan_asal TIDAK ADA di comblang (dikunci ulang) =======================

    @Test
    fun `skema comblang TIDAK memuat dugaan_asal -- eksklusif cermin`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("comblang", "Halmeoni Bomi"), true)
        assertTrue(
            "comblang TIDAK BOLEH lagi meminta dugaan_asal -- field itu eksklusif cermin sesuai permintaan pemilik",
            !promptHost.contains("\"dugaan_asal\"")
        )
        assertTrue(
            "Catatan eksplisit bahwa dugaan_asal sengaja tidak ada di sini harus tetap tertulis",
            promptHost.contains("dugaan_asal (dugaan asal-usul sifat) SENGAJA TIDAK ADA di host ini")
        )
    }

    // ======================= Tahap 3 comblang: corak_benang_jodoh =======================

    @Test
    fun `skema comblang memuat corak_benang_jodoh dengan tiga facet`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("comblang", "Halmeoni Bomi"), true)
        assertTrue(promptHost.contains("\"corak_benang_jodoh\""))
        for (facet in listOf("corak_menyeluruh", "titik_harmoni_alami", "titik_gesek_alami")) {
            assertTrue("Facet '$facet' tidak ada di skema corak_benang_jodoh comblang", promptHost.contains("\"$facet\""))
        }
    }

    @Test
    fun `instruksi comblang mengaitkan corak_menyeluruh ke kiasan benang merah`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("comblang", "Halmeoni Bomi"), true)
        val rapi = promptHost.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("MEMANFAATKAN SISTEM"))
        assertTrue(rapi.contains("Pusaka Halmeoni sendiri adalah Benang Merah"))
    }

    // ======================= Kebersihan =======================

    @Test
    fun `blok corak_benang_jodoh comblang bersih dari istilah metode`() {
        // Jebakan yang sama seperti Fase50: jangan scan seluruh prompt (baris "Kata
        // terlarang: love language, toxic relationship..." milik comblang sendiri
        // akan jadi false-positive). Scope ke blok yang ditambah FASE 51 saja.
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("comblang", "Halmeoni Bomi"), true)
        val awal = promptHost.indexOf("ATURAN MODUL BARU (TAHAP XVIII, FASE 51) — corak_benang_jodoh")
        assertTrue("Awal blok FASE 51 tidak ditemukan", awal >= 0)
        val blok = promptHost.substring(awal)
        val temuan = SecrecyGuard.scan(blok)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertEquals(
            "Blok FASE 51 comblang bocor istilah metode: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }

    @Test
    fun `instruksi corak_benang_jodoh di Tahap 2 bersih dari istilah metode`() {
        val awal = prompt2.indexOf("k. corak_benang_jodoh")
        val akhir = prompt2.indexOf("3. Lapisan silang TAMBAHAN")
        val blok = prompt2.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(blok)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertEquals(
            "Instruksi corak_benang_jodoh bocor istilah metode: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }

    // ======================= Models.kt: kompatibilitas & bentuk =======================

    @Test
    fun `BomiBody bentuk lama tanpa corak_benang_jodoh tetap ter-decode`() {
        val lama = """{"neraca_kuasa": "x"}"""
        val body = json.decodeFromString<BomiBody>(lama)
        assertEquals("x", body.neracaKuasa)
        assertNull("corak_benang_jodoh semestinya null untuk bacaan lama sebelum FASE 51", body.corakBenangJodoh)
    }

    @Test
    fun `BomiBody dengan corak_benang_jodoh bentuk harmoni ter-decode utuh`() {
        val baru = """
            {
              "corak_benang_jodoh": {
                "corak_menyeluruh": "benang kalian erat terjalin",
                "titik_harmoni_alami": "gabungan alami",
                "titik_gesek_alami": ""
              }
            }
        """.trimIndent()
        val body = json.decodeFromString<BomiBody>(baru)
        assertEquals("benang kalian erat terjalin", body.corakBenangJodoh?.corakMenyeluruh)
        assertEquals("gabungan alami", body.corakBenangJodoh?.titikHarmoniAlami)
        assertEquals("", body.corakBenangJodoh?.titikGesekAlami)
    }

    @Test
    fun `CorakBenangJodoh nilai bawaan aman, tidak melempar saat dibuat kosong`() {
        val kosong = CorakBenangJodoh()
        assertEquals("", kosong.corakMenyeluruh)
        assertEquals("", kosong.titikHarmoniAlami)
        assertEquals("", kosong.titikGesekAlami)
    }
}
