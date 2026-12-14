# Kelyra — your private fortune teller
## PRD v7 — Paranormal role-play, admin & PWA hardening

## Original Problem Statement (latest turn)
Kunci akun admin ke username `admin` (pw `adminadmin`, email `syawalulail@gmail.com`), tambahkan reset password via email (SMTP configurable), rebrand semua copy jadi paranormal role-play (bukan AI), tambah checklist perjanjian saat signup, jargon "your private fortune teller", loading screen bernuansa mistis dengan animasi mantra, admin dashboard untuk kirim notifikasi (manual + terjadwal), gambar placeholder editable dari admin, semua link harus jalan, default settings agar app langsung jalan tanpa buka admin. Ini role-play game; user tahu tanpa perlu diberi tahu eksplisit.

## Architecture
- Frontend: React 19 + Tailwind + shadcn + framer-motion + Nunito font
- Backend: FastAPI + Motor (MongoDB) + smtplib (SMTP mailer with dev-mode fallback)
- AI: Gemini 2.5 Flash (user-configurable)
- PWA: manifest.json (3 shortcuts), service worker, install banner, offline fallback

## v7 Changes (implemented today)
### Auth
- Admin alias login: `admin` OR `syawalulail@gmail.com` → same account. Password `adminadmin`, always re-sealed on boot (auth.py `seed_admin` idempotent). Role=admin, tickets=99, crystals=99.
- Register requires 4-item agreement checklist (roleplay / entertainment / privacy / age 17+). Backend enforces `accept_terms`.
- Password reset flow: `/api/auth/forgot-password` → SMTP send OR dev-mode returns `reset_url`. `/api/auth/reset-password` verifies token (30-min expiry) and updates hash.

### Paranormal role-play copy
- Full rebrand in `src/lib/i18n.js` (Padepokan, tungku, wangsit, laku, gulungan, segel, weton). Removed casual gen-z tone.
- AI prompts hardened to strictly ban self-reference: "AI", "chatbot", "model", "asisten", "OpenAI", "Google", "Claude", "sebagai AI", "as an AI". Verified by regression test.
- Seed paranormal `greet` strings rewritten to mystical tone.

### Mystical loading
- `src/components/MysticalLoading.jsx`: rotating mantra (5 messages, 2.6 s), orbiting sparkles, dual dashed spinning rings, pulsing aura around paranormal image, whisper-dots.
- 5 loading messages localized in ID and EN.

### Notifications
- User: bell in `HomePage` header (`NotificationBell.jsx`) polls `/api/notifications` every 60 s. Badge shows unread count. Click → dropdown w/ paranormal-themed cards.
- Admin: `AdminNotifications.js` CRUD with scheduling (`datetime-local`), 4 icon types, active toggle, id/en title & body, live preview list with "DIJADWAL" / "ON" / "OFF" pills.

### Admin dashboard
- `admin` sidebar now has "Wangsit" (broadcasts) row.
- `AdminSettings.js` adds two new sections: "Merpati Email (SMTP)" with host/port/user/pw/from/from-name/TLS toggle + Send-Test button; "Gambar & Jargon Beranda" with editable URLs for logo/hero/chest/event + tagline ID/EN.
- Public assets served via `/api/settings/public` (auto-consumed by HomePage & LoginPage).

### PWA
- `public/manifest.json` shortcuts: Paranormal Hari Ini (/), Dompet (/wallet), Riwayat (/profile).
- Service worker registered on preview URL (isSecureContext check).
- Install banner + iOS "Add to Home Screen" hint (7-day dismissal memory).

## Verification (iteration 6)
Backend: **17/17 PASS** — admin alias login, wrong-password error message, register agreements, forgot/reset password flow, public settings seed, mystical greets, notification CRUD/read-state/RBAC, SMTP get/put/test, AI consult persona guard (no banned phrases).

## Backlog / Future
- P1: Real Web-Push subscriptions (VAPID + service-worker push).
- P1: Referral system (share code → invited friend installs PWA + finishes reading → +bonus tickets).
- P2: Offline caching of last-read consultation results in IndexedDB.
- P2: Push notifications from admin (currently in-app bell only).
- P2: Real SMTP integration playbook (Resend / SendGrid one-click connect).

---

