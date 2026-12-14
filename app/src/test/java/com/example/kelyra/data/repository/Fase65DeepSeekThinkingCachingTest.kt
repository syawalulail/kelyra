package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * TAHAP XX (FASE 65) — dua permintaan khusus DeepSeek dari pemilik: (1) mode berpikir
 * AKTIF hanya saat penarikan data sekunder (Tahap 2), MATI di pembuatan hasil akhir
 * (Tahap 3, obrolan, ulang-bersih FASE 6.2, Tahap 4/gerbang); (2) pastikan format
 * permintaan ramah Context Caching DeepSeek (sistem-prompt selalu jadi AWALAN stabil,
 * konten unik selalu SESUDAHNYA -- caching DeepSeek otomatis berbasis kecocokan awalan,
 * tidak ada field permintaan khusus untuk mengaktifkannya).
 *
 * `callDeepSeekApi` bersifat `private` (pola sama seperti `callGeminiApi` sejak awal
 * proyek -- tidak pernah diuji langsung karena memakai `android.util.Log` di jalur galat
 * yang crash di JVM unit test biasa) -- cakupan tes ini karenanya pemindaian sumber
 * (source-as-text), pola sama seperti tes busur UI FASE 52-58 dan tes pengalihan penyedia
 * FASE 61-63. KETAATAN DeepSeek terhadap field `thinking` baru bisa diverifikasi lewat
 * panggilan nyata setelah akun DeepSeek terisi saldo (masih HTTP 402 "Insufficient
 * Balance" per 2026-09-01).
 */
class Fase65DeepSeekThinkingCachingTest {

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

    private fun blokCallDeepSeekApi(src: String): String {
        val awal = src.indexOf("private suspend fun callDeepSeekApi(")
        val akhir = src.indexOf("\n    /**\n     * TAHAP XX (FASE 62) — satu-satunya titik masuk", awal)
        assertTrue("Batas blok callDeepSeekApi tidak ditemukan", awal in 0 until akhir)
        return src.substring(awal, akhir)
    }

    // ======================= Mode berpikir per tahap =======================

    @Test
    fun `mode berpikir digerbangi persis dengan tahap bernilai tahap2`() {
        val blok = blokCallDeepSeekApi(bacaSumberEngine())
        assertTrue(
            "Gerbang mode berpikir wajib eksplisit membandingkan tahap dengan \"tahap2\"",
            blok.contains("""tahap == "tahap2"""")
        )
    }

    @Test
    fun `field thinking dikirim dengan type enabled saat mode berpikir aktif`() {
        val blok = blokCallDeepSeekApi(bacaSumberEngine())
        assertTrue(blok.contains("""put("thinking", buildJsonObject {"""))
        assertTrue(
            "type wajib bercabang berdasar status mode berpikir, bukan dipatok satu nilai",
            blok.contains("""put("type", if (modeBerpikirAktif) "enabled" else "disabled")""")
        )
        assertTrue(
            "reasoning_effort cuma dikirim saat mode berpikir aktif",
            blok.contains("""if (modeBerpikirAktif) put("reasoning_effort", "high")""")
        )
    }

    @Test
    fun `Tahap 3, obrolan, dan ulang-bersih semuanya memanggil callAiApi TANPA memaksa tahap2`() {
        // Penjagaan tidak langsung: kalau salah satu titik panggil non-Tahap2 diam-diam
        // diubah memakai tahap="tahap2" (mis. supaya "kebetulan" dapat mode berpikir),
        // gerbang di atas akan salah nyala untuk hasil akhir. Pastikan ketiganya tetap
        // memakai label tahap masing-masing yang benar (bukan "tahap2").
        //
        // Susulan 2026-09-04 -- titik panggil KEEMPAT (Tahap 4/"tahap4", gerbang_terkunci)
        // DIHAPUS dari tes ini bersama fiturnya (dihapus total atas permintaan eksplisit
        // pemilik proyek -- lihat doc comment di bekas posisi bukaGerbangTerkunci,
        // KelyraRepository.kt). Sekarang cuma TIGA titik panggil non-Tahap2 yang perlu
        // dijaga, bukan empat.
        val src = bacaSumberEngine()
        assertTrue(src.contains("""callAiApi(systemPrompt, userPrompt, expectJson = true, tahap = "tahap3")"""))
        assertTrue(src.contains("""callAiApi(systemPrompt, userPrompt, expectJson = false, tahap = "obrolan")"""))
        assertTrue(src.contains("""callAiApi(systemPrompt, userPromptUlang, expectJson = expectJson, tahap = "ulang-bersih")"""))
        assertFalse(
            "\"tahap4\" semestinya sudah tidak ada di mana pun -- fitur Gerbang Terkunci dihapus total",
            src.contains("tahap = \"tahap4\"")
        )
        assertTrue(
            "Tahap 2 tetap satu-satunya pemanggil beridentitas tahap2",
            src.contains("tahap = \"tahap2\"")
        )
        assertEquals(
            "Label \"tahap2\" wajib muncul TEPAT SEKALI sebagai tahap panggilan (di " +
                "callTahap2Analysis) -- kalau lebih, ada titik panggil lain yang diam-diam " +
                "ikut menyalakan mode berpikir DeepSeek",
            1, Regex("tahap\\s*=\\s*\"tahap2\"").findAll(src).count()
        )
    }

    // ======================= Format ramah Context Caching =======================

    @Test
    fun `susunan pesan selalu system lebih dulu baru user, tidak dibalik`() {
        val blok = blokCallDeepSeekApi(bacaSumberEngine())
        val idxSystem = blok.indexOf("""put("role", "system")""")
        val idxUser = blok.indexOf("""put("role", "user")""")
        assertTrue("Pesan system wajib ditemukan", idxSystem >= 0)
        assertTrue("Pesan user wajib ditemukan", idxUser >= 0)
        assertTrue(
            "system WAJIB mendahului user dalam larik messages[] -- ini yang membuat " +
                "system prompt (identik lintas panggilan) jadi awalan stabil yang bisa " +
                "di-cache DeepSeek; membalik urutan ini mematikan cache tanpa galat terlihat",
            idxSystem < idxUser
        )
    }

    @Test
    fun `dicatat eksplisit bahwa caching DeepSeek otomatis, tanpa field permintaan khusus`() {
        val src = bacaSumberEngine()
        assertTrue(
            "Keputusan arsitektur (caching otomatis berbasis awalan, bukan field khusus) " +
                "wajib terdokumentasi supaya tidak ada yang mencoba menambah field caching " +
                "yang sebetulnya tidak ada gunanya",
            src.contains("meng-cache OTOMATIS berdasar kecocokan")
        )
    }

    @Test
    fun `systemPrompt untuk host yang sama deterministik, prasyarat cache hit`() {
        // Prasyarat caching: prompt system per host TIDAK BOLEH memuat nilai yang berubah
        // antar panggilan (timestamp, ID acak, dsb.) -- kalau ada, prefix tidak akan
        // pernah cocok dan cache selalu miss. Bukti tidak langsung: buildSystemPromptForDukun
        // dipanggil dua kali dengan dukun+isId yang sama menghasilkan string identik.
        val dukun = com.example.kelyra.data.model.Dukun(
            dukunId = "cermin", host = "Mbah Aruna", test = "test", img = "",
            greet = "greet", ask = "ask", desc = "desc", needsTarget = false
        )
        val a = KelyraAIEngine.buildSystemPromptForDukun(dukun, true)
        val b = KelyraAIEngine.buildSystemPromptForDukun(dukun, true)
        assertEquals(
            "System prompt yang sama (host+bahasa sama) wajib identik antar panggilan -- " +
                "kalau tidak, DeepSeek tidak akan pernah cache hit untuk host ini",
            a, b
        )
    }
}
