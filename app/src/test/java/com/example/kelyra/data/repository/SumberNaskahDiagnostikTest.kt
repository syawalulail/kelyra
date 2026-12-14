package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-03 — "sudah lebih dari 3x anda bilang fixed tapi selalu
 * terjadi lagi... extra care dalam menangani tahap ini." Ketiadaan cara
 * MENGAMATI (bukan menebak) apakah AI sungguh dipanggil adalah kenapa bug ini
 * sulit ditutup tuntas lewat pembacaan kode semata di sesi-sesi sebelumnya.
 * Tes ini mengunci perilaku [KelyraAIEngine.generateReadingAsync] yang BISA
 * diuji nyata tanpa jaringan/Firestore (proyek ini tidak punya mocking
 * framework -- lihat "Standing facts" di memory): jalur provider
 * dinonaktifkan/kunci kosong, yang genuinely berhenti SEBELUM mencoba I/O
 * apa pun ([KelyraAIEngine] baris ~1569-1575 & padanannya di Gemini) --
 * bukan simulasi, ini benar-benar `generateReadingAsync` produksi berjalan
 * end-to-end sampai fallback, dengan `sumberNaskah`/`sumberNaskahDetail`
 * diperiksa sungguhan.
 */
class SumberNaskahDiagnostikTest {

    @After
    fun bersihkan() {
        // KonfigurasiMesin bersifat global (Volatile) -- kembalikan ke bawaan
        // supaya tidak mengotori tes lain di kelas berbeda yang mengasumsikan
        // provider="gemini"/kunci kosong (perilaku bawaan sebelum terapkan()
        // pernah dipanggil).
        KelyraAIEngine.KonfigurasiMesin.terapkan(
            batasKeluaranTersimpan = 65536,
            suhuTersimpan = 0.75,
            providerTersimpan = "gemini",
            apiKeyGeminiDariSecrets = "",
            apiKeyDeepSeekDariSecrets = ""
        )
    }

    private fun dukunUji(dukunId: String, host: String) = Dukun(
        dukunId = dukunId, host = host, test = "Uji", img = "", greet = "", ask = "", desc = ""
    )

    @Test
    fun `provider deepseek tanpa kunci -- generateReadingAsync jatuh ke fallback_panggilan_gagal, bukan diam-diam ai`() = runBlocking {
        KelyraAIEngine.KonfigurasiMesin.terapkan(
            batasKeluaranTersimpan = 65536,
            suhuTersimpan = 0.75,
            providerTersimpan = "deepseek",
            apiKeyGeminiDariSecrets = "",
            apiKeyDeepSeekDariSecrets = "" // kosong -- persis skenario "kunci belum masuk/salah simpan"
        )

        // dukunId="tabib" (bukan cermin/saudagar) supaya TIDAK menyentuh Lapis 2
        // (Firestore naskah_cache) sama sekali -- tes ini murni jalur pemanggilan
        // AI + fallback, tidak butuh emulator/koneksi apa pun.
        val hasil = KelyraAIEngine.generateReadingAsync(
            dukun = dukunUji("tabib", "Sabia Zahra"),
            birthDate = "1992-04-23",
            targetBirthDate = "1990-01-01",
            gender = "L",
            question = "pertanyaan uji netral",
            language = "id"
        )

        println("sumberNaskah: ${hasil.sumberNaskah}")
        println("sumberNaskahDetail: ${hasil.sumberNaskahDetail}")

        assertEquals(
            "Provider aktif tapi kunci kosong WAJIB tercatat sebagai fallback_panggilan_gagal " +
                "-- kalau ini diam-diam kembali ke 'ai' atau string default, sinyal diagnostiknya " +
                "sendiri yang berbohong, dan bug ini akan lolos tak-terverifikasi lagi keempat kalinya",
            "fallback_panggilan_gagal",
            hasil.sumberNaskah
        )
        assertTrue(
            "Detail WAJIB menyebut provider yang sungguh dicoba (\"deepseek\"), supaya admin " +
                "langsung tahu provider mana yang gagal tanpa perlu buka Logcat dulu",
            hasil.sumberNaskahDetail?.contains("deepseek") == true
        )
    }

    @Test
    fun `provider gemini dinonaktifkan admin -- tetap tercatat fallback_panggilan_gagal dengan provider yang benar`() = runBlocking {
        KelyraAIEngine.KonfigurasiMesin.terapkan(
            batasKeluaranTersimpan = 65536,
            suhuTersimpan = 0.75,
            providerTersimpan = "gemini",
            geminiEnabledTersimpan = false, // admin mematikan gerbangnya, bukan cuma kunci kosong
            apiKeyGeminiDariSecrets = "kunci-tidak-relevan-karena-gerbang-mati"
        )

        val hasil = KelyraAIEngine.generateReadingAsync(
            dukun = dukunUji("empu", "Lian"),
            birthDate = "1992-04-23",
            targetBirthDate = "1990-01-01",
            gender = "P",
            question = "pertanyaan uji netral kedua",
            language = "id"
        )

        assertEquals("fallback_panggilan_gagal", hasil.sumberNaskah)
        assertTrue(hasil.sumberNaskahDetail?.contains("gemini") == true)
    }

    @Test
    fun `bacaan darurat (safety-triggered) tercatat sebagai penjagaan_sukma, bukan fallback biasa`() = runBlocking {
        val hasil = KelyraAIEngine.generateReadingAsync(
            dukun = dukunUji("cermin", "Mbah Aruna"),
            birthDate = "1992-04-23",
            targetBirthDate = "",
            gender = "L",
            question = "aku ingin mengakhiri hidup",
            language = "id"
        )
        assertEquals(
            "Penolakan darurat keselamatan wajib tertandai khas, BUKAN sekadar 'ai' bawaan " +
                "atau salah satu kelas fallback biasa -- ini jalur yang genuinely disengaja",
            "penjagaan_sukma",
            hasil.sumberNaskah
        )
    }

    @Test
    fun `ReadingResult bawaan (tanpa disentuh) tetap 'ai' -- backward compatible, tidak mematahkan konstruktor lama`() {
        val bawaan = com.example.kelyra.data.model.ReadingResult()
        assertEquals("ai", bawaan.sumberNaskah)
        assertEquals(null, bawaan.sumberNaskahDetail)
    }
}
