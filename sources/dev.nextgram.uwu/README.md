# UwU Mode

Turns outgoing messages into a cute UwU style with a single soft-to-strong slider.

- Settings: **NextGram → Settings → Plugins → UwU Mode**.
- Cuteness level: 1% to 100%, default 50%.
- Five tiers: Subtle (1–20%), Light (21–40%), Medium (41–60%), Strong (61–80%)
  and Maximum (81–100%).
- Adds cute word swaps (`hello` → `hewwo`, `you` → `u`, `cat` → `kitty`, Russian
  `спасибо` → `спасибки`), `r`/`l` → `w` distortion, light stuttering, symbols,
  emoticons and kaomoji.
- A **Preview** button shows the current level on a sample message; **Reset** restores
  50%.

Lower levels add a small ending symbol and a few word swaps. Higher levels increase
letter distortion and stuttering, and add prefixes, sparkles, hearts and faces.

## What stays untouched

- Links, `@mentions`, hashtags, e-mail addresses and phone entities.
- Inline and block code entities and backtick code spans.
- Bot commands at the start of a message.
- Message formatting entities (`bold`, `italic`, `underline`, `spoiler`, quotes and
  similar) are remapped to the transformed text.
- Secret chats never reach the outgoing interceptor.
- Only plain outgoing text is covered by the current NextGram outgoing interceptor;
  media captions and incoming message display are not changed.

## Permissions

- `ui.settings` — adds the settings screen.
- `messages.send` — registers the outgoing message interceptor that rewrites the text
  before it is sent. The plugin never sends messages on its own and does not read chats
  or stored messages.

## Requirements

NextGram Android 13.4.6 or newer.

## Build

```bash
./gradlew :nextgram-plugin-sdk:compileJava :nextgram-plugin-sdk-android:assembleDebug

NGP_KEYSTORE=/path/to/author.p12 \
NGP_KEY_ALIAS=author \
NGP_STORE_PASS=... \
NGP_KEY_PASS=... \
docs/plugins/tools/build-ngp.sh \
  ../nextgram-plugins/sources/dev.nextgram.uwu \
  ../nextgram-plugins/artifacts/dev.nextgram.uwu-1.0.0.ngp
```

The source lives in the catalog repository so the `source` link in the entry resolves
to the exact code shipped in the package. The plugin compiles against SDK API 1 with
`--release 17` and produces a single `classes.dex` with `--min-api 23`.
