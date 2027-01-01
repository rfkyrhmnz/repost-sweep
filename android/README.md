# RepostSweep Android v2.0 — TikTok Repost Cleaner

Aplikasi Android modern (**Kotlin + Jetpack Compose Material 3 + Embedded TikTok WebView**) untuk login langsung ke TikTok di dalam aplikasi (termasuk **Login dengan Kode QR**, Nomor HP/Email/Username, dan Google/Facebook), memindai total repost kamu, dan menjalankan **Delete All Repost** dengan **live countdown progress ring (`1.000 → 0`)** serta fitur **Log Out** bersih.

## Keunggulan v2.0

- **Tanpa Izin Aksesibilitas (`BIND_ACCESSIBILITY_SERVICE` dihapus):** Hanya membutuhkan izin standar `INTERNET` & `ACCESS_NETWORK_STATE`, sehingga langsung bisa di-install di Android 7.0+ (termasuk dari WhatsApp/File Manager) tanpa kena blokir Play Protect Enhanced Fraud Protection.
- **Login Langsung di Dalam Aplikasi:**
  - **Login dengan Kode QR TikTok** (otomatis memakai viewport & Desktop UA agar QR resmi TikTok tampil jelas dan bisa di-zoom).
  - **Login dengan Nomor HP / Email / Username**.
  - **Login dengan Google / Facebook / Akun Lainnya**.
  - **Mode Demo (Simulasi 1.000 Repost → 0)** untuk preview UI & animasi tanpa login dulu.
- **Scan & Live Countdown Ring (`1.000 → 999 → ... → 0`):**
  - Memindai semua repost dan menampilkan total repost yang ditemukan.
  - Saat **Delete All**, angka di tengah cincin progres berkurang secara real-time dari total (mis. `1.000`) menuju `0` lengkap dengan estimasi ETA, video yang sedang dihapus, jeda acak anti-limit, cooldown otomatis, dan tombol **Jeda / Lanjutkan / Stop**.
  - **Auto-Surface CAPTCHA:** Jika TikTok meminta verifikasi puzzle, browser internal otomatis muncul agar kamu selesaikan manual lalu lanjut lagi.
- **Export CSV & JSON + Log Out Bersih:** Export daftar repost ke penyimpanan HP (SAF) dan tombol **Log Out** yang menghapus seluruh cookie, WebStorage, cache, dan riwayat sesi TikTok dari perangkat.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
.\gradlew.bat testDebugUnitTest assembleRelease
```
