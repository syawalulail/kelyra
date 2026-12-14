import { getApps, initializeApp } from 'firebase/app';
import {
  createUserWithEmailAndPassword,
  getAuth,
  onAuthStateChanged,
  signInWithEmailAndPassword,
  signOut,
  type User
} from 'firebase/auth';
import { doc, getDoc, getFirestore, serverTimestamp, setDoc } from 'firebase/firestore';
import { firebaseConfig } from './firebase-config';

/**
 * TAHAP XXVIII (FASE 95, docs/RENCANA_BACKEND_UTAMA.md) — gerbang login &
 * pemeriksaan peran admin. SATU-SATUNYA tempat dashboard ini menyentuh
 * Firebase Auth/Firestore untuk sesi — halaman lain (FASE 96+) memakai
 * `firestoreDb()`/`sesiSaatIni()` di bawah, bukan menginisialisasi ulang.
 *
 * ⚠️ Pemeriksaan `role === "admin"` di sini MURNI KENYAMANAN (sembunyikan
 * UI dari pengguna biasa) — penegakan SUNGGUHAN tetap `docs/firestore.rules`
 * (`isAdmin()`, FASE 72/78) yang SUDAH ADA dan TIDAK disentuh fase ini.
 * Seseorang yang membongkar JS dashboard ini & melewati pemeriksaan client
 * tetap ditolak Firestore itu sendiri untuk operasi tulis admin-saja.
 */

const app = getApps()[0] ?? initializeApp(firebaseConfig);
const auth = getAuth(app);
const db = getFirestore(app);

export function firestoreDb() {
  return db;
}

export interface SesiAdmin {
  user: User;
  role: string;
}

/** Baca `users/{uid}.role` -- aturan Firestore SELALU mengizinkan seseorang
 *  membaca dokumen profilnya SENDIRI (`request.auth.uid == uid`), apa pun
 *  perannya, jadi pemeriksaan ini aman dipanggil untuk siapa saja yang baru
 *  login, termasuk yang TERNYATA bukan admin (perlu tahu perannya dulu
 *  untuk bisa menolak dengan benar). */
async function ambilPeran(uid: string): Promise<string | null> {
  try {
    const snap = await getDoc(doc(db, 'users', uid));
    if (!snap.exists()) return null;
    return (snap.data().role as string | undefined) ?? null;
  } catch {
    return null;
  }
}

/** Memetakan kode galat Firebase Auth ke pesan Bahasa Indonesia -- pola
 *  sama seperti `AuthRepository.petakanGalat` di app Android, kosakata
 *  disesuaikan konteks dashboard (bukan pendaftaran/ganti sandi). */
function petakanGalatLogin(e: unknown): string {
  const kode = (e as { code?: string })?.code ?? '';
  switch (kode) {
    case 'auth/invalid-credential':
    case 'auth/wrong-password':
    case 'auth/user-not-found':
      return 'Email atau kata sandi salah.';
    case 'auth/too-many-requests':
      return 'Terlalu banyak percobaan gagal. Coba lagi beberapa saat lagi.';
    case 'auth/network-request-failed':
      return 'Tidak dapat terhubung ke server. Periksa koneksi internet.';
    case 'auth/invalid-email':
      return 'Format email tidak valid.';
    case 'auth/operation-not-allowed':
      return 'Login Email/Password belum diaktifkan untuk proyek ini di Firebase Console (Authentication → Sign-in method).';
    default:
      return (e as Error)?.message ?? 'Gagal masuk. Coba lagi.';
  }
}

/** Login + pemeriksaan peran dalam satu langkah. `Result`-style (bukan throw)
 *  supaya pemanggil UI tidak perlu try/catch berlapis. */
export async function login(
  email: string,
  password: string
): Promise<{ ok: true; sesi: SesiAdmin } | { ok: false; pesan: string; bukanAdmin?: boolean }> {
  try {
    const hasil = await signInWithEmailAndPassword(auth, email.trim(), password);
    const role = await ambilPeran(hasil.user.uid);
    if (role !== 'admin') {
      // Jangan biarkan sesi non-admin tergantung di dashboard admin --
      // keluar lagi SEGERA, bahkan kalaupun UI lupa memanggil logout().
      await signOut(auth);
      return {
        ok: false,
        pesan: 'Akun ini bukan admin. Hubungi pemilik proyek untuk dinaikkan perannya lewat Firebase Console.',
        bukanAdmin: true
      };
    }
    return { ok: true, sesi: { user: hasil.user, role } };
  } catch (e) {
    return { ok: false, pesan: petakanGalatLogin(e) };
  }
}

/** Memetakan kode galat Firebase Auth khusus jalur PENDAFTARAN. */
function petakanGalatDaftar(e: unknown): string {
  const kode = (e as { code?: string })?.code ?? '';
  switch (kode) {
    case 'auth/email-already-in-use':
      return 'Email sudah terdaftar. Coba masuk (login) alih-alih daftar.';
    case 'auth/weak-password':
      return 'Kata sandi terlalu lemah -- minimal 6 karakter.';
    case 'auth/invalid-email':
      return 'Format email tidak valid.';
    case 'auth/operation-not-allowed':
      return 'Pendaftaran Email/Password belum diaktifkan untuk proyek ini di Firebase Console (Authentication → Sign-in method).';
    case 'auth/network-request-failed':
      return 'Tidak dapat terhubung ke server. Periksa koneksi internet.';
    default:
      return (e as Error)?.message ?? 'Gagal mendaftar. Coba lagi.';
  }
}

/**
 * TAHAP XXVIII (FASE 95, susulan) — jalur pendaftaran akun BARU langsung dari
 * dashboard ini, supaya membuat akun admin pertama TIDAK bergantung ke APK
 * Android (Path B yang diminta pemilik proyek). Mengetik email/kata sandi ke
 * FORM ini adalah tindakan PEMILIK AKUN sendiri, bukan Claude yang
 * memasukkannya -- beda dari meminta Claude mendaftarkan akun atas nama
 * pengguna, yang tetap di luar batas di mana pun diminta.
 *
 * ⚠️ **Akun baru SELALU `role: "user"`, TIDAK PERNAH otomatis "admin"** --
 * kalau form ini menaikkan diri sendiri jadi admin otomatis, SIAPA PUN yang
 * menemukan URL dashboard publik ini bisa mendaftar lalu langsung jadi
 * admin. Menaikkan peran TETAP langkah manual Firebase Console (FASE 72
 * Jebakan #3 -- bootstrap admin pertama, pola yang sama persis dengan app
 * Android, tidak diperlakukan beda di sini).
 *
 * Sesudah akun dibuat, Firebase Auth otomatis menjadikannya sesi AKTIF --
 * `pantauSesi()` (dipasang di `main.ts`) akan mendeteksi `role !== "admin"`
 * dan langsung `signOut()` lagi, sama seperti upaya login non-admin biasa --
 * TIDAK ADA jalur tambahan yang perlu ditulis khusus untuk ini.
 */
export async function daftar(
  email: string,
  password: string,
  name: string
): Promise<{ ok: true } | { ok: false; pesan: string }> {
  if (password.length < 6) {
    return { ok: false, pesan: 'Kata sandi minimal 6 karakter.' };
  }
  try {
    const trimmedEmail = email.trim().toLowerCase();
    const hasil = await createUserWithEmailAndPassword(auth, trimmedEmail, password);
    await setDoc(doc(db, 'users', hasil.user.uid), {
      email: trimmedEmail,
      name: name.trim() || trimmedEmail.split('@')[0],
      role: 'user',
      tickets: 2,
      crystals: 0,
      language: 'id',
      consentAgreedAt: serverTimestamp()
    });
    return { ok: true };
  } catch (e) {
    return { ok: false, pesan: petakanGalatDaftar(e) };
  }
}

export async function logout(): Promise<void> {
  await signOut(auth);
}

/** Dipanggil sekali saat app dimuat -- kalau Firebase Auth SDK sudah punya
 *  sesi tersimpan (persisten otomatis, sama seperti app Android FASE 79),
 *  pulihkan & periksa ulang perannya (peran BISA berubah sejak sesi
 *  terakhir -- tidak dipercaya dari cache, selalu dibaca ulang). */
export function pantauSesi(
  callback: (sesi: SesiAdmin | null, sedangMemuat: boolean) => void
): void {
  callback(null, true);
  onAuthStateChanged(auth, async (user) => {
    if (!user) {
      callback(null, false);
      return;
    }
    const role = await ambilPeran(user.uid);
    if (role !== 'admin') {
      await signOut(auth);
      callback(null, false);
      return;
    }
    callback({ user, role }, false);
  });
}
