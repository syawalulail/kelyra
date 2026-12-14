package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.HoshiBody
import com.example.kelyra.data.model.ZahraBody
import com.example.kelyra.data.safety.SecrecyGuard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TAHAP VIII (FASE 20-21) — modul baru diuji di 2 host: Obaa Hoshi (sinyal, 4 -> ~16 bagian)
 * dan Sabia Zahra (tabib, 5 -> ~17 bagian). Karena field baru murni hidup di skema prompt
 * Tahap 3 dan `data class` Kotlin (bukan dieksekusi lewat AI sungguhan di lingkungan tes ini),
 * yang diuji: (1) `HoshiBody`/`ZahraBody` tetap bisa mem-parse bentuk LAMA (bacaan dari DB
 * sebelum TAHAP VIII) tanpa error dan tanpa kartu kosong -- field baru jatuh ke bawaan null/
 * kosong, (2) bentuk BARU lengkap ter-decode benar, (3) jumlah field bertambah (bukan
 * berkurang), (4) skema prompt kedua host memuat seluruh field/modul baru, (5) skema prompt
 * itu (system prompt ke AI, bukan naskah jadi) tetap bersih dari istilah metode di luar
 * pengecualian struktural yang sudah berlaku sejak TAHAP VII.
 */
class Fase2021DelapanModulTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = true
    )

    // ======================= Kompatibilitas mundur (bacaan lama di DB) =======================

    @Test
    fun `HoshiBody bentuk lama sebelum TAHAP VIII tetap ter-decode tanpa field baru`() {
        val lama = """
            {
              "tera_utama": {"angka": 78, "sebutan": "x", "satu_kalimat": "y"},
              "pamormu": {"taraf": "a", "sebabnya": "b", "apa_yang_menggesernya": "c"},
              "laku_tujuh_hari": [{"laku": "x", "caranya": "y", "tanda_berhasil": "z"}]
            }
        """.trimIndent()
        val body = json.decodeFromString<HoshiBody>(lama)
        assertEquals(78, body.teraUtama?.angka)
        // Field baru TAHAP VIII jatuh ke bawaan -- tidak error, tidak null-pointer.
        assertEquals(null, body.cerminSilang)
        assertEquals(null, body.duaTempoKalian)
        assertEquals("", body.polaKetertarikanmu)
        assertTrue(body.latihanDiri.isEmpty())
        assertEquals(null, body.risikoBilaDibiarkan)
        assertTrue(body.tandaKauMundur.isEmpty())
        assertTrue(body.duaKutub.isEmpty())
        assertEquals(null, body.yangKosongDalamDirimu)
        assertTrue(body.tingkatKeyakinan.isEmpty())
        assertTrue(body.cerminPertanyaan.isEmpty())
    }

    @Test
    fun `ZahraBody bentuk lama sebelum TAHAP VIII tetap ter-decode tanpa field baru`() {
        val lama = """
            {
              "benang_kamu": {"warna": "a", "saat_menegang": "b", "saat_membeku": "c"},
              "pantulan_kalian": "x",
              "menenun_ulang": [{"langkah": "x", "kapan": "y", "tanda_reda": "z"}]
            }
        """.trimIndent()
        val body = json.decodeFromString<ZahraBody>(lama)
        assertEquals("a", body.benangKamu?.warna)
        assertEquals("", body.akarYangSebenarnya)
        assertEquals(null, body.duaTenun)
        assertEquals(null, body.duaJenisLuka)
        assertEquals(null, body.bahasaPermintaanMaaf)
        assertTrue(body.tandaPemulihanBertahap.isEmpty())
        assertEquals(null, body.risikoBilaDibiarkan)
        assertTrue(body.tandaKauMundur.isEmpty())
        assertTrue(body.duaKutub.isEmpty())
        assertTrue(body.tingkatKeyakinan.isEmpty())
        assertTrue(body.cerminPertanyaan.isEmpty())
    }

    // ======================= Bentuk baru lengkap =======================

    @Test
    fun `HoshiBody bentuk baru lengkap ter-decode utuh round-trip`() {
        val baru = HoshiBody(
            polaKetertarikanmu = "pola x",
            risikoBilaDibiarkan = com.example.kelyra.data.model.RisikoBilaDibiarkan("m", "o", "p"),
            tandaKauMundur = listOf("a", "b", "c"),
            tingkatKeyakinan = listOf(com.example.kelyra.data.model.LencanaKeyakinanItem("bagian_x", "kuat"))
        )
        val teks = json.encodeToString(baru)
        val hasil = json.decodeFromString<HoshiBody>(teks)
        assertEquals("pola x", hasil.polaKetertarikanmu)
        assertEquals("p", hasil.risikoBilaDibiarkan?.penghenti)
        assertEquals(listOf("a", "b", "c"), hasil.tandaKauMundur)
        assertEquals("kuat", hasil.tingkatKeyakinan.first().tingkat)
    }

    @Test
    fun `ZahraBody bentuk baru lengkap ter-decode utuh round-trip`() {
        val baru = ZahraBody(
            akarYangSebenarnya = "akar x",
            duaTenun = com.example.kelyra.data.model.DuaTenun("p", "kuat", "rapuh"),
            tandaPemulihanBertahap = listOf(com.example.kelyra.data.model.TandaPemulihanItem("awal", "tanda"))
        )
        val teks = json.encodeToString(baru)
        val hasil = json.decodeFromString<ZahraBody>(teks)
        assertEquals("akar x", hasil.akarYangSebenarnya)
        assertEquals("kuat", hasil.duaTenun?.titikKuatTenunan)
        assertEquals("awal", hasil.tandaPemulihanBertahap.first().tahap)
    }

    // ======================= Jumlah field bertambah, bukan berkurang =======================

    @Test
    fun `jumlah properti HoshiBody dan ZahraBody bertambah setelah TAHAP VIII`() {
        val jumlahHoshi = HoshiBody::class.java.declaredFields.count { !it.isSynthetic }
        val jumlahZahra = ZahraBody::class.java.declaredFields.count { !it.isSynthetic }
        // Sebelum TAHAP VIII: Hoshi 8 field, Zahra 9 field (lihat riwayat FASE 2).
        assertTrue("HoshiBody harus punya >8 field sekarang, dapat $jumlahHoshi", jumlahHoshi > 8)
        assertTrue("ZahraBody harus punya >9 field sekarang, dapat $jumlahZahra", jumlahZahra > 9)
    }

    // ======================= Skema prompt memuat modul & field baru =======================

    @Test
    fun `prompt sinyal memuat seluruh field dan modul FASE 20`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("sinyal", "Obaa Hoshi"), true)
        for (field in listOf(
            "cermin_silang", "dua_tempo_kalian", "pola_ketertarikanmu", "latihan_diri",
            "risiko_bila_dibiarkan", "tanda_kau_mundur", "dua_kutub",
            "yang_kosong_dalam_dirimu", "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt sinyal", prompt.contains("\"$field\""))
        }
    }

    @Test
    fun `prompt tabib memuat seluruh field dan modul FASE 21`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("tabib", "Sabia Zahra"), true)
        for (field in listOf(
            "akar_yang_sebenarnya", "dua_tenun", "dua_jenis_luka", "bahasa_permintaan_maaf",
            "tanda_pemulihan_bertahap", "risiko_bila_dibiarkan", "tanda_kau_mundur",
            "dua_kutub", "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt tabib", prompt.contains("\"$field\""))
        }
        assertTrue(
            "menenun_ulang belum diperluas jadi 3-5 langkah",
            prompt.contains("3 SAMPAI 5 langkah")
        )
    }

    @Test
    fun `akar_yang_sebenarnya wajib punya pagar anti-menghakimi`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("tabib", "Sabia Zahra"), true)
        assertTrue(prompt.contains("PERTEMUAN DUA POLA"))
        assertTrue(prompt.contains("PALING RAWAN melanggar larangan menghakimi"))
    }

    // ======================= Kebersihan prompt (system prompt, bukan naskah jadi) =======================

    @Test
    fun `prompt sinyal dan tabib bersih dari istilah terlarang di luar pengecualian struktural`() {
        // Penanda AWAL harus unik ke blok host ini -- generik "KARAKTER:" salah tangkap
        // "...ANTARA DUA KARAKTER:" di MASTER_SYSTEM_PROMPT (bagian bersama, sebelum blok
        // host manapun), yang membawa serta PANTANGAN KATA TERLARANG-nya MASTER_SYSTEM_PROMPT
        // (seksi itu MEMANG menyebut istilah terlarang secara sengaja, sama seperti BAHASA
        // AMAN Tahap 2 -- bukan bagian yang disentuh FASE 20/21).
        val penandaAwal = mapOf("sinyal" to "KARAKTER: OBAA HOSHI", "tabib" to "KARAKTER: SABIA ZAHRA")
        for ((id, host) in listOf("sinyal" to "Obaa Hoshi", "tabib" to "Sabia Zahra")) {
            val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            val awal = prompt.indexOf(penandaAwal.getValue(id))
            val akhir = prompt.indexOf("ATURAN OUTPUT MUTLAK:")
            assertTrue("Blok spesifik host $id tidak ditemukan di prompt", awal in 0 until akhir)
            val blokSpesifikHost = prompt.substring(awal, akhir)

            val temuanKeras = SecrecyGuard.scan(blokSpesifikHost)
                .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
                // Sama seperti Fase1719Tahap2PerluasanTest: nama variabel internal & penanda
                // skema Tahap 2 (pihak_a/_jangkar/DATA_SEKUNDER) MEMANG wajib disebut di sini
                // (ATURAN MODUL BARU menjelaskan sumber data Tahap 2 tiap field baru).
                .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
            assertTrue(
                "Blok spesifik host $id bocor istilah KERAS di luar pengecualian struktural: " +
                    temuanKeras.joinToString(" | ") { "${it.istilah} @${it.posisi} [...${it.kutipan}...]" },
                temuanKeras.isEmpty()
            )
        }
    }
}
