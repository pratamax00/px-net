# Architecture Decision Records — PX-Net

## ADR-001 — Memilih Hybrid `VpnService` Pure Kotlin untuk v0.1.0

- **Konteks:** Full L3/L4 user-space packet forwarding membutuhkan native library C/Rust/Go yang menambah ukuran APK, kompleksitas build, dan overhead CPU saat unduhan berkecepatan tinggi.
- **Keputusan:** Menggunakan `VpnService` Pure Kotlin Hybrid: hanya trafik DNS (`10.111.222.2:53`) dan aplikasi yang diblokir firewall yang diarahkan ke TUN.
- **Konsekuensi:** APK tetap sangat ringan (~2–3 MB), kecepatan internet aplikasi yang diizinkan 0% bottleneck, dan baterai irit. Log v0.1.0 berfokus pada permintaan DNS.

## ADR-002 — DoH Wireformat (RFC 8484) via `HttpsURLConnection`

- **Konteks:** Banyak jaringan publik/ISP memblokir atau membajak DNS UDP port 53 standar.
- **Keputusan:** Mengirim payload DNS biner langsung ke endpoint DoH (`application/dns-message`) tanpa library HTTP berat, sekaligus menyediakan fallback UDP port 53 untuk DNS lokal (seperti AdGuard Home/Pi-hole LAN).
- **Konsekuensi:** Zero tambahan dependensi jaringan pihak ketiga (ukuran APK minimal) dan kompatibel penuh dengan DNS publik maupun homeserver lokal.

## ADR-003 — Pencegahan Loop VPN

- **Konteks:** Soket DNS keluar dari `PxNetVpnService` dapat tersedot kembali ke interface TUN jika tidak dikecualikan.
- **Keputusan:** Mengecualikan `context.packageName` lewat `VpnService.Builder.addDisallowedApplication()` dan memproteksi soket UDP lewat `VpnService.protect()`.
- **Konsekuensi:** Trafik internal PX-Net tidak pernah loop, sementara aplikasi lain tetap terjaga.

## ADR-004 — Penyimpanan JSON Berversi `.pxnet` (`schemaVersion = 1`)

- **Konteks:** Konfigurasi firewall, custom DNS, allowlist/denylist, dan perangkat WoL perlu mudah dicadangkan dan dipindahkan antar HP.
- **Keputusan:** Menggunakan file JSON lokal (`px_net_store.json`) dengan `schemaVersion = 1` dan pembacaan defensif (`opt*`), serta format backup `.pxnet`.
- **Konsekuensi:** Tidak membutuhkan migrasi skema SQLite yang rapuh dan 100% selaras dengan standar `PxStore` di `PX-Clone`.

## ADR-005 — Tanpa `material-icons-extended`

- **Konteks:** `material-icons-extended` menambah ribuan kelas vektor yang membengkakkan APK dan memperlambat kompilasi R8.
- **Keputusan:** Menggunakan `material-icons-core` dan mendefinisikan ikon khusus di `ui/components/PxIcons.kt`.
- **Konsekuensi:** Ukuran APK tetap di bawah 4 MB dan build CI jauh lebih cepat.

## ADR-006 — Lazy Load Aplikasi + `LruCache` Ikon

- **Konteks:** Memuat ratusan aplikasi dan ikon drawable sekaligus saat startup memperlambat waktu buka dan memakan RAM besar.
- **Keputusan:** Daftar aplikasi hanya dimuat saat tab Firewall dibuka, dengan cache ikon dibatasi `android.util.LruCache(120)`.
- **Konsekuensi:** Startup instan dan pemakaian memori tetap datar.
