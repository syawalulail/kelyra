package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.concurrent.ExecutionException

/**
 * TAHAP XXIV (FASE 81, docs/RENCANA_BACKEND_UTAMA.md) — transaksi wallet atomik
 * lintas-perangkat lewat `Firestore.runTransaction`.
 *
 * ⚠️ **Batas cakupan, sama jujurnya seperti FASE 37/38 sebelum ini**:
 * `debitSaldoAtomik`/`kreditSaldoAtomik`/`debitSaldoDenganFallback` sendiri
 * (yang benar-benar memanggil `FirebaseFirestore`) TIDAK bisa diuji langsung
 * di sini -- proyek ini tidak punya mocking framework maupun Robolectric,
 * `FirebaseFirestore`/`Transaction` adalah kelas SDK Android yang tidak bisa
 * dipanggil di JVM murni. "Selesai bila" asli fase ini (simulasi dua
 * "perangkat" lewat 2 coroutine paralel) TIDAK tercapai di sesi ini --
 * batas yang sama seperti `KelyraRepository`'s seluruh logika
 * jaringan/uang lain sejak awal proyek (`performConsultation` dkk. sendiri
 * juga tidak pernah diuji unit).
 *
 * Yang BISA & sungguh diuji nyata di sini: [akarPenyebabAsli] -- fungsi
 * MURNI (tanpa jaringan/DB) yang jadi PERBAIKAN BUG NYATA yang ditemukan
 * sambil menulis fase ini (`Tasks.await()` membungkus galat asli dalam
 * `ExecutionException`, dikonfirmasi resmi dari
 * developers.google.com/android/guides/tasks, 2026-09-02) -- tanpa
 * pembongkaran ini, `debitSaldoAtomik` akan SELALU salah mengira "saldo
 * kurang" sebagai "server tidak terjangkau", diam-diam melewati pemeriksaan
 * atomik lintas-perangkat yang jadi TUJUAN UTAMA fase ini. Lihat doc
 * comment `akarPenyebabAsli` untuk detail lengkap.
 */
class Fase81TransaksiAtomikTest {

    // ======================= akarPenyebabAsli =======================

    @Test
    fun `exception biasa (bukan ExecutionException) dikembalikan apa adanya`() {
        val asli = IllegalStateException("galat biasa")
        assertSame(asli, akarPenyebabAsli(asli))
    }

    @Test
    fun `ExecutionException dibongkar, mengembalikan cause aslinya`() {
        val penyebabAsli = SaldoTidakCukupUntukTransaksiUjiCoba()
        val terbungkus = ExecutionException(penyebabAsli)
        assertSame(penyebabAsli, akarPenyebabAsli(terbungkus))
    }

    @Test
    fun `ExecutionException tanpa cause (edge case) tidak menimbulkan NPE, jatuh ke exception pembungkusnya sendiri`() {
        val terbungkusTanpaCause = ExecutionException("tanpa penyebab", null)
        // ExecutionException(msg, null).cause == null -- akarPenyebabAsli harus
        // tetap mengembalikan SESUATU (exception pembungkusnya sendiri), bukan
        // melempar NullPointerException.
        val hasil = akarPenyebabAsli(terbungkusTanpaCause)
        assertSame(terbungkusTanpaCause, hasil)
    }

    @Test
    fun `pengelolaan HasilDebitAtomik bergantung pada pembongkaran ini -- diverifikasi lewat pola persis yang dipakai debitSaldoAtomik`() {
        // Meniru PERSIS logika `if (akarPenyebabAsli(e) is SaldoTidakCukupUntukTransaksi)`
        // di debitSaldoAtomik -- kalau logika INI benar, cabang aslinya (yang tidak
        // bisa dipanggil langsung tanpa Firestore nyata) juga benar, karena isinya
        // sama persis.
        val kasusSaldoKurang: Exception = ExecutionException(SaldoTidakCukupUntukTransaksiUjiCoba())
        val kasusOffline: Exception = ExecutionException(RuntimeException("UNAVAILABLE"))

        assertTrue(akarPenyebabAsli(kasusSaldoKurang) is SaldoTidakCukupUntukTransaksiUjiCoba)
        assertFalse(akarPenyebabAsli(kasusOffline) is SaldoTidakCukupUntukTransaksiUjiCoba)
    }

    // ======================= Penjaga teks sumber =======================
    // AuthRepository.kt punya salinan bug & perbaikan yang IDENTIK (dua tempat
    // terpisah, akar penyebab sama) -- tidak bisa diuji langsung dari sini
    // (fungsinya `private` di kelas lain), jadi diverifikasi lewat pemindaian
    // teks sumber bahwa PERBAIKANNYA benar-benar ada di kedua tempat yang
    // memakai Tasks.await() dengan pengecekan tipe exception (petakanGalat,
    // deleteAccount) -- pola yang sama dipakai FASE 61-63 untuk memverifikasi
    // seluruh call site benar-benar bermigrasi.
    private fun bacaAuthRepositorySource(): String {
        val kandidat = listOf(
            "app/src/main/java/com/example/kelyra/data/repository/AuthRepository.kt",
            "../app/src/main/java/com/example/kelyra/data/repository/AuthRepository.kt",
            "kelyravGemini-main/app/src/main/java/com/example/kelyra/data/repository/AuthRepository.kt"
        )
        for (path in kandidat) {
            val f = File(path)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("AuthRepository.kt tidak ditemukan di kandidat path mana pun: $kandidat")
    }

    @Test
    fun `AuthRepository petakanGalat membongkar ExecutionException sebelum mencocokkan tipe`() {
        val src = bacaAuthRepositorySource()
        assertTrue(
            "petakanGalat harus memanggil akarPenyebab() sebelum blok when -- tanpa ini, catch (e: FirebaseAuthXxxException) tidak pernah cocok",
            Regex("""private fun petakanGalat.*?akarPenyebab\(e\)""", RegexOption.DOT_MATCHES_ALL).containsMatchIn(src)
        )
    }

    @Test
    fun `AuthRepository deleteAccount membongkar ExecutionException sebelum mengecek FirebaseAuthRecentLoginRequiredException`() {
        val src = bacaAuthRepositorySource()
        assertTrue(
            "deleteAccount harus memakai akarPenyebab(e) is FirebaseAuthRecentLoginRequiredException, BUKAN catch (e: FirebaseAuthRecentLoginRequiredException) terpisah (tidak pernah cocok)",
            src.contains("akarPenyebab(e) is FirebaseAuthRecentLoginRequiredException")
        )
        // ⚠️ Percobaan pertama tes ini memakai src.contains(...) mentah -- GAGAL,
        // karena doc comment fix-nya SENDIRI mengutip pola lama ini sebagai
        // penjelasan sejarah ("Dulu ditulis sebagai `catch (e:
        // FirebaseAuthRecentLoginRequiredException)`..."), bukan kode nyata.
        // Diperbaiki dengan memeriksa per-BARIS, mengecualikan baris komentar --
        // pola sama seperti bug pemindaian teks yang ketahuan lewat pengujian
        // nyata di Fase92BukaAppTest.kt (indexOf mentah salah tangkap comment).
        val barisKodeNyata = src.lines().filter { baris ->
            baris.contains("catch (e: FirebaseAuthRecentLoginRequiredException)") &&
                !baris.trim().startsWith("//") && !baris.trim().startsWith("*")
        }
        assertTrue(
            "jangan kembali ke pola lama 'catch (e: FirebaseAuthRecentLoginRequiredException)' sebagai KODE NYATA " +
                "(bukan sekadar disebut di komentar) -- pola itu TIDAK PERNAH cocok akibat pembungkusan ExecutionException. " +
                "Ditemukan sebagai kode nyata di baris: $barisKodeNyata",
            barisKodeNyata.isEmpty()
        )
    }
}

/** Penanda uji lokal -- SENGAJA bukan `SaldoTidakCukupUntukTransaksi` yang asli
 *  (itu `private` di KelyraRepository.kt, tidak terjangkau dari sini) -- tes di
 *  atas menguji MEKANISME pembongkaran `akarPenyebabAsli`, bukan tipe
 *  exception yang spesifik (itu murni penanda, isinya tidak dibaca sama sekali). */
private class SaldoTidakCukupUntukTransaksiUjiCoba : Exception()
