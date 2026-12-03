# Generated Catalog

This directory is owned by the release workflow.

- `index.json` and `index.sig` are rebuilt from `plugins/*/entry.json` and the release
  assets after every accepted change.
- `revocations.json` and `revocations.sig` are maintained by the maintainers.
- Do not edit these files in a pull request.

Until the release workflow is configured, the directory is intentionally empty. The app
must treat a missing or unsigned index as an error and keep the chat/file install path
working.
