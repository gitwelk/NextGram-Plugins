# Calculator

Inline calculator for NextGram. Send a command message and the plugin replaces it with
the result, so the answer appears in the same bubble without an extra reply.

```text
.calc 2+2          -> answer: 4
.calc (10+5)*3     -> answer: 45
.calc 2^10         -> answer: 1024
.calc 7/2          -> answer: 3.5
```

## Commands

| Command | Action |
| --- | --- |
| `.calc <expression>` | Evaluate the expression and edit the command message |
| `/calc <expression>` | Same as `.calc` |

Supported syntax:

- `+`, `-`, `*`, `/`, `%` and `^` (or `**`);
- parentheses;
- unary plus and minus;
- decimal numbers and scientific notation;
- `×`, `÷` and `−` are accepted as aliases.

Expressions are parsed locally. The plugin does not evaluate JavaScript and does not
use `eval`.

## Settings

- **Enabled** turns command handling on and off.
- **Reply template** is `answer: {result}` by default. The `{expression}` placeholder
  is also available.
- **Error template** is `error: {error}` by default.
- **Reset defaults** removes every stored setting.

Settings: **NextGram → Settings → Plugins → Calculator**.

## Permissions

- `ui.settings` — adds the settings screen.
- `messages.read` — reads the text of sent messages and receives message events.
- `messages.send` — required by the host for message edits.
- `messages.modify` — edits the command message with the result.
- `messages.automation` — edits from a message event.

Secret chats are excluded by the host. The plugin only edits the user's own outgoing
messages.

## Build

```bash
cd nextgram-plugins/sources/dev.nextgram.calculator
ROOT="$(cd ../../.. && pwd)"
mkdir -p node_modules/@nextgram
ln -sfn "$ROOT/NextGram-android/nextgram-plugin-ts/packages/plugin" \
  node_modules/@nextgram/plugin
node "$ROOT/NextGram-android/nextgram-plugin-ts/packages/cli/dist/cli.js" build .
rm -rf node_modules
```

The build writes `script/main.js`. The release workflow packages it with `plugin.json`
and `assets/`.
