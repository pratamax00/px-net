# Changelog — PX-Net

Semua perubahan penting pada **PX-Net** dicatat di berkas ini.

## [v0.1.0] — 2026-12-09

- **Inisialisasi Ekosistem PX-Net:** Pondasi proyek Android Kotlin + Jetpack Compose (`arm64-v8a`, R8) dengan standar branding 1:1 `PX NET`, 4 tema live (`AMOLED #000000`, `Dark`, `Light`, `System`), 3 bahasa live (`ID`/`EN`/`ZH`), dan 120Hz/144Hz senyap.
- **Local `VpnService` Hybrid Engine:** Firewall per-aplikasi tanpa root (pisah aturan Wi-Fi dan Data Seluler + Mode Lockdown) serta pencegatan paket DNS IPv4/UDP port 53 dengan forwarding **DNS-over-HTTPS (RFC 8484)** dan fallback UDP terproteksi.
- **DNS AdBlocker & Custom Rules:** Filter domain iklan/tracker bawaan, pengunduh blocklist eksternal (format `hosts` dan `||domain^`), Custom Allowlist/Denylist dengan pencocokan subdomain, serta DNS Cache berbasis TTL.
- **Live DNS Log & Statistik:** Pemantauan kueri DNS real-time dengan filter status, pencarian domain, rasio blokir, dan tombol 1-tap blokir/izinkan domain langsung dari log.
- **Network Toolkit:** Perkakas jaringan bawaan mencakup Ping, DNS Lookup, Port Scanner paralel, LAN Subnet Scanner (`/24`), dan Wake-on-LAN (WoL) dengan daftar perangkat tersimpan.
- **Backup `.pxnet` & GitHub Updater:** Penyimpanan konfigurasi JSON berversi (`schemaVersion = 1`) dengan ekspor/impor `.pxnet` serta pembaruan APK otomatis dari GitHub Releases.
