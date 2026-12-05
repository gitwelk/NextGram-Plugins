# Ghost Mode

Privacy controls for NextGram.

- **Presence status** — keep the normal Telegram behaviour, always appear offline or
  always appear online. Own profile shows the matching status.
- **Hide typing** — do not send the `typing` and upload-progress actions. Selecting
  **Always offline** turns this on automatically.
- **Hide read receipts** — messages stay unread for their senders while the local
  conversation still opens and clears its unread counter.
- **Hide story views** — read stories locally without sending read or view counters.
- **Quick offline** — go offline immediately when NextGram is minimized instead of
  waiting for the stock delay.
- **Send delay** — hold user-originated outgoing messages for 0–120 seconds, show a
  toast, then send the original message.

The host aggregates privacy providers. Several privacy plugins can be enabled at once:
hiding is the union of their switches, the strongest presence mode wins, and the
largest send delay is used.

## Requirements

- NextGram Android 13.4.4 or newer.
- The `privacy.control` permission. It is high risk and off by default; grant it on the
  install or plugin permission screen. Without it the settings screen still opens but
  the controls do nothing.

## Notes

- The send delay is process-local. A message that is still waiting when the NextGram
  process is killed is not sent.
- Hiding read receipts and story views also suppresses the server-side counters. The
  local client still marks the dialog or story as read.
- Secret chats remain outside plugin data APIs; the privacy switches act on the
  account-level network requests, so they apply to ordinary dialogs.
