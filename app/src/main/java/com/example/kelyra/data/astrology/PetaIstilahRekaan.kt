package com.example.kelyra.data.astrology

/**
 * FASE 6.1 — kosakata "metode" rekaan per host, ditempel ke prompt Tahap 3 masing-masing
 * karakter agar setiap kali naskah perlu merujuk lima konsep mekanis (hari+pasaran lahir,
 * bobot total, poros diri, siklus panjang, lingkungan menguntungkan), yang keluar adalah
 * istilah rekaan milik host itu sendiri — bukan istilah aslinya, dan tidak dipinjam dari
 * pusaka host lain (lihat [validasiSilang]).
 *
 * Ini bukan penyembunyian lewat instruksi semata: [KelyraDeterministicKnowledgeEngine]
 * (FASE 4/5) sudah tidak pernah mengirim istilah aslinya sama sekali. Peta ini memberi AI
 * kosakata pengganti yang KONSISTEN per host, supaya ia tidak terpaksa mengarang istilah baru
 * tiap kali (yang berisiko konsisten SALAH — misalnya meminjam kata "elemen").
 */
internal object PetaIstilahRekaan {

    data class Istilah(
        /** hari + pasaran kelahiran */
        val putaranHari: String,
        /** bobot / jumlah total */
        val bobotTotal: String,
        /** poros / inti watak diri */
        val porosDiri: String,
        /** siklus / putaran jangka panjang */
        val siklusPanjang: String,
        /** lingkungan / kondisi yang menguntungkan */
        val lingkunganUntung: String
    )

    val CERMIN = Istilah(
        putaranHari = "putaran cermin",
        bobotTotal = "berat sukma",
        porosDiri = "pancer",
        siklusPanjang = "putaran panjang",
        lingkunganUntung = "lahan subur laku"
    )
    val COMBLANG = Istilah(
        putaranHari = "simpul benang",
        bobotTotal = "berat ikatan",
        porosDiri = "watak inti",
        siklusPanjang = "musim benang",
        lingkunganUntung = "lahan tumbuh"
    )
    val SINYAL = Istilah(
        putaranHari = "letak bintang lahir",
        bobotTotal = "terang bintang",
        porosDiri = "bintang utama",
        siklusPanjang = "putaran langit",
        lingkunganUntung = "angin pikat"
    )
    val TABIB = Istilah(
        putaranHari = "pangkal benang",
        bobotTotal = "kepekatan",
        porosDiri = "warna dasar",
        siklusPanjang = "putaran tenun",
        lingkunganUntung = "udara sejuk"
    )
    val PIMPINAN = Istilah(
        putaranHari = "arah angin lahir",
        bobotTotal = "bobot langkah",
        porosDiri = "pohon leluhur",
        siklusPanjang = "putaran musim",
        lingkunganUntung = "padang aman"
    )
    val SAUDAGAR = Istilah(
        putaranHari = "rasi berangkat",
        bobotTotal = "muatan",
        porosDiri = "bintang penunjuk",
        siklusPanjang = "putaran pelayaran",
        lingkunganUntung = "angin buritan"
    )
    val EMPU = Istilah(
        putaranHari = "cap pembukaan",
        bobotTotal = "nilai awal",
        porosDiri = "bahan tempaan",
        siklusPanjang = "putaran buku",
        lingkunganUntung = "bengkel yang pas"
    )

    /** Semua tujuh, untuk verifikasi tabel (tidak ada istilah kembar antar host). */
    val SEMUA: Map<String, Istilah> = linkedMapOf(
        "cermin" to CERMIN,
        "comblang" to COMBLANG,
        "sinyal" to SINYAL,
        "tabib" to TABIB,
        "pimpinan" to PIMPINAN,
        "saudagar" to SAUDAGAR,
        "empu" to EMPU
    )

    /** Blok teks siap tempel ke prompt Tahap 3 host bersangkutan. */
    fun blokUntuk(istilah: Istilah): String = """
KOSAKATA METODE WAJIB (dipakai setiap kali naskah perlu merujuk hal berikut — JANGAN pernah
memakai istilah teknis aslinya untuk konsep-konsep ini):
- Hari & pasaran kelahiran -> sebut "${istilah.putaranHari}"
- Bobot/jumlah total -> sebut "${istilah.bobotTotal}"
- Poros/inti watak diri -> sebut "${istilah.porosDiri}"
- Siklus/putaran jangka panjang -> sebut "${istilah.siklusPanjang}"
- Lingkungan/kondisi yang menguntungkan -> sebut "${istilah.lingkunganUntung}"
""".trimIndent()

    /** Semua nilai istilah dari satu host, untuk pengujian. */
    fun nilaiSemua(istilah: Istilah): List<String> = listOf(
        istilah.putaranHari, istilah.bobotTotal, istilah.porosDiri,
        istilah.siklusPanjang, istilah.lingkunganUntung
    )
}
