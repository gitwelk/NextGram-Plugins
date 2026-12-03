# Signing keys

The repository uses two independent keys: one signs the catalog index, the other signs
first-party plugin packages.

## Catalog index key

A local ECDSA P-256 key pair was generated for the catalog. It lives in `keys/`,
which is gitignored:

- `keys/index-private.pem` — signing key, mode `0600`. Never commit, paste into a pull
  request or share it.
- `keys/index-public.pem` — public key for verification.
- `keys/index-public.base64` — DER SubjectPublicKeyInfo, base64. This is the value for
  the Android `RepositoryTrust.PINNED_PUBLIC_KEY`.
- `keys/index-public.base64` currently decodes to the public key whose SHA-256
  fingerprint is printed by `openssl pkey -pubin -in keys/index-public.pem -outform DER | sha256sum`.

### Required setup

1. Back up `keys/index-private.pem` in a password manager or a protected secret store.
2. Add its contents as the GitHub Actions secret `INDEX_SIGNING_KEY` in
   `gitwelk/NextGram-Plugins`.
3. Set `RepositoryTrust.PINNED_PUBLIC_KEY` in the Android app to the contents of
   `keys/index-public.base64`.

## First-party plugin key

`keys/firstparty.jks` signs `dev.nextgram.*` packages. It must stay different from the
catalog index key and from the Android release keystore. The alias and passwords are in
`keys/firstparty.properties`; both files are gitignored.

Back up the keystore and its properties outside the workspace. The same key must sign
every update of a plugin, otherwise the app rejects the update with `E_KEY_MISMATCH`.

Add these GitHub Actions secrets to `gitwelk/NextGram-Plugins`:

- `FIRSTPARTY_KEYSTORE_BASE64` — base64 of `keys/firstparty.jks`:

  ```bash
  base64 -w0 keys/firstparty.jks
  ```

- `FIRSTPARTY_KEY_ALIAS` — the alias from `firstparty.properties`.
- `FIRSTPARTY_STORE_PASS` — the store password.
- `FIRSTPARTY_KEY_PASS` — the key password.

The `release-plugin` workflow decodes the keystore into a temporary file, builds and
signs the package, and removes the file when the runner exits. Local releases can use
the same keystore through `NGP_KEYSTORE`, `NGP_KEY_ALIAS`, `NGP_STORE_PASS` and
`NGP_KEY_PASS`.

## Rotation

Rotating the catalog key requires a new app release with the new pinned public key.
Keep the old key available until clients have migrated. A stolen catalog key cannot
sign plugin packages with another author's key, but it can authorize a malicious catalog
index.

Rotating the first-party plugin key is not possible for an installed plugin: the app
requires the same certificate for updates. Keep the current key until users uninstall
the plugin or a new plugin ID is introduced.
