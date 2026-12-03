#!/usr/bin/env python3
import argparse
import base64
import sys
from pathlib import Path

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec


def main(argv=None):
    parser = argparse.ArgumentParser(description="Sign catalog/index.json with an ECDSA P-256 key")
    parser.add_argument("--key", required=True, type=Path, help="PEM private key")
    parser.add_argument("--input", type=Path, default=Path("catalog/index.json"))
    parser.add_argument("--output", type=Path, default=Path("catalog/index.sig"))
    args = parser.parse_args(argv)

    private_key = serialization.load_pem_private_key(args.key.read_bytes(), password=None)
    if not isinstance(private_key, ec.EllipticCurvePrivateKey) or private_key.curve.name != "secp256r1":
        print("FAILED: key must be an ECDSA P-256 private key", file=sys.stderr)
        return 1

    signature = private_key.sign(args.input.read_bytes(), ec.ECDSA(hashes.SHA256()))
    args.output.write_bytes(base64.b64encode(signature) + b"\n")
    print(f"OK: wrote {args.output}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
