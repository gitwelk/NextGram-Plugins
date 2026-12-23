# NextGram Plugins

Plugin repository for [NextGram](https://github.com/gitwelk/NextGram). This repository
is the default source for **NextGram Settings → Plugins → Repository**.

Status: catalog published. The structure, schema, index builder, signing and validation
workflows are in place, and `catalog/index.json` with `catalog/index.sig` is committed
with 12 published plugins in the index (13 entries in `plugins/` and `sources/`). The in-app Repository screen, signed index client, install flow,
updates and revocations are implemented; the official key is pinned in the app. The
first-party signing secrets still need review before the next first-party release.

GitHub is transport, not trust. The app verifies a signed catalog index and every
`.ngp` package signature. A repository entry can mark a plugin as reviewed, but it
cannot make a package signed by another key trusted.

`code`/`java`, `script`/`ts` and `hybrid` package kinds exist. Theme packages were
removed: a code plugin applies a theme with `ui.appearance` and replaces screens with
`ui.screens`. A package with `kind: "theme"` is rejected with `E_UNSUPPORTED_KIND`.

## What lives here

- `sources/<id>/` — the plugin source tree and `plugin.json` used to build the package.
- `plugins/<id>/entry.json` — catalog metadata, source link, icon and release list.
- `plugins/<id>/icon.png` or `icon.webp` — plugin icon for the repository and settings.
- `plugins/<id>/screenshots/` — up to six screenshots.
- `plugins/<id>/README.md` — user-facing description.
- `catalog/index.json` and `catalog/index.sig` — generated and signed by CI.
- `catalog/revocations.json` and `catalog/revocations.sig` — signed revocation feed,
  published by the maintainers when needed.
- `templates/entry.json` — starting point for a catalog entry.
- `AGENTS.md` — authoring guide for AI coding agents.
- `schemas/` — JSON Schema for entries, the generated index and revocations.
- `tools/validate_catalog.py` — local and CI entry validation.
- `tools/build_index.py` — builds `catalog/index.json` from entries and release assets.
- `tools/sign_index.py`, `tools/verify_index.py`, `tools/generate_key.py` — ECDSA P-256
  index signing, verification and key generation.
- `tools/prepare_release.py` — bumps a first-party plugin and adds its catalog release.
- `tools/validate_index.py`, `tools/validate_revocations.py` — schema validation.
- `.github/workflows/validate.yml` — pull request validation.
- `.github/workflows/auto-release.yml` — dispatches a release for a merged version bump.
- `.github/workflows/tag-release.yml` — dispatches a release for a pushed release tag.
- `.github/workflows/release-plugin.yml` — first-party build, signing and release.
- `.github/workflows/publish.yml` — release asset download, index build and signing;
  also called by `release-plugin`.

Built `.ngp` files and source archives are **not** committed. They are uploaded to
GitHub Releases:

```text
tag:    dev.nextgram.betterblur-v1.0.1
assets: dev.nextgram.betterblur-1.0.1.ngp
        dev.nextgram.betterblur-1.0.1-src.zip
```

The source archive is created from `sources/<id>/` at the release tag, so it contains
exactly the code that produced the package.

## Release a first-party plugin

Only `dev.nextgram.*` plugins use the first-party key. Choose a release method based on where the version is set.

| Starting point | What to do | Workflow runs |
| --- | --- | --- |
| You are preparing a pull request | Raise `versionCode` in `sources/<id>/plugin.json`. Merging to `main` triggers a build for an unreleased version. | [Automatic](https://github.com/gitwelk/NextGram-Plugins/actions/workflows/auto-release.yml) |
| You are tagging a release commit | Push `dev.nextgram.<id>-v<version>` on that commit. The version must match `plugin.json`. | [Tag](https://github.com/gitwelk/NextGram-Plugins/actions/workflows/tag-release.yml) |
| You want to start the build yourself | Select **Run workflow**. Use `current` if the manifest already contains the intended version. | [Manual](https://github.com/gitwelk/NextGram-Plugins/actions/workflows/release-plugin.yml) |

For a manual release, enter the plugin ID and select one bump option.

```text
plugin: dev.nextgram.betterblur
bump:   patch | minor | major | current
```

`current` publishes the version already in `plugin.json` without bumping it. Any other
bump requires `plugin.json` to match the latest release, then updates `plugin.json` and
`entry.json` automatically. The release workflow then:

1. compiles the plugin SDK from `gitwelk/NextGram`;
2. builds and signs the `.ngp` with the first-party key;
3. verifies the package manifest and JAR signature;
4. commits the version files and creates the GitHub Release with the `.ngp`;
5. runs `publish-index`, which attaches `<id>-<version>-src.zip` from the release tag
   and rebuilds `catalog/index.json` and `catalog/index.sig`.

Use `dry_run: true` to build and sign without committing or publishing. The release
workflow needs these repository secrets:

- `FIRSTPARTY_KEYSTORE_BASE64` — base64 of `keys/firstparty.jks`;
- `FIRSTPARTY_KEY_ALIAS` — `nextgram`;
- `FIRSTPARTY_STORE_PASS` and `FIRSTPARTY_KEY_PASS` — the keystore passwords.

The catalog index still uses `INDEX_SIGNING_KEY`. A workflow can be started from the
CLI with `gh workflow run release-plugin.yml -f plugin=<id> -f bump=patch`.

## Add a plugin

Read [CONTRIBUTING.md](CONTRIBUTING.md). The short version:

1. Add the complete plugin source under `sources/<id>/`, including `plugin.json`.
2. Create `plugins/<id>/entry.json` from `templates/entry.json`.
3. Add `icon.png` or `icon.webp` and optional screenshots.
4. Build and sign the `.ngp` package with the author key.
5. Keep the signed `.ngp` ready for the release; do not commit it.
6. Open a pull request. CI validates the entry and the source tree; a maintainer
   reviews the package, source, permissions and license.
7. After the pull request is merged, publish the GitHub Release with the tag and asset
   named in `entry.json`. Publishing the release triggers `publish-index`, which
   attaches `<id>-<version>-src.zip` from `sources/<id>` and rebuilds the catalog index;
   a maintainer can also run it manually.

If you use an AI agent, point it at [AGENTS.md](AGENTS.md) first.

## Security

- Code plugins are trusted code, not sandboxed. The install screen warns about this.
- Screen replacement (`ui.screens`) is high risk: a plugin view can imitate unprotected
  app UI. It is off by default at install, protected surfaces stay stock, and the kernel
  **Allow screen replacement plugins** switch disables all overlays. Never approve a
  screen plugin you do not trust.
- Appearance (`ui.appearance`) is applied by code plugins and is global. The **Reset
  appearance** action and safe mode restore the previous theme.
- Never commit private keys, keystores or CI secrets. See [KEYS.md](KEYS.md) for the
  catalog key setup.
- Updates must use the same package signing key as the installed version.
- `verified: true` means reviewed by the NextGram maintainers, not "safe".
- Report a malicious plugin through the NextGram security process. A critical
  revocation disables the affected version at the next start.

## For AI agents

[AGENTS.md](AGENTS.md) is a compact authoring guide for AI coding agents. It covers the
package layout, manifest rules, the implemented SDK surface, build and signing commands,
catalog submission, and the mistakes that make the installer reject a package.

## Documentation

- [Distribution and updates](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/distribution.md)
- [Package format](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/package-format.md)
- [SDK](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/sdk.md)
- [Appearance API](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/themes.md)
- [Screen replacement and slots](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/screens.md)
- [Security model](https://github.com/gitwelk/NextGram/blob/main/docs/plugins/security.md)

## License

Each plugin keeps the license declared in its `entry.json` and in the package. The
repository tooling and metadata follow the NextGram project license.

The official catalog accepts open-source plugins only: the `license` field must be an
OSI-approved SPDX identifier whose terms are compatible with distribution in this
repository. Closed-source plugins are not accepted here; their authors may distribute
them outside the catalog, for example as `.ngp` files in a Telegram channel. A plugin
that uses only the NextGram public plugin API may be proprietary under the plugin-linking
exception in the app repository (`NextGram-android/LICENSE-EXCEPTION`). A plugin that
copies app code or reaches into app internals outside that API remains subject to the
GPL.
