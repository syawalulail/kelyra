import { collection, deleteDoc, doc, getDocs, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import type { PackageDef } from './types';

/**
 * TAHAP XXVIII (FASE 99) — CRUD katalog paket kristal terhadap Firestore
 * `packages/{packageId}`. Pola sama dengan `dukun.ts`/`knowledge.ts`.
 */

const KOLEKSI = 'packages';

export async function ambilSemuaPaket(): Promise<PackageDef[]> {
  const snap = await getDocs(collection(firestoreDb(), KOLEKSI));
  const daftar: PackageDef[] = [];
  snap.forEach((d) => {
    const mentah = d.data().json;
    if (typeof mentah !== 'string') return;
    try {
      daftar.push(JSON.parse(mentah) as PackageDef);
    } catch {
      // dokumen korup -- lewati.
    }
  });
  daftar.sort((a, b) => a.sortOrder - b.sortOrder);
  return daftar;
}

export async function simpanPaket(paket: PackageDef): Promise<void> {
  await setDoc(doc(firestoreDb(), KOLEKSI, paket.packageId), { json: JSON.stringify(paket) });
}

export async function hapusPaket(packageId: string): Promise<void> {
  await deleteDoc(doc(firestoreDb(), KOLEKSI, packageId));
}
