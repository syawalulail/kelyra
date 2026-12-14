package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 52 (TAHAP XIX) — busur & judul khusus comblang (Bomi). Compose UI tidak bisa
 * dijalankan di unit test JVM biasa (tidak ada Composer/runtime), jadi -- sama seperti
 * KelyraAIEngine's prompt string yang diuji sebagai teks -- tes ini membaca berkas
 * SUMBER sebagai teks dan memeriksa string judul & urutannya langsung. Ini cakupan tes
 * BARU untuk lapisan UI proyek ini (sebelumnya tak pernah disentuh), dibatasi ke
 * substring `BomiResultView`/blok "comblang" saja supaya tidak bentrok dengan host lain
 * yang memakai helper (`ModulCerminSilang` dkk) dengan nilai default yang SENGAJA
 * tidak diubah untuk host lain.
 */
class Fase52ComblangBusurTest {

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

    /** Isi `fun BomiResultView(...) { ... }` saja, dari deklarasinya sampai sebelum HoshiResultView. */
    private val bomiViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun BomiResultView(body: BomiBody) {")
        assertTrue("BomiResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun HoshiResultView(body: HoshiBody) {", awal)
        assertTrue("Penanda akhir (HoshiResultView) tidak ditemukan setelah BomiResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"comblang" -> { ... }` saja, dari situ sampai sebelum blok "sinyal". */
    private val bomiManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"comblang\" -> {")
        assertTrue("Blok \"comblang\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("\"sinyal\" -> {", awal)
        assertTrue("Penanda akhir (blok \"sinyal\") tidak ditemukan setelah blok comblang", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 21 field BomiBody tetap dirujuk di BomiResultView -- nol yang hilang diam-diam`() {
        val field21 = listOf(
            "panelSatuDariLuar", "panelDuaSisiKamu", "panelTigaSisiDia", "panelEmpatTakTerucap",
            "iramaHarian", "petaDuaSumbu", "neracaKuasa", "neracaMemberi", "duaKutub",
            "tandaKauMundur", "risikoBilaDibiarkan", "cerminSilang", "kunciPenakluk",
            "pantanganMaut", "lakuMerajut", "tanggaLatihan", "bahasaKasih",
            "pertumbuhanBersama", "corakBenangJodoh", "tingkatKeyakinan", "cerminPertanyaan"
        )
        for (f in field21) {
            assertTrue("Field '$f' tidak lagi dirujuk di BomiResultView -- kemungkinan hilang saat reorder", bomiViewBlock.contains(f))
        }
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- CITRA DI LUAR",
            "BABAK 2 -- SISI ASLI KALIAN BERDUA",
            "BABAK 3 -- TITIK GESEK",
            "BABAK 4 -- JALAN RUKUN & BERTUMBUH",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = bomiViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `field kunci ada di babak yang sesuai -- pantangan sebelum laku rukun, refleksi di paling akhir`() {
        val babak3 = bomiViewBlock.indexOf("BABAK 3 -- TITIK GESEK")
        val babak4 = bomiViewBlock.indexOf("BABAK 4 -- JALAN RUKUN & BERTUMBUH")
        val babak5 = bomiViewBlock.indexOf("BABAK 5 -- REFLEKSI PENUTUP")
        val risiko = bomiViewBlock.indexOf("RISIKO BILA DIBIARKAN")
        val luluh = bomiViewBlock.indexOf("YANG MEMBUATNYA LULUH")
        val tingkatKeyakinanCall = bomiViewBlock.indexOf("ModulTingkatKeyakinan(")

        assertTrue("Risiko bila dibiarkan semestinya di Babak 3", risiko in babak3 until babak4)
        assertTrue("\"Yang membuatnya luluh\" (eks Kunci Penakluk) semestinya di Babak 4", luluh in babak4 until babak5)
        assertTrue("Tingkat keyakinan semestinya di Babak 5 (paling akhir)", tingkatKeyakinanCall > babak5)
    }

    // ======================= Judul baru ada =======================

    @Test
    fun `judul baru yang menggantikan istilah membingungkan sudah terpasang`() {
        val judulBaru = listOf(
            "YANG TERLIHAT, YANG SEBENARNYA", "YANG BELUM TERUCAP", "BEDA KECEPATAN SEHARI-HARI",
            "BEDA ARAH & PRIORITAS", "DUA SISI YANG MUNCUL BERGANTIAN", "TANDA KALIAN MULAI MENJAUH",
            "MENEMUKAN JALAN TENGAH", "YANG MEMBUATNYA LULUH", "YANG SEBAIKNYA DIHINDARI",
            "LANGKAH MERAWAT HUBUNGAN", "POLA JODOH KALIAN", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulBaru) {
            assertTrue("Judul baru '$j' tidak ditemukan di BomiResultView", bomiViewBlock.contains(j))
        }
    }

    @Test
    fun `judul lama yang membingungkan tidak lagi dipakai sebagai judul comblang`() {
        val judulLama = listOf(
            "PANEL SATU", "KUNCI PENAKLUK (DO)", "PANTANGAN MAUT", "PETA DUA SUMBU",
            "\"DUA KUTUB\"", "LAKU MERAJUT IKATAN", "CORAK BENANG JODOH",
            "TANDA KAU SEDANG MUNDUR"
        )
        for (j in judulLama) {
            assertFalse("Judul lama '$j' semestinya sudah diganti tapi masih ada di BomiResultView", bomiViewBlock.contains(j))
        }
    }

    @Test
    fun `tidak ada tabrakan kata 'sumbu' bermakna ganda -- kata itu dihapus dari string judul comblang`() {
        // Dicek HANYA string literal (judul yang sungguh tampil ke pengguna), bukan
        // identifier Kotlin seperti `ModulPetaDuaSumbu(...)` atau `dt.tempoMu` yang
        // wajar mengandung kata itu di nama fungsi/field internal (di luar cakupan
        // fase ini -- lihat temuan M2 di plan doc, itu perkara skema, bukan judul).
        val mulaiUi = bomiViewBlock.indexOf("Column(")
        assertTrue(mulaiUi >= 0)
        val teksUi = bomiViewBlock.substring(mulaiUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toList()
        val bocor = stringLiteral.filter { it.contains("sumbu", ignoreCase = true) }
        assertTrue("String judul berikut masih memakai kata 'sumbu': $bocor", bocor.isEmpty())
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul baru yang sama juga terpasang di ReadingManuscriptFormatter blok comblang`() {
        val judulSinkron = listOf(
            "YANG TERLIHAT, YANG SEBENARNYA", "YANG BELUM TERUCAP", "BEDA KECEPATAN SEHARI-HARI",
            "BEDA ARAH & PRIORITAS", "SIAPA LEBIH BANYAK MEMBERI", "DUA SISI YANG MUNCUL BERGANTIAN",
            "TANDA KALIAN MULAI MENJAUH", "MENEMUKAN JALAN TENGAH", "YANG MEMBUATNYA LULUH",
            "YANG SEBAIKNYA DIHINDARI", "LANGKAH MERAWAT HUBUNGAN", "POLA JODOH KALIAN",
            "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak sinkron di blok comblang ReadingManuscriptFormatter", bomiManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak (kecuali tingkat_keyakinan yang memang sengaja tak pernah dicetak)`() {
        val fieldDicetak = listOf(
            "panelSatuDariLuar", "panelDuaSisiKamu", "panelTigaSisiDia", "panelEmpatTakTerucap",
            "iramaHarian", "petaDuaSumbu", "neracaKuasa", "neracaMemberi", "duaKutub",
            "tandaKauMundur", "risikoBilaDibiarkan", "cerminSilang", "kunciPenakluk",
            "pantanganMaut", "lakuMerajut", "tanggaLatihan", "bahasaKasih",
            "pertumbuhanBersama", "corakBenangJodoh", "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip comblang", bomiManuscriptBlock.contains(f))
        }
        // Penegasan eksplisit: ini keputusan LAMA yang disengaja (lihat komentar tetap di atas
        // fungsi appendCerminPertanyaan di berkas sumber), BUKAN celah baru yang perlu ditambal.
        assertFalse(
            "tingkat_keyakinan semestinya TETAP tidak dicetak manuskrip (keputusan lama disengaja)",
            bomiManuscriptBlock.contains("tingkatKeyakinan")
        )
    }
}
