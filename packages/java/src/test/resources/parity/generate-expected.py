#!/usr/bin/env python3
"""
Regenerate parity expected XML by running Python's ChromiumAccessibilityTree against the
fixture CDP JSON files in this directory.

Run this whenever the Python tree implementation changes; commit the regenerated
.expected.xml alongside your code change. The Java unit test asserts byte-identical output.

Usage:
    python3 generate-expected.py
"""
from __future__ import annotations

import importlib
import json
import sys
import types
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parents[6]
PYTHON_SRC = REPO_ROOT / "packages" / "python" / "src"

# Register stub `alumnium` and `alumnium.accessibility` packages so that we can import
# the accessibility submodules without triggering the real alumnium/__init__.py (which
# pulls in `rich` and the bundled CLI binary).
sys.path.insert(0, str(PYTHON_SRC))

alumnium_pkg = types.ModuleType("alumnium")
alumnium_pkg.__path__ = [str(PYTHON_SRC / "alumnium")]
sys.modules["alumnium"] = alumnium_pkg

acc_pkg = types.ModuleType("alumnium.accessibility")
acc_pkg.__path__ = [str(PYTHON_SRC / "alumnium" / "accessibility")]
sys.modules["alumnium.accessibility"] = acc_pkg

mod = importlib.import_module(
    "alumnium.accessibility.chromium_accessibility_tree"
)
ChromiumAccessibilityTree = mod.ChromiumAccessibilityTree


def main() -> int:
    here = Path(__file__).parent
    cdp_files = sorted(here.glob("*.cdp.json"))
    if not cdp_files:
        print(f"No *.cdp.json fixtures found in {here}", file=sys.stderr)
        return 1
    for cdp_path in cdp_files:
        with cdp_path.open() as f:
            cdp = json.load(f)
        tree = ChromiumAccessibilityTree(cdp)
        expected = tree.to_str()
        out = cdp_path.with_name(cdp_path.stem.removesuffix(".cdp") + ".expected.xml")
        out.write_text(expected)
        print(f"  wrote {out.relative_to(REPO_ROOT)} ({len(expected)} bytes)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
