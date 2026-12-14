import { collection, deleteDoc, doc, getDocs, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import type { Dukun } from './types';

/**
 * TAHAP XXVIII (FASE 96) — CRUD katalog dukun terhadap Firestore
 * `dukuns/{dukunId}`. Pola penyimpanan mengikuti PERSIS yang sudah dipakai
 * app Android (`KelyraRepository.tulisDukunKeFirestore`): satu field
 * `json` berisi seluruh objek Dukun sebagai string JSON, BUKAN field-field
 * Firestore native terpisah -- supaya kedua sisi (Android/kotlinx.serialization
 * vs dashboard/JSON.stringify) baca-tulis dokumen yang sama tanpa konversi.
 *
 * Penegakan izin tetap `docs/firestore.rules` (`dukuns/{dukunId}`: baca
 * publik, tulis admin-saja) -- modul ini tidak mengecek peran sendiri.
 */

const KOLEKSI = 'dukuns';

/** Ambil seluruh katalog, terurut sesuai `sortOrder` (sama seperti app
 *  Android menampilkannya). Dokumen yang isinya rusak/tidak sesuai format
 *  (`json` bukan string, atau gagal di-parse) DILEWATI diam-diam alih-alih
 *  membuat seluruh daftar gagal dimuat -- satu dokumen korup tidak boleh
 *  mengunci admin dari melihat/memperbaiki sisanya. */
export async function ambilSemuaDukun(): Promise<Dukun[]> {
  const snap = await getDocs(collection(firestoreDb(), KOLEKSI));
  const daftar: Dukun[] = [];
  snap.forEach((d) => {
    const mentah = d.data().json;
    if (typeof mentah !== 'string') return;
    try {
      daftar.push(JSON.parse(mentah) as Dukun);
    } catch {
      // dokumen korup -- lewati, jangan gagalkan seluruh daftar.
    }
  });
  daftar.sort((a, b) => a.sortOrder - b.sortOrder);
  return daftar;
}

/** Simpan (buat baru ATAU timpa yang sudah ada -- `setDoc` tanpa `merge`
 *  sengaja menimpa utuh, konsisten dengan cara Android menulis: satu objek
 *  Dukun lengkap per dokumen, bukan patch sebagian field). */
export async function simpanDukun(dukun: Dukun): Promise<void> {
  await setDoc(doc(firestoreDb(), KOLEKSI, dukun.dukunId), { json: JSON.stringify(dukun) });
}

export async function hapusDukun(dukunId: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), KOLEKSI, dukunId));
}
