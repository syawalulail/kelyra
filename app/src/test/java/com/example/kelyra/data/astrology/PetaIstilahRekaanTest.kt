package com.example.kelyra.data.astrology

import com.example.kelyra.data.safety.SecrecyGuard
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * FASE 6.1 — "Periksa seluruh tabel terhadap SecrecyGuard sebelum dipasang" (rencana).
 * Dua hal diuji: (1) tak satu pun istilah rekaan bocor istilah terlarang, (2) tak ada istilah
 * kembar dipakai lebih dari satu host (doc 22 poin 9: dilarang meminjam kiasan pusaka host
 * lain — berlaku juga untuk kosakata metode rekaan ini).
 */
class PetaIstilahRekaanTest {

    @Test
    fun `seluruh istilah rekaan bersih dari kosakata terlarang`() {
        for ((host, istilah) in PetaIstilahRekaan.SEMUA) {
            for (nilai in PetaIstilahRekaan.nilaiSemua(istilah)) {
                assertTrue(
                    "Istilah \"$nilai\" milik host $host bocor: ${SecrecyGuard.istilahBocor(nilai)}",
                    SecrecyGuard.bersih(nilai)
                )
            }
        }
    }

    @Test
    fun `tidak ada istilah rekaan yang kembar antar host`() {
        val semuaNilai = PetaIstilahRekaan.SEMUA.values.flatMap { PetaIstilahRekaan.nilaiSemua(it) }
        assertEquals(
            "Ada istilah rekaan yang dipakai lebih dari satu kali (kemungkinan dipinjam antar host)",
            semuaNilai.size,
            semuaNilai.distinct().size
        )
    }

    @Test
    fun `blok teks yang ditempel ke prompt juga bersih`() {
        for ((host, istilah) in PetaIstilahRekaan.SEMUA) {
            val blok = PetaIstilahRekaan.blokUntuk(istilah)
            assertTrue(
                "Blok kosakata metode host $host bocor: ${SecrecyGuard.istilahBocor(blok)}",
                SecrecyGuard.bersih(blok)
            )
        }
    }
}
