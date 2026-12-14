import { ambilPaymentSettings, simpanPaymentSettings } from '../payment';
import { paymentSettingsBawaan, type PaymentGatewaySettings } from '../types';
import { escapeHtml, pesanGalat, chk } from '../ui-helpers';

/**
 * Susulan 2026-09-03 — dipecah dari `paymentView.ts` (lihat doc comment
 * `aiView.ts` untuk alasan lengkap pemisahan). Seksi ini menggabungkan tiga
 * bagian KECIL yang tersisa (Notifikasi, Media & CDN, Kepatuhan Play Store)
 * -- masing-masing terlalu kecil untuk jadi seksi sidebar sendiri, tapi
 * digabung di sini supaya tidak lagi bercampur dengan AI/Midtrans/Google.
 *
 * ⚠️ Diaudit (susulan sebelumnya, "cari bug dan error yg masih tersisa"):
 * SELURUH bagian Notifikasi & Media/CDN di bawah ini 100% tidak berpengaruh
 * -- TIDAK ADA kode kirim email/push/upload CDN sama sekali di app ini.
 * Field ini mengonfigurasi fitur yang BELUM DIBANGUN, bukan fitur yang
 * dibangun lalu terputus -- dibiarkan ada di formulir (bukan disembunyikan)
 * supaya siap dipakai begitu fitur aslinya dibangun, tapi diberi catatan
 * jujur di bawah supaya admin tidak salah kira sudah aktif.
 */

export async function renderLainnya(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat setelan...</div>`;
  try {
    const s = await ambilPaymentSettings();
    gambarForm(kontainer, s);
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat setelan: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarForm(kontainer: HTMLElement, s: PaymentGatewaySettings): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">Notifikasi, Media &amp; Kepatuhan</h2>
      <button class="tombol-mini" id="btn-reset-lainnya" title="Isi ulang formulir ini dengan nilai bawaan -- belum tersimpan sampai Anda klik Simpan">Reset ke Bawaan</button>
    </div>

    <form id="form-lainnya">
      <div class="label-seksi" style="margin-top:0;">Notifikasi Email &amp; Push</div>
      <div class="catatan" style="margin-top: 0;">
        ⚠️ Belum ada kode di app Android yang benar-benar mengirim email atau
        push notification -- mengaktifkan toggle di bawah TIDAK akan mengirim
        apa pun sampai fitur itu dibangun.
      </div>
      <div class="baris-checkbox">
        <label><input type="checkbox" name="enableEmailNotifications" ${chk(s.enableEmailNotifications)} /> Notifikasi Email</label>
        <label><input type="checkbox" name="enablePushNotifications" ${chk(s.enablePushNotifications)} /> Notifikasi Push</label>
      </div>
      <div class="form-grid">
        <label><span class="label">SMTP Host</span><input class="input" name="smtpHost" value="${escapeHtml(s.smtpHost)}" /></label>
        <label><span class="label">SMTP Port</span><input class="input" type="number" name="smtpPort" value="${s.smtpPort}" /></label>
        <label><span class="label">Email Pengirim</span><input class="input" name="smtpSenderEmail" value="${escapeHtml(s.smtpSenderEmail)}" /></label>
      </div>

      <div class="label-seksi" style="margin-top: 20px;">Media &amp; CDN</div>
      <div class="catatan" style="margin-top: 0;">
        ⚠️ Sama seperti di atas: belum ada kode upload CDN sungguhan di app
        ini. Field ini disiapkan untuk fitur masa depan.
      </div>
      <div class="form-grid">
        <label><span class="label">Endpoint CDN</span><input class="input" name="mediaCdnEndpoint" value="${escapeHtml(s.mediaCdnEndpoint)}" /></label>
        <label><span class="label">Maks Ukuran Unggah (MB)</span><input class="input" type="number" min="1" name="maxUploadSizeMb" value="${s.maxUploadSizeMb}" /></label>
      </div>

      <div class="label-seksi" style="margin-top: 20px;">Kepatuhan Play Store</div>
      <div class="catatan" style="margin-top: 0;">
        ℹ️ URL ini WAJIB benar-benar live (bisa diakses tanpa install app)
        sebelum didaftarkan ke Play Console → App Content → Data Deletion --
        Google memverifikasinya. Halaman contohnya sudah ada di
        <code>docs/web/account-deletion.html</code>, tapi URL final di sini harus
        alamat yang sungguhan sudah di-hosting (mis. Firebase Hosting).
      </div>
      <label class="blok-label" style="margin-top:0;"><span class="label">URL Halaman Hapus Akun</span><input class="input" name="accountDeletionWebUrl" value="${escapeHtml(s.accountDeletionWebUrl)}" /></label>

      <div id="galat-form" style="margin-top: 16px;"></div>
      <div class="baris-tombol-form">
        <button type="submit" class="tombol" style="width: auto;">Simpan</button>
      </div>
    </form>
  `;

  document.querySelector<HTMLButtonElement>('#btn-reset-lainnya')!.addEventListener('click', () => {
    if (!confirm('Isi ulang formulir ini dengan nilai bawaan? Belum tersimpan sampai Anda klik Simpan.')) return;
    const d = paymentSettingsBawaan();
    gambarForm(kontainer, {
      ...s,
      enableEmailNotifications: d.enableEmailNotifications, enablePushNotifications: d.enablePushNotifications,
      smtpHost: d.smtpHost, smtpPort: d.smtpPort, smtpSenderEmail: d.smtpSenderEmail,
      mediaCdnEndpoint: d.mediaCdnEndpoint, maxUploadSizeMb: d.maxUploadSizeMb,
      accountDeletionWebUrl: d.accountDeletionWebUrl
    });
  });

  const form = kontainer.querySelector<HTMLFormElement>('#form-lainnya')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const num = (nama: string, bawaan: number) => {
      const v = Number(fd.get(nama));
      return Number.isFinite(v) ? v : bawaan;
    };
    const str = (nama: string) => String(fd.get(nama) ?? '').trim();
    const cb = (nama: string) => fd.get(nama) === 'on';

    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-form')!;
    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      const terbaru = await ambilPaymentSettings();
      const hasil: PaymentGatewaySettings = {
        ...terbaru,
        enableEmailNotifications: cb('enableEmailNotifications'),
        enablePushNotifications: cb('enablePushNotifications'),
        smtpHost: str('smtpHost'),
        smtpPort: num('smtpPort', s.smtpPort),
        smtpSenderEmail: str('smtpSenderEmail'),
        mediaCdnEndpoint: str('mediaCdnEndpoint'),
        maxUploadSizeMb: num('maxUploadSizeMb', s.maxUploadSizeMb),
        accountDeletionWebUrl: str('accountDeletionWebUrl')
      };
      await simpanPaymentSettings(hasil);
      kotakGalat.innerHTML = `<div class="catatan" style="color: var(--ok); border-color: transparent;">✓ Setelan tersimpan.</div>`;
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
    } finally {
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan';
    }
  });
}
