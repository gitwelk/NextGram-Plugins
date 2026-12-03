# Catalog tooling

The catalog is generated, never hand-edited. Pull requests change
`plugins/<id>/entry.json` and its assets only.

## Local validation

```bash
python3 tools/validate_catalog.py
python3 tools/validate_revocations.py catalog/revocations.example.json
```

`validate_index.py` additionally needs the `jsonschema` package.

## Index release

The `publish-index` workflow runs when a GitHub release is published, or manually with
`workflow_dispatch`:

1. downloads the release `.ngp` assets;
2. validates the catalog entries;
3. reads each package manifest and signing certificate;
4. writes `catalog/index.json` with SHA-256, size and fingerprint;
5. signs the exact bytes into `catalog/index.sig`;
6. commits both files to `main`.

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
