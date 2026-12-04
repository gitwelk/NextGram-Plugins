#!/usr/bin/env python3
import argparse
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "sources"


class SourceError(Exception):
    pass


def git(root, *args):
    try:
        return subprocess.check_output(["git", *args], cwd=root, stderr=subprocess.PIPE)
    except subprocess.CalledProcessError as exc:
        message = exc.stderr.decode("utf-8", "replace").strip()
        raise SourceError(message or f"git {' '.join(args)} failed") from exc


def source_manifest(root, ref, plugin_id):
    path = f"{ref}:sources/{plugin_id}/plugin.json"
    try:
        data = json.loads(git(root, "show", path).decode("utf-8"))
    except json.JSONDecodeError as exc:
        raise SourceError(f"{path}: invalid JSON: {exc}") from exc
    if not isinstance(data, dict):
        raise SourceError(f"{path}: manifest must be an object")
    return data


def package(root, plugin_id, version, version_code, ref, output):
    manifest = source_manifest(root, ref, plugin_id)
    if manifest.get("id") != plugin_id:
        raise SourceError(f"{ref}:sources/{plugin_id}: manifest id does not match")
    if manifest.get("version") != version:
        raise SourceError(f"{ref}:sources/{plugin_id}: manifest version does not match")
    if manifest.get("versionCode") != version_code:
        raise SourceError(
            f"{ref}:sources/{plugin_id}: manifest versionCode does not match"
        )

    output.parent.mkdir(parents=True, exist_ok=True)
    git(
        root,
        "archive",
        "--format=zip",
        f"--prefix={plugin_id}-{version}/",
        f"--output={output}",
        f"{ref}:sources/{plugin_id}",
    )
    if not output.is_file() or output.stat().st_size == 0:
        raise SourceError(f"{output}: source archive was not created")
    return output


def main(argv):
    parser = argparse.ArgumentParser(
        description="Package a plugin source tree from a git ref as a release asset"
    )
    parser.add_argument("--plugin", required=True, help="plugin id under sources/")
    parser.add_argument("--version", required=True, help="release version")
    parser.add_argument("--version-code", required=True, type=int, help="release versionCode")
    parser.add_argument("--tag", required=True, help="release tag")
    parser.add_argument("--ref", default=None, help="git ref to package; defaults to the tag")
    parser.add_argument("--output", required=True, type=Path, help="output .zip path")
    parser.add_argument("--root", type=Path, default=ROOT)
    args = parser.parse_args(argv)

    ref = args.ref or args.tag
    try:
        output = package(
            args.root.resolve(),
            args.plugin,
            args.version,
            args.version_code,
            ref,
            args.output,
        )
    except SourceError as exc:
        print(f"FAILED: {exc}", file=sys.stderr)
        return 1

    print(f"OK: wrote {output}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
