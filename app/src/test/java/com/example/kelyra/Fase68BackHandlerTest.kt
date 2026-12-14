package com.example.kelyra

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * FASE 68 — "jika tombol back ditekan di bagian hasil maupun didalam mode paranormal,
 * app tidak kembali ke home page tapi keluar begitu saja."
 *
 * Akar masalah: navigasi di `MainActivity.kt` murni state `currentTab` di satu Activity
 * (bukan NavController berbasis back stack Jetpack Navigation) -- SEBELUM fase ini, nol
 * pemakaian `BackHandler` di SELURUH proyek. Tekanan tombol/gestur back sistem karenanya
 * selalu jatuh ke perilaku bawaan Android: menutup Activity langsung, apa pun currentTab
 * saat itu. "Hasil" dan "mode paranormal" keduanya adalah `currentTab == "consult"`.
 *
 * Perbaikan meniru PERSIS tujuan tombol back dalam-aplikasi yang sudah ada per layar
 * (bukan menebak baru): consult -> home, privacy_policy & admin -> profile (semuanya
 * dibuka DARI profile). wallet & profile sendiri (tab sejajar bottom-nav, tanpa tombol
 * back dalam-aplikasi) -> home, konvensi baku Android utk bottom-nav.
 *
 * `MainActivity` adalah Activity Compose, tidak bisa dijalankan di JVM unit test biasa --
 * cakupan tes ini pemindaian sumber (source-as-text), pola sama seperti tes busur UI
 * FASE 52-58 dan tes rentang tahun FASE 67.
 */
class Fase68BackHandlerTest {

    private fun bacaSumber(): String {
        val kandidat = listOf(
            "app/src/main/java/com/example/kelyra/MainActivity.kt",
            "../app/src/main/java/com/example/kelyra/MainActivity.kt",
            "kelyravGemini-main/app/src/main/java/com/example/kelyra/MainActivity.kt"
        )
        for (path in kandidat) {
            val f = File(path)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("MainActivity.kt tidak ditemukan di kandidat path mana pun: $kandidat")
    }

    @Test
    fun `BackHandler diimpor dan dipasang, hanya aktif saat bukan di home`() {
        val src = bacaSumber()
        assertTrue(
            "Impor BackHandler wajib ada",
            src.contains("import androidx.activity.compose.BackHandler")
        )
        assertTrue(
            "BackHandler wajib nonaktif di tab home -- di situ back tetap keluar aplikasi " +
                "seperti perilaku layar akar yang benar",
            src.contains("""BackHandler(enabled = currentTab != "home")""")
        )
    }

    @Test
    fun `consult (hasil dan mode paranormal) kembali ke home, bukan keluar`() {
        val src = bacaSumber()
        val awal = src.indexOf("BackHandler(enabled = currentTab != \"home\")")
        val akhir = src.indexOf("\n\n", awal).let { if (it == -1) awal + 500 else it }
        val blok = src.substring(awal, akhir)
        assertTrue(
            "Cabang else (mencakup \"consult\", tempat hasil & mode paranormal berada) " +
                "wajib berujung \"home\"",
            blok.contains("else -> \"home\"")
        )
    }

    @Test
    fun `privacy_policy dan admin kembali ke profile, meniru tombol back dalam-aplikasi masing-masing`() {
        val src = bacaSumber()
        val awal = src.indexOf("BackHandler(enabled = currentTab != \"home\")")
        val akhir = src.indexOf("\n\n", awal).let { if (it == -1) awal + 500 else it }
        val blok = src.substring(awal, akhir)
        assertTrue(
            "privacy_policy & admin wajib kembali ke profile (sesuai onBack masing-masing " +
                "layar, keduanya dibuka DARI profile), bukan ke home",
            blok.contains("\"privacy_policy\", \"admin\" -> \"profile\"")
        )
    }

    @Test
    fun `cuma satu BackHandler top-level, tidak ada duplikat yang bisa saling menimpa`() {
        val src = bacaSumber()
        assertEquals(
            "BackHandler wajib muncul TEPAT SEKALI -- lebih dari itu berisiko dua callback " +
                "saling menimpa/berebut penanganan back",
            1, Regex("BackHandler\\(").findAll(src).count()
        )
    }
}
