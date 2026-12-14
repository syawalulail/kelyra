import { collectionGroup, getDocs, query } from 'firebase/firestore';
import { firestoreDb } from './auth';

/**
 * TAHAP XXVIII (FASE 102) — Statistik Pendapatan lewat
 * `collectionGroup('paymentOrders')` lintas SEMUA pengguna.
 *
 * ⚠️ **Butuh perbaikan aturan Firestore yang tidak jelas dari membaca kode
 * saja** -- ditemukan lewat pengujian emulator sungguhan (persis
 * peringatan plan doc: "dicoba nyata bukan diasumsikan bisa"): rule
 * bersarang `match /users/{uid} { match /paymentOrders/{id} {...} } }`
 * TERNYATA tidak otomatis berlaku untuk query collection-group, perlu blok
 * WILDCARD terpisah (`match /{path=**}/paymentOrders/{id} { allow read:
 * if isAdmin(); }`, lihat `docs/firestore.rules`). Tanpa blok itu,
 * fungsi di bawah SELALU gagal PERMISSION_DENIED, untuk admin sekalipun.
 *
 * ⚠️ **Susulan 2026-09-03 -- bug NYATA ditemukan & diperbaiki lewat audit
 * "periksa backend dashboard dan database"**: fungsi di bawah SEBELUM INI
 * membaca `data.status`/`data.amount`/`data.packageName`/`data.gateway`/
 * `data.createdAt` sebagai field Firestore NATIVE tingkat atas -- padahal
 * `tulisPaymentOrderKeFirestore()` (Android, `KelyraRepository.kt`) menulis
 * `PaymentOrder` dengan pola SATU field `json` berisi seluruh objek sebagai
 * string, PERSIS sama seperti Dukun/Knowledge/Paket/Misi/PromoCode/dst di
 * seluruh proyek ini. Field-field itu TIDAK PERNAH ada di level atas
 * dokumen -- setiap pemanggilan fungsi ini SELALU menghasilkan `totalSukses
 * =0`, seluruh penghitung =0, dan `pesananTerbaru` berisi 20 baris kosong
 * ("(tanpa nama paket)", Rp0, status kosong) TERLEPAS dari berapa pun
 * transaksi sukses yang sungguhan ada -- Statistik Pendapatan rusak total
 * sejak FASE 102 ditulis, baru ketahuan sekarang karena sebelumnya tidak
 * pernah dicoba terhadap dokumen `paymentOrders` yang isinya nyata (rules
 * ditest, isi dokumennya tidak).
 *
 * ⚠️ **Susulan 2026-09-04 -- bug NYATA KEDUA ditemukan lewat pertanyaan
 * pemilik "saya mau console menangkap angka pembayaran sesuai mata uang
 * yang diminta"**: sejak harga regional (`RegionPricing`, susulan sebelumnya
 * hari ini) membuat `PaymentOrder.amount` bisa berupa IDR ATAU USD tergantung
 * region pembeli + gerbang, fungsi ini TIDAK PERNAH membaca `currency` sama
 * sekali -- `totalSukses` menjumlahkan angka mentah LINTAS mata uang jadi
 * satu angka tak bermakna (mis. 14900 IDR + 1 USD dijumlah jadi "14901",
 * lalu ditampilkan sebagai "Rp14.901" -- salah total). Diperbaiki: agregat
 * sekarang PER MATA UANG (`totalSuksesPerMataUang: Record<string, number>`),
 * dan tiap baris `pesananTerbaru` membawa `currency`-nya sendiri supaya
 * tampilan bisa memformat per baris dengan benar, bukan selalu "Rp".
 */

interface PaymentOrderMentah {
  packageName?: unknown;
  amount?: unknown;
  currency?: unknown;
  status?: unknown;
  gateway?: unknown;
  createdAt?: unknown;
}

export interface RingkasanPendapatan {
  /** Total transaksi SUKSES, dikelompokkan per kode mata uang (mis. {IDR: 1490000, USD: 25}) --
   * TIDAK PERNAH dijumlah lintas mata uang, angka berbeda mata uang tidak sepadan langsung. */
  totalSuksesPerMataUang: Record<string, number>;
  jumlahSukses: number;
  jumlahPending: number;
  jumlahGagal: number;
  jumlahDibatalkan: number;
  pesananTerbaru: Array<{ packageName: string; amount: number; currency: string; status: string; gateway: string; createdAt: string }>;
}

export async function ambilRingkasanPendapatan(): Promise<RingkasanPendapatan> {
  const snap = await getDocs(query(collectionGroup(firestoreDb(), 'paymentOrders')));

  const totalSuksesPerMataUang: Record<string, number> = {};
  let jumlahSukses = 0;
  let jumlahPending = 0;
  let jumlahGagal = 0;
  let jumlahDibatalkan = 0;
  const semua: RingkasanPendapatan['pesananTerbaru'] = [];

  snap.forEach((d) => {
    const mentahJson = d.data().json;
    if (typeof mentahJson !== 'string') return; // dokumen korup/format lama -- lewati
    let data: PaymentOrderMentah;
    try {
      data = JSON.parse(mentahJson) as PaymentOrderMentah;
    } catch {
      return; // JSON korup -- lewati, jangan gagalkan seluruh statistik
    }
    const status = typeof data.status === 'string' ? data.status : '';
    const amount = typeof data.amount === 'number' ? data.amount : 0;
    // Susulan 2026-09-04 -- dokumen lama (ditulis sebelum harga regional ada)
    // tidak punya `currency` sama sekali; jatuh balik ke IDR, sama seperti
    // seluruh proyek ini sebelum fase ini (satu-satunya mata uang yang pernah
    // ada saat itu) -- bukan tebakan baru, cuma menjaga arti aslinya.
    const currency = (typeof data.currency === 'string' && data.currency.trim() ? data.currency.trim() : 'IDR').toUpperCase();

    if (status === 'SUCCESS') {
      totalSuksesPerMataUang[currency] = (totalSuksesPerMataUang[currency] ?? 0) + amount;
      jumlahSukses++;
    } else if (status === 'PENDING' || status === 'PROCESSING') {
      jumlahPending++;
    } else if (status === 'FAILED') {
      jumlahGagal++;
    } else if (status === 'CANCELLED') {
      jumlahDibatalkan++;
    }

    semua.push({
      packageName: typeof data.packageName === 'string' ? data.packageName : '(tanpa nama paket)',
      amount,
      currency,
      status,
      gateway: typeof data.gateway === 'string' ? data.gateway : '',
      createdAt: typeof data.createdAt === 'string' ? data.createdAt : ''
    });
  });

  semua.sort((a, b) => b.createdAt.localeCompare(a.createdAt));

  return {
    totalSuksesPerMataUang,
    jumlahSukses,
    jumlahPending,
    jumlahGagal,
    jumlahDibatalkan,
    pesananTerbaru: semua.slice(0, 20)
  };
}
