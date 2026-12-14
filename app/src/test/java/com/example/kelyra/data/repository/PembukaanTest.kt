package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.Pembukaan
import com.example.kelyra.data.model.ReadingResult
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- `pembukaan`, pembuka naskah di KETUJUH host.
 *
 * Diminta pemilik proyek sebagai "Pernyataan Barnum" yang dilandasi Data Primer:
 * sapaan langsung, sebut keperluannya menurut host, lalu pernyataan tentang
 * kondisi global dirinya.
 *
 * Ketegangannya nyata dan itulah yang dijaga tes ini: pernyataan Barnum menurut
 * definisinya benar untuk hampir semua orang, sementara keluhan tetap proyek ini
 * justru "terasa generik". Yang menyelesaikannya satu aturan -- pernyataan luas
 * hanya sah bila DIPASANGKAN dengan syarat yang mempersempitnya. Aturan itu mudah
 * sekali luntur saat prompt disunting ulang, jadi dikunci di sini.
 */
class PembukaanTest {

    private val semuaHost = listOf("cermin", "comblang", "sinyal", "tabib", "pimpinan", "saudagar", "empu")

    private fun dukun(id: String) = Dukun(
        dukunId = id, host = id, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = id !in listOf("cermin", "saudagar")
    )

    private fun baca(id: String, lahir: String = "1992-04-23"): ReadingResult =
        KelyraAIEngine.generateReading(dukun(id), lahir, "1995-08-17", "perempuan", "", "id", "")

    private fun pembukaan(r: ReadingResult): Pembukaan? =
        r.arunaBody?.pembukaan ?: r.bomiBody?.pembukaan ?: r.hoshiBody?.pembukaan
            ?: r.zahraBody?.pembukaan ?: r.amanziBody?.pembukaan ?: r.siriusBody?.pembukaan
            ?: r.lianBody?.pembukaan

    private fun sumber(rel: String): String {
        val k = listOf(File(rel), File("app/$rel"), File("../$rel"))
        return (k.firstOrNull { it.exists() } ?: throw AssertionError("tak ada: $rel")).readText()
    }

    // ===================== Terisi =====================

    @Test
    fun `ketujuh host mengisi pembukaan lengkap di jalur luring`() {
        semuaHost.forEach { id ->
            val p = pembukaan(baca(id)) ?: throw AssertionError("'$id': pembukaan null")
            assertTrue("'$id': sapaan kosong", p.sapaan.isNotBlank())
            assertTrue("'$id': keperluanmu kosong", p.keperluanmu.isNotBlank())
            assertEquals("'$id': resonansi harus TEPAT 3 butir", 3, p.resonansi.size)
            p.resonansi.forEachIndexed { i, b ->
                assertTrue("'$id': resonansi[$i] kosong", b.isNotBlank())
                assertTrue(
                    "'$id': resonansi[$i] ${b.split(Regex("\\s+")).size} kata, maks 20",
                    b.trim().split(Regex("\\s+")).size <= 20
                )
            }
        }
    }

    @Test
    fun `sapaan pembukaan tidak mengulang sapa pembuka di envelope`() {
        semuaHost.forEach { id ->
            val r = baca(id)
            val sapaEnvelope = r.envelope?.sapaPembuka?.trim().orEmpty()
            val sapaPembukaan = pembukaan(r)!!.sapaan.trim()
            if (sapaEnvelope.isNotBlank()) {
                assertNotEquals(
                    "'$id': sapaan pembukaan menyalin sapa_pembuka -- pengguna membaca dua sapaan identik",
                    sapaEnvelope, sapaPembukaan
                )
            }
        }
    }

    /**
     * Pembagian tugasnya sengaja: `keperluanmu` menyebut kenapa pembaca datang ke
     * host INI, jadi wajar berbeda PER HOST dan tetap untuk semua pembaca host itu.
     * `sapaan` dan `resonansi` menyapa pembacanya, jadi wajib berbeda PER ORANG --
     * dan justru TIDAK boleh terikat host.
     */
    @Test
    fun `keperluanmu berbeda per host -- ia menyebut kenapa datang ke host ini`() {
        val keperluan = semuaHost.map { pembukaan(baca(it))!!.keperluanmu }
        assertEquals("Ada host yang berbagi keperluan yang sama", semuaHost.size, keperluan.distinct().size)
    }

    @Test
    fun `sapaan dan resonansi TIDAK terkunci pada kalimat tetap -- berubah per pembaca`() {
        // Permintaan eksplisit pemilik proyek: "TIDAK DITULIS DENGAN KALIMAT YG FIXED".
        // Versi pertama memakai hardcode per host, jadi semua pembaca host yang sama
        // membaca pembuka yang sama persis.
        val tanggal = (0 until 24).map { java.time.LocalDate.of(1970, 1, 1).plusDays(53L * it).toString() }
        val sapaan = tanggal.map { pembukaan(baca("cermin", it))!!.sapaan }
        val butir2 = tanggal.map { pembukaan(baca("cermin", it))!!.resonansi[1] }
        val butir3 = tanggal.map { pembukaan(baca("cermin", it))!!.resonansi[2] }
        assertTrue("sapaan cuma ${sapaan.distinct().size} varian dari ${tanggal.size} pembaca", sapaan.distinct().size >= 4)
        assertTrue("resonansi[1] cuma ${butir2.distinct().size} varian", butir2.distinct().size >= 5)
        assertTrue("resonansi[2] cuma ${butir3.distinct().size} varian", butir3.distinct().size >= 5)
    }

    @Test
    fun `sapaan sadar HOST sekaligus sadar PEMBACA -- dua sumbu, bukan satu`() {
        // Versi sebelumnya memakai satu kolam generik lintas host: pembaca tabib yang
        // sedang terluka dan pembaca saudagar yang sedang menghitung margin disapa
        // dengan kalimat yang sama persis. Bervariasi antar-pembaca, tapi buta
        // terhadap keperluan host.
        val perHost = semuaHost.map { pembukaan(baca(it))!! }
        assertEquals(
            "sapaan tidak membedakan host -- pembaca tabib dan saudagar disapa sama",
            semuaHost.size, perHost.map { it.sapaan }.distinct().size
        )
        assertEquals("keperluanmu harus tetap membedakan host", semuaHost.size, perHost.map { it.keperluanmu }.distinct().size)

        // Sumbu kedua: untuk host yang SAMA, sapaan tetap berubah antar pembaca.
        val lintasPembaca = (0 until 20)
            .map { java.time.LocalDate.of(1971, 5, 3).plusDays(97L * it).toString() }
            .map { pembukaan(baca("tabib", it))!!.sapaan }
        assertTrue(
            "sapaan tabib cuma ${lintasPembaca.distinct().size} varian lintas 20 pembaca",
            lintasPembaca.distinct().size >= 4
        )
    }

    @Test
    fun `resonansi berlandas data -- berubah mengikuti tanggal lahir`() {
        // Butir pertama memakai fakta nyata pembaca. Kalau ketiga butirnya statis,
        // "dilandasi Data Primer" tinggal klaim di komentar.
        val a = pembukaan(baca("cermin", "1992-04-23"))!!.resonansi
        val b = pembukaan(baca("cermin", "1965-11-02"))!!.resonansi
        assertNotEquals(
            "Resonansi identik untuk dua tanggal lahir berbeda -- tidak berlandas data sama sekali",
            a, b
        )
    }

    // ===================== Aturan anti-generik =====================

    @Test
    fun `aturan pembukaan diwarisi ketujuh host lewat MASTER_SYSTEM_PROMPT`() {
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        val master = s.substringAfter("const val MASTER_SYSTEM_PROMPT = \"\"\"")
            .substringBefore("const val MASTER_SYSTEM_PROMPT_TAHAP2")
        assertTrue("ATURAN PEMBUKAAN tidak di MASTER_SYSTEM_PROMPT", master.contains("ATURAN PEMBUKAAN"))
    }

    @Test
    fun `aturan syarat-yang-mempersempit tercantum beserta uji lolosnya`() {
        // Inti yang membedakan "terasa dibaca" dari "tebakan yang kebetulan cocok".
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        val blok = s.substringAfter("ATURAN PEMBUKAAN").substringBefore("ATURAN LAKU HARIAN")
        assertTrue("Larangan pernyataan berdiri sendiri hilang", blok.contains("DILARANG BERDIRI SENDIRI"))
        assertTrue("Uji lolos (buang syaratnya, baca ulang) hilang", blok.contains("UJI LOLOSNYA"))
        assertTrue("Larangan mengarang tanpa landasan hilang", blok.contains("KOSONGKAN"))
        assertTrue("Larangan mengulang di bagian bawah hilang", blok.contains("DILARANG MENGULANG"))
    }

    @Test
    fun `skema pembukaan ada di ketujuh blok prompt host`() {
        val s = sumber("src/main/java/com/example/kelyra/data/repository/KelyraAIEngine.kt")
        assertEquals(7, Regex("\"pembukaan\": \\{").findAll(s).count())
    }

    @Test
    fun `dirender di ketujuh layar dan ikut tercetak di manuskrip`() {
        val v = sumber("src/main/java/com/example/kelyra/ui/components/Stage3HostResultViews.kt")
        semuaHost.forEach {
            assertTrue(
                "'$it': PembukaanCard tidak dirender",
                v.contains("PembukaanCard(dukunId = \"$it\", pembukaan = body.pembukaan)")
            )
        }
        // WAJIB di atas penanda Babak 1 -- kalau turun ke bawahnya, ia berhenti jadi pembuka.
        semuaHost.forEach {
            val iPembuka = v.indexOf("PembukaanCard(dukunId = \"$it\"")
            val iBabak1 = v.indexOf("PenandaBabak(dukunId = \"$it\", nomor = 1)")
            assertTrue("'$it': pembukaan tidak berada sebelum Babak 1", iPembuka in 0 until iBabak1)
        }
        val m = sumber("src/main/java/com/example/kelyra/data/model/ReadingManuscriptFormatter.kt")
        assertTrue("Manuskrip tidak mencetak pembukaan", m.contains("appendPembukaan("))
    }

    @Test
    fun `pembukaan bebas istilah metode`() {
        semuaHost.forEach { id ->
            val p = pembukaan(baca(id))!!
            val teks = (listOf(p.sapaan, p.keperluanmu) + p.resonansi).joinToString(" ")
            val bocor = com.example.kelyra.data.safety.SecrecyGuard.istilahBocor(teks)
            assertTrue("'$id': pembukaan membocorkan istilah metode: $bocor", bocor.isEmpty())
        }
    }

    @Test
    fun `pembukaan tidak mengarang nama pengguna`() {
        semuaHost.forEach { id ->
            val p = pembukaan(baca(id))!!
            assertFalse(
                "'$id': sapaan memakai placeholder nama",
                p.sapaan.contains("\${") || p.sapaan.contains("[nama", ignoreCase = true)
            )
        }
    }
}
