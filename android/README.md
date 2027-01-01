# RepostSweep Android — TikTok Repost Cleaner (APK)

Aplikasi Android native (**Kotlin + Jetpack Compose + AccessibilityService + Floating Overlay**) untuk memindai jumlah repost di **aplikasi TikTok asli** (mendukung TikTok Indonesia `com.ss.android.ugc.trill`, Global `com.zhiliaoapp.musically`, & TikTok Lite) dan menghapus semua repost secara otomatis dengan aman.

## Kenapa Versi Aplikasi Android?

Di TikTok versi browser desktop, tab **Repost** sering tidak muncul atau dibatasi. Dengan **RepostSweep Android**, kamu tetap login di **aplikasi TikTok resmi di HP kamu** (di mana tab Repost selalu tersedia), lalu panel kontrol melayang (*Floating Bar*) membantu melakukan scan dan hapus otomatis — **100% lokal tanpa pernah meminta atau menyimpan password TikTok kamu**.

## Fitur Utama

- **Bekerja di Aplikasi TikTok Asli:** Mendukung UI TikTok Bahasa Indonesia maupun Bahasa Inggris.
- **Floating Control Bar (Bisa Digeser & Di-minimize):** Tombol **Buka Tab Repost Otomatis**, **Scan Repost**, **Hapus Semua** (dengan konfirmasi 2 langkah), **Jeda (Pause) / Lanjutkan (Resume)**, dan **Stop** langsung di atas layar TikTok.
- **Jeda Acak Anti-Limit + Cooldown Otomatis:**
  - Preset **Ekstra Aman (4–7d)**, **Aman (2.5–4.5d)**, dan **Cepat (1.5–3d)** + slider kustom.
  - Istirahat otomatis (*cooldown*) setelah N penghapusan dan batas hapus per sesi (`Semua`, `25`, `50`, `100`, `250`).
  - **Auto-Pause CAPTCHA & Rate-Limit:** Jika TikTok menampilkan verifikasi keamanan atau peringatan *terlalu cepat*, proses otomatis jeda agar kamu selesaikan manual lalu lanjut lagi.
  - **Mode Simulasi (Dry Run):** Uji alur tanpa menghapus sungguhan.
- **Dashboard Statistik Real-Time & Export CSV/JSON:** KPI Terdeteksi / Terhapus / Tersisa / Gagal, ETA estimasi, log aktivitas live, dan export riwayat ke CSV (UTF-8 BOM) atau JSON langsung ke penyimpanan HP.

## Cara Install APK di HP Android

1. Salin file APK hasil build (`app/build/outputs/apk/debug/app-debug.apk`) ke HP Android kamu (via kabel USB, WhatsApp/Telegram Saved Messages, atau Google Drive).
2. Ketuk file `.apk` di HP → izinkan *Install unknown apps* jika diminta → pilih **Install**.
3. Buka **RepostSweep** → ketuk **Aktifkan Izin Aksesibilitas** → cari **RepostSweep** di daftar *Installed apps / Aplikasi terunduh* → aktifkan.
   - *(Catatan Android 13+: jika tombol Aksesibilitas terlihat abu-abu / "Restricted setting", buka **Settings → Apps → RepostSweep → ikon titik tiga (⋮) pojok kanan atas → Allow restricted settings**, lalu aktifkan kembali Aksesibilitas.)*
4. Kembali ke **RepostSweep** → ketuk **Buka TikTok & Munculkan Panel Melayang**.
5. Pastikan kamu sudah login di TikTok, buka **Profil → Tab Repost** (atau tekan tombol **Buka Tab Repost Otomatis** di panel melayang), lalu tekan **Scan Repost** dan **Hapus Semua**!

## Build & Test dari Terminal

```powershell
$env:JAVA_HOME = "C:\Program Files\Java\jdk-23"
.\gradlew.bat testDebugUnitTest assembleDebug
```

File APK output: `app\build\outputs\apk\debug\app-debug.apk`
