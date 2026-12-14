package com.example.kelyra.data.model

import kotlinx.serialization.Serializable
import kotlinx.serialization.SerialName

@Serializable
data class Dukun(
    val dukunId: String,
    val host: String,
    val test: String,
    val img: String,
    val ring: String = "#8B5CF6",
    val costKind: String = "tiket",
    val costN: Int = 1,
    val needsTarget: Boolean = false,
    val greet: String,
    val ask: String,
    val desc: String,
    val gets: List<String> = emptyList(),
    val active: Boolean = true,
    val sortOrder: Int = 0,
    val title: String = "The Pattern Reader",
    val energy: String = "Tenang, hangat, penuh wibawa",
    val trait: String = "Bijak, sedikit nyinyir, tapi sangat peduli",
    val motto: String = "Setiap pola punya cerita, dan setiap cerita punya jalan.",
    val artifactName: String = "Roda Tiga Puluh Lima Hari",
    val artifactDesc: String = "Melihat lapisan waktu, energi hari, dan pola yang tersembunyi.",
    val culture: String = "Kasepuhan Jawa",
    val cardSummary: String = "",
    val notGets: List<String> = emptyList(),
    val premiumTeaser: String = ""
)

@Serializable
data class ReadingResult(
    val title: String = "",
    val summary: String = "",
    val think: String = "",
    val interact: String = "",
    val strengths: List<String> = emptyList(),
    val risks: List<String> = emptyList(),
    val special: String = "",
    val actions: List<String> = emptyList(),
    val conclusion: String = "",
    val disclaimer: String = "",
    // Stage 3 Structured Envelope & Specialized Host Bodies:
    val envelope: KelyraEnvelope? = null,
    val arunaBody: ArunaBody? = null,
    val bomiBody: BomiBody? = null,
    val hoshiBody: HoshiBody? = null,
    val zahraBody: ZahraBody? = null,
    val amanziBody: AmanziBody? = null,
    val siriusBody: SiriusBody? = null,
    val lianBody: LianBody? = null,
    // Susulan 2026-09-03 -- "sudah lebih dari 3x anda bilang fixed tapi selalu
    // terjadi lagi." Akar masalah paling dalam yang ditemukan bukan satu bug
    // tunggal, tapi KETIADAAN CARA MENGAMATI apakah AI sungguh dipanggil atau
    // diam-diam jatuh ke generator luring -- setiap sesi HANYA bisa menebak
    // dari membaca kode, tidak pernah dari bukti panggilan sungguhan (satu-
    // satunya jejak sebelum ini adalah baris Log.e yang tidak pernah dilihat
    // siapa pun). Dua field ini menutup jurang itu -- diisi di SETIAP jalur
    // keluar generateReadingAsync (KelyraAIEngine.kt), disimpan permanen
    // sepersis field lain (Room + Firestore, lewat resultJson yang sudah ada),
    // dan ditampilkan di Statistik Admin supaya lain kali laporan "AI-nya
    // kayak nggak jalan" bisa dijawab dengan angka sungguhan, bukan tebakan.
    val sumberNaskah: String = "ai",
    val sumberNaskahDetail: String? = null
)

// =========================================================================
// STAGE 3 FINAL PROMPT DATA MODELS (ENVELOPE & 7 SPECIALIZED HOST BODIES)
// =========================================================================

@Serializable
data class KelyraEnvelope(
    @SerialName("host_id") val hostId: String = "",
    @SerialName("gelar") val gelar: String = "",
    @SerialName("sapa_pembuka") val sapaPembuka: String = "",
    @SerialName("wangsit") val wangsit: String = "",
    @SerialName("pesan_penutup") val pesanPenutup: String = "",
    @SerialName("kartu_bagikan") val kartuBagikan: KartuBagikan? = null,
    @SerialName("pagar") val pagar: PagarInfo? = null,
    @SerialName("maklumat_tetap") val maklumatTetap: String = "Hasil dibuat untuk hiburan dan refleksi diri. Bukan asesmen psikologis, diagnosis, atau nasihat profesional.",
    // FASE 7 (TAHAP III) — field tersembunyi: TIDAK dibaca oleh XResultView atau
    // ReadingManuscriptFormatter mana pun (keduanya tampil ke pengguna). Hanya dibaca oleh
    // pembuat kartu ramalan (FortuneCardTemplate/FortuneCardDialog). Lihat [SorotanKartu].
    @SerialName("sorotan") val sorotan: SorotanKartu? = null
)

@Serializable
data class KartuBagikan(
    @SerialName("sebutan") val sebutan: String = "",
    @SerialName("kalimat") val kalimat: String = ""
)

/**
 * FASE 7 (TAHAP III) — kalimat-kalimat naskah yang dipilih (BUKAN dikarang ulang) sebagai yang
 * paling layak jadi kutipan kartu ramalan. Menggantikan pola lama: kartu memotong paksa
 * `summary`/`think`/dst dengan `smartTruncateQuote()`, yang sering menghasilkan potongan
 * kalimat yang bukan intisari. Sekarang AI sendiri yang menominasikan kalimat terbaiknya —
 * dari gagasan yang SUDAH ADA di naskah ini, bukan kesimpulan baru (lihat aturan SOROTAN di
 * [KelyraAIEngine.MASTER_SYSTEM_PROMPT]).
 *
 * Field ini sengaja TIDAK dirender di layar konsultasi maupun manuskrip bagikan teks — hanya
 * dibaca oleh pembuat kartu gambar.
 */
@Serializable
data class SorotanKartu(
    @SerialName("kalimat_utama") val kalimatUtama: String = "",
    @SerialName("serpih") val serpih: List<String> = emptyList(),
    @SerialName("nada") val nada: String = "",
    @SerialName("layak_dibagikan") val layakDibagikan: Boolean = true
)


@Serializable
data class PagarInfo(
    @SerialName("bendera") val bendera: List<String> = listOf("none"),
    @SerialName("maklumat") val maklumat: String? = null
)

// =========================================================================
// MODUL BERSAMA (TAHAP VIII) — dipakai lintas host, bukan didefinisikan ulang per host.
//
// FASE 20/21 memasang modul-modul ini di 2 host (Hoshi, Zahra) dulu. TAHAP IX (FASE 22-26)
// merollout ke 5 host sisanya memakai KELAS YANG SAMA ini — hanya field yang menampungnya di
// tiap XBody yang baru, isi/tipenya sudah baku di sini. Semua field bawaan null/kosong supaya
// bacaan lama di DB (dari sebelum modul ini ada) tetap terbuka tanpa kartu kosong.
// =========================================================================

/** MODUL B — Risiko & Ongkos Nyata. Sumber: Kelompok 9 Tahap 2 (field sama persis). */
@Serializable
data class RisikoBilaDibiarkan(
    @SerialName("mekanisme") val mekanisme: String = "",
    @SerialName("ongkos") val ongkos: String = "",
    @SerialName("penghenti") val penghenti: String = ""
)

/** Satu anak tangga latihan bertahap. Dipakai MODUL E dan `latihan_diri` (Hoshi). */
/**
 * Laku harian -- SATU kebiasaan kecil, bukan wejangan dan bukan upacara.
 *
 * Menggantikan ritual ad-hoc yang selama ini berbeda-beda bentuknya tiap host
 * (`laku_merajut` menaruh WAKTU di slot `caranya`, `menenun_ulang` punya `kapan`
 * tapi tanpa cara, `naskah_satu_halaman`/`naskah_siap_pakai` sebenarnya DOKUMEN
 * bukan kebiasaan, dan saudagar tidak punya ritual sama sekali). Hanya cermin
 * (`laku_fajar`) yang sejak awal punya pemicu + cara + tanda sekaligus; bentuk
 * itulah yang dibakukan di sini untuk enam host lainnya.
 *
 * Slot-slotnya mengikuti empat hukum Atomic Habits tanpa menyebut istilahnya:
 * [pemicu] menjadikannya kentara, [lakuDuaMenit] menjadikannya mudah, [tanda]
 * menjadikannya memuaskan, [kalauTerlewat] menjaga satu kali bolong tidak
 * berubah jadi berhenti.
 *
 * ⚠️ [nama] tunduk ATURAN LAKU HARIAN di prompt: dinamai dari PERBUATANNYA,
 * bukan kiasannya -- dan versi Inggrisnya BUKAN terjemahan harfiah. "Laku X"
 * yang berwibawa dalam bahasa Indonesia berubah jadi murahan begitu jadi
 * "The X Ritual".
 */
/**
 * Pembukaan naskah -- tiga hal, persis seperti diminta pemilik proyek: sapaan
 * langsung, sebut keperluannya menurut host ini, lalu pernyataan yang langsung
 * terasa benar tentang kondisi dirinya.
 *
 * [resonansi] adalah lapis "Barnum" yang disengaja. Ketegangannya nyata dan
 * dicatat di sini supaya tidak hilang: pernyataan Barnum menurut definisinya
 * benar untuk hampir semua orang, sementara keluhan tetap proyek ini justru
 * "terasa generik". Yang menyelesaikannya adalah SATU aturan yang dipasang di
 * ATURAN PEMBUKAAN: pernyataan luas hanya boleh muncul bila DIPASANGKAN dengan
 * syarat yang mempersempitnya.
 *
 *   SALAH : "Kadang kau terbuka, kadang tertutup."           <- berlaku semua orang
 *   BENAR : "Kau bisa sangat terbuka -- tapi hanya setelah orang lain lebih
 *            dulu membuktikan dia tak akan memakainya melawanmu."
 *
 * Keduanya "Barnum"; yang kedua terasa seperti dibaca, bukan ditebak.
 *
 * [sapaan] TIDAK BOLEH mengulang `envelope.sapaPembuka` yang sudah dirender di
 * kartu kepala -- itu sapaan suasana, ini sapaan yang menyebut keperluan.
 */
@Serializable
data class Pembukaan(
    @SerialName("sapaan") val sapaan: String = "",
    @SerialName("keperluanmu") val keperluanmu: String = "",
    @SerialName("resonansi") val resonansi: List<String> = emptyList()
)

@Serializable
data class LakuHarian(
    @SerialName("nama") val nama: String = "",
    @SerialName("pemicu") val pemicu: String = "",
    @SerialName("laku_dua_menit") val lakuDuaMenit: String = "",
    @SerialName("laku_penuh") val lakuPenuh: String = "",
    @SerialName("tanda") val tanda: String = "",
    @SerialName("kalau_terlewat") val kalauTerlewat: String = ""
)

@Serializable
data class TanggaLatihanItem(
    @SerialName("jenjang") val jenjang: String = "",
    @SerialName("laku") val laku: String = "",
    @SerialName("tanda_berhasil") val tandaBerhasil: String = ""
)

/** MODUL G — Dua Kutub. Sumber: Kelompok 11 Tahap 2 (field sama persis). */
@Serializable
data class DuaKutubItem(
    @SerialName("kutub_a") val kutubA: String = "",
    @SerialName("kutub_b") val kutubB: String = "",
    @SerialName("kondisi_pemisah") val kondisiPemisah: String = ""
)

/** MODUL H — Yang Kosong Dalam Dirimu. Sumber: kapasitas_kosong Kelompok 10 Tahap 2. */
@Serializable
data class YangKosongDalamDirimu(
    @SerialName("kapasitas_yang_belum_diasah") val kapasitasYangBelumDiasah: String = "",
    @SerialName("cara_meminjamnya_sementara") val caraMeminjamnyaSementara: String = ""
)

/**
 * MODUL D — Tingkat Keyakinan. Sumber: `bukti` di `_jangkar` Tahap 2, DITERUSKAN APA ADANYA
 * (bukan diterjemahkan ulang) — nilai [tingkat] WAJIB salah satu dari "kuat"/"sedang"/
 * "butuh_kondisi_pemisah", persis token yang dipakai [PetaPerilaku] & `_jangkar`. Terjemahan
 * ke label yang dibaca pengguna ("kuat"/"cenderung"/"tergantung kondisi") terjadi di UI
 * (lihat `BadgeKeyakinan` di Stage3HostResultViews.kt), BUKAN di sini — supaya satu sumber
 * kebenaran token, bukan dua kosakata yang bisa berbeda drift dari waktu ke waktu.
 */
@Serializable
data class LencanaKeyakinanItem(
    @SerialName("bagian") val bagian: String = "",
    @SerialName("tingkat") val tingkat: String = ""
)

/** MODUL A varian dua orang — Peta Dua Sumbu + jarak. Sumber: Kelompok 8 & silang Tahap 2. */
@Serializable
data class PetaDuaSumbu(
    @SerialName("tempo_mu") val tempoMu: String = "",
    @SerialName("fokus_mu") val fokusMu: String = "",
    @SerialName("tempo_dia") val tempoDia: String = "",
    @SerialName("fokus_dia") val fokusDia: String = "",
    @SerialName("jarak_dan_gesekannya") val jarakDanGesekannya: String = ""
)

/** MODUL C — Cermin Silang. Sumber: field silang Kelompok "silang" Tahap 2 (dua orang saja). */
@Serializable
data class CerminSilang(
    @SerialName("yang_ia_cari") val yangIaCari: String = "",
    @SerialName("yang_kau_bawa_tanpa_sadar") val yangKauBawaTanpaSadar: String = "",
    @SerialName("bisa_dilenturkan") val bisaDilenturkan: String = "",
    @SerialName("harus_diterima") val harusDiterima: String = "",
    @SerialName("jalan_tengahnya") val jalanTengahnya: String = ""
)

/**
 * MODUL I — Empat Lensa. Sumber: V_RANAH_1..4 di DATA_PRIMER (FASE 15/T3 — empat ranah
 * dari naYin: warisan/pertumbuhan/poros diri/buah karya). WAJIB dibaca sebagai empat SUDUT
 * PANDANG atas orang yang sama, bukan empat fase usia berurutan (larangan klaim waktu tetap
 * berlaku — lihat DILARANG klaim usia di FASE 15/20/21).
 */
@Serializable
data class EmpatLensa(
    @SerialName("warisan") val warisan: String = "",
    @SerialName("yang_kau_bangun") val yangKauBangun: String = "",
    @SerialName("siapa_kau_kini") val siapaKauKini: String = "",
    @SerialName("yang_kau_tinggalkan") val yangKauTinggalkan: String = ""
)

// 1. MBAH ARUNA (cermin - 1 Input Individual)
@Serializable
data class ArunaBody(
    @SerialName("tiga_retak") val tigaRetak: List<RetakItem> = emptyList(),
    @SerialName("lapis_permukaan") val lapisPermukaan: LapisPermukaan? = null,
    @SerialName("lapis_tengah") val lapisTengah: LapisTengah? = null,
    @SerialName("lapis_karya") val lapisKarya: LapisKarya? = null,
    @SerialName("lapis_dasar") val lapisDasar: LapisDasar? = null,
    @SerialName("pantulan_utuh") val pantulanUtuh: String = "",
    @SerialName("laku_fajar") val lakuFajar: List<LakuFajarItem> = emptyList(),
    // ============ FASE 26 (TAHAP IX) — 7 → ~16 bagian ============
    @SerialName("ambang_nego") val ambangNego: String = "", // Kelompok 6 Tahap 2, belum pernah dipakai host manapun
    @SerialName("dua_kutub") val duaKutub: List<DuaKutubItem> = emptyList(), // MODUL G — paling pas di sini
    @SerialName("yang_kosong_dalam_dirimu") val yangKosongDalamDirimu: YangKosongDalamDirimu? = null, // MODUL H
    @SerialName("empat_lensa") val empatLensa: EmpatLensa? = null, // MODUL I
    @SerialName("risiko_bila_dibiarkan") val risikoBilaDibiarkan: RisikoBilaDibiarkan? = null, // MODUL B
    @SerialName("tangga_latihan") val tanggaLatihan: List<TanggaLatihanItem> = emptyList(), // MODUL E
    @SerialName("tanda_kau_mundur") val tandaKauMundur: List<String> = emptyList(), // MODUL F
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList(), // MODUL J
    // ============ FASE 31 (TAHAP XII) — Kelompok 12, WATAK KESEHARIAN ============
    // TEMUAN FASE 33: keempat field ini sudah dihitung Tahap 2 sejak FASE 31, tapi TIDAK
    // PERNAH disambungkan ke Tahap 3 host manapun -- reproduksi persis bug T2 ("data
    // dihitung lalu dibuang") yang seluruh proyek ini dibangun untuk memperbaiki. Diperbaiki
    // bersamaan dengan dugaan_asal di bawah karena dugaan_asal butuh field ini terisi lebih
    // dulu supaya kriteria pemilihannya ("paling berkaitan dengan cara_kau_meletup") berarti.
    @SerialName("watak_kesehariaan") val watakKesehariaan: String = "",
    @SerialName("sifat_yang_disimpan") val sifatYangDisimpan: String = "",
    @SerialName("cara_kau_meletup") val caraKauMeletup: CaraKauMeletup? = null,
    @SerialName("nasihat_meletup") val nasihatMeletup: String = "",
    // ============ FASE 33 (TAHAP XIII) — dugaan asal-usul, percabangan rumah ============
    @SerialName("dugaan_asal") val dugaanAsal: DugaanAsal? = null
)

@Serializable
data class CaraKauMeletup(
    @SerialName("sisi_menyalakan") val sisiMenyalakan: String = "",
    @SerialName("sisi_memadamkan") val sisiMemadamkan: String = "",
    @SerialName("kondisi_pemisah") val kondisiPemisah: String = ""
)

/**
 * FASE 33 — dugaan asal-usul lewat PERCABANGAN, bukan tebakan tunggal. "rumah" isinya
 * dipilih & disalin persis dari V_ASAL_SIFAT (Data Primer, sudah dikurasi di Tahap 1),
 * BUKAN karangan bebas AI -- "pembuka"/"penutup"/"yang_bisa_kau_lakukan_sekarang" adalah
 * bagian yang memang ditulis Tahap 3 dalam suara hostnya sendiri. HANYA ada di ArunaBody
 * (host cermin) sebagai pilot -- FASE 33 sengaja tidak merollout ke host lain sekaligus.
 *
 * FASE 49 (TAHAP XVIII) — [bentukPencegahan] SENGAJA properti TERPISAH & OPSIONAL, bukan
 * menimpa [rumah]/[sifatYangDitelusuri]: saat V_USIA Pihak A < 10, V_ASAL_SIFAT terbit
 * dalam bentuk pencegahan (prospektif), bukan bentuk asal (retrospektif) -- lihat
 * appendAsalSifat() di KelyraDeterministicKnowledgeEngine.kt. Kedua bentuk SALING
 * MENIADAKAN per bacaan (ditentukan usia saat bacaan dibuat, bukan keduanya sekaligus),
 * tapi properti lama TIDAK dihapus/diubah supaya bacaan dewasa lama di DB tetap
 * ter-decode utuh tanpa kartu kosong.
 */
@Serializable
data class DugaanAsal(
    @SerialName("sifat_yang_ditelusuri") val sifatYangDitelusuri: String = "",
    @SerialName("pembuka") val pembuka: String = "",
    @SerialName("rumah") val rumah: List<RumahAsalItem> = emptyList(),
    @SerialName("penutup") val penutup: String = "",
    @SerialName("yang_bisa_kau_lakukan_sekarang") val yangBisaKauLakukanSekarang: String = "",
    @SerialName("bentuk_pencegahan") val bentukPencegahan: BentukPencegahanAnak? = null
)

@Serializable
data class RumahAsalItem(
    @SerialName("gambaran") val gambaran: String = "",
    @SerialName("yang_kau_pelajari_di_sana") val yangKauPelajariDiSana: String = ""
)

/**
 * FASE 49 (TAHAP XVIII) — bentuk PROSPEKTIF khusus Tingkat Anak (V_USIA < 10), pembalikan
 * [RumahAsalItem] yang retrospektif. [bingkaiWajib] WAJIB selalu terisi saat objek ini
 * ada -- kalimat penegas "ini kecenderungan bawaan yang arahnya masih bisa dibentuk,
 * bukan vonis", diwajibkan lebih keras di tier ini karena pembaca paling rentan salah
 * paham sebagai cap permanen (lihat KALIBRASI USIA PEMBACA di MASTER_SYSTEM_PROMPT).
 */
@Serializable
data class BentukPencegahanAnak(
    @SerialName("sifat_yang_dipantau") val sifatYangDipantau: String = "",
    @SerialName("bingkai_wajib") val bingkaiWajib: String = "",
    @SerialName("kondisi_yang_menguatkan") val kondisiYangMenguatkan: String = "",
    @SerialName("kondisi_yang_meredakan") val kondisiYangMeredakan: String = ""
)

@Serializable
data class RetakItem(
    @SerialName("retak") val retak: String = "",
    @SerialName("penyingkapan") val penyingkapan: String = ""
)

@Serializable
data class LapisPermukaan(
    @SerialName("yang_orang_lihat") val yangOrangLihat: String = "",
    @SerialName("yang_kau_tunjukkan_di_kelompok") val yangKauTunjukkanDiKelompok: String = ""
)

@Serializable
data class LapisTengah(
    @SerialName("cara_kau_memutus") val caraKauMemutus: String = "",
    @SerialName("seberapa_kau_bertahan") val seberapaKauBertahan: String = "",
    @SerialName("di_mana_kau_memasang_pagar") val diManaKauMemasangPagar: String = ""
)

@Serializable
data class LapisKarya(
    @SerialName("panggilan") val panggilan: String = "",
    @SerialName("pintu_rezeki") val pintuRezeki: String = "",
    @SerialName("cara_membukanya") val caraMembukanya: String = "",
    @SerialName("keahlian_yang_belum_kaupakai") val keahlianYangBelumKaupakai: String = "",
    @SerialName("hubunganmu_dengan_nilai") val hubunganmuDenganNilai: String = ""
)

@Serializable
data class LapisDasar(
    @SerialName("nama_simpul") val namaSimpul: String = "",
    @SerialName("akarnya") val akarnya: String = "",
    @SerialName("putaran_berulang") val putaranBerulang: String = "",
    @SerialName("yang_kaubayar") val yangKaubayar: String = ""
)

@Serializable
data class LakuFajarItem(
    @SerialName("laku") val laku: String = "",
    @SerialName("caranya") val caranya: String = "",
    @SerialName("waktunya") val waktunya: String = "",
    @SerialName("tanda_luruh") val tandaLuruh: String = ""
)

// 2. HALMEONI BOMI (comblang - 2 Input Relasional Asmara)
@Serializable
data class BomiBody(
    @SerialName("panel_satu_dari_luar") val panelSatuDariLuar: PanelDariLuar? = null,
    @SerialName("panel_dua_sisi_kamu") val panelDuaSisiKamu: PanelSisiDiri? = null,
    @SerialName("panel_tiga_sisi_dia") val panelTigaSisiDia: PanelSisiDiri? = null,
    @SerialName("panel_empat_tak_terucap") val panelEmpatTakTerucap: List<String> = emptyList(),
    @SerialName("irama_harian") val iramaHarian: IramaHarian? = null,
    @SerialName("neraca_memberi") val neracaMemberi: NeracaMemberi? = null,
    @SerialName("kunci_penakluk") val kunciPenakluk: List<KunciPenaklukItem> = emptyList(),
    @SerialName("pantangan_maut") val pantanganMaut: List<PantanganMautItem> = emptyList(),
    @SerialName("laku_merajut") val lakuMerajut: List<LakuMerajutItem> = emptyList(),
    // ============ FASE 25 (TAHAP IX) — 8 → ~17 bagian ============
    @SerialName("bahasa_kasih") val bahasaKasih: BahasaKasih? = null,
    @SerialName("neraca_kuasa") val neracaKuasa: String = "",
    @SerialName("pertumbuhan_bersama") val pertumbuhanBersama: String = "",
    @SerialName("peta_dua_sumbu") val petaDuaSumbu: PetaDuaSumbu? = null, // MODUL A
    @SerialName("risiko_bila_dibiarkan") val risikoBilaDibiarkan: RisikoBilaDibiarkan? = null, // MODUL B
    @SerialName("cermin_silang") val cerminSilang: CerminSilang? = null, // MODUL C
    @SerialName("tangga_latihan") val tanggaLatihan: List<TanggaLatihanItem> = emptyList(), // MODUL E
    @SerialName("tanda_kau_mundur") val tandaKauMundur: List<String> = emptyList(), // MODUL F
    @SerialName("dua_kutub") val duaKutub: List<DuaKutubItem> = emptyList(), // MODUL G
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("laku_harian") val lakuHarian: LakuHarian? = null,
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList(), // MODUL J
    // FASE 51 sempat menambah dugaan_asal ke sini, DICABUT SETELAHNYA atas permintaan
    // eksplisit pemilik -- "dugaan rumah hanya ada di ARUNA, tidak ada di yang lain."
    // dugaan_asal/dugaan asal-usul tetap eksklusif ArunaBody (cermin). corak_benang_jodoh
    // di bawah TIDAK ikut dicabut -- itu fitur terpisah, tidak disinggung permintaan itu.
    // FASE 51 -- corak_benang_jodoh: memanfaatkan V_KESERASIAN_8 (Primbon mod-8,
    // "Pegat/Ratu/Jodoh/..." klasik) + V_RANAH_LINTAS (BaZi liuhe/liuchong Cabang Bumi),
    // DUA sistem kecocokan berbeda yang sudah dihitung Tahap 1 sejak FASE 16 tapi
    // sebelum fase ini TIDAK PERNAH masuk ke salah satu dari sebelas field silang
    // manapun -- reproduksi pola "T2 bug" ketiga yang ditemukan di segmen ini.
    // HOST-EXCLUSIVE (comblang) di tingkat konsumsi Tahap 3, walau dihitung universal
    // di Tahap 2 seperti field silang lain -- lihat docs/RENCANA_TAHAP_XV_XVIII.md.
    @SerialName("corak_benang_jodoh") val corakBenangJodoh: CorakBenangJodoh? = null
)

@Serializable
data class CorakBenangJodoh(
    @SerialName("corak_menyeluruh") val corakMenyeluruh: String = "",
    @SerialName("titik_harmoni_alami") val titikHarmoniAlami: String = "",
    @SerialName("titik_gesek_alami") val titikGesekAlami: String = ""
)

@Serializable
data class BahasaKasih(
    @SerialName("caramu_memberi") val caramuMemberi: String = "",
    @SerialName("cara_kau_ingin_diterima") val caraKauInginDiterima: String = "",
    @SerialName("cara_dia_memberi") val caraDiaMemberi: String = "",
    @SerialName("cara_dia_ingin_diterima") val caraDiaInginDiterima: String = ""
)

@Serializable
data class PanelDariLuar(
    @SerialName("yang_orang_lihat") val yangOrangLihat: String = "",
    @SerialName("yang_sebenarnya") val yangSebenarnya: String = ""
)

@Serializable
data class PanelSisiDiri(
    @SerialName("cara_kau_mendekat") val caraKauMendekat: String = "",
    @SerialName("saat_kau_menarik_diri") val saatKauMenarikDiri: String = "",
    @SerialName("saat_kau_lelah") val saatKauLelah: String = "",
    @SerialName("batas_yang_kau_jaga") val batasYangKauJaga: String = ""
)

@Serializable
data class IramaHarian(
    @SerialName("tempo_kamu") val tempoKamu: String = "",
    @SerialName("tempo_dia") val tempoDia: String = "",
    @SerialName("di_mana_bertabrakan") val diManaBertabrakan: String = ""
)

@Serializable
data class NeracaMemberi(
    @SerialName("siapa_merasa_lebih_banyak_memberi") val siapaMerasaLebihBanyakMemberi: String = "",
    @SerialName("yang_sebenarnya_terjadi") val yangSebenarnyaTerjadi: String = ""
)

@Serializable
data class KunciPenaklukItem(
    @SerialName("laku") val laku: String = "",
    @SerialName("kapan") val kapan: String = "",
    @SerialName("kenapa_manjur_padanya") val kenapaManjurPadanya: String = ""
)

@Serializable
data class PantanganMautItem(
    @SerialName("pantangan") val pantangan: String = "",
    @SerialName("yang_terjadi_di_batinnya") val yangTerjadiDiBatinnya: String = ""
)

@Serializable
data class LakuMerajutItem(
    @SerialName("laku") val laku: String = "",
    @SerialName("caranya") val caranya: String = "",
    @SerialName("tanda_mengendur") val tandaMengendur: String = ""
)

// 3. OBAA HOSHI (sinyal - 2 Input Relasional PDKT)
@Serializable
data class HoshiBody(
    @SerialName("tera_utama") val teraUtama: TeraUtama? = null,
    @SerialName("tera_ranah") val teraRanah: List<TeraRanahItem> = emptyList(),
    @SerialName("pamormu") val pamormu: Pamormu? = null,
    @SerialName("gerak_terbaca") val gerakTerbaca: List<GerakTerbacaItem> = emptyList(),
    @SerialName("topeng_dan_isi") val topengDanIsi: TopengDanIsi? = null,
    @SerialName("ambang_mengejarmu") val ambangMengejarmu: AmbangMengejarmu? = null,
    @SerialName("laku_tujuh_hari") val lakuTujuhHari: List<LakuTujuhHariItem> = emptyList(),
    @SerialName("kalimat_pemantik") val kalimatPemantik: KalimatInteraksi? = null,
    // ============ FASE 20 (TAHAP VIII) — 4 → ~16 bagian ============
    @SerialName("cermin_silang") val cerminSilang: CerminSilang? = null, // MODUL C
    @SerialName("dua_tempo_kalian") val duaTempoKalian: PetaDuaSumbu? = null, // MODUL A (varian 2 orang)
    @SerialName("pola_ketertarikanmu") val polaKetertarikanmu: String = "",
    @SerialName("latihan_diri") val latihanDiri: List<TanggaLatihanItem> = emptyList(), // sengaja soal DIRI SENDIRI, bukan trik pada target
    @SerialName("risiko_bila_dibiarkan") val risikoBilaDibiarkan: RisikoBilaDibiarkan? = null, // MODUL B
    @SerialName("tanda_kau_mundur") val tandaKauMundur: List<String> = emptyList(), // MODUL F
    @SerialName("dua_kutub") val duaKutub: List<DuaKutubItem> = emptyList(), // MODUL G
    @SerialName("yang_kosong_dalam_dirimu") val yangKosongDalamDirimu: YangKosongDalamDirimu? = null, // MODUL H
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("laku_harian") val lakuHarian: LakuHarian? = null,
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList() // MODUL J
)

@Serializable
data class TeraUtama(
    @SerialName("angka") val angka: Int = 0,
    @SerialName("sebutan") val sebutan: String = "",
    @SerialName("satu_kalimat") val satuKalimat: String = ""
)

@Serializable
data class TeraRanahItem(
    @SerialName("ranah") val ranah: String = "",
    @SerialName("angka") val angka: Int = 0,
    @SerialName("bunyinya") val bunyinya: String = ""
)

@Serializable
data class Pamormu(
    @SerialName("taraf") val taraf: String = "",
    @SerialName("sebabnya") val sebabnya: String = "",
    @SerialName("apa_yang_menggesernya") val apaYangMenggesernya: String = ""
)

@Serializable
data class GerakTerbacaItem(
    @SerialName("gerak_yang_kaulihat") val gerakYangKaulihat: String = "",
    @SerialName("artinya") val artinya: String = "",
    @SerialName("bukan_berarti") val bukanBerarti: String = ""
)

@Serializable
data class TopengDanIsi(
    @SerialName("yang_ia_tunjukkan") val yangIaTunjukkan: String = "",
    @SerialName("yang_ia_simpan") val yangIaSimpan: String = ""
)

@Serializable
data class AmbangMengejarmu(
    @SerialName("sampai_mana_kau_bertahan") val sampaiManaKauBertahan: String = "",
    @SerialName("tanda_untuk_berhenti") val tandaUntukBerhenti: String = ""
)

@Serializable
data class LakuTujuhHariItem(
    @SerialName("laku") val laku: String = "",
    @SerialName("caranya") val caranya: String = "",
    @SerialName("tanda_berhasil") val tandaBerhasil: String = ""
)

@Serializable
data class KalimatInteraksi(
    @SerialName("teks") val teks: String = "",
    @SerialName("lepas_saat") val lepasSaat: String = "",
    @SerialName("jangan_dilepas_bila") val janganDilepasBila: String = ""
)

// 4. SABIA ZAHRA (tabib - 2 Input Relasional Konflik)
@Serializable
data class ZahraBody(
    @SerialName("benang_kamu") val benangKamu: BenangJiwa? = null,
    @SerialName("benang_dia") val benangDia: BenangJiwa? = null,
    @SerialName("titik_silang") val titikSilang: TitikSilang? = null,
    @SerialName("beda_irama") val bedaIrama: BedaIrama? = null,
    @SerialName("neraca_luka") val neracaLuka: NeracaLuka? = null,
    @SerialName("simpul_tertua") val simpulTertua: SimpulTertua? = null,
    @SerialName("pantulan_kalian") val pantulanKalian: String = "",
    @SerialName("menenun_ulang") val menenunUlang: List<MenenunUlangItem> = emptyList(),
    @SerialName("kalimat_penawar") val kalimatPenawar: KalimatInteraksi? = null,
    // ============ FASE 21 (TAHAP VIII) — 5 → ~17 bagian ============
    @SerialName("akar_yang_sebenarnya") val akarYangSebenarnya: String = "",
    @SerialName("dua_tenun") val duaTenun: DuaTenun? = null,
    @SerialName("dua_jenis_luka") val duaJenisLuka: DuaJenisLuka? = null,
    @SerialName("bahasa_permintaan_maaf") val bahasaPermintaanMaaf: BahasaPermintaanMaaf? = null,
    @SerialName("tanda_pemulihan_bertahap") val tandaPemulihanBertahap: List<TandaPemulihanItem> = emptyList(),
    @SerialName("risiko_bila_dibiarkan") val risikoBilaDibiarkan: RisikoBilaDibiarkan? = null, // MODUL B
    @SerialName("tanda_kau_mundur") val tandaKauMundur: List<String> = emptyList(), // MODUL F
    @SerialName("dua_kutub") val duaKutub: List<DuaKutubItem> = emptyList(), // MODUL G
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("laku_harian") val lakuHarian: LakuHarian? = null,
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList() // MODUL J
)

@Serializable
data class DuaTenun(
    @SerialName("polanya_kalau_disatukan") val polanyaKalauDisatukan: String = "",
    @SerialName("titik_kuat_tenunan") val titikKuatTenunan: String = "",
    @SerialName("titik_rapuh_tenunan") val titikRapuhTenunan: String = ""
)

@Serializable
data class DuaJenisLuka(
    @SerialName("luka_yang_kau_bawa_sendiri") val lukaYangKauBawaSendiri: String = "",
    @SerialName("luka_dari_hubungan_ini") val lukaDariHubunganIni: String = ""
)

@Serializable
data class BahasaPermintaanMaaf(
    @SerialName("caramu_paling_pas") val caramuPalingPas: String = "",
    @SerialName("cara_dia_paling_pas") val caraDiaPalingPas: String = ""
)

@Serializable
data class TandaPemulihanItem(
    @SerialName("tahap") val tahap: String = "",
    @SerialName("tandanya") val tandanya: String = ""
)

@Serializable
data class BenangJiwa(
    @SerialName("warna") val warna: String = "",
    @SerialName("saat_menegang") val saatMenegang: String = "",
    @SerialName("saat_membeku") val saatMembeku: String = ""
)

@Serializable
data class TitikSilang(
    @SerialName("di_mana") val diMana: String = "",
    @SerialName("kenapa_di_situ") val kenapaDiSitu: String = ""
)

@Serializable
data class BedaIrama(
    @SerialName("tempo_mu") val tempomu: String = "",
    @SerialName("tempo_dia") val tempoDia: String = "",
    @SerialName("yang_terjadi_saat_bertemu") val yangTerjadiSaatBertemu: String = ""
)

@Serializable
data class NeracaLuka(
    @SerialName("siapa_merasa_lebih_banyak_memberi") val siapaMerasaLebihBanyakMemberi: String = "",
    @SerialName("kenapa_itu_menumpuk") val kenapaItuMenumpuk: String = ""
)

@Serializable
data class SimpulTertua(
    @SerialName("bentuknya") val bentuknya: String = "",
    @SerialName("sejak_pola_ini_muncul") val sejakPolaIniMuncul: String = ""
)

@Serializable
data class MenenunUlangItem(
    @SerialName("langkah") val langkah: String = "",
    @SerialName("kapan") val kapan: String = "",
    @SerialName("tanda_reda") val tandaReda: String = ""
)

// 5. PAPO AMANZI (pimpinan - 2 Input Relasional Hierarki Atasan-Bawahan)
@Serializable
data class AmanziBody(
    @SerialName("posisimu_sekarang") val posisimuSekarang: PosisimuSekarang? = null,
    @SerialName("rasi_sang_pemimpin") val rasiSangPemimpin: RasiSangPemimpin? = null,
    @SerialName("arah_angin") val arahAngin: ArahAngin? = null,
    @SerialName("pusaran_yang_berulang") val pusaranYangBerulang: PusaranBerulang? = null,
    @SerialName("arah_yang_benar") val arahYangBenar: List<ArahYangBenarItem> = emptyList(),
    @SerialName("karang_tersembunyi") val karangTersembunyi: List<KarangTersembunyiItem> = emptyList(),
    @SerialName("batas_dagumu") val batasDagumu: BatasDagumu? = null,
    @SerialName("naskah_satu_halaman") val naskahSatuHalaman: NaskahSatuHalaman? = null,
    // ============ FASE 24 (TAHAP IX) — 5 → ~16 bagian ============
    @SerialName("kenapa_selalu_begini") val kenapaSelaluBegini: String = "",
    @SerialName("kemampuan_yang_perlu_kau_bangun") val kemampuanYangPerluKauBangun: String = "",
    @SerialName("dirimu_dilihat_dari_atas") val dirimuDilihatDariAtas: String = "",
    @SerialName("peta_dua_sumbu") val petaDuaSumbu: PetaDuaSumbu? = null, // MODUL A
    @SerialName("cermin_silang") val cerminSilang: CerminSilang? = null, // MODUL C
    @SerialName("tangga_latihan") val tanggaLatihan: List<TanggaLatihanItem> = emptyList(), // MODUL E
    @SerialName("tanda_kau_mundur") val tandaKauMundur: List<String> = emptyList(), // MODUL F
    @SerialName("empat_lensa") val empatLensa: EmpatLensa? = null, // MODUL I
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("laku_harian") val lakuHarian: LakuHarian? = null,
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList() // MODUL J
)

@Serializable
data class PosisimuSekarang(
    @SerialName("terbaca_sebagai") val terbacaSebagai: String = "",
    @SerialName("yang_belum_ia_lihat") val yangBelumIaLihat: String = ""
)

@Serializable
data class RasiSangPemimpin(
    @SerialName("cara_ia_memutus") val caraIaMemutus: String = "",
    @SerialName("cara_ia_menilai_orang") val caraIaMenilaiOrang: String = "",
    @SerialName("saat_ia_tertekan") val saatIaTertekan: String = ""
)

@Serializable
data class ArahAngin(
    @SerialName("yang_ia_takutkan") val yangIaTakutkan: String = "",
    @SerialName("tandanya_apa") val tandanyaApa: String = ""
)

@Serializable
data class PusaranBerulang(
    @SerialName("pola") val pola: String = "",
    @SerialName("kenapa_terulang_dengan_atasan_berbeda") val kenapaTerulangDenganAtasanBerbeda: String = ""
)

@Serializable
data class ArahYangBenarItem(
    @SerialName("siasat") val siasat: String = "",
    @SerialName("caranya") val caranya: String = "",
    @SerialName("kenapa_mempan_pada_langit_ini") val kenapaMempanPadaLangitIni: String = ""
)

@Serializable
data class KarangTersembunyiItem(
    @SerialName("jebakan") val jebakan: String = "",
    @SerialName("akibat_yang_tak_terlihat") val akibatYangTakTerlihat: String = ""
)

@Serializable
data class BatasDagumu(
    @SerialName("sampai_mana_kau_mengalah") val sampaiManaKauMengalah: String = "",
    @SerialName("kapan_kau_boleh_menuntut") val kapanKauBolehMenuntut: String = ""
)

@Serializable
data class NaskahSatuHalaman(
    @SerialName("kepada") val kepada: String = "",
    @SerialName("perkara") val perkara: String = "",
    @SerialName("keadaan") val keadaan: String = "",
    @SerialName("dua_jalan") val duaJalan: String = "",
    @SerialName("usulku") val usulku: String = "",
    @SerialName("yang_kubutuh") val yangKubutuh: String = ""
)

// 6. NANNA SIRIUS (saudagar - 1 Input Individual Karier & Rezeki)
@Serializable
data class SiriusBody(
    @SerialName("empat_cahaya") val empatCahaya: EmpatCahaya? = null,
    @SerialName("cahaya_paling_redup") val cahayaPalingRedup: CahayaPalingRedup? = null,
    @SerialName("medan_kerjamu") val medanKerjamu: MedanKerjamu? = null,
    @SerialName("daya_tahanmu") val dayaTahanmu: DayaTahanmu? = null,
    @SerialName("titik_kuras_kariermu") val titikKurasKariermu: TitikKurasKariermu? = null,
    @SerialName("caramu_menakar_diri") val caramuMenakarDiri: CaramuMenakarDiri? = null,
    @SerialName("benang_merah_kariermu") val benangMerahKariermu: String = "",
    @SerialName("simpul_arah") val simpulArah: SimpulArah? = null,
    @SerialName("kunci_pergeseran") val kunciPergeseran: KunciPergeseran? = null,
    // ============ FASE 22 (TAHAP IX) — 3 → ~16 bagian ============
    @SerialName("plafon_dan_pengungkitnya") val plafonDanPengungkitnya: RisikoBilaDibiarkan? = null, // MODUL B, nama disesuaikan
    @SerialName("keahlian_yang_belum_kaujual") val keahlianYangBelumKaujual: String = "",
    @SerialName("kapasitas_vs_ambisi") val kapasitasVsAmbisi: KapasitasVsAmbisi? = null,
    @SerialName("arah_rezeki") val arahRezeki: String = "", // V_ARAH_REZEKI di DATA_PRIMER, belum pernah dipakai host manapun
    @SerialName("empat_lensa") val empatLensa: EmpatLensa? = null, // MODUL I
    @SerialName("tangga_latihan") val tanggaLatihan: List<TanggaLatihanItem> = emptyList(), // MODUL E
    @SerialName("tanda_kau_mundur") val tandaKauMundur: List<String> = emptyList(), // MODUL F
    @SerialName("yang_kosong_dalam_dirimu") val yangKosongDalamDirimu: YangKosongDalamDirimu? = null, // MODUL H
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("laku_harian") val lakuHarian: LakuHarian? = null,
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList() // MODUL J
    // FASE 50 sempat menambah dugaan_asal ke sini, DICABUT SETELAHNYA atas permintaan
    // eksplisit pemilik -- "dugaan rumah hanya ada di ARUNA, tidak ada di yang lain."
    // dugaan_asal/dugaan asal-usul tetap eksklusif ArunaBody (cermin), tidak pernah
    // dirollout ke host lain manapun. Jangan ditambahkan kembali ke sini.
)

@Serializable
data class KapasitasVsAmbisi(
    @SerialName("kapasitasmu_sekarang") val kapasitasmuSekarang: String = "",
    @SerialName("ambisi_yang_kau_incar") val ambisiYangKauIncar: String = "",
    @SerialName("jaraknya") val jaraknya: String = ""
)

@Serializable
data class EmpatCahaya(
    @SerialName("cahaya_gairah") val cahayaGairah: CahayaItem? = null,
    @SerialName("cahaya_panggilan") val cahayaPanggilan: CahayaPanggilanItem? = null,
    @SerialName("cahaya_rezeki") val cahayaRezeki: CahayaRezekiItem? = null,
    @SerialName("cahaya_keahlian") val cahayaKeahlian: CahayaKeahlianItem? = null
)

@Serializable
data class CahayaItem(
    @SerialName("isi") val isi: String = "",
    @SerialName("terang") val terang: Int = 0,
    @SerialName("tampak_saat") val tampakSaat: String = ""
)

@Serializable
data class CahayaPanggilanItem(
    @SerialName("isi") val isi: String = "",
    @SerialName("terang") val terang: Int = 0,
    @SerialName("dibutuhkan_oleh") val dibutuhkanOleh: String = ""
)

@Serializable
data class CahayaRezekiItem(
    @SerialName("isi") val isi: String = "",
    @SerialName("terang") val terang: Int = 0,
    @SerialName("bidang") val bidang: String = ""
)

@Serializable
data class CahayaKeahlianItem(
    @SerialName("isi") val isi: String = "",
    @SerialName("terang") val terang: Int = 0,
    @SerialName("cara_memakainya") val caraMemakainya: String = ""
)

@Serializable
data class CahayaPalingRedup(
    @SerialName("yang_mana") val yangMana: String = "",
    @SerialName("kenapa_belum_menyala") val kenapaBelumMenyala: String = "",
    @SerialName("apa_yang_menyalakannya") val apaYangMenyalakannya: String = ""
)

@Serializable
data class MedanKerjamu(
    @SerialName("kau_hidup_di") val kauHidupDi: String = "",
    @SerialName("kau_layu_di") val kauLayuDi: String = "",
    @SerialName("peranmu_di_tim") val peranmuDiTim: String = ""
)

@Serializable
data class DayaTahanmu(
    @SerialName("pada_hal_yang_berubah") val padaHalYangBerubah: String = "",
    @SerialName("pada_hal_yang_panjang") val padaHalYangPanjang: String = ""
)

@Serializable
data class TitikKurasKariermu(
    @SerialName("yang_menguras") val yangMenguras: String = "",
    @SerialName("tandanya_saat_mulai_terkuras") val tandanyaSaatMulaiTerkuras: String = ""
)

@Serializable
data class CaramuMenakarDiri(
    @SerialName("cara_kau_menghargai_kerjamu") val caraKauMenghargaiKerjamu: String = "",
    @SerialName("kapan_kau_menjual_murah") val kapanKauMenjualMurah: String = ""
)

@Serializable
data class SimpulArah(
    @SerialName("kebuntuan") val kebuntuan: String = "",
    @SerialName("dalam_keadaan_apa_muncul") val dalamKeadaanApaMuncul: String = ""
)

@Serializable
data class KunciPergeseran(
    @SerialName("arah_belum_dicoba") val arahBelumDicoba: String = "",
    @SerialName("langkah_pertama") val langkahPertama: String = ""
)

// 7. MASTER LIAN (empu - 2 Input Relasional Bisnis / Kongsi)
@Serializable
data class LianBody(
    @SerialName("mode") val mode: String = "partner", // "partner", "pegawai", "client"
    @SerialName("kesan_pertama_vs_kenyataan") val kesanPertamaVsKenyataan: KesanPertamaVsKenyataan? = null,
    @SerialName("kolom_menguatkan") val kolomMenguatkan: List<KolomItem> = emptyList(),
    @SerialName("kolom_membebani") val kolomMembebani: List<KolomItem> = emptyList(),
    @SerialName("beda_irama_kerja") val bedaIramaKerja: BedaIramaKerja? = null,
    @SerialName("pusaran_kongsi") val pusaranKongsi: PusaranKongsi? = null,
    @SerialName("garis_bawah") val garisBawah: GarisBawah? = null,
    @SerialName("intisari_dia") val intisariDia: String = "",
    @SerialName("lakukan") val lakukan: List<TindakanItem> = emptyList(),
    @SerialName("hindari") val hindari: List<TindakanItem> = emptyList(),
    @SerialName("naskah_siap_pakai") val naskahSiapPakai: NaskahSiapPakaiLian? = null,
    // ============ FASE 23 (TAHAP IX) — 5 → ~18 bagian ============
    @SerialName("neraca_kontribusi") val neracaKontribusi: NeracaMemberi? = null, // dipinjam dari Bomi, konsep sama (ketimpangan kontribusi)
    @SerialName("tanda_awal_retak") val tandaAwalRetak: List<String> = emptyList(), // MODUL F, nama disesuaikan
    @SerialName("klausul_yang_perlu_ditulis") val klausulYangPerluDitulis: String = "", // menyambung ke naskah_siap_pakai
    @SerialName("peta_dua_sumbu") val petaDuaSumbu: PetaDuaSumbu? = null, // MODUL A
    @SerialName("risiko_bila_dibiarkan") val risikoBilaDibiarkan: RisikoBilaDibiarkan? = null, // MODUL B
    @SerialName("cermin_silang") val cerminSilang: CerminSilang? = null, // MODUL C
    @SerialName("empat_lensa") val empatLensa: EmpatLensa? = null, // MODUL I
    @SerialName("tingkat_keyakinan") val tingkatKeyakinan: List<LencanaKeyakinanItem> = emptyList(), // MODUL D
    @SerialName("laku_harian") val lakuHarian: LakuHarian? = null,
    @SerialName("pembukaan") val pembukaan: Pembukaan? = null,
    @SerialName("cermin_pertanyaan") val cerminPertanyaan: List<String> = emptyList() // MODUL J
)

@Serializable
data class KesanPertamaVsKenyataan(
    @SerialName("yang_tampak") val yangTampak: String = "",
    @SerialName("yang_terbaca") val yangTerbaca: String = ""
)

@Serializable
data class KolomItem(
    @SerialName("pos") val pos: String = "",
    @SerialName("nilainya") val nilainya: String = "",
    @SerialName("biayanya") val biayanya: String = ""
)

@Serializable
data class BedaIramaKerja(
    @SerialName("tempo_mu") val tempomu: String = "",
    @SerialName("tempo_dia") val tempoDia: String = "",
    @SerialName("titik_tabrakan") val titikTabrakan: String = ""
)

@Serializable
data class PusaranKongsi(
    @SerialName("pola") val pola: String = "",
    @SerialName("kenapa_terulang") val kenapaTerulang: String = ""
)

@Serializable
data class GarisBawah(
    @SerialName("putusan") val putusan: String = "",
    @SerialName("sebabnya") val sebabnya: String = "",
    @SerialName("angka_hiasan") val angkaHiasan: Int = 0
)

@Serializable
data class TindakanItem(
    @SerialName("tindakan") val tindakan: String = "",
    @SerialName("alasan") val alasan: String = "",
    @SerialName("akibat") val akibat: String = ""
)

@Serializable
data class NaskahSiapPakaiLian(
    @SerialName("tipe") val tipe: String = "", // "matriks_wewenang", "kartu_asah", "kartu_tawar"
    @SerialName("wewenang_a") val wewenangA: String = "",
    @SerialName("wewenang_b") val wewenangB: String = "",
    @SerialName("bersama") val bersama: String = "",
    @SerialName("tumbuh_subur_di") val tumbuhSuburDi: String = "",
    @SerialName("retak_saat") val retakSaat: String = "",
    @SerialName("cara_memberi_arahan") val caraMemberiArahan: String = "",
    @SerialName("batas_bawah") val batasBawah: String = "",
    @SerialName("kartu_truf") val kartuTruf: String = "",
    @SerialName("kalimat_jeda") val kalimatJeda: String = "",
    @SerialName("catatan_notaris") val catatanNotaris: String = ""
)

@Serializable
data class Consultation(
    val id: String,
    val dukunId: String,
    val dukunHost: String,
    val birthDate: String,
    val birthTime: String = "",
    val targetBirthDate: String = "",
    val gender: String = "",
    val question: String = "",
    val result: ReadingResult,
    val currencyUsed: String = "tiket",
    val tokensUsed: Int = 1,
    val language: String = "id",
    val remainingQuestions: Int = 0,
    val createdAt: String
)

@Serializable
data class ChatMessage(
    val id: String,
    val consultationId: String,
    val role: String, // "user" or "assistant"
    val content: String,
    val emotion: String = "normal", // "normal", "nyinyir", "terkesan", "tertawa", "mikir"
    val createdAt: String,
    // TAHAP XXIV (FASE 80) -- createdAt cuma "HH:mm" (tanpa tanggal), tidak
    // aman dipakai mengurutkan pesan lintas hari/sesi setelah dimuat ulang
    // dari penyimpanan (baru relevan sejak FASE 80 menambah jalur muat-ulang
    // yang sebelumnya tidak ada sama sekali). `ChatMessageEntity` Room sudah
    // lama punya field ini -- cuma belum pernah diteruskan ke sini.
    val timestamp: Long = System.currentTimeMillis()
)

@Serializable
data class User(
    val id: String,
    val email: String,
    val name: String,
    val role: String = "user", // "user" or "admin"
    val tickets: Int = 2,
    val crystals: Int = 0,
    val language: String = "id"
)

@Serializable
data class PackageDef(
    val packageId: String,
    val crystals: Int,
    val price: Double,
    val priceLabel: String,
    val note: String,
    val tag: String = "",
    val currency: String = "IDR",
    val active: Boolean = true,
    // TAHAP XXIII (FASE 77) -- packageId ("promo3"/"starter5"/"value15"/
    // "popular40") tidak alfabetis dalam urutan tampil yang dimaksud (murah ke
    // mahal); begitu katalog ini disinkron dari Firestore, urutan dokumen yang
    // dikembalikan TIDAK dijamin sama dengan urutan penulisan. Field ini
    // eksplisit menjaga urutan tampil, pola sama seperti `Dukun.sortOrder`.
    val sortOrder: Int = 0,
    // Susulan 2026-09-04 -- harga regional non-Indonesia. `price`/`priceLabel`/
    // `currency` di atas TETAP jadi harga domestik (IDR), tidak diganti nama --
    // field ini MURNI TAMBAHAN, jadi paket lama yang belum diisi (priceIntl=0.0,
    // priceLabelIntl="") otomatis jatuh balik ke harga domestik di manapun dipakai
    // (lihat `RegionPricing.hargaRegional`), tidak pernah tampil "$0" ke siapa pun.
    //
    // ⚠️ PENTING soal apa yang BENAR-BENAR dikenakan ke pembeli, per gerbang:
    // - MIDTRANS: field ini TIDAK PERNAH dipakai, apapun region terdeteksi. QRIS/VA/
    //   e-wallet Midtrans cuma bisa memproses Rupiah -- `createPaymentOrder` SELALU
    //   memakai `price`/`currency` domestik untuk gerbang ini (lihat komentar di sana).
    // - GOOGLE_PLAY: field ini di sini HANYA referensi tampilan + yang dicatat ke
    //   `PaymentOrder.amount` sebelum checkout. Harga yang BENAR-BENAR ditagihkan Google
    //   ke pembeli datang dari `ProductDetails` Play Console (lihat
    //   `RealGooglePlayBillingManager.queryProductDetails`) -- Play sudah otomatis
    //   melokalkan harga dasar itu ke ~180 mata uang sendiri. Admin WAJIB menyamakan
    //   `priceIntl` di sini dengan harga produk yang sama di Play Console secara manual
    //   -- kode ini TIDAK BISA memaksa Play menagih persis `priceIntl`.
    val priceIntl: Double = 0.0,
    val priceLabelIntl: String = "",
    val currencyIntl: String = "USD"
)

@Serializable
data class Mission(
    val missionId: String,
    val title: String,
    val titleId: String,
    val desc: String,
    val descId: String,
    val rewardType: String = "tiket",
    val rewardAmount: Int = 1,
    val cta: String = "Claim",
    val ctaId: String = "Ambil",
    val iconBg: String = "#8B5CF6",
    val completed: Boolean = false,
    // TAHAP XXIII (FASE 77) -- alasan sama seperti PackageDef.sortOrder di atas.
    val sortOrder: Int = 0
)

@Serializable
data class WalletTransaction(
    val id: String,
    val type: String, // "credit" or "debit"
    val currency: String, // "tiket" or "kristal"
    val amount: Int,
    val reason: String,
    val createdAt: String
)

@Serializable
data class NotificationItem(
    val id: String,
    val titleId: String,
    val titleEn: String,
    val bodyId: String,
    val bodyEn: String,
    val icon: String = "sparkle",
    val link: String = "",
    val scheduledAt: String = "",
    val read: Boolean = false
)

@Serializable
data class KnowledgeUnit(
    val unitId: String,
    val tag: String,
    val core: String,
    val meta: String,
    val ctxTags: List<String> = emptyList(),
    val priority: Int = 50,
    val active: Boolean = true
)

@Serializable
data class WeeklyChallenge(
    val titleId: String,
    val titleEn: String,
    val descId: String,
    val descEn: String,
    val dukunId: String,
    val discountPct: Int = 50,
    val active: Boolean = true
)

@Serializable
data class LanguageOption(
    val code: String,
    val name: String,
    val nativeName: String,
    val flag: String,
    val subtitle: String,
    val isDefault: Boolean = false
)

@Serializable
data class PaymentGatewaySettings(
    // 1. Google OAuth & Google Sign-In API Settings
    val googleAuthEnabled: Boolean = true,
    val googleClientId: String = "",
    val googleClientSecret: String = "",
    // SHA-1 fingerprint of the signing key, needed when creating the Android OAuth
    // client in Google Cloud Console for real Google Sign-In. Get it via:
    // `keytool -list -v -keystore <your-keystore>.jks` (or Play Console > App integrity
    // for the Play App Signing key). Not used by any code yet — this app's Google
    // Sign-In is still a v1 simulation (see loginWithGoogle in KelyraRepository); this
    // field exists so the real credentials can be staged here ahead of doing that work.
    val googleAndroidSha1Fingerprint: String = "",
    val googleWelcomeTickets: Int = 2,
    val googleAllowedDomains: String = "*",
    val googleRequireEmailVerification: Boolean = true,

    // 2. Gemini / AI Spiritual Oracle Engine API Settings
    val geminiApiEnabled: Boolean = true,
    // Susulan 2026-09-03 -- bawaan diganti dari string PALSU
    // ("AIzaSy_Kelyra_Spiritual_Oracle_Engine_Key") jadi string kosong genuinely BENAR.
    // TEMUAN: kunci Gemini asli sebelumnya HANYA dari BuildConfig.GEMINI_API_KEY (env var
    // saat build) -- field ini di layar Admin bisa diisi, tersimpan ke basis data, lalu
    // TIDAK PERNAH terbaca mesin AI (tombol mati, sama seperti 7 setelan lain yang
    // ditemukan FASE 28). Sekarang field ini SUNGGUHAN dipakai (lewat dokumen Firestore
    // terpisah `secrets/gemini`, bukan `config/global` yang publik -- lihat
    // attachSecretsListener di KelyraRepository) sebagai kunci yang MENIMPA BuildConfig,
    // BUKAN nilai default field kelas data ini. String kosong = "admin belum mengisi lewat
    // dashboard", sehingga KonfigurasiMesin.apiKeyGemini() jatuh mundur ke BuildConfig --
    // string palsu yang lama akan MENGHENTIKAN jatuh-mundur itu (dibaca sebagai "sudah
    // diisi") dan diam-diam mematikan Gemini bagi siapa pun yang belum pernah menyentuh
    // dashboard sama sekali.
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-2.5-flash",
    val geminiTemperature: Double = 0.75,
    // Susulan 2026-09-03 -- dinaikkan dari 8192, lihat doc comment BATAS_AMAN
    // di KelyraAIEngine.kt.KonfigurasiMesin untuk alasan lengkapnya.
    val geminiMaxOutputTokens: Int = 65536,
    val geminiSystemInstruction: String = "Kamu adalah sesepuh peramal bijak Padepokan Kelyra berwibawa, penuh empati, dan mendalam...",
    val geminiSafetyLevel: String = "BLOCK_MEDIUM_AND_ABOVE",

    // 2b. TAHAP XX (FASE 61) — Penyedia AI aktif + DeepSeek sebagai alternatif Gemini.
    // Tidak ada "AI utama" baku di kode -- siapa pun yang admin pilih di sini ITULAH yang
    // dipakai untuk SELURUH panggilan (Tahap 2 & Tahap 3), sampai diganti lagi lewat
    // dashboard admin. Tidak ada gagal-alih otomatis antar penyedia (keputusan pemilik
    // eksplisit) -- kalau penyedia aktif gagal, jatuh ke generator luring seperti biasa,
    // BUKAN otomatis mencoba penyedia lain.
    //
    // Susulan 2026-09-03 -- bawaan diganti "gemini" -> "deepseek", permintaan eksplisit
    // pemilik proyek ("set default API adalah deepseek, bukan gemini"). deepseekApiEnabled
    // ikut diganti false -> true di baris bawah -- WAJIB berpasangan: provider bawaan baru
    // "deepseek" tanpa deepseekApiEnabled=true berarti gerbang KonfigurasiMesin.deepseekAktif()
    // (susulan sesi ini) akan diam-diam menolak SETIAP panggilan sejak hari pertama.
    val aiProviderAktif: String = "deepseek", // "gemini" | "deepseek"
    val deepseekApiEnabled: Boolean = true,
    // Susulan 2026-09-03 -- sama alasan dengan geminiApiKey di atas: string palsu lama
    // ("sk-kelyra_deepseek_engine_key") diganti "" supaya KonfigurasiMesin.apiKeyDeepSeek()
    // benar-benar jatuh mundur ke BuildConfig.DEEPSEEK_API_KEY sampai admin mengisi lewat
    // dashboard (dokumen `secrets/deepseek`).
    val deepseekApiKey: String = "",
    val deepseekModel: String = "deepseek-v4-flash",
    val deepseekTemperature: Double = 0.75,
    // Susulan 2026-09-03 -- dinaikkan dari 8192, sama alasan dengan geminiMaxOutputTokens.
    val deepseekMaxOutputTokens: Int = 65536,

    // 3. Midtrans Gateway Master Settings
    val midtransEnabled: Boolean = true,
    val midtransServerKey: String = "SB-Mid-server-kelyra_test_key_9981",
    val midtransClientKey: String = "SB-Mid-client-kelyra_pub_2810",
    val midtransMerchantId: String = "G892716301",
    val midtransIsProduction: Boolean = false,
    val autoCreditSimulation: Boolean = true,
    val webhookUrl: String = "https://kelyra.padepokan.id/api/v1/payment/midtrans/webhook",

    // Dompet Digital & E-Wallets ON/OFF Toggles
    val enableQris: Boolean = true,
    val enableGopay: Boolean = true,
    val enableShopeePay: Boolean = true,
    val enableDana: Boolean = true,
    val enableOvo: Boolean = true,
    val enableLinkAja: Boolean = true,

    // Virtual Account Banks ON/OFF Toggles
    val enableBcaVa: Boolean = true,
    val enableMandiriVa: Boolean = true,
    val enableBriVa: Boolean = true,
    val enableBniVa: Boolean = true,
    val enableCimbVa: Boolean = true,

    // Other Channels ON/OFF Toggles
    val enableCreditCard: Boolean = true,
    val enableAlfamart: Boolean = true,
    val enableIndomaret: Boolean = true,

    // 4. Google Play Billing Settings
    val googleBillingEnabled: Boolean = true,
    val googleBase64PublicKey: String = "MIIBIjANBgkqhkiG9w0BAQEFAAOCAQ8AMIIBCgKCAQEA3...kelyra_play_license_key",
    val googleServiceAccountEmail: String = "kelyra-play-billing@kelyra-padepokan.iam.gserviceaccount.com",
    val googleMerchantId: String = "BCR2DN4TXGABCDE",
    val googleTestSandboxMode: Boolean = true,
    val googleProductMappings: Map<String, String> = mapOf(
        "pkg_starter" to "com.kelyra.crystals.50",
        "pkg_medium" to "com.kelyra.crystals.120",
        "pkg_super" to "com.kelyra.crystals.300",
        "pkg_fortune" to "com.kelyra.crystals.750"
    ),
    val requireServerVerification: Boolean = true,

    // 5. Push Notifications & SMTP Email Gateway API Settings
    val smtpHost: String = "smtp.resend.com",
    val smtpPort: Int = 587,
    val smtpApiKey: String = "re_KelyraSpiritual_ResendKey_9981",
    val smtpSenderEmail: String = "wangsit@padepokan.kelyra.app",
    val fcmServerKey: String = "AAAA9_Kelyra_FCM_Server_Key_7718",
    val enableEmailNotifications: Boolean = true,
    val enablePushNotifications: Boolean = true,

    // 6. Cloud Storage & Media CDN API Settings
    val mediaCdnEndpoint: String = "",
    val imageUploadApiKey: String = "kelyra_secret_upload_key",
    val maxUploadSizeMb: Int = 10,

    // 7. System Maintenance Mode & Broadcast Screen Controls
    val maintenanceModeEnabled: Boolean = false,
    val maintenanceTitle: String = "Padepokan Sedang Tirakat & Pemeliharaan",
    val maintenanceMessage: String = "Para sesepuh sedang melakukan penyelarasan energi langit dan pembaruan sistem berkala. Layanan konsultasi akan segera dibuka kembali. Mohon kesabaran peziarah.",
    val maintenanceEstimatedTime: String = "Estimasi Selesai: 15 - 30 Menit",

    // 8. Auto Update, Resource Sync & Version Check
    val autoCheckUpdateOnLaunch: Boolean = true,
    val appCurrentVersion: String = "2.5.0",
    val latestServerVersion: String = "2.5.0",
    val minimumAppVersion: String = "2.0.0",
    val forceUpdateEnabled: Boolean = false,
    val updateChangelog: String = "Pembaruan kaidah spiritual Primbon Jawa & BaZi Niaga, penyempurnaan AI Kasepuhan, perbaikan pembayaran, dan sinkronisasi naskah terbaru.",
    val updateDownloadUrl: String = "https://kelyra.padepokan.id/download/latest.apk",

    // 9. TAHAP XXII (FASE 73, docs/RENCANA_BACKEND_UTAMA.md) — kepatuhan Play Store.
    // Kebijakan penghapusan akun Google Play mewajibkan DUA jalur: dalam-aplikasi
    // (ProfileScreen -> "Hapus Akun", sudah ada) DAN halaman web publik yang bisa
    // diakses tanpa install app (untuk pengguna yang sudah uninstall). URL di bawah
    // WAJIB diisi admin dengan alamat halaman web nyata (mis. Firebase Hosting)
    // sebelum didaftarkan ke Play Console App Content -- placeholder ini BUKAN URL
    // yang benar-benar live, lihat docs/web/account-deletion.html untuk halamannya.
    val accountDeletionWebUrl: String = "https://kelyra.padepokan.id/hapus-akun"
)

@Serializable
data class PaymentOrder(
    val orderId: String,
    val packageId: String,
    val packageName: String,
    val crystals: Int,
    val amount: Double,
    val currency: String = "IDR",
    val gateway: String, // "MIDTRANS" or "GOOGLE_PLAY"
    val channel: String, // "QRIS", "GOPAY", "BCA_VA", "MANDIRI_VA", "BRI_VA", "SHOPEEPAY", "CREDIT_CARD", "GOOGLE_PAY"
    val status: String, // "PENDING", "PROCESSING", "SUCCESS", "FAILED", "CANCELLED"
    val snapToken: String = "",
    val qrCodePayload: String = "",
    val vaNumber: String = "",
    val bankName: String = "",
    val deepLinkUrl: String = "",
    val createdAt: String,
    val completedAt: String = ""
)

@Serializable
data class PromoCode(
    val id: String,
    val code: String,
    val discountPct: Int,
    val expiryTimestamp: Long,
    val maxUses: Int,
    val currentUses: Int = 0,
    val active: Boolean = true
)

@Serializable
data class RevenueDataPoint(
    val dateLabel: String,
    val totalRevenue: Double,
    val orderCount: Int,
    val timestamp: Long
)
