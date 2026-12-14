import { ambilPaymentSettings, simpanPaymentSettings } from '../payment';
import { ambilApiKeyGemini, simpanApiKeyGemini, ambilApiKeyDeepSeek, simpanApiKeyDeepSeek } from '../secrets';
import { paymentSettingsBawaan, type PaymentGatewaySettings } from '../types';
import { escapeHtml, pesanGalat, chk, opt } from '../ui-helpers';

/**
 * Susulan 2026-09-03 — dipecah dari `paymentView.ts` (dulu "Setelan Payment
 * Gateway" satu halaman raksasa mencampur AI+Midtrans+Google+dll) atas
 * permintaan eksplisit pemilik proyek: "pisahkan semua settingan, AI dan
 * Payment dll jangan di satu page." Seksi ini HANYA menangani Gemini &
 * DeepSeek — field lain (Midtrans, Google, dll.) tetap di
 * `config/global`/`PaymentGatewaySettings` yang sama (SATU dokumen Firestore
 * dipakai bersama semua seksi setelan), tapi formulir & tombol simpannya
 * sekarang terpisah per topik.
 *
 * "Simpan" di sini menyimpan SELURUH `PaymentGatewaySettings` (bukan cuma
 * field AI) supaya field milik seksi LAIN yang sedang tidak dibuka tidak
 * ikut hilang — dibaca lagi lewat `ambilPaymentSettings()` tiap render,
 * lalu hanya field AI yang ditimpa dari formulir sebelum ditulis balik.
 *
 * Kunci API Gemini/DeepSeek TETAP di dokumen terpisah `secrets/{gemini,deepseek}`
 * (bukan `config/global`) — lihat doc comment `secrets.ts` untuk batasan
 * keamanannya (bukan brankas rahasia sungguhan, level risiko setara kunci di
 * APK yang dibongkar).
 */

function pesanGalatFn(e: unknown): string {
  return pesanGalat(e);
}

export async function renderMesinAi(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat setelan AI...</div>`;
  try {
    const [s, apiKeyGemini, apiKeyDeepSeek] = await Promise.all([
      ambilPaymentSettings(), ambilApiKeyGemini(), ambilApiKeyDeepSeek()
    ]);
    gambarForm(kontainer, s, apiKeyGemini, apiKeyDeepSeek);
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat setelan: ${escapeHtml(pesanGalatFn(e))}</div>`;
  }
}

function gambarForm(kontainer: HTMLElement, s: PaymentGatewaySettings, apiKeyGemini: string, apiKeyDeepSeek: string): void {
  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">Mesin AI (Gemini &amp; DeepSeek)</h2>
      <button class="tombol-mini" id="btn-reset-ai" title="Isi ulang formulir ini dengan nilai bawaan -- belum tersimpan sampai Anda klik Simpan">Reset ke Bawaan</button>
    </div>

    <form id="form-ai">
      <label class="blok-label" style="margin-top:0;">
        <span class="label">Penyedia AI Aktif</span>
        <select class="input" name="aiProviderAktif">
          ${opt(s.aiProviderAktif, 'gemini', 'Gemini')}
          ${opt(s.aiProviderAktif, 'deepseek', 'DeepSeek')}
        </select>
      </label>

      <div class="catatan" style="margin-top: 10px; border-color: var(--danger); background: rgba(224,138,123,0.1);">
        🔴 <strong>Kedua Kunci API di bawah -- disimpan TERPISAH</strong> dari
        setelan di atas, di dokumen Firestore yang TIDAK publik (wajib login
        untuk baca). Tombol "Simpan" di bawah halaman ini <strong>TIDAK</strong>
        menyimpan field ini -- pakai tombol "Simpan Kunci" masing-masing. Sebelum
        diisi lewat sini, app tetap memakai kunci bawaan dari BuildConfig (env var
        saat build) -- mengisi di sini MENIMPANYA tanpa perlu rebuild APK.
        <br /><br />
        ⚠️ Bukan brankas rahasia sungguhan: siapa pun yang punya akun terdaftar
        &amp; membuka DevTools bisa membacanya -- levelnya sama dengan risiko
        kunci tertanam di APK yang dibongkar. DeepSeek TIDAK BISA aktif tanpa
        salah satu diisi: kunci sungguhan di sini, atau <code>DEEPSEEK_API_KEY</code> saat
        build APK.
      </div>

      <div class="label-seksi" style="margin-top: 16px;">Gemini</div>
      <div class="baris-checkbox"><label><input type="checkbox" name="geminiApiEnabled" ${chk(s.geminiApiEnabled)} /> Aktifkan Gemini</label></div>
      <div class="form-grid">
        <label><span class="label">Model</span><input class="input" name="geminiModel" value="${escapeHtml(s.geminiModel)}" /></label>
        <label><span class="label">Temperature (0-2)</span><input class="input" type="number" step="0.05" min="0" max="2" name="geminiTemperature" value="${s.geminiTemperature}" /></label>
        <label><span class="label">Maks Token Keluaran</span><input class="input" type="number" min="1" name="geminiMaxOutputTokens" value="${s.geminiMaxOutputTokens}" /></label>
        <label><span class="label">Tingkat Keamanan Konten</span>
          <select class="input" name="geminiSafetyLevel">
            ${opt(s.geminiSafetyLevel, 'BLOCK_NONE', 'Tanpa Blokir')}
            ${opt(s.geminiSafetyLevel, 'BLOCK_ONLY_HIGH', 'Blokir Risiko Tinggi Saja')}
            ${opt(s.geminiSafetyLevel, 'BLOCK_MEDIUM_AND_ABOVE', 'Blokir Sedang ke Atas')}
            ${opt(s.geminiSafetyLevel, 'BLOCK_LOW_AND_ABOVE', 'Blokir Rendah ke Atas')}
          </select>
        </label>
      </div>
      <label class="blok-label"><span class="label">Instruksi Sistem</span><textarea class="input textarea" name="geminiSystemInstruction" rows="3">${escapeHtml(s.geminiSystemInstruction)}</textarea></label>
      <div class="form-grid" style="margin-top: 10px;">
        <label>
          <span class="label">Kunci API Gemini</span>
          <input class="input" type="password" id="input-api-key-gemini" value="${escapeHtml(apiKeyGemini)}" placeholder="AIzaSy..." autocomplete="off" />
        </label>
      </div>
      <div id="galat-api-key-gemini"></div>
      <button type="button" class="tombol-mini" id="btn-simpan-api-key-gemini" style="margin-top: 8px;">Simpan Kunci Gemini</button>

      <div class="label-seksi" style="margin-top: 20px;">DeepSeek (alternatif)</div>
      <div class="baris-checkbox"><label><input type="checkbox" name="deepseekApiEnabled" ${chk(s.deepseekApiEnabled)} /> Aktifkan DeepSeek</label></div>
      <div class="form-grid">
        <label><span class="label">Model</span><input class="input" name="deepseekModel" value="${escapeHtml(s.deepseekModel)}" /></label>
        <label><span class="label">Temperature (0-2)</span><input class="input" type="number" step="0.05" min="0" max="2" name="deepseekTemperature" value="${s.deepseekTemperature}" /></label>
        <label><span class="label">Maks Token Keluaran</span><input class="input" type="number" min="1" name="deepseekMaxOutputTokens" value="${s.deepseekMaxOutputTokens}" /></label>
      </div>
      <div class="form-grid" style="margin-top: 10px;">
        <label>
          <span class="label">Kunci API DeepSeek</span>
          <input class="input" type="password" id="input-api-key-deepseek" value="${escapeHtml(apiKeyDeepSeek)}" placeholder="sk-..." autocomplete="off" />
        </label>
      </div>
      <div id="galat-api-key-deepseek"></div>
      <button type="button" class="tombol-mini" id="btn-simpan-api-key-deepseek" style="margin-top: 8px;">Simpan Kunci DeepSeek</button>

      <div id="galat-form" style="margin-top: 16px;"></div>
      <div class="baris-tombol-form">
        <button type="submit" class="tombol" style="width: auto;">Simpan</button>
      </div>
    </form>
  `;

  document.querySelector<HTMLButtonElement>('#btn-reset-ai')!.addEventListener('click', () => {
    if (!confirm('Isi ulang formulir Mesin AI ini dengan nilai bawaan? Belum tersimpan sampai Anda klik Simpan. Kunci API TIDAK ikut direset (tersimpan terpisah).')) return;
    const d = paymentSettingsBawaan();
    gambarForm(kontainer, {
      ...s,
      aiProviderAktif: d.aiProviderAktif,
      geminiApiEnabled: d.geminiApiEnabled, geminiModel: d.geminiModel, geminiTemperature: d.geminiTemperature,
      geminiMaxOutputTokens: d.geminiMaxOutputTokens, geminiSafetyLevel: d.geminiSafetyLevel, geminiSystemInstruction: d.geminiSystemInstruction,
      deepseekApiEnabled: d.deepseekApiEnabled, deepseekModel: d.deepseekModel, deepseekTemperature: d.deepseekTemperature,
      deepseekMaxOutputTokens: d.deepseekMaxOutputTokens
    }, apiKeyGemini, apiKeyDeepSeek);
  });

  document.querySelector<HTMLButtonElement>('#btn-simpan-api-key-gemini')!.addEventListener('click', async () => {
    const input = kontainer.querySelector<HTMLInputElement>('#input-api-key-gemini')!;
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-api-key-gemini')!;
    const tombol = kontainer.querySelector<HTMLButtonElement>('#btn-simpan-api-key-gemini')!;
    tombol.disabled = true;
    tombol.textContent = 'Menyimpan...';
    try {
      await simpanApiKeyGemini(input.value);
      kotakGalat.innerHTML = `<div class="catatan" style="color: var(--ok); border-color: transparent; margin-top: 8px;">✓ Kunci Gemini tersimpan.</div>`;
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalatFn(e))}</div>`;
    } finally {
      tombol.disabled = false;
      tombol.textContent = 'Simpan Kunci Gemini';
    }
  });

  document.querySelector<HTMLButtonElement>('#btn-simpan-api-key-deepseek')!.addEventListener('click', async () => {
    const input = kontainer.querySelector<HTMLInputElement>('#input-api-key-deepseek')!;
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-api-key-deepseek')!;
    const tombol = kontainer.querySelector<HTMLButtonElement>('#btn-simpan-api-key-deepseek')!;
    tombol.disabled = true;
    tombol.textContent = 'Menyimpan...';
    try {
      await simpanApiKeyDeepSeek(input.value);
      kotakGalat.innerHTML = `<div class="catatan" style="color: var(--ok); border-color: transparent; margin-top: 8px;">✓ Kunci DeepSeek tersimpan.</div>`;
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalatFn(e))}</div>`;
    } finally {
      tombol.disabled = false;
      tombol.textContent = 'Simpan Kunci DeepSeek';
    }
  });

  const form = kontainer.querySelector<HTMLFormElement>('#form-ai')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const num = (nama: string, bawaan: number) => {
      const v = Number(fd.get(nama));
      return Number.isFinite(v) ? v : bawaan;
    };
    const str = (nama: string) => String(fd.get(nama) ?? '').trim();
    const cb = (nama: string) => fd.get(nama) === 'on';

    // Baca ULANG seluruh setelan (bukan cuma `s` yang di-capture saat render)
    // supaya perubahan dari seksi LAIN sesudah halaman ini dibuka tidak
    // tertimpa balik oleh nilai lama.
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-form')!;
    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      const terbaru = await ambilPaymentSettings();
      const hasil: PaymentGatewaySettings = {
        ...terbaru,
        aiProviderAktif: str('aiProviderAktif'),
        geminiApiEnabled: cb('geminiApiEnabled'),
        geminiModel: str('geminiModel'),
        geminiTemperature: num('geminiTemperature', s.geminiTemperature),
        geminiMaxOutputTokens: num('geminiMaxOutputTokens', s.geminiMaxOutputTokens),
        geminiSystemInstruction: str('geminiSystemInstruction'),
        geminiSafetyLevel: str('geminiSafetyLevel'),
        deepseekApiEnabled: cb('deepseekApiEnabled'),
        deepseekModel: str('deepseekModel'),
        deepseekTemperature: num('deepseekTemperature', s.deepseekTemperature),
        deepseekMaxOutputTokens: num('deepseekMaxOutputTokens', s.deepseekMaxOutputTokens)
      };
      await simpanPaymentSettings(hasil);
      kotakGalat.innerHTML = `<div class="catatan" style="color: var(--ok); border-color: transparent;">✓ Setelan tersimpan.</div>`;
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalatFn(e))}</div>`;
    } finally {
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan';
    }
  });
}
