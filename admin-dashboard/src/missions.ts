import { collection, deleteDoc, doc, getDocs, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import type { Mission } from './types';

/**
 * TAHAP XXVIII (FASE 99) — CRUD katalog misi terhadap Firestore
 * `missions/{missionId}`. Pola sama dengan `dukun.ts`/`knowledge.ts`, TAPI
 * dengan satu penegakan tambahan penting -- lihat `simpanMisi()`.
 */

const KOLEKSI = 'missions';

export async function ambilSemuaMisi(): Promise<Mission[]> {
  const snap = await getDocs(collection(firestoreDb(), KOLEKSI));
  const daftar: Mission[] = [];
  snap.forEach((d) => {
    const mentah = d.data().json;
    if (typeof mentah !== 'string') return;
    try {
      daftar.push(JSON.parse(mentah) as Mission);
    } catch {
      // dokumen korup -- lewati.
    }
  });
  daftar.sort((a, b) => a.sortOrder - b.sortOrder);
  return daftar;
}

/** ⚠️ `completed` DIPAKSA `false` di sini, apa pun yang dikirim pemanggil --
 *  lihat doc comment `Mission` di `types.ts`. `missions/{missionId}` adalah
 *  katalog BERSAMA lintas-pengguna; `completed: true` di sini akan salah
 *  dibaca app sebagai "semua pengguna sudah menyelesaikan misi ini". Sama
 *  pola pertahanan-berlapis dengan redaksi kredensial FASE 98 -- form-nya
 *  sendiri (`missionsPackagesView.ts`) juga tidak punya field ini sama
 *  sekali, ini lapis terakhir sebelum data meninggalkan browser. */
export async function simpanMisi(misi: Mission): Promise<void> {
  const aman: Mission = { ...misi, completed: false };
  await setDoc(doc(firestoreDb(), KOLEKSI, aman.missionId), { json: JSON.stringify(aman) });
}

export async function hapusMisi(missionId: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), KOLEKSI, missionId));
}
