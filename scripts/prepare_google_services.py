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
    secret_value = os.environ.get(SECRET_ENV, "").strip()

    if secret_value and not args.check_only:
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
        print(f"Overwrote {target} from {SECRET_ENV} secret with 0600 permissions (contents hidden).")
    elif target.is_file():
        print(f"Using existing {target} (contents hidden).")
    else:
        fail(f"{target} is missing and {SECRET_ENV} is not set.")

    try:
        parse_and_validate(target, args.package, keystore)
    except SystemExit:
        # Never leave a broken secret-restored file behind on disk.
        if args.cleanup_marker and Path(args.cleanup_marker).is_file():
            target.unlink(missing_ok=True)
            Path(args.cleanup_marker).unlink(missing_ok=True)
        raise
