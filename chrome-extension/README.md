# RepostSweep — TikTok Repost Cleaner (Chrome Extension MV3)

Ekstensi Chrome (Side Panel, Manifest V3) untuk mendeteksi status login TikTok, memindai total jumlah video repost kamu, dan menghapus semua repost secara otomatis dengan **jeda acak anti-limit**, **Pause/Resume/Stop**, **statistik & log real-time**, serta **export riwayat ke CSV / JSON**.

## Fitur Utama

- **Login Aman 100% Lokal:** Menggunakan sesi login asli kamu di `tiktok.com` — tidak pernah meminta atau menyimpan password TikTok ke server mana pun.
- **Deteksi Otomatis & Navigasi Cepat:** Mendeteksi apakah kamu sudah login, menampilkan `@username`, dan menyediakan tombol sekali klik untuk membuka halaman Login TikTok atau langsung ke Tab Repost profil kamu.
- **Scan Semua Repost:** Auto-scroll tab Repost di profil untuk menghitung jumlah total repost dan mengumpulkan metadata video (`videoId`, `@author`, deskripsi, views, link).
- **Delete All Repost dengan Anti-Limit:**
  - Jeda acak bergaya manusia (*triangular distribution*, default `2.5–4.5 detik`) dengan preset **Ekstra Aman (4–7d)**, **Aman (2.5–4.5d)**, dan **Cepat (1.5–3d)**.
  - **Istirahat Otomatis (Cooldown):** Jeda ekstra 12 detik tiap 25 video dihapus.
  - **Batas per Sesi:** Opsional membatasi jumlah hapus per sesi (misal 50 atau 100 video) jika repost kamu sangat banyak.
  - **Pause / Resume / Stop** responsif kapan saja.
  - **Deteksi CAPTCHA & Rate-Limit:** Jika TikTok memunculkan verifikasi keamanan atau peringatan terlalu cepat, proses otomatis **jeda (pause)** agar kamu bisa selesaikan secara manual lalu lanjut lagi.
  - **Mode Simulasi (Dry Run):** Uji alur scan, jeda, log, dan export tanpa benar-benar menghapus repost.
- **Statistik & Log Real-Time:** KPI Terdeteksi, Terhapus, Tersisa, Gagal/Lewat, progress bar, estimasi ETA, hitung mundur jeda, dan daftar video repost yang bisa dicari.
- **Export CSV & JSON:** Download daftar semua hasil scan atau khusus repost yang sudah dihapus dalam format CSV (UTF-8 BOM, aman dari *formula injection* Excel) maupun JSON terstruktur.

## Cara Install di Google Chrome / Edge / Brave

1. Buka browser Chrome (atau Edge / Brave).
2. Buka halaman ekstensi dengan mengetik di address bar:
   ```
   chrome://extensions
   ```
3. Aktifkan **Developer mode** (Mode pengembang) di pojok kanan atas.
4. Klik tombol **Load unpacked** (Muat yang belum dibuka paketnya).
5. Pilih folder proyek ini (`tiktok-repost-cleaner`).
6. Klik ikon **RepostSweep** di toolbar Chrome (kamu bisa pin ekstensinya) — Side Panel akan langsung terbuka di sisi kanan!

## Cara Pakai

1. Klik **Buka TikTok** (atau buka `https://www.tiktok.com`).
2. Jika belum login, klik **Login ke Akun TikTok** dan login manual seperti biasa (QR / email / nomor HP).
3. Setelah login terdeteksi, klik **Buka Tab Repost Profil Saya**.
4. Klik **Scan Repost** untuk memindai dan melihat total jumlah repost kamu.
5. (Opsional) Atur kecepatan jeda atau aktifkan **Mode Simulasi (Dry Run)** di panel *Pengaturan Jeda Anti-Limit*.
6. Klik **Delete All Repost** lalu konfirmasi. Kamu bisa klik **Jeda (Pause)** atau **Stop** kapan saja.
7. Klik **Export CSV** atau **Export JSON** di bagian bawah untuk menyimpan daftar repost yang dipindai / dihapus.

## Struktur Proyek

```
tiktok-repost-cleaner/
├── manifest.json                 # Manifest V3 Chrome Extension
├── assets/                       # Ikon ekstensi (16, 32, 48, 128 px)
├── background/
│   └── service-worker.js         # Side Panel behavior, tab sync, dynamic injection
├── content/
│   ├── selectors.js              # Engine selector TikTok Web (EN & ID) + deteksi CAPTCHA
│   └── content.js                # Mesin scan, navigasi, dan hapus repost bertahap
├── shared/
│   └── utils.js                  # Delay anti-limit, parser URL, CSV/JSON exporter, formatter
├── sidepanel/
│   ├── sidepanel.html            # UI Side Panel
│   ├── sidepanel.css             # Styling dark mode ala TikTok
│   └── sidepanel.js              # Controller UI, storage, export, event stream
└── tests/                        # Unit & validation tests (Node.js built-in test runner)
```

## Menjalankan Tes

Tidak butuh `npm install` (0 dependency eksternal, Node.js v18+ / v23):

```bash
npm test
```
