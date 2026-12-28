# Sesame

Unlocks chats that restrict saving and forwarding and saves or copies protected
content.

While enabled, protected chats behave like normal chats: messages can be copied,
forwarded, saved and screenshotted. Sesame also adds two message actions:

- **Save to device** downloads the full photo, video, GIF, sticker, voice note, audio
  or document to the gallery or Downloads.
- **Forward without limits** opens a chat picker and sends a copy of the text or media
  to the chosen chat. The copy has no forward header.

## Settings

- **Unlock restricted chats** enables or disables the client-side unlock.
- **Save to device** shows or hides the save action.
- **Forward without limits** shows or hides the forward action.
- **Send silently** copies without a notification in the destination chat.
- **Reset settings** restores the defaults.

Settings: **NextGram → Settings → Plugins → Sesame**.

## How it works

The plugin uses the `protected.content` host capability. It never turns on by itself:
the install sheet marks it as critical and asks for explicit confirmation. The host
only serves media the signed-in account can already view. Secret chats, scheduled
messages and quick replies are excluded.

The unlock is attached to the plugin lifecycle: disabling or unloading the plugin or
revoking `protected.content` restores the restrictions. Secret chats and folders stay
locked. Forwarding protected messages sends them as copies without a forward header,
so Telegram still applies account and chat rights and can reject the send. Polls,
contacts, paid media and service messages are not copyable.

## Permissions

- `ui.settings` — settings entry.
- `ui.chat` — message actions.
- `messages.read` — message content and media.
- `messages.send` — copied messages.
- `chats.read` — destination chat picker.
- `protected.content` — the protected-content host.

## Requirements

NextGram Android 13.4.6 or newer with the `protected.content` host capability.

## Build

```bash
cd nextgram-plugins/sources/dev.nextgram.sesame
../../../NextGram-android/docs/plugins/tools/build-ngp.sh . out/dev.nextgram.sesame-1.1.0.ngp
```

The build needs the compiled `nextgram-plugin-sdk` and `nextgram-plugin-sdk-android`
modules from the NextGram repository.
