# Unreel Android v4.0 — TikTok Repost Manager

Aplikasi Android original bergaya **Midnight Aurora Bento** dengan **Floating Pill Navigation Dock**, custom vector icon **Unreel**, dan engine otomatisasi TikTok Web 2026 (**Kotlin + Jetpack Compose Material 3 + Coil + Full-Viewport TikTok WebView**).

## Pembaruan Utama v4.0

- **Identitas & Desain Original (`Unreel`):**
  - Logo vektor adaptif original berbentuk pita *U-loop* unwinding (Cyan `#00E5FF` + Cobalt `#2E6BFF` + Coral `#FF3B6B`).
  - Tema **Midnight Aurora Slate** (`#070B14`) dengan *drifting aurora orbs*, **Orbital Telemetry Radar**, **Split Bento Countdown Card (`1,000 → 0`)** dengan *circular progress ring*, serta **Floating Glass Pill Dock** (`Beranda`, `Daftar`, `Akun`).
  - Kartu aktivitas video beranimasi (`animateItem`) dengan thumbnail asli, badge centang Mint (`✓`), dan pencarian/filter lengkap di tab `Daftar`.
- **Engine Scan & Hapus TikTok 2026 (Cepat & Transparan):**
  - Deteksi akun terautentikasi lewat `/passport/web/account/info/?aid=1988` + hydration JSON + navigasi profil ber-header Desktop Client Hints.
  - Menunggu hidrasi tab Repost & skeleton loader grid secara cerdas, plus **passive hook** `/api/repost/item_list` untuk mengambil thumbnail, caption, dan tahun video.
  - Menggunakan selector **TikTok Web Cinema Mode 2026** (`[data-e2e="repost-action-tag"]` & `[data-e2e="cinema-mode-exit"]`) dengan verifikasi hilangnya `[data-e2e="repost-tag"]` dan fallback Share → Remove Repost.
  - **Live Status Banner & Watchdog 28 detik:** selalu menampilkan tahapan scan secara langsung (`Membuka profil...` → `Mencari tab Repost...` → `Memindai...`) lengkap dengan pintasan 1-ketuk **Lihat Browser TikTok** jika butuh verifikasi CAPTCHA.
- **Keamanan & Privasi:**
  - Tanpa izin `AccessibilityService` (hanya `INTERNET` & `ACCESS_NETWORK_STATE`) — aman di-install langsung.
  - Login resmi via **Kode QR**, Google/Facebook/Lainnya, atau HP/Email, plus tombol **Log Out** bersih yang menghapus seluruh cookies, cache, dan WebStorage.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
.\gradlew.bat testDebugUnitTest assembleRelease
```
