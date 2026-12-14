package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 60 (TAHAP XIX) — item terakhir TAHAP XIX. Dua perbaikan bahasa: (1) RUMUS
 * KEMAMPUAN tidak lagi mewajibkan frasa "terutama jika" secara harfiah -- kini
 * VARIASI KONEKTOR dari 5 pilihan, dilarang memakai konektor yang sama dua kali
 * dalam satu bacaan; (2) aturan baru BATASI KLAUSA BERTUMPUK, berlaku UNIVERSAL
 * (bukan cuma Pihak B) -- kalimat dengan >=2 tanda pisah wajib dipecah jadi dua
 * kalimat pendek.
 *
 * Cakupan tes ini mengikuti batas yang sama seperti seluruh proyek: teks
 * prompt/instruksi diuji ada & konsisten; KETAATAN AI padanya baru bisa
 * diverifikasi setelah API key aktif.
 */
class Fase60VariasiKalimatTest {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= Variasi konektor RUMUS KEMAMPUAN =======================

    @Test
    fun `set lima konektor tersedia, bukan lagi frasa tunggal wajib`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("VARIASI KONEKTOR (FASE 60)"))
        for (konektor in listOf("terutama jika", "apalagi kalau", "khususnya saat", "paling kentara waktu", "gampang muncul kalau")) {
            assertTrue("Konektor '$konektor' tidak ditemukan di set VARIASI KONEKTOR", rapi.contains(konektor))
        }
    }

    @Test
    fun `larangan memakai konektor yang sama dua kali dalam satu bacaan tertulis eksplisit`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("DILARANG memakai konektor yang SAMA dua kali dalam satu bacaan"))
    }

    @Test
    fun `contoh RUMUS KEMAMPUAN sendiri sudah mendemonstrasikan variasi konektor, tidak keduanya sama`() {
        // Mulai dari kalimat contoh pertama ("Dia banyak akal"), BUKAN dari heading
        // "CONTOH (memakai "terutama jika"...)" -- heading itu sendiri legitimately
        // menyebut "terutama jika" di kalimat penjelasnya, itu bukan bagian dari
        // contoh kalimat yang sedang diuji variasinya.
        val awal = prompt.indexOf("\"Dia banyak akal")
        val akhir = prompt.indexOf("UJI LOLOSNYA", awal)
        assertTrue(awal in 0 until akhir)
        val blokContoh = prompt.substring(awal, akhir)
        val jumlahTerutamaJika = Regex("terutama jika").findAll(blokContoh).count()
        assertTrue("Contoh semestinya cuma pakai 'terutama jika' SEKALI (demonstrasi variasi), ditemukan $jumlahTerutamaJika", jumlahTerutamaJika == 1)
        assertTrue("Contoh kedua semestinya pakai konektor lain (apalagi kalau)", blokContoh.contains("apalagi kalau"))
    }

    // ======================= Batasi klausa bertumpuk (universal) =======================

    @Test
    fun `seksi BATASI KLAUSA BERTUMPUK ada dan eksplisit menyebut berlaku Pihak A maupun B`() {
        assertTrue(prompt.contains("BATASI KLAUSA BERTUMPUK (FASE 60) — SATU KALIMAT, SATU GAGASAN UTAMA"))
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Aturan ini wajib eksplisit BUKAN cuma soal RUMUS KEMAMPUAN (Pihak B) -- temuan " +
                "aslinya (naskah Bomi) justru dari field Pihak A",
            rapi.contains("BUKAN aturan khusus RUMUS KEMAMPUAN (Pihak B) -- berlaku untuk field APA PUN")
        )
        assertTrue(rapi.contains("kalau satu kalimat SUDAH punya 2 tanda pisah"))
    }

    @Test
    fun `contoh menumpuk vs dipecah tersedia`() {
        assertTrue(prompt.contains("Menumpuk (GAGAL)"))
        assertTrue(prompt.contains("Dipecah (LOLOS)"))
    }

    // ======================= Berlaku ke ke-7 host =======================

    @Test
    fun `kedua perbaikan diwarisi ke-7 host lewat MASTER_SYSTEM_PROMPT`() {
        for ((id, host) in listOf(
            "cermin" to "Mbah Aruna", "saudagar" to "Nanna Sirius", "comblang" to "Halmeoni Bomi",
            "sinyal" to "Obaa Hoshi", "tabib" to "Sabia Zahra", "pimpinan" to "Papo Amanzi", "empu" to "Master Lian"
        )) {
            val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            assertTrue(
                "Host $id tidak mewarisi VARIASI KONEKTOR",
                promptHost.contains("VARIASI KONEKTOR (FASE 60)")
            )
            assertTrue(
                "Host $id tidak mewarisi BATASI KLAUSA BERTUMPUK",
                promptHost.contains("BATASI KLAUSA BERTUMPUK (FASE 60)")
            )
        }
    }

    // ======================= Kebersihan =======================

    @Test
    fun `kedua seksi baru bersih dari istilah metode`() {
        val awalKonektor = prompt.indexOf("VARIASI KONEKTOR (FASE 60)")
        val akhirKonektor = prompt.indexOf("CONTOH (memakai")
        assertTrue(awalKonektor in 0 until akhirKonektor)
        val blokKonektor = prompt.substring(awalKonektor, akhirKonektor)

        val awalBertumpuk = prompt.indexOf("BATASI KLAUSA BERTUMPUK (FASE 60)")
        val akhirBertumpuk = prompt.indexOf("TINGKAT PELEMBUTAN — SEBERAPA TEBAL")
        assertTrue(awalBertumpuk in 0 until akhirBertumpuk)
        val blokBertumpuk = prompt.substring(awalBertumpuk, akhirBertumpuk)

        for (blok in listOf(blokKonektor, blokBertumpuk)) {
            val temuan = SecrecyGuard.scan(blok).filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            assertEquals("Seksi FASE 60 bocor istilah metode: ${temuan.map { it.istilah }}", emptyList<String>(), temuan.map { it.istilah })
        }
    }
}
