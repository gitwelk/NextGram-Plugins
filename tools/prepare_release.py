#!/usr/bin/env python3
import argparse
import json
import os
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FIRST_PARTY_PREFIX = "dev.nextgram."
SEMVER_RE = re.compile(
    r"^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)"
    r"(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$"
)


class ReleaseError(Exception):
    pass


def load_json(path):
    try:
        return json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        raise ReleaseError(f"{path}: invalid JSON: {exc}") from exc


def save_json(path, data):
    path.write_text(json.dumps(data, indent=2, ensure_ascii=False) + "\n", encoding="utf-8")


def bump_version(version, bump):
    match = SEMVER_RE.fullmatch(version)
    if not match:
        raise ReleaseError(f"invalid semantic version: {version}")
    major, minor, patch = (int(match.group(index)) for index in range(1, 4))
    if bump == "major":
        return f"{major + 1}.0.0"
    if bump == "minor":
        return f"{major}.{minor + 1}.0"
    if bump == "patch":
        return f"{major}.{minor}.{patch + 1}"
    raise ReleaseError(f"unsupported bump: {bump}")


def latest_release(releases):
    if not releases:
        return None
    return max(releases, key=lambda release: release["versionCode"])


def validate_releases(releases, where):
    if not isinstance(releases, list):
        raise ReleaseError(f"{where}: releases must be a list")
    version_codes = set()
    versions = set()
    tags = set()
    required = ("version", "versionCode", "tag", "asset")
    for release in releases:
        if not isinstance(release, dict):
            raise ReleaseError(f"{where}: release must be an object")
        for key in required:
            if key not in release:
                raise ReleaseError(f"{where}: release is missing {key}")
        version_code = release["versionCode"]
        if not isinstance(version_code, int) or isinstance(version_code, bool) or version_code < 1:
            raise ReleaseError(f"{where}: invalid versionCode {version_code!r}")
        if not isinstance(release["version"], str) or not SEMVER_RE.fullmatch(release["version"]):
            raise ReleaseError(f"{where}: invalid version {release['version']!r}")
        if version_code in version_codes:
            raise ReleaseError(f"{where}: duplicate versionCode {version_code}")
        if release["version"] in versions:
            raise ReleaseError(f"{where}: duplicate version {release['version']}")
        if release["tag"] in tags:
            raise ReleaseError(f"{where}: duplicate tag {release['tag']}")
        version_codes.add(version_code)
        versions.add(release["version"])
        tags.add(release["tag"])


def prepare(root, plugin_id, bump):
    if not plugin_id.startswith(FIRST_PARTY_PREFIX):
        raise ReleaseError(
            f"{plugin_id}: only {FIRST_PARTY_PREFIX}* plugins use the first-party key"
        )
    if bump not in ("patch", "minor", "major", "current"):
        raise ReleaseError(f"unsupported bump: {bump}")

    source_dir = root / "sources" / plugin_id
    manifest_path = source_dir / "plugin.json"
    entry_path = root / "plugins" / plugin_id / "entry.json"
    if not manifest_path.is_file():
        raise ReleaseError(f"{manifest_path}: plugin manifest is missing")
    if not entry_path.is_file():
        raise ReleaseError(f"{entry_path}: catalog entry is missing")

    manifest = load_json(manifest_path)
    entry = load_json(entry_path)
    if manifest.get("id") != plugin_id:
        raise ReleaseError(f"{manifest_path}: id must be {plugin_id}")
    if entry.get("id") != plugin_id:
        raise ReleaseError(f"{entry_path}: id must be {plugin_id}")
    if manifest.get("name") != entry.get("name"):
        raise ReleaseError(f"{plugin_id}: plugin.json and entry.json names differ")

    version = manifest.get("version")
    version_code = manifest.get("versionCode")
    if not isinstance(version, str) or not SEMVER_RE.fullmatch(version):
        raise ReleaseError(f"{manifest_path}: invalid version {version!r}")
    if not isinstance(version_code, int) or isinstance(version_code, bool) or version_code < 1:
        raise ReleaseError(f"{manifest_path}: invalid versionCode {version_code!r}")

    releases = entry.get("releases")
    validate_releases(releases, str(entry_path))
    latest = latest_release(releases)

    tag = f"{plugin_id}-v{version}"
    asset = f"{plugin_id}-{version}.ngp"

    if bump == "current":
        existing = next(
            (release for release in releases if release["versionCode"] == version_code),
            None,
        )
        if existing is not None:
            if (
                existing["version"] != version
                or existing["tag"] != tag
                or existing["asset"] != asset
            ):
                raise ReleaseError(
                    f"{entry_path}: versionCode {version_code} already has a different release"
                )
            return {
                "name": manifest.get("name") or plugin_id,
                "version": version,
                "versionCode": version_code,
                "tag": tag,
                "asset": asset,
                "changed": False,
            }
        if latest is not None and version_code <= latest["versionCode"]:
            raise ReleaseError(
                f"{manifest_path}: versionCode {version_code} must be higher than "
                f"the released {latest['versionCode']}"
            )
        if any(release["version"] == version for release in releases):
            raise ReleaseError(f"{entry_path}: version {version} is already published")
    else:
        if latest is None:
            raise ReleaseError(f"{entry_path}: no released version; use bump=current")
        if version != latest["version"] or version_code != latest["versionCode"]:
            raise ReleaseError(
                f"{plugin_id}: plugin.json is not aligned with the latest release "
                f"{latest['version']} ({latest['versionCode']}); use bump=current"
            )
        version = bump_version(version, bump)
        version_code = latest["versionCode"] + 1
        tag = f"{plugin_id}-v{version}"
        asset = f"{plugin_id}-{version}.ngp"
        manifest["version"] = version
        manifest["versionCode"] = version_code
        save_json(manifest_path, manifest)

    release = {
        "version": version,
        "versionCode": version_code,
        "tag": tag,
        "asset": asset,
    }
    entry["releases"] = sorted(releases + [release], key=lambda item: item["versionCode"])
    save_json(entry_path, entry)

    return {
        "name": manifest.get("name") or plugin_id,
        "version": version,
        "versionCode": version_code,
        "tag": tag,
        "asset": asset,
        "changed": True,
    }


def set_output(name, value):
    path = os.environ.get("GITHUB_OUTPUT")
    if not path:
        return
    with open(path, "a", encoding="utf-8") as handle:
        handle.write(f"{name}={value}\n")


def main(argv):
    parser = argparse.ArgumentParser(
        description="Bump a first-party plugin and add its catalog release"
    )
    parser.add_argument("--plugin", required=True, help="first-party plugin id")
    parser.add_argument(
        "--bump",
        required=True,
        choices=("patch", "minor", "major", "current"),
        help="version bump or the current manifest version",
    )
    parser.add_argument("--root", type=Path, default=ROOT)
    args = parser.parse_args(argv)

    try:
        plan = prepare(args.root.resolve(), args.plugin, args.bump)
    except ReleaseError as exc:
        print(f"FAILED: {exc}", file=sys.stderr)
        return 1

    for key in ("name", "version", "versionCode", "tag", "asset", "changed"):
        output_key = "version_code" if key == "versionCode" else key
        value = plan[key]
        if isinstance(value, bool):
            value = str(value).lower()
        set_output(output_key, value)
    print(
        f"prepared {plan['name']} {plan['version']} "
        f"({plan['versionCode']}): {plan['tag']}"
    )
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
