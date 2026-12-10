# Tasks & Roadmap — PX-Net

## Fase 1 — Pondasi & MVP Lengkap (`v0.1.0`) `[SELESAI]`

- [x] Inisialisasi repositori, `.gitignore`, `LICENSE`, `README.md`, `AGENTS.md`, `CHANGELOG.md`, dan dokumen lengkap `docs/*`.
- [x] Setup Gradle Kotlin DSL (`arm64-v8a`, R8, Compose BOM, JDK 21) dan workflow `.github/workflows/build.yml`.
- [x] Implementasi standar visual PX Suite: Adaptive Icon 1:1 `PX NET`, `PxSplashScreen`, 4 tema live, 3 bahasa live, `PxIcons` tanpa `material-icons-extended`, dan 120Hz senyap.
- [x] Implementasi `PxNetVpnService` (Hybrid Firewall per-app + IPv4/UDP DNS intercept + `DnsPacketCodec` + `DnsForwarder` DoH/UDP + TTL Cache).
- [x] Implementasi `DomainFilterEngine`, `DnsLogRepository`, `NetworkToolkit`, `PxNetStore`, `GitHubUpdater`, unit tests, dan desain FigCraft.

## Fase 2 — Power-User & Homelab Upgrade (`v0.2.0`) `[SELESAI]`

- [x] Android Quick Settings Tile (`PxNetTileService`) dan Auto-Start saat boot (`BootReceiver`).
- [x] Jeda sementara (`5m` / `15m` / `1j`) dengan auto-resume dan aksi notifikasi.
- [x] Dukungan DNS-over-TLS (**DoT port 853**), **Smart Home Wi-Fi SSID Profile**, **Local DNS Rewrites** (synthetic `A` record), dan **Anti-Bypass DoH/Canary**.
- [x] **Screen-Off Firewall** per aplikasi dan penjadwalan **Auto-Sync Blocklist** via native Android `JobScheduler`.
- [x] **Live Speed Meter** (`TrafficStats`) di Dashboard & notifikasi persistent + **Top Blocked Trackers** analytics.
- [x] Upgrade Network Toolkit: **Wi-Fi Signal & Public IP Analyzer**, **HTTP/SSL Certificate Inspector**, dan 1-tap Port Scan dari LAN Scanner.
- [x] Sinkronisasi desain `design/px-net.figcraft` + `design/preview.png` dan unit tests v2.

## Fase 3 — Speed Test & Ping Log (`v0.3.0`) `[SELESAI]`

- [x] Engine **Speed Test** real-time (Ping, Jitter, Download Mbps, Upload Mbps) + **Speedometer Gauge** Canvas AMOLED 120Hz + riwayat 15 uji terakhir.
- [x] **Live Ping Stream** per-paket (`4×`/`6×`/`10×`/`20×`, packet loss %, jitter) + **Riwayat Log Ping** tersimpan (30 sesi, ketuk untuk uji ulang).
- [x] Skema `.pxnet` `v3`, unit tests, dan sinkronisasi `design/px-net.figcraft` + `design/preview.png`.

## Fase 4 — Menuju `v1.0.0` `[RENCANA]`

- [ ] Dukungan routing IPv6 TUN penuh (`AAAA` native IPv6 interface).
- [ ] Statistik pemakaian kuota historis per-aplikasi (`NetworkStatsManager`).
- [ ] Eksplorasi upstream SOCKS5 / WireGuard opsional untuk kompatibilitas multi-VPN.
