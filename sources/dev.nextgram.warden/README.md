# Warden

Chat admin commands for NextGram. Warden watches group messages for command
prefixes, checks that the signed-in account may restrict members and edits its own
reply with the result.

## Commands

| Command | Action |
| --- | --- |
| `.mute [duration] [@user\|id]` | Mute the replied, mentioned or explicit member. Without a duration the configured default is used. |
| `.unmute [@user\|id]` | Remove a mute |
| `.ban [duration] [@user\|id]` | Ban the replied, mentioned or explicit member; without a duration the ban is permanent |
| `.unban [@user\|id]` | Remove a ban |
| `.kick [@user\|id]` | Remove the member from the group |
| `.help` | Show the command list |

Durations accept `s`, `m`, `h`, `d` and `w`, for example `30m`, `2h`, `5d` or `1w`.
The host accepts 30 seconds to 366 days. A duration may come before or after the target,
so `.mute 2h @user` and `.mute @user 2h` are equivalent. `@ user` with a space also
works. The target is chosen in this order: the replied message, `@username`, a numeric
user id. The command sender is never a target.

`/` works as a prefix as well as `.`.

## Replies

The plugin edits the command message itself with the final text, so no extra message
appears in the chat. Defaults are English and can be changed in the plugin settings:

- `User {user} muted for {duration}`
- `User {user} unmuted`
- `User {user} banned`
- `User {user} banned for {duration}`
- `User {user} unbanned`
- `User {user} kicked`

Placeholders: `{user}` is the numeric user id, `{name}` is the display name and
`{duration}` is the formatted duration. `{error}` is available in the error template.

## Settings

- **Enabled** turns command handling on and off.
- **Default mute duration** is used by `.mute` without an argument, `1h` by default.
- **Only admins can run commands** ignores commands from regular members.
- Reply templates and the error message are editable text rows.
- **Reset defaults** removes every stored setting.

Settings: **NextGram → Settings → Plugins → Warden**.

## Permissions

- `ui.settings` — adds the settings screen.
- `messages.read` — reads incoming command messages and replies.
- `messages.send` — required by the host for message edits.
- `messages.modify` — edits the command message with the result.
- `messages.automation` — sends replies from a message event.
- `chats.read` — reads dialog type and the account's admin rights.
- `chats.members.read` — resolves `@username` and checks that the command sender is an admin.
- `chats.admin` — mute, ban and kick members.

The signed-in account must also hold the matching Telegram admin right in the group.
The plugin never bypasses server restrictions.

## Build

```bash
cd nextgram-plugins/sources/dev.nextgram.warden
mkdir -p node_modules/@nextgram
ln -sfn ../../../../NextGram-android/nextgram-plugin-ts/packages/plugin \
  node_modules/@nextgram/plugin
node ../../../../NextGram-android/nextgram-plugin-ts/packages/cli/dist/cli.js build .
rm -rf node_modules
```

The build writes `script/main.js`. The release workflow packages it with `plugin.json`
and `assets/`.

## Troubleshooting

The plugin log shows one line per command:

```text
warden mute: message=123 reply=122 outgoing=true dialog=-1001234567890
```

`reply=0` means the host did not expose the replied message id. Host errors, including
Telegram error texts, are written into the command message instead of failing silently.

## Limitations

Commands are handled only while the NextGram process is alive; a killed process does
not replay missed commands. Secret chats are excluded. `@username` resolution and sender
checks scan up to the first 1000 members. Telegram supports per-member restrictions only
in supergroups, so mute and ban upgrade a basic group to a supergroup first, exactly like
the stock client. `.kick` works everywhere; in a basic group it can also trigger the
upgrade.
