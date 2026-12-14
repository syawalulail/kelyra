// TAHAP XXVIII (FASE 94, docs/RENCANA_BACKEND_UTAMA.md) — konfigurasi Firebase
// Web SDK untuk dashboard admin. SELURUH nilai di bawah NYATA -- disalin
// langsung dari Firebase Console setelah app Web "Kelyra Admin Dashboard"
// didaftarkan (2026-09-02), bukan lagi placeholder.
//
// Catatan: `apiKey` di sini BEDA dari punya app Android
// (`google-services.json`) -- Firebase menerbitkan kunci terpisah per app
// yang didaftarkan (bukan cuma per proyek seperti dugaan awal FASE 94),
// keduanya sama-sama valid untuk proyek `kelyra-6b434` yang sama.
// `measurementId` (Google Analytics) ikut tercatat karena dicentang saat
// pendaftaran -- BELUM dipakai kode apa pun di sini (`firebase/analytics`
// tidak diinisialisasi), disimpan saja supaya tidak hilang kalau nanti perlu.
export const firebaseConfig = {
  apiKey: 'AIzaSyAgyJbGE2KgK29BOR5QeygkGrVDzRKQJKU',
  authDomain: 'kelyra-6b434.firebaseapp.com',
  projectId: 'kelyra-6b434',
  storageBucket: 'kelyra-6b434.firebasestorage.app',
  messagingSenderId: '273107913416',
  appId: '1:273107913416:web:fa5524262e36c0c68cf3fd',
  measurementId: 'G-0RCZXDKQCR'
};
