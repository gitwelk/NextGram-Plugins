import datetime
import json
import sys
import tempfile
import unittest
import zipfile
from pathlib import Path

from cryptography import x509
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec
from cryptography.hazmat.primitives.serialization import pkcs7
from cryptography.x509.oid import NameOID

ROOT = Path(__file__).resolve().parents[2]
sys.path.insert(0, str(ROOT / "tools"))

import build_index
import sign_index
import verify_index


def make_signed_package(path, manifest):
    key = ec.generate_private_key(ec.SECP256R1())
    name = x509.Name([x509.NameAttribute(NameOID.COMMON_NAME, "NextGram Test")])
    now = datetime.datetime.now(datetime.timezone.utc)
    certificate = (
        x509.CertificateBuilder()
        .subject_name(name)
        .issuer_name(name)
        .public_key(key.public_key())
        .serial_number(x509.random_serial_number())
        .not_valid_before(now - datetime.timedelta(minutes=1))
        .not_valid_after(now + datetime.timedelta(days=1))
        .sign(key, hashes.SHA256())
    )
    signature = (
        pkcs7.PKCS7SignatureBuilder()
        .set_data(b"manifest")
        .add_signer(certificate, key, hashes.SHA256())
        .sign(serialization.Encoding.DER, [])
    )
    with zipfile.ZipFile(path, "w", zipfile.ZIP_DEFLATED) as archive:
        archive.writestr("plugin.json", json.dumps(manifest))
        archive.writestr("META-INF/NGP.RSA", signature)
    return certificate


def entry(release):
    return {
        "schemaVersion": 1,
        "id": "dev.test.sample",
        "name": "Test Plugin",
        "summary": "Tooling test entry",
        "category": "examples",
        "license": "GPL-3.0",
        "source": "https://example.com/source",
        "authors": [{"name": "Test"}],
        "icon": "icon.png",
        "releases": [release],
    }


class CatalogToolsTest(unittest.TestCase):

    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.root = Path(self.temp.name)
        self.plugins = self.root / "plugins"
        self.artifacts = self.root / "artifacts"
        self.plugin_dir = self.plugins / "dev.test.sample"
        self.plugin_dir.mkdir(parents=True)
        self.artifacts.mkdir()
        self.release = {
            "version": "1.0.0",
            "versionCode": 1,
            "tag": "dev.test.sample-v1.0.0",
            "asset": "dev.test.sample-1.0.0.ngp",
        }
        (self.plugin_dir / "entry.json").write_text(
            json.dumps(entry(self.release)), encoding="utf-8"
        )
        self.manifest = {
            "id": "dev.test.sample",
            "version": "1.0.0",
            "versionCode": 1,
            "api": 1,
            "minHost": ">=13.4.0",
        }
        self.package = self.artifacts / self.release["asset"]
        make_signed_package(self.package, self.manifest)

    def tearDown(self):
        self.temp.cleanup()

    def build(self):
        return build_index.build(
            "gitwelk/nextgram-plugins",
            "0" * 40,
            "2026-12-03T00:00:00Z",
            self.artifacts,
            True,
            self.plugins,
        )

    def test_build_reads_manifest_and_signature(self):
        index = self.build()
        plugin = index["plugins"][0]
        release = plugin["latest"]
        self.assertEqual("dev.test.sample", plugin["id"])
        self.assertEqual(1, release["versionCode"])
        self.assertEqual(True, release["verified"])
        self.assertEqual(len(release["sha256"]), 64)
        self.assertEqual(len(release["signatureFingerprint"]), 64)
        self.assertGreater(release["size"], 0)

    def test_version_mismatch_is_rejected(self):
        self.release["versionCode"] = 2
        (self.plugin_dir / "entry.json").write_text(
            json.dumps(entry(self.release)), encoding="utf-8"
        )
        with self.assertRaises(build_index.BuildError):
            self.build()

    def test_missing_artifact_is_rejected(self):
        self.package.unlink()
        with self.assertRaises(build_index.BuildError):
            self.build()

    def test_sign_and_verify_roundtrip(self):
        key_path = self.root / "key.pem"
        key = ec.generate_private_key(ec.SECP256R1())
        key_path.write_bytes(key.private_bytes(
            serialization.Encoding.PEM,
            serialization.PrivateFormat.PKCS8,
            serialization.NoEncryption(),
        ))
        index_path = self.root / "index.json"
        signature_path = self.root / "index.sig"
        index_path.write_text(json.dumps(self.build()), encoding="utf-8")
        sign_index.main(["--key", str(key_path), "--input", str(index_path), "--output", str(signature_path)])
        self.assertEqual(0, verify_index.main([
            "--private-key", str(key_path),
            "--input", str(index_path),
            "--signature", str(signature_path),
        ]))

    def test_tampered_index_is_rejected(self):
        key_path = self.root / "key.pem"
        key = ec.generate_private_key(ec.SECP256R1())
        key_path.write_bytes(key.private_bytes(
            serialization.Encoding.PEM,
            serialization.PrivateFormat.PKCS8,
            serialization.NoEncryption(),
        ))
        index_path = self.root / "index.json"
        signature_path = self.root / "index.sig"
        index_path.write_text('{"format":"ngp-index"}', encoding="utf-8")
        sign_index.main(["--key", str(key_path), "--input", str(index_path), "--output", str(signature_path)])
        index_path.write_text('{"format":"ngp-index","tampered":true}', encoding="utf-8")
        self.assertEqual(1, verify_index.main([
            "--private-key", str(key_path),
            "--input", str(index_path),
            "--signature", str(signature_path),
        ]))


if __name__ == "__main__":
    unittest.main()
