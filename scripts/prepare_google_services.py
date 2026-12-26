#!/usr/bin/env python3
"""Safely prepare and validate app/google-services.json for Android builds.

- Never prints file contents, API keys, app IDs, client IDs, or secret values.
- If the target file already exists, validates it in place.
- Otherwise reads the GOOGLE_SERVICES_JSON environment variable (raw JSON with
  optional UTF-8 BOM/whitespace, or Base64-encoded JSON), writes it with 0600
  permissions, records a cleanup marker, and validates its structure.
"""

from __future__ import annotations

import argparse
import base64
import json
import os
import re
import stat
import subprocess
import sys
from pathlib import Path

DEFAULT_TARGET = "app/google-services.json"
DEFAULT_PACKAGE = "com.aistudio.productionteam.ymntst"
DEFAULT_KEYSTORE = "debug.keystore"
SECRET_ENV = "GOOGLE_SERVICES_JSON"


def fail(message: str) -> None:
    print(f"::error::{message}", file=sys.stderr)
    sys.exit(1)


def decode_secret(raw_secret: str) -> str:
    cleaned = raw_secret.lstrip("\ufeff").strip()
    if not cleaned:
        fail(
            f"{DEFAULT_TARGET} is missing and {SECRET_ENV} GitHub Secret is empty. "
            "Refusing to build an APK without Firebase configuration."
        )
    if cleaned.startswith("{"):
        return cleaned
    compact = "".join(cleaned.split())
    try:
        decoded = base64.b64decode(compact, validate=True).decode("utf-8")
    except Exception:
        fail(
            f"{SECRET_ENV} is neither valid JSON starting with '{{' nor valid Base64-encoded UTF-8 JSON."
        )
    decoded = decoded.lstrip("\ufeff").strip()
    if not decoded.startswith("{"):
        fail(f"Decoded {SECRET_ENV} does not contain a valid JSON object.")
    return decoded


def parse_and_validate(path: Path, expected_package: str, keystore_path: Path) -> None:
    try:
        raw_text = path.read_text(encoding="utf-8")
    except OSError:
        fail(f"Cannot read {path}.")

    try:
        data = json.loads(raw_text)
    except json.JSONDecodeError as exc:
        fail(
            f"{path} contains invalid JSON at line {exc.lineno}, column {exc.colno}. "
            "Check that GOOGLE_SERVICES_JSON was copied completely without extra characters."
        )

    if not isinstance(data, dict):
        fail(f"{path} must be a JSON object.")

    project_info = data.get("project_info")
    if not isinstance(project_info, dict) or not str(project_info.get("project_id", "")).strip():
        fail(f"{path} is missing project_info.project_id.")

    clients = data.get("client")
    if not isinstance(clients, list) or not clients:
        fail(f"{path} does not contain any Android client entries.")

    matching_clients = [
        c
        for c in clients
        if isinstance(c, dict)
        and isinstance(c.get("client_info"), dict)
        and isinstance(c["client_info"].get("android_client_info"), dict)
        and c["client_info"]["android_client_info"].get("package_name") == expected_package
    ]
    if not matching_clients:
        fail(f"{path} does not contain a client matching package '{expected_package}'.")

    client = matching_clients[0]
    mobilesdk_app_id = str(client.get("client_info", {}).get("mobilesdk_app_id", "")).strip()
    if not mobilesdk_app_id:
        fail(f"{path} client for '{expected_package}' is missing mobilesdk_app_id.")

    api_keys = client.get("api_key")
    has_api_key = (
        isinstance(api_keys, list)
        and len(api_keys) > 0
        and isinstance(api_keys[0], dict)
        and bool(str(api_keys[0].get("current_key", "")).strip())
    )
    if not has_api_key:
        fail(f"{path} client for '{expected_package}' is missing api_key[0].current_key.")

    oauth_clients = client.get("oauth_client")
    if not isinstance(oauth_clients, list):
        oauth_clients = []
    has_web_client = any(
        isinstance(o, dict) and o.get("client_type") == 3 and str(o.get("client_id", "")).strip()
        for o in oauth_clients
    )
    if not has_web_client:
        print(
            "::warning::No Web OAuth client (client_type=3) found for "
            f"'{expected_package}'; Google Sign-In may fail."
        )

    cert_status = "skipped (keystore not present)"
    if keystore_path.is_file():
        try:
            keytool_out = subprocess.check_output(
                [
                    "keytool",
                    "-list",
                    "-v",
                    "-keystore",
                    str(keystore_path),
                    "-storepass",
                    "android",
                    "-alias",
                    "androiddebugkey",
                ],
                text=True,
                stderr=subprocess.DEVNULL,
            )
            match = re.search(r"SHA1:\s*([0-9A-Fa-f:]+)", keytool_out)
            if match:
                ks_sha1 = match.group(1).replace(":", "").lower()
                registered_hashes = {
                    str(o.get("android_info", {}).get("certificate_hash", "")).lower()
                    for o in oauth_clients
                    if isinstance(o, dict) and o.get("client_type") == 1
                }
                if ks_sha1 in registered_hashes:
                    cert_status = "matched"
                else:
                    cert_status = "mismatch"
                    print(
                        "::warning::debug.keystore SHA-1 does not match the registered Android OAuth "
                        f"certificate_hash for '{expected_package}'. Google Sign-In may fail."
                    )
        except Exception:
            cert_status = "unavailable"

    print(
        f"Validated {path} for '{expected_package}': "
        f"project_id=OK, mobilesdk_app_id=OK, api_key=OK, "
        f"web_oauth_client={'OK' if has_web_client else 'MISSING'}, "
        f"keystore_sha1={cert_status}."
    )


def main() -> None:
    parser = argparse.ArgumentParser(description="Prepare and validate google-services.json safely.")
    parser.add_argument("--target", default=DEFAULT_TARGET)
    parser.add_argument("--package", default=DEFAULT_PACKAGE)
    parser.add_argument("--keystore", default=DEFAULT_KEYSTORE)
    parser.add_argument("--check-only", action="store_true")
    parser.add_argument("--cleanup-marker", default="")
    args = parser.parse_args()

    target = Path(args.target)
    keystore = Path(args.keystore)

    if target.is_file():
        print(f"Using existing {target} (contents hidden).")
    elif args.check_only:
        fail(f"{target} is missing. Refusing to continue without Firebase configuration.")
    else:
        secret_value = os.environ.get(SECRET_ENV, "")
        decoded_json = decode_secret(secret_value)
        target.parent.mkdir(parents=True, exist_ok=True)
        # Write safely with restrictive owner-only permissions.
        fd = os.open(target, os.O_WRONLY | os.O_CREAT | os.O_TRUNC, stat.S_IRUSR | stat.S_IWUSR)
        try:
            with os.fdopen(fd, "w", encoding="utf-8") as handle:
                handle.write(decoded_json + "\n")
        except Exception:
            try:
                target.unlink(missing_ok=True)
            except OSError:
                pass
            fail(f"Failed to write {target}.")
        if args.cleanup_marker:
            Path(args.cleanup_marker).write_text("restored\n", encoding="utf-8")
        print(f"Restored {target} from {SECRET_ENV} secret with 0600 permissions (contents hidden).")

    try:
        parse_and_validate(target, args.package, keystore)
    except SystemExit:
        # Never leave a broken secret-restored file behind on disk.
        if args.cleanup_marker and Path(args.cleanup_marker).is_file():
            target.unlink(missing_ok=True)
            Path(args.cleanup_marker).unlink(missing_ok=True)
        raise


if __name__ == "__main__":
    main()
