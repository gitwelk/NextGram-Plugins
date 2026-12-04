## Plugin

- Plugin ID:
- Version and versionCode:
- Release tag and asset:
- Source directory in `sources/`:
- License:
- Signing key fingerprint:

## Checklist

- [ ] `entry.json` is in `plugins/<id>/` and matches the package manifest.
- [ ] `versionCode` is higher than the previous release.
- [ ] The package is signed with the same key as previous releases.
- [ ] `sources/<id>/plugin.json` matches the latest release in `entry.json`.
- [ ] The package is attached to the release named in `entry.json`.
- [ ] Icon and screenshots are within the limits.
- [ ] Dangerous permissions are justified below.
- [ ] The `source` URL points to `sources/<id>` in this repository.
- [ ] I did not commit keys, keystores or `.ngp` artifacts.

## Permissions and behavior

Describe what the plugin does, which permissions it needs and why.

## Notes for reviewers

Anything that is hard to see from the diff: network endpoints, background work,
Telegram surfaces touched and known limitations.
