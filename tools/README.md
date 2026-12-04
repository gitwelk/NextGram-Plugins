# Catalog tooling

The catalog is generated, never hand-edited. Pull requests change
`sources/<id>/`, `plugins/<id>/entry.json` and its assets only.

## Local validation

```bash
python3 tools/validate_catalog.py
python3 tools/validate_revocations.py catalog/revocations.example.json
```

`validate_index.py` additionally needs the `jsonschema` package.

## First-party release

`prepare_release.py` bumps a `dev.nextgram.*` plugin and appends its release to
`entry.json`:

```bash
python3 tools/prepare_release.py --plugin dev.nextgram.betterblur --bump patch
python3 tools/prepare_release.py --plugin dev.nextgram.betterblur --bump current
```

`current` publishes the version already in `plugin.json` and is safe to rerun while the
release entry is unchanged. The `release-plugin` workflow calls this tool, builds and
signs the package, creates the GitHub Release and then runs `publish-index`.

`detect_pending_releases.py` finds first-party plugins whose `plugin.json` version code
is higher than the latest catalog release. `auto-release-plugin` runs it on pushes to
`main` and dispatches `release-plugin` with `bump=current` for each match.

## Source archives

`package_source.py` exports the plugin source tree from a git ref as the release source
asset. It reads `sources/<id>/plugin.json` from the same ref and rejects a version or
versionCode mismatch:

```bash
python3 tools/package_source.py \
  --plugin dev.nextgram.betterblur \
  --version 1.0.1 \
  --version-code 2 \
  --tag dev.nextgram.betterblur-v1.0.1 \
  --output artifacts/dev.nextgram.betterblur-1.0.1-src.zip
```

The archive root is `<id>-<version>/`. `validate_catalog.py` requires
`sources/<id>/plugin.json` to match the latest catalog release, and the entry `source`
URL must point to `sources/<id>`.

## Index release

The `publish-index` workflow runs when a GitHub release is published, or manually with
`workflow_dispatch`:

1. attaches `<id>-<version>-src.zip` to every catalog release from its tag;
2. downloads the release `.ngp` assets;
3. validates the catalog entries;
4. reads each package manifest and signing certificate;
5. writes `catalog/index.json` with SHA-256, size and fingerprint;
6. signs the exact bytes into `catalog/index.sig`;
7. commits both files to `main`.

The private key lives only in the protected `INDEX_SIGNING_KEY` secret. The matching
public key is compiled into the app.

Local dry run:

```bash
mkdir -p artifacts
# put the release .ngp files here
python3 tools/build_index.py \
  --repository gitwelk/nextgram-plugins \
  --commit "$(git rev-parse HEAD)" \
  --artifacts artifacts \
  --verified
python3 tools/validate_index.py catalog/index.json
python3 tools/sign_index.py --key keys/index-private.pem
python3 tools/verify_index.py --public-key keys/index-public.pem
```

## Key generation

```bash
python3 tools/generate_key.py --out-dir keys
```

`keys/index-private.pem` must never be committed or shared. Back it up in a password
manager or a protected CI secret. `keys/index-public.base64` is pasted into the
Android `RepositoryTrust` constant.

## Revocations

Revocations are published by the maintainers, not by the index workflow. Copy
`catalog/revocations.example.json` to `catalog/revocations.json`, edit the entries,
validate, and sign it with the same key:

```bash
python3 tools/validate_revocations.py catalog/revocations.json
python3 tools/sign_index.py \
  --key keys/index-private.pem \
  --input catalog/revocations.json \
  --output catalog/revocations.sig
```

Commit only after the signature verifies. An unsigned revocation file is ignored by
the app.
