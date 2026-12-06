#!/usr/bin/env python3
"""Count Kotlin lines per source set and report the share living in commonMain.

Usage:  python scripts/shared_code_share.py [path-to-composeApp/src]

Counts non-blank lines that are not pure comment lines. Run it before writing the README
figure; the contest's 40% criterion asks for the percentage of Kotlin code shared across platforms.
"""

from __future__ import annotations

import sys
from pathlib import Path


def count_code_lines(path: Path) -> int:
    total = 0
    in_block_comment = False
    for raw in path.read_text(encoding="utf-8").splitlines():
        line = raw.strip()
        if not line:
            continue
        if in_block_comment:
            if "*/" in line:
                in_block_comment = False
            continue
        if line.startswith("/*"):
            if "*/" not in line:
                in_block_comment = True
            continue
        if line.startswith("//") or line.startswith("*"):
            continue
        total += 1
    return total


def main() -> int:
    root = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).resolve().parent.parent / "composeApp" / "src"
    if not root.is_dir():
        print(f"not a directory: {root}")
        return 1
    per_set: dict[str, int] = {}
    for kt in root.rglob("*.kt"):
        source_set = kt.relative_to(root).parts[0]
        per_set[source_set] = per_set.get(source_set, 0) + count_code_lines(kt)

    width = max(len(k) for k in per_set) + 2
    print(f"{'source set':<{width}}{'kotlin lines':>14}")
    for name, lines in sorted(per_set.items()):
        print(f"{name:<{width}}{lines:>14}")

    main_sets = {k: v for k, v in per_set.items() if not k.endswith("Test")}
    main_total = sum(main_sets.values())
    shared_main = main_sets.get("commonMain", 0)
    all_total = sum(per_set.values())
    shared_all = sum(v for k, v in per_set.items() if k.startswith("common"))
    print()
    print(f"shared (commonMain) share of main code: {100.0 * shared_main / main_total:.1f}%  ({shared_main}/{main_total})")
    print(f"shared (common*) share of all code incl. tests: {100.0 * shared_all / all_total:.1f}%  ({shared_all}/{all_total})")
    return 0


if __name__ == "__main__":
    sys.exit(main())
