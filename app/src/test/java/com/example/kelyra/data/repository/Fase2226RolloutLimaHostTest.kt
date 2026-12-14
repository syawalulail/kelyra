package com.example.kelyra.data.repository

import com.example.kelyra.data.model.AmanziBody
import com.example.kelyra.data.model.ArunaBody
import com.example.kelyra.data.model.BomiBody
import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.model.LianBody
import com.example.kelyra.data.model.SiriusBody
import com.example.kelyra.data.safety.SecrecyGuard
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * TAHAP IX (FASE 22-26) — rollout modul TAHAP VIII ke 5 host tersisa: saudagar (Sirius),
 * empu (Lian), pimpinan (Amanzi), comblang (Bomi), cermin (Aruna). Sama seperti
 * Fase2021DelapanModulTest: field baru hidup di skema prompt Tahap 3 + `data class` Kotlin,
 * jadi yang diuji adalah kompatibilitas mundur, kelengkapan skema, dan kebersihan prompt --
 * bukan kualitas naskah AI sungguhan.
 */
class Fase2226RolloutLimaHostTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    private fun dukun(id: String, host: String) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = true
    )

    // ======================= Kompatibilitas mundur (bacaan lama di DB) =======================

    @Test
    fun `kelima XBody bentuk lama tetap ter-decode tanpa field baru TAHAP IX`() {
        val siriusLama = json.decodeFromString<SiriusBody>(
            """{"benang_merah_kariermu": "x"}"""
        )
        assertEquals("x", siriusLama.benangMerahKariermu)
        assertEquals(null, siriusLama.plafonDanPengungkitnya)
        assertEquals("", siriusLama.arahRezeki)

        val lianLama = json.decodeFromString<LianBody>(
            """{"mode": "partner", "intisari_dia": "y"}"""
        )
        assertEquals("y", lianLama.intisariDia)
        assertEquals(null, lianLama.neracaKontribusi)
        assertTrue(lianLama.tandaAwalRetak.isEmpty())

        val amanziLama = json.decodeFromString<AmanziBody>(
            """{"posisimu_sekarang": {"terbaca_sebagai": "z", "yang_belum_ia_lihat": ""}}"""
        )
        assertEquals("z", amanziLama.posisimuSekarang?.terbacaSebagai)
        assertEquals("", amanziLama.kenapaSelaluBegini)
        assertEquals(null, amanziLama.petaDuaSumbu)

        val bomiLama = json.decodeFromString<BomiBody>(
            """{"pantulan_kalian_placeholder": null, "panel_empat_tak_terucap": ["a"]}"""
        )
        assertEquals(listOf("a"), bomiLama.panelEmpatTakTerucap)
        assertEquals(null, bomiLama.bahasaKasih)
        assertEquals("", bomiLama.neracaKuasa)

        val arunaLama = json.decodeFromString<ArunaBody>(
            """{"pantulan_utuh": "w"}"""
        )
        assertEquals("w", arunaLama.pantulanUtuh)
        assertEquals("", arunaLama.ambangNego)
        assertTrue(arunaLama.duaKutub.isEmpty())
    }

    // ======================= Jumlah field bertambah, bukan berkurang =======================

    @Test
    fun `jumlah properti kelima XBody bertambah setelah TAHAP IX`() {
        val batasSebelum = mapOf(
            "Sirius" to (SiriusBody::class.java to 9),
            "Lian" to (LianBody::class.java to 11),
            "Amanzi" to (AmanziBody::class.java to 8),
            "Bomi" to (BomiBody::class.java to 9),
            "Aruna" to (ArunaBody::class.java to 7)
        )
        for ((nama, pasangan) in batasSebelum) {
            val (kelas, batas) = pasangan
            val jumlah = kelas.declaredFields.count { !it.isSynthetic }
            assertTrue("$nama harus punya >$batas field sekarang, dapat $jumlah", jumlah > batas)
        }
    }

    // ======================= Skema prompt memuat modul & field baru =======================

    @Test
    fun `prompt saudagar memuat seluruh field FASE 22`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("saudagar", "Nanna Sirius"), true)
        for (field in listOf(
            "plafon_dan_pengungkitnya", "keahlian_yang_belum_kaujual", "kapasitas_vs_ambisi",
            "arah_rezeki", "empat_lensa", "tangga_latihan", "tanda_kau_mundur",
            "yang_kosong_dalam_dirimu", "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt saudagar", prompt.contains("\"$field\""))
        }
    }

    @Test
    fun `prompt empu memuat seluruh field FASE 23 dan tidak ada catatan_notaris duplikat`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("empu", "Master Lian"), true)
        for (field in listOf(
            "neraca_kontribusi", "tanda_awal_retak", "klausul_yang_perlu_ditulis",
            "peta_dua_sumbu", "risiko_bila_dibiarkan", "cermin_silang", "empat_lensa",
            "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt empu", prompt.contains("\"$field\""))
        }
        val awalSkema = prompt.indexOf("OUTPUT JSON SCHEMA:")
        val akhirSkema = prompt.indexOf("ATURAN OUTPUT MUTLAK:")
        val blokSkema = prompt.substring(awalSkema, akhirSkema)
        val jumlahCatatanNotaris = Regex(""""catatan_notaris"""").findAll(blokSkema).count()
        assertEquals(
            "\"catatan_notaris\" seharusnya muncul TEPAT SEKALI di skema empu (regresi kunci JSON ganda)",
            1, jumlahCatatanNotaris
        )
    }

    @Test
    fun `prompt pimpinan memuat seluruh field FASE 24`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("pimpinan", "Papo Amanzi"), true)
        for (field in listOf(
            "kenapa_selalu_begini", "kemampuan_yang_perlu_kau_bangun", "dirimu_dilihat_dari_atas",
            "peta_dua_sumbu", "cermin_silang", "tangga_latihan", "tanda_kau_mundur",
            "empat_lensa", "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt pimpinan", prompt.contains("\"$field\""))
        }
    }

    @Test
    fun `prompt comblang memuat seluruh field FASE 25`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("comblang", "Halmeoni Bomi"), true)
        for (field in listOf(
            "bahasa_kasih", "neraca_kuasa", "pertumbuhan_bersama", "peta_dua_sumbu",
            "risiko_bila_dibiarkan", "cermin_silang", "tangga_latihan", "tanda_kau_mundur",
            "dua_kutub", "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt comblang", prompt.contains("\"$field\""))
        }
        assertTrue(
            "Kaidah 1:1 (jangan menyalahkan satu pihak) tidak disebut untuk modul baru comblang",
            prompt.contains("KAIDAH 1:1 TETAP BERLAKU")
        )
    }

    @Test
    fun `prompt cermin memuat seluruh field FASE 26 termasuk ambang_nego yang belum pernah dipakai`() {
        val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna"), true)
        for (field in listOf(
            "ambang_nego", "dua_kutub", "yang_kosong_dalam_dirimu", "empat_lensa",
            "risiko_bila_dibiarkan", "tangga_latihan", "tanda_kau_mundur",
            "tingkat_keyakinan", "cermin_pertanyaan"
        )) {
            assertTrue("Field '$field' tidak ditemukan di prompt cermin", prompt.contains("\"$field\""))
        }
    }

    // ======================= Kebersihan prompt (system prompt, bukan naskah jadi) =======================

    @Test
    fun `kelima prompt host baru bersih dari istilah terlarang di luar pengecualian struktural`() {
        val penandaAwal = mapOf(
            "saudagar" to "KARAKTER: NANNA SIRIUS",
            "empu" to "KARAKTER: MASTER LIAN",
            "pimpinan" to "KARAKTER: PAPO AMANZI",
            "comblang" to "KARAKTER: HALMEONI BOMI",
            "cermin" to "KARAKTER: MBAH ARUNA"
        )
        for ((id, host) in listOf(
            "saudagar" to "Nanna Sirius", "empu" to "Master Lian", "pimpinan" to "Papo Amanzi",
            "comblang" to "Halmeoni Bomi", "cermin" to "Mbah Aruna"
        )) {
            val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host), true)
            val awal = prompt.indexOf(penandaAwal.getValue(id))
            val akhir = prompt.indexOf("ATURAN OUTPUT MUTLAK:")
            assertTrue("Blok spesifik host $id tidak ditemukan di prompt", awal in 0 until akhir)
            val blokSpesifikHost = prompt.substring(awal, akhir)

            val temuanKeras = SecrecyGuard.scan(blokSpesifikHost)
                .filter { it.tingkat == SecrecyGuard.Tingkat.KERAS }
                .filterNot { it.istilah == "kunci variabel internal" || it.istilah == "penanda meta tahap 2" }
            assertTrue(
                "Blok spesifik host $id bocor istilah KERAS: " +
                    temuanKeras.joinToString(" | ") { "${it.istilah} @${it.posisi}" },
                temuanKeras.isEmpty()
            )
        }
    }
}
