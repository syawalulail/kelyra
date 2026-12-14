import { ambilSemuaDukun, hapusDukun, simpanDukun } from '../dukun';
import { DUKUN_DEFAULT_CATALOG } from '../defaults';
import { DUKUN_ID_BAKU, dukunBaru, type Dukun } from '../types';

/**
 * TAHAP XXVIII (FASE 96) — Katalog Dukun (CRUD penuh). Ruang lingkup field
 * formulir SENGAJA dibuat identik dengan editor yang sudah ada di app
 * Android (`DukunFormDialog`, `AdminScreen.kt`) -- bukan menebak ulang,
 * tapi menyamai preseden yang sudah admin kenal. 4 field yang Android
 * SENDIRI tidak sediakan editornya (`culture`, `cardSummary`, `notGets`,
 * `premiumTeaser`) juga TIDAK diedit di sini -- nilainya dipertahankan apa
 * adanya (dari dokumen asli saat edit, dari bawaan `dukunBaru()` saat baru)
 * supaya scope gap ini jujur tercatat, bukan diam-diam "dilengkapi".
 *
 * Penegakan izin SUNGGUHAN tetap `docs/firestore.rules` (`isAdmin()`) --
 * modul ini cuma memanggil `dukun.ts`, tidak mengecek peran sendiri.
 */

const PRESET_RING: Array<[string, string]> = [
  ['Ungu', '#8B5CF6'],
  ['Pink', '#FF6B97'],
  ['Toska', '#2DD4BF'],
  ['Emas', '#F5B759'],
  ['Koral', '#FF9A76'],
  ['Biru', '#38BDF8'],
  ['Mawar', '#F43F5E'],
  ['Hijau', '#10B981']
];

function escapeHtml(s: string): string {
  const d = document.createElement('div');
  d.textContent = s;
  return d.innerHTML;
}

function pesanGalat(e: unknown): string {
  return (e as { message?: string })?.message ?? 'Terjadi kesalahan tak terduga.';
}

/**
 * Titik masuk fase ini -- dipanggil dari `main.ts` untuk mengisi panel
 * konten admin dengan mode daftar (list).
 *
 * Susulan 2026-09-03 -- "masukin data default kedalam dashboard, jangan
 * biarkan dia kosong, termasuk setting karakter". Sebelum ini, koleksi
 * `dukuns` yang kosong (proyek Firestore baru, belum pernah dibuka admin
 * lewat Android) membuat dashboard menampilkan daftar KOSONG -- admin
 * harus tahu & menekan "Reset ke Bawaan" secara manual. Sekarang begitu
 * daftar kosong terdeteksi, ke-7 tokoh bawaan LANGSUNG ditulis ke Firestore
 * (pola sama seperti `semaiDukunsKeFirestoreJikaKosong` Android), supaya
 * admin PERTAMA yang membuka dashboard ini -- lewat jalur mana pun, bukan
 * cuma lewat Android dulu -- langsung melihat katalog terisi.
 */
export async function renderKatalogDukun(kontainer: HTMLElement): Promise<void> {
  kontainer.innerHTML = `<div class="sub">Memuat katalog dukun...</div>`;
  try {
    let daftar = await ambilSemuaDukun();
    if (daftar.length === 0) {
      kontainer.innerHTML = `<div class="sub">Katalog kosong terdeteksi -- mengisi ke-7 tokoh bawaan...</div>`;
      for (const d of DUKUN_DEFAULT_CATALOG) {
        await simpanDukun(d);
      }
      daftar = await ambilSemuaDukun();
    }
    gambarDaftar(kontainer, daftar);
  } catch (e) {
    kontainer.innerHTML = `<div class="galat">Gagal memuat katalog: ${escapeHtml(pesanGalat(e))}</div>`;
  }
}

function gambarDaftar(kontainer: HTMLElement, daftar: Dukun[]): void {
  const aktifCount = daftar.filter((d) => d.active).length;

  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <div>
        <h2 class="judul-seksi">Katalog Dukun</h2>
        <div class="sub" style="margin-bottom: 0;">
          ${daftar.length} tokoh terdaftar, ${aktifCount} aktif tampil ke pengguna.
        </div>
      </div>
      <div style="display: flex; gap: 8px;">
        <button class="tombol-mini" id="btn-reset-dukun">Reset ke Bawaan</button>
        <button class="tombol" id="btn-tambah-dukun" style="margin-top: 0; width: auto; padding: 10px 18px;">+ Tambah Tokoh Baru</button>
      </div>
    </div>

    ${daftar.length === 0 ? `
      <div class="catatan" style="margin-top: 16px;">
        Katalog masih kosong. Klik "+ Tambah Tokoh Baru" untuk membuat tokoh
        dukun pertama, atau tunggu app Android menyalakan seedingnya sendiri
        saat pertama dibuka oleh sesi admin.
      </div>
    ` : `
      <div class="grid-dukun">
        ${daftar.map((d) => kartuDukunHtml(d)).join('')}
      </div>
    `}
  `;

  document.querySelector<HTMLButtonElement>('#btn-tambah-dukun')!.addEventListener('click', () => {
    renderFormDukun(kontainer, null, daftar);
  });

  document.querySelector<HTMLButtonElement>('#btn-reset-dukun')!.addEventListener('click', async () => {
    if (!confirm(
      `Reset ke-7 tokoh baku (${DUKUN_DEFAULT_CATALOG.map((d) => d.dukunId).join(', ')}) ke isi bawaan Android? ` +
      'Perubahan yang sudah Anda buat pada tokoh-tokoh ini akan TERTIMPA. Tokoh lain di luar 7 ini TIDAK akan disentuh/dihapus.'
    )) return;
    const tombol = document.querySelector<HTMLButtonElement>('#btn-reset-dukun')!;
    tombol.disabled = true;
    tombol.textContent = 'Mereset...';
    try {
      for (const d of DUKUN_DEFAULT_CATALOG) {
        await simpanDukun(d);
      }
      await renderKatalogDukun(kontainer);
    } catch (e) {
      alert(`Gagal mereset: ${pesanGalat(e)}`);
      tombol.disabled = false;
      tombol.textContent = 'Reset ke Bawaan';
    }
  });

  daftar.forEach((d) => {
    const kartu = kontainer.querySelector<HTMLElement>(`[data-dukun-id="${cssEscape(d.dukunId)}"]`);
    if (!kartu) return;
    kartu.querySelector('.aksi-edit')?.addEventListener('click', () => renderFormDukun(kontainer, d, daftar));
    kartu.querySelector('.aksi-duplikat')?.addEventListener('click', () => {
      const klon: Dukun = { ...d, dukunId: `${d.dukunId}_klon`, host: `${d.host} (Klon)`, sortOrder: daftar.length };
      renderFormDukun(kontainer, klon, daftar, true);
    });
    kartu.querySelector('.aksi-hapus')?.addEventListener('click', () => konfirmasiHapus(kontainer, d));
    kartu.querySelector('.aksi-toggle')?.addEventListener('click', async () => {
      const tombol = kartu.querySelector<HTMLButtonElement>('.aksi-toggle')!;
      tombol.disabled = true;
      try {
        await simpanDukun({ ...d, active: !d.active });
        await renderKatalogDukun(kontainer);
      } catch (e) {
        alert(`Gagal mengubah status: ${pesanGalat(e)}`);
        tombol.disabled = false;
      }
    });
  });
}

function cssEscape(s: string): string {
  return s.replace(/["\\]/g, '\\$&');
}

function kartuDukunHtml(d: Dukun): string {
  const ring = /^#[0-9a-fA-F]{6}$/.test(d.ring) ? d.ring : '#8B5CF6';
  return `
    <div class="kartu-dukun ${d.active ? '' : 'nonaktif'}" data-dukun-id="${escapeHtml(d.dukunId)}">
      <div class="kartu-dukun-atas">
        <div class="avatar-dukun" style="border-color: ${ring};">
          ${d.img ? `<img src="${escapeHtml(d.img)}" alt="${escapeHtml(d.host)}" onerror="this.style.display='none'" />` : '<span>✨</span>'}
        </div>
        <div style="flex: 1; min-width: 0;">
          <div class="baris" style="border-top: none; padding: 0; justify-content: flex-start; gap: 8px;">
            <strong style="color: var(--text); font-size: 0.95rem;">${escapeHtml(d.host || '(tanpa nama)')}</strong>
            <span class="status menunggu" style="font-size: 0.68rem;">${escapeHtml(d.dukunId)}</span>
          </div>
          <div class="sub" style="margin-bottom: 0; font-size: 0.8rem;">${escapeHtml(d.test || d.title)}</div>
        </div>
        <span class="status ${d.active ? 'ok' : 'gagal'}">${d.active ? 'Aktif' : 'Nonaktif'}</span>
      </div>
      <div class="aksi-dukun">
        <button class="tombol-mini aksi-edit">Ubah</button>
        <button class="tombol-mini aksi-duplikat">Duplikat</button>
        <button class="tombol-mini aksi-toggle">${d.active ? 'Nonaktifkan' : 'Aktifkan'}</button>
        <button class="tombol-mini tombol-mini-bahaya aksi-hapus">Hapus</button>
      </div>
    </div>
  `;
}

function konfirmasiHapus(kontainer: HTMLElement, d: Dukun): void {
  const baku = DUKUN_ID_BAKU.includes(d.dukunId);
  const pesan = baku
    ? `⚠️ "${d.dukunId}" adalah salah satu dari 7 tokoh BAKU yang punya kode tampilan & prompt AI khusus tertanam di app Android. Menghapusnya akan MEMATAHKAN alur bacaan tokoh ini di app, bukan cuma menghilangkan datanya. Tetap hapus?`
    : `Hapus tokoh "${d.host}" (${d.dukunId})? Tindakan ini tidak bisa dibatalkan.`;
  if (!confirm(pesan)) return;

  hapusDukun(d.dukunId)
    .then(() => renderKatalogDukun(kontainer))
    .catch((e) => alert(`Gagal menghapus: ${pesanGalat(e)}`));
}

function renderFormDukun(kontainer: HTMLElement, awal: Dukun | null, daftarSaatIni: Dukun[], modeDuplikat = false): void {
  const baru = awal === null;
  const d: Dukun = awal ?? dukunBaru();
  const idBolehDiedit = baru || modeDuplikat;
  const gets = [d.gets[0] ?? '', d.gets[1] ?? '', d.gets[2] ?? ''];

  kontainer.innerHTML = `
    <div class="baris-judul-seksi">
      <h2 class="judul-seksi">${baru ? 'Tambah Tokoh Baru' : `Ubah Tokoh: ${escapeHtml(d.host)}`}</h2>
      <button class="tombol-mini" id="btn-batal-form">← Kembali ke Daftar</button>
    </div>

    <form id="form-dukun">
      <div class="seksi-form">
        <div class="label-seksi">Identitas</div>
        <div class="form-grid">
          <label>
            <span class="label">ID Tokoh (dukunId)</span>
            <input class="input" name="dukunId" value="${escapeHtml(d.dukunId)}" ${idBolehDiedit ? 'required' : 'readonly disabled'} placeholder="cth. mentor_karier" />
          </label>
          <label>
            <span class="label">Nama Tampil</span>
            <input class="input" name="host" value="${escapeHtml(d.host)}" required />
          </label>
          <label>
            <span class="label">Gelar (title)</span>
            <input class="input" name="title" value="${escapeHtml(d.title)}" />
          </label>
          <label>
            <span class="label">URL Gambar Avatar</span>
            <input class="input" name="img" value="${escapeHtml(d.img)}" placeholder="https://..." />
          </label>
          <label>
            <span class="label">Warna Aura (ring)</span>
            <div class="baris-warna">
              <input class="input-warna" type="color" name="ring" value="${/^#[0-9a-fA-F]{6}$/.test(d.ring) ? d.ring : '#8B5CF6'}" />
              <div class="preset-warna">
                ${PRESET_RING.map(([nama, hex]) => `<button type="button" class="titik-warna" data-hex="${hex}" style="background:${hex};" title="${nama}"></button>`).join('')}
              </div>
            </div>
          </label>
        </div>
        ${!idBolehDiedit && DUKUN_ID_BAKU.includes(d.dukunId) ? `
          <div class="catatan" style="margin-top: 10px;">
            ⚠️ Ini salah satu dari 7 tokoh baku dengan kode UI/prompt khusus
            di app Android. ID-nya dikunci (tidak bisa diubah) untuk mencegah
            alur bacaan tokoh ini patah.
          </div>
        ` : ''}
      </div>

      <div class="seksi-form">
        <div class="label-seksi">Sapaan & Interaksi</div>
        <label class="blok-label">
          <span class="label">Kalimat Uji Singkat (test)</span>
          <input class="input" name="test" value="${escapeHtml(d.test)}" placeholder="Tampil di kartu daftar tokoh" />
        </label>
        <label class="blok-label">
          <span class="label">Sapaan Pembuka (greet)</span>
          <textarea class="input textarea" name="greet" rows="2">${escapeHtml(d.greet)}</textarea>
        </label>
        <label class="blok-label">
          <span class="label">Permintaan Data (ask)</span>
          <textarea class="input textarea" name="ask" rows="2">${escapeHtml(d.ask)}</textarea>
        </label>
        <label class="blok-label">
          <span class="label">Deskripsi Topik (desc)</span>
          <textarea class="input textarea" name="desc" rows="2">${escapeHtml(d.desc)}</textarea>
        </label>
      </div>

      <div class="seksi-form">
        <div class="label-seksi">Kepribadian</div>
        <div class="form-grid">
          <label>
            <span class="label">Energi</span>
            <input class="input" name="energy" value="${escapeHtml(d.energy)}" />
          </label>
          <label>
            <span class="label">Watak (trait)</span>
            <input class="input" name="trait" value="${escapeHtml(d.trait)}" />
          </label>
        </div>
        <label class="blok-label">
          <span class="label">Motto</span>
          <input class="input" name="motto" value="${escapeHtml(d.motto)}" />
        </label>
      </div>

      <div class="seksi-form">
        <div class="label-seksi">Item Pusaka</div>
        <div class="form-grid">
          <label>
            <span class="label">Nama Pusaka</span>
            <input class="input" name="artifactName" value="${escapeHtml(d.artifactName)}" />
          </label>
        </div>
        <label class="blok-label">
          <span class="label">Deskripsi Pusaka</span>
          <textarea class="input textarea" name="artifactDesc" rows="2">${escapeHtml(d.artifactDesc)}</textarea>
        </label>
      </div>

      <div class="seksi-form">
        <div class="label-seksi">Yang Didapat Pengguna (maks. 3 poin)</div>
        <label class="blok-label"><input class="input" name="get1" value="${escapeHtml(gets[0])}" /></label>
        <label class="blok-label"><input class="input" name="get2" value="${escapeHtml(gets[1])}" /></label>
        <label class="blok-label"><input class="input" name="get3" value="${escapeHtml(gets[2])}" /></label>
      </div>

      <div class="seksi-form">
        <div class="label-seksi">Biaya & Status</div>
        <div class="form-grid">
          <label>
            <span class="label">Jenis Biaya</span>
            <select class="input" name="costKind">
              <option value="tiket" ${d.costKind === 'tiket' ? 'selected' : ''}>Tiket</option>
              <option value="kristal" ${d.costKind === 'kristal' ? 'selected' : ''}>Kristal</option>
            </select>
          </label>
          <label>
            <span class="label">Jumlah Biaya</span>
            <input class="input" type="number" name="costN" min="0" value="${d.costN}" />
          </label>
        </div>
        <div class="baris-checkbox">
          <label><input type="checkbox" name="needsTarget" ${d.needsTarget ? 'checked' : ''} /> Butuh data pasangan/target (bacaan 2 orang)</label>
          <label><input type="checkbox" name="active" ${d.active ? 'checked' : ''} /> Aktif (tampil ke pengguna)</label>
        </div>
      </div>

      <div class="catatan">
        4 field lawas (<code>culture</code>, <code>cardSummary</code>,
        <code>notGets</code>, <code>premiumTeaser</code>) belum punya
        editornya sendiri di sini -- sama seperti di app Android -- nilai
        lamanya dipertahankan apa adanya.
      </div>

      <div id="galat-form"></div>

      <div class="baris-tombol-form">
        <button type="button" class="tombol tombol-keluar" id="btn-batal-form-2" style="width: auto;">Batal</button>
        <button type="submit" class="tombol" style="width: auto;">Simpan Tokoh</button>
      </div>
    </form>
  `;

  const kembali = () => renderKatalogDukun(kontainer);
  document.querySelector<HTMLButtonElement>('#btn-batal-form')!.addEventListener('click', kembali);
  document.querySelector<HTMLButtonElement>('#btn-batal-form-2')!.addEventListener('click', kembali);

  const inputWarna = kontainer.querySelector<HTMLInputElement>('input[name="ring"]')!;
  kontainer.querySelectorAll<HTMLButtonElement>('.titik-warna').forEach((btn) => {
    btn.addEventListener('click', () => {
      inputWarna.value = btn.dataset.hex ?? '#8B5CF6';
    });
  });

  const form = kontainer.querySelector<HTMLFormElement>('#form-dukun')!;
  form.addEventListener('submit', async (ev) => {
    ev.preventDefault();
    const fd = new FormData(form);
    const dukunIdBaru = idBolehDiedit ? String(fd.get('dukunId')).trim() : d.dukunId;
    const kotakGalat = kontainer.querySelector<HTMLDivElement>('#galat-form')!;

    if (!dukunIdBaru) {
      kotakGalat.innerHTML = `<div class="galat">ID Tokoh wajib diisi.</div>`;
      return;
    }
    if (idBolehDiedit && daftarSaatIni.some((x) => x.dukunId === dukunIdBaru)) {
      kotakGalat.innerHTML = `<div class="galat">ID "${escapeHtml(dukunIdBaru)}" sudah dipakai tokoh lain -- pilih ID lain.</div>`;
      return;
    }

    const hasil: Dukun = {
      ...d,
      dukunId: dukunIdBaru,
      host: String(fd.get('host')).trim(),
      test: String(fd.get('test')).trim(),
      title: String(fd.get('title')).trim(),
      img: String(fd.get('img')).trim(),
      ring: inputWarna.value,
      costKind: String(fd.get('costKind')),
      costN: Number(fd.get('costN')) || 0,
      needsTarget: fd.get('needsTarget') === 'on',
      energy: String(fd.get('energy')).trim(),
      trait: String(fd.get('trait')).trim(),
      motto: String(fd.get('motto')).trim(),
      artifactName: String(fd.get('artifactName')).trim(),
      artifactDesc: String(fd.get('artifactDesc')).trim(),
      greet: String(fd.get('greet')).trim(),
      ask: String(fd.get('ask')).trim(),
      desc: String(fd.get('desc')).trim(),
      gets: [String(fd.get('get1')).trim(), String(fd.get('get2')).trim(), String(fd.get('get3')).trim()].filter(Boolean),
      active: fd.get('active') === 'on',
      sortOrder: baru ? daftarSaatIni.length : d.sortOrder
    };

    const tombolSimpan = form.querySelector<HTMLButtonElement>('button[type="submit"]')!;
    tombolSimpan.disabled = true;
    tombolSimpan.textContent = 'Menyimpan...';
    try {
      await simpanDukun(hasil);
      await renderKatalogDukun(kontainer);
    } catch (e) {
      kotakGalat.innerHTML = `<div class="galat">Gagal menyimpan: ${escapeHtml(pesanGalat(e))}</div>`;
      tombolSimpan.disabled = false;
      tombolSimpan.textContent = 'Simpan Tokoh';
    }
  });
}
