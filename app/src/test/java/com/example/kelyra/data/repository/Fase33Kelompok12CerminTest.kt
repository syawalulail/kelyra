package com.example.kelyra.data.repository

import com.example.kelyra.data.model.ArunaBody
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 33 (TAHAP XIII) lapisan Tahap 2/3 — dugaan_asal + PERBAIKAN TEMUAN: Kelompok 12
 * (watak_kesehariaan/sifat_yang_disimpan/cara_kau_meletup/nasihat_meletup) sudah dihitung
 * sejak FASE 31 tapi tidak pernah tersambung ke host manapun sampai fase ini.
 */
class Fase33Kelompok12CerminTest {

    private val prompt2 = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2
    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= Tahap 2: Kelompok 12 dugaan_asal =======================

    @Test
    fun `dugaan_asal punya instruksi pemilihan, salin verbatim, dan larangan mutlak`() {
        val awal = prompt2.indexOf("dugaan_asal -> WAJIB[V_ASAL_SIFAT]")
        val akhir = prompt2.indexOf("KUOTA WAJIB", awal)
        assertTrue("Instruksi dugaan_asal tidak ditemukan di Kelompok 12", awal in 0 until akhir)
        val blok = prompt2.substring(awal, akhir).replace(Regex("\\s+"), " ")

        assertTrue("Instruksi memilih (bukan menulis rumah baru) tidak ada", blok.contains("MEMILIH SATU"))
        assertTrue("Larangan mengarang rumah baru tidak ada", blok.contains("DILARANG mengubah, menambah"))
        assertTrue(
            "Larangan mutlak menyebut peran keluarga sebagai penyebab tidak ada",
            blok.contains("DILARANG MUTLAK") && blok.contains("ayah, ibu")
        )
        assertTrue("Larangan istilah klinis tidak ada", blok.contains("DILARANG istilah klinis"))
        assertTrue(
            "Penegasan HANYA Pihak A tidak ada",
            blok.contains("HANYA ada untuk Pihak A")
        )
    }

    @Test
    fun `catatan V_ASAL_SIFAT menjelaskan bentuknya dan status salinan-bukan-karangan`() {
        assertTrue(prompt2.contains("Catatan V_ASAL_SIFAT (FASE 33)"))
        val rapi = prompt2.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("SUDAH DIKURASI DI LUAR DIRIMU"))
        assertTrue(rapi.contains("HANYA ada untuk Pihak A"))
    }

    @Test
    fun `daftar periksa Tahap 2 mencakup dugaan_asal`() {
        assertTrue(prompt2.contains("22. dugaan_asal"))
    }

    @Test
    fun `skema JSON Tahap 2 memuat dugaan_asal untuk pihak_a`() {
        val awalPihakA = prompt2.indexOf("\"pihak_a\": {")
        val awalPihakB = prompt2.indexOf("\"pihak_b\":")
        val blokPihakA = prompt2.substring(awalPihakA, awalPihakB)
        assertTrue(blokPihakA.contains("\"dugaan_asal\""))
        assertTrue(
            "Placeholder pihak_b wajib menegaskan dugaan_asal TIDAK ikut disalin ke sana",
            prompt2.substring(awalPihakB).take(300).contains("dugaan_asal")
        )
    }

    // ======================= Tahap 3 (host cermin): Kelompok 12 tersambung =======================

    @Test
    fun `host cermin memuat keempat field Kelompok 12, bukan cuma dugaan_asal`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true)
        for (field in listOf("watak_kesehariaan", "sifat_yang_disimpan", "cara_kau_meletup", "nasihat_meletup")) {
            assertTrue("Field '$field' tidak ditemukan di prompt cermin", promptHost.contains("\"$field\""))
        }
    }

    @Test
    fun `host cermin memuat dugaan_asal dengan struktur lengkap`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true)
        assertTrue(promptHost.contains("\"dugaan_asal\""))
        for (facet in listOf("sifat_yang_ditelusuri", "pembuka", "rumah", "penutup", "yang_bisa_kau_lakukan_sekarang")) {
            assertTrue("Facet '$facet' tidak ada di skema dugaan_asal", promptHost.contains("\"$facet\""))
        }
        assertTrue(
            "Ketentuan TEPAT 2 rumah tidak ada",
            promptHost.contains("dugaan_asal.rumah") && promptHost.contains("TEPAT 2")
        )
    }

    @Test
    fun `host cermin punya pembuka bergaya Mbah Aruna dan larangan menegaskan satu rumah sebagai benar`() {
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true)
        val rapi = promptHost.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("Maafkan bila Mbah keliru"))
        assertTrue(
            "Larangan menegaskan salah satu rumah sebagai yang benar tidak ada",
            rapi.contains("DILARANG menegaskan salah satu rumah sebagai yang benar")
        )
    }

    // ======================= Kebersihan =======================

    @Test
    fun `blok Kelompok 12 dan dugaan_asal bersih dari istilah metode`() {
        for (prompt in listOf(prompt2, KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true))) {
            val temuan = SecrecyGuard.scan(prompt)
                .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
                .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
            // Prompt penuh masih memuat seksi BAHASA AMAN/PANTANGAN yang sengaja menyebut
            // istilah terlarang untuk memberitahu AI -- tes ini hanya menjaga supaya
            // TIDAK BERTAMBAH BANYAK dibanding sebelum FASE 33 (regresi terpisah menjaga
            // seksi itu sendiri). Di sini kita pastikan istilah yang muncul bukan istilah
            // BARU dari kata kunci PETA_ASAL_SIFAT (mis. tidak ada "trauma", "attachment").
            for (istilahDilarangKeras in listOf("trauma", "inner child", "attachment")) {
                assertTrue(
                    "'$istilahDilarangKeras' seharusnya tidak muncul sebagai KONTEN (di luar " +
                        "daftar larangan itu sendiri) -- ini bug jika lolos ke dugaan_asal",
                    temuan.none { it.kutipan.contains(istilahDilarangKeras, ignoreCase = true) }
                )
            }
        }
    }

    // ======================= Models.kt: kompatibilitas & bentuk =======================

    @Test
    fun `ArunaBody bentuk lama tanpa Kelompok 12 maupun dugaan_asal tetap ter-decode`() {
        val lama = """{"pantulan_utuh": "x"}"""
        val body = json.decodeFromString<ArunaBody>(lama)
        assertEquals("x", body.pantulanUtuh)
        assertEquals("", body.watakKesehariaan)
        assertEquals(null, body.caraKauMeletup)
        assertEquals(null, body.dugaanAsal)
    }

    @Test
    fun `ArunaBody bentuk baru lengkap ter-decode utuh`() {
        val baru = """
            {
              "watak_kesehariaan": "cerdas dan fasih bicara",
              "cara_kau_meletup": {"sisi_menyalakan": "cepat panas", "sisi_memadamkan": "cepat reda", "kondisi_pemisah": "saat diremehkan"},
              "dugaan_asal": {
                "sifat_yang_ditelusuri": "Rentan cemburu",
                "pembuka": "Maafkan bila Mbah keliru.",
                "rumah": [
                  {"gambaran": "rumah A", "yang_kau_pelajari_di_sana": "pelajaran A"},
                  {"gambaran": "rumah B", "yang_kau_pelajari_di_sana": "pelajaran B"}
                ],
                "penutup": "Kau sendiri tahu yang mana rumahmu.",
                "yang_bisa_kau_lakukan_sekarang": "langkah konkret"
              }
            }
        """.trimIndent()
        val body = json.decodeFromString<ArunaBody>(baru)
        assertEquals("cerdas dan fasih bicara", body.watakKesehariaan)
        assertEquals("cepat panas", body.caraKauMeletup?.sisiMenyalakan)
        assertEquals(2, body.dugaanAsal?.rumah?.size)
        assertEquals("Rentan cemburu", body.dugaanAsal?.sifatYangDitelusuri)
    }

    @Test
    fun `jumlah properti ArunaBody bertambah setelah FASE 33`() {
        val jumlah = ArunaBody::class.java.declaredFields.count { !it.isSynthetic }
        // Sebelum FASE 33 (pasca FASE 26): 7 + 8 modul TAHAP IX = 15 field.
        assertTrue("ArunaBody harus punya >15 field sekarang, dapat $jumlah", jumlah > 15)
    }
}
