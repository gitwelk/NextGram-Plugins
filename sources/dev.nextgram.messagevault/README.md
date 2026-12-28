# Message Vault

Keeps deleted messages and their media in a local vault instead of losing them.

Deleted messages stay in the chat with the configured reduced opacity and a small marker
icon. Text, captions, photos, videos, GIFs, stickers, voice notes and files are stored
when they were already present on the device. The vault has its own settings screen and
an archive that can preview saved media.

## Settings

- **Save deleted messages** turns retention on and off.
- **Deleted message opacity** controls how transparent the retained bubble is.
- **Marker icon** chooses a cross, an eye or a trash icon next to the bubble.
- **Delete after** removes entries automatically after 7, 30, 90 or 365 days, or never.
- **Maximum vault size, MB** removes the oldest entries when the size limit is reached.
  `0` means no size limit.
- **Saved deleted messages** opens the archive with media preview and per-item deletion.
- **Clear vault** removes every saved entry and its media.

Settings: **NextGram → Settings → Plugins → Message Vault**.

## What is saved

- Message text and caption.
- Sender, date, dialog and message type.
- The local media file when Telegram already downloaded it: photos, videos, GIFs,
  stickers, voice notes and documents.
- A media file that was never downloaded, or was removed from the Telegram cache before
  deletion, cannot be recovered. The message metadata is still saved.

Secret chats are excluded. Protected surfaces and scheduled or quick-reply messages are
not captured.

## Storage

The vault lives in the plugin data directory: a SQLite database plus a `ghosts/` media
folder. Uninstalling the plugin with data removed deletes the whole vault. Retention and
size limits are enforced when the policy changes, after every captured message and by a
periodic cleanup.

## Permissions

- `ui.settings` — settings and native archive screens.
- `messages.read` — receives deleted message events.
- `messages.deleted` — keeps deleted messages and reads the local vault.
- `chats.read` — chat titles in the archive.
- `accounts.list` — detects the active account for the archive.

## Requirements

NextGram Android 13.4.6 or newer with the `messages.deleted` host capability.

## Build

```bash
cd nextgram-plugins/sources/dev.nextgram.messagevault
../../../NextGram-android/docs/plugins/tools/build-ngp.sh . out/dev.nextgram.messagevault-1.0.0.ngp
```

The build needs the compiled `nextgram-plugin-sdk` and `nextgram-plugin-sdk-android`
modules from the NextGram repository.
