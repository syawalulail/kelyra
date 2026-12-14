package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 54 (TAHAP XIX) — busur khusus sinyal (Hoshi): membaca sinyal PDKT tahap awal.
 * Sama seperti FASE 52/53, membaca berkas sumber sebagai teks dan memeriksa string
 * judul & urutannya, dibatasi ke substring `HoshiResultView`/blok "sinyal" saja.
 */
class Fase54SinyalBusurTest {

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

    /** Isi `fun HoshiResultView(...) { ... }` saja, dari deklarasinya sampai sebelum ZahraResultView. */
    private val hoshiViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun HoshiResultView(body: HoshiBody) {")
        assertTrue("HoshiResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun ZahraResultView(", awal)
        assertTrue("Penanda akhir (ZahraResultView) tidak ditemukan setelah HoshiResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"sinyal" -> { ... }` saja, dari situ sampai sebelum blok "tabib". */
    private val hoshiManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"sinyal\" -> {")
        assertTrue("Blok \"sinyal\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("\"tabib\" -> {", awal)
        assertTrue("Penanda akhir (blok \"tabib\") tidak ditemukan setelah blok sinyal", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 18 field HoshiBody tetap dirujuk di HoshiResultView -- nol yang hilang diam-diam`() {
        val field18 = listOf(
            "teraUtama", "teraRanah", "pamormu", "gerakTerbaca", "topengDanIsi", "ambangMengejarmu",
            "lakuTujuhHari", "kalimatPemantik", "cerminSilang", "duaTempoKalian", "polaKetertarikanmu",
            "latihanDiri", "risikoBilaDibiarkan", "tandaKauMundur", "duaKutub", "yangKosongDalamDirimu",
            "tingkatKeyakinan", "cerminPertanyaan"
        )
        for (f in field18) {
            assertTrue("Field '$f' tidak lagi dirujuk di HoshiResultView -- kemungkinan hilang saat reorder", hoshiViewBlock.contains(f))
        }
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- SKOR & RADAR",
            "BABAK 2 -- MEMBACA DIA",
            "BABAK 3 -- RISIKO SALAH BACA",
            "BABAK 4 -- LATIHAN & LANGKAH",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = hoshiViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `field kunci ada di babak yang sesuai -- gerak terbaca pindah ke Babak 2, refleksi paling akhir`() {
        val babak1 = hoshiViewBlock.indexOf("BABAK 1 -- SKOR & RADAR")
        val babak2 = hoshiViewBlock.indexOf("BABAK 2 -- MEMBACA DIA")
        val babak3 = hoshiViewBlock.indexOf("BABAK 3 -- RISIKO SALAH BACA")
        val babak5 = hoshiViewBlock.indexOf("BABAK 5 -- REFLEKSI PENUTUP")
        val gerakTerbaca = hoshiViewBlock.indexOf("GERAK-GERIK TERBACA")
        // Susulan 2026-09-04 -- diganti dari mencari literal "TINGKAT KEYAKINAN" jadi
        // mencari panggilan ModulTingkatKeyakinan(...): perbaikan overlap (lihat
        // Stage3HostResultViews.kt) mengganti salinan inline SectionCard di host ini
        // dengan panggilan langsung ke komponen bersama -- posisinya di Babak 5 TIDAK
        // berubah, cuma representasi kodenya (literal judul kini hanya ada di definisi
        // ModulTingkatKeyakinan, bukan di blok host ini lagi).
        val tingkatKeyakinanJudul = hoshiViewBlock.indexOf("ModulTingkatKeyakinan(")

        assertTrue("Gerak-gerik terbaca semestinya pindah ke Babak 2 (bukan lagi tepat setelah radar)", gerakTerbaca in babak2 until babak3)
        assertTrue("Tingkat keyakinan semestinya di Babak 5 (paling akhir)", tingkatKeyakinanJudul > babak5)
        assertTrue("Babak 1 lebih dulu dari Babak 2", babak1 < babak2)
    }

    // ======================= Judul: sengaja minim perubahan =======================

    @Test
    fun `judul yang sudah jelas sejak awal dipertahankan`() {
        val judulDipertahankan = listOf(
            "RADAR TERA KECOCOKAN SINYAL", "GERAK-GERIK TERBACA", "PAMOR DAYA PIKATMU",
            "TOPENG DAN ISI", "LAKU TUJUH HARI", "KALIMAT PEMANTIK INTERAKSI", "DUA TEMPO KALIAN",
            "POLA KETERTARIKANMU", "LATIHAN UNTUK DIRIMU SENDIRI", "RISIKO BILA DIBIARKAN",
            "TANDA KAU SEDANG MUNDUR", "DUA KUTUB DALAM DIRIMU", "YANG KOSONG DALAM DIRIMU"
            // "TINGKAT KEYAKINAN" DIKELUARKAN dari daftar literal ini -- susulan
            // 2026-09-04 mengganti salinan inline-nya jadi panggilan
            // ModulTingkatKeyakinan(...) (lihat tes khusus di bawah), literal judulnya
            // sekarang cuma hidup di definisi komponen bersama itu, bukan hilang.
        )
        for (j in judulDipertahankan) {
            assertTrue("Judul '$j' semestinya tetap ada (sudah cukup jelas sejak awal)", hoshiViewBlock.contains(j))
        }
    }

    /**
     * Susulan 2026-09-04 — bagian dari perbaikan bug overlap yang dilaporkan pemilik
     * proyek (lihat Fase58CerminBusurTest untuk laporan aslinya): ditemukan TIGA
     * salinan inline identik dari kartu "TINGKAT KEYAKINAN" (cermin sudah lewat
     * ModulTingkatKeyakinan, sinyal & tabib masing-masing punya salinannya sendiri) --
     * dua yang tersisa (sinyal, tabib) diganti jadi panggilan komponen bersama supaya
     * perbaikan overlap-nya (weight(1f, fill=false) pada label) otomatis berlaku di
     * semua host, tidak bisa diam-diam menyimpang lagi.
     */
    @Test
    fun `tingkat keyakinan sekarang lewat komponen bersama, bukan salinan inline`() {
        assertTrue(
            "Panggilan ModulTingkatKeyakinan(body.tingkatKeyakinan) semestinya ada",
            hoshiViewBlock.contains("ModulTingkatKeyakinan(body.tingkatKeyakinan)")
        )
        assertTrue(
            "Salinan inline lama (Text(text = item.bagian...) + BadgeKeyakinan(item.tingkat)) " +
                "semestinya sudah tidak ada di blok host ini",
            "Text(text = item.bagian" !in hoshiViewBlock
        )
    }

    @Test
    fun `tiga judul yang diganti sudah terpasang, judul lamanya tidak lagi dipakai`() {
        assertTrue(hoshiViewBlock.contains("KAPAN SAATNYA BERHENTI"))
        assertTrue(hoshiViewBlock.contains("MENEMUKAN JALAN TENGAH"))
        assertTrue(hoshiViewBlock.contains("PERTANYAAN UNTUK DIRENUNGKAN"))

        val awalUi = hoshiViewBlock.indexOf("Column(")
        val teksUi = hoshiViewBlock.substring(awalUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toSet()
        assertTrue("\"AMBANG MENGEJARMU\" semestinya sudah diganti", "AMBANG MENGEJARMU" !in stringLiteral)
        assertTrue("\"CERMIN SILANG\" semestinya sudah diganti sebagai judul comblang sinyal", "CERMIN SILANG" !in stringLiteral)
        assertTrue("\"CERMIN PERTANYAAN\" semestinya sudah diganti", "CERMIN PERTANYAAN" !in stringLiteral)
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul yang dipertahankan maupun yang diganti konsisten di ReadingManuscriptFormatter blok sinyal`() {
        val judulSinkron = listOf(
            "PAMORMU", "TOPENG DAN ISI", "GERAK TERBACA", "POLA KETERTARIKANMU",
            "DUA TEMPO KALIAN", "MENEMUKAN JALAN TENGAH", "DUA KUTUB DALAM DIRIMU",
            "KAPAN SAATNYA BERHENTI", "RISIKO BILA DIBIARKAN", "TANDA KAU SEDANG MUNDUR",
            "LATIHAN UNTUK DIRIMU SENDIRI", "LAKU TUJUH HARI", "KALIMAT PEMANTIK",
            "YANG KOSONG DALAM DIRIMU", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak ditemukan di blok sinyal ReadingManuscriptFormatter", hoshiManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak (kecuali tingkat_keyakinan yang memang sengaja tak pernah dicetak)`() {
        val fieldDicetak = listOf(
            "teraUtama", "teraRanah", "pamormu", "topengDanIsi", "gerakTerbaca", "polaKetertarikanmu",
            "duaTempoKalian", "cerminSilang", "duaKutub", "ambangMengejarmu", "risikoBilaDibiarkan",
            "tandaKauMundur", "latihanDiri", "lakuTujuhHari", "kalimatPemantik", "yangKosongDalamDirimu",
            "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip sinyal", hoshiManuscriptBlock.contains(f))
        }
    }
}
