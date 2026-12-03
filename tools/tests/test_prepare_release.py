import json
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))

import prepare_release


class PrepareReleaseTest(unittest.TestCase):

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.plugin_id = "dev.nextgram.sample"
        self.source = self.root / "sources" / self.plugin_id
        self.entry_dir = self.root / "plugins" / self.plugin_id
        self.source.mkdir(parents=True)
        self.entry_dir.mkdir(parents=True)
        self.manifest = {
            "format": "ngp",
            "formatVersion": 1,
            "id": self.plugin_id,
            "name": "Sample",
            "version": "1.0.0",
            "versionCode": 1,
            "kind": "code",
            "api": 1,
        }
        self.entry = {
            "schemaVersion": 1,
            "id": self.plugin_id,
            "name": "Sample",
            "summary": "Sample plugin",
            "category": "tools",
            "license": "GPL-3.0",
            "source": "https://example.com/source",
            "authors": [{"name": "NextGram"}],
            "icon": "icon.png",
            "releases": [
                {
                    "version": "1.0.0",
                    "versionCode": 1,
                    "tag": f"{self.plugin_id}-v1.0.0",
                    "asset": f"{self.plugin_id}-1.0.0.ngp",
                }
            ],
        }
        self.write()

    def tearDown(self):
        self.temp.cleanup()

    def write(self):
        (self.source / "plugin.json").write_text(
            json.dumps(self.manifest, indent=2) + "\n", encoding="utf-8"
        )
        (self.entry_dir / "entry.json").write_text(
            json.dumps(self.entry, indent=2) + "\n", encoding="utf-8"
        )

    def read(self):
        manifest = json.loads((self.source / "plugin.json").read_text(encoding="utf-8"))
        entry = json.loads((self.entry_dir / "entry.json").read_text(encoding="utf-8"))
        return manifest, entry

    def test_patch_bump_updates_manifest_and_entry(self):
        plan = prepare_release.prepare(self.root, self.plugin_id, "patch")
        manifest, entry = self.read()
        self.assertEqual("1.0.1", manifest["version"])
        self.assertEqual(2, manifest["versionCode"])
        self.assertEqual("1.0.1", entry["releases"][-1]["version"])
        self.assertEqual(
            f"{self.plugin_id}-v1.0.1", entry["releases"][-1]["tag"]
        )
        self.assertEqual(plan["tag"], entry["releases"][-1]["tag"])
        self.assertTrue(plan["changed"])

    def test_minor_and_major_bumps_reset_lower_parts(self):
        self.assertEqual("1.3.0", prepare_release.bump_version("1.2.3", "minor"))
        self.assertEqual("2.0.0", prepare_release.bump_version("1.2.3", "major"))
        self.assertEqual("1.2.4", prepare_release.bump_version("1.2.3", "patch"))

    def test_current_publishes_an_existing_release_without_rewriting(self):
        before = (
            (self.source / "plugin.json").read_text(encoding="utf-8"),
            (self.entry_dir / "entry.json").read_text(encoding="utf-8"),
        )
        plan = prepare_release.prepare(self.root, self.plugin_id, "current")
        after = (
            (self.source / "plugin.json").read_text(encoding="utf-8"),
            (self.entry_dir / "entry.json").read_text(encoding="utf-8"),
        )
        self.assertEqual(before, after)
        self.assertEqual("1.0.0", plan["version"])
        self.assertFalse(plan["changed"])

    def test_current_adds_a_manually_bumped_version(self):
        self.manifest["version"] = "1.1.0"
        self.manifest["versionCode"] = 2
        self.write()
        plan = prepare_release.prepare(self.root, self.plugin_id, "current")
        _, entry = self.read()
        self.assertEqual("1.1.0", plan["version"])
        self.assertEqual(2, entry["releases"][-1]["versionCode"])
        self.assertTrue(plan["changed"])

    def test_current_rejects_a_version_code_that_is_not_higher(self):
        self.manifest["version"] = "0.9.0"
        self.write()
        with self.assertRaises(prepare_release.ReleaseError):
            prepare_release.prepare(self.root, self.plugin_id, "current")

    def test_bump_requires_an_aligned_manifest(self):
        self.manifest["version"] = "1.0.1"
        self.manifest["versionCode"] = 2
        self.write()
        with self.assertRaises(prepare_release.ReleaseError):
            prepare_release.prepare(self.root, self.plugin_id, "patch")

    def test_community_plugin_ids_are_rejected(self):
        with self.assertRaises(prepare_release.ReleaseError):
            prepare_release.prepare(self.root, "com.example.sample", "patch")


if __name__ == "__main__":
    unittest.main()
