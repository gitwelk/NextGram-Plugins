# Change My Theme

A full theme editor for NextGram: every surface color is a hex value, every chat bubble
color is editable, and the chat wallpaper is imported from the device with its own blur.

## Features

- Four starting presets: Light, Dark, AMOLED and Midnight.
- Visual color picker dialog with an interactive color wheel, brightness and opacity
  sliders, live text preview for the edited field, editable hex input, and Cancel/Save
  buttons for 35 colors: window, header, dialogs, dividers, chat background, incoming
  and outgoing bubbles, message text, service messages, bubble time, selected bubbles,
  reply lines and names, forwarded names, accent, links, buttons, badges and status
  colors.
- Custom chat wallpaper picked from the device gallery.
- Wallpaper blur from 1 to 100, applied to the wallpaper bitmap by the host. It is
  independent of the global Better Blur setting and does not change it.
- Every change applies immediately and is restored on the next start.
- Removing the wallpaper restores the theme background.

## Permissions

- `ui.settings` — adds the settings screen.
- `ui.appearance` — applies hex colors to the app theme.
- `ui.resources` — owns the custom wallpaper file and its blur.
- `media.read` — opens the system image picker.

## How it works

The color editor builds an `AppearanceTheme` from semantic tokens and raw Telegram theme
keys. The wallpaper is decoded, downsampled and blurred by the host before it becomes the
process-wide chat background, so the global blur strength never touches it.
