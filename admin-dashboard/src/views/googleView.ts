import { ambilPaymentSettings, simpanPaymentSettings } from '../payment';
import { paymentSettingsBawaan, type PaymentGatewaySettings } from '../types';
import { escapeHtml, pesanGalat, chk } from '../ui-helpers';

/**
 * Susulan 2026-09-03 — dipecah dari `paymentView.ts` (lihat doc comment
 * `aiView.ts` untuk alasan lengkap pemisahan). Seksi ini Google Sign-In +
 * Google Play Billing (termasuk pemetaan Paket -> Produk Play Store, yang
 * SUNGGUHAN dipakai sejak susulan sebelumnya di sesi ini -- lihat doc
 * comment `getSkuForPackage()` di `GooglePlayBillingManager.kt`).
 */

export async function renderGoogle(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat setelan Google...</div>`;
  try {
    const s = await ambilPaymentSettings();
    gambarForm(kontainer, s);
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat setelan: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function barisMappingHtml(k: string, v: string): string {
  return `
    <div class="baris-mapping">
      <input class="input mapping-key" placeholder="ID Paket (mis. pkg_starter)" value="${escapeHtml(k)}" />
      <input class="input mapping-value" placeholder="ID Produk Play Store" value="${escapeHtml(v)}" />
      <button type="button" class="tombol-mini tombol-mini-bahaya btn-hapus-mapping">Hapus</button>
    </div>
  `;
}

function wireBarisMapping(): void {
  document.querySelectorAll<HTMLButtonElement>('.btn-hapus-mapping').forEach((btn) => {
    btn.onclick = () => btn.closest('.baris-mapping')?.remove();
  });
}

function gambarForm(kontainer: HTMLElement, s: PaymentGatewaySettings): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">Google (Sign-In &amp; Play Billing)</h2>
      <button class="tombol-mini" id="btn-reset-google" title="Isi ulang formulir ini dengan nilai bawaan -- belum tersimpan sampai Anda klik Simpan">Reset ke Bawaan</button>
    </div>

    <form id="form-google">
      <div class="label-seksi" style="margin-top:0;">Google Masuk (OAuth)</div>
      <div class="baris-checkbox">
        <label><input type="checkbox" name="googleAuthEnabled" ${chk(s.googleAuthEnabled)} /> Aktifkan Google Sign-In</label>
        <label><input type="checkbox" name="googleRequireEmailVerification" ${chk(s.googleRequireEmailVerification)} /> Wajib verifikasi email</label>
      </div>
      <div class="form-grid">
        <label><span class="label">Client ID</span><input class="input" name="googleClientId" value="${escapeHtml(s.googleClientId)}" /></label>
        <label><span class="label">Tiket Selamat Datang</span><input class="input" type="number" min="0" name="googleWelcomeTickets" value="${s.googleWelcomeTickets}" /></label>
        <label><span class="label">Domain Diizinkan</span><input class="input" name="googleAllowedDomains" value="${escapeHtml(s.googleAllowedDomains)}" placeholder="* untuk semua" /></label>
        <label><span class="label">SHA-1 Fingerprint Android</span><input class="input" name="googleAndroidSha1Fingerprint" value="${escapeHtml(s.googleAndroidSha1Fingerprint)}" /></label>
      </div>
      <div class="catatan" style="margin-top: 10px;">
        ℹ️ Google Sign-In di app Android saat ini masih simulasi v1 (belum
        pakai kredensial OAuth sungguhan) -- field ini tersimpan tapi belum
        ada konsumen nyata di sisi Android. Lihat doc comment
        <code>googleAndroidSha1Fingerprint</code> di <code>Models.kt</code>.
      </div>

      <div class="label-seksi" style="margin-top: 20px;">Google Play Billing</div>
      <div class="baris-checkbox">
        <label><input type="checkbox" name="googleBillingEnabled" ${chk(s.googleBillingEnabled)} /> Aktifkan Google Play Billing</label>
        <label><input type="checkbox" name="googleTestSandboxMode" ${chk(s.googleTestSandboxMode)} /> Mode Sandbox Uji</label>
        <label><input type="checkbox" name="requireServerVerification" ${chk(s.requireServerVerification)} /> Wajib verifikasi server</label>
      </div>
      <div class="form-grid">
        <label><span class="label">Merchant ID</span><input class="input" name="googleMerchantId" value="${escapeHtml(s.googleMerchantId)}" /></label>
        <label><span class="label">Email Akun Layanan</span><input class="input" name="googleServiceAccountEmail" value="${escapeHtml(s.googleServiceAccountEmail)}" /></label>
      </div>
      <label class="blok-label"><span class="label">Kunci Lisensi Publik (Base64)</span><textarea class="input textarea" name="googleBase64PublicKey" rows="2">${escapeHtml(s.googleBase64PublicKey)}</textarea></label>

      <div class="label-seksi" style="margin-top: 16px;">Pemetaan Paket → Produk Play Store</div>
      <div class="catatan" style="margin-top: 0;">
        ✓ Pemetaan ini SUNGGUHAN dipakai saat pembelian Google Play Billing
        nyata (bukan mode Sandbox Uji) -- productId di sini MENANG atas 4
        paket bawaan kalau diisi. Paket baru yang belum dipetakan di sini
        akan jatuh ke SKU 50-kristal sampai diisi.
      </div>
      <div id="daftar-mapping">
        ${Object.entries(s.googleProductMappings).map(([k, v]) => barisMappingHtml(k, v)).join('')}
      </div>
      <button type="button" class="tombol-mini" id="btn-tambah-mapping" style="margin-top: 8px;">+ Tambah Pemetaan</button>

      <div id="galat-form" style="margin-top: 16px;"></div>
      <div class="baris-tombol-form">
        <button type="submit" class="tombol" style="width: auto;">Simpan</button>
      </div>
    </form>
  `;

  document.querySelector<HTMLButtonElement>('#btn-reset-google')!.addEventListener('click', () => {
    if (!confirm('Isi ulang formulir Google ini dengan nilai bawaan? Belum tersimpan sampai Anda klik Simpan.')) return;
    const d = paymentSettingsBawaan();
    gambarForm(kontainer, {
      ...s,
      googleAuthEnabled: d.googleAuthEnabled, googleClientId: d.googleClientId, googleWelcomeTickets: d.googleWelcomeTickets,
      googleAllowedDomains: d.googleAllowedDomains, googleAndroidSha1Fingerprint: d.googleAndroidSha1Fingerprint,
      googleRequireEmailVerification: d.googleRequireEmailVerification, googleBillingEnabled: d.googleBillingEnabled,
      googleTestSandboxMode: d.googleTestSandboxMode, requireServerVerification: d.requireServerVerification,
      googleMerchantId: d.googleMerchantId, googleServiceAccountEmail: d.googleServiceAccountEmail,
      googleBase64PublicKey: d.googleBase64PublicKey, googleProductMappings: d.googleProductMappings
    });
  });

  document.querySelector<HTMLButtonElement>('#btn-tambah-mapping')!.addEventListener('click', () => {
    document.querySelector('#daftar-mapping')!.insertAdjacentHTML('beforeend', barisMappingHtml('', ''));
    wireBarisMapping();
  });
  wireBarisMapping();

  const form = kontainer.querySelector<HTMLFormElement>('#form-google')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const num = (nama: string, bawaan: number) => {
      const v = Number(fd.get(nama));
      return Number.isFinite(v) ? v : bawaan;
    };
    const str = (nama: string) => String(fd.get(nama) ?? '').trim();
    const cb = (nama: string) => fd.get(nama) === 'on';

    const mapping: Record<string, string> = {};
    kontainer.querySelectorAll<HTMLElement>('.baris-mapping').forEach((baris) => {
      const k = baris.querySelector<HTMLInputElement>('.mapping-key')!.value.trim();
      const v = baris.querySelector<HTMLInputElement>('.mapping-value')!.value.trim();
      if (k) mapping[k] = v;
    });

    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-form')!;
    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      const terbaru = await ambilPaymentSettings();
      const hasil: PaymentGatewaySettings = {
        ...terbaru,
        googleAuthEnabled: cb('googleAuthEnabled'),
        googleClientId: str('googleClientId'),
        googleAndroidSha1Fingerprint: str('googleAndroidSha1Fingerprint'),
        googleWelcomeTickets: num('googleWelcomeTickets', s.googleWelcomeTickets),
        googleAllowedDomains: str('googleAllowedDomains'),
        googleRequireEmailVerification: cb('googleRequireEmailVerification'),
        googleBillingEnabled: cb('googleBillingEnabled'),
        googleBase64PublicKey: str('googleBase64PublicKey'),
        googleServiceAccountEmail: str('googleServiceAccountEmail'),
        googleMerchantId: str('googleMerchantId'),
        googleTestSandboxMode: cb('googleTestSandboxMode'),
        googleProductMappings: mapping,
        requireServerVerification: cb('requireServerVerification')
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
