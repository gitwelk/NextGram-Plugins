import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))

import detect_pending_releases


class DetectPendingReleasesTest(unittest.TestCase):

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.plugin_id = "dev.nextgram.sample"
        self.source = self.root / "sources" / self.plugin_id
        self.entry_dir = self.root / "plugins" / self.plugin_id
        self.source.mkdir(parents=True)
        self.entry_dir.mkdir(parents=True)
        self.manifest = {
            "id": self.plugin_id,
            "name": "Sample",
            "version": "1.0.0",
            "versionCode": 1,
        }
        self.entry = {
            "id": self.plugin_id,
            "name": "Sample",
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

    def test_aligned_versions_are_not_pending(self):
        self.assertEqual([], detect_pending_releases.detect(self.root, "", ""))

    def test_higher_version_code_is_pending(self):
        self.manifest["version"] = "1.0.1"
        self.manifest["versionCode"] = 2
        self.write()
        self.assertEqual(
            [self.plugin_id], detect_pending_releases.detect(self.root, "", "")
        )

    def test_a_released_version_is_not_pending_again(self):
        self.manifest["version"] = "2.0.0"
        self.manifest["versionCode"] = 5
        self.entry["releases"].append(
            {
                "version": "2.0.0",
                "versionCode": 5,
                "tag": f"{self.plugin_id}-v2.0.0",
                "asset": f"{self.plugin_id}-2.0.0.ngp",
            }
        )
        self.write()
        self.assertEqual([], detect_pending_releases.detect(self.root, "", ""))

    def test_lower_version_code_is_not_pending(self):
        self.manifest["version"] = "0.9.0"
        self.write()
        self.assertEqual([], detect_pending_releases.detect(self.root, "", ""))

    def test_git_diff_limits_the_result_to_changed_plugins(self):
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
        before = subprocess.check_output(
            ["git", "rev-parse", "HEAD"], cwd=self.root, text=True
        ).strip()

        other = self.root / "sources" / "dev.nextgram.other"
        other.mkdir(parents=True)
        (other / "plugin.json").write_text(
            json.dumps(
                {"id": "dev.nextgram.other", "version": "1.0.1", "versionCode": 2}
            ),
            encoding="utf-8",
        )
        other_entry = self.root / "plugins" / "dev.nextgram.other"
        other_entry.mkdir(parents=True)
        (other_entry / "entry.json").write_text(
            json.dumps(
                {
                    "id": "dev.nextgram.other",
                    "name": "Other",
                    "releases": [
                        {
                            "version": "1.0.0",
                            "versionCode": 1,
                            "tag": "dev.nextgram.other-v1.0.0",
                            "asset": "dev.nextgram.other-1.0.0.ngp",
                        }
                    ],
                }
            ),
            encoding="utf-8",
        )
        subprocess.run(["git", "add", "-A"], cwd=self.root, check=True)
        subprocess.run(["git", "commit", "-qm", "bump"], cwd=self.root, check=True)
        after = subprocess.check_output(
            ["git", "rev-parse", "HEAD"], cwd=self.root, text=True
        ).strip()

        self.assertEqual(
            ["dev.nextgram.other"],
            detect_pending_releases.detect(self.root, before, after),
        )


if __name__ == "__main__":
    unittest.main()
