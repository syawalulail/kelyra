import { doc, getDoc, setDoc } from 'firebase/firestore';
import { firestoreDb } from './auth';

/**
 * TAHAP XXVIII (susulan 2026-09-03) — "tidak ada setting server key di
 * admin, analisa dan kerjakan". Berkas ini SENGAJA terpisah dari
 * `payment.ts` (yang menulis ke `config/global`, PUBLIK) -- server key
 * Midtrans butuh tempat yang TIDAK publik.
 *
 * Dokumen: `secrets/midtrans` (koleksi BARU). `docs/firestore.rules`:
 * `allow read: if request.auth != null` (WAJIB login, tapi BUKAN
 * admin-saja -- checkout dilakukan pengguna BIASA, bukan cuma admin,
 * jadi HARUS bisa dibaca siapa pun yang sudah login supaya key sungguhan
 * ini benar-benar dipakai saat pengguna checkout, bukan cuma di
 * perangkat admin sendiri) / `allow write: if isAdmin()`.
 *
 * ⚠️ **Batasan keamanan yang jujur diakui, bukan disembunyikan**: ini
 * BUKAN penyimpanan rahasia sungguhan di server. Siapa pun yang punya
 * akun (gratis didaftarkan) & membuka DevTools/Firestore SDK BISA
 * membaca dokumen ini. Levelnya SAMA dengan risiko kunci tertanam di
 * APK (didekompilasi) -- BUKAN regresi dari itu, tapi juga BUKAN solusi
 * akhir. Solusi sungguhan (kunci TIDAK PERNAH menyentuh klien sama
 * sekali) butuh Cloud Function yang membuat transaksi Snap DI SERVER
 * (lebih besar dari FASE 88 yang cuma menerima webhook) -- di luar
 * cakupan susulan ini, dicatat sebagai perbaikan masa depan yang benar.
 */

const DOKUMEN = 'secrets/midtrans';

export async function ambilServerKeyMidtrans(): Promise<string> {
  const [koleksi, id] = DOKUMEN.split('/');
  const snap = await getDoc(doc(firestoreDb(), koleksi, id));
  if (!snap.exists()) return '';
  const v = snap.data().serverKey;
  return typeof v === 'string' ? v : '';
}

export async function simpanServerKeyMidtrans(serverKey: string): Promise<void> {
  const [koleksi, id] = DOKUMEN.split('/');
  await setDoc(doc(firestoreDb(), koleksi, id), { serverKey: serverKey.trim() });
}

/**
 * Susulan 2026-09-03 — "tidak ada slot untuk input deepseek API di jendela
 * admin". TEMUAN lewat baca repo langsung (bukan asumsi): kunci Gemini/DeepSeek
 * asli SELAMA INI HANYA datang dari `BuildConfig.GEMINI_API_KEY`/
 * `DEEPSEEK_API_KEY` (environment variable saat build APK) — field
 * `geminiApiKey`/`deepseekApiKey` di `PaymentGatewaySettings` bisa diisi lewat
 * dashboard tapi TIDAK PERNAH terbaca mesin AI, tombol mati sama seperti
 * `webhookUrl` Midtrans. Pola perbaikan SAMA PERSIS seperti Midtrans server key
 * di atas: dua dokumen BARU `secrets/gemini`/`secrets/deepseek` (field `apiKey`),
 * dibaca Android lewat `attachSecretsListener()` (KelyraRepository.kt) dan
 * MENIMPA `BuildConfig` begitu admin mengisinya lewat sini — TANPA rebuild APK.
 *
 * `docs/firestore.rules` sudah men-cakup ini SEJAK AWAL lewat wildcard
 * `match /secrets/{doc}` (dipasang untuk Midtrans) — TIDAK ADA perubahan rules
 * tambahan yang dibutuhkan untuk dua dokumen baru ini.
 *
 * ⚠️ Batasan keamanan JUJUR SAMA seperti dokumen di atas: siapa pun yang punya
 * akun & membuka DevTools/Firestore SDK bisa membaca kunci ini. Risikonya SAMA
 * dengan kunci tertanam di APK yang didekompilasi (levelnya SAMA, BUKAN lebih
 * buruk) — bukan solusi akhir, tapi juga bukan regresi.
 */
const DOKUMEN_GEMINI = 'secrets/gemini';
const DOKUMEN_DEEPSEEK = 'secrets/deepseek';

export async function ambilApiKeyGemini(): Promise<string> {
  const [koleksi, id] = DOKUMEN_GEMINI.split('/');
  const snap = await getDoc(doc(firestoreDb(), koleksi, id));
  if (!snap.exists()) return '';
  const v = snap.data().apiKey;
  return typeof v === 'string' ? v : '';
}

export async function simpanApiKeyGemini(apiKey: string): Promise<void> {
  const [koleksi, id] = DOKUMEN_GEMINI.split('/');
  await setDoc(doc(firestoreDb(), koleksi, id), { apiKey: apiKey.trim() });
}

export async function ambilApiKeyDeepSeek(): Promise<string> {
  const [koleksi, id] = DOKUMEN_DEEPSEEK.split('/');
  const snap = await getDoc(doc(firestoreDb(), koleksi, id));
  if (!snap.exists()) return '';
  const v = snap.data().apiKey;
  return typeof v === 'string' ? v : '';
}

export async function simpanApiKeyDeepSeek(apiKey: string): Promise<void> {
  const [koleksi, id] = DOKUMEN_DEEPSEEK.split('/');
  await setDoc(doc(firestoreDb(), koleksi, id), { apiKey: apiKey.trim() });
}
