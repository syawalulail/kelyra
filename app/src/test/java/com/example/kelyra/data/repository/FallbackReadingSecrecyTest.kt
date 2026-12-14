package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 6 — memenuhi kriteria "TAHAP II selesai bila: SecrecyGuard.scan() kosong untuk 20
 * bacaan uji lintas 7 host" UNTUK JALUR YANG BISA DIUJI TANPA API KEY: generator fallback
 * deterministik ([KelyraAIEngine.generateReading]). Jalur AI hidup (Gemini) tidak bisa diuji
 * di lingkungan ini — tapi jalur fallback SELALU aktif (dipakai setiap kali AI gagal/timeout,
 * dan dulu adalah satu-satunya jalur yang benar-benar menyentuh layar via `pantulanUtuh`),
 * jadi ini bukan tes berdaya rendah.
 *
 * Trik: `ReadingResult` dan seluruh body-nya adalah Kotlin `data class` bersarang, jadi
 * `.toString()` di level teratas otomatis mencetak SETIAP field di SETIAP kelas anak
 * (envelope, arunaBody/bomiBody/dst, semua list item di dalamnya) dalam satu string. Memindai
 * satu string itu setara dengan memindai setiap field satu per satu, tanpa perlu kode
 * ekstraksi khusus per salah satu dari 7 bentuk body yang berbeda.
 */
class FallbackReadingSecrecyTest {

    private fun dukun(id: String, host: String, needsTarget: Boolean = false) = Dukun(
        dukunId = id,
        host = host,
        test = "test",
        img = "",
        greet = "greet",
        ask = "ask",
        desc = "desc",
        needsTarget = needsTarget
    )

    private val hostSatuInput = listOf(
        dukun("cermin", "Mbah Aruna"),
        dukun("saudagar", "Nanna Sirius")
    )

    private val hostDuaInput = listOf(
        dukun("comblang", "Halmeoni Bomi", needsTarget = true),
        dukun("sinyal", "Obaa Hoshi", needsTarget = true),
        dukun("tabib", "Sabia Zahra", needsTarget = true),
        dukun("pimpinan", "Papo Amanzi", needsTarget = true),
        dukun("empu", "Master Lian", needsTarget = true)
    )

    // Lintas seluruh siklus 10 batang + 5 pasaran, dan beberapa jam lahir berbeda.
    private val tanggalUji = listOf(
        Triple("1990-01-01", "", "1990-06-15"),
        Triple("1992-04-23", "02:00", "1995-08-17"),
        Triple("1988-11-11", "23:30", "1990-05-05"),
        Triple("2001-02-28", "09:00", "1999-07-07")
    )

    @Test
    fun `bacaan fallback host 1 input bersih dari istilah metode`() {
        for (dukun in hostSatuInput) {
            for ((tglA, jamA, _) in tanggalUji) {
                val hasil = KelyraAIEngine.generateReading(
                    dukun = dukun,
                    birthDate = tglA,
                    targetBirthDate = "",
                    gender = "perempuan",
                    question = "Bagaimana arah hidupku ke depan?",
                    language = "id",
                    birthTime = jamA
                )
                val temuan = SecrecyGuard.istilahBocor(hasil.toString())
                assertTrue(
                    "Bacaan fallback ${dukun.dukunId} ($tglA) bocor: $temuan",
                    temuan.isEmpty()
                )
            }
        }
    }

    @Test
    fun `bacaan fallback host 2 input bersih dari istilah metode`() {
        for (dukun in hostDuaInput) {
            for ((tglA, jamA, tglB) in tanggalUji) {
                val relasi = if (dukun.dukunId == "empu") "partner" else ""
                val hasil = KelyraAIEngine.generateReading(
                    dukun = dukun,
                    birthDate = tglA,
                    targetBirthDate = tglB,
                    gender = "laki-laki",
                    question = "Bagaimana hubungan ini sebaiknya kujalani?",
                    language = "id",
                    birthTime = jamA,
                    relationshipType = relasi
                )
                val temuan = SecrecyGuard.istilahBocor(hasil.toString())
                assertTrue(
                    "Bacaan fallback ${dukun.dukunId} ($tglA + $tglB) bocor: $temuan",
                    temuan.isEmpty()
                )
            }
        }
    }

    @Test
    fun `bacaan fallback Master Lian bersih di ketiga mode relasi`() {
        val lian = dukun("empu", "Master Lian", needsTarget = true)
        for (mode in listOf("partner", "pegawai", "client")) {
            val hasil = KelyraAIEngine.generateReading(
                dukun = lian,
                birthDate = "1992-04-23",
                targetBirthDate = "1995-08-17",
                gender = "perempuan",
                question = "",
                language = "id",
                relationshipType = mode
            )
            val temuan = SecrecyGuard.istilahBocor(hasil.toString())
            assertTrue("Bacaan fallback Master Lian mode \"$mode\" bocor: $temuan", temuan.isEmpty())
        }
    }
}
