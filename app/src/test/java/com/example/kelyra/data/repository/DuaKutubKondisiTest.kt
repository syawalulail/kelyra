package com.example.kelyra.data.repository

import com.example.kelyra.data.astrology.PetaPerilaku
import com.example.kelyra.data.model.Dukun
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- `dua_kutub.kondisi_pemisah`.
 *
 * Ditemukan saat membaca dump keluaran nyata: UI melabeli field itu
 * **"Kapan Tiap Sisi Muncul:"** ([ModulDuaKutub]) tapi isinya
 * [PetaPerilaku.ATURAN_KUTUB_DIRI] -- sebuah maksim ("kutub yang paling sering
 * dipakai belum tentu kutub yang paling menyeimbangkan diri") yang tidak
 * menjawab "kapan" sama sekali, DAN identik untuk setiap pengguna di tiga host
 * sekaligus (cermin, sinyal, tabib).
 *
 * Dua hal yang TIDAK diubah, sengaja, karena setelah diperiksa ternyata benar:
 *  - Asimetri kutubA/kutubB (yang diandalkan vs yang menyeimbangkan) memang
 *    disengaja, dan UI SUDAH melabelinya -- terlihat di layar walau tidak
 *    terlihat di JSON mentah.
 *  - comblang mengisi `dua_kutub` dengan sisi Pihak A vs Pihak B; itu bukan
 *    salah pakai MODUL G, judulnya di sana memang sudah diganti jadi "DUA SISI
 *    YANG MUNCUL BERGANTIAN".
 */
class DuaKutubKondisiTest {

    private fun dukun(id: String, butuhTarget: Boolean) = Dukun(
        dukunId = id, host = id, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = butuhTarget
    )

    private fun kondisi(id: String, lahir: String): String? {
        val r = KelyraAIEngine.generateReading(
            dukun(id, id != "cermin"), lahir, "1995-08-17", "perempuan", "", "id", ""
        )
        val k = when (id) {
            "cermin" -> r.arunaBody?.duaKutub
            "sinyal" -> r.hoshiBody?.duaKutub
            "tabib" -> r.zahraBody?.duaKutub
            else -> null
        }
        return k?.firstOrNull()?.kondisiPemisah
    }

    @Test
    fun `kondisi pemisah bukan lagi maksim terkunci yang sama untuk semua orang`() {
        listOf("cermin", "sinyal", "tabib").forEach { id ->
            val k = kondisi(id, "1992-04-23")
            if (k != null) {
                assertNotEquals(
                    "'$id': kondisi_pemisah masih memakai ATURAN_KUTUB_DIRI -- maksim, bukan 'kapan'",
                    PetaPerilaku.ATURAN_KUTUB_DIRI, k
                )
            }
        }
    }

    @Test
    fun `kondisi pemisah menjawab KAPAN, sesuai label UI-nya`() {
        // UI-nya berbunyi "Kapan Tiap Sisi Muncul:" -- jawabannya wajib berupa pemicu,
        // bukan nasihat umum.
        listOf("cermin", "sinyal", "tabib").forEach { id ->
            val k = kondisi(id, "1992-04-23") ?: return@forEach
            assertTrue("'$id': tidak menyebut pemicu waktu/keadaan -- '$k'", k.contains("begitu "))
            assertTrue(
                "'$id': tidak menjelaskan kutub kedua harus dipanggil sengaja -- '$k'",
                k.contains("sengaja")
            )
        }
    }

    @Test
    fun `kondisi pemisah berubah mengikuti daya terkuat, bukan satu kalimat untuk semua`() {
        val varian = PetaPerilaku.let {
            listOf("Kayu", "Api", "Tanah", "Logam", "Air").map { e -> it.frasaPemisahKutub(e) }
        }
        assertTrue(
            "Kelima daya menghasilkan kalimat yang tidak seluruhnya berbeda: ${varian.distinct().size}",
            varian.distinct().size == 5
        )
        assertFalse("Daya tak dikenal seharusnya tetap dapat kalimat, bukan kosong",
            PetaPerilaku.frasaPemisahKutub(null).isBlank())
    }

    @Test
    fun `ATURAN_KUTUB_DIRI tetap dipakai sebagai kaidah untuk AI, bukan dihapus`() {
        // Konstanta itu masih benar di tempat asalnya: dikirim ke AI sebagai `rules`
        // untuk dinalar. Yang salah cuma memakainya sebagai jawaban yang tampil.
        val f = java.io.File("src/main/java/com/example/kelyra/data/astrology/KelyraDeterministicKnowledgeEngine.kt")
            .let { if (it.exists()) it else java.io.File("app/" + it.path) }
        assertTrue(
            "ATURAN_KUTUB_DIRI hilang dari lapisan data -- kaidahnya ikut terbuang",
            f.readText().contains("ATURAN_KUTUB_DIRI")
        )
    }
}
