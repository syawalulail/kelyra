import { ambilSemuaPromo, hapusPromo, simpanPromo } from '../promo';
import type { PromoCode } from '../types';

/**
 * TAHAP XXVIII (FASE 100) — Kode Promo (tambah/hapus/lihat penggunaan).
 * Cakupan aksi disamakan PERSIS dengan `AdminScreen.kt` Android: cuma
 * tambah + hapus, TIDAK ADA edit (lihat doc comment `PromoCode` di
 * `types.ts`). Toggle aktif/nonaktif ditambahkan sebagai perluasan wajar
 * (field `active` sudah ada di model, reversibel, konsisten dengan pola
 * Dukun/Package) -- bukan edit sembarang field.
 *
 * Form "berlaku N hari dari sekarang" (bukan tanggal kadaluarsa langsung)
 * meniru persis signature `onAddPromoCode(code, discount, maxUses,
 * daysValid)` di Android -- `expiryTimestamp` dihitung saat submit, bukan
 * dipilih admin lewat date-picker.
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

function statusKadaluarsa(ts: number): { teks: string; kelas: 'ok' | 'gagal' | 'menunggu' } {
  const sisaHari = Math.ceil((ts - Date.now()) / 86_400_000);
  if (sisaHari < 0) return { teks: 'Kadaluarsa', kelas: 'gagal' };
  if (sisaHari === 0) return { teks: 'Berakhir hari ini', kelas: 'menunggu' };
  return { teks: `${sisaHari} hari lagi`, kelas: 'ok' };
}

export async function renderKodePromo(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat kode promo...</div>`;
  try {
    const daftar = await ambilSemuaPromo();
    gambarDaftar(kontainer, daftar);
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat kode promo: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarDaftar(kontainer: HTMLElement, daftar: PromoCode[]): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <div>
        <h2 class="judul-seksi">Kode Promo</h2>
        <div class="sub" style="margin-bottom: 0;">${daftar.length} kode terdaftar.</div>
      </div>
      <button class="tombol" id="btn-tambah-promo" style="margin-top: 0; width: auto; padding: 10px 18px;">+ Tambah Kode Promo</button>
    </div>

    ${daftar.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">
        Belum ada kode promo. Koleksi kosong itu wajar -- tidak ada
        "bawaan" untuk kode promo, murni dibuat admin.
      </div>
    ` : `
      <div class="daftar-kaidah">
        ${daftar.map((p) => barisPromoHtml(p)).join('')}
      </div>
    `}
  `;

  kontainer.querySelector<HTMLButtonElement>('#btn-tambah-promo')!.addEventListener('click', () => {
    renderFormPromo(kontainer, daftar);
  });

  daftar.forEach((p) => {
    const baris = kontainer.querySelector<HTMLElement>(`[data-promo-code="${cssEscape(p.code)}"]`);
    if (!baris) return;
    baris.querySelector('.aksi-toggle')?.addEventListener('click', async () => {
      const tombol = baris.querySelector<HTMLButtonElement>('.aksi-toggle')!;
      tombol.disabled = true;
      try {
        await simpanPromo({ ...p, active: !p.active });
        await renderKodePromo(kontainer);
      } catch (e) {
        alert(`Gagal mengubah status: ${pesanGalat(e)}`);
        tombol.disabled = false;
      }
    });
    baris.querySelector('.aksi-hapus')?.addEventListener('click', () => {
      if (!confirm(`Hapus kode promo "${p.code}"? Tindakan ini tidak bisa dibatalkan.`)) return;
      hapusPromo(p.code)
        .then(() => renderKodePromo(kontainer))
        .catch((e) => alert(`Gagal menghapus: ${pesanGalat(e)}`));
    });
  });
}

function barisPromoHtml(p: PromoCode): string {
  const status = statusKadaluarsa(p.expiryTimestamp);
  const tanggal = new Date(p.expiryTimestamp).toLocaleDateString('id-ID', { day: 'numeric', month: 'short', year: 'numeric' });
  return `
    <div class="baris-kaidah ${p.active ? '' : 'nonaktif'}" data-promo-code="${escapeHtml(p.code)}">
      <div class="baris-kaidah-info">
        <div class="baris-kaidah-atas">
          <span class="status menunggu" style="font-family: monospace; font-size: 0.78rem;">${escapeHtml(p.code)}</span>
          <span class="status" style="background: rgba(212,175,106,0.12); color: var(--gold);">Diskon ${p.discountPct}%</span>
          <span class="status ${p.active ? 'ok' : 'gagal'}">${p.active ? 'Aktif' : 'Nonaktif'}</span>
          <span class="status ${status.kelas}">${status.teks}</span>
        </div>
        <div class="sub" style="margin-bottom: 0; font-size: 0.82rem; margin-top: 6px;">
          Terpakai ${p.currentUses}/${p.maxUses} &middot; Kadaluarsa ${tanggal}
        </div>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini aksi-toggle">${p.active ? 'Nonaktifkan' : 'Aktifkan'}</button>
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus">Hapus</button>
      </div>
    </div>
  `;
}

function renderFormPromo(kontainer: HTMLElement, daftarSaatIni: PromoCode[]): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi" style="font-size: 1rem;">Tambah Kode Promo</h2>
      <button class="tombol-mini" id="btn-batal-form">← Kembali ke Daftar</button>
    </div>
    <form id="form-promo">
      <div class="seksi-form" style="margin-top: 16px;">
        <label class="blok-label" style="margin-top: 0;">
          <span class="label">Kode (otomatis jadi HURUF BESAR)</span>
          <input class="input" name="code" placeholder="cth. HEMAT50" required style="text-transform: uppercase;" />
        </label>
        <div class="form-grid" style="margin-top: 12px;">
          <label><span class="label">Diskon (%)</span><input class="input" type="number" name="discountPct" min="1" max="100" value="10" required /></label>
          <label><span class="label">Kuota Pemakaian</span><input class="input" type="number" name="maxUses" min="1" value="100" required /></label>
          <label><span class="label">Berlaku Berapa Hari Dari Sekarang</span><input class="input" type="number" name="daysValid" min="1" value="30" required /></label>
        </div>
      </div>
      <div id="galat-form"></div>
      <div class="baris-tombol-form">
        <button type="button" class="tombol tombol-keluar" id="btn-batal-form-2" style="width: auto;">Batal</button>
        <button type="submit" class="tombol" style="width: auto;">Simpan Kode Promo</button>
      </div>
    </form>
  `;

  const kembali = () => renderKodePromo(kontainer);
  kontainer.querySelector<HTMLButtonElement>('#btn-batal-form')!.addEventListener('click', kembali);
  kontainer.querySelector<HTMLButtonElement>('#btn-batal-form-2')!.addEventListener('click', kembali);

  const form = kontainer.querySelector<HTMLFormElement>('#form-promo')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const kode = String(fd.get('code')).trim().toUpperCase();
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-form')!;

    if (!kode) {
      kotakGalat.innerHTML = `<div class="galat">Kode wajib diisi.</div>`;
      return;
    }
    if (daftarSaatIni.some((x) => x.code === kode)) {
      kotakGalat.innerHTML = `<div class="galat">Kode "${escapeHtml(kode)}" sudah ada -- pilih kode lain.</div>`;
      return;
    }
    const daysValid = Number(fd.get('daysValid')) || 30;

    const promo: PromoCode = {
      id: kode,
      code: kode,
      discountPct: Number(fd.get('discountPct')) || 0,
      maxUses: Number(fd.get('maxUses')) || 0,
      currentUses: 0,
      expiryTimestamp: Date.now() + daysValid * 86_400_000,
      active: true
    };

    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      await simpanPromo(promo);
      await renderKodePromo(kontainer);
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan Kode Promo';
    }
  });
}
