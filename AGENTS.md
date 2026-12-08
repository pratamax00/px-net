# AGENTS.md — Aturan Kerja PX-Net

Dokumen ini menjadi panduan wajib bagi manusia maupun AI agent saat mengembangkan repositori **PX-Net** (`pratamax00/px-net`).

## 1. Invarian Wajib

1. **Identitas Visual 1:1 PX Product:** Logo wajib memakai kotak 1:1 latar `#000000`, border `#262626`, monogram geometris `PX` (`#FFFFFF` + `#D4D4D8`), dan wordmark `NET` di bawah sesuai `px-standards/BRAND-GUIDELINES.md`.
2. **4 Tema Live & 3 Bahasa Live:** Default wajib `AMOLED #000000` via `LocalPxColors`; seluruh teks UI wajib melalui `LocalPxStrings` (`id`, `en`, `zh`) tanpa restart.
3. **Tanpa `material-icons-extended`:** Gunakan `material-icons-core` dan tambahkan vektor ringan inline di `ui/components/PxIcons.kt`.
4. **Hemat RAM & APK Ringan:** Fokus ABI `arm64-v8a`, R8 aktif (`isMinifyEnabled = true`, `isShrinkResources = true`), ikon aplikasi memakai `android.util.LruCache`, dan daftar aplikasi di-lazy load.
5. **Anti-Loop `VpnService`:** Setiap soket keluar dari `PxNetVpnService` atau `DnsForwarder` wajib diproteksi via `VpnService.protect()` atau mengecualikan paket `com.pratamax.pxnet` lewat `addDisallowedApplication(packageName)` agar tidak terjadi loop paket.
6. **Keystore Permanen:** Dilarang mem-commit atau menghapus file `.jks`/`.keystore`. Build rilis menggunakan secret `KEYSTORE_BASE64` di GitHub Actions.
7. **Snackbar Instan & Anti-Overlap:** Panggil `currentSnackbarData?.dismiss()` sebelum `showSnackbar()`. Kartu `FloatingUpdateBanner` diletakkan di dalam alur layout di bawah header.

## 2. Struktur Kode

- `app/src/main/java/com/pratamax/pxnet/core/vpn/` — `PxNetVpnService`, `DnsPacketCodec`, `DnsForwarder`, `DomainFilterEngine`, `DnsLogRepository`, `VpnStateHolder`.
- `app/src/main/java/com/pratamax/pxnet/core/tools/` — `NetworkToolkit` (Ping, DNS Lookup, Port Scanner, LAN Scanner, Wake-on-LAN).
- `app/src/main/java/com/pratamax/pxnet/core/storage/` — `PxNetStore` (`schemaVersion = 1`, backup `.pxnet`).
- `app/src/main/java/com/pratamax/pxnet/core/updater/` — `GitHubUpdater`.
- `app/src/main/java/com/pratamax/pxnet/data/` — `InstalledAppRepository` (lazy load + `LruCache`).
- `app/src/main/java/com/pratamax/pxnet/ui/` — `PxNetApp`, `screens/*`, `components/*`, `theme/*`.

## 3. Alur Rilis & Dokumentasi

- Setiap perubahan fitur/bug wajib memperbarui `CHANGELOG.md` dan `docs/Tasks.md`.
- Gunakan Conventional Commits (`feat(vX.Y.Z):`, `fix(vX.Y.Z):`, `docs:`, `perf(vX.Y.Z):`, `design:`).
- Sinkronkan desain UI ke `design/px-net.figcraft` dan ekspor `design/preview.png` setiap ada perubahan tampilan signifikan.
