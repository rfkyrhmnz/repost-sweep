# Unreel Android v5.1 — TikTok Repost Manager

Aplikasi Android modern bergaya **Obsidian Pitch-Black & Luminous Royal Purple Motion-Graphics** dengan **Editorial Hero**, **2x2 Frosted Glass Bento**, **60fps Animated Light Ribbons & Kinetic Waveform**, serta **Floating Plasma Orb Dock**, dibuat oleh **zrfkyyy** ([github.com/rfkyrhmnz](https://github.com/rfkyrhmnz)).

## Pembaruan Utama v5.1

- **Engine Hapus 100% Anti-Sisa (Auto Reload & Verify Server TikTok):**
  - Verifikasi ketat tiap video: hanya menandai terhapus jika `[data-e2e="repost-tag"]` & `[data-e2e="repost-action-tag"]` benar-benar hilang atau API TikTok mengonfirmasi `status_code = 0`.
  - Deteksi throttle/rate-limit tak terlihat dari API TikTok (`429` / `status_code != 0`) dengan pemulihan otomatis dan 1x retry langsung di modal.
  - Perbaikan scroll penuh sampai dasar halaman (`scrollY` dipulihkan setelah tiap video, tidak pernah berhenti prematur di tengah daftar panjang).
  - **Otomatis Reload & Verify hingga 6 Putaran:** selesai satu sapuan, profil otomatis dimuat ulang langsung dari server TikTok — jika masih ada sisa 1 video pun, langsung dibersihkan otomatis sampai server TikTok benar-benar kosong (`0 tersisa`).

- **Visual Motion-Graphics Ungu & Hitam:**
  - *Luminous top royal-purple mesh* (`#7C3AED` → `#4C1D95`) yang menyatu mulus ke *pure obsidian black* (`#050508`), dilengkapi 2 *flowing sine-bezier light ribbons* + *bokeh micro-particles* 60fps.
  - Tipografi editorial tegas rata kiri + **2x2 Frosted Obsidian Glass Cards** dengan animasi tekan (*tactile spring scale*).
  - **Spinning 3D-lit Purple Plasma Orb** pada floating glass dock dan **Kinetic Motion-Graphics Waveform** live saat scan & hapus repost.
- **1-Tap Hapus Semua Full-Speed Otomatis (Tanpa Setting Kecepatan & Tanpa Jeda):**
  - Tidak ada lagi menu setting kecepatan, slider jeda, cooldown, atau batas sesi — sekali scan muncul jumlah video, ketuk `Delete All` langsung hapus semuanya nonstop hingga `0` dengan *exhaustive multi-scroll* & **Pass 2 Auto-Retry**.
- **Notifikasi Sistem + Alert Layar Saat Bersih (`0 Tersisa`):**
  - Begitu semua repost mencapai `0`, muncul **Android System Notification**, getaran haptic, dan popup layar penuh **"Semua Repost Sudah Bersih!"**.
- **Kartu About Developer:** menampilkan kredit **`zrfkyyy`** dan tautan langsung ke profil GitHub (`https://github.com/rfkyrhmnz`) di tab **Akun**.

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
