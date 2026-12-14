#!/usr/bin/env python3
"""Add or update relaxed ro.lmk.* properties in a vendor/product/system build.prop."""

import shutil
import sys
from pathlib import Path

PROPS = {
    "ro.lmk.psi_partial_stall_ms": "200",
    "ro.lmk.psi_complete_stall_ms": "1200",
    "ro.lmk.thrashing_limit": "80",
    "ro.lmk.thrashing_limit_decay": "25",
    "ro.lmk.swap_free_low_percentage": "10",
    "ro.lmk.kill_timeout_ms": "500",
    "ro.lmk.kill_heaviest_task": "true",
}


def patch_build_prop(prop_file: Path) -> int:
    if not prop_file.is_file():
        print(f"ERROR: Not found: {prop_file}", file=sys.stderr)
        return 1

    lines = prop_file.read_text(encoding="utf-8").splitlines()
    seen = set()
    out_lines = []
    changed = False

    for line in lines:
        stripped = line.strip()
        if stripped and not stripped.startswith("#") and "=" in stripped:
            k, _, v = stripped.partition("=")
            k = k.strip()
            if k in PROPS:
                seen.add(k)
                target = f"{k}={PROPS[k]}"
                if stripped != target:
                    out_lines.append(target)
                    changed = True
                else:
                    out_lines.append(line)
                continue
        out_lines.append(line)

    missing = [f"{k}={v}" for k, v in PROPS.items() if k not in seen]
    if missing:
        out_lines.append("")
        out_lines.append("# AnberDroid RG34XX SP relaxed lmkd thresholds")
        out_lines.extend(missing)
        changed = True

    if not changed:
        print(f"OK: Already up to date: {prop_file}")
        return 0

    backup = prop_file.with_suffix(prop_file.suffix + ".orig")
    if not backup.exists():
        shutil.copy2(prop_file, backup)
        print(f"Backed up original to: {backup}")

    st = prop_file.stat()
    prop_file.write_text("\n".join(out_lines) + "\n", encoding="utf-8")
    prop_file.chmod(st.st_mode & 0o7777)
    print(f"Patched: {prop_file}")
    return 0


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: apply_lmkd_props.py <path/to/build.prop>", file=sys.stderr)
        return 2
    return patch_build_prop(Path(sys.argv[1]))


if __name__ == "__main__":
    raise SystemExit(main())
