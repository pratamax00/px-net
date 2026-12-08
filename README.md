# PX-Net

Aplikasi **Android No-Root Firewall, DNS AdBlocker, Live DNS Monitor, dan Network Toolkit** open-source yang ringan (`arm64-v8a` + R8), mendukung **4 tema live** (`AMOLED #000000`, `Dark`, `Light`, `System`), **3 bahasa live** (`Indonesia`, `English`, `中文`), dan berjalan mulus di layar **120Hz/144Hz**. Dibangun dengan **Kotlin** + **Jetpack Compose** di atas **Local `VpnService` Hybrid Engine** — melindungi privasi jaringan, memblokir iklan/tracker, serta menyediakan perkakas jaringan lokal tanpa memerlukan akses root.

![PX-Net UI Preview](./design/preview.png)

## Dokumentasi

| Dokumen | Isi |
| :--- | :--- |
| [docs/PRD.md](./docs/PRD.md) | Latar belakang, target pengguna, ruang lingkup MVP, dan batasan teknis |
| [docs/Tasks.md](./docs/Tasks.md) | Riwayat fase pengerjaan, tonggak rilis, dan rencana berikutnya |
| [docs/Architecture.md](./docs/Architecture.md) | Diagram lapisan, arsitektur `VpnService` Hybrid, alur DNS, dan peta file `.kt` |
| [docs/Decisions.md](./docs/Decisions.md) | Architecture Decision Records (`ADR-001` s.d. `ADR-006`) |
| [docs/Domain-Rules.md](./docs/Domain-Rules.md) | Aturan firewall Wi-Fi/Seluler, prioritas Allowlist/Denylist, dan DNS cache |
| [docs/Data-Storage.md](./docs/Data-Storage.md) | Lokasi penyimpanan `PxNetStore`, skema `schemaVersion = 1`, dan backup `.pxnet` |
| [docs/Glossary.md](./docs/Glossary.md) | Daftar istilah teknis dan domain PX-Net |
| [AGENTS.md](./AGENTS.md) | Aturan kerja, invarian wajib, standar logo 1:1 PX Product, dan alur rilis |

---

## Fitur Utama

- **Per-App Firewall (No-Root via `VpnService`)**
  - Blokir akses internet per aplikasi secara terpisah untuk **Wi-Fi** dan **Data Seluler**.
  - Dukungan **Mode Lockdown** (blokir semua kecuali aplikasi yang diizinkan), filter *Aplikasi Sistem*, pencarian instan, dan perubahan aturan otomatis saat jaringan berpindah antara Wi-Fi dan Seluler.
- **DNS-over-HTTPS (DoH) & Ad/Tracker Blocker**
  - Upstream DNS siap pakai: **Cloudflare (`1.1.1.1`)**, **Cloudflare Family**, **AdGuard DNS**, **Quad9**, **Google DoH**, atau **Custom DoH / Homeserver (AdGuard Home / Pi-hole)**.
  - Pemblokiran domain iklan/tracker berbasis daftar bawaan + unduh blocklist jarak jauh (format `hosts` dan Adblock `||domain^`), lengkap dengan **Custom Allowlist & Denylist** serta **DNS Cache (TTL-aware)**.
- **Live DNS & Query Monitor**
  - Pantau permintaan DNS secara real-time (domain, tipe record, status `ALLOWED` / `BLOCKED` / `CACHED`, latensi `ms`, dan waktu).
  - Aksi 1-tap langsung dari log untuk menambahkan domain ke **Denylist** atau **Allowlist**.
- **Network Toolkit (Built-In)**
  - **Ping** (uji latensi & reachability), **DNS Lookup** (resolve IPv4/IPv6), **Port Scanner** (pemindaian port paralel), **LAN Scanner** (deteksi perangkat aktif di subnet Wi-Fi `/24`), dan **Wake-on-LAN (WoL)** dengan daftar perangkat tersimpan.
- **Standar Ekosistem PX**
  - **4 Tema Live** (`AMOLED #000000`, `Dark`, `Light`, `System`), **3 Bahasa Live** (`ID`/`EN`/`ZH`), ekspor/impor konfigurasi `.pxnet`, serta **In-App Updater GitHub Releases**.

---

## Cara Unduh & Pasang

1. Buka halaman [**Releases**](https://github.com/pratamax00/px-net/releases) terbaru.
2. Unduh **`PX-Net-vX.Y.Z.apk`** (Signed Release APK `arm64-v8a`, Android 8–16).
3. Pasang di HP Android kamu dan izinkan permintaan pembuatan profil VPN lokal saat pertama kali mengaktifkan proteksi.
4. Untuk pembaruan berikutnya, gunakan kartu update in-app di Dashboard atau **Setelan → Periksa Pembaruan**.

---

## Dokumentasi Terkait
- [CHANGELOG.md](./CHANGELOG.md) — Riwayat perubahan tiap versi.
- [docs/Tasks.md](./docs/Tasks.md) — Roadmap dan fase pengembangan bertahap.
- [LICENSE](./LICENSE) — Lisensi MIT Open Source.
