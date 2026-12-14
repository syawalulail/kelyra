package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 59 (TAHAP XIX) — UJI PENGULANGAN: instruksi anti-pengulangan lintas-bagian,
 * ditambahkan ke MASTER_SYSTEM_PROMPT (Tahap 3) supaya berlaku ke ke-7 host sekaligus
 * (MASTER_SYSTEM_PROMPT selalu diawali di tiap buildSystemPromptForDukun). Mengisi
 * jurang yang ditemukan lewat audit TAHAP XIX: UJI TUMPANG TINDIH yang sudah ada cuma
 * memeriksa Tahap 2, tidak pernah memeriksa naskah akhir Tahap 3.
 *
 * Cakupan tes ini mengikuti batas yang sama seperti seluruh proyek: teks
 * prompt/instruksi diuji ada & konsisten; KETAATAN AI padanya baru bisa diverifikasi
 * setelah API key aktif (dicatat sebagai batasan, bukan diklaim "sudah teruji").
 */
class Fase59AntiPengulanganTest {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    // ======================= Seksi baru ada & berisi aturan intinya =======================

    @Test
    fun `seksi UJI PENGULANGAN ada dengan aturan fokus utama vs singgungan sekilas`() {
        assertTrue(prompt.contains("UJI PENGULANGAN — SATU FAKTA, SATU FOKUS UTAMA (FASE 59)"))
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("MENYINGGUNG SEKILAS fakta yang sudah jadi fokus utama field lain BOLEH"))
        assertTrue(rapi.contains("menjadikan fakta yang SAMA sebagai fokus utama DUA field atau lebih"))
    }

    @Test
    fun `aturan menyediakan dua jalan keluar -- ganti fakta atau pindah fokus ke hal baru`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("pilih fakta LAIN dari data yang tersedia"))
        assertTrue(rapi.contains("fokus utamanya WAJIB pindah ke sesuatu yang BELUM jadi fokus field mana pun sebelumnya"))
    }

    @Test
    fun `ada instruksi periksa ulang eksplisit sebelum naskah keluar`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("UJI SEBELUM KELUAR: baca ulang seluruh field yang sudah ditulis"))
    }

    // ======================= Berlaku ke ke-7 host =======================

    @Test
    fun `seksi UJI PENGULANGAN diwarisi ke-7 host lewat MASTER_SYSTEM_PROMPT`() {
        for ((id, host) in listOf(
            "cermin" to "Mbah Aruna", "saudagar" to "Nanna Sirius", "comblang" to "Halmeoni Bomi",
            "sinyal" to "Obaa Hoshi", "tabib" to "Sabia Zahra", "pimpinan" to "Papo Amanzi", "empu" to "Master Lian"
        )) {
            val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            assertTrue(
                "Host $id tidak mewarisi seksi UJI PENGULANGAN dari MASTER_SYSTEM_PROMPT",
                promptHost.contains("UJI PENGULANGAN — SATU FAKTA, SATU FOKUS UTAMA (FASE 59)")
            )
        }
    }

    // ======================= Kebersihan =======================

    @Test
    fun `seksi UJI PENGULANGAN bersih dari istilah metode`() {
        val awal = prompt.indexOf("UJI PENGULANGAN — SATU FAKTA")
        val akhir = prompt.indexOf("TINGKAT PELEMBUTAN — SEBERAPA TEBAL")
        assertTrue(awal in 0 until akhir)
        val blok = prompt.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(blok).filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
        assertEquals(
            "Seksi UJI PENGULANGAN bocor istilah metode: ${temuan.map { it.istilah }}",
            emptyList<String>(), temuan.map { it.istilah }
        )
    }

    // ======================= Temuan spesifik M2: 2 pasang duplikat sejak-definisi =======================

    @Test
    fun `comblang -- irama_harian dan peta_dua_sumbu diberi fokus pembeda eksplisit`() {
        val sp = KelyraAIEngine.buildSystemPromptForDukun(dukun("comblang", "Halmeoni Bomi"), true)
        val rapi = sp.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("field ini dan irama_harian SUMBER DATANYA MIRIP"))
        assertTrue(rapi.contains("irama_harian = tempo HARIAN/RUTINITAS PRAKTIS"))
        assertTrue(rapi.contains("peta_dua_sumbu = tempo & FOKUS HIDUP JANGKA PANJANG"))
    }

    @Test
    fun `empu -- beda_irama_kerja dan peta_dua_sumbu diberi fokus pembeda eksplisit`() {
        val sp = KelyraAIEngine.buildSystemPromptForDukun(dukun("empu", "Master Lian"), true)
        val rapi = sp.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("field ini dan beda_irama_kerja SUMBER DATANYA MIRIP"))
        assertTrue(rapi.contains("beda_irama_kerja = tempo EKSEKUSI KERJA SEHARI-HARI"))
        assertTrue(rapi.contains("peta_dua_sumbu = tempo & FOKUS ARAH BISNIS JANGKA PANJANG"))
    }

    @Test
    fun `pimpinan TIDAK punya field irama lain -- nol catatan pembeda dipaksakan di sana`() {
        // pimpinan cuma punya peta_dua_sumbu, tidak ada field tempo lain yang bisa
        // tumpang tindih -- catatan pembeda comblang/empu TIDAK semestinya bocor ke sini.
        val sp = KelyraAIEngine.buildSystemPromptForDukun(dukun("pimpinan", "Papo Amanzi"), true)
        assertTrue(!sp.contains("SUMBER DATANYA MIRIP"))
    }
}
