package com.example.kelyra.data.model

// =========================================================================
// HELPER PER-MODUL (TAHAP IX) — dipakai rollout FASE 22-26 ke 5 host tersisa. Hoshi & Zahra
// (TAHAP VIII) sengaja TIDAK diretrofit — blok mereka sudah bekerja & diuji, merombaknya cuma
// menambah risiko regresi tanpa manfaat.
// =========================================================================

private fun StringBuilder.appendRisikoBilaDibiarkan(judul: String, r: RisikoBilaDibiarkan?) {
    if (r == null || (r.mekanisme.isBlank() && r.ongkos.isBlank() && r.penghenti.isBlank())) return
    appendLine("⚠️ $judul:")
    appendLine("• Mekanisme: ${r.mekanisme}")
    appendLine("• Ongkos: ${r.ongkos}")
    appendLine("• Cara Menghentikannya: ${r.penghenti}")
    appendLine()
}

private fun StringBuilder.appendTanggaLatihan(judul: String, item: List<TanggaLatihanItem>) {
    if (item.isEmpty()) return
    appendLine("🧗 $judul:")
    item.forEach { appendLine("• [${it.jenjang}] ${it.laku} -> Tanda Berhasil: ${it.tandaBerhasil}") }
    appendLine()
}

private fun StringBuilder.appendPembukaan(p: Pembukaan?) {
    if (p == null) return
    val resonansi = p.resonansi.filter { it.isNotBlank() }
    if (p.sapaan.isBlank() && p.keperluanmu.isBlank() && resonansi.isEmpty()) return
    appendLine("🔮 PEMBUKAAN:")
    if (p.sapaan.isNotBlank()) appendLine(p.sapaan)
    if (p.keperluanmu.isNotBlank()) appendLine(p.keperluanmu)
    resonansi.forEach { appendLine("• $it") }
    appendLine()
}

private fun StringBuilder.appendLakuHarian(laku: LakuHarian?) {
    if (laku == null) return
    val adaIsi = listOf(
        laku.nama, laku.pemicu, laku.lakuDuaMenit, laku.lakuPenuh, laku.tanda, laku.kalauTerlewat
    ).any { it.isNotBlank() }
    if (!adaIsi) return
    appendLine("🌱 LAKU HARIAN: ${laku.nama}")
    if (laku.pemicu.isNotBlank()) appendLine("• Pemicu: ${laku.pemicu}")
    if (laku.lakuDuaMenit.isNotBlank()) appendLine("• Versi Dua Menit: ${laku.lakuDuaMenit}")
    if (laku.lakuPenuh.isNotBlank()) appendLine("• Versi Penuh: ${laku.lakuPenuh}")
    if (laku.tanda.isNotBlank()) appendLine("• Tanda: ${laku.tanda}")
    if (laku.kalauTerlewat.isNotBlank()) appendLine("• Kalau Terlewat: ${laku.kalauTerlewat}")
    appendLine()
}

private fun StringBuilder.appendTandaMundur(judul: String, item: List<String>) {
    if (item.isEmpty()) return
    appendLine("📉 $judul:")
    item.forEach { appendLine("• $it") }
    appendLine()
}

private fun StringBuilder.appendDuaKutub(judul: String, item: List<DuaKutubItem>) {
    if (item.isEmpty()) return
    appendLine("☯️ $judul:")
    item.forEach { appendLine("• ${it.kutubA} <-> ${it.kutubB} (${it.kondisiPemisah})") }
    appendLine()
}

private fun StringBuilder.appendYangKosongDalamDirimu(yk: YangKosongDalamDirimu?) {
    if (yk == null || (yk.kapasitasYangBelumDiasah.isBlank() && yk.caraMeminjamnyaSementara.isBlank())) return
    appendLine("🫙 YANG KOSONG DALAM DIRIMU:")
    appendLine("• Kapasitas Belum Diasah: ${yk.kapasitasYangBelumDiasah}")
    appendLine("• Cara Meminjamnya Sementara: ${yk.caraMeminjamnyaSementara}")
    appendLine()
}

private fun StringBuilder.appendEmpatLensa(el: EmpatLensa?) {
    if (el == null || (el.warisan.isBlank() && el.yangKauBangun.isBlank() && el.siapaKauKini.isBlank() && el.yangKauTinggalkan.isBlank())) return
    appendLine("🔮 EMPAT LENSA:")
    appendLine("• Warisan: ${el.warisan}")
    appendLine("• Yang Kau Bangun: ${el.yangKauBangun}")
    appendLine("• Siapa Kau Kini: ${el.siapaKauKini}")
    appendLine("• Yang Kau Tinggalkan: ${el.yangKauTinggalkan}")
    appendLine()
}

private fun StringBuilder.appendCerminPertanyaan(item: List<String>, judul: String = "CERMIN PERTANYAAN") {
    if (item.isEmpty()) return
    appendLine("❓ $judul:")
    item.forEach { appendLine("• $it") }
    appendLine()
}

private fun StringBuilder.appendPetaDuaSumbu(judul: String, dt: PetaDuaSumbu?) {
    if (dt == null || (dt.tempoMu.isBlank() && dt.fokusMu.isBlank() && dt.tempoDia.isBlank() && dt.fokusDia.isBlank() && dt.jarakDanGesekannya.isBlank())) return
    appendLine("⏱️ $judul:")
    appendLine("• Tempomu: ${dt.tempoMu} (${dt.fokusMu}) | Tempo Dia: ${dt.tempoDia} (${dt.fokusDia})")
    appendLine("• Jarak & Gesekannya: ${dt.jarakDanGesekannya}")
    appendLine()
}

private fun StringBuilder.appendCerminSilang(cs: CerminSilang?, judul: String = "CERMIN SILANG") {
    if (cs == null || (cs.yangIaCari.isBlank() && cs.yangKauBawaTanpaSadar.isBlank() && cs.bisaDilenturkan.isBlank() && cs.harusDiterima.isBlank() && cs.jalanTengahnya.isBlank())) return
    appendLine("🪞 $judul:")
    appendLine("• Yang Ia Cari: ${cs.yangIaCari}")
    appendLine("• Kau Bawa Tanpa Sadar: ${cs.yangKauBawaTanpaSadar}")
    appendLine("• Bisa Dilenturkan: ${cs.bisaDilenturkan} | Harus Diterima: ${cs.harusDiterima}")
    appendLine("• Jalan Tengahnya: ${cs.jalanTengahnya}")
    appendLine()
}

// Catatan: "tingkat_keyakinan" (MODUL D) SENGAJA tidak punya fungsi append di sini, sama
// seperti Hoshi & Zahra di TAHAP VIII -- lencana kuat/cenderung/tergantung-kondisi itu
// pelengkap visual per-bagian di layar (BadgeKeyakinan), bukan konten naratif yang perlu
// disalin apa adanya ke manuskrip teks polos.

/**
 * Helper to generate the complete, comprehensive reading manuscript text
 * containing every single layer, advice, action item, POV card, and closing statement.
 */
fun formatFullReadingManuscript(
    dukun: Dukun,
    result: ReadingResult,
    birthDate: String = "",
    targetBirthDate: String = "",
    gender: String = ""
): String {
    val envelope = result.envelope
    return buildString {
        appendLine("✨ PETA BATIN & WANGSIT PADEPOKAN KELYRA ✨")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine("✦ SESELARAS: ${dukun.host.uppercase()} (${dukun.title})")
        if (birthDate.isNotBlank()) {
            appendLine("✦ TANGGAL KELAHIRAN: $birthDate ${if (gender.isNotBlank()) "($gender)" else ""}")
        }
        if (targetBirthDate.isNotBlank()) {
            appendLine("✦ PASANGAN / TARGET: $targetBirthDate")
        }
        val titleText = envelope?.gelar?.ifBlank { result.title } ?: result.title
        appendLine("✦ JULUKAN ARKETIPE: ${titleText.uppercase()}")
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        appendLine()

        // 1. Sapaan Pembuka & Wangsit
        if (envelope != null && envelope.sapaPembuka.isNotBlank()) {
            appendLine("📜 SAPAAN PEMBUKA:")
            appendLine("“${envelope.sapaPembuka}”")
            appendLine()
        }

        val mainWangsit = envelope?.wangsit?.ifBlank { result.summary } ?: result.summary
        if (mainWangsit.isNotBlank()) {
            appendLine("🔮 WANGSIT UTAMA:")
            appendLine("“$mainWangsit”")
            appendLine()
        }

        // Pembukaan naskah -- di ATAS seluruh badan, sebelum lapisan per-host,
        // supaya urutannya sama dengan yang dilihat di layar.
        appendPembukaan(
            result.arunaBody?.pembukaan ?: result.bomiBody?.pembukaan
                ?: result.hoshiBody?.pembukaan ?: result.zahraBody?.pembukaan
                ?: result.amanziBody?.pembukaan ?: result.siriusBody?.pembukaan
                ?: result.lianBody?.pembukaan
        )

        // 2. Specialized Character Body Layers
        when (dukun.dukunId) {
            "cermin" -> {
                // FASE 58 (TAHAP XIX) -- urutan & judul disinkronkan dengan ArunaResultView
                // (busur khusus cermin: Kilas Cermin -> Watak Keseharian & Dugaan Asal ->
                // Lapisan Lebih Dalam -> Laku & Langkah). Lihat komentar arsitektur lengkap di
                // Stage3HostResultViews.kt::ArunaResultView. dugaan_asal TIDAK diubah
                // strukturnya, cuma posisi relatifnya (tetap menutup Babak 2) --
                // lihat [[kelyra-dugaan-asal-cermin-only]].
                result.arunaBody?.let { b ->
                    // --- Babak 1: Kilas Cermin ---
                    if (b.tigaRetak.isNotEmpty()) {
                        appendLine("🪞 TIGA RETAK CERMIN:")
                        b.tigaRetak.forEachIndexed { i, r ->
                            appendLine("${i + 1}. [${r.retak}] ➔ ${r.penyingkapan}")
                        }
                        appendLine()
                    }
                    b.lapisPermukaan?.let { lp ->
                        appendLine("🌊 LAPIS PERMUKAAN:")
                        appendLine("• Yang Terlihat Orang: ${lp.yangOrangLihat}")
                        appendLine("• Yang Ditunjukkan di Kelompok: ${lp.yangKauTunjukkanDiKelompok}")
                        appendLine()
                    }
                    // --- Babak 2: Watak Keseharian & Dugaan Asal ---
                    if (b.watakKesehariaan.isNotBlank()) {
                        appendLine("🌤️ WATAK KESEHARIAN:")
                        appendLine(b.watakKesehariaan)
                        appendLine()
                    }
                    if (b.sifatYangDisimpan.isNotBlank()) {
                        appendLine("🌑 SIFAT YANG DISIMPAN:")
                        appendLine(b.sifatYangDisimpan)
                        appendLine()
                    }
                    b.caraKauMeletup?.let { c ->
                        appendLine("🔥 CARA KAU MELETUP:")
                        appendLine("• Sisi Menyalakan: ${c.sisiMenyalakan}")
                        appendLine("• Sisi Memadamkan: ${c.sisiMemadamkan}")
                        appendLine("• Kapan Tiap Sisi Muncul: ${c.kondisiPemisah}")
                        appendLine()
                    }
                    if (b.nasihatMeletup.isNotBlank()) {
                        appendLine("🕯️ NASIHAT MELETUP:")
                        appendLine(b.nasihatMeletup)
                        appendLine()
                    }
                    // FASE 49 (TAHAP XVIII) — d.bentukPencegahan (Tingkat Anak) DAN d.rumah
                    // (Remaja/Dewasa) SALING MENIADAKAN per bacaan, tidak pernah keduanya.
                    b.dugaanAsal?.let { d ->
                        appendLine("🏠 DUGAAN ASAL:")
                        val pencegahan = d.bentukPencegahan
                        if (pencegahan != null) {
                            if (pencegahan.bingkaiWajib.isNotBlank()) appendLine(pencegahan.bingkaiWajib)
                            if (pencegahan.sifatYangDipantau.isNotBlank()) appendLine("Yang Dipantau: ${pencegahan.sifatYangDipantau}")
                            if (pencegahan.kondisiYangMenguatkan.isNotBlank()) appendLine("Kondisi yang Menguatkan: ${pencegahan.kondisiYangMenguatkan}")
                            if (pencegahan.kondisiYangMeredakan.isNotBlank()) appendLine("Kondisi yang Meredakan: ${pencegahan.kondisiYangMeredakan}")
                        } else {
                            if (d.pembuka.isNotBlank()) appendLine(d.pembuka)
                            d.rumah.forEachIndexed { i, rumah ->
                                appendLine("${i + 1}. ${rumah.gambaran} -> ${rumah.yangKauPelajariDiSana}")
                            }
                        }
                        if (d.penutup.isNotBlank()) appendLine(d.penutup)
                        if (d.yangBisaKauLakukanSekarang.isNotBlank()) {
                            appendLine("Yang Bisa Kau Lakukan Sekarang: ${d.yangBisaKauLakukanSekarang}")
                        }
                        appendLine()
                    }
                    // --- Babak 3: Lapisan Lebih Dalam ---
                    b.lapisTengah?.let { lt ->
                        appendLine("🛡️ LAPIS TENGAH:")
                        appendLine("• Cara Memutus: ${lt.caraKauMemutus}")
                        appendLine("• Daya Tahan: ${lt.seberapaKauBertahan}")
                        appendLine("• Batas / Pagar: ${lt.diManaKauMemasangPagar}")
                        appendLine()
                    }
                    b.lapisKarya?.let { lk ->
                        appendLine("🌾 LAPIS KARYA & REZEKI:")
                        appendLine("• Panggilan: ${lk.panggilan}")
                        appendLine("• Pintu Rezeki: ${lk.pintuRezeki} (Cara Buka: ${lk.caraMembukanya})")
                        appendLine("• Keahlian Terpendam: ${lk.keahlianYangBelumKaupakai}")
                        appendLine("• Hubungan Dengan Nilai: ${lk.hubunganmuDenganNilai}")
                        appendLine()
                    }
                    b.lapisDasar?.let { ld ->
                        appendLine("⚓ LAPIS DASAR (SIMPUL BATIN):")
                        appendLine("• Simpul: ${ld.namaSimpul}")
                        appendLine("• Akar: ${ld.akarnya}")
                        appendLine("• Pola Berulang: ${ld.putaranBerulang}")
                        appendLine("• Harga yang Dibayar: ${ld.yangKaubayar}")
                        appendLine()
                    }
                    appendDuaKutub("DUA KUTUB DALAM DIRIMU", b.duaKutub)
                    if (b.ambangNego.isNotBlank()) {
                        appendLine("🤝 AMBANG NEGOSIASI:")
                        appendLine(b.ambangNego)
                        appendLine()
                    }
                    appendRisikoBilaDibiarkan("RISIKO BILA DIBIARKAN", b.risikoBilaDibiarkan)
                    appendTandaMundur("TANDA KAU SEDANG MUNDUR", b.tandaKauMundur)
                    if (b.pantulanUtuh.isNotBlank()) {
                        appendLine("✨ PANTULAN UTUH:")
                        appendLine(b.pantulanUtuh)
                        appendLine()
                    }
                    // --- Babak 4: Laku & Langkah ---
                    if (b.lakuFajar.isNotEmpty()) {
                        appendLine("🌅 LAKU FAJAR (PANDUAN PRAKTIK):")
                        b.lakuFajar.forEachIndexed { i, lf ->
                            appendLine("${i + 1}. ${lf.laku}")
                            appendLine("   - Cara: ${lf.caranya}")
                            appendLine("   - Waktu: ${lf.waktunya}")
                            appendLine("   - Tanda Luruh: ${lf.tandaLuruh}")
                        }
                        appendLine()
                    }
                    appendTanggaLatihan("TANGGA LATIHAN", b.tanggaLatihan)
                    appendYangKosongDalamDirimu(b.yangKosongDalamDirimu)
                    appendEmpatLensa(b.empatLensa)
                    // --- Babak 5: Refleksi Penutup ---
                    appendCerminPertanyaan(b.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
                }
            }
            "comblang" -> {
                // FASE 52 (TAHAP XIX) -- urutan & judul disinkronkan dengan BomiResultView
                // (busur khusus comblang: Citra di Luar -> Sisi Asli Kalian Berdua -> Titik
                // Gesek -> Jalan Rukun & Bertumbuh). Lihat komentar arsitektur lengkap di
                // Stage3HostResultViews.kt::BomiResultView. "tingkat_keyakinan" SENGAJA tetap
                // tidak dicetak di sini -- lihat catatan tetap di atas fungsi ini (keputusan
                // lama, bukan celah baru), jadi babak "Refleksi Penutup" di UI cuma
                // menyisakan cermin_pertanyaan di manuskrip.
                result.bomiBody?.let { b ->
                    // --- Babak 1: Citra di Luar ---
                    b.panelSatuDariLuar?.let { p1 ->
                        appendLine("👁️ YANG TERLIHAT, YANG SEBENARNYA:")
                        appendLine("• Yang Terlihat Orang: ${p1.yangOrangLihat}")
                        appendLine("• Yang Sebenarnya: ${p1.yangSebenarnya}")
                        appendLine()
                    }
                    // --- Babak 2: Sisi Asli Kalian Berdua ---
                    b.panelDuaSisiKamu?.let { p2 ->
                        appendLine("🪞 SISI DIRIMU:")
                        appendLine("• Cara Mendekat: ${p2.caraKauMendekat}")
                        appendLine("• Saat Menarik Diri: ${p2.saatKauMenarikDiri}")
                        appendLine("• Saat Lelah: ${p2.saatKauLelah}")
                        appendLine("• Batas Yang Dijaga: ${p2.batasYangKauJaga}")
                        appendLine()
                    }
                    b.panelTigaSisiDia?.let { p3 ->
                        appendLine("🪞 SISI DIA:")
                        appendLine("• Cara Mendekat: ${p3.caraKauMendekat}")
                        appendLine("• Saat Menarik Diri: ${p3.saatKauMenarikDiri}")
                        appendLine("• Saat Lelah: ${p3.saatKauLelah}")
                        appendLine("• Batas Yang Dijaga: ${p3.batasYangKauJaga}")
                        appendLine()
                    }
                    if (b.panelEmpatTakTerucap.isNotEmpty()) {
                        appendLine("💭 YANG BELUM TERUCAP:")
                        b.panelEmpatTakTerucap.forEach { appendLine("• $it") }
                        appendLine()
                    }
                    // --- Babak 3: Titik Gesek ---
                    b.iramaHarian?.let { ih ->
                        appendLine("⏳ BEDA KECEPATAN SEHARI-HARI:")
                        appendLine("• Tempomu: ${ih.tempoKamu} | Tempo Dia: ${ih.tempoDia}")
                        appendLine("• Titik Tabrakan: ${ih.diManaBertabrakan}")
                        appendLine()
                    }
                    appendPetaDuaSumbu("BEDA ARAH & PRIORITAS", b.petaDuaSumbu)
                    if (b.neracaKuasa.isNotBlank()) {
                        appendLine("⚖️ NERACA KUASA:")
                        appendLine(b.neracaKuasa)
                        appendLine()
                    }
                    b.neracaMemberi?.let { nm ->
                        appendLine("⚖️ SIAPA LEBIH BANYAK MEMBERI:")
                        appendLine("• Dinamika: ${nm.siapaMerasaLebihBanyakMemberi}")
                        appendLine("• Kenyataan: ${nm.yangSebenarnyaTerjadi}")
                        appendLine()
                    }
                    appendDuaKutub("DUA SISI YANG MUNCUL BERGANTIAN", b.duaKutub)
                    appendTandaMundur("TANDA KALIAN MULAI MENJAUH", b.tandaKauMundur)
                    appendRisikoBilaDibiarkan("RISIKO BILA DIBIARKAN", b.risikoBilaDibiarkan)
                    // --- Babak 4: Jalan Rukun & Bertumbuh ---
                    appendCerminSilang(b.cerminSilang, "MENEMUKAN JALAN TENGAH")
                    if (b.kunciPenakluk.isNotEmpty()) {
                        appendLine("🔑 YANG MEMBUATNYA LULUH:")
                        b.kunciPenakluk.forEach { appendLine("• ${it.laku} (Saat: ${it.kapan}) -> ${it.kenapaManjurPadanya}") }
                        appendLine()
                    }
                    if (b.pantanganMaut.isNotEmpty()) {
                        appendLine("⚠️ YANG SEBAIKNYA DIHINDARI:")
                        b.pantanganMaut.forEach { appendLine("• ${it.pantangan} -> Akibat batin: ${it.yangTerjadiDiBatinnya}") }
                        appendLine()
                    }
                    if (b.lakuMerajut.isNotEmpty()) {
                        appendLine("🧶 LANGKAH MERAWAT HUBUNGAN:")
                        b.lakuMerajut.forEach { appendLine("• ${it.laku}: ${it.caranya} (Tanda reda: ${it.tandaMengendur})") }
                        appendLine()
                    }
                    appendTanggaLatihan("TANGGA LATIHAN", b.tanggaLatihan)
                    b.bahasaKasih?.let { bk ->
                        appendLine("💌 BAHASA KASIH:")
                        appendLine("• Caramu Memberi: ${bk.caramuMemberi} | Cara Kau Ingin Diterima: ${bk.caraKauInginDiterima}")
                        appendLine("• Cara Dia Memberi: ${bk.caraDiaMemberi} | Cara Dia Ingin Diterima: ${bk.caraDiaInginDiterima}")
                        appendLine()
                    }
                    if (b.pertumbuhanBersama.isNotBlank()) {
                        appendLine("🌱 PERTUMBUHAN BERSAMA:")
                        appendLine(b.pertumbuhanBersama)
                        appendLine()
                    }
                    // FASE 51 sempat mencetak dugaan_asal di sini, DICABUT atas permintaan
                    // eksplisit pemilik -- "dugaan rumah hanya ada di ARUNA". corak_benang_jodoh
                    // di bawah TIDAK ikut dicabut -- fitur terpisah, tidak disinggung permintaan itu.
                    b.corakBenangJodoh?.let { cbj ->
                        appendLine("🧵 POLA JODOH KALIAN:")
                        if (cbj.corakMenyeluruh.isNotBlank()) appendLine(cbj.corakMenyeluruh)
                        if (cbj.titikHarmoniAlami.isNotBlank()) appendLine("Titik Harmoni Alami: ${cbj.titikHarmoniAlami}")
                        if (cbj.titikGesekAlami.isNotBlank()) appendLine("Titik Gesek Alami: ${cbj.titikGesekAlami}")
                        appendLine()
                    }
                    appendLakuHarian(b.lakuHarian)
                    // --- Babak 5: Refleksi Penutup ---
                    appendCerminPertanyaan(b.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
                }
            }
            "sinyal" -> {
                // FASE 54 (TAHAP XIX) -- urutan & judul disinkronkan dengan HoshiResultView
                // (busur khusus sinyal: Skor & Radar -> Membaca Dia -> Risiko Salah Baca ->
                // Latihan & Langkah). Lihat komentar arsitektur lengkap di
                // Stage3HostResultViews.kt::HoshiResultView.
                result.hoshiBody?.let { b ->
                    // --- Babak 1: Skor & Radar ---
                    b.teraUtama?.let { tu ->
                        appendLine("🎯 TERA UTAMA:")
                        appendLine("• Angka Keselarasan: ${tu.angka}% - ${tu.sebutan}")
                        appendLine("• Sabda: ${tu.satuKalimat}")
                        appendLine()
                    }
                    if (b.teraRanah.isNotEmpty()) {
                        appendLine("📊 TERA RANAH:")
                        b.teraRanah.forEach { appendLine("• ${it.ranah} (${it.angka}%): ${it.bunyinya}") }
                        appendLine()
                    }
                    // --- Babak 2: Membaca Dia ---
                    b.pamormu?.let { p ->
                        appendLine("🌟 PAMORMU:")
                        appendLine("• Taraf: ${p.taraf}")
                        appendLine("• Sebab: ${p.sebabnya}")
                        appendLine("• Pergeseran: ${p.apaYangMenggesernya}")
                        appendLine()
                    }
                    b.topengDanIsi?.let { t ->
                        appendLine("🎭 TOPENG DAN ISI:")
                        appendLine("• Yang Ditunjukkan: ${t.yangIaTunjukkan}")
                        appendLine("• Yang Disimpan: ${t.yangIaSimpan}")
                        appendLine()
                    }
                    if (b.gerakTerbaca.isNotEmpty()) {
                        appendLine("🔍 GERAK TERBACA:")
                        b.gerakTerbaca.forEach {
                            appendLine("• [${it.gerakYangKaulihat}] -> Artinya: ${it.artinya} (Bukan: ${it.bukanBerarti})")
                        }
                        appendLine()
                    }
                    if (b.polaKetertarikanmu.isNotBlank()) {
                        appendLine("🔁 POLA KETERTARIKANMU:")
                        appendLine(b.polaKetertarikanmu)
                        appendLine()
                    }
                    // --- Babak 3: Risiko Salah Baca ---
                    b.duaTempoKalian?.let { dt ->
                        appendLine("⏱️ DUA TEMPO KALIAN:")
                        appendLine("• Tempomu: ${dt.tempoMu} (${dt.fokusMu}) | Tempo Dia: ${dt.tempoDia} (${dt.fokusDia})")
                        appendLine("• Jarak & Gesekannya: ${dt.jarakDanGesekannya}")
                        appendLine()
                    }
                    appendCerminSilang(b.cerminSilang, "MENEMUKAN JALAN TENGAH")
                    if (b.duaKutub.isNotEmpty()) {
                        appendLine("☯️ DUA KUTUB DALAM DIRIMU:")
                        b.duaKutub.forEach { appendLine("• ${it.kutubA} <-> ${it.kutubB} (${it.kondisiPemisah})") }
                        appendLine()
                    }
                    b.ambangMengejarmu?.let { a ->
                        appendLine("⚡ KAPAN SAATNYA BERHENTI:")
                        appendLine("• Batas Bertahan: ${a.sampaiManaKauBertahan}")
                        appendLine("• Tanda Berhenti: ${a.tandaUntukBerhenti}")
                        appendLine()
                    }
                    b.risikoBilaDibiarkan?.let { r ->
                        appendLine("⚠️ RISIKO BILA DIBIARKAN:")
                        appendLine("• Mekanisme: ${r.mekanisme}")
                        appendLine("• Ongkos: ${r.ongkos}")
                        appendLine("• Cara Menghentikannya: ${r.penghenti}")
                        appendLine()
                    }
                    if (b.tandaKauMundur.isNotEmpty()) {
                        appendLine("📉 TANDA KAU SEDANG MUNDUR:")
                        b.tandaKauMundur.forEach { appendLine("• $it") }
                        appendLine()
                    }
                    // --- Babak 4: Latihan & Langkah ---
                    if (b.latihanDiri.isNotEmpty()) {
                        appendLine("🧘 LATIHAN UNTUK DIRIMU SENDIRI:")
                        b.latihanDiri.forEach { appendLine("• [${it.jenjang}] ${it.laku} -> Tanda Berhasil: ${it.tandaBerhasil}") }
                        appendLine()
                    }
                    if (b.lakuTujuhHari.isNotEmpty()) {
                        appendLine("🗓️ LAKU TUJUH HARI:")
                        b.lakuTujuhHari.forEachIndexed { i, l ->
                            appendLine("${i + 1}. ${l.laku} (Cara: ${l.caranya}, Tanda Hasil: ${l.tandaBerhasil})")
                        }
                        appendLine()
                    }
                    b.kalimatPemantik?.let { kp ->
                        appendLine("💬 KALIMAT PEMANTIK:")
                        appendLine("“${kp.teks}”")
                        appendLine("• Lepas Saat: ${kp.lepasSaat}")
                        appendLine("• Jangan Dilepas Bila: ${kp.janganDilepasBila}")
                        appendLine()
                    }
                    b.yangKosongDalamDirimu?.let { yk ->
                        appendLine("🫙 YANG KOSONG DALAM DIRIMU:")
                        appendLine("• Kapasitas Belum Diasah: ${yk.kapasitasYangBelumDiasah}")
                        appendLine("• Cara Meminjamnya Sementara: ${yk.caraMeminjamnyaSementara}")
                        appendLine()
                    }
                    appendLakuHarian(b.lakuHarian)
                    // --- Babak 5: Refleksi Penutup ---
                    appendCerminPertanyaan(b.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
                }
            }
            "tabib" -> {
                // FASE 55 (TAHAP XIX) -- urutan & judul disinkronkan dengan ZahraResultView
                // (busur khusus tabib: Potret Kalian Saat Ini -> Di Mana Lukanya Bermula ->
                // Luka Siapa Punya Siapa -> Jalan Menenun Ulang). Lihat komentar arsitektur
                // lengkap di Stage3HostResultViews.kt::ZahraResultView.
                result.zahraBody?.let { b ->
                    // --- Babak 1: Potret Kalian Saat Ini ---
                    b.benangKamu?.let { bk ->
                        appendLine("🧵 BENANG JIWA KAMU: Warna ${bk.warna}")
                        appendLine("• Saat Menegang: ${bk.saatMenegang} | Saat Membeku: ${bk.saatMembeku}")
                    }
                    b.benangDia?.let { bd ->
                        appendLine("🧵 BENANG JIWA DIA: Warna ${bd.warna}")
                        appendLine("• Saat Menegang: ${bd.saatMenegang} | Saat Membeku: ${bd.saatMembeku}")
                        appendLine()
                    }
                    if (b.pantulanKalian.isNotBlank()) {
                        appendLine("🌊 GAMBARAN HUBUNGAN KALIAN:")
                        appendLine(b.pantulanKalian)
                        appendLine()
                    }
                    // --- Babak 2: Di Mana Lukanya Bermula ---
                    b.titikSilang?.let { ts ->
                        appendLine("⚡ TITIK SILANG: ${ts.diMana} (${ts.kenapaDiSitu})")
                        appendLine()
                    }
                    b.bedaIrama?.let { bi ->
                        appendLine("⏳ BEDA IRAMA:")
                        appendLine("• Tempomu: ${bi.tempomu} | Tempo Dia: ${bi.tempoDia}")
                        appendLine("• Yang Terjadi: ${bi.yangTerjadiSaatBertemu}")
                        appendLine()
                    }
                    if (b.akarYangSebenarnya.isNotBlank()) {
                        appendLine("🔍 AKAR YANG SEBENARNYA:")
                        appendLine(b.akarYangSebenarnya)
                        appendLine()
                    }
                    b.simpulTertua?.let { st ->
                        appendLine("⚓ POLA LAMA YANG TERUS BERULANG:")
                        appendLine("• Bentuk: ${st.bentuknya}")
                        appendLine("• Muncul Sejak: ${st.sejakPolaIniMuncul}")
                        appendLine()
                    }
                    // --- Babak 3: Luka Siapa Punya Siapa ---
                    b.duaJenisLuka?.let { dl ->
                        appendLine("🩹 DUA JENIS LUKA:")
                        appendLine("• Kau Bawa Sendiri: ${dl.lukaYangKauBawaSendiri}")
                        appendLine("• Lahir dari Hubungan Ini: ${dl.lukaDariHubunganIni}")
                        appendLine()
                    }
                    b.neracaLuka?.let { nl ->
                        appendLine("⚖️ SIAPA MERASA LEBIH BANYAK MEMBERI:")
                        appendLine("• Dinamika: ${nl.siapaMerasaLebihBanyakMemberi}")
                        appendLine("• Sebab Penumpukan: ${nl.kenapaItuMenumpuk}")
                        appendLine()
                    }
                    b.duaTenun?.let { dt ->
                        appendLine("🧶 POLA JALINAN KALIAN:")
                        appendLine("• Polanya Kalau Disatukan: ${dt.polanyaKalauDisatukan}")
                        appendLine("• Titik Kuat: ${dt.titikKuatTenunan} | Titik Rapuh: ${dt.titikRapuhTenunan}")
                        appendLine()
                    }
                    if (b.duaKutub.isNotEmpty()) {
                        appendLine("☯️ DUA SISI YANG MUNCUL BERGANTIAN:")
                        b.duaKutub.forEach { appendLine("• ${it.kutubA} <-> ${it.kutubB} (${it.kondisiPemisah})") }
                        appendLine()
                    }
                    if (b.tandaKauMundur.isNotEmpty()) {
                        appendLine("📉 TANDA KALIAN SEDANG MUNDUR:")
                        b.tandaKauMundur.forEach { appendLine("• $it") }
                        appendLine()
                    }
                    b.risikoBilaDibiarkan?.let { r ->
                        appendLine("⚠️ RISIKO BILA DIBIARKAN:")
                        appendLine("• Mekanisme: ${r.mekanisme}")
                        appendLine("• Ongkos: ${r.ongkos}")
                        appendLine("• Cara Menghentikannya: ${r.penghenti}")
                        appendLine()
                    }
                    // --- Babak 4: Jalan Menenun Ulang ---
                    if (b.menenunUlang.isNotEmpty()) {
                        appendLine("🌿 MENENUN ULANG HUBUNGAN:")
                        b.menenunUlang.forEach { appendLine("• [${it.langkah}] (Waktu: ${it.kapan}) -> Tanda Reda: ${it.tandaReda}") }
                        appendLine()
                    }
                    b.bahasaPermintaanMaaf?.let { bm ->
                        appendLine("🙏 BAHASA PERMINTAAN MAAF:")
                        appendLine("• Caramu Paling Pas: ${bm.caramuPalingPas}")
                        appendLine("• Cara Dia Paling Pas: ${bm.caraDiaPalingPas}")
                        appendLine()
                    }
                    b.kalimatPenawar?.let { kp ->
                        appendLine("💬 KALIMAT PENAWAR:")
                        appendLine("“${kp.teks}”")
                        appendLine("• Gunakan Saat: ${kp.lepasSaat}")
                        appendLine("• Hindari Bila: ${kp.janganDilepasBila}")
                        appendLine()
                    }
                    if (b.tandaPemulihanBertahap.isNotEmpty()) {
                        appendLine("🌱 TANDA PEMULIHAN BERTAHAP:")
                        b.tandaPemulihanBertahap.forEach { appendLine("• [${it.tahap}] ${it.tandanya}") }
                        appendLine()
                    }
                    appendLakuHarian(b.lakuHarian)
                    // --- Babak 5: Refleksi Penutup ---
                    if (b.cerminPertanyaan.isNotEmpty()) {
                        appendLine("❓ PERTANYAAN UNTUK DIRENUNGKAN:")
                        b.cerminPertanyaan.forEach { appendLine("• $it") }
                        appendLine()
                    }
                }
            }
            "pimpinan" -> {
                // FASE 56 (TAHAP XIX) -- urutan & judul disinkronkan dengan AmanziResultView
                // (busur khusus pimpinan: Bagaimana Kau Dilihat -> Mengenal Sang Pemimpin ->
                // Pola yang Terus Berulang -> Arah yang Benar). Lihat komentar arsitektur
                // lengkap di Stage3HostResultViews.kt::AmanziResultView.
                result.amanziBody?.let { b ->
                    // --- Babak 1: Bagaimana Kau Dilihat ---
                    b.posisimuSekarang?.let { p ->
                        appendLine("🧭 POSISIMU:")
                        appendLine("• Terbaca Sebagai: ${p.terbacaSebagai}")
                        appendLine("• Yang Belum Dilihat Atasan: ${p.yangBelumIaLihat}")
                        appendLine()
                    }
                    if (b.dirimuDilihatDariAtas.isNotBlank()) {
                        appendLine("🔭 DIRIMU DILIHAT DARI ATAS:")
                        appendLine(b.dirimuDilihatDariAtas)
                        appendLine()
                    }
                    // --- Babak 2: Mengenal Sang Pemimpin ---
                    b.rasiSangPemimpin?.let { r ->
                        appendLine("👑 RASI ATASAN:")
                        appendLine("• Cara Memutus: ${r.caraIaMemutus}")
                        appendLine("• Cara Menilai Orang: ${r.caraIaMenilaiOrang}")
                        appendLine("• Saat Tertekan: ${r.saatIaTertekan}")
                        appendLine()
                    }
                    b.arahAngin?.let { a ->
                        appendLine("🌪️ YANG DITAKUTKAN PEMIMPINMU:")
                        appendLine("• Yang Ditakutkan Atasan: ${a.yangIaTakutkan}")
                        appendLine("• Tandanya: ${a.tandanyaApa}")
                        appendLine()
                    }
                    // --- Babak 3: Pola yang Terus Berulang ---
                    b.pusaranYangBerulang?.let { pb ->
                        appendLine("🔄 POLA YANG TERUS BERULANG:")
                        appendLine("• Pola: ${pb.pola}")
                        appendLine("• Kenapa Terulang: ${pb.kenapaTerulangDenganAtasanBerbeda}")
                        appendLine()
                    }
                    if (b.kenapaSelaluBegini.isNotBlank()) {
                        appendLine("🔁 KENAPA SELALU BEGINI:")
                        appendLine(b.kenapaSelaluBegini)
                        appendLine()
                    }
                    if (b.karangTersembunyi.isNotEmpty()) {
                        appendLine("⚠️ JEBAKAN TERSEMBUNYI:")
                        b.karangTersembunyi.forEach { appendLine("• ${it.jebakan} -> Dampak: ${it.akibatYangTakTerlihat}") }
                        appendLine()
                    }
                    b.batasDagumu?.let { bd ->
                        appendLine("⚖️ BATAS TOLERANSIMU:")
                        appendLine("• Batas Mengalah: ${bd.sampaiManaKauMengalah}")
                        appendLine("• Kapan Menuntut: ${bd.kapanKauBolehMenuntut}")
                        appendLine()
                    }
                    appendPetaDuaSumbu("BEDA ARAH & PRIORITAS", b.petaDuaSumbu)
                    appendCerminSilang(b.cerminSilang, "MENEMUKAN JALAN TENGAH")
                    appendTandaMundur("TANDA KAU SEDANG MUNDUR", b.tandaKauMundur)
                    // --- Babak 4: Arah yang Benar ---
                    if (b.arahYangBenar.isNotEmpty()) {
                        appendLine("🎯 SIASAT YANG MEMPAN:")
                        b.arahYangBenar.forEach { appendLine("• ${it.siasat} (Cara: ${it.caranya}) -> Alasan: ${it.kenapaMempanPadaLangitIni}") }
                        appendLine()
                    }
                    if (b.kemampuanYangPerluKauBangun.isNotBlank()) {
                        appendLine("🧗 KEMAMPUAN YANG PERLU KAU BANGUN:")
                        appendLine(b.kemampuanYangPerluKauBangun)
                        appendLine()
                    }
                    b.naskahSatuHalaman?.let { n ->
                        appendLine("📄 NASKAH SATU HALAMAN (SIAP AJUKAN):")
                        appendLine("Kepada: ${n.kepada}")
                        appendLine("Perkara: ${n.perkara}")
                        appendLine("Keadaan: ${n.keadaan}")
                        appendLine("Dua Jalan: ${n.duaJalan}")
                        appendLine("Usulku: ${n.usulku}")
                        appendLine("Yang Dibutuhkan: ${n.yangKubutuh}")
                        appendLine()
                    }
                    appendTanggaLatihan("TANGGA LATIHAN", b.tanggaLatihan)
                    appendEmpatLensa(b.empatLensa)
                    appendLakuHarian(b.lakuHarian)
                    // --- Babak 5: Refleksi Penutup ---
                    appendCerminPertanyaan(b.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
                }
            }
            "saudagar" -> {
                // FASE 53 (TAHAP XIX) -- urutan & judul disinkronkan dengan SiriusResultView
                // (busur khusus saudagar: Modal Alami -> Cara Kau Bekerja -> Titik Mentok ->
                // Yang Belum Dijual & Langkah Maju). Lihat komentar arsitektur lengkap di
                // Stage3HostResultViews.kt::SiriusResultView.
                result.siriusBody?.let { b ->
                    // --- Babak 1: Modal Alami ---
                    b.empatCahaya?.let { ec ->
                        appendLine("🌟 EMPAT CAHAYA KARIER:")
                        ec.cahayaGairah?.let { appendLine("1. Cahaya Gairah (${it.terang}%): ${it.isi} (Tampak: ${it.tampakSaat})") }
                        ec.cahayaPanggilan?.let { appendLine("2. Cahaya Panggilan (${it.terang}%): ${it.isi} (Dibutuhkan: ${it.dibutuhkanOleh})") }
                        ec.cahayaRezeki?.let { appendLine("3. Cahaya Rezeki (${it.terang}%): ${it.isi} (Bidang: ${it.bidang})") }
                        ec.cahayaKeahlian?.let { appendLine("4. Cahaya Keahlian (${it.terang}%): ${it.isi} (Cara Pakai: ${it.caraMemakainya})") }
                        appendLine()
                    }
                    b.cahayaPalingRedup?.let { cr ->
                        appendLine("🕯️ CAHAYA PALING REDUP:")
                        appendLine("• Yang Mana: ${cr.yangMana}")
                        appendLine("• Sebab Belum Nyala: ${cr.kenapaBelumMenyala}")
                        appendLine("• Pemicu Nyala: ${cr.apaYangMenyalakannya}")
                        appendLine()
                    }
                    if (b.benangMerahKariermu.isNotBlank()) {
                        appendLine("🧭 BENANG MERAH KARIER:")
                        appendLine(b.benangMerahKariermu)
                        appendLine()
                    }
                    // --- Babak 2: Cara Kau Bekerja ---
                    b.medanKerjamu?.let { m ->
                        appendLine("💼 MEDAN KERJA:")
                        appendLine("• Kau Hidup Di: ${m.kauHidupDi}")
                        appendLine("• Kau Layu Di: ${m.kauLayuDi}")
                        appendLine("• Peran di Tim: ${m.peranmuDiTim}")
                        appendLine()
                    }
                    b.dayaTahanmu?.let { d ->
                        appendLine("🛡️ DAYA TAHAN:")
                        appendLine("• Hal yang Berubah: ${d.padaHalYangBerubah}")
                        appendLine("• Hal Jangka Panjang: ${d.padaHalYangPanjang}")
                        appendLine()
                    }
                    b.caramuMenakarDiri?.let { cn ->
                        appendLine("⚖️ CARA MENAKAR DIRI:")
                        appendLine("• Menghargai Kerja: ${cn.caraKauMenghargaiKerjamu}")
                        appendLine("• Jebakan Menjual Murah: ${cn.kapanKauMenjualMurah}")
                        appendLine()
                    }
                    // --- Babak 3: Titik Mentok ---
                    b.titikKurasKariermu?.let { tk ->
                        appendLine("⚡ TITIK KURAS KARIER:")
                        appendLine("• Yang Menguras: ${tk.yangMenguras}")
                        appendLine("• Tanda Mulai Terkuras: ${tk.tandanyaSaatMulaiTerkuras}")
                        appendLine()
                    }
                    b.simpulArah?.let { sa ->
                        appendLine("⚓ SIMPUL ARAH & KEBUNTUAN:")
                        appendLine("• Kebuntuan: ${sa.kebuntuan} (Saat: ${sa.dalamKeadaanApaMuncul})")
                        appendLine()
                    }
                    b.kapasitasVsAmbisi?.let { kva ->
                        appendLine("📏 KAPASITAS VS AMBISI:")
                        appendLine("• Kapasitasmu Sekarang: ${kva.kapasitasmuSekarang}")
                        appendLine("• Ambisi yang Kau Incar: ${kva.ambisiYangKauIncar}")
                        appendLine("• Jaraknya: ${kva.jaraknya}")
                        appendLine()
                    }
                    appendRisikoBilaDibiarkan("PLAFON & PENGUNGKITNYA", b.plafonDanPengungkitnya)
                    appendTandaMundur("TANDA KAU SEDANG MUNDUR", b.tandaKauMundur)
                    // --- Babak 4: Yang Belum Dijual & Langkah Maju ---
                    if (b.keahlianYangBelumKaujual.isNotBlank()) {
                        appendLine("💎 KEAHLIAN YANG BELUM KAUJUAL:")
                        appendLine(b.keahlianYangBelumKaujual)
                        appendLine()
                    }
                    if (b.arahRezeki.isNotBlank()) {
                        appendLine("🧭 ARAH REZEKI:")
                        appendLine(b.arahRezeki)
                        appendLine()
                    }
                    b.kunciPergeseran?.let { kp ->
                        appendLine("🔑 KUNCI PERGESERAN:")
                        appendLine("• Arah Baru: ${kp.arahBelumDicoba}")
                        appendLine("• Langkah Pertama: ${kp.langkahPertama}")
                        appendLine()
                    }
                    appendYangKosongDalamDirimu(b.yangKosongDalamDirimu)
                    appendTanggaLatihan("TANGGA LATIHAN", b.tanggaLatihan)
                    appendEmpatLensa(b.empatLensa)
                    // FASE 50 sempat mencetak dugaan_asal di sini, DICABUT atas permintaan
                    // eksplisit pemilik -- "dugaan rumah hanya ada di ARUNA, tidak ada di
                    // yang lain." Lihat blok "cermin" untuk satu-satunya tempat yang sah.
                    appendLakuHarian(b.lakuHarian)
                    // --- Babak 5: Refleksi Penutup ---
                    appendCerminPertanyaan(b.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
                }
            }
            "empu" -> {
                // FASE 57 (TAHAP XIX) -- urutan & judul disinkronkan dengan LianResultView
                // (busur khusus empu: Kecocokan Awal -> Neraca Kongsi -> Titik Rawan -> Klausul
                // & Langkah). Lihat komentar arsitektur lengkap di
                // Stage3HostResultViews.kt::LianResultView.
                result.lianBody?.let { b ->
                    // --- Babak 1: Kecocokan Awal ---
                    b.kesanPertamaVsKenyataan?.let { k ->
                        appendLine("🤝 KESAN AWAL VS KENYATAAN:")
                        appendLine("• Yang Tampak: ${k.yangTampak}")
                        appendLine("• Yang Terbaca: ${k.yangTerbaca}")
                        appendLine()
                    }
                    // --- Babak 2: Neraca Kongsi ---
                    if (b.kolomMenguatkan.isNotEmpty()) {
                        appendLine("📈 KOLOM MENGUATKAN KONGSI:")
                        b.kolomMenguatkan.forEach { appendLine("• ${it.pos}: Nilai ${it.nilainya} (Biaya: ${it.biayanya})") }
                        appendLine()
                    }
                    if (b.kolomMembebani.isNotEmpty()) {
                        appendLine("📉 KOLOM MEMBEBANI KONGSI:")
                        b.kolomMembebani.forEach { appendLine("• ${it.pos}: Dampak ${it.nilainya} (Biaya: ${it.biayanya})") }
                        appendLine()
                    }
                    if (b.intisariDia.isNotBlank()) {
                        appendLine("💡 INTISARI KARAKTER:")
                        appendLine(b.intisariDia)
                        appendLine()
                    }
                    b.neracaKontribusi?.let { nk ->
                        appendLine("⚖️ SIAPA MERASA LEBIH BANYAK BERKONTRIBUSI:")
                        appendLine("• Yang Merasa Lebih Banyak Berkontribusi: ${nk.siapaMerasaLebihBanyakMemberi}")
                        appendLine("• Kenyataannya: ${nk.yangSebenarnyaTerjadi}")
                        appendLine()
                    }
                    // --- Babak 3: Titik Rawan ---
                    b.bedaIramaKerja?.let { bi ->
                        appendLine("⏳ BEDA IRAMA KERJA:")
                        appendLine("• Tempomu: ${bi.tempomu} | Tempo Dia: ${bi.tempoDia}")
                        appendLine("• Titik Tabrakan: ${bi.titikTabrakan}")
                        appendLine()
                    }
                    b.pusaranKongsi?.let { pk ->
                        appendLine("🔄 POLA KONGSI YANG BERULANG:")
                        appendLine("• Pola: ${pk.pola}")
                        appendLine("• Kenapa Terulang: ${pk.kenapaTerulang}")
                        appendLine()
                    }
                    appendTandaMundur("TANDA AWAL RETAK", b.tandaAwalRetak)
                    appendPetaDuaSumbu("BEDA ARAH & PRIORITAS", b.petaDuaSumbu)
                    appendCerminSilang(b.cerminSilang, "MENEMUKAN JALAN TENGAH")
                    appendRisikoBilaDibiarkan("RISIKO BILA DIBIARKAN", b.risikoBilaDibiarkan)
                    b.garisBawah?.let { gb ->
                        appendLine("⚖️ GARIS BAWAH / KESIMPULAN:")
                        appendLine("• Putusan: ${gb.putusan}")
                        appendLine("• Sebab: ${gb.sebabnya}")
                        appendLine()
                    }
                    // --- Babak 4: Klausul & Langkah ---
                    if (b.lakukan.isNotEmpty()) {
                        appendLine("✅ HAL YANG HARUS DILAKUKAN:")
                        b.lakukan.forEach { appendLine("• ${it.tindakan}: ${it.alasan} (Hasil: ${it.akibat})") }
                        appendLine()
                    }
                    if (b.hindari.isNotEmpty()) {
                        appendLine("❌ HAL YANG HARUS DIHINDARI:")
                        b.hindari.forEach { appendLine("• ${it.tindakan}: ${it.alasan} (Risiko: ${it.akibat})") }
                        appendLine()
                    }
                    if (b.klausulYangPerluDitulis.isNotBlank()) {
                        appendLine("📜 KLAUSUL YANG PERLU DITULIS:")
                        appendLine(b.klausulYangPerluDitulis)
                        appendLine()
                    }
                    b.naskahSiapPakai?.let { nsp ->
                        appendLine("📜 PANDUAN KERJA / NASKAH:")
                        if (nsp.wewenangA.isNotBlank()) appendLine("• Wewenang Kamu: ${nsp.wewenangA}")
                        if (nsp.wewenangB.isNotBlank()) appendLine("• Wewenang Rekan: ${nsp.wewenangB}")
                        if (nsp.bersama.isNotBlank()) appendLine("• Diputuskan Bersama: ${nsp.bersama}")
                        if (nsp.tumbuhSuburDi.isNotBlank()) appendLine("• Tumbuh Subur Di: ${nsp.tumbuhSuburDi}")
                        if (nsp.retakSaat.isNotBlank()) appendLine("• Retak Saat: ${nsp.retakSaat}")
                        if (nsp.caraMemberiArahan.isNotBlank()) appendLine("• Cara Memberi Arahan: ${nsp.caraMemberiArahan}")
                        if (nsp.batasBawah.isNotBlank()) appendLine("• Batas Bawah: ${nsp.batasBawah}")
                        if (nsp.kartuTruf.isNotBlank()) appendLine("• Kartu Truf: ${nsp.kartuTruf}")
                        if (nsp.kalimatJeda.isNotBlank()) appendLine("• Kalimat Jeda: “${nsp.kalimatJeda}”")
                        if (nsp.catatanNotaris.isNotBlank()) appendLine("• Catatan Penting: ${nsp.catatanNotaris}")
                        appendLine()
                    }
                    appendEmpatLensa(b.empatLensa)
                    appendLakuHarian(b.lakuHarian)
                    // --- Babak 5: Refleksi Penutup ---
                    appendCerminPertanyaan(b.cerminPertanyaan, "PERTANYAAN UNTUK DIRENUNGKAN")
                }
            }
        }

        // Fallback standard fields -- HANYA bila tidak ada body terstruktur.
        //
        // Susulan 2026-09-22: komentar lama sudah berbunyi "if present", tapi TIDAK
        // ADA kondisinya sama sekali -- keempat blok ini selalu tercetak. Akibatnya
        // manuskrip Bagikan mencetak 18 seksi body, lalu MENGULANG isinya: diukur
        // dari 7 keluaran nyata, `think` dan `interact` adalah salinan verbatim
        // kartu body pada KETUJUH host (7/7), dan `strengths`/`actions` sebagian
        // besar begitu juga. Layar konsultasi tidak pernah kena karena di sana
        // keempatnya memang sudah berada di cabang `else` (envelope == null);
        // yang bocor cuma manuskrip.
        val adaBodyTerstruktur = listOf(
            result.arunaBody, result.bomiBody, result.hoshiBody, result.zahraBody,
            result.amanziBody, result.siriusBody, result.lianBody
        ).any { it != null }
        if (!adaBodyTerstruktur) {
            if (result.think.isNotBlank()) {
                appendLine("🧠 PETA PIKIRAN & LOGIKA:")
                appendLine(result.think)
                appendLine()
            }
            if (result.interact.isNotBlank()) {
                appendLine("💬 DINAMIKA INTERAKSI:")
                appendLine(result.interact)
                appendLine()
            }
            if (result.strengths.isNotEmpty()) {
                appendLine("✨ POTENSI & KARUNIA:")
                result.strengths.forEach { appendLine("• $it") }
                appendLine()
            }
            if (result.actions.isNotEmpty()) {
                appendLine("🧭 ARAH LANGKAH:")
                result.actions.forEach { appendLine("• $it") }
                appendLine()
            }
        }

        // 3. Kartu POV (Jika ada)
        envelope?.kartuBagikan?.let { kb ->
            appendLine("🎴 POV ARKETIPE:")
            appendLine("[${kb.sebutan}]")
            appendLine("“${kb.kalimat}”")
            appendLine()
        }

        // 4. Pesan Penutup & Maklumat
        if (envelope != null && envelope.pesanPenutup.isNotBlank()) {
            appendLine("🕊️ PESAN PENUTUP DARI ${dukun.host.uppercase()}:")
            appendLine("“${envelope.pesanPenutup}”")
            appendLine()
        } else if (result.conclusion.isNotBlank()) {
            appendLine("🕊️ PESAN PENUTUP:")
            appendLine("“${result.conclusion}”")
            appendLine()
        }

        appendLine("⚖️ MAKLUMAT PADEPOKAN:")
        val maklumat = envelope?.maklumatTetap?.ifBlank { result.disclaimer } ?: result.disclaimer
        appendLine(maklumat.ifBlank { "Hasil dibuat untuk hiburan dan refleksi diri. Bukan asesmen psikologis, diagnosis, atau nasihat profesional." })
        appendLine()
        appendLine("━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━━")
        append("🔮 Kelyra Spiritual AI Engine • https://kelyra.id")
    }
}
