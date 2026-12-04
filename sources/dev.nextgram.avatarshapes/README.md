# Avatar Shapes

Changes avatar shapes across NextGram with Material Design 3 corner tokens and
expressive shape families.

- Settings: **NextGram → Settings → Plugins → Avatar Shapes**.
- Shapes: circle, squircle, rounded, square, five corner sizes, arch, leaf, diamond,
  pentagon, hexagon, flower, cookie, clover and burst.
- The selected shape applies to profile photos and initials immediately.
- The choice is stored per plugin and restored on the next start.

## Permissions

- `ui.settings` — adds its settings screen.
- `ui.appearance` — changes the global avatar shape. This is a visual-only permission
  and does not read messages, chats or accounts.

## Build

The source uses the TypeScript SDK from the NextGram repository. When the SDK is not
installed from a package registry, link the workspace package for the build.

```bash
cd NextGram-android/nextgram-plugin-ts
pnpm install
pnpm build

cd ../../nextgram-plugins/sources/dev.nextgram.avatarshapes
mkdir -p node_modules/@nextgram
ln -sfn ../../../../../NextGram-android/nextgram-plugin-ts/packages/plugin \
  node_modules/@nextgram/plugin
node ../../../NextGram-android/nextgram-plugin-ts/packages/cli/dist/cli.js build .
node ../../../NextGram-android/nextgram-plugin-ts/packages/cli/dist/cli.js pack . \
  --out /tmp/dev.nextgram.avatarshapes-1.0.0.ngp
rm -rf node_modules
```

The build writes `script/main.js` next to this README. The catalog release packages
that bundle with `plugin.json` and `assets/`.
