import { collection, deleteDoc, doc, getDocs, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import type { Broadcast } from './types';

/**
 * TAHAP XXVIII (FASE 102) — CRUD `broadcasts/{id}`. Pola penyimpanan sama
 * dengan koleksi lain (`{"json": "..."}`). ⚠️ Lihat doc comment `Broadcast`
 * di `types.ts` dan catatan besar di `views/broadcastStatsView.ts` --
 * menulis ke sini TIDAK terlihat pengguna app mana pun sampai app Android
 * diperbarui dengan listener yang membaca koleksi ini (belum ada).
 */

const KOLEKSI = 'broadcasts';

export async function ambilSemuaBroadcast(): Promise<Broadcast[]> {
  const snap = await getDocs(collection(firestoreDb(), KOLEKSI));
  const daftar: Broadcast[] = [];
  snap.forEach((d) => {
    const mentah = d.data().json;
    if (typeof mentah !== 'string') return;
    try {
      daftar.push(JSON.parse(mentah) as Broadcast);
    } catch {
      // dokumen korup -- lewati.
    }
  });
  daftar.sort((a, b) => b.createdAt - a.createdAt);
  return daftar;
}

export async function kirimBroadcast(b: Broadcast): Promise<void> {
  await setDoc(doc(firestoreDb(), KOLEKSI, b.id), { json: JSON.stringify(b) });
}

export async function hapusBroadcast(id: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), KOLEKSI, id));
}
