<div align="center">
  <h1>HP Monitor — Amazfit Bip 6</h1>
  <p><strong>Pantau Baterai HP, WiFi, Sinyal Seluler &amp; Pemakaian Kuota Data Langsung dari Jam Amazfit Bip 6 — 100% Gratis, Ringan &amp; Lokal (Tanpa Internet)</strong></p>

  <p>
    <img src="https://img.shields.io/badge/Amazfit-Bip%206%20(Zepp%20OS%203.0%2B)-1A73E8?style=for-the-badge" alt="Amazfit Bip 6" />
    <img src="https://img.shields.io/badge/Android-8.0%2B-00E676?style=for-the-badge&logo=android&logoColor=0B0F14" alt="Android 8.0+" />
    <img src="https://img.shields.io/badge/Privasi-100%25%20Lokal%20(Offline)-00E5FF?style=for-the-badge" alt="100% Local" />
    <a href="LICENSE">
      <img src="https://img.shields.io/badge/License-MIT-FFC107?style=for-the-badge" alt="MIT License" />
    </a>
  </p>
</div>

---

## Ringkasan

**HP Monitor** adalah proyek *open-source* yang terdiri dari **aplikasi Android pendamping yang sangat ringan** dan **Mini Program Zepp OS** untuk **Amazfit Bip 6** (`390×450`).  
Dengan aplikasi ini, kamu bisa mengecek kondisi HP langsung dari pergelangan tangan tanpa perlu mengeluarkan HP dari saku atau tas.

---

## Fitur Utama

| Kategori | Informasi yang Ditampilkan di Jam |
| :--- | :--- |
| **🔋 Baterai HP** | Persentase baterai (`%`), bar indikator warna, status *Charging* (`AC`/`USB`/`Wireless`), dan suhu baterai (`°C`). |
| **📶 WiFi & Jaringan** | Nama WiFi (**SSID**), kekuatan sinyal (`dBm` + bar), kecepatan link (`Mbps`), atau nama operator & tipe jaringan seluler (`5G` / `4G` / `3G`). |
| **📊 Paket Data Seluler** | Pemakaian data seluler **hari ini** & **bulan ini**, pemakaian WiFi hari ini, serta **hitung mundur sisa kuota (GB)** jika batas kuota diisi di aplikasi HP. |
| **📱 Info Tambahan** | Mode dering HP (`Normal` / `Getar` / `Senyap`) dan sisa penyimpanan internal HP (`GB`). |
| **⚡ Live Sync** | Data di jam diperbarui otomatis setiap **5 detik** saat layar aplikasi jam terbuka. |

---

## Arsitektur Sistem

Seluruh komunikasi berjalan **100% lokal di HP dan Bluetooth**, tanpa mengirim data ke server eksternal mana pun.

```mermaid
flowchart LR
    Android["APK HP Monitor (Kotlin)<br/>Baca Battery, WiFi, Signal, UsageStats"] --> Server["Local HTTP Server<br/>127.0.0.1:8766/status"]
    Server <--> Side["Zepp App Side Service<br/>(@zeppos/zml 0.0.43)"]
    Side <-->|Bluetooth BLE| Watch["Amazfit Bip 6<br/>(Mini Program 390x450)"]
```

---

## Struktur Proyek

```text
bip6-phone-monitor/
├── android-companion/            # Aplikasi Android ringan (Kotlin, minSdk 26 / Android 8.0+)
│   └── app/src/main/java/id/bip6/phonemonitor/
│       ├── MainActivity.kt             # UI status live, tombol izin & batas kuota bulanan
│       ├── MonitorService.kt           # Foreground Service agar tetap aktif di background
│       ├── LocalStatusServer.kt        # Server HTTP lokal di 127.0.0.1:8766
│       └── PhoneStatusCollector.kt     # Pembaca baterai, WiFi, seluler, kuota & storage
├── watch-zepp/                   # Mini Program Zepp OS untuk Amazfit Bip 6 (390x450)
│   ├── app.json                        # Konfigurasi target bip-6
│   ├── page/index.js                   # Tampilan dashboard AMOLED di jam
│   ├── app-side/index.js               # Side Service pengambil data dari 127.0.0.1:8766
│   └── create-icon.js                  # Generator otomatis icon aplikasi jam
└── .github/workflows/
    └── build-apk.yml                   # GitHub Actions CI: build APK otomatis
```

---

## Cara Install & Menggunakan

### 1. Install Aplikasi Android di HP

- **Dari GitHub Actions / Branch `builds`:**  
  Unduh file `bip6-phone-monitor.apk` dari tab **Actions → Build HP Monitor APK → Artifacts** (atau dari branch `builds` → `dist/bip6-phone-monitor.apk`), lalu install di HP Android.
- **Atau build sendiri dari source:**
  ```bash
  cd android-companion
  gradle assembleDebug
  ```
  File APK akan dihasilkan di `android-companion/app/build/outputs/apk/debug/bip6-phone-monitor.apk`.

### 2. Install Aplikasi ke Amazfit Bip 6

Pastikan **Node.js (v18+)** dan **Zeus CLI** sudah terpasang:

```bash
# 1. Install Zepp Zeus CLI (cukup sekali)
npm install -g @zeppos/zeus-cli

# 2. Masuk ke folder watch-zepp & install dependency
cd watch-zepp
npm install

# 3. Jalankan preview QR
npm run preview
```

Di HP Anda:
1. Buka aplikasi **Zepp** → **Profil** → **Pengaturan** → **Tentang** → ketuk logo **Zepp 7×** untuk mengaktifkan **Developer Mode**.
2. Masuk ke **Profil** → **Developer Mode** → **Scan**, lalu scan QR Code yang muncul di terminal.

### 3. Pengaturan Izin di HP
1. Buka **HP Monitor (Bip 6)** di HP Android.
2. Ketuk **1. Izin Lokasi & Telepon** *(dibutuhkan Android agar nama WiFi/SSID dan tipe sinyal 4G/5G bisa dibaca)*.
3. Ketuk **2. Izin Usage Access** lalu aktifkan untuk **HP Monitor (Bip 6)** *(opsional, agar pemakaian kuota data harian/bulanan bisa dihitung)*.
4. Ketuk **3. Matikan Hemat Baterai** agar server lokal tetap berjalan stabil saat layar HP mati.
5. *(Opsional)* Isi **Batas Kuota Bulanan (GB)** lalu ketuk **Simpan** jika ingin melihat perkiraan sisa kuota di jam.
6. Buka aplikasi **HP Monitor** di **Amazfit Bip 6** — data HP akan langsung tampil secara *real-time*.

---

## Privasi & Keamanan

- **Tanpa Internet / Cloud:** Aplikasi ini tidak mengirim data apa pun keluar dari HP. Server lokal hanya mengikat ke `127.0.0.1:8766` (hanya bisa diakses dari HP itu sendiri oleh Zepp App).
- **Tanpa Iklan & Pelacakan:** Kode sepenuhnya terbuka dan dapat diaudit langsung.

---

## Lisensi

Dirilis di bawah lisensi [MIT](LICENSE). Bebas digunakan, dimodifikasi, dan dibagikan kembali.
