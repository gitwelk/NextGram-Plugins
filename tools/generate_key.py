#!/usr/bin/env python3
import argparse
import base64
import os
import sys
from pathlib import Path

from cryptography.hazmat.primitives import serialization
from cryptography.hazmat.primitives.asymmetric import ec


def main(argv=None):
    parser = argparse.ArgumentParser(description="Generate an ECDSA P-256 index signing key")
    parser.add_argument("--out-dir", type=Path, default=Path("keys"))
    parser.add_argument("--force", action="store_true")
    args = parser.parse_args(argv)

    private_path = args.out_dir / "index-private.pem"
    public_path = args.out_dir / "index-public.pem"
    base64_path = args.out_dir / "index-public.base64"
    if not args.force and (private_path.exists() or public_path.exists()):
        print("FAILED: key files already exist; use --force to overwrite", file=sys.stderr)
        return 1

    args.out_dir.mkdir(parents=True, exist_ok=True)
    private_key = ec.generate_private_key(ec.SECP256R1())
    private_pem = private_key.private_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PrivateFormat.PKCS8,
        encryption_algorithm=serialization.NoEncryption(),
    )
    public_key = private_key.public_key()
    public_pem = public_key.public_bytes(
        encoding=serialization.Encoding.PEM,
        format=serialization.PublicFormat.SubjectPublicKeyInfo,
    )
    public_der = public_key.public_bytes(
        encoding=serialization.Encoding.DER,
        format=serialization.PublicFormat.SubjectPublicKeyInfo,
    )

    private_path.write_bytes(private_pem)
    os.chmod(private_path, 0o600)
    public_path.write_bytes(public_pem)
    base64_path.write_text(base64.b64encode(public_der).decode("ascii") + "\n", encoding="ascii")

    print(f"OK: wrote {private_path}, {public_path} and {base64_path}")
    print("Keep index-private.pem out of version control and back it up securely.")
    print("App trust constant:")
    print(base64.b64encode(public_der).decode("ascii"))
    return 0


if __name__ == "__main__":
    sys.exit(main())
