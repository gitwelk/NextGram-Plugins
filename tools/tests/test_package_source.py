import json
import subprocess
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))

import package_source


class PackageSourceTest(unittest.TestCase):

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.plugin_id = "dev.test.sample"
        self.source = self.root / "sources" / self.plugin_id
        self.source.mkdir(parents=True)
        self.manifest = {
            "id": self.plugin_id,
            "version": "1.0.0",
            "versionCode": 1,
        }
        self.write()
        subprocess.run(["git", "init", "-q"], cwd=self.root, check=True)
        subprocess.run(
            ["git", "config", "user.email", "test@example.com"],
            cwd=self.root,
            check=True,
        )
        subprocess.run(
            ["git", "config", "user.name", "Test"], cwd=self.root, check=True
        )
        subprocess.run(["git", "add", "-A"], cwd=self.root, check=True)
        subprocess.run(["git", "commit", "-qm", "initial"], cwd=self.root, check=True)

    def tearDown(self):
        self.temp.cleanup()

    def write(self):
        (self.source / "plugin.json").write_text(
            json.dumps(self.manifest, indent=2) + "\n", encoding="utf-8"
        )
        (self.source / "src").mkdir(exist_ok=True)
        (self.source / "src" / "Plugin.java").write_text(
            "final class Plugin {}\n", encoding="utf-8"
        )

    def package(self, version="1.0.0", version_code=1):
        output = self.root / "out" / f"{self.plugin_id}-{version}-src.zip"
        return package_source.package(
            self.root, self.plugin_id, version, version_code, "HEAD", output
        )

    def test_archive_contains_manifest_and_sources(self):
        output = self.package()
        with zipfile.ZipFile(output) as archive:
            names = archive.namelist()
        prefix = f"{self.plugin_id}-1.0.0/"
        self.assertIn(prefix + "plugin.json", names)
        self.assertIn(prefix + "src/Plugin.java", names)

    def test_version_mismatch_is_rejected(self):
        with self.assertRaises(package_source.SourceError):
            self.package(version="1.0.1")

    def test_missing_source_is_rejected(self):
        with self.assertRaises(package_source.SourceError):
            package_source.package(
                self.root,
                "dev.test.missing",
                "1.0.0",
                1,
                "HEAD",
                self.root / "missing.zip",
            )


if __name__ == "__main__":
    unittest.main()
