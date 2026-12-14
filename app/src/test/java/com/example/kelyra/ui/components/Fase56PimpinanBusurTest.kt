package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 56 (TAHAP XIX) — busur khusus pimpinan (Amanzi): kepemimpinan & pola berulang
 * dengan atasan. Sama seperti FASE 52-55, membaca berkas sumber sebagai teks dan
 * memeriksa string judul & urutannya, dibatasi ke substring `AmanziResultView`/blok
 * "pimpinan" saja.
 */
class Fase56PimpinanBusurTest {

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

    /** Isi `fun AmanziResultView(...) { ... }` saja, dari deklarasinya sampai sebelum SiriusResultView. */
    private val amanziViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun AmanziResultView(body: AmanziBody) {")
        assertTrue("AmanziResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun SiriusResultView(", awal)
        assertTrue("Penanda akhir (SiriusResultView) tidak ditemukan setelah AmanziResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"pimpinan" -> { ... }` saja, dari situ sampai sebelum blok "saudagar". */
    private val amanziManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"pimpinan\" -> {")
        assertTrue("Blok \"pimpinan\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("\"saudagar\" -> {", awal)
        assertTrue("Penanda akhir (blok \"saudagar\") tidak ditemukan setelah blok pimpinan", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 18 field AmanziBody tetap dirujuk di AmanziResultView -- nol yang hilang diam-diam`() {
        val field18 = listOf(
            "posisimuSekarang", "rasiSangPemimpin", "arahAngin", "pusaranYangBerulang",
            "arahYangBenar", "karangTersembunyi", "batasDagumu", "naskahSatuHalaman",
            "kenapaSelaluBegini", "kemampuanYangPerluKauBangun", "dirimuDilihatDariAtas",
            "petaDuaSumbu", "cerminSilang", "tanggaLatihan", "tandaKauMundur", "empatLensa",
            "tingkatKeyakinan", "cerminPertanyaan"
        )
        for (f in field18) {
            assertTrue("Field '$f' tidak lagi dirujuk di AmanziResultView -- kemungkinan hilang saat reorder", amanziViewBlock.contains(f))
        }
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- BAGAIMANA KAU DILIHAT",
            "BABAK 2 -- MENGENAL SANG PEMIMPIN",
            "BABAK 3 -- POLA YANG TERUS BERULANG",
            "BABAK 4 -- ARAH YANG BENAR",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = amanziViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `posisimu dan rasi atasan tidak lagi berdampingan -- terpisah ke babak berbeda`() {
        val babak1 = amanziViewBlock.indexOf("BABAK 1 -- BAGAIMANA KAU DILIHAT")
        val babak2 = amanziViewBlock.indexOf("BABAK 2 -- MENGENAL SANG PEMIMPIN")
        val babak3 = amanziViewBlock.indexOf("BABAK 3 -- POLA YANG TERUS BERULANG")
        val babak5 = amanziViewBlock.indexOf("BABAK 5 -- REFLEKSI PENUTUP")
        val posisimu = amanziViewBlock.indexOf("\"POSISIMU\"")
        val rasiAtasan = amanziViewBlock.indexOf("RASI ATASAN")
        val naskahJudul = amanziViewBlock.indexOf("NASKAH 1 HALAMAN SIAP PAKAI")

        assertTrue("Posisimu semestinya di Babak 1", posisimu in babak1 until babak2)
        assertTrue("Rasi Atasan semestinya pindah ke Babak 2 (bukan lagi berdampingan dengan Posisimu)", rasiAtasan in babak2 until babak3)
        assertTrue("Naskah 1 halaman semestinya di Babak 4 (paling akhir sebelum refleksi)", naskahJudul < babak5)
    }

    // ======================= Judul: 8 dari 18 diganti =======================

    @Test
    fun `judul yang sudah lugas dipertahankan`() {
        // "TINGKAT KEYAKINAN" sengaja TIDAK dicek di sini -- dipanggil lewat
        // ModulTingkatKeyakinan(body.tingkatKeyakinan) tanpa judul eksplisit, jadi
        // literal stringnya cuma ada di deklarasi default parameter fungsi bersama itu
        // (di luar substring amanziViewBlock), bukan di call site. Perilaku render tetap
        // benar (default-nya persis "TINGKAT KEYAKINAN"); ini batas teknik baca-teks tes.
        val judulDipertahankan = listOf(
            "POSISIMU", "RASI ATASAN", "NASKAH 1 HALAMAN SIAP PAKAI", "KENAPA SELALU BEGINI",
            "KEMAMPUAN YANG PERLU KAU BANGUN", "DIRIMU DILIHAT DARI ATAS",
            "TANDA KAU SEDANG MUNDUR"
        )
        for (j in judulDipertahankan) {
            assertTrue("Judul '$j' semestinya tetap ada (sudah cukup jelas sejak awal)", amanziViewBlock.contains(j))
        }
    }

    @Test
    fun `delapan judul metafora alam yang gagal uji tebak-isi sudah diganti`() {
        val judulBaru = listOf(
            "YANG DITAKUTKAN PEMIMPINMU", "POLA YANG TERUS BERULANG", "JEBAKAN TERSEMBUNYI",
            "BATAS TOLERANSIMU", "BEDA ARAH & PRIORITAS", "MENEMUKAN JALAN TENGAH",
            "SIASAT YANG MEMPAN", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulBaru) {
            assertTrue("Judul baru '$j' tidak ditemukan di AmanziResultView", amanziViewBlock.contains(j))
        }

        val awalUi = amanziViewBlock.indexOf("Column(")
        val teksUi = amanziViewBlock.substring(awalUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toSet()
        for (lama in listOf("ARAH ANGIN SANG PEMIMPIN", "PUSARAN YANG BERULANG", "BATAS DAGUMU", "PETA DUA SUMBU", "SIASAT DIPLOMASI KEKUASAAN", "CERMIN PERTANYAAN")) {
            assertTrue("Judul lama \"$lama\" semestinya sudah diganti", lama !in stringLiteral)
        }
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul yang dipertahankan maupun yang diganti konsisten di ReadingManuscriptFormatter blok pimpinan`() {
        val judulSinkron = listOf(
            "POSISIMU", "DIRIMU DILIHAT DARI ATAS", "RASI ATASAN", "YANG DITAKUTKAN PEMIMPINMU",
            "POLA YANG TERUS BERULANG", "KENAPA SELALU BEGINI", "JEBAKAN TERSEMBUNYI",
            "BATAS TOLERANSIMU", "BEDA ARAH & PRIORITAS", "MENEMUKAN JALAN TENGAH",
            "TANDA KAU SEDANG MUNDUR", "SIASAT YANG MEMPAN", "KEMAMPUAN YANG PERLU KAU BANGUN",
            "NASKAH SATU HALAMAN", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak ditemukan di blok pimpinan ReadingManuscriptFormatter", amanziManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak (kecuali tingkat_keyakinan yang memang sengaja tak pernah dicetak)`() {
        val fieldDicetak = listOf(
            "posisimuSekarang", "rasiSangPemimpin", "arahAngin", "pusaranYangBerulang",
            "arahYangBenar", "karangTersembunyi", "batasDagumu", "naskahSatuHalaman",
            "kenapaSelaluBegini", "kemampuanYangPerluKauBangun", "dirimuDilihatDariAtas",
            "petaDuaSumbu", "cerminSilang", "tanggaLatihan", "tandaKauMundur", "empatLensa",
            "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip pimpinan", amanziManuscriptBlock.contains(f))
        }
    }
}
