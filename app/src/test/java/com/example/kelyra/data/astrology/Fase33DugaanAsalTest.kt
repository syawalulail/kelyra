package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 33 (TAHAP XIII) — dugaan asal-usul lewat PERCABANGAN RUMAH, bukan tebakan tunggal.
 * Tahap 1: PetaAsalSifat + dugaanAsalUntuk() + V_ASAL_SIFAT (HANYA Pihak A). Tahap 2/3
 * (prompt & skema cermin) diuji terpisah di Fase33Kelompok12PromptTest.
 */
class Fase33DugaanAsalTest {

    // ======================= dugaanAsalUntuk =======================

    @Test
    fun `sifat dengan dasar cukup menghasilkan tepat 2 rumah`() {
        for (sifat in listOf("Senang pujian", "lekas panas", "Menyimpan rahasia berlebihan", "Rentan cemburu")) {
            val rumah = KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat)
            assertTrue("'$sifat' semestinya punya entri di peta", rumah != null)
            assertEquals("'$sifat' semestinya tepat 2 rumah", 2, rumah!!.size)
        }
    }

    @Test
    fun `varian frasa berbeda tetap tertangkap sebagai konsep yang sama`() {
        // "Senang pujian" dan "senang sanjungan" mestinya sama-sama cocok ke pola haus pujian.
        val a = KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk("Senang pujian")
        val b = KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk("senang sanjungan")
        assertTrue(a != null && b != null)
        assertEquals(a, b)
    }

    @Test
    fun `sifat tanpa dasar cukup TIDAK diberi dugaan asal sama sekali`() {
        // Sesuai rencana: humoris/banyak akal/menawan sengaja tidak punya entri.
        for (sifat in listOf("Humoris", "Banyak akal", "Menawan elegan", "Multi-talenta cerdas")) {
            assertNull(
                "'$sifat' semestinya TIDAK punya dugaan asal -- kalau ada, berarti peta " +
                    "kebablasan mengarang dasar untuk sifat yang tidak punya dasar",
                KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat)
            )
        }
    }

    @Test
    fun `negasi membatalkan kecocokan, sama seperti PETA_LAWAN_KATA`() {
        assertNull(
            "'Tidak pemarah' semestinya TIDAK cocok dengan pola 'pemarah'",
            KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk("Tidak pemarah, selalu sabar")
        )
    }

    @Test
    fun `peta sengaja pendek, delapan sifat atau kurang`() {
        // Bukan uji langsung ukuran peta privat, tapi jaring pengaman: sifat acak yang tidak
        // representatif seharusnya null, memastikan peta tidak diam-diam membengkak jadi
        // menangkap "semua sifat" (itu akan membuat dugaan_asal kehilangan makna khususnya).
        for (sifat in listOf(
            "Pandai bicara", "Tepat", "Cepat kembali tenang", "Solutif improvisasi",
            "Sifatnya luas segala baik dan buruk dapat ditampung", "Tangkas"
        )) {
            assertNull(sifat, KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat))
        }
    }

    // ======================= Integrasi: V_ASAL_SIFAT di Data Primer =======================

    @Test
    fun `V_ASAL_SIFAT terbit untuk Pihak A dan TIDAK PERNAH untuk Pihak B`() {
        val primaryA = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00", "1995-08-17")
        val primaryB = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1995-08-17")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primaryA, primaryB)

        assertTrue("V_ASAL_SIFAT_A tidak ditemukan sama sekali", json.contains("\"V_ASAL_SIFAT_A\":"))
        assertTrue(
            "V_ASAL_SIFAT_B ditemukan -- ini pelanggaran mutlak, dugaan asal HANYA milik Pihak A",
            !json.contains("\"V_ASAL_SIFAT_B\":")
        )
    }

    @Test
    fun `V_ASAL_SIFAT juga terbit pada bacaan satu orang`() {
        val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData("1992-04-23", "02:00")
        val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
        assertTrue(json.contains("\"V_ASAL_SIFAT\":"))
    }

    @Test
    fun `tiap kandidat V_ASAL_SIFAT punya tepat 2 rumah dan maksimal 3 kandidat`() {
        var ditemukanIsi = false
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28", "1995-08-17")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val awal = json.indexOf("\"V_ASAL_SIFAT\":")
            val nilaiAwal = awal + "\"V_ASAL_SIFAT\":".length
            if (json.substring(nilaiAwal).trimStart().startsWith("null")) continue
            ditemukanIsi = true

            val jumlahKandidat = Regex("\"sifat\":").findAll(
                json.substring(awal, json.indexOf("\n  \"", awal + 20).let { if (it < 0) json.length else it })
            ).count()
            assertTrue("Kandidat V_ASAL_SIFAT ($tgl) melebihi 3: $jumlahKandidat", jumlahKandidat in 1..3)

            val akhirBlok = json.indexOf("\n  \"", awal + 20).let { if (it < 0) json.length else it }
            val blok = json.substring(awal, akhirBlok)
            val jumlahRumah = Regex("\"gambaran\":").findAll(blok).count()
            assertEquals(
                "Total baris 'gambaran' ($tgl) semestinya persis 2x jumlah kandidat",
                jumlahKandidat * 2, jumlahRumah
            )
        }
        assertTrue("Tidak satu pun dari 5 tanggal uji menghasilkan V_ASAL_SIFAT berisi", ditemukanIsi)
    }

    // ======================= Kebersihan =======================

    @Test
    fun `seluruh isi PETA_ASAL_SIFAT bersih dari istilah metode`() {
        val sifatUji = listOf(
            "Senang pujian", "lekas panas", "Menyimpan rahasia berlebihan", "Rentan cemburu",
            "Tidak senang ada yang melebihi", "Kritis mencela", "over-kompromistis", "menahan lelah sendiri"
        )
        for (sifat in sifatUji) {
            val rumah = KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat) ?: continue
            val gabungan = rumah.joinToString(" ") { "${it.gambaran} ${it.yangDipelajari}" }
            val temuan = SecrecyGuard.scan(gabungan).filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
            assertTrue("Rumah untuk '$sifat' bocor istilah metode: ${temuan.map { it.istilah }}", temuan.isEmpty())
        }
    }

    @Test
    fun `PETA_ASAL_SIFAT tidak menyebut peran keluarga spesifik sebagai penyebab`() {
        val kataTerlarang = listOf("ayah", "ibu", "bapak", "mama", "papa", "kakak", "adik", "mantan", "guru")
        val sifatUji = listOf(
            "Senang pujian", "lekas panas", "Menyimpan rahasia berlebihan", "Rentan cemburu",
            "Tidak senang ada yang melebihi", "Kritis mencela", "over-kompromistis", "menahan lelah sendiri"
        )
        for (sifat in sifatUji) {
            val rumah = KelyraDeterministicKnowledgeEngine.dugaanAsalUntuk(sifat) ?: continue
            val gabungan = rumah.joinToString(" ") { "${it.gambaran} ${it.yangDipelajari}" }.lowercase()
            for (kata in kataTerlarang) {
                // Batas kata, BUKAN substring mentah -- "mengurus" mengandung "guru" padahal
                // artinya sama sekali tidak berkaitan (jebakan yang sama seperti "tepat" di
                // dalam "tidak tepat", sudah diperingatkan berulang di seluruh proyek ini).
                assertTrue(
                    "Rumah untuk '$sifat' menyebut '$kata' -- itu menuding orang tertentu, " +
                        "padahal 'rumah' sengaja jadi kiasan netral",
                    !Regex("\\b$kata\\b").containsMatchIn(gabungan)
                )
            }
        }
    }

    @Test
    fun `Data Primer dengan V_ASAL_SIFAT tetap bersih dari istilah terlarang`() {
        for (tgl in listOf("1990-01-01", "1992-04-23", "1988-11-11", "2001-02-28")) {
            val primary = KelyraDeterministicKnowledgeEngine.extractPrimaryData(tgl, "10:00")
            val json = KelyraDeterministicKnowledgeEngine.buildDataPrimerJson(primary)
            val temuan = SecrecyGuard.istilahBocor(json).filterNot { it == "kunci variabel internal" }
            assertTrue("Data Primer ($tgl) bocor setelah V_ASAL_SIFAT ditambahkan: $temuan", temuan.isEmpty())
        }
    }
}
