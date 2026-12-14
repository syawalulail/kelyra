package com.example.kelyra.ui.components

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-22 -- bentuk drama PER HOST.
 *
 * Busur 5 babak sudah ada sejak FASE 51-58, tapi dua cacat: (1) hanya komentar
 * kode, tak pernah dirender, (2) bentuknya seragam untuk ketujuh host.
 *
 * Tes ini menjaga keduanya tetap terperbaiki. Yang paling dijaga adalah
 * PEMBEDAANNYA -- gampang sekali profil-profil ini perlahan menyatu lagi jadi
 * satu templat seragam lewat penyuntingan berikutnya, dan itu justru menghapus
 * seluruh alasan berkas [BusurProfil] dibuat.
 */
class BusurProfilTest {

    private val semuaHost = listOf("cermin", "comblang", "sinyal", "tabib", "pimpinan", "saudagar", "empu")

    private fun readSourceOrFail(relativePath: String): String {
        val kandidat = listOf(File(relativePath), File("app/$relativePath"), File("../$relativePath"))
        return (kandidat.firstOrNull { it.exists() }
            ?: throw AssertionError("Berkas sumber tak ditemukan: ${kandidat.map { it.path }}"))
            .readText()
    }

    private val viewsSource by lazy {
        readSourceOrFail("src/main/java/com/example/kelyra/ui/components/Stage3HostResultViews.kt")
    }

    // ===================== Kelengkapan =====================

    @Test
    fun `ketujuh host punya profil, host tak dikenal null`() {
        semuaHost.forEach { assertNotNull("Profil hilang untuk '$it'", BusurProfil.untuk(it)) }
        assertNull(BusurProfil.untuk("dukun_baru_dari_admin"))
    }

    @Test
    fun `tiap profil punya persis lima nama babak dan puncak yang sah`() {
        semuaHost.forEach { id ->
            val p = BusurProfil.untuk(id)!!
            assertEquals("Jumlah nama babak '$id'", 5, p.namaBabak.size)
            assertTrue("Nama babak kosong di '$id'", p.namaBabak.none { it.isBlank() })
            assertTrue("puncakDi '$id' di luar 1..5: ${p.puncakDi}", p.puncakDi in 1..5)
            p.babakLapang?.let { assertTrue("babakLapang '$id' di luar 1..5", it in 1..5) }
        }
    }

    // ===================== Pembedaan (inti tes ini) =====================

    @Test
    fun `bentuk drama benar-benar berbeda antar host -- bukan satu templat`() {
        val arah = semuaHost.map { BusurProfil.untuk(it)!!.arah }
        assertTrue(
            "Hanya ${arah.distinct().size} arah berbeda dari 7 host -- profil menyatu jadi templat seragam lagi",
            arah.distinct().size >= 4
        )
        val puncak = semuaHost.map { BusurProfil.untuk(it)!!.puncakDi }
        assertTrue(
            "Semua puncak di babak yang sama ($puncak) -- ini persis cacat seragam yang mau diperbaiki",
            puncak.distinct().size >= 2
        )
    }

    @Test
    fun `sinyal satu-satunya yang menurun, dan penurunannya utuh tanpa dilawan dorongan puncak`() {
        val p = BusurProfil.untuk("sinyal")!!
        assertEquals(ArahBusur.MENURUN, p.arah)
        val bobot = (1..5).map { p.bobot(it) }
        bobot.zipWithNext().forEachIndexed { i, (a, b) ->
            assertTrue(
                "Babak ${i + 2} (${b}) tidak lebih rendah dari babak ${i + 1} (${a}) -- " +
                    "pembaca sinyal datang cemas, busurnya wajib meredakan",
                b < a
            )
        }
        assertEquals(
            "Hanya sinyal yang boleh MENURUN",
            1,
            semuaHost.count { BusurProfil.untuk(it)!!.arah == ArahBusur.MENURUN }
        )
    }

    @Test
    fun `empu sengaja datar -- puncaknya tidak ditonjolkan sama sekali`() {
        val p = BusurProfil.untuk("empu")!!
        assertEquals(ArahBusur.DATAR, p.arah)
        assertNull("empu sengaja tanpa babak lapang (paling rapat dari tujuh)", p.babakLapang)
        val bobot = (1..5).map { p.bobot(it) }
        assertEquals(
            "Busur empu tidak rata -- ketajamannya justru datang dari penahanan",
            1, bobot.distinct().size
        )
    }

    @Test
    fun `cermin menyelam -- bobot memuncak di lapisan terdalam lalu surut`() {
        val p = BusurProfil.untuk("cermin")!!
        assertEquals(ArahBusur.MENYELAM, p.arah)
        val bobot = (1..5).map { p.bobot(it) }
        assertEquals("Puncak menyelam harus di babak ${p.puncakDi}", bobot.max(), bobot[p.puncakDi - 1])
        assertTrue("Babak 5 harus sudah surut kembali", bobot[4] < bobot[2])
    }

    @Test
    fun `pimpinan melebar -- lebar garis tumbuh monoton, bukan kepekatan yang naik`() {
        val p = BusurProfil.untuk("pimpinan")!!
        assertEquals(ArahBusur.MELEBAR, p.arah)
        val lebar = (1..5).map { p.lebarGaris(it) }
        lebar.zipWithNext().forEach { (a, b) -> assertTrue("Lebar garis tidak tumbuh: $lebar", b > a) }
    }

    @Test
    fun `tabib paling lapang di babak pertama -- aman dulu, diagnosis menyusul`() {
        val p = BusurProfil.untuk("tabib")!!
        assertEquals(ArahBusur.LAMBAT, p.arah)
        assertEquals(
            "Pembaca tabib datang terluka: babak 1 yang wajib dilapangkan, bukan babak diagnosis",
            1, p.babakLapang
        )
        assertTrue("Ruang babak 1 tabib harus lebih lapang dari babak 3", p.ruangAtas(1) > p.ruangAtas(3))
    }

    @Test
    fun `puncak berdiri sendiri -- tak ada babak lain yang menyamai kepekatannya`() {
        // DATAR sengaja tanpa puncak visual; MENURUN dipimpin penurunannya dan
        // menandai puncak lewat tipografi, bukan alpha. Sisanya wajib menonjol.
        semuaHost.map { it to BusurProfil.untuk(it)!! }
            .filter { (_, p) -> p.arah != ArahBusur.DATAR && p.arah != ArahBusur.MENURUN }
            .forEach { (id, p) ->
                val bobot = (1..5).map { p.bobot(it) }
                val puncak = bobot[p.puncakDi - 1]
                bobot.forEachIndexed { i, b ->
                    if (i + 1 != p.puncakDi) assertTrue(
                        "'$id' babak ${i + 1} ($b) menyamai/melampaui puncak B${p.puncakDi} ($puncak) -- " +
                            "puncaknya kehilangan tempat berdiri",
                        b < puncak
                    )
                }
            }
    }

    @Test
    fun `babak lima selalu koda -- tak pernah jadi babak paling pekat`() {
        semuaHost.forEach { id ->
            val p = BusurProfil.untuk(id)!!
            val bobot = (1..5).map { p.bobot(it) }
            if (p.arah == ArahBusur.DATAR) {
                assertEquals("empu rata: babak 5 setara sisanya", bobot.max(), bobot[4])
            } else {
                assertTrue(
                    "'$id' menutup pada kepekatan tertinggi (${bobot[4]}) -- refleksi penutup " +
                        "itu koda, bukan klimaks",
                    bobot[4] < bobot.max()
                )
            }
        }
    }

    @Test
    fun `comblang memuncak di penyatuan, bukan di gesekan`() {
        val p = BusurProfil.untuk("comblang")!!
        assertEquals(
            "Pembaca comblang datang berharap -- memuncakkan drama di titik gesek (babak 3) " +
                "membuat mereka berhenti membaca",
            4, p.puncakDi
        )
    }

    // ===================== Pementasan: penanda benar-benar dirender =====================

    @Test
    fun `ke-35 penanda babak dirender -- lima per host, bukan sekadar komentar`() {
        val total = Regex("""PenandaBabak\(dukunId = "\w+", nomor = \d\)""").findAll(viewsSource).count()
        assertEquals("Harus 7 host x 5 babak", 35, total)
        semuaHost.forEach { id ->
            val n = Regex("""PenandaBabak\(dukunId = "$id", nomor = \d\)""").findAll(viewsSource).count()
            assertEquals("Penanda babak host '$id'", 5, n)
            (1..5).forEach { b ->
                assertTrue(
                    "Penanda babak $b host '$id' tidak dirender",
                    viewsSource.contains("""PenandaBabak(dukunId = "$id", nomor = $b)""")
                )
            }
        }
    }

    @Test
    fun `ornamen pembatas bab akhirnya terpakai -- jangan biarkan mati lagi`() {
        // Sebelum susulan ini `KelyraIconRegistry.ornamen()` punya NOL pemanggil:
        // tujuh ornamen dibuat untuk memisah babak lalu tak pernah disambung.
        val busurSource = readSourceOrFail("src/main/java/com/example/kelyra/ui/components/BusurProfil.kt")
        assertTrue(
            "ornamen() kembali tanpa pemanggil -- penanda babak kehilangan identitas per host",
            busurSource.contains("KelyraIconRegistry.ornamen(dukunId)")
        )
        semuaHost.forEach { assertNotNull("Ornamen hilang untuk '$it'", KelyraIconRegistry.ornamen(it)) }
    }
}
