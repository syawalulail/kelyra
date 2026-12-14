package com.example.kelyra.data.repository

import com.example.kelyra.data.model.Dukun
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Penjaga permanen: `dugaan_asal` (dugaan asal-usul sifat, FASE 33) HANYA boleh ada di
 * host cermin (Mbah Aruna). Perintah eksplisit pemilik, verbatim: "dugaan rumah hanya
 * ada di ARUNA!!! tidak ada di yang lain."
 *
 * FASE 50 (saudagar) dan FASE 51 (comblang) sempat menambahkannya ke host lain --
 * KEDUANYA DICABUT setelah perintah ini. Tes ini mengunci supaya field itu tidak
 * pernah diam-diam ditambahkan kembali ke host mana pun selain cermin di fase
 * mendatang (mis. FASE 52-55 yang semula direncanakan sebagai rollout dugaan_asal --
 * rencana itu sendiri sudah tidak berlaku, lihat docs/RENCANA_TAHAP_XV_XVIII.md).
 */
class DugaanAsalEksklusifCerminTest {

    private fun dukun(id: String, host: String, needsTarget: Boolean) = Dukun(
        dukunId = id, host = host, test = "test", img = "", greet = "greet", ask = "ask",
        desc = "desc", needsTarget = needsTarget
    )

    private val hostLain = listOf(
        Triple("comblang", "Halmeoni Bomi", true),
        Triple("sinyal", "Obaa Hoshi", true),
        Triple("tabib", "Sabia Zahra", true),
        Triple("pimpinan", "Papo Amanzi", true),
        Triple("saudagar", "Nanna Sirius", false),
        Triple("empu", "Master Lian", true)
    )

    @Test
    fun `cermin tetap satu-satunya host yang meminta dugaan_asal`() {
        val promptCermin = KelyraAIEngine.buildSystemPromptForDukun(dukun("cermin", "Mbah Aruna", false), true)
        assertTrue("cermin semestinya tetap punya dugaan_asal", promptCermin.contains("\"dugaan_asal\""))
    }

    @Test
    fun `tidak ada satu pun host lain yang meminta dugaan_asal`() {
        for ((id, host, needsTarget) in hostLain) {
            val prompt = KelyraAIEngine.buildSystemPromptForDukun(dukun(id, host, needsTarget), true)
            assertTrue(
                "Host '$id' meminta dugaan_asal -- ini DILARANG, field itu eksklusif cermin " +
                    "sesuai permintaan eksplisit pemilik",
                !prompt.contains("\"dugaan_asal\"")
            )
        }
    }

    @Test
    fun `MASTER_SYSTEM_PROMPT_TAHAP2 tetap menegaskan dugaan_asal HANYA untuk Pihak A`() {
        // Ini masih benar & tidak berubah oleh pencabutan rollout -- dugaan_asal tetap
        // dihitung Tahap 2 untuk setiap bacaan (host-agnostic di level data), hanya
        // KONSUMSI Tahap 3-nya yang sekarang dikunci ke cermin saja.
        val prompt2 = KelyraAIEngine.MASTER_SYSTEM_PROMPT_TAHAP2
        assertTrue(prompt2.contains("V_ASAL_SIFAT") && prompt2.contains("HANYA ada untuk Pihak A"))
    }
}
