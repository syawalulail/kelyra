package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 53 (TAHAP XIX) — busur khusus saudagar (Sirius): karier & rezeki. Sama seperti
 * FASE 52, membaca berkas sumber sebagai teks (Compose tidak bisa dijalankan di unit
 * test JVM biasa) dan memeriksa string judul & urutannya, dibatasi ke substring
 * `SiriusResultView`/blok "saudagar" saja.
 */
class Fase53SaudagarBusurTest {

    private fun readSourceOrFail(relativePath: String): String {
        val kandidat = listOf(File(relativePath), File("app/$relativePath"), File("../$relativePath"))
        val berkas = kandidat.firstOrNull { it.exists() }
            ?: throw AssertionError(
                "Tidak menemukan berkas sumber di kandidat manapun: ${kandidat.map { it.path }}. " +
                    "Tes ini butuh akses ke berkas .kt asli (bukan Compose runtime) -- periksa working directory Gradle."
            )
        return berkas.readText()
    }

    private val viewsSource = readSourceOrFail("src/main/java/com/example/kelyra/ui/components/Stage3HostResultViews.kt")
    private val manuscriptSource = readSourceOrFail("src/main/java/com/example/kelyra/data/model/ReadingManuscriptFormatter.kt")

    /** Isi `fun SiriusResultView(...) { ... }` saja, dari deklarasinya sampai sebelum LianResultView. */
    private val siriusViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun SiriusResultView(body: SiriusBody) {")
        assertTrue("SiriusResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun LianResultView(body: LianBody) {", awal)
        assertTrue("Penanda akhir (LianResultView) tidak ditemukan setelah SiriusResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"saudagar" -> { ... }` saja, dari situ sampai sebelum blok "empu". */
    private val siriusManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"saudagar\" -> {")
        assertTrue("Blok \"saudagar\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("\"empu\" -> {", awal)
        assertTrue("Penanda akhir (blok \"empu\") tidak ditemukan setelah blok saudagar", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 19 field SiriusBody tetap dirujuk di SiriusResultView -- nol yang hilang diam-diam`() {
        val field19 = listOf(
            "empatCahaya", "cahayaPalingRedup", "medanKerjamu", "dayaTahanmu", "titikKurasKariermu",
            "caramuMenakarDiri", "benangMerahKariermu", "simpulArah", "kunciPergeseran",
            "plafonDanPengungkitnya", "keahlianYangBelumKaujual", "kapasitasVsAmbisi", "arahRezeki",
            "empatLensa", "tanggaLatihan", "tandaKauMundur", "yangKosongDalamDirimu",
            "tingkatKeyakinan", "cerminPertanyaan"
        )
        for (f in field19) {
            assertTrue("Field '$f' tidak lagi dirujuk di SiriusResultView -- kemungkinan hilang saat reorder", siriusViewBlock.contains(f))
        }
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- MODAL ALAMI",
            "BABAK 2 -- CARA KAU BEKERJA",
            "BABAK 3 -- TITIK MENTOK",
            "BABAK 4 -- YANG BELUM DIJUAL & LANGKAH MAJU",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = siriusViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `field kunci ada di babak yang sesuai -- titik kuras di Babak 3, kunci pergeseran di Babak 4, refleksi paling akhir`() {
        val babak2 = siriusViewBlock.indexOf("BABAK 2 -- CARA KAU BEKERJA")
        val babak3 = siriusViewBlock.indexOf("BABAK 3 -- TITIK MENTOK")
        val babak4 = siriusViewBlock.indexOf("BABAK 4 -- YANG BELUM DIJUAL")
        val babak5 = siriusViewBlock.indexOf("BABAK 5 -- REFLEKSI PENUTUP")
        val medanKerja = siriusViewBlock.indexOf("\"MEDAN KERJA\"")
        val titikKuras = siriusViewBlock.indexOf("\"TITIK KURAS\"")
        val kunciPergeseran = siriusViewBlock.indexOf("\"KUNCI PERGESERAN\"")
        val tingkatKeyakinanCall = siriusViewBlock.indexOf("ModulTingkatKeyakinan(")

        assertTrue("Medan kerja semestinya di Babak 2", medanKerja in babak2 until babak3)
        assertTrue("Titik kuras semestinya pindah ke Babak 3 (bukan lagi berdampingan dengan medan kerja)", titikKuras in babak3 until babak4)
        assertTrue("Kunci pergeseran semestinya di Babak 4", kunciPergeseran in babak4 until babak5)
        assertTrue("Tingkat keyakinan semestinya di Babak 5 (paling akhir)", tingkatKeyakinanCall > babak5)
    }

    // ======================= Judul: sengaja minim perubahan =======================

    @Test
    fun `judul karier yang sudah lugas tetap dipertahankan -- tidak diubah tanpa alasan`() {
        val judulDipertahankan = listOf(
            "MEDAN KERJA", "TITIK KURAS", "DAYA TAHANMU", "CARA KAU MENAKAR DIRI",
            "BENANG MERAH KARIERMU", "SIMPUL ARAH & KEBUNTUAN", "KUNCI PERGESERAN",
            "PLAFON & PENGUNGKITNYA", "KEAHLIAN YANG BELUM KAUJUAL", "KAPASITAS VS AMBISI",
            "ARAH REZEKI", "TANGGA LATIHAN", "TANDA KAU SEDANG MUNDUR"
        )
        for (j in judulDipertahankan) {
            assertTrue("Judul '$j' semestinya tetap ada (sudah cukup jelas sejak awal)", siriusViewBlock.contains(j))
        }
    }

    @Test
    fun `satu-satunya judul yang diganti -- cermin pertanyaan -- konsisten dengan perbaikan lintas host di comblang`() {
        assertTrue(siriusViewBlock.contains("PERTANYAAN UNTUK DIRENUNGKAN"))
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul yang dipertahankan juga konsisten di ReadingManuscriptFormatter blok saudagar`() {
        val judulSinkron = listOf(
            "MEDAN KERJA", "TITIK KURAS KARIER", "DAYA TAHAN", "CARA MENAKAR DIRI",
            "BENANG MERAH KARIER", "SIMPUL ARAH & KEBUNTUAN", "KUNCI PERGESERAN",
            "PLAFON & PENGUNGKITNYA", "KEAHLIAN YANG BELUM KAUJUAL", "KAPASITAS VS AMBISI",
            "ARAH REZEKI", "TANGGA LATIHAN", "TANDA KAU SEDANG MUNDUR", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak ditemukan di blok saudagar ReadingManuscriptFormatter", siriusManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak (kecuali tingkat_keyakinan yang memang sengaja tak pernah dicetak)`() {
        val fieldDicetak = listOf(
            "empatCahaya", "cahayaPalingRedup", "medanKerjamu", "dayaTahanmu", "titikKurasKariermu",
            "caramuMenakarDiri", "benangMerahKariermu", "simpulArah", "kunciPergeseran",
            "plafonDanPengungkitnya", "keahlianYangBelumKaujual", "kapasitasVsAmbisi", "arahRezeki",
            "empatLensa", "tanggaLatihan", "tandaKauMundur", "yangKosongDalamDirimu", "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip saudagar", siriusManuscriptBlock.contains(f))
        }
        assertFalse(
            "tingkat_keyakinan semestinya TETAP tidak dicetak manuskrip (keputusan lama disengaja, sama seperti comblang)",
            siriusManuscriptBlock.contains("tingkatKeyakinan")
        )
    }
}
