# Changelog — PX-Net

Semua perubahan penting pada **PX-Net** dicatat di berkas ini.

## [v0.3.0] — 2026-12-11

- **Speed Test + Speedometer AMOLED 120Hz:** Pengujian kecepatan internet real-time (Ping, Jitter, Unduh, dan Unggah via Cloudflare Edge) lengkap dengan dial **Speedometer Canvas** animasi mulus, metrik ringkas, serta penyimpanan 15 riwayat uji terakhir.
- **Live Ping Stream & Riwayat Log Ping:** Pemantauan paket Ping secara langsung per-paket (`#seq`, IP, RTT `ms`, timeout, packet loss %, min/avg/max/jitter) dengan pilihan jumlah paket (`4×` / `6×` / `10×` / `20×`), tombol hentikan, dan 30 riwayat log Ping tersimpan (ketuk untuk uji ulang instan).
- **Skema Penyimpanan v3 & Desain FigCraft:** Pembaruan skema `.pxnet` (`schemaVersion = 3`, kompatibel mundur v1/v2) untuk menyimpan riwayat Speed Test & Log Ping serta sinkronisasi `design/px-net.figcraft` + `design/preview.png`.

## [v0.2.0] — 2026-12-09

- **Quick Settings Tile & Auto-Start Boot:** Toggle PX-Net langsung dari bilah Quick Settings Android (`PxNetTileService`), dukungan auto-start saat perangkat menyala (`BootReceiver`), dan **Jeda Sementara (`5m` / `15m` / `1j`)** dengan pemulihan otomatis.
- **DNS-over-TLS (DoT 853), Smart Home Wi-Fi & DNS Rewrites:** Tambahan protokol **DoT (RFC 7858 port 853)** di samping DoH/UDP, pengalihan otomatis ke DNS lokal Homeserver saat terhubung ke SSID Wi-Fi rumah, **Local DNS Rewrites** (`jellyfin.home → 192.168.x.x`), serta **Anti-Bypass DoH/Canary**.
- **Screen-Off Firewall & Auto-Sync Blocklist:** Aturan blokir khusus saat layar mati (`ACTION_SCREEN_OFF`) per aplikasi serta penjadwalan auto-sync blocklist setiap 3 hari lewat `JobScheduler` native Android (0 KB dependensi tambahan).
- **Live Speed Meter & Top Blocked Analytics:** Indikator kecepatan unduh/unggah real-time (`TrafficStats`) di Dashboard dan notifikasi persistent, ditambah peringkat Top 5 tracker paling sering diblokir.
- **Upgrade Network Toolkit:** Tambahan **Wi-Fi Signal & Public IP Analyzer**, **HTTP/SSL Certificate Inspector** (status kode, latensi, issuer, sisa masa berlaku SSL), dan aksi 1-tap Port Scan langsung dari hasil **LAN Scanner**.
- **Skema Penyimpanan v2 & Desain FigCraft:** Pembaruan skema `.pxnet` (`schemaVersion = 2`, kompatibel mundur dengan v1) dan sinkronisasi desain `design/px-net.figcraft` + `design/preview.png`.

## [v0.1.0] — 2026-12-09

- **Inisialisasi Ekosistem PX-Net:** Pondasi proyek Android Kotlin + Jetpack Compose (`arm64-v8a`, R8) dengan standar branding 1:1 `PX NET`, 4 tema live (`AMOLED #000000`, `Dark`, `Light`, `System`), 3 bahasa live (`ID`/`EN`/`ZH`), dan 120Hz/144Hz senyap.
- **Local `VpnService` Hybrid Engine:** Firewall per-aplikasi tanpa root (pisah aturan Wi-Fi dan Data Seluler + Mode Lockdown) serta pencegatan paket DNS IPv4/UDP port 53 dengan forwarding **DNS-over-HTTPS (RFC 8484)** dan fallback UDP terproteksi.
- **DNS AdBlocker & Custom Rules:** Filter domain iklan/tracker bawaan, pengunduh blocklist eksternal (format `hosts` dan `||domain^`), Custom Allowlist/Denylist dengan pencocokan subdomain, serta DNS Cache berbasis TTL.
- **Live DNS Log & Statistik:** Pemantauan kueri DNS real-time dengan filter status, pencarian domain, rasio blokir, dan tombol 1-tap blokir/izinkan domain langsung dari log.
- **Network Toolkit:** Perkakas jaringan bawaan mencakup Ping, DNS Lookup, Port Scanner paralel, LAN Subnet Scanner (`/24`), dan Wake-on-LAN (WoL) dengan daftar perangkat tersimpan.
- **Backup `.pxnet` & GitHub Updater:** Penyimpanan konfigurasi JSON berversi (`schemaVersion = 1`) dengan ekspor/impor `.pxnet` serta pembaruan APK otomatis dari GitHub Releases.
