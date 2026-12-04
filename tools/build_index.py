#!/usr/bin/env python3
import argparse
import hashlib
import json
import re
import sys
import zipfile
from datetime import datetime, timezone
from pathlib import Path

from cryptography.hazmat.primitives.serialization import Encoding, pkcs7

ROOT = Path(__file__).resolve().parent.parent
PLUGINS = ROOT / "plugins"
SCHEMA_VERSION = 1
DEFAULT_MIN_HOST = ">=13.4.0"
MAX_ARTIFACT_SIZE = 64 * 1024 * 1024
COMMIT_RE = re.compile(r"^[0-9a-f]{40}$")
REPOSITORY_RE = re.compile(r"^[A-Za-z0-9_.-]+/[A-Za-z0-9_.-]+$")


class BuildError(Exception):
    pass


class MissingArtifactError(BuildError):
    pass


def load_entry(entry_path):
    try:
        data = json.loads(entry_path.read_text(encoding="utf-8"))
    except Exception as exc:
        raise BuildError(f"{entry_path}: invalid JSON: {exc}") from exc
    if not isinstance(data, dict):
        raise BuildError(f"{entry_path}: entry must be an object")
    return data


def artifact_path(artifacts_dir, release):
    for candidate in (
        artifacts_dir / release["asset"],
        artifacts_dir / release["tag"] / release["asset"],
    ):
        if candidate.is_file():
            return candidate
    raise MissingArtifactError(f"missing artifact for {release['tag']}: {release['asset']}")


def read_manifest(package_path):
    try:
        with zipfile.ZipFile(package_path) as archive:
            data = archive.read("plugin.json")
    except Exception as exc:
        raise BuildError(f"{package_path}: cannot read plugin.json: {exc}") from exc
    try:
        manifest = json.loads(data.decode("utf-8"))
    except Exception as exc:
        raise BuildError(f"{package_path}: invalid plugin.json: {exc}") from exc
    if not isinstance(manifest, dict):
        raise BuildError(f"{package_path}: plugin.json must be an object")
    return manifest


def signature_fingerprint(package_path):
    try:
        with zipfile.ZipFile(package_path) as archive:
            block = None
            for name in ("META-INF/NGP.RSA", "META-INF/NGP.EC"):
                try:
                    block = archive.read(name)
                    break
                except KeyError:
                    continue
            if block is None:
                raise BuildError(f"{package_path}: signature block is missing")
    except zipfile.BadZipFile as exc:
        raise BuildError(f"{package_path}: not a ZIP/JAR package") from exc
    certificates = pkcs7.load_der_pkcs7_certificates(block)
    if not certificates:
        raise BuildError(f"{package_path}: no signer certificate")
    return hashlib.sha256(certificates[0].public_bytes(Encoding.DER)).hexdigest()


def artifact_metadata(artifacts_dir, release):
    path = artifact_path(artifacts_dir, release)
    data = path.read_bytes()
    if not data or len(data) > MAX_ARTIFACT_SIZE:
        raise BuildError(f"{path}: size out of bounds")
    manifest = read_manifest(path)
    return {
        "sha256": hashlib.sha256(data).hexdigest(),
        "size": len(data),
        "fingerprint": signature_fingerprint(path),
        "manifest": manifest,
    }


def release_from_entry(entry, release, artifacts_dir, verified):
    metadata = artifact_metadata(artifacts_dir, release)
    manifest = metadata["manifest"]
    if manifest.get("versionCode") != release["versionCode"]:
        raise BuildError(
            f"{release['asset']}: manifest versionCode {manifest.get('versionCode')} "
            f"does not match entry {release['versionCode']}"
        )
    if manifest.get("version") != release["version"]:
        raise BuildError(
            f"{release['asset']}: manifest version {manifest.get('version')} "
            f"does not match entry {release['version']}"
        )
    return {
        "version": release["version"],
        "versionCode": release["versionCode"],
        "api": int(manifest.get("api", 1)),
        "minHost": manifest.get("minHost") or DEFAULT_MIN_HOST,
        "downloadUrl": release_download_url(entry, release),
        "sha256": metadata["sha256"],
        "size": metadata["size"],
        "signatureFingerprint": metadata["fingerprint"],
        "publishedAt": release.get("publishedAt") or entry["_generatedAt"],
        "verified": bool(verified),
    }


def release_download_url(entry, release):
    return (
        f"https://github.com/{entry['_repository']}/releases/download/"
        f"{release['tag']}/{release['asset']}"
    )


def raw_url(entry, relative):
    return (
        f"https://raw.githubusercontent.com/{entry['_repository']}/"
        f"{entry['_commit']}/plugins/{entry['id']}/{relative}"
    )


def plugin_index(entry, artifacts_dir, verified):
    releases = sorted(entry["releases"], key=lambda item: item["versionCode"], reverse=True)
    if not releases:
        raise BuildError(f"{entry['id']}: no releases")
    converted = [release_from_entry(entry, release, artifacts_dir, verified) for release in releases]
    result = {
        "id": entry["id"],
        "name": entry["name"],
        "summary": entry["summary"],
        "category": entry["category"],
        "license": entry["license"],
        "source": entry["source"],
        "authors": entry["authors"],
        "iconUrl": raw_url(entry, entry["icon"]),
        "latest": converted[0],
    }
    if entry.get("tags"):
        result["tags"] = entry["tags"]
    if entry.get("homepage"):
        result["homepage"] = entry["homepage"]
    if entry.get("support"):
        result["support"] = entry["support"]
    if entry.get("presentation"):
        presentation = entry["presentation"]
        if presentation.get("accent"):
            result["accent"] = presentation["accent"]
        if presentation.get("cover"):
            result["coverUrl"] = raw_url(entry, presentation["cover"])
    if len(converted) > 1:
        result["versions"] = converted[1:]
    return result


def build(repository, commit, generated_at, artifacts_dir, verified, plugins_dir=PLUGINS, skip_missing=False):
    if not COMMIT_RE.fullmatch(commit):
        raise BuildError("commit must be a 40-character lowercase hex string")
    if not REPOSITORY_RE.fullmatch(repository):
        raise BuildError("repository must be owner/name")
    if not artifacts_dir.is_dir():
        raise BuildError(f"artifacts directory is missing: {artifacts_dir}")
    if not plugins_dir.is_dir():
        raise BuildError(f"plugins directory is missing: {plugins_dir}")

    entries = []
    for entry_path in sorted(plugins_dir.glob("*/entry.json")):
        entry = load_entry(entry_path)
        entry["_repository"] = repository
        entry["_commit"] = commit
        entry["_generatedAt"] = generated_at
        entries.append(entry)
    if not entries:
        raise BuildError("no plugin entries found")

    plugins = []
    for entry in entries:
        try:
            plugins.append(plugin_index(entry, artifacts_dir, verified))
        except MissingArtifactError as exc:
            if not skip_missing:
                raise
            print(f"SKIP: {exc}", file=sys.stderr)
    plugins.sort(key=lambda item: item["id"])
    return {
        "format": "ngp-index",
        "formatVersion": SCHEMA_VERSION,
        "repository": f"https://github.com/{repository}",
        "generatedAt": generated_at,
        "commit": commit,
        "plugins": plugins,
    }


def main(argv):
    parser = argparse.ArgumentParser(
        description="Build catalog/index.json from entries and release assets"
    )
    parser.add_argument("--repository", required=True, help="owner/name")
    parser.add_argument("--commit", required=True, help="40-character repository commit")
    parser.add_argument("--artifacts", required=True, type=Path, help="directory with .ngp release assets")
    parser.add_argument("--plugins-dir", type=Path, default=PLUGINS)
    parser.add_argument("--output", type=Path, default=ROOT / "catalog" / "index.json")
    parser.add_argument("--verified", action="store_true", help="mark releases as reviewed")
    parser.add_argument("--skip-missing", action="store_true", help="skip entries without release artifacts")
    parser.add_argument("--generated-at", default=None)
    args = parser.parse_args(argv)

    generated_at = args.generated_at or datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    try:
        index = build(
            args.repository,
            args.commit,
            generated_at,
            args.artifacts,
            args.verified,
            args.plugins_dir,
            args.skip_missing,
        )
    except BuildError as exc:
        print(f"FAILED: {exc}", file=sys.stderr)
        return 1

    args.output.parent.mkdir(parents=True, exist_ok=True)
    args.output.write_text(json.dumps(index, indent=2, sort_keys=True) + "\n", encoding="utf-8")
    print(f"OK: wrote {args.output} with {len(index['plugins'])} plugin(s)")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv[1:]))
