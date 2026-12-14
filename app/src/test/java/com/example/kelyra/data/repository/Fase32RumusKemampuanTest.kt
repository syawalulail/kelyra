package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 32 (TAHAP XII) — RUMUS KEMAMPUAN untuk Pihak B, penyeimbang TINGKAT PELEMBUTAN
 * (FASE 29, khusus Pihak A). Pihak B tidak hadir dan tidak bisa membantah, jadi
 * operasinya BUKAN pelembutan -- tapi juga bukan "ubah jadi nasihat umum" (percobaan
 * pertama yang gagal, terdokumentasi di prompt sendiri sebagai contoh negatif).
 *
 * DIPERBARUI oleh FASE 60 (TAHAP XIX): label butir 2 rumus berubah dari "TERUTAMA JIKA"
 * (frasa tunggal wajib) jadi "KLAUSA KONDISI" (konsep umum, VARIASI KONEKTOR --
 * "terutama jika" cuma salah satu dari 5 pilihan sekarang, supaya naskah tidak terasa
 * dicetak dari template yang sama tiap kali). Lihat komentar arsitektur di seksi RUMUS
 * KEMAMPUAN, KelyraAIEngine.kt.
 */
class Fase32RumusKemampuanTest {

    private val prompt = KelyraAIEngine.MASTER_SYSTEM_PROMPT

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = true
    )

    // ======================= Kelengkapan seksi =======================

    @Test
    fun `seksi RUMUS KEMAMPUAN ada dan berdiri terpisah dari TINGKAT PELEMBUTAN`() {
        assertTrue(prompt.contains("RUMUS KEMAMPUAN"))
        assertTrue(
            "Seksi ini wajib menegaskan TINGKAT PELEMBUTAN cuma untuk Pihak A -- kalau " +
                "tidak, gampang disalahtafsirkan berlaku juga untuk Pihak B",
            prompt.contains("TINGKAT PELEMBUTAN di atas HANYA berlaku untuk Pihak A")
        )
    }

    @Test
    fun `rumus tiga bagian tertulis lengkap`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("[KEMAMPUAN] + [KLAUSA KONDISI ...] + [KONSEKUENSI BAGI PEMBACA]"))
        assertTrue(rapi.contains("1. KEMAMPUAN"))
        assertTrue(rapi.contains("2. KLAUSA KONDISI"))
        assertTrue(rapi.contains("3. KONSEKUENSI"))
    }

    @Test
    fun `klausa terutama jika wajib bersumber dari data, bukan karangan`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(
            "Sumber V_SIFAT_ASLI.yang_menyalakan wajib disebut sebagai rujukan klausa " +
                "'terutama jika', supaya tidak jadi karangan bebas",
            rapi.contains("V_SIFAT_ASLI.yang_menyalakan")
        )
        assertTrue(rapi.contains("BUKAN karangan bebas"))
    }

    @Test
    fun `contoh dan uji lolos tersedia`() {
        assertTrue(prompt.contains("Dia banyak akal"))
        assertTrue(prompt.contains("UJI LOLOSNYA"))
        // FASE 60: uji lolosnya kini konektor-agnostik ("buang klausa kondisinya"),
        // bukan lagi mengunci frasa "terutama jika" secara harfiah.
        assertTrue(prompt.contains("buang klausa kondisinya"))
    }

    @Test
    fun `kegagalan percobaan pertama terdokumentasi sebagai contoh negatif`() {
        // Jaring pengaman disiplin: rumusan yang gagal (revisi 2 rencana) sengaja ditulis
        // di prompt sebagai peringatan, bukan didiamkan dan bisa terulang.
        assertTrue(prompt.contains("CACAT YANG PERNAH DICOBA DAN GAGAL"))
        assertTrue(prompt.contains("melanggar REL BAWAH"))
    }

    // ======================= Pewarisan UJI ETIKA & ATURAN OUTPUT =======================

    @Test
    fun `rumus wajib diwarisi seluruh host 2 orang, bukan cuma Hoshi`() {
        val rapi = prompt.replace(Regex("\\s+"), " ")
        assertTrue(rapi.contains("Hoshi, Bomi, Zahra, Amanzi, Lian"))
        assertTrue(
            "Pewarisan UJI ETIKA milik Hoshi ke seluruh host wajib disebut eksplisit",
            rapi.contains("termasuk UJI ETIKA yang sudah berlaku di Hoshi")
        )
    }

    @Test
    fun `ATURAN OUTPUT MUTLAK memuat butir keenam untuk rumus kemampuan`() {
        // ATURAN OUTPUT MUTLAK adalah trailer di buildSystemPromptForDukun(), bukan bagian
        // dari MASTER_SYSTEM_PROMPT itu sendiri -- wajib diuji lewat prompt host, bukan
        // lewat konstanta mentahnya.
        val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun("sinyal", "Obaa Hoshi"), true)
        assertTrue(promptHost.contains("6. (host 2-orang) Sifat negatif Pihak B WAJIB lewat RUMUS KEMAMPUAN"))
    }

    // ======================= Terpasang di tiap host 2-orang =======================

    @Test
    fun `kelima host dua-orang mewarisi RUMUS KEMAMPUAN lewat MASTER_SYSTEM_PROMPT bersama`() {
        for ((id, host) in listOf(
            "sinyal" to "Obaa Hoshi", "comblang" to "Halmeoni Bomi", "tabib" to "Sabia Zahra",
            "pimpinan" to "Papo Amanzi", "empu" to "Master Lian"
        )) {
            val promptHost = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            assertTrue(
                "Host $id tidak mewarisi RUMUS KEMAMPUAN dari prompt bersama",
                promptHost.contains("RUMUS KEMAMPUAN")
            )
        }
    }

    // ======================= Kebersihan =======================

    @Test
    fun `seksi RUMUS KEMAMPUAN bersih dari istilah metode`() {
        val awal = prompt.indexOf("RUMUS KEMAMPUAN")
        val akhir = prompt.indexOf("PANTANGAN KATA TERLARANG", awal)
        assertTrue(awal in 0 until akhir)
        val blok = prompt.substring(awal, akhir)
        val temuan = SecrecyGuard.scan(blok)
            .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
        assertTrue("RUMUS KEMAMPUAN bocor istilah metode: ${temuan.map { it.istilah }}", temuan.isEmpty())
    }
}
