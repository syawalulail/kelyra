package com.example.kelyra.data.repository

import com.example.kelyra.data.model.PaymentGatewaySettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Susulan 2026-09-03 — audit "pastikan sistem update app dan maintenance app
 * bisa berjalan... jangan mengarang" menemukan `forceUpdateEnabled`/
 * `minimumAppVersion` tersimpan tapi TIDAK PERNAH dibaca untuk memblokir apa
 * pun sebelum susulan ini. Cakupan tes: dua fungsi MURNI di
 * `KelyraRepository.Companion` — [KelyraRepository.bandingkanVersi] (tidak
 * menyentuh Firestore/Context sama sekali) dan [KelyraRepository.wajibUpdatePaksa]
 * (murni membaca field `PaymentGatewaySettings`, tidak memanggil
 * `BuildConfig.VERSION_NAME` secara langsung di tes ini -- nilai sungguhannya
 * baru relevan saat dijalankan nyata di app, di sini cukup diuji lewat
 * `bandingkanVersi` yang jadi dasarnya).
 */
class AppUpdateVersionCompareTest {

    @Test
    fun `versi sama persis dianggap sama`() {
        assertEquals(0, KelyraRepository.bandingkanVersi("1.1.0", "1.1.0"))
    }

    @Test
    fun `versi lebih rendah mengembalikan negatif`() {
        assertTrue(KelyraRepository.bandingkanVersi("1.0.0", "1.1.0") < 0)
        assertTrue(KelyraRepository.bandingkanVersi("2.5.0", "2.6.0") < 0)
    }

    @Test
    fun `versi lebih tinggi mengembalikan positif`() {
        assertTrue(KelyraRepository.bandingkanVersi("1.1.0", "1.0.0") > 0)
    }

    @Test
    fun `perbandingan NUMERIK per segmen, bukan leksikografis -- jebakan klasik`() {
        // Jebakan klasik: perbandingan STRING akan salah menilai "1.10.0" < "1.9.0"
        // (karakter '1' < '9' secara leksikografis). Perbandingan numerik per
        // segmen wajib benar: 10 > 9.
        assertTrue(
            "1.10.0 wajib dinilai LEBIH BESAR dari 1.9.0 (10 > 9 secara numerik, " +
                "bukan '1' < '9' secara leksikografis)",
            KelyraRepository.bandingkanVersi("1.10.0", "1.9.0") > 0
        )
    }

    @Test
    fun `jumlah segmen boleh beda -- 1_2 dan 1_2_0 dianggap sama`() {
        assertEquals(0, KelyraRepository.bandingkanVersi("1.2", "1.2.0"))
        assertEquals(0, KelyraRepository.bandingkanVersi("1.2.0", "1.2"))
    }

    @Test
    fun `segmen bukan angka diperlakukan sebagai 0, bukan melempar galat`() {
        assertEquals(0, KelyraRepository.bandingkanVersi("1.x.0", "1.0.0"))
    }

    @Test
    fun `wajibUpdatePaksa false kalau forceUpdateEnabled mati, walau versi jauh di bawah minimum`() {
        val setelan = PaymentGatewaySettings(forceUpdateEnabled = false, minimumAppVersion = "99.0.0")
        assertFalse(KelyraRepository.wajibUpdatePaksa(setelan))
    }

    @Test
    fun `wajibUpdatePaksa false kalau minimumAppVersion kosong, walau forceUpdateEnabled aktif`() {
        val setelan = PaymentGatewaySettings(forceUpdateEnabled = true, minimumAppVersion = "")
        assertFalse(
            "minimumAppVersion kosong wajib diperlakukan sebagai 'belum diset', bukan " +
                "'versi 0.0.0' yang akan membuat SEMUA APK dianggap sudah cukup baru",
            KelyraRepository.wajibUpdatePaksa(setelan)
        )
    }

    @Test
    fun `wajibUpdatePaksa true saat forceUpdateEnabled aktif DAN minimumAppVersion di atas versi terpasang`() {
        // BuildConfig.VERSION_NAME (app/build.gradle.kts) = "1.1.0" saat tes ini ditulis.
        val setelan = PaymentGatewaySettings(forceUpdateEnabled = true, minimumAppVersion = "99.0.0")
        assertTrue(
            "minimumAppVersion \"99.0.0\" jauh di atas versi APK manapun yang wajar -- " +
                "wajibUpdatePaksa wajib true",
            KelyraRepository.wajibUpdatePaksa(setelan)
        )
    }

    @Test
    fun `wajibUpdatePaksa false saat minimumAppVersion di bawah atau sama dengan versi terpasang`() {
        val setelan = PaymentGatewaySettings(forceUpdateEnabled = true, minimumAppVersion = "0.0.1")
        assertFalse(KelyraRepository.wajibUpdatePaksa(setelan))
    }
}
