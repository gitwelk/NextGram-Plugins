# Catalog signing key

A local ECDSA P-256 key pair was generated for the catalog. It lives in `keys/`,
which is gitignored:

- `keys/index-private.pem` — signing key, mode `0600`. Never commit, paste into a pull
  request or share it.
- `keys/index-public.pem` — public key for verification.
- `keys/index-public.base64` — DER SubjectPublicKeyInfo, base64. This is the value for
  the Android `RepositoryTrust.PINNED_PUBLIC_KEY`.
- `keys/index-public.base64` currently decodes to the public key whose SHA-256
  fingerprint is printed by `openssl pkey -pubin -in keys/index-public.pem -outform DER | sha256sum`.

## Required setup

1. Back up `keys/index-private.pem` in a password manager or a protected secret store.
2. Add its contents as the GitHub Actions secret `INDEX_SIGNING_KEY` in
   `gitwelk/nextgram-plugins`.
3. Set `RepositoryTrust.PINNED_PUBLIC_KEY` in the Android app to the contents of
   `keys/index-public.base64`.
4. Publish the first `.ngp` release, then run the `publish-index` workflow.

## Rotation

Rotating the key requires a new app release with the new pinned public key. Keep the
old key available until clients have migrated. A stolen signing key cannot sign plugin
packages with another author's key, but it can authorize a malicious catalog index.
