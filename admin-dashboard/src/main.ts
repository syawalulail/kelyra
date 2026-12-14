import { daftar, login, logout, pantauSesi, type SesiAdmin } from './auth';
import { renderKatalogDukun } from './views/dukunView';
import { renderBasisPengetahuan } from './views/knowledgeView';
import { renderMesinAi } from './views/aiView';
import { renderMidtrans } from './views/midtransView';
import { renderGoogle } from './views/googleView';
import { renderLainnya } from './views/miscView';
import { renderPemeliharaanUpdate } from './views/maintenanceUpdateView';
import { renderMisiPaket } from './views/missionsPackagesView';
import { renderKodePromo } from './views/promoView';
import { renderKelolaPengguna } from './views/usersView';
import { renderBroadcastStatistik } from './views/broadcastStatsView';

/**
 * TAHAP XXVIII (FASE 95, + susulan "Path B" pendaftaran) — orkestrasi
 * tampilan: form login/daftar -> (ditolak kalau bukan admin) -> kerangka
 * admin kosong. TANPA CRUD apa pun di fase ini -- murni gerbang masuk,
 * sesuai cakupan literal FASE 95. Verifikasi hidup FASE 94 (Firebase App +
 * Firestore) sudah terbukti sebelumnya, sekarang jadi prasyarat diam-diam
 * dari `auth.ts`, tidak diulang tampil di sini.
 */

const app = document.querySelector<HTMLDivElement>('#app')!;

function renderLogin(pesanGalat?: string) {
  app.classList.remove('lebar');
  app.innerHTML = `
    <div class="kartu">
      <h1>Kelyra Admin</h1>
      <div class="sub">Masuk dengan akun admin</div>

      <form id="form-login">
        <label class="label" for="email">Email</label>
        <input class="input" id="email" name="email" type="email" autocomplete="username" required />

        <label class="label" for="password">Kata Sandi</label>
        <input class="input" id="password" name="password" type="password" autocomplete="current-password" required />

        ${pesanGalat ? `<div class="galat">${pesanGalat}</div>` : ''}

        <button class="tombol" type="submit">Masuk</button>
      </form>

      <div class="catatan">
        Akun demo lama (admin/adminadmin) TIDAK berlaku di sini -- perlu akun
        Firebase Auth nyata dengan peran <code>admin</code> di Firestore.
        <br /><br />
        Belum punya akun sama sekali?
        <a href="#" id="ke-daftar" class="tautan">Daftar akun baru</a> lalu
        minta pemilik proyek menaikkan perannya jadi admin lewat Firebase
        Console.
      </div>
    </div>
  `;

  const form = document.querySelector<HTMLFormElement>('#form-login')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const tombol = form.querySelector<HTMLButtonElement>('.tombol')!;
    const email = (form.elements.namedItem('email') as HTMLInputElement).value;
    const password = (form.elements.namedItem('password') as HTMLInputElement).value;

    tombol.disabled = true;
    tombol.textContent = 'Memeriksa...';

    const hasil = await login(email, password);
    if (!hasil.ok) {
      renderLogin(hasil.pesan);
      return;
    }
    // Tidak perlu render manual di sini -- pantauSesi() (dipasang di
    // mulai()) akan menangkap perubahan status login dan merender ulang.
  });

  document.querySelector<HTMLAnchorElement>('#ke-daftar')!.addEventListener('click', (ev) => {
    ev.preventDefault();
    renderDaftar();
  });
}

/**
 * TAHAP XXVIII (FASE 95 susulan, "Path B") — pendaftaran akun baru langsung
 * dari dashboard, supaya membuat akun (termasuk calon akun admin pertama)
 * tidak bergantung ke APK Android. Mengetik email/kata sandi di sini adalah
 * tindakan pemilik akun SENDIRI lewat browsernya sendiri.
 *
 * ⚠️ Akun yang dibuat lewat sini SELALU role="user" -- lihat doc comment
 * `auth.ts`'s `daftar()` kenapa TIDAK PERNAH otomatis admin. Sesudah
 * mendaftar, tampilkan instruksi menaikkan peran manual, JANGAN langsung
 * masuk ke kerangka admin (memang tidak akan bisa -- pantauSesi() akan
 * menolaknya, tapi pesannya di sini lebih jelas & ramah daripada pesan
 * penolakan login generik).
 */
function renderDaftar(pesanGalat?: string) {
  app.classList.remove('lebar');
  app.innerHTML = `
    <div class="kartu">
      <h1>Kelyra Admin</h1>
      <div class="sub">Daftar akun baru</div>

      <form id="form-daftar">
        <label class="label" for="nama">Nama</label>
        <input class="input" id="nama" name="nama" type="text" autocomplete="name" required />

        <label class="label" for="email-daftar">Email</label>
        <input class="input" id="email-daftar" name="email" type="email" autocomplete="username" required />

        <label class="label" for="password-daftar">Kata Sandi (min. 6 karakter)</label>
        <input class="input" id="password-daftar" name="password" type="password" autocomplete="new-password" minlength="6" required />

        ${pesanGalat ? `<div class="galat">${pesanGalat}</div>` : ''}

        <button class="tombol" type="submit">Daftar</button>
      </form>

      <div class="catatan">
        Akun baru otomatis berperan <code>user</code> biasa -- BUKAN admin.
        Sesudah mendaftar, minta pemilik proyek (atau lakukan sendiri kalau
        Anda pemiliknya) naik ke Firebase Console → Firestore → koleksi
        <code>users</code> → dokumen akun ini → ubah field <code>role</code>
        jadi <code>"admin"</code>.
        <br /><br />
        Sudah punya akun? <a href="#" id="ke-login" class="tautan">Masuk</a>
      </div>
    </div>
  `;

  const form = document.querySelector<HTMLFormElement>('#form-daftar')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const tombol = form.querySelector<HTMLButtonElement>('.tombol')!;
    const nama = (form.elements.namedItem('nama') as HTMLInputElement).value;
    const email = (form.elements.namedItem('email') as HTMLInputElement).value;
    const password = (form.elements.namedItem('password') as HTMLInputElement).value;

    tombol.disabled = true;
    tombol.textContent = 'Mendaftarkan...';

    const hasil = await daftar(email, password, nama);
    if (!hasil.ok) {
      renderDaftar(hasil.pesan);
      return;
    }
    renderDaftarBerhasil(email);
  });

  document.querySelector<HTMLAnchorElement>('#ke-login')!.addEventListener('click', (ev) => {
    ev.preventDefault();
    renderLogin();
  });
}

function renderDaftarBerhasil(email: string) {
  app.classList.remove('lebar');
  app.innerHTML = `
    <div class="kartu">
      <h1>Kelyra Admin</h1>
      <div class="sub">Akun dibuat</div>
      <div class="catatan" style="margin-top: 0;">
        Akun <code>${email}</code> berhasil didaftarkan dengan peran
        <code>user</code> biasa. Untuk memakai dashboard ini, naikkan
        perannya jadi <code>admin</code> lewat Firebase Console → Firestore
        → koleksi <code>users</code> → dokumen akun ini → field
        <code>role</code>. Sesudah itu, masuk lagi lewat halaman login.
      </div>
      <button class="tombol" id="btn-ke-login-lagi" style="margin-top: 20px;">Ke Halaman Masuk</button>
    </div>
  `;
  document.querySelector<HTMLButtonElement>('#btn-ke-login-lagi')!.addEventListener('click', () => {
    renderLogin();
  });
}

/**
 * TAHAP XXVIII — daftar seksi admin, satu per FASE 96-102. `aktif: false`
 * dirender terkunci dengan label "Segera" alih-alih disembunyikan --
 * memberi peta jalan (apa yang menyusul) tanpa berpura-pura sudah ada.
 * Perbarui `aktif`+`render` di sini setiap kali satu fase CRUD baru selesai.
 */
interface SeksiAdmin {
  id: string;
  label: string;
  fase: number;
  aktif: boolean;
  render?: (kontainer: HTMLElement) => void;
}

const SEKSI_ADMIN: SeksiAdmin[] = [
  { id: 'dukun', label: 'Katalog Dukun', fase: 96, aktif: true, render: renderKatalogDukun },
  { id: 'pengetahuan', label: 'Basis Pengetahuan', fase: 97, aktif: true, render: renderBasisPengetahuan },
  // Susulan 2026-09-03 — "Setelan Pembayaran" (dulu SATU halaman raksasa
  // mencampur AI+Midtrans+Google+dll, FASE 98) dipecah jadi 5 seksi terpisah
  // atas permintaan eksplisit pemilik proyek ("pisahkan semua settingan, AI
  // dan Payment dll jangan di satu page"). Kelimanya masih baca/tulis SATU
  // dokumen Firestore yang sama (`config/global`) -- cuma formulirnya yang
  // dipisah, bukan datanya.
  { id: 'ai', label: 'Mesin AI', fase: 98, aktif: true, render: renderMesinAi },
  { id: 'midtrans', label: 'Midtrans & Pembayaran', fase: 98, aktif: true, render: renderMidtrans },
  { id: 'google', label: 'Google (Sign-In & Billing)', fase: 98, aktif: true, render: renderGoogle },
  { id: 'pemeliharaan', label: 'Pemeliharaan & Update', fase: 98, aktif: true, render: renderPemeliharaanUpdate },
  { id: 'notifikasi', label: 'Notifikasi, Media & Kepatuhan', fase: 98, aktif: true, render: renderLainnya },
  { id: 'misi', label: 'Misi & Paket', fase: 99, aktif: true, render: renderMisiPaket },
  { id: 'promo', label: 'Kode Promo', fase: 100, aktif: true, render: renderKodePromo },
  { id: 'pengguna', label: 'Kelola Pengguna', fase: 101, aktif: true, render: renderKelolaPengguna },
  { id: 'lainnya', label: 'Broadcast & Statistik', fase: 102, aktif: true, render: renderBroadcastStatistik }
];

function renderAdminShell(sesi: SesiAdmin) {
  app.classList.add('lebar');
  // Dipakai `broadcastStatsView.ts` untuk mencatat siapa yang mengirim
  // broadcast -- window global sederhana, bukan lewat props/context, karena
  // seksi admin dirender independen lewat routing tombol sidebar (lihat
  // `pindahSeksi`), bukan lewat satu pohon komponen yang bisa saling oper state.
  window.__kelyraAdminEmail = sesi.user.email ?? undefined;
  app.innerHTML = `
    <div class="kartu">
      <div class="baris" style="border-top: none; padding-top: 0;">
        <div>
          <h1 style="margin-bottom: 2px;">Kelyra Admin</h1>
          <div class="sub" style="margin-bottom: 0;">${sesi.user.email}</div>
        </div>
        <button class="tombol tombol-keluar" id="btn-keluar">Keluar</button>
      </div>

      <div class="tata-admin">
        <nav class="nav-sisi">
          ${SEKSI_ADMIN.map((s) => `
            <button class="nav-item ${s.aktif ? '' : 'segera'}" data-seksi="${s.id}" ${s.aktif ? '' : 'disabled title="Menyusul fase berikutnya"'}>
              <span>${s.label}</span>
              ${s.aktif ? '' : '<span class="status menunggu" style="font-size: 0.62rem;">Segera</span>'}
            </button>
          `).join('')}
        </nav>
        <div id="konten-admin" class="konten-admin"></div>
      </div>
    </div>
  `;

  document.querySelector<HTMLButtonElement>('#btn-keluar')!.addEventListener('click', async () => {
    await logout();
  });

  const konten = document.querySelector<HTMLDivElement>('#konten-admin')!;
  const navTombol = document.querySelectorAll<HTMLButtonElement>('.nav-item');

  function pindahSeksi(id: string) {
    const seksi = SEKSI_ADMIN.find((s) => s.id === id);
    if (!seksi?.aktif || !seksi.render) return;
    navTombol.forEach((btn) => btn.classList.toggle('nav-item-terpilih', btn.dataset.seksi === id));
    seksi.render(konten);
  }

  navTombol.forEach((btn) => {
    if (btn.disabled) return;
    btn.addEventListener('click', () => pindahSeksi(btn.dataset.seksi!));
  });

  // Buka seksi aktif pertama secara bawaan.
  const seksiAwal = SEKSI_ADMIN.find((s) => s.aktif);
  if (seksiAwal) pindahSeksi(seksiAwal.id);
}

pantauSesi((sesi, sedangMemuat) => {
  if (sedangMemuat) {
    app.classList.remove('lebar');
    app.innerHTML = `<div class="kartu"><div class="sub">Memeriksa sesi...</div></div>`;
    return;
  }
  if (sesi) {
    renderAdminShell(sesi);
  } else {
    renderLogin();
  }
});
