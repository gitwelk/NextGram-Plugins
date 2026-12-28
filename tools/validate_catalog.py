#!/usr/bin/env python3
import argparse
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
PLUGINS = ROOT / "plugins"
SOURCES = ROOT / "sources"
REPOSITORY_URL = "https://github.com/gitwelk/nextgram-plugins"

ID_RE = re.compile(r"^[a-z][a-z0-9]*(\.[a-z0-9][a-z0-9_-]*)+$")
CATEGORY_RE = re.compile(r"^[a-z][a-z0-9-]*$")
TAG_RE = re.compile(r"^[a-z0-9][a-z0-9-]*$")
SEMVER_RE = re.compile(
    r"^(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)"
    r"(?:-[0-9A-Za-z.-]+)?(?:\+[0-9A-Za-z.-]+)?$"
)
COLOR_RE = re.compile(r"^#[0-9A-Fa-f]{6}$")
SHA_RE = re.compile(r"^[0-9a-f]{64}$")
FINGERPRINT_RE = re.compile(r"^[0-9a-fA-F:]{32,}$")
TAG_NAME_RE = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._-]*$")
ASSET_RE = re.compile(r"^[A-Za-z0-9][A-Za-z0-9._-]*\.ngp$")
IMAGE_RE = re.compile(r"^[A-Za-z0-9._/-]+\.(png|webp)$")

ENTRY_KEYS = {
    "schemaVersion", "id", "name", "summary", "category", "tags", "license",
    "source", "homepage", "support", "authors", "icon", "screenshots",
    "presentation", "releases",
}
AUTHOR_KEYS = {"name", "url"}
PRESENTATION_KEYS = {"accent", "cover"}
RELEASE_KEYS = {
    "version", "versionCode", "tag", "asset", "sha256", "size",
    "signatureFingerprint",
}
MAX_ICON_BYTES = 2 * 1024 * 1024
MAX_SCREENSHOT_BYTES = 4 * 1024 * 1024
MAX_COVER_BYTES = 4 * 1024 * 1024


def error(errors, where, message):
    errors.append(f"{where}: {message}")


def is_https(value):
    return isinstance(value, str) and value.startswith("https://")


def safe_path(base, relative, errors, where):
    if not isinstance(relative, str):
        error(errors, where, "path must be a string")
        return None
    path = (base / relative).resolve()
    if not path.is_relative_to(base.resolve()):
        error(errors, where, "path escapes the plugin directory")
        return None
    if not path.is_file():
        error(errors, where, f"missing file: {relative}")
        return None
    return path


def check_image(path, limit, errors, where):
    if path is None:
        return
    if path.stat().st_size > limit:
        error(errors, where, f"image exceeds {limit // (1024 * 1024)} MB")
        return
    head = path.read_bytes()[:12]
    if not (
        head.startswith(b"\x89PNG\r\n\x1a\n")
        or (head[:4] == b"RIFF" and head[8:12] == b"WEBP")
    ):
        error(errors, where, "image must be PNG or WebP")


def check_source(plugin_id, data, errors, where, allow_pending=False):
    if not isinstance(plugin_id, str) or not ID_RE.fullmatch(plugin_id):
        return
    manifest_path = SOURCES / plugin_id / "plugin.json"
    if not manifest_path.is_file():
        error(errors, where, f"missing sources/{plugin_id}/plugin.json")
        return
    try:
        manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    except Exception as exc:
        error(errors, where, f"invalid source manifest: {exc}")
        return
    if not isinstance(manifest, dict):
        error(errors, where, "source manifest must be an object")
        return
    if manifest.get("id") != plugin_id:
        error(errors, where, "source manifest id must match the entry id")
    if manifest.get("name") != data.get("name"):
        error(errors, where, "source manifest name must match the entry name")

    releases = data.get("releases")
    candidates = [
        release
        for release in releases or []
        if isinstance(release, dict) and isinstance(release.get("versionCode"), int)
    ]
    latest = max(candidates, key=lambda release: release["versionCode"], default=None)
    if latest is not None:
        manifest_version = manifest.get("version")
        manifest_code = manifest.get("versionCode")
        released_versions = {release.get("version") for release in candidates}
        pending_first_party = (
            allow_pending
            and plugin_id.startswith("dev.nextgram.")
            and isinstance(manifest_code, int)
            and not isinstance(manifest_code, bool)
            and manifest_code > latest["versionCode"]
            and isinstance(manifest_version, str)
            and manifest_version not in released_versions
        )
        if not pending_first_party:
            if manifest_version != latest.get("version"):
                error(errors, where, "source manifest version must match the latest release")
            if manifest_code != latest.get("versionCode"):
                error(errors, where, "source manifest versionCode must match the latest release")

    source = data.get("source")
    source_path = source.rstrip("/") if isinstance(source, str) else ""
    if not source_path.startswith(REPOSITORY_URL + "/tree/") or not source_path.endswith(
        f"/sources/{plugin_id}"
    ):
        error(errors, where, "source must link to sources/<id> in this repository")


def check_entry(entry_path, errors, allow_pending=False):
    where = str(entry_path.relative_to(ROOT))
    try:
        data = json.loads(entry_path.read_text(encoding="utf-8"))
    except Exception as exc:
        error(errors, where, f"invalid JSON: {exc}")
        return None

    if not isinstance(data, dict):
        error(errors, where, "entry must be an object")
        return None

    for key in data:
        if key not in ENTRY_KEYS:
            error(errors, where, f"unknown field: {key}")

    required = [
        "schemaVersion", "id", "name", "summary", "category", "license",
        "source", "authors", "icon", "releases",
    ]
    for key in required:
        if key not in data:
            error(errors, where, f"missing field: {key}")
    if errors and any(item.startswith(where + ":") for item in errors):
        return None

    if data.get("schemaVersion") != 1:
        error(errors, where, "schemaVersion must be 1")

    plugin_id = data.get("id")
    if not isinstance(plugin_id, str) or not ID_RE.fullmatch(plugin_id):
        error(errors, where, "invalid plugin id")
    elif plugin_id != entry_path.parent.name:
        error(errors, where, "id must match the directory name")
    elif plugin_id.startswith("app.nextgram."):
        error(errors, where, "app.nextgram.* is reserved")

    name = data.get("name")
    if not isinstance(name, str) or not 1 <= len(name) <= 64:
        error(errors, where, "name must be 1-64 characters")

    summary = data.get("summary")
    if not isinstance(summary, str) or not 1 <= len(summary) <= 200:
        error(errors, where, "summary must be 1-200 characters")

    category = data.get("category")
    if not isinstance(category, str) or not CATEGORY_RE.fullmatch(category):
        error(errors, where, "invalid category")

    tags = data.get("tags", [])
    if not isinstance(tags, list) or len(tags) > 10:
        error(errors, where, "tags must be a list of at most 10 items")
    elif len(set(tags)) != len(tags):
        error(errors, where, "tags must be unique")
    else:
        for tag in tags:
            if not isinstance(tag, str) or not TAG_RE.fullmatch(tag):
                error(errors, where, f"invalid tag: {tag}")

    license_name = data.get("license")
    if not isinstance(license_name, str) or not 1 <= len(license_name) <= 64:
        error(errors, where, "license must be 1-64 characters")

    source = data.get("source")
    if not is_https(source):
        error(errors, where, "source must be an HTTPS URL")
    for key in ("homepage", "support"):
        if key in data and not is_https(data[key]):
            error(errors, where, f"{key} must be an HTTPS URL")

    authors = data.get("authors")
    if not isinstance(authors, list) or not 1 <= len(authors) <= 10:
        error(errors, where, "authors must be a list of 1-10 items")
    else:
        for index, author in enumerate(authors):
            if not isinstance(author, dict):
                error(errors, where, f"authors[{index}] must be an object")
                continue
            for key in author:
                if key not in AUTHOR_KEYS:
                    error(errors, where, f"authors[{index}] unknown field: {key}")
            if not isinstance(author.get("name"), str) or not 1 <= len(author["name"]) <= 128:
                error(errors, where, f"authors[{index}].name is invalid")
            if "url" in author and not is_https(author["url"]):
                error(errors, where, f"authors[{index}].url must be HTTPS")

    plugin_dir = entry_path.parent
    icon = data.get("icon")
    if not isinstance(icon, str) or not IMAGE_RE.fullmatch(icon):
        error(errors, where, "icon must be a PNG or WebP path")
    else:
        icon_path = safe_path(plugin_dir, icon, errors, where + "/icon")
        check_image(icon_path, MAX_ICON_BYTES, errors, where + "/icon")

    screenshots = data.get("screenshots", [])
    if not isinstance(screenshots, list) or len(screenshots) > 6:
        error(errors, where, "screenshots must be a list of at most 6 items")
    else:
        for index, screenshot in enumerate(screenshots):
            if not isinstance(screenshot, str) or not IMAGE_RE.fullmatch(screenshot):
                error(errors, where, f"screenshots[{index}] must be a PNG or WebP path")
                continue
            path = safe_path(plugin_dir, screenshot, errors, where + "/screenshots")
            check_image(path, MAX_SCREENSHOT_BYTES, errors, where + "/screenshots")

    presentation = data.get("presentation")
    if presentation is not None:
        if not isinstance(presentation, dict):
            error(errors, where, "presentation must be an object")
        else:
            for key in presentation:
                if key not in PRESENTATION_KEYS:
                    error(errors, where, f"presentation unknown field: {key}")
            if "accent" in presentation and not COLOR_RE.fullmatch(str(presentation["accent"])):
                error(errors, where, "presentation.accent must be #RRGGBB")
            if "cover" in presentation:
                cover = presentation["cover"]
                if not isinstance(cover, str) or not IMAGE_RE.fullmatch(cover):
                    error(errors, where, "presentation.cover must be a PNG or WebP path")
                else:
                    path = safe_path(plugin_dir, cover, errors, where + "/presentation.cover")
                    check_image(path, MAX_COVER_BYTES, errors, where + "/presentation.cover")

    releases = data.get("releases")
    if not isinstance(releases, list):
        error(errors, where, "releases must be a list")
        check_source(plugin_id, data, errors, where, allow_pending=allow_pending)
        return plugin_id

    seen_codes = set()
    seen_versions = set()
    for index, release in enumerate(releases):
        label = f"{where}/releases[{index}]"
        if not isinstance(release, dict):
            error(errors, label, "release must be an object")
            continue
        for key in release:
            if key not in RELEASE_KEYS:
                error(errors, label, f"unknown field: {key}")
        for key in ("version", "versionCode", "tag", "asset"):
            if key not in release:
                error(errors, label, f"missing field: {key}")

        version = release.get("version")
        if not isinstance(version, str) or not SEMVER_RE.fullmatch(version):
            error(errors, label, "invalid version")
        elif version in seen_versions:
            error(errors, label, "duplicate version")
        else:
            seen_versions.add(version)

        code = release.get("versionCode")
        if not isinstance(code, int) or isinstance(code, bool) or code < 1:
            error(errors, label, "versionCode must be a positive integer")
        elif code in seen_codes:
            error(errors, label, "duplicate versionCode")
        else:
            seen_codes.add(code)

        tag = release.get("tag")
        if not isinstance(tag, str) or not TAG_NAME_RE.fullmatch(tag) or len(tag) > 128:
            error(errors, label, "invalid tag")

        asset = release.get("asset")
        if not isinstance(asset, str) or not ASSET_RE.fullmatch(asset) or len(asset) > 160:
            error(errors, label, "asset must be a .ngp file name")

        if "sha256" in release and not SHA_RE.fullmatch(str(release["sha256"])):
            error(errors, label, "sha256 must be 64 lowercase hex characters")
        if "size" in release:
            size = release["size"]
            if not isinstance(size, int) or isinstance(size, bool) or not 1 <= size <= 64 * 1024 * 1024:
                error(errors, label, "size must be 1-67108864 bytes")
        if "signatureFingerprint" in release:
            fingerprint = release["signatureFingerprint"]
            if not isinstance(fingerprint, str) or not FINGERPRINT_RE.fullmatch(fingerprint):
                error(errors, label, "invalid signatureFingerprint")

    check_source(plugin_id, data, errors, where, allow_pending=allow_pending)
    return plugin_id


def main(argv=None):
    parser = argparse.ArgumentParser(description="Validate catalog entries")
    parser.add_argument("--plugin", help="validate only a single plugin entry id")
    parser.add_argument(
        "--allow-pending",
        action="store_true",
        help="allow first-party source manifests ahead of their latest catalog release",
    )
    args = parser.parse_args(argv)

    errors = []
    if not PLUGINS.is_dir():
        print("plugins/ directory is missing", file=sys.stderr)
        return 1

    if args.plugin:
        if not ID_RE.fullmatch(args.plugin):
            print(f"invalid plugin id: {args.plugin}", file=sys.stderr)
            return 1
        entry_path = PLUGINS / args.plugin / "entry.json"
        if not entry_path.is_file():
            print(f"plugins/{args.plugin}/entry.json: missing entry", file=sys.stderr)
            return 1
        entry_paths = [entry_path]
    else:
        entry_paths = sorted(PLUGINS.glob("*/entry.json"))

    seen_ids = {}
    count = 0
    for entry_path in entry_paths:
        plugin_id = check_entry(entry_path, errors, allow_pending=args.allow_pending)
        count += 1
        if plugin_id is None:
            continue
        previous = seen_ids.get(plugin_id)
        if previous is not None:
            error(errors, str(entry_path.relative_to(ROOT)), f"duplicate id also used by {previous}")
        else:
            seen_ids[plugin_id] = str(entry_path.relative_to(ROOT))

    if errors:
        for item in errors:
            print(item, file=sys.stderr)
        print(f"FAILED: {len(errors)} error(s)", file=sys.stderr)
        return 1

    print(f"OK: {count} plugin entr{'y' if count == 1 else 'ies'}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
