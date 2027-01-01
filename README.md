# Unreel — TikTok Repost Manager

Monorepo lokal-pertama (*100% client-side, tanpa menyimpan password TikTok*) untuk login ke TikTok, memindai total repost secara real-time, dan menghapus semua repost otomatis dengan **live countdown (`1,000 → 0`)**, **jeda acak anti-limit**, **auto-pause CAPTCHA**, **Log Out bersih**, serta **export CSV/JSON**.

## Struktur Monorepo

| Folder | Platform | Teknologi | Fitur Utama |
| :--- | :--- | :--- | :--- |
| [`android/`](./android) | **Unreel Android App v4.0 (Android 7.0+)** | Kotlin, Jetpack Compose Material 3, Coil, Full-Viewport WebView | Desain original **Midnight Aurora Bento** + **Floating Pill Dock**, logo vektor **Unreel**, login in-app (**Kode QR**, Google/Facebook/Lainnya, HP/Email) + Mode Demo, engine scan & hapus **TikTok Cinema Mode 2026** (`repost-action-tag` + watchdog 28d), **live countdown `1,000 → 0`**, Export CSV/JSON, **Log Out** bersih. Tanpa izin Aksesibilitas. |
| [`chrome-extension/`](./chrome-extension) | **Chrome / Edge / Brave Extension (MV3)** | Manifest V3 Side Panel, Vanilla ES Modules | Side Panel di `tiktok.com`, scan & delete all repost, jeda anti-limit, statistik real-time, export CSV/JSON. |

## Quick Start

### Android App (`android/`)
```bash
cd android
./gradlew testDebugUnitTest assembleDebug
```
- Untuk build signed Release APK, buat `android/keystore.properties` (gitignored) lalu jalankan `./gradlew assembleRelease`.
- Detail lengkap: [`android/README.md`](./android/README.md).

### Chrome Extension (`chrome-extension/`)
1. Buka `chrome://extensions` → aktifkan **Developer mode** → **Load unpacked** → pilih folder `chrome-extension/`.
2. Tes otomatis:
   ```bash
   cd chrome-extension
   npm test
   ```
