package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan (perkaya generator fallback) — mengunci bahwa ke-14 field ArunaBody yang dulu
 * SELALU kosong/null saat fallback (AI gagal/timeout) sekarang genuinely terisi. Sebelum
 * susulan ini, `generateMbahAruna` hanya mengisi 7 dari 21 field (lihat memory
 * kelyra-project-status, susulan 2026-09-03 #12 — sisa ~12-14 field kosong tiap kali fallback
 * aktif, bacaan terasa jauh lebih tipis dari skema penuh). Lintas 4 tanggal lahir berbeda
 * (bukan hanya satu) supaya tertangkap kalau ada cabang null-entity yang cuma muncul untuk
 * kombinasi neptu/wuku tertentu.
 */
class ArunaFallbackEnrichmentTest {

    private val cermin = Dukun(
        dukunId = "cermin",
        host = "Mbah Aruna",
        test = "test",
        img = "",
        greet = "greet",
        ask = "ask",
        desc = "desc",
        needsTarget = false
    )

    private val tanggalUji = listOf(
        Triple("1990-01-01", "", "perempuan"),
        Triple("1992-04-23", "02:00", "laki-laki"),
        Triple("1988-11-11", "23:30", "perempuan"),
        Triple("2001-02-28", "09:00", "laki-laki")
    )

    @Test
    fun `ke-14 field susulan ArunaBody terisi untuk fallback deterministik`() {
        for ((tgl, jam, gender) in tanggalUji) {
            val hasil = KelyraAIEngine.generateReading(
                dukun = cermin,
                birthDate = tgl,
                targetBirthDate = "",
                gender = gender,
                question = "Bagaimana arah hidupku ke depan?",
                language = "id",
                birthTime = jam
            )
            val body = hasil.arunaBody
            assertTrue("arunaBody null untuk $tgl", body != null)
            body!!

            assertTrue("$tgl: ambangNego kosong", body.ambangNego.isNotBlank())

            assertTrue("$tgl: duaKutub kosong", body.duaKutub.isNotEmpty())
            body.duaKutub.forEach {
                assertTrue("$tgl: duaKutub.kutubA kosong", it.kutubA.isNotBlank())
                assertTrue("$tgl: duaKutub.kutubB kosong", it.kutubB.isNotBlank())
                assertTrue("$tgl: duaKutub.kondisiPemisah kosong", it.kondisiPemisah.isNotBlank())
            }

            val kosong = body.yangKosongDalamDirimu
            assertTrue("$tgl: yangKosongDalamDirimu null", kosong != null)
            assertTrue("$tgl: kapasitasYangBelumDiasah kosong", kosong!!.kapasitasYangBelumDiasah.isNotBlank())
            assertTrue("$tgl: caraMeminjamnyaSementara kosong", kosong.caraMeminjamnyaSementara.isNotBlank())

            val lensa = body.empatLensa
            assertTrue("$tgl: empatLensa null", lensa != null)
            assertTrue("$tgl: warisan kosong", lensa!!.warisan.isNotBlank())
            assertTrue("$tgl: yangKauBangun kosong", lensa.yangKauBangun.isNotBlank())
            assertTrue("$tgl: siapaKauKini kosong", lensa.siapaKauKini.isNotBlank())
            assertTrue("$tgl: yangKauTinggalkan kosong", lensa.yangKauTinggalkan.isNotBlank())

            val risiko = body.risikoBilaDibiarkan
            assertTrue("$tgl: risikoBilaDibiarkan null", risiko != null)
            assertTrue("$tgl: mekanisme kosong", risiko!!.mekanisme.isNotBlank())
            assertTrue("$tgl: ongkos kosong", risiko.ongkos.isNotBlank())
            assertTrue("$tgl: penghenti kosong", risiko.penghenti.isNotBlank())

            assertEquals("$tgl: tanggaLatihan bukan 3 jenjang", 3, body.tanggaLatihan.size)
            body.tanggaLatihan.forEach {
                assertTrue("$tgl: tanggaLatihan.laku kosong", it.laku.isNotBlank())
                assertTrue("$tgl: tanggaLatihan.tandaBerhasil kosong", it.tandaBerhasil.isNotBlank())
            }

            assertTrue("$tgl: tandaKauMundur kosong", body.tandaKauMundur.isNotEmpty())
            assertTrue("$tgl: tandaKauMundur bukan string kosong", body.tandaKauMundur.all { it.isNotBlank() })

            assertEquals("$tgl: tingkatKeyakinan bukan 3 lencana", 3, body.tingkatKeyakinan.size)
            val tokenSah = setOf("kuat", "sedang", "butuh_kondisi_pemisah")
            body.tingkatKeyakinan.forEach {
                assertTrue("$tgl: tingkat '${it.tingkat}' bukan token sah", it.tingkat in tokenSah)
            }

            assertEquals("$tgl: cerminPertanyaan bukan 3 pertanyaan", 3, body.cerminPertanyaan.size)

            assertTrue("$tgl: watakKesehariaan kosong", body.watakKesehariaan.isNotBlank())
            assertTrue("$tgl: sifatYangDisimpan kosong", body.sifatYangDisimpan.isNotBlank())

            val meletup = body.caraKauMeletup
            assertTrue("$tgl: caraKauMeletup null", meletup != null)
            assertTrue("$tgl: sisiMenyalakan kosong", meletup!!.sisiMenyalakan.isNotBlank())
            assertTrue("$tgl: sisiMemadamkan kosong", meletup.sisiMemadamkan.isNotBlank())
            assertTrue("$tgl: kondisiPemisah (meletup) kosong", meletup.kondisiPemisah.isNotBlank())

            assertTrue("$tgl: nasihatMeletup kosong", body.nasihatMeletup.isNotBlank())

            val dugaan = body.dugaanAsal
            assertTrue("$tgl: dugaanAsal null", dugaan != null)
            assertTrue("$tgl: sifatYangDitelusuri kosong", dugaan!!.sifatYangDitelusuri.isNotBlank())
            assertTrue("$tgl: pembuka kosong", dugaan.pembuka.isNotBlank())
            assertTrue("$tgl: rumah kosong", dugaan.rumah.isNotEmpty())
            dugaan.rumah.forEach {
                assertTrue("$tgl: rumah.gambaran kosong", it.gambaran.isNotBlank())
                assertTrue("$tgl: rumah.yangKauPelajariDiSana kosong", it.yangKauPelajariDiSana.isNotBlank())
            }
            assertTrue("$tgl: dugaanAsal.penutup kosong", dugaan.penutup.isNotBlank())
            assertTrue("$tgl: yangBisaKauLakukanSekarang kosong", dugaan.yangBisaKauLakukanSekarang.isNotBlank())
        }
    }
}
