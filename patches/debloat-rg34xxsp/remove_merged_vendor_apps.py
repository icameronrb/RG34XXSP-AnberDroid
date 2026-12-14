#!/usr/bin/env python3
"""Remove vendor app UIs merged into AnberDroid Tweaks while keeping boot binaries intact."""

import shutil
import sys
from pathlib import Path

REMOVE_DIRS = [
    Path("app/MemoryExtension"),
    Path("app/RAMExpansion"),
]


def remove_apps(vendor_root: Path) -> int:
    if not vendor_root.is_dir():
        print(f"ERROR: Not a directory: {vendor_root}", file=sys.stderr)
        return 1

    for rel in REMOVE_DIRS:
        target = vendor_root / rel
        if target.exists():
            shutil.rmtree(target)
            print(f"Removed: {target}")
        else:
            print(f"OK: Already absent: {target}")

    print("NOTE: Keep bin/rg34xx-zram-controls and bin/rg34xx-memory-extension intact.")
    return 0


def main() -> int:
    if len(sys.argv) != 2:
        print("Usage: remove_merged_vendor_apps.py <vendor_root_dir>", file=sys.stderr)
        return 2
    return remove_apps(Path(sys.argv[1]))


if __name__ == "__main__":
    raise SystemExit(main())
