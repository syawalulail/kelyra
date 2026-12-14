package com.example.kelyra.data.payment

import com.example.kelyra.data.model.PackageDef
import java.util.Locale

/**
 * Susulan 2026-09-04 -- "bisakah harga tiket diatur per regional? indonesia dan
 * non indonesia" (permintaan pemilik, ditambahkan setelah verifikasi PackageDef
 * lama cuma punya satu harga datar).
 *
 * Deteksi region SENGAJA dijaga sebagai sinyal, bukan kepastian -- `Locale`
 * perangkat bisa keliru (VPN, turis, HP disetel bahasa/wilayah lain dari lokasi
 * asli). Karena itu semua fungsi di sini murni & bisa diuji tanpa Android SDK,
 * sesuai fakta baku #5 di memory proyek: logika murni diekstrak & diuji
 * langsung, ketergantungan Android (di sini cuma `Locale.getDefault()`,
 * bukan Context) diungkap terpisah lewat [regionSaatIni].
 */
object RegionPricing {

    /** Kode negara ISO 3166-1 alpha-2 yang dianggap "Indonesia" untuk tarif domestik. */
    private const val KODE_NEGARA_INDONESIA = "ID"

    /**
     * Murni & bisa diuji: apakah kode negara (biasanya dari `Locale.getCountry()`)
     * menunjukkan Indonesia. Kosong/blank dianggap BUKAN Indonesia (gagal aman ke
     * sisi yang tidak pernah menyembunyikan MIDTRANS -- lihat pemanggil di
     * `PaymentCheckoutDialog`/`WalletScreen`, keduanya tidak pernah menyembunyikan
     * gerbang manapun, cuma mengganti harga & tab bawaan).
     */
    internal fun apakahIndonesia(kodeNegara: String): Boolean =
        kodeNegara.trim().equals(KODE_NEGARA_INDONESIA, ignoreCase = true)

    /** Kode negara ISO 3166-1 alpha-2 mentah dari locale device -- TITIK
     * SATU-SATUNYA di seluruh berkas ini yang menyentuh `Locale` Android, dipanggil
     * SEKALI saja (mis. di init `KelyraRepository`), hasilnya disimpan sebagai nilai
     * biasa lalu diteruskan ke [apakahIndonesia]/[bahasaBawaanDariNegara] -- bukan
     * dibaca ulang tiap kali (locale device praktis tidak berubah selama sesi
     * aplikasi berjalan). */
    fun kodeNegaraSaatIni(): String = Locale.getDefault().country

    fun regionSaatIni(): Boolean = apakahIndonesia(kodeNegaraSaatIni())

    /**
     * Susulan 2026-09-04 -- "jika lokasi india, bahasa default Hindi; begitu juga
     * cina, bahasa default Mandarin. HANYA bahasa saja" -- perluasan dari
     * `bahasaBawaan(Boolean)` sebelumnya (kini digantikan, cuma ID vs non-ID),
     * SENGAJA fungsi TERPISAH dari [apakahIndonesia]/region harga: pemetaan ini
     * TIDAK PERNAH memengaruhi `isIndonesiaRegion`/harga regional sama sekali,
     * murni bahasa. Cakupan cuma 3 negara + 1 bawaan umum karena app cuma
     * punya 4 bahasa (id/en/zh/hi -- lihat `KelyraStrings`/`toggleLanguage`),
     * negara lain jatuh ke Inggris sebagai bahasa internasional paling umum.
     * Bawaan AWAL saja -- pengguna selalu bebas mengganti manual kapan saja
     * lewat `switchLanguage`/`toggleLanguage`, ini bukan penguncian.
     */
    fun bahasaBawaanDariNegara(kodeNegara: String): String {
        return when (kodeNegara.trim().uppercase()) {
            KODE_NEGARA_INDONESIA -> "id"
            "IN" -> "hi"
            "CN" -> "zh"
            else -> "en"
        }
    }

    /**
     * Harga/label/mata-uang yang SEHARUSNYA ditampilkan untuk [pkg], murni berdasar
     * region terdeteksi -- TIDAK memperhitungkan gerbang pembayaran apa pun.
     * Jatuh balik ke harga domestik (`price`/`priceLabel`/`currency`) bila: (a)
     * region terdeteksi Indonesia, ATAU (b) admin belum mengisi harga
     * internasionalnya (`priceIntl<=0` atau `priceLabelIntl` kosong) -- supaya paket
     * lama yang belum disentuh admin tetap tampil identik seperti sebelum fase ini.
     */
    fun hargaRegional(pkg: PackageDef, indonesia: Boolean): Triple<Double, String, String> {
        val adaHargaIntl = pkg.priceIntl > 0.0 && pkg.priceLabelIntl.isNotBlank()
        return if (!indonesia && adaHargaIntl) {
            Triple(pkg.priceIntl, pkg.priceLabelIntl, pkg.currencyIntl)
        } else {
            Triple(pkg.price, pkg.priceLabel, pkg.currency)
        }
    }

    /**
     * Sama seperti [hargaRegional], tapi sadar gerbang: MIDTRANS SELALU memakai
     * harga domestik apa pun region terdeteksi -- QRIS/VA/e-wallet Midtrans cuma
     * bisa memproses Rupiah, jadi tidak ada "harga Midtrans non-Indonesia" yang
     * bermakna. Hanya GOOGLE_PLAY (dan tampilan sebelum gerbang dipilih, lewat
     * [hargaRegional] langsung) yang benar-benar mengikuti region.
     */
    fun hargaUntukGerbang(pkg: PackageDef, indonesia: Boolean, gateway: String): Triple<Double, String, String> {
        if (gateway.equals("MIDTRANS", ignoreCase = true)) {
            return Triple(pkg.price, pkg.priceLabel, pkg.currency)
        }
        return hargaRegional(pkg, indonesia)
    }
}
