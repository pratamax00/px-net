# Architecture — PX-Net

## 1. Diagram Lapisan

```text
+-------------------------------------------------------------------+
|                        UI Layer (Compose)                         |
|  PxNetApp | DashboardScreen | FirewallScreen | DnsRulesScreen     |
|  LogsScreen | ToolsScreen | SettingsScreen | PxCommonUi | Theme   |
+---------------------------------+---------------------------------+
                                  | StateFlow / Callbacks
+---------------------------------v---------------------------------+
|                        Core Domain Layer                          |
|  VpnStateHolder | DomainFilterEngine | DnsLogRepository           |
|  NetworkToolkit | InstalledAppRepository (LruCache)               |
+---------------------------------+---------------------------------+
                                  |
+---------------------------------v---------------------------------+
|                    Engine & Platform Layer                        |
|  PxNetVpnService (VpnService + NetworkCallback + TUN loop)        |
|  DnsPacketCodec (IPv4/UDP/DNS) | DnsForwarder (DoH + UDP + Cache) |
|  PxNetStore (.pxnet JSON v1)   | GitHubUpdater (Releases API)     |
+-------------------------------------------------------------------+
```

## 2. Alur Inti `VpnService` Hybrid

1. **Pembuatan TUN (`PxNetVpnService`):**
   - Mendaftarkan alamat virtual `10.111.222.1/32` dan DNS virtual `10.111.222.2`.
   - Menambahkan rute khusus `10.111.222.2/32` (trafik DNS selalu masuk TUN).
   - Untuk firewall per-aplikasi: aplikasi yang diblokir pada jaringan aktif (Wi-Fi / Seluler) ditambahkan ke TUN dengan rute `0.0.0.0/0` (blackhole untuk paket non-DNS), sedangkan paket `com.pratamax.pxnet` selalu dikecualikan (`addDisallowedApplication`) agar tidak terjadi loop.
2. **Pencegatan DNS:**
   - Loop pembacaan TUN membaca paket IPv4 UDP tujuan port `53` (`10.111.222.2:53`).
   - `DnsPacketCodec` mengekstrak `transactionId`, `domain`, dan `qType`.
   - `DomainFilterEngine` mengevaluasi urutan prioritas: **Allowlist → Denylist → Blocklist**.
   - Jika diblokir: `DnsPacketCodec` langsung menyusun balasan `NXDOMAIN` / `0.0.0.0` (latensi `<1 ms`) dan menulis balik ke TUN.
   - Jika diizinkan: `DnsForwarder` mengecek **TTL Cache**, lalu meneruskan via **DoH (RFC 8484)** atau **UDP terproteksi** dan menulis paket balasan IPv4/UDP ke TUN.
3. **Perpindahan Jaringan:**
   - `ConnectivityManager.NetworkCallback` mendeteksi perubahan Wi-Fi ↔ Seluler dan otomatis menerapkan ulang aturan firewall per-aplikasi.

## 3. Peta Berkas Utama

| Paket | Berkas | Tanggung Jawab |
| :--- | :--- | :--- |
| `com.pratamax.pxnet` | `MainActivity.kt` | Edge-to-edge, 120Hz senyap, izin VPN & notifikasi, cleanup cache update |
| `core/vpn/` | `PxNetVpnService.kt`, `DnsPacketCodec.kt`, `DnsForwarder.kt`, `DomainFilterEngine.kt`, `DnsLogRepository.kt`, `VpnStateHolder.kt` | Mesin VPN lokal, codec paket IPv4/UDP/DNS, DoH/UDP forwarder, filter domain, state reaktif |
| `core/tools/` | `NetworkToolkit.kt` | Ping, DNS Lookup, Port Scanner, LAN Scanner, Wake-on-LAN |
| `core/storage/` | `PxNetStore.kt` | Persistensi JSON `schemaVersion = 1` dan ekspor/impor `.pxnet` |
| `core/updater/` | `GitHubUpdater.kt` | Pengecekan rilis GitHub, ringkasan changelog, unduhan APK + FileProvider |
| `data/` | `InstalledAppRepository.kt` | Lazy load aplikasi terinstall + `LruCache` ikon |
| `ui/` | `PxNetApp.kt`, `screens/*`, `components/*`, `theme/*` | Navigasi 5 tab, 4 tema live, 3 bahasa live, ikon vektor inline |
