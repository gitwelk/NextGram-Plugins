# Contributing a Plugin

This repository is curated. A pull request is a request for review, not an automatic
publish.

## Before you start

Prepare:

- a reverse-DNS plugin ID, for example `com.example.translator`;
- a signing key and a self-signed certificate;
- the source repository and the exact commit or tag used to build the package;
- an SPDX license identifier;
- an icon and, for UI plugins, at least one screenshot;
- a short description of every dangerous permission.

The `app.nextgram.*` namespace is reserved for official built-in plugins.

## Steps

1. Fork the repository.
2. Create `plugins/<id>/` using `plugins/dev.example.hello/entry.json` as a template.
3. Add `icon.png` or `icon.webp` (at most 2 MB and 1024×1024) and optional
   screenshots (at most 6, each at most 4 MB).
4. Build the package with `docs/plugins/tools/build-ngp.sh` or your own build.
5. Sign with your author key. Do not use a temporary key for a public release.
6. Create a GitHub Release in your own repository or in this repository:
   - tag: `<id>-v<version>`, for example `com.example.translator-v1.2.0`;
   - asset: `<id>-<version>.ngp`, for example `com.example.translator-1.2.0.ngp`.
7. Put the tag and asset name in `entry.json`.
8. Run `python tools/validate_catalog.py`.
9. Open a pull request and fill in the template.

## Requirements

- `id`, directory name and installed plugin ID match.
- `versionCode` increases for every release and matches `plugin.json`.
- The package is signed by the same key as previous releases of the same ID.
- `source` links to the source at the released commit.
- Dangerous permissions have a written justification in the pull request.
- No native libraries, no executable downloads and no protected surfaces.
- The package passes `NgpVerifier`: manifest, ZIP safety, limits, DEX, icon and
  signature.

## Review

CI checks the structure, schema, image limits, ID uniqueness, version ordering and
package signature. A maintainer reviews behavior, permissions, source and license.

`verified: true` means "reviewed by the NextGram maintainers". It does not mean the
plugin is safe, and it does not bypass the install warning.

## Updates

A new version needs a new release and a new `entry.json` version entry. CI rebuilds the
index. The app offers the update only when:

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
