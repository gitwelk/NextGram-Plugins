## Summary

One to three short lines describing what changed and why.

## Plugin

- Plugin ID:
- Name:
- Kind (`ts`, `java`, `hybrid`):
- Version and versionCode:
- `minHost`:
- Permissions:
- License (SPDX):
- Source directory in `sources/`:
- Release tag and asset:
- Signing key fingerprint:

## Checklist

Mark `[x]` only for items you actually completed and verified. Leave skipped items unchecked and explain why under Notes.

- [ ] `entry.json` is in `plugins/<id>/` and matches the package manifest.
- [ ] `versionCode` is higher than the previous release (or `1` for a new plugin).
- [ ] The package is signed with the same key as previous releases (or author key for a new plugin) and passes verification.
- [ ] `sources/<id>/plugin.json` matches the latest release in `entry.json`.
- [ ] `python3 tools/validate_catalog.py` passed.
- [ ] The package is attached to the release named in `entry.json` (or planned after merge).
- [ ] Icon and screenshots are within the size and dimension limits.
- [ ] Dangerous/critical permissions are justified below.
- [ ] The `source` URL points to `sources/<id>` in this repository.
- [ ] I did not commit keys, keystores or `.ngp` artifacts.
- [ ] Tested on device (explain if skipped).

## Permissions and behavior

Describe what the plugin does, which permissions it needs and why.

## Notes for reviewers

Anything that is hard to see from the diff: network endpoints, background work,
Telegram surfaces touched, untested items and known limitations.
