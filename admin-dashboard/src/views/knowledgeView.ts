import { KNOWLEDGE_DEFAULT_CATALOG } from '../defaults';
import { ambilSemuaKaidah, buatUnitIdBaru, hapusKaidah, simpanKaidah } from '../knowledge';
import type { KnowledgeUnit } from '../types';

/**
 * TAHAP XXVIII (FASE 97, susulan 2026-09-03) — Basis Pengetahuan (CRUD
 * penuh). Cakupan field formulir disamakan dengan `KnowledgeUnitFormDialog`
 * yang SUDAH ADA di app Android (`KnowledgeAndSyncAdminSections.kt`): `tag`,
 * `meta`, `core`, `priority`, `active` -- `unitId` dibuat otomatis (format
 * sama persis dengan Android), `ctxTags` TIDAK diedit di sini.
 *
 * ⚠️ Beda kecil yang DISENGAJA dari Android: editor Android dulu
 * mengonstruksi ulang `KnowledgeUnit(...)` tanpa meneruskan `ctxTags` milik
 * unit lama, jadi menyunting kaidah lama lewat Android DIAM-DIAM
 * mengosongkan `ctxTags`-nya -- bug ini SUDAH diperbaiki di sisi Android
 * (susulan 2026-09-03, `KnowledgeUnitFormDialog` di
 * `KnowledgeAndSyncAdminSections.kt`), dicatat di sini karena dashboard ini
 * sendiri masih sengaja TIDAK punya editor untuk `ctxTags` (mempertahankan
 * nilai lama saat mengedit, pola "field yang belum punya editor tetap
 * dijaga apa adanya" dari FASE 96 -- bukan lagi soal menghindari bug).
 *
 * "Reset ke Bawaan" -- awalnya dilewatkan (temuan audit ulang 2026-09-03
 * terhadap Composable signature `AdminScreen.kt` menemukan `onResetKnowledgeUnits`
 * yang belum diikutkan) -- kini DIBANGUN, `DefaultKnowledgeStore.kt`
 * (29 entri) sudah diporting persis ke `defaults.ts` (diverifikasi
 * karakter-demi-karakter lewat skrip diff, bukan disalin manual tanpa cek).
 */

function escapeHtml(s: string): string {
  const d = document.createElement('div');
  d.textContent = s;
  return d.innerHTML;
}

function pesanGalat(e: unknown): string {
  return (e as { message?: string })?.message ?? 'Terjadi kesalahan tak terduga.';
}

function potong(s: string, maks: number): string {
  return s.length > maks ? `${s.slice(0, maks).trim()}…` : s;
}

/**
 * Susulan 2026-09-03 -- "masukin data default kedalam dashboard, jangan
 * biarkan dia kosong". Sama seperti `dukunView.ts`: koleksi `knowledge`
 * kosong sekarang OTOMATIS diisi ke-29 kaidah bawaan sebelum dirender,
 * bukan menampilkan daftar kosong yang menunggu klik manual.
 */
export async function renderBasisPengetahuan(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat basis pengetahuan...</div>`;
  try {
    let daftar = await ambilSemuaKaidah();
    if (daftar.length === 0) {
      kontainer.innerHTML = `<div class="sub">Basis pengetahuan kosong terdeteksi -- mengisi ${KNOWLEDGE_DEFAULT_CATALOG.length} kaidah bawaan...</div>`;
      for (const k of KNOWLEDGE_DEFAULT_CATALOG) {
        await simpanKaidah(k);
      }
      daftar = await ambilSemuaKaidah();
    }
    gambarDaftar(kontainer, daftar, '');
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat basis pengetahuan: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarDaftar(kontainer: HTMLElement, daftar: KnowledgeUnit[], kataKunci: string): void {
  const aktifCount = daftar.filter((u) => u.active).length;
  const q = kataKunci.trim().toLowerCase();
  const tampil = q
    ? daftar.filter((u) => `${u.tag} ${u.meta} ${u.core}`.toLowerCase().includes(q))
    : daftar;

  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <div>
        <h2 class="judul-seksi">Basis Pengetahuan</h2>
        <div class="sub" style="margin-bottom: 0;">
          ${daftar.length} kaidah tersimpan, ${aktifCount} aktif dipakai AI.
        </div>
      </div>
      <div style="display: flex; gap: 8px;">
        <button class="tombol-mini" id="btn-reset-kaidah">Reset ke Bawaan</button>
        <button class="tombol" id="btn-tambah-kaidah" style="margin-top: 0; width: auto; padding: 10px 18px;">+ Tambah Kaidah Baru</button>
      </div>
    </div>

    <input class="input" id="cari-kaidah" style="margin-top: 14px;" placeholder="Cari berdasar tag, judul, atau isi..." value="${escapeHtml(kataKunci)}" />

    ${daftar.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">
        Basis pengetahuan masih kosong. Klik "+ Tambah Kaidah Baru" untuk
        menulis kaidah pertama.
      </div>
    ` : tampil.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">Tidak ada kaidah yang cocok dengan "${escapeHtml(kataKunci)}".</div>
    ` : `
      <div class="daftar-kaidah">
        ${tampil.map((u) => kaidahHtml(u)).join('')}
      </div>
    `}
  `;

  document.querySelector<HTMLButtonElement>('#btn-tambah-kaidah')!.addEventListener('click', () => {
    renderFormKaidah(kontainer, null);
  });

  document.querySelector<HTMLButtonElement>('#btn-reset-kaidah')!.addEventListener('click', async () => {
    if (!confirm(
      `Reset ${KNOWLEDGE_DEFAULT_CATALOG.length} kaidah bawaan (BaZi & Primbon) ke isi asli Android? ` +
      'Perubahan pada kaidah-kaidah bawaan ini akan TERTIMPA. Kaidah lain yang Anda tulis sendiri di luar daftar bawaan TIDAK akan disentuh/dihapus.'
    )) return;
    const tombol = document.querySelector<HTMLButtonElement>('#btn-reset-kaidah')!;
    tombol.disabled = true;
    tombol.textContent = 'Mereset...';
    try {
      for (const u of KNOWLEDGE_DEFAULT_CATALOG) {
        await simpanKaidah(u);
      }
      await renderBasisPengetahuan(kontainer);
    } catch (e) {
      alert(`Gagal mereset: ${pesanGalat(e)}`);
      tombol.disabled = false;
      tombol.textContent = 'Reset ke Bawaan';
    }
  });

  const inputCari = document.querySelector<HTMLInputElement>('#cari-kaidah')!;
  inputCari.addEventListener('input', () => {
    const posisiKursor = inputCari.selectionStart;
    gambarDaftar(kontainer, daftar, inputCari.value);
    const inputBaru = document.querySelector<HTMLInputElement>('#cari-kaidah')!;
    inputBaru.focus();
    if (posisiKursor !== null) inputBaru.setSelectionRange(posisiKursor, posisiKursor);
  });

  tampil.forEach((u) => {
    const baris = kontainer.querySelector<HTMLElement>(`[data-unit-id="${cssEscape(u.unitId)}"]`);
    if (!baris) return;
    baris.querySelector('.aksi-edit')?.addEventListener('click', () => renderFormKaidah(kontainer, u));
    baris.querySelector('.aksi-hapus')?.addEventListener('click', () => {
      if (!confirm(`Hapus kaidah "${u.meta || u.tag}"? Tindakan ini tidak bisa dibatalkan.`)) return;
      hapusKaidah(u.unitId)
        .then(() => renderBasisPengetahuan(kontainer))
        .catch((e) => alert(`Gagal menghapus: ${pesanGalat(e)}`));
    });
    baris.querySelector('.aksi-toggle')?.addEventListener('click', async () => {
      const tombol = baris.querySelector<HTMLButtonElement>('.aksi-toggle')!;
      tombol.disabled = true;
      try {
        await simpanKaidah({ ...u, active: !u.active });
        await renderBasisPengetahuan(kontainer);
      } catch (e) {
        alert(`Gagal mengubah status: ${pesanGalat(e)}`);
        tombol.disabled = false;
      }
    });
  });
}

function cssEscape(s: string): string {
  return s.replace(/["\\]/g, '\\$&');
}

function kaidahHtml(u: KnowledgeUnit): string {
  return `
    <div class="baris-kaidah ${u.active ? '' : 'nonaktif'}" data-unit-id="${escapeHtml(u.unitId)}">
      <div class="baris-kaidah-info">
        <div class="baris-kaidah-atas">
          <span class="status menunggu">${escapeHtml(u.tag || 'Umum')}</span>
          <span class="status" style="background: rgba(212,175,106,0.12); color: var(--gold);">Prioritas ${u.priority}</span>
          <span class="status ${u.active ? 'ok' : 'gagal'}">${u.active ? 'Aktif' : 'Nonaktif'}</span>
        </div>
        <strong style="display: block; margin-top: 6px; color: var(--text); font-size: 0.92rem;">${escapeHtml(u.meta || '(tanpa judul)')}</strong>
        <div class="sub" style="margin-bottom: 0; font-size: 0.82rem;">${escapeHtml(potong(u.core, 140))}</div>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini aksi-edit">Ubah</button>
        <button class="tombol-mini aksi-toggle">${u.active ? 'Nonaktifkan' : 'Aktifkan'}</button>
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus">Hapus</button>
      </div>
    </div>
  `;
}

function renderFormKaidah(kontainer: HTMLElement, awal: KnowledgeUnit | null): void {
  const baru = awal === null;
  const u: KnowledgeUnit = awal ?? {
    unitId: buatUnitIdBaru(),
    tag: '',
    core: '',
    meta: '',
    ctxTags: [],
    priority: 50,
    active: true
  };

  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">${baru ? 'Tambah Kaidah Baru' : 'Ubah Kaidah'}</h2>
      <button class="tombol-mini" id="btn-batal-form">← Kembali ke Daftar</button>
    </div>

    <form id="form-kaidah">
      <div class="seksi-form" style="margin-top: 16px;">
        <label class="blok-label" style="margin-top: 0;">
          <span class="label">Kategori / Tag</span>
          <input class="input" name="tag" value="${escapeHtml(u.tag)}" placeholder="cth. Weton, Jodoh, Khodam, Cakra" />
        </label>
        <label class="blok-label">
          <span class="label">Judul Ringkas / Pedoman Inti (meta)</span>
          <input class="input" name="meta" value="${escapeHtml(u.meta)}" />
        </label>
        <label class="blok-label">
          <span class="label">Isi Kaidah Pengetahuan & Aturan (core)</span>
          <textarea class="input textarea" name="core" rows="6" required>${escapeHtml(u.core)}</textarea>
        </label>
        <div class="form-grid" style="margin-top: 12px;">
          <label>
            <span class="label">Prioritas (1-100, makin tinggi makin diutamakan AI)</span>
            <input class="input" type="number" name="priority" min="1" max="100" value="${u.priority}" />
          </label>
        </div>
        <div class="baris-checkbox">
          <label><input type="checkbox" name="active" ${u.active ? 'checked' : ''} /> Aktif (dipakai AI)</label>
        </div>
      </div>

      <div id="galat-form"></div>

      <div class="baris-tombol-form">
        <button type="button" class="tombol tombol-keluar" id="btn-batal-form-2" style="width: auto;">Batal</button>
        <button type="submit" class="tombol" style="width: auto;">Simpan Kaidah</button>
      </div>
    </form>
  `;

  const kembali = () => renderBasisPengetahuan(kontainer);
  document.querySelector<HTMLButtonElement>('#btn-batal-form')!.addEventListener('click', kembali);
  document.querySelector<HTMLButtonElement>('#btn-batal-form-2')!.addEventListener('click', kembali);

  const form = kontainer.querySelector<HTMLFormElement>('#form-kaidah')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const core = String(fd.get('core')).trim();
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-form')!;

    if (!core) {
      kotakGalat.innerHTML = `<div class="galat">Isi kaidah (core) wajib diisi.</div>`;
      return;
    }

    const tag = String(fd.get('tag')).trim() || 'Umum';
    const hasil: KnowledgeUnit = {
      ...u,
      tag,
      core,
      meta: String(fd.get('meta')).trim() || tag,
      priority: Number(fd.get('priority')) || 50,
      active: fd.get('active') === 'on'
    };

    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      await simpanKaidah(hasil);
      await renderBasisPengetahuan(kontainer);
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan Kaidah';
    }
  });
}
