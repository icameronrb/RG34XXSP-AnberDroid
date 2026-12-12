#!/usr/bin/env python3
"""Disable the leftover rg34xx-power-usb-report boot diagnostic in vendor init .rc files."""

import shutil
import sys
from pathlib import Path


def patch_init_dir(vendor_root: Path) -> int:
    init_dir = vendor_root / "etc" / "init"
    if not init_dir.is_dir():
        print(f"ERROR: Not found: {init_dir}", file=sys.stderr)
        return 1

    found_any = False
    for rc_path in sorted(init_dir.glob("*.rc")):
        text = rc_path.read_text(encoding="utf-8")
        lines = text.splitlines()
        changed = False
        out_lines = []
        for line in lines:
            stripped = line.strip()
            if stripped == "start rg34xx-power-usb-report":
                found_any = True
                indent = line[: len(line) - len(line.lstrip())]
                out_lines.append(f"{indent}# disabled: {stripped}")
                changed = True
            elif "# disabled: start rg34xx-power-usb-report" in stripped:
                found_any = True
                out_lines.append(line)
            else:
                out_lines.append(line)

        if changed:
            backup = rc_path.with_suffix(".rc.orig")
            if not backup.exists():
                shutil.copy2(rc_path, backup)
                print(f"Backed up original to: {backup}")
            st = rc_path.stat()
            rc_path.write_text("\n".join(out_lines) + "\n", encoding="utf-8")
            rc_path.chmod(st.st_mode & 0o7777)
            print(f"Patched: {rc_path}")

    if not found_any:
        print("OK: No active `start rg34xx-power-usb-report` found.")
    return 0


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: apply_power_usb_report_fix.py <vendor_root_dir>", file=sys.stderr)
        return 2
    return patch_init_dir(Path(sys.argv[1]))


if __name__ == "__main__":
    raise SystemExit(main())
