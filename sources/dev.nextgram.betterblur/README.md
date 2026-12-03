# Better Blur

Adjusts the blur strength of glass panels and other blurred surfaces in NextGram.

- Settings: **NextGram → Settings → Plugins → Better Blur**.
- Strength: 1% to 100%, default 50%.
- The value applies immediately; open screens use it right away, and the main panels
  pick it up after the next restart.

## Permissions

- `ui.settings` — adds its settings screen.
- `ui.appearance` — adjusts blur strength. This is a visual-only permission and does
  not read messages, chats or accounts.

## Build

```bash
./gradlew :nextgram-plugin-sdk:compileJava

NGP_KEYSTORE=/path/to/firstparty.jks \
NGP_KEY_ALIAS=nextgram \
NGP_STORE_PASS=... \
NGP_KEY_PASS=... \
docs/plugins/tools/build-ngp.sh \
  ../nextgram-plugins/sources/dev.nextgram.betterblur \
  ../nextgram-plugins/artifacts/dev.nextgram.betterblur-1.0.1.ngp
```

The source lives in the catalog repository so the `source` link in the entry resolves
to the exact code shipped in the package.
