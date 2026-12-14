/**
 * TAHAP XXVIII (FASE 96) — bentuk data yang dipakai lintas fase CRUD.
 * HARUS persis cocok field-demi-field dengan `data class Dukun` di
 * `app/src/main/java/com/example/kelyra/data/model/Models.kt` (Android) —
 * dokumen Firestore-nya dibaca BALIK oleh app Android lewat
 * `kotlinx.serialization`, jadi nama field, tipe, dan urutan JSON harus
 * tetap kompatibel. Kalau Android menambah/mengubah field di masa depan,
 * berkas ini WAJIB disunting berbarengan.
 */
export interface Dukun {
  dukunId: string;
  host: string;
  test: string;
  img: string;
  ring: string;
  costKind: string;
  costN: number;
  needsTarget: boolean;
  greet: string;
  ask: string;
  desc: string;
  gets: string[];
  active: boolean;
  sortOrder: number;
  title: string;
  energy: string;
  trait: string;
  motto: string;
  artifactName: string;
  artifactDesc: string;
  culture: string;
  cardSummary: string;
  notGets: string[];
  premiumTeaser: string;
}

/** Nilai bawaan persis meniru default parameter `data class Dukun` di Kotlin
 *  -- dipakai saat mengisi formulir "Tambah Tokoh Baru" pertama kali. */
export function dukunBaru(): Dukun {
  return {
    dukunId: '',
    host: '',
    test: '',
    img: '',
    ring: '#8B5CF6',
    costKind: 'tiket',
    costN: 1,
    needsTarget: false,
    greet: '',
    ask: '',
    desc: '',
    gets: [],
    active: true,
    sortOrder: 0,
    title: 'The Pattern Reader',
    energy: 'Tenang, hangat, penuh wibawa',
    trait: 'Bijak, sedikit nyinyir, tapi sangat peduli',
    motto: 'Setiap pola punya cerita, dan setiap cerita punya jalan.',
    artifactName: 'Roda Tiga Puluh Lima Hari',
    artifactDesc: 'Melihat lapisan waktu, energi hari, dan pola yang tersembunyi.',
    culture: 'Kasepuhan Jawa',
    cardSummary: '',
    notGets: [],
    premiumTeaser: ''
  };
}

/**
 * TAHAP XXVIII (FASE 97) — HARUS persis cocok dengan `data class
 * KnowledgeUnit` di `Models.kt` (Android), alasan sama seperti `Dukun` di
 * atas: dokumennya dibaca-balik lewat `kotlinx.serialization`.
 */
export interface KnowledgeUnit {
  unitId: string;
  tag: string;
  core: string;
  meta: string;
  ctxTags: string[];
  priority: number;
  active: boolean;
}

/**
 * TAHAP XXVIII (FASE 98) — HARUS persis cocok `data class
 * PaymentGatewaySettings` (Android, `Models.kt`). Dokumen TUNGGAL
 * `config/global`, bukan koleksi banyak dokumen seperti Dukun/Knowledge.
 *
 * ⚠️ **7 field kredensial (`geminiApiKey`, `deepseekApiKey`,
 * `googleClientSecret`, `midtransServerKey`, `smtpApiKey`, `fcmServerKey`,
 * `imageUploadApiKey`) SELALU string kosong lewat jalur ini** -- `config/
 * global` berstatus `allow read: if true` (PUBLIK, lihat
 * `docs/firestore.rules`), dan app Android sudah lama meredaksi
 * (mengosongkan) field-field ini SEBELUM menulis ke Firestore
 * (`redaksiKredensialUntukFirestore`, `KelyraRepository.kt`) supaya
 * kredensial pembayaran sungguhan tidak pernah bocor ke dokumen publik.
 * Dashboard web ini TIDAK punya penyimpanan lokal-per-perangkat seperti
 * Android (BuildConfig/securePrefs) -- satu-satunya penyimpanannya CUMA
 * Firestore -- jadi field-field ini TIDAK BISA diedit lewat JALUR INI
 * (mengedit lalu menyimpan lewat `simpanPaymentSettings()` hanya akan
 * diredaksi balik jadi kosong, bukan tersimpan). Lihat `payment.ts` untuk
 * penegakannya, `paymentView.ts` untuk catatan yang ditampilkan ke admin.
 *
 * ⚠️ **`midtransServerKey`, `geminiApiKey`, `deepseekApiKey` DIKECUALIKAN
 * dari "tidak bisa diedit sama sekali"** (`midtransServerKey` susulan
 * 2026-09-03 "tidak ada setting server key di admin"; `geminiApiKey`/
 * `deepseekApiKey` susulan berikutnya hari yang sama "tidak ada slot untuk
 * input deepseek API di jendela admin") -- ketiganya TETAP harus selalu
 * kosong lewat `config/global` (masih diredaksi di `FIELD_KREDENSIAL_TERKUNCI`
 * di bawah, publik tetap publik), TAPI sekarang punya jalur EDIT NYATA
 * terpisah lewat `secrets.ts` → dokumen `secrets/{midtrans,gemini,deepseek}`
 * (baca wajib login, tulis admin-saja -- BUKAN publik seperti `config/global`,
 * tapi juga BUKAN rahasia server-only sungguhan, lihat doc comment
 * `secrets.ts` untuk batasan keamanannya). 4 field lain TETAP tidak punya
 * jalur edit apa pun dari dashboard ini.
 */
export interface PaymentGatewaySettings {
  googleAuthEnabled: boolean;
  googleClientId: string;
  googleClientSecret: string;
  googleAndroidSha1Fingerprint: string;
  googleWelcomeTickets: number;
  googleAllowedDomains: string;
  googleRequireEmailVerification: boolean;

  geminiApiEnabled: boolean;
  geminiApiKey: string;
  geminiModel: string;
  geminiTemperature: number;
  geminiMaxOutputTokens: number;
  geminiSystemInstruction: string;
  geminiSafetyLevel: string;

  aiProviderAktif: string;
  deepseekApiEnabled: boolean;
  deepseekApiKey: string;
  deepseekModel: string;
  deepseekTemperature: number;
  deepseekMaxOutputTokens: number;

  midtransEnabled: boolean;
  midtransServerKey: string;
  midtransClientKey: string;
  midtransMerchantId: string;
  midtransIsProduction: boolean;
  autoCreditSimulation: boolean;
  webhookUrl: string;

  enableQris: boolean;
  enableGopay: boolean;
  enableShopeePay: boolean;
  enableDana: boolean;
  enableOvo: boolean;
  enableLinkAja: boolean;

  enableBcaVa: boolean;
  enableMandiriVa: boolean;
  enableBriVa: boolean;
  enableBniVa: boolean;
  enableCimbVa: boolean;

  enableCreditCard: boolean;
  enableAlfamart: boolean;
  enableIndomaret: boolean;

  googleBillingEnabled: boolean;
  googleBase64PublicKey: string;
  googleServiceAccountEmail: string;
  googleMerchantId: string;
  googleTestSandboxMode: boolean;
  googleProductMappings: Record<string, string>;
  requireServerVerification: boolean;

  smtpHost: string;
  smtpPort: number;
  smtpApiKey: string;
  smtpSenderEmail: string;
  fcmServerKey: string;
  enableEmailNotifications: boolean;
  enablePushNotifications: boolean;

  mediaCdnEndpoint: string;
  imageUploadApiKey: string;
  maxUploadSizeMb: number;

  maintenanceModeEnabled: boolean;
  maintenanceTitle: string;
  maintenanceMessage: string;
  maintenanceEstimatedTime: string;

  autoCheckUpdateOnLaunch: boolean;
  appCurrentVersion: string;
  latestServerVersion: string;
  minimumAppVersion: string;
  forceUpdateEnabled: boolean;
  updateChangelog: string;
  updateDownloadUrl: string;

  accountDeletionWebUrl: string;
}

/** 7 field kredensial yang TIDAK PERNAH boleh ditulis dari dashboard web --
 *  lihat doc comment `PaymentGatewaySettings` di atas. */
export const FIELD_KREDENSIAL_TERKUNCI: readonly (keyof PaymentGatewaySettings)[] = [
  'geminiApiKey',
  'deepseekApiKey',
  'googleClientSecret',
  'midtransServerKey',
  'smtpApiKey',
  'fcmServerKey',
  'imageUploadApiKey'
];

/** Dipakai kalau `config/global` belum pernah tersimpan sama sekali --
 *  nilai bawaan tidak nyalin default rahasia dummy Kotlin (sengaja kosong
 *  untuk 7 field terkunci, konsisten dengan bagaimanapun juga dokumen ini
 *  akan terlihat lewat jalur Firestore yang sudah diredaksi). */
export function paymentSettingsBawaan(): PaymentGatewaySettings {
  return {
    googleAuthEnabled: true,
    googleClientId: '',
    googleClientSecret: '',
    googleAndroidSha1Fingerprint: '',
    googleWelcomeTickets: 2,
    googleAllowedDomains: '*',
    googleRequireEmailVerification: true,

    geminiApiEnabled: true,
    geminiApiKey: '',
    geminiModel: 'gemini-2.5-flash',
    geminiTemperature: 0.75,
    // Susulan 2026-09-03 -- disamakan dengan geminiMaxOutputTokens di Models.kt
    // (dinaikkan dari 8192, lihat doc comment KonfigurasiMesin.BATAS_AMAN).
    geminiMaxOutputTokens: 65536,
    geminiSystemInstruction: '',
    geminiSafetyLevel: 'BLOCK_MEDIUM_AND_ABOVE',

    // Susulan 2026-09-03 -- disamakan dengan Models.kt: bawaan provider AI
    // sekarang "deepseek" (permintaan eksplisit pemilik), deepseekApiEnabled
    // WAJIB ikut true (kalau tidak, provider bawaan baru diam-diam tidak
    // pernah memanggil siapa pun -- lihat KonfigurasiMesin.deepseekAktif()).
    aiProviderAktif: 'deepseek',
    deepseekApiEnabled: true,
    deepseekApiKey: '',
    deepseekModel: 'deepseek-v4-flash',
    deepseekTemperature: 0.75,
    deepseekMaxOutputTokens: 65536,

    midtransEnabled: true,
    midtransServerKey: '',
    midtransClientKey: '',
    midtransMerchantId: '',
    midtransIsProduction: false,
    autoCreditSimulation: true,
    webhookUrl: '',

    enableQris: true,
    enableGopay: true,
    enableShopeePay: true,
    enableDana: true,
    enableOvo: true,
    enableLinkAja: true,

    enableBcaVa: true,
    enableMandiriVa: true,
    enableBriVa: true,
    enableBniVa: true,
    enableCimbVa: true,

    enableCreditCard: true,
    enableAlfamart: true,
    enableIndomaret: true,

    googleBillingEnabled: true,
    googleBase64PublicKey: '',
    googleServiceAccountEmail: '',
    googleMerchantId: '',
    googleTestSandboxMode: true,
    googleProductMappings: {},
    requireServerVerification: true,

    smtpHost: '',
    smtpPort: 587,
    smtpApiKey: '',
    smtpSenderEmail: '',
    fcmServerKey: '',
    enableEmailNotifications: true,
    enablePushNotifications: true,

    mediaCdnEndpoint: '',
    imageUploadApiKey: '',
    maxUploadSizeMb: 10,

    maintenanceModeEnabled: false,
    maintenanceTitle: '',
    maintenanceMessage: '',
    maintenanceEstimatedTime: '',

    autoCheckUpdateOnLaunch: true,
    appCurrentVersion: '',
    latestServerVersion: '',
    minimumAppVersion: '',
    forceUpdateEnabled: false,
    updateChangelog: '',
    updateDownloadUrl: '',

    accountDeletionWebUrl: ''
  };
}

/**
 * TAHAP XXVIII (FASE 99) — HARUS persis cocok `data class PackageDef`
 * (Android, `Models.kt`). ⚠️ Berbeda dari Dukun/Knowledge: app Android
 * SENDIRI tidak pernah punya editor admin untuk paket/misi (cuma
 * reset-ke-default, temuan FASE 77) -- dashboard web ini jadi tempat
 * PERTAMA fitur CRUD-nya benar-benar ada, cakupan formulir dirancang dari
 * model datanya langsung, bukan menyamai preseden yang sudah ada.
 */
export interface PackageDef {
  packageId: string;
  crystals: number;
  price: number;
  priceLabel: string;
  note: string;
  tag: string;
  currency: string;
  active: boolean;
  sortOrder: number;
  /**
   * Susulan 2026-09-04 — harga regional non-Indonesia. `price`/`priceLabel`/
   * `currency` TETAP jadi harga domestik (IDR); field ini MURNI TAMBAHAN, jadi
   * paket lama yang belum diisi (priceIntl=0, priceLabelIntl='') otomatis jatuh
   * balik ke harga domestik di app Android (lihat `RegionPricing.hargaRegional`
   * di Kotlin), tidak pernah tampil "$0" ke siapa pun.
   *
   * ⚠️ Field ini HANYA berlaku untuk jalur GOOGLE_PLAY — MIDTRANS (QRIS/VA/
   * e-wallet) cuma bisa memproses Rupiah, jadi selalu memakai harga domestik
   * apa pun region. Dan untuk GOOGLE_PLAY sendiri, ini cuma REFERENSI tampilan
   * di app sebelum masuk ke Play — harga yang BENAR-BENAR ditagihkan Google
   * datang dari harga produk yang sama di Play Console (yang sudah otomatis
   * melokalkan ke ~180 mata uang sendiri). Samakan `priceIntl` di sini dengan
   * harga produk yang sama di Play Console secara manual — dashboard ini TIDAK
   * BISA memaksa Play menagih persis nilai ini.
   */
  priceIntl: number;
  priceLabelIntl: string;
  currencyIntl: string;
}

export function paketBaru(): PackageDef {
  return {
    packageId: '',
    crystals: 5,
    price: 0,
    priceLabel: '',
    note: '',
    tag: '',
    currency: 'IDR',
    active: true,
    sortOrder: 0,
    priceIntl: 0,
    priceLabelIntl: '',
    currencyIntl: 'USD'
  };
}

/**
 * TAHAP XXVIII (FASE 99) — HARUS persis cocok `data class Mission`
 * (Android, `Models.kt`).
 *
 * ⚠️ **`completed` WAJIB selalu `false` di katalog bersama ini.** Android
 * sendiri memaksakan ini di DUA tempat (`attachMissionsListener` DAN
 * `semaiMissionsKeFirestoreJikaKosong`, `KelyraRepository.kt`) karena
 * `missions/{missionId}` adalah KATALOG BERSAMA lintas-pengguna --
 * `completed` per-pengguna sungguhan dihitung terpisah di app
 * (`refreshMissionsForUser`, gabungan katalog + status klaim lokal
 * `securePrefs`). Menyimpan `completed: true` di sini akan salah dibaca
 * app sebagai "SEMUA pengguna sudah menyelesaikan misi ini". Dashboard web
 * ini TIDAK menampilkan field `completed` di formulir sama sekali, dan
 * `missions.ts`'s `simpanMisi()` memaksa `false` di titik terakhir sebelum
 * menulis -- pola pertahanan-berlapis sama seperti kredensial di FASE 98.
 */
export interface Mission {
  missionId: string;
  title: string;
  titleId: string;
  desc: string;
  descId: string;
  rewardType: string;
  rewardAmount: number;
  cta: string;
  ctaId: string;
  iconBg: string;
  completed: boolean;
  sortOrder: number;
}

export function misiBaru(): Mission {
  return {
    missionId: '',
    title: '',
    titleId: '',
    desc: '',
    descId: '',
    rewardType: 'tiket',
    rewardAmount: 1,
    cta: 'Claim',
    ctaId: 'Ambil',
    iconBg: '#8B5CF6',
    completed: false,
    sortOrder: 0
  };
}

/**
 * TAHAP XXVIII (FASE 100) — HARUS persis cocok `data class PromoCode`
 * (Android, `Models.kt`). Dokumen kunci `promoCodes/{code}` (code
 * di-uppercase-kan, BUKAN `id` -- lihat `docs/firestore.rules` FASE 72
 * Jebakan #4: `allow get: if true` (baca satu kode publik, dipakai
 * validasi pengguna) tapi `allow list: if isAdmin()` (jelajahi SELURUH
 * koleksi cuma admin, cegah pengguna biasa mengenumerasi kode yang belum
 * diumumkan) -- artinya endpoint tak-terautentikasi TIDAK BISA dipakai
 * mengecek koleksi ini kosong/tidak seperti koleksi lain, beda dari
 * `dukuns`/`knowledge`/`missions`/`packages`.
 *
 * ⚠️ Android admin sendiri (`AdminScreen.kt`) cuma punya tambah+hapus untuk
 * koleksi ini, TIDAK ADA edit -- `code`/`expiryTimestamp`/`maxUses` tidak
 * pernah bisa diubah sesudah dibuat. Dashboard ini mengikuti itu (tidak
 * menambah kemampuan edit yang tidak ada presedennya), TAPI menambah
 * toggle aktif/nonaktif (field `active` sudah ada di model, menonaktifkan
 * tanpa menghapus riwayat pemakaian adalah operasi wajar & reversibel --
 * konsisten dengan pola Dukun/Package, bukan kemampuan baru yang berisiko).
 */
export interface PromoCode {
  id: string;
  code: string;
  discountPct: number;
  expiryTimestamp: number;
  maxUses: number;
  currentUses: number;
  active: boolean;
}

/**
 * TAHAP XXVIII (FASE 102) — koleksi BARU `broadcasts/{id}`, TIDAK ADA
 * `data class` Kotlin untuk disamai (`_notifications` Android murni
 * StateFlow lokal, diaudit FASE 94 "di luar cakupan TAHAP XXI-XXVII
 * manapun") -- bentuknya dirancang dari nol di sini, meniru bentuk
 * `NotificationItem` Android (`titleId`/`titleEn`/`bodyId`/`bodyEn`)
 * SEBAGAI KEBIASAAN yang sudah dikenal, bukan karena ada kontrak yang
 * mengikat. ⚠️ App Android BELUM PUNYA kode yang membaca koleksi ini --
 * lihat catatan besar di `views/broadcastStatsView.ts`.
 */
export interface Broadcast {
  id: string;
  titleId: string;
  titleEn: string;
  bodyId: string;
  bodyEn: string;
  createdAt: number;
  dikirimOleh: string;
}

/** 7 tokoh baku yang punya kode UI/prompt khusus tertanam di app Android
 *  (`Stage3HostResultViews.kt`, `buildSystemPromptForDukun`, dst.) --
 *  mengganti `dukunId` atau menghapusnya akan mematahkan tampilan hasil
 *  bacaan untuk tokoh itu di app, BUKAN cuma mengubah data. Dipakai untuk
 *  menampilkan peringatan ekstra sebelum admin menghapus/mengganti ID-nya. */
export const DUKUN_ID_BAKU: readonly string[] = [
  'cermin',
  'comblang',
  'sinyal',
  'tabib',
  'pimpinan',
  'saudagar',
  'empu'
];
