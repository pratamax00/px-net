# Data Storage — PX-Net

## 1. Lokasi Penyimpanan Lokal

| Berkas | Lokasi | Fungsi |
| :--- | :--- | :--- |
| `px_net_store.json` | `context.filesDir/px_net_store.json` | Konfigurasi utama berversi (`schemaVersion = 1`) |
| `blocklist_cache.txt` | `context.filesDir/blocklist_cache.txt` | Cache daftar domain hasil unduhan blocklist jarak jauh |
| `px-net-update.apk` | `context.cacheDir/updates/` | File sementara unduhan update APK (dibersihkan otomatis saat startup) |

## 2. Skema `PxNetConfig` (`schemaVersion = 1`)

Seluruh pembacaan JSON menggunakan metode defensif (`optString`, `optBoolean`, `optInt`, `optJSONObject`, `optJSONArray`) dengan nilai bawaan aman:

- `schemaVersion`: `Int` (`1`)
- `themeMode`: `"AMOLED"` | `"DARK"` | `"LIGHT"` | `"SYSTEM"`
- `language`: `"id"` | `"en"` | `"zh"`
- `adblockEnabled`: `Boolean` (default `true`)
- `lockdownMode`: `Boolean` (default `false`)
- `blockSystemApps`: `Boolean` (default `false`)
- `dnsPresetId`: `String` (default `"cloudflare"`)
- `customDohUrl`: `String` (mis. `"https://dns.example.com/dns-query"`)
- `customDnsIp`: `String` (mis. `"192.168.1.2"` untuk AdGuard Home / Pi-hole lokal)
- `useCustomDnsIp`: `Boolean` (default `false`)
- `appRules`: Map `packageName -> { blockWifi: Boolean, blockCellular: Boolean }`
- `allowlist`: `List<String>` domain diizinkan
- `denylist`: `List<String>` domain diblokir manual
- `remoteBlocklists`: `List<{ id, name, url, enabled, domainCount, lastUpdatedEpoch }>`
- `wolDevices`: `List<{ id, name, macAddress, broadcastIp, port }>`

## 3. Format Backup `.pxnet`

Ekspor menghasilkan salinan langsung JSON `PxNetConfig` berversi dengan ekstensi `.pxnet`. Impor memvalidasi JSON dan memuat field secara defensif tanpa menghapus default baru jika berasal dari versi lama.

## 4. Yang Tidak Disimpan ke Disk

- **Log DNS real-time** tidak ditulis permanen ke disk demi privasi dan performa I/O.
- **Ikon aplikasi** hanya disimpan sementara di `LruCache` RAM.
