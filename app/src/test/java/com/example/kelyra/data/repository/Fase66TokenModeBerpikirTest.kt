package com.example.kelyra.data.repository

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * TAHAP XX (FASE 66) — bug nyata ditemukan lewat panggilan DeepSeek sungguhan (2026-09-01,
 * pengguna sendiri yang menjalankan tes "sewajarnya untuk awal"): Tahap 2 (mode berpikir
 * aktif, FASE 65) dengan `max_tokens=8192` gagal total -- `completion_tokens` kembali
 * PERSIS 8192 (pas di batas) dan `content` KOSONG. Penyebabnya: token nalar DeepSeek
 * memakai JATAH YANG SAMA dengan konten akhir (bukan jatah terpisah seperti beberapa
 * penyedia lain) -- seluruh jatah habis untuk bernalar, model tidak sempat menulis JSON
 * sama sekali. Tahap 3 (mode berpikir mati) di panggilan yang sama sukses sempurna dengan
 * jatah yang sama, membuktikan ini murni soal jatah token, bukan bug lain.
 *
 * Perbaikan: jalur mode-berpikir-aktif memakai lantai token TERPISAH & jauh lebih lapang
 * ([BATAS_TOKEN_MODE_BERPIKIR] = 32768), sementara jalur lain tetap menghormati setelan
 * admin apa adanya -- tidak menaikkan biaya panggilan yang TIDAK memakai mode berpikir.
 */
class Fase66TokenModeBerpikirTest {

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
    fun `lantai token mode berpikir jauh lebih lapang dari batas lama yang terbukti gagal`() {
        val src = bacaSumberEngine()
        assertTrue(
            "Batas lama 8192 terbukti gagal total lewat panggilan nyata -- lantai baru " +
                "wajib jauh lebih besar",
            Regex("BATAS_TOKEN_MODE_BERPIKIR\\s*=\\s*(\\d+)").find(src)
                ?.groupValues?.get(1)?.toIntOrNull()?.let { it >= 32768 } ?: false
        )
    }

    @Test
    fun `jalur mode berpikir aktif memakai maxOf terhadap lantai baru, jalur lain tidak disentuh`() {
        val src = bacaSumberEngine()
        assertTrue(
            "Jalur mode berpikir wajib mengambil NILAI TERBESAR antara setelan admin dan " +
                "lantai aman -- supaya admin yang sengaja set lebih tinggi tetap dihormati",
            src.contains("maxOf(KonfigurasiMesin.maxOutputTokensDeepSeek(), BATAS_TOKEN_MODE_BERPIKIR)")
        )
        val jumlahPemakaianSetelahAdmin = Regex("KonfigurasiMesin\\.maxOutputTokensDeepSeek\\(\\)").findAll(src).count()
        assertTrue(
            "Cabang tanpa mode berpikir wajib TETAP memakai setelan admin polos (dipanggil " +
                "lagi sebagai nilai else, bukan cuma dalam maxOf) -- FASE 66 tidak boleh " +
                "diam-diam menaikkan biaya panggilan yang tidak memakai mode berpikir",
            jumlahPemakaianSetelahAdmin >= 2
        )
    }
}
