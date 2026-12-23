# Contributing a Plugin

This repository is curated. A pull request is a request for review, not an automatic
publish.

## Before you start

Prepare:

- a reverse-DNS plugin ID, for example `com.example.translator`;
- a signing key and a self-signed certificate;
- the complete plugin source tree and `plugin.json`;
- an OSI-approved open-source SPDX license identifier;
- an icon and, for UI plugins, at least one screenshot;
- a short description of every dangerous permission.

The `app.nextgram.*` namespace is reserved for official built-in plugins.

The official catalog is for open-source plugins. A closed-source plugin is not accepted
here; its author may distribute it outside the catalog, for example as a signed `.ngp`
file in a Telegram channel. A plugin that uses only the NextGram public plugin API may be
proprietary under the plugin-linking exception in the app repository. A plugin that
copies app code or reaches into app internals outside that API remains subject to the
GPL.

## Steps

1. Fork the repository.
2. Add the complete source tree under `sources/<id>/`, including `plugin.json`.
3. Create `plugins/<id>/` using `templates/entry.json` as a template. Point `source` to
   `https://github.com/gitwelk/nextgram-plugins/tree/main/sources/<id>`.
4. Add `icon.png` or `icon.webp` (at most 2 MB and 1024×1024) and optional
   screenshots (at most 6, each at most 4 MB).
5. Build the package from `sources/<id>/` with
   `docs/plugins/tools/build-ngp.sh` from the [NextGram](https://github.com/gitwelk/NextGram)
   app repository (or `@nextgram/cli` for TypeScript plugins).
6. Sign with your author key. Do not use a temporary key for a public release.
7. Put the planned tag and asset name in `entry.json`:
   - tag: `<id>-v<version>`, for example `com.example.translator-v1.2.0`;
   - asset: `<id>-<version>.ngp`, for example `com.example.translator-1.2.0.ngp`.
8. Run `python3 tools/validate_catalog.py`.
9. Open a pull request and fill in the template.
10. After the pull request is merged, publish the GitHub Release in this repository with
    the exact tag and asset name. Keep the `.ngp` file out of the source tree; attach it
    to the release. The workflow downloads assets from this repository, not from the
    author's fork, and attaches `<id>-<version>-src.zip` built from the release tag.

## Requirements

- `id`, directory name and installed plugin ID match.
- `versionCode` increases for every release and matches both `plugin.json` files.
- `sources/<id>/plugin.json` matches the latest catalog release.
- The package is signed by the same key as previous releases of the same ID.
- `source` links to `sources/<id>` in this repository.
- Dangerous permissions have a written justification in the pull request.
- No native libraries, no executable downloads and no protected surfaces.
- The package passes `NgpVerifier`: manifest, ZIP safety, limits, DEX, icon and
  signature.

## Review

CI checks the catalog tooling tests, entry validation (`tools/validate_catalog.py`),
image format and byte-size limits, ID uniqueness, `sources/<id>/plugin.json` consistency
with the latest release, the revocation example and `catalog/index.json` schema. It does
not verify the `.ngp` binary, pixel dimensions or package signature on pull requests;
those are checked when publishing/reviewing the release. A maintainer reviews behavior,
permissions, source and license.

`verified: true` means "reviewed by the NextGram maintainers". It does not mean the
plugin is safe, and it does not bypass the install warning.

## Updates

A new version needs updated `sources/<id>/plugin.json`, a new `entry.json` version
entry, a merged pull request and a release with the matching tag and `.ngp` asset. CI
attaches the matching source archive and rebuilds the index. The app offers the update
only when:

- the plugin ID matches;
- `versionCode` is higher;
- `api` and `minHost` are compatible;
- the signing key matches the installed plugin;
- the user accepts the permission diff.

## Security

- Never commit private keys, keystores, tokens or CI secrets.
- Do not add generated files under `catalog/`; CI owns them.
- Do not commit `.ngp` artifacts to the source tree.
- Report a malicious plugin privately through the NextGram security process.

A critical revocation disables the affected version at the next start. The maintainers
can remove an entry and publish a revocation without waiting for the author.
