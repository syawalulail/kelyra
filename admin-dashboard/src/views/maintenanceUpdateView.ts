import { ambilPaymentSettings, simpanPaymentSettings } from '../payment';
import { paymentSettingsBawaan, type PaymentGatewaySettings } from '../types';
import { escapeHtml, pesanGalat, chk } from '../ui-helpers';

/**
 * Susulan 2026-09-03 — dipecah dari `paymentView.ts` (lihat doc comment
 * `aiView.ts` untuk alasan lengkap pemisahan). Seksi ini Mode Pemeliharaan +
 * Pembaruan Aplikasi -- digabung karena keduanya sama-sama soal "kapan
 * pengguna boleh/tidak boleh memakai app".
 *
 * ⚠️ TEMUAN AUDIT (susulan sesi ini, "pastikan sistem update app dan
 * maintenance app bisa berjalan"), DIVERIFIKASI dari kode Android langsung:
 * - **Mode Pemeliharaan: SUNGGUHAN berfungsi.** `MainActivity.kt` genuinely
 *   memblokir SELURUH layar untuk pengguna non-admin selama
 *   `maintenanceModeEnabled = true` (admin tetap bisa masuk, lihat banner
 *   peringatan).
 * - **Pembaruan Aplikasi: DULU CUMA SETENGAH JADI, sekarang diperbaiki di
 *   sisi Android sebagai bagian dari susulan ini.** Sebelumnya
 *   `forceUpdateEnabled`/`minimumAppVersion` tersimpan tapi TIDAK PERNAH
 *   dibaca untuk memblokir apa pun -- app cuma menampilkan TOAST info
 *   "pembaruan tersedia" (itu pun cuma kalau admin menekan tombol cek
 *   manual, BUKAN otomatis saat app dibuka) dan `updateDownloadUrl`/
 *   `updateChangelog` tidak pernah ditampilkan sama sekali. Sekarang
 *   `MainActivity.kt` genuinely membandingkan versi & memblokir dengan
 *   layar penuh kalau `forceUpdateEnabled=true` DAN versi app di bawah
 *   `minimumAppVersion` -- lihat `UpdateRequiredScreen.kt`.
 */

export async function renderPemeliharaanUpdate(kontainer: HTMLElement): Promise<void> {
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
      <h2 class="judul-seksi">Pemeliharaan &amp; Pembaruan Aplikasi</h2>
      <button class="tombol-mini" id="btn-reset-maintenance" title="Isi ulang formulir ini dengan nilai bawaan -- belum tersimpan sampai Anda klik Simpan">Reset ke Bawaan</button>
    </div>

    <form id="form-maintenance">
      <div class="label-seksi" style="margin-top:0;">Mode Pemeliharaan</div>
      <div class="catatan" style="margin-top: 0;">
        ✓ Sungguhan memblokir seluruh app untuk pengguna biasa selagi aktif
        (admin tetap bisa masuk). Nyalakan HANYA saat benar-benar melakukan
        pemeliharaan -- pengguna biasa tidak bisa memakai app sama sekali.
      </div>
      <div class="baris-checkbox">
        <label><input type="checkbox" name="maintenanceModeEnabled" ${chk(s.maintenanceModeEnabled)} /> Aktifkan mode pemeliharaan (app ditutup sementara untuk pengguna)</label>
      </div>
      <label class="blok-label"><span class="label">Judul</span><input class="input" name="maintenanceTitle" value="${escapeHtml(s.maintenanceTitle)}" /></label>
      <label class="blok-label"><span class="label">Pesan</span><textarea class="input textarea" name="maintenanceMessage" rows="2">${escapeHtml(s.maintenanceMessage)}</textarea></label>
      <label class="blok-label"><span class="label">Estimasi Waktu Selesai</span><input class="input" name="maintenanceEstimatedTime" value="${escapeHtml(s.maintenanceEstimatedTime)}" /></label>

      <div class="label-seksi" style="margin-top: 20px;">Pembaruan Aplikasi</div>
      <div class="catatan" style="margin-top: 0;">
        <strong>Arti tiap kolom (diperbaiki di sesi ini supaya genuinely berfungsi):</strong><br />
        • <strong>Versi Saat Ini</strong> — versi APK yang Anda daftarkan di sini
        sebagai "versi resmi" (biasanya disamakan dengan versi rilis Play Store terbaru).<br />
        • <strong>Versi Terbaru di Server</strong> — versi yang Anda beri tahu ke app;
        kalau beda dari "Versi Saat Ini" di HP pengguna, app tahu ada pembaruan.<br />
        • <strong>Versi Minimum Didukung</strong> — versi PALING RENDAH yang masih
        boleh dipakai. Di bawah ini akan diblokir kalau "Paksa Perbarui" aktif.<br />
        • <strong>Paksa Perbarui</strong> — kalau aktif DAN versi app pengguna di bawah
        "Versi Minimum Didukung", app diblokir layar penuh sampai mereka memperbarui
        (tombol keluar/lanjut TIDAK tersedia, cuma tombol unduh).<br />
        • <strong>Catatan Pembaruan</strong> — teks changelog yang ditampilkan ke pengguna.<br />
        • <strong>URL Unduh</strong> — tautan yang dibuka saat pengguna menekan tombol unduh
        (isi dengan URL Play Store, atau APK langsung).
      </div>
      <div class="baris-checkbox">
        <label><input type="checkbox" name="autoCheckUpdateOnLaunch" ${chk(s.autoCheckUpdateOnLaunch)} /> Cek pembaruan otomatis saat dibuka</label>
        <label><input type="checkbox" name="forceUpdateEnabled" ${chk(s.forceUpdateEnabled)} /> Paksa perbarui (blokir app versi lama)</label>
      </div>
      <div class="form-grid">
        <label><span class="label">Versi Saat Ini</span><input class="input" name="appCurrentVersion" value="${escapeHtml(s.appCurrentVersion)}" /></label>
        <label><span class="label">Versi Terbaru di Server</span><input class="input" name="latestServerVersion" value="${escapeHtml(s.latestServerVersion)}" /></label>
        <label><span class="label">Versi Minimum Didukung</span><input class="input" name="minimumAppVersion" value="${escapeHtml(s.minimumAppVersion)}" /></label>
      </div>
      <label class="blok-label"><span class="label">Catatan Pembaruan</span><textarea class="input textarea" name="updateChangelog" rows="2">${escapeHtml(s.updateChangelog)}</textarea></label>
      <label class="blok-label"><span class="label">URL Unduh</span><input class="input" name="updateDownloadUrl" value="${escapeHtml(s.updateDownloadUrl)}" /></label>

      <div id="galat-form" style="margin-top: 16px;"></div>
      <div class="baris-tombol-form">
        <button type="submit" class="tombol" style="width: auto;">Simpan</button>
      </div>
    </form>
  `;

  document.querySelector<HTMLButtonElement>('#btn-reset-maintenance')!.addEventListener('click', () => {
    if (!confirm('Isi ulang formulir ini dengan nilai bawaan? Belum tersimpan sampai Anda klik Simpan.')) return;
    const d = paymentSettingsBawaan();
    gambarForm(kontainer, {
      ...s,
      maintenanceModeEnabled: d.maintenanceModeEnabled, maintenanceTitle: d.maintenanceTitle,
      maintenanceMessage: d.maintenanceMessage, maintenanceEstimatedTime: d.maintenanceEstimatedTime,
      autoCheckUpdateOnLaunch: d.autoCheckUpdateOnLaunch, appCurrentVersion: d.appCurrentVersion,
      latestServerVersion: d.latestServerVersion, minimumAppVersion: d.minimumAppVersion,
      forceUpdateEnabled: d.forceUpdateEnabled, updateChangelog: d.updateChangelog, updateDownloadUrl: d.updateDownloadUrl
    });
  });

  const form = kontainer.querySelector<HTMLFormElement>('#form-maintenance')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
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
        maintenanceModeEnabled: cb('maintenanceModeEnabled'),
        maintenanceTitle: str('maintenanceTitle'),
        maintenanceMessage: str('maintenanceMessage'),
        maintenanceEstimatedTime: str('maintenanceEstimatedTime'),
        autoCheckUpdateOnLaunch: cb('autoCheckUpdateOnLaunch'),
        appCurrentVersion: str('appCurrentVersion'),
        latestServerVersion: str('latestServerVersion'),
        minimumAppVersion: str('minimumAppVersion'),
        forceUpdateEnabled: cb('forceUpdateEnabled'),
        updateChangelog: str('updateChangelog'),
        updateDownloadUrl: str('updateDownloadUrl')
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
