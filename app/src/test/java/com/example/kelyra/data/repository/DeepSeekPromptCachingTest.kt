package com.example.kelyra.data.repository

import com.example.kelyra.data.model.KnowledgeUnit
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

/**
 * Susulan 2026-09-03 — "pastikan setiap prompt yg dikirim mengikuti standar
 * cached prompt deepseek untuk saving token." DeepSeek meng-cache OTOMATIS
 * berdasar kecocokan AWALAN (prefix) token demi token lintas panggilan (lihat
 * doc comment `callDeepSeekApi`) -- supaya itu benar-benar terjadi,
 * `systemPrompt` yang dikirim untuk host+bahasa yang SAMA wajib PERSIS
 * IDENTIK byte-demi-byte di setiap panggilan, terlepas dari apa pun yang
 * berubah di request lain (tanggal lahir, pertanyaan, ATAU -- ini yang
 * SEMPAT diam-diam rusak susulan sebelumnya di sesi ini -- isi katalog Basis
 * Pengetahuan yang mutable).
 *
 * ⚠️ **Regresi NYATA yang sempat terjadi & sekarang diperbaiki + dikunci lewat
 * tes ini**: retrieval Basis Pengetahuan sadar-kueri (RAG ringan) SEMULA
 * disisipkan ke `buildSystemPromptForDukun()` -- begitu retrieval itu jadi
 * SADAR-KUERI (per pertanyaan/host), system prompt untuk host yang SAMA mulai
 * berubah-ubah isi antar panggilan, mematahkan awalan yang bisa di-cache
 * DeepSeek untuk SEGALA SESUATU sesudahnya (termasuk "ATURAN OUTPUT MUTLAK"
 * yang sebenarnya statis). Diperbaiki dengan memindahkan retrieval itu ke
 * `buildUserPromptForReading()` (yang MEMANG sudah tidak pernah jadi awalan
 * yang di-cache, berbeda per bacaan sejak awal) -- lihat
 * `KonteksPengetahuanTest.kt` untuk cakupan retrieval-nya sendiri, tes ini
 * KHUSUS memastikan systemPrompt Tahap 3 tidak lagi ikut terpengaruh.
 */
class DeepSeekPromptCachingTest {

    @After
    fun bersihkan() {
        // KonteksPengetahuan bersifat global (Volatile) -- selalu kembalikan ke
        // bawaan supaya tidak mengotori tes lain di kelas berbeda.
        KelyraAIEngine.KonteksPengetahuan.terapkan(emptyList())
    }

    @Test
    fun `systemPrompt Tahap 3 IDENTIK persis walau isi katalog Basis Pengetahuan berubah total`() {
        val dukun = dukunUji("cermin", "Mbah Aruna")

        KelyraAIEngine.KonteksPengetahuan.terapkan(emptyList())
        val promptKosong = KelyraAIEngine.buildSystemPromptForDukun(dukun, isId = true)

        KelyraAIEngine.KonteksPengetahuan.terapkan(
            listOf(
                KnowledgeUnit(
                    unitId = "uji_isi_baru",
                    tag = "Uji",
                    core = "Kaidah uji yang sama sekali baru dan tidak pernah ada sebelumnya, sepanjang mungkin supaya jelas kalau ikut tersisip.",
                    meta = "Uji",
                    priority = 100,
                    active = true
                )
            )
        )
        val promptTerisi = KelyraAIEngine.buildSystemPromptForDukun(dukun, isId = true)

        assertEquals(
            "systemPrompt Tahap 3 WAJIB persis identik terlepas dari isi katalog Basis " +
                "Pengetahuan -- kalau berbeda, awalan yang bisa di-cache DeepSeek patah " +
                "setiap kali admin menyunting kaidah apa pun, walau host & bahasanya sama",
            promptKosong,
            promptTerisi
        )
    }

    @Test
    fun `systemPrompt Tahap 3 untuk host+bahasa yang sama tetap identik di panggilan berulang`() {
        val dukun = dukunUji("comblang", "Halmeoni Bomi")
        val pertama = KelyraAIEngine.buildSystemPromptForDukun(dukun, isId = true)
        val kedua = KelyraAIEngine.buildSystemPromptForDukun(dukun, isId = true)
        assertEquals(
            "Dua panggilan berturut-turut untuk host+bahasa yang sama wajib identik -- " +
                "syarat dasar supaya DeepSeek bisa mencocokkan awalan sama sekali",
            pertama,
            kedua
        )
    }

    @Test
    fun `systemPrompt beda host genuinely beda isi -- bukan cuma satu prompt generik dipakai ulang`() {
        val cermin = KelyraAIEngine.buildSystemPromptForDukun(dukunUji("cermin", "Mbah Aruna"), isId = true)
        val comblang = KelyraAIEngine.buildSystemPromptForDukun(dukunUji("comblang", "Halmeoni Bomi"), isId = true)
        assertNotEquals(
            "systemPrompt tiap host wajib genuinely beda (skema JSON & aturan per host " +
                "berbeda) -- kalau sama berarti dispatcher host-nya rusak, bukan soal cache",
            cermin,
            comblang
        )
    }

    private fun dukunUji(dukunId: String, host: String) = com.example.kelyra.data.model.Dukun(
        dukunId = dukunId,
        host = host,
        test = "Uji",
        img = "",
        greet = "",
        ask = "",
        desc = ""
    )
}
