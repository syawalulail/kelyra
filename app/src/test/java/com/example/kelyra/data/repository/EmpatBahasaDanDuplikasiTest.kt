package com.example.kelyra.data.repository

import com.example.kelyra.data.i18n.KelyraStrings
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.formatFullReadingManuscript
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- dua bug yang ditemukan saat pemilik proyek meminta
 * "pastikan semua bekerja" untuk seluruh pilihan bahasa.
 *
 * BUG 1 -- EMPAT BAHASA, DUA KELUARAN. Aplikasi menawarkan id/en/zh/hi di
 * [KelyraStrings.supportedLanguages], tapi mesin bacaan cuma punya boolean
 * `isId` sehingga instruksi promptnya `if (isId) Indonesia else English`.
 * Pengguna Mandarin/Hindi melihat ANTARMUKA dalam bahasanya tapi menerima
 * NASKAH dalam bahasa Inggris.
 *
 * BUG 2 -- MANUSKRIP MENGULANG DIRINYA. Blok "Fallback standard fields if
 * present" di ReadingManuscriptFormatter tidak punya kondisi apa pun, jadi
 * setelah mencetak 18 seksi body ia mencetak ULANG `think`/`interact`/
 * `strengths`/`actions`. Diukur dari 7 keluaran nyata: `think` dan `interact`
 * adalah salinan verbatim kartu body pada KETUJUH host. Layar konsultasi tidak
 * kena (di sana keempatnya sudah di cabang `else`), yang bocor cuma manuskrip --
 * dan manuskrip itulah yang dibagikan keluar.
 */
class EmpatBahasaDanDuplikasiTest {

    private fun dukun(id: String, host: String, butuhTarget: Boolean = false) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = butuhTarget
    )

    // ===================== BUG 1: empat bahasa =====================

    @Test
    fun `keempat bahasa yang ditawarkan aplikasi punya instruksi keluaran sendiri`() {
        val kode = KelyraStrings.supportedLanguages.map { it.code }
        assertEquals("Daftar bahasa berubah -- tes ini perlu disesuaikan", listOf("id", "en", "zh", "hi"), kode)
        val nama = kode.map { KelyraAIEngine.namaBahasaKeluaran(it) }
        assertEquals(
            "Ada bahasa yang memetakan ke instruksi yang sama -- itulah bug aslinya: " +
                "zh dan hi diam-diam ikut jatuh ke English",
            4, nama.distinct().size
        )
    }

    @Test
    fun `mandarin dan hindi tidak lagi diarahkan menulis bahasa Inggris`() {
        val zh = KelyraAIEngine.namaBahasaKeluaran("zh")
        val hi = KelyraAIEngine.namaBahasaKeluaran("hi")
        assertTrue("Instruksi zh tidak menyebut Mandarin: $zh", zh.contains("Mandarin"))
        assertTrue("Instruksi hi tidak menyebut Hindi: $hi", hi.contains("Hindi"))
        listOf(zh, hi).forEach {
            assertFalse("Masih memakai instruksi bawaan Inggris: $it", it.contains("English Mystical Oracle"))
        }
    }

    @Test
    fun `bahasa tak dikenal jatuh ke Inggris, bukan ke Indonesia`() {
        // Bawaan lama `else -> English` dipertahankan: pengguna yang bahasanya belum
        // didukung lebih tertolong oleh Inggris daripada oleh Indonesia.
        assertEquals("English Mystical Oracle", KelyraAIEngine.namaBahasaKeluaran("de"))
        assertEquals("English Mystical Oracle", KelyraAIEngine.namaBahasaKeluaran(""))
    }

    @Test
    fun `prompt bacaan benar-benar berubah mengikuti bahasa, bukan cuma resolvernya`() {
        val d = dukun("cermin", "Mbah Aruna")
        val hasil = listOf("id", "en", "zh", "hi").associateWith {
            KelyraAIEngine.buildSystemPromptForDukun(d, isId = it == "id", bahasa = it)
        }
        assertEquals(
            "Empat bahasa menghasilkan prompt yang tidak seluruhnya berbeda",
            4, hasil.values.distinct().size
        )
        assertTrue(hasil["zh"]!!.contains("Mandarin"))
        assertTrue(hasil["hi"]!!.contains("Hindi"))
        assertFalse("Prompt zh masih menyuruh menulis Inggris", hasil["zh"]!!.contains("English Mystical Oracle"))
    }

    @Test
    fun `prompt obrolan lanjutan ikut sadar bahasa`() {
        val d = dukun("cermin", "Mbah Aruna")
        val zh = KelyraAIEngine.buildSystemPromptForChat(d, isId = false, bahasa = "zh")
        assertTrue("Obrolan lanjutan masih Inggris untuk pengguna Mandarin", zh.contains("Mandarin"))
    }

    @Test
    fun `pemanggil produksi meneruskan language, bukan cuma isId`() {
        // Tanpa ini resolver-nya benar tapi tak pernah menerima bahasa sungguhan --
        // persis pola bug yang sedang diperbaiki.
        val s = java.io.File("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
            .let { if (it.exists()) it else java.io.File("app/" + it.path) }.readText()
        assertTrue(
            "generateReadingAsync tidak meneruskan language ke prompt",
            s.contains("buildSystemPromptForDukun(dukun, isId, language)")
        )
        assertTrue(
            "jalur obrolan tidak meneruskan language ke prompt",
            s.contains("buildSystemPromptForChat(dukun, isId, language)")
        )
    }

    // ===================== BUG 2: manuskrip mengulang =====================

    @Test
    fun `manuskrip tidak mencetak ulang think dan interact saat body terstruktur ada`() {
        val d = dukun("cermin", "Mbah Aruna")
        val hasil = KelyraAIEngine.generateReading(d, "1992-04-23", "", "perempuan", "", "id", "")
        assertTrue("Prasyarat tes: fallback cermin harus punya arunaBody", hasil.arunaBody != null)

        val naskah = formatFullReadingManuscript(d, hasil, "1992-04-23", "", "perempuan")
        listOf("PETA PIKIRAN & LOGIKA", "DINAMIKA INTERAKSI", "POTENSI & KARUNIA", "ARAH LANGKAH")
            .forEach {
                assertFalse(
                    "Manuskrip masih mencetak blok legacy '$it' padahal body terstruktur sudah dicetak " +
                        "-- isinya salinan verbatim kartu body di atasnya",
                    naskah.contains(it)
                )
            }
    }

    // ===================== BUG 3: cache naskah lintas-bahasa =====================

    @Test
    fun `kunci cache naskah memisahkan bahasa -- naskah Indonesia tak boleh tersaji ke pembaca Inggris`() {
        // Lapis 2 menyimpan NASKAH UTUH. Sebelum perbaikan kuncinya cuma
        // dukunId_tanggal_gender, jadi pembaca Inggris dengan tanggal & gender
        // yang sama mendapat HIT lalu membaca naskah Indonesia milik orang lain.
        val kunci = listOf("id", "en", "zh", "hi")
            .map { KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Perempuan", it) }
        assertEquals(
            "Ada dua bahasa berbagi kunci cache yang sama -- itulah bocornya: $kunci",
            4, kunci.distinct().size
        )
    }

    @Test
    fun `varian penulisan kode bahasa yang sama tidak memecah cache`() {
        val a = KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Perempuan", "id")
        listOf("ID", "id-ID", "in_ID".take(2)).forEach {
            assertEquals("Varian '$it' membuat entri cache terpisah", a,
                KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Perempuan", it))
        }
    }

    @Test
    fun `bahasa tak dikenal berbagi ember dengan Inggris, sama seperti keluarannya`() {
        // Partisi cache WAJIB mengikuti partisi keluaran. Bahasa asing menghasilkan
        // naskah Inggris, jadi ia harus memakai entri yang sama -- kalau tidak, tiap
        // kode asing menumpuk entri baru berisi teks yang persis sama.
        assertEquals(
            KelyraAIEngine.namaBahasaKeluaran("de"), KelyraAIEngine.namaBahasaKeluaran("en")
        )
        assertEquals(
            KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Perempuan", "en"),
            KelyraAIEngine.kunciCacheNaskah("cermin", "1992-04-23", "Perempuan", "de")
        )
    }

    @Test
    fun `cache data sekunder sengaja TIDAK berbahasa -- dan itu benar`() {
        // Asimetri yang disengaja, dicatat supaya tidak "diperbaiki" keliru nanti:
        // callTahap2Analysis tidak menerima maupun memakai bahasa sama sekali, jadi
        // keluarannya identik lintas bahasa dan menambahkannya ke kunci hanya akan
        // melipatgandakan entri tanpa guna.
        val s = java.io.File("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
            .let { if (it.exists()) it else java.io.File("app/" + it.path) }.readText()
        val tandaTangan = s.substringAfter("private suspend fun callTahap2Analysis(").substringBefore("): String")
        assertFalse("Tahap 2 kini menerima bahasa -- kunci Lapis 1 harus ikut diperbarui",
            tandaTangan.contains("language") || tandaTangan.contains("isId"))
    }

    @Test
    fun `bacaan lama tanpa body terstruktur TETAP mendapat blok legacy`() {
        // Jaring pengaman: gating di atas tidak boleh mengosongkan bacaan lama di DB
        // yang memang cuma punya field legacy.
        val d = dukun("cermin", "Mbah Aruna")
        val asli = KelyraAIEngine.generateReading(d, "1992-04-23", "", "perempuan", "", "id", "")
        val tanpaBody = asli.copy(
            arunaBody = null, bomiBody = null, hoshiBody = null, zahraBody = null,
            amanziBody = null, siriusBody = null, lianBody = null,
            think = "Isi peta pikiran lama.", interact = "Isi dinamika interaksi lama."
        )
        val naskah = formatFullReadingManuscript(d, tanpaBody, "1992-04-23", "", "perempuan")
        assertTrue("Bacaan lama kehilangan think", naskah.contains("Isi peta pikiran lama."))
        assertTrue("Bacaan lama kehilangan interact", naskah.contains("Isi dinamika interaksi lama."))
    }
}
