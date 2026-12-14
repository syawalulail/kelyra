package com.example.kelyra.ui.reveal

import com.example.kelyra.data.model.ReadingResult

/**
 * Susulan 2026-09-06 — otak keputusan "Babak Pengakuan": menentukan adegan mana
 * yang boleh tampil untuk SATU hasil bacaan tertentu.
 *
 * SENGAJA murni & tanpa impor Compose/Android sama sekali, supaya seluruh aturan
 * gerbangnya bisa diuji langsung di JVM — pola yang sama dengan [com.example.kelyra
 * .data.payment.RegionPricing]. Proyek ini tidak punya mocking framework maupun
 * Robolectric (fakta baku #5 di memory), jadi logika yang tidak diekstrak keluar
 * praktis tidak akan pernah teruji.
 *
 * Delapan penyempurnaan dari tinjauan ulang design/aksesibilitas + satu temuan
 * keselamatan diterjemahkan jadi aturan di [dari]. Semuanya GERBANG, bukan hiasan:
 * kalau salah satu tidak terpenuhi, adegannya dilewati, bukan diisi tambalan.
 */
data class RencanaPengakuan(
    /** Adegan 1 — satu kalimat pengakuan di atas potret. */
    val tampilkanAdegan1: Boolean,
    /** Kalimat untuk Adegan 1. Kosong kalau [tampilkanAdegan1] false. */
    val kalimatAdegan1: String,
    /** Adegan 2 — tiga serpih. Kosong artinya Adegan 2 DILEWATI, bukan diisi seadanya. */
    val serpihAdegan2: List<String>,
    /** Alasan singkat (untuk log/diagnostik, tidak pernah tampil ke pengguna). */
    val alasan: String
) {
    val tampilkanAdegan2: Boolean get() = serpihAdegan2.isNotEmpty()

    /** Sama sekali tidak ada reveal — naskah langsung dibuka apa adanya. */
    val langsungKeNaskah: Boolean get() = !tampilkanAdegan1 && !tampilkanAdegan2

    companion object {
        /** Prefiks penanda naskah cadangan deterministik, lihat `sumberNaskah`. */
        internal const val PREFIKS_CADANGAN = "fallback_"

        /** Penanda penolakan keselamatan (deteksi bahaya diri). */
        internal const val PENJAGAAN_SUKMA = "penjagaan_sukma"

        private val TIDAK_TAMPIL = RencanaPengakuan(false, "", emptyList(), "")

        private fun lewati(alasan: String) = TIDAK_TAMPIL.copy(alasan = alasan)

        /**
         * @param bacaanBaru true HANYA untuk bacaan yang baru saja dihasilkan.
         *   Membuka bacaan dari riwayat WAJIB mengirim false — adegan pengakuan
         *   adalah momen sekali; memutarnya ulang tiap kali riwayat dibuka
         *   mengubahnya dari kejutan jadi penghalang (penyempurnaan no. 7).
         */
        fun dari(hasil: ReadingResult, bacaanBaru: Boolean): RencanaPengakuan {
            // (7) Riwayat tidak pernah memutar ulang reveal.
            if (!bacaanBaru) return lewati("bukan bacaan baru")

            // (9, KESELAMATAN) Penolakan penjagaan sukma TIDAK BOLEH dibungkus
            // reveal dramatis. Isinya arahan mencari pertolongan nyata; menyajikannya
            // sebagai "kalimat menusuk" layar penuh adalah hal yang salah untuk
            // dilakukan pada orang yang sedang dalam keadaan itu. Diperiksa lebih
            // dulu dari apa pun, dan dicek DUA kali (penanda + ketiadaan envelope).
            if (hasil.sumberNaskah == PENJAGAAN_SUKMA) return lewati("penjagaan sukma")

            // (1) `envelope` bisa null: bacaan lama, hasil rusak, atau penolakan
            // keselamatan. Tanpa envelope tidak ada bahan apa pun untuk Adegan 1.
            val envelope = hasil.envelope ?: return lewati("tanpa envelope")

            val sorotan = envelope.sorotan

            // (3) Perkara sensitif: kartu bagikan sudah menghormati penanda ini,
            // dan Adegan 1 adalah penempatan yang JAUH lebih menonjol daripada
            // kartu bagikan — jadi penanda yang sama berlaku lebih keras di sini.
            if (sorotan != null && !sorotan.layakDibagikan) return lewati("tidak layak dibagikan")

            // (1) Bacaan lama tidak punya `sorotan` sama sekali (field ini nullable
            // dan baru ada sejak FASE 7). Jatuh balik ke `wangsit` yang SELALU ada
            // dan memang dirancang berdiri sendiri (maks 22 kata, satu kalimat).
            val kalimat = sorotan?.kalimatUtama?.takeIf { it.isNotBlank() }
                ?: envelope.wangsit.takeIf { it.isNotBlank() }
                ?: return lewati("tidak ada kalimat yang layak")

            val pakaiWangsit = sorotan?.kalimatUtama.isNullOrBlank()

            // (2) Serpih pada naskah CADANGAN isinya label pujian ("Loyalitas pada
            // tugas"), bukan kalimat pengakuan. Tiga pujian beruntun terasa seperti
            // ramalan murahan — persis kesan yang sedang dihindari. Lebih runyam:
            // cadangan muncul justru saat AI gagal, padahal pengguna tetap membayar.
            val naskahCadangan = hasil.sumberNaskah.startsWith(PREFIKS_CADANGAN)

            val serpih = when {
                naskahCadangan -> emptyList()
                pakaiWangsit -> emptyList() // tidak ada sorotan -> tidak ada serpih tepercaya
                else -> sorotan?.serpih.orEmpty().filter { it.isNotBlank() }
            }

            return RencanaPengakuan(
                tampilkanAdegan1 = true,
                kalimatAdegan1 = kalimat,
                serpihAdegan2 = serpih,
                alasan = buildString {
                    append(if (pakaiWangsit) "adegan1 dari wangsit" else "adegan1 dari sorotan")
                    if (naskahCadangan) append("; adegan2 dilewati (naskah cadangan)")
                    else if (serpih.isEmpty()) append("; adegan2 dilewati (serpih kosong)")
                }
            )
        }
    }
}
