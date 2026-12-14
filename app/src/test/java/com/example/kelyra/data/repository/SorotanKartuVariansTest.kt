package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.SorotanKartu
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- `envelope.sorotan`, isi KARTU BAGIKAN.
 *
 * Audit teks-tetap menemukan `sorotan.kalimat_utama` dan `sorotan.serpih[]`
 * TETAP di ketujuh host: setiap pengguna membagikan kalimat yang sama persis.
 * Dari 12 jalur tetap yang ditemukan, ini yang paling mahal -- kartu bagikan
 * adalah saluran distribusi produk ini, dan menyeragamkannya berarti setiap
 * unggahan pengguna terlihat seperti salinan.
 *
 * Perbaikannya mengikuti ATURAN SOROTAN butir 1 di prompt: "MEMILIH, BUKAN
 * MENGARANG". Kalimat utama diambil dari butir resonansi pembukaan yang sudah
 * dibaca pengguna, bukan kalimat baru yang cuma hidup di kartu.
 */
class SorotanKartuVariansTest {

    private val semuaHost = listOf(
        "cermin" to false, "saudagar" to false, "comblang" to true,
        "sinyal" to true, "tabib" to true, "pimpinan" to true, "empu" to true
    )

    private fun dukun(id: String, t: Boolean) = Dukun(
        dukunId = id, host = id, test = "t", img = "", greet = "g", ask = "a", desc = "d", needsTarget = t
    )

    private fun sorotan(id: String, butuh: Boolean, lahir: String): SorotanKartu? =
        KelyraAIEngine.generateReading(
            dukun(id, butuh), lahir, "1990-01-01", "perempuan", "", "id", ""
        ).envelope?.sorotan

    private fun tanggal(n: Int) =
        (0 until n).map { java.time.LocalDate.of(1963, 8, 11).plusDays(157L * it).toString() }

    @Test
    fun `kartu bagikan tidak lagi seragam untuk semua pengguna`() {
        val utama = tanggal(24).map { sorotan("cermin", false, it)!!.kalimatUtama }
        assertTrue(
            "kalimat_utama cuma ${utama.distinct().size} varian dari 24 pembaca -- kartu masih seragam",
            utama.distinct().size >= 5
        )
        val terbanyak = utama.groupingBy { it }.eachCount().values.maxOrNull() ?: 0
        assertTrue(
            "${100 * terbanyak / utama.size}% pembaca membagikan kalimat yang sama",
            terbanyak.toDouble() / utama.size <= 0.40
        )
    }

    @Test
    fun `serpih ikut berubah, bukan cuma kalimat utamanya`() {
        val serpih = tanggal(24).map { sorotan("cermin", false, it)!!.serpih.joinToString("|") }
        assertTrue("serpih cuma ${serpih.distinct().size} varian", serpih.distinct().size >= 5)
    }

    @Test
    fun `bentuk kartu mematuhi ATURAN SOROTAN -- tepat 3 serpih, batas kata dijaga`() {
        // Batas 12 kata bukan soal gaya: serpih dirender sebagai badge di
        // FortuneCardTemplate, jadi ini batas tata letak.
        semuaHost.forEach { (id, butuh) ->
            val s = sorotan(id, butuh, "1992-04-23") ?: throw AssertionError("'$id': sorotan null")
            assertEquals("'$id': serpih harus TEPAT 3", 3, s.serpih.size)
            s.serpih.forEachIndexed { i, b ->
                assertTrue("'$id': serpih[$i] kosong", b.isNotBlank())
                assertTrue(
                    "'$id': serpih[$i] ${b.split(Regex("\\s+")).size} kata, maks 12 -- badge akan terpotong",
                    b.trim().split(Regex("\\s+")).size <= 12
                )
            }
            assertTrue(
                "'$id': kalimat_utama ${s.kalimatUtama.split(Regex("\\s+")).size} kata, maks 18",
                s.kalimatUtama.trim().split(Regex("\\s+")).size <= 18
            )
            assertTrue("'$id': kalimat_utama kosong", s.kalimatUtama.isNotBlank())
        }
    }

    @Test
    fun `kartu mewakili bacaan yang dibeli -- berbeda antar host, bukan cuma antar pembaca`() {
        // Perbaikan pertama membuat kartunya berubah per pembaca tapi IDENTIK lintas
        // host: pembeli bacaan tabib membagikan kalimat yang sama persis dengan
        // pembeli bacaan saudagar. Kartu adalah artefak dari bacaan tertentu.
        val perHost = semuaHost.map { (id, butuh) -> sorotan(id, butuh, "1992-04-23")!!.kalimatUtama }
        assertEquals(
            "Kartu tidak membedakan host -- pembeli bacaan berbeda membagikan kalimat sama",
            semuaHost.size, perHost.distinct().size
        )
    }

    @Test
    fun `isi kartu bebas istilah metode -- kartu bisa diunggah ke mana saja`() {
        semuaHost.forEach { (id, butuh) ->
            tanggal(6).forEach { t ->
                val s = sorotan(id, butuh, t)!!
                val teks = (listOf(s.kalimatUtama) + s.serpih).joinToString(" ")
                val bocor = SecrecyGuard.istilahBocor(teks)
                assertTrue("'$id' ($t): kartu membocorkan istilah metode: $bocor", bocor.isEmpty())
            }
        }
    }

    @Test
    fun `kartu tetap layak dibagikan -- jangan sampai jalur mundur terpicu terus`() {
        // layakDibagikan=false membuat FortuneCardTemplate mundur ke bingkai tanpa
        // wajah. Itu jaring pengaman untuk perkara sensitif, bukan keadaan normal.
        semuaHost.forEach { (id, butuh) ->
            assertTrue("'$id': kartu ditandai tidak layak dibagikan", sorotan(id, butuh, "1992-04-23")!!.layakDibagikan)
        }
    }
}
