import { ambilSemuaBroadcast, hapusBroadcast, kirimBroadcast } from '../broadcast';
import { ambilRingkasanPendapatan } from '../revenue';
import type { Broadcast } from '../types';

/**
 * TAHAP XXVIII (FASE 102) — "Broadcast & Statistik", seksi terakhir sebelum
 * FASE 103 (audit keamanan). Dua sub-tab tak-berkaitan digabung satu
 * seksi sidebar (sama pola dengan Misi & Paket, FASE 99) karena keduanya
 * relatif kecil. Mode Pemeliharaan-nya sendiri TIDAK diulang di sini --
 * SUDAH ada di seksi "Setelan Pembayaran" (FASE 98), bagian dari
 * `PaymentGatewaySettings`.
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

// Susulan 2026-09-04 -- "saya mau console menangkap angka pembayaran sesuai
// mata uang yang diminta": sejak harga regional ada, satu proyek bisa punya
// transaksi IDR dan USD berdampingan -- formatRupiah lama memaksa PREFIX "Rp"
// ke SEMUA angka apa pun mata uang aslinya (mis. order $1 tampil "Rp1", salah
// total). Diganti fungsi sadar-mata-uang, dipakai di tiap baris + tiap kartu
// total per mata uang.
function formatUang(amount: number, currency: string): string {
  const kode = (currency || 'IDR').toUpperCase();
  if (kode === 'IDR') return `Rp${amount.toLocaleString('id-ID')}`;
  if (kode === 'USD') return `$${amount.toLocaleString('en-US', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  return `${amount.toLocaleString()} ${kode}`;
}

export function renderBroadcastStatistik(kontainer: HTMLElement): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi"><h2 class="judul-seksi">Broadcast & Statistik</h2></div>
    <div class="sub-tab">
      <button class="sub-tab-item sub-tab-terpilih" data-tab="statistik">Statistik Pendapatan</button>
      <button class="sub-tab-item" data-tab="broadcast">Broadcast</button>
    </div>
    <div id="isi-sub-tab" style="margin-top: 14px;"></div>
  `;

  const isi = kontainer.querySelector<HTMLDivElement>('#isi-sub-tab')!;
  const tombolTab = kontainer.querySelectorAll<HTMLButtonElement>('.sub-tab-item');
  tombolTab.forEach((btn) => {
    btn.addEventListener('click', () => {
      tombolTab.forEach((b) => b.classList.toggle('sub-tab-terpilih', b === btn));
      if (btn.dataset.tab === 'statistik') renderStatistik(isi);
      else renderBroadcast(isi);
    });
  });

  renderStatistik(isi);
}

/* ======================= Statistik Pendapatan ======================= */

async function renderStatistik(isi: HTMLElement): Promise<void> {
  isi.innerHTML = `<div class="sub">Menghitung statistik pendapatan (membaca seluruh pesanan lintas-pengguna)...</div>`;
  try {
    const r = await ambilRingkasanPendapatan();
    // Susulan 2026-09-04 -- satu kartu "Total Pendapatan Sukses" tidak lagi cukup
    // begitu bisa ada lebih dari satu mata uang berdampingan (IDR + USD, dst) --
    // tiap mata uang yang benar-benar punya transaksi sukses dapat barisnya sendiri
    // di kartu yang sama, tidak pernah dijumlah jadi satu angka tak bermakna.
    const kodeMataUang = Object.keys(r.totalSuksesPerMataUang).sort();
    const totalHtml = kodeMataUang.length === 0
      ? `<strong style="font-size: 1.4rem; color: var(--gold);">${formatUang(0, 'IDR')}</strong>`
      : kodeMataUang.map((kode, i) => `
          <strong style="display: block; font-size: ${i === 0 ? '1.4rem' : '1rem'}; color: var(--gold); margin-top: ${i === 0 ? '0' : '4px'};">
            ${formatUang(r.totalSuksesPerMataUang[kode], kode)}
          </strong>
        `).join('');

    isi.innerHTML = `
      <div class="form-grid">
        <div class="kartu-dukun">
          <div class="sub" style="margin-bottom: 4px;">Total Pendapatan Sukses</div>
          ${totalHtml}
        </div>
        <div class="kartu-dukun">
          <div class="sub" style="margin-bottom: 4px;">Pesanan Sukses</div>
          <strong style="font-size: 1.4rem; color: var(--ok);">${r.jumlahSukses}</strong>
        </div>
        <div class="kartu-dukun">
          <div class="sub" style="margin-bottom: 4px;">Menunggu / Diproses</div>
          <strong style="font-size: 1.4rem; color: var(--text);">${r.jumlahPending}</strong>
        </div>
        <div class="kartu-dukun">
          <div class="sub" style="margin-bottom: 4px;">Gagal / Dibatalkan</div>
          <strong style="font-size: 1.4rem; color: var(--danger);">${r.jumlahGagal + r.jumlahDibatalkan}</strong>
        </div>
      </div>
      ${kodeMataUang.length > 1 ? `
        <div class="catatan" style="margin-top: 10px;">
          ℹ️ Ada transaksi sukses dalam ${kodeMataUang.length} mata uang berbeda
          (${kodeMataUang.join(', ')}) -- ditampilkan terpisah di atas dengan
          sengaja, angka berbeda mata uang tidak sepadan langsung untuk dijumlah.
        </div>
      ` : ''}

      <div class="label-seksi" style="margin-top: 20px;">20 Pesanan Terbaru</div>
      ${r.pesananTerbaru.length === 0 ? `
        <div class="catatan">Belum ada pesanan sama sekali di seluruh proyek.</div>
      ` : `
        <div class="daftar-kaidah">
          ${r.pesananTerbaru.map((p) => `
            <div class="baris-kaidah">
              <div class="baris-kaidah-info">
                <div class="baris-kaidah-atas">
                  <span class="status menunggu">${escapeHtml(p.gateway || '?')}</span>
                  <span class="status ${p.status === 'SUCCESS' ? 'ok' : p.status === 'FAILED' || p.status === 'CANCELLED' ? 'gagal' : 'menunggu'}">${escapeHtml(p.status)}</span>
                </div>
                <strong style="display: block; margin-top: 6px; color: var(--text); font-size: 0.9rem;">${escapeHtml(p.packageName)} -- ${formatUang(p.amount, p.currency)}</strong>
                <div class="sub" style="margin-bottom: 0; font-size: 0.78rem;">${escapeHtml(p.createdAt)}</div>
              </div>
            </div>
          `).join('')}
        </div>
      `}
    `;
  } catch (e) {
    isi.innerHTML = `<div class="galat">Gagal memuat statistik: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

/* ======================= Broadcast ======================= */

async function renderBroadcast(isi: HTMLElement): Promise<void> {
  isi.innerHTML = `<div class="sub">Memuat riwayat broadcast...</div>`;
  try {
    const daftar = await ambilSemuaBroadcast();
    gambarDaftarBroadcast(isi, daftar);
  } catch (e) {
    isi.innerHTML = `<div class="galat">Gagal memuat broadcast: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarDaftarBroadcast(isi: HTMLElement, daftar: Broadcast[]): void {
  isi.innerHTML = `
    <div class="catatan" style="border-color: var(--danger); background: rgba(224,138,123,0.1);">
      🔴 <strong>App Android BELUM PUNYA kode yang membaca koleksi ini.</strong>
      Mengirim broadcast dari sini menyimpannya ke Firestore, TAPI tidak
      akan terlihat pengguna app mana pun sampai app Android diperbarui
      dengan fitur pembaca broadcast (belum dibangun). Anggap ini menyiapkan
      data untuk pembaruan app mendatang, bukan fitur yang sudah tersambung
      penuh hari ini.
    </div>

    <div class="baris-judul-seksi" style="margin-top: 14px;">
      <div class="sub" style="margin-bottom: 0;">${daftar.length} broadcast tersimpan.</div>
      <button class="tombol" id="btn-tambah-broadcast" style="margin-top: 0; width: auto; padding: 10px 18px;">+ Tulis Broadcast</button>
    </div>

    ${daftar.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">Belum ada broadcast tersimpan.</div>
    ` : `
      <div class="daftar-kaidah">
        ${daftar.map((b) => barisBroadcastHtml(b)).join('')}
      </div>
    `}
  `;

  isi.querySelector<HTMLButtonElement>('#btn-tambah-broadcast')!.addEventListener('click', () => {
    renderFormBroadcast(isi);
  });

  daftar.forEach((b) => {
    const baris = isi.querySelector<HTMLElement>(`[data-broadcast-id="${cssEscape(b.id)}"]`);
    baris?.querySelector('.aksi-hapus')?.addEventListener('click', () => {
      if (!confirm(`Hapus broadcast "${b.titleId}"?`)) return;
      hapusBroadcast(b.id).then(() => renderBroadcast(isi)).catch((e) => alert(`Gagal menghapus: ${pesanGalat(e)}`));
    });
  });
}

function barisBroadcastHtml(b: Broadcast): string {
  const tanggal = new Date(b.createdAt).toLocaleString('id-ID', { dateStyle: 'medium', timeStyle: 'short' });
  return `
    <div class="baris-kaidah" data-broadcast-id="${escapeHtml(b.id)}">
      <div class="baris-kaidah-info">
        <div class="baris-kaidah-atas">
          <span class="status menunggu">${escapeHtml(tanggal)}</span>
          <span class="status" style="background: rgba(212,175,106,0.12); color: var(--gold);">oleh ${escapeHtml(b.dikirimOleh)}</span>
        </div>
        <strong style="display: block; margin-top: 6px; color: var(--text); font-size: 0.92rem;">${escapeHtml(b.titleId)}</strong>
        <div class="sub" style="margin-bottom: 0; font-size: 0.82rem;">${escapeHtml(b.bodyId)}</div>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus">Hapus</button>
      </div>
    </div>
  `;
}

function renderFormBroadcast(isi: HTMLElement): void {
  isi.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi" style="font-size: 1rem;">Tulis Broadcast</h2>
      <button class="tombol-mini" id="btn-batal-form">← Kembali</button>
    </div>
    <div class="catatan" style="border-color: var(--danger); background: rgba(224,138,123,0.1);">
      🔴 Ingat: belum ada app yang membaca ini. Aman ditulis untuk uji coba
      atau disiapkan lebih awal, tidak akan mengganggu pengguna nyata.
    </div>
    <form id="form-broadcast">
      <div class="seksi-form">
        <div class="form-grid">
          <label><span class="label">Judul (Indonesia)</span><input class="input" name="titleId" required /></label>
          <label><span class="label">Judul (Inggris)</span><input class="input" name="title" required /></label>
        </div>
        <div class="form-grid" style="margin-top: 12px;">
          <label><span class="label">Isi Pesan (Indonesia)</span><textarea class="input textarea" name="bodyId" rows="3" required></textarea></label>
          <label><span class="label">Isi Pesan (Inggris)</span><textarea class="input textarea" name="body" rows="3" required></textarea></label>
        </div>
      </div>
      <div id="galat-form"></div>
      <div class="baris-tombol-form">
        <button type="button" class="tombol tombol-keluar" id="btn-batal-form-2" style="width: auto;">Batal</button>
        <button type="submit" class="tombol" style="width: auto;">Simpan Broadcast</button>
      </div>
    </form>
  `;

  const kembali = () => renderBroadcast(isi);
  isi.querySelector<HTMLButtonElement>('#btn-batal-form')!.addEventListener('click', kembali);
  isi.querySelector<HTMLButtonElement>('#btn-batal-form-2')!.addEventListener('click', kembali);

  const form = isi.querySelector<HTMLFormElement>('#form-broadcast')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const kotakGalat = isi.querySelector<HTMLDivElement>('#galat-form')!;

    const b: Broadcast = {
      id: `bc_${Date.now()}`,
      titleId: String(fd.get('titleId')).trim(),
      titleEn: String(fd.get('title')).trim(),
      bodyId: String(fd.get('bodyId')).trim(),
      bodyEn: String(fd.get('body')).trim(),
      createdAt: Date.now(),
      dikirimOleh: window.__kelyraAdminEmail ?? '(tidak diketahui)'
    };

    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      await kirimBroadcast(b);
      await renderBroadcast(isi);
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan Broadcast';
    }
  });
}

declare global {
  interface Window {
    __kelyraAdminEmail?: string;
  }
}
