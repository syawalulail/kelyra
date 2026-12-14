import { doc, getDoc, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';
import { FIELD_KREDENSIAL_TERKUNCI, paymentSettingsBawaan, type PaymentGatewaySettings } from './types';

/**
 * TAHAP XXVIII (FASE 98) — baca/tulis `config/global` (SATU dokumen, bukan
 * koleksi). Pola penyimpanan sama dengan Dukun/Knowledge: satu field
 * `json` berisi seluruh objek sebagai string.
 *
 * ⚠️ `redaksiKredensial()` di bawah HARUS selalu dipanggil sebelum menulis
 * -- lihat doc comment `PaymentGatewaySettings`/`FIELD_KREDENSIAL_TERKUNCI`
 * di `types.ts` untuk alasan keamanannya. Ini pertahanan kedua (defense in
 * depth): form-nya sendiri (`paymentView.ts`) juga TIDAK menampilkan input
 * untuk field-field ini sama sekali, tapi fungsi ini tetap memaksa
 * pengosongan di titik terakhir sebelum data meninggalkan browser --
 * kalau suatu saat form berubah dan tidak sengaja membawa nilai di field
 * ini, tulisan ke Firestore tetap aman.
 */

const DOKUMEN = 'config/global';

function redaksiKredensial(settings: PaymentGatewaySettings): PaymentGatewaySettings {
  const hasil = { ...settings };
  for (const field of FIELD_KREDENSIAL_TERKUNCI) {
    (hasil[field] as string) = '';
  }
  return hasil;
}

export async function ambilPaymentSettings(): Promise<PaymentGatewaySettings> {
  const [koleksi, id] = DOKUMEN.split('/');
  const snap = await getDoc(doc(firestoreDb(), koleksi, id));
  if (!snap.exists()) return paymentSettingsBawaan();
  const mentah = snap.data().json;
  if (typeof mentah !== 'string') return paymentSettingsBawaan();
  try {
    // `{ ...bawaan, ...JSON.parse(mentah) }` -- field baru yang belum pernah
    // tersimpan (dokumen lama dari sebelum field itu ada) jatuh ke bawaan,
    // bukan `undefined` yang bisa merusak render form.
    return { ...paymentSettingsBawaan(), ...(JSON.parse(mentah) as Partial<PaymentGatewaySettings>) };
  } catch {
    return paymentSettingsBawaan();
  }
}

export async function simpanPaymentSettings(settings: PaymentGatewaySettings): Promise<void> {
  const aman = redaksiKredensial(settings);
  const [koleksi, id] = DOKUMEN.split('/');
  await setDoc(doc(firestoreDb(), koleksi, id), { json: JSON.stringify(aman) });
}
