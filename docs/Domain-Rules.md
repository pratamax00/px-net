# Domain Rules — PX-Net

Aturan bisnis yang diimplementasikan di kode sumber PX-Net:

## 1. Prioritas Filter Domain (`DomainFilterEngine`)

Setiap permintaan DNS dievaluasi secara berurutan (case-insensitive, trailing dot dihapus):

1. **Custom Allowlist** — Jika domain atau induk domainnya (suffix `.domain`) ada di Allowlist, permintaan **selalu diizinkan**, meskipun ada di Denylist atau Blocklist.
2. **Custom Denylist** — Jika domain atau induk domainnya ada di Denylist, permintaan **diblokir**.
3. **Active Blocklists (Built-in & Remote)** — Jika `adblockEnabled = true` dan domain atau induk domainnya cocok dengan set blocklist aktif, permintaan **diblokir**.
4. **Default** — Diizinkan dan diteruskan ke upstream DNS.

## 2. Aturan Firewall Per-Aplikasi (`PxNetVpnService`)

- Evaluasi dilakukan berdasarkan jenis jaringan aktif (`WIFI` atau `CELLULAR`).
- **Mode Normal:** Aplikasi diblokir jika `blockedWifi` aktif saat jaringan `WIFI`, atau `blockedCellular` aktif saat jaringan `CELLULAR`.
- **Mode Lockdown:** Semua aplikasi non-PX-Net diblokir kecuali yang secara eksplisit diizinkan (memiliki tanda pengecualian / tidak diblokir sesuai aturan lockdown).
- Paket `com.pratamax.pxnet` **tidak pernah diblokir** agar DNS forwarding dan GitHub Updater tetap berfungsi.

## 3. DNS Cache (`DnsForwarder`)

- Balasan DNS positif di-cache di memori dengan batas maksimum `512` entri dan TTL dibatasi antara `30 detik` hingga `600 detik`.
- Jika pengguna mengubah **Allowlist/Denylist**, mengganti **Profil DNS**, atau menyinkronkan **Blocklist**, cache DNS langsung dibersihkan (`clearCache()`) agar perubahan berlaku seketika.

## 4. Log DNS (`DnsLogRepository`)

- Disimpan di memori (ring buffer maksimal `400` entri terbaru) agar pemakaian RAM konstan dan tidak menulis disk terus-menerus.
- Statistik sesi (`totalQueries`, `blockedQueries`, `cachedQueries`) dihitung secara atomik dan dapat di-reset kapan saja.
