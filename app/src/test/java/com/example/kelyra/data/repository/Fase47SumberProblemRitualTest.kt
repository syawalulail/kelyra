package com.example.kelyra.data.repository

import com.example.kelyra.data.model.ArunaBody
import com.example.kelyra.data.model.CaraKauMeletup
import com.example.kelyra.data.model.Consultation
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.DugaanAsal
import com.example.kelyra.data.model.ReadingResult
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 47 (TAHAP XVII) — sambungkan reveal (naskah utama) ke jalan (ritual 66 hari
 * chat lanjutan yang sudah ada). TEMUAN sepanjang jalan: `formatSecondaryDataForChat`
 * ditulis SEBELUM FASE 31/33, jadi field Kelompok 12 + dugaan_asal cermin (sumber
 * utama sifat negatif Pihak A yang RUMUS REVEAL + JALAN, FASE 46, targetkan) tidak
 * pernah tersambung ke konteks chat -- reproduksi pola "T2 bug" proyek ini. Diperbaiki
 * bersamaan dengan penguatan instruksi di fase yang sama.
 */
class Fase47SumberProblemRitualTest {

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = false
    )

    private fun consultationCermin(body: ArunaBody) = Consultation(
        id = "c1", dukunId = "cermin", dukunHost = "Mbah Aruna",
        birthDate = "1992-04-23", gender = "Pria",
        result = ReadingResult(title = "Judul", summary = "Ringkasan", arunaBody = body),
        createdAt = "2026-08-29"
    )

    // ======================= Temuan: Kelompok 12 + dugaan_asal tersambung =======================

    @Test
    fun `formatSecondaryDataForChat cermin menyertakan Kelompok 12`() {
        val body = ArunaBody(
            watakKesehariaan = "cerdas dan fasih bicara",
            sifatYangDisimpan = "menyimpan kekecewaan sendirian",
            caraKauMeletup = CaraKauMeletup(sisiMenyalakan = "cepat panas", sisiMemadamkan = "cepat reda", kondisiPemisah = "saat diremehkan"),
            nasihatMeletup = "beri jeda sebelum membalas"
        )
        val konteks = KelyraAIEngine.formatSecondaryDataForChat(dukun("cermin", "Mbah Aruna"), consultationCermin(body), true)
        assertTrue("Watak Keseharian tidak tersambung ke chat", konteks.contains("cerdas dan fasih bicara"))
        assertTrue("Sifat Yang Disimpan tidak tersambung ke chat", konteks.contains("menyimpan kekecewaan sendirian"))
        assertTrue("Cara Kau Meletup tidak tersambung ke chat", konteks.contains("cepat panas"))
        assertTrue("Nasihat Meletup tidak tersambung ke chat", konteks.contains("beri jeda sebelum membalas"))
    }

    @Test
    fun `formatSecondaryDataForChat cermin menyertakan dugaan_asal`() {
        val body = ArunaBody(
            dugaanAsal = DugaanAsal(
                sifatYangDitelusuri = "Rentan cemburu",
                pembuka = "Maafkan bila Mbah keliru.",
                penutup = "Kau sendiri tahu yang mana rumahmu.",
                yangBisaKauLakukanSekarang = "langkah konkret pertama"
            )
        )
        val konteks = KelyraAIEngine.formatSecondaryDataForChat(dukun("cermin", "Mbah Aruna"), consultationCermin(body), true)
        assertTrue("Sifat yang ditelusuri dugaan_asal tidak tersambung", konteks.contains("Rentan cemburu"))
        assertTrue("Langkah konkret dugaan_asal tidak tersambung", konteks.contains("langkah konkret pertama"))
    }

    @Test
    fun `field Kelompok 12 kosong tidak memunculkan baris kosong`() {
        val konteks = KelyraAIEngine.formatSecondaryDataForChat(dukun("cermin", "Mbah Aruna"), consultationCermin(ArunaBody()), true)
        // Field kosong (default "") tidak boleh muncul sebagai baris "- Watak Keseharian: " tanpa isi.
        assertTrue(
            "Baris Watak Keseharian kosong seharusnya tidak muncul sama sekali",
            !konteks.lines().any { it.trim().startsWith("- Watak Keseharian:") }
        )
    }

    // ======================= Instruksi diperkuat =======================

    @Test
    fun `buildSystemPromptForChat menginstruksikan prioritas field DETAIL sebagai sumber problem`() {
        val prompt = KelyraAIEngine.buildSystemPromptForChat(dukun("cermin", "Mbah Aruna"), true)
        assertTrue(prompt.contains("PRIORITASKAN sifat/pola negatif Pihak A"))
        assertTrue("Kata kunci BILA relevan hilang -- rumusnya tidak boleh memaksa tiap jawaban", prompt.contains("BILA relevan"))
    }

    @Test
    fun `buildUserPromptForChat menginstruksikan prioritas field DETAIL sebagai sumber problem`() {
        val prompt = KelyraAIEngine.buildUserPromptForChat(
            dukun("cermin", "Mbah Aruna"), consultationCermin(ArunaBody()), emptyList(), "Kenapa aku begini terus?", true
        )
        assertTrue(prompt.contains("PRIORITASKAN sifat/pola negatif Pihak A"))
        assertTrue(prompt.contains("BILA relevan"))
    }

    @Test
    fun `berlaku untuk 7 host, bukan cuma cermin`() {
        for ((id, host) in listOf(
            "cermin" to "Mbah Aruna", "saudagar" to "Nanna Sirius", "comblang" to "Halmeoni Bomi",
            "sinyal" to "Obaa Hoshi", "tabib" to "Sabia Zahra", "pimpinan" to "Papo Amanzi", "empu" to "Master Lian"
        )) {
            val prompt = KelyraAIEngine.buildSystemPromptForChat(dukun(id, host), true)
            assertTrue("Host $id belum dapat instruksi prioritas sumber problem", prompt.contains("PRIORITASKAN sifat/pola negatif Pihak A"))
        }
    }

    // ======================= Regresi: ritual 66 hari lama tidak berubah bentuk =======================

    @Test
    fun `ritual 66 hari dan pantangan kata lama tetap ada`() {
        val prompt = KelyraAIEngine.buildSystemPromptForChat(dukun("cermin", "Mbah Aruna"), true)
        assertTrue(prompt.contains("TIRAKAT LAKU SPIRITUAL 66 HARI"))
        assertTrue(prompt.contains("DILARANG KERAS menyebutkan"))
        assertTrue(prompt.contains("Atomic Habits") && prompt.contains("BMAP"))
    }
}
