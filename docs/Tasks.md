# Tasks & Roadmap — PX-Net

## Fase 1 — Pondasi & MVP Lengkap (`v0.1.0`) `[SELESAI]`

- [x] Inisialisasi repositori, `.gitignore`, `LICENSE`, `README.md`, `AGENTS.md`, `CHANGELOG.md`, dan dokumen lengkap `docs/*`.
- [x] Setup Gradle Kotlin DSL (`arm64-v8a`, R8, Compose BOM, JDK 21) dan workflow `.github/workflows/build.yml`.
- [x] Implementasi standar visual PX Suite: Adaptive Icon 1:1 `PX NET`, `PxSplashScreen`, 4 tema live, 3 bahasa live, `PxIcons` tanpa `material-icons-extended`, dan 120Hz senyap.
- [x] Implementasi `PxNetVpnService` (Hybrid Firewall per-app + IPv4/UDP DNS intercept + `DnsPacketCodec` + `DnsForwarder` DoH/UDP + TTL Cache).
- [x] Implementasi `DomainFilterEngine` (built-in blocklist, remote blocklist downloader & parser, custom Allowlist/Denylist dengan subdomain matching).
- [x] Implementasi `DnsLogRepository` & layar **Log** dengan aksi 1-tap Blokir/Izinkan.
- [x] Implementasi `NetworkToolkit` (Ping, DNS Lookup, Port Scanner, LAN Scanner, Wake-on-LAN + perangkat tersimpan).
- [x] Implementasi `PxNetStore` (`schemaVersion = 1`, ekspor/impor `.pxnet`) dan `GitHubUpdater`.
- [x] Unit tests (`DnsPacketCodecTest`, `DomainFilterEngineTest`, `PxNetStoreAndUpdaterTest`).
- [x] Sinkronisasi desain `design/px-net.figcraft` dan ekspor `design/preview.png`.

## Fase 2 — Peningkatan Power-User (`v0.2.0`) `[RENCANA]`

- [ ] Android Quick Settings Tile (toggle proteksi PX-Net langsung dari bilah notifikasi).
- [ ] Dukungan DNS-over-TLS (DoT port 853) dan IPv6 DNS (`AAAA` routing TUN).
- [ ] Auto-start saat boot (`BOOT_COMPLETED` receiver opsional).

## Fase 3 — Menuju `v1.0.0` `[RENCANA]`

- [ ] Jadwal pembaruan otomatis blocklist lewat `WorkManager`.
- [ ] Profil aturan per-jaringan (mis. otomatis ganti ke AdGuard Home saat terhubung ke SSID Wi-Fi rumah).
- [ ] Eksplorasi upstream SOCKS5 / WireGuard opsional untuk kompatibilitas multi-VPN.
