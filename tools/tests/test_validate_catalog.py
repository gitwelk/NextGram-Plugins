import json
import sys
import tempfile
import unittest
from pathlib import Path
from unittest import mock

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))

import validate_catalog

PNG_HEADER = b"\x89PNG\r\n\x1a\n" + b"\x00" * 16


def write_plugin(root, plugin_id, entry_version, entry_code, src_version, src_code):
    plugin_dir = root / "plugins" / plugin_id
    source_dir = root / "sources" / plugin_id
    plugin_dir.mkdir(parents=True, exist_ok=True)
    source_dir.mkdir(parents=True, exist_ok=True)
    (plugin_dir / "icon.png").write_bytes(PNG_HEADER)
    entry = {
        "schemaVersion": 1,
        "id": plugin_id,
        "name": "Sample",
        "summary": "Sample plugin",
        "category": "tools",
        "license": "GPL-3.0-or-later",
        "source": f"https://github.com/gitwelk/nextgram-plugins/tree/main/sources/{plugin_id}",
        "authors": [{"name": "Test"}],
        "icon": "icon.png",
        "releases": [
            {
                "version": entry_version,
                "versionCode": entry_code,
                "tag": f"{plugin_id}-v{entry_version}",
                "asset": f"{plugin_id}-{entry_version}.ngp",
            }
        ],
    }
    manifest = {
        "id": plugin_id,
        "name": "Sample",
        "version": src_version,
        "versionCode": src_code,
    }
    (plugin_dir / "entry.json").write_text(json.dumps(entry), encoding="utf-8")
    (source_dir / "plugin.json").write_text(json.dumps(manifest), encoding="utf-8")


class ValidateCatalogTest(unittest.TestCase):

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        write_plugin(self.root, "dev.nextgram.alpha", "1.0.0", 1, "1.0.0", 1)
        write_plugin(self.root, "dev.nextgram.beta", "1.0.0", 1, "1.1.0", 2)

    def tearDown(self):
        self.temp.cleanup()

    def run_validate(self, argv):
        with (
            mock.patch.object(validate_catalog, "ROOT", self.root),
            mock.patch.object(validate_catalog, "PLUGINS", self.root / "plugins"),
            mock.patch.object(validate_catalog, "SOURCES", self.root / "sources"),
        ):
            return validate_catalog.main(argv)

    def test_single_plugin_ignores_other_pending_plugin(self):
        self.assertEqual(0, self.run_validate(["--plugin", "dev.nextgram.alpha"]))
        self.assertEqual(1, self.run_validate(["--plugin", "dev.nextgram.beta"]))

    def test_allow_pending_accepts_first_party_bump(self):
        self.assertEqual(1, self.run_validate([]))
        self.assertEqual(0, self.run_validate(["--allow-pending"]))

    def test_allow_pending_rejects_third_party_mismatch(self):
        write_plugin(self.root, "com.example.thirdparty", "1.0.0", 1, "1.1.0", 2)
        self.assertEqual(1, self.run_validate(["--allow-pending"]))

    def test_allow_pending_rejects_non_increasing_code_or_reused_version(self):
        write_plugin(self.root, "dev.nextgram.gamma", "1.0.0", 2, "1.1.0", 2)
        self.assertEqual(1, self.run_validate(["--allow-pending", "--plugin", "dev.nextgram.gamma"]))
        write_plugin(self.root, "dev.nextgram.gamma", "1.0.0", 1, "1.0.0", 2)
        self.assertEqual(1, self.run_validate(["--allow-pending", "--plugin", "dev.nextgram.gamma"]))


if __name__ == "__main__":
    unittest.main()
