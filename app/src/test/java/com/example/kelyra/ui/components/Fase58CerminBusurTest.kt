package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 58 (TAHAP XIX) — busur khusus cermin (Aruna): introspeksi diri. Sama seperti
 * FASE 52-57, membaca berkas sumber sebagai teks dan memeriksa string judul &
 * urutannya, dibatasi ke substring `ArunaResultView`/blok "cermin" saja.
 *
 * Ini fase TERAKHIR dari TAHAP XIX (7/7 host). dugaan_asal WAJIB tetap eksklusif
 * cermin -- tes ini TIDAK menduplikasi pemeriksaan itu (sudah ada
 * DugaanAsalEksklusifCerminTest.kt yang memindai lapisan prompt di ke-7 host), tapi
 * memastikan field-nya tetap ada & tidak hilang di lapisan UI host ini sendiri.
 */
class Fase58CerminBusurTest {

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

    /** Isi `fun ArunaResultView(...) { ... }` saja, dari deklarasinya sampai sebelum BomiResultView. */
    private val arunaViewBlock: String by lazy {
        val awal = viewsSource.indexOf("fun ArunaResultView(body: ArunaBody) {")
        assertTrue("ArunaResultView tidak ditemukan di Stage3HostResultViews.kt", awal >= 0)
        val akhir = viewsSource.indexOf("fun BomiResultView(", awal)
        assertTrue("Penanda akhir (BomiResultView) tidak ditemukan setelah ArunaResultView", akhir > awal)
        viewsSource.substring(awal, akhir)
    }

    /** Isi blok `"cermin" -> { ... }` saja, dari situ sampai sebelum blok "sinyal". */
    private val arunaManuscriptBlock: String by lazy {
        val awal = manuscriptSource.indexOf("\"cermin\" -> {")
        assertTrue("Blok \"cermin\" tidak ditemukan di ReadingManuscriptFormatter.kt", awal >= 0)
        val akhir = manuscriptSource.indexOf("\"sinyal\" -> {", awal)
        assertTrue("Penanda akhir (blok \"sinyal\") tidak ditemukan setelah blok cermin", akhir > awal)
        manuscriptSource.substring(awal, akhir)
    }

    // ======================= Kelengkapan field (langkah 0 wajib) =======================

    @Test
    fun `seluruh 21 field ArunaBody tetap dirujuk di ArunaResultView -- nol yang hilang diam-diam`() {
        val field21 = listOf(
            "tigaRetak", "lapisPermukaan", "lapisTengah", "lapisKarya", "lapisDasar", "pantulanUtuh",
            "lakuFajar", "ambangNego", "duaKutub", "yangKosongDalamDirimu", "empatLensa",
            "risikoBilaDibiarkan", "tanggaLatihan", "tandaKauMundur", "tingkatKeyakinan",
            "cerminPertanyaan", "watakKesehariaan", "sifatYangDisimpan", "caraKauMeletup",
            "nasihatMeletup", "dugaanAsal"
        )
        for (f in field21) {
            assertTrue("Field '$f' tidak lagi dirujuk di ArunaResultView -- kemungkinan hilang saat reorder", arunaViewBlock.contains(f))
        }
    }

    @Test
    fun `dugaan_asal tetap ada dengan logika bentuk pencegahan-vs-rumah utuh`() {
        assertTrue(arunaViewBlock.contains("body.dugaanAsal?.let"))
        assertTrue(arunaViewBlock.contains("d.bentukPencegahan"))
        assertTrue(arunaViewBlock.contains("d.rumah"))
        assertTrue(arunaManuscriptBlock.contains("b.dugaanAsal?.let"))
        assertTrue(arunaManuscriptBlock.contains("pencegahan"))
    }

    // ======================= Urutan busur (5 babak) =======================

    @Test
    fun `lima penanda babak ada dan berurutan menaik`() {
        val penanda = listOf(
            "BABAK 1 -- KILAS CERMIN",
            "BABAK 2 -- WATAK KESEHARIAN & DUGAAN ASAL",
            "BABAK 3 -- LAPISAN LEBIH DALAM",
            "BABAK 4 -- LAKU & LANGKAH",
            "BABAK 5 -- REFLEKSI PENUTUP"
        )
        val indeks = penanda.map { p ->
            val i = arunaViewBlock.indexOf(p)
            assertTrue("Penanda babak '$p' tidak ditemukan", i >= 0)
            i
        }
        assertEquals("Urutan babak tidak menaik: $indeks", indeks, indeks.sorted())
    }

    @Test
    fun `field kunci ada di babak yang sesuai -- dugaan asal menutup Babak 2, pantulan utuh menutup Babak 3`() {
        val babak1 = arunaViewBlock.indexOf("BABAK 1 -- KILAS CERMIN")
        val babak2 = arunaViewBlock.indexOf("BABAK 2 -- WATAK KESEHARIAN & DUGAAN ASAL")
        val babak3 = arunaViewBlock.indexOf("BABAK 3 -- LAPISAN LEBIH DALAM")
        val babak4 = arunaViewBlock.indexOf("BABAK 4 -- LAKU & LANGKAH")
        val babak5 = arunaViewBlock.indexOf("BABAK 5 -- REFLEKSI PENUTUP")
        val tigaRetakCall = arunaViewBlock.indexOf("body.tigaRetak.isNotEmpty()")
        val dugaanAsalCall = arunaViewBlock.indexOf("body.dugaanAsal?.let")
        val lapisTengahCall = arunaViewBlock.indexOf("body.lapisTengah?.let")
        val pantulanUtuhCall = arunaViewBlock.lastIndexOf("body.pantulanUtuh.isNotBlank()")
        val lakuFajarCall = arunaViewBlock.indexOf("body.lakuFajar.isNotEmpty()")

        assertTrue("Tiga retak semestinya membuka Babak 1", tigaRetakCall in babak1 until babak2)
        assertTrue("Dugaan asal semestinya menutup Babak 2 (posisi tidak berubah dari urutan makro lama)", dugaanAsalCall in babak2 until babak3)
        assertTrue("Lapis tengah semestinya membuka Babak 3", lapisTengahCall in babak3 until babak4)
        assertTrue("Pantulan utuh semestinya menutup Babak 3 (dipindah dari posisi penutup lama)", pantulanUtuhCall in babak3 until babak4)
        assertTrue("Laku fajar semestinya membuka Babak 4", lakuFajarCall in babak4 until babak5)
    }

    // ======================= Judul: cuma 1 dari 21 diganti =======================

    @Test
    fun `hampir seluruh judul dipertahankan -- host ini paling sedikit butuh perbaikan dari 7 host`() {
        val judulDipertahankan = listOf(
            "WATAK KESEHARIAN", "SIFAT YANG DISIMPAN", "CARA KAU MELETUP", "NASIHAT MELETUP",
            "DUGAAN ASAL", "TIGA KERETAKAN BATIN", "LAPIS PERMUKAAN", "LAPIS TENGAH",
            "LAPIS KARYA & PINTU REZEKI", "LAPIS DASAR (SIMPUL UTAMA)", "AMBANG NEGOSIASI",
            "DUA KUTUB DALAM DIRIMU", "RISIKO BILA DIBIARKAN", "TANGGA LATIHAN",
            "TANDA KAU SEDANG MUNDUR", "PANTULAN UTUH KARAKTER"
            // "LAKU FAJAR & PELEPASAN SIMPUL" DIKELUARKAN dari daftar ini -- lihat tes
            // `judul kedua yang diganti` di bawah, BUKAN dihapus diam-diam.
        )
        for (j in judulDipertahankan) {
            assertTrue("Judul '$j' semestinya tetap ada (host paling matang, sedikit yang perlu diganti)", arunaViewBlock.contains(j))
        }
    }

    @Test
    fun `satu-satunya judul yang diganti -- cermin pertanyaan -- konsisten dengan ke-6 host lain`() {
        assertTrue(arunaViewBlock.contains("PERTANYAAN UNTUK DIRENUNGKAN"))
        val awalUi = arunaViewBlock.indexOf("Column(")
        val teksUi = arunaViewBlock.substring(awalUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toSet()
        assertTrue("\"CERMIN PERTANYAAN\" semestinya sudah diganti", "CERMIN PERTANYAAN" !in stringLiteral)
    }

    /**
     * Susulan 2026-09-04 — BUG NYATA dilaporkan pemilik proyek dari device sungguhan:
     * "terjadi overlap di hasil aruna part laku fajar dan pelepasan simpul. hapus kata
     * laku fajar dari part ini. cukup pelepas simpul." Judul kartu ini SENGAJA hiasan
     * (isinya cuma body.lakuFajar, tidak ada field "pelepasan_simpul" terpisah di
     * ArunaBody) -- dipangkas dari "LAKU FAJAR & PELEPASAN SIMPUL" jadi "PELEPASAN
     * SIMPUL" saja, atas permintaan eksplisit. Ini judul KEDUA yang diganti di host ini
     * (sebelumnya cuma 1: cermin_pertanyaan) -- dicatat di sini, bukan diam-diam
     * menghapus baris dari tes di atas.
     */
    @Test
    fun `judul kedua yang diganti -- laku fajar dipangkas jadi pelepasan simpul saja`() {
        assertTrue(
            "\"PELEPASAN SIMPUL\" (judul baru) semestinya ada",
            arunaViewBlock.contains("\"PELEPASAN SIMPUL\"")
        )
        val awalUi = arunaViewBlock.indexOf("Column(")
        val teksUi = arunaViewBlock.substring(awalUi)
        val stringLiteral = Regex("\"([^\"]*)\"").findAll(teksUi).map { it.groupValues[1] }.toSet()
        assertTrue(
            "\"LAKU FAJAR & PELEPASAN SIMPUL\" (judul lama, UI saja) semestinya sudah diganti -- " +
                "TIDAK berlaku untuk ReadingManuscriptFormatter, yang sengaja tetap memakai " +
                "\"LAKU FAJAR (PANDUAN PRAKTIK)\" sendiri (lihat tes sinkronisasi manuskrip di bawah)",
            "LAKU FAJAR & PELEPASAN SIMPUL" !in stringLiteral
        )
    }

    // ======================= Sinkron dengan ReadingManuscriptFormatter =======================

    @Test
    fun `judul yang dipertahankan maupun yang diganti konsisten di ReadingManuscriptFormatter blok cermin`() {
        val judulSinkron = listOf(
            "TIGA RETAK CERMIN", "LAPIS PERMUKAAN", "WATAK KESEHARIAN", "SIFAT YANG DISIMPAN",
            "CARA KAU MELETUP", "NASIHAT MELETUP", "DUGAAN ASAL", "LAPIS TENGAH",
            "LAPIS KARYA & REZEKI", "LAPIS DASAR (SIMPUL BATIN)", "DUA KUTUB DALAM DIRIMU",
            "AMBANG NEGOSIASI", "RISIKO BILA DIBIARKAN", "TANDA KAU SEDANG MUNDUR",
            "PANTULAN UTUH", "LAKU FAJAR", "TANGGA LATIHAN", "PERTANYAAN UNTUK DIRENUNGKAN"
        )
        for (j in judulSinkron) {
            assertTrue("Judul '$j' tidak ditemukan di blok cermin ReadingManuscriptFormatter", arunaManuscriptBlock.contains(j))
        }
    }

    @Test
    fun `seluruh field yang tercetak di manuskrip lama tetap tercetak (kecuali tingkat_keyakinan yang memang sengaja tak pernah dicetak)`() {
        val fieldDicetak = listOf(
            "tigaRetak", "lapisPermukaan", "watakKesehariaan", "sifatYangDisimpan", "caraKauMeletup",
            "nasihatMeletup", "dugaanAsal", "lapisTengah", "lapisKarya", "lapisDasar", "duaKutub",
            "ambangNego", "risikoBilaDibiarkan", "tandaKauMundur", "pantulanUtuh", "lakuFajar",
            "tanggaLatihan", "yangKosongDalamDirimu", "empatLensa", "cerminPertanyaan"
        )
        for (f in fieldDicetak) {
            assertTrue("Field '$f' tidak lagi dicetak di blok manuskrip cermin", arunaManuscriptBlock.contains(f))
        }
    }
}
