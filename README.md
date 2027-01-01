# RepostSweep — TikTok Repost Cleaner

Monorepo lokal-pertama (*100% client-side, tanpa menyimpan password TikTok*) untuk memindai jumlah video repost TikTok kamu dan menghapus semua repost secara otomatis dengan **jeda acak anti-limit**, **cooldown otomatis**, **Pause/Resume/Stop**, **auto-pause CAPTCHA**, **statistik & log real-time**, serta **export riwayat CSV/JSON**.

## Struktur Monorepo

| Folder | Platform | Teknologi | Cocok Untuk |
| :--- | :--- | :--- | :--- |
| [`android/`](./android) | **Android App (API 24+ / Android 7+)** | Kotlin, Jetpack Compose Material 3, AccessibilityService, Floating Overlay | Bekerja langsung di **aplikasi TikTok asli** (Indonesia `com.ss.android.ugc.trill`, Global `com.zhiliaoapp.musically`, & Lite) di mana tab Repost selalu tersedia. |
| [`chrome-extension/`](./chrome-extension) | **Chrome / Edge / Brave Extension (MV3)** | Manifest V3 Side Panel, Vanilla ES Modules (zero build step) | Desktop browser di `https://www.tiktok.com` — langsung *Load unpacked* tanpa perlu compile. |

---

## Fitur Utama (Tersedia di Kedua Platform)

- **100% Lokal & Aman:** Menggunakan sesi login asli kamu di TikTok (HP maupun browser) — tidak pernah meminta atau mengirim password/cookie ke server pihak ketiga.
- **Scan & Hitung Total Repost:** Memindai tab Repost profil kamu secara otomatis dan mengumpulkan daftar repost.
- **Delete All dengan Anti-Limit:**
  - Jeda acak distribusi *triangular* bergaya manusia (*Ekstra Aman 4–7d*, *Aman 2.5–4.5d*, *Cepat 1.5–3d*).
  - **Cooldown otomatis** (istirahat ekstra tiap N penghapusan) & **batas hapus per sesi** opsional.
  - **Pause / Resume / Stop** responsif kapan saja.
  - **Auto-Pause CAPTCHA & Rate-Limit:** Tidak pernah mencoba *bypass* verifikasi — otomatis jeda agar kamu selesaikan manual lalu lanjut lagi.
  - **Mode Simulasi (Dry Run):** Uji alur scan, jeda, log, dan export tanpa menghapus sungguhan.
- **Export CSV & JSON:** Export semua hasil scan atau khusus yang sudah dihapus (CSV dengan UTF-8 BOM + proteksi *formula injection* Excel, dan JSON terstruktur).

---

## Quick Start

### 1. Android App (`android/`)
```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```
- Output Debug APK: `android/app/build/outputs/apk/debug/app-debug.apk`
- Untuk build Release APK ter-sign, buat `android/keystore.properties` (gitignored) berisi `storeFile`, `storePassword`, `keyAlias`, `keyPassword`, lalu jalankan `./gradlew assembleRelease`.
- Panduan lengkap install di HP Android (termasuk cara install via `adb` & pengaturan Android 13+): lihat [`android/README.md`](./android/README.md).

### 2. Chrome Extension (`chrome-extension/`)
1. Buka `chrome://extensions` → aktifkan **Developer mode**.
2. Klik **Load unpacked** → pilih folder `chrome-extension/`.
3. Jalankan unit & manifest tests (Node.js 18+):
   ```bash
   cd chrome-extension
   npm test
   ```
- Panduan lengkap: lihat [`chrome-extension/README.md`](./chrome-extension/README.md).
