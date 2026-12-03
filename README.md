# NextGram Plugins

Plugin repository for [NextGram](https://github.com/gitwelk/NextGram). This repository
is the default source for **NextGram Settings → Plugins → Repository**.

Status: catalog scaffold published. The structure, schema, index builder, signing and
validation workflows are in place. No plugin is published yet, and the
`INDEX_SIGNING_KEY` secret still has to be configured. The in-app Repository screen,
signed index client, install flow, updates and revocations are implemented; the official
key is pinned in the app.

GitHub is transport, not trust. The app verifies a signed catalog index and every
`.ngp` package signature. A repository entry can mark a plugin as reviewed, but it
cannot make a package signed by another key trusted.

## What lives here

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
- `tools/validate_index.py`, `tools/validate_revocations.py` — schema validation.
- `.github/workflows/validate.yml` — pull request validation.
- `.github/workflows/publish.yml` — release asset download, index build and signing.

Built `.ngp` files are **not** committed. They are uploaded to GitHub Releases:

```text
tag:   com.example.translator-v1.2.0
asset: com.example.translator-1.2.0.ngp
```

## Add a plugin

Read [CONTRIBUTING.md](CONTRIBUTING.md). The short version:

1. Create `plugins/<id>/entry.json` from `templates/entry.json`.
2. Add `icon.png` or `icon.webp` and optional screenshots.
3. Build and sign the `.ngp` package with the author key.
4. Keep the signed `.ngp` ready for the release; do not commit it.
5. Open a pull request. CI validates the entry; a maintainer reviews the package,
   source, permissions and license.
6. After the pull request is merged, publish the GitHub Release with the tag and asset
   named in `entry.json`. Publishing the release triggers `publish-index`; a maintainer
   can also run it manually.

If you use an AI agent, point it at [AGENTS.md](AGENTS.md) first.

## Security

- Code plugins are trusted code, not sandboxed. The install screen warns about this.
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

- [Distribution and updates](https://github.com/gitwelk/NextGram/blob/main/NextGram-android/docs/plugins/distribution.md)
- [Package format](https://github.com/gitwelk/NextGram/blob/main/NextGram-android/docs/plugins/package-format.md)
- [SDK](https://github.com/gitwelk/NextGram/blob/main/NextGram-android/docs/plugins/sdk.md)
- [Security model](https://github.com/gitwelk/NextGram/blob/main/NextGram-android/docs/plugins/security.md)

## License

Each plugin keeps the license declared in its `entry.json` and in the package. The
repository tooling and metadata follow the NextGram project license.
