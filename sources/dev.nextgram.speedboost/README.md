# Speed Boost

Speeds up file downloads and uploads in NextGram toward Telegram Premium limits within
Telegram's native connection pool caps (`8` download and `8` upload connections).

## Settings

- **Ускорить скачивание** — enables download acceleration with a slider from `1` to `4`
  (scales chunk size from `256 KB` to `512 KB`, parallel connections from `4` to `8`,
  request window and byte buffer from `4 MB` to `16 MB`).
- **Ускорить отправку** — enables upload acceleration with a slider from `1` to `4`
  (scales parallel connections from `4` to `8`, upload buffer from `10 MB` to `24 MB`,
  and concurrent uploads from `1` to `3`).

The plugin never lowers existing Premium or server-configured parameters and clears its
contribution automatically when disabled, unloaded or revoked.

## Permissions

- `ui.settings` — registers the plugin settings screen.
- `transfer.speed` — controls download and upload speed boost levels through
  `TransferSpeedHost`.
