import { MISSION_DEFAULT_CATALOG, PACKAGE_DEFAULT_CATALOG } from '../defaults';
import { ambilSemuaMisi, hapusMisi, simpanMisi } from '../missions';
import { ambilSemuaPaket, hapusPaket, simpanPaket } from '../packages';
import { misiBaru, paketBaru, type Mission, type PackageDef } from '../types';

/**
 * TAHAP XXVIII (FASE 99) — Misi & Paket (CRUD penuh). ⚠️ Celah asli yang
 * ditutup fase ini: app Android SENDIRI tidak pernah punya editor admin
 * untuk dua koleksi ini -- jadi TIDAK ADA preseden Android untuk disamai
 * seperti FASE 96-98, cakupan formulir dirancang langsung dari `data class
 * PackageDef`/`Mission`.
 *
 * ⚠️ **Koreksi susulan (2026-09-03)**: klaim awal fase ini ("Android cuma
 * punya tombol reset-ke-default") ternyata KURANG TEPAT setelah diperiksa
 * lebih teliti -- `resetPackagesToDefault()` memang ADA di
 * `KelyraRepository.kt`, TAPI TIDAK PERNAH disambungkan ke tombol admin
 * manapun (`AdminScreen.kt` tidak punya parameter `onResetPackages` sama
 * sekali), dan `missions` malah TIDAK PUNYA fungsi reset apa pun bahkan di
 * repository. Dashboard web ini jadi tempat PERTAMA kedua tombol reset ini
 * benar-benar bisa diklik siapa pun -- lihat `PACKAGE_DEFAULT_CATALOG`/
 * `MISSION_DEFAULT_CATALOG` di `defaults.ts`.
 *
 * Dua koleksi terpisah (`packages`, `missions`) digabung satu seksi sidebar
 * lewat sub-tab sederhana -- keduanya cukup kecil untuk tidak butuh seksi
 * sidebar sendiri-sendiri.
 */

function escapeHtml(s: string): string {
  const d = document.createElement('div');
  d.textContent = s;
  return d.innerHTML;
}

function pesanGalat(e: unknown): string {
  return (e as { message?: string })?.message ?? 'Terjadi kesalahan tak terduga.';
}

function cssEscape(s: string): string {
  return s.replace(/["\\]/g, '\\$&');
}

export async function renderMisiPaket(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">Misi & Paket</h2>
    </div>
    <div class="sub-tab">
      <button class="sub-tab-item sub-tab-terpilih" data-tab="paket">Paket Kristal</button>
      <button class="sub-tab-item" data-tab="misi">Misi</button>
    </div>
    <div id="isi-sub-tab" style="margin-top: 14px;"></div>
  `;

  const isi = kontainer.querySelector<HTMLDivElement>('#isi-sub-tab')!;
  const tombolTab = kontainer.querySelectorAll<HTMLButtonElement>('.sub-tab-item');
  tombolTab.forEach((btn) => {
    btn.addEventListener('click', () => {
      tombolTab.forEach((b) => b.classList.toggle('sub-tab-terpilih', b === btn));
      if (btn.dataset.tab === 'paket') renderDaftarPaket(isi);
      else renderDaftarMisi(isi);
    });
  });

  await renderDaftarPaket(isi);
}

/* ======================= Paket Kristal ======================= */

// Susulan 2026-09-03 -- "masukin data default kedalam dashboard, jangan
// biarkan dia kosong". Sama pola dengan dukunView.ts/knowledgeView.ts:
// katalog kosong otomatis diisi bawaan, bukan menunggu klik manual.
async function renderDaftarPaket(isi: HTMLElement): Promise<void> {
  isi.innerHTML = `<div class="sub">Memuat katalog paket...</div>`;
  try {
    let daftar = await ambilSemuaPaket();
    if (daftar.length === 0) {
      isi.innerHTML = `<div class="sub">Katalog paket kosong terdeteksi -- mengisi ${PACKAGE_DEFAULT_CATALOG.length} paket bawaan...</div>`;
      for (const p of PACKAGE_DEFAULT_CATALOG) {
        await simpanPaket(p);
      }
      daftar = await ambilSemuaPaket();
    }
    gambarDaftarPaket(isi, daftar);
  } catch (e) {
    isi.innerHTML = `<div class="galat">Gagal memuat katalog paket: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarDaftarPaket(isi: HTMLElement, daftar: PackageDef[]): void {
  isi.innerHTML = `
    <div class="baris-judul-seksi">
      <div class="sub" style="margin-bottom: 0;">${daftar.length} paket terdaftar.</div>
      <div style="display: flex; gap: 8px;">
        <button class="tombol-mini" id="btn-reset-paket">Reset ke Bawaan</button>
        <button class="tombol" id="btn-tambah-paket" style="margin-top: 0; width: auto; padding: 10px 18px;">+ Tambah Paket</button>
      </div>
    </div>
    ${daftar.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">Katalog paket masih kosong.</div>
    ` : `
      <div class="grid-dukun">
        ${daftar.map((p) => kartuPaketHtml(p)).join('')}
      </div>
    `}
  `;

  isi.querySelector<HTMLButtonElement>('#btn-tambah-paket')!.addEventListener('click', () => {
    renderFormPaket(isi, null, daftar);
  });

  isi.querySelector<HTMLButtonElement>('#btn-reset-paket')!.addEventListener('click', async () => {
    if (!confirm(
      `Reset ${PACKAGE_DEFAULT_CATALOG.length} paket bawaan (${PACKAGE_DEFAULT_CATALOG.map((p) => p.packageId).join(', ')}) ke isi asli Android? ` +
      'Perubahan pada paket-paket ini akan TERTIMPA. Paket lain yang Anda buat sendiri TIDAK akan disentuh/dihapus.'
    )) return;
    const tombol = isi.querySelector<HTMLButtonElement>('#btn-reset-paket')!;
    tombol.disabled = true;
    tombol.textContent = 'Mereset...';
    try {
      for (const p of PACKAGE_DEFAULT_CATALOG) {
        await simpanPaket(p);
      }
      await renderDaftarPaket(isi);
    } catch (e) {
      alert(`Gagal mereset: ${pesanGalat(e)}`);
      tombol.disabled = false;
      tombol.textContent = 'Reset ke Bawaan';
    }
  });

  daftar.forEach((p) => {
    const kartu = isi.querySelector<HTMLElement>(`[data-paket-id="${cssEscape(p.packageId)}"]`);
    if (!kartu) return;
    kartu.querySelector('.aksi-edit')?.addEventListener('click', () => renderFormPaket(isi, p, daftar));
    kartu.querySelector('.aksi-duplikat')?.addEventListener('click', () => {
      const klon: PackageDef = { ...p, packageId: `${p.packageId}_klon`, sortOrder: daftar.length };
      renderFormPaket(isi, klon, daftar, true);
    });
    kartu.querySelector('.aksi-hapus')?.addEventListener('click', () => {
      if (!confirm(`Hapus paket "${p.priceLabel || p.packageId}"? Tindakan ini tidak bisa dibatalkan.`)) return;
      hapusPaket(p.packageId).then(() => renderDaftarPaket(isi)).catch((e) => alert(`Gagal menghapus: ${pesanGalat(e)}`));
    });
    kartu.querySelector('.aksi-toggle')?.addEventListener('click', async () => {
      const tombol = kartu.querySelector<HTMLButtonElement>('.aksi-toggle')!;
      tombol.disabled = true;
      try {
        await simpanPaket({ ...p, active: !p.active });
        await renderDaftarPaket(isi);
      } catch (e) {
        alert(`Gagal mengubah status: ${pesanGalat(e)}`);
        tombol.disabled = false;
      }
    });
  });
}

function kartuPaketHtml(p: PackageDef): string {
  return `
    <div class="kartu-dukun ${p.active ? '' : 'nonaktif'}" data-paket-id="${escapeHtml(p.packageId)}">
      <div class="kartu-dukun-atas">
        <div class="avatar-dukun" style="border-color: var(--gold);"><span>💎</span></div>
        <div style="flex: 1; min-width: 0;">
          <div class="baris" style="border-top: none; padding: 0; justify-content: flex-start; gap: 8px;">
            <strong style="color: var(--text); font-size: 0.95rem;">${p.crystals} Kristal</strong>
            <span class="status menunggu" style="font-size: 0.68rem;">${escapeHtml(p.packageId)}</span>
            ${p.tag ? `<span class="status ok" style="font-size: 0.68rem;">${escapeHtml(p.tag)}</span>` : ''}
          </div>
          <div class="sub" style="margin-bottom: 0; font-size: 0.8rem;">${escapeHtml(p.priceLabel)}${p.priceLabelIntl ? ` <span style="color: var(--gold);">/ ${escapeHtml(p.priceLabelIntl)} (non-ID)</span>` : ''} -- ${escapeHtml(p.note)}</div>
        </div>
        <span class="status ${p.active ? 'ok' : 'gagal'}">${p.active ? 'Aktif' : 'Nonaktif'}</span>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini aksi-edit">Ubah</button>
        <button class="tombol-mini aksi-duplikat">Duplikat</button>
        <button class="tombol-mini aksi-toggle">${p.active ? 'Nonaktifkan' : 'Aktifkan'}</button>
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus">Hapus</button>
      </div>
    </div>
  `;
}

function renderFormPaket(isi: HTMLElement, awal: PackageDef | null, daftarSaatIni: PackageDef[], modeDuplikat = false): void {
  const baru = awal === null;
  const p: PackageDef = awal ?? paketBaru();
  const idBolehDiedit = baru || modeDuplikat;

  isi.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi" style="font-size: 1rem;">${baru ? 'Tambah Paket Baru' : `Ubah Paket: ${escapeHtml(p.packageId)}`}</h2>
      <button class="tombol-mini" id="btn-batal-form">← Kembali ke Daftar</button>
    </div>
    <form id="form-paket">
      <div class="seksi-form" style="margin-top: 16px;">
        <div class="form-grid">
          <label>
            <span class="label">ID Paket</span>
            <input class="input" name="packageId" value="${escapeHtml(p.packageId)}" ${idBolehDiedit ? 'required' : 'readonly disabled'} placeholder="cth. starter5" />
          </label>
          <label><span class="label">Jumlah Kristal</span><input class="input" type="number" min="1" name="crystals" value="${p.crystals}" required /></label>
          <label><span class="label">Harga Mentah (angka, mis. 14900)</span><input class="input" type="number" min="0" step="0.01" name="price" value="${p.price}" required /></label>
          <label><span class="label">Label Harga Tampil</span><input class="input" name="priceLabel" value="${escapeHtml(p.priceLabel)}" placeholder="cth. Rp14.900" required /></label>
          <label><span class="label">Mata Uang</span><input class="input" name="currency" value="${escapeHtml(p.currency)}" /></label>
          <label><span class="label">Label Badge (opsional)</span><input class="input" name="tag" value="${escapeHtml(p.tag)}" placeholder="cth. Promo, Best Seller" /></label>
        </div>
        <label class="blok-label"><span class="label">Catatan Singkat</span><input class="input" name="note" value="${escapeHtml(p.note)}" placeholder="cth. Best value" /></label>
        <div class="baris-checkbox">
          <label><input type="checkbox" name="active" ${p.active ? 'checked' : ''} /> Aktif (tampil ke pengguna)</label>
        </div>
      </div>
      <div class="seksi-form" style="margin-top: 16px;">
        <div class="sub" style="margin-bottom: 8px;">
          <strong style="color: var(--text);">Harga Regional Non-Indonesia</strong> (opsional) —
          hanya berlaku untuk jalur Google Play Billing. Midtrans (QRIS/VA/e-wallet)
          selalu memakai Harga Mentah di atas, apa pun region pembeli. Kosongkan kalau
          harga domestik di atas juga berlaku untuk semua region.
        </div>
        <div class="form-grid">
          <label><span class="label">Harga Mentah Non-ID (angka, mis. 1)</span><input class="input" type="number" min="0" step="0.01" name="priceIntl" value="${p.priceIntl}" /></label>
          <label><span class="label">Label Harga Tampil Non-ID</span><input class="input" name="priceLabelIntl" value="${escapeHtml(p.priceLabelIntl)}" placeholder="cth. \$1" /></label>
          <label><span class="label">Mata Uang Non-ID</span><input class="input" name="currencyIntl" value="${escapeHtml(p.currencyIntl)}" placeholder="USD" /></label>
        </div>
        <div class="catatan" style="margin-top: 8px;">
          ⚠️ Ini cuma REFERENSI tampilan di app sebelum masuk ke Google Play — harga
          yang benar-benar ditagihkan Google datang dari harga produk yang sama di
          Play Console (Google yang melokalkan ke mata uang pembeli). Samakan nilainya
          secara manual di sana juga.
        </div>
      </div>
      <div id="galat-form"></div>
      <div class="baris-tombol-form">
        <button type="button" class="tombol tombol-keluar" id="btn-batal-form-2" style="width: auto;">Batal</button>
        <button type="submit" class="tombol" style="width: auto;">Simpan Paket</button>
      </div>
    </form>
  `;

  const kembali = () => renderDaftarPaket(isi);
  isi.querySelector<HTMLButtonElement>('#btn-batal-form')!.addEventListener('click', kembali);
  isi.querySelector<HTMLButtonElement>('#btn-batal-form-2')!.addEventListener('click', kembali);

  const form = isi.querySelector<HTMLFormElement>('#form-paket')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const packageIdBaru = idBolehDiedit ? String(fd.get('packageId')).trim() : p.packageId;
    const kotakGalat = isi.querySelector<HTMLDivElement>('#galat-form')!;

    if (!packageIdBaru) {
      kotakGalat.innerHTML = `<div class="galat">ID Paket wajib diisi.</div>`;
      return;
    }
    if (idBolehDiedit && daftarSaatIni.some((x) => x.packageId === packageIdBaru)) {
      kotakGalat.innerHTML = `<div class="galat">ID "${escapeHtml(packageIdBaru)}" sudah dipakai paket lain -- pilih ID lain.</div>`;
      return;
    }

    const hasil: PackageDef = {
      ...p,
      packageId: packageIdBaru,
      crystals: Number(fd.get('crystals')) || 0,
      price: Number(fd.get('price')) || 0,
      priceLabel: String(fd.get('priceLabel')).trim(),
      // Susulan 2026-09-04 -- diseragamkan huruf besar saat disimpan (bukan
      // sekadar kosmetik): Statistik Pendapatan (`revenue.ts`) mengelompokkan
      // total sukses PER kode mata uang -- "usd" dan "USD" tanpa penyeragaman
      // ini akan pecah jadi dua kelompok terpisah yang seharusnya satu.
      currency: (String(fd.get('currency')).trim() || 'IDR').toUpperCase(),
      tag: String(fd.get('tag')).trim(),
      note: String(fd.get('note')).trim(),
      active: fd.get('active') === 'on',
      sortOrder: baru ? daftarSaatIni.length : p.sortOrder,
      priceIntl: Number(fd.get('priceIntl')) || 0,
      priceLabelIntl: String(fd.get('priceLabelIntl')).trim(),
      currencyIntl: (String(fd.get('currencyIntl')).trim() || 'USD').toUpperCase()
    };

    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      await simpanPaket(hasil);
      await renderDaftarPaket(isi);
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan Paket';
    }
  });
}

/* ======================= Misi ======================= */

// Susulan 2026-09-03 -- sama pola dengan renderDaftarPaket di atas.
async function renderDaftarMisi(isi: HTMLElement): Promise<void> {
  isi.innerHTML = `<div class="sub">Memuat katalog misi...</div>`;
  try {
    let daftar = await ambilSemuaMisi();
    if (daftar.length === 0) {
      isi.innerHTML = `<div class="sub">Katalog misi kosong terdeteksi -- mengisi ${MISSION_DEFAULT_CATALOG.length} misi bawaan...</div>`;
      for (const m of MISSION_DEFAULT_CATALOG) {
        await simpanMisi(m);
      }
      daftar = await ambilSemuaMisi();
    }
    gambarDaftarMisi(isi, daftar);
  } catch (e) {
    isi.innerHTML = `<div class="galat">Gagal memuat katalog misi: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarDaftarMisi(isi: HTMLElement, daftar: Mission[]): void {
  isi.innerHTML = `
    <div class="baris-judul-seksi">
      <div class="sub" style="margin-bottom: 0;">${daftar.length} misi terdaftar.</div>
      <div style="display: flex; gap: 8px;">
        <button class="tombol-mini" id="btn-reset-misi">Reset ke Bawaan</button>
        <button class="tombol" id="btn-tambah-misi" style="margin-top: 0; width: auto; padding: 10px 18px;">+ Tambah Misi</button>
      </div>
    </div>
    ${daftar.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">Katalog misi masih kosong.</div>
    ` : `
      <div class="daftar-kaidah">
        ${daftar.map((m) => barisMisiHtml(m)).join('')}
      </div>
    `}
  `;

  isi.querySelector<HTMLButtonElement>('#btn-tambah-misi')!.addEventListener('click', () => {
    renderFormMisi(isi, null, daftar);
  });

  isi.querySelector<HTMLButtonElement>('#btn-reset-misi')!.addEventListener('click', async () => {
    if (!confirm(
      `Reset ${MISSION_DEFAULT_CATALOG.length} misi bawaan (${MISSION_DEFAULT_CATALOG.map((m) => m.missionId).join(', ')}) ke isi asli Android? ` +
      'Perubahan pada misi-misi ini akan TERTIMPA. Misi lain yang Anda buat sendiri TIDAK akan disentuh/dihapus.'
    )) return;
    const tombol = isi.querySelector<HTMLButtonElement>('#btn-reset-misi')!;
    tombol.disabled = true;
    tombol.textContent = 'Mereset...';
    try {
      for (const m of MISSION_DEFAULT_CATALOG) {
        await simpanMisi(m);
      }
      await renderDaftarMisi(isi);
    } catch (e) {
      alert(`Gagal mereset: ${pesanGalat(e)}`);
      tombol.disabled = false;
      tombol.textContent = 'Reset ke Bawaan';
    }
  });

  daftar.forEach((m) => {
    const baris = isi.querySelector<HTMLElement>(`[data-misi-id="${cssEscape(m.missionId)}"]`);
    if (!baris) return;
    baris.querySelector('.aksi-edit')?.addEventListener('click', () => renderFormMisi(isi, m, daftar));
    baris.querySelector('.aksi-duplikat')?.addEventListener('click', () => {
      const klon: Mission = { ...m, missionId: `${m.missionId}_klon`, sortOrder: daftar.length };
      renderFormMisi(isi, klon, daftar, true);
    });
    baris.querySelector('.aksi-hapus')?.addEventListener('click', () => {
      if (!confirm(`Hapus misi "${m.titleId || m.missionId}"? Tindakan ini tidak bisa dibatalkan.`)) return;
      hapusMisi(m.missionId).then(() => renderDaftarMisi(isi)).catch((e) => alert(`Gagal menghapus: ${pesanGalat(e)}`));
    });
  });
}

function barisMisiHtml(m: Mission): string {
  return `
    <div class="baris-kaidah" data-misi-id="${escapeHtml(m.missionId)}">
      <div class="baris-kaidah-info">
        <div class="baris-kaidah-atas">
          <span class="status menunggu">${escapeHtml(m.missionId)}</span>
          <span class="status" style="background: rgba(212,175,106,0.12); color: var(--gold);">+${m.rewardAmount} ${escapeHtml(m.rewardType)}</span>
        </div>
        <strong style="display: block; margin-top: 6px; color: var(--text); font-size: 0.92rem;">${escapeHtml(m.titleId || m.title)}</strong>
        <div class="sub" style="margin-bottom: 0; font-size: 0.82rem;">${escapeHtml(m.descId || m.desc)}</div>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini aksi-edit">Ubah</button>
        <button class="tombol-mini aksi-duplikat">Duplikat</button>
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus">Hapus</button>
      </div>
    </div>
  `;
}

function renderFormMisi(isi: HTMLElement, awal: Mission | null, daftarSaatIni: Mission[], modeDuplikat = false): void {
  const baru = awal === null;
  const m: Mission = awal ?? misiBaru();
  const idBolehDiedit = baru || modeDuplikat;

  isi.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi" style="font-size: 1rem;">${baru ? 'Tambah Misi Baru' : `Ubah Misi: ${escapeHtml(m.missionId)}`}</h2>
      <button class="tombol-mini" id="btn-batal-form">← Kembali ke Daftar</button>
    </div>
    <form id="form-misi">
      <div class="seksi-form" style="margin-top: 16px;">
        <label class="blok-label" style="margin-top: 0;">
          <span class="label">ID Misi</span>
          <input class="input" name="missionId" value="${escapeHtml(m.missionId)}" ${idBolehDiedit ? 'required' : 'readonly disabled'} placeholder="cth. share_result" />
        </label>
        <div class="form-grid" style="margin-top: 12px;">
          <label><span class="label">Judul (Indonesia)</span><input class="input" name="titleId" value="${escapeHtml(m.titleId)}" required /></label>
          <label><span class="label">Judul (Inggris)</span><input class="input" name="title" value="${escapeHtml(m.title)}" required /></label>
        </div>
        <div class="form-grid" style="margin-top: 12px;">
          <label><span class="label">Deskripsi (Indonesia)</span><textarea class="input textarea" name="descId" rows="2">${escapeHtml(m.descId)}</textarea></label>
          <label><span class="label">Deskripsi (Inggris)</span><textarea class="input textarea" name="desc" rows="2">${escapeHtml(m.desc)}</textarea></label>
        </div>
        <div class="form-grid" style="margin-top: 12px;">
          <label><span class="label">Teks Tombol (Indonesia)</span><input class="input" name="ctaId" value="${escapeHtml(m.ctaId)}" /></label>
          <label><span class="label">Teks Tombol (Inggris)</span><input class="input" name="cta" value="${escapeHtml(m.cta)}" /></label>
        </div>
        <div class="form-grid" style="margin-top: 12px;">
          <label>
            <span class="label">Jenis Hadiah</span>
            <select class="input" name="rewardType">
              <option value="tiket" ${m.rewardType === 'tiket' ? 'selected' : ''}>Tiket</option>
              <option value="kristal" ${m.rewardType === 'kristal' ? 'selected' : ''}>Kristal</option>
            </select>
          </label>
          <label><span class="label">Jumlah Hadiah</span><input class="input" type="number" min="1" name="rewardAmount" value="${m.rewardAmount}" /></label>
          <label>
            <span class="label">Warna Ikon</span>
            <div class="baris-warna">
              <input class="input-warna" type="color" name="iconBg" value="${/^#[0-9a-fA-F]{6}$/.test(m.iconBg) ? m.iconBg : '#8B5CF6'}" />
            </div>
          </label>
        </div>
      </div>
      <div class="catatan">
        Field <code>completed</code> sengaja tidak ada di sini -- katalog
        ini bersama untuk SEMUA pengguna, status "sudah diklaim" dihitung
        terpisah per-pengguna oleh app, bukan disimpan di dokumen ini.
      </div>
      <div id="galat-form"></div>
      <div class="baris-tombol-form">
        <button type="button" class="tombol tombol-keluar" id="btn-batal-form-2" style="width: auto;">Batal</button>
        <button type="submit" class="tombol" style="width: auto;">Simpan Misi</button>
      </div>
    </form>
  `;

  const kembali = () => renderDaftarMisi(isi);
  isi.querySelector<HTMLButtonElement>('#btn-batal-form')!.addEventListener('click', kembali);
  isi.querySelector<HTMLButtonElement>('#btn-batal-form-2')!.addEventListener('click', kembali);

  const form = isi.querySelector<HTMLFormElement>('#form-misi')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const missionIdBaru = idBolehDiedit ? String(fd.get('missionId')).trim() : m.missionId;
    const kotakGalat = isi.querySelector<HTMLDivElement>('#galat-form')!;

    if (!missionIdBaru) {
      kotakGalat.innerHTML = `<div class="galat">ID Misi wajib diisi.</div>`;
      return;
    }
    if (idBolehDiedit && daftarSaatIni.some((x) => x.missionId === missionIdBaru)) {
      kotakGalat.innerHTML = `<div class="galat">ID "${escapeHtml(missionIdBaru)}" sudah dipakai misi lain -- pilih ID lain.</div>`;
      return;
    }

    const hasil: Mission = {
      ...m,
      missionId: missionIdBaru,
      title: String(fd.get('title')).trim(),
      titleId: String(fd.get('titleId')).trim(),
      desc: String(fd.get('desc')).trim(),
      descId: String(fd.get('descId')).trim(),
      cta: String(fd.get('cta')).trim() || 'Claim',
      ctaId: String(fd.get('ctaId')).trim() || 'Ambil',
      rewardType: String(fd.get('rewardType')),
      rewardAmount: Number(fd.get('rewardAmount')) || 1,
      iconBg: String(fd.get('iconBg')),
      sortOrder: baru ? daftarSaatIni.length : m.sortOrder
      // completed sengaja tidak disentuh di sini -- simpanMisi() di missions.ts
      // memaksanya `false` di titik terakhir sebelum menulis, lihat doc comment-nya.
    };

    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      await simpanMisi(hasil);
      await renderDaftarMisi(isi);
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan Misi';
    }
  });
}
