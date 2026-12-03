#!/usr/bin/env python3
import json
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SCHEMA = ROOT / "schemas" / "index.schema.json"
DEFAULT = ROOT / "catalog" / "index.json"


def main(argv):
    try:
        import jsonschema
    except ImportError:
        print("FAILED: install jsonschema to validate the index", file=sys.stderr)
        return 1

    path = Path(argv[1]) if len(argv) > 1 else DEFAULT
    try:
        data = json.loads(path.read_text(encoding="utf-8"))
        schema = json.loads(SCHEMA.read_text(encoding="utf-8"))
        jsonschema.validate(data, schema)
    except Exception as exc:
        print(f"FAILED: {exc}", file=sys.stderr)
        return 1
    print(f"OK: {path} matches the index schema")
    return 0


if __name__ == "__main__":
    sys.exit(main(sys.argv))
