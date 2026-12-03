#!/usr/bin/env python3
import argparse
import base64
import sys
from pathlib import Path

from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import ec


def load_public_key(args):
    if args.public_key:
        return serialization.load_pem_public_key(args.public_key.read_bytes())
    if args.private_key:
        private_key = serialization.load_pem_private_key(args.private_key.read_bytes(), password=None)
        return private_key.public_key()
    if args.public_base64:
        der = base64.b64decode(args.public_base64)
        return serialization.load_der_public_key(der)
    raise ValueError("one of --public-key, --private-key or --public-base64 is required")


def main(argv=None):
    parser = argparse.ArgumentParser(description="Verify a detached catalog index signature")
    parser.add_argument("--public-key", type=Path)
    parser.add_argument("--private-key", type=Path)
    parser.add_argument("--public-base64")
    parser.add_argument("--input", type=Path, default=Path("catalog/index.json"))
    parser.add_argument("--signature", type=Path, default=Path("catalog/index.sig"))
    args = parser.parse_args(argv)

    try:
        public_key = load_public_key(args)
        if not isinstance(public_key, ec.EllipticCurvePublicKey) or public_key.curve.name != "secp256r1":
            raise ValueError("key must be an ECDSA P-256 public key")
        signature = base64.b64decode(args.signature.read_bytes().strip())
        public_key.verify(signature, args.input.read_bytes(), ec.ECDSA(hashes.SHA256()))
    except Exception as exc:
        print(f"FAILED: {exc}", file=sys.stderr)
        return 1

    print("OK: signature is valid")
    return 0


if __name__ == "__main__":
    sys.exit(main())
