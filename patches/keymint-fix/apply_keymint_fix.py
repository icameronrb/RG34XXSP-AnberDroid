#!/usr/bin/env python3
"""Add `disabled` to vendor keymint-service.rc to stop the Android 11 linker crash loop."""

import shutil
import sys
from pathlib import Path

RC_REL = Path("etc/init/android.hardware.security.keymint-service.rc")


def patch_rc(vendor_root: Path) -> int:
    rc_path = vendor_root / RC_REL
    if not rc_path.is_file():
        print(f"ERROR: Not found: {rc_path}", file=sys.stderr)
        return 1

    text = rc_path.read_text(encoding="utf-8")
    lines = text.splitlines()

    if any(line.strip() == "disabled" for line in lines):
        print(f"OK: Already disabled: {rc_path}")
        return 0

    if not any(line.strip().startswith("service vendor.keymint-default ") for line in lines):
        print(f"ERROR: Expected service vendor.keymint-default in {rc_path}", file=sys.stderr)
        return 1

    backup = rc_path.with_suffix(".rc.orig")
    if not backup.exists():
        shutil.copy2(rc_path, backup)
        print(f"Backed up original to: {backup}")

    out_lines = []
    inserted = False
    for line in lines:
        out_lines.append(line)
        if not inserted and line.strip().startswith("service vendor.keymint-default "):
            out_lines.append("    disabled")
            inserted = True

    st = rc_path.stat()
    rc_path.write_text("\n".join(out_lines) + "\n", encoding="utf-8")
    rc_path.chmod(st.st_mode & 0o7777)
    print(f"Patched: {rc_path} (added `disabled` to vendor.keymint-default)")
    return 0


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: apply_keymint_fix.py <vendor_root_dir>", file=sys.stderr)
        return 2
    return patch_rc(Path(sys.argv[1]))


if __name__ == "__main__":
    raise SystemExit(main())
