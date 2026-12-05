# Warden

Chat admin commands for NextGram: mute, ban and kick members with durations, editable
English replies and a configurable default mute.

- `.mute [duration] [@user|id]` — mute the replied or mentioned member; without a
  duration the configured default is used.
- `.unmute`, `.ban`, `.unban`, `.kick` — the matching admin actions.
- `.help` — the command list.

The plugin edits the command message itself with the result, for example
`User 123456789 muted for 1h`, so no extra message appears. Every reply template can be changed in
**NextGram → Settings → Plugins → Warden**, together with the default mute duration,
the admin-only switch and the enabled switch.

Settings accept durations such as `30m`, `2h`, `5d` and `1w` (30 seconds to 366 days).
A duration may come before or after the target, and `@ user` with a space works too.
Targets are resolved from the replied message, an `@username` or a numeric user id.

## Permissions

- `ui.settings` — settings screen.
- `messages.read`, `messages.send`, `messages.modify`, `messages.automation` — command
  handling and edited replies.
- `chats.read`, `chats.members.read` — dialog type, rights and member lookup.
- `chats.admin` — mute, ban and kick.

The signed-in account must hold the matching admin right in the group. Commands work
only in groups, only while NextGram is running, and never in secret chats.
