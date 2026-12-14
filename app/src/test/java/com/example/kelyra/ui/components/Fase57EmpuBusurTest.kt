package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 57 (TAHAP XIX) — busur khusus empu (Lian): kesiapan kongsi/bisnis. Sama
 * seperti FASE 52-56, membaca berkas sumber sebagai teks dan memeriksa string judul
 * & urutannya, dibatasi ke substring `LianResultView`/blok "empu" saja.
 */
class Fase57EmpuBusurTest {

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

    /** Isi `fun LianResultView(...) { ... }` saja, dari deklarasinya sampai sebelum Stage3KartuBagikanCard. */
    private val lianViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun LianResultView(body: LianBody) {")
        assertTrue("LianResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun Stage3KartuBagikanCard(", awal)
        assertTrue("Penanda akhir (Stage3KartuBagikanCard) tidak ditemukan setelah LianResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"empu" -> { ... }` saja, sampai penutup `when` (baris "// Fallback standard fields"). */
    private val lianManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"empu\" -> {")
        assertTrue("Blok \"empu\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("// Fallback standard fields", awal)
        assertTrue("Penanda akhir (Fallback standard fields) tidak ditemukan setelah blok empu", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 20 field LianBody tetap dirujuk di LianResultView -- nol yang hilang diam-diam`() {
        val field20 = listOf(
            "mode", "kesanPertamaVsKenyataan", "kolomMenguatkan", "kolomMembebani", "bedaIramaKerja",
            "pusaranKongsi", "garisBawah", "intisariDia", "lakukan", "hindari", "naskahSiapPakai",
            "neracaKontribusi", "tandaAwalRetak", "klausulYangPerluDitulis", "petaDuaSumbu",
            "risikoBilaDibiarkan", "cerminSilang", "empatLensa", "tingkatKeyakinan", "cerminPertanyaan"
        )
        for (f in field20) {
            assertTrue("Field '$f' tidak lagi dirujuk di LianResultView -- kemungkinan hilang saat reorder", lianViewBlock.contains(f))
        }
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- KECOCOKAN AWAL",
            "BABAK 2 -- NERACA KONGSI",
            "BABAK 3 -- TITIK RAWAN",
            "BABAK 4 -- KLAUSUL & LANGKAH",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = lianViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `field kunci ada di babak yang sesuai -- intisari & neraca pindah ke Babak 2, garis bawah menutup Babak 3`() {
        val babak1 = lianViewBlock.indexOf("BABAK 1 -- KECOCOKAN AWAL")
        val babak2 = lianViewBlock.indexOf("BABAK 2 -- NERACA KONGSI")
        val babak3 = lianViewBlock.indexOf("BABAK 3 -- TITIK RAWAN")
        val babak4 = lianViewBlock.indexOf("BABAK 4 -- KLAUSUL & LANGKAH")
        val intisari = lianViewBlock.indexOf("INTISARI KARAKTER DIA")
        val garisBawahJudul = lianViewBlock.indexOf("GARIS BAWAH KELAYAKAN KONGSI")
        val naskahSiapPakaiCall = lianViewBlock.indexOf("body.naskahSiapPakai?.let")

        assertTrue("Intisari karakter dia semestinya pindah ke Babak 2", intisari in babak2 until babak3)
        assertTrue("Garis bawah semestinya menutup Babak 3 (bukan lagi di Babak 2)", garisBawahJudul in babak3 until babak4)
        assertTrue("Naskah siap pakai semestinya di Babak 4", naskahSiapPakaiCall > babak4)
    }

    // ======================= Judul: 6 dari 20 diganti =======================

    @Test
    fun `judul yang sudah lugas (bahasa bisnis) dipertahankan`() {
        val judulDipertahankan = listOf(
            "RAGAM PERSEKUTUAN", "POS MENGUATKAN", "POS MEMBEBANI", "GARIS BAWAH KELAYAKAN KONGSI",
            "BEDA IRAMA KERJA", "INTISARI KARAKTER DIA", "YANG SEBAIKNYA KAU LAKUKAN",
            "YANG SEBAIKNYA KAU HINDARI", "TANDA AWAL RETAK", "KLAUSUL YANG PERLU DITULIS",
            "RISIKO BILA DIBIARKAN"
        )
        for (j in judulDipertahankan) {
            assertTrue("Judul '$j' semestinya tetap ada (sudah cukup jelas sejak awal)", lianViewBlock.contains(j))
        }
    }

    @Test
    fun `enam judul yang diganti sudah terpasang -- termasuk perbaikan kebocoran nama host sendiri`() {
        val judulBaru = listOf(
            "KESAN AWAL VS KENYATAAN", "POLA KONGSI YANG BERULANG",
            "SIAPA MERASA LEBIH BANYAK BERKONTRIBUSI", "BEDA ARAH & PRIORITAS",
            "MENEMUKAN JALAN TENGAH", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulBaru) {
            assertTrue("Judul baru '$j' tidak ditemukan di LianResultView", lianViewBlock.contains(j))
        }

        val awalUi = lianViewBlock.indexOf("Column(")
        val teksUi = lianViewBlock.substring(awalUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toSet()
        // Kebocoran nama host sendiri ke judul -- pola yang sama seperti "PANEL SATU" di comblang.
        assertTrue("Judul lama yang menyebut nama host sendiri (\"MASTER LIAN\") semestinya sudah dihapus", stringLiteral.none { it.contains("MASTER LIAN") })
        for (lama in listOf("PUSARAN KONGSI YANG BERULANG", "NERACA KONTRIBUSI", "PETA DUA SUMBU", "CERMIN PERTANYAAN")) {
            assertTrue("Judul lama \"$lama\" semestinya sudah diganti", lama !in stringLiteral)
        }
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul yang dipertahankan maupun yang diganti konsisten di ReadingManuscriptFormatter blok empu`() {
        val judulSinkron = listOf(
            "KESAN AWAL VS KENYATAAN", "INTISARI KARAKTER", "SIAPA MERASA LEBIH BANYAK BERKONTRIBUSI",
            "POLA KONGSI YANG BERULANG", "TANDA AWAL RETAK", "BEDA ARAH & PRIORITAS",
            "MENEMUKAN JALAN TENGAH", "RISIKO BILA DIBIARKAN", "GARIS BAWAH", "KLAUSUL YANG PERLU DITULIS",
            "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak ditemukan di blok empu ReadingManuscriptFormatter", lianManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak`() {
        val fieldDicetak = listOf(
            "kesanPertamaVsKenyataan", "kolomMenguatkan", "kolomMembebani", "bedaIramaKerja",
            "pusaranKongsi", "garisBawah", "intisariDia", "lakukan", "hindari", "naskahSiapPakai",
            "neracaKontribusi", "tandaAwalRetak", "klausulYangPerluDitulis", "petaDuaSumbu",
            "risikoBilaDibiarkan", "cerminSilang", "empatLensa", "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip empu", lianManuscriptBlock.contains(f))
        }
    }
}
