package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan (perkaya generator fallback) — sibling dari ArunaFallbackEnrichmentTest, mengunci
 * bahwa field baru di 6 host lain (BomiBody/HoshiBody/ZahraBody/AmanziBody/SiriusBody/
 * LianBody) genuinely terisi saat fallback aktif, bukan hanya cermin. Tidak menguji SETIAP
 * field satu per satu seperti Aruna (itu sudah lengkap) — di sini cukup memastikan tidak ada
 * objek MODUL bersama (RisikoBilaDibiarkan/PetaDuaSumbu/CerminSilang/EmpatLensa/dll) atau
 * daftar baru yang null/kosong, lintas beberapa tanggal berbeda.
 */
class OtherHostsFallbackEnrichmentTest {

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = true
    )

    private val tanggalUji = listOf(
        Triple("1990-01-01" to "1990-06-15", "", "perempuan"),
        Triple("1992-04-23" to "1995-08-17", "02:00", "laki-laki"),
        Triple("1988-11-11" to "1999-07-07", "23:30", "perempuan")
    )

    @Test
    fun `field baru BomiBody terisi lintas tanggal`() {
        val bomi = dukun("comblang", "Halmeoni Bomi")
        for ((pasangan, jam, gender) in tanggalUji) {
            val (a, b) = pasangan
            val body = KelyraAIEngine.generateReading(
                bomi, a, b, gender, "q", "id", jam
            ).bomiBody
            assertTrue("$a+$b: bomiBody null", body != null); body!!
            assertTrue(body.bahasaKasih != null)
            assertTrue(body.neracaKuasa.isNotBlank())
            assertTrue(body.pertumbuhanBersama.isNotBlank())
            assertTrue(body.petaDuaSumbu != null)
            assertTrue(body.risikoBilaDibiarkan != null)
            assertTrue(body.cerminSilang != null)
            assertEquals(3, body.tanggaLatihan.size)
            assertTrue(body.tandaKauMundur.isNotEmpty())
            assertTrue(body.duaKutub.isNotEmpty())
            assertEquals(3, body.tingkatKeyakinan.size)
            assertEquals(3, body.cerminPertanyaan.size)
            assertTrue(body.corakBenangJodoh != null)
        }
    }

    @Test
    fun `field baru HoshiBody terisi lintas tanggal`() {
        val hoshi = dukun("sinyal", "Obaa Hoshi")
        for ((pasangan, jam, gender) in tanggalUji) {
            val (a, b) = pasangan
            val body = KelyraAIEngine.generateReading(hoshi, a, b, gender, "q", "id", jam).hoshiBody
            assertTrue("$a+$b: hoshiBody null", body != null); body!!
            assertTrue(body.cerminSilang != null)
            assertTrue(body.duaTempoKalian != null)
            assertTrue(body.polaKetertarikanmu.isNotBlank())
            assertEquals(3, body.latihanDiri.size)
            assertTrue(body.risikoBilaDibiarkan != null)
            assertTrue(body.tandaKauMundur.isNotEmpty())
            assertTrue(body.duaKutub.isNotEmpty())
            assertTrue(body.yangKosongDalamDirimu != null)
            assertEquals(3, body.tingkatKeyakinan.size)
            assertEquals(3, body.cerminPertanyaan.size)
        }
    }

    @Test
    fun `field baru ZahraBody terisi lintas tanggal`() {
        val zahra = dukun("tabib", "Sabia Zahra")
        for ((pasangan, jam, gender) in tanggalUji) {
            val (a, b) = pasangan
            val body = KelyraAIEngine.generateReading(zahra, a, b, gender, "q", "id", jam).zahraBody
            assertTrue("$a+$b: zahraBody null", body != null); body!!
            assertTrue(body.akarYangSebenarnya.isNotBlank())
            assertTrue(body.duaTenun != null)
            assertTrue(body.duaJenisLuka != null)
            assertTrue(body.bahasaPermintaanMaaf != null)
            assertEquals(3, body.tandaPemulihanBertahap.size)
            assertTrue(body.risikoBilaDibiarkan != null)
            assertTrue(body.tandaKauMundur.isNotEmpty())
            assertTrue(body.duaKutub.isNotEmpty())
            assertEquals(3, body.tingkatKeyakinan.size)
            assertEquals(3, body.cerminPertanyaan.size)
        }
    }

    @Test
    fun `field baru AmanziBody terisi lintas tanggal`() {
        val amanzi = dukun("pimpinan", "Papo Amanzi")
        for ((pasangan, jam, gender) in tanggalUji) {
            val (a, b) = pasangan
            val body = KelyraAIEngine.generateReading(amanzi, a, b, gender, "q", "id", jam).amanziBody
            assertTrue("$a+$b: amanziBody null", body != null); body!!
            assertTrue(body.kenapaSelaluBegini.isNotBlank())
            assertTrue(body.kemampuanYangPerluKauBangun.isNotBlank())
            assertTrue(body.dirimuDilihatDariAtas.isNotBlank())
            assertTrue(body.petaDuaSumbu != null)
            assertTrue(body.cerminSilang != null)
            assertEquals(3, body.tanggaLatihan.size)
            assertTrue(body.tandaKauMundur.isNotEmpty())
            assertTrue(body.empatLensa != null)
            assertEquals(3, body.tingkatKeyakinan.size)
            assertEquals(3, body.cerminPertanyaan.size)
        }
    }

    @Test
    fun `field baru SiriusBody terisi lintas tanggal`() {
        val sirius = dukun("saudagar", "Nanna Sirius")
        for ((pasangan, jam, gender) in tanggalUji) {
            val (a, _) = pasangan
            val body = KelyraAIEngine.generateReading(sirius, a, "", gender, "q", "id", jam).siriusBody
            assertTrue("$a: siriusBody null", body != null); body!!
            assertTrue(body.plafonDanPengungkitnya != null)
            assertTrue(body.keahlianYangBelumKaujual.isNotBlank())
            assertTrue(body.kapasitasVsAmbisi != null)
            assertTrue(body.arahRezeki.isNotBlank())
            assertTrue(body.empatLensa != null)
            assertEquals(3, body.tanggaLatihan.size)
            assertTrue(body.tandaKauMundur.isNotEmpty())
            assertTrue(body.yangKosongDalamDirimu != null)
            assertEquals(3, body.tingkatKeyakinan.size)
            assertEquals(3, body.cerminPertanyaan.size)
        }
    }

    @Test
    fun `field baru LianBody terisi lintas tanggal dan mode`() {
        val lian = dukun("empu", "Master Lian")
        for (mode in listOf("partner", "pegawai", "client")) {
            for ((pasangan, jam, gender) in tanggalUji) {
                val (a, b) = pasangan
                val body = KelyraAIEngine.generateReading(
                    lian, a, b, gender, "q", "id", jam, mode
                ).lianBody
                assertTrue("$a+$b ($mode): lianBody null", body != null); body!!
                assertTrue(body.neracaKontribusi != null)
                assertTrue(body.tandaAwalRetak.isNotEmpty())
                assertTrue(body.klausulYangPerluDitulis.isNotBlank())
                assertTrue(body.petaDuaSumbu != null)
                assertTrue(body.risikoBilaDibiarkan != null)
                assertTrue(body.cerminSilang != null)
                assertTrue(body.empatLensa != null)
                assertEquals(3, body.tingkatKeyakinan.size)
                assertEquals(3, body.cerminPertanyaan.size)
            }
        }
    }
}
