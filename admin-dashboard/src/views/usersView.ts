import { cariPengguna, hapusProfilPengguna, tambahKristal, tambahTiket, ubahPeran, type PenggunaProfil } from '../users';

/**
 * TAHAP XXVIII (FASE 101) — Kelola Pengguna. Seksi PALING SENSITIF di
 * dashboard ini -- lihat doc comment lengkap di `users.ts`. UI di sini
 * SENGAJA cari-dulu-baru-aksi (bukan menampilkan daftar SEMUA pengguna
 * sekaligus) -- Firestore `users` bisa berisi ribuan dokumen, dan
 * menjelajah bebas identitas semua pengguna dari satu layar bukan
 * kebutuhan admin yang wajar di sini (beda dari katalog Dukun/Knowledge
 * yang memang untuk ditelusuri utuh).
 */

function escapeHtml(s: string): string {
  const d = document.createElement('div');
  d.textContent = s;
  return d.innerHTML;
}

function pesanGalat(e: unknown): string {
  return (e as { message?: string })?.message ?? 'Terjadi kesalahan tak terduga.';
}

export function renderKelolaPengguna(kontainer: HTMLElement): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">Kelola Pengguna</h2>
    </div>
    <div class="catatan" style="margin-top: 10px;">
      ⚠️ Seksi paling sensitif -- Anda langsung mengubah saldo & peran akun
      ORANG LAIN. Cari dulu berdasar <strong>UID</strong> (dari Firebase
      Console → Authentication → Users) atau <strong>email persis</strong>.
    </div>

    <div class="form-grid" style="margin-top: 14px;">
      <label style="grid-column: 1 / -1;">
        <span class="label">UID atau Email</span>
        <input class="input" id="cari-input" placeholder="cth. syawalulail01@gmail.com atau 7dVeLOjPDZ..." />
      </label>
    </div>
    <button class="tombol" id="btn-cari" style="width: auto; padding: 10px 18px;">Cari Pengguna</button>

    <div id="hasil-cari" style="margin-top: 18px;"></div>
  `;

  const input = kontainer.querySelector<HTMLInputElement>('#cari-input')!;
  const hasilDiv = kontainer.querySelector<HTMLDivElement>('#hasil-cari')!;
  const tombolCari = kontainer.querySelector<HTMLButtonElement>('#btn-cari')!;

  async function jalankanCari() {
    const k = input.value.trim();
    if (!k) return;
    hasilDiv.innerHTML = `<div class="sub">Mencari...</div>`;
    tombolCari.disabled = true;
    try {
      const hasil = await cariPengguna(k);
      gambarHasil(hasilDiv, hasil, k);
    } catch (e) {
      hasilDiv.innerHTML = `<div class="galat">Gagal mencari: ${escapeHtml(pesanGalat(e))}</div>`;
    } finally {
      tombolCari.disabled = false;
    }
  }

  tombolCari.addEventListener('click', jalankanCari);
  input.addEventListener('keydown', (ev) => {
    if (ev.key === 'Enter') {
      ev.preventDefault();
      jalankanCari();
    }
  });
}

function gambarHasil(hasilDiv: HTMLElement, daftar: PenggunaProfil[], kataKunci: string): void {
  if (daftar.length === 0) {
    hasilDiv.innerHTML = `<div class="catatan">Tidak ada pengguna ditemukan untuk "${escapeHtml(kataKunci)}".</div>`;
    return;
  }

  hasilDiv.innerHTML = daftar.map((p) => kartuPenggunaHtml(p)).join('');

  daftar.forEach((p) => {
    const kartu = hasilDiv.querySelector<HTMLElement>(`[data-uid="${cssEscape(p.uid)}"]`)!;

    kartu.querySelector('.aksi-tambah-tiket')!.addEventListener('click', async () => {
      await mintaJumlahLaluJalankan('tiket', async (n) => {
        await tambahTiket(p.uid, n);
      });
    });
    kartu.querySelector('.aksi-tambah-kristal')!.addEventListener('click', async () => {
      await mintaJumlahLaluJalankan('kristal', async (n) => {
        await tambahKristal(p.uid, n);
      });
    });

    kartu.querySelector('.aksi-ubah-peran')!.addEventListener('click', async () => {
      const peranBaru = p.role === 'admin' ? 'user' : 'admin';
      const pesan = peranBaru === 'admin'
        ? `Jadikan "${p.email || p.uid}" ADMIN? Akun ini akan punya akses PENUH ke seluruh dashboard ini, termasuk mengelola pengguna lain.`
        : `Turunkan "${p.email || p.uid}" jadi pengguna biasa? Akses admin-nya akan langsung dicabut.`;
      if (!confirm(pesan)) return;
      const tombol = kartu.querySelector<HTMLButtonElement>('.aksi-ubah-peran')!;
      tombol.disabled = true;
      try {
        await ubahPeran(p.uid, peranBaru);
        kartu.querySelector('.label-peran')!.textContent = peranBaru;
        tombol.textContent = peranBaru === 'admin' ? 'Turunkan ke User' : 'Jadikan Admin';
        tombol.disabled = false;
      } catch (e) {
        alert(`Gagal mengubah peran: ${pesanGalat(e)}`);
        tombol.disabled = false;
      }
    });

    kartu.querySelector('.aksi-hapus-profil')!.addEventListener('click', async () => {
      if (!confirm(
        `Hapus PROFIL Firestore "${p.email || p.uid}"?\n\n` +
        `⚠️ Ini CUMA menghapus dokumen profilnya (saldo, peran, dll) -- BUKAN akun Firebase Auth-nya (orang itu masih bisa login, tapi profilnya kosong) ` +
        `dan TIDAK membersihkan riwayat konsultasi/chat/transaksi/order pembayarannya. Penghapusan akun yang benar-benar bersih cuma bisa dilakukan pengguna itu sendiri lewat app-nya. Tetap lanjutkan?`
      )) return;
      try {
        await hapusProfilPengguna(p.uid);
        kartu.remove();
      } catch (e) {
        alert(`Gagal menghapus: ${pesanGalat(e)}`);
      }
    });
  });
}

async function mintaJumlahLaluJalankan(jenis: string, jalankan: (n: number) => Promise<void>): Promise<void> {
  const teks = prompt(`Tambah berapa ${jenis}? (angka negatif untuk mengurangi)`, '1');
  if (teks === null) return;
  const n = Number(teks);
  if (!Number.isFinite(n) || n === 0) {
    alert('Masukkan angka yang valid dan bukan nol.');
    return;
  }
  try {
    await jalankan(n);
    alert('Berhasil. Cari ulang pengguna ini untuk melihat saldo terbaru.');
  } catch (e) {
    alert(`Gagal: ${pesanGalat(e)}`);
  }
}

function cssEscape(s: string): string {
  return s.replace(/["\\]/g, '\\$&');
}

function kartuPenggunaHtml(p: PenggunaProfil): string {
  return `
    <div class="kartu-dukun" data-uid="${escapeHtml(p.uid)}" style="margin-top: 10px;">
      <div class="kartu-dukun-atas">
        <div style="flex: 1; min-width: 0;">
          <div class="baris" style="border-top: none; padding: 0; justify-content: flex-start; gap: 8px;">
            <strong style="color: var(--text); font-size: 0.95rem;">${escapeHtml(p.name || '(tanpa nama)')}</strong>
            <span class="status menunggu label-peran" style="font-size: 0.68rem;">${escapeHtml(p.role)}</span>
          </div>
          <div class="sub" style="margin-bottom: 0; font-size: 0.8rem;">${escapeHtml(p.email || '(tanpa email)')}</div>
          <div class="sub" style="margin-bottom: 0; font-size: 0.72rem; font-family: monospace;">${escapeHtml(p.uid)}</div>
        </div>
        <div style="text-align: right;">
          <div class="status ok" style="margin-bottom: 4px;">🎟 ${p.tickets} tiket</div>
          <div class="status ok">💎 ${p.crystals} kristal</div>
        </div>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini aksi-tambah-tiket">+/- Tiket</button>
        <button class="tombol-mini aksi-tambah-kristal">+/- Kristal</button>
        <button class="tombol-mini aksi-ubah-peran">${p.role === 'admin' ? 'Turunkan ke User' : 'Jadikan Admin'}</button>
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus-profil">Hapus Profil</button>
      </div>
    </div>
  `;
}
