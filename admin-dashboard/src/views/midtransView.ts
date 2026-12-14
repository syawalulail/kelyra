import { ambilPaymentSettings, simpanPaymentSettings } from '../payment';
import { ambilServerKeyMidtrans, simpanServerKeyMidtrans } from '../secrets';
import { paymentSettingsBawaan, type PaymentGatewaySettings } from '../types';
import { escapeHtml, pesanGalat, chk } from '../ui-helpers';

/**
 * Susulan 2026-09-03 — dipecah dari `paymentView.ts` (lihat doc comment
 * `aiView.ts` untuk alasan lengkap pemisahan). Seksi ini HANYA Midtrans +
 * saluran pembayaran. Field lain tetap di `PaymentGatewaySettings`/
 * `config/global` yang sama; "Simpan" di sini membaca ULANG seluruh setelan
 * lebih dulu supaya perubahan dari seksi lain tidak tertimpa.
 */

export async function renderMidtrans(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat setelan Midtrans...</div>`;
  try {
    const [s, serverKeyMidtrans] = await Promise.all([ambilPaymentSettings(), ambilServerKeyMidtrans()]);
    gambarForm(kontainer, s, serverKeyMidtrans);
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat setelan: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarForm(kontainer: HTMLElement, s: PaymentGatewaySettings, serverKeyMidtrans: string): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">Midtrans &amp; Saluran Pembayaran</h2>
      <button class="tombol-mini" id="btn-reset-midtrans" title="Isi ulang formulir ini dengan nilai bawaan -- belum tersimpan sampai Anda klik Simpan">Reset ke Bawaan</button>
    </div>

    <form id="form-midtrans">
      <div class="baris-checkbox">
        <label><input type="checkbox" name="midtransEnabled" ${chk(s.midtransEnabled)} /> Aktifkan Midtrans</label>
        <label><input type="checkbox" name="midtransIsProduction" ${chk(s.midtransIsProduction)} /> Mode Produksi (bukan sandbox)</label>
        <label><input type="checkbox" name="autoCreditSimulation" ${chk(s.autoCreditSimulation)} /> Simulasi kredit otomatis (sandbox)</label>
      </div>
      <div class="form-grid">
        <label><span class="label">Client Key (publik, aman ditampilkan)</span><input class="input" name="midtransClientKey" value="${escapeHtml(s.midtransClientKey)}" /></label>
        <label><span class="label">Merchant ID</span><input class="input" name="midtransMerchantId" value="${escapeHtml(s.midtransMerchantId)}" /></label>
      </div>
      <label class="blok-label"><span class="label">URL Webhook</span><input class="input" name="webhookUrl" value="${escapeHtml(s.webhookUrl)}" /></label>
      <div class="catatan" style="margin-top: 14px; border-color: var(--danger); background: rgba(224,138,123,0.1);">
        🔴 <strong>Server Key -- disimpan TERPISAH dari setelan di atas</strong>,
        di dokumen Firestore yang TIDAK publik (wajib login untuk baca).
        Tombol "Simpan" di bawah halaman ini <strong>TIDAK</strong>
        menyimpan field ini -- pakai tombol "Simpan Server Key" sendiri.
        <br /><br />
        ⚠️ Ini bukan brankas rahasia sungguhan: siapa pun yang punya akun
        terdaftar &amp; membuka DevTools bisa membacanya -- levelnya sama
        dengan risiko kunci tertanam di APK yang dibongkar, bukan lebih
        buruk, tapi juga bukan solusi akhir. Solusi yang benar-benar aman
        (kunci tidak pernah menyentuh perangkat pengguna) butuh Cloud
        Function pembuat transaksi di server, belum dibangun.
      </div>
      <div class="form-grid" style="margin-top: 10px;">
        <label>
          <span class="label">Server Key</span>
          <input class="input" type="password" id="input-server-key-midtrans" value="${escapeHtml(serverKeyMidtrans)}" placeholder="SB-Mid-server-... atau Mid-server-..." autocomplete="off" />
        </label>
      </div>
      <div id="galat-server-key"></div>
      <button type="button" class="tombol-mini" id="btn-simpan-server-key" style="margin-top: 8px;">Simpan Server Key</button>

      <div class="label-seksi" style="margin-top: 16px;">Dompet Digital</div>
      <div class="baris-checkbox baris-checkbox-grid">
        <label><input type="checkbox" name="enableQris" ${chk(s.enableQris)} /> QRIS</label>
        <label><input type="checkbox" name="enableGopay" ${chk(s.enableGopay)} /> GoPay</label>
        <label><input type="checkbox" name="enableShopeePay" ${chk(s.enableShopeePay)} /> ShopeePay</label>
        <label><input type="checkbox" name="enableDana" ${chk(s.enableDana)} /> DANA</label>
        <label><input type="checkbox" name="enableOvo" ${chk(s.enableOvo)} /> OVO</label>
        <label><input type="checkbox" name="enableLinkAja" ${chk(s.enableLinkAja)} /> LinkAja</label>
      </div>

      <div class="label-seksi" style="margin-top: 16px;">Virtual Account Bank</div>
      <div class="baris-checkbox baris-checkbox-grid">
        <label><input type="checkbox" name="enableBcaVa" ${chk(s.enableBcaVa)} /> BCA VA</label>
        <label><input type="checkbox" name="enableMandiriVa" ${chk(s.enableMandiriVa)} /> Mandiri VA</label>
        <label><input type="checkbox" name="enableBriVa" ${chk(s.enableBriVa)} /> BRI VA</label>
        <label><input type="checkbox" name="enableBniVa" ${chk(s.enableBniVa)} /> BNI VA</label>
        <label><input type="checkbox" name="enableCimbVa" ${chk(s.enableCimbVa)} /> CIMB VA</label>
      </div>

      <div class="label-seksi" style="margin-top: 16px;">Saluran Lain</div>
      <div class="baris-checkbox baris-checkbox-grid">
        <label><input type="checkbox" name="enableCreditCard" ${chk(s.enableCreditCard)} /> Kartu Kredit</label>
        <label><input type="checkbox" name="enableAlfamart" ${chk(s.enableAlfamart)} /> Alfamart</label>
        <label><input type="checkbox" name="enableIndomaret" ${chk(s.enableIndomaret)} /> Indomaret</label>
      </div>

      <div id="galat-form" style="margin-top: 16px;"></div>
      <div class="baris-tombol-form">
        <button type="submit" class="tombol" style="width: auto;">Simpan</button>
      </div>
    </form>
  `;

  document.querySelector<HTMLButtonElement>('#btn-reset-midtrans')!.addEventListener('click', () => {
    if (!confirm('Isi ulang formulir Midtrans ini dengan nilai bawaan? Belum tersimpan sampai Anda klik Simpan. Server Key TIDAK ikut direset (tersimpan terpisah).')) return;
    const d = paymentSettingsBawaan();
    gambarForm(kontainer, {
      ...s,
      midtransEnabled: d.midtransEnabled, midtransClientKey: d.midtransClientKey, midtransMerchantId: d.midtransMerchantId,
      midtransIsProduction: d.midtransIsProduction, autoCreditSimulation: d.autoCreditSimulation, webhookUrl: d.webhookUrl,
      enableQris: d.enableQris, enableGopay: d.enableGopay, enableShopeePay: d.enableShopeePay, enableDana: d.enableDana,
      enableOvo: d.enableOvo, enableLinkAja: d.enableLinkAja, enableBcaVa: d.enableBcaVa, enableMandiriVa: d.enableMandiriVa,
      enableBriVa: d.enableBriVa, enableBniVa: d.enableBniVa, enableCimbVa: d.enableCimbVa, enableCreditCard: d.enableCreditCard,
      enableAlfamart: d.enableAlfamart, enableIndomaret: d.enableIndomaret
    }, serverKeyMidtrans);
  });

  document.querySelector<HTMLButtonElement>('#btn-simpan-server-key')!.addEventListener('click', async () => {
    const input = kontainer.querySelector<HTMLInputElement>('#input-server-key-midtrans')!;
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-server-key')!;
    const tombol = kontainer.querySelector<HTMLButtonElement>('#btn-simpan-server-key')!;
    tombol.disabled = true;
    tombol.textContent = 'Menyimpan...';
    try {
      await simpanServerKeyMidtrans(input.value);
      kotakGalat.innerHTML = `<div class="catatan" style="color: var(--ok); border-color: transparent; margin-top: 8px;">✓ Server Key tersimpan.</div>`;
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
    } finally {
      tombol.disabled = false;
      tombol.textContent = 'Simpan Server Key';
    }
  });

  const form = kontainer.querySelector<HTMLFormElement>('#form-midtrans')!;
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
        midtransEnabled: cb('midtransEnabled'),
        midtransClientKey: str('midtransClientKey'),
        midtransMerchantId: str('midtransMerchantId'),
        midtransIsProduction: cb('midtransIsProduction'),
        autoCreditSimulation: cb('autoCreditSimulation'),
        webhookUrl: str('webhookUrl'),
        enableQris: cb('enableQris'),
        enableGopay: cb('enableGopay'),
        enableShopeePay: cb('enableShopeePay'),
        enableDana: cb('enableDana'),
        enableOvo: cb('enableOvo'),
        enableLinkAja: cb('enableLinkAja'),
        enableBcaVa: cb('enableBcaVa'),
        enableMandiriVa: cb('enableMandiriVa'),
        enableBriVa: cb('enableBriVa'),
        enableBniVa: cb('enableBniVa'),
        enableCimbVa: cb('enableCimbVa'),
        enableCreditCard: cb('enableCreditCard'),
        enableAlfamart: cb('enableAlfamart'),
        enableIndomaret: cb('enableIndomaret')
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
