import { collection, deleteDoc, doc, getDocs, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import type { KnowledgeUnit } from './types';

/**
 * TAHAP XXVIII (FASE 97) — CRUD basis pengetahuan terhadap Firestore
 * `knowledge/{unitId}`. Pola sama persis dengan `dukun.ts` (FASE 96): satu
 * field `json` per dokumen, identik cara app Android menulisnya
 * (`KelyraRepository.tulisKnowledgeUnitKeFirestore`).
 */

const KOLEKSI = 'knowledge';

/** Terurut menurun berdasar `priority`, sama seperti listener Firestore di
 *  app Android (`attachKnowledgeListener` -- `sortedByDescending { priority }`). */
export async function ambilSemuaKaidah(): Promise<KnowledgeUnit[]> {
  const snap = await getDocs(collection(firestoreDb(), KOLEKSI));
  const daftar: KnowledgeUnit[] = [];
  snap.forEach((d) => {
    const mentah = d.data().json;
    if (typeof mentah !== 'string') return;
    try {
      daftar.push(JSON.parse(mentah) as KnowledgeUnit);
    } catch {
      // dokumen korup -- lewati, jangan gagalkan seluruh daftar.
    }
  });
  daftar.sort((a, b) => b.priority - a.priority);
  return daftar;
}

export async function simpanKaidah(unit: KnowledgeUnit): Promise<void> {
  await setDoc(doc(firestoreDb(), KOLEKSI, unit.unitId), { json: JSON.stringify(unit) });
}

export async function hapusKaidah(unitId: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), KOLEKSI, unitId));
}

/** Format ID sama persis dengan `KnowledgeUnitFormDialog` di Android
 *  (`"k_${System.currentTimeMillis()}_${(100..999).random()}"`) -- bukan
 *  wajib identik, tapi konsisten memudahkan kalau dua sisi pernah dibaca
 *  bersamaan (mis. saat debugging lewat Console). */
export function buatUnitIdBaru(): string {
  return `k_${Date.now()}_${Math.floor(100 + Math.random() * 900)}`;
}
