import { collection, deleteDoc, doc, getDocs, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import type { PromoCode } from './types';

/**
 * TAHAP XXVIII (FASE 100) — CRUD kode promo terhadap Firestore
 * `promoCodes/{code}` (kunci dokumen = kode PROMO itu sendiri, di-uppercase-kan
 * -- sama persis pola `tulisPromoCodeKeFirestore` Android). Pola penyimpanan
 * sama dengan koleksi lain: satu field `json`.
 *
 * ⚠️ Baca koleksi ini (`getDocs` di bawah) memakai operasi Firestore `list`,
 * yang cuma diizinkan untuk sesi admin (`docs/firestore.rules` FASE 72
 * Jebakan #4) -- aman dipanggil di sini karena modul ini cuma pernah
 * dipakai dari dalam kerangka admin (sudah lolos gerbang login), TAPI
 * artinya fungsi ini TIDAK bisa diuji lewat REST API tak-terautentikasi
 * seperti koleksi lain (`dukuns`/`knowledge`/dst) -- akan selalu
 * PERMISSION_DENIED untuk pemanggil tak-terautentikasi, itu memang benar.
 */

const KOLEKSI = 'promoCodes';

/** Tidak ada "katalog bawaan" untuk kode promo (beda dari Dukun/Knowledge) --
 *  koleksi kosong itu wajar, kode promo murni buatan admin. */
export async function ambilSemuaPromo(): Promise<PromoCode[]> {
  const snap = await getDocs(collection(firestoreDb(), KOLEKSI));
  const daftar: PromoCode[] = [];
  snap.forEach((d) => {
    const mentah = d.data().json;
    if (typeof mentah !== 'string') return;
    try {
      daftar.push(JSON.parse(mentah) as PromoCode);
    } catch {
      // dokumen korup -- lewati.
    }
  });
  daftar.sort((a, b) => a.code.localeCompare(b.code));
  return daftar;
}

export async function simpanPromo(promo: PromoCode): Promise<void> {
  await setDoc(doc(firestoreDb(), KOLEKSI, promo.code), { json: JSON.stringify(promo) });
}

export async function hapusPromo(code: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), KOLEKSI, code));
}
