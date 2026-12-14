package com.example.kelyra.data.repository

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * TAHAP XXVII (FASE 92, docs/RENCANA_BACKEND_UTAMA.md) — "rakit utuh proses
 * buka app": kontrak TAHAP 1 (LOADING, cache lokal) → TAHAP 2 (CARI UPDATE)
 * → TAHAP 3 (SINKRONISASI, listener Firestore) yang ditulis lengkap di FASE
 * 70, diisi bertahap oleh FASE 74-82, diverifikasi DI SINI sebagai satu alur,
 * bukan potongan-potongan.
 *
 * ⚠️ **Batas cakupan, sama jujurnya seperti seluruh tes TAHAP XXV**:
 * `KelyraRepository.loadFromPreferences()` butuh `Context`/Room/Firebase
 * nyata, `MainActivity` ber-`@Composable` — keduanya tidak bisa dijalankan di
 * JVM unit test biasa. Cakupan tes ini pemindaian sumber (source-as-text),
 * pola sama seperti tes busur UI FASE 52-58/67/68 — memverifikasi STRUKTUR
 * kode (urutan, kehadiran, kesimetrisan pola), bukan PERILAKU RUNTIME
 * sungguhan. "Firestore disimulasikan tidak terjangkau dari awal sampai
 * akhir" (poin ketiga "Selesai bila" asli fase ini) diverifikasi lewat AUDIT
 * MANUAL baris-demi-baris (dicatat di plan doc, bukan di sini) atas keempat
 * pola panggilan Firestore yang dipakai proyek ini (listener, tulis tunggal,
 * hapus tunggal, tulis batch/semai) — tidak lewat mock (proyek ini tanpa
 * mocking framework), sama batasnya seperti FASE 87.
 *
 * ⚠️ **Bukan verifikasi kelengkapan kontrak FASE 70 — cuma verifikasi bagian
 * yang SUDAH dibangun.** Satu celah nyata ditemukan sambil menyusun fase ini
 * (dicatat di plan doc, BUKAN diperbaiki di sini -- di luar cakupan audit/tes):
 * TAHAP 2 (CARI UPDATE) di kode SUNGGUHAN cuma menampilkan toast "pembaruan
 * tersedia", TIDAK PERNAH benar-benar memblokir app saat `appCurrentVersion`
 * di bawah `minimumAppVersion` seperti yang kontrak FASE 70 minta ("WAJIB
 * update... dialog blocking"). Tes di bawah TIDAK menguji perilaku block itu
 * (karena memang belum ada) -- cuma menguji bahwa TAHAP 2 nyata dipanggil.
 */
class Fase92BukaAppTest {

    private fun bacaSumber(namaBerkas: String, path: String): String {
        val kandidat = listOf(
            "app/src/main/java/com/example/kelyra/$path",
            "../app/src/main/java/com/example/kelyra/$path",
            "kelyravGemini-main/app/src/main/java/com/example/kelyra/$path"
        )
        for (p in kandidat) {
            val f = File(p)
            if (f.exists()) return f.readText()
        }
        throw AssertionError("$namaBerkas tidak ditemukan di kandidat path mana pun: $kandidat")
    }

    private fun bacaKelyraRepository() = bacaSumber("KelyraRepository.kt", "data/repository/KelyraRepository.kt")
    private fun bacaMainActivity() = bacaSumber("MainActivity.kt", "MainActivity.kt")

    // ======================= TAHAP 1 -> TAHAP 3, urutan =======================

    @Test
    fun `TAHAP 3 (attachRemoteConfigListener) dipanggil SESUDAH TAHAP 1 (muat cache lokal SharedPreferences)`() {
        val src = bacaKelyraRepository()
        val posisiMuatCacheLokal = src.indexOf("val json = Json { ignoreUnknownKeys = true; isLenient = true; coerceInputValues = true }")
        assertTrue("Muat cache lokal (TAHAP 1) harus ditemukan", posisiMuatCacheLokal >= 0)
        // Cari kemunculan SESUDAH titik cache-lokal -- bukan kemunculan PERTAMA
        // di seluruh berkas, yang bisa saja cuma referensi di doc comment jauh
        // lebih awal (persis begitu -- ada penjelasan "attachRemoteConfigListener()/
        // tulisPaymentSettingsKeFirestore() di bawah" di komentar dekat deklarasi
        // _paymentSettings, jauh sebelum loadFromPreferences() sendiri).
        val posisiPanggilanNyata = src.indexOf("attachRemoteConfigListener()", startIndex = posisiMuatCacheLokal)
        assertTrue(
            "Panggilan NYATA attachRemoteConfigListener() (TAHAP 3, bukan cuma disebut di komentar) " +
                "harus ada SESUDAH TAHAP 1 (muat cache lokal) -- kontrak FASE 70: UI harus bisa tampil " +
                "dari cache SEBELUM listener sempat menjawab",
            posisiPanggilanNyata > posisiMuatCacheLokal
        )
    }

    @Test
    fun `keenam listener bersama (FASE 74-77, 82) semuanya terpasang di loadFromPreferences`() {
        val src = bacaKelyraRepository()
        val listenerWajib = listOf(
            "attachRemoteConfigListener()",
            "attachDukunsListener()",
            "attachKnowledgeListener()",
            "attachPackagesListener()",
            "attachMissionsListener()",
            "attachPromoCodesListener()"
        )
        listenerWajib.forEach { pemanggilan ->
            assertTrue("$pemanggilan wajib dipanggil dari loadFromPreferences (TAHAP 3)", src.contains(pemanggilan))
        }
    }

    @Test
    fun `pemulihan sesi Firebase Auth (bug FASE 79) tetap dicoba LEBIH DULU sebelum jalur Room lama`() {
        val src = bacaKelyraRepository()
        val posisiPulihFirebase = src.indexOf("authRepository.pulihkanSesiTersimpan(")
        val posisiJalurRoomLama = src.indexOf("val savedActiveUserId = p.getString(\"kelyra_active_user_id\", null)")
        assertTrue("Pemulihan sesi Firebase Auth harus ditemukan", posisiPulihFirebase >= 0)
        assertTrue("Jalur mundur Room lama harus ditemukan", posisiJalurRoomLama >= 0)
        assertTrue(
            "Firebase Auth WAJIB dicoba lebih dulu -- kalau urutan ini terbalik lagi, bug FASE 79 " +
                "(pengguna terlihat logout tiap app dibuka ulang) akan kembali",
            posisiPulihFirebase < posisiJalurRoomLama
        )
    }

    // ======================= Listener: kesimetrisan pemeriksaan galat =======================

    @Test
    fun `SETIAP addSnapshotListener di KelyraRepository memeriksa error LEBIH DULU sebelum apa pun lain`() {
        val src = bacaKelyraRepository()
        val jumlahListener = Regex("""\.addSnapshotListener \{ snapshot, error ->""").findAll(src).count()
        val jumlahPemeriksaanError = Regex("""if \(error != null""").findAll(src).count()
        assertTrue("Harus ada minimal satu addSnapshotListener di KelyraRepository", jumlahListener > 0)
        assertEquals(
            "Jumlah addSnapshotListener HARUS sama dengan jumlah 'if (error != null' -- kalau tidak, " +
                "ada listener baru yang lupa memeriksa galat sebelum memproses snapshot (disiplin luring FASE 28)",
            jumlahListener, jumlahPemeriksaanError
        )
    }

    // ======================= TAHAP 2 (CARI UPDATE) =======================

    @Test
    fun `TAHAP 2 -- checkForUpdatesAndSync dipanggil saat app dibuka (MainActivity, isInitialLaunch=true)`() {
        val src = bacaMainActivity()
        assertTrue(
            "MainActivity wajib memanggil checkForUpdatesAndSync(isInitialLaunch = true) saat app dibuka " +
                "-- ini TAHAP 2 kontrak FASE 70",
            src.contains("viewModel.checkForUpdatesAndSync(isInitialLaunch = true)")
        )
    }

    @Test
    fun `TAHAP 2 dipanggil dari dalam LaunchedEffect(Unit) -- sekali saat masuk komposisi, bukan tiap rekomposisi`() {
        val src = bacaMainActivity()
        val blokLaunchedEffect = Regex(
            """LaunchedEffect\(Unit\)\s*\{[^}]*checkForUpdatesAndSync\(isInitialLaunch = true\)[^}]*\}""",
            RegexOption.DOT_MATCHES_ALL
        )
        assertTrue(
            "checkForUpdatesAndSync(isInitialLaunch = true) harus berada DI DALAM LaunchedEffect(Unit) " +
                "-- kalau tidak, bisa terpanggil berulang tiap rekomposisi, bukan sekali per sesi app",
            blokLaunchedEffect.containsMatchIn(src)
        )
    }
}
