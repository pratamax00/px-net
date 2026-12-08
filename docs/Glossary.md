# Glossary — PX-Net

| Istilah | Arti | Muncul di mana |
| :--- | :--- | :--- |
| `VpnService` | API Android resmi untuk membuat antarmuka jaringan virtual (TUN) lokal tanpa akses root | `PxNetVpnService.kt`, `Architecture.md` |
| `TUN` | Virtual network interface layer-3 tempat paket IPv4/DNS dibaca dan ditulis ulang | `PxNetVpnService.kt` |
| `DoH` | DNS-over-HTTPS (RFC 8484); mengirim kueri DNS biner terenkripsi melalui HTTPS | `DnsForwarder.kt`, `DnsRulesScreen.kt` |
| `NXDOMAIN` | Kode respons DNS (RCODE 3) yang menandakan domain tidak ditemukan/diblokir | `DnsPacketCodec.kt` |
| `Lockdown Mode` | Mode firewall ketat yang memblokir seluruh aplikasi kecuali yang diizinkan | `Domain-Rules.md`, `FirewallScreen.kt` |
| `Blocklist` | Daftar domain iklan/tracker dalam format `hosts` atau Adblock (`\|\|domain^`) | `DomainFilterEngine.kt`, `DnsRulesScreen.kt` |
| `WoL` | Wake-on-LAN; paket UDP Magic Packet (6× `0xFF` + 16× MAC) untuk menyalakan komputer/homeserver | `NetworkToolkit.kt`, `ToolsScreen.kt` |
| `PxNetStore` | Lapisan penyimpanan lokal JSON berversi (`schemaVersion = 1`) dan backup `.pxnet` | `PxNetStore.kt`, `Data-Storage.md` |
| `FloatingUpdateBanner` | Kartu notifikasi pembaruan APK anti-overlap di bawah header Dashboard | `PxCommonUi.kt`, `DashboardScreen.kt` |
