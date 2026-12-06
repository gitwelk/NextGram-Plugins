# Custom Font

A NextGram plugin that loads a font from a file and applies it across the app.

## Features

- Pick a TTF, OTF or TTC file up to 8 MB from device storage.
- The font is applied to regular, medium, bold, italic, monospace and code text.
- The imported file is stored privately by the host and restored on the next start.
- One tap returns the app to the system font.
- The settings screen shows the current file name.

## Permissions

- `ui.settings` — adds the settings screen.
- `ui.resources` — imports, stores and applies the font.
- `media.read` — opens the system file picker.

## How it works

The plugin uses `FontHost` from the NextGram plugin SDK. The host copies the picked
file into the plugin data directory, validates the font signature, loads a `Typeface`
and publishes it to the process-wide font roles. `clear` deletes the stored copy and
restores stock typefaces. Bold and italic variants are synthesized from the selected
file because a single font file has no separate weights.
