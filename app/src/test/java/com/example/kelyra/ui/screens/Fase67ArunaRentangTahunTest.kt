package com.example.kelyra.ui.screens

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * TAHAP XX (FASE 67) — "khusus aruna, tahun di kolom pengisian tanggal jgn set di 2010,
 * buat up to date aja. aman karena ada mekanisme pelindung anak."
 *
 * Rentang tahun pemilih tanggal lahir Pihak A/Target di `ConsultScreen.kt` sebelumnya
 * berhenti keras di 2010 untuk SEMUA host (`(1960..2010)`), mencegah kelahiran mendekati
 * masa kini dipilih sama sekali. Diperbaiki KHUSUS cermin (Mbah Aruna) -- host lain
 * SENGAJA tidak disentuh (pemilik menyebut Aruna secara spesifik). Batas atas kini
 * dihitung dari tahun berjalan (`Calendar.getInstance().get(Calendar.YEAR)`), bukan angka
 * tetap, supaya tidak perlu disunting lagi tiap pergantian tahun. Aman karena mekanisme
 * pelindung anak (FASE 40-an/49, TAHAP XV-XVIII) sudah otomatis menentukan bentuk
 * penyampaian dari usia saat bacaan dibuat -- fase ini TIDAK menambah gerbang usia baru,
 * cuma melepas batas tahun yang sebelumnya keliru menghalangi kelahiran wajar.
 *
 * `ConsultScreen` ber-`@Composable`, tidak bisa dijalankan di JVM unit test biasa --
 * cakupan tes ini pemindaian sumber (source-as-text), pola sama seperti tes busur UI
 * FASE 52-58.
 */
class Fase67ArunaRentangTahunTest {

    private fun bacaSumber(): String {
        val kandidat = listOf(
            "app/src/main/java/com/example/kelyra/ui/screens/ConsultScreen.kt",
            "../app/src/main/java/com/example/kelyra/ui/screens/ConsultScreen.kt",
            "kelyravGemini-main/app/src/main/java/com/example/kelyra/ui/screens/ConsultScreen.kt"
        )
        for (path in kandidat) {
            val f = File(path)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("ConsultScreen.kt tidak ditemukan di kandidat path mana pun: $kandidat")
    }

    @Test
    fun `rentang tahun cermin memakai tahun berjalan, bukan angka tetap`() {
        val src = bacaSumber()
        assertTrue(
            "Batas atas rentang tahun cermin wajib dihitung dari tahun berjalan (Calendar), " +
                "bukan angka tetap yang akan basi lagi",
            src.contains("java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)")
        )
        assertTrue(
            "Cabang cermin wajib memakai variabel tahunBerjalan sebagai batas atas rentang",
            src.contains("""dukun.dukunId == "cermin"""") &&
                src.contains("(1960..tahunBerjalan).reversed().map { it.toString() }")
        )
    }

    @Test
    fun `host selain cermin TIDAK ikut berubah, tetap 1960 sampai 2010`() {
        val src = bacaSumber()
        assertTrue(
            "Cabang else (host selain cermin) wajib tetap memakai rentang lama 1960-2010 " +
                "-- pemilik eksplisit cuma minta Aruna, host lain tidak boleh ikut terdampak",
            src.contains("(1960..2010).reversed().map { it.toString() }")
        )
    }

    @Test
    fun `tidak ada gerbang usia baru ditambahkan di sini -- percaya mekanisme yang sudah ada`() {
        // Penjagaan niat: perbaikan ini murni melepas batas TAHUN, bukan menambah
        // pemeriksaan usia baru di layar ini (mekanisme pelindung anak sudah ada di jalur
        // lain, disebutkan eksplisit oleh pemilik sebagai alasan amannya perubahan ini).
        val awal = bacaSumber().indexOf("val tahunBerjalan = remember")
        val akhir = bacaSumber().indexOf("\n\n", awal).let { if (it == -1) awal + 600 else it }
        val blok = bacaSumber().substring(awal, akhir)
        assertFalse(
            "Blok rentang tahun tidak boleh menambah pemeriksaan usia/anak baru di sini -- " +
                "itu tanggung jawab mekanisme yang sudah ada di jalur naskah, bukan di sini",
            blok.contains("usia") || blok.contains("anak", ignoreCase = false)
        )
    }
}
