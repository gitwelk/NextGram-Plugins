#!/usr/bin/env python3
import argparse
import json
import os
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FIRST_PARTY_PREFIX = "dev.nextgram."
ZERO_SHA = "0" * 40


class DetectError(Exception):
    pass


def changed_plugins(root, before, after):
    if not before or before == ZERO_SHA:
        return {
            path.parent.name
            for path in (root / "sources").glob("*/plugin.json")
        }
    try:
        output = subprocess.check_output(
            [
                "git",
                "-C",
                str(root),
                "diff",
                "--name-only",
                before,
                after,
                "--",
                "sources",
            ],
            text=True,
        )
    except subprocess.CalledProcessError as exc:
        raise DetectError(f"git diff failed: {exc}") from exc
    plugins = set()
    for line in output.splitlines():
        parts = Path(line).parts
        if len(parts) == 3 and parts[0] == "sources" and parts[2] == "plugin.json":
            plugins.add(parts[1])
    return plugins


def pending_plugins(root):
    pending = []
    for source in sorted((root / "sources").glob("*/plugin.json")):
        plugin_id = source.parent.name
        if not plugin_id.startswith(FIRST_PARTY_PREFIX):
            continue
        entry_path = root / "plugins" / plugin_id / "entry.json"
        if not entry_path.is_file():
            continue
        try:
            manifest = json.loads(source.read_text(encoding="utf-8"))
            entry = json.loads(entry_path.read_text(encoding="utf-8"))
        except Exception as exc:
            raise DetectError(f"{plugin_id}: invalid JSON: {exc}") from exc
        if manifest.get("id") != plugin_id or entry.get("id") != plugin_id:
            raise DetectError(f"{plugin_id}: manifest and entry ids differ")
        version = manifest.get("version")
        version_code = manifest.get("versionCode")
        releases = entry.get("releases")
        if (
            not isinstance(version, str)
            or not isinstance(version_code, int)
            or isinstance(version_code, bool)
        ):
            raise DetectError(f"{plugin_id}: invalid version or versionCode")
        if not isinstance(releases, list):
            raise DetectError(f"{plugin_id}: releases must be a list")
        released_codes = {
            release["versionCode"]
            for release in releases
            if isinstance(release, dict)
            and isinstance(release.get("versionCode"), int)
            and not isinstance(release.get("versionCode"), bool)
        }
        released_versions = {
            release.get("version")
            for release in releases
            if isinstance(release, dict)
        }
        if version_code in released_codes or version in released_versions:
            continue
        if any(code >= version_code for code in released_codes):
            continue
        pending.append(plugin_id)
    return pending


def detect(root, before, after):
    candidates = changed_plugins(root, before, after)
    return [
        plugin
        for plugin in pending_plugins(root)
        if plugin in candidates
    ]


def set_output(name, value):
    path = os.environ.get("GITHUB_OUTPUT")
    if not path:
        return
    with open(path, "a", encoding="utf-8") as handle:
        handle.write(f"{name}={value}\n")


def main(argv):
    parser = argparse.ArgumentParser(
        description="Find first-party plugins with an unreleased version bump"
    )
    parser.add_argument("--before", default="")
    parser.add_argument("--after", default="")
    parser.add_argument("--root", type=Path, default=ROOT)
    args = parser.parse_args(argv)

    try:
        plugins = detect(args.root.resolve(), args.before, args.after)
    except DetectError as exc:
        print(f"FAILED: {exc}", file=sys.stderr)
        return 1

    set_output("plugins", json.dumps(plugins))
    print(json.dumps(plugins))
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
