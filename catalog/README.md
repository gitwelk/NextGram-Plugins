# Generated Catalog

`index.json` and `index.sig` are owned by the release workflow. They are rebuilt from
`plugins/*/entry.json` and the release assets after a release is published or the
workflow is dispatched manually.

`revocations.json` and `revocations.sig` are published manually by the maintainers with
the catalog signing key. The example file documents the format.

Do not edit generated or signed files in a pull request. The app verifies the published
index against the pinned key; a missing or invalid signature is an error, and the
chat/file install path keeps working.
