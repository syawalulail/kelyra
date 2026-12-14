import { defineConfig } from 'vite';

// TAHAP XXVIII (FASE 94) -- konfigurasi Vite sengaja polos, tanpa plugin
// framework (React/Vue/dst.) -- dashboard ini murni form+tabel berbicara
// langsung ke Firestore, tidak sepadan dengan beban UI framework.
export default defineConfig({
  build: {
    outDir: 'dist',
    sourcemap: false
  }
});
