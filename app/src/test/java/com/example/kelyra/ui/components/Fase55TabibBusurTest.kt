package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 55 (TAHAP XIX) — busur khusus tabib (Zahra): pemulihan hubungan yang terluka.
 * Sama seperti FASE 52-54, membaca berkas sumber sebagai teks dan memeriksa string
 * judul & urutannya, dibatasi ke substring `ZahraResultView`/blok "tabib" saja.
 */
class Fase55TabibBusurTest {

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

    /** Isi `fun ZahraResultView(...) { ... }` saja, dari deklarasinya sampai sebelum AmanziResultView. */
    private val zahraViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun ZahraResultView(body: ZahraBody) {")
        assertTrue("ZahraResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun AmanziResultView(", awal)
        assertTrue("Penanda akhir (AmanziResultView) tidak ditemukan setelah ZahraResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"tabib" -> { ... }` saja, dari situ sampai sebelum blok "pimpinan". */
    private val zahraManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"tabib\" -> {")
        assertTrue("Blok \"tabib\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("\"pimpinan\" -> {", awal)
        assertTrue("Penanda akhir (blok \"pimpinan\") tidak ditemukan setelah blok tabib", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 19 field ZahraBody tetap dirujuk di ZahraResultView -- nol yang hilang diam-diam`() {
        val field19 = listOf(
            "benangKamu", "benangDia", "titikSilang", "bedaIrama", "neracaLuka", "simpulTertua",
            "pantulanKalian", "menenunUlang", "kalimatPenawar", "akarYangSebenarnya", "duaTenun",
            "duaJenisLuka", "bahasaPermintaanMaaf", "tandaPemulihanBertahap", "risikoBilaDibiarkan",
            "tandaKauMundur", "duaKutub", "tingkatKeyakinan", "cerminPertanyaan"
        )
        for (f in field19) {
            assertTrue("Field '$f' tidak lagi dirujuk di ZahraResultView -- kemungkinan hilang saat reorder", zahraViewBlock.contains(f))
        }
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- POTRET KALIAN SAAT INI",
            "BABAK 2 -- DI MANA LUKANYA BERMULA",
            "BABAK 3 -- LUKA SIAPA PUNYA SIAPA",
            "BABAK 4 -- JALAN MENENUN ULANG",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = zahraViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `field kunci ada di babak yang sesuai -- akar & pantulan pindah posisi, refleksi paling akhir`() {
        val babak1 = zahraViewBlock.indexOf("BABAK 1 -- POTRET KALIAN SAAT INI")
        val babak2 = zahraViewBlock.indexOf("BABAK 2 -- DI MANA LUKANYA BERMULA")
        val babak3 = zahraViewBlock.indexOf("BABAK 3 -- LUKA SIAPA PUNYA SIAPA")
        val babak5 = zahraViewBlock.indexOf("BABAK 5 -- REFLEKSI PENUTUP")
        val gambaranHubungan = zahraViewBlock.indexOf("GAMBARAN HUBUNGAN KALIAN")
        val akarSebenarnya = zahraViewBlock.indexOf("AKAR YANG SEBENARNYA")
        // Susulan 2026-09-04 -- lihat catatan sepadan di Fase54SinyalBusurTest: diganti
        // dari mencari literal judul jadi mencari panggilan komponen bersama
        // (deduplikasi perbaikan overlap), posisi di Babak 5 tidak berubah.
        val tingkatKeyakinanJudul = zahraViewBlock.indexOf("ModulTingkatKeyakinan(")

        assertTrue("Gambaran hubungan kalian (eks pantulan) semestinya di Babak 1", gambaranHubungan in babak1 until babak2)
        assertTrue("Akar yang sebenarnya semestinya pindah ke Babak 2 (diagnosis)", akarSebenarnya in babak2 until babak3)
        assertTrue("Tingkat keyakinan semestinya di Babak 5 (paling akhir)", tingkatKeyakinanJudul > babak5)
    }

    // ======================= Judul: 6 dari 19 diganti =======================

    @Test
    fun `judul yang metaforanya sudah mapan (benang, tenun) dipertahankan`() {
        val judulDipertahankan = listOf(
            "BENANG KAMU", "BENANG DIA", "TITIK SILANG GESEKAN", "MENENUN ULANG HUBUNGAN",
            "KALIMAT PENAWAR LUKA", "AKAR YANG SEBENARNYA", "DUA JENIS LUKA",
            "BAHASA PERMINTAAN MAAF", "TANDA PEMULIHAN BERTAHAP", "RISIKO BILA DIBIARKAN",
            "TANDA KALIAN SEDANG MUNDUR"
            // "TINGKAT KEYAKINAN" DIKELUARKAN -- lihat tes khusus di bawah (susulan
            // 2026-09-04, deduplikasi ke ModulTingkatKeyakinan).
        )
        for (j in judulDipertahankan) {
            assertTrue("Judul '$j' semestinya tetap ada (metafora sudah mapan/konsisten di host ini)", zahraViewBlock.contains(j))
        }
    }

    /** Susulan 2026-09-04 — lihat catatan sepadan & alasan lengkap di
     *  Fase54SinyalBusurTest ("tingkat keyakinan sekarang lewat komponen bersama"). */
    @Test
    fun `tingkat keyakinan sekarang lewat komponen bersama, bukan salinan inline`() {
        assertTrue(
            "Panggilan ModulTingkatKeyakinan(body.tingkatKeyakinan) semestinya ada",
            zahraViewBlock.contains("ModulTingkatKeyakinan(body.tingkatKeyakinan)")
        )
        assertTrue(
            "Salinan inline lama semestinya sudah tidak ada di blok host ini",
            "Text(text = item.bagian" !in zahraViewBlock
        )
    }

    @Test
    fun `enam judul yang gagal uji tebak-isi sudah diganti, judul lamanya tidak lagi dipakai sbg judul`() {
        val judulBaru = listOf(
            "SIAPA MERASA LEBIH BANYAK MEMBERI", "POLA LAMA YANG TERUS BERULANG",
            "GAMBARAN HUBUNGAN KALIAN", "POLA JALINAN KALIAN",
            "DUA SISI YANG MUNCUL BERGANTIAN", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulBaru) {
            assertTrue("Judul baru '$j' tidak ditemukan di ZahraResultView", zahraViewBlock.contains(j))
        }

        val awalUi = zahraViewBlock.indexOf("Column(")
        val teksUi = zahraViewBlock.substring(awalUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toSet()
        for (lama in listOf("NERACA LUKA", "SIMPUL TERTUA", "PANTULAN KALIAN BERDUA", "DUA TENUN", "DUA KUTUB", "CERMIN PERTANYAAN")) {
            assertTrue("Judul lama \"$lama\" semestinya sudah diganti", lama !in stringLiteral)
        }
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul yang dipertahankan maupun yang diganti konsisten di ReadingManuscriptFormatter blok tabib`() {
        val judulSinkron = listOf(
            "AKAR YANG SEBENARNYA", "SIAPA MERASA LEBIH BANYAK MEMBERI",
            "POLA LAMA YANG TERUS BERULANG", "GAMBARAN HUBUNGAN KALIAN", "POLA JALINAN KALIAN",
            "DUA SISI YANG MUNCUL BERGANTIAN", "TANDA KALIAN SEDANG MUNDUR", "RISIKO BILA DIBIARKAN",
            "MENENUN ULANG HUBUNGAN", "BAHASA PERMINTAAN MAAF", "TANDA PEMULIHAN BERTAHAP",
            "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak ditemukan di blok tabib ReadingManuscriptFormatter", zahraManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak (kecuali tingkat_keyakinan yang memang sengaja tak pernah dicetak)`() {
        val fieldDicetak = listOf(
            "benangKamu", "benangDia", "titikSilang", "bedaIrama", "neracaLuka", "simpulTertua",
            "pantulanKalian", "menenunUlang", "kalimatPenawar", "akarYangSebenarnya", "duaTenun",
            "duaJenisLuka", "bahasaPermintaanMaaf", "tandaPemulihanBertahap", "risikoBilaDibiarkan",
            "tandaKauMundur", "duaKutub", "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip tabib", zahraManuscriptBlock.contains(f))
        }
    }
}
