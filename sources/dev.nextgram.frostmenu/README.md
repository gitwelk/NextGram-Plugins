# Frost Menu

Redesigns the message context menu in NextGram. The stock popup becomes a frosted
glass card with a grouped primary block and a floating pill of icon actions.

- Primary block: Forward, Pin and Select by default.
- Icon pill: Reply, Delete, Copy and Edit by default.
- Optional actions: Share, Save to gallery and Save to downloads.
- Optional background blur over messages and the rest of the screen.
- Reactions stay above the menu when the chat supports them.
- Unavailable actions are hidden automatically for the selected message.

## Settings

Open **NextGram → Settings → Plugins → Frost Menu**. Every action can be enabled or
disabled independently, the reactions bar can be hidden, and the background blur can
be turned on or off. Changes apply the next time the menu opens.

## Permissions

- `ui.settings` — adds its settings screen.
- `ui.chat` — supplies the message menu layout. The plugin does not read or send
  message content.

## Build

```bash
./gradlew :nextgram-plugin-sdk:compileJava

NGP_KEYSTORE=/path/to/firstparty.jks \
NGP_KEY_ALIAS=nextgram \
NGP_STORE_PASS=... \
NGP_KEY_PASS=... \
docs/plugins/tools/build-ngp.sh \
  ../nextgram-plugins/sources/dev.nextgram.frostmenu \
  ../nextgram-plugins/artifacts/dev.nextgram.frostmenu-1.0.0.ngp
```

The source lives in the catalog repository so the `source` link in the entry resolves
to the exact code shipped in the package.
