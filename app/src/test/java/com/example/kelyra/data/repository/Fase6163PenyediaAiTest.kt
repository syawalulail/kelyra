package com.example.kelyra.data.repository

import com.example.kelyra.data.model.PaymentGatewaySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * TAHAP XX (FASE 61-63) — "AI tidak dikunci hanya Gemini". Menambahkan DeepSeek sebagai
 * penyedia AI alternatif, dipilih lewat dashboard Admin.
 *
 * KEPUTUSAN PEMILIK (eksplisit, dikutip langsung): "tidak ada main AI. main AI adalah AI
 * yg dipilih admin secara manual." Artinya:
 *  - TIDAK ADA gagal-alih otomatis lintas penyedia (Gemini gagal TIDAK otomatis mencoba
 *    DeepSeek, atau sebaliknya) -- beda dari pola gagal-alih ANTAR MODEL dalam satu
 *    penyedia yang sudah ada sejak awal (ModelGemini.CADANGAN / ModelDeepSeek.CADANGAN,
 *    itu tetap ada dan tidak diubah).
 *  - Satu-satunya sumber kebenaran penyedia aktif adalah `PaymentGatewaySettings.
 *    aiProviderAktif`, disambungkan ke mesin lewat `KonfigurasiMesin.providerAktif()`.
 *
 * Cakupan tes: model data, KonfigurasiMesin (state global, direset di akhir tiap tes yang
 * mengubahnya -- pola sama seperti Fase28KonfigurasiMesinTest.kt), dan pemindaian sumber
 * (source-as-text, pola sama seperti Fase52-58BusurTest.kt) untuk memastikan KELIMA titik
 * panggil lama (Tahap 2, Tahap 3, obrolan lanjutan, pengulangan-bersih FASE 6.2, Tahap 4/
 * gerbang) sungguh dialihkan ke callAiApi(), bukan lagi memanggil callGeminiApi() langsung.
 * KETAATAN AI (yakni benarkah DeepSeek merespons dengan format yang diharapkan) baru bisa
 * diverifikasi lewat kunci nyata -- sama batasnya seperti seluruh proyek ini terhadap
 * Gemini sendiri.
 */
class Fase6163PenyediaAiTest {

    private val konfigurasi = KelyraAIEngine.KonfigurasiMesin

    // ======================= FASE 61 — Model data =======================

    @Test
    fun `nilai bawaan penyedia aktif adalah deepseek`() {
        // Susulan 2026-09-03 -- permintaan eksplisit pemilik proyek ("set default API
        // adalah deepseek, bukan gemini"). Diganti dari "gemini" -> "deepseek" di
        // Models.kt, tes ini diperbarui supaya sengaja menegakkan nilai BARU, bukan
        // sekadar dilonggarkan supaya lolos.
        assertEquals("deepseek", PaymentGatewaySettings().aiProviderAktif)
    }

    @Test
    fun `nilai bawaan DeepSeek sekarang AKTIF karena dialah provider bawaan baru`() {
        // Susulan 2026-09-03 -- WAJIB berpasangan dengan tes di atas: provider bawaan
        // "deepseek" tanpa deepseekApiEnabled=true berarti KonfigurasiMesin.deepseekAktif()
        // (gerbang baru susulan ini) akan diam-diam menolak SETIAP panggilan sejak hari
        // pertama instal. Nama & isi tes ini SENGAJA dibalik dari versi lama (yang
        // menegaskan "nonaktif sampai admin memilih", benar untuk saat DeepSeek masih
        // provider ALTERNATIF) -- sekarang DeepSeek-lah default-nya.
        val bawaan = PaymentGatewaySettings()
        assertTrue(
            "DeepSeek adalah provider AKTIF bawaan sekarang -- membiarkannya nonaktif " +
                "berarti default baru diam-diam tidak memanggil siapa pun",
            bawaan.deepseekApiEnabled
        )
        assertEquals("deepseek-v4-flash", bawaan.deepseekModel)
        assertEquals(0.75, bawaan.deepseekTemperature, 0.0001)
        assertEquals(
            "Batas keluaran bawaan DeepSeek wajib sudah lapang sejak lahir -- jangan " +
                "mengulang bug 2048 warisan yang pernah terjadi di Gemini (FASE 28), lalu " +
                "dinaikkan lagi susulan 2026-09-03 ke 65536 (lihat KonfigurasiMesin.BATAS_AMAN)",
            65536, bawaan.deepseekMaxOutputTokens
        )
    }

    @Test
    fun `settings copy tidak saling menimpa antara field gemini dan deepseek`() {
        val diubah = PaymentGatewaySettings().copy(
            aiProviderAktif = "deepseek",
            deepseekApiEnabled = true,
            deepseekModel = "deepseek-v4-pro",
            geminiModel = "gemini-3.6-flash"
        )
        assertEquals("deepseek", diubah.aiProviderAktif)
        assertEquals("deepseek-v4-pro", diubah.deepseekModel)
        assertEquals(
            "Mengubah setelan DeepSeek tidak boleh ikut mengubah setelan Gemini yang " +
                "tidak disentuh",
            "gemini-3.6-flash", diubah.geminiModel
        )
    }

    // ======================= FASE 62 — KonfigurasiMesin & dispatcher =======================

    @Test
    fun `providerAktif bawaan gemini tanpa terapkan dipanggil`() {
        // Tes lain di kelas ini memanggil terapkan() dan mengembalikannya ke "gemini" di
        // akhir -- tapi tes ini menegaskan bawaannya SEBELUM terapkan() pernah dipanggil
        // sama sekali juga "gemini" (konsisten dengan PaymentGatewaySettings()).
        assertEquals("gemini", konfigurasi.providerAktif())
    }

    @Test
    fun `terapkan bisa memindahkan penyedia aktif ke deepseek dan kembali`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, providerTersimpan = "deepseek")
        assertEquals("deepseek", konfigurasi.providerAktif())

        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, providerTersimpan = "gemini")
        assertEquals("gemini", konfigurasi.providerAktif())
    }

    @Test
    fun `nilai penyedia tidak dikenal DITOLAK, bukan merusak state`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, providerTersimpan = "gemini")
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, providerTersimpan = "chatgpt")
        assertEquals(
            "String penyedia yang tidak dikenal (typo, data lama, dsb.) wajib diabaikan " +
                "supaya callAiApi() tidak pernah jatuh ke cabang yang tidak terduga",
            "gemini", konfigurasi.providerAktif()
        )
    }

    @Test
    fun `suhu dan batas keluaran DeepSeek terpisah dari Gemini, tidak saling menimpa`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 4096, suhuTersimpan = 0.5)
        konfigurasi.terapkan(
            batasKeluaranTersimpan = 4096, suhuTersimpan = 0.5,
            batasKeluaranDeepSeekTersimpan = 16384, suhuDeepSeekTersimpan = 1.2
        )
        assertEquals(0.5, konfigurasi.temperature(), 0.0001)
        assertEquals(4096, konfigurasi.maxOutputTokens())
        assertEquals(
            "Setelan DeepSeek wajib independen dari Gemini -- pindah suhu DeepSeek tidak " +
                "boleh ikut mengubah suhu Gemini",
            1.2, konfigurasi.temperatureDeepSeek(), 0.0001
        )
        assertEquals(16384, konfigurasi.maxOutputTokensDeepSeek())

        // kembalikan ke bawaan supaya tidak mengotori tes lain (object bersifat global)
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, batasKeluaranDeepSeekTersimpan = 8192, suhuDeepSeekTersimpan = 0.75)
    }

    @Test
    fun `warisan 2048 & suhu di luar jangkauan ditolak juga untuk DeepSeek, simetris dgn Gemini`() {
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, batasKeluaranDeepSeekTersimpan = 2048, suhuDeepSeekTersimpan = 99.0)
        assertTrue(
            "Bug warisan 2048 (FASE 28) untuk Gemini tidak boleh terulang di DeepSeek",
            konfigurasi.maxOutputTokensDeepSeek() >= 8192
        )
        assertEquals(
            "Suhu di luar jangkauan wajar wajib diabaikan, persis aturan Gemini",
            0.75, konfigurasi.temperatureDeepSeek(), 0.0001
        )
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, batasKeluaranDeepSeekTersimpan = 8192, suhuDeepSeekTersimpan = 0.75)
    }

    @Test
    fun `terapkan tanpa argumen penyedia dedieepseek tetap kompilasi & tidak mengubah apa pun`() {
        // Kompatibilitas mundur: pemanggil lama yang cuma tahu 2 parameter asli (kalau ada)
        // tidak boleh diam-diam mereset penyedia aktif ke "gemini".
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, providerTersimpan = "deepseek")
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75)
        assertEquals(
            "Parameter provider punya nilai bawaan = nilai SAAT INI, bukan dipatok " +
                "\"gemini\" -- supaya pemanggil yang belum diperbarui tidak diam-diam " +
                "mereset pilihan admin",
            "deepseek", konfigurasi.providerAktif()
        )
        konfigurasi.terapkan(batasKeluaranTersimpan = 8192, suhuTersimpan = 0.75, providerTersimpan = "gemini")
    }

    // ======================= Pemindaian sumber: 5 titik panggil dialihkan =======================

    private fun bacaSumberEngine(): String {
        val kandidat = listOf(
            "app/src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt",
            "../app/src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt",
            "kelyravGemini-main/app/src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt"
        )
        for (path in kandidat) {
            val f = File(path)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("KelyraAIEngine.kt tidak ditemukan di kandidat path mana pun: $kandidat")
    }

    @Test
    fun `Tahap 3 dan Tahap 2 sudah dialihkan ke callAiApi, bukan lagi callGeminiApi langsung`() {
        val src = bacaSumberEngine()
        assertTrue(src.contains("""callAiApi(systemPrompt, userPrompt, expectJson = true, tahap = "tahap3")"""))
        assertFalse(src.contains("""callGeminiApi(systemPrompt, userPrompt, expectJson = true, tahap = "tahap3")"""))
        assertTrue(
            "callTahap2Analysis wajib memanggil callAiApi, bukan callGeminiApi langsung",
            src.contains("callAiApi(\n                systemPrompt = MASTER_SYSTEM_PROMPT_TAHAP2,")
        )
    }

    @Test
    fun `obrolan lanjutan dan pengulangan-bersih sudah dialihkan ke callAiApi`() {
        // Susulan 2026-09-04 -- baris "tahap4" (gerbang_terkunci) DIHAPUS dari tes ini.
        // Fitur "Gerbang Terkunci" (dan seluruh Tahap 4-nya) dihapus total atas
        // permintaan eksplisit pemilik proyek -- lihat doc comment di bekas posisi
        // bukaGerbangTerkunci (KelyraRepository.kt) untuk alasan lengkapnya. Tidak ada
        // lagi panggilan tahap="tahap4" di berkas ini sama sekali untuk diperiksa.
        val src = bacaSumberEngine()
        assertTrue(src.contains("""callAiApi(systemPrompt, userPrompt, expectJson = false, tahap = "obrolan")"""))
        assertTrue(src.contains("""callAiApi(systemPrompt, userPromptUlang, expectJson = expectJson, tahap = "ulang-bersih")"""))
        assertFalse(
            "\"tahap4\" semestinya sudah tidak ada di mana pun -- fitur Gerbang Terkunci dihapus total",
            src.contains("tahap = \"tahap4\"")
        )
    }

    @Test
    fun `callGeminiApi hanya tersisa di definisinya sendiri dan satu rute dispatcher`() {
        val src = bacaSumberEngine()
        val jumlahPanggilan = Regex("callGeminiApi\\(").findAll(src).count()
        assertEquals(
            "callGeminiApi( wajib muncul TEPAT 2 kali: definisi fungsinya sendiri, dan " +
                "satu rute di dalam callAiApi() -- kalau lebih, ada titik panggil yang " +
                "lolos dari pengalihan",
            2, jumlahPanggilan
        )
    }

    @Test
    fun `callAiApi tidak ada gagal-alih otomatis ke penyedia lain saat gagal`() {
        val awal = bacaSumberEngine().indexOf("private suspend fun callAiApi(")
        val akhir = bacaSumberEngine().indexOf("\n    /**\n     * FASE 28", awal)
        assertTrue(awal in 0 until akhir)
        val blok = bacaSumberEngine().substring(awal, akhir)
        assertFalse(
            "callAiApi wajib TIDAK mencoba penyedia lain kalau yang aktif gagal -- kalau " +
                "ada \"?:\" fallback ke penyedia satunya di sini, itu melanggar keputusan " +
                "eksplisit pemilik",
            blok.contains("callDeepSeekApi") && blok.contains("callGeminiApi") &&
                (blok.contains("?:") || blok.contains("||"))
        )
    }
}
