/**
 * Susulan 2026-09-03 — diekstrak dari `paymentView.ts` saat halaman itu
 * dipecah jadi beberapa seksi terpisah (permintaan eksplisit pemilik proyek:
 * "pisahkan semua settingan, AI dan Payment dll jangan di satu page"). Empat
 * fungsi kecil ini dipakai identik di setiap seksi baru -- disatukan di sini
 * supaya tidak disalin-tempel lima kali dan supaya lima seksi itu punya
 * perilaku escaping/parsing yang PERSIS sama.
 */

export function escapeHtml(s: string): string {
  const d = document.createElement('div');
  d.textContent = s;
  return d.innerHTML;
}

export function pesanGalat(e: unknown): string {
  return (e as { message?: string })?.message ?? 'Terjadi kesalahan tak terduga.';
}

export function chk(nilai: boolean): string {
  return nilai ? 'checked' : '';
}

export function opt(nilaiSaatIni: string, nilai: string, label: string): string {
  return `<option value="${nilai}" ${nilaiSaatIni === nilai ? 'selected' : ''}>${label}</option>`;
}
