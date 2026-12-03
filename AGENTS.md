# AGENTS.md — NextGram plugin authoring

Instructions for AI coding agents that build, sign or submit NextGram plugins. Follow
the names and limits exactly: the installer is strict and rejects a package with a clear
`E_*` error instead of guessing.

Read this file before writing code. The full reference is in the NextGram repository:

- [Package format](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/package-format.md)
- [SDK and extension points](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/sdk.md)
- [Theme plugins](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/themes.md)
- [Security model](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/security.md)
- [Distribution and updates](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/distribution.md)

## 1. What you produce

A plugin is one signed `.ngp` package. One package contains exactly one payload kind:

| Kind | Payload | Author writes | Installable in this release |
| --- | --- | --- | --- |
| `code` | `android/dex/classes.dex` | Java or Kotlin compiled to DEX | Yes |
| `theme` | `theme/theme.json` plus assets | JSON palette | Yes, colors only |
| `script` | `script/main.js` | JavaScript bundle | No, returns `E_UNSUPPORTED` |

For a catalog submission you also produce `plugins/<id>/entry.json`, an icon and
optional screenshots in this repository. Never commit a `.ngp`, a keystore or a private
key here.

Target host: NextGram Android 13.4.0, SDK API `1`, `minSdk 23`, `compileSdk 36`.

## 2. Non-negotiable rules

- `id` is lowercase reverse-DNS, 3-128 characters, at least two segments, immutable:
  `^[a-z][a-z0-9]*(\.[a-z0-9][a-z0-9_-]*)+$`. `app.nextgram.*` is reserved.
- `format` is `"ngp"`, `formatVersion` is `1`, `api` is `1`.
- `version` is semver. `versionCode` is a positive integer that must increase on every
  update. The catalog entry and the package manifest must carry the same values.
- A code plugin must list `android` in `platforms` and provide `entrypoints.android`.
- A theme plugin must provide `theme: "theme/theme.json"` and request no permissions.
- Only one `classes.dex`. No `classes2.dex`, no native libraries, no nested archives,
  no executable scripts.
- Limits: package 64 MB, uncompressed total 192 MB, 4096 entries, `classes.dex` 32 MB,
  `theme/theme.json` 256 KB, `plugin.json` 256 KB, 200:1 compression ratio per entry.
- Do not bundle `dev.nextgram.plugin.v1.*` classes. The SDK is `compileOnly`; the host
  provides it at runtime.
- Do not define classes in `java.*`, `javax.*`, `android.*`, `dalvik.*`,
  `org.telegram.*`, `dev.nextgram.plugin.*` or `dev.nextgram.builtin.*`.
- Do not declare Android components: no `Activity`, `Service`, `BroadcastReceiver` or
  `ContentProvider` subclasses. The host owns every component.
- Do not use Android resources or `R.*`. Assets are files under `assets/`, not compiled
  resources. Do not bundle AndroidX for resources; framework views only.
- The entry class must be public, have a public no-arg constructor and extend
  `AbstractNextGramPlugin` (or implement `NextGramPlugin` and all of its methods).
- Request the minimum permissions. Unknown or blocked permissions reject the package.
- Code plugins run as trusted code, not in a sandbox. Never add reflection escapes,
  hidden APIs or dynamic code download.

## 3. Source layout

Code plugin:

```text
my-plugin/
  plugin.json
  assets/
    icon.png
    screenshots/
      main.png
  src/
    com/example/myplugin/
      MyPlugin.java
      MySettings.java
  LICENSE
  README.md
```

Theme plugin:

```text
my-theme/
  plugin.json
  theme/
    theme.json
  assets/
    icon.png
```

The official shell builder copies `plugin.json`, `assets/`, the kind payload and the
optional root `LICENSE`, `CHANGELOG.md`, `README.md` and `i18n/`. Other files in the
source directory are not packaged.

## 4. Manifest

Minimal code plugin:

```json
{
  "format": "ngp",
  "formatVersion": 1,
  "id": "com.example.hello",
  "name": "Hello",
  "version": "1.0.0",
  "versionCode": 1,
  "kind": "code",
  "api": 1,
  "minHost": ">=13.4.0",
  "platforms": ["android"],
  "entrypoints": {
    "android": "com.example.hello.HelloPlugin"
  },
  "description": "Adds a settings screen and a message action.",
  "author": {
    "name": "Example Author"
  },
  "license": "MIT",
  "icon": "assets/icon.png",
  "permissions": ["ui.settings", "ui.chat", "messages.read"]
}
```

Minimal theme plugin:

```json
{
  "format": "ngp",
  "formatVersion": 1,
  "id": "com.example.night",
  "name": "Night",
  "version": "1.0.0",
  "versionCode": 1,
  "kind": "theme",
  "api": 1,
  "minHost": ">=13.4.0",
  "platforms": ["*"],
  "theme": "theme/theme.json",
  "description": "A dark palette with a blue accent.",
  "author": {
    "name": "Example Author"
  },
  "license": "CC-BY-4.0",
  "icon": "assets/icon.png",
  "permissions": []
}
```

Rules that are easy to miss:

- `icon` must be a PNG or WebP under `assets/`, at most 2 MB and 1024x1024. Every
  catalog plugin must ship an icon: the manager shows it in the plugin list and the
  plugin must reuse it with `IconRef.asset("assets/icon.png")` in its settings entry.
- `screenshots` is optional, at most 6 paths, each at most 4 MB.
- `homepage`, `source` and `support` must start with `https://`.
- `update` is accepted but ignored. The catalog index is the update source.
- `localization` is validated but the manager does not display it yet.
- `i18n/<locale>.json` is accepted in the package, but the host does not resolve those
  strings yet. Use plain `LocalizedText.of(...)` text.
- `dependencies` and `conflicts` are enforced at install. A required dependency must be
  installed, enabled and inside its semver range; a conflict with an installed plugin
  blocks installation. `provides` is metadata only.
- JSON duplicate keys are rejected. Unknown fields are ignored.

### Permissions

Implemented and enforced in this release:

| Permission | Risk | Unlocks |
| --- | --- | --- |
| `ui.settings` | low | Settings entry |
| `ui.appearance` | low | Blur strength, avatar shape and code palettes through `AppearanceHost` |
| `ui.chat` | medium | Message actions and chat toolbar actions |
| `messages.read` | high | Message text, message snapshots, `MessageEvent` |
| `chats.read` | medium | `chats()` calls |
| `accounts.list` | low | `accounts()` calls |
| `messages.send` | high | Outgoing message interceptor |
| `clipboard.write` | low | `ui().copyToClipboard(...)` |

Other catalogue entries (`ui.chatlist`, `ui.profile`, `ui.drawer`, `ui.composer`,
`messages.modify`, `messages.background`, `users.read`, `contacts.read`, `media.read`,
`media.write`, `notifications.read`, `notifications.manage`, `accounts.switch`,
`telegram.actions`, `network`, `clipboard.read`, `location`, `background`) are accepted
by the verifier but have no host API in this release. Requesting them gives no
capability; do not request them in a new plugin.

Blocked and rejected: `secret_chats`, `passcode`, `payments`, `calls`.

`messages.background` is critical and requires an explicit confirmation if it is ever
used. It is not needed for `PluginScheduler` work in this release.

## 5. Code API

Entry point:

```java
package com.example.hello;

import dev.nextgram.plugin.v1.AbstractNextGramPlugin;
import dev.nextgram.plugin.v1.Permissions;
import dev.nextgram.plugin.v1.PluginContext;
import dev.nextgram.plugin.v1.ui.IconRef;
import dev.nextgram.plugin.v1.ui.LocalizedText;
import dev.nextgram.plugin.v1.ui.MessageAction;
import dev.nextgram.plugin.v1.ui.SettingsEntry;

public final class HelloPlugin extends AbstractNextGramPlugin {

    @Override
    public void onLoad(PluginContext context) {
        context.contributions().addSettingsEntry(
                SettingsEntry.builder("main")
                        .title(LocalizedText.of("Hello"))
                        .subtitle(LocalizedText.of("Greeting options"))
                        .icon(IconRef.asset("assets/icon.png"))
                        .screen(HelloSettings::new)
                        .build()
        );

        context.contributions().addMessageAction(
                MessageAction.builder("hello")
                        .title(LocalizedText.of("Say hello"))
                        .icon(IconRef.host("msg_info"))
                        .permission(Permissions.MESSAGES_READ)
                        .handler((action, message) ->
                                action.ui().showToast("Hello, " + message.senderName()))
                        .build()
        );
    }
}
```

Settings screen:

```java
package com.example.hello;

import dev.nextgram.plugin.v1.ui.AbstractSettingsScreen;
import dev.nextgram.plugin.v1.ui.SettingsContext;
import dev.nextgram.plugin.v1.ui.SettingsSpec;

public final class HelloSettings extends AbstractSettingsScreen {

    @Override
    public CharSequence title() {
        return "Hello";
    }

    @Override
    public SettingsSpec build(SettingsContext context) {
        return SettingsSpec.builder()
                .section("general", "Greeting")
                .textRow("greeting", "Greeting text", "Hello")
                .switchRow("include_name", "Include sender name", true)
                .sliderRow("scale", "Scale", 1, 50, 100)
                .buttonRow("preview", "Preview", settings ->
                        settings.ui().showToast(settings.preferences()
                                .getString("greeting", "Hello") + ", NextGram!"))
                .infoRow("Built with the NextGram plugin SDK.")
                .build();
    }
}
```

Available context services:

- `info()`, `host()`, `storage()`, `scheduler()`, `logger()`, `ui()`, `permissions()`;
- `accounts()`, `chats()`, `messages()` read-only;
- `contributions()`, `events()`, `interceptors()`, `services()`.

`require(AppearanceHost.class)` returns the appearance host and requires
`ui.appearance`. Any other host type throws `UnsupportedOperationException`. Do not
call the other hosts.

`AppearanceHost` controls:

- blur: `blurStrength()`, `setBlurStrength(int)`, `resetBlurStrength()`;
- avatar shape: `avatarShape()`, `setAvatarShape(int)`, `resetAvatarShape()` with
  `AVATAR_SHAPE_CIRCLE`, `AVATAR_SHAPE_SQUIRCLE`, `AVATAR_SHAPE_ROUNDED` and
  `AVATAR_SHAPE_SQUARE`;
- palette: `applyPalette(AppearancePalette)`, `resetPalette()`, `hasPalette()`. Build a
  palette from semantic tokens such as `AppearancePalette.WINDOW_BACKGROUND`,
  `AppearancePalette.CHAT_BUBBLE_IN` and `AppearancePalette.ACCENT`. Tokens match
  `theme/theme.json`. A code palette and a theme plugin are mutually exclusive; the
  most recent apply wins.

Snapshots are plain Java objects:

- `MessageSnapshot`: `account()`, `dialogId()`, `messageId()`, `date()`, `senderId()`,
  `senderName()`, `outgoing()`, `kind()`, `text()`, `caption()`, `entities()`,
  `secret()`. `text()` and `caption()` are nullable and require `messages.read`.
- `DialogSnapshot`: `account()`, `dialogId()`, `title()`, `group()`, `channel()`,
  `secret()`.
- `AccountSnapshot`: `id()`, `displayName()`, `active()`.

Read methods are `chats().getDialog(...)`, `chats().getDialogs(account, limit)`,
`messages().getMessage(...)`, `messages().getMessages(...)` and
`messages().searchMessages(...)`. Limits are clamped: dialogs and messages 100, search
50. Reads are in-memory only and never trigger a network history load.

Contributions:

- `addSettingsEntry(SettingsEntry)` requires `ui.settings`;
- `addMessageAction(MessageAction)` and `addChatToolbarAction(ChatToolbarAction)`
  require `ui.chat`, plus the action's own `permission` when set;
- `Registration.close()` removes the contribution immediately.

Events:

- `AppLifecycleEvent`, `AccountEvent`, `ChatOpenedEvent`, `ChatClosedEvent`,
  `MessageEvent`, `MessageSendFailedEvent`, `ThemeChangedEvent`, `PluginStateEvent`.
- `subscribe(MessageEvent.class, ...)` requires `messages.read`.
- Listeners run on the plugin's serial background executor. Use
  `scheduler().runOnMain(...)` before touching UI.
- Events are read-only. Secret chats are filtered out.

Outgoing interceptor:

```java
context.interceptors().addOutgoingMessageInterceptor(message -> {
    if (message.text().contains("foo")) {
        message.setText(message.text().replace("foo", "bar"));
    }
});
```

It requires `messages.send`, runs synchronously and must return within 50 ms. Only plain
text is covered. Secret chats are excluded.

Storage and scheduling:

- `storage().global()` and `storage().account(account)` return `PluginPreferences`.
- `storage().filesDir()` and `cacheDir()` are plugin-private.
- `scheduler().runOnMain(...)`, `runOnBackground(...)`, `schedule(...)`,
  `schedulePeriodic(...)`; the minimum period is 15 minutes. Tasks stop when the plugin
  is disabled.

Threading and budgets:

- `onLoad`, `onStart`, `onStop`, `onUnload`, settings callbacks and action handlers run
  on the main thread.
- `onLoad` must finish within 500 ms; other lifecycle callbacks within 100 ms.
- UI calls off the main thread throw `WrongThreadException`.
- Do not log message contents, phone numbers or tokens. Log tag is `ngp/<plugin-id>`.

Not available in this release: contacts, media, notifications, Telegram actions, send /
edit / delete, account switching, custom Android screens, `AndroidHost`, the test SDK
and the script SDK. Do not work around this with reflection or `org.telegram.*` imports.

## 6. Theme plugin

`theme/theme.json`:

```json
{
  "formatVersion": 1,
  "base": "dark",
  "colors": {
    "window.background": "#0E1117",
    "window.backgroundGray": "#0A0D12",
    "actionBar.background": "#0E1117",
    "actionBar.text": "#F5F7FA",
    "chat.background": "#0A0D12",
    "chat.bubbleIn": "#1A1F27",
    "chat.bubbleOut": "#2B5CFF",
    "chat.bubbleTextIn": "#F5F7FA",
    "chat.bubbleTextOut": "#FFFFFF",
    "text.primary": "#F5F7FA",
    "text.secondary": "#8B93A1",
    "text.disabled": "#5B6472",
    "accent": "#6D8BFF",
    "divider": "#1F2630",
    "link": "#6D8BFF",
    "button.background": "#2B5CFF",
    "button.text": "#FFFFFF",
    "badge": "#FF5C5C",
    "dialog.background": "#151A22",
    "dialog.text": "#F5F7FA",
    "notification.background": "#151A22",
    "selection.background": "#243044",
    "danger": "#FF5C5C",
    "warning": "#F2B84B",
    "success": "#4CC38A"
  }
}
```

- `base` is `light`, `dark` or `amoled` and supplies defaults for missing tokens.
- Colors are `#RRGGBB` or `#AARRGGBB`.
- Unknown token names are ignored with a warning.
- The full token set is these 25 names plus `chat.service`. A theme may declare any
  subset.
- `wallpaper`, `fonts` and `icons` are accepted and validated but not applied in this
  release. Do not promise them in the catalog description.
- One theme plugin is active at a time. Apply and revert are immediate; no restart.
- Low-contrast text produces a preview warning. Fix the palette instead of ignoring it.

## 7. Build and sign

From the NextGram repository root:

```bash
./gradlew :nextgram-plugin-sdk:compileJava
docs/plugins/tools/build-ngp.sh path/to/my-plugin out/my-plugin-1.0.0.ngp
```

- The shell builder compiles Java sources only. For Kotlin, use your own Gradle build
  that runs D8 with `--min-api 23`, bundles `kotlin-stdlib` and produces exactly
  `android/dex/classes.dex`, then sign the ZIP as JAR.
- The builder uses the newest Android build-tools and `platforms/android-36/android.jar`.
- Without `NGP_KEYSTORE` it creates a temporary development key under the source
  directory. That key must not be used for a catalog release.
- Sign a release with a stable author key:

```bash
NGP_KEYSTORE=/secure/author.p12 \
NGP_KEY_ALIAS=author \
NGP_STORE_PASS=... \
NGP_KEY_PASS=... \
docs/plugins/tools/build-ngp.sh path/to/my-plugin out/my-plugin-1.0.0.ngp
```

- The verifier accepts RSA 2048+ or EC P-256+ with SHA-256, exactly one signer. The
  shell builder signs RSA with `jarsigner`.
- Verify before publishing:

```bash
jarsigner -verify out/my-plugin-1.0.0.ngp
```

- `--unsigned` is for developer-mode testing only. Release builds reject unsigned
  packages outside developer mode.
- First-party `dev.nextgram.*` plugins are released by the `release-plugin` workflow.
  It compiles the SDK, signs with the `FIRSTPARTY_KEYSTORE_BASE64` secret, commits the
  version bump, creates the GitHub Release and rebuilds the index. A merged
  `versionCode` increase is detected by `auto-release-plugin`, and a pushed
  `dev.nextgram.<id>-v<version>` tag is handled by `tag-release-plugin`; both
  dispatch the same workflow automatically. Do not sign a first-party release with a
  local temporary key.

## 8. Test on a device

1. Build and install the debug app.
2. Open the `.ngp` from **Plugins → Install from file** or a file manager.
3. Check the preview: id, version, permissions, signing key fingerprint, icon.
4. Install, restart NextGram when the code plugin asks for it, then check settings and
   actions.
5. Disable and re-enable, uninstall with and without keeping data, and deny a permission
   to confirm the plugin handles `PermissionDeniedException`.
6. Inspect logs: `adb logcat -s 'ngp/<plugin-id>'`.
7. Confirm secret chats never show the contributions.

Common causes of a failed load: missing public no-arg constructor, class name mismatch
with `entrypoints.android`, a bundled SDK class, a bundled Android resource, or DEX built
for the wrong API level.

## 9. Submit to the catalog

1. Copy `templates/entry.json` to `plugins/<id>/entry.json`.
2. Set the same `id`, `name`, `version` and `versionCode` as `plugin.json`.
3. Add `icon.png` or `icon.webp` and optional screenshots under `plugins/<id>/`.
4. Set `source` to the HTTPS repository at the released commit and keep a valid SPDX
   `license`.
5. Add the release:

```json
{
  "version": "1.0.0",
  "versionCode": 1,
  "tag": "com.example.hello-v1.0.0",
  "asset": "com.example.hello-1.0.0.ngp"
}
```

6. Run:

```bash
python3 tools/validate_catalog.py
```

7. Open a pull request with the template. Do not attach the `.ngp` to the pull request.
8. After merge, publish the GitHub Release in this repository with the exact tag and
   asset name. The `publish-index` workflow downloads assets from this repository, not
   from your fork, and rebuilds `catalog/index.json` and `catalog/index.sig`.
   First-party `dev.nextgram.*` plugins use the `release-plugin` workflow instead; it
   bumps the version, builds and signs the package, creates the release and runs
   `publish-index` in one run.

Catalog entry limits: `name` 1-64, `summary` 1-200, at most 10 tags, at most 10 authors,
icon at most 2 MB, screenshots at most 6 and 4 MB each, `presentation.accent` is
`#RRGGBB`, `presentation.cover` is PNG or WebP. Unknown entry fields fail validation.

Updates: publish a new release with a higher `versionCode`, the same plugin `id` and the
same signing key. A different key is rejected as `E_KEY_MISMATCH`; the user must
uninstall first. The app shows the permission diff and never installs silently.

## 10. Rejection codes

| Code | Usual cause |
| --- | --- |
| `E_MANIFEST` | Missing field, wrong type, invalid ID, duplicate permission |
| `E_FORMAT` | `formatVersion` is not `1` |
| `E_PERMISSION` | Unknown or blocked permission, permission on a theme |
| `E_PLATFORM` | Code plugin without `android` in `platforms` |
| `E_PAYLOAD` | Missing `classes.dex`, `theme/theme.json` or `script/main.js` |
| `E_DEX` | Bad DEX magic, version outside `035`-`039`, more than one DEX |
| `E_SIGNATURE` | Missing, invalid or cross-key signature |
| `E_UNSIGNED` | Unsigned package outside developer mode |
| `E_KEY_MISMATCH` | Update signed by a different key |
| `E_DOWNGRADE` | `versionCode` is not higher than the installed one |
| `E_TOO_LARGE` | Package, entry, asset or ratio limit exceeded |
| `E_UNSAFE_PATH` | `..`, absolute path, backslash, symlink, duplicate or non-NFC name |
| `E_DUPLICATE_ENTRY` | The same ZIP entry appears twice |
| `E_UNSUPPORTED` | Script package in this release |
| `E_UNSUPPORTED_API` | `api` is not `1` or `minHost` excludes 13.4.0 |
| `E_THEME` | Invalid token name, color or theme asset |

## 11. Definition of done

- [ ] `plugin.json` matches the schema and the catalog entry exactly.
- [ ] The entry class is public, has a no-arg constructor and extends
      `AbstractNextGramPlugin`.
- [ ] Only implemented APIs and permissions are used.
- [ ] The dashboard, settings and actions work after a restart.
- [ ] Permission denial is handled without a crash.
- [ ] No secret chats, no Android components, no resources, no native code.
- [ ] The package is signed with the author key and `jarsigner -verify` passes.
- [ ] `python3 tools/validate_catalog.py` passes.
- [ ] The release tag and asset name match `entry.json`, and the asset is attached to a
      release in this repository.
- [ ] No keys, keystores or `.ngp` files are committed.
