import { collection, deleteDoc, doc, getDoc, getDocs, increment, query, updateDoc, where } from 'firebase/firestore';
import { firestoreDb } from './auth';

/**
 * TAHAP XXVIII (FASE 101) — Kelola Pengguna. PALING SENSITIF di seluruh
 * dashboard: baca/ubah saldo & peran akun ORANG LAIN langsung di Firestore
 * `users/{uid}` — beda total dari `UserManagementAdminSection.kt` Android
 * yang (diaudit FASE 94) ternyata MURNI Room lokal, tidak pernah terlihat
 * lintas perangkat. Modul ini adalah tempat PERTAMA manajemen pengguna
 * lintas-perangkat sungguhan pernah ada di proyek ini.
 *
 * ⚠️ Semua fungsi di sini memakai `updateDoc` dengan field SPESIFIK
 * (bukan `setDoc` menimpa seluruh dokumen seperti Dukun/Knowledge/dst) --
 * sengaja, supaya field lain di profil pengguna yang tidak dikenal modul
 * ini (mis. `consentAgreedAt`, field masa depan) TIDAK PERNAH ikut
 * tertimpa/hilang oleh aksi admin di sini.
 *
 * ⚠️ `tambahTiket`/`tambahKristal` memakai `increment()` Firestore
 * (ATOMIK di sisi server) -- BUKAN baca-nilai-lalu-tulis-nilai-baru di
 * klien, supaya aman kalau pengguna yang sama kebetulan sedang
 * bertransaksi (mis. memakai tiket) di app-nya sendiri di saat
 * bersamaan. Pola sama dengan `runTransaction` FASE 81 untuk saldo,
 * walau di sini cukup `increment()` biasa (bukan transaksi penuh) karena
 * admin MENAMBAH, bukan mengurangi dengan syarat saldo cukup -- tidak ada
 * kondisi balapan yang bisa membuat saldo jadi negatif seperti debit.
 *
 * ⚠️ `hapusProfilPengguna` CUMA menghapus dokumen `users/{uid}` --
 * TIDAK menghapus akun Firebase Auth orang itu (butuh Admin SDK/Cloud
 * Function, di luar cakupan klien web biasa) dan TIDAK membersihkan
 * sub-koleksinya (`consultations`/`chatMessages`/`walletTransactions`/
 * `paymentOrders` -- aturan Firestore yang ada cuma mengizinkan PEMILIK
 * akun sendiri menghapus sub-koleksi itu, bukan admin). Keputusan ini
 * SUDAH dicatat eksplisit di plan doc sejak audit FASE 94, bukan
 * ditemukan baru di sini -- lihat catatan di `usersView.ts` untuk
 * peringatan yang ditampilkan ke admin.
 */

export interface PenggunaProfil {
  uid: string;
  email: string;
  name: string;
  role: string;
  tickets: number;
  crystals: number;
  language: string;
}

function keProfil(uid: string, data: Record<string, unknown>): PenggunaProfil {
  return {
    uid,
    email: typeof data.email === 'string' ? data.email : '',
    name: typeof data.name === 'string' ? data.name : '',
    role: typeof data.role === 'string' ? data.role : 'user',
    tickets: typeof data.tickets === 'number' ? data.tickets : 0,
    crystals: typeof data.crystals === 'number' ? data.crystals : 0,
    language: typeof data.language === 'string' ? data.language : 'id'
  };
}

/** Coba sebagai UID langsung dulu (satu `getDoc`, murah) -- kalau bukan
 *  UID yang valid/ada, coba cari lewat field `email` (persis, huruf
 *  kecil semua -- `daftar()` di `auth.ts` selalu menyimpan email dalam
 *  bentuk `toLowerCase()`, jadi pencarian di sini menormalkan input
 *  admin yang sama untuk tetap cocok). */
export async function cariPengguna(kataKunci: string): Promise<PenggunaProfil[]> {
  const k = kataKunci.trim();
  if (!k) return [];

  const langsung = await getDoc(doc(firestoreDb(), 'users', k));
  if (langsung.exists()) {
    return [keProfil(langsung.id, langsung.data())];
  }

  const q = query(collection(firestoreDb(), 'users'), where('email', '==', k.toLowerCase()));
  const snap = await getDocs(q);
  return snap.docs.map((d) => keProfil(d.id, d.data()));
}

export async function tambahTiket(uid: string, jumlah: number): Promise<void> {
  await updateDoc(doc(firestoreDb(), 'users', uid), { tickets: increment(jumlah) });
}

export async function tambahKristal(uid: string, jumlah: number): Promise<void> {
  await updateDoc(doc(firestoreDb(), 'users', uid), { crystals: increment(jumlah) });
}

export async function ubahPeran(uid: string, peran: 'user' | 'admin'): Promise<void> {
  await updateDoc(doc(firestoreDb(), 'users', uid), { role: peran });
}

export async function hapusProfilPengguna(uid: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), 'users', uid));
}
