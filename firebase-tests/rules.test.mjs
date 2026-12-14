// TAHAP XXII (FASE 72, docs/RENCANA_BACKEND_UTAMA.md) — pengujian NYATA aturan
// keamanan Firestore lewat Firebase Emulator Suite (bukan cuma dibaca ulang
// teksnya). Dijalankan lewat:
//   npx firebase-tools emulators:exec --only firestore "node rules.test.mjs"
// (dari dalam folder firebase-tests/). Skrip sekali-pakai gaya proyek ini
// (pola sama seperti Zzz*.kt di sisi Kotlin) -- assert manual + exit code,
// bukan framework tes penuh (Jest/Mocha) supaya tidak menambah dependensi
// permanen untuk sesuatu yang dijalankan sesekali saat aturan berubah.

import {
  initializeTestEnvironment,
  assertSucceeds,
  assertFails
} from '@firebase/rules-unit-testing';
import { readFileSync } from 'fs';
import {
  doc, getDoc, setDoc, updateDoc, deleteDoc, collection, getDocs, collectionGroup, query, where
} from 'firebase/firestore';

let gagal = 0;
let total = 0;

async function uji(nama, fn) {
  total++;
  try {
    await fn();
    console.log(`  OK   ${nama}`);
  } catch (e) {
    gagal++;
    console.log(`  GAGAL ${nama}`);
    console.log(`         ${e.message}`);
  }
}

const testEnv = await initializeTestEnvironment({
  projectId: 'kelyra-rules-test',
  firestore: {
    rules: readFileSync('../docs/firestore.rules', 'utf8')
  }
});

// --- Seed: satu admin, dua user biasa, lewat konteks yang melewati rules
// (persis situasi bootstrap admin pertama nyata -- Firebase Console/Admin SDK). ---
await testEnv.withSecurityRulesDisabled(async (ctx) => {
  const db = ctx.firestore();
  await setDoc(doc(db, 'users/admin_uid'), { name: 'Admin', role: 'admin', tickets: 0, crystals: 0 });
  await setDoc(doc(db, 'users/user_a_uid'), { name: 'User A', role: 'user', tickets: 2, crystals: 0 });
  await setDoc(doc(db, 'users/user_b_uid'), { name: 'User B', role: 'user', tickets: 2, crystals: 0 });
  await setDoc(doc(db, 'promoCodes/RAHASIA10'), { discountPct: 10, active: true });
});

const admin = testEnv.authenticatedContext('admin_uid').firestore();
const userA = testEnv.authenticatedContext('user_a_uid').firestore();
const userB = testEnv.authenticatedContext('user_b_uid').firestore();
const tamu = testEnv.unauthenticatedContext().firestore();

// TAHAP XXVIII (FASE 95 susulan) -- diverifikasi sebelum menganggap
// AuthRepository.register() (Android) DAN dashboard admin.daftar() (Web)
// benar-benar berfungsi: SEMUA tes "user biasa menulis dokumennya sendiri"
// di bawah selama ini cuma menguji UPDATE pada dokumen yang SUDAH di-seed
// (withSecurityRulesDisabled di atas) -- belum pernah menguji CREATE
// pertama kali seperti yang SUNGGUH terjadi saat pendaftaran akun baru.
// `pengguna_baru_uid` SENGAJA TIDAK diseed -- dokumennya belum ada sama
// sekali sampai baris tes ini sendiri yang membuatnya, persis meniru
// urutan nyata createUserWithEmailAndPassword() lalu setDoc() pertama kali.
console.log('\n=== FASE 95 susulan -- pendaftaran akun BARU (create pertama kali, bukan update) ===');
const penggunaBaru = testEnv.authenticatedContext('pengguna_baru_uid').firestore();
await uji('pengguna BARU (belum punya dokumen sama sekali) BOLEH membuat profil dirinya sendiri, role="user"', async () => {
  await assertSucceeds(setDoc(doc(penggunaBaru, 'users/pengguna_baru_uid'), {
    email: 'baru@contoh.test', name: 'Baru', role: 'user', tickets: 2, crystals: 0, language: 'id'
  }));
});
await uji('pengguna BARU DILARANG langsung membuat profil dirinya sendiri dengan role="admin"', async () => {
  const penggunaBaru2 = testEnv.authenticatedContext('pengguna_baru2_uid').firestore();
  await assertFails(setDoc(doc(penggunaBaru2, 'users/pengguna_baru2_uid'), {
    email: 'baru2@contoh.test', name: 'Baru2', role: 'admin', tickets: 2, crystals: 0, language: 'id'
  }));
});

console.log('\n=== FASE 72 Jebakan #1 -- admin lintas-user ===');
await uji('admin BOLEH baca dokumen user lain', async () => {
  await assertSucceeds(getDoc(doc(admin, 'users/user_a_uid')));
});
await uji('admin BOLEH tulis dokumen user lain (kredit saldo)', async () => {
  await assertSucceeds(updateDoc(doc(admin, 'users/user_a_uid'), { tickets: 99 }));
});
await uji('user biasa DILARANG baca dokumen user lain', async () => {
  await assertFails(getDoc(doc(userA, 'users/user_b_uid')));
});
await uji('user biasa DILARANG tulis dokumen user lain', async () => {
  await assertFails(updateDoc(doc(userA, 'users/user_b_uid'), { tickets: 999 }));
});

console.log('\n=== FASE 72 Jebakan #2 -- larangan promosi-diri ===');
await uji('user biasa DILARANG mengubah role dirinya sendiri jadi admin', async () => {
  await assertFails(updateDoc(doc(userA, 'users/user_a_uid'), { role: 'admin' }));
});
await uji('user biasa BOLEH mengubah field lain miliknya sendiri (bukan role)', async () => {
  await assertSucceeds(updateDoc(doc(userA, 'users/user_a_uid'), { language: 'en' }));
});
await uji('admin BOLEH mengubah role user lain', async () => {
  await assertSucceeds(updateDoc(doc(admin, 'users/user_b_uid'), { role: 'admin' }));
});

console.log('\n=== FASE 72 Jebakan #4 -- promoCodes get vs list ===');
await uji('siapa pun (bahkan tamu) BOLEH get satu kode yang sudah diketahui', async () => {
  await assertSucceeds(getDoc(doc(tamu, 'promoCodes/RAHASIA10')));
});
await uji('user biasa DILARANG list seluruh koleksi promoCodes', async () => {
  await assertFails(getDocs(collection(userA, 'promoCodes')));
});
await uji('admin BOLEH list seluruh koleksi promoCodes', async () => {
  await assertSucceeds(getDocs(collection(admin, 'promoCodes')));
});

console.log('\n=== TAHAP XXV -- cache AI wajib login (celah yang diperbaiki) ===');
await uji('tamu (tanpa login) DILARANG menulis ke data_sekunder_cache', async () => {
  await assertFails(setDoc(doc(tamu, 'data_sekunder_cache/2000-01-01'), {
    dataSekunderJson: '{}', versiPrompt: 1, dibuatPada: new Date()
  }));
});
await uji('user yang sudah login BOLEH menulis ke data_sekunder_cache (bentuk benar)', async () => {
  await assertSucceeds(setDoc(doc(userA, 'data_sekunder_cache/2000-01-01'), {
    dataSekunderJson: '{}', versiPrompt: 1, dibuatPada: new Date()
  }));
});
await uji('siapa pun (bahkan tamu) BOLEH membaca cache', async () => {
  await assertSucceeds(getDoc(doc(tamu, 'data_sekunder_cache/2000-01-01')));
});
await uji('tulis ke cache dengan bentuk SALAH tetap ditolak walau sudah login', async () => {
  await assertFails(setDoc(doc(userA, 'data_sekunder_cache/2000-01-02'), {
    field_liar: 'sampah'
  }));
});

console.log('\n=== FASE 74-78 -- setelan/katalog: baca publik, tulis admin saja ===');
await uji('siapa pun (tamu) BOLEH baca config/global', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'config/global'), { aiProviderAktif: 'gemini' });
  });
  await assertSucceeds(getDoc(doc(tamu, 'config/global')));
});
await uji('user biasa DILARANG menulis config/global', async () => {
  await assertFails(setDoc(doc(userA, 'config/global'), { aiProviderAktif: 'deepseek' }));
});
await uji('admin BOLEH menulis config/global', async () => {
  await assertSucceeds(setDoc(doc(admin, 'config/global'), { aiProviderAktif: 'deepseek' }));
});

console.log('\n=== FASE 73 -- hapus akun perlu bisa membersihkan paymentOrders sendiri ===');
await uji('setup: user A punya satu paymentOrder lama', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'users/user_a_uid/paymentOrders/order1'), {
      status: 'SUCCESS'
    });
  });
});
await uji('pemilik BOLEH menghapus paymentOrder miliknya sendiri (pembersihan saat hapus akun)', async () => {
  await assertSucceeds(deleteDoc(doc(userA, 'users/user_a_uid/paymentOrders/order1')));
});
await uji('user lain DILARANG menghapus paymentOrder milik orang lain', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'users/user_a_uid/paymentOrders/order2'), {
      status: 'SUCCESS'
    });
  });
  await assertFails(deleteDoc(doc(userB, 'users/user_a_uid/paymentOrders/order2')));
});

// FASE 93 -- draf sebelumnya cuma menguji POLA baca-publik/tulis-admin lewat
// config/global (FASE 74-78 di atas); dukuns/knowledge/missions/packages
// memakai fungsi isAdmin() & bentuk aturan yang SAMA PERSIS, tapi "Selesai
// bila" FASE 93 eksplisit minta tiap koleksi dicoba LANGSUNG, bukan
// disimpulkan dari kemiripan pola -- jadi diuji sungguhan satu per satu di
// bawah, bukan diasumsikan otomatis benar karena config/global sudah lolos.
console.log('\n=== FASE 93 -- pola baca-publik/tulis-admin dicoba LANGSUNG di tiap koleksi, bukan disimpulkan ===');
for (const koleksi of ['dukuns', 'knowledge', 'missions', 'packages']) {
  await uji(`siapa pun (tamu) BOLEH baca ${koleksi}/uji1`, async () => {
    await testEnv.withSecurityRulesDisabled(async (ctx) => {
      await setDoc(doc(ctx.firestore(), `${koleksi}/uji1`), { json: '{}' });
    });
    await assertSucceeds(getDoc(doc(tamu, `${koleksi}/uji1`)));
  });
  await uji(`user biasa DILARANG menulis ${koleksi}/uji1`, async () => {
    await assertFails(setDoc(doc(userA, `${koleksi}/uji1`), { json: '{"diubah":true}' }));
  });
  await uji(`admin BOLEH menulis ${koleksi}/uji1`, async () => {
    await assertSucceeds(setDoc(doc(admin, `${koleksi}/uji1`), { json: '{"diubah":true}' }));
  });
}

console.log('\n=== FASE 93 -- subkoleksi per-pengguna (consultations, chatMessages): pemilik saja, dicoba langsung ===');
for (const sub of ['consultations', 'chatMessages']) {
  await uji(`pemilik BOLEH menulis users/user_a_uid/${sub}/uji1 miliknya sendiri`, async () => {
    await assertSucceeds(setDoc(doc(userA, `users/user_a_uid/${sub}/uji1`), { json: '{}' }));
  });
  await uji(`pemilik BOLEH membaca balik ${sub} miliknya sendiri`, async () => {
    await assertSucceeds(getDoc(doc(userA, `users/user_a_uid/${sub}/uji1`)));
  });
  await uji(`user lain DILARANG membaca ${sub} milik user_a`, async () => {
    await assertFails(getDoc(doc(userB, `users/user_a_uid/${sub}/uji1`)));
  });
  await uji(`user lain DILARANG menulis ${sub} milik user_a`, async () => {
    await assertFails(setDoc(doc(userB, `users/user_a_uid/${sub}/uji1`), { json: '{"disusupi":true}' }));
  });
  await uji(`tamu (tanpa login) DILARANG membaca ${sub} siapa pun`, async () => {
    await assertFails(getDoc(doc(tamu, `users/user_a_uid/${sub}/uji1`)));
  });
}

// FASE 102 susulan (TAHAP XXVIII) -- verifikasi NYATA (bukan diasumsikan dari
// kemiripan pola) bahwa penambahan `|| isAdmin()` di `paymentOrders`'s
// `allow read` benar-benar membuka baca ADMIN lintas-pengguna, DAN bahwa
// pola query SUNGGUHAN yang akan dipakai dashboard (`collectionGroup`)
// benar-benar bisa dievaluasi rules-nya -- bukan cuma `getDoc` satu dokumen.
console.log('\n=== FASE 102 susulan -- admin baca paymentOrders lintas-pengguna (statistik pendapatan) ===');
// ⚠️ SENGAJA memakai konteks 'user_c_uid' yang BARU/belum pernah disentuh
// tes lain -- ditemukan lewat kegagalan nyata bahwa 'user_b_uid' sudah
// dipromosikan jadi admin oleh tes FASE 72 Jebakan #1 di atas (baris ~102,
// tidak pernah dikembalikan) dan TETAP admin sepanjang sisa file ini.
// Memakai userB di sini akan diam-diam menguji perilaku ADMIN, bukan
// pengguna biasa -- persis jebakan yang bikin tes pertama versi ini lolos
// palsu. Pelajaran: jangan asumsikan peran user tetap seperti nilai seed
// awal kalau ada tes LAIN sebelumnya yang bisa saja mengubahnya.
await testEnv.withSecurityRulesDisabled(async (ctx) => {
  const db = ctx.firestore();
  await setDoc(doc(db, 'users/user_c_uid'), { name: 'User C', role: 'user', tickets: 2, crystals: 0 });
  await setDoc(doc(db, 'users/user_a_uid/paymentOrders/orderA1'), { status: 'SUCCESS', amount: 50000 });
  await setDoc(doc(db, 'users/user_b_uid/paymentOrders/orderB1'), { status: 'SUCCESS', amount: 75000 });
});
const userC = testEnv.authenticatedContext('user_c_uid').firestore();
await uji('admin BOLEH getDoc satu paymentOrder milik user LAIN', async () => {
  await assertSucceeds(getDoc(doc(admin, 'users/user_a_uid/paymentOrders/orderA1')));
});
await uji('user biasa (peran belum pernah disentuh tes lain) DILARANG getDoc paymentOrder milik user lain', async () => {
  await assertFails(getDoc(doc(userC, 'users/user_a_uid/paymentOrders/orderA1')));
});
await uji('admin BOLEH collectionGroup("paymentOrders") lintas SEMUA pengguna (pola nyata dashboard statistik)', async () => {
  const hasil = await assertSucceeds(getDocs(query(collectionGroup(admin, 'paymentOrders'))));
  if (hasil.size < 2) throw new Error(`Diharapkan >= 2 dokumen lintas-pengguna, dapat ${hasil.size}`);
});
await uji('user biasa DILARANG collectionGroup("paymentOrders") sama sekali (blok wildcard cuma untuk admin)', async () => {
  await assertFails(getDocs(query(collectionGroup(userC, 'paymentOrders'))));
});

console.log('\n=== FASE 102 susulan -- koleksi broadcasts (baru): baca publik, tulis admin-saja ===');
await uji('siapa pun (tamu) BOLEH baca broadcasts/uji1', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'broadcasts/uji1'), { json: '{}' });
  });
  await assertSucceeds(getDoc(doc(tamu, 'broadcasts/uji1')));
});
await uji('user biasa DILARANG menulis broadcasts/uji1', async () => {
  await assertFails(setDoc(doc(userA, 'broadcasts/uji1'), { json: '{"disusupi":true}' }));
});
await uji('admin BOLEH menulis broadcasts/uji1', async () => {
  await assertSucceeds(setDoc(doc(admin, 'broadcasts/uji1'), { json: '{"pesan":"tes"}' }));
});

// FASE 103 -- audit keamanan akhir TAHAP XXVIII: konfirmasi NYATA (bukan
// diasumsikan dari UI dashboard yang mengecek peran di klien) bahwa
// pengguna non-admin yang tahu URL dashboard & membuka console browser
// TETAP tertahan aturan Firestore kalau mencoba memanggil fungsi
// `cariPengguna()`-nya langsung (query `where('email','==', ...)` pada
// koleksi `users`) melewati UI sama sekali.
console.log('\n=== FASE 103 -- audit akhir: non-admin dicoba LANGSUNG memanggil pola query dashboard, bukan diasumsikan aman dari cek peran di klien ===');
await uji('user biasa DILARANG query("users", where email==...) -- pola cariPengguna() dashboard, dicoba lewati UI', async () => {
  await assertFails(getDocs(query(collection(userC, 'users'), where('email', '==', 'user_a@contoh.test'))));
});
await uji('admin BOLEH query("users", where email==...) -- jalur sungguhan dashboard', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'users/user_a_uid'), { name: 'User A', role: 'user', tickets: 2, crystals: 0, email: 'user_a@contoh.test' });
  });
  const hasil = await assertSucceeds(getDocs(query(collection(admin, 'users'), where('email', '==', 'user_a@contoh.test'))));
  if (hasil.size < 1) throw new Error('Admin seharusnya menemukan dokumen user_a lewat query email');
});
await uji('tamu (tanpa login sama sekali) DILARANG query("users", ...) -- percobaan paling dasar lewat DevTools tanpa akun apa pun', async () => {
  await assertFails(getDocs(query(collection(tamu, 'users'), where('email', '==', 'user_a@contoh.test'))));
});

// FASE 103 susulan (2026-09-03) -- koleksi BARU `secrets/{doc}` (Server Key
// Midtrans, permintaan "tidak ada setting server key di admin, analisa dan
// kerjakan"). Baca WAJIB login (checkout dilakukan pengguna biasa, bukan
// cuma admin) tapi BUKAN publik, tulis admin-saja -- diuji ketiganya.
console.log('\n=== FASE 103 susulan -- koleksi secrets (Server Key Midtrans): baca wajib-login, tulis admin-saja, BUKAN publik ===');
await uji('tamu (tanpa login) DILARANG baca secrets/midtrans', async () => {
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await setDoc(doc(ctx.firestore(), 'secrets/midtrans'), { serverKey: 'Mid-server-rahasia' });
  });
  await assertFails(getDoc(doc(tamu, 'secrets/midtrans')));
});
await uji('pengguna biasa (login, bukan admin) BOLEH baca secrets/midtrans -- checkout perlu ini', async () => {
  await assertSucceeds(getDoc(doc(userC, 'secrets/midtrans')));
});
await uji('pengguna biasa DILARANG menulis secrets/midtrans', async () => {
  await assertFails(setDoc(doc(userC, 'secrets/midtrans'), { serverKey: 'disusupi' }));
});
await uji('admin BOLEH menulis secrets/midtrans', async () => {
  await assertSucceeds(setDoc(doc(admin, 'secrets/midtrans'), { serverKey: 'Mid-server-baru' }));
});

console.log(`\n${total - gagal}/${total} tes lolos.`);
await testEnv.cleanup();
process.exit(gagal > 0 ? 1 : 0);
