# PRD — PX-Net

## 1. Latar Belakang

Aplikasi firewall dan pemblokir iklan jaringan di Android umumnya penuh iklan, memakai model langganan mahal, berukuran besar, atau memperlambat kecepatan unduh karena melewatkan seluruh trafik data ke user-space. Pengguna *power-user* dan pemilik *homeserver* membutuhkan aplikasi jaringan Android yang ringan, tanpa root, bertema AMOLED `#000000`, mulus di 120Hz/144Hz, serta menggabungkan kontrol firewall per-aplikasi, DNS terenkripsi (DoH), pemblokiran iklan/tracker, log DNS real-time, dan perkakas jaringan lokal dalam satu ekosistem PX Suite.

## 2. Target Pengguna

- Pengguna Android (Android 8–16, non-root) yang ingin mengontrol akses internet aplikasi secara terpisah antara Wi-Fi dan Data Seluler.
- Pengguna peduli privasi yang ingin memblokir iklan/tracker lewat DNS lokal dan DoH tanpa membebani baterai.
- Pengguna *homeserver* / *homelab* yang membutuhkan custom DNS (AdGuard Home / Pi-hole), LAN scanner, port scanner, dan Wake-on-LAN langsung dari HP.

## 3. Ruang Lingkup MVP (`v0.1.0`)

| Area | Fitur Wajib |
| :--- | :--- |
| **Master Protection** | Toggle ON/OFF `PxNetVpnService`, statistik real-time (total query, diblokir, rasio blokir, jaringan aktif), quick-switch profil DNS. |
| **Per-App Firewall** | Toggle blokir Wi-Fi & Data Seluler per aplikasi, Mode Lockdown (whitelist-only), filter aplikasi sistem, pencarian, auto-reapply saat jaringan berpindah. |
| **DNS & AdBlocker** | Upstream DoH (Cloudflare, Cloudflare Family, AdGuard, Quad9, Google, Custom DoH/Homeserver) + fallback UDP, blocklist bawaan + sinkronisasi URL blocklist eksternal, Custom Allowlist/Denylist, TTL DNS Cache. |
| **Live DNS Log** | Daftar kueri DNS real-time (domain, tipe, status, latensi, waktu), filter status, pencarian domain, aksi 1-tap Blokir/Izinkan. |
| **Network Toolkit** | Ping, DNS Lookup, Port Scanner paralel, LAN Subnet Scanner (`/24`), dan Wake-on-LAN (WoL) dengan daftar perangkat tersimpan. |
| **Ekosistem PX** | Logo 1:1 `PX NET`, 4 tema live, 3 bahasa live (`ID`/`EN`/`ZH`), backup/restore `.pxnet`, `GitHubUpdater`. |

## 4. Batasan Teknis

- **1 Slot `VpnService` Android:** Karena berjalan tanpa root menggunakan `VpnService`, PX-Net tidak dapat aktif bersamaan dengan aplikasi VPN lain (WireGuard/Tailscale) pada v0.1.0.
- **Cakupan Log v0.1.0:** Engine Hybrid v0.1.0 mencegat trafik DNS (UDP port 53) dan memblokir paket aplikasi yang dibatasi; koneksi langsung ke IP tanpa DNS pada aplikasi yang diizinkan tidak masuk log DNS.
- **ABI & Target:** Fokus `arm64-v8a`, `minSdk = 26` (Android 8.0), `targetSdk = 35` (Android 15), `compileSdk = 36`.

## 5. Kriteria Rilis v1.0

1. Stabil berjalan di latar belakang 24+ jam tanpa memory leak dan dengan konsumsi baterai minimal.
2. Mendukung DoT (DNS-over-TLS) native dan Quick Settings Tile Android.
3. Sinkronisasi desain penuh di `design/px-net.figcraft` beserta `design/preview.png`.
4. Cakupan unit test inti untuk DNS codec, domain matcher, penyimpanan `.pxnet`, dan updater.
