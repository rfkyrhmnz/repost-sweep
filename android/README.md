# RepostSweep Android v3.0 — TikTok Repost Cleaner

Aplikasi Android modern bergaya **Pitch-Black OLED + Electric Violet Glow** dengan full animasi (**Kotlin + Jetpack Compose Material 3 + Coil Thumbnails + Full-Viewport TikTok WebView**).

## Fitur Utama v3.0

- **Desain Modern Full Animasi:**
  - Giant display counter (`0` hollow outlined → rolling bold countdown **`1,000 → 999 → ... → 0`**).
  - **2-Column Cascading Video Mosaic** animasi saat scan & menampilkan total repost yang ditemukan.
  - **Animated Sliding Video Feed Cards** saat menghapus — menampilkan **thumbnail video asli**, nama kreator, deskripsi, tahun, dan tanda centang violet (`✓`) yang bergeser halus setiap 1 repost terhapus.
  - Tombol pil violet bercahaya (*glowing CTA*) yang beradaptasi otomatis (`Scan for Reposts` → `Checking login...` → `Remove N Reposts` → `Pause / Stop`).
- **Koneksi & Penghapusan Nyata di WebView Full-Viewport:**
  - Opsi login lengkap di dalam app (**Kode QR**, Google / Facebook / LINE / Apple, Nomor HP / Email / Username) + **Mode Demo (1,000 → 0)**.
  - Mengambil akun asli (`@username` & avatar) lewat sesi terautentikasi TikTok (`/passport/web/account/info/`).
  - WebView selalu dirender di *full viewport* di belakang UI (tidak 1px), sehingga grid Repost desktop TikTok, lazy-scroll pagination, thumbnail, dan tombol *Remove repost* bekerja penuh.
  - Tanpa izin `AccessibilityService` (hanya `INTERNET` & `ACCESS_NETWORK_STATE`) — aman di-install langsung tanpa blokir Play Protect.
- **Export CSV/JSON & Log Out Bersih:** Ketuk pil `✓ X cleaned >` untuk melihat riwayat & export CSV/JSON, atau ikon Gerigi (`⚙`) untuk pengaturan anti-limit, live log, dan **Log Out**.

## Build & Test

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
.\gradlew.bat testDebugUnitTest assembleRelease
```
