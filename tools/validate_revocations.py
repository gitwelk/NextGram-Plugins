#!/usr/bin/env python3
import json
import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
DEFAULT = ROOT / "catalog" / "revocations.json"
ID_RE = re.compile(r"^[a-z][a-z0-9]*(\.[a-z0-9][a-z0-9_-]*)+$")
FINGERPRINT_RE = re.compile(r"^[0-9a-f]{64}$")
SEVERITIES = {"critical", "warning"}
ENTRY_KEYS = {"id", "fingerprint", "maxVersionCode", "reason", "severity"}
TOP_KEYS = {"format", "formatVersion", "issuedAt", "entries"}


def error(errors, where, message):
    errors.append(f"{where}: {message}")


def validate(data, errors):
    if not isinstance(data, dict):
        error(errors, "root", "must be an object")
        return
    for key in data:
        if key not in TOP_KEYS:
            error(errors, "root", f"unknown field: {key}")
    if data.get("format") != "ngp-revocations":
        error(errors, "root", "format must be ngp-revocations")
    if data.get("formatVersion") != 1:
        error(errors, "root", "formatVersion must be 1")
    if not isinstance(data.get("issuedAt"), str) or not data["issuedAt"]:
        error(errors, "root", "issuedAt must be a non-empty string")
    entries = data.get("entries")
    if not isinstance(entries, list):
        error(errors, "root", "entries must be a list")
        return
    if len(entries) > 10000:
        error(errors, "root", "too many entries")
    seen = set()
    for index, entry in enumerate(entries):
        where = f"entries[{index}]"
        if not isinstance(entry, dict):
            error(errors, where, "must be an object")
            continue
        for key in entry:
            if key not in ENTRY_KEYS:
                error(errors, where, f"unknown field: {key}")
        plugin_id = entry.get("id")
        if not isinstance(plugin_id, str) or not ID_RE.fullmatch(plugin_id):
            error(errors, where, "invalid plugin id")
        elif plugin_id in seen:
            error(errors, where, "duplicate plugin id")
        else:
            seen.add(plugin_id)
        fingerprint = entry.get("fingerprint")
        if not isinstance(fingerprint, str) or not FINGERPRINT_RE.fullmatch(fingerprint):
            error(errors, where, "fingerprint must be 64 lowercase hex characters")
        version_code = entry.get("maxVersionCode")
        if not isinstance(version_code, int) or isinstance(version_code, bool) or version_code < 1:
            error(errors, where, "maxVersionCode must be a positive integer")
        reason = entry.get("reason")
        if not isinstance(reason, str) or not 1 <= len(reason) <= 512:
            error(errors, where, "reason must be 1-512 characters")
        if entry.get("severity") not in SEVERITIES:
            error(errors, where, "severity must be critical or warning")


def main(argv):
    path = Path(argv[1]) if len(argv) > 1 else DEFAULT
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
    except Exception as exc:
        print(f"FAILED: {path}: {exc}", file=sys.stderr)
        return 1
    errors = []
    validate(data, errors)
    if errors:
        for item in errors:
            print(item, file=sys.stderr)
        print(f"FAILED: {len(errors)} error(s)", file=sys.stderr)
        return 1
    print(f"OK: {len(data['entries'])} revocation entr{'y' if len(data['entries']) == 1 else 'ies'}")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
